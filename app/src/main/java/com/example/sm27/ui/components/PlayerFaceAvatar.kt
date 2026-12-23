package com.example.sm27.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Deterministic high-craft portrait avatar rendered procedurally for every player in SM27
 * (first team, U21/U19 academy, free agents, and national teams) with regional skin tones,
 * hair styles, facial hair, and club jersey colors.
 */
@Composable
fun PlayerFaceAvatar(
    faceSeed: Int,
    countryCode: String,
    kitPrimary: Color,
    kitSecondary: Color = Color.White,
    size: Dp = 44.dp,
    borderColor: Color = Color(0x55FFFFFF),
    modifier: Modifier = Modifier
) {
    val seed = abs(faceSeed)
    val skinTones = when (countryCode) {
        "IRQ", "EGY", "KSA", "MAR", "ALG", "JOR", "TUR" -> listOf(
            Color(0xFFE0B48C), Color(0xFFD19F72), Color(0xFFC38D5D), Color(0xFFE7C29E)
        )
        "BRA", "NGA" -> listOf(
            Color(0xFF7B4B2A), Color(0xFF9C6644), Color(0xFFC68A5C), Color(0xFF5D3A21)
        )
        else -> listOf(
            Color(0xFFF3CFAF), Color(0xFFE8BC96), Color(0xFFD7A37A), Color(0xFFB57C52), Color(0xFF8C5A38)
        )
    }
    val hairColors = listOf(
        Color(0xFF1A1614), Color(0xFF2B2118), Color(0xFF3E2C1E), Color(0xFF111317),
        Color(0xFF5B3F24), Color(0xFF7C5A34), Color(0xFF222222)
    )
    val skin = skinTones[seed % skinTones.size]
    val skinShadow = Color(
        red = (skin.red * 0.85f).coerceIn(0f, 1f),
        green = (skin.green * 0.82f).coerceIn(0f, 1f),
        blue = (skin.blue * 0.80f).coerceIn(0f, 1f)
    )
    val hair = hairColors[(seed / 3) % hairColors.size]
    val hairStyle = (seed / 7) % 6
    val hasBeard = (seed / 11) % 3 == 0 && (countryCode in setOf("IRQ", "EGY", "KSA", "MAR", "ALG", "TUR", "JOR", "ESP", "ITA") || (seed % 5 == 0))
    val hasStubble = !hasBeard && (seed / 13) % 2 == 0

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF18313D), Color(0xFF0A161C))
                )
            )
            .border(1.3.dp, borderColor, CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            // Subtle floodlight halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(kitPrimary.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.36f),
                    radius = w * 0.55f
                )
            )

            // Shoulders / Club Kit Jersey
            val shoulderPath = Path().apply {
                moveTo(w * 0.10f, h * 1.02f)
                quadraticTo(w * 0.16f, h * 0.72f, w * 0.50f, h * 0.72f)
                quadraticTo(w * 0.84f, h * 0.72f, w * 0.90f, h * 1.02f)
                close()
            }
            drawPath(shoulderPath, kitPrimary)
            // Collar accent
            drawArc(
                color = kitSecondary,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(w * 0.35f, h * 0.67f),
                size = Size(w * 0.30f, h * 0.16f)
            )

            // Neck
            drawRoundRect(
                color = skinShadow,
                topLeft = Offset(w * 0.41f, h * 0.60f),
                size = Size(w * 0.18f, h * 0.18f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
            )

            // Ears
            drawOval(skinShadow, Offset(w * 0.25f, h * 0.39f), Size(w * 0.09f, h * 0.14f))
            drawOval(skinShadow, Offset(w * 0.66f, h * 0.39f), Size(w * 0.09f, h * 0.14f))

            // Head shape
            drawOval(
                color = skin,
                topLeft = Offset(w * 0.29f, h * 0.20f),
                size = Size(w * 0.42f, h * 0.47f)
            )

            // Hair Styles (6 distinct crisp cuts)
            when (hairStyle) {
                0 -> { // Modern fade crop
                    drawArc(hair, 180f, 180f, true, Offset(w * 0.28f, h * 0.16f), Size(w * 0.44f, h * 0.30f))
                    drawRoundRect(hair, Offset(w * 0.31f, h * 0.18f), Size(w * 0.38f, h * 0.10f), CornerRadius(w * 0.06f))
                }
                1 -> { // Swept quiff
                    drawArc(hair, 175f, 190f, true, Offset(w * 0.27f, h * 0.14f), Size(w * 0.46f, h * 0.32f))
                    val quiff = Path().apply {
                        moveTo(w * 0.29f, h * 0.28f)
                        quadraticTo(w * 0.50f, h * 0.10f, w * 0.72f, h * 0.22f)
                        lineTo(w * 0.68f, h * 0.30f)
                        quadraticTo(w * 0.48f, h * 0.22f, w * 0.30f, h * 0.31f)
                        close()
                    }
                    drawPath(quiff, hair)
                }
                2 -> { // Tight buzz / short
                    drawArc(hair.copy(alpha = 0.85f), 185f, 170f, true, Offset(w * 0.29f, h * 0.19f), Size(w * 0.42f, h * 0.24f))
                }
                3 -> { // Curly volume top
                    val centers = listOf(0.35f, 0.43f, 0.50f, 0.57f, 0.65f)
                    centers.forEachIndexed { i, cx ->
                        val cy = if (i == 2) 0.19f else if (i == 1 || i == 3) 0.21f else 0.24f
                        drawCircle(hair, w * 0.085f, Offset(w * cx, h * cy))
                    }
                }
                4 -> { // Classic side part
                    drawArc(hair, 180f, 180f, true, Offset(w * 0.28f, h * 0.17f), Size(w * 0.44f, h * 0.29f))
                    drawLine(skin.copy(alpha = 0.6f), Offset(w * 0.38f, h * 0.21f), Offset(w * 0.36f, h * 0.29f), strokeWidth = w * 0.015f)
                }
                else -> { // Tapered medium waves
                    drawArc(hair, 165f, 210f, true, Offset(w * 0.26f, h * 0.15f), Size(w * 0.48f, h * 0.34f))
                    drawOval(skin, Offset(w * 0.31f, h * 0.28f), Size(w * 0.38f, h * 0.38f))
                }
            }

            // Beard or stubble
            if (hasBeard) {
                drawArc(
                    color = hair.copy(alpha = 0.90f),
                    startAngle = 12f,
                    sweepAngle = 156f,
                    useCenter = true,
                    topLeft = Offset(w * 0.305f, h * 0.44f),
                    size = Size(w * 0.39f, h * 0.23f)
                )
                drawRoundRect(
                    color = hair.copy(alpha = 0.85f),
                    topLeft = Offset(w * 0.41f, h * 0.515f),
                    size = Size(w * 0.18f, h * 0.032f),
                    cornerRadius = CornerRadius(w * 0.02f)
                )
            } else if (hasStubble) {
                drawArc(
                    color = hair.copy(alpha = 0.30f),
                    startAngle = 18f,
                    sweepAngle = 144f,
                    useCenter = true,
                    topLeft = Offset(w * 0.315f, h * 0.46f),
                    size = Size(w * 0.37f, h * 0.20f)
                )
            }

            // Eyebrows
            val browColor = hair.copy(alpha = 0.92f)
            drawLine(browColor, Offset(w * 0.36f, h * 0.395f), Offset(w * 0.455f, h * 0.402f), strokeWidth = w * 0.024f)
            drawLine(browColor, Offset(w * 0.545f, h * 0.402f), Offset(w * 0.64f, h * 0.395f), strokeWidth = w * 0.024f)

            // Eyes
            drawOval(Color.White, Offset(w * 0.37f, h * 0.42f), Size(w * 0.08f, h * 0.048f))
            drawOval(Color.White, Offset(w * 0.55f, h * 0.42f), Size(w * 0.08f, h * 0.048f))
            val eyeColor = Color(0xFF1F1B18)
            drawCircle(eyeColor, w * 0.022f, Offset(w * 0.41f, h * 0.444f))
            drawCircle(eyeColor, w * 0.022f, Offset(w * 0.59f, h * 0.444f))

            // Nose subtle shading
            drawLine(skinShadow, Offset(w * 0.50f, h * 0.43f), Offset(w * 0.485f, h * 0.505f), strokeWidth = w * 0.018f)
            drawLine(skinShadow, Offset(w * 0.485f, h * 0.505f), Offset(w * 0.52f, h * 0.508f), strokeWidth = w * 0.018f)

            // Mouth / confident expression
            val mouthColor = Color(0xFF8C4A42)
            drawLine(
                color = mouthColor,
                start = Offset(w * 0.435f, h * 0.555f),
                end = Offset(w * 0.565f, h * 0.552f),
                strokeWidth = w * 0.024f
            )
        }
    }
}
