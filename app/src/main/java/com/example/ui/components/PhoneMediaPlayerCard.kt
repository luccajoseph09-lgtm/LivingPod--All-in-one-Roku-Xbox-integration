package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PhoneMediaState
import com.example.ui.theme.DisplayDpiClassifier
import com.example.ui.theme.LocalIsMaterialYou
import com.example.ui.theme.LocalLayoutMetrics

@Composable
fun PhoneMediaPlayerCard(
    mediaState: PhoneMediaState,
    compact: Boolean,
    selectedAppCount: Int = 0,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onOpenMusicApp: () -> Unit,
    onSelectMediaApps: (() -> Unit)? = null,
    onOpenWidgets: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isMaterialYou = LocalIsMaterialYou.current
    val metrics = LocalLayoutMetrics.current
    val outputIcon = when {
        mediaState.outputLabel.contains("Bluetooth", ignoreCase = true) -> Icons.Default.BluetoothAudio
        mediaState.outputLabel.contains("Wired", ignoreCase = true) ||
            mediaState.outputLabel.contains("USB", ignoreCase = true) -> Icons.Default.Headphones
        else -> Icons.Default.Speaker
    }

    val hasTrackTitle = mediaState.trackTitle.isNotBlank()
    val displayAppName = mediaState.appName.trim()
    val displayTitle = when {
        hasTrackTitle -> mediaState.trackTitle
        mediaState.isPlaying && displayAppName.isNotBlank() -> "Playing in $displayAppName"
        mediaState.isPlaying -> stringResource(R.string.media_playing_now)
        displayAppName.isNotBlank() -> displayAppName
        else -> stringResource(R.string.media_phone_music)
    }
    val displaySubtitle = buildString {
        if (mediaState.artistName.isNotBlank()) {
            append(mediaState.artistName)
        } else if (hasTrackTitle && displayAppName.isNotBlank()) {
            append(displayAppName)
        } else if (selectedAppCount > 0) {
            append("$selectedAppCount ${if (selectedAppCount == 1) "app" else "apps"} selected")
        }
        if (isNotEmpty()) append(" • ")
        append(mediaState.outputLabel)
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = hubGlassCardColor(),
        border = hubGlassBorder(if (mediaState.isPlaying) MaterialTheme.colorScheme.primary else null),
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassLensOverlay(24.dp)
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("phone_media_player_card")
    ) {
        if (compact) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                val tightWidth = maxWidth < 340.dp
                val artSize = if (tightWidth) 42.dp else 48.dp
                val transportBtnSize = DisplayDpiClassifier.computeContainerCircleButtonSize(
                    availableWidth = (maxWidth * 0.40f).coerceAtLeast(126.dp),
                    buttonCount = 3,
                    gap = 5.dp,
                    preferredSize = metrics.compactCircleButtonSize,
                    minSize = 38.dp
                )
                val playBtnSize = (transportBtnSize + 2.dp).coerceAtMost(50.dp)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (tightWidth) 8.dp else 10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AlbumArtThumbnail(
                        mediaState = mediaState,
                        size = artSize,
                        onClick = onOpenMusicApp
                    )

                    // Song title + App badge / Select Apps chip + Artist/Output + compact volume bar
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("phone_media_track_title")
                            )

                            if (onSelectMediaApps != null) {
                                MusicAppBadge(
                                    appName = if (selectedAppCount > 0) {
                                        displayAppName.ifBlank { "$selectedAppCount Apps" }
                                    } else {
                                        displayAppName.ifBlank { "Apps" }
                                    },
                                    onClick = onSelectMediaApps,
                                    testTag = "phone_media_select_apps"
                                )
                            } else if (displayAppName.isNotBlank()) {
                                MusicAppBadge(
                                    appName = displayAppName,
                                    onClick = onOpenMusicApp
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = outputIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = displaySubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("phone_media_track_subtitle")
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = stringResource(R.string.cd_phone_volume),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Slider(
                                value = mediaState.volumeLevel.toFloat(),
                                onValueChange = { onVolumeChange(it.toInt()) },
                                valueRange = 0f..mediaState.maxVolume.coerceAtLeast(1).toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(22.dp)
                                    .testTag("phone_media_volume_slider")
                            )
                        }
                    }

                    // DPI-scaled centered transport buttons
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RemoteCircleButton(
                            icon = Icons.Default.SkipPrevious,
                            contentDescription = stringResource(R.string.cd_media_previous),
                            size = transportBtnSize,
                            onClick = onPrevious,
                            testTag = "phone_media_prev"
                        )
                        RemoteCircleButton(
                            icon = if (mediaState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = stringResource(R.string.cd_media_play_pause),
                            tint = if (isMaterialYou) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary,
                            containerColor = if (isMaterialYou) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary,
                            borderColor = MaterialTheme.colorScheme.primary,
                            size = playBtnSize,
                            onClick = onPlayPause,
                            testTag = "phone_media_play_pause"
                        )
                        RemoteCircleButton(
                            icon = Icons.Default.SkipNext,
                            contentDescription = stringResource(R.string.cd_media_next),
                            size = transportBtnSize,
                            onClick = onNext,
                            testTag = "phone_media_next"
                        )
                    }
                }
            }
        } else {
            // Portrait full-width Music Player Card with spacious DPI-aware padding
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(metrics.cardPadding)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        AlbumArtThumbnail(
                            mediaState = mediaState,
                            size = 58.dp,
                            onClick = onOpenMusicApp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (displayAppName.isNotBlank()) {
                                MusicAppBadge(
                                    appName = displayAppName,
                                    onClick = onOpenMusicApp
                                )
                            }
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("phone_media_track_title")
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = outputIcon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = displaySubtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("phone_media_track_subtitle")
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onSelectMediaApps != null) {
                            IconButton(
                                onClick = onSelectMediaApps,
                                modifier = Modifier.testTag("phone_media_select_apps")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LibraryMusic,
                                    contentDescription = stringResource(R.string.media_apps_picker_title),
                                    tint = if (selectedAppCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (onOpenWidgets != null) {
                            IconButton(
                                onClick = onOpenWidgets,
                                modifier = Modifier.testTag("phone_media_pin_widget")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Widgets,
                                    contentDescription = stringResource(R.string.media_pin_widget),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenMusicApp,
                            modifier = Modifier.testTag("phone_media_open_app")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = stringResource(R.string.media_open_app),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RemoteCircleButton(
                        icon = Icons.Default.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_media_previous),
                        label = "Prev",
                        onClick = onPrevious,
                        testTag = "phone_media_prev"
                    )
                    RemoteCircleButton(
                        icon = if (mediaState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.cd_media_play_pause),
                        label = if (mediaState.isPlaying) "Pause" else "Play",
                        tint = if (isMaterialYou) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary,
                        containerColor = if (isMaterialYou) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary,
                        borderColor = MaterialTheme.colorScheme.primary,
                        size = 58.dp,
                        onClick = onPlayPause,
                        testTag = "phone_media_play_pause"
                    )
                    RemoteCircleButton(
                        icon = Icons.Default.SkipNext,
                        contentDescription = stringResource(R.string.cd_media_next),
                        label = "Next",
                        onClick = onNext,
                        testTag = "phone_media_next"
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = stringResource(R.string.cd_phone_volume),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Slider(
                        value = mediaState.volumeLevel.toFloat(),
                        onValueChange = { onVolumeChange(it.toInt()) },
                        valueRange = 0f..mediaState.maxVolume.coerceAtLeast(1).toFloat(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("phone_media_volume_slider")
                    )
                    val pct = ((mediaState.volumeLevel * 100f) / mediaState.maxVolume.coerceAtLeast(1)).toInt()
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumArtThumbnail(
    mediaState: PhoneMediaState,
    size: Dp,
    onClick: () -> Unit
) {
    val imageBitmap = remember(mediaState.albumArtBitmap) {
        mediaState.albumArtBitmap?.asImageBitmap()
    }
    val corner = if (size >= 52.dp) 14.dp else 11.dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onClick)
            .testTag("phone_media_album_art")
    ) {
        when {
            imageBitmap != null -> {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = mediaState.trackTitle.ifBlank { stringResource(R.string.cd_album_art) },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            mediaState.albumArtUri.isNotBlank() -> {
                AsyncImage(
                    model = mediaState.albumArtUri,
                    contentDescription = mediaState.trackTitle.ifBlank { stringResource(R.string.cd_album_art) },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            mediaState.isPlaying -> {
                AnimatedEqBars(tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            else -> {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = stringResource(R.string.cd_album_art),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(if (size >= 52.dp) 26.dp else 22.dp)
                )
            }
        }

        // Subtle live EQ corner indicator over album artwork while playing
        if (mediaState.isPlaying && (imageBitmap != null || mediaState.albumArtUri.isNotBlank())) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(3.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f))
            ) {
                AnimatedEqBars(tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun MusicAppBadge(
    appName: String,
    onClick: () -> Unit,
    testTag: String = "phone_media_app_badge"
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f),
        modifier = Modifier.testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = appName,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AnimatedEqBars(tint: Color) {
    val infinite = rememberInfiniteTransition(label = "music_eq")
    val bar1 by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq1"
    )
    val bar2 by infinite.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq2"
    )
    val bar3 by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(480, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq3"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(12.dp)
    ) {
        Box(
            modifier = Modifier
                .width(2.5.dp)
                .height((12f * bar1).dp)
                .clip(RoundedCornerShape(2.dp))
                .background(tint)
        )
        Box(
            modifier = Modifier
                .width(2.5.dp)
                .height((12f * bar2).dp)
                .clip(RoundedCornerShape(2.dp))
                .background(tint)
        )
        Box(
            modifier = Modifier
                .width(2.5.dp)
                .height((12f * bar3).dp)
                .clip(RoundedCornerShape(2.dp))
                .background(tint)
        )
    }
}
