package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private data class TintPresetSwatch(
    val label: String,
    val hue: Float,
    val saturation: Float
)

private val LiquidTintSwatches = listOf(
    TintPresetSwatch("Clear", 210f, 0.08f),
    TintPresetSwatch("Ice", 195f, 0.68f),
    TintPresetSwatch("Aqua", 162f, 0.72f),
    TintPresetSwatch("Cobalt", 224f, 0.80f),
    TintPresetSwatch("Prism", 272f, 0.72f),
    TintPresetSwatch("Rose", 336f, 0.74f),
    TintPresetSwatch("Solar", 34f, 0.82f)
)

/**
 * Interactive 2D HSV Color Wheel for tuning iOS 27 Liquid Glass optical tint color in real time.
 */
@Composable
fun LiquidGlassColorWheel(
    hue: Float,
    saturation: Float,
    onColorSelected: (hue: Float, saturation: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeHue = ((hue % 360f) + 360f) % 360f
    val safeSat = saturation.coerceIn(0f, 1f)
    val selectedColor = remember(safeHue, safeSat) {
        Color.hsv(safeHue, safeSat, 0.98f)
    }
    var wheelSize by remember { mutableStateOf(IntSize.Zero) }

    fun updateFromOffset(offset: Offset) {
        val w = wheelSize.width.toFloat()
        val h = wheelSize.height.toFloat()
        if (w <= 0f || h <= 0f) return
        val cx = w / 2f
        val cy = h / 2f
        val radius = min(cx, cy).coerceAtLeast(1f)
        val dx = offset.x - cx
        val dy = offset.y - cy
        val dist = hypot(dx, dy)
        val newSat = (dist / radius).coerceIn(0f, 1f)
        val angleRad = atan2(dy.toDouble(), dx.toDouble())
        val angleDeg = ((Math.toDegrees(angleRad).toFloat()) + 360f) % 360f
        onColorSelected(angleDeg, newSat)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("liquid_glass_color_wheel_section")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.liquid_glass_tint_wheel),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f),
                border = BorderStroke(1.dp, selectedColor.copy(alpha = 0.65f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(selectedColor)
                            .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${safeHue.toInt()}° • ${(safeSat * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Circular HSV Spectrum Wheel
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(196.dp)
                .onSizeChanged { wheelSize = it }
                .pointerInput(Unit) {
                    detectTapGestures { pos -> updateFromOffset(pos) }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        updateFromOffset(change.position)
                    }
                }
                .testTag("liquid_glass_color_wheel")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f - 4.dp.toPx()
                val center = Offset(size.width / 2f, size.height / 2f)

                val spectrumColors = listOf(
                    Color.hsv(0f, 1f, 1f),
                    Color.hsv(60f, 1f, 1f),
                    Color.hsv(120f, 1f, 1f),
                    Color.hsv(180f, 1f, 1f),
                    Color.hsv(240f, 1f, 1f),
                    Color.hsv(300f, 1f, 1f),
                    Color.hsv(360f, 1f, 1f)
                )

                // Outer hue wheel
                drawCircle(
                    brush = Brush.sweepGradient(colors = spectrumColors, center = center),
                    radius = radius,
                    center = center
                )

                // Radial white core for saturation (0% crystal white in center -> 100% pure hue at rim)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White,
                            Color.White.copy(alpha = 0.65f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )

                // Crisp glass bezel ring around the wheel
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.72f),
                            selectedColor.copy(alpha = 0.7f),
                            Color.White.copy(alpha = 0.28f)
                        )
                    ),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )

                // Selection lens reticle
                val rad = safeHue * (PI / 180.0)
                val thumbX = center.x + (cos(rad) * radius * safeSat).toFloat()
                val thumbY = center.y + (sin(rad) * radius * safeSat).toFloat()
                val thumbOffset = Offset(thumbX, thumbY)

                drawCircle(
                    color = Color.Black.copy(alpha = 0.35f),
                    radius = 13.dp.toPx(),
                    center = thumbOffset + Offset(0f, 1.5.dp.toPx())
                )
                drawCircle(
                    color = selectedColor,
                    radius = 11.dp.toPx(),
                    center = thumbOffset
                )
                drawCircle(
                    color = Color.White,
                    radius = 11.dp.toPx(),
                    center = thumbOffset,
                    style = Stroke(width = 2.6.dp.toPx())
                )
            }
        }

        // Quick crystal tint swatches
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            LiquidTintSwatches.forEach { swatch ->
                val swatchColor = Color.hsv(swatch.hue, swatch.saturation, 0.98f)
                val isClose = kotlin.math.abs(safeHue - swatch.hue) < 14f &&
                    kotlin.math.abs(safeSat - swatch.saturation) < 0.2f
                Surface(
                    onClick = { onColorSelected(swatch.hue, swatch.saturation) },
                    shape = CircleShape,
                    color = swatchColor,
                    border = BorderStroke(
                        width = if (isClose) 2.5.dp else 1.2.dp,
                        color = if (isClose) Color.White else Color.White.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("liquid_tint_swatch_${swatch.label.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {}
                }
            }
        }
    }
}
