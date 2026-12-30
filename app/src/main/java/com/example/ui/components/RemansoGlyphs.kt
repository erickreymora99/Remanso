package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PublicDomainQuote
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CreamText
import com.example.ui.theme.MidnightDeep
import com.example.ui.theme.MistText
import com.example.ui.theme.SagePrimary
import kotlin.math.PI
import kotlin.math.sin

/**
 * Quiet 24-hour circadian horizon arc showing where the sun/amber orb rests right now
 * without stressful digital clock numbers, with delicate dawn/noon/dusk ticks.
 */
@Composable
fun CircadianHorizonArc(
    hourOfDay: Int,
    modifier: Modifier = Modifier
) {
    val targetProgress = (hourOfDay.coerceIn(0, 23)) / 24f
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 120f),
        label = "circadian_orb_progress"
    )
    Canvas(modifier = modifier.height(16.dp).fillMaxWidth()) {
        val w = size.width
        val h = size.height
        val horizonY = h * 0.84f
        val leftX = 2.dp.toPx()
        val rightX = w - 2.dp.toPx()
        val span = rightX - leftX

        // Whisper-thin horizon rule with feathered ends
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    MistText.copy(alpha = 0.24f),
                    MistText.copy(alpha = 0.24f),
                    Color.Transparent
                ),
                startX = leftX,
                endX = rightX
            ),
            start = Offset(leftX, horizonY),
            end = Offset(rightX, horizonY),
            strokeWidth = 0.8.dp.toPx()
        )

        // Subtle dawn (06h), noon (12h), dusk (18h) hairline notches
        listOf(0.25f, 0.50f, 0.75f).forEach { frac ->
            val tx = leftX + span * frac
            val tickH = if (frac == 0.50f) 3.dp.toPx() else 2.dp.toPx()
            drawLine(
                color = MistText.copy(alpha = 0.24f),
                start = Offset(tx, horizonY - tickH * 0.4f),
                end = Offset(tx, horizonY + tickH * 0.6f),
                strokeWidth = 0.75.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Subtle arc across the day
        val arcPath = Path().apply {
            moveTo(leftX, horizonY)
            quadraticTo(w / 2f, -h * 0.40f, rightX, horizonY)
        }
        drawPath(
            path = arcPath,
            color = SagePrimary.copy(alpha = 0.28f),
            style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
        )

        // Soft glowing amber orb along the day arc (00:00 left -> 12:00 peak -> 23:59 right)
        val bx = leftX + span * progress
        val arcLift = sin(progress * PI).toFloat()
        val by = horizonY - arcLift * (h * 0.66f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    AmberAccent.copy(alpha = 0.34f),
                    AmberAccent.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(bx, by),
                radius = 7.dp.toPx()
            ),
            radius = 7.dp.toPx(),
            center = Offset(bx, by)
        )
        drawCircle(
            color = AmberSoft,
            radius = 2.3.dp.toPx(),
            center = Offset(bx, by)
        )
    }
}

/**
 * Editorial sanctuary masthead card showcasing the hand-painted gouache refuge artwork
 * seamlessly feathered into the night surface, gallery-framed by a subtle inner sheen hairline.
 */
@Composable
fun SanctuaryEditorialBanner(
    quote: PublicDomainQuote?,
    cue: String,
    batterySaver: Boolean,
    hourOfDay: Int = 20,
    modifier: Modifier = Modifier
) {
    val edgeTint = when (hourOfDay) {
        in 6..10 -> Color(0xFF1A1B24)
        in 11..16 -> Color(0xFF0C1822)
        in 17..18 -> Color(0xFF1C131C)
        in 19..22 -> Color(0xFF091321)
        else -> Color(0xFF060812)
    }
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (batterySaver) 124.dp else 198.dp)
            .clip(shape)
            .background(if (batterySaver) MidnightDeep else Color.Transparent)
            .border(
                width = 0.6.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        AmberSoft.copy(alpha = if (batterySaver) 0.14f else 0.24f),
                        MistText.copy(alpha = 0.08f),
                        Color.Transparent
                    )
                ),
                shape = shape
            )
    ) {
        if (!batterySaver) {
            val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_refugio) else null
            AsyncImage(
                model = R.drawable.img_hero_refugio,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Seamless multi-axis vignette feathering so the artwork melts into the living sky
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to edgeTint.copy(alpha = 0.70f),
                                0.24f to edgeTint.copy(alpha = 0.12f),
                                0.56f to edgeTint.copy(alpha = 0.42f),
                                1.0f to edgeTint.copy(alpha = 0.94f)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to edgeTint.copy(alpha = 0.56f),
                                0.16f to Color.Transparent,
                                0.84f to Color.Transparent,
                                1.0f to edgeTint.copy(alpha = 0.56f)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Text(
                text = cue.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                color = AmberAccent.copy(alpha = 0.92f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Crossfade(
                targetState = quote,
                animationSpec = tween(durationMillis = 520),
                label = "banner_quote_fade"
            ) { currentQuote ->
                Column {
                    if (currentQuote != null) {
                        Text(
                            text = "«${currentQuote.text}»",
                            style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic),
                            color = CreamText,
                            maxLines = 3
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "— ${currentQuote.author}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MistText.copy(alpha = 0.86f)
                        )
                    } else {
                        Text(
                            text = "Tu espacio calmo, sin prisa.",
                            style = MaterialTheme.typography.headlineSmall.copy(fontStyle = FontStyle.Italic),
                            color = CreamText
                        )
                    }
                }
            }
        }
    }
}

/**
 * Bespoke monoline crescent moon + starlet glyph (1.55dp rounded stroke) matching the rest
 * of the chamber top chrome so Penumbra blends seamlessly with Wave, Sigh, and Menu.
 */
@Composable
fun PenumbraMoonGlyph(
    color: Color,
    accent: Color = AmberAccent,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(21.dp)) {
        val stroke = 1.55.dp.toPx()
        val w = size.width
        val h = size.height
        val moonPath = Path().apply {
            moveTo(w * 0.62f, h * 0.16f)
            cubicTo(
                w * 0.24f, h * 0.18f,
                w * 0.16f, h * 0.68f,
                w * 0.48f, h * 0.82f
            )
            cubicTo(
                w * 0.66f, h * 0.90f,
                w * 0.84f, h * 0.78f,
                w * 0.86f, h * 0.62f
            )
            cubicTo(
                w * 0.62f, h * 0.68f,
                w * 0.44f, h * 0.46f,
                w * 0.62f, h * 0.16f
            )
            close()
        }
        drawPath(
            path = moonPath,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(
            color = accent.copy(alpha = 0.82f),
            radius = 1.25.dp.toPx(),
            center = Offset(w * 0.78f, h * 0.26f)
        )
    }
}

/**
 * Bespoke architectural arch-and-keyhole monoline glyph for PinLockScreen.
 */
@Composable
fun SanctuaryArchLockGlyph(
    color: Color,
    accent: Color = AmberAccent,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(28.dp)) {
        val stroke = 1.55.dp.toPx()
        val w = size.width
        val h = size.height
        // Calm rounded arch chamber
        val arch = Path().apply {
            moveTo(w * 0.22f, h * 0.86f)
            lineTo(w * 0.22f, h * 0.48f)
            cubicTo(w * 0.22f, h * 0.16f, w * 0.78f, h * 0.16f, w * 0.78f, h * 0.48f)
            lineTo(w * 0.78f, h * 0.86f)
            close()
        }
        drawPath(
            path = arch,
            color = color.copy(alpha = 0.82f),
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(
            color = accent.copy(alpha = 0.90f),
            radius = 2.1.dp.toPx(),
            center = Offset(w * 0.50f, h * 0.52f)
        )
        drawLine(
            color = accent.copy(alpha = 0.75f),
            start = Offset(w * 0.50f, h * 0.58f),
            end = Offset(w * 0.50f, h * 0.72f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Bespoke monoline acoustic wave glyph (1.6dp rounded stroke) that flows smoothly like
 * calm chamber sound when real audio is playing.
 */
@Composable
fun ResonanceWaveGlyph(
    color: Color,
    isActive: Boolean,
    animateMotion: Boolean = true,
    modifier: Modifier = Modifier
) {
    val phase = if (isActive && animateMotion) {
        val transition = rememberInfiniteTransition(label = "wave_flow")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
        value
    } else 0f

    Canvas(modifier = modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.6.dp.toPx()
        val cy = h / 2f
        val amp = h * (if (isActive) 0.30f else 0.17f)
        val path = Path()
        val steps = 20
        for (i in 0..steps) {
            val u = i.toFloat() / steps.toFloat()
            val x = w * (0.12f + u * 0.76f)
            // Taper smoothly to zero at both endpoints so the stroke breathes organically
            val envelope = sin(u * PI).toFloat()
            val y = cy - sin(u * 2f * PI + phase).toFloat() * amp * envelope
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/**
 * Bespoke monoline breathing glyph: two nested organic arcs representing the physiological sigh,
 * pulsing with an unhurried inhale/exhale whisper when ambient motion is enabled.
 */
@Composable
fun SighArcsGlyph(
    color: Color,
    animateBreath: Boolean = false,
    modifier: Modifier = Modifier
) {
    val pulse = if (animateBreath) {
        val transition = rememberInfiniteTransition(label = "sigh_glyph_breath")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4400),
                repeatMode = RepeatMode.Reverse
            ),
            label = "sigh_glyph_pulse"
        )
        value
    } else 0.5f

    Canvas(modifier = modifier.size(22.dp)) {
        val stroke = 1.6.dp.toPx()
        val cx = size.width / 2f
        val cy = size.height * 0.62f
        val outerFrac = 0.76f + pulse * 0.08f
        val innerFrac = 0.44f + pulse * 0.07f
        drawArc(
            color = color.copy(alpha = 0.85f + pulse * 0.15f),
            startAngle = 195f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(cx - size.width * (outerFrac / 2f), cy - size.height * (outerFrac / 2f)),
            size = Size(size.width * outerFrac, size.height * outerFrac),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = color.copy(alpha = 0.52f + pulse * 0.22f),
            startAngle = 205f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(cx - size.width * (innerFrac / 2f), cy - size.height * (innerFrac / 2f)),
            size = Size(size.width * innerFrac, size.height * innerFrac),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
}

/**
 * Minimalist architectural panel glyph (staggered hairlines + subtle amber dot).
 */
@Composable
fun DiscreetMenuGlyph(
    color: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(22.dp)) {
        val stroke = 1.55.dp.toPx()
        val left = size.width * 0.16f
        val right = size.width * 0.84f
        drawLine(color, Offset(left, size.height * 0.30f), Offset(right, size.height * 0.30f), stroke, StrokeCap.Round)
        drawLine(color, Offset(left, size.height * 0.52f), Offset(right * 0.78f, size.height * 0.52f), stroke, StrokeCap.Round)
        drawLine(color, Offset(left, size.height * 0.74f), Offset(right * 0.62f, size.height * 0.74f), stroke, StrokeCap.Round)
        drawCircle(accent, radius = 1.9.dp.toPx(), center = Offset(right * 0.94f, size.height * 0.74f))
    }
}

/**
 * Slender upward arrow glyph for floating pill composer.
 */
@Composable
fun SendArrowGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(19.dp)) {
        val stroke = 1.75.dp.toPx()
        val cx = size.width / 2f
        val top = size.height * 0.18f
        val bot = size.height * 0.82f
        drawLine(color, Offset(cx, bot), Offset(cx, top), stroke, StrokeCap.Round)
        val head = Path().apply {
            moveTo(cx - size.width * 0.25f, top + size.height * 0.24f)
            lineTo(cx, top)
            lineTo(cx + size.width * 0.25f, top + size.height * 0.24f)
        }
        drawPath(head, color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
