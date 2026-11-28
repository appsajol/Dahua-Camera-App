package com.example.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts and decrypts sensitive DVR credentials at rest before persisting them
 * into Jetpack DataStore using an Android Keystore AES-256-GCM key.
 */
object SecureCredentialCipher {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "camdeck_dvr_credential_aes_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val ENVELOPE_PREFIX = "enc:v1:"
    private const val GCM_TAG_BITS = 128

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun encrypt(plaintext: String): String {
        if (plaintext.isEmpty()) return ""
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return buildEnvelope(
            Base64.encodeToString(iv, Base64.NO_WRAP),
            Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
        )
    }

    fun decrypt(stored: String): String {
        if (stored.isEmpty()) return ""
        if (!stored.startsWith(ENVELOPE_PREFIX)) {
            // Legacy unencrypted migration value; will be re-encrypted on next save
            return stored
        }
        val parts = parseEnvelope(stored) ?: return ""
        return runCatching {
            val iv = Base64.decode(parts.first, Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts.second, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrDefault("")
    }

    internal fun buildEnvelope(ivBase64: String, cipherBase64: String): String {
        return "$ENVELOPE_PREFIX$ivBase64:$cipherBase64"
    }

    internal fun parseEnvelope(envelope: String): Pair<String, String>? {
        if (!envelope.startsWith(ENVELOPE_PREFIX)) return null
        val payload = envelope.removePrefix(ENVELOPE_PREFIX)
        val separatorIdx = payload.indexOf(':')
        if (separatorIdx <= 0 || separatorIdx >= payload.length - 1) return null
        val ivPart = payload.substring(0, separatorIdx)
        val cipherPart = payload.substring(separatorIdx + 1)
        return ivPart to cipherPart
    }
}
