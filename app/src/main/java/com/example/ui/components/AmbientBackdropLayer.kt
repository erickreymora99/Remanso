package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.data.BackdropStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Jetpack Compose Canvas ambient layer tailored specifically to each painted gouache scene.
 * Reads a single monotonic clock inside DrawScope, pauses cleanly in background via Lifecycle,
 * attenuates luminance gently after dusk, and uses zero RuntimeShaders for rock-solid rendering.
 */
@Composable
fun AmbientBackdropLayer(
    style: BackdropStyle,
    motionScale: Float,
    hourOfDay: Int = 22,
    tiltOffset: Offset = Offset.Zero,
    modifier: Modifier = Modifier
) {
    if (motionScale <= 0.01f) return

    val resolvedStyle = if (style == BackdropStyle.AUTO) BackdropStyle.NOCTURNO else style
    val lifecycleOwner = LocalLifecycleOwner.current
    val timeState = remember(resolvedStyle) { mutableFloatStateOf(0f) }

    // Pause frame ticking immediately whenever app leaves RESUMED (battery & thermal hygiene)
    LaunchedEffect(resolvedStyle, motionScale, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var lastNanos = 0L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (lastNanos != 0L) {
                        val deltaSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                        timeState.floatValue += deltaSec * motionScale
                    }
                    lastNanos = frameNanos
                }
            }
        }
    }

    val nocturnalSeeds = remember { buildNocturnalSeeds() }
    val dawnSeeds = remember { buildDawnSeeds() }
    val duskSeeds = remember { buildDuskSeeds() }
    val lateNightSeeds = remember { buildLateNightSeeds() }
    val rainSeeds = remember { buildRainSeeds() }
    val solidSeeds = remember { buildSolidSeeds() }
    val paperGrain = remember { buildPaperGrainSeeds() }
    val ambientBokeh = remember { buildAmbientBokehSeeds() }

    val duskWarmth = hourOfDay in 17..19 && resolvedStyle != BackdropStyle.ATARDECER
    val nightDimFactor = if (hourOfDay >= 22 || hourOfDay <= 4) 0.76f else 1f

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                // Slightly faster parallax plane than the painted horizon creates natural depth
                val shift = 13.dp.toPx() * motionScale.coerceIn(0.4f, 1f)
                translationX = tiltOffset.x * shift
                translationY = tiltOffset.y * shift
            }
    ) {
        val t = timeState.floatValue
        when (resolvedStyle) {
            BackdropStyle.NOCTURNO, BackdropStyle.AUTO -> drawNocturnalAtmosphere(t, nocturnalSeeds, nightDimFactor)
            BackdropStyle.AMANECER -> drawDawnAtmosphere(t, dawnSeeds, hourOfDay)
            BackdropStyle.ATARDECER -> drawDuskAtmosphere(t, duskSeeds)
            BackdropStyle.MADRUGADA -> drawLateNightCabinAtmosphere(t, lateNightSeeds)
            BackdropStyle.CALMA -> drawRainyWindowAtmosphere(t, rainSeeds, duskWarmth)
            BackdropStyle.SOLIDO -> drawSolidAtmosphere(t, solidSeeds, duskWarmth, nightDimFactor)
        }
        // Delicate hour-tinted ambient bokeh dust motes for living depth across scenes
        drawAmbientBokehLayer(t, ambientBokeh, hourOfDay, nightDimFactor)
        // Subtle tactile rag-paper grain unifying illustration & typography (ultra-gentle breathing)
        drawPaperGrain(paperGrain, nightDimFactor, t)

        // Subtle warm golden-hour rim at dusk across any scene (low blue, zero harsh contrast)
        if (duskWarmth) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0x00D89854),
                        Color(0x10D89854),
                        Color(0x061E120A)
                    )
                )
            )
        } else if (nightDimFactor < 1f) {
            drawRect(color = Color(0x0E090603))
        }
    }
}

private data class StarSeed(
    val nx: Float,
    val ny: Float,
    val radiusDp: Float,
    val speed: Float,
    val phase: Float,
    val warmTint: Boolean
)

private data class FireflySeed(
    val nx: Float,
    val ny: Float,
    val driftX: Float,
    val driftY: Float,
    val speed: Float,
    val pulseSpeed: Float,
    val phase: Float,
    val radiusDp: Float
)

private data class RippleSeed(
    val nx: Float,
    val ny: Float,
    val lengthFrac: Float,
    val speed: Float,
    val phase: Float,
    val warm: Boolean
)

private data class NocturnalSeeds(
    val stars: List<StarSeed>,
    val fireflies: List<FireflySeed>,
    val ripples: List<RippleSeed>
)

private fun buildNocturnalSeeds(): NocturnalSeeds {
    val rng = Random(4207)
    val stars = List(26) {
        StarSeed(
            nx = rng.nextFloat() * 0.90f + 0.05f,
            ny = rng.nextFloat() * 0.39f + 0.04f,
            radiusDp = rng.nextFloat() * 1.15f + 0.55f,
            speed = rng.nextFloat() * 0.65f + 0.28f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            warmTint = rng.nextFloat() > 0.72f
        )
    }
    val fireflies = List(13) { i ->
        // Cluster slightly more near the glowing right cabin bank
        val rightBias = i >= 5
        FireflySeed(
            nx = if (rightBias) 0.40f + rng.nextFloat() * 0.48f else 0.08f + rng.nextFloat() * 0.42f,
            ny = 0.61f + rng.nextFloat() * 0.13f,
            driftX = rng.nextFloat() * 0.022f + 0.008f,
            driftY = rng.nextFloat() * 0.016f + 0.006f,
            speed = rng.nextFloat() * 0.22f + 0.10f,
            pulseSpeed = rng.nextFloat() * 0.55f + 0.28f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            radiusDp = rng.nextFloat() * 1.3f + 0.95f
        )
    }
    val ripples = List(20) { i ->
        val warm = i >= 8
        RippleSeed(
            nx = if (warm) 0.44f + rng.nextFloat() * 0.36f else 0.28f + rng.nextFloat() * 0.38f,
            ny = 0.73f + rng.nextFloat() * 0.19f,
            lengthFrac = 0.020f + rng.nextFloat() * 0.055f,
            speed = 0.35f + rng.nextFloat() * 0.45f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            warm = warm
        )
    }
    return NocturnalSeeds(stars, fireflies, ripples)
}

private fun DrawScope.drawNocturnalAtmosphere(
    t: Float,
    seeds: NocturnalSeeds,
    nightDimFactor: Float
) {
    val w = size.width
    val h = size.height

    // Whisper-soft moonlit water caustics gently drifting across the lake surface
    for (i in 0 until 4) {
        val phase = i * 1.65f
        val drift = sin(t * 0.20f + phase) * w * 0.06f
        val cx = w * (0.20f + i * 0.21f) + drift
        val cy = h * (0.78f + (i % 2) * 0.07f)
        val alpha = (0.045f + 0.025f * (0.5f + 0.5f * sin(t * 0.28f + phase))) * nightDimFactor
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFDCE8FA).copy(alpha = alpha),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = w * 0.24f
            ),
            topLeft = Offset(cx - w * 0.24f, cy - h * 0.032f),
            size = Size(w * 0.48f, h * 0.064f)
        )
    }

    // Soft breathing halo around the painted crescent moon
    val moonCenter = Offset(w * 0.50f, h * 0.23f)
    val moonPulse = 0.5f + 0.5f * sin(t * 0.42f)
    val moonRadius = w * (0.13f + 0.025f * moonPulse)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFDCE8FA).copy(alpha = 0.10f + 0.06f * moonPulse),
                Color(0xFF9AB4DA).copy(alpha = 0.03f),
                Color.Transparent
            ),
            center = moonCenter,
            radius = moonRadius
        ),
        radius = moonRadius,
        center = moonCenter
    )

    // Sparse delicate twinkling stars
    for (s in seeds.stars) {
        val wave = 0.5f + 0.5f * sin(t * s.speed + s.phase)
        val alpha = 0.10f + 0.52f * wave * wave
        val c = Offset(w * s.nx, h * s.ny)
        val r = s.radiusDp.dp.toPx()
        val starColor = if (s.warmTint) Color(0xFFFFE5B8) else Color(0xFFE4EEFF)
        drawCircle(
            color = starColor.copy(alpha = alpha * 0.22f),
            radius = r * 3.1f,
            center = c
        )
        drawCircle(
            color = starColor.copy(alpha = alpha),
            radius = r,
            center = c
        )
    }

    // Subtle liquid reflections across the night lake
    for (rp in seeds.ripples) {
        val wave = sin(t * rp.speed + rp.phase)
        val alpha = (0.07f + 0.16f * (0.5f + 0.5f * wave)) * (1f - (rp.ny - 0.72f) * 2.2f).coerceIn(0.35f, 1f)
        val driftPx = sin(t * 0.25f + rp.phase) * 7.dp.toPx()
        val cx = w * rp.nx + driftPx
        val y = h * rp.ny
        val halfLen = (w * rp.lengthFrac) * (0.75f + 0.3f * (0.5f + 0.5f * cos(t * rp.speed * 0.8f + rp.phase)))
        val shimmerColor = if (rp.warm) Color(0xFFF3BF75) else Color(0xFFBACCE6)
        drawLine(
            color = shimmerColor.copy(alpha = alpha),
            start = Offset(cx - halfLen, y),
            end = Offset(cx + halfLen, y),
            strokeWidth = 1.05.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Warm shoreline lantern glow + drifting fireflies
    for (f in seeds.fireflies) {
        val x = w * (f.nx + sin(t * f.speed + f.phase) * f.driftX)
        val y = h * (f.ny + cos(t * f.speed * 1.15f + f.phase * 1.3f) * f.driftY)
        val pulse = 0.5f + 0.5f * sin(t * f.pulseSpeed + f.phase)
        val alpha = 0.14f + 0.62f * pulse * pulse
        val c = Offset(x, y)
        val r = f.radiusDp.dp.toPx()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFD48C).copy(alpha = alpha * 0.42f),
                    Color(0xFFEDA653).copy(alpha = alpha * 0.10f),
                    Color.Transparent
                ),
                center = c,
                radius = r * 4.8f
            ),
            radius = r * 4.8f,
            center = c
        )
        drawCircle(
            color = Color(0xFFFFE6B3).copy(alpha = alpha),
            radius = r,
            center = c
        )
    }
}

private data class MistBand(
    val baseNx: Float,
    val ny: Float,
    val widthFrac: Float,
    val heightFrac: Float,
    val speed: Float,
    val phase: Float,
    val alpha: Float
)

private data class DawnMote(
    val nx: Float,
    val baseNy: Float,
    val riseSpeed: Float,
    val swayAmp: Float,
    val swaySpeed: Float,
    val phase: Float,
    val radiusDp: Float
)

private data class DawnSeeds(
    val mists: List<MistBand>,
    val motes: List<DawnMote>,
    val ripples: List<RippleSeed>
)

private fun buildDawnSeeds(): DawnSeeds {
    val rng = Random(8119)
    val mists = listOf(
        MistBand(0.28f, 0.56f, 0.65f, 0.12f, 0.012f, 0.0f, 0.11f),
        MistBand(0.72f, 0.61f, 0.62f, 0.10f, -0.009f, 1.4f, 0.09f),
        MistBand(0.46f, 0.67f, 0.78f, 0.11f, 0.008f, 3.1f, 0.12f),
        MistBand(0.62f, 0.74f, 0.70f, 0.09f, -0.007f, 4.7f, 0.08f)
    )
    val motes = List(18) {
        DawnMote(
            nx = 0.08f + rng.nextFloat() * 0.84f,
            baseNy = rng.nextFloat(),
            riseSpeed = 0.008f + rng.nextFloat() * 0.014f,
            swayAmp = 0.015f + rng.nextFloat() * 0.025f,
            swaySpeed = 0.25f + rng.nextFloat() * 0.35f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            radiusDp = 0.85f + rng.nextFloat() * 1.15f
        )
    }
    val ripples = List(12) {
        RippleSeed(
            nx = 0.22f + rng.nextFloat() * 0.56f,
            ny = 0.78f + rng.nextFloat() * 0.16f,
            lengthFrac = 0.030f + rng.nextFloat() * 0.065f,
            speed = 0.25f + rng.nextFloat() * 0.32f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            warm = true
        )
    }
    return DawnSeeds(mists, motes, ripples)
}

private fun DrawScope.drawDawnAtmosphere(
    t: Float,
    seeds: DawnSeeds,
    hourOfDay: Int
) {
    val w = size.width
    val h = size.height

    // Soft angled morning light beams drifting gently across the ridge gap
    val beamFactor = if (hourOfDay in 6..11) 1f else 0.6f
    for (i in 0 until 3) {
        val sway = sin(t * 0.14f + i * 1.7f) * w * 0.035f
        val topX = w * (0.48f + i * 0.11f) + sway
        val bottomX = topX - w * (0.22f + i * 0.06f)
        val beamWidth = w * (0.12f + i * 0.025f)
        val path = Path().apply {
            moveTo(topX, 0f)
            lineTo(topX + beamWidth * 0.45f, 0f)
            lineTo(bottomX + beamWidth, h * 0.85f)
            lineTo(bottomX, h * 0.85f)
            close()
        }
        val alpha = (0.045f + 0.02f * (0.5f + 0.5f * cos(t * 0.22f + i))) * beamFactor
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFBE6C2).copy(alpha = alpha),
                    Color(0xFFF0D4A8).copy(alpha = alpha * 0.45f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = h * 0.85f
            )
        )
    }

    // Soft breathing golden peach glow in the ridge gap and its lake reflection
    val breath = 0.5f + 0.5f * sin(t * 0.34f)
    val horizonCenter = Offset(w * 0.56f, h * 0.62f)
    val horizonRadius = w * (0.48f + 0.05f * breath)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFF6D9B2).copy(alpha = 0.13f + 0.07f * breath),
                Color(0xFFD9C5A8).copy(alpha = 0.05f),
                Color.Transparent
            ),
            center = horizonCenter,
            radius = horizonRadius
        ),
        radius = horizonRadius,
        center = horizonCenter
    )

    val reflectCenter = Offset(w * 0.56f, h * 0.81f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFEED3B0).copy(alpha = 0.08f + 0.05f * breath),
                Color.Transparent
            ),
            center = reflectCenter,
            radius = w * 0.36f
        ),
        radius = w * 0.36f,
        center = reflectCenter
    )

    // Drifting translucent morning mist ribbons across the valley layers
    for (m in seeds.mists) {
        val drift = sin(t * 0.16f + m.phase) * 0.08f + ((t * m.speed) % 0.2f - 0.1f)
        val cx = w * ((m.baseNx + drift).coerceIn(0.05f, 0.95f))
        val cy = h * m.ny
        val rx = w * m.widthFrac
        val ry = h * m.heightFrac
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFDCE2DF).copy(alpha = m.alpha),
                    Color(0xFFC8D2CF).copy(alpha = m.alpha * 0.32f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = rx * 0.58f
            ),
            topLeft = Offset(cx - rx * 0.5f, cy - ry * 0.5f),
            size = Size(rx, ry)
        )
    }

    // Gentle sunlit water glints
    for (rp in seeds.ripples) {
        val wave = 0.5f + 0.5f * sin(t * rp.speed + rp.phase)
        val halfLen = w * rp.lengthFrac * (0.8f + 0.3f * wave)
        val cx = w * rp.nx + cos(t * 0.2f + rp.phase) * 5.dp.toPx()
        val y = h * rp.ny
        drawLine(
            color = Color(0xFFF5DFBE).copy(alpha = 0.06f + 0.13f * wave),
            start = Offset(cx - halfLen, y),
            end = Offset(cx + halfLen, y),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Floating sunlit dust motes drifting upward calmly
    for (dm in seeds.motes) {
        val cycleY = 0.78f - (((dm.baseNy + t * dm.riseSpeed) % 1f) * 0.66f)
        val fadeEdge = when {
            cycleY > 0.70f -> (0.78f - cycleY) / 0.08f
            cycleY < 0.22f -> (cycleY - 0.12f) / 0.10f
            else -> 1f
        }.coerceIn(0f, 1f)
        val x = w * (dm.nx + sin(t * dm.swaySpeed + dm.phase) * dm.swayAmp)
        val y = h * cycleY
        val twinkle = 0.55f + 0.45f * sin(t * 0.6f + dm.phase)
        val alpha = 0.26f * fadeEdge * twinkle
        val r = dm.radiusDp.dp.toPx()
        drawCircle(
            color = Color(0xFFF8E8C8).copy(alpha = alpha * 0.35f),
            radius = r * 2.8f,
            center = Offset(x, y)
        )
        drawCircle(
            color = Color(0xFFFFF2D8).copy(alpha = alpha),
            radius = r,
            center = Offset(x, y)
        )
    }
}

private data class BokehLight(
    val nx: Float,
    val ny: Float,
    val radiusFrac: Float,
    val speed: Float,
    val phase: Float
)

private data class RainDrop(
    val nx: Float,
    val startNy: Float,
    val fallSpeed: Float,
    val wobbleAmp: Float,
    val trailFrac: Float,
    val radiusDp: Float,
    val phase: Float
)

private data class RainSeeds(
    val bokehs: List<BokehLight>,
    val drops: List<RainDrop>,
    val beads: List<StarSeed>
)

private fun buildRainSeeds(): RainSeeds {
    val rng = Random(3391)
    // Matched directly to the warm bokeh lights painted behind the window pane
    val bokehs = listOf(
        BokehLight(0.52f, 0.415f, 0.042f, 0.48f, 0.1f),
        BokehLight(0.58f, 0.41f, 0.036f, 0.36f, 1.5f),
        BokehLight(0.635f, 0.395f, 0.048f, 0.42f, 2.7f),
        BokehLight(0.68f, 0.418f, 0.038f, 0.52f, 0.9f),
        BokehLight(0.75f, 0.405f, 0.046f, 0.38f, 3.8f),
        BokehLight(0.84f, 0.415f, 0.050f, 0.45f, 5.1f),
        BokehLight(0.61f, 0.445f, 0.032f, 0.34f, 2.2f),
        BokehLight(0.72f, 0.448f, 0.030f, 0.40f, 4.3f)
    )
    val drops = List(14) {
        RainDrop(
            nx = 0.13f + rng.nextFloat() * 0.74f,
            startNy = rng.nextFloat(),
            fallSpeed = 0.032f + rng.nextFloat() * 0.044f,
            wobbleAmp = 0.0025f + rng.nextFloat() * 0.0045f,
            trailFrac = 0.045f + rng.nextFloat() * 0.085f,
            radiusDp = 1.15f + rng.nextFloat() * 1.1f,
            phase = rng.nextFloat() * (2f * PI.toFloat())
        )
    }
    val beads = List(22) {
        StarSeed(
            nx = 0.12f + rng.nextFloat() * 0.76f,
            ny = 0.09f + rng.nextFloat() * 0.79f,
            radiusDp = 0.65f + rng.nextFloat() * 0.75f,
            speed = 0.32f + rng.nextFloat() * 0.55f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            warmTint = rng.nextFloat() > 0.42f
        )
    }
    return RainSeeds(bokehs, drops, beads)
}

private fun DrawScope.drawRainyWindowAtmosphere(
    t: Float,
    seeds: RainSeeds,
    duskWarmth: Boolean
) {
    val w = size.width
    val h = size.height

    // Faint diagonal window-glass refraction bands shifting with slow cloud light
    val bandTint = if (duskWarmth) Color(0xFFEEC58E) else Color(0xFFBED3E8)
    for (i in 0 until 2) {
        val drift = sin(t * 0.11f + i * 2.3f) * w * 0.045f
        val topX = w * (0.16f + i * 0.40f) + drift
        val path = Path().apply {
            moveTo(topX, 0f)
            lineTo(topX + w * 0.14f, 0f)
            lineTo(topX + w * 0.34f, h)
            lineTo(topX + w * 0.16f, h)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    bandTint.copy(alpha = 0.038f),
                    Color.Transparent
                )
            )
        )
    }

    // Gently pulsing warm window bokeh behind the wet glass
    for (b in seeds.bokehs) {
        val pulse = 0.5f + 0.5f * sin(t * b.speed + b.phase)
        val c = Offset(w * b.nx, h * b.ny)
        val r = w * b.radiusFrac * (0.94f + 0.14f * pulse)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFD38C).copy(alpha = 0.14f + 0.14f * pulse),
                    Color(0xFFEFA551).copy(alpha = 0.06f + 0.06f * pulse),
                    Color.Transparent
                ),
                center = c,
                radius = r * 1.55f
            ),
            radius = r * 1.55f,
            center = c
        )
    }

    // Subtle specular glints on static rain beads catching the warm amber glow
    for (bead in seeds.beads) {
        val glint = 0.5f + 0.5f * sin(t * bead.speed + bead.phase)
        val alpha = 0.05f + 0.24f * glint * glint * glint
        val color = if (bead.warmTint) Color(0xFFFFDFB0) else Color(0xFFD6E4F2)
        drawCircle(
            color = color.copy(alpha = alpha),
            radius = bead.radiusDp.dp.toPx(),
            center = Offset(w * bead.nx, h * bead.ny)
        )
    }

    // Slow realistic raindrops gliding down the inside bounds of the window frame
    val paneTop = 0.06f
    val paneBottom = 0.93f
    val paneSpan = paneBottom - paneTop

    for (d in seeds.drops) {
        // Gentle non-uniform speed mimics surface tension sticking slightly on glass
        val progressed = (d.startNy + t * d.fallSpeed + 0.008f * sin(t * 1.9f + d.phase)) % 1f
        val ny = paneTop + progressed * paneSpan
        val edgeFade = when {
            progressed < 0.08f -> progressed / 0.08f
            progressed > 0.88f -> (1f - progressed) / 0.12f
            else -> 1f
        }.coerceIn(0f, 1f)

        val wobble = sin(ny * 26f + d.phase) * d.wobbleAmp
        val headX = w * (d.nx + wobble)
        val headY = h * ny
        val trailTopY = (headY - h * d.trailFrac).coerceAtLeast(h * paneTop)
        val trailTopX = w * (d.nx + sin((ny - d.trailFrac) * 26f + d.phase) * d.wobbleAmp)

        drawLine(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFC8D9EC).copy(alpha = 0.18f * edgeFade)
                ),
                startY = trailTopY,
                endY = headY
            ),
            start = Offset(trailTopX, trailTopY),
            end = Offset(headX, headY),
            strokeWidth = (d.radiusDp * 0.72f).dp.toPx(),
            cap = StrokeCap.Round
        )

        val r = d.radiusDp.dp.toPx()
        // Tiny amber warmth when drop passes across the window bokeh height
        val warmFactor = (1f - kotlin.math.abs(ny - 0.415f) / 0.14f).coerceIn(0f, 1f)
        val dropColor = if (warmFactor > 0.15f) {
            Color(0xFFFFE2B5).copy(alpha = (0.30f + 0.25f * warmFactor) * edgeFade)
        } else {
            Color(0xFFD8E6F5).copy(alpha = 0.34f * edgeFade)
        }
        drawCircle(
            color = dropColor,
            radius = r,
            center = Offset(headX, headY)
        )
        // Pinpoint specular highlight inside the falling droplet
        drawCircle(
            color = Color.White.copy(alpha = 0.42f * edgeFade),
            radius = r * 0.4f,
            center = Offset(headX - r * 0.25f, headY - r * 0.25f)
        )
    }
}

private fun buildSolidSeeds(): List<DawnMote> {
    val rng = Random(991)
    return List(14) {
        DawnMote(
            nx = 0.10f + rng.nextFloat() * 0.80f,
            baseNy = rng.nextFloat(),
            riseSpeed = 0.005f + rng.nextFloat() * 0.009f,
            swayAmp = 0.014f + rng.nextFloat() * 0.018f,
            swaySpeed = 0.18f + rng.nextFloat() * 0.25f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            radiusDp = 0.8f + rng.nextFloat() * 1.1f
        )
    }
}

private fun DrawScope.drawSolidAtmosphere(
    t: Float,
    motes: List<DawnMote>,
    duskWarmth: Boolean = false,
    nightDimFactor: Float = 1f
) {
    val w = size.width
    val h = size.height
    val pulse = 0.5f + 0.5f * sin(t * 0.28f)
    val washColor = if (duskWarmth) Color(0xFF7A5638) else Color(0xFF47696B)
    val moteColor = if (duskWarmth) Color(0xFFE7C9A2) else Color(0xFFBBD1CC)

    // Quiet meditative twilight wash adapting subtly to dusk/night
    val cx = w * (0.45f + 0.1f * sin(t * 0.12f))
    val cy = h * 0.32f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                washColor.copy(alpha = (0.08f + 0.05f * pulse) * nightDimFactor),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = w * 0.65f
        ),
        radius = w * 0.65f,
        center = Offset(cx, cy)
    )

    for (m in motes) {
        val yNorm = 0.90f - ((m.baseNy + t * m.riseSpeed) % 1f) * 0.80f
        val x = w * (m.nx + sin(t * m.swaySpeed + m.phase) * m.swayAmp)
        val y = h * yNorm
        val twinkle = 0.45f + 0.55f * sin(t * 0.45f + m.phase)
        val r = m.radiusDp.dp.toPx()
        drawCircle(
            color = moteColor.copy(alpha = 0.18f * twinkle * nightDimFactor),
            radius = r,
            center = Offset(x, y)
        )
    }
}

private data class GrainSpeck(
    val nx: Float,
    val ny: Float,
    val radiusDp: Float,
    val light: Boolean,
    val alpha: Float
)

private fun buildPaperGrainSeeds(): List<GrainSpeck> {
    val rng = Random(1789)
    return List(140) {
        GrainSpeck(
            nx = rng.nextFloat(),
            ny = rng.nextFloat(),
            radiusDp = 0.45f + rng.nextFloat() * 0.55f,
            light = rng.nextFloat() > 0.42f,
            alpha = 0.016f + rng.nextFloat() * 0.022f
        )
    }
}

private fun DrawScope.drawPaperGrain(specks: List<GrainSpeck>, nightDimFactor: Float, t: Float = 0f) {
    val w = size.width
    val h = size.height
    val shimmer = 1f + 0.16f * sin(t * 0.22f)
    for (g in specks) {
        val color = if (g.light) Color(0xFFF3E6D3) else Color(0xFF0A0F18)
        drawCircle(
            color = color.copy(alpha = (g.alpha * nightDimFactor * shimmer).coerceIn(0f, 0.06f)),
            radius = g.radiusDp.dp.toPx(),
            center = Offset(w * g.nx, h * g.ny)
        )
    }
}

private data class AmbientBokehSeed(
    val nx: Float,
    val baseNy: Float,
    val radiusFrac: Float,
    val driftX: Float,
    val riseSpeed: Float,
    val phase: Float,
    val alpha: Float
)

private fun buildAmbientBokehSeeds(): List<AmbientBokehSeed> {
    val rng = Random(6617)
    return List(9) {
        AmbientBokehSeed(
            nx = 0.08f + rng.nextFloat() * 0.84f,
            baseNy = rng.nextFloat(),
            radiusFrac = 0.045f + rng.nextFloat() * 0.065f,
            driftX = 0.018f + rng.nextFloat() * 0.028f,
            riseSpeed = 0.004f + rng.nextFloat() * 0.007f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            alpha = 0.028f + rng.nextFloat() * 0.024f
        )
    }
}

private fun DrawScope.drawAmbientBokehLayer(
    t: Float,
    seeds: List<AmbientBokehSeed>,
    hourOfDay: Int,
    nightDimFactor: Float
) {
    val w = size.width
    val h = size.height
    val tint = when (hourOfDay) {
        in 5..10 -> Color(0xFFF5D8AC) // soft dawn gold
        in 11..16 -> Color(0xFFBCD4D0) // airy sage daylight
        in 17..19 -> Color(0xFFEBA86A) // warm amber dusk
        else -> Color(0xFFD9B47A) // calm low-blue night ember
    }
    for (b in seeds) {
        val cycleY = 0.92f - ((b.baseNy + t * b.riseSpeed) % 1f) * 0.84f
        val edgeFade = ((0.92f - cycleY) / 0.14f).coerceIn(0f, 1f) *
            ((cycleY - 0.08f) / 0.14f).coerceIn(0f, 1f)
        val cx = w * (b.nx + sin(t * 0.18f + b.phase) * b.driftX)
        val cy = h * cycleY
        val pulse = 0.72f + 0.28f * sin(t * 0.31f + b.phase)
        val radius = w * b.radiusFrac * (0.94f + 0.12f * pulse)
        val alpha = b.alpha * edgeFade * pulse * nightDimFactor
        if (alpha > 0.002f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tint.copy(alpha = alpha), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = radius
                ),
                radius = radius,
                center = Offset(cx, cy)
            )
        }
    }
}

private data class DuskSeeds(
    val mists: List<MistBand>,
    val ripples: List<RippleSeed>,
    val motes: List<DawnMote>
)

private fun buildDuskSeeds(): DuskSeeds {
    val rng = Random(5107)
    val mists = listOf(
        MistBand(0.45f, 0.56f, 0.80f, 0.13f, 0.008f, 0.4f, 0.10f),
        MistBand(0.60f, 0.65f, 0.68f, 0.10f, -0.006f, 2.1f, 0.08f)
    )
    val ripples = List(16) {
        RippleSeed(
            nx = 0.25f + rng.nextFloat() * 0.50f,
            ny = 0.75f + rng.nextFloat() * 0.16f,
            lengthFrac = 0.032f + rng.nextFloat() * 0.075f,
            speed = 0.24f + rng.nextFloat() * 0.30f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            warm = true
        )
    }
    val motes = List(14) {
        DawnMote(
            nx = 0.12f + rng.nextFloat() * 0.76f,
            baseNy = rng.nextFloat(),
            riseSpeed = 0.006f + rng.nextFloat() * 0.010f,
            swayAmp = 0.016f + rng.nextFloat() * 0.022f,
            swaySpeed = 0.22f + rng.nextFloat() * 0.28f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            radiusDp = 0.9f + rng.nextFloat() * 1.15f
        )
    }
    return DuskSeeds(mists, ripples, motes)
}

private fun DrawScope.drawDuskAtmosphere(t: Float, seeds: DuskSeeds) {
    val w = size.width
    val h = size.height
    val breath = 0.5f + 0.5f * sin(t * 0.28f)

    // Warm apricot-amber dusk wash right inside the ridge saddle
    val sunCenter = Offset(w * 0.51f, h * 0.66f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFF3BA78).copy(alpha = 0.16f + 0.08f * breath),
                Color(0xFFCE8A63).copy(alpha = 0.06f),
                Color.Transparent
            ),
            center = sunCenter,
            radius = w * (0.50f + 0.05f * breath)
        ),
        radius = w * (0.50f + 0.05f * breath),
        center = sunCenter
    )

    for (m in seeds.mists) {
        val drift = sin(t * 0.14f + m.phase) * 0.07f
        val cx = w * (m.baseNx + drift)
        val cy = h * m.ny
        val rx = w * m.widthFrac
        val ry = h * m.heightFrac
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFE7C7AE).copy(alpha = m.alpha),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = rx * 0.55f
            ),
            topLeft = Offset(cx - rx * 0.5f, cy - ry * 0.5f),
            size = Size(rx, ry)
        )
    }

    for (rp in seeds.ripples) {
        val wave = 0.5f + 0.5f * sin(t * rp.speed + rp.phase)
        val cx = w * rp.nx + sin(t * 0.18f + rp.phase) * 6.dp.toPx()
        val y = h * rp.ny
        val halfLen = w * rp.lengthFrac * (0.78f + 0.28f * wave)
        drawLine(
            color = Color(0xFFF8CB94).copy(alpha = 0.08f + 0.16f * wave),
            start = Offset(cx - halfLen, y),
            end = Offset(cx + halfLen, y),
            strokeWidth = 1.05.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    for (dm in seeds.motes) {
        val cycleY = 0.80f - (((dm.baseNy + t * dm.riseSpeed) % 1f) * 0.55f)
        val edge = ((0.80f - cycleY) / 0.10f).coerceIn(0f, 1f) * ((cycleY - 0.25f) / 0.10f).coerceIn(0f, 1f)
        val x = w * (dm.nx + sin(t * dm.swaySpeed + dm.phase) * dm.swayAmp)
        val y = h * cycleY
        val twinkle = 0.5f + 0.5f * sin(t * 0.45f + dm.phase)
        drawCircle(
            color = Color(0xFFFFDCAC).copy(alpha = 0.24f * edge * twinkle),
            radius = dm.radiusDp.dp.toPx(),
            center = Offset(x, y)
        )
    }
}

private data class LateNightSeeds(
    val stars: List<StarSeed>,
    val reflectionDrops: List<RippleSeed>
)

private fun buildLateNightSeeds(): LateNightSeeds {
    val rng = Random(2041)
    val stars = List(16) {
        StarSeed(
            nx = 0.12f + rng.nextFloat() * 0.76f,
            ny = 0.08f + rng.nextFloat() * 0.28f,
            radiusDp = 0.55f + rng.nextFloat() * 0.85f,
            speed = 0.24f + rng.nextFloat() * 0.35f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            warmTint = true
        )
    }
    // Slender reflection bands directly below the single painted cabin window at x ≈ 0.625f
    val reflections = List(10) { i ->
        RippleSeed(
            nx = 0.625f + (rng.nextFloat() - 0.5f) * 0.018f,
            ny = 0.742f + i * 0.0125f,
            lengthFrac = (0.022f - i * 0.0014f).coerceAtLeast(0.006f),
            speed = 0.42f + rng.nextFloat() * 0.38f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            warm = true
        )
    }
    return LateNightSeeds(stars, reflections)
}

private fun DrawScope.drawLateNightCabinAtmosphere(t: Float, seeds: LateNightSeeds) {
    val w = size.width
    val h = size.height

    // Ultra-quiet candlelit breathing glow around the solitary painted cabin window
    val candle = 0.5f + 0.5f * (sin(t * 0.72f) * 0.6f + sin(t * 1.9f) * 0.4f)
    val windowCenter = Offset(w * 0.625f, h * 0.703f)
    val haloRadius = w * (0.11f + 0.03f * candle)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFD084).copy(alpha = 0.20f + 0.14f * candle),
                Color(0xFFE08C3C).copy(alpha = 0.07f + 0.05f * candle),
                Color.Transparent
            ),
            center = windowCenter,
            radius = haloRadius
        ),
        radius = haloRadius,
        center = windowCenter
    )

    // Trembling vertical golden reflection column in the still obsidian lake
    for (rp in seeds.reflectionDrops) {
        val wave = 0.5f + 0.5f * sin(t * rp.speed + rp.phase)
        val drift = sin(t * 0.45f + rp.phase) * 2.5.dp.toPx()
        val cx = w * rp.nx + drift
        val y = h * rp.ny
        val halfLen = w * rp.lengthFrac * (0.65f + 0.45f * wave)
        val falloff = (1f - (rp.ny - 0.74f) / 0.14f).coerceIn(0.18f, 1f)
        drawLine(
            color = Color(0xFFF6BE6A).copy(alpha = (0.16f + 0.22f * wave) * falloff * (0.85f + 0.15f * candle)),
            start = Offset(cx - halfLen, y),
            end = Offset(cx + halfLen, y),
            strokeWidth = 1.15.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Minimal warm distant stars (melatonin-safe low luminance)
    for (s in seeds.stars) {
        val wave = 0.5f + 0.5f * sin(t * s.speed + s.phase)
        val alpha = 0.08f + 0.34f * wave * wave
        val c = Offset(w * s.nx, h * s.ny)
        val r = s.radiusDp.dp.toPx()
        drawCircle(
            color = Color(0xFFFFE5B8).copy(alpha = alpha * 0.20f),
            radius = r * 2.6f,
            center = c
        )
        drawCircle(
            color = Color(0xFFFFE7BC).copy(alpha = alpha),
            radius = r,
            center = c
        )
    }
}
