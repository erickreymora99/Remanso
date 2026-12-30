package com.example

import com.example.audio.AudioCacheManager
import com.example.audio.SleepTimerHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioCacheAndTimerTest {

    @Test
    fun cacheKeyForUrl_isDeterministicAndUrlSafe() {
        val url = "https://commons.wikimedia.org/wiki/Special:Redirect/file/Clair_de_lune.ogg"
        val key1 = AudioCacheManager.cacheKeyForUrl(url)
        val key2 = AudioCacheManager.cacheKeyForUrl(url)
        val other = AudioCacheManager.cacheKeyForUrl("https://commons.wikimedia.org/wiki/Special:Redirect/file/Reverie.ogg")
        assertEquals(key1, key2)
        assertNotEquals(key1, other)
        assertTrue(key1.matches(Regex("^[0-9a-f]{24}$")))
    }

    @Test
    fun inferExtension_handlesUrlAndContentType() {
        assertEquals("mp3", AudioCacheManager.inferExtension("https://upload.wikimedia.org/foo/bar.mp3?download=1"))
        assertEquals("ogg", AudioCacheManager.inferExtension("https://upload.wikimedia.org/foo/bar.ogg"))
        assertEquals("mp3", AudioCacheManager.inferExtension("https://example.com/audio", "audio/mpeg"))
        assertEquals("ogg", AudioCacheManager.inferExtension("https://example.com/audio", "application/ogg"))
        assertEquals("m4a", AudioCacheManager.inferExtension("https://example.com/audio.m4a"))
    }

    @Test
    fun formatBytes_formatsSensibly() {
        assertEquals("0 MB", AudioCacheManager.formatBytes(0L))
        assertEquals("<0.1 MB", AudioCacheManager.formatBytes(32_000L))
        assertEquals("2.5 MB", AudioCacheManager.formatBytes((2.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun sleepTimer_fadeMultiplierCurvesSmoothlyInLast30Seconds() {
        assertEquals(1f, SleepTimerHelper.fadeMultiplier(120), 0.0001f)
        assertEquals(1f, SleepTimerHelper.fadeMultiplier(30), 0.0001f)
        val mid = SleepTimerHelper.fadeMultiplier(15)
        assertTrue("Expected soft mid-fade around 0.25, got $mid", mid in 0.20f..0.30f)
        val late = SleepTimerHelper.fadeMultiplier(5)
        assertTrue("Expected late fade below mid-fade, got $late", late > 0f && late < mid)
        assertEquals(0f, SleepTimerHelper.fadeMultiplier(0), 0.0001f)
        assertEquals(0f, SleepTimerHelper.fadeMultiplier(-5), 0.0001f)
    }

    @Test
    fun sleepTimer_formatCountdownAndOptions() {
        assertEquals("15:00", SleepTimerHelper.formatCountdown(900))
        assertEquals("0:09", SleepTimerHelper.formatCountdown(9))
        assertEquals("0:00", SleepTimerHelper.formatCountdown(-2))
        assertEquals(listOf(null, 15, 30, 60), SleepTimerHelper.OPTIONS_MINUTES)
    }
}
