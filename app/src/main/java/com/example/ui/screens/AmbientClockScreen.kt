package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LivingPodUiState
import com.example.ui.components.AmbientBackdrop
import com.example.ui.components.BatteryStatusPill
import com.example.ui.components.RemoteCircleButton
import com.example.ui.components.SmartDisplayClock
import com.example.ui.components.VoiceCommandPillButton

@Composable
fun AmbientClockScreen(
    uiState: LivingPodUiState,
    onExitAmbient: () -> Unit,
    onVoiceClick: () -> Unit,
    onMuteClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onPlayXboxClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onExitAmbient
            )
            .testTag("ambient_clock_overlay")
    ) {
        AmbientBackdrop(dimAlpha = 0.54f)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = uiState.preferences.roomName.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                BatteryStatusPill(batteryState = uiState.batteryState)

                if (uiState.rokuOnline && uiState.rokuMediaState.activeAppName.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = uiState.rokuMediaState.activeAppName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                SmartDisplayClock(
                    use24Hour = uiState.preferences.use24HourClock,
                    clockFontSize = 92.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.hub_tap_to_wake),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                RemoteCircleButton(
                    icon = Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = stringResource(R.string.cd_volume_mute),
                    onClick = onMuteClick,
                    size = 50.dp,
                    testTag = "ambient_mute_button"
                )
                RemoteCircleButton(
                    icon = Icons.Default.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_pause),
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onPlayPauseClick,
                    size = 50.dp,
                    testTag = "ambient_play_button"
                )
                RemoteCircleButton(
                    icon = Icons.Default.SportsEsports,
                    contentDescription = stringResource(R.string.scene_play_xbox),
                    tint = MaterialTheme.colorScheme.secondary,
                    onClick = onPlayXboxClick,
                    size = 50.dp,
                    testTag = "ambient_xbox_button"
                )
                VoiceCommandPillButton(
                    isListening = uiState.isListeningVoice,
                    onClick = onVoiceClick
                )
            }
        }
    }
}
