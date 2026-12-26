package com.example.cameramood.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cameramood.model.GridMode
import com.example.ui.theme.MonoOpticsFamily
import com.example.ui.theme.MoodEmerald
import com.example.ui.theme.MoodGold
import com.example.ui.theme.MoodZeissBlue
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CompositionGridOverlay(gridMode: GridMode, modifier: Modifier = Modifier) {
    if (gridMode == GridMode.OFF) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val lineColor = Color.White.copy(alpha = 0.28f)
        val r1 = if (gridMode == GridMode.GOLDEN) 0.382f else 1f / 3f
        val r2 = if (gridMode == GridMode.GOLDEN) 0.618f else 2f / 3f
        val sw = 1.dp.toPx()

        drawLine(lineColor, Offset(w * r1, 0f), Offset(w * r1, h), strokeWidth = sw)
        drawLine(lineColor, Offset(w * r2, 0f), Offset(w * r2, h), strokeWidth = sw)
        drawLine(lineColor, Offset(0f, h * r1), Offset(w, h * r1), strokeWidth = sw)
        drawLine(lineColor, Offset(0f, h * r2), Offset(w, h * r2), strokeWidth = sw)
    }
}

/**
 * Real hardware-accelerometer Horizon Spirit Level using DisplayManager rotation remapping.
 */
@Composable
fun LiveSpiritLevel(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var angleDeg by remember { mutableFloatStateOf(0f) }

    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val dm = context.getSystemService(DisplayManager::class.java)
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rot = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
                val rawX = event.values[0]
                val rawY = event.values[1]
                val (ax, ay) = when (rot) {
                    Surface.ROTATION_90 -> -rawY to rawX
                    Surface.ROTATION_180 -> -rawX to -rawY
                    Surface.ROTATION_270 -> rawY to -rawX
                    else -> rawX to rawY
                }
                val deg = Math.toDegrees(atan2(ax.toDouble(), ay.toDouble())).toFloat()
                // Smooth low-pass filter so the level feels fluid & optical
                angleDeg = angleDeg * 0.78f + deg.coerceIn(-45f, 45f) * 0.22f
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensor != null) {
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sm.unregisterListener(listener) }
    }

    val isLevel = abs(angleDeg) < 1.2f
    val lineColor = if (isLevel) MoodEmerald else Color.White.copy(alpha = 0.65f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val refLen = 28.dp.toPx()
        val innerGap = 18.dp.toPx()
        val tiltLen = 36.dp.toPx()
        val rad = Math.toRadians(angleDeg.toDouble())
        val dx = (cos(rad) * tiltLen).toFloat()
        val dy = (sin(rad) * tiltLen).toFloat()

        // Fixed horizon ticks
        drawLine(Color.White.copy(alpha = 0.35f), Offset(cx - refLen - innerGap, cy), Offset(cx - innerGap, cy), strokeWidth = 1.5.dp.toPx())
        drawLine(Color.White.copy(alpha = 0.35f), Offset(cx + innerGap, cy), Offset(cx + refLen + innerGap, cy), strokeWidth = 1.5.dp.toPx())
        // Live tilted bar
        drawLine(lineColor, Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(lineColor, radius = if (isLevel) 3.5.dp.toPx() else 2.5.dp.toPx(), center = Offset(cx, cy))
    }
}

@Composable
fun FocusReticleOverlay(
    x: Float,
    y: Float,
    evBias: Float,
    onEvChange: (Float) -> Unit
) {
    Box(
        modifier = Modifier
            .offset { IntOffset((x - 42.dp.toPx()).roundToInt(), (y - 42.dp.toPx()).roundToInt()) }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .border(1.5.dp, MoodGold, RoundedCornerShape(8.dp))
            )
            Surface(
                color = Color.Black.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.8.dp, MoodGold.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.WbSunny, contentDescription = null, tint = MoodGold, modifier = Modifier.size(14.dp))
                    Slider(
                        value = evBias,
                        onValueChange = onEvChange,
                        valueRange = -2f..2f,
                        modifier = Modifier.size(width = 76.dp, height = 36.dp),
                        colors = SliderDefaults.colors(thumbColor = MoodGold, activeTrackColor = MoodGold)
                    )
                }
            }
        }
    }
}

@Composable
fun ShutterButton(
    isCapturing: Boolean,
    isPortraitMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ringColor = if (isPortraitMode) MoodGold else Color.White
    val innerScale by animateFloatAsState(
        targetValue = if (isCapturing) 0.78f else 1f,
        animationSpec = spring(),
        label = "shutter_scale"
    )
    Box(
        modifier = modifier
            .size(82.dp)
            .clip(CircleShape)
            .border(3.5.dp, ringColor, CircleShape)
            .clickable(
                enabled = !isCapturing,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .testTag("camera_shutter_button"),
        contentAlignment = Alignment.Center
    ) {
        if (isCapturing) {
            CircularProgressIndicator(
                modifier = Modifier.size(56.dp),
                color = MoodGold,
                strokeWidth = 3.dp
            )
        } else {
            Box(
                modifier = Modifier
                    .size((66 * innerScale).dp)
                    .clip(CircleShape)
                    .background(if (isPortraitMode) MoodGold else Color.White)
            )
        }
    }
}

@Composable
fun RgbHistogramView(
    histogram: Triple<FloatArray, FloatArray, FloatArray>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = Color.Black.copy(alpha = 0.58f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.2f))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            val w = size.width
            val h = size.height
            fun drawChannel(bins: FloatArray, color: Color) {
                if (bins.isEmpty()) return
                val step = w / (bins.size - 1).coerceAtLeast(1)
                val path = Path().apply {
                    moveTo(0f, h)
                    bins.forEachIndexed { idx, v ->
                        lineTo(idx * step, h * (1f - v.coerceIn(0f, 1f)))
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(path, color = color.copy(alpha = 0.28f))
                drawPath(path, color = color.copy(alpha = 0.8f), style = Stroke(width = 1.dp.toPx()))
            }
            drawChannel(histogram.first, Color(0xFFFF5F5F))
            drawChannel(histogram.second, Color(0xFF4ADE80))
            drawChannel(histogram.third, MoodZeissBlue)
        }
    }
}

@Composable
fun OpticsBadge(text: String, active: Boolean = false) {
    Surface(
        color = if (active) MoodZeissBlue.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.45f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.8.dp, if (active) MoodZeissBlue else Color.White.copy(alpha = 0.22f))
    ) {
        Text(
            text = text,
            color = if (active) Color(0xFF7CC4FF) else Color.White.copy(alpha = 0.85f),
            fontFamily = MonoOpticsFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
