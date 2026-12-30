package com.example.core

import java.text.Normalizer
import kotlin.coroutines.cancellation.CancellationException

fun interface Modelo { suspend fun pedir(sistema: String, texto: String, profundo: Boolean): String }

data class Recuerdo(val texto: String, val confirmado: Boolean, val dia: Long)
data class Estado(
    val alerta: Int = 0,
    val hipotesis: String = "",
    val preguntas: List<String> = emptyList(),
    val respuestas: List<String> = emptyList()
)
enum class Jugada(val guia: String) {
    ESCUCHAR("Refleja lo esencial con precisión. Sin consejos ni preguntas."),
    PREGUNTAR("Haz una sola pregunta sobre lo que falta saber."),
    PATRON("Propón el patrón como hipótesis, con sus palabras, y pregunta si se reconoce."),
    CUESTIONAR("Con tacto, separa el hecho de la interpretación y pide evidencia en contra."),
    PASO("Acuerda un solo paso pequeño y concreto."),
    CONTENER("Breve y cercano. Pregunta directamente si está a salvo.")
}
data class Analisis(
    val emocion: String = "", val intencion: String = "", val hechos: String = "",
    val interpretacion: String = "", val falta: String = "", val patron: String = "",
    val riesgo: Boolean = false
)
data class Turno(val respuesta: String, val estado: Estado, val mostrarApoyo: Boolean, val jugada: Jugada?)

private val MARCAS = Regex("\\p{Mn}+")
private val NO_LETRAS = Regex("[^a-z]+")
fun normalizar(s: String) = MARCAS.replace(Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD), "")
fun palabras(s: String) = normalizar(s).split(NO_LETRAS).filter { it.length >= 4 }.toSet()
fun parecido(a: String, b: String): Double {
    val x = palabras(a); val y = palabras(b)
    return if (x.isEmpty() || y.isEmpty()) 0.0 else (x intersect y).size.toDouble() / (x union y).size
}

object Ruta {
    private val DENSO = Regex("siempre|nunca|no se que hacer|por que|otra vez|no puedo dejar de|decidir")
    fun esProfunda(texto: String, e: Estado) =
        e.alerta > 0 || texto.length >= 160 || DENSO.containsMatchIn(normalizar(texto))
}

object Memoria {
    fun elegir(todos: List<Recuerdo>, texto: String, hoy: Long, n: Int = 3): List<Recuerdo> =
        todos.map { r ->
            val tema = parecido(r.texto, texto)
            val puntos = if (tema == 0.0) 0.0
                else tema * 3 + (if (r.confirmado) 0.5 else 0.0) + 1.0 / (1 + (hoy - r.dia) / 14.0)
            r to puntos
        }.filter { it.second > 0 }.sortedByDescending { it.second }.take(n).map { it.first }
}

object Estratega {
    fun elegir(a: Analisis, e: Estado): Jugada = when {
        a.riesgo || e.alerta >= 3 -> Jugada.CONTENER
        "desahogo" in normalizar(a.intencion) -> Jugada.ESCUCHAR
        a.patron.isNotBlank() && parecido(a.patron, e.hipotesis) < 0.6 -> Jugada.PATRON
        a.falta.isNotBlank() && e.preguntas.size < 2 -> Jugada.PREGUNTAR
        a.interpretacion.isNotBlank() -> Jugada.CUESTIONAR
        "practic" in normalizar(a.intencion) -> Jugada.PASO
        else -> Jugada.ESCUCHAR
    }
}

object Verificador {
    fun problemas(r: String, e: Estado): List<String> = buildList {
        if (r.count { it == '?' } > 1) add("Haz como máximo una pregunta.")
        if (e.respuestas.any { parecido(it, r) > 0.55 }) add("No repitas lo que ya dijiste; aporta algo nuevo.")
        if (e.preguntas.any { q -> r.split('.', '¿').any { '?' in it && parecido(q, it) > 0.6 } })
            add("Esa pregunta ya la hiciste.")
    }
}

class Orquestador(private val modelo: Modelo, private val detectorLocal: (String) -> Boolean) {
    private val base = "Eres Remanso, un acompañante cercano, lúcido y directo. Español natural. " +
        "No des la razón por inercia, no uses frases hechas ni avisos innecesarios. No diagnostiques."

    suspend fun responder(
        texto: String, historial: String, recuerdos: List<Recuerdo>, e: Estado, hoy: Long
    ): Turno {
        val local = detectorLocal(texto)
        val profunda = local || Ruta.esProfunda(texto, e)
        val analisis = if (profunda) analizar(texto, historial).let { it.copy(riesgo = it.riesgo || local) } else null
        val jugada = analisis?.let { Estratega.elegir(it, e) }
        val memoria = Memoria.elegir(recuerdos, texto, hoy).joinToString("\n") { "- ${it.texto}" }
        val sistema = buildString {
            append(base)
            jugada?.let { append("\nTu jugada ahora: ${it.guia}") }
            analisis?.let { append("\nAnálisis: $it") }
            if (e.alerta > 0) append("\nHubo señales de riesgo hace poco: mantente atento sin alarmar.")
            if (memoria.isNotEmpty()) append("\nRecuerdos pertinentes (no los recites):\n$memoria")
            append("\nSolo si ves riesgo para su vida, termina con [RIESGO].")
        }
        val entrada = "$historial\nPersona: $texto"
        var r = modelo.pedir(sistema, entrada, profunda)
        var riesgo = local || analisis?.riesgo == true || "[RIESGO]" in r
        if (profunda && !riesgo) {
            val fallos = Verificador.problemas(r, e)
            if (fallos.isNotEmpty())
                r = modelo.pedir("$sistema\nReescribe corrigiendo: ${fallos.joinToString(" ")}", "$entrada\nBorrador: $r", false)
            riesgo = "[RIESGO]" in r
        }
        r = r.replace("[RIESGO]", "").trim()
        val nuevas = r.split('.', '¿', '\n').filter { '?' in it }
        val estado = Estado(
            alerta = if (riesgo) 4 else maxOf(0, e.alerta - 1),
            hipotesis = if (jugada == Jugada.PATRON) analisis!!.patron else e.hipotesis,
            preguntas = (e.preguntas + nuevas).takeLast(4),
            respuestas = (e.respuestas + r).takeLast(4)
        )
        return Turno(r, estado, riesgo, jugada)
    }

    private suspend fun analizar(texto: String, historial: String): Analisis {
        val crudo = try {
            modelo.pedir(
                "Analiza, no respondas. Una línea por campo, vacío si no aplica: EMOCION:, INTENCION: " +
                    "(desahogo, practica o entender), HECHOS:, INTERPRETACION:, FALTA:, PATRON:, RIESGO: (si/no).",
                "$historial\nPersona: $texto", true
            )
        } catch (c: CancellationException) { throw c } catch (x: Exception) { return Analisis() }
        val m = crudo.lines().filter { ':' in it }.associate {
            normalizar(it.substringBefore(':')).trim(' ', '*', '-') to it.substringAfter(':').trim(' ', '*')
        }
        fun c(k: String) = m[k].orEmpty()
        return Analisis(c("emocion"), c("intencion"), c("hechos"), c("interpretacion"),
            c("falta"), c("patron"), normalizar(c("riesgo")).startsWith("si"))
    }
}
