package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.DisplayScaleMode

/**
 * Dynamic screen-DPI & layout metrics computed live from Android's DisplayMetrics,
 * Configuration (densityDpi / smallestScreenWidthDp / fontScale), and the user's
 * chosen DisplayScaleMode preference.
 */
@Immutable
data class LivingPodLayoutMetrics(
    val detectedDpi: Int = 420,
    val dpiBucket: String = "xxhdpi",
    val smallestWidthDp: Int = 392,
    val systemFontScale: Float = 1.0f,
    val activeMode: DisplayScaleMode = DisplayScaleMode.AUTO,
    val resolvedProfileLabel: String = "Balanced",
    val screenHorizontalPadding: Dp = 20.dp,
    val screenVerticalPadding: Dp = 18.dp,
    val sectionSpacing: Dp = 20.dp,
    val cardPadding: Dp = 18.dp,
    val elementSpacing: Dp = 12.dp,
    val landscapePaneGap: Dp = 16.dp,
    val landscapeRowGap: Dp = 10.dp,
    val cardCornerRadius: Dp = 28.dp,
    val clockScale: Float = 1.0f,
    val buttonScale: Float = 1.0f,
    val circleButtonSize: Dp = 54.dp,
    val compactCircleButtonSize: Dp = 46.dp,
    val dpadSize: Dp = 200.dp,
    val compactDpadSize: Dp = 152.dp,
    val actionButtonHeight: Dp = 48.dp
)

val LocalLayoutMetrics = compositionLocalOf { LivingPodLayoutMetrics() }

object DisplayDpiClassifier {
    fun classifyBucket(dpi: Int): String = when {
        dpi <= 140 -> "ldpi"
        dpi <= 190 -> "mdpi"
        dpi <= 280 -> "hdpi"
        dpi <= 360 -> "xhdpi"
        dpi <= 520 -> "xxhdpi"
        else -> "xxxhdpi"
    }

    /**
     * Resolves an automatic layout profile based on real Android screen DPI and
     * smallest-width dp (which reflects the user's Android "Display size" slider!).
     */
    fun resolveAutoProfile(dpi: Int, smallestWidthDp: Int, fontScale: Float): DisplayScaleMode {
        return when {
            smallestWidthDp >= 540 || (dpi >= 520 && smallestWidthDp >= 430) -> DisplayScaleMode.SPACIOUS
            smallestWidthDp <= 350 || fontScale >= 1.25f -> DisplayScaleMode.COMPACT
            else -> DisplayScaleMode.BALANCED
        }
    }

    fun densityMultiplierFor(mode: DisplayScaleMode, dpi: Int, smallestWidthDp: Int): Float {
        return when (mode) {
            DisplayScaleMode.AUTO -> {
                // Respect user's Android Display Size DPI setting with gentle polish on ultra-high DPI
                when {
                    dpi >= 560 && smallestWidthDp < 410 -> 0.96f
                    dpi <= 260 && smallestWidthDp >= 480 -> 1.04f
                    else -> 1.0f
                }
            }
            DisplayScaleMode.COMPACT -> 0.91f
            DisplayScaleMode.BALANCED -> 1.00f
            DisplayScaleMode.SPACIOUS -> 1.07f
        }
    }

    /**
     * Computes a container-safe circular button diameter so rows of buttons in landscape
     * always fit inside their designated box with clean, centered alignment at any DPI.
     */
    fun computeContainerCircleButtonSize(
        availableWidth: Dp,
        buttonCount: Int,
        gap: Dp,
        preferredSize: Dp,
        minSize: Dp = 38.dp
    ): Dp {
        if (buttonCount <= 0) return preferredSize
        val totalGaps = gap * (buttonCount - 1).coerceAtLeast(0)
        val maxPerButton = ((availableWidth - totalGaps).value / buttonCount).dp
        return maxPerButton.coerceIn(minSize, preferredSize)
    }
}

/**
 * Reads the device's real-time screen DPI and user Display Size settings, smoothly animates
 * spacing/padding/corner radii/density scale, and supplies [LocalLayoutMetrics] + adapted [LocalDensity].
 */
@Composable
fun ProvideAdaptiveDisplayMetrics(
    scaleMode: DisplayScaleMode,
    content: @Composable () -> Unit
) {
    val config = LocalConfiguration.current
    val context = LocalContext.current
    val baseDensity = LocalDensity.current

    val detectedDpi = config.densityDpi.takeIf { it > 0 }
        ?: context.resources.displayMetrics.densityDpi.takeIf { it > 0 }
        ?: (baseDensity.density * 160f).toInt().coerceAtLeast(160)
    val smallestWidthDp = config.smallestScreenWidthDp.takeIf { it > 0 }
        ?: minOf(config.screenWidthDp, config.screenHeightDp).coerceAtLeast(320)
    val dpiBucket = DisplayDpiClassifier.classifyBucket(detectedDpi)

    val effectiveProfile = if (scaleMode == DisplayScaleMode.AUTO) {
        DisplayDpiClassifier.resolveAutoProfile(detectedDpi, smallestWidthDp, baseDensity.fontScale)
    } else {
        scaleMode
    }

    val animSpecDp = spring<Dp>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    val animSpecFloat = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

    val horizontalPadding by animateDpAsState(
        targetValue = when (effectiveProfile) {
            DisplayScaleMode.COMPACT -> 16.dp
            DisplayScaleMode.BALANCED -> 20.dp
            DisplayScaleMode.SPACIOUS -> 24.dp
            DisplayScaleMode.AUTO -> 20.dp
        },
        animationSpec = animSpecDp,
        label = "dpi_h_pad"
    )
    val verticalPadding by animateDpAsState(
        targetValue = when (effectiveProfile) {
            DisplayScaleMode.COMPACT -> 14.dp
            DisplayScaleMode.BALANCED -> 18.dp
            DisplayScaleMode.SPACIOUS -> 22.dp
            DisplayScaleMode.AUTO -> 18.dp
        },
        animationSpec = animSpecDp,
        label = "dpi_v_pad"
    )
    val sectionSpacing by animateDpAsState(
        targetValue = when (effectiveProfile) {
            DisplayScaleMode.COMPACT -> 16.dp
            DisplayScaleMode.BALANCED -> 20.dp
            DisplayScaleMode.SPACIOUS -> 24.dp
            DisplayScaleMode.AUTO -> 20.dp
        },
        animationSpec = animSpecDp,
        label = "dpi_section_gap"
    )
    val cardPadding by animateDpAsState(
        targetValue = when (effectiveProfile) {
            DisplayScaleMode.COMPACT -> 14.dp
            DisplayScaleMode.BALANCED -> 18.dp
            DisplayScaleMode.SPACIOUS -> 22.dp
            DisplayScaleMode.AUTO -> 18.dp
        },
        animationSpec = animSpecDp,
        label = "dpi_card_pad"
    )
    val elementSpacing by animateDpAsState(
        targetValue = when (effectiveProfile) {
            DisplayScaleMode.COMPACT -> 10.dp
            DisplayScaleMode.BALANCED -> 13.dp
            DisplayScaleMode.SPACIOUS -> 16.dp
            DisplayScaleMode.AUTO -> 13.dp
        },
        animationSpec = animSpecDp,
        label = "dpi_elem_gap"
    )
    val landscapePaneGap by animateDpAsState(
        targetValue = when (effectiveProfile) {
            DisplayScaleMode.COMPACT -> 12.dp
            DisplayScaleMode.BALANCED -> 16.dp
            DisplayScaleMode.SPACIOUS -> 20.dp
            DisplayScaleMode.AUTO -> 16.dp
        },
        animationSpec = animSpecDp,
        label = "dpi_land_gap"
    )
    val landscapeRowGap by animateDpAsState(
        targetValue = when (effectiveProfile) {
            DisplayScaleMode.COMPACT -> 8.dp
            DisplayScaleMode.BALANCED -> 11.dp
            DisplayScaleMode.SPACIOUS -> 14.dp
            DisplayScaleMode.AUTO -> 11.dp
        },
        animationSpec = animSpecDp,
        label = "dpi_land_row"
    )
    val cardCornerRadius by animateDpAsState(
        targetValue = when (effectiveProfile) {
            DisplayScaleMode.COMPACT -> 22.dp
            DisplayScaleMode.BALANCED -> 28.dp
            DisplayScaleMode.SPACIOUS -> 32.dp
            DisplayScaleMode.AUTO -> 28.dp
        },
        animationSpec = animSpecDp,
        label = "dpi_corner"
    )
    val clockScale by animateFloatAsState(
        targetValue = when (effectiveProfile) {
            DisplayScaleMode.COMPACT -> 0.92f
            DisplayScaleMode.BALANCED -> 1.0f
            DisplayScaleMode.SPACIOUS -> 1.10f
            DisplayScaleMode.AUTO -> 1.0f
        },
        animationSpec = animSpecFloat,
        label = "dpi_clock_scale"
    )

    val buttonScale by animateFloatAsState(
        targetValue = when (effectiveProfile) {
            DisplayScaleMode.COMPACT -> 0.90f
            DisplayScaleMode.BALANCED -> 1.0f
            DisplayScaleMode.SPACIOUS -> 1.08f
            DisplayScaleMode.AUTO -> 1.0f
        },
        animationSpec = animSpecFloat,
        label = "dpi_button_scale"
    )
    val circleButtonSize by animateDpAsState(
        targetValue = when (effectiveProfile) {
            DisplayScaleMode.COMPACT -> 48.dp
            DisplayScaleMode.BALANCED -> 54.dp
            DisplayScaleMode.SPACIOUS -> 58.dp
            DisplayScaleMode.AUTO -> 54.dp
        },
        animationSpec = animSpecDp,
        label = "dpi_circle_btn"
    )
    val compactCircleButtonSize by animateDpAsState(
        targetValue = when (effectiveProfile) {
            DisplayScaleMode.COMPACT -> 42.dp
            DisplayScaleMode.BALANCED -> 46.dp
            DisplayScaleMode.SPACIOUS -> 50.dp
            DisplayScaleMode.AUTO -> 46.dp
        },
        animationSpec = animSpecDp,
        label = "dpi_compact_circle_btn"
    )
    val dpadSize by animateDpAsState(
        targetValue = when (effectiveProfile) {
            DisplayScaleMode.COMPACT -> 184.dp
            DisplayScaleMode.BALANCED -> 202.dp
            DisplayScaleMode.SPACIOUS -> 216.dp
            DisplayScaleMode.AUTO -> 202.dp
        },
        animationSpec = animSpecDp,
        label = "dpi_dpad_size"
    )
    val compactDpadSize by animateDpAsState(
        targetValue = when (effectiveProfile) {
            DisplayScaleMode.COMPACT -> 138.dp
            DisplayScaleMode.BALANCED -> 152.dp
            DisplayScaleMode.SPACIOUS -> 166.dp
            DisplayScaleMode.AUTO -> 152.dp
        },
        animationSpec = animSpecDp,
        label = "dpi_compact_dpad_size"
    )
    val actionButtonHeight by animateDpAsState(
        targetValue = when (effectiveProfile) {
            DisplayScaleMode.COMPACT -> 44.dp
            DisplayScaleMode.BALANCED -> 48.dp
            DisplayScaleMode.SPACIOUS -> 52.dp
            DisplayScaleMode.AUTO -> 48.dp
        },
        animationSpec = animSpecDp,
        label = "dpi_action_height"
    )

    val densityMultiplier by animateFloatAsState(
        targetValue = DisplayDpiClassifier.densityMultiplierFor(scaleMode, detectedDpi, smallestWidthDp),
        animationSpec = animSpecFloat,
        label = "dpi_density_mult"
    )

    val adaptedDensity = Density(
        density = (baseDensity.density * densityMultiplier).coerceIn(1.0f, 5.0f),
        fontScale = baseDensity.fontScale
    )

    val metrics = LivingPodLayoutMetrics(
        detectedDpi = detectedDpi,
        dpiBucket = dpiBucket,
        smallestWidthDp = smallestWidthDp,
        systemFontScale = baseDensity.fontScale,
        activeMode = scaleMode,
        resolvedProfileLabel = effectiveProfile.label,
        screenHorizontalPadding = horizontalPadding,
        screenVerticalPadding = verticalPadding,
        sectionSpacing = sectionSpacing,
        cardPadding = cardPadding,
        elementSpacing = elementSpacing,
        landscapePaneGap = landscapePaneGap,
        landscapeRowGap = landscapeRowGap,
        cardCornerRadius = cardCornerRadius,
        clockScale = clockScale,
        buttonScale = buttonScale,
        circleButtonSize = circleButtonSize,
        compactCircleButtonSize = compactCircleButtonSize,
        dpadSize = dpadSize,
        compactDpadSize = compactDpadSize,
        actionButtonHeight = actionButtonHeight
    )

    CompositionLocalProvider(
        LocalDensity provides adaptedDensity,
        LocalLayoutMetrics provides metrics,
        content = content
    )
}
