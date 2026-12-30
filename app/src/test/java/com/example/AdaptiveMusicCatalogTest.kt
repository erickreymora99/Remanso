package com.example

import com.example.audio.AdaptiveMusicCatalog
import com.example.audio.AdaptiveSoundMode
import com.example.data.MoodQuadrant
import com.example.data.PreferencesStore
import com.example.domain.ConversationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
            AdaptiveSoundMode.ANIMO,
            AdaptiveMusicCatalog.resolveEffectiveMode(
                selectedMode = AdaptiveSoundMode.AUTO,
                conversationState = ConversationState.CALMA_COTIDIANA,
                moodQuadrantKey = MoodQuadrant.PESADO.key,
                hourOfDay = 15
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
    fun curatedPieces_areAllInstrumentalHttpsWithTherapeuticRationale() {
        val pieces = AdaptiveMusicCatalog.curatedPieces
        assertTrue(pieces.size >= 10)
        pieces.forEach { p ->
            assertFalse("Curated online piece must not be local fallback", p.isLocal)
            assertTrue("Must use HTTPS: ${p.url}", p.url.startsWith("https://"))
            assertTrue("Must explain whyNow for ${p.title}", p.whyNow.length >= 25)
            assertTrue("Must map to at least one mode: ${p.title}", p.modes.isNotEmpty())
        }
    }

    @Test
    fun selectBestPieceForMoment_matchesConversationKeywordsBoostsLikedAndNeverReturnsLocal() {
        val pool = AdaptiveMusicCatalog.curatedPieces + AdaptiveMusicCatalog.builtInGymnopedie

        val anxietyPiece = AdaptiveMusicCatalog.selectBestPieceForMoment(
            mode = AdaptiveSoundMode.ANSIEDAD,
            conversationText = "Tengo taquicardia en el pecho y pensamientos en bucle con pánico",
            pool = pool,
            currentUrl = "",
            likedUrls = emptySet(),
            dislikedUrls = emptySet(),
            excludedUrls = emptySet(),
            randomSeed = 0
        )
        assertNotNull(anxietyPiece)
        assertEquals("chopin_prelude_28_15", anxietyPiece!!.id)

        val focusPiece = AdaptiveMusicCatalog.selectBestPieceForMoment(
            mode = AdaptiveSoundMode.FOCO,
            conversationText = "Necesito concentrar mi mente para estudiar, leer y escribir claro",
            pool = pool,
            currentUrl = "",
            likedUrls = emptySet(),
            dislikedUrls = emptySet(),
            excludedUrls = emptySet(),
            randomSeed = 0
        )
        assertNotNull(focusPiece)
        assertEquals("bach_prelude_bwv_846", focusPiece!!.id)

        val moodPiece = AdaptiveMusicCatalog.selectBestPieceForMoment(
            mode = AdaptiveSoundMode.ANIMO,
            conversationText = "Siento tristeza, duelo y mucho peso en el corazón hoy",
            pool = pool,
            currentUrl = "",
            likedUrls = emptySet(),
            dislikedUrls = emptySet(),
            excludedUrls = emptySet(),
            randomSeed = 0
        )
        assertNotNull(moodPiece)
        assertEquals("chopin_nocturne_9_2", moodPiece!!.id)

        // Excludes disliked/failed and returns null when all online pieces are exhausted
        val exhausted = AdaptiveMusicCatalog.selectBestPieceForMoment(
            mode = AdaptiveSoundMode.CALMA,
            conversationText = "calma",
            pool = pool,
            currentUrl = "",
            likedUrls = emptySet(),
            dislikedUrls = AdaptiveMusicCatalog.curatedPieces.map { it.url }.toSet(),
            excludedUrls = emptySet(),
            randomSeed = 0
        )
        assertNull(exhausted)
    }

    @Test
    fun parseWikimediaAudioJson_keepsOnlyFullLengthInstrumentalHttpsTracks() {
        val raw = """
            {
              "query": {
                "pages": {
                  "1": {
                    "pageid": 1,
                    "title": "File:Debussy_Calm_Piano.ogg",
                    "imageinfo": [
                      {
                        "url": "https://upload.wikimedia.org/wikipedia/commons/1/11/Debussy_Calm_Piano.ogg",
                        "mime": "audio/ogg",
                        "size": 2500000
                      }
                    ]
                  },
                  "2": {
                    "pageid": 2,
                    "title": "File:Opera_Soprano_Aria.ogg",
                    "imageinfo": [
                      {
                        "url": "https://upload.wikimedia.org/wikipedia/commons/2/22/Opera_Soprano_Aria.ogg",
                        "mime": "audio/ogg",
                        "size": 2500000
                      }
                    ]
                  },
                  "3": {
                    "pageid": 3,
                    "title": "File:Tiny_Piano_Chord.ogg",
                    "imageinfo": [
                      {
                        "url": "https://upload.wikimedia.org/wikipedia/commons/3/33/Tiny_Piano_Chord.ogg",
                        "mime": "audio/ogg",
                        "size": 12000
                      }
                    ]
                  },
                  "4": {
                    "pageid": 4,
                    "title": "File:Insecure_Piano.mp3",
                    "imageinfo": [
                      {
                        "url": "http://upload.wikimedia.org/insecure.mp3",
                        "mime": "audio/mpeg",
                        "size": 1500000
                      }
                    ]
                  },
                  "5": {
                    "pageid": 5,
                    "title": "File:Chopin_Warm_Nocturne.mp3",
                    "imageinfo": [
                      {
                        "url": "https://upload.wikimedia.org/wikipedia/commons/5/55/Chopin_Warm_Nocturne.mp3",
                        "mime": "audio/mpeg",
                        "size": 3100000
                      }
                    ]
                  }
                }
              }
            }
        """.trimIndent()

        val parsed = AdaptiveMusicCatalog.parseWikimediaAudioJson(raw, AdaptiveSoundMode.CALMA)
        assertEquals(2, parsed.size)
        assertTrue(parsed.any { it.title == "Debussy Calm Piano" })
        assertTrue(parsed.any { it.title == "Chopin Warm Nocturne" })
        assertFalse(parsed.any { it.title.contains("Opera") || it.title.contains("Tiny") || it.title.contains("Insecure") })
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
