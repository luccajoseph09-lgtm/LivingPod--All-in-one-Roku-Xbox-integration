package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.AppBackgroundPreset
import com.example.data.AppThemeMode
import com.example.data.DisplayScaleMode
import com.example.data.LiquidGlassConfig

val LocalIsMaterialYou = staticCompositionLocalOf { false }
val LocalThemeMode = staticCompositionLocalOf { AppThemeMode.OBSIDIAN }
val LocalLiquidGlassConfig = staticCompositionLocalOf { LiquidGlassConfig() }
val LocalBackgroundPreset = staticCompositionLocalOf { AppBackgroundPreset.AUTO_THEME }
val LocalCustomBackgroundPath = staticCompositionLocalOf { "" }
val LocalBackgroundBlur = staticCompositionLocalOf { 0.14f }

private val LivingPodColorScheme = darkColorScheme(
    primary = HubAmber,
    onPrimary = HubOnAmber,
    primaryContainer = HubAmberContainer,
    onPrimaryContainer = HubAmber,
    secondary = XboxGreen,
    onSecondary = XboxOnGreen,
    secondaryContainer = XboxGreenContainer,
    onSecondaryContainer = XboxGreen,
    tertiary = RokuViolet,
    onTertiary = RokuOnViolet,
    tertiaryContainer = RokuVioletContainer,
    onTertiaryContainer = RokuViolet,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceElevated,
    outline = ObsidianOutline,
    outlineVariant = ObsidianSurfaceElevated,
    error = StatusError,
    onError = ObsidianBg,
    errorContainer = StatusErrorContainer,
    onErrorContainer = StatusError
)

/**
 * Computes the user's chosen Liquid Glass optical tint color directly from the HSV color wheel.
 */
fun liquidGlassTintColor(config: LiquidGlassConfig): Color {
    val safe = config.normalized()
    return Color.hsv(
        hue = safe.tintHue,
        saturation = (safe.tintSaturation * 0.92f).coerceIn(0f, 1f),
        value = 0.98f
    )
}

/**
 * Computes prismatic chromatic dispersion colors (+44° and -42° spectral split) around the chosen tint.
 */
fun liquidGlassPrismColors(config: LiquidGlassConfig): Triple<Color, Color, Color> {
    val safe = config.normalized()
    val sat = (0.30f + safe.tintSaturation * 0.65f).coerceIn(0.18f, 0.95f)
    val primary = Color.hsv(safe.tintHue, sat, 0.98f)
    val coolSplit = Color.hsv(((safe.tintHue - 42f) + 360f) % 360f, (sat * 0.92f).coerceIn(0.18f, 0.92f), 0.96f)
    val warmSplit = Color.hsv((safe.tintHue + 46f) % 360f, (sat * 0.92f).coerceIn(0.18f, 0.92f), 0.96f)
    return Triple(primary, coolSplit, warmSplit)
}

/**
 * Dynamically builds an iOS 27 Liquid Glass Material 3 ColorScheme driven by the Color Wheel tint.
 */
fun buildLiquidGlassColorScheme(config: LiquidGlassConfig): ColorScheme {
    val safe = config.normalized()
    val (primaryTint, secondaryTint, tertiaryTint) = liquidGlassPrismColors(safe)
    val baseBg = lerp(Color(0xFF050A14), Color.hsv(safe.tintHue, (safe.tintSaturation * 0.65f).coerceIn(0f, 0.65f), 0.14f), 0.55f)
    val surfaceLow = lerp(Color(0xFF0A1222), primaryTint, 0.08f + safe.tintStrength * 0.10f)
    val surfaceHigh = lerp(Color(0xFF132036), primaryTint, 0.14f + safe.tintStrength * 0.14f)
    val surfaceElevated = lerp(Color(0xFF1B2B46), primaryTint, 0.18f + safe.tintStrength * 0.16f)
    val primaryContainer = lerp(Color(0xFF0E1B30), primaryTint, 0.34f)
    val secondaryContainer = lerp(Color(0xFF0D2024), secondaryTint, 0.32f)
    val tertiaryContainer = lerp(Color(0xFF1A1632), tertiaryTint, 0.32f)

    return darkColorScheme(
        primary = primaryTint,
        onPrimary = Color(0xFF04101A),
        primaryContainer = primaryContainer,
        onPrimaryContainer = lerp(primaryTint, Color.White, 0.52f),
        secondary = secondaryTint,
        onSecondary = Color(0xFF041412),
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = lerp(secondaryTint, Color.White, 0.52f),
        tertiary = tertiaryTint,
        onTertiary = Color(0xFF120820),
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = lerp(tertiaryTint, Color.White, 0.52f),
        background = baseBg,
        onBackground = LiquidTextPrimary,
        surface = surfaceLow,
        onSurface = LiquidTextPrimary,
        surfaceVariant = surfaceHigh,
        onSurfaceVariant = LiquidTextSecondary,
        surfaceContainerLowest = baseBg,
        surfaceContainerLow = surfaceLow,
        surfaceContainer = surfaceHigh,
        surfaceContainerHigh = surfaceElevated,
        outline = lerp(Color.White, primaryTint, 0.35f).copy(alpha = 0.45f),
        outlineVariant = surfaceElevated,
        error = StatusError,
        onError = baseBg,
        errorContainer = StatusErrorContainer,
        onErrorContainer = StatusError
    )
}

@Composable
fun LivingPodTheme(
    useMaterialYou: Boolean = false,
    themeMode: AppThemeMode = if (useMaterialYou) AppThemeMode.MATERIAL_YOU else AppThemeMode.OBSIDIAN,
    liquidGlassConfig: LiquidGlassConfig = LiquidGlassConfig(),
    backgroundPreset: AppBackgroundPreset = AppBackgroundPreset.AUTO_THEME,
    customBackgroundPath: String = "",
    backgroundBlur: Float = 0.14f,
    darkTheme: Boolean = isSystemInDarkTheme(),
    displayScaleMode: DisplayScaleMode = DisplayScaleMode.AUTO,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val safeGlass = remember(liquidGlassConfig) { liquidGlassConfig.normalized() }
    val resolvedMode = when {
        themeMode == AppThemeMode.MATERIAL_YOU && Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> AppThemeMode.OBSIDIAN
        else -> themeMode
    }
    val isDynamicActive = resolvedMode == AppThemeMode.MATERIAL_YOU && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = when (resolvedMode) {
        AppThemeMode.MATERIAL_YOU -> {
            if (isDynamicActive) {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                LivingPodColorScheme
            }
        }
        AppThemeMode.LIQUID_GLASS -> remember(safeGlass) { buildLiquidGlassColorScheme(safeGlass) }
        AppThemeMode.OBSIDIAN -> LivingPodColorScheme
    }

    ProvideAdaptiveDisplayMetrics(scaleMode = displayScaleMode) {
        val metrics = LocalLayoutMetrics.current
        val extraGlassRound = if (resolvedMode == AppThemeMode.LIQUID_GLASS) 6.dp else 0.dp
        val adaptiveShapes = Shapes(
            small = RoundedCornerShape((metrics.cardCornerRadius - 12.dp + extraGlassRound).coerceAtLeast(16.dp)),
            medium = RoundedCornerShape((metrics.cardCornerRadius - 6.dp + extraGlassRound).coerceAtLeast(22.dp)),
            large = RoundedCornerShape(metrics.cardCornerRadius + extraGlassRound),
            extraLarge = RoundedCornerShape(metrics.cardCornerRadius + 8.dp + extraGlassRound)
        )

        CompositionLocalProvider(
            LocalIsMaterialYou provides isDynamicActive,
            LocalThemeMode provides resolvedMode,
            LocalLiquidGlassConfig provides safeGlass,
            LocalBackgroundPreset provides backgroundPreset,
            LocalCustomBackgroundPath provides customBackgroundPath,
            LocalBackgroundBlur provides backgroundBlur.coerceIn(0f, 1f)
        ) {
            MaterialTheme(
                colorScheme = colorScheme,
                typography = Typography,
                shapes = adaptiveShapes,
                content = content
            )
        }
    }
}
