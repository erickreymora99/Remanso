package com.example.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.DailyEntry
import com.example.data.MoodQuadrant
import com.example.data.RemansoSettings
import com.example.data.ScreeningResult
import com.example.data.ThoughtRecord
import com.example.domain.CircadianAnalytics
import com.example.domain.CircadianReport
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a crisp, print-ready 1-page vector PDF clinical summary (A4-proportioned 595x842 pt)
 * featuring a real chronobiology actogram raster plot, 2D emotional quadrant density map,
 * circadian regularity stats, PHQ-9/GAD-7 history, and physician differential checklist.
 */
object ClinicalPdfExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f

    fun generateToCacheFile(
        context: Context,
        settings: RemansoSettings,
        entries: List<DailyEntry>,
        screenings: List<ScreeningResult>,
        thoughts: List<ThoughtRecord>
    ): File {
        val dir = File(context.cacheDir, "clinical").apply { mkdirs() }
        val outFile = File(dir, "remanso_expediente_1pag.pdf")
        FileOutputStream(outFile).use { fos ->
            writePdf(fos, settings, entries, screenings, thoughts)
        }
        return outFile
    }

    fun writePdf(
        output: java.io.OutputStream,
        settings: RemansoSettings,
        entries: List<DailyEntry>,
        screenings: List<ScreeningResult>,
        thoughts: List<ThoughtRecord>
    ) {
        val report = CircadianAnalytics.analyze(entries, maxDays = 21)
        val df = SimpleDateFormat("dd/MM/yyyy", Locale.US)

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        // Clean light editorial paper background for effortless clinical printing
        c.drawColor(Color.WHITE)

        val inkDark = Color.parseColor("#142233")
        val inkMuted = Color.parseColor("#54657A")
        val ruleColor = Color.parseColor("#D5DCE4")
        val sageInk = Color.parseColor("#3D7A63")
        val amberInk = Color.parseColor("#B87A24")
        val slateFill = Color.parseColor("#E9EEF3")

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 18f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 9.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            textSize = 8.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ruleColor
            strokeWidth = 0.8f
        }

        var y = 44f
        c.drawText("Remanso — Resumen clínico personal", MARGIN, y, titlePaint)
        y += 14f
        c.drawText(
            "Generado: ${df.format(Date())}   ·   Persona: ${settings.userName.ifBlank { "Usuario" }}   ·   Notas locales sin diagnóstico automático",
            MARGIN, y, mutedPaint
        )
        y += 10f
        c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 18f

        // Section 1: Circadian metrics + Vector Actogram
        c.drawText("1. RITMO CIRCADIANO Y SUEÑO (${report.sampleDays} días registrados)", MARGIN, y, sectionPaint)
        y += 14f
        val esLocale = Locale.forLanguageTag("es")
        val avgTxt = if (report.avgSleepHours > 0f) String.format(esLocale, "%.1f h/noche", report.avgSleepHours) else "Sin datos"
        val regTxt = report.regularityScore?.let { "$it / 100" } ?: "Pendiente (requiere ≥3 horarios)"
        val sdTxt = report.wakeStdDevMinutes?.let { "±$it min" } ?: "—"
        c.drawText("Promedio sueño: $avgTxt    ·    Regularidad al despertar: $regTxt ($sdTxt)    ·    Luz natural: ${report.sunlightDays}/${report.sampleDays} días", MARGIN, y, bodyPaint)
        y += 12f

        val sortedEntries = entries.sortedByDescending { it.dateKey }.take(21)
        val melatoninNotes = sortedEntries.map { it.melatoninNote.trim() }.filter { it.isNotEmpty() }.distinct().take(2)
        val melLine = if (melatoninNotes.isNotEmpty()) {
            "Melatonina anotada: ${melatoninNotes.joinToString(" | ")}"
        } else {
            "Melatonina: sin dosis ni horarios anotados en este periodo."
        }
        c.drawText(ellipsize(melLine, 95), MARGIN, y, mutedPaint)
        y += 12f

        // Draw Vector Actogram (left) + 2D Quadrant Density Map (right)
        val chartTop = y
        val actogramRect = RectF(MARGIN, chartTop, MARGIN + 335f, chartTop + 135f)
        drawActogram(c, actogramRect, report, inkMuted, sageInk, amberInk, slateFill)

        val quadRect = RectF(MARGIN + 355f, chartTop, PAGE_WIDTH - MARGIN, chartTop + 135f)
        drawQuadrantMap(c, quadRect, report, inkDark, inkMuted, ruleColor, sageInk, amberInk)
        y = chartTop + 150f

        report.intraSubjectNote?.let { note ->
            c.drawText("Observación intra-sujeto: ${ellipsize(note, 96)}", MARGIN, y, mutedPaint)
            y += 14f
        }

        // Section 2: Screenings table
        y += 6f
        c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 16f
        c.drawText("2. CRIBADOS ORIENTATIVOS (no sustituyen evaluación médica o psicológica)", MARGIN, y, sectionPaint)
        y += 14f
        if (screenings.isEmpty()) {
            c.drawText("Aún no hay registros de PHQ-9 ni GAD-7 guardados.", MARGIN, y, mutedPaint)
            y += 14f
        } else {
            screenings.take(5).forEach { s ->
                val flag = if (s.selfHarmPositive) "   [Ítem 9 positivo — explorar seguridad con calma]" else ""
                c.drawText("• ${s.type}  (${df.format(Date(s.createdAt))}):  ${s.score} puntos$flag", MARGIN + 4f, y, bodyPaint)
                y += 13f
            }
        }

        // Section 3: Triggers / helpers / thought patterns
        y += 8f
        c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 16f
        c.drawText("3. PATRONES Y CONTEXTO RECIENTE", MARGIN, y, sectionPaint)
        y += 14f
        val triggers = entries.take(21).map { it.trigger.trim() }.filter { it.isNotEmpty() }.distinct().take(3)
        val helped = entries.take(21).map { it.whatHelped.trim() }.filter { it.isNotEmpty() }.distinct().take(3)
        val biases = thoughts.take(6).map { it.patternTag.trim() }.filter { it.isNotEmpty() }.distinct().take(3)
        c.drawText("Disparadores frecuentes: ${if (triggers.isEmpty()) "—" else ellipsize(triggers.joinToString(" · "), 75)}", MARGIN, y, bodyPaint)
        y += 13f
        c.drawText("Qué dio alivio: ${if (helped.isEmpty()) "—" else ellipsize(helped.joinToString(" · "), 82)}", MARGIN, y, bodyPaint)
        y += 13f
        c.drawText("Sesgos observados en notas: ${if (biases.isEmpty()) "—" else ellipsize(biases.joinToString(" · "), 72)}", MARGIN, y, bodyPaint)
        y += 18f

        // Section 4: Physician Differential Checklist
        c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 16f
        c.drawText("4. CHECKLIST MÉDICO Y ENDOCRINO PARA COMENTAR EN CONSULTA", MARGIN, y, sectionPaint)
        y += 15f
        val hasMelatoninLogs = entries.any { it.melatoninNote.isNotBlank() }
        val checklist = buildList {
            add("Evaluar causas físicas de cansancio que el médico considere (ej. tiroides, sangre o vitaminas)")
            add("Calidad del sueño: despertares nocturnos, descanso real o posibles pausas respiratorias")
            if (hasMelatoninLogs) {
                add("Revisión de dosis y horario de la melatonina registrada en tus notas")
            }
            add("Duración del ánimo bajo y cambios recientes de energía o motivación")
        }
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        checklist.forEach { item ->
            c.drawRect(MARGIN + 2f, y - 7.5f, MARGIN + 10.5f, y + 1f, boxPaint)
            c.drawText(item, MARGIN + 18f, y, bodyPaint)
            y += 16f
        }

        // Editable brief notes box
        y += 8f
        c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 16f
        c.drawText("5. NOTAS DEL PROFESIONAL / PREGUNTAS PARA ESTA CONSULTA", MARGIN, y, sectionPaint)
        y += 14f
        val notesBox = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, (y + 110f).coerceAtMost(PAGE_HEIGHT - 55f))
        c.drawRoundRect(notesBox, 6f, 6f, boxPaint)

        // Quiet footer
        c.drawText(
            "PDF generado localmente en tu teléfono (sin subir este documento a la nube).",
            MARGIN, PAGE_HEIGHT - 28f, mutedPaint
        )

        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
    }

    private fun ellipsize(text: String, maxChars: Int): String {
        val clean = text.trim()
        if (clean.length <= maxChars) return clean
        val sliced = clean.take(maxChars - 1)
        val lastSpace = sliced.lastIndexOf(' ')
        return (if (lastSpace > maxChars / 2) sliced.substring(0, lastSpace) else sliced).trimEnd(' ', ',', ';', ':') + "…"
    }

    private fun drawActogram(
        c: Canvas,
        rect: RectF,
        report: CircadianReport,
        inkMuted: Int,
        sageInk: Int,
        amberInk: Int,
        slateFill: Int
    ) {
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slateFill }
        c.drawRoundRect(rect, 6f, 6f, bg)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            textSize = 7f
        }
        c.drawText("Actograma (22h → 12h)  ·  ● luz  ·  ▭ sin hora exacta", rect.left + 8f, rect.top + 12f, labelPaint)

        val plotLeft = rect.left + 10f
        val plotRight = rect.right - 10f
        val plotTop = rect.top + 20f
        val plotBottom = rect.bottom - 16f
        val plotW = plotRight - plotLeft

        // Window: 22:00 (1320) to 12:00 next day (+840 min span)
        val totalSpan = 840f
        fun xFor(relMinutes: Float): Float = plotLeft + (relMinutes.coerceIn(0f, totalSpan) / totalSpan) * plotW

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sageInk }
        val barHollowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = amberInk }

        val nights = report.nights
        if (nights.isEmpty()) {
            c.drawText("Aún sin noches registradas", plotLeft + 10f, (plotTop + plotBottom) / 2f, labelPaint)
        } else {
            val rowH = ((plotBottom - plotTop) / nights.size.coerceAtLeast(1)).coerceIn(3f, 12f)
            nights.forEachIndexed { idx, night ->
                val yMid = plotTop + idx * rowH + rowH / 2f
                val hasWake = night.wakeMinutes != null
                val wakeRel = if (night.wakeMinutes != null) {
                    if (night.wakeMinutes >= 1320) night.wakeMinutes - 1320f else night.wakeMinutes + 120f
                } else {
                    600f
                }
                val startRel = (wakeRel - night.sleepHours * 60f).coerceAtLeast(0f)
                val barRect = RectF(xFor(startRel), yMid - (rowH * 0.34f), xFor(wakeRel), yMid + (rowH * 0.34f))
                if (hasWake) {
                    c.drawRoundRect(barRect, 2f, 2f, barPaint)
                } else if (night.sleepHours > 0f) {
                    c.drawRoundRect(barRect, 2f, 2f, barHollowPaint)
                }
                if (night.sunlightDone) {
                    c.drawCircle((xFor(wakeRel) + 5f).coerceAtMost(plotRight - 2f), yMid, (rowH * 0.32f).coerceIn(1.8f, 3.2f), sunPaint)
                }
            }
        }

        c.drawText("22h", xFor(0f) - 4f, rect.bottom - 5f, labelPaint)
        c.drawText("02h", xFor(240f) - 6f, rect.bottom - 5f, labelPaint)
        c.drawText("06h", xFor(480f) - 6f, rect.bottom - 5f, labelPaint)
        c.drawText("10h", xFor(720f) - 6f, rect.bottom - 5f, labelPaint)
    }

    private fun drawQuadrantMap(
        c: Canvas,
        rect: RectF,
        report: CircadianReport,
        inkDark: Int,
        inkMuted: Int,
        ruleColor: Int,
        sageInk: Int,
        amberInk: Int
    ) {
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ruleColor
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val midX = rect.centerX()
        val midY = rect.centerY() + 6f
        val inner = RectF(rect.left, rect.top + 16f, rect.right, rect.bottom)
        c.drawRoundRect(inner, 6f, 6f, stroke)
        c.drawLine(midX, inner.top, midX, inner.bottom, stroke)
        c.drawLine(inner.left, midY, inner.right, midY, stroke)

        val lbl = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 7f
            textAlign = Paint.Align.CENTER
        }
        val head = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            textSize = 7f
        }
        c.drawText("Mapa emocional (densidad)", rect.left, rect.top + 10f, head)

        val cells = listOf(
            Triple(MoodQuadrant.INQUIETO, RectF(inner.left, inner.top, midX, midY), Color.parseColor("#B87A4E")),
            Triple(MoodQuadrant.ENERGIA, RectF(midX, inner.top, inner.right, midY), amberInk),
            Triple(MoodQuadrant.PESADO, RectF(inner.left, midY, midX, inner.bottom), Color.parseColor("#546E8A")),
            Triple(MoodQuadrant.SERENO, RectF(midX, midY, inner.right, inner.bottom), sageInk)
        )
        cells.forEach { (q, cell, color) ->
            val d = report.quadrantDensities[q] ?: 0f
            if (d > 0f) {
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = color
                    alpha = (45 + d * 120).toInt().coerceIn(40, 175)
                }
                c.drawCircle(cell.centerX(), cell.centerY(), 10f + d * 18f, fill)
            }
            c.drawText(q.label, cell.centerX(), cell.centerY() + 2.5f, lbl)
        }
    }
}
