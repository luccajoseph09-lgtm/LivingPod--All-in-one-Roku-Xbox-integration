package com.example.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import com.example.data.XboxDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.SocketTimeoutException

/**
 * Direct Xbox One / Series X|S local Wi-Fi controller using SmartGlass v2 UDP:5050
 * and optional Wake-on-LAN (UDP:9 / UDP:7). Explicitly binds UDP sockets to the active
 * Wi-Fi network with MulticastLock so packets are never misrouted over cellular.
 * Never interacts with Roku TV.
 */
class XboxLocalClient {

    companion object {
        private const val SMARTGLASS_PORT = XboxSmartGlassProtocol.SMARTGLASS_PORT
        private const val WOL_PORT_PRIMARY = 9
        private const val WOL_PORT_ALT = 7
    }

    suspend fun discoverXboxConsoles(context: Context): List<XboxDevice> = withContext(Dispatchers.IO) {
        val found = LinkedHashMap<String, XboxDevice>()
        val multicastLock = acquireMulticastLock(context, "LivingPodXboxDiscovery")

        try {
            val wifiNetwork = findActiveWifiNetwork(context)
            val broadcastAddresses = collectBroadcastAddresses()
            createWifiBoundSocket(wifiNetwork).use { socket ->
                socket.broadcast = true
                socket.soTimeout = 450

                repeat(2) {
                    for (addr in broadcastAddresses) {
                        val packet = DatagramPacket(
                            XboxSmartGlassProtocol.DISCOVERY_REQUEST,
                            XboxSmartGlassProtocol.DISCOVERY_REQUEST.size,
                            addr,
                            SMARTGLASS_PORT
                        )
                        runCatching { socket.send(packet) }
                    }
                    delay(120)
                }

                val deadline = System.currentTimeMillis() + 1800L
                val buffer = ByteArray(2048)
                while (System.currentTimeMillis() < deadline) {
                    val receivePacket = DatagramPacket(buffer, buffer.size)
                    try {
                        socket.receive(receivePacket)
                        val data = receivePacket.data.copyOf(receivePacket.length)
                        val ip = receivePacket.address?.hostAddress ?: continue
                        val info = XboxSmartGlassProtocol.parseDiscoveryResponse(ip, data) ?: continue
                        found[ip] = XboxDevice(
                            ip = info.ip,
                            name = info.name,
                            liveId = info.liveId,
                            isOnline = true
                        )
                    } catch (_: SocketTimeoutException) {
                        // Continue listening until discovery window elapses
                    }
                }
            }
        } catch (_: Exception) {
            // Return consoles discovered so far
        } finally {
            releaseMulticastLock(multicastLock)
        }

        found.values.toList()
    }

    /**
     * Directly pings a specific Xbox IP on UDP:5050 and returns parsed console metadata
     * (including its exact 16-char Live Device ID from its X.509 cert) when awake.
     */
    suspend fun queryXboxDirect(ip: String, context: Context? = null): XboxDevice? = withContext(Dispatchers.IO) {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) return@withContext null

        runCatching {
            val wifiNetwork = context?.let { findActiveWifiNetwork(it) }
            createWifiBoundSocket(wifiNetwork).use { socket ->
                socket.soTimeout = 900
                val addr = InetAddress.getByName(cleanIp)
                socket.send(
                    DatagramPacket(
                        XboxSmartGlassProtocol.DISCOVERY_REQUEST,
                        XboxSmartGlassProtocol.DISCOVERY_REQUEST.size,
                        addr,
                        SMARTGLASS_PORT
                    )
                )
                val buf = ByteArray(2048)
                val reply = DatagramPacket(buf, buf.size)
                socket.receive(reply)
                val info = XboxSmartGlassProtocol.parseDiscoveryResponse(
                    cleanIp,
                    buf.copyOf(reply.length)
                ) ?: return@use null
                XboxDevice(
                    ip = info.ip,
                    name = info.name,
                    liveId = info.liveId,
                    isOnline = true
                )
            }
        }.getOrNull()
    }

    suspend fun checkXboxReachable(ip: String, context: Context? = null): Boolean = withContext(Dispatchers.IO) {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) return@withContext false
        if (queryXboxDirect(cleanIp, context) != null) return@withContext true
        runCatching { InetAddress.getByName(cleanIp).isReachable(700) }.getOrDefault(false)
    }

    data class XboxWakeOutcome(
        val confirmedAwake: Boolean,
        val summary: String,
        val detectedLiveId: String = ""
    )

    /**
     * Wakes ONLY the Xbox console over local Wi-Fi using a reliable multi-stage sequence:
     * 1. Acquires WifiManager.MulticastLock & binds DatagramSocket to the active Wi-Fi Network
     * 2. Sends initial 0xDD00 ping packets to prime the sleeping console's Wi-Fi NIC / ARP entry
     * 3. Sends 8× SmartGlass 0xDD02 Power-On packets spaced 320ms apart to unicast IP + all subnet broadcasts
     * 4. Sends optional Wake-on-LAN magic packets (UDP:9 and UDP:7) if MAC is set
     * 5. Listens for 0xDD01 DiscoveryResponse confirming the console actually woke up.
     */
    suspend fun wakeXbox(
        context: Context,
        ip: String,
        liveId: String,
        macAddress: String = ""
    ): Result<XboxWakeOutcome> = withContext(Dispatchers.IO) {
        var cleanLiveId = liveId.replace("-", "").replace(" ", "").trim().uppercase()
        val cleanIp = ip.trim()
        val cleanMac = macAddress.trim()

        // If Live ID wasn't saved yet, probe Xbox IP first in case it's already awake
        if (cleanLiveId.isEmpty() && cleanIp.isNotEmpty()) {
            val direct = queryXboxDirect(cleanIp, context)
            if (direct != null) {
                return@withContext Result.success(
                    XboxWakeOutcome(
                        confirmedAwake = true,
                        summary = "${direct.name} is already awake",
                        detectedLiveId = direct.liveId
                    )
                )
            }
        }

        if (cleanLiveId.isEmpty() && cleanMac.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException(
                    "Xbox Live Device ID missing — tap Test in Devices while Xbox is awake (or enter its 16-char Live ID)"
                )
            )
        }

        val multicastLock = acquireMulticastLock(context, "LivingPodXboxWake")
        try {
            val wifiNetwork = findActiveWifiNetwork(context)
            var confirmedAwake = false
            var detectedLiveId = cleanLiveId
            var usedPowerOn = false
            var usedWol = false

            if (cleanLiveId.isNotEmpty()) {
                usedPowerOn = true
                val powerPacket = XboxSmartGlassProtocol.buildPowerOnPacket(cleanLiveId)
                val targets = buildList {
                    if (cleanIp.isNotEmpty()) {
                        runCatching { add(InetAddress.getByName(cleanIp)) }
                    }
                    addAll(collectBroadcastAddresses())
                }.distinct()

                createWifiBoundSocket(wifiNetwork).use { socket ->
                    socket.broadcast = true
                    socket.soTimeout = 300
                    val recvBuf = ByteArray(2048)

                    // Stage 1: Prime sleeping console NIC with 2× DiscoveryRequest pings
                    repeat(2) {
                        for (target in targets) {
                            runCatching {
                                socket.send(
                                    DatagramPacket(
                                        XboxSmartGlassProtocol.DISCOVERY_REQUEST,
                                        XboxSmartGlassProtocol.DISCOVERY_REQUEST.size,
                                        target,
                                        SMARTGLASS_PORT
                                    )
                                )
                            }
                        }
                        delay(100)
                    }

                    // Stage 2: Send 8× Power-On (0xDD02) packets spaced ~320ms apart + listen for 0xDD01
                    for (attempt in 0 until 8) {
                        for (target in targets) {
                            runCatching {
                                socket.send(
                                    DatagramPacket(powerPacket, powerPacket.size, target, SMARTGLASS_PORT)
                                )
                            }
                        }

                        // Interleave Discovery ping every 2nd burst to detect console waking up
                        if (attempt >= 1 && attempt % 2 == 1) {
                            for (target in targets) {
                                runCatching {
                                    socket.send(
                                        DatagramPacket(
                                            XboxSmartGlassProtocol.DISCOVERY_REQUEST,
                                            XboxSmartGlassProtocol.DISCOVERY_REQUEST.size,
                                            target,
                                            SMARTGLASS_PORT
                                        )
                                    )
                                }
                            }
                        }

                        val reply = DatagramPacket(recvBuf, recvBuf.size)
                        val gotReply = runCatching { socket.receive(reply); true }.getOrDefault(false)
                        if (gotReply) {
                            val parsed = XboxSmartGlassProtocol.parseDiscoveryResponse(
                                reply.address?.hostAddress.orEmpty(),
                                recvBuf.copyOf(reply.length)
                            )
                            if (parsed != null) {
                                confirmedAwake = true
                                if (parsed.liveId.isNotBlank()) detectedLiveId = parsed.liveId
                                break
                            }
                        } else {
                            delay(60)
                        }
                    }

                    // Stage 3: Final confirmation ping window (up to 1.5s) if still booting up
                    if (!confirmedAwake) {
                        for (probe in 0 until 3) {
                            for (target in targets) {
                                runCatching {
                                    socket.send(
                                        DatagramPacket(
                                            XboxSmartGlassProtocol.DISCOVERY_REQUEST,
                                            XboxSmartGlassProtocol.DISCOVERY_REQUEST.size,
                                            target,
                                            SMARTGLASS_PORT
                                        )
                                    )
                                }
                            }
                            socket.soTimeout = 450
                            val reply = DatagramPacket(recvBuf, recvBuf.size)
                            val gotReply = runCatching { socket.receive(reply); true }.getOrDefault(false)
                            if (gotReply) {
                                val parsed = XboxSmartGlassProtocol.parseDiscoveryResponse(
                                    reply.address?.hostAddress.orEmpty(),
                                    recvBuf.copyOf(reply.length)
                                )
                                if (parsed != null) {
                                    confirmedAwake = true
                                    if (parsed.liveId.isNotBlank()) detectedLiveId = parsed.liveId
                                    break
                                }
                            }
                        }
                    }
                }
            }

            if (cleanMac.isNotEmpty()) {
                usedWol = sendWakeOnLanInternal(wifiNetwork, cleanMac)
            }

            val summary = when {
                confirmedAwake -> "Xbox woke up!"
                usedPowerOn && usedWol -> "Sent Xbox Power-On + WoL — waiting for console (check Sleep & Remote features)"
                usedPowerOn -> "Sent Power-On to Live ID ${cleanLiveId.take(6)}… — no reply yet (ensure Xbox Power is set to Sleep)"
                usedWol -> "Sent Wake-on-LAN packet — waiting for console"
                else -> "Wake signal sent"
            }

            Result.success(
                XboxWakeOutcome(
                    confirmedAwake = confirmedAwake,
                    summary = summary,
                    detectedLiveId = detectedLiveId
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            releaseMulticastLock(multicastLock)
        }
    }

    /**
     * Turns off ONLY the Xbox console via direct SmartGlass v2 PowerOff (0x0039) on UDP:5050.
     * Never touches the Roku TV.
     */
    suspend fun powerOffXboxDirect(
        ip: String,
        liveId: String,
        userHash: String = "",
        xstsToken: String = ""
    ): XboxDirectResult =
        withContext(Dispatchers.IO) {
            XboxSmartGlassProtocol.sendDirectPowerOff(ip, liveId, userHash, xstsToken)
        }

    suspend fun sendGamepadButton(
        ip: String,
        buttonMask: Int,
        label: String,
        userHash: String = "",
        xstsToken: String = ""
    ): XboxDirectResult =
        withContext(Dispatchers.IO) {
            XboxSmartGlassProtocol.sendDirectGamepadButton(ip, buttonMask, label, userHash, xstsToken)
        }

    suspend fun sendMediaCommand(
        ip: String,
        commandId: Int,
        label: String,
        userHash: String = "",
        xstsToken: String = ""
    ): XboxDirectResult =
        withContext(Dispatchers.IO) {
            XboxSmartGlassProtocol.sendDirectMediaCommand(ip, commandId, label, userHash, xstsToken)
        }

    private fun sendWakeOnLanInternal(wifiNetwork: Network?, mac: String): Boolean {
        val hexParts = mac.split(":", "-", " ").filter { it.length == 2 }
        if (hexParts.size != 6) return false
        val macBytes = ByteArray(6) { idx -> hexParts[idx].toInt(16).toByte() }
        val magic = ByteArray(6 + 16 * 6)
        for (i in 0 until 6) magic[i] = 0xFF.toByte()
        for (i in 0 until 16) {
            System.arraycopy(macBytes, 0, magic, 6 + i * 6, 6)
        }

        return runCatching {
            createWifiBoundSocket(wifiNetwork).use { socket ->
                socket.broadcast = true
                for (addr in collectBroadcastAddresses()) {
                    runCatching { socket.send(DatagramPacket(magic, magic.size, addr, WOL_PORT_PRIMARY)) }
                    runCatching { socket.send(DatagramPacket(magic, magic.size, addr, WOL_PORT_ALT)) }
                }
            }
            true
        }.getOrDefault(false)
    }

    private fun acquireMulticastLock(context: Context, tag: String): WifiManager.MulticastLock? {
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        return wifiManager?.createMulticastLock(tag)?.apply {
            setReferenceCounted(true)
            runCatching { acquire() }
        }
    }

    private fun releaseMulticastLock(lock: WifiManager.MulticastLock?) {
        if (lock?.isHeld == true) {
            runCatching { lock.release() }
        }
    }

    private fun findActiveWifiNetwork(context: Context): Network? {
        return runCatching {
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return null
            val active = cm.activeNetwork
            if (active != null) {
                val caps = cm.getNetworkCapabilities(active)
                if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
                    return active
                }
            }
            @Suppress("DEPRECATION")
            cm.allNetworks.firstOrNull { net ->
                cm.getNetworkCapabilities(net)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            }
        }.getOrNull()
    }

    private fun createWifiBoundSocket(wifiNetwork: Network?): DatagramSocket {
        val socket = DatagramSocket()
        if (wifiNetwork != null) {
            runCatching { wifiNetwork.bindSocket(socket) }
        }
        return socket
    }

    private fun collectBroadcastAddresses(): List<InetAddress> {
        val result = LinkedHashSet<InetAddress>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                for (addr in iface.interfaceAddresses) {
                    val broadcast = addr.broadcast
                    if (broadcast is Inet4Address) {
                        result.add(broadcast)
                    }
                }
            }
        }
        runCatching { result.add(InetAddress.getByName("255.255.255.255")) }
        return result.toList()
    }
}
