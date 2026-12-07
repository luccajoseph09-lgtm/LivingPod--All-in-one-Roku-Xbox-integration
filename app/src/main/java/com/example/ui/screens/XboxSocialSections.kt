package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ClipDownloadState
import com.example.data.LivingPodUiState
import com.example.data.XboxFriend
import com.example.data.XboxGameClip
import com.example.ui.components.LocalFloatingNavBottomClearance
import com.example.ui.components.formatClipDuration
import com.example.ui.components.hubGlassBorder
import com.example.ui.components.hubGlassCardColor
import com.example.ui.components.hubTintedContainerBrush
import com.example.ui.theme.LocalIsMaterialYou

@Composable
fun XboxLinkAccountCard(
    isLoading: Boolean,
    errorText: String?,
    onLinkXboxAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMaterialYou = LocalIsMaterialYou.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxSize()
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = Color.Transparent,
            border = hubGlassBorder(MaterialTheme.colorScheme.secondary),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("xbox_link_account_card")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(hubTintedContainerBrush(MaterialTheme.colorScheme.secondaryContainer))
                    .padding(20.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = null,
                            tint = if (isMaterialYou) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Text(
                        text = stringResource(R.string.xbox_live_link_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (isMaterialYou) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = stringResource(R.string.xbox_live_link_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isMaterialYou) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!errorText.isNullOrBlank()) {
                        Text(
                            text = errorText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = onLinkXboxAccount,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("xbox_live_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.SportsEsports,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.xbox_live_sign_in))
                    }
                }
            }
        }
    }
}

@Composable
fun XboxFriendsSection(
    uiState: LivingPodUiState,
    isWide: Boolean,
    onLinkXboxAccount: () -> Unit,
    onRefreshXboxLive: () -> Unit,
    onUnlinkXboxAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!uiState.xboxLiveLinked) {
        XboxLinkAccountCard(
            isLoading = uiState.isLoadingXboxLive,
            errorText = uiState.xboxLiveError,
            onLinkXboxAccount = onLinkXboxAccount,
            modifier = modifier
        )
        return
    }

    var onlineOnly by rememberSaveable { mutableStateOf(false) }
    val onlineCount = uiState.xboxFriends.count { it.isOnline }
    val displayedFriends = if (onlineOnly) {
        uiState.xboxFriends.filter { it.isOnline }
    } else {
        uiState.xboxFriends
    }
    val bottomClearance = LocalFloatingNavBottomClearance.current

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxSize()
    ) {
        XboxAccountStatusBar(
            uiState = uiState,
            subtitle = "$onlineCount Online • ${uiState.xboxFriends.size} Friends",
            onRefresh = onRefreshXboxLive,
            onUnlink = onUnlinkXboxAccount
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = !onlineOnly,
                onClick = { onlineOnly = false },
                label = { Text("All (${uiState.xboxFriends.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier.testTag("friends_filter_all")
            )
            FilterChip(
                selected = onlineOnly,
                onClick = { onlineOnly = true },
                label = { Text("Online ($onlineCount)") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier.testTag("friends_filter_online")
            )
        }

        if (uiState.isLoadingXboxLive && uiState.xboxFriends.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
            }
        } else if (displayedFriends.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = hubGlassCardColor(),
                    border = hubGlassBorder()
                ) {
                    Text(
                        text = if (onlineOnly) {
                            stringResource(R.string.xbox_friends_online_none)
                        } else {
                            stringResource(R.string.xbox_friends_empty)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (isWide) 2 else 1),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = bottomClearance + 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("xbox_friends_grid")
            ) {
                items(displayedFriends, key = { it.xuid }) { friend ->
                    XboxFriendRowCard(friend = friend)
                }
            }
        }
    }
}

@Composable
private fun XboxFriendRowCard(friend: XboxFriend) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = hubGlassCardColor(),
        border = hubGlassBorder(if (friend.isOnline) MaterialTheme.colorScheme.secondary else null),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("xbox_friend_${friend.xuid}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(modifier = Modifier.size(44.dp)) {
                if (friend.gamerpicUrl.isNotBlank()) {
                    AsyncImage(
                        model = friend.gamerpicUrl,
                        contentDescription = friend.gamertag,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Group,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                // Presence dot
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(
                            if (friend.isOnline) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.outline
                        )
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = friend.gamertag,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = friend.presenceText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (friend.isOnline) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = if (friend.isOnline) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
            ) {
                Text(
                    text = if (friend.isOnline) "Online" else "Offline",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (friend.isOnline) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun XboxGameClipsSection(
    uiState: LivingPodUiState,
    isWide: Boolean,
    onLinkXboxAccount: () -> Unit,
    onRefreshXboxLive: () -> Unit,
    onUnlinkXboxAccount: () -> Unit,
    onSelectClip: (XboxGameClip) -> Unit,
    onDownloadClip: (XboxGameClip) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (!uiState.xboxLiveLinked) {
        XboxLinkAccountCard(
            isLoading = uiState.isLoadingXboxLive,
            errorText = uiState.xboxLiveError,
            onLinkXboxAccount = onLinkXboxAccount,
            modifier = modifier
        )
        return
    }

    val bottomClearance = LocalFloatingNavBottomClearance.current

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxSize()
    ) {
        XboxAccountStatusBar(
            uiState = uiState,
            subtitle = "${uiState.xboxGameClips.size} Clips • ${stringResource(R.string.xbox_clip_folder_label)}",
            onRefresh = onRefreshXboxLive,
            onUnlink = onUnlinkXboxAccount
        )

        if (uiState.isLoadingXboxLive && uiState.xboxGameClips.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
            }
        } else if (uiState.xboxGameClips.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = hubGlassCardColor(),
                    border = hubGlassBorder()
                ) {
                    Text(
                        text = stringResource(R.string.xbox_clips_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (isWide) 3 else 2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = bottomClearance + 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("xbox_clips_grid")
            ) {
                items(uiState.xboxGameClips, key = { it.id }) { clip ->
                    XboxClipGridCard(
                        clip = clip,
                        downloadState = uiState.clipDownloads[clip.id],
                        onClick = { onSelectClip(clip) },
                        onDownload = { onDownloadClip(clip) }
                    )
                }
            }
        }
    }
}

@Composable
private fun XboxClipGridCard(
    clip: XboxGameClip,
    downloadState: ClipDownloadState?,
    onClick: () -> Unit,
    onDownload: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = hubGlassCardColor(),
        border = hubGlassBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("xbox_clip_${clip.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                if (clip.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = clip.thumbnailUrl,
                        contentDescription = clip.titleName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.VideoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .size(30.dp)
                            .align(Alignment.Center)
                    )
                }

                // Play button badge
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .align(Alignment.Center)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.62f))
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play ${clip.titleName} clip",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Duration badge
                if (clip.durationSeconds > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = formatClipDuration(clip.durationSeconds),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = clip.titleName,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            downloadState?.isDownloading == true -> "Downloading ${(downloadState.progress * 100).toInt()}%"
                            downloadState?.isCompleted == true -> stringResource(R.string.xbox_clip_saved)
                            else -> clip.clipName.ifBlank {
                                if (clip.views > 0) "${clip.views} views" else "Xbox Capture"
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            downloadState?.isCompleted == true -> MaterialTheme.colorScheme.secondary
                            downloadState?.isDownloading == true -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onDownload,
                    enabled = downloadState?.isDownloading != true && clip.videoUrl.isNotBlank(),
                    modifier = Modifier.testTag("xbox_clip_download_${clip.id}")
                ) {
                    when {
                        downloadState?.isDownloading == true -> {
                            CircularProgressIndicator(
                                progress = { downloadState.progress.coerceIn(0.05f, 1f) },
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        downloadState?.isCompleted == true -> {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = stringResource(R.string.xbox_clip_saved),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = stringResource(R.string.cd_download_clip),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun XboxAccountStatusBar(
    uiState: LivingPodUiState,
    subtitle: String,
    onRefresh: () -> Unit,
    onUnlink: () -> Unit
) {
    val profile = uiState.xboxLiveProfile
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = hubGlassCardColor(),
        border = hubGlassBorder(MaterialTheme.colorScheme.secondary),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (!profile?.gamerpicUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = profile.gamerpicUrl,
                        contentDescription = profile.gamertag,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = profile?.gamertag ?: "Xbox Account",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("xbox_live_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh Xbox Live",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onUnlink,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("xbox_live_unlink_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.xbox_live_sign_out))
                }
            }
        }
    }
}

/**
 * Compact Friends Online / Link Xbox Account strip that fills the Hub left-pane middle slot cleanly.
 */
@Composable
fun HubXboxFriendsStrip(
    uiState: LivingPodUiState,
    compact: Boolean,
    onOpenFriends: () -> Unit,
    onLinkXboxAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val onlineFriends = uiState.xboxFriends.filter { it.isOnline }

    Surface(
        onClick = if (uiState.xboxLiveLinked) onOpenFriends else onLinkXboxAccount,
        shape = RoundedCornerShape(18.dp),
        color = hubGlassCardColor(),
        border = hubGlassBorder(if (onlineFriends.isNotEmpty()) MaterialTheme.colorScheme.secondary else null),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("hub_xbox_friends_strip")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (compact) 30.dp else 38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Group,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(if (compact) 17.dp else 20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    if (uiState.xboxLiveLinked) {
                        val headline = if (onlineFriends.isNotEmpty()) {
                            "${onlineFriends.size} Xbox ${if (onlineFriends.size == 1) "Friend" else "Friends"} Online"
                        } else {
                            stringResource(R.string.xbox_friends_online_none)
                        }
                        val detail = if (onlineFriends.isNotEmpty()) {
                            onlineFriends.take(3).joinToString(", ") { it.gamertag }
                        } else {
                            "Tap to view friends & clips"
                        }
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (onlineFriends.isNotEmpty()) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "Xbox Friends & Clips",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tap to link Xbox account",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (onlineFriends.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                    onlineFriends.take(3).forEach { friend ->
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                        ) {
                            if (friend.gamerpicUrl.isNotBlank()) {
                                AsyncImage(
                                    model = friend.gamerpicUrl,
                                    contentDescription = friend.gamertag,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
