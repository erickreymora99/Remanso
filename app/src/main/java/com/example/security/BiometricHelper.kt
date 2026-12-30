package com.example.security

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat

/**
 * Zero-dependency wrapper around Android framework BiometricPrompt (API 28+) and
 * BiometricManager (API 29+). Works directly with ComponentActivity and DeviceDefault
 * Compose themes without requiring AppCompat or FragmentActivity.
 */
object BiometricHelper {

    fun shouldAutoPromptBiometric(
        isLocked: Boolean,
        isPinEnabled: Boolean,
        biometricEnabled: Boolean,
        canAuthenticate: Boolean
    ): Boolean = isLocked && isPinEnabled && biometricEnabled && canAuthenticate

    fun canAuthenticateBiometric(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return try {
            val bm = context.getSystemService(BiometricManager::class.java) ?: return false
            val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                bm.canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK
                )
            } else {
                @Suppress("DEPRECATION")
                bm.canAuthenticate()
            }
            result == BiometricManager.BIOMETRIC_SUCCESS
        } catch (_: Exception) {
            false
        }
    }

    fun showPrompt(
        context: Context,
        title: String = "Abrir Remanso",
        subtitle: String = "Usa tu huella o rostro para entrar al instante",
        negativeLabel: String = "Usar PIN",
        onSuccess: () -> Unit,
        onError: (String?) -> Unit = {}
    ): CancellationSignal? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        val activity = context.findActivity() ?: return null
        if (!canAuthenticateBiometric(context)) return null

        val cancellation = CancellationSignal()
        return try {
            val executor = ContextCompat.getMainExecutor(activity)
            val prompt = BiometricPrompt.Builder(activity)
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButton(negativeLabel, executor) { _, _ ->
                    onError(null)
                }
                .build()

            prompt.authenticate(
                cancellation,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        val isCancel = errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
                            errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                        onError(if (isCancel) null else errString?.toString())
                    }

                    override fun onAuthenticationFailed() {
                        // Framework already vibrates & shows retry copy inside the sheet.
                    }
                }
            )
            cancellation
        } catch (_: Exception) {
            null
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
