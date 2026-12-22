package com.ams.attendance.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores SmartAttend JWT access & opaque refresh tokens encrypted at rest via
 * Android Keystore (AES-256-GCM) with private SharedPreferences.
 * Falls back to in-memory storage if Keystore is unavailable (e.g., JVM unit tests).
 */
class SmartAttendTokenStore(context: Context? = null) {

    private val prefs = context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var memoryAccessToken: String? = null

    @Volatile
    private var memoryRefreshToken: String? = null

    fun saveTokens(accessToken: String?, refreshToken: String?) {
        memoryAccessToken = accessToken
        memoryRefreshToken = refreshToken
        val editor = prefs?.edit() ?: return
        if (accessToken.isNullOrBlank()) {
            editor.remove(KEY_ACCESS)
        } else {
            editor.putString(KEY_ACCESS, encryptOrNull(accessToken))
        }
        if (refreshToken.isNullOrBlank()) {
            editor.remove(KEY_REFRESH)
        } else {
            editor.putString(KEY_REFRESH, encryptOrNull(refreshToken))
        }
        editor.apply()
    }

    fun getAccessToken(): String? {
        memoryAccessToken?.let { if (it.isNotBlank()) return it }
        val raw = prefs?.getString(KEY_ACCESS, null) ?: return null
        return decryptOrNull(raw)?.also { memoryAccessToken = it }
    }

    fun getRefreshToken(): String? {
        memoryRefreshToken?.let { if (it.isNotBlank()) return it }
        val raw = prefs?.getString(KEY_REFRESH, null) ?: return null
        return decryptOrNull(raw)?.also { memoryRefreshToken = it }
    }

    fun clear() {
        memoryAccessToken = null
        memoryRefreshToken = null
        prefs?.edit()?.remove(KEY_ACCESS)?.remove(KEY_REFRESH)?.apply()
    }

    private fun getOrCreateKey(): SecretKey? {
        return try {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            (ks.getKey(KEY_ALIAS, null) as? SecretKey) ?: run {
                val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
                val spec = KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
                generator.init(spec)
                generator.generateKey()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun encryptOrNull(plain: String): String? {
        val key = getOrCreateKey() ?: return null
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + encrypted.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    private fun decryptOrNull(encoded: String): String? {
        val key = getOrCreateKey() ?: return null
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size < 2) return null
            val ivSize = combined[0].toInt() and 0xFF
            if (combined.size < 1 + ivSize + 1) return null
            val iv = combined.copyOfRange(1, 1 + ivSize)
            val cipherBytes = combined.copyOfRange(1 + ivSize, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private companion object {
        const val PREFS_NAME = "smartattend_secure_tokens"
        const val KEY_ALIAS = "smartattend_token_key_v1"
        const val KEY_ACCESS = "enc_access_token"
        const val KEY_REFRESH = "enc_refresh_token"
        const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
