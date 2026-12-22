package com.ams.attendance.core.utils

import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.nio.charset.StandardCharsets
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Security utilities for AMS.
 *
 * PROTOTYPE NOTICE:
 * [SignedQrTokenPrototype] demonstrates HMAC-SHA256 rotating QR token signing locally
 * using a hardcoded demo key. In production, signing secrets MUST live exclusively on
 * the FastAPI backend and NEVER ship inside the Android APK.
 */
object SignedQrTokenPrototype {
    const val ROTATION_WINDOW_SECONDS: Long = 30L
    private const val DEMO_SECRET = "AMS-DEMO-ROTATION-KEY-REPLACE-ON-FASTAPI"

    fun computeWindow(epochMillis: Long): Long =
        (epochMillis / 1000L) / ROTATION_WINDOW_SECONDS

    fun secondsRemainingInWindow(epochMillis: Long): Long {
        val sec = (epochMillis / 1000L) % ROTATION_WINDOW_SECONDS
        return (ROTATION_WINDOW_SECONDS - sec).coerceIn(1L, ROTATION_WINDOW_SECONDS)
    }

    fun signToken(sessionId: String, sessionToken: String, rotationWindow: Long): String {
        val message = "$sessionId|$sessionToken|$rotationWindow"
        val mac = Mac.getInstance("HmacSHA256")
        val keySpec = SecretKeySpec(DEMO_SECRET.toByteArray(StandardCharsets.UTF_8), "HmacSHA256")
        mac.init(keySpec)
        val digest = mac.doFinal(message.toByteArray(StandardCharsets.UTF_8))
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }

    fun verifyDemoSignature(
        sessionId: String,
        sessionToken: String,
        rotationWindow: Long,
        signature: String,
        allowPreviousWindow: Boolean = true
    ): Boolean {
        if (signature.isBlank()) return false
        val expected = signToken(sessionId, sessionToken, rotationWindow)
        if (constantTimeEquals(expected, signature.lowercase())) return true
        if (allowPreviousWindow) {
            val prevExpected = signToken(sessionId, sessionToken, rotationWindow - 1L)
            return constantTimeEquals(prevExpected, signature.lowercase())
        }
        return false
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }
}

data class BiometricAvailability(
    val isSupported: Boolean,
    val canAuthenticateNow: Boolean,
    val message: String
)

object BiometricHelper {
    fun checkAvailability(context: Context): BiometricAvailability {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return BiometricAvailability(
                isSupported = false,
                canAuthenticateNow = false,
                message = "Native BiometricPrompt requires Android 9 (API 28) or higher. Demo unlock is available."
            )
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val manager = context.getSystemService(BiometricManager::class.java)
            val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                manager?.canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                @Suppress("DEPRECATION")
                manager?.canAuthenticate()
            }
            when (result) {
                BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability(
                    isSupported = true,
                    canAuthenticateNow = true,
                    message = "Device biometric authentication is ready."
                )
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability(
                    isSupported = true,
                    canAuthenticateNow = false,
                    message = "No fingerprint or face enrolled on this device. Demo unlock remains available."
                )
                else -> BiometricAvailability(
                    isSupported = false,
                    canAuthenticateNow = false,
                    message = "Biometric hardware unavailable on this emulator/device. Demo unlock remains available."
                )
            }
        } else {
            BiometricAvailability(
                isSupported = true,
                canAuthenticateNow = true,
                message = "Biometric prompt supported on Android 9."
            )
        }
    }

    fun authenticate(
        context: Context,
        title: String = "Unlock AMS Attendance",
        subtitle: String = "Verify your identity to access attendance records",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onError("BiometricPrompt requires Android 9+. Use Demo Unlock to continue.")
            return
        }
        try {
            val executor = ContextCompat.getMainExecutor(context)
            val cancellationSignal = CancellationSignal()
            val builder = BiometricPrompt.Builder(context)
                .setTitle(title)
                .setSubtitle(subtitle)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                builder.setNegativeButton("Cancel", executor) { _, _ ->
                    onError("Authentication cancelled.")
                }
            }
            builder.build().authenticate(
                cancellationSignal,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        onError(errString?.toString() ?: "Biometric authentication failed.")
                    }

                    override fun onAuthenticationFailed() {
                        onError("Biometric not recognized. Please try again.")
                    }
                }
            )
        } catch (e: Exception) {
            onError(e.message ?: "Biometric prompt unavailable. Use Demo Unlock.")
        }
    }
}
