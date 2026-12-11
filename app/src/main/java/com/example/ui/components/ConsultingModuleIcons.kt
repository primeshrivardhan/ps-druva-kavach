package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AnimatedSchedule2DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 104.dp
) {
    val transition = rememberInfiniteTransition(label = "schedule_2d_anim")
    val handAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "clock_hand"
    )
    val tiltAngle by transition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "card_tilt"
    )
    val checkWave by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "check_wave"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Schedule 2D animated icon" }
    ) {
        val w = this.size.width
        val h = this.size.height

        // Subtle soft aura shadow (zero box border or circular container)
        drawOval(
            color = Color(0xFF1D4ED8).copy(alpha = 0.14f),
            topLeft = Offset(w * 0.20f, h * 0.84f),
            size = Size(w * 0.56f, h * 0.09f)
        )

        rotate(degrees = tiltAngle, pivot = Offset(w * 0.46f, h * 0.50f)) {
            // Back stacked card for depth
            drawRoundRect(
                color = Color(0xFFDBEAFE),
                topLeft = Offset(w * 0.16f, h * 0.22f),
                size = Size(w * 0.58f, h * 0.56f),
                cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
            )

            // Foreground calendar / spray schedule board
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.12f, h * 0.18f),
                size = Size(w * 0.60f, h * 0.58f),
                cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFF1D4ED8), Color(0xFF0284C7))),
                topLeft = Offset(w * 0.12f, h * 0.18f),
                size = Size(w * 0.60f, h * 0.17f),
                cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
            )
            drawRoundRect(
                color = Color(0xFF1E40AF),
                topLeft = Offset(w * 0.12f, h * 0.18f),
                size = Size(w * 0.60f, h * 0.58f),
                cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                style = Stroke(width = 2.2.dp.toPx())
            )

            // Rings
            listOf(0.28f, 0.56f).forEach { rx ->
                drawLine(
                    color = Color(0xFF0F172A),
                    start = Offset(w * rx, h * 0.12f),
                    end = Offset(w * rx, h * 0.24f),
                    strokeWidth = 3.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Animated checklist bars inside calendar
            val rowYs = listOf(0.43f, 0.55f, 0.67f)
            rowYs.forEachIndexed { idx, ry ->
                val highlight = ((checkWave * 3f) - idx).coerceIn(0.35f, 1f)
                drawCircle(
                    color = Color(0xFF16A34A).copy(alpha = highlight),
                    radius = w * 0.032f,
                    center = Offset(w * 0.24f, h * ry)
                )
                drawLine(
                    color = Color(0xFF334155).copy(alpha = 0.65f * highlight),
                    start = Offset(w * 0.31f, h * ry),
                    end = Offset(w * (0.58f - idx * 0.04f), h * ry),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Floating golden-emerald timer orb on bottom right
        val clockCenter = Offset(w * 0.74f, h * 0.68f)
        val clockRadius = w * 0.17f
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFBBF24), Color(0xFFD97706))),
            radius = clockRadius,
            center = clockCenter
        )
        drawCircle(
            color = Color.White,
            radius = clockRadius,
            center = clockCenter,
            style = Stroke(width = 2.4.dp.toPx())
        )
        rotate(degrees = handAngle, pivot = clockCenter) {
            drawLine(
                color = Color.White,
                start = clockCenter,
                end = Offset(clockCenter.x, clockCenter.y - clockRadius * 0.65f),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        drawCircle(color = Color.White, radius = clockRadius * 0.16f, center = clockCenter)
    }
}

@Composable
fun AnimatedProduct2DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 104.dp
) {
    val transition = rememberInfiniteTransition(label = "product_2d_anim")
    val floatOffset by transition.animateFloat(
        initialValue = -0.035f,
        targetValue = 0.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )
    val mistPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mist_phase"
    )
    val leafSway by transition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "leaf_sway"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Product 2D animated icon" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val dy = floatOffset * h

        // Floating ground shadow
        drawOval(
            color = Color(0xFFD97706).copy(alpha = 0.16f),
            topLeft = Offset(w * 0.18f, h * 0.86f),
            size = Size(w * 0.64f, h * 0.08f)
        )

        // Isometric glowing gold agro box (back-left)
        val boxTop = Path().apply {
            moveTo(w * 0.38f, h * 0.34f + dy)
            lineTo(w * 0.60f, h * 0.44f + dy)
            lineTo(w * 0.38f, h * 0.54f + dy)
            lineTo(w * 0.16f, h * 0.44f + dy)
            close()
        }
        val boxLeft = Path().apply {
            moveTo(w * 0.16f, h * 0.44f + dy)
            lineTo(w * 0.38f, h * 0.54f + dy)
            lineTo(w * 0.38f, h * 0.82f + dy)
            lineTo(w * 0.16f, h * 0.72f + dy)
            close()
        }
        val boxRight = Path().apply {
            moveTo(w * 0.38f, h * 0.54f + dy)
            lineTo(w * 0.60f, h * 0.44f + dy)
            lineTo(w * 0.60f, h * 0.72f + dy)
            lineTo(w * 0.38f, h * 0.82f + dy)
            close()
        }
        drawPath(boxTop, Color(0xFFFDE047))
        drawPath(boxLeft, Color(0xFFF59E0B))
        drawPath(boxRight, Color(0xFFB45309))

        // Foreground crop-care spray bottle (right)
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFECFDF5), Color(0xFFA7F3D0))),
            topLeft = Offset(w * 0.54f, h * 0.38f - dy * 0.7f),
            size = Size(w * 0.30f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )
        drawRoundRect(
            color = Color(0xFF047857),
            topLeft = Offset(w * 0.54f, h * 0.38f - dy * 0.7f),
            size = Size(w * 0.30f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            style = Stroke(width = 2.dp.toPx())
        )
        // Bottle neck + nozzle head
        drawRoundRect(
            color = Color(0xFF15803D),
            topLeft = Offset(w * 0.63f, h * 0.26f - dy * 0.7f),
            size = Size(w * 0.12f, h * 0.13f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
        drawRoundRect(
            color = Color(0xFF065F46),
            topLeft = Offset(w * 0.60f, h * 0.18f - dy * 0.7f),
            size = Size(w * 0.24f, h * 0.09f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )

        // Animated mist spray particles shooting right from nozzle
        val nozzleTip = Offset(w * 0.85f, h * 0.22f - dy * 0.7f)
        val mistAlpha = (1f - mistPhase).coerceIn(0f, 1f)
        listOf(-0.10f, 0f, 0.10f).forEach { ySpread ->
            val mx = nozzleTip.x + w * 0.12f * mistPhase
            val my = nozzleTip.y + h * ySpread * mistPhase
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = mistAlpha),
                radius = w * (0.022f + 0.014f * mistPhase),
                center = Offset(mx, my)
            )
        }

        // Swaying fresh emerald leaf rising on top of agro pack
        rotate(degrees = leafSway, pivot = Offset(w * 0.38f, h * 0.36f + dy)) {
            val leaf = Path().apply {
                moveTo(w * 0.34f, h * 0.36f + dy)
                quadraticTo(w * 0.36f, h * 0.16f + dy, w * 0.54f, h * 0.14f + dy)
                quadraticTo(w * 0.50f, h * 0.33f + dy, w * 0.34f, h * 0.36f + dy)
                close()
            }
            drawPath(leaf, Color(0xFF16A34A))
        }
    }
}

@Composable
fun AnimatedDealer2DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 104.dp
) {
    val transition = rememberInfiniteTransition(label = "dealer_2d_anim")
    val signSwing by transition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sign_swing"
    )
    val glowAlpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "window_glow"
    )
    val pinBounce by transition.animateFloat(
        initialValue = -0.025f,
        targetValue = 0.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pin_bounce"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Dealer 2D animated icon" }
    ) {
        val w = this.size.width
        val h = this.size.height

        // Ground shadow
        drawOval(
            color = Color(0xFF4F46E5).copy(alpha = 0.15f),
            topLeft = Offset(w * 0.14f, h * 0.84f),
            size = Size(w * 0.72f, h * 0.09f)
        )

        // Open storefront facade
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.17f, h * 0.38f),
            size = Size(w * 0.66f, h * 0.46f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        drawRoundRect(
            color = Color(0xFF3730A3),
            topLeft = Offset(w * 0.17f, h * 0.38f),
            size = Size(w * 0.66f, h * 0.46f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            style = Stroke(width = 2.4.dp.toPx())
        )

        // Bold striped trapezoidal canopy awning
        val awning = Path().apply {
            moveTo(w * 0.21f, h * 0.24f)
            lineTo(w * 0.79f, h * 0.24f)
            lineTo(w * 0.88f, h * 0.42f)
            lineTo(w * 0.12f, h * 0.42f)
            close()
        }
        drawPath(awning, Color(0xFF4F46E5))
        listOf(0.28f, 0.50f, 0.72f).forEach { sx ->
            drawLine(
                color = Color(0xFFE0E7FF).copy(alpha = 0.75f),
                start = Offset(w * sx, h * 0.25f),
                end = Offset(w * sx, h * 0.41f),
                strokeWidth = 3.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Warm lit shop window + tall entrance door
        drawRoundRect(
            color = Color(0xFF312E81),
            topLeft = Offset(w * 0.26f, h * 0.52f),
            size = Size(w * 0.20f, h * 0.32f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawRoundRect(
            color = Color(0xFFFDE047).copy(alpha = glowAlpha),
            topLeft = Offset(w * 0.53f, h * 0.51f),
            size = Size(w * 0.22f, h * 0.19f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawRoundRect(
            color = Color(0xFFD97706),
            topLeft = Offset(w * 0.53f, h * 0.51f),
            size = Size(w * 0.22f, h * 0.19f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
            style = Stroke(width = 1.8.dp.toPx())
        )

        // Swinging emerald hanging sign
        rotate(degrees = signSwing, pivot = Offset(w * 0.80f, h * 0.18f)) {
            drawCircle(
                color = Color(0xFF16A34A),
                radius = w * 0.085f,
                center = Offset(w * 0.80f, h * 0.18f + h * pinBounce)
            )
            drawCircle(
                color = Color.White,
                radius = w * 0.032f,
                center = Offset(w * 0.80f, h * 0.18f + h * pinBounce)
            )
        }
    }
}

@Composable
fun AnimatedConsultant2DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 104.dp
) {
    val transition = rememberInfiniteTransition(label = "consultant_2d_anim")
    val bobPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "consultant_bob"
    )
    val orbitSpark by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spark_orbit"
    )
    val badgePulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_pulse"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Consultant 2D animated icon" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val dy = bobPhase * h * 0.022f

        // Ground shadow (no bounding circle!)
        drawOval(
            color = Color(0xFF0F4C81).copy(alpha = 0.14f),
            topLeft = Offset(w * 0.18f, h * 0.85f),
            size = Size(w * 0.64f, h * 0.08f)
        )

        // Suit torso
        val torso = Path().apply {
            moveTo(w * 0.18f, h * 0.86f)
            quadraticTo(w * 0.22f, h * 0.56f + dy, w * 0.46f, h * 0.56f + dy)
            quadraticTo(w * 0.70f, h * 0.56f + dy, w * 0.74f, h * 0.86f)
            close()
        }
        drawPath(torso, Color(0xFF0B253A))

        // Gold tie & white collar
        val tie = Path().apply {
            moveTo(w * 0.42f, h * 0.57f + dy)
            lineTo(w * 0.50f, h * 0.57f + dy)
            lineTo(w * 0.46f, h * 0.79f + dy)
            close()
        }
        drawPath(tie, Color(0xFFF59E0B))

        // Head
        drawCircle(
            color = Color(0xFFDBA076),
            radius = w * 0.135f,
            center = Offset(w * 0.46f, h * 0.39f + dy)
        )
        drawArc(
            color = Color(0xFF0F172A),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.325f, h * 0.23f + dy),
            size = Size(w * 0.27f, h * 0.20f)
        )

        // Floating field advisory clipboard / tablet on right
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.60f, h * 0.46f - dy * 0.6f),
            size = Size(w * 0.26f, h * 0.34f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawRoundRect(
            color = Color(0xFF0F4C81),
            topLeft = Offset(w * 0.60f, h * 0.46f - dy * 0.6f),
            size = Size(w * 0.26f, h * 0.34f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
            style = Stroke(width = 2.dp.toPx())
        )
        drawLine(
            color = Color(0xFF16A34A),
            start = Offset(w * 0.65f, h * 0.56f - dy * 0.6f),
            end = Offset(w * 0.80f, h * 0.56f - dy * 0.6f),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF64748B),
            start = Offset(w * 0.65f, h * 0.66f - dy * 0.6f),
            end = Offset(w * 0.78f, h * 0.66f - dy * 0.6f),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Emerald expert badge + orbiting gold spark
        val badgeCenter = Offset(w * 0.74f, h * 0.24f)
        drawCircle(
            color = Color(0xFF16A34A),
            radius = w * 0.10f * badgePulse,
            center = badgeCenter
        )
        val check = Path().apply {
            moveTo(badgeCenter.x - w * 0.045f, badgeCenter.y)
            lineTo(badgeCenter.x - w * 0.01f, badgeCenter.y + h * 0.035f)
            lineTo(badgeCenter.x + w * 0.05f, badgeCenter.y - h * 0.035f)
        }
        drawPath(
            path = check,
            color = Color.White,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val rad = orbitSpark * PI / 180.0
        val sparkDist = w * 0.16f
        drawCircle(
            color = Color(0xFFFBBF24),
            radius = w * 0.025f,
            center = Offset(
                x = badgeCenter.x + (sparkDist * cos(rad)).toFloat(),
                y = badgeCenter.y + (sparkDist * sin(rad)).toFloat()
            )
        )
    }
}

@Composable
fun AnimatedAddFarmerIcon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = Color.White,
    plusBadgeColor: Color = Color(0xFFFDE047)
) {
    val transition = rememberInfiniteTransition(label = "add_farmer_btn")
    val plusPulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "plus_pulse"
    )
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Add Farmer icon" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 1.7.dp.toPx()

        // Straw hat brim + crown
        drawLine(
            color = tint,
            start = Offset(w * 0.14f, h * 0.30f),
            end = Offset(w * 0.62f, h * 0.30f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.24f, h * 0.12f),
            size = Size(w * 0.28f, h * 0.28f)
        )
        // Farmer head
        drawCircle(
            color = tint,
            radius = w * 0.13f,
            center = Offset(w * 0.38f, h * 0.44f),
            style = Stroke(width = stroke)
        )
        // Farmer shoulders arc
        drawArc(
            color = tint,
            startAngle = 190f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(w * 0.12f, h * 0.60f),
            size = Size(w * 0.50f, h * 0.46f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        // Pulsing "+" badge on top-right
        val pCenter = Offset(w * 0.78f, h * 0.28f)
        val arm = w * 0.14f * plusPulse
        drawCircle(
            color = plusBadgeColor.copy(alpha = 0.25f),
            radius = arm * 1.45f,
            center = pCenter
        )
        drawLine(
            color = plusBadgeColor,
            start = Offset(pCenter.x - arm, pCenter.y),
            end = Offset(pCenter.x + arm, pCenter.y),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = plusBadgeColor,
            start = Offset(pCenter.x, pCenter.y - arm),
            end = Offset(pCenter.x, pCenter.y + arm),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun AnimatedAddCropIcon(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = Color(0xFF15803D),
    accentTint: Color = Color(0xFF0D9488)
) {
    val transition = rememberInfiniteTransition(label = "add_crop_tractor_btn")
    val bounceY by transition.animateFloat(
        initialValue = -0.02f,
        targetValue = 0.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tractor_bounce"
    )
    val plusPulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crop_plus_pulse"
    )
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Add Crop icon" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 1.65.dp.toPx()
        val dy = bounceY * h

        // Tractor cab + hood silhouette
        val body = Path().apply {
            moveTo(w * 0.14f, h * 0.62f + dy)
            lineTo(w * 0.14f, h * 0.34f + dy)
            lineTo(w * 0.38f, h * 0.34f + dy)
            lineTo(w * 0.44f, h * 0.46f + dy)
            lineTo(w * 0.66f, h * 0.48f + dy)
            lineTo(w * 0.66f, h * 0.64f + dy)
            close()
        }
        drawPath(body, tint.copy(alpha = 0.20f))
        drawPath(body, tint, style = Stroke(width = stroke, join = StrokeJoin.Round))

        // Exhaust stack
        drawLine(
            color = tint,
            start = Offset(w * 0.54f, h * 0.47f + dy),
            end = Offset(w * 0.54f, h * 0.31f + dy),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        // Rear large wheel & front small wheel
        drawCircle(
            color = Color.White,
            radius = w * 0.14f,
            center = Offset(w * 0.25f, h * 0.72f)
        )
        drawCircle(
            color = tint,
            radius = w * 0.14f,
            center = Offset(w * 0.25f, h * 0.72f),
            style = Stroke(width = stroke)
        )
        drawCircle(
            color = accentTint,
            radius = w * 0.045f,
            center = Offset(w * 0.25f, h * 0.72f)
        )
        drawCircle(
            color = Color.White,
            radius = w * 0.095f,
            center = Offset(w * 0.60f, h * 0.76f)
        )
        drawCircle(
            color = tint,
            radius = w * 0.095f,
            center = Offset(w * 0.60f, h * 0.76f),
            style = Stroke(width = stroke)
        )

        // Soil ground line
        drawLine(
            color = accentTint.copy(alpha = 0.75f),
            start = Offset(w * 0.08f, h * 0.87f),
            end = Offset(w * 0.74f, h * 0.87f),
            strokeWidth = stroke * 0.9f,
            cap = StrokeCap.Round
        )

        // Pulsing "+" badge top-right
        val pCenter = Offset(w * 0.81f, h * 0.25f)
        val arm = w * 0.135f * plusPulse
        drawCircle(
            color = accentTint.copy(alpha = 0.22f),
            radius = arm * 1.45f,
            center = pCenter
        )
        drawLine(
            color = accentTint,
            start = Offset(pCenter.x - arm, pCenter.y),
            end = Offset(pCenter.x + arm, pCenter.y),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = accentTint,
            start = Offset(pCenter.x, pCenter.y - arm),
            end = Offset(pCenter.x, pCenter.y + arm),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun AnimatedCropNumberBadge(
    number: Int,
    accentColor: Color = Color(0xFF15803D),
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "crop_idx_$number")
    val ringScale by transition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )
    androidx.compose.foundation.layout.Box(
        contentAlignment = androidx.compose.ui.Alignment.Center,
        modifier = modifier
            .size(28.dp)
            .semantics { contentDescription = "Crop number $number" }
    ) {
        Canvas(modifier = Modifier.size(28.dp)) {
            val r = (this.size.minDimension / 2f) * 0.88f
            drawCircle(
                color = accentColor.copy(alpha = 0.14f),
                radius = r * ringScale,
                center = center
            )
            drawCircle(
                color = accentColor,
                radius = r * 0.78f,
                center = center
            )
        }
        androidx.compose.material3.Text(
            text = number.toString(),
            color = Color.White,
            style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
            fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold
        )
    }
}

@Composable
fun AnimatedAddDealerIcon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = Color.White,
    plusBadgeColor: Color = Color(0xFFFDE047)
) {
    val transition = rememberInfiniteTransition(label = "add_dealer_btn")
    val plusPulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dealer_plus_pulse"
    )
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Add Dealer icon" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 1.65.dp.toPx()

        // Compact storefront awning
        val roof = Path().apply {
            moveTo(w * 0.18f, h * 0.24f)
            lineTo(w * 0.62f, h * 0.24f)
            lineTo(w * 0.70f, h * 0.42f)
            lineTo(w * 0.10f, h * 0.42f)
            close()
        }
        drawPath(roof, tint.copy(alpha = 0.28f))
        drawPath(roof, tint, style = Stroke(width = stroke, join = StrokeJoin.Round))

        // Store box body & door
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.42f),
            size = Size(w * 0.52f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
            style = Stroke(width = stroke)
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.34f, h * 0.86f),
            end = Offset(w * 0.34f, h * 0.58f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        // Pulsing "+" top right
        val pCenter = Offset(w * 0.80f, h * 0.28f)
        val arm = w * 0.135f * plusPulse
        drawCircle(plusBadgeColor.copy(alpha = 0.24f), radius = arm * 1.45f, center = pCenter)
        drawLine(plusBadgeColor, Offset(pCenter.x - arm, pCenter.y), Offset(pCenter.x + arm, pCenter.y), stroke, StrokeCap.Round)
        drawLine(plusBadgeColor, Offset(pCenter.x, pCenter.y - arm), Offset(pCenter.x, pCenter.y + arm), stroke, StrokeCap.Round)
    }
}

@Composable
fun AnimatedAddProductIcon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = Color.White,
    plusBadgeColor: Color = Color(0xFFFEF08A)
) {
    val transition = rememberInfiniteTransition(label = "add_product_btn")
    val plusPulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "product_plus_pulse"
    )
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Add Product icon" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 1.65.dp.toPx()

        // Bottle cap & body
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.30f, h * 0.16f),
            size = Size(w * 0.20f, h * 0.14f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.18f),
            topLeft = Offset(w * 0.20f, h * 0.32f),
            size = Size(w * 0.40f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.20f, h * 0.32f),
            size = Size(w * 0.40f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
            style = Stroke(width = stroke)
        )
        // Label line on bottle
        drawLine(
            color = tint,
            start = Offset(w * 0.29f, h * 0.56f),
            end = Offset(w * 0.51f, h * 0.56f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        val pCenter = Offset(w * 0.79f, h * 0.30f)
        val arm = w * 0.135f * plusPulse
        drawCircle(plusBadgeColor.copy(alpha = 0.25f), radius = arm * 1.45f, center = pCenter)
        drawLine(plusBadgeColor, Offset(pCenter.x - arm, pCenter.y), Offset(pCenter.x + arm, pCenter.y), stroke, StrokeCap.Round)
        drawLine(plusBadgeColor, Offset(pCenter.x, pCenter.y - arm), Offset(pCenter.x, pCenter.y + arm), stroke, StrokeCap.Round)
    }
}

@Composable
fun AnimatedAddConsultantIcon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = Color.White,
    plusBadgeColor: Color = Color(0xFF86EFAC)
) {
    val transition = rememberInfiniteTransition(label = "add_consultant_btn")
    val plusPulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "consultant_plus_pulse"
    )
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Add Consultant icon" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 1.65.dp.toPx()

        // Advisor head & shoulders + collar V
        drawCircle(
            color = tint,
            radius = w * 0.15f,
            center = Offset(w * 0.38f, h * 0.34f),
            style = Stroke(width = stroke)
        )
        drawArc(
            color = tint,
            startAngle = 190f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(w * 0.12f, h * 0.56f),
            size = Size(w * 0.52f, h * 0.50f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        val tie = Path().apply {
            moveTo(w * 0.35f, h * 0.58f)
            lineTo(w * 0.41f, h * 0.58f)
            lineTo(w * 0.38f, h * 0.78f)
            close()
        }
        drawPath(tie, plusBadgeColor)

        val pCenter = Offset(w * 0.79f, h * 0.28f)
        val arm = w * 0.135f * plusPulse
        drawCircle(plusBadgeColor.copy(alpha = 0.25f), radius = arm * 1.45f, center = pCenter)
        drawLine(plusBadgeColor, Offset(pCenter.x - arm, pCenter.y), Offset(pCenter.x + arm, pCenter.y), stroke, StrokeCap.Round)
        drawLine(plusBadgeColor, Offset(pCenter.x, pCenter.y - arm), Offset(pCenter.x, pCenter.y + arm), stroke, StrokeCap.Round)
    }
}

@Composable
fun AnimatedAddScheduleIcon(
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    tint: Color = Color.White,
    plusBadgeColor: Color = Color(0xFFFDE047)
) {
    val transition = rememberInfiniteTransition(label = "add_schedule_btn")
    val plusPulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "schedule_plus_pulse"
    )
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Add Schedule" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 1.65.dp.toPx()

        // Calendar page body
        drawRoundRect(
            color = tint.copy(alpha = 0.18f),
            topLeft = Offset(w * 0.12f, h * 0.26f),
            size = Size(w * 0.56f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.12f, h * 0.26f),
            size = Size(w * 0.56f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
            style = Stroke(width = stroke)
        )
        // Header strip + top rings
        drawLine(
            color = tint,
            start = Offset(w * 0.14f, h * 0.43f),
            end = Offset(w * 0.66f, h * 0.43f),
            strokeWidth = stroke
        )
        drawLine(tint, Offset(w * 0.26f, h * 0.16f), Offset(w * 0.26f, h * 0.30f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.52f, h * 0.16f), Offset(w * 0.52f, h * 0.30f), stroke, StrokeCap.Round)

        // Two compact schedule check lines inside calendar
        drawLine(tint, Offset(w * 0.23f, h * 0.57f), Offset(w * 0.55f, h * 0.57f), stroke * 0.9f, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.23f, h * 0.71f), Offset(w * 0.46f, h * 0.71f), stroke * 0.9f, StrokeCap.Round)

        // Pulsing "+" badge top-right
        val pCenter = Offset(w * 0.80f, h * 0.26f)
        val arm = w * 0.14f * plusPulse
        drawCircle(plusBadgeColor.copy(alpha = 0.25f), radius = arm * 1.45f, center = pCenter)
        drawLine(plusBadgeColor, Offset(pCenter.x - arm, pCenter.y), Offset(pCenter.x + arm, pCenter.y), stroke, StrokeCap.Round)
        drawLine(plusBadgeColor, Offset(pCenter.x, pCenter.y - arm), Offset(pCenter.x, pCenter.y + arm), stroke, StrokeCap.Round)
    }
}
