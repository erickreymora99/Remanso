package com.example

import com.example.audio.AdaptiveMusicCatalog
import com.example.audio.AdaptiveSoundMode
import com.example.audio.AdaptiveTrack
import com.example.data.MoodQuadrant
import com.example.data.PreferencesStore
import com.example.domain.ConversationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdaptiveMusicCatalogTest {

    @Test
    fun resolveEffectiveMode_honorsExplicitModeAndMapsAutoStateMoodAndHour() {
        assertEquals(
            AdaptiveSoundMode.FOCO,
            AdaptiveMusicCatalog.resolveEffectiveMode(
                selectedMode = AdaptiveSoundMode.FOCO,
                conversationState = ConversationState.ANSIEDAD_AGUDA,
                moodQuadrantKey = MoodQuadrant.INQUIETO.key,
                hourOfDay = 23
            )
        )
        assertEquals(
            AdaptiveSoundMode.ANSIEDAD,
            AdaptiveMusicCatalog.resolveEffectiveMode(
                selectedMode = AdaptiveSoundMode.AUTO,
                conversationState = ConversationState.ANSIEDAD_AGUDA,
                moodQuadrantKey = MoodQuadrant.SERENO.key,
                hourOfDay = 14
            )
        )
        assertEquals(
            AdaptiveSoundMode.DESVELO,
            AdaptiveMusicCatalog.resolveEffectiveMode(
                selectedMode = AdaptiveSoundMode.AUTO,
                conversationState = ConversationState.DESVELO_SUAVE,
                moodQuadrantKey = MoodQuadrant.SERENO.key,
                hourOfDay = 12
            )
        )
        assertEquals(
            AdaptiveSoundMode.FOCO,
            AdaptiveMusicCatalog.resolveEffectiveMode(
                selectedMode = AdaptiveSoundMode.AUTO,
                conversationState = ConversationState.PROFUNDIDAD_DECISION,
                moodQuadrantKey = MoodQuadrant.SERENO.key,
                hourOfDay = 11
            )
        )
        assertEquals(
            AdaptiveSoundMode.ANSIEDAD,
            AdaptiveMusicCatalog.resolveEffectiveMode(
                selectedMode = AdaptiveSoundMode.AUTO,
                conversationState = ConversationState.CALMA_COTIDIANA,
                moodQuadrantKey = MoodQuadrant.INQUIETO.key,
                hourOfDay = 15
            )
        )
        assertEquals(
            AdaptiveSoundMode.ANIMO,
            AdaptiveMusicCatalog.resolveEffectiveMode(
                selectedMode = AdaptiveSoundMode.AUTO,
                conversationState = ConversationState.CALMA_COTIDIANA,
                moodQuadrantKey = MoodQuadrant.PESADO.key,
                hourOfDay = 15
            )
        )
        assertEquals(
            AdaptiveSoundMode.FOCO,
            AdaptiveMusicCatalog.resolveEffectiveMode(
                selectedMode = AdaptiveSoundMode.AUTO,
                conversationState = ConversationState.CALMA_COTIDIANA,
                moodQuadrantKey = MoodQuadrant.ENERGIA.key,
                hourOfDay = 10
            )
        )
        assertEquals(
            AdaptiveSoundMode.DESVELO,
            AdaptiveMusicCatalog.resolveEffectiveMode(
                selectedMode = AdaptiveSoundMode.AUTO,
                conversationState = ConversationState.CALMA_COTIDIANA,
                moodQuadrantKey = MoodQuadrant.SERENO.key,
                hourOfDay = 23
            )
        )
        assertEquals(
            AdaptiveSoundMode.CALMA,
            AdaptiveMusicCatalog.resolveEffectiveMode(
                selectedMode = AdaptiveSoundMode.AUTO,
                conversationState = ConversationState.CALMA_COTIDIANA,
                moodQuadrantKey = MoodQuadrant.SERENO.key,
                hourOfDay = 13
            )
        )
    }

    @Test
    fun selectNextTrack_skipsCurrentExcludesDislikedBoostsLikedAndFallsBackToGymnopedie() {
        val t1 = AdaptiveTrack("1", "Track 1", "sub", "https://example.org/1.mp3", "src", setOf(AdaptiveSoundMode.CALMA))
        val t2 = AdaptiveTrack("2", "Track 2", "sub", "https://example.org/2.mp3", "src", setOf(AdaptiveSoundMode.CALMA))
        val t3 = AdaptiveTrack("3", "Track 3", "sub", "https://example.org/3.mp3", "src", setOf(AdaptiveSoundMode.CALMA))
        val pool = listOf(t1, t2, t3)

        val picked = AdaptiveMusicCatalog.selectNextTrack(
            mode = AdaptiveSoundMode.CALMA,
            pool = pool,
            currentUrl = t1.url,
            likedUrls = setOf(t3.url),
            dislikedUrls = setOf(t2.url),
            randomSeed = 0
        )
        assertEquals(t3.url, picked.url)

        val fallback = AdaptiveMusicCatalog.selectNextTrack(
            mode = AdaptiveSoundMode.CALMA,
            pool = pool,
            currentUrl = t1.url,
            likedUrls = emptySet(),
            dislikedUrls = setOf(t1.url, t2.url, t3.url),
            randomSeed = 1
        )
        assertEquals(AdaptiveMusicCatalog.builtInGymnopedie.url, fallback.url)
        assertTrue(fallback.isLocal)

        val boosted = AdaptiveMusicCatalog.selectNextTrack(
            mode = AdaptiveSoundMode.CALMA,
            pool = pool,
            currentUrl = "",
            likedUrls = setOf(t2.url),
            dislikedUrls = emptySet(),
            randomSeed = 0
        )
        assertEquals(t2.url, boosted.url)
    }

    @Test
    fun parseRadioBrowserJson_filtersHttpsValidCodecsOkChecksAndDeduplicates() {
        val raw = """
            [
              {
                "stationuuid": "ok-1",
                "name": "Ambient Calm Radio",
                "url_resolved": "https://stream.example.org/ambient.mp3",
                "codec": "MP3",
                "lastcheckok": 1,
                "country": "Spain",
                "tags": "ambient,piano,sleep"
              },
              {
                "stationuuid": "dup-1",
                "name": "Duplicate Ambient",
                "url_resolved": "https://stream.example.org/ambient.mp3",
                "codec": "MP3",
                "lastcheckok": 1
              },
              {
                "stationuuid": "insecure",
                "name": "HTTP Only",
                "url_resolved": "http://insecure.example.org/stream.mp3",
                "codec": "MP3",
                "lastcheckok": 1
              },
              {
                "stationuuid": "broken",
                "name": "Broken Stream",
                "url_resolved": "https://broken.example.org/stream.mp3",
                "codec": "MP3",
                "lastcheckok": 0
              },
              {
                "stationuuid": "bad-codec",
                "name": "Unsupported Codec",
                "url_resolved": "https://codec.example.org/stream.wma",
                "codec": "WMA",
                "lastcheckok": 1
              },
              {
                "stationuuid": "blank-name",
                "name": "   ",
                "url_resolved": "https://noname.example.org/stream.aac",
                "codec": "AAC",
                "lastcheckok": 1
              },
              {
                "stationuuid": "ok-2",
                "name": "Night Ogg",
                "url": "https://stream.example.org/night.ogg",
                "codec": "ogg",
                "lastcheckok": 1
              }
            ]
        """.trimIndent()

        val parsed = AdaptiveMusicCatalog.parseRadioBrowserJson(raw, AdaptiveSoundMode.DESVELO)
        assertEquals(2, parsed.size)
        assertEquals("Ambient Calm Radio", parsed[0].title)
        assertTrue(parsed[0].url.startsWith("https://"))
        assertTrue(parsed[0].subtitle.contains("ambient · piano"))
        assertTrue(parsed[0].subtitle.contains("Spain"))
        assertEquals("Night Ogg", parsed[1].title)
        assertFalse(parsed.any { it.url.startsWith("http://") })
    }

    @Test
    fun preferencesStringSetCodec_roundTripsAndIgnoresNullsAndCorruptJson() {
        val original = setOf("https://a.example/1", "https://b.example/2")
        val encoded = PreferencesStore.encodeStringSet(original)
        assertEquals(original, PreferencesStore.decodeStringSet(encoded))

        val withNulls = """["https://a.example/1", null, "  ", "https://b.example/2"]"""
        assertEquals(original, PreferencesStore.decodeStringSet(withNulls))

        assertTrue(PreferencesStore.decodeStringSet("not-json").isEmpty())
        assertTrue(PreferencesStore.decodeStringSet("").isEmpty())
    }
}
