package com.example.viewmodel

import com.example.domain.ActiveTension
import com.example.domain.HypothesisStatus
import com.example.domain.LivingThinkingMap
import com.example.domain.MemoryChapters
import com.example.domain.ThinkingHypothesis

/**
 * Pure state-transformation helpers for [LivingThinkingMap] and nocturnal medical notes.
 * Kept free of Android framework dependencies so every edit path is straightforward to test.
 */
object ThinkingMapOperations {

    fun updateHypothesisStatus(
        map: LivingThinkingMap,
        id: String,
        status: HypothesisStatus,
        nowMillis: Long = System.currentTimeMillis()
    ): LivingThinkingMap = map.copy(
        hypotheses = map.hypotheses.map {
            if (it.id == id) it.copy(status = status, updatedAt = nowMillis) else it
        },
        updatedAt = nowMillis
    )

    fun editHypothesis(
        map: LivingThinkingMap,
        id: String,
        text: String,
        evolutionNote: String,
        nowMillis: Long = System.currentTimeMillis()
    ): LivingThinkingMap = map.copy(
        hypotheses = map.hypotheses.map {
            if (it.id == id) {
                it.copy(
                    text = text.take(260),
                    evolutionNote = evolutionNote.take(200),
                    updatedAt = nowMillis
                )
            } else {
                it
            }
        },
        updatedAt = nowMillis
    )

    fun deleteHypothesis(
        map: LivingThinkingMap,
        id: String,
        nowMillis: Long = System.currentTimeMillis()
    ): LivingThinkingMap = map.copy(
        hypotheses = map.hypotheses.filterNot { it.id == id },
        updatedAt = nowMillis
    )

    fun addManualHypothesis(
        map: LivingThinkingMap,
        text: String,
        nowMillis: Long = System.currentTimeMillis()
    ): LivingThinkingMap? {
        val clean = text.trim().take(260)
        if (clean.isEmpty()) return null
        return map.copy(
            hypotheses = (listOf(
                ThinkingHypothesis(text = clean, status = HypothesisStatus.CONFIRMED)
            ) + map.hypotheses).take(12),
            updatedAt = nowMillis
        )
    }

    fun addManualTension(
        map: LivingThinkingMap,
        poleA: String,
        poleB: String,
        nowMillis: Long = System.currentTimeMillis()
    ): LivingThinkingMap? {
        val a = poleA.trim().take(120)
        val b = poleB.trim().take(120)
        if (a.isEmpty() || b.isEmpty()) return null
        return map.copy(
            tensions = (listOf(ActiveTension(poleA = a, poleB = b)) + map.tensions).take(6),
            updatedAt = nowMillis
        )
    }

    fun deleteTension(
        map: LivingThinkingMap,
        id: String,
        nowMillis: Long = System.currentTimeMillis()
    ): LivingThinkingMap = map.copy(
        tensions = map.tensions.filterNot { it.id == id },
        updatedAt = nowMillis
    )

    fun updateWeeklyQuestion(
        map: LivingThinkingMap,
        question: String,
        nowMillis: Long = System.currentTimeMillis()
    ): LivingThinkingMap {
        val trimmed = question.trim().take(220)
        return map.copy(
            weeklyQuestion = trimmed,
            weeklyQuestionUpdatedAt = if (trimmed.isNotBlank()) nowMillis else 0L,
            updatedAt = nowMillis
        )
    }

    fun removeListItem(
        map: LivingThinkingMap,
        sectionKey: String,
        value: String,
        nowMillis: Long = System.currentTimeMillis()
    ): LivingThinkingMap = when (sectionKey) {
        "openThreads" -> map.copy(openThreads = map.openThreads.filterNot { it == value })
        "pastRoots" -> map.copy(pastRoots = map.pastRoots.filterNot { it == value })
        "futureValues" -> map.copy(futureValues = map.futureValues.filterNot { it == value })
        "preferredMetaphors" -> map.copy(preferredMetaphors = map.preferredMetaphors.filterNot { it == value })
        "communicationNotes" -> map.copy(communicationNotes = map.communicationNotes.filterNot { it == value })
        else -> map
    }.copy(updatedAt = nowMillis)

    fun mergeNocturnalMedicalNote(currentSummary: String, pendingNote: String): String? {
        val note = pendingNote.trim()
        if (note.isBlank()) return null
        val chapters = MemoryChapters.parse(currentSummary)
        val mergedHealth = if (chapters.health.isBlank()) note else "${chapters.health}\n- $note"
        return chapters.copy(health = mergedHealth).compose()
    }
}
