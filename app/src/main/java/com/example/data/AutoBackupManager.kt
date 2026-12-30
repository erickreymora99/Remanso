package com.example.data

import android.content.Context
import com.example.security.RemansoCrypto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AutoBackupStatus(
    val lastBackupAtMs: Long = 0L,
    val snapshotCount: Int = 0,
    val totalBytes: Long = 0L
) {
    val hasBackup: Boolean get() = snapshotCount > 0 && lastBackupAtMs > 0L

    fun formattedDate(): String {
        if (lastBackupAtMs <= 0L) return "Sin copia automática aún"
        val fmt = SimpleDateFormat("d MMM · HH:mm", Locale.forLanguageTag("es"))
        return fmt.format(Date(lastBackupAtMs))
    }
}

/**
 * Rolling on-device AES-256-GCM encrypted backup snapshots stored privately inside
 * filesDir/auto_backups/ (zero storage permissions, zero plaintext leakage).
 * Keeps the last [MAX_SNAPSHOTS] backups so accidental edits or data loss can be undone.
 */
class AutoBackupManager(context: Context) {
    private val backupDir = File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }
    private val _status = MutableStateFlow(computeStatus())
    val status: StateFlow<AutoBackupStatus> = _status.asStateFlow()

    fun shouldRunAutoBackup(
        enabled: Boolean,
        nowMs: Long = System.currentTimeMillis(),
        minIntervalMs: Long = AUTO_INTERVAL_MS
    ): Boolean = shouldSnapshot(enabled, _status.value.lastBackupAtMs, nowMs, minIntervalMs)

    suspend fun saveSnapshot(jsonPayload: String): Boolean = withContext(Dispatchers.IO) {
        if (jsonPayload.isBlank()) return@withContext false
        try {
            val encrypted = RemansoCrypto.encryptLocalString(jsonPayload)
            if (encrypted.isBlank()) return@withContext false

            val now = System.currentTimeMillis()
            val target = File(backupDir, "snapshot_$now.enc")
            val tmp = File(backupDir, "snapshot_$now.tmp")
            tmp.writeText(encrypted, Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            pruneOldSnapshots()
            _status.value = computeStatus()
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun readLatestSnapshotJson(): String? = withContext(Dispatchers.IO) {
        val latest = listSnapshotFiles().maxByOrNull { it.lastModified() } ?: return@withContext null
        try {
            val encrypted = latest.readText(Charsets.UTF_8)
            RemansoCrypto.decryptLocalStringOrNull(encrypted)?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    fun clearAll() {
        listSnapshotFiles().forEach { it.delete() }
        backupDir.listFiles()?.filter { it.name.endsWith(".tmp") }?.forEach { it.delete() }
        _status.value = computeStatus()
    }

    private fun listSnapshotFiles(): List<File> =
        backupDir.listFiles()?.filter { it.name.startsWith("snapshot_") && it.name.endsWith(".enc") }.orEmpty()

    private fun pruneOldSnapshots() {
        val sorted = listSnapshotFiles().sortedByDescending { parseTimestamp(it.name) }
        if (sorted.size > MAX_SNAPSHOTS) {
            sorted.drop(MAX_SNAPSHOTS).forEach { it.delete() }
        }
    }

    private fun computeStatus(): AutoBackupStatus {
        val files = listSnapshotFiles()
        if (files.isEmpty()) return AutoBackupStatus()
        val newest = files.maxOfOrNull { parseTimestamp(it.name).takeIf { t -> t > 0L } ?: it.lastModified() } ?: 0L
        return AutoBackupStatus(
            lastBackupAtMs = newest,
            snapshotCount = files.size,
            totalBytes = files.sumOf { it.length() }
        )
    }

    companion object {
        private const val DIR_NAME = "auto_backups"
        private const val MAX_SNAPSHOTS = 5
        const val AUTO_INTERVAL_MS = 12L * 60L * 60L * 1000L

        fun shouldSnapshot(
            enabled: Boolean,
            lastBackupAtMs: Long,
            nowMs: Long,
            minIntervalMs: Long = AUTO_INTERVAL_MS
        ): Boolean {
            if (!enabled) return false
            if (lastBackupAtMs <= 0L) return true
            return (nowMs - lastBackupAtMs) >= minIntervalMs
        }

        fun parseTimestamp(fileName: String): Long =
            fileName.removePrefix("snapshot_").removeSuffix(".enc").toLongOrNull() ?: 0L
    }
}
