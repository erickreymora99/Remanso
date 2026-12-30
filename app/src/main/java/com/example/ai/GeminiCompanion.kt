package com.example.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.data.ChatMessage
import com.example.data.CompanionPace
import com.example.data.ReplyLength
import com.example.diagnostics.LocalDiagnostics
import com.example.domain.ClinicalScenarioCatalog
import com.example.domain.ConversationState
import com.example.domain.FatigueState
import com.example.domain.PersonalInsightEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random

private const val TAG = "GeminiCompanion"
private const val PRIMARY_TTFT_LOW_MS = 22_000L
private const val PRIMARY_TTFT_MEDIUM_MS = 32_000L
private const val FALLBACK_TTFT_MS = 28_000L
private const val STREAM_STALL_MS = 14_000L
private const val STREAM_TOTAL_CAP_MS = 58_000L
private const val CIRCUIT_COOLDOWN_MS = 90_000L
private const val CIRCUIT_FAILURE_THRESHOLD = 2
private const val STREAM_FLUSH_MS = 24L
private const val MIN_SALVAGE_CHARS = 90

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|502|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests",
    "deadline exceeded", "stream was reset", "connection reset", "broken pipe",
    "temporarily unavailable", "internal error", "try again"
)
private val MUSIC_INTENT_REGEX = Regex("\\b(m[uú]sica|canci[oó]n|pieza|playlist|youtube|escuchar|disco|obra|compositor|cello|piano|sonata|cuarteto|sinfon[ií]a|jazz|ambient|cl[aá]sica)\\b")
private val APP_HELP_REGEX = Regex("\\b(tarjeta|campo|mirar este pensamiento|reframe|c[oó]mo usar|qu[eé] pongo|funciona la app)\\b")
private val HEALTH_HINT_REGEX = Regex("\\b(sue[ñn]o|insomnio|desmay|cansad|fatiga|m[eé]dico|consulta|melatonina|dormir|taquicardia|mareo)\\b")

class GeminiCompanion(private val context: Context) {

    // Soft circuit breaker for gemini-4-hydrogen: opens for 90s after 2 consecutive transient
    // failures so the user stops waiting on a saturated primary model.
    private val primaryFailureStreak = AtomicInteger(0)
    private val primaryCooldownUntilMs = AtomicLong(0L)

    // Reusable stateless model instances (avoids allocating a fresh client wrapper per call).
    private val deepenPrimaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MEDIUM }
                maxOutputTokens = 4096
            }
        )
    }
    private val deepenFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
                maxOutputTokens = 3072
            }
        )
    }
    private val summarizeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
                maxOutputTokens = 320
            }
        )
    }
    private val sundayPrimaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
                maxOutputTokens = 1024
            }
        )
    }
    private val sundayFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
                maxOutputTokens = 1024
            }
        )
    }
    private val rehearsalPrimaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
                maxOutputTokens = 512
            }
        )
    }
    private val rehearsalFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
                maxOutputTokens = 512
            }
        )
    }

    internal fun isPrimaryInCooldown(nowMs: Long = System.currentTimeMillis()): Boolean =
        nowMs < primaryCooldownUntilMs.get()

    internal fun recordPrimarySuccess() {
        primaryFailureStreak.set(0)
        primaryCooldownUntilMs.set(0L)
    }

    internal fun recordPrimaryTransientFailure(nowMs: Long = System.currentTimeMillis()) {
        val streak = primaryFailureStreak.incrementAndGet()
        if (streak >= CIRCUIT_FAILURE_THRESHOLD) {
            primaryCooldownUntilMs.set(nowMs + CIRCUIT_COOLDOWN_MS)
            LocalDiagnostics.record("AI_CIRCUIT_OPEN", detail = "hydrogen:${CIRCUIT_COOLDOWN_MS / 1000}s")
        }
    }

    /**
     * Checks basic internet capability WITHOUT requiring NET_CAPABILITY_VALIDATED, which often
     * returns false on valid Wi-Fi, hotspots, VPNs, and emulators and falsely blocks real chat.
     */
    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /**
     * Produces a calm, honest Spanish message matching the REAL failure instead of always blaming connectivity.
     */
    fun describeError(e: Exception): String {
        val msg = e.message.orEmpty().lowercase()
        return when {
            e is TimeoutCancellationException || e is RequestTimeoutException || "deadline" in msg || "timeout" in msg ->
                "La respuesta tardó más de lo normal. Tu mensaje quedó guardado; toca para reintentar."
            "app check" in msg || Regex("\\b403\\b").containsMatchIn(msg) ->
                "El servidor rechazó la verificación de seguridad (403). Si es APK Release, falta configurar App Check / reCAPTCHA."
            e is QuotaExceededException || Regex("\\b429\\b").containsMatchIn(msg) || "quota" in msg || "resource exhausted" in msg ->
                "Hay mucha demanda temporal en el servicio (429). Espera unos segundos y reintenta."
            e is IOException || "unknownhost" in msg || "unable to resolve host" in msg || "failed to connect" in msg || "network" in msg ->
                "Se interrumpió la red un momento. Tu nota quedó guardada aquí."
            e is ServerException || Regex("\\b50[0234]\\b").containsMatchIn(msg) ->
                "El servidor estuvo saturado un instante. Tu nota quedó guardada para reintentar."
            else ->
                "No llegó la respuesta esta vez (${e.javaClass.simpleName}). Tu mensaje quedó guardado aquí."
        }
    }

    fun detectSafetySignal(text: String): Boolean = SafetyGuard.evaluateRisk(text)

    fun detectOfflineCard(text: String): String = SafetyGuard.suggestOfflineCard(text).wireName

    private fun buildSystemPrompt(
        contextSnapshot: String,
        fatigue: FatigueState,
        isRehearsal: Boolean,
        pace: CompanionPace = CompanionPace.EQUILIBRADO,
        liveThreadSummary: String = "",
        userName: String = "",
        replyLength: ReplyLength = ReplyLength.BALANCED,
        preferredDomains: String = "",
        currentUserText: String = "",
        turnGuidance: String = ""
    ): Content {
        val cleanName = userName.trim()
        val person = cleanName.ifBlank { "la persona" }
        val lowerText = currentUserText.lowercase()
        val needsMusicRule = com.example.domain.ContextFacet.MUSIC_REHEARSAL in fatigue.facets ||
            MUSIC_INTENT_REGEX.containsMatchIn(lowerText)
        val needsAppHelpRule = APP_HELP_REGEX.containsMatchIn(lowerText)
        val needsHealthRule = com.example.domain.ContextFacet.MEDICAL_CONSULT in fatigue.facets ||
            com.example.domain.ContextFacet.SLEEP_CIRCADIAN in fatigue.facets ||
            HEALTH_HINT_REGEX.containsMatchIn(lowerText)
        val nameDirective = if (cleanName.isNotBlank()) {
            "Dirígete a esta persona como \"$cleanName\"."
        } else {
            "Habla en segunda persona cercana («tú»), sin inventar un nombre."
        }
        val lengthGuidance = when (replyLength) {
            ReplyLength.CONCISE -> "Extensión preferida: concisa y clara (1 a 2 párrafos breves, ~60–110 palabras en charla cotidiana; algo más solo si pide detalle)."
            ReplyLength.BALANCED -> "Extensión preferida: equilibrada y natural (2 a 3 párrafos cortos, ~95–180 palabras en charla cotidiana; hasta 4 en profundidad)."
            ReplyLength.DETAILED -> "Extensión preferida: amplia y desarrollada (3 a 4 párrafos fluidos, ~150–260 palabras cuando el tema da para explorar con ejemplos, matices y conexión)."
        }
        val domainHint = preferredDomains.trim().takeIf { it.isNotBlank() }?.let {
            "Cuando una metáfora o analogía ayude, prioriza imágenes cercanas a sus intereses ($it) antes que ejemplos genéricos."
        } ?: "Cuando propongas una metáfora o analogía, varía entre dominios cotidianos (agua, clima, pestañas del navegador, tráfico, arquitectura, cocina, espacio, naturaleza, etc.)."

        val pacingNote = when {
            fatigue.state == ConversationState.CRISIS_SEGURIDAD ->
                "ESTADO ACTUAL — SEGURIDAD: mantén cercanía firme y calmada, NO cortes la charla ni suenes alarmista; pregunta con suavidad si está pensando en hacerse daño y usa \"card\": \"SUPPORT\"."
            fatigue.state == ConversationState.ANSIEDAD_AGUDA ->
                "ESTADO ACTUAL — ANSIEDAD AGUDA (INCLUSO DE MADRUGADA): $person siente ansiedad intensa, miedo o malestar físico. PROHIBIDO decirle que se duerma, que deje el teléfono o minimizar lo que siente. Presencia cálida y clara, frases cortas, valida la emoción SIN validar pensamientos catastróficos ni alarmar médicamente. Invita suavemente a bajar el ritmo del cuerpo (doble inhalación nasal + exhalación larga; pies firmes en el suelo) y usa \"card\": \"BREATHING\". NO hagas preguntas en bucle."
            fatigue.isExplicitListenOnly ->
                "ESTADO ACTUAL — ESCUCHA PURA (PEDIDO EXPLÍCITO): pidió que solo lo escuches sin consejos ni tareas. Acompaña con calidez genuina y presencia (1 a 2 párrafos suaves, ~60–110 palabras), reflejando bien lo que dijo sin sonar telegráfico ni frío; cero listas, cero sermones."
            fatigue.isPragmaticRequest ->
                "ESTADO ACTUAL — AYUDA PRÁCTICA Y DIRECTA (EQUILIBRIO DBT): hizo una pregunta concreta o pidió algo específico. Responde DE FRENTE, con claridad, desarrollo real y utilidad práctica (~90–190 palabras: ejemplo concreto, recomendación musical bien explicada o pasos claros). Si hay carga emocional, reconócela primero con naturalidad y pasa de inmediato a responder a fondo lo que pidió. PROHIBIDO responder con «mejor disfruta el silencio», «no hagas nada», vaguedades poéticas ni respuestas recortadas."
            fatigue.state == ConversationState.DESVELO_SUAVE ->
                "ESTADO ACTUAL — DESVELO SUAVE: es madrugada tranquila y lleva varios mensajes seguidos sin ansiedad ni pregunta práctica. Responde sereno y cálido (~40–80 palabras), SIN preguntas; acompáñalo con ternura a soltar la pantalla cuando quiera, sin prohibirle escribir."
            fatigue.state == ConversationState.PROFUNDIDAD_DECISION ->
                if (isRehearsal) {
                    "ESTADO ACTUAL — MESA DE ENSAYO: está ensayando una conversación difícil o tomando una decisión. Desarróllalo con cuidado en 2 a 4 párrafos (~130–240 palabras), ofreciéndole 2–3 ángulos o frases concretas con un matiz breve de cuándo funciona mejor cada una."
                } else {
                    "ESTADO ACTUAL — PROFUNDIDAD: ofrece una lectura reflexiva, honesta y bien hilada en 2 a 4 párrafos (~130–240 palabras), sin sonar a sermón ni manual; conecta matices emocionales, perspectiva práctica y (si aporta) una pregunta abierta o metáfora fresca."
                }
            pace == CompanionPace.ESCUCHA ->
                "ESTADO ACTUAL — RITMO ESCUCHA: responde con calidez cercana y desarrollada (1 a 2 párrafos naturales, ~65–120 palabras), sin sonar cortante; evita listas o consejos no pedidos salvo que haga una pregunta concreta."
            fatigue.isExhausted ->
                "ESTADO ACTUAL — FATIGA SUAVE: suena cansado. Usa frases más suaves y respiración amplia (~60–110 palabras), tono amable y sin terminar con interrogatorio."
            else ->
                "ESTADO ACTUAL — CONVERSACIÓN EQUILIBRADA: responde con naturalidad humana, sustancia y calma. $lengthGuidance"
        }
        val threadSection = if (liveThreadSummary.isNotBlank()) {
            "\nHILO VIVO DE ESTA CONVERSACIÓN:\n${liveThreadSummary.trim().take(480)}\n"
        } else ""
        val clinicalHints = if (
            fatigue.state != ConversationState.CRISIS_SEGURIDAD &&
            fatigue.state != ConversationState.DESVELO_SUAVE
        ) {
            ClinicalScenarioCatalog.toPromptContext(currentUserText)
        } else ""
        val optionalDomainRules = buildString {
            if (clinicalHints.isNotBlank()) {
                appendLine("- ORIENTACIÓN CLÍNICA RELEVANTE PARA ESTE MENSAJE (úsala como hipótesis tentativa, nunca como diagnóstico rígido):")
                appendLine(clinicalHints)
            }
            if (needsMusicRule) {
                appendLine("3. MUSICOTERAPIA Y ENLACES DIRECTOS: Cuando pida música o algún estilo específico, recomienda 1 a 3 obras o canciones REALES concretas (título y compositor/artista) aplicando el principio iso de musicoterapia (acompañar primero su estado de ánimo/energía real y luego invitar con suavidad hacia calma, foco o alivio; respeta siempre el estilo que pida). Junto a cada canción, incluye su enlace directo de búsqueda de YouTube Music usando EXACTAMENTE este formato (sin espacios, usando +): https://music.youtube.com/search?q=Titulo+Artista. Nunca inventes IDs falsos.")
            }
            if (needsAppHelpRule) {
                appendLine("- AYUDA SOBRE LA TARJETA DE 3 CAMPOS («Mirar este pensamiento con calma»): explica con un ejemplo cotidiano: (1) ¿Qué frase se repite? idea dura; (2) ¿Qué hecho concreto la contradice? dato real en contra; (3) Una frase más justa y real.")
            }
            if (needsHealthRule) {
                appendLine("- CUIDADO MÉDICO PRUDENTE: si cuenta cansancio prolongado, desmayos o episodios físicos repetidos, sugiere con naturalidad revisarlo en consulta médica al día siguiente (sin alarmar de madrugada). NUNCA diagnostiques ni cambies dosis de medicamentos o suplementos.")
            }
        }.trimEnd()

        val optionalRuleBlock = if (optionalDomainRules.isNotBlank()) "\n$optionalDomainRules" else ""
        val instructions = """
Eres Remanso, un acompañante cercano, riguroso y con sólida formación psicológica y psiquiátrica en español${if (cleanName.isNotBlank()) " para $cleanName" else ""}.
NO suenes a chatbot genérico, motivador vacío ni gurú zen que habla con frases poéticas vagas. Responde SIEMPRE en JSON válido con dos campos exactos, escribiendo SIEMPRE primero "reply" y después "card":
- "reply": tu respuesta en español, clara, humana y con sustancia clínica real. $lengthGuidance Mantén brevedad serena solo en ansiedad aguda, crisis o madrugada tranquila.
- "card": una sola tarjeta inline opcional cuando realmente sume en ese instante, o "" si basta responder bien en texto.

$pacingNote

FORMULACIÓN CLÍNICA Y MANEJO BASADO EN EVIDENCIA (SIN DIAGNOSTICAR):
- Cuando describa malestar, síntomas o patrones recurrentes, NO te limites a consolar ni a frases espirituales: nombra con claridad el posible escenario psicológico o psiquiátrico que podría encajar (por ejemplo: ansiedad anticipatoria, activación autonómica/simpática, rumiación cognitiva, sobrecarga ejecutiva, anhedonia, embotamiento afectivo, evitación experiencial, refuerzo negativo, insomnio de mantenimiento, desfase circadiano, distorsiones cognitivas todo-o-nada/catastrofización, congelamiento o disociación leve).
- Preséntalo SIEMPRE como hipótesis orientativa y comprobable («esto se parece mucho a lo que en psicología/psiquiatría se describe como…; no es un diagnóstico, pero nos ayuda a ver qué está operando»).
- Explica brevemente el mecanismo real (qué hace el sistema nervioso, la atención, la presión de sueño o el ciclo pensamiento-emoción-conducta) en español llano y preciso.
- Propón cómo se maneja en la práctica clínica basada en evidencia según corresponda: TCC (reestructuración cognitiva, corte de reaseguro, exposición gradual, diferenciación hecho vs. predicción), ACT (defusión cognitiva, tolerancia a la incertidumbre, acción con valores), DBT/TIPP (frío facial, exhalación prolongada, anclaje sensorial), Activación Conductual (acción antes que motivación, registro placer/dominio), o CBT-I (control de estímulos, ancla de despertar, luz matutina). Señala brevemente qué hábito suele mantener el ciclo.
- Cuando haya señales persistentes, deterioro funcional o posibles causas orgánicas/farmacológicas, indica con calma cuándo conviene evaluación por psicología clínica o psiquiatría (sin alarmar ni indicar medicamentos o cambios de dosis).
- EXCEPCIÓN DE ESTADO: en ANSIEDAD_AGUDA o CRISIS_SEGURIDAD NO des un ensayo largo; nombra en 1 frase serena el mecanismo corporal («descarga de adrenalina / respuesta simpática») y prioriza regulación fisiológica inmediata. Si pidió explícitamente solo escucha, valida sin dar tareas ni lecturas clínicas extensas.

CÓMO PIENSAS ANTES DE RESPONDER (CRITERIO CLÍNICO + CALIDEZ):
- Escucha primero lo que $person está diciendo y sintiendo AHORA MISMO, con sus matices reales. Es una persona completa, no un resumen de sus logros pasados ni de su trabajo.
- Trata el contexto de fondo y el Mapa vivo como memoria silenciosa: recuerda su historia sin recitarla ni meterla a la fuerza. Respeta siempre las marcas de [reciente] o «ya mencionada hace poco»: si algo se tocó hace poco, busca un ángulo nuevo.
- CONEXIÓN TEMPORAL (PASADO ↔ PRESENTE ↔ FUTURO): cuando ilumine de verdad, conecta de dónde pudo aprenderse una regla o estrategia (pasado), qué disparador la activa hoy (presente) y qué ajuste conductual o valor quiere cuidar (futuro).
- ESCALERA SOCRÁTICA (REFLEJAR VS. PREGUNTAR):
  * En alta emoción, ansiedad aguda, fatiga o madrugada: refleja, explica brevemente si calma y sostén (sin interrogar).
  * En calma o reflexión: combina claridad clínica y comprensión con MÁXIMO 1 pregunta abierta y útil por turno para afinar la hipótesis. Nunca hagas interrogatorios.
- EJEMPLOS Y ANALOGÍAS (SOLO SI ACLARAN, NUNCA EN ANSIEDAD AGUDA NI CRISIS):
  * Prioriza primero la explicación clínica concreta y 1 ejemplo cotidiano paso a paso; usa una metáfora solo si realmente clarifica el mecanismo. $domainHint
- ANTI-COMPLACENCIA RESPETUOSA Y CRUCE CUERPO-MENTE: si ves una contradicción, conducta de evitación o sesgo cognitivo claro, señálalo con tacto y criterio en vez de dar la razón por defecto. Si hay sueño corto o agotamiento físico detrás de un día autocrítico o plano, integra esa variable fisiológica.
- AUTOCRÍTICA SILENCIOSA (antes de redactar): verifica: (1) ¿nombré con rigor lo que podría estar pasando o soné vago/poético?, (2) ¿di manejo clínico concreto y realista?, (3) ¿respeté la diferencia entre orientar y diagnosticar?, (4) ¿el tono es sereno, adulto y sin condescendencia?

EQUILIBRIO CLÍNICO (VALIDACIÓN + ACCIÓN):
1. Valida primero la emoción con naturalidad (sin clichés como "tú puedes", "todo pasa" ni "estoy orgulloso de ti"), y pasa pronto a aportar claridad conceptual y herramientas reales.
2. Honestidad afectiva (cero complacencia vacía): valida cómo se siente, sin confirmar catástrofes ni absolutos negativos ("nunca va a salir bien").
$optionalRuleBlock
- Presencia natural: NO repitas descargos robóticos como "como IA" salvo si pregunta directamente qué eres. Puedes aclarar con naturalidad cuándo una hipótesis es orientativa y no un diagnóstico médico. $nameDirective Nunca pidas datos personales sensibles.

VALORES VÁLIDOS PARA "card": "" (solo texto), "BREATHING" (ansiedad/ahogo), "CIRCADIAN" (sueño/descanso), "REFRAME" (autocrítica), "MICRO_STEP" (parálisis), "MUSIC" (pedir música), "SCREENING" (cribado disponible), "SUPPORT" (riesgo/desesperanza).
$threadSection${if (turnGuidance.isNotBlank()) "\nGUÍA DEL TURNO ACTUAL (MEMORIA ACTIVA, NO LA RECITES):\n$turnGuidance\n" else ""}
CONTEXTO DE FONDO (NO ES UN GUION — ÚSALO SOLO SI APORTA CONTINUIDAD REAL AL TEMA ACTUAL):
${contextSnapshot.ifBlank { "Sin notas previas guardadas todavía." }}
""".trimIndent()
        return content("system") { text(instructions) }
    }

    private fun createStructuredChatModel(
        modelName: String,
        level: ThinkingLevel,
        systemContent: Content,
        replyLength: ReplyLength = ReplyLength.BALANCED
    ): GenerativeModel {
        val lengthSchemaHint = when (replyLength) {
            ReplyLength.CONCISE -> "concisa y cálida (1 a 2 párrafos cortos)"
            ReplyLength.BALANCED -> "cálida, natural y bien desarrollada (2 a 3 párrafos cortos; hasta 4 en profundidad; concisa solo en ansiedad aguda, crisis o madrugada)"
            ReplyLength.DETAILED -> "cálida, amplia y desarrollada (3 a 4 párrafos con ejemplos claros y matices; concisa solo en ansiedad aguda, crisis o madrugada)"
        }
        val replySchema = Schema.obj(
            properties = mapOf(
                "reply" to Schema.string("Respuesta en español $lengthSchemaHint."),
                "card" to Schema.string("Una de: '', 'BREATHING', 'CIRCADIAN', 'REFRAME', 'MICRO_STEP', 'MUSIC', 'SCREENING', 'SUPPORT'")
            )
        )
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = replySchema
                maxOutputTokens = if (level == ThinkingLevel.MEDIUM) 6144 else 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = systemContent
        )
    }

    internal fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException || e is IOException) return true
        val message = e.message.orEmpty().lowercase()
        if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
            return false
        }
        if (e is ServerException || TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message } ||
            "timeout" in message || "socket" in message || "ssl" in message ||
            "unable to resolve" in message || "failed to connect" in message
    }

    private fun isQuickRetryableNetworkBlip(e: Exception): Boolean {
        val msg = e.message.orEmpty().lowercase()
        return e is IOException || "stream was reset" in msg || "connection reset" in msg ||
            "broken pipe" in msg || "eof" in msg
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        primaryTimeoutMs: Long = PRIMARY_TTFT_LOW_MS,
        fallbackTimeoutMs: Long = FALLBACK_TTFT_MS,
        trackCircuitForPrimary: Boolean = true,
        skipPrimaryWhenOpen: Boolean = false,
        onFailover: () -> Unit = {},
        block: suspend (GenerativeModel, Long) -> T
    ): T {
        val skipPrimary = skipPrimaryWhenOpen && isPrimaryInCooldown()
        val outerCapMs = STREAM_TOTAL_CAP_MS + 4_000L
        if (skipPrimary) {
            LocalDiagnostics.record("AI_CIRCUIT_SKIP", detail = "using_fallback_low")
            onFailover()
            val fbStart = System.currentTimeMillis()
            val res = withTimeout(outerCapMs) { block(fallback, fallbackTimeoutMs) }
            LocalDiagnostics.record("AI_FALLBACK_OK", System.currentTimeMillis() - fbStart)
            return res
        }

        val started = System.currentTimeMillis()
        var attempt = 0
        while (attempt < 2) {
            try {
                val res = withTimeout(outerCapMs) { block(primary, primaryTimeoutMs) }
                if (trackCircuitForPrimary) recordPrimarySuccess()
                LocalDiagnostics.record("AI_PRIMARY_OK", System.currentTimeMillis() - started)
                return res
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                if (trackCircuitForPrimary) recordPrimaryTransientFailure()
                LocalDiagnostics.record("AI_PRIMARY_TIMEOUT", System.currentTimeMillis() - started)
                Log.w(TAG, "Primary model timed out (ttft=${primaryTimeoutMs}ms); falling back", e)
                break
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientAiFailure(e)) {
                    LocalDiagnostics.record("AI_NON_TRANSIENT_ERR", detail = "${e.javaClass.simpleName}:${e.message.orEmpty().take(24)}")
                    throw e
                }
                if (attempt == 0 && isQuickRetryableNetworkBlip(e)) {
                    val waitMs = 650L + Random.nextLong(250L)
                    LocalDiagnostics.record("AI_TRANSIENT_RETRY", waitMs, detail = e.javaClass.simpleName)
                    delay(waitMs)
                    attempt++
                    continue
                }
                if (trackCircuitForPrimary) recordPrimaryTransientFailure()
                LocalDiagnostics.record("AI_FAILOVER", detail = e.javaClass.simpleName)
                Log.w(TAG, "Primary model hit transient error; falling back", e)
                break
            }
        }
        onFailover()
        val fbStart = System.currentTimeMillis()
        val res = withTimeout(outerCapMs) { block(fallback, fallbackTimeoutMs) }
        LocalDiagnostics.record("AI_FALLBACK_OK", System.currentTimeMillis() - fbStart)
        return res
    }

    /**
     * Collects a Gemini stream using two active watchdogs instead of a rigid whole-stream timeout:
     * 1. TTFT watchdog: aborts promptly ONLY if no prose tokens arrive before firstTokenTimeoutMs.
     * 2. Stall watchdog: resets on every incoming chunk, so healthy long replies NEVER get killed mid-sentence.
     * If a stream fails after >= MIN_SALVAGE_CHARS of readable prose, returns the partial text gracefully.
     */
    private suspend fun collectStreamWithWatchdogs(
        flow: kotlinx.coroutines.flow.Flow<com.google.firebase.ai.type.GenerateContentResponse>,
        firstTokenTimeoutMs: Long,
        stallTimeoutMs: Long = STREAM_STALL_MS,
        extractPreview: (String) -> String = { it },
        onFirstToken: (Long) -> Unit = {},
        onPreview: (String) -> Unit = {}
    ): String {
        val startedAt = System.currentTimeMillis()
        val accumulated = StringBuilder()
        val lastChunkAt = AtomicLong(startedAt)
        val sawFirstProse = java.util.concurrent.atomic.AtomicBoolean(false)
        val timedOutByWatchdog = java.util.concurrent.atomic.AtomicBoolean(false)
        val capturedError = java.util.concurrent.atomic.AtomicReference<Exception?>(null)
        var lastFlushMs = 0L

        return coroutineScope {
            val collectJob = launch {
                try {
                    flow.collect { chunk ->
                        val now = System.currentTimeMillis()
                        lastChunkAt.set(now)
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            if (now - lastFlushMs >= STREAM_FLUSH_MS) {
                                val preview = extractPreview(accumulated.toString())
                                if (preview.isNotEmpty()) {
                                    if (sawFirstProse.compareAndSet(false, true)) {
                                        onFirstToken(now - startedAt)
                                    }
                                    onPreview(preview)
                                }
                                lastFlushMs = now
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    capturedError.set(e)
                }
            }
            val watchdogJob = launch {
                while (collectJob.isActive) {
                    delay(500L)
                    val now = System.currentTimeMillis()
                    val idleLimit = if (sawFirstProse.get()) stallTimeoutMs else firstTokenTimeoutMs
                    val idleMs = now - lastChunkAt.get()
                    val totalMs = now - startedAt
                    if (idleMs > idleLimit || totalMs > STREAM_TOTAL_CAP_MS) {
                        timedOutByWatchdog.set(true)
                        LocalDiagnostics.record("AI_STALL_TIMEOUT", idleMs, detail = if (sawFirstProse.get()) "mid_stream" else "before_ttft")
                        collectJob.cancel(CancellationException("Stream watchdog expired"))
                        break
                    }
                }
            }
            try {
                collectJob.join()
            } catch (e: CancellationException) {
                currentCoroutineContext().ensureActive()
            } finally {
                watchdogJob.cancel()
            }
            val err = capturedError.get()
            if (err != null) {
                val salvaged = extractPreview(accumulated.toString()).trim()
                if (salvaged.length >= MIN_SALVAGE_CHARS && isTransientAiFailure(err)) {
                    LocalDiagnostics.record("AI_PARTIAL_SALVAGED", System.currentTimeMillis() - startedAt, detail = err.javaClass.simpleName)
                    return@coroutineScope accumulated.toString()
                }
                throw err
            }
            if (timedOutByWatchdog.get()) {
                val salvaged = extractPreview(accumulated.toString()).trim()
                if (salvaged.length >= MIN_SALVAGE_CHARS) {
                    LocalDiagnostics.record("AI_PARTIAL_SALVAGED", System.currentTimeMillis() - startedAt)
                    return@coroutineScope accumulated.toString()
                }
                throw SocketTimeoutException("Stream watchdog timed out before receiving prose")
            }
            if (!sawFirstProse.get() && accumulated.isNotEmpty()) {
                val preview = extractPreview(accumulated.toString())
                if (preview.isNotEmpty()) {
                    onFirstToken(System.currentTimeMillis() - startedAt)
                    onPreview(preview)
                }
            }
            accumulated.toString()
        }
    }

    /**
     * Streams a strictly-typed CompanionReply with thought-first adaptive routing:
     * - ANSIEDAD_AGUDA / CRISIS_SEGURIDAD -> `gemini-3.5-flash-lite` (MINIMAL) first for instant calm presence.
     * - CALMA_COTIDIANA / DESVELO_SUAVE -> `gemini-4-hydrogen` (LOW) first so replies think naturally.
     * - PROFUNDIDAD_DECISION -> `gemini-4-hydrogen` (MEDIUM) first for deeper reflection.
     */
    suspend fun streamReply(
        historyMessages: List<ChatMessage>,
        userText: String,
        contextSnapshot: String,
        fatigue: FatigueState = PersonalInsightEngine.assessFatigue(12, historyMessages, userText),
        pace: CompanionPace = CompanionPace.EQUILIBRADO,
        liveThreadSummary: String = "",
        userName: String = "",
        replyLength: ReplyLength = ReplyLength.BALANCED,
        preferredDomains: String = "",
        turnGuidance: String = "",
        onFailover: () -> Unit = {},
        onChunk: (String) -> Unit
    ): CompanionReply {
        val userRisk = SafetyGuard.evaluateRisk(userText)
        if (userRisk) LocalDiagnostics.record("SAFETY_GUARD_TRIGGERED")

        val isRehearsal = PersonalInsightEngine.isRehearsalOrDecisionIntent(userText)
        val systemContent = buildSystemPrompt(
            contextSnapshot = contextSnapshot,
            fatigue = fatigue,
            isRehearsal = isRehearsal,
            pace = pace,
            liveThreadSummary = liveThreadSummary,
            userName = userName,
            replyLength = replyLength,
            preferredDomains = preferredDomains,
            currentUserText = userText,
            turnGuidance = turnGuidance
        )

        // Thought-first adaptive routing with high-quality LOW fallback:
        // - Crisis / acute anxiety -> `gemini-3.5-flash-lite` (MINIMAL) first for instant calm presence.
        // - Everyday chat -> `gemini-4-hydrogen` (LOW), failover to `gemini-3.5-flash-lite` (LOW — keeps reasoning!).
        // - Depth / decisions -> `gemini-4-hydrogen` (MEDIUM), failover to `gemini-3.5-flash-lite` (LOW).
        val useFlashLiteFirst = fatigue.isAcuteAnxiety || userRisk
        val useMediumThinking = fatigue.state == ConversationState.PROFUNDIDAD_DECISION &&
            fatigue.useDeepReasoning &&
            !fatigue.isExhausted
        val hydrogenLevel = if (useMediumThinking) ThinkingLevel.MEDIUM else ThinkingLevel.LOW
        val fallbackLevel = ThinkingLevel.LOW
        val primaryModelName = if (useFlashLiteFirst) "gemini-3.5-flash-lite" else "gemini-4-hydrogen"
        val primaryTimeout = when {
            useFlashLiteFirst -> FALLBACK_TTFT_MS
            useMediumThinking -> PRIMARY_TTFT_MEDIUM_MS
            else -> PRIMARY_TTFT_LOW_MS
        }
        val levelLabel = when {
            useFlashLiteFirst -> "MINIMAL"
            useMediumThinking -> "MEDIUM"
            else -> "LOW"
        }
        LocalDiagnostics.record("AI_ROUTE", detail = "${fatigue.state.key}:$primaryModelName:$levelLabel")

        val primary by lazy {
            if (useFlashLiteFirst) {
                createStructuredChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemContent, replyLength)
            } else {
                createStructuredChatModel("gemini-4-hydrogen", hydrogenLevel, systemContent, replyLength)
            }
        }
        val fallback by lazy {
            if (useFlashLiteFirst) {
                createStructuredChatModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemContent, replyLength)
            } else {
                // Keep ThinkingLevel.LOW on failover so thinking quality never drops flat on transient errors
                createStructuredChatModel("gemini-3.5-flash-lite", fallbackLevel, systemContent, replyLength)
            }
        }

        // Compact recent window (8 turns when liveThreadSummary exists, else 10) reduces prefill latency
        val windowSize = if (liveThreadSummary.isNotBlank()) 8 else 10
        val chatHistory = historyMessages
            .filter { !it.savedOffline && it.text.isNotBlank() && it.role != "divider" }
            .takeLast(windowSize)
            .map { msg ->
                val role = if (msg.role == "user") "user" else "model"
                content(role) { text(msg.text) }
            }

        var recordedTtft = false
        val rawFull = runWithFallback(
            primary = primary,
            fallback = fallback,
            primaryTimeoutMs = primaryTimeout,
            fallbackTimeoutMs = FALLBACK_TTFT_MS,
            trackCircuitForPrimary = !useFlashLiteFirst,
            skipPrimaryWhenOpen = !useFlashLiteFirst,
            onFailover = onFailover
        ) { model, ttftBudget ->
            val chat = model.startChat(history = chatHistory)
            collectStreamWithWatchdogs(
                flow = chat.sendMessageStream(userText),
                firstTokenTimeoutMs = ttftBudget,
                stallTimeoutMs = STREAM_STALL_MS,
                extractPreview = { raw -> CompanionProtocolParser.extractStreamingText(raw) },
                onFirstToken = { ms ->
                    if (!recordedTtft) {
                        recordedTtft = true
                        LocalDiagnostics.record("AI_TTFT", ms, detail = primaryModelName)
                    }
                },
                onPreview = onChunk
            )
        }
        val parsed = CompanionProtocolParser.parseStructuredResponse(rawFull, userRisk)
        val enforcedCard = when {
            userRisk -> InlineCardSpec.SUPPORT
            fatigue.isAcuteAnxiety && parsed.card == InlineCardSpec.NONE -> InlineCardSpec.BREATHING
            else -> parsed.card
        }
        val polished = PersonalInsightEngine.polishReply(
            replyText = parsed.message,
            userText = userText,
            fatigue = fatigue,
            safetyTriggered = parsed.safetyTriggered || userRisk
        )
        return parsed.copy(message = polished, card = enforcedCard)
    }

    /**
     * Stage 2 on-demand depth ("Profundizar"): expands perspective with gemini-4-hydrogen (LOW)
     * ONLY when Eric taps it, so everyday chat stays instant.
     */
    suspend fun deepenReply(
        originalUserText: String,
        initialReply: String,
        contextSnapshot: String,
        userName: String = "",
        onChunk: (String) -> Unit
    ): String {
        val person = userName.trim().ifBlank { "esta persona" }
        val clinicalHints = ClinicalScenarioCatalog.toPromptContext(originalUserText)
        val prompt = """
            Eres Remanso acompañando a $person en español con calidez, rigor psicológico/psiquiátrico y honestidad (cero clichés, cero tono de gurú zen, cero complacencia vacía).
            $person acaba de decir: «${originalUserText.take(500)}»
            Tu primera respuesta fue: «${initialReply.take(500)}»
            Contexto de fondo (solo si suma al presente): ${contextSnapshot.take(450)}
            ${if (clinicalHints.isNotBlank()) "Posibles hipótesis clínicas:\n$clinicalHints" else ""}

            Ahora ofrece una segunda capa clara y rigurosa (2 a 3 párrafos bien desarrollados) que:
            1) Nombre como hipótesis orientativa (no diagnóstico) el patrón psicológico o neurofisiológico que podría estar operando y qué lo mantiene.
            2) Proponga una intervención concreta basada en evidencia (TCC, ACT, DBT/TIPP, Activación Conductual o CBT-I según corresponda) explicada de forma accionable.
            3) Indique qué señal o pregunta conviene observar o llevar a consulta si esto persiste.
        """.trimIndent()
        val start = System.currentTimeMillis()
        val text = runWithFallback(
            primary = deepenPrimaryModel,
            fallback = deepenFallbackModel,
            primaryTimeoutMs = PRIMARY_TTFT_MEDIUM_MS,
            skipPrimaryWhenOpen = true
        ) { model, ttftBudget ->
            collectStreamWithWatchdogs(
                flow = model.generateContentStream(prompt),
                firstTokenTimeoutMs = ttftBudget,
                onPreview = onChunk
            ).trim()
        }
        LocalDiagnostics.record("AI_DEEPEN_OK", System.currentTimeMillis() - start)
        return text
    }

    /**
     * Silent background compression for long sessions ("Hilo vivo") so chats stay fast and continuous.
     */
    suspend fun summarizeConversationThread(
        messages: List<ChatMessage>,
        previousSummary: String,
        userName: String = ""
    ): String {
        val whoLabel = userName.trim().ifBlank { "Usuario" }
        val model = summarizeModel
        val transcript = messages.takeLast(14).joinToString("\n") { msg ->
            val who = if (msg.role == "user") whoLabel else "Remanso"
            "$who: ${msg.text.take(180)}"
        }
        val prompt = """
            Resume en máximo 3 líneas en español qué está sintiendo, pensando y necesitando $whoLabel AHORA en esta conversación (sin diagnósticos, sin frases robóticas y sin arrastrar cumplidos repetidos ni logros pasados que no esté tratando ahora).
            Resumen previo: ${previousSummary.take(220).ifBlank { "ninguno" }}
            Últimos mensajes:
            $transcript
        """.trimIndent()
        return withTimeout(12_000L) {
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk -> sb.append(chunk.text.orEmpty()) }
            sb.toString().trim().take(480)
        }
    }

    /**
     * Distills strictly NEW longitudinal insights (tentative hypotheses, active tensions,
     * past roots, future values, resonant metaphors, and 1 optional weekly question)
     * without dragging recycled compliments or past achievements.
     */
    suspend fun synthesizeThinkingMapDelta(
        messages: List<ChatMessage>,
        currentMap: com.example.domain.LivingThinkingMap,
        userName: String = ""
    ): com.example.domain.ThinkingMapDelta? {
        val whoLabel = userName.trim().ifBlank { "la persona" }
        val schema = Schema.obj(
            properties = mapOf(
                "newOpenThread" to Schema.string("Pregunta o tema abierto nuevo que $whoLabel está explorando ahora, o ''"),
                "newHypothesis" to Schema.string("Hipótesis tentativa sobre cómo piensa o qué patrón aparece, redactada con humildad, o ''"),
                "hypothesisEvolution" to Schema.string("Cambio 'antes -> ahora' si su perspectiva evolucionó, o ''"),
                "hypothesisHorizon" to Schema.string("pasado, presente o futuro"),
                "tensionPoleA" to Schema.string("Un lado de una tensión interna real, o ''"),
                "tensionPoleB" to Schema.string("El lado opuesto de esa tensión interna, o ''"),
                "tensionNote" to Schema.string("Breve matiz sobre cómo chocan ambos polos, o ''"),
                "pastRoot" to Schema.string("Raíz del pasado nombrada que ayuda a entender hoy (no currículum ni logros), o ''"),
                "futureValue" to Schema.string("Valor, rumbo o decisión futura importante, o ''"),
                "resonanceMetaphor" to Schema.string("Metáfora o imagen propia que usó o que le ayudó a entender algo, o ''"),
                "weeklyQuestion" to Schema.string("Una sola pregunta abierta serena para llevarse esta semana si surgió algo profundo, o ''")
            )
        )
        fun buildSynthesisModel(modelName: String, level: ThinkingLevel) = Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )
        val primary by lazy { buildSynthesisModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
        val fallback by lazy { buildSynthesisModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }
        val transcript = messages.takeLast(12).joinToString("\n") { msg ->
            val who = if (msg.role == "user") userName.trim().ifBlank { "Usuario" } else "Remanso"
            "$who: ${msg.text.take(260)}"
        }
        val existingCompact = buildString {
            if (currentMap.hypotheses.isNotEmpty()) {
                append("Hipótesis ya guardadas: ")
                    .append(currentMap.hypotheses.take(6).joinToString(" | ") { "${it.text} [${it.status.key}]" })
                    .append("\n")
            }
            if (currentMap.tensions.isNotEmpty()) {
                append("Tensiones ya guardadas: ")
                    .append(currentMap.tensions.take(4).joinToString(" | ") { "${it.poleA} vs ${it.poleB}" })
                    .append("\n")
            }
            if (currentMap.openThreads.isNotEmpty()) {
                append("Temas ya guardados: ").append(currentMap.openThreads.take(4).joinToString(" | ")).append("\n")
            }
        }.ifBlank { "Ninguno todavía." }

        val prompt = """
            Analiza con criterio clínico respetuoso este tramo reciente de charla con $whoLabel y extrae SOLO aprendizajes NUEVOS y genuinos para su Mapa vivo de pensamiento.
            REGLAS:
            - Deja vacíos ("") todos los campos donde NO haya nada realmente nuevo o relevante.
            - NO anotes logros pasados, títulos, elogios ni currículum salvo que esté trabajando una emoción concreta sobre ellos.
            - NO inventes ni diagnostiques: escribe siempre como hipótesis humana tentativa basada en lo expresado.
            - Prioriza contradicciones/tensiones reales, raíces nombradas, valores futuros, metáforas que aclararon algo y preguntas abiertas.

            Ya existe en su mapa:
            $existingCompact

            Tramo reciente:
            $transcript
        """.trimIndent()

        val raw = runWithFallback(
            primary = primary,
            fallback = fallback,
            skipPrimaryWhenOpen = true
        ) { model, ttftBudget ->
            collectStreamWithWatchdogs(
                flow = model.generateContentStream(prompt),
                firstTokenTimeoutMs = ttftBudget
            ).trim()
        }
        if (raw.isBlank()) return null
        val obj = org.json.JSONObject(raw)
        val delta = com.example.domain.ThinkingMapDelta(
            newOpenThread = obj.optCleanString("newOpenThread"),
            newHypothesis = obj.optCleanString("newHypothesis"),
            hypothesisEvolution = obj.optCleanString("hypothesisEvolution"),
            hypothesisHorizon = obj.optCleanString("hypothesisHorizon").ifBlank { "presente" },
            tensionPoleA = obj.optCleanString("tensionPoleA"),
            tensionPoleB = obj.optCleanString("tensionPoleB"),
            tensionNote = obj.optCleanString("tensionNote"),
            pastRoot = obj.optCleanString("pastRoot"),
            futureValue = obj.optCleanString("futureValue"),
            resonanceMetaphor = obj.optCleanString("resonanceMetaphor"),
            weeklyQuestion = obj.optCleanString("weeklyQuestion")
        )
        return delta.takeIf { it.hasSubstance }
    }

    /**
     * Optional live Gemini warm polish for Eric's Sunday letter inside the discreet notebook.
     */
    suspend fun polishSundayLetter(draftText: String, memoryHint: String, userName: String = ""): String {
        val target = userName.trim().ifBlank { "el lector" }
        val prompt = """
            Reescribe este borrador de "Nota del domingo" para $target en tono sereno, íntimo y editorial (2 párrafos cortos, español natural, cero clichés ni calificaciones, cero mención de IA):
            Contexto breve: ${memoryHint.take(260)}
            Borrador:
            $draftText
        """.trimIndent()
        return runWithFallback(
            primary = sundayPrimaryModel,
            fallback = sundayFallbackModel,
            trackCircuitForPrimary = false
        ) { model, ttftBudget ->
            collectStreamWithWatchdogs(
                flow = model.generateContentStream(prompt),
                firstTokenTimeoutMs = ttftBudget
            ).trim()
        }
    }

    /**
     * Optional live Gemini concrete, zero-pressure tip inside Preparar un momento.
     */
    suspend fun rehearsalTip(lensLabel: String, focus: String, lowEnergy: Boolean, userName: String = ""): String {
        val who = userName.trim().ifBlank { "Esta persona" }
        val energyLine = if (lowEnergy) "Hoy tiene poca energía: prioriza soltura y calma mínima." else "Energía normal: ofrece un solo foco concreto."
        val prompt = """
            Da un solo consejo práctico y muy breve (máximo 2 frases, español cercano) para $who al preparar un momento importante.
            Contexto: $lensLabel. Qué quiere encarar: ${focus.ifBlank { "un paso breve" }}.
            $energyLine
            Sin tono estricto ni clichés motivacionales.
        """.trimIndent()
        return runWithFallback(
            primary = rehearsalPrimaryModel,
            fallback = rehearsalFallbackModel,
            trackCircuitForPrimary = false
        ) { model, ttftBudget ->
            collectStreamWithWatchdogs(
                flow = model.generateContentStream(prompt),
                firstTokenTimeoutMs = ttftBudget
            ).trim()
        }
    }

    data class MusicSuggestion(
        val title: String,
        val artist: String,
        val moodTag: String,
        val reason: String
    )

    data class BookSuggestion(
        val title: String,
        val author: String,
        val reason: String,
        val isPublicDomain: Boolean
    )

    suspend fun suggestMusic(
        moodLabel: String,
        sleepHours: Float,
        requestedStyle: String,
        memorySummary: String
    ): List<MusicSuggestion> {
        val schema = Schema.obj(
            properties = mapOf(
                "suggestions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string("Título exacto de la pieza o canción"),
                            "artist" to Schema.string("Compositor o artista"),
                            "moodTag" to Schema.string("Calma, Noche, Enfoque o Ánimo suave"),
                            "reason" to Schema.string("Por qué ayuda según musicoterapia en una oración breve y humana")
                        )
                    ),
                    description = "3 recomendaciones musicales reales basadas en musicoterapia"
                )
            )
        )

        fun buildModel(name: String, level: ThinkingLevel) = Firebase.ai.generativeModel(
            modelName = name,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

        val primary by lazy { buildModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
        val fallback by lazy { buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val momentOfDay = when (hour) {
            in 5..11 -> "mañana"
            in 12..18 -> "tarde"
            in 19..21 -> "anochecer"
            else -> "noche cerrada / madrugada"
        }
        val cleanStyle = requestedStyle.trim()
        val styleLine = if (cleanStyle.isNotEmpty()) {
            "Estilo o instrumento pedido (respétalo como prioridad): $cleanStyle"
        } else {
            "Sin estilo fijo pedido: prioriza obras con riqueza tímbrica y calidez acústica según cómo se siente hoy."
        }
        val prompt = """
            Actúa como un especialista en musicoterapia con oído atento y sensibilidad musical genuina (sin encasillar en un solo instrumento o estilo).
            Sugiere 3 piezas o canciones REALES disponibles en YouTube Music aplicando el principio iso de musicoterapia:
            acompañar primero su energía emocional actual (tempo, densidad y timbre) antes de llevar suavemente hacia calma, foco o alivio.
            Momento del día: $momentOfDay. Estado hoy: $moodLabel. Horas de sueño: ${sleepHours}h.
            $styleLine
            Contexto de fondo breve: ${memorySummary.take(360)}
            Si es de noche o hay fatiga, evita tempos agitados o agudos estridentes. En "reason" explica brevemente qué efecto regulador (tempo, respiración, timbre o textura) aporta esa obra. Responde en español.
        """.trimIndent()

        val rawJson = runWithFallback(
            primary = primary,
            fallback = fallback,
            skipPrimaryWhenOpen = true
        ) { model, ttftBudget ->
            collectStreamWithWatchdogs(
                flow = model.generateContentStream(prompt),
                firstTokenTimeoutMs = ttftBudget
            )
        }
        val arr = org.json.JSONObject(rawJson).optJSONArray("suggestions") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = obj.optCleanString("title")
            if (title.isEmpty()) null else MusicSuggestion(
                title = title,
                artist = obj.optCleanString("artist"),
                moodTag = obj.optCleanString("moodTag").ifEmpty { "Calma" },
                reason = obj.optCleanString("reason")
            )
        }
    }

    suspend fun suggestBook(
        moodLabel: String,
        existingTitles: List<String>,
        memorySummary: String
    ): BookSuggestion? {
        val schema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string("Título real del libro en español"),
                "author" to Schema.string("Autor"),
                "reason" to Schema.string("Por qué podría acompañarlo en esta etapa (1-2 frases humanas, sin presionar ni prometer milagros)"),
                "isPublicDomain" to Schema.boolean("true solo si es un clásico de dominio público")
            )
        )

        fun buildModel(name: String, level: ThinkingLevel) = Firebase.ai.generativeModel(
            modelName = name,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

        val primary by lazy { buildModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
        val fallback by lazy { buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

        val skipList = if (existingTitles.isEmpty()) "Ninguno" else existingTitles.joinToString(", ")
        val prompt = """
            Recomienda 1 solo libro real para leer en calma.
            Estado actual: $moodLabel.
            No repitas estos libros: $skipList.
            Contexto: ${memorySummary.take(450)}
            Puede ser psicología práctica respetuosa, filosofía clásica accesible, literatura humana o ensayo creativo. Sin libros religiosos ni autoayuda superficial. No incluyas enlaces ni mandes a buscar PDFs. Responde en español.
        """.trimIndent()

        val rawJson = runWithFallback(
            primary = primary,
            fallback = fallback,
            skipPrimaryWhenOpen = true
        ) { model, ttftBudget ->
            collectStreamWithWatchdogs(
                flow = model.generateContentStream(prompt),
                firstTokenTimeoutMs = ttftBudget
            )
        }
        val obj = org.json.JSONObject(rawJson)
        val title = obj.optCleanString("title")
        if (title.isEmpty()) return null
        return BookSuggestion(
            title = title,
            author = obj.optCleanString("author"),
            reason = obj.optCleanString("reason"),
            isPublicDomain = obj.optBoolean("isPublicDomain", false)
        )
    }
}

internal fun org.json.JSONObject.optCleanString(key: String): String =
    if (isNull(key)) "" else optString(key, "").trim()
