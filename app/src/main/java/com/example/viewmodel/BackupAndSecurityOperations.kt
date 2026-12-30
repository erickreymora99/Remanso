package com.example.viewmodel

import android.content.Context
import com.example.data.DailyEntry
import com.example.data.RemansoSettings
import com.example.data.ScreeningResult
import com.example.data.ThoughtRecord
import com.example.diagnostics.LocalDiagnostics
import com.example.export.ClinicalPdfExporter
import com.example.security.RemansoCrypto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.OutputStream

/**
 * Cohesive IO/crypto helpers for PDF summaries and encrypted backup envelopes.
 */
object BackupAndSecurityOperations {

    suspend fun generateClinicalPdfCacheFile(
        context: Context,
        settings: RemansoSettings,
        entries: List<DailyEntry>,
        screenings: List<ScreeningResult>,
        thoughts: List<ThoughtRecord>
    ): File = withContext(Dispatchers.IO) {
        val file = ClinicalPdfExporter.generateToCacheFile(
            context = context,
            settings = settings,
            entries = entries,
            screenings = screenings,
            thoughts = thoughts
        )
        LocalDiagnostics.record("PDF_EXPORTED")
        file
    }

    suspend fun writeClinicalPdfToStream(
        output: OutputStream,
        settings: RemansoSettings,
        entries: List<DailyEntry>,
        screenings: List<ScreeningResult>,
        thoughts: List<ThoughtRecord>
    ) = withContext(Dispatchers.IO) {
        ClinicalPdfExporter.writePdf(output, settings, entries, screenings, thoughts)
        LocalDiagnostics.record("PDF_SAVED_SAF")
    }

    suspend fun encryptBackupJson(json: String, passphrase: String): String = withContext(Dispatchers.Default) {
        val encrypted = RemansoCrypto.encryptBackupEnvelope(json, passphrase)
        LocalDiagnostics.record("BACKUP_ENCRYPTED")
        encrypted
    }

    suspend fun decodeBackupPayload(rawFileContent: String, passphrase: String?): String =
        withContext(Dispatchers.Default) {
            val trimmed = rawFileContent.trim()
            val obj = JSONObject(trimmed)
            if (obj.optString("format") == "remanso_encrypted_backup") {
                if (passphrase.isNullOrEmpty()) {
                    throw IllegalArgumentException("Se requiere la contraseña para abrir esta copia cifrada.")
                }
                RemansoCrypto.decryptBackupEnvelope(trimmed, passphrase)
            } else {
                trimmed
            }
        }
}
