package com.example.data

import com.example.audio.AmbientAudioEngine
import com.example.domain.LivingThinkingMap
import com.example.domain.MemoryChapters
import com.example.domain.ThinkingMapCodec
import org.json.JSONArray
import org.json.JSONObject

sealed interface ProfileImportResult {
    data class Success(
        val displayName: String,
        val updatedSettings: RemansoSettings
    ) : ProfileImportResult

    data class Error(val reason: String) : ProfileImportResult
}

/**
 * Portable JSON codec for Remanso user profiles (`format = "remanso_profile"`).
 * Lets any user export their personalization or load a personal profile file
 * from the discreet menu (or onboarding) while keeping all data local and AES-GCM encrypted.
 */
object ProfilePortableCodec {
    const val FORMAT_ID = "remanso_profile"
    const val CURRENT_VERSION = 1

    fun exportProfileJson(settings: RemansoSettings): String {
        val chapters = MemoryChapters.parse(settings.memorySummary)
        val anchorsArr = JSONArray(settings.groundedAnchorsJson.ifBlank { "[]" })
        val thinkingMapObj = try {
            JSONObject(settings.thinkingMapJson.ifBlank { "{}" })
        } catch (_: Exception) {
            JSONObject()
        }

        val domainsArr = JSONArray()
        settings.preferredDomains.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .forEach { domainsArr.put(it) }

        return JSONObject().apply {
            put("format", FORMAT_ID)
            put("version", CURRENT_VERSION)
            put("userName", settings.userName.trim())
            put("companionPace", settings.companionPace.key)
            put("replyLength", settings.replyLength.key)
            put("preferredDomains", domainsArr)
            put("backdrop", settings.backdrop.key)
            put("countryEmergencyLabel", settings.countryEmergencyLabel.ifBlank { "Emergencias" })
            put("emergencyNumber", settings.emergencyNumber.ifBlank { "911" })
            put("trustedContactName", settings.trustedContactName)
            put("trustedContactPhone", settings.trustedContactPhone)
            put("shareSummaryWithAi", settings.shareSummaryWithAi)
            put("shareSensitiveWithAi", settings.shareSensitiveWithAi)
            put("autoUpdateThinkingMap", settings.autoUpdateThinkingMap)
            put("useBuiltInPiano", settings.customAudioUri == AmbientAudioEngine.BUILTIN_GYMNOPEDIE_KEY)
            put("memoryChapters", JSONObject().apply {
                put("identity", chapters.identity)
                put("moment", chapters.moment)
                put("goals", chapters.goals)
                put("health", chapters.health)
            })
            put("sensitiveBlock", settings.sensitiveBlock)
            put("groundedAnchors", anchorsArr)
            put("thinkingMap", thinkingMapObj)
        }.toString(2)
    }

    fun importProfileJson(rawJson: String, current: RemansoSettings): ProfileImportResult {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return ProfileImportResult.Error("El archivo está vacío.")
        }
        val obj = try {
            JSONObject(trimmed)
        } catch (_: Exception) {
            return ProfileImportResult.Error("El archivo no es un JSON válido.")
        }

        val format = obj.optString("format", "").trim()
        if (format.isNotEmpty() && format != FORMAT_ID) {
            return ProfileImportResult.Error("Este archivo no es un perfil de Remanso (format: $format).")
        }

        val name = obj.optCleanString("userName", current.userName).trim().take(60)
        val pace = CompanionPace.fromKey(obj.optCleanString("companionPace", current.companionPace.key))
        val replyLength = ReplyLength.fromKey(obj.optCleanString("replyLength", current.replyLength.key))
        val backdropKey = obj.optCleanString("backdrop", current.backdrop.key)
        val backdrop = BackdropStyle.entries.firstOrNull { it.key == backdropKey } ?: current.backdrop

        val domains = when (val rawDomains = obj.opt("preferredDomains")) {
            is JSONArray -> (0 until rawDomains.length())
                .mapNotNull { i ->
                    if (rawDomains.isNull(i)) null
                    else rawDomains.optString(i, "").trim().takeIf { s -> s.isNotBlank() }
                }
                .distinct()
                .joinToString(", ")
            is String -> rawDomains.trim()
            null -> current.preferredDomains
            else -> current.preferredDomains
        }

        val memorySummary = when {
            obj.has("memoryChapters") -> {
                val ch = obj.optJSONObject("memoryChapters")
                if (ch != null) {
                    MemoryChapters(
                        identity = ch.optCleanString("identity", "").trim(),
                        moment = ch.optCleanString("moment", "").trim(),
                        goals = ch.optCleanString("goals", "").trim(),
                        health = ch.optCleanString("health", "").trim()
                    ).compose()
                } else {
                    current.memorySummary
                }
            }
            obj.has("memorySummary") -> obj.optCleanString("memorySummary", current.memorySummary).trim()
            else -> current.memorySummary
        }

        val sensitiveBlock = if (obj.has("sensitiveBlock")) {
            obj.optCleanString("sensitiveBlock", "").trim()
        } else {
            current.sensitiveBlock
        }

        val anchorsJson = obj.optJSONArray("groundedAnchors")?.let { arr ->
            val decoded = PreferencesStore.decodeGroundedAnchors(arr.toString())
            PreferencesStore.encodeGroundedAnchors(decoded)
        } ?: current.groundedAnchorsJson

        val thinkingMapJson = obj.optJSONObject("thinkingMap")?.let { mapObj ->
            val decoded: LivingThinkingMap = ThinkingMapCodec.decode(mapObj.toString())
            ThinkingMapCodec.encode(decoded)
        } ?: current.thinkingMapJson

        val useBuiltInPiano = obj.optBoolean("useBuiltInPiano", false)
        val nextAudioUri = if (useBuiltInPiano) {
            AmbientAudioEngine.BUILTIN_GYMNOPEDIE_KEY
        } else {
            current.customAudioUri
        }
        val nextAudioTitle = if (useBuiltInPiano) {
            AmbientAudioEngine.BUILTIN_GYMNOPEDIE_TITLE
        } else {
            current.customAudioTitle
        }

        val emergencyLabel = obj.optCleanString("countryEmergencyLabel", current.countryEmergencyLabel)
            .trim().ifBlank { "Emergencias" }
        val emergencyNum = obj.optCleanString("emergencyNumber", current.emergencyNumber)
            .trim().ifBlank { "911" }

        val updated = current.copy(
            userName = name,
            companionPace = pace,
            replyLength = replyLength,
            preferredDomains = domains,
            backdrop = backdrop,
            countryEmergencyLabel = emergencyLabel,
            emergencyNumber = emergencyNum,
            trustedContactName = obj.optCleanString("trustedContactName", current.trustedContactName).trim(),
            trustedContactPhone = obj.optCleanString("trustedContactPhone", current.trustedContactPhone).trim(),
            shareSummaryWithAi = obj.optBoolean("shareSummaryWithAi", current.shareSummaryWithAi),
            shareSensitiveWithAi = obj.optBoolean("shareSensitiveWithAi", current.shareSensitiveWithAi),
            autoUpdateThinkingMap = obj.optBoolean("autoUpdateThinkingMap", current.autoUpdateThinkingMap),
            memorySummary = memorySummary,
            sensitiveBlock = sensitiveBlock,
            groundedAnchorsJson = anchorsJson,
            thinkingMapJson = thinkingMapJson,
            customAudioUri = nextAudioUri,
            customAudioTitle = nextAudioTitle,
            onboardingCompleted = true,
            profileLoadedLabel = name.ifBlank { "Perfil personalizado" }
        )

        return ProfileImportResult.Success(
            displayName = name.ifBlank { "tu perfil" },
            updatedSettings = updated
        )
    }

    private fun JSONObject.optCleanString(key: String, fallback: String): String =
        if (!has(key) || isNull(key)) fallback else optString(key, fallback)
}
