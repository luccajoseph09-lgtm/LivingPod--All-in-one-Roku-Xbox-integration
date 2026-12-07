package com.example.network

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

data class XboxDiscoveryInfo(
    val ip: String,
    val name: String,
    val liveId: String,
    val uuid: String,
    val certificateBytes: ByteArray
)

sealed interface XboxDirectResult {
    data class Success(val detail: String) : XboxDirectResult
    data class Failure(val reason: String) : XboxDirectResult
}

/**
 * Pure Kotlin/JCA implementation of the Xbox One / Series X|S SmartGlass v2 UDP:5050 protocol:
 * - DiscoveryRequest (0xDD00) & DiscoveryResponse (0xDD01) binary + X.509 certificate parser
 * - PowerOn (0xDD02) packet builder
 * - ECDH (secp256r1) + Salted SHA-512 KDF + AES-128-CBC + HMAC-SHA256 ConnectRequest (0xCC00)
 * - Exact 26-byte SmartGlass Message (0xD00D) framing for LocalJoin (0x0003), PowerOff (0x0039),
 *   StartChannelRequest (0x001A), Gamepad (0x0026), and MediaCommand (0x0031).
 */
object XboxSmartGlassProtocol {

    const val SMARTGLASS_PORT = 5050
    const val MESSAGE_HEADER_SIZE = 26

    object MessageTypes {
        const val ACK = 0x0001
        const val GROUP = 0x0002
        const val LOCAL_JOIN = 0x0003
        const val START_CHANNEL_REQUEST = 0x001A
        const val START_CHANNEL_RESPONSE = 0x001B
        const val GAMEPAD = 0x0026
        const val MEDIA_COMMAND = 0x0031
        const val POWER_OFF = 0x0039
    }

    // Standard Xbox SmartGlass v2 Discovery Request (16 bytes)
    val DISCOVERY_REQUEST = byteArrayOf(
        0xDD.toByte(), 0x00, 0x00, 0x0A,
        0x00, 0x00, 0x00, 0x00,
        0x00, 0x00, 0x00, 0x04,
        0x00, 0x00, 0x00, 0x02
    )

    // SmartGlass v2 ECDH KDF salt prefix & suffix
    private val KDF_SALT_PREFIX = byteArrayOf(
        0xD6.toByte(), 0x37, 0xF1.toByte(), 0xAA.toByte(),
        0xE2.toByte(), 0xF0.toByte(), 0x41, 0x8C.toByte()
    )
    private val KDF_SALT_SUFFIX = byteArrayOf(
        0xA8.toByte(), 0xF8.toByte(), 0x1A, 0x57,
        0x4E, 0x22, 0x8A.toByte(), 0xB7.toByte()
    )

    // System Input channel UUID: fa20b8ca-66fb-46e0-adb6-0b978a59d35f
    private val CHANNEL_SYSTEM_INPUT_UUID = uuidToBytes(
        UUID.fromString("fa20b8ca-66fb-46e0-adb6-0b978a59d35f")
    )

    // System Media channel UUID: 48a9ca24-eb6d-4e12-8c43-d57469edd3cd
    private val CHANNEL_SYSTEM_MEDIA_UUID = uuidToBytes(
        UUID.fromString("48a9ca24-eb6d-4e12-8c43-d57469edd3cd")
    )

    // Xbox Gamepad button bitmasks (SmartGlass SystemInput)
    object GamepadButtons {
        const val CLEAR = 0x0000
        const val NEXUS = 0x0002 // Xbox Guide button
        const val MENU = 0x0004
        const val VIEW = 0x0008
        const val A = 0x0010
        const val B = 0x0020
        const val X = 0x0040
        const val Y = 0x0080
        const val DPAD_UP = 0x0100
        const val DPAD_DOWN = 0x0200
        const val DPAD_LEFT = 0x0400
        const val DPAD_RIGHT = 0x0800
    }

    // Xbox SystemMedia command IDs
    object MediaCommands {
        const val PLAY = 0x0002
        const val PAUSE = 0x0004
        const val PLAY_PAUSE = 0x0008
        const val STOP = 0x0010
        const val FAST_FORWARD = 0x0040
        const val REWIND = 0x0080
        const val NEXT_TRACK = 0x0100
        const val PREV_TRACK = 0x0200
        const val MENU = 0x1000
        const val VIEW = 0x2000
        const val BACK = 0x4000
    }

    /**
     * Builds the authentic Xbox One / Series X|S UDP:5050 Power-On packet (0xDD02).
     */
    fun buildPowerOnPacket(rawLiveId: String): ByteArray {
        val cleanLiveId = rawLiveId.replace("-", "").replace(" ", "").trim().uppercase()
        val liveIdBytes = cleanLiveId.toByteArray(Charsets.US_ASCII)
        val payload = ByteArrayOutputStream().apply {
            write(0x00)
            write(liveIdBytes.size and 0xFF)
            write(liveIdBytes)
            write(0x00)
        }.toByteArray()

        val header = ByteBuffer.allocate(6).order(ByteOrder.BIG_ENDIAN).apply {
            put(0xDD.toByte())
            put(0x02)
            putShort(payload.size.toShort())
            putShort(0x0000)
        }.array()

        return header + payload
    }

    /**
     * Builds the exact 26-byte SmartGlass v2 Message Header (0xD00D):
     *   0x00 (2B): Packet Type (0xD00D)
     *   0x02 (2B): Protected Payload Length (plaintext bytes before padding)
     *   0x04 (4B): Sequence Number
     *   0x08 (4B): Target Participant ID (0 = console)
     *   0x0C (4B): Source Participant ID (assigned by ConnectResponse)
     *   0x10 (2B): Flags = (version=2 << 14) | (needAck ? 0x2000 : 0) | (messageType & 0x0FFF)
     *   0x12 (8B): Channel ID (0 = Core)
     */
    fun buildMessageHeader(
        protectedPayloadLength: Int,
        sequenceNumber: Int,
        targetParticipantId: Int,
        sourceParticipantId: Int,
        messageType: Int,
        needsAck: Boolean,
        channelId: Long
    ): ByteArray {
        var flags = 0x8000 or (messageType and 0x0FFF)
        if (needsAck) flags = flags or 0x2000

        return ByteBuffer.allocate(MESSAGE_HEADER_SIZE).order(ByteOrder.BIG_ENDIAN).apply {
            put(0xD0.toByte())
            put(0x0D)
            putShort(protectedPayloadLength.toShort())
            putInt(sequenceNumber)
            putInt(targetParticipantId)
            putInt(sourceParticipantId)
            putShort(flags.toShort())
            putLong(channelId)
        }.array()
    }

    /**
     * Parses a SmartGlass DiscoveryResponse (0xDD01) binary packet, extracting the console name,
     * UUID, DER X.509 certificate, and exact Live Device ID from the certificate Subject CN.
     */
    fun parseDiscoveryResponse(ip: String, data: ByteArray): XboxDiscoveryInfo? {
        if (data.size < 14 || data[0] != 0xDD.toByte() || data[1] != 0x01.toByte()) return null

        return runCatching {
            val buf = ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN)
            buf.position(6) // skip 6-byte header (type:2, payloadLen:2, version:2)
            /* flags */ buf.int
            /* clientType */ buf.short

            val name = readLengthPrefixedString(buf)
            val uuid = readLengthPrefixedString(buf)
            /* lastError */ buf.int

            val certLen = buf.short.toInt() and 0xFFFF
            val certBytes = if (certLen > 0 && buf.remaining() >= certLen) {
                ByteArray(certLen).also { buf.get(it) }
            } else {
                ByteArray(0)
            }

            val certLiveId = extractLiveIdFromCertificate(certBytes)
            val fallbackAscii = String(data, Charsets.ISO_8859_1)
            val fdMatch = Regex("""FD[0-9A-Z]{14}""").find(fallbackAscii)?.value.orEmpty()
            val resolvedLiveId = certLiveId.ifBlank {
                fdMatch.ifBlank { Regex("""[A-F0-9]{16}""").find(fallbackAscii)?.value.orEmpty() }
            }

            XboxDiscoveryInfo(
                ip = ip,
                name = name.ifBlank { "Xbox ($ip)" },
                liveId = resolvedLiveId,
                uuid = uuid,
                certificateBytes = certBytes
            )
        }.getOrNull()
    }

    fun extractLiveIdFromCertificate(certBytes: ByteArray): String {
        if (certBytes.isEmpty()) return ""
        return runCatching {
            val cf = CertificateFactory.getInstance("X.509")
            val cert = cf.generateCertificate(ByteArrayInputStream(certBytes)) as X509Certificate
            val subject = cert.subjectX500Principal.name // e.g. "CN=FD00112233445566"
            Regex("""CN=([^,]+)""", RegexOption.IGNORE_CASE)
                .find(subject)
                ?.groupValues
                ?.getOrNull(1)
                ?.replace("\"", "")
                ?.trim()
                ?.uppercase()
                .orEmpty()
        }.getOrDefault("")
    }

    private fun readLengthPrefixedString(buf: ByteBuffer): String {
        if (buf.remaining() < 2) return ""
        val len = buf.short.toInt() and 0xFFFF
        if (len <= 0 || buf.remaining() < len) return ""
        val bytes = ByteArray(len)
        buf.get(bytes)
        // Consume trailing null terminator if present
        if (buf.hasRemaining() && buf.get(buf.position()) == 0.toByte()) {
            buf.get()
        }
        return String(bytes, Charsets.UTF_8).trimEnd('\u0000')
    }

    private data class CryptoSession(
        val aesKey: ByteArray,
        val ivKey: ByteArray,
        val hmacKey: ByteArray,
        val participantId: Int,
        var sequenceNumber: Int = 1
    )

    /**
     * Performs a direct SmartGlass v2 local session over UDP:5050 to send PowerOff (0x0039)
     * exclusively to the Xbox console (never touches Roku TV).
     */
    fun sendDirectPowerOff(
        ip: String,
        liveIdHint: String,
        userHash: String = "",
        xstsToken: String = ""
    ): XboxDirectResult {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) {
            return XboxDirectResult.Failure("Add your Xbox IP address in Devices first")
        }

        return runCatching {
            val addr = InetAddress.getByName(cleanIp)
            DatagramSocket().use { socket ->
                socket.soTimeout = 1600

                // 1. Discover Xbox directly to get its X.509 certificate & exact Live ID
                val discovery = queryDirectDiscovery(socket, addr)
                    ?: return XboxDirectResult.Failure(
                        "Xbox at $cleanIp didn't reply — console may already be off or on another Wi-Fi"
                    )

                val effectiveLiveId = discovery.liveId.ifBlank {
                    liveIdHint.replace("-", "").replace(" ", "").trim().uppercase()
                }
                if (effectiveLiveId.isBlank()) {
                    return XboxDirectResult.Failure("Missing Xbox Live Device ID — tap Test in Devices while Xbox is awake")
                }

                // 2. Establish encrypted SmartGlass v2 session (anonymous, or authenticated fallback if restricted)
                val session = openLocalSessionWithFallback(
                    socket = socket,
                    addr = addr,
                    certBytes = discovery.certificateBytes,
                    userHash = userHash,
                    xstsToken = xstsToken
                ).getOrElse { err ->
                    return XboxDirectResult.Failure(err.message ?: "Xbox declined local connection")
                }

                // 3. Send LocalJoin (0x0003) and wait briefly for console ACK/status
                val joinPacket = buildEncryptedMessagePacket(
                    session = session,
                    messageType = MessageTypes.LOCAL_JOIN,
                    needsAck = true,
                    channelId = 0L,
                    plainBody = buildLocalJoinPayload()
                )
                socket.send(DatagramPacket(joinPacket, joinPacket.size, addr, SMARTGLASS_PORT))
                awaitAnySmartGlassMessage(socket, attempts = 2)

                // 4. Send PowerOff (0x0039) targeting ONLY this Xbox Live ID on Core channel 0
                val powerOffBody = buildLengthPrefixedNullString(effectiveLiveId)
                val powerOffPacket = buildEncryptedMessagePacket(
                    session = session,
                    messageType = MessageTypes.POWER_OFF,
                    needsAck = true,
                    channelId = 0L,
                    plainBody = powerOffBody
                )
                socket.send(DatagramPacket(powerOffPacket, powerOffPacket.size, addr, SMARTGLASS_PORT))
                val acked = awaitAnySmartGlassMessage(socket, attempts = 2)
                if (!acked) {
                    // One clean retry with same sequence/packet in case of UDP packet loss
                    socket.send(DatagramPacket(powerOffPacket, powerOffPacket.size, addr, SMARTGLASS_PORT))
                    awaitAnySmartGlassMessage(socket, attempts = 1)
                }

                XboxDirectResult.Success("Powered off ${discovery.name}")
            }
        }.getOrElse { err ->
            XboxDirectResult.Failure("Xbox Power Off failed: ${err.message ?: "network error"}")
        }
    }

    /**
     * Sends a direct SmartGlass Gamepad button tap (press + release) over SystemInput channel
     * exclusively to the Xbox console.
     */
    fun sendDirectGamepadButton(
        ip: String,
        buttonMask: Int,
        label: String,
        userHash: String = "",
        xstsToken: String = ""
    ): XboxDirectResult {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) {
            return XboxDirectResult.Failure("Add your Xbox IP address in Devices first")
        }

        return runCatching {
            val addr = InetAddress.getByName(cleanIp)
            DatagramSocket().use { socket ->
                socket.soTimeout = 1400

                val discovery = queryDirectDiscovery(socket, addr)
                    ?: return XboxDirectResult.Failure("Xbox at $cleanIp is asleep or unreachable")

                val session = openLocalSessionWithFallback(
                    socket = socket,
                    addr = addr,
                    certBytes = discovery.certificateBytes,
                    userHash = userHash,
                    xstsToken = xstsToken
                ).getOrElse { err ->
                    return XboxDirectResult.Failure(err.message ?: "Xbox declined local control")
                }

                // LocalJoin
                val joinPkt = buildEncryptedMessagePacket(
                    session, MessageTypes.LOCAL_JOIN, true, 0L, buildLocalJoinPayload()
                )
                socket.send(DatagramPacket(joinPkt, joinPkt.size, addr, SMARTGLASS_PORT))
                awaitAnySmartGlassMessage(socket, attempts = 1)

                // Start SystemInput channel (0x001A)
                val channelReq = buildStartChannelRequest(requestId = 1, serviceUuid = CHANNEL_SYSTEM_INPUT_UUID)
                val startPkt = buildEncryptedMessagePacket(
                    session, MessageTypes.START_CHANNEL_REQUEST, true, 0L, channelReq
                )
                socket.send(DatagramPacket(startPkt, startPkt.size, addr, SMARTGLASS_PORT))

                // Read StartChannelResponse to discover assigned channelId (fallback 0x100000000)
                val inputChannelId = awaitAssignedChannelId(socket, session) ?: 0x0000000100000000L

                val ts = System.currentTimeMillis()
                // Press button
                val pressBody = buildGamepadPayload(ts, buttonMask)
                val pressPkt = buildEncryptedMessagePacket(
                    session, MessageTypes.GAMEPAD, false, inputChannelId, pressBody
                )
                socket.send(DatagramPacket(pressPkt, pressPkt.size, addr, SMARTGLASS_PORT))
                Thread.sleep(65)
                // Release button
                val releaseBody = buildGamepadPayload(ts + 65, GamepadButtons.CLEAR)
                val releasePkt = buildEncryptedMessagePacket(
                    session, MessageTypes.GAMEPAD, false, inputChannelId, releaseBody
                )
                socket.send(DatagramPacket(releasePkt, releasePkt.size, addr, SMARTGLASS_PORT))

                XboxDirectResult.Success("Xbox: $label")
            }
        }.getOrElse { err ->
            XboxDirectResult.Failure("Xbox control failed: ${err.message ?: "network error"}")
        }
    }

    /**
     * Sends a direct SmartGlass SystemMedia command (Play/Pause, Rewind, FastForward, Back, Menu)
     * exclusively to the Xbox console.
     */
    fun sendDirectMediaCommand(
        ip: String,
        commandId: Int,
        label: String,
        userHash: String = "",
        xstsToken: String = ""
    ): XboxDirectResult {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) {
            return XboxDirectResult.Failure("Add your Xbox IP address in Devices first")
        }

        return runCatching {
            val addr = InetAddress.getByName(cleanIp)
            DatagramSocket().use { socket ->
                socket.soTimeout = 1400

                val discovery = queryDirectDiscovery(socket, addr)
                    ?: return XboxDirectResult.Failure("Xbox at $cleanIp is asleep or unreachable")

                val session = openLocalSessionWithFallback(
                    socket = socket,
                    addr = addr,
                    certBytes = discovery.certificateBytes,
                    userHash = userHash,
                    xstsToken = xstsToken
                ).getOrElse { err ->
                    return XboxDirectResult.Failure(err.message ?: "Xbox declined local control")
                }

                val joinPkt = buildEncryptedMessagePacket(
                    session, MessageTypes.LOCAL_JOIN, true, 0L, buildLocalJoinPayload()
                )
                socket.send(DatagramPacket(joinPkt, joinPkt.size, addr, SMARTGLASS_PORT))
                awaitAnySmartGlassMessage(socket, attempts = 1)

                val channelReq = buildStartChannelRequest(requestId = 1, serviceUuid = CHANNEL_SYSTEM_MEDIA_UUID)
                val startPkt = buildEncryptedMessagePacket(
                    session, MessageTypes.START_CHANNEL_REQUEST, true, 0L, channelReq
                )
                socket.send(DatagramPacket(startPkt, startPkt.size, addr, SMARTGLASS_PORT))

                val mediaChannelId = awaitAssignedChannelId(socket, session) ?: 0x0000000100000000L

                val mediaBody = ByteBuffer.allocate(16).order(ByteOrder.BIG_ENDIAN).apply {
                    putLong(1L) // requestId
                    putInt(0) // titleId (0 = active media)
                    putInt(commandId)
                }.array()
                val mediaPkt = buildEncryptedMessagePacket(
                    session, MessageTypes.MEDIA_COMMAND, false, mediaChannelId, mediaBody
                )
                socket.send(DatagramPacket(mediaPkt, mediaPkt.size, addr, SMARTGLASS_PORT))

                XboxDirectResult.Success("Xbox: $label")
            }
        }.getOrElse { err ->
            XboxDirectResult.Failure("Xbox media command failed: ${err.message ?: "network error"}")
        }
    }

    private fun queryDirectDiscovery(socket: DatagramSocket, addr: InetAddress): XboxDiscoveryInfo? {
        repeat(2) {
            socket.send(DatagramPacket(DISCOVERY_REQUEST, DISCOVERY_REQUEST.size, addr, SMARTGLASS_PORT))
            val buf = ByteArray(2048)
            val reply = DatagramPacket(buf, buf.size)
            val received = runCatching { socket.receive(reply); true }.getOrDefault(false)
            if (received) {
                val parsed = parseDiscoveryResponse(addr.hostAddress.orEmpty(), buf.copyOf(reply.length))
                if (parsed != null) return parsed
            }
        }
        return null
    }

    private fun openLocalSessionWithFallback(
        socket: DatagramSocket,
        addr: InetAddress,
        certBytes: ByteArray,
        userHash: String,
        xstsToken: String
    ): Result<CryptoSession> {
        val anonAttempt = openLocalSession(socket, addr, certBytes, "", "")
        if (anonAttempt.isSuccess) return anonAttempt

        // If Xbox blocks anonymous guest connections ("Only from profiles signed in on this Xbox"),
        // retry using the linked Xbox Live userHash + XSTS JWT if available.
        if (userHash.isNotBlank() && xstsToken.isNotBlank()) {
            val authAttempt = openLocalSession(socket, addr, certBytes, userHash, xstsToken)
            if (authAttempt.isSuccess) return authAttempt
        }
        return anonAttempt
    }

    private fun openLocalSession(
        socket: DatagramSocket,
        addr: InetAddress,
        certBytes: ByteArray,
        userHash: String,
        xstsToken: String
    ): Result<CryptoSession> = runCatching {
        if (certBytes.isEmpty()) {
            throw IllegalStateException("Xbox did not provide a security certificate")
        }
        val cf = CertificateFactory.getInstance("X.509")
        val cert = cf.generateCertificate(ByteArrayInputStream(certBytes)) as X509Certificate
        val xboxPubKey = cert.publicKey as? ECPublicKey
            ?: throw IllegalStateException("Unsupported Xbox certificate key type")

        // Generate ephemeral secp256r1 client keypair
        val kpg = KeyPairGenerator.getInstance("EC")
        kpg.initialize(ECGenParameterSpec("secp256r1"), SecureRandom())
        val clientPair = kpg.generateKeyPair()
        val clientPub = clientPair.public as ECPublicKey

        // ECDH shared secret (fixed 32 bytes for secp256r1)
        val keyAgreement = KeyAgreement.getInstance("ECDH")
        keyAgreement.init(clientPair.private)
        keyAgreement.doPhase(xboxPubKey, true)
        val sharedSecret = keyAgreement.generateSecret()

        // Derive SmartGlass v2 keys via salted SHA-512
        val digest = MessageDigest.getInstance("SHA-512")
        digest.update(KDF_SALT_PREFIX)
        digest.update(sharedSecret)
        digest.update(KDF_SALT_SUFFIX)
        val derived = digest.digest()
        val aesKey = derived.copyOfRange(0, 16)
        val ivKey = derived.copyOfRange(16, 32)
        val hmacKey = derived.copyOfRange(32, 64)

        val sgUuid = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val rawPubKey = encodeRawEcPoint(clientPub) // 64 bytes (32B X + 32B Y)

        // Split long XSTS JWT into <= 800-byte fragments if authenticated, or send single packet if anonymous
        val jwtChunks = if (userHash.isNotBlank() && xstsToken.isNotBlank()) {
            xstsToken.chunked(800)
        } else {
            listOf("")
        }
        val groupEnd = jwtChunks.size

        for ((index, jwtPart) in jwtChunks.withIndex()) {
            val iv = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val userHashField = if (userHash.isNotBlank()) {
                buildLengthPrefixedNullString(userHash)
            } else {
                byteArrayOf(0x00, 0x00, 0x00)
            }
            val jwtField = if (jwtPart.isNotEmpty()) {
                buildLengthPrefixedNullString(jwtPart)
            } else {
                byteArrayOf(0x00, 0x00, 0x00)
            }

            val protectedPlain = ByteArrayOutputStream().apply {
                write(userHashField)
                write(jwtField)
                val tail = ByteBuffer.allocate(12).order(ByteOrder.BIG_ENDIAN).apply {
                    putInt(index) // connectRequestNum
                    putInt(0) // groupStart
                    putInt(groupEnd) // groupEnd
                }.array()
                write(tail)
            }.toByteArray()

            val encryptedProtected = aesCbcEncryptPkcs7(aesKey, iv, protectedPlain)

            val unprotected = ByteArrayOutputStream().apply {
                write(sgUuid)
                write(byteArrayOf(0x00, 0x00)) // pubKeyType = EC P-256
                write(rawPubKey)
                write(iv)
            }.toByteArray()

            val header = ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN).apply {
                put(0xCC.toByte())
                put(0x00)
                putShort(unprotected.size.toShort())
                putShort(protectedPlain.size.toShort())
                putShort(0x0002)
            }.array()

            val bodyWithoutMac = header + unprotected + encryptedProtected
            val mac = hmacSha256(hmacKey, bodyWithoutMac)
            val connectPacket = bodyWithoutMac + mac
            socket.send(DatagramPacket(connectPacket, connectPacket.size, addr, SMARTGLASS_PORT))
        }

        val respBuf = ByteArray(2048)
        val respPacket = DatagramPacket(respBuf, respBuf.size)
        socket.receive(respPacket)
        val resp = respBuf.copyOf(respPacket.length)

        if (resp.size < 8 + 16 + 32 || resp[0] != 0xCC.toByte() || resp[1] != 0x01.toByte()) {
            throw IllegalStateException("Unexpected reply from Xbox")
        }

        val respUnprotLen = ((resp[2].toInt() and 0xFF) shl 8) or (resp[3].toInt() and 0xFF)
        val respIv = resp.copyOfRange(8, 8 + minOf(16, respUnprotLen))
        val encStart = 8 + respUnprotLen
        val encEnd = resp.size - 32
        if (encEnd <= encStart) {
            throw IllegalStateException("Xbox returned an empty connection response")
        }

        val decrypted = aesCbcDecryptPkcs7(aesKey, respIv, resp.copyOfRange(encStart, encEnd))
        val decBuf = ByteBuffer.wrap(decrypted).order(ByteOrder.BIG_ENDIAN)
        val connectResult = decBuf.short.toInt() and 0xFFFF
        /* pairingState */ decBuf.short
        val participantId = decBuf.int

        if (connectResult != 0) {
            val detail = when (connectResult) {
                4 -> "Xbox blocked connection — on Xbox enable Remote features → Allow connections from any device (or sign in with Xbox)"
                1 -> "Xbox connection pending"
                else -> "Xbox declined local session (code $connectResult)"
            }
            throw IllegalStateException(detail)
        }

        CryptoSession(
            aesKey = aesKey,
            ivKey = ivKey,
            hmacKey = hmacKey,
            participantId = participantId
        )
    }

    private fun buildEncryptedMessagePacket(
        session: CryptoSession,
        messageType: Int,
        needsAck: Boolean,
        channelId: Long,
        plainBody: ByteArray
    ): ByteArray {
        val seq = session.sequenceNumber++
        val header = buildMessageHeader(
            protectedPayloadLength = plainBody.size,
            sequenceNumber = seq,
            targetParticipantId = 0,
            sourceParticipantId = session.participantId,
            messageType = messageType,
            needsAck = needsAck,
            channelId = channelId
        )

        val iv = aesEcbEncryptBlock(session.ivKey, header.copyOfRange(0, 16))
        val encrypted = aesCbcEncryptPkcs7(session.aesKey, iv, plainBody)
        val packetNoMac = header + encrypted
        val mac = hmacSha256(session.hmacKey, packetNoMac)
        return packetNoMac + mac
    }

    private fun awaitAnySmartGlassMessage(socket: DatagramSocket, attempts: Int): Boolean {
        repeat(attempts) {
            val buf = ByteArray(2048)
            val pkt = DatagramPacket(buf, buf.size)
            val ok = runCatching { socket.receive(pkt); true }.getOrDefault(false)
            if (ok && pkt.length >= MESSAGE_HEADER_SIZE &&
                buf[0] == 0xD0.toByte() && buf[1] == 0x0D.toByte()
            ) {
                return true
            }
        }
        return false
    }

    private fun awaitAssignedChannelId(socket: DatagramSocket, session: CryptoSession): Long? {
        repeat(4) {
            val buf = ByteArray(2048)
            val pkt = DatagramPacket(buf, buf.size)
            val ok = runCatching { socket.receive(pkt); true }.getOrDefault(false)
            if (!ok) return null
            val data = buf.copyOf(pkt.length)
            if (data.size >= MESSAGE_HEADER_SIZE + 16 + 32 &&
                data[0] == 0xD0.toByte() && data[1] == 0x0D.toByte()
            ) {
                // Flags sit at offset 0x10..0x11 in the 26-byte SmartGlass Message header
                val flags = ((data[16].toInt() and 0xFF) shl 8) or (data[17].toInt() and 0xFF)
                val msgType = flags and 0x0FFF
                if (msgType == MessageTypes.START_CHANNEL_RESPONSE) {
                    val iv = aesEcbEncryptBlock(session.ivKey, data.copyOfRange(0, 16))
                    val decrypted = runCatching {
                        aesCbcDecryptPkcs7(
                            session.aesKey,
                            iv,
                            data.copyOfRange(MESSAGE_HEADER_SIZE, data.size - 32)
                        )
                    }.getOrNull() ?: return null
                    if (decrypted.size >= 16) {
                        val b = ByteBuffer.wrap(decrypted).order(ByteOrder.BIG_ENDIAN)
                        /* channelRequestId */ b.int
                        val assignedChannelId = b.long
                        val result = b.int
                        if (result == 0) return assignedChannelId
                    }
                }
            }
        }
        return null
    }

    private fun buildLocalJoinPayload(): ByteArray {
        val nameBytes = buildLengthPrefixedNullString("LivingPod")
        return ByteBuffer.allocate(26 + nameBytes.size).order(ByteOrder.BIG_ENDIAN).apply {
            putShort(3) // Android
            putShort(1080)
            putShort(1920)
            putShort(420)
            putShort(420)
            putLong(-1L) // all capabilities
            putInt(15)
            putInt(14)
            putInt(0)
            put(nameBytes)
        }.array()
    }

    private fun buildStartChannelRequest(requestId: Int, serviceUuid: ByteArray): ByteArray {
        return ByteBuffer.allocate(4 + 4 + 16 + 4 + 4).order(ByteOrder.BIG_ENDIAN).apply {
            putInt(requestId)
            putInt(0) // titleId = 0 for system channels
            put(serviceUuid)
            putInt(0) // activityId
            putInt(0) // flags
        }.array()
    }

    private fun buildGamepadPayload(timestamp: Long, buttons: Int): ByteArray {
        return ByteBuffer.allocate(34).order(ByteOrder.BIG_ENDIAN).apply {
            putLong(timestamp)
            putShort(buttons.toShort())
            putFloat(0f) // leftTrigger
            putFloat(0f) // rightTrigger
            putFloat(0f) // leftThumbstickX
            putFloat(0f) // leftThumbstickY
            putFloat(0f) // rightThumbstickX
            putFloat(0f) // rightThumbstickY
        }.array()
    }

    fun buildLengthPrefixedNullString(value: String): ByteArray {
        val bytes = value.toByteArray(Charsets.UTF_8)
        return ByteBuffer.allocate(2 + bytes.size + 1).order(ByteOrder.BIG_ENDIAN).apply {
            putShort(bytes.size.toShort())
            put(bytes)
            put(0x00)
        }.array()
    }

    private fun encodeRawEcPoint(pubKey: ECPublicKey): ByteArray {
        val x = toFixed32Bytes(pubKey.w.affineX)
        val y = toFixed32Bytes(pubKey.w.affineY)
        return x + y
    }

    private fun toFixed32Bytes(value: BigInteger): ByteArray {
        val raw = value.toByteArray()
        return when {
            raw.size == 32 -> raw
            raw.size > 32 -> raw.copyOfRange(raw.size - 32, raw.size)
            else -> ByteArray(32 - raw.size) + raw
        }
    }

    private fun aesEcbEncryptBlock(key: ByteArray, block16: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/ECB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"))
        return cipher.doFinal(block16)
    }

    private fun aesCbcEncryptPkcs7(key: ByteArray, iv: ByteArray, plain: ByteArray): ByteArray {
        val padLen = 16 - (plain.size % 16)
        val padded = plain + ByteArray(padLen) { padLen.toByte() }
        val cipher = Cipher.getInstance("AES/CBC/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        return cipher.doFinal(padded)
    }

    private fun aesCbcDecryptPkcs7(key: ByteArray, iv: ByteArray, cipherText: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/CBC/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        val padded = cipher.doFinal(cipherText)
        if (padded.isEmpty()) return padded
        val padLen = padded.last().toInt() and 0xFF
        return if (padLen in 1..16 && padLen <= padded.size) {
            padded.copyOfRange(0, padded.size - padLen)
        } else {
            padded
        }
    }

    private fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }

    private fun uuidToBytes(uuid: UUID): ByteArray {
        return ByteBuffer.allocate(16).order(ByteOrder.BIG_ENDIAN).apply {
            putLong(uuid.mostSignificantBits)
            putLong(uuid.leastSignificantBits)
        }.array()
    }
}
