package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppBackgroundPreset
import com.example.data.AppThemeMode
import com.example.data.CommandFeedback
import com.example.ui.theme.LocalBackgroundBlur
import com.example.ui.theme.LocalBackgroundPreset
import com.example.ui.theme.LocalCustomBackgroundPath
import com.example.ui.theme.LocalIsMaterialYou
import com.example.ui.theme.LocalLayoutMetrics
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalThemeMode
import com.example.ui.theme.liquidGlassPrismColors
import com.example.ui.theme.liquidGlassTintColor
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Authentic iOS 27 Liquid Glass surface body color:
 * Ultra-clear optical crystal tinted with the user's Color Wheel choice, allowing
 * preset wallpapers and gallery photos to visibly refract underneath.
 */
@Composable
fun hubGlassCardColor(): Color {
    val themeMode = LocalThemeMode.current
    val isMaterialYou = LocalIsMaterialYou.current
    return when {
        themeMode == AppThemeMode.LIQUID_GLASS -> {
            val g = LocalLiquidGlassConfig.current
            val tint = liquidGlassTintColor(g)
            val darkLensBase = lerp(Color(0xFF0A101E), tint, (0.14f + g.tintStrength * 0.42f).coerceIn(0.10f, 0.58f))
            // Keep body translucent enough for true liquid glass clarity while readable over bright wallpapers
            val alpha = (0.16f + g.depth * 0.34f + g.blur * 0.14f).coerceIn(0.14f, 0.68f)
            darkLensBase.copy(alpha = alpha)
        }
        isMaterialYou -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.60f)
        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.80f)
    }
}

/**
 * Multi-stop specular & prismatic chromatic-dispersion border for authentic iOS 27 Liquid Glass.
 */
@Composable
fun hubGlassBorder(accent: Color? = null): BorderStroke {
    val themeMode = LocalThemeMode.current
    val isMaterialYou = LocalIsMaterialYou.current
    return when {
        themeMode == AppThemeMode.LIQUID_GLASS -> {
            val g = LocalLiquidGlassConfig.current
            val (tintPrimary, prismCool, prismWarm) = liquidGlassPrismColors(g)
            val specularTop = Color.White.copy(alpha = (0.34f + g.specularity * 0.58f).coerceIn(0.30f, 0.94f))
            val coolDispersion = (accent ?: prismCool).copy(alpha = (0.24f + g.refraction * 0.62f).coerceIn(0.20f, 0.88f))
            val warmDispersion = prismWarm.copy(alpha = (0.18f + g.refraction * 0.54f).coerceIn(0.14f, 0.78f))
            val bottomCaustic = lerp(Color.White, tintPrimary, 0.45f)
                .copy(alpha = (0.18f + g.depth * 0.34f + g.specularity * 0.16f).coerceIn(0.14f, 0.64f))
            BorderStroke(
                width = (1.1f + g.depth * 0.9f).dp,
                brush = Brush.linearGradient(
                    colors = listOf(specularTop, coolDispersion, warmDispersion, bottomCaustic)
                )
            )
        }
        isMaterialYou -> BorderStroke(
            width = 1.dp,
            color = (accent ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.24f)
        )
        else -> BorderStroke(
            width = 1.dp,
            color = (accent ?: MaterialTheme.colorScheme.outline).copy(alpha = 0.50f)
        )
    }
}

/**
 * Optical curved-lens highlight & chromatic edge refraction overlay for Liquid Glass cards.
 */
@Composable
fun Modifier.liquidGlassLensOverlay(cornerRadius: Dp = 24.dp): Modifier {
    val themeMode = LocalThemeMode.current
    if (themeMode != AppThemeMode.LIQUID_GLASS) return this
    val g = LocalLiquidGlassConfig.current
    val (tintPrimary, prismCool, prismWarm) = liquidGlassPrismColors(g)
    return this.drawWithContent {
        drawContent()
        val r = cornerRadius.toPx()
        // 1. Curved top specular meniscus reflection (convex water/glass highlight)
        val sheenHeight = size.height * (0.38f + g.depth * 0.12f)
        drawRoundRect(
            brush = Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = (0.10f + g.specularity * 0.24f).coerceIn(0.08f, 0.36f)),
                0.35f to lerp(Color.White, tintPrimary, 0.35f).copy(alpha = (0.04f + g.specularity * 0.10f).coerceIn(0.03f, 0.16f)),
                1.0f to Color.Transparent,
                startY = 0f,
                endY = sheenHeight
            ),
            cornerRadius = CornerRadius(r, r),
            size = Size(size.width, sheenHeight)
        )
        // 2. Inner bottom luminous caustic bounce (light exiting curved glass edge)
        val bounceAlpha = (0.06f + g.refraction * 0.16f + g.specularity * 0.08f).coerceIn(0.04f, 0.28f)
        drawRoundRect(
            brush = Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.76f to Color.Transparent,
                1.0f to lerp(prismCool, prismWarm, 0.45f).copy(alpha = bounceAlpha)
            ),
            cornerRadius = CornerRadius(r, r)
        )
        // 3. Delicate inner chromatic bezel hairline for lens thickness
        if (g.depth > 0.15f) {
            val inset = 1.5.dp.toPx()
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (0.12f + g.specularity * 0.22f).coerceIn(0.08f, 0.36f)),
                        Color.Transparent,
                        prismCool.copy(alpha = (0.08f + g.refraction * 0.20f).coerceIn(0.06f, 0.28f))
                    )
                ),
                topLeft = Offset(inset, inset),
                size = Size((size.width - inset * 2f).coerceAtLeast(1f), (size.height - inset * 2f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius((r - inset).coerceAtLeast(2f), (r - inset).coerceAtLeast(2f)),
                style = Stroke(width = 0.85.dp.toPx())
            )
        }
    }
}

@Composable
fun hubTintedContainerBrush(containerColor: Color): Brush {
    val themeMode = LocalThemeMode.current
    val isMaterialYou = LocalIsMaterialYou.current
    return when {
        themeMode == AppThemeMode.LIQUID_GLASS -> {
            val g = LocalLiquidGlassConfig.current
            val (tintPrimary, _, prismWarm) = liquidGlassPrismColors(g)
            val topMeniscus = lerp(containerColor, Color.White, (0.16f + g.specularity * 0.26f).coerceIn(0.12f, 0.44f))
                .copy(alpha = (0.28f + g.depth * 0.24f + g.tintStrength * 0.16f).coerceIn(0.22f, 0.72f))
            val midCrystal = lerp(containerColor, tintPrimary, g.tintStrength * 0.38f)
                .copy(alpha = (0.16f + g.depth * 0.26f + g.blur * 0.12f).coerceIn(0.14f, 0.64f))
            val bottomCaustic = lerp(containerColor, prismWarm, g.refraction * 0.42f)
                .copy(alpha = (0.24f + g.depth * 0.24f).coerceIn(0.18f, 0.66f))
            Brush.verticalGradient(
                0.0f to topMeniscus,
                0.48f to midCrystal,
                1.0f to bottomCaustic
            )
        }
        isMaterialYou -> Brush.linearGradient(
            colors = listOf(
                containerColor.copy(alpha = 0.74f),
                containerColor.copy(alpha = 0.46f)
            )
        )
        else -> Brush.linearGradient(
            colors = listOf(
                containerColor.copy(alpha = 0.90f),
                MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
            )
        )
    }
}

@Composable
fun AmbientBackdrop(
    dimAlpha: Float = 0.72f,
    modifier: Modifier = Modifier
) {
    val themeMode = LocalThemeMode.current
    val isMaterialYou = LocalIsMaterialYou.current
    val bgPreset = LocalBackgroundPreset.current
    val customBgPath = LocalCustomBackgroundPath.current
    val userBlur = LocalBackgroundBlur.current
    val glass = LocalLiquidGlassConfig.current

    // Effective backdrop softness: respects both user's backdrop softness slider & Liquid Glass blur
    val blurDp = when {
        bgPreset == AppBackgroundPreset.GALLERY || bgPreset == AppBackgroundPreset.LIQUID_AURORA ||
            bgPreset == AppBackgroundPreset.PRISM_OCEAN || bgPreset == AppBackgroundPreset.COSMIC_WAVES -> {
            val baseBlur = userBlur * 22f
            val glassBoost = if (themeMode == AppThemeMode.LIQUID_GLASS) glass.blur * 8f else 0f
            (baseBlur + glassBoost).dp
        }
        themeMode == AppThemeMode.LIQUID_GLASS -> (glass.blur * 10f).dp
        else -> 0.dp
    }

    val hasCustomGallery = bgPreset == AppBackgroundPreset.GALLERY &&
        customBgPath.isNotBlank() &&
        remember(customBgPath) { File(customBgPath).exists() }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            hasCustomGallery -> {
                AsyncImage(
                    model = File(customBgPath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (blurDp > 0.5.dp) Modifier.blur(blurDp) else Modifier)
                )
                // Gentle adaptive contrast scrim + subtle Liquid Glass color wash so UI remains legible
                val tintWash = if (themeMode == AppThemeMode.LIQUID_GLASS) {
                    liquidGlassTintColor(glass).copy(alpha = 0.08f + glass.tintStrength * 0.12f)
                } else {
                    Color.Transparent
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.34f),
                                    Color.Black.copy(alpha = 0.46f)
                                )
                            )
                        )
                        .background(tintWash)
                )
            }

            bgPreset == AppBackgroundPreset.LIQUID_AURORA -> {
                Image(
                    painter = painterResource(id = R.drawable.img_bg_liquid_aurora_1796618515314),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (blurDp > 0.5.dp) Modifier.blur(blurDp) else Modifier)
                )
                LiquidTintWashScrim(themeMode = themeMode, baseScrim = 0.24f)
            }

            bgPreset == AppBackgroundPreset.PRISM_OCEAN -> {
                Image(
                    painter = painterResource(id = R.drawable.img_bg_prism_ocean_1796618516130),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (blurDp > 0.5.dp) Modifier.blur(blurDp) else Modifier)
                )
                LiquidTintWashScrim(themeMode = themeMode, baseScrim = 0.26f)
            }

            bgPreset == AppBackgroundPreset.COSMIC_WAVES -> {
                Image(
                    painter = painterResource(id = R.drawable.img_ambient_waves_1796605991317),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (blurDp > 0.5.dp) Modifier.blur(blurDp) else Modifier)
                )
                LiquidTintWashScrim(themeMode = themeMode, baseScrim = 0.34f)
            }

            bgPreset == AppBackgroundPreset.SUNSET_SILK -> {
                ProceduralArtBackdrop(
                    baseTop = Color(0xFF14081F),
                    baseBottom = Color(0xFF280D2B),
                    orb1 = Color(0xFFFF6E6C),
                    orb2 = Color(0xFFFFB86C),
                    orb3 = Color(0xFF9D6BFF)
                )
            }

            bgPreset == AppBackgroundPreset.EMERALD_GLASS -> {
                ProceduralArtBackdrop(
                    baseTop = Color(0xFF041418),
                    baseBottom = Color(0xFF092230),
                    orb1 = Color(0xFF2EE6B8),
                    orb2 = Color(0xFF38B6FF),
                    orb3 = Color(0xFF7AE582)
                )
            }

            // AUTO_THEME default behavior
            themeMode == AppThemeMode.LIQUID_GLASS -> {
                LiquidGlassAutoBackdrop()
            }

            isMaterialYou -> {
                MaterialYouAutoBackdrop()
            }

            else -> {
                Image(
                    painter = painterResource(id = R.drawable.img_ambient_waves_1796605991317),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.background.copy(alpha = dimAlpha),
                                    MaterialTheme.colorScheme.background.copy(alpha = (dimAlpha + 0.12f).coerceAtMost(0.95f))
                                )
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun LiquidTintWashScrim(themeMode: AppThemeMode, baseScrim: Float) {
    val glass = LocalLiquidGlassConfig.current
    val tint = if (themeMode == AppThemeMode.LIQUID_GLASS) {
        liquidGlassTintColor(glass).copy(alpha = 0.08f + glass.tintStrength * 0.14f)
    } else {
        Color.Transparent
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = baseScrim),
                        Color.Black.copy(alpha = (baseScrim + 0.16f).coerceAtMost(0.65f))
                    )
                )
            )
            .background(tint)
    )
}

@Composable
private fun ProceduralArtBackdrop(
    baseTop: Color,
    baseBottom: Color,
    orb1: Color,
    orb2: Color,
    orb3: Color
) {
    val infinite = rememberInfiniteTransition(label = "preset_mesh")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(15000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "mesh_drift"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(baseTop, baseBottom)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val m = maxOf(w, h)
            drawCircle(
                brush = Brush.radialGradient(listOf(orb1.copy(alpha = 0.56f), Color.Transparent), Offset(w * (0.18f + drift * 0.12f), h * 0.16f), m * 0.72f),
                radius = m * 0.72f,
                center = Offset(w * (0.18f + drift * 0.12f), h * 0.16f)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(orb2.copy(alpha = 0.52f), Color.Transparent), Offset(w * (0.86f - drift * 0.10f), h * 0.44f), m * 0.68f),
                radius = m * 0.68f,
                center = Offset(w * (0.86f - drift * 0.10f), h * 0.44f)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(orb3.copy(alpha = 0.48f), Color.Transparent), Offset(w * (0.28f + drift * 0.14f), h * 0.88f), m * 0.66f),
                radius = m * 0.66f,
                center = Offset(w * (0.28f + drift * 0.14f), h * 0.88f)
            )
        }
    }
}

@Composable
private fun LiquidGlassAutoBackdrop() {
    val g = LocalLiquidGlassConfig.current
    val (tintPrimary, prismCool, prismWarm) = liquidGlassPrismColors(g)
    val infinite = rememberInfiniteTransition(label = "liquid_glass_caustics")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "caustic_drift"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Luminous fluid ribbon artwork underneath so the Liquid Glass surfaces genuinely refract light
        Image(
            painter = painterResource(id = R.drawable.img_bg_liquid_aurora_1796618515314),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .blur((2f + g.blur * 14f).dp)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF040914).copy(alpha = 0.40f))
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val maxDim = maxOf(w, h)
            val tintBoost = 0.28f + g.tintStrength * 0.62f
            val spreadBoost = 0.56f + g.blur * 0.36f

            val c1 = Offset(w * (0.14f + drift * 0.14f), h * (0.14f + drift * 0.08f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tintPrimary.copy(alpha = (0.46f * tintBoost).coerceIn(0.12f, 0.58f)),
                        Color.Transparent
                    ),
                    center = c1,
                    radius = maxDim * spreadBoost
                ),
                radius = maxDim * spreadBoost,
                center = c1
            )

            val c2 = Offset(w * (0.86f - drift * 0.12f), h * (0.40f + drift * 0.10f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        prismWarm.copy(alpha = (0.42f * tintBoost).coerceIn(0.10f, 0.52f)),
                        Color.Transparent
                    ),
                    center = c2,
                    radius = maxDim * (spreadBoost * 0.90f)
                ),
                radius = maxDim * (spreadBoost * 0.90f),
                center = c2
            )

            val c3 = Offset(w * (0.28f + drift * 0.18f), h * (0.86f - drift * 0.08f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        prismCool.copy(alpha = (0.40f * tintBoost).coerceIn(0.10f, 0.50f)),
                        Color.Transparent
                    ),
                    center = c3,
                    radius = maxDim * (spreadBoost * 0.88f)
                ),
                radius = maxDim * (spreadBoost * 0.88f),
                center = c3
            )

            if (g.refraction > 0.08f) {
                val ringAlpha = (g.refraction * 0.18f + g.specularity * 0.10f).coerceIn(0.04f, 0.28f)
                val strokePx = (1.5f + g.depth * 2.5f).dp.toPx()
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = ringAlpha),
                            tintPrimary.copy(alpha = ringAlpha * 0.9f),
                            prismWarm.copy(alpha = ringAlpha * 0.7f),
                            Color.Transparent
                        )
                    ),
                    radius = maxDim * 0.42f,
                    center = Offset(w * (0.76f - drift * 0.06f), h * 0.22f),
                    style = Stroke(width = strokePx)
                )
            }
        }
    }
}

@Composable
private fun MaterialYouAutoBackdrop() {
    val baseColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val primaryBloom = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
    val secondaryBloom = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.58f)
    val tertiaryBloom = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.62f)
    val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val maxDim = maxOf(w, h)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryBloom, primaryGlow, Color.Transparent),
                    center = Offset(w * 0.14f, h * 0.12f),
                    radius = maxDim * 0.68f
                ),
                radius = maxDim * 0.68f,
                center = Offset(w * 0.14f, h * 0.12f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tertiaryBloom, Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.42f),
                    radius = maxDim * 0.62f
                ),
                radius = maxDim * 0.62f,
                center = Offset(w * 0.88f, h * 0.42f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondaryBloom, Color.Transparent),
                    center = Offset(w * 0.25f, h * 0.88f),
                    radius = maxDim * 0.64f
                ),
                radius = maxDim * 0.64f,
                center = Offset(w * 0.25f, h * 0.88f)
            )
        }
    }
}

@Composable
fun rememberCurrentTimeMillis(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    return now
}

@Composable
fun SmartDisplayClock(
    use24Hour: Boolean,
    clockFontSize: TextUnit = 64.sp,
    modifier: Modifier = Modifier
) {
    val nowMillis = rememberCurrentTimeMillis()
    val date = remember(nowMillis) { Date(nowMillis) }
    val timePattern = if (use24Hour) "HH:mm" else "h:mm"
    val timeText = remember(nowMillis / 1000, use24Hour) {
        SimpleDateFormat(timePattern, Locale.getDefault()).format(date)
    }
    val amPmText = remember(nowMillis / 60000, use24Hour) {
        if (use24Hour) "" else SimpleDateFormat("a", Locale.getDefault()).format(date)
    }
    val dateText = remember(nowMillis / 60000) {
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(date)
    }

    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = clockFontSize,
                    lineHeight = clockFontSize * 1.04f
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            if (amPmText.isNotEmpty()) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = amPmText,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = dateText,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun DeviceStatusChip(
    label: String,
    online: Boolean,
    configured: Boolean,
    accentColor: Color,
    containerTint: Color = MaterialTheme.colorScheme.secondaryContainer,
    onContainerTint: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val isMaterialYou = LocalIsMaterialYou.current
    val isLiquidGlass = LocalThemeMode.current == AppThemeMode.LIQUID_GLASS
    val dotColor = when {
        online -> accentColor
        configured -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.error.copy(alpha = 0.75f)
    }
    val bgColor = when {
        isLiquidGlass -> hubGlassCardColor()
        isMaterialYou && online -> containerTint.copy(alpha = 0.72f)
        isMaterialYou -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
    }
    val textColor = if (isMaterialYou && online) onContainerTint else MaterialTheme.colorScheme.onSurface

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "chip_scale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = if (isLiquidGlass) {
            hubGlassBorder(if (online) accentColor else null)
        } else {
            BorderStroke(
                width = 1.dp,
                color = if (online) accentColor.copy(alpha = if (isMaterialYou) 0.35f else 0.45f)
                else MaterialTheme.colorScheme.outline.copy(alpha = if (isMaterialYou) 0.25f else 0.6f)
            )
        },
        modifier = modifier
            .scale(pressScale)
            .heightIn(min = 44.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .liquidGlassLensOverlay(24.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun TactileDPad(
    accentColor: Color,
    accentContainer: Color = MaterialTheme.colorScheme.primaryContainer,
    onAccentContainer: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onSelect: () -> Unit,
    centerLabel: String = "OK",
    padSize: Dp = 204.dp,
    modifier: Modifier = Modifier
) {
    val isMaterialYou = LocalIsMaterialYou.current
    val isLiquidGlass = LocalThemeMode.current == AppThemeMode.LIQUID_GLASS
    val haptic = LocalHapticFeedback.current
    fun trigger(action: () -> Unit) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        action()
    }

    val ringBrush = when {
        isLiquidGlass -> hubTintedContainerBrush(hubGlassCardColor())
        isMaterialYou -> Brush.radialGradient(
            colors = listOf(
                accentContainer.copy(alpha = 0.48f),
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.66f)
            )
        )
        else -> Brush.radialGradient(
            colors = listOf(
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
            )
        )
    }

    val dirButtonSize = (padSize * 0.27f).coerceIn(38.dp, 54.dp)
    val dirPadding = (padSize * 0.04f).coerceIn(4.dp, 10.dp)
    val centerSize = (padSize * 0.34f).coerceIn(48.dp, 68.dp)
    val arrowIconSize = (dirButtonSize * 0.54f).coerceIn(20.dp, 28.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(padSize)
            .clip(CircleShape)
            .background(ringBrush)
            .border(
                border = if (isLiquidGlass) hubGlassBorder(accentColor) else BorderStroke(
                    width = 1.5.dp,
                    color = accentColor.copy(alpha = if (isMaterialYou) 0.28f else 0.35f)
                ),
                shape = CircleShape
            )
    ) {
        DPadDirectionButton(
            icon = Icons.Default.KeyboardArrowUp,
            contentDescription = stringResource(R.string.cd_dpad_up),
            buttonSize = dirButtonSize,
            iconSize = arrowIconSize,
            onClick = { trigger(onUp) },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = dirPadding)
                .testTag("dpad_up_button")
        )
        DPadDirectionButton(
            icon = Icons.Default.KeyboardArrowDown,
            contentDescription = stringResource(R.string.cd_dpad_down),
            buttonSize = dirButtonSize,
            iconSize = arrowIconSize,
            onClick = { trigger(onDown) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = dirPadding)
                .testTag("dpad_down_button")
        )
        DPadDirectionButton(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = stringResource(R.string.cd_dpad_left),
            buttonSize = dirButtonSize,
            iconSize = arrowIconSize,
            onClick = { trigger(onLeft) },
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = dirPadding)
                .testTag("dpad_left_button")
        )
        DPadDirectionButton(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = stringResource(R.string.cd_dpad_right),
            buttonSize = dirButtonSize,
            iconSize = arrowIconSize,
            onClick = { trigger(onRight) },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = dirPadding)
                .testTag("dpad_right_button")
        )
        val okInteraction = remember { MutableInteractionSource() }
        val okPressed by okInteraction.collectIsPressedAsState()
        val okScale by animateFloatAsState(
            targetValue = if (okPressed) 0.91f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            label = "dpad_ok_scale"
        )
        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onSelect()
            },
            interactionSource = okInteraction,
            shape = CircleShape,
            color = if (isMaterialYou) accentContainer.copy(alpha = 0.88f) else accentColor.copy(alpha = 0.24f),
            border = if (isLiquidGlass) {
                hubGlassBorder(accentColor)
            } else {
                BorderStroke(1.5.dp, accentColor.copy(alpha = if (isMaterialYou) 0.45f else 0.7f))
            },
            modifier = Modifier
                .size(centerSize)
                .scale(okScale)
                .testTag("dpad_ok_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isMaterialYou) onAccentContainer else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun DPadDirectionButton(
    icon: ImageVector,
    contentDescription: String,
    buttonSize: Dp = 54.dp,
    iconSize: Dp = 28.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(buttonSize)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun RemoteCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    label: String? = null,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color? = null,
    borderColor: Color? = null,
    size: Dp = LocalLayoutMetrics.current.circleButtonSize,
    modifier: Modifier = Modifier
) {
    val isMaterialYou = LocalIsMaterialYou.current
    val isLiquidGlass = LocalThemeMode.current == AppThemeMode.LIQUID_GLASS
    val resolvedContainer = containerColor ?: when {
        isLiquidGlass -> hubGlassCardColor()
        isMaterialYou -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.56f)
        else -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f)
    }
    val resolvedBorderStroke = if (isLiquidGlass && borderColor == null) {
        hubGlassBorder()
    } else {
        BorderStroke(
            width = 1.dp,
            color = borderColor ?: if (isMaterialYou) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
            }
        )
    }
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "circle_btn_scale"
    )
    val resolvedIconSize = (size * 0.44f).coerceIn(18.dp, 28.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
    ) {
        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            interactionSource = interactionSource,
            shape = CircleShape,
            color = resolvedContainer,
            border = resolvedBorderStroke,
            modifier = Modifier
                .size(size)
                .scale(pressScale)
                .testTag(testTag)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .liquidGlassLensOverlay(size / 2)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(resolvedIconSize)
                )
            }
        }
        if (label != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun VoiceAndFeedbackOverlay(
    isListening: Boolean,
    partialText: String,
    feedback: CommandFeedback?,
    onStopListening: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMaterialYou = LocalIsMaterialYou.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        AnimatedVisibility(
            visible = isListening,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            val infinite = rememberInfiniteTransition(label = "voice_pulse")
            val pulse by infinite.animateFloat(
                initialValue = 0.55f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(550, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "pulse_alpha"
            )
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (isMaterialYou) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
                },
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = pulse),
                            MaterialTheme.colorScheme.secondary.copy(alpha = pulse),
                            MaterialTheme.colorScheme.tertiary.copy(alpha = pulse)
                        )
                    )
                ),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = if (isMaterialYou) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = partialText.ifBlank { stringResource(R.string.hub_voice_listening) },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isMaterialYou) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        onClick = onStopListening,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("stop_voice_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = "Stop listening",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = feedback != null && !isListening,
            enter = slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
            ) + scaleIn(initialScale = 0.94f) + fadeIn(tween(180)),
            exit = slideOutVertically(
                targetOffsetY = { it / 2 },
                animationSpec = tween(160)
            ) + scaleOut(targetScale = 0.95f) + fadeOut(tween(150))
        ) {
            feedback?.let { fb ->
                val pillBg = when {
                    fb.isError -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.94f)
                    isMaterialYou -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
                }
                val pillFg = when {
                    fb.isError -> MaterialTheme.colorScheme.onErrorContainer
                    isMaterialYou -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = pillBg,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (fb.isError) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        }
                    ),
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = fb.message,
                        style = MaterialTheme.typography.labelLarge,
                        color = pillFg,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun VoiceCommandPillButton(
    isListening: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMaterialYou = LocalIsMaterialYou.current
    val isLiquidGlass = LocalThemeMode.current == AppThemeMode.LIQUID_GLASS
    val bgColor = when {
        isListening -> MaterialTheme.colorScheme.primary
        isLiquidGlass -> hubGlassCardColor()
        isMaterialYou -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f)
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = when {
        isListening -> MaterialTheme.colorScheme.onPrimary
        isLiquidGlass -> Color.White
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "voice_pill_scale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = if (isLiquidGlass) {
            hubGlassBorder(MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = if (isMaterialYou) 0.35f else 0.7f)
            )
        },
        modifier = modifier
            .scale(pressScale)
            .heightIn(min = 44.dp)
            .testTag("voice_command_button")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .liquidGlassLensOverlay(24.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Default.GraphicEq else Icons.Default.Mic,
                    contentDescription = stringResource(R.string.cd_voice_mic),
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isListening) "Listening" else "Voice",
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
