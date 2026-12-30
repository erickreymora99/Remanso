package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.security.RemansoCrypto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID

enum class BackdropStyle(val key: String, val label: String) {
    AUTO("auto", "Según la hora"),
    AMANECER("amanecer", "Amanecer azul"),
    CALMA("calma", "Lluvia en ventana"),
    ATARDECER("atardecer", "Atardecer ámbar"),
    NOCTURNO("nocturno", "Lago nocturno"),
    MADRUGADA("madrugada", "Madrugada íntima"),
    SOLIDO("solido", "Solo oscuro")
}

enum class ThemeMode(val key: String, val label: String) {
    AUTO("auto", "Auto · hora"),
    DARK("dark", "Noche"),
    LIGHT("light", "Día cálido");

    companion object {
        fun fromKey(raw: String?): ThemeMode =
            entries.firstOrNull { it.key == raw } ?: DARK
    }
}

data class GroundedAnchor(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val createdAt: Long = System.currentTimeMillis(),
    val sourceTag: String = "propia"
)

enum class CompanionPace(val key: String, val label: String, val subtitle: String) {
    ESCUCHA("escucha", "Solo escuchar", "Breve, cálido y sin consejos"),
    EQUILIBRADO("equilibrado", "Equilibrado", "Ágil en lo cotidiano, hondo si hace falta"),
    PROFUNDO("profundo", "Más profundo", "Mayor matiz y reflexión en tus temas");

    companion object {
        fun fromKey(raw: String?): CompanionPace =
            entries.firstOrNull { it.key == raw } ?: EQUILIBRADO
    }
}

enum class ReplyLength(val key: String, val label: String, val subtitle: String) {
    CONCISE("concise", "Concisas", "Directas y breves, para leer de un vistazo"),
    BALANCED("balanced", "Equilibradas", "2 a 3 párrafos claros y naturales"),
    DETAILED("detailed", "Más amplias", "Mayor desarrollo, ejemplos y contexto");

    companion object {
        fun fromKey(raw: String?): ReplyLength =
            entries.firstOrNull { it.key == raw } ?: BALANCED
    }
}

data class RemansoSettings(
    val userName: String = "",
    val backdrop: BackdropStyle = BackdropStyle.AUTO,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val ambientMotionEnabled: Boolean = true,
    val batterySaver: Boolean = false,
    val flagSecureEnabled: Boolean = false,
    val adaptiveSuggestionsEnabled: Boolean = true,
    val dismissedSuggestionKey: String = "",
    val companionPace: CompanionPace = CompanionPace.EQUILIBRADO,
    val replyLength: ReplyLength = ReplyLength.BALANCED,
    val preferredDomains: String = "",
    val countryEmergencyLabel: String = "Emergencias",
    val onboardingCompleted: Boolean = false,
    val profileLoadedLabel: String = "",
    val autoSpeakReplies: Boolean = false,
    val pendingNocturnalNote: String = "",
    val shareSummaryWithAi: Boolean = true,
    val shareSensitiveWithAi: Boolean = false,
    val ambientLightOptIn: Boolean = false,
    val groundedAnchorsJson: String = "[]",
    val thinkingMapJson: String = "{}",
    val autoUpdateThinkingMap: Boolean = true,
    val hapticBreathing: Boolean = true,
    val customAudioUri: String = "",
    val customAudioTitle: String = "",
    val soundModeKey: String = "auto",
    val autoAtmosphereEnabled: Boolean = true,
    val likedAudioUrlsJson: String = "[]",
    val dislikedAudioUrlsJson: String = "[]",
    val soundVolume: Float = 0.65f,
    val soundMuted: Boolean = false,
    val trustedContactName: String = "",
    val trustedContactPhone: String = "",
    val emergencyNumber: String = "911",
    val memorySummary: String = DEFAULT_MEMORY_SUMMARY,
    val sensitiveBlock: String = DEFAULT_SENSITIVE_BLOCK,
    val sleepReminderEnabled: Boolean = false,
    val sleepReminderHour: Int = 21,
    val sleepReminderMinute: Int = 30,
    val checkinReminderEnabled: Boolean = false,
    val checkinReminderHour: Int = 8,
    val checkinReminderMinute: Int = 0,
    val pinHash: String = "",
    val pinSalt: String = "",
    val pinFailedAttempts: Int = 0,
    val pinLockoutUntilMs: Long = 0L,
    val biometricEnabled: Boolean = true,
    val autoBackupEnabled: Boolean = true,
    val onboardingSeeded: Boolean = false,
    val lastWidgetGoal: String = "Un gesto pequeño basta por hoy.",
    val lastWidgetCue: String = "Sin prisa",
    val hasDecryptWarning: Boolean = false
) {
    val isPinEnabled: Boolean get() = pinHash.isNotEmpty()
    val hasCustomAudio: Boolean get() = customAudioUri.isNotBlank()
    val displayName: String get() = userName.trim()
}

const val DEFAULT_MEMORY_SUMMARY = ""

const val DEFAULT_SENSITIVE_BLOCK = ""

class PreferencesStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<RemansoSettings> = _settings.asStateFlow()

    private fun load(): RemansoSettings {
        val bgKey = prefs.getString(KEY_BACKDROP, BackdropStyle.AUTO.key)
        val backdrop = BackdropStyle.entries.firstOrNull { it.key == bgKey } ?: BackdropStyle.AUTO
        val rawMemory = prefs.getString(KEY_MEMORY, null)
        val rawSensitive = prefs.getString(KEY_SENSITIVE, null)
        val rawContactPhone = prefs.getString(KEY_CONTACT_PHONE, "") ?: ""
        val rawAnchors = prefs.getString(KEY_GROUNDED_ANCHORS, null)
        val rawThinkingMap = prefs.getString(KEY_THINKING_MAP, null)

        var decryptFailed = false
        val anchors = if (rawAnchors == null) "[]" else {
            RemansoCrypto.decryptLocalStringOrNull(rawAnchors)?.ifBlank { "[]" } ?: run {
                decryptFailed = true
                "[]"
            }
        }
        val thinkingMap = if (rawThinkingMap == null) "{}" else {
            RemansoCrypto.decryptLocalStringOrNull(rawThinkingMap)?.ifBlank { "{}" } ?: run {
                decryptFailed = true
                "{}"
            }
        }
        val contactPhone = if (rawContactPhone.isEmpty()) "" else {
            RemansoCrypto.decryptLocalStringOrNull(rawContactPhone) ?: run {
                decryptFailed = true
                ""
            }
        }
        val memory = if (rawMemory == null) DEFAULT_MEMORY_SUMMARY else {
            RemansoCrypto.decryptLocalStringOrNull(rawMemory) ?: run {
                decryptFailed = true
                ""
            }
        }
        val sensitive = if (rawSensitive == null) DEFAULT_SENSITIVE_BLOCK else {
            RemansoCrypto.decryptLocalStringOrNull(rawSensitive) ?: run {
                decryptFailed = true
                ""
            }
        }

        return RemansoSettings(
            userName = prefs.getString(KEY_USER_NAME, "") ?: "",
            backdrop = backdrop,
            themeMode = ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.key)),
            ambientMotionEnabled = prefs.getBoolean(KEY_AMBIENT_MOTION, true),
            batterySaver = prefs.getBoolean(KEY_BATTERY_SAVER, false),
            flagSecureEnabled = prefs.getBoolean(KEY_FLAG_SECURE, false),
            adaptiveSuggestionsEnabled = prefs.getBoolean(KEY_ADAPTIVE_ON, true),
            dismissedSuggestionKey = prefs.getString(KEY_DISMISSED_SUGGESTION, "") ?: "",
            companionPace = CompanionPace.fromKey(prefs.getString(KEY_COMPANION_PACE, CompanionPace.EQUILIBRADO.key)),
            replyLength = ReplyLength.fromKey(prefs.getString(KEY_REPLY_LENGTH, ReplyLength.BALANCED.key)),
            preferredDomains = prefs.getString(KEY_PREFERRED_DOMAINS, "") ?: "",
            countryEmergencyLabel = prefs.getString(KEY_EMERGENCY_LABEL, "Emergencias") ?: "Emergencias",
            onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false),
            profileLoadedLabel = prefs.getString(KEY_PROFILE_LOADED_LABEL, "") ?: "",
            autoSpeakReplies = prefs.getBoolean(KEY_AUTO_SPEAK_REPLIES, false),
            pendingNocturnalNote = prefs.getString(KEY_PENDING_NOCTURNAL_NOTE, "") ?: "",
            shareSummaryWithAi = prefs.getBoolean(KEY_SHARE_SUMMARY, true),
            shareSensitiveWithAi = prefs.getBoolean(KEY_SHARE_SENSITIVE, false),
            ambientLightOptIn = prefs.getBoolean(KEY_AMBIENT_LIGHT_OPT_IN, false),
            groundedAnchorsJson = anchors,
            thinkingMapJson = thinkingMap,
            autoUpdateThinkingMap = prefs.getBoolean(KEY_AUTO_UPDATE_THINKING_MAP, true),
            hapticBreathing = prefs.getBoolean(KEY_HAPTIC, true),
            customAudioUri = prefs.getString(KEY_CUSTOM_AUDIO_URI, "") ?: "",
            customAudioTitle = prefs.getString(KEY_CUSTOM_AUDIO_TITLE, "") ?: "",
            soundModeKey = prefs.getString(KEY_SOUND_MODE, "auto") ?: "auto",
            autoAtmosphereEnabled = prefs.getBoolean(KEY_AUTO_ATMOSPHERE, true),
            likedAudioUrlsJson = prefs.getString(KEY_LIKED_AUDIO_URLS, "[]") ?: "[]",
            dislikedAudioUrlsJson = prefs.getString(KEY_DISLIKED_AUDIO_URLS, "[]") ?: "[]",
            soundVolume = prefs.getFloat(KEY_SOUND_VOLUME, 0.65f),
            soundMuted = prefs.getBoolean(KEY_SOUND_MUTED, false),
            trustedContactName = prefs.getString(KEY_CONTACT_NAME, "") ?: "",
            trustedContactPhone = contactPhone,
            emergencyNumber = prefs.getString(KEY_EMERGENCY, "911") ?: "911",
            memorySummary = memory,
            sensitiveBlock = sensitive,
            sleepReminderEnabled = prefs.getBoolean(KEY_SLEEP_REM_ON, false),
            sleepReminderHour = prefs.getInt(KEY_SLEEP_REM_H, 21),
            sleepReminderMinute = prefs.getInt(KEY_SLEEP_REM_M, 30),
            checkinReminderEnabled = prefs.getBoolean(KEY_CHECKIN_REM_ON, false),
            checkinReminderHour = prefs.getInt(KEY_CHECKIN_REM_H, 8),
            checkinReminderMinute = prefs.getInt(KEY_CHECKIN_REM_M, 0),
            pinHash = prefs.getString(KEY_PIN_HASH, "") ?: "",
            pinSalt = prefs.getString(KEY_PIN_SALT, "") ?: "",
            pinFailedAttempts = prefs.getInt(KEY_PIN_FAILED, 0),
            pinLockoutUntilMs = prefs.getLong(KEY_PIN_LOCKOUT_UNTIL, 0L),
            biometricEnabled = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, true),
            autoBackupEnabled = prefs.getBoolean(KEY_AUTO_BACKUP_ENABLED, true),
            onboardingSeeded = prefs.getBoolean(KEY_SEEDED, false),
            lastWidgetGoal = prefs.getString(KEY_W_GOAL, "Un gesto pequeño basta por hoy.")
                ?: "Un gesto pequeño basta por hoy.",
            lastWidgetCue = prefs.getString(KEY_W_CUE, "Sin prisa") ?: "Sin prisa",
            hasDecryptWarning = decryptFailed
        )
    }

    private val storeLock = Any()

    fun update(transform: (RemansoSettings) -> RemansoSettings) = synchronized(storeLock) {
        val prev = _settings.value
        val next = transform(prev)
        prefs.edit().apply {
            putString(KEY_USER_NAME, next.userName)
            putString(KEY_BACKDROP, next.backdrop.key)
            putString(KEY_THEME_MODE, next.themeMode.key)
            putBoolean(KEY_AMBIENT_MOTION, next.ambientMotionEnabled)
            putBoolean(KEY_BATTERY_SAVER, next.batterySaver)
            putBoolean(KEY_FLAG_SECURE, next.flagSecureEnabled)
            putBoolean(KEY_ADAPTIVE_ON, next.adaptiveSuggestionsEnabled)
            putString(KEY_DISMISSED_SUGGESTION, next.dismissedSuggestionKey)
            putString(KEY_COMPANION_PACE, next.companionPace.key)
            putString(KEY_REPLY_LENGTH, next.replyLength.key)
            putString(KEY_PREFERRED_DOMAINS, next.preferredDomains)
            putString(KEY_EMERGENCY_LABEL, next.countryEmergencyLabel)
            putBoolean(KEY_ONBOARDING_COMPLETED, next.onboardingCompleted)
            putString(KEY_PROFILE_LOADED_LABEL, next.profileLoadedLabel)
            putBoolean(KEY_AUTO_SPEAK_REPLIES, next.autoSpeakReplies)
            putString(KEY_PENDING_NOCTURNAL_NOTE, next.pendingNocturnalNote)
            putBoolean(KEY_SHARE_SUMMARY, next.shareSummaryWithAi)
            putBoolean(KEY_SHARE_SENSITIVE, next.shareSensitiveWithAi)
            putBoolean(KEY_AMBIENT_LIGHT_OPT_IN, next.ambientLightOptIn)
            // Only invoke Keystore AES-GCM encryption when sensitive fields actually changed
            if (next.groundedAnchorsJson != prev.groundedAnchorsJson || !prefs.contains(KEY_GROUNDED_ANCHORS)) {
                putString(KEY_GROUNDED_ANCHORS, RemansoCrypto.encryptLocalString(next.groundedAnchorsJson.ifBlank { "[]" }))
            }
            if (next.thinkingMapJson != prev.thinkingMapJson || !prefs.contains(KEY_THINKING_MAP)) {
                putString(KEY_THINKING_MAP, RemansoCrypto.encryptLocalString(next.thinkingMapJson.ifBlank { "{}" }))
            }
            putBoolean(KEY_AUTO_UPDATE_THINKING_MAP, next.autoUpdateThinkingMap)
            putBoolean(KEY_HAPTIC, next.hapticBreathing)
            putString(KEY_CUSTOM_AUDIO_URI, next.customAudioUri)
            putString(KEY_CUSTOM_AUDIO_TITLE, next.customAudioTitle)
            putString(KEY_SOUND_MODE, next.soundModeKey)
            putBoolean(KEY_AUTO_ATMOSPHERE, next.autoAtmosphereEnabled)
            putString(KEY_LIKED_AUDIO_URLS, next.likedAudioUrlsJson)
            putString(KEY_DISLIKED_AUDIO_URLS, next.dislikedAudioUrlsJson)
            putFloat(KEY_SOUND_VOLUME, next.soundVolume)
            putBoolean(KEY_SOUND_MUTED, next.soundMuted)
            putString(KEY_CONTACT_NAME, next.trustedContactName)
            if (next.trustedContactPhone != prev.trustedContactPhone) {
                putString(KEY_CONTACT_PHONE, RemansoCrypto.encryptLocalString(next.trustedContactPhone))
            }
            putString(KEY_EMERGENCY, next.emergencyNumber)
            if (next.memorySummary != prev.memorySummary || !prefs.contains(KEY_MEMORY)) {
                putString(KEY_MEMORY, RemansoCrypto.encryptLocalString(next.memorySummary))
            }
            if (next.sensitiveBlock != prev.sensitiveBlock || !prefs.contains(KEY_SENSITIVE)) {
                putString(KEY_SENSITIVE, RemansoCrypto.encryptLocalString(next.sensitiveBlock))
            }
            putBoolean(KEY_SLEEP_REM_ON, next.sleepReminderEnabled)
            putInt(KEY_SLEEP_REM_H, next.sleepReminderHour)
            putInt(KEY_SLEEP_REM_M, next.sleepReminderMinute)
            putBoolean(KEY_CHECKIN_REM_ON, next.checkinReminderEnabled)
            putInt(KEY_CHECKIN_REM_H, next.checkinReminderHour)
            putInt(KEY_CHECKIN_REM_M, next.checkinReminderMinute)
            putString(KEY_PIN_HASH, next.pinHash)
            putString(KEY_PIN_SALT, next.pinSalt)
            putInt(KEY_PIN_FAILED, next.pinFailedAttempts)
            putLong(KEY_PIN_LOCKOUT_UNTIL, next.pinLockoutUntilMs)
            putBoolean(KEY_BIOMETRIC_ENABLED, next.biometricEnabled)
            putBoolean(KEY_AUTO_BACKUP_ENABLED, next.autoBackupEnabled)
            putBoolean(KEY_SEEDED, next.onboardingSeeded)
            putString(KEY_W_GOAL, next.lastWidgetGoal)
            putString(KEY_W_CUE, next.lastWidgetCue)
            apply()
        }
        _settings.value = next
    }

    fun setPin(pin: String) {
        prefs.edit().remove(KEY_PIN_LOCKOUT_ELAPSED).apply()
        if (pin.isEmpty()) {
            update { it.copy(pinHash = "", pinSalt = "", pinFailedAttempts = 0, pinLockoutUntilMs = 0L) }
        } else {
            val (hash, salt) = RemansoCrypto.createPinRecord(pin)
            update { it.copy(pinHash = hash, pinSalt = salt, pinFailedAttempts = 0, pinLockoutUntilMs = 0L) }
        }
    }

    sealed interface PinVerifyResult {
        data object Success : PinVerifyResult
        data class Invalid(val attemptsRemainingBeforeWait: Int) : PinVerifyResult
        data class LockedOut(val remainingSeconds: Long) : PinVerifyResult
    }

    fun verifyPinWithBackoff(pin: String, nowMs: Long = System.currentTimeMillis()): PinVerifyResult {
        val current = _settings.value
        if (current.pinHash.isEmpty()) return PinVerifyResult.Success

        val nowElapsed = android.os.SystemClock.elapsedRealtime()
        val maxAllowedLockoutMs = RemansoCrypto.computeLockoutMillis(current.pinFailedAttempts)
            .coerceAtLeast(30_000L)
        val storedElapsedUntil = prefs.getLong(KEY_PIN_LOCKOUT_ELAPSED, 0L)
        val useWallClock = nowMs != System.currentTimeMillis()

        // Guard against clock skew: prefer monotonic elapsedRealtime in live runtime, and cap wait to lockout ceiling.
        if (!useWallClock && storedElapsedUntil > nowElapsed && storedElapsedUntil - nowElapsed <= maxAllowedLockoutMs) {
            val waitSecs = ((storedElapsedUntil - nowElapsed) + 999L) / 1000L
            return PinVerifyResult.LockedOut(waitSecs)
        }
        if (current.pinLockoutUntilMs > nowMs) {
            val rawDiff = current.pinLockoutUntilMs - nowMs
            val effectiveDiff = rawDiff.coerceAtMost(maxAllowedLockoutMs)
            val waitSecs = (effectiveDiff + 999L) / 1000L
            return PinVerifyResult.LockedOut(waitSecs)
        }

        val matched = if (current.pinSalt.isNotEmpty()) {
            RemansoCrypto.verifyPinRecord(pin, current.pinHash, current.pinSalt)
        } else {
            // Legacy v1/v2 static-salt SHA-256 fallback; upgrades automatically to salted PBKDF2 on match
            val legacyOk = legacyHashPin(pin) == current.pinHash
            if (legacyOk) {
                val (newHash, newSalt) = RemansoCrypto.createPinRecord(pin)
                update { it.copy(pinHash = newHash, pinSalt = newSalt, pinFailedAttempts = 0, pinLockoutUntilMs = 0L) }
            }
            legacyOk
        }

        return if (matched) {
            if (current.pinFailedAttempts > 0 || current.pinLockoutUntilMs > 0L || storedElapsedUntil > 0L) {
                prefs.edit().remove(KEY_PIN_LOCKOUT_ELAPSED).apply()
                update { it.copy(pinFailedAttempts = 0, pinLockoutUntilMs = 0L) }
            }
            PinVerifyResult.Success
        } else {
            val nextFailed = current.pinFailedAttempts + 1
            val lockoutMs = RemansoCrypto.computeLockoutMillis(nextFailed)
            val until = if (lockoutMs > 0L) nowMs + lockoutMs else 0L
            if (lockoutMs > 0L) {
                prefs.edit().putLong(KEY_PIN_LOCKOUT_ELAPSED, nowElapsed + lockoutMs).apply()
            }
            update { it.copy(pinFailedAttempts = nextFailed, pinLockoutUntilMs = until) }
            if (lockoutMs > 0L) {
                PinVerifyResult.LockedOut(lockoutMs / 1000L)
            } else {
                PinVerifyResult.Invalid((5 - nextFailed).coerceAtLeast(1))
            }
        }
    }

    fun resetAllKeepingDefaults() = synchronized(storeLock) {
        prefs.edit().clear().commit()
        _settings.value = load()
    }

    companion object {
        const val PREFS_NAME = "remanso_private_prefs"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_BACKDROP = "backdrop"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_AMBIENT_MOTION = "ambient_motion_enabled"
        private const val KEY_BATTERY_SAVER = "battery_saver"
        private const val KEY_FLAG_SECURE = "flag_secure_v2"
        private const val KEY_ADAPTIVE_ON = "adaptive_suggestions_on"
        private const val KEY_DISMISSED_SUGGESTION = "dismissed_suggestion_key"
        private const val KEY_COMPANION_PACE = "companion_pace"
        private const val KEY_REPLY_LENGTH = "reply_length"
        private const val KEY_PREFERRED_DOMAINS = "preferred_domains"
        private const val KEY_EMERGENCY_LABEL = "emergency_label"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_PROFILE_LOADED_LABEL = "profile_loaded_label"
        private const val KEY_AUTO_SPEAK_REPLIES = "auto_speak_replies"
        private const val KEY_PENDING_NOCTURNAL_NOTE = "pending_nocturnal_note"
        private const val KEY_SHARE_SUMMARY = "share_summary"
        private const val KEY_SHARE_SENSITIVE = "share_sensitive_with_ai"
        private const val KEY_AMBIENT_LIGHT_OPT_IN = "ambient_light_opt_in"
        private const val KEY_GROUNDED_ANCHORS = "grounded_anchors_json"
        private const val KEY_THINKING_MAP = "thinking_map_json"
        private const val KEY_AUTO_UPDATE_THINKING_MAP = "auto_update_thinking_map"
        private const val KEY_HAPTIC = "haptic"
        private const val KEY_CUSTOM_AUDIO_URI = "custom_audio_uri"
        private const val KEY_CUSTOM_AUDIO_TITLE = "custom_audio_title"
        private const val KEY_SOUND_MODE = "sound_mode_key"
        private const val KEY_AUTO_ATMOSPHERE = "auto_atmosphere_enabled"
        private const val KEY_LIKED_AUDIO_URLS = "liked_audio_urls_json"
        private const val KEY_DISLIKED_AUDIO_URLS = "disliked_audio_urls_json"
        private const val KEY_SOUND_VOLUME = "sound_volume"
        private const val KEY_SOUND_MUTED = "sound_muted"
        private const val KEY_CONTACT_NAME = "contact_name"
        private const val KEY_CONTACT_PHONE = "contact_phone"
        private const val KEY_EMERGENCY = "emergency_number"
        private const val KEY_MEMORY = "memory_summary"
        private const val KEY_SENSITIVE = "sensitive_block"
        private const val KEY_SLEEP_REM_ON = "sleep_rem_on"
        private const val KEY_SLEEP_REM_H = "sleep_rem_h"
        private const val KEY_SLEEP_REM_M = "sleep_rem_m"
        private const val KEY_CHECKIN_REM_ON = "checkin_rem_on"
        private const val KEY_CHECKIN_REM_H = "checkin_rem_h"
        private const val KEY_CHECKIN_REM_M = "checkin_rem_m"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_FAILED = "pin_failed"
        private const val KEY_PIN_LOCKOUT_UNTIL = "pin_lockout_until"
        private const val KEY_PIN_LOCKOUT_ELAPSED = "pin_lockout_elapsed"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_AUTO_BACKUP_ENABLED = "auto_backup_enabled"
        private const val KEY_SEEDED = "seeded"
        const val KEY_W_GOAL = "widget_goal"
        const val KEY_W_CUE = "widget_cue"

        private fun legacyHashPin(pin: String): String {
            val bytes = MessageDigest.getInstance("SHA-256")
                .digest("remanso_local_salt_v1:$pin".toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun decodeGroundedAnchors(rawJson: String): List<GroundedAnchor> = try {
            val arr = JSONArray(rawJson.ifBlank { "[]" })
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val text = obj.optString("text").trim()
                if (text.isEmpty()) null else GroundedAnchor(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    text = text,
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    sourceTag = obj.optString("sourceTag", "propia").ifBlank { "propia" }
                )
            }
        } catch (_: Exception) {
            emptyList()
        }

        fun encodeGroundedAnchors(anchors: List<GroundedAnchor>): String {
            val arr = JSONArray()
            anchors.take(40).forEach { anchor ->
                arr.put(
                    JSONObject().apply {
                        put("id", anchor.id)
                        put("text", anchor.text.trim())
                        put("createdAt", anchor.createdAt)
                        put("sourceTag", anchor.sourceTag.ifBlank { "propia" })
                    }
                )
            }
            return arr.toString()
        }

        fun decodeStringSet(rawJson: String): Set<String> = try {
            val arr = JSONArray(rawJson.ifBlank { "[]" })
            buildSet {
                for (i in 0 until arr.length()) {
                    if (!arr.isNull(i)) {
                        val value = arr.optString(i).trim()
                        if (value.isNotBlank()) add(value)
                    }
                }
            }
        } catch (_: Exception) {
            emptySet()
        }

        fun encodeStringSet(values: Set<String>): String {
            val arr = JSONArray()
            values.take(60).forEach { arr.put(it) }
            return arr.toString()
        }
    }
}
