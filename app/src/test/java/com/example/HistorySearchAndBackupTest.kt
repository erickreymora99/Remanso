package com.example

import com.example.data.AutoBackupManager
import com.example.data.ChatMessage
import com.example.data.DailyEntry
import com.example.data.GroundedAnchor
import com.example.data.ThoughtRecord
import com.example.domain.HistoryFilter
import com.example.domain.HistorySearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistorySearchAndBackupTest {

    @Test
    fun historySearch_findsMatchesAcrossCategoriesIgnoringAccents() {
        val messages = listOf(
            ChatMessage(id = 1L, role = "user", text = "Hoy sentí mucha ansiedad en la reunión", createdAt = 1000L),
            ChatMessage(id = 2L, role = "divider", text = "—", createdAt = 1500L),
            ChatMessage(id = 3L, role = "model", text = "Respiremos despacio un momento", createdAt = 2000L)
        )
        val anchors = listOf(
            GroundedAnchor(id = "a1", text = "Salir al sol diez minutos por la mañana", createdAt = 3000L)
        )
        val thoughts = listOf(
            ThoughtRecord(
                id = 5L,
                thought = "Discusión del proyecto",
                evidenceFor = "Estaba tenso",
                evidenceAgainst = "Luego lo aclaramos",
                balancedThought = "Puedo responder con calma",
                patternTag = "Catastrofismo",
                createdAt = 4000L
            )
        )
        val days = listOf(
            DailyEntry(dateKey = "2026-12-28", moodQuadrant = "inquieto", sunlightDone = true, sleepHours = 6.5f)
        )

        val reunionHits = HistorySearchEngine.search(
            query = "reunion",
            filter = HistoryFilter.ALL,
            messages = messages,
            anchors = anchors,
            thoughts = thoughts,
            dailyEntries = days
        )
        assertEquals(1, reunionHits.size)
        assertEquals(HistoryFilter.CHAT, reunionHits.first().category)

        val dayHits = HistorySearchEngine.search(
            query = "inquieto",
            filter = HistoryFilter.DAY,
            messages = messages,
            anchors = anchors,
            thoughts = thoughts,
            dailyEntries = days
        )
        assertEquals(1, dayHits.size)
        assertEquals("2026-12-28", dayHits.first().title)

        val thoughtHits = HistorySearchEngine.search(
            query = "discusion calma",
            filter = HistoryFilter.THOUGHT,
            messages = messages,
            anchors = anchors,
            thoughts = thoughts,
            dailyEntries = days
        )
        assertEquals(1, thoughtHits.size)
        assertEquals("Catastrofismo", thoughtHits.first().title)

        val dividerFiltered = HistorySearchEngine.search(
            query = "—",
            filter = HistoryFilter.CHAT,
            messages = messages,
            anchors = anchors,
            thoughts = thoughts,
            dailyEntries = days
        )
        assertTrue(dividerFiltered.isEmpty())
    }

    @Test
    fun autoBackup_respectsEnabledFlagAndInterval() {
        val now = 1_000_000_000L
        assertFalse(AutoBackupManager.shouldSnapshot(enabled = false, lastBackupAtMs = 0L, nowMs = now))
        assertTrue(AutoBackupManager.shouldSnapshot(enabled = true, lastBackupAtMs = 0L, nowMs = now))
        assertFalse(
            AutoBackupManager.shouldSnapshot(
                enabled = true,
                lastBackupAtMs = now - 60_000L,
                nowMs = now
            )
        )
        assertTrue(
            AutoBackupManager.shouldSnapshot(
                enabled = true,
                lastBackupAtMs = now - AutoBackupManager.AUTO_INTERVAL_MS,
                nowMs = now
            )
        )
        assertEquals(1735560000000L, AutoBackupManager.parseTimestamp("snapshot_1735560000000.enc"))
    }
}
