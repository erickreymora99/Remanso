package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DailyEntry
import com.example.data.MoodQuadrant
import com.example.domain.CircadianReport
import java.util.Locale
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CreamText
import com.example.ui.theme.DimMistText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MistText
import com.example.ui.theme.QuadrantInquieto
import com.example.ui.theme.QuadrantPesado
import com.example.ui.theme.SagePrimary
import com.example.ui.theme.WarmCare
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Editorial Actogram (sleep raster plot) inspired by printed chronobiology monographs:
 * - Soft sage-to-mist gradient sleep bands (22:00 → 12:00)
 * - Dashed amber vertical hairline marking the circular mean wake anchor (when n >= 3)
 * - Hollow ink outlines when sleep duration was logged without an exact wake time
 * - Warm glowing amber dots for morning natural light exposure
 * - Quiet short date margin (first, middle, latest night)
 */
@Composable
fun ActogramChart(
    report: CircadianReport,
    entries: List<DailyEntry> = emptyList(),
    modifier: Modifier = Modifier
) {
    val nights = report.nights
    val entriesByDate = remember(entries) { entries.associateBy { it.dateKey } }
    var selectedDateKey by remember { mutableStateOf<String?>(null) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val esLocale = remember { Locale.forLanguageTag("es") }
        val maxWakeRel = remember(nights) {
            nights.mapNotNull { it.wakeMinutes }.maxOfOrNull { m ->
                if (m >= 1320) m - 1320f else m + 120f
            } ?: 600f
        }
        val windowEndHour = remember(maxWakeRel) {
            when {
                maxWakeRel > 960f -> 18
                maxWakeRel > 840f -> 16
                else -> 12
            }
        }
        val totalSpan = remember(windowEndHour) { (windowEndHour + 2) * 60f } // 22:00 -> windowEndHour

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Actograma",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = LoraFontFamily),
                    color = CreamText
                )
                Text(
                    text = "Ventana 22:00 → $windowEndHour:00 · ${nights.size} noches anotadas",
                    style = MaterialTheme.typography.labelSmall,
                    color = DimMistText
                )
            }
            Text(
                text = "● luz natural",
                style = MaterialTheme.typography.labelSmall,
                color = AmberAccent.copy(alpha = 0.9f)
            )
        }

        if (nights.isEmpty()) {
            Text(
                text = "Con tus primeras noches anotadas aparecerá aquí el dibujo de tu ritmo.",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = LoraFontFamily,
                    fontStyle = FontStyle.Italic
                ),
                color = MistText.copy(alpha = 0.78f),
                modifier = Modifier.padding(vertical = 18.dp)
            )
        } else {
            val dateGutterWidth = 38.dp
            val plotHeight = (nights.size * 11).coerceIn(78, 138).dp

            Row(modifier = Modifier.fillMaxWidth()) {
                // Quiet date gutter: oldest, midpoint, latest
                Column(
                    modifier = Modifier
                        .width(dateGutterWidth)
                        .height(plotHeight),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = shortDate(nights.first().dateKey),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = DimMistText
                    )
                    if (nights.size >= 5) {
                        Text(
                            text = shortDate(nights[nights.size / 2].dateKey),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = DimMistText.copy(alpha = 0.65f)
                        )
                    }
                    Text(
                        text = shortDate(nights.last().dateKey),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = MistText.copy(alpha = 0.85f)
                    )
                }

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(plotHeight)
                        .semantics {
                            val avgStr = if (report.avgSleepHours > 0f) {
                                String.format(esLocale, "%.1f", report.avgSleepHours)
                            } else "sin datos"
                            contentDescription = "Actograma de sueño con ${nights.size} noches anotadas y promedio de $avgStr horas"
                        }
                        .pointerInput(nights) {
                            detectTapGestures { pos ->
                                if (nights.isNotEmpty() && size.height > 0) {
                                    val idx = ((pos.y / size.height) * nights.size).toInt().coerceIn(0, nights.lastIndex)
                                    val key = nights[idx].dateKey
                                    selectedDateKey = if (selectedDateKey == key) null else key
                                }
                            }
                        }
                ) {
                    fun xFor(relMin: Float): Float = (relMin.coerceIn(0f, totalSpan) / totalSpan) * size.width

                    // Subtle parchment-night horizontal wash emphasizing midnight depth
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0x0B08101C),
                                0.28f to Color(0x18050B14),
                                0.72f to Color(0x080A1422),
                                1.0f to Color(0x0AE2B06B)
                            )
                        )
                    )

                    // Subtle baseline hairlines at top and bottom of raster plot
                    drawLine(
                        color = MistText.copy(alpha = 0.16f),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = 0.6.dp.toPx()
                    )
                    drawLine(
                        color = MistText.copy(alpha = 0.18f),
                        start = Offset(0f, size.height),
                        end = Offset(size.width, size.height),
                        strokeWidth = 0.7.dp.toPx()
                    )

                    // Vertical dashed hour guides (02h, 06h, 10h)
                    val guideDash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx()), 0f)
                    listOf(240f, 480f, 720f).forEach { mark ->
                        val x = xFor(mark)
                        drawLine(
                            color = MistText.copy(alpha = 0.13f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 0.6.dp.toPx(),
                            pathEffect = guideDash
                        )
                    }

                    // Compute circular mean wake anchor (when >= 3 logged wake times and coherent)
                    val wakeMins = nights.mapNotNull { it.wakeMinutes }
                    if (wakeMins.size >= 3) {
                        val twoPi = 2.0 * PI
                        val sinSum = wakeMins.sumOf { sin((it / 1440.0) * twoPi) }
                        val cosSum = wakeMins.sumOf { cos((it / 1440.0) * twoPi) }
                        val resultantR = hypot(sinSum, cosSum) / wakeMins.size
                        if (resultantR >= 0.25) {
                            val meanAngle = atan2(sinSum, cosSum)
                            val meanClockMin = (((meanAngle / twoPi) * 1440.0 + 1440.0) % 1440.0).toFloat()
                            val meanRel = if (meanClockMin >= 1320f) meanClockMin - 1320f else meanClockMin + 120f
                            val anchorX = xFor(meanRel)
                            drawLine(
                                color = AmberAccent.copy(alpha = 0.42f),
                                start = Offset(anchorX, 0f),
                                end = Offset(anchorX, size.height),
                                strokeWidth = 0.9.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 3.dp.toPx()), 0f)
                            )
                        }
                    }

                    val rows = nights.size.coerceAtLeast(1)
                    val rowH = size.height / rows
                    val barH = (rowH * 0.56f).coerceIn(2.5.dp.toPx(), 7.5.dp.toPx())
                    val radius = CornerRadius(barH / 2f, barH / 2f)

                    nights.forEachIndexed { idx, night ->
                        val yCenter = idx * rowH + rowH / 2f
                        val hasWake = night.wakeMinutes != null
                        val wakeRel = if (night.wakeMinutes != null) {
                            if (night.wakeMinutes >= 1320) night.wakeMinutes - 1320f else night.wakeMinutes + 120f
                        } else {
                            600f
                        }
                        val startRel = (wakeRel - night.sleepHours * 60f).coerceAtLeast(0f)
                        val left = xFor(startRel)
                        val right = xFor(wakeRel)
                        val width = (right - left).coerceAtLeast(5.dp.toPx())
                        if (selectedDateKey == night.dateKey) {
                            drawRect(
                                color = AmberAccent.copy(alpha = 0.14f),
                                topLeft = Offset(0f, idx * rowH),
                                size = Size(size.width, rowH)
                            )
                        }

                        if (hasWake) {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        SagePrimary.copy(alpha = 0.44f),
                                        SagePrimary.copy(alpha = 0.88f)
                                    ),
                                    startX = left,
                                    endX = left + width
                                ),
                                topLeft = Offset(left, yCenter - barH / 2f),
                                size = Size(width, barH),
                                cornerRadius = radius
                            )
                        } else if (night.sleepHours > 0f) {
                            drawRoundRect(
                                color = MistText.copy(alpha = 0.44f),
                                topLeft = Offset(left, yCenter - barH / 2f),
                                size = Size(width, barH),
                                cornerRadius = radius,
                                style = Stroke(width = 0.85.dp.toPx())
                            )
                        }

                        if (night.sunlightDone) {
                            val dotCenter = Offset(
                                (right + 5.5.dp.toPx()).coerceAtMost(size.width - 3.dp.toPx()),
                                yCenter
                            )
                            val dotR = (barH * 0.48f).coerceIn(1.8.dp.toPx(), 3.2.dp.toPx())
                            drawCircle(
                                color = AmberAccent.copy(alpha = 0.24f),
                                radius = dotR * 2.1f,
                                center = dotCenter
                            )
                            drawCircle(
                                color = AmberAccent,
                                radius = dotR,
                                center = dotCenter
                            )
                        }
                    }
                }
            }

            // Aligned axis labels under the plot (past the date gutter)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = dateGutterWidth),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val axisLabels = when (windowEndHour) {
                    18 -> listOf("22h", "03h", "08h", "13h", "18h")
                    16 -> listOf("22h", "02h", "07h", "11h", "16h")
                    else -> listOf("22h", "02h", "06h", "10h", "12h")
                }
                axisLabels.forEach { lbl ->
                    Text(
                        lbl,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = DimMistText
                    )
                }
            }

            // Quiet inline legend for hollow bars & wake anchor
            val hasHollow = nights.any { it.wakeMinutes == null && it.sleepHours > 0f }
            val hasAnchor = nights.count { it.wakeMinutes != null } >= 3
            if (hasHollow || hasAnchor) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = dateGutterWidth),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (hasAnchor) {
                        Text(
                            text = "┆ ancla promedio",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = AmberAccent.copy(alpha = 0.78f)
                        )
                    }
                    if (hasHollow) {
                        Text(
                            text = "▭ sin hora exacta",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = MistText.copy(alpha = 0.68f)
                        )
                    }
                }
            }

            // Quiet tap-to-inspect monograph detail for the chosen night
            val selectedNight = nights.firstOrNull { it.dateKey == selectedDateKey }
            val selectedEntry = selectedDateKey?.let { entriesByDate[it] }
            AnimatedVisibility(visible = selectedNight != null, enter = fadeIn(), exit = fadeOut()) {
                selectedNight?.let { night ->
                    val detailParts = buildList {
                        add(shortDate(night.dateKey))
                        if (night.sleepHours > 0f) add("${String.format(esLocale, "%.1f", night.sleepHours)} h")
                        night.wakeMinutes?.let { add("despertó ${formatClock(it)}") }
                        if (night.sunlightDone) add("luz natural")
                        selectedEntry?.melatoninNote?.takeIf { it.isNotBlank() }?.let { add("melatonina: $it") }
                        selectedEntry?.whatHelped?.takeIf { it.isNotBlank() }?.let { add("ayudó: $it") }
                        selectedEntry?.trigger?.takeIf { it.isNotBlank() }?.let { add("peso: $it") }
                    }
                    InlineNoteRule(text = detailParts.joinToString(" · "))
                }
            }
        }
    }
}

/**
 * Topographic-contour 2D Emotional Atlas across the real 4 quadrants.
 * Places each label and day count directly inside its own corner (fixes single-row misalignment)
 * and uses delicate concentric isolines reminiscent of printed cartography.
 */
@Composable
fun EmotionalDensityMap(
    report: CircadianReport,
    modifier: Modifier = Modifier
) {
    val counts = MoodQuadrant.entries.associateWith { q ->
        report.nights.count { it.quadrant == q }
    }
    val hasAny = counts.values.any { it > 0 }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Atlas emocional",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = LoraFontFamily),
                color = CreamText
            )
            Text(
                text = "Dónde se ha posado tu clima en las últimas semanas",
                style = MaterialTheme.typography.labelSmall,
                color = DimMistText
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics {
                        val summary = MoodQuadrant.entries.joinToString(", ") { q ->
                            "${q.label}: ${counts[q] ?: 0}"
                        }
                        contentDescription = "Atlas emocional. $summary"
                    }
            ) {
                val midX = size.width / 2f
                val midY = size.height / 2f

                // Outer fine frame hairlines (open corners feel — cartographic)
                drawLine(MistText.copy(alpha = 0.14f), Offset(0f, 0f), Offset(size.width, 0f), 0.6.dp.toPx())
                drawLine(MistText.copy(alpha = 0.14f), Offset(0f, size.height), Offset(size.width, size.height), 0.6.dp.toPx())

                // Inner quadrant crosshairs
                val crossDash = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx()), 0f)
                drawLine(MistText.copy(alpha = 0.22f), Offset(midX, 8.dp.toPx()), Offset(midX, size.height - 8.dp.toPx()), 0.7.dp.toPx(), pathEffect = crossDash)
                drawLine(MistText.copy(alpha = 0.22f), Offset(10.dp.toPx(), midY), Offset(size.width - 10.dp.toPx(), midY), 0.7.dp.toPx(), pathEffect = crossDash)

                // Center compass tick
                drawCircle(
                    color = CreamText.copy(alpha = 0.24f),
                    radius = 2.dp.toPx(),
                    center = Offset(midX, midY)
                )

                // Topographic washes + concentric contour isolines per populated quadrant
                val cells = listOf(
                    Triple(MoodQuadrant.INQUIETO, Offset(midX * 0.50f, midY * 0.52f), WarmCare),
                    Triple(MoodQuadrant.ENERGIA, Offset(midX * 1.50f, midY * 0.52f), AmberAccent),
                    Triple(MoodQuadrant.PESADO, Offset(midX * 0.50f, midY * 1.48f), QuadrantPesado),
                    Triple(MoodQuadrant.SERENO, Offset(midX * 1.50f, midY * 1.48f), SagePrimary)
                )

                cells.forEach { (q, center, color) ->
                    val d = report.quadrantDensities[q] ?: 0f
                    if (d > 0f) {
                        val maxR = (size.minDimension * 0.16f) + (size.minDimension * 0.21f * d)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    color.copy(alpha = 0.24f + d * 0.22f),
                                    color.copy(alpha = 0.08f * d),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = maxR * 1.3f
                            ),
                            radius = maxR * 1.3f,
                            center = center
                        )
                        // Fine concentric cartographic isolines
                        val ringCount = if (d >= 0.7f) 3 else if (d >= 0.35f) 2 else 1
                        for (ring in 1..ringCount) {
                            val r = maxR * (0.42f + (ring - 1) * 0.29f)
                            drawCircle(
                                color = color.copy(alpha = (0.40f - ring * 0.09f).coerceAtLeast(0.14f)),
                                radius = r,
                                center = center,
                                style = Stroke(width = 0.75.dp.toPx())
                            )
                        }
                        // Crisp pinpoint core
                        drawCircle(
                            color = color.copy(alpha = 0.85f),
                            radius = 2.6.dp.toPx(),
                            center = center
                        )
                    } else if (!hasAny) {
                        drawCircle(
                            color = MistText.copy(alpha = 0.12f),
                            radius = 12.dp.toPx(),
                            center = center,
                            style = Stroke(width = 0.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }

            // Real 2x2 corner labels + quiet serif counts
            QuadrantCornerTag(
                label = "Inquieto",
                count = counts[MoodQuadrant.INQUIETO] ?: 0,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 8.dp, start = 4.dp),
                alignEnd = false
            )
            QuadrantCornerTag(
                label = "Con energía",
                count = counts[MoodQuadrant.ENERGIA] ?: 0,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 4.dp),
                alignEnd = true
            )
            QuadrantCornerTag(
                label = "Pesado",
                count = counts[MoodQuadrant.PESADO] ?: 0,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 8.dp, start = 4.dp),
                alignEnd = false
            )
            QuadrantCornerTag(
                label = "Sereno",
                count = counts[MoodQuadrant.SERENO] ?: 0,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 8.dp, end = 4.dp),
                alignEnd = true
            )
        }

        if (!hasAny) {
            Text(
                text = "Aún sin climas marcados — cuando elijas cómo se siente el cuerpo hoy, el mapa irá tomando forma.",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = LoraFontFamily,
                    fontStyle = FontStyle.Italic
                ),
                color = MistText.copy(alpha = 0.72f)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
    }
}

@Composable
private fun QuadrantCornerTag(
    label: String,
    count: Int,
    alignEnd: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (count > 0) CreamText.copy(alpha = 0.90f) else DimMistText
        )
        if (count > 0) {
            Text(
                text = if (count == 1) "1 día" else "$count días",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = LoraFontFamily,
                    fontSize = 10.sp
                ),
                color = AmberAccent.copy(alpha = 0.85f)
            )
        }
    }
}

private fun shortDate(dateKey: String): String {
    val parts = dateKey.split("-")
    return if (parts.size == 3) "${parts[2]}/${parts[1]}" else dateKey.takeLast(5)
}

private fun formatClock(totalMinutes: Int): String {
    val norm = ((totalMinutes % 1440) + 1440) % 1440
    return String.format(Locale.US, "%02d:%02d", norm / 60, norm % 60)
}

@Composable
private fun InlineNoteRule(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(1.6.dp)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(AmberAccent.copy(alpha = 0.72f))
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = LoraFontFamily,
                fontStyle = FontStyle.Italic,
                lineHeight = 18.sp
            ),
            color = CreamText.copy(alpha = 0.88f)
        )
    }
}

/**
 * "Partitura del mes": a delicate 5-line chamber-music staff turning Eric's month into music.
 * - Vertical pitch = MoodQuadrant (high bright staff lines = Energía / Sereno, lower = Inquieto / Pesado)
 * - Note oval width = sleep hours
 * - Warm amber halo = morning sunlight anchor
 * - Soft curved dotted slurs link consecutive days
 * - Tap any note to read its quiet inline day note
 */
@Composable
fun MonthlyScoreChart(
    entries: List<DailyEntry>,
    modifier: Modifier = Modifier
) {
    val monthEntries = remember(entries) {
        entries.sortedBy { it.dateKey }.takeLast(20)
    }
    var selectedDateKey by remember { mutableStateOf<String?>(null) }
    val revealProgress = remember { Animatable(0f) }
    LaunchedEffect(monthEntries.size) {
        revealProgress.snapTo(0f)
        revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Partitura del mes",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = LoraFontFamily),
                    color = CreamText
                )
                Text(
                    text = "Cada nota es un día · toca una para leerla",
                    style = MaterialTheme.typography.labelSmall,
                    color = DimMistText
                )
            }
            Text(
                text = "♪ ${monthEntries.size} días",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = LoraFontFamily),
                color = MistText.copy(alpha = 0.76f)
            )
        }

        if (monthEntries.size < 2) {
            Text(
                text = "Al reunir un par de días más, tu mes comenzará a dibujarse sobre el pentagrama.",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = LoraFontFamily,
                    fontStyle = FontStyle.Italic
                ),
                color = MistText.copy(alpha = 0.74f),
                modifier = Modifier.padding(vertical = 12.dp)
            )
        } else {
            val staffHeight = 124.dp
            val esLocale = remember { Locale.forLanguageTag("es") }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(staffHeight)
                    .semantics {
                        contentDescription = "Partitura del mes con ${monthEntries.size} días registrados"
                    }
                    .pointerInput(monthEntries) {
                        detectTapGestures { pos ->
                            val usableW = (size.width - 28.dp.toPx()).coerceAtLeast(1f)
                            val relX = (pos.x - 14.dp.toPx()).coerceIn(0f, usableW)
                            val step = usableW / (monthEntries.size - 1).coerceAtLeast(1)
                            val idx = (relX / step + 0.5f).toInt().coerceIn(0, monthEntries.lastIndex)
                            val key = monthEntries[idx].dateKey
                            selectedDateKey = if (selectedDateKey == key) null else key
                        }
                    }
            ) {
                val padX = 14.dp.toPx()
                val padTop = 18.dp.toPx()
                val padBottom = 18.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                // 5 delicate chamber-music staff lines
                for (line in 0 until 5) {
                    val y = padTop + usableH * (line / 4f)
                    drawLine(
                        color = MistText.copy(alpha = 0.16f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 0.65.dp.toPx()
                    )
                }

                // Compute note centers
                val points = monthEntries.mapIndexed { idx, entry ->
                    val x = padX + if (monthEntries.size == 1) usableW / 2f else (usableW * idx / (monthEntries.size - 1).toFloat())
                    val pitchFrac = when (MoodQuadrant.fromKey(entry.moodQuadrant)) {
                        MoodQuadrant.ENERGIA -> 0.06f
                        MoodQuadrant.SERENO -> 0.28f
                        MoodQuadrant.INQUIETO -> 0.62f
                        MoodQuadrant.PESADO -> 0.88f
                        null -> (1f - (entry.mood.coerceIn(1, 9) - 1f) / 8f).coerceIn(0.10f, 0.90f)
                    }
                    val y = padTop + usableH * pitchFrac
                    val color = when (MoodQuadrant.fromKey(entry.moodQuadrant)) {
                        MoodQuadrant.ENERGIA -> AmberAccent
                        MoodQuadrant.SERENO -> SagePrimary
                        MoodQuadrant.INQUIETO -> QuadrantInquieto
                        MoodQuadrant.PESADO -> QuadrantPesado
                        null -> MistText
                    }
                    Triple(entry, Offset(x, y), color)
                }

                val reveal = revealProgress.value
                // Soft curved legato slur linking consecutive days
                val slurDash = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx()), 0f)
                for (i in 0 until points.lastIndex) {
                    val segFrac = ((reveal * points.lastIndex) - i).coerceIn(0f, 1f)
                    if (segFrac <= 0.01f) continue
                    val (_, p0, _) = points[i]
                    val (_, p1, _) = points[i + 1]
                    val midX = (p0.x + p1.x) / 2f
                    val ctrlY = minOf(p0.y, p1.y) - 10.dp.toPx()
                    val slur = Path().apply {
                        moveTo(p0.x, p0.y)
                        quadraticTo(midX, ctrlY, p1.x, p1.y)
                    }
                    drawPath(
                        path = slur,
                        color = MistText.copy(alpha = 0.26f * segFrac),
                        style = Stroke(width = 0.8.dp.toPx(), pathEffect = slurDash)
                    )
                }

                // Draw each day's note head (oval width encodes sleep duration; amber halo = sunlight)
                val maxIdx = (points.lastIndex.coerceAtLeast(1)).toFloat()
                points.forEachIndexed { idx, (entry, center, color) ->
                    val threshold = idx / maxIdx
                    val noteAlpha = ((reveal - threshold * 0.78f) / 0.24f).coerceIn(0f, 1f)
                    if (noteAlpha <= 0.02f) return@forEachIndexed
                    val isSelected = selectedDateKey == entry.dateKey
                    val rx = when {
                        entry.sleepHours >= 7.5f -> 6.8.dp.toPx()
                        entry.sleepHours >= 6.0f -> 5.4.dp.toPx()
                        entry.sleepHours > 0f -> 4.2.dp.toPx()
                        else -> 4.0.dp.toPx()
                    }
                    val ry = 3.7.dp.toPx()

                    if (entry.sunlightDone) {
                        drawCircle(
                            color = AmberAccent.copy(alpha = (if (isSelected) 0.40f else 0.20f) * noteAlpha),
                            radius = rx * (if (isSelected) 2.3f else 2.0f),
                            center = center
                        )
                    }
                    if (isSelected) {
                        drawCircle(
                            color = CreamText.copy(alpha = 0.68f * noteAlpha),
                            radius = rx * 1.48f,
                            center = center,
                            style = Stroke(width = 0.95.dp.toPx())
                        )
                    }
                    if (entry.sleepHours > 0f) {
                        drawOval(
                            color = color.copy(alpha = 0.92f * noteAlpha),
                            topLeft = Offset(center.x - rx, center.y - ry),
                            size = Size(rx * 2f, ry * 2f)
                        )
                    } else {
                        // Whole-note style hollow outline when sleep wasn't logged
                        drawOval(
                            color = color.copy(alpha = 0.80f * noteAlpha),
                            topLeft = Offset(center.x - rx, center.y - ry),
                            size = Size(rx * 2f, ry * 2f),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = shortDate(monthEntries.first().dateKey),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = DimMistText
                )
                Text(
                    text = "ancho = horas de sueño · halo = luz",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = DimMistText.copy(alpha = 0.72f)
                )
                Text(
                    text = shortDate(monthEntries.last().dateKey),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = MistText.copy(alpha = 0.85f)
                )
            }

            val selected = monthEntries.firstOrNull { it.dateKey == selectedDateKey }
            AnimatedVisibility(visible = selected != null, enter = fadeIn(), exit = fadeOut()) {
                selected?.let { entry ->
                    val moodLabel = MoodQuadrant.fromKey(entry.moodQuadrant)?.label ?: "Sin marcar"
                    val pieces = buildList {
                        add(shortDate(entry.dateKey))
                        add(moodLabel)
                        if (entry.sleepHours > 0f) add("${String.format(esLocale, "%.1f", entry.sleepHours)} h")
                        if (entry.sunlightDone) add("luz natural")
                        if (entry.whatHelped.isNotBlank()) add("ayudó: ${entry.whatHelped}")
                    }
                    InlineNoteRule(text = pieces.joinToString(" · "))
                }
            }
        }
    }
}
