package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Battery2Bar
import androidx.compose.material.icons.filled.Battery4Bar
import androidx.compose.material.icons.filled.Battery6Bar
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppThemeMode
import com.example.data.PhoneBatteryState
import com.example.ui.theme.LocalIsMaterialYou
import com.example.ui.theme.LocalThemeMode

@Composable
fun BatteryStatusPill(
    batteryState: PhoneBatteryState,
    modifier: Modifier = Modifier
) {
    val themeMode = LocalThemeMode.current
    val isMaterialYou = LocalIsMaterialYou.current
    val isLow = !batteryState.isCharging && batteryState.levelPercent <= 20

    val icon = when {
        batteryState.isCharging -> Icons.Default.BatteryChargingFull
        batteryState.levelPercent >= 90 -> Icons.Default.BatteryFull
        batteryState.levelPercent >= 65 -> Icons.Default.Battery6Bar
        batteryState.levelPercent >= 35 -> Icons.Default.Battery4Bar
        batteryState.levelPercent > 20 -> Icons.Default.Battery2Bar
        else -> Icons.Default.BatteryAlert
    }

    val containerColor = when {
        isLow -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.82f)
        batteryState.isCharging -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f)
        themeMode == AppThemeMode.LIQUID_GLASS -> hubGlassCardColor()
        isMaterialYou -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.68f)
        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.76f)
    }

    val contentColor = when {
        isLow -> MaterialTheme.colorScheme.onErrorContainer
        batteryState.isCharging -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    val borderStroke = when {
        isLow -> BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
        batteryState.isCharging -> BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
        themeMode == AppThemeMode.LIQUID_GLASS -> hubGlassBorder()
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = if (isMaterialYou) 0.25f else 0.5f))
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = borderStroke,
        modifier = modifier
            .wrapContentWidth(unbounded = false)
            .testTag("phone_battery_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = stringResource(R.string.cd_battery),
                tint = contentColor,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "${batteryState.levelPercent}%",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
