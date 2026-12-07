package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppThemeMode
import com.example.data.HubDestination
import com.example.ui.theme.LocalIsMaterialYou
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalThemeMode

val LocalFloatingNavBottomClearance = compositionLocalOf { 0.dp }

data class FloatingNavTab(
    val destination: HubDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

/**
 * Floating pill navigation bar supporting Obsidian Glass, Frosted Material You,
 * and iOS 27 Liquid Glass with customizable depth, refraction, blur, specularity & tint.
 */
@Composable
fun FloatingGlassNavBar(
    tabs: List<FloatingNavTab>,
    selectedDestination: HubDestination,
    onSelect: (HubDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val themeMode = LocalThemeMode.current
    val isLiquidGlass = themeMode == AppThemeMode.LIQUID_GLASS
    val isMaterialYou = LocalIsMaterialYou.current
    val glass = LocalLiquidGlassConfig.current
    val haptic = LocalHapticFeedback.current
    val pillShape = RoundedCornerShape(50)

    val glassGradient = when {
        isLiquidGlass -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.08f + glass.specularity * 0.18f).coerceIn(0.06f, 0.30f)),
                MaterialTheme.colorScheme.primaryContainer.copy(
                    alpha = (0.20f + glass.depth * 0.32f + glass.tintStrength * 0.18f).coerceIn(0.18f, 0.72f)
                ),
                MaterialTheme.colorScheme.tertiaryContainer.copy(
                    alpha = (0.16f + glass.depth * 0.28f + glass.refraction * 0.16f).coerceIn(0.14f, 0.65f)
                )
            )
        )
        isMaterialYou -> Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f),
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.62f),
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.48f)
            )
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
                MaterialTheme.colorScheme.surface.copy(alpha = 0.68f)
            )
        )
    }

    val specularRimBrush = if (isLiquidGlass) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.28f + glass.specularity * 0.58f).coerceIn(0.24f, 0.90f)),
                MaterialTheme.colorScheme.primary.copy(alpha = (0.24f + glass.refraction * 0.58f).coerceIn(0.20f, 0.85f)),
                MaterialTheme.colorScheme.tertiary.copy(alpha = (0.18f + glass.refraction * 0.48f).coerceIn(0.15f, 0.70f)),
                Color.White.copy(alpha = (0.12f + glass.depth * 0.24f).coerceIn(0.10f, 0.40f))
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.onSurface.copy(alpha = if (isMaterialYou) 0.30f else 0.22f),
                MaterialTheme.colorScheme.primary.copy(alpha = if (isMaterialYou) 0.34f else 0.24f),
                MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
            )
        )
    }

    val haloColor = when {
        isLiquidGlass -> MaterialTheme.colorScheme.primary.copy(
            alpha = (0.12f + glass.tintStrength * 0.24f + glass.refraction * 0.12f).coerceIn(0.10f, 0.48f)
        )
        isMaterialYou -> MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    }
    val haloBlur = if (isLiquidGlass) (12f + glass.blur * 22f).dp else 22.dp
    val borderWidth = if (isLiquidGlass) (1.1f + glass.depth * 0.9f).dp else 1.25.dp
    val elevationDp = if (isLiquidGlass) (10f + glass.depth * 16f).dp else 16.dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        // Soft blurred luminous halo behind the floating pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 468.dp)
                .height(62.dp)
                .clip(pillShape)
                .blur(haloBlur)
                .background(haloColor)
        )

        // Main frosted / liquid glass pill container
        Surface(
            shape = pillShape,
            color = Color.Transparent,
            border = BorderStroke(borderWidth, specularRimBrush),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 468.dp)
                .shadow(
                    elevation = elevationDp,
                    shape = pillShape,
                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                )
        ) {
            Box(
                modifier = Modifier
                    .background(glassGradient)
                    .liquidGlassLensOverlay(32.dp)
                    // Specular liquid meniscus highlight at top edge
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.White.copy(
                                alpha = when {
                                    isLiquidGlass -> (0.14f + glass.specularity * 0.28f).coerceIn(0.10f, 0.42f)
                                    isMaterialYou -> 0.12f
                                    else -> 0.08f
                                }
                            ),
                            0.42f to Color.Transparent
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 7.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    tabs.forEach { tab ->
                        val selected = selectedDestination == tab.destination
                        FloatingGlassTabItem(
                            tab = tab,
                            selected = selected,
                            isMaterialYou = isMaterialYou,
                            isLiquidGlass = isLiquidGlass,
                            itemHeight = 54.dp,
                            onClick = {
                                if (!selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(tab.destination)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingGlassTabItem(
    tab: FloatingNavTab,
    selected: Boolean,
    isMaterialYou: Boolean,
    isLiquidGlass: Boolean,
    itemHeight: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassConfig.current
    val activeBg by animateColorAsState(
        targetValue = when {
            selected && isLiquidGlass -> MaterialTheme.colorScheme.primary.copy(
                alpha = (0.20f + glass.depth * 0.18f + glass.specularity * 0.12f).coerceIn(0.18f, 0.48f)
            )
            selected && isMaterialYou -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.90f)
            selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
            else -> Color.Transparent
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "nav_pill_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            selected && isLiquidGlass -> Color.White
            selected && isMaterialYou -> MaterialTheme.colorScheme.onPrimaryContainer
            selected -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "nav_pill_fg"
    )

    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "nav_icon_scale"
    )

    val itemShape = RoundedCornerShape(50)
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(itemHeight)
            .clip(itemShape)
            .background(activeBg)
            .then(if (selected && isLiquidGlass) Modifier.liquidGlassLensOverlay(27.dp) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag(tab.testTag)
    ) {
        Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = stringResource(tab.labelRes),
            tint = contentColor,
            modifier = Modifier
                .size(21.dp)
                .scale(iconScale)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(tab.labelRes),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

/**
 * Matching frosted Material You / Liquid Glass floating vertical rail for wide / landscape tabletop dock mode.
 */
@Composable
fun FloatingGlassNavRail(
    tabs: List<FloatingNavTab>,
    selectedDestination: HubDestination,
    onSelect: (HubDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val themeMode = LocalThemeMode.current
    val isLiquidGlass = themeMode == AppThemeMode.LIQUID_GLASS
    val isMaterialYou = LocalIsMaterialYou.current
    val glass = LocalLiquidGlassConfig.current
    val haptic = LocalHapticFeedback.current
    val railShape = RoundedCornerShape(30.dp)

    val glassGradient = when {
        isLiquidGlass -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.08f + glass.specularity * 0.16f).coerceIn(0.06f, 0.26f)),
                MaterialTheme.colorScheme.primaryContainer.copy(
                    alpha = (0.20f + glass.depth * 0.30f + glass.tintStrength * 0.16f).coerceIn(0.18f, 0.70f)
                ),
                MaterialTheme.colorScheme.tertiaryContainer.copy(
                    alpha = (0.16f + glass.depth * 0.26f + glass.refraction * 0.16f).coerceIn(0.14f, 0.64f)
                )
            )
        )
        isMaterialYou -> Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f),
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.62f),
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.48f)
            )
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
                MaterialTheme.colorScheme.surface.copy(alpha = 0.68f)
            )
        )
    }

    val specularRimBrush = if (isLiquidGlass) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.28f + glass.specularity * 0.56f).coerceIn(0.24f, 0.88f)),
                MaterialTheme.colorScheme.primary.copy(alpha = (0.24f + glass.refraction * 0.56f).coerceIn(0.20f, 0.82f)),
                MaterialTheme.colorScheme.tertiary.copy(alpha = (0.16f + glass.refraction * 0.42f).coerceIn(0.14f, 0.64f))
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.onSurface.copy(alpha = if (isMaterialYou) 0.30f else 0.22f),
                MaterialTheme.colorScheme.primary.copy(alpha = if (isMaterialYou) 0.32f else 0.22f),
                MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
            )
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxHeight()
            .padding(start = 10.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Surface(
            shape = railShape,
            color = Color.Transparent,
            border = BorderStroke(if (isLiquidGlass) (1.1f + glass.depth * 0.8f).dp else 1.25.dp, specularRimBrush),
            modifier = Modifier
                .width(74.dp)
                .shadow(
                    elevation = if (isLiquidGlass) (10f + glass.depth * 14f).dp else 14.dp,
                    shape = railShape,
                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                )
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .background(glassGradient)
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                tabs.forEach { tab ->
                    val selected = selectedDestination == tab.destination
                    FloatingGlassTabItem(
                        tab = tab,
                        selected = selected,
                        isMaterialYou = isMaterialYou,
                        isLiquidGlass = isLiquidGlass,
                        itemHeight = 48.dp,
                        onClick = {
                            if (!selected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(tab.destination)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
