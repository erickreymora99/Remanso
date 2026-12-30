package com.example.domain

import com.example.data.DailyEntry
import com.example.data.MoodQuadrant
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class ActogramNight(
    val dateKey: String,
    val wakeMinutes: Int?,      // Minutes from midnight (0..1439)
    val sleepHours: Float,
    val sunlightDone: Boolean,
    val quadrant: MoodQuadrant?
)

data class CircadianReport(
    val sampleDays: Int,
    val avgSleepHours: Float,
    val sunlightDays: Int,
    val wakeSpreadMinutes: Int?,
    val wakeStdDevMinutes: Int?,
    val regularityScore: Int?,       // 0..100 proxy of Sleep Regularity Index (only when >= 3 wake times)
    val moodInsightReliable: Boolean,
    val intraSubjectNote: String?,   // Suppressed when sample size or effect size is insufficient
    val nights: List<ActogramNight>, // Ordered oldest -> newest for chronological actogram rendering
    val quadrantDensities: Map<MoodQuadrant, Float> // Normalized 0..1 densities for 2D KDE contour map
)

/**
 * Computational psychiatry & chronobiology helpers.
 * Compares the person strictly against their own baseline and stays silent when n is too small.
 */
object CircadianAnalytics {

    fun parseTimeMinutes(raw: String): Int? {
        val match = Regex("^(\\d{1,2}):(\\d{2})$").find(raw.trim()) ?: return null
        val h = match.groupValues[1].toIntOrNull() ?: return null
        val m = match.groupValues[2].toIntOrNull() ?: return null
        return if (h in 0..23 && m in 0..59) h * 60 + m else null
    }

    fun formatMinutesAsClock(minutes: Int): String {
        val clamped = ((minutes % 1440) + 1440) % 1440
        val h = clamped / 60
        val m = clamped % 60
        return "%02d:%02d".format(h, m)
    }

    internal fun isConsecutiveCalendarDay(prevKey: String, nextKey: String): Boolean {
        return try {
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
                isLenient = false
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            val prevMs = fmt.parse(prevKey.trim())?.time ?: return false
            val nextMs = fmt.parse(nextKey.trim())?.time ?: return false
            val diffDays = kotlin.math.round((nextMs - prevMs).toDouble() / 86_400_000.0).toLong()
            diffDays == 1L
        } catch (_: Exception) {
            false
        }
    }

    fun analyze(entries: List<DailyEntry>, maxDays: Int = 21): CircadianReport {
        val deduped = entries
            .groupBy { it.dateKey.trim() }
            .values
            .mapNotNull { group -> group.maxByOrNull { it.updatedAt } }
        val recentDesc = deduped.sortedByDescending { it.dateKey }.take(maxDays)
        val chronological = recentDesc.reversed()

        val nights = chronological.map { e ->
            ActogramNight(
                dateKey = e.dateKey,
                wakeMinutes = parseTimeMinutes(e.wakeTime),
                sleepHours = if (e.sleepHours.isFinite()) e.sleepHours.coerceIn(0f, 16f) else 0f,
                sunlightDone = e.sunlightDone,
                quadrant = MoodQuadrant.fromKey(e.moodQuadrant)
            )
        }

        val validSleep = nights.map { it.sleepHours }.filter { it > 0f }
        val avgSleep = if (validSleep.isNotEmpty()) validSleep.average().toFloat() else 0f
        val sunlightDays = recentDesc.count { it.sunlightDone }

        // Circular 24h statistics avoid midnight wrap-around artifacts (e.g. 23:50 ↔ 00:10 -> SD ~10 min, not 710 min)
        val wakeMins = nights.mapNotNull { it.wakeMinutes }
        val wakeSpread: Int?
        val wakeStdDev: Int?
        if (wakeMins.size >= 2) {
            val twoPi = 2.0 * kotlin.math.PI
            val sinSum = wakeMins.sumOf { kotlin.math.sin((it / 1440.0) * twoPi) }
            val cosSum = wakeMins.sumOf { kotlin.math.cos((it / 1440.0) * twoPi) }
            val resultantR = kotlin.math.hypot(sinSum, cosSum) / wakeMins.size
            if (resultantR < 0.15) {
                // Wake times are dispersed nearly uniformly around the 24h clock (e.g. 00:00 vs 12:00)
                wakeSpread = 720
                wakeStdDev = if (wakeMins.size >= 3) 360 else null
            } else {
                val meanAngle = kotlin.math.atan2(sinSum, cosSum)
                val meanMin = ((meanAngle / twoPi) * 1440.0 + 1440.0) % 1440.0
                val signedOffsets = wakeMins.map { m ->
                    var d = m - meanMin
                    if (d > 720.0) d -= 1440.0
                    if (d < -720.0) d += 1440.0
                    d
                }
                wakeSpread = (signedOffsets.max() - signedOffsets.min()).roundToInt()
                wakeStdDev = if (wakeMins.size >= 3) {
                    val variance = signedOffsets.map { it * it }.average()
                    sqrt(variance).roundToInt()
                } else null
            }
        } else {
            wakeSpread = null
            wakeStdDev = null
        }

        // Regularity score (100 = identical wake time every morning; gentle decay per 15 min SD)
        val regularity = wakeStdDev?.let { sd ->
            (100.0 - (sd / 1.5)).roundToInt().coerceIn(10, 100)
        }

        // Intra-subject lag-1 sleep -> next-day mood association (strictly consecutive calendar days, suppressed if n < 10)
        val pairs = mutableListOf<Pair<Float, Int>>()
        for (i in 0 until chronological.size - 1) {
            val prev = chronological[i]
            val next = chronological[i + 1]
            if (!isConsecutiveCalendarDay(prev.dateKey, next.dateKey)) continue
            val sleepPrev = if (prev.sleepHours.isFinite()) prev.sleepHours.coerceIn(0f, 16f) else 0f
            val moodNext = next.mood
            if (sleepPrev > 0f && next.moodQuadrant.isNotBlank()) {
                pairs.add(sleepPrev to moodNext)
            }
        }

        var insight: String? = null
        var reliable = false
        if (pairs.size >= 10) {
            val avgS = pairs.map { it.first }.average()
            val above = pairs.filter { it.first >= avgS }.map { it.second }
            val below = pairs.filter { it.first < avgS }.map { it.second }
            if (above.size >= 3 && below.size >= 3) {
                val delta = above.average() - below.average()
                if (abs(delta) >= 0.9) {
                    reliable = true
                    insight = if (delta > 0) {
                        "Respecto a tu propia línea base, tras noches por encima de tu promedio de sueño sueles amanecer más despejado."
                    } else {
                        "En tus registros recientes el descanso por sí solo no explica cómo te sientes al día siguiente; puede influir estrés, luz u otros factores que vale la pena comentar con un profesional."
                    }
                }
            }
        }

        val counts = MoodQuadrant.entries.associateWith { q ->
            recentDesc.count { it.moodQuadrant == q.key }.toFloat()
        }
        val maxCount = counts.values.maxOrNull()?.coerceAtLeast(1f) ?: 1f
        val densities = counts.mapValues { (_, v) -> (v / maxCount).coerceIn(0f, 1f) }

        return CircadianReport(
            sampleDays = recentDesc.size,
            avgSleepHours = avgSleep,
            sunlightDays = sunlightDays,
            wakeSpreadMinutes = wakeSpread,
            wakeStdDevMinutes = wakeStdDev,
            regularityScore = regularity,
            moodInsightReliable = reliable,
            intraSubjectNote = insight,
            nights = nights,
            quadrantDensities = densities
        )
    }
}
