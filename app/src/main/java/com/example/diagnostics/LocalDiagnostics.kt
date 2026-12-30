package com.example.diagnostics

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DiagnosticEvent(
    val timestampMs: Long,
    val code: String,
    val latencyMs: Long? = null,
    val detail: String = ""
)

/**
 * Strictly local, zero-PII diagnostic ring buffer.
 * Records only event codes, numeric timings, and error classes — never user text, notes, or contacts.
 */
object LocalDiagnostics {
    private const val MAX_EVENTS = 80
    private val buffer = ArrayDeque<DiagnosticEvent>(MAX_EVENTS)
    private val lock = Any()

    fun record(code: String, latencyMs: Long? = null, detail: String = "") {
        val safeDetail = detail.take(48).replace("\n", " ")
        synchronized(lock) {
            if (buffer.size >= MAX_EVENTS) buffer.removeFirst()
            buffer.addLast(DiagnosticEvent(System.currentTimeMillis(), code, latencyMs, safeDetail))
        }
    }

    fun snapshot(): List<DiagnosticEvent> = synchronized(lock) { buffer.toList() }

    fun latencySummary(): String {
        val events = snapshot()
        if (events.isEmpty()) return "Sin métricas todavía."
        val ttfts = events.filter { it.code == "AI_TTFT" }.mapNotNull { it.latencyMs }
        val avgTtft = if (ttfts.isNotEmpty()) "${ttfts.average().toLong()} ms" else "—"
        val lastTtft = ttfts.lastOrNull()?.let { "$it ms" } ?: "—"
        val fastRoutes = events.count { it.code == "AI_ROUTE" && it.detail.contains("flash-lite") }
        val deepRoutes = events.count { it.code == "AI_ROUTE" && it.detail.contains("hydrogen") }
        val failovers = events.count { it.code == "AI_FAILOVER" || it.code == "AI_PRIMARY_TIMEOUT" }
        val retries = events.count { it.code == "AI_TRANSIENT_RETRY" }
        val stalls = events.count { it.code == "AI_STALL_TIMEOUT" }
        val salvaged = events.count { it.code == "AI_PARTIAL_SALVAGED" }
        val circuitSkips = events.count { it.code == "AI_CIRCUIT_SKIP" || it.code == "AI_CIRCUIT_OPEN" }
        val hardErrors = events.count { it.code == "AI_NON_TRANSIENT_ERR" }
        return buildString {
            append("Primera palabra: última $lastTtft · media $avgTtft\n")
            append("Rutas: ágil $fastRoutes · profunda $deepRoutes · respaldos $failovers\n")
            append("Red/estabilidad: reintentos $retries · pausas $stalls · salvados $salvaged · desvío auto $circuitSkips · errores fijos $hardErrors")
        }
    }

    fun formattedReport(): String {
        val df = SimpleDateFormat("HH:mm:ss", Locale.US)
        val events = snapshot().reversed()
        if (events.isEmpty()) return "Sin eventos técnicos registrados en esta sesión."
        val header = latencySummary()
        val lines = events.take(28).joinToString("\n") { ev ->
            val lat = ev.latencyMs?.let { " · ${it}ms" }.orEmpty()
            val det = if (ev.detail.isNotBlank()) " (${ev.detail})" else ""
            "${df.format(Date(ev.timestampMs))}  ${ev.code}$lat$det"
        }
        return "$header\n\n$lines"
    }

    fun clear() = synchronized(lock) { buffer.clear() }
}
