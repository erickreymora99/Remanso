package com.example.audio

import com.example.data.MoodQuadrant
import com.example.domain.ConversationState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

enum class AdaptiveSoundMode(
    val key: String,
    val label: String,
    val isoNote: String,
    val radioTags: List<String>
) {
    AUTO(
        key = "auto",
        label = "Según el chat",
        isoNote = "Se ajusta al clima de tu conversación y a la hora",
        radioTags = listOf("ambient", "classical", "piano")
    ),
    CALMA(
        key = "calma",
        label = "Calma",
        isoNote = "Armonías abiertas y pulso lento para sostener el equilibrio",
        radioTags = listOf("piano", "ambient", "classical")
    ),
    ANSIEDAD(
        key = "ansiedad",
        label = "Ansiedad",
        isoNote = "Frecuencias suaves y constantes sin sobresaltos rítmicos",
        radioTags = listOf("ambient", "drone", "meditation")
    ),
    DESVELO(
        key = "desvelo",
        label = "Desvelo",
        isoNote = "Textura nocturna grave y de baja densidad para bajar alerta",
        radioTags = listOf("sleep", "drone", "ambient")
    ),
    FOCO(
        key = "foco",
        label = "Foco",
        isoNote = "Pulso instrumental estable sin letra para ordenar ideas",
        radioTags = listOf("classical", "chillout", "instrumental")
    ),
    ANIMO(
        key = "animo",
        label = "Ánimo",
        isoNote = "Acompaña primero la energía baja y abre hacia calidez suave",
        radioTags = listOf("acoustic", "jazz", "chillout")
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
    val isLocal: Boolean = false
)

/**
 * Legal, zero-API-key internet radio and public-domain audio catalog implementing the
 * musicotherapy iso principle. Queries open Radio Browser API mirrors over HTTPS with
 * verified open-stream backups and guaranteed local fallback to Gymnopédie No. 1.
 */
object AdaptiveMusicCatalog {

    private val RADIO_BROWSER_MIRRORS = listOf(
        "https://de1.api.radio-browser.info",
        "https://nl1.api.radio-browser.info",
        "https://at1.api.radio-browser.info"
    )

    val builtInGymnopedie = AdaptiveTrack(
        id = "builtin_satie_gymnopedie_1",
        title = AmbientAudioEngine.BUILTIN_GYMNOPEDIE_TITLE,
        subtitle = "Piano local · sin internet",
        url = AmbientAudioEngine.BUILTIN_GYMNOPEDIE_KEY,
        sourceLabel = "Piano incluido",
        modes = setOf(
            AdaptiveSoundMode.CALMA,
            AdaptiveSoundMode.ANSIEDAD,
            AdaptiveSoundMode.DESVELO,
            AdaptiveSoundMode.ANIMO
        ),
        isLocal = true
    )

    // Curated verified open HTTPS radio streams (free, non-commercial/public listeners, no scraping)
    val curatedStreams: List<AdaptiveTrack> = listOf(
        AdaptiveTrack(
            id = "swiss_classic",
            title = "Radio Swiss Classic",
            subtitle = "Clásica sin anuncios ni locución",
            url = "https://stream.srg-ssr.ch/m/rsc_de/mp3_128",
            sourceLabel = "Radio libre · Clásica",
            modes = setOf(AdaptiveSoundMode.CALMA, AdaptiveSoundMode.FOCO, AdaptiveSoundMode.ANIMO)
        ),
        AdaptiveTrack(
            id = "somafm_dronezone",
            title = "SomaFM · Drone Zone",
            subtitle = "Ambient atmosférico sin percusión brusca",
            url = "https://ice1.somafm.com/dronezone-128-mp3",
            sourceLabel = "Radio libre · Ambient",
            modes = setOf(AdaptiveSoundMode.ANSIEDAD, AdaptiveSoundMode.DESVELO, AdaptiveSoundMode.CALMA)
        ),
        AdaptiveTrack(
            id = "somafm_deepspace",
            title = "SomaFM · Deep Space One",
            subtitle = "Electrónica espacial serena y continua",
            url = "https://ice1.somafm.com/deepspaceone-128-mp3",
            sourceLabel = "Radio libre · Ambient",
            modes = setOf(AdaptiveSoundMode.DESVELO, AdaptiveSoundMode.ANSIEDAD)
        ),
        AdaptiveTrack(
            id = "somafm_groovesalad",
            title = "SomaFM · Groove Salad",
            subtitle = "Downtempo suave y pulso moderado",
            url = "https://ice1.somafm.com/groovesalad-128-mp3",
            sourceLabel = "Radio libre · Foco",
            modes = setOf(AdaptiveSoundMode.FOCO, AdaptiveSoundMode.ANIMO)
        ),
        AdaptiveTrack(
            id = "somafm_lush",
            title = "SomaFM · Lush",
            subtitle = "Voces y texturas suaves para transición cálida",
            url = "https://ice1.somafm.com/lush-128-mp3",
            sourceLabel = "Radio libre · Calma",
            modes = setOf(AdaptiveSoundMode.ANIMO, AdaptiveSoundMode.CALMA)
        ),
        AdaptiveTrack(
            id = "radioparadise_mellow",
            title = "Radio Paradise · Mellow Mix",
            subtitle = "Selección acústica y melódica tranquila",
            url = "https://stream.radioparadise.com/mellow-128",
            sourceLabel = "Radio libre · Acústica",
            modes = setOf(AdaptiveSoundMode.ANIMO, AdaptiveSoundMode.FOCO, AdaptiveSoundMode.CALMA)
        )
    )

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
     * Picks the best next track using local feedback memory (liked boosted, disliked excluded)
     * and avoids repeating the current track when alternatives exist.
     */
    fun selectNextTrack(
        mode: AdaptiveSoundMode,
        pool: List<AdaptiveTrack>,
        currentUrl: String,
        likedUrls: Set<String>,
        dislikedUrls: Set<String>,
        randomSeed: Int = 0
    ): AdaptiveTrack {
        val candidates = pool
            .filter { mode in it.modes || mode == AdaptiveSoundMode.AUTO }
            .filterNot { it.url in dislikedUrls }
            .distinctBy { it.url }

        val nonCurrent = candidates.filterNot { it.url == currentUrl }
        val usable = if (nonCurrent.isNotEmpty()) nonCurrent else candidates
        if (usable.isEmpty()) return builtInGymnopedie

        // Sort liked streams first while keeping gentle deterministic/seeded variety
        val likedFirst = usable.filter { it.url in likedUrls }
        val others = usable.filterNot { it.url in likedUrls }
        val ordered = likedFirst + others
        val idx = ((randomSeed % ordered.size) + ordered.size) % ordered.size
        return ordered[idx]
    }

    suspend fun discoverOnlineStations(
        mode: AdaptiveSoundMode,
        limit: Int = 8
    ): List<AdaptiveTrack> = withContext(Dispatchers.IO) {
        val effective = if (mode == AdaptiveSoundMode.AUTO) AdaptiveSoundMode.CALMA else mode
        val tag = effective.radioTags.first()
        val encodedTag = URLEncoder.encode(tag, "UTF-8")
        for (mirror in RADIO_BROWSER_MIRRORS) {
            val endpoint = "$mirror/json/stations/bytag/$encodedTag?limit=$limit&hidebroken=true&order=votes&reverse=true"
            val parsed = runCatching { fetchStationsFromUrl(endpoint, effective) }.getOrNull()
            if (!parsed.isNullOrEmpty()) return@withContext parsed
        }
        emptyList()
    }

    private fun fetchStationsFromUrl(endpoint: String, mode: AdaptiveSoundMode): List<AdaptiveTrack> {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5_000
            readTimeout = 5_000
            setRequestProperty("User-Agent", "RemansoAndroid/1.0")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (conn.responseCode !in 200..299) return emptyList()
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseRadioBrowserJson(body, mode)
        } finally {
            conn.disconnect()
        }
    }

    internal fun parseRadioBrowserJson(rawJson: String, mode: AdaptiveSoundMode): List<AdaptiveTrack> {
        val arr = JSONArray(rawJson)
        val results = mutableListOf<AdaptiveTrack>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optInt("lastcheckok", 0) != 1) continue
            val url = obj.optString("url_resolved").ifBlank { obj.optString("url") }.trim()
            if (!url.startsWith("https://", ignoreCase = true)) continue
            val codec = obj.optString("codec").uppercase()
            if (codec.isNotBlank() && codec !in setOf("MP3", "AAC", "AAC+", "OGG")) continue
            val name = obj.optString("name").trim().take(60)
            if (name.isBlank()) continue
            val country = obj.optString("country").trim().take(28)
            val tags = obj.optString("tags").split(",").map { it.trim() }.filter { it.isNotBlank() }.take(2).joinToString(" · ")
            results += AdaptiveTrack(
                id = "rb_${obj.optString("stationuuid").ifBlank { i.toString() }}",
                title = name,
                subtitle = listOf(tags, country).filter { it.isNotBlank() }.joinToString(" — ").ifBlank { "Radio en vivo" },
                url = url,
                sourceLabel = "Radio libre · ${mode.label}",
                modes = setOf(mode, AdaptiveSoundMode.AUTO)
            )
        }
        return results.distinctBy { it.url }
    }
}
