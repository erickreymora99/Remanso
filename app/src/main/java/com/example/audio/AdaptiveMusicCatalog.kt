package com.example.audio

import com.example.data.MoodQuadrant
import com.example.domain.ConversationState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

enum class AdaptiveSoundMode(
    val key: String,
    val label: String,
    val isoNote: String,
    val commonsQueries: List<String>
) {
    AUTO(
        key = "auto",
        label = "Según el chat",
        isoNote = "Analiza lo que escribiste, tu ánimo y la hora para elegir la pieza exacta",
        commonsQueries = listOf("Satie piano", "Debussy piano")
    ),
    CALMA(
        key = "calma",
        label = "Calma",
        isoNote = "Fraseo abierto, sin percusión ni cambios bruscos, para sostener el equilibrio",
        commonsQueries = listOf("Debussy piano", "Ravel piano")
    ),
    ANSIEDAD(
        key = "ansiedad",
        label = "Ansiedad",
        isoNote = "Ostinatos suaves y registro medio-grave que desaceleran la alerta fisiológica",
        commonsQueries = listOf("Chopin nocturne", "Brahms intermezzo")
    ),
    DESVELO(
        key = "desvelo",
        label = "Desvelo",
        isoNote = "Ritmo de cuna y baja densidad sonora para soltar la hipervigilancia nocturna",
        commonsQueries = listOf("Satie Gnossienne", "Brahms lullaby piano")
    ),
    FOCO(
        key = "foco",
        label = "Foco",
        isoNote = "Contrapunto regular e instrumental sin letra para ordenar ideas y frenar bucles",
        commonsQueries = listOf("Bach Goldberg piano", "Bach prelude piano")
    ),
    ANIMO(
        key = "animo",
        label = "Ánimo",
        isoNote = "Principio iso: acompaña primero la quietud y abre despacio hacia calidez melódica",
        commonsQueries = listOf("Chopin nocturne", "Saint-Saens swan cello")
    );

    companion object {
        fun fromKey(raw: String?): AdaptiveSoundMode =
            entries.firstOrNull { it.key == raw } ?: AUTO
    }
}

data class AdaptiveTrack(
    val id: String,
    val title: String,
    val subtitle: String,
    val url: String,
    val sourceLabel: String,
    val modes: Set<AdaptiveSoundMode>,
    val isLocal: Boolean = false,
    val composer: String = "",
    val whyNow: String = "",
    val matchKeywords: Set<String> = emptySet(),
    val bpmFeel: String = ""
)

/**
 * Exact-piece, zero-API-key, instrumental music catalog implementing the musicotherapy
 * iso principle. Replaces unpredictable live radio streams (talking DJs, off-mood tracks,
 * ads) with verified full-length public-domain / Creative Commons classical recordings on
 * Wikimedia Commons, scored against the active conversation text, mood quadrant, and hour.
 *
 * Bundled Gymnopédie No. 1 serves strictly as automatic offline fallback.
 */
object AdaptiveMusicCatalog {

    const val USER_AGENT = "RemansoAndroid/1.0 (https://remanso.local; instrumental-therapy-player)"

    private val EXCLUDED_TITLE_WORDS = setOf(
        "vocal", "voice", "choir", "choral", "opera", "soprano", "tenor", "baritone",
        "speech", "lecture", "interview", "anthem", "march", "metal", "rock", "pop",
        "rap", "hip hop", "drum", "allegro", "presto", "scherzo", "toccata", "fanfare",
        "midi", "bell", "alarm", "siren", "horn", "organ", "harpsichord"
    )

    val builtInGymnopedie = AdaptiveTrack(
        id = "builtin_satie_gymnopedie_1",
        title = AmbientAudioEngine.BUILTIN_GYMNOPEDIE_TITLE,
        subtitle = "Respaldo local automático sin conexión",
        url = AmbientAudioEngine.BUILTIN_GYMNOPEDIE_KEY,
        sourceLabel = "Respaldo local · Sin red",
        modes = setOf(
            AdaptiveSoundMode.CALMA,
            AdaptiveSoundMode.ANSIEDAD,
            AdaptiveSoundMode.DESVELO,
            AdaptiveSoundMode.ANIMO
        ),
        isLocal = true,
        composer = "Erik Satie",
        whyNow = "Piano lento y repetitivo incluido en tu teléfono para acompañarte aun sin internet.",
        bpmFeel = "Lento · 60 BPM"
    )

    // Verified full-length, 100% instrumental recordings hosted on Wikimedia Commons
    // (public domain / CC0 / CC-BY). Exact filenames resolve via Special:Redirect/file/.
    val curatedPieces: List<AdaptiveTrack> = listOf(
        AdaptiveTrack(
            id = "satie_gnossienne_1",
            title = "Gnossienne No. 1",
            subtitle = "Erik Satie · Piano solo",
            url = wikimediaFileUrl("Satie - Gnossienne 1.ogg"),
            sourceLabel = "Piano · Dominio público",
            modes = setOf(AdaptiveSoundMode.DESVELO, AdaptiveSoundMode.ANSIEDAD, AdaptiveSoundMode.CALMA),
            composer = "Erik Satie",
            whyNow = "Armonía suspendida sin sobresaltos dinámicos: baja la hipervigilancia y acompaña el silencio.",
            matchKeywords = setOf("insomnio", "dormir", "madrugada", "desvelo", "noche", "silencio", "tensión", "cuerpo"),
            bpmFeel = "Muy lento · ~58 BPM"
        ),
        AdaptiveTrack(
            id = "satie_gnossienne_3",
            title = "Gnossienne No. 3",
            subtitle = "Erik Satie · Piano solo",
            url = wikimediaFileUrl("Gnossienne 3 (Satie).ogg"),
            sourceLabel = "Piano · Dominio público",
            modes = setOf(AdaptiveSoundMode.DESVELO, AdaptiveSoundMode.CALMA),
            composer = "Erik Satie",
            whyNow = "Fraseo espaciado e introspectivo que da aire cuando la mente está saturada.",
            matchKeywords = setOf("noche", "cansado", "saturado", "vacío", "desvelo", "descansar"),
            bpmFeel = "Lento · ~60 BPM"
        ),
        AdaptiveTrack(
            id = "brahms_intermezzo_117_1",
            title = "Intermezzo Op. 117, No. 1",
            subtitle = "Johannes Brahms · Piano solo",
            url = wikimediaFileUrl("Brahms - Intermezzo, Op. 117, No. 1.ogg"),
            sourceLabel = "Piano · Dominio público",
            modes = setOf(AdaptiveSoundMode.DESVELO, AdaptiveSoundMode.ANSIEDAD, AdaptiveSoundMode.CALMA),
            composer = "Johannes Brahms",
            whyNow = "Ritmo de cuna en registro cálido y grave: ayuda a soltar la alerta física antes de dormir.",
            matchKeywords = setOf("dormir", "insomnio", "ansiedad", "miedo", "angustia", "madrugada", "llorar", "refugio"),
            bpmFeel = "Andante moderato · ~62 BPM"
        ),
        AdaptiveTrack(
            id = "chopin_prelude_28_15",
            title = "Preludio Op. 28, No. 15 (Gota de lluvia)",
            subtitle = "Frédéric Chopin · Piano solo",
            url = wikimediaFileUrl("Chopin Prelude Op 28 N 15 Giorgi Latsabidze performs.ogg"),
            sourceLabel = "Piano · CC-BY",
            modes = setOf(AdaptiveSoundMode.ANSIEDAD, AdaptiveSoundMode.CALMA, AdaptiveSoundMode.DESVELO),
            composer = "Frédéric Chopin",
            whyNow = "Pulso constante tipo gota de lluvia: ancla la atención y reduce la rumiación en bucle.",
            matchKeywords = setOf("bucle", "pensar", "rumiación", "ansiedad", "taquicardia", "pecho", "pánico", "alerta"),
            bpmFeel = "Sostenuto · ~64 BPM"
        ),
        AdaptiveTrack(
            id = "debussy_clair_de_lune",
            title = "Clair de lune",
            subtitle = "Claude Debussy · Piano solo",
            url = wikimediaFileUrl("Clair de lune (Claude Debussy) Suite bergamasque.ogg"),
            sourceLabel = "Piano · Dominio público",
            modes = setOf(AdaptiveSoundMode.CALMA, AdaptiveSoundMode.ANSIEDAD, AdaptiveSoundMode.DESVELO),
            composer = "Claude Debussy",
            whyNow = "Legato amplio y acordes luminosos sin golpe rítmico: acompaña la respiración lenta.",
            matchKeywords = setOf("respirar", "calma", "aire", "noche", "pausa", "estrés", "suave", "paz"),
            bpmFeel = "Andante très expressif · ~66 BPM"
        ),
        AdaptiveTrack(
            id = "debussy_reverie",
            title = "Rêverie",
            subtitle = "Claude Debussy · Piano solo",
            url = wikimediaFileUrl("Reverie.ogg"),
            sourceLabel = "Piano · Dominio público",
            modes = setOf(AdaptiveSoundMode.CALMA, AdaptiveSoundMode.ANIMO, AdaptiveSoundMode.DESVELO),
            composer = "Claude Debussy",
            whyNow = "Melodía tibia y contenida: acoge el cansancio sin forzar optimismo ni energía.",
            matchKeywords = setOf("triste", "nostalgia", "apagado", "cansado", "ánimo", "suave", "solo"),
            bpmFeel = "Andantino · ~68 BPM"
        ),
        AdaptiveTrack(
            id = "bach_goldberg_aria",
            title = "Variaciones Goldberg · Aria",
            subtitle = "J. S. Bach · Piano (Kimiko Ishizaka)",
            url = wikimediaFileUrl("Kimiko Ishizaka - J.S. Bach- -Open- Goldberg Variations, BWV 988 (Piano) - 01 Aria.mp3"),
            sourceLabel = "Piano · CC0",
            modes = setOf(AdaptiveSoundMode.FOCO, AdaptiveSoundMode.ANSIEDAD, AdaptiveSoundMode.CALMA),
            composer = "J. S. Bach",
            whyNow = "Orden armónico predecible que estabiliza la atención cuando hay sobrepensamiento o ruido mental.",
            matchKeywords = setOf("pensar", "orden", "rumiación", "decidir", "decisión", "foco", "trabajar", "mente", "confuso"),
            bpmFeel = "Moderado · ~66 BPM"
        ),
        AdaptiveTrack(
            id = "bach_prelude_bwv_846",
            title = "Preludio en Do mayor, BWV 846",
            subtitle = "J. S. Bach · Piano solo",
            url = wikimediaFileUrl("Kevin MacLeod - J S Bach Prelude in C - BWV 846.ogg"),
            sourceLabel = "Piano · CC-BY",
            modes = setOf(AdaptiveSoundMode.FOCO, AdaptiveSoundMode.CALMA),
            composer = "J. S. Bach",
            whyNow = "Arpegios uniformes y transparentes: sostienen concentración serena sin exigir atención.",
            matchKeywords = setOf("concentrar", "estudiar", "leer", "escribir", "trabajo", "foco", "ordenar", "claro"),
            bpmFeel = "Regular · ~72 BPM"
        ),
        AdaptiveTrack(
            id = "debussy_arabesque_1",
            title = "Première Arabesque",
            subtitle = "Claude Debussy · Piano solo",
            url = wikimediaFileUrl("Claude Debussy - Première Arabesque - Patrizia Prati.ogg"),
            sourceLabel = "Piano · CC-BY",
            modes = setOf(AdaptiveSoundMode.FOCO, AdaptiveSoundMode.ANIMO, AdaptiveSoundMode.CALMA),
            composer = "Claude Debussy",
            whyNow = "Movimiento fluido y claro que despeja la niebla mental sin sobrecargar.",
            matchKeywords = setOf("niebla", "bloqueado", "trabajo", "energía", "creativo", "mañana", "empezar"),
            bpmFeel = "Fluido · ~76 BPM"
        ),
        AdaptiveTrack(
            id = "chopin_nocturne_9_2",
            title = "Nocturno Op. 9, No. 2",
            subtitle = "Frédéric Chopin · Piano solo",
            url = wikimediaFileUrl("Nocturne in E flat major, Op. 9 no. 2.mp3"),
            sourceLabel = "Piano · Dominio público",
            modes = setOf(AdaptiveSoundMode.ANIMO, AdaptiveSoundMode.CALMA),
            composer = "Frédéric Chopin",
            whyNow = "Canto lírico cálido que acompaña la tristeza y abre despacio hacia alivio emocional.",
            matchKeywords = setOf("tristeza", "duelo", "ánimo", "corazón", "extraño", "peso", "calor", "esperanza"),
            bpmFeel = "Andante · ~66 BPM"
        ),
        AdaptiveTrack(
            id = "saint_saens_swan",
            title = "Le Cygne (El cisne)",
            subtitle = "Camille Saint-Saëns · Violonchelo y piano",
            url = wikimediaFileUrl("JOHN MICHEL CELLO-SAINT SAENS CARNIVAL OF ANIMALS THE SWAN.ogg"),
            sourceLabel = "Cello y piano · CC-BY",
            modes = setOf(AdaptiveSoundMode.ANIMO, AdaptiveSoundMode.CALMA, AdaptiveSoundMode.ANSIEDAD),
            composer = "Camille Saint-Saëns",
            whyNow = "Frases largas de violonchelo en timbre humano y grave: acompañan la exhalación prolongada.",
            matchKeywords = setOf("pecho", "respiración", "vacío", "triste", "anhedonia", "peso", "calidez", "abrazar"),
            bpmFeel = "Adagio · ~62 BPM"
        ),
        AdaptiveTrack(
            id = "bach_air_strings",
            title = "Air (Suite Orquestal No. 3)",
            subtitle = "J. S. Bach · Cuerdas",
            url = wikimediaFileUrl("Air.ogg"),
            sourceLabel = "Cuerdas · Dominio público",
            modes = setOf(AdaptiveSoundMode.CALMA, AdaptiveSoundMode.ANIMO),
            composer = "J. S. Bach",
            whyNow = "Cuerdas sostenidas y luminosas para estabilizar el cierre del día o recuperar perspectiva.",
            matchKeywords = setOf("cerrar", "gratitud", "calma", "perspectiva", "descanso", "tarde"),
            bpmFeel = "Largo · ~58 BPM"
        )
    )

    private fun wikimediaFileUrl(fileName: String): String {
        val encoded = URLEncoder.encode(fileName.replace(' ', '_'), "UTF-8")
            .replace("+", "%20")
        return "https://commons.wikimedia.org/wiki/Special:Redirect/file/$encoded"
    }

    fun resolveEffectiveMode(
        selectedMode: AdaptiveSoundMode,
        conversationState: ConversationState,
        moodQuadrantKey: String,
        hourOfDay: Int
    ): AdaptiveSoundMode {
        if (selectedMode != AdaptiveSoundMode.AUTO) return selectedMode
        return when (conversationState) {
            ConversationState.CRISIS_SEGURIDAD,
            ConversationState.ANSIEDAD_AGUDA -> AdaptiveSoundMode.ANSIEDAD
            ConversationState.DESVELO_SUAVE -> AdaptiveSoundMode.DESVELO
            ConversationState.PROFUNDIDAD_DECISION -> AdaptiveSoundMode.FOCO
            ConversationState.CALMA_COTIDIANA -> when (MoodQuadrant.fromKey(moodQuadrantKey)) {
                MoodQuadrant.INQUIETO -> AdaptiveSoundMode.ANSIEDAD
                MoodQuadrant.PESADO -> AdaptiveSoundMode.ANIMO
                MoodQuadrant.ENERGIA -> AdaptiveSoundMode.FOCO
                MoodQuadrant.SERENO -> if (hourOfDay >= 22 || hourOfDay <= 5) AdaptiveSoundMode.DESVELO else AdaptiveSoundMode.CALMA
                null -> if (hourOfDay >= 22 || hourOfDay <= 5) AdaptiveSoundMode.DESVELO else AdaptiveSoundMode.CALMA
            }
        }
    }

    /**
     * Scores and selects the single best instrumental piece for THIS moment based on:
     * 1) Active therapeutic mode (iso principle)
     * 2) Exact keywords in the user's latest conversation message
     * 3) Local preference memory (liked boosted, disliked & failed excluded)
     * Never returns local offline fallback (returns null when all online pieces are exhausted).
     */
    fun selectBestPieceForMoment(
        mode: AdaptiveSoundMode,
        conversationText: String,
        pool: List<AdaptiveTrack>,
        currentUrl: String,
        likedUrls: Set<String>,
        dislikedUrls: Set<String>,
        excludedUrls: Set<String> = emptySet(),
        randomSeed: Int = 0
    ): AdaptiveTrack? {
        val blocked = dislikedUrls + excludedUrls
        val onlineCandidates = pool
            .filterNot { it.isLocal }
            .filterNot { it.url in blocked }
            .distinctBy { it.url }

        if (onlineCandidates.isEmpty()) return null

        val nonCurrent = onlineCandidates.filterNot { it.url == currentUrl }
        val usable = if (nonCurrent.isNotEmpty()) nonCurrent else onlineCandidates
        val normalizedText = conversationText.lowercase(Locale.ROOT)

        val scored = usable.mapIndexed { idx, track ->
            var score = 0
            if (mode in track.modes || mode == AdaptiveSoundMode.AUTO) score += 10
            if (track.url in likedUrls) score += 7
            val keywordHits = track.matchKeywords.count { kw ->
                kw.isNotBlank() && normalizedText.contains(kw)
            }
            score += keywordHits * 4
            // Mild deterministic tie-break rotation so "Siguiente" steps smoothly among best matches
            val rotation = if (idx == ((randomSeed % usable.size) + usable.size) % usable.size) 2 else 0
            Triple(track, score + rotation, keywordHits)
        }.sortedWith(
            compareByDescending<Triple<AdaptiveTrack, Int, Int>> { it.second }
                .thenByDescending { it.third }
        )

        // When no specific text match forces a single winner, rotate gracefully inside the top tier
        val topScore = scored.first().second
        val topTier = scored.filter { it.second >= topScore - 2 }.map { it.first }
        val idx = ((randomSeed % topTier.size) + topTier.size) % topTier.size
        return topTier[idx]
    }

    /**
     * Resolves Wikimedia Commons Special:Redirect/file/... URLs to the direct upload.wikimedia.org
     * CDN HTTPS URL so Android MediaPlayer streams cleanly without cross-host redirect stalls.
     */
    suspend fun resolveDirectStreamUrl(rawUrl: String): String? = withContext(Dispatchers.IO) {
        if (!rawUrl.contains("commons.wikimedia.org/wiki/Special:Redirect/file/", ignoreCase = true)) {
            return@withContext rawUrl
        }
        val conn = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "HEAD"
            instanceFollowRedirects = false
            connectTimeout = 4_000
            readTimeout = 4_000
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            val code = conn.responseCode
            val location = conn.getHeaderField("Location")?.trim().orEmpty()
            when {
                code in 300..399 && location.startsWith("https://", ignoreCase = true) -> location
                code in 200..299 -> rawUrl
                else -> null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Queries Wikimedia Commons MediaWiki Action API for additional verified, full-length
     * instrumental piano/chamber pieces (MP3/OGG only, rejecting vocals/opera/speech/tiny clips).
     */
    suspend fun discoverAdditionalPieces(
        mode: AdaptiveSoundMode,
        limit: Int = 6
    ): List<AdaptiveTrack> = withContext(Dispatchers.IO) {
        val effective = if (mode == AdaptiveSoundMode.AUTO) AdaptiveSoundMode.CALMA else mode
        val query = effective.commonsQueries.first()
        val encoded = URLEncoder.encode("filetype:audio $query", "UTF-8")
        val endpoint = "https://commons.wikimedia.org/w/api.php?action=query&generator=search" +
            "&gsrsearch=$encoded&gsrnamespace=6&gsrlimit=${limit * 2}" +
            "&prop=imageinfo&iiprop=url|mime|size&format=json"

        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5_000
            readTimeout = 5_000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (conn.responseCode !in 200..299) return@withContext emptyList()
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseWikimediaAudioJson(body, effective).take(limit)
        } catch (_: Exception) {
            emptyList()
        } finally {
            conn.disconnect()
        }
    }

    internal fun parseWikimediaAudioJson(rawJson: String, mode: AdaptiveSoundMode): List<AdaptiveTrack> {
        val root = JSONObject(rawJson)
        val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
        val results = mutableListOf<AdaptiveTrack>()
        val keys = pages.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val page = pages.optJSONObject(key) ?: continue
            val rawTitle = page.optString("title").removePrefix("File:").trim()
            if (rawTitle.isBlank()) continue
            val lower = rawTitle.lowercase(Locale.ROOT)
            if (EXCLUDED_TITLE_WORDS.any { lower.contains(it) }) continue

            val infoArr: JSONArray = page.optJSONArray("imageinfo") ?: continue
            val info = infoArr.optJSONObject(0) ?: continue
            val url = info.optString("url").trim()
            if (!url.startsWith("https://", ignoreCase = true)) continue
            val mime = info.optString("mime").lowercase(Locale.ROOT)
            if (mime != "audio/mpeg" && mime != "audio/ogg" && mime != "application/ogg") continue
            val sizeBytes = info.optLong("size", 0L)
            if (sizeBytes in 1L..399_999L) continue // Skip tiny chimes/samples (<400 KB)

            val cleanTitle = rawTitle
                .substringBeforeLast('.')
                .replace('_', ' ')
                .trim()
                .take(58)
            if (cleanTitle.isBlank()) continue

            results += AdaptiveTrack(
                id = "wm_${page.optLong("pageid", cleanTitle.hashCode().toLong())}",
                title = cleanTitle,
                subtitle = "Instrumental · Wikimedia Commons",
                url = url,
                sourceLabel = "Instrumental · ${mode.label}",
                modes = setOf(mode, AdaptiveSoundMode.AUTO),
                whyNow = mode.isoNote
            )
        }
        return results.distinctBy { it.url }
    }
}
