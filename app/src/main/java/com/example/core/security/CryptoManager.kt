package com.example.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object CryptoManager {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "krushidhan_aes_master_key_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val IV_LENGTH_BYTES = 12

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    fun encryptText(plainText: String): String {
        if (plainText.isBlank()) return ""
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + cipherBytes.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
            "ENCv1:" + Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Exception) {
            ""
        }
    }

    fun decryptText(cipherPayload: String): String {
        if (cipherPayload.isBlank()) return ""
        if (!cipherPayload.startsWith("ENCv1:")) return cipherPayload
        return try {
            val raw = Base64.decode(cipherPayload.removePrefix("ENCv1:"), Base64.NO_WRAP)
            if (raw.size <= IV_LENGTH_BYTES) return ""
            val iv = raw.copyOfRange(0, IV_LENGTH_BYTES)
            val cipherBytes = raw.copyOfRange(IV_LENGTH_BYTES, raw.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }

    fun encryptFileBytes(context: Context, docId: String, plainBytes: ByteArray): File {
        val dir = File(context.filesDir, "encrypted_docs").apply { mkdirs() }
        val safeName = docId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val outFile = File(dir, "$safeName.enc")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainBytes)
        outFile.outputStream().use { out ->
            out.write(iv)
            out.write(encrypted)
        }
        return outFile
    }

    fun decryptFileBytes(context: Context, docId: String): ByteArray? {
        if (docId.isBlank()) return null
        val dir = File(context.filesDir, "encrypted_docs")
        val safeName = docId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val file = File(dir, "$safeName.enc")
        if (!file.exists()) return null
        return try {
            val allBytes = file.readBytes()
            if (allBytes.size <= IV_LENGTH_BYTES) return null
            val iv = allBytes.copyOfRange(0, IV_LENGTH_BYTES)
            val cipherBytes = allBytes.copyOfRange(IV_LENGTH_BYTES, allBytes.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(cipherBytes)
        } catch (_: Exception) {
            null
        }
    }

    fun deleteEncryptedDoc(context: Context, docId: String) {
        if (docId.isBlank()) return
        val dir = File(context.filesDir, "encrypted_docs")
        val safeName = docId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        File(dir, "$safeName.enc").delete()
    }

    fun maskAadhaar(aadhaar: String): String {
        val digits = aadhaar.filter { it.isDigit() }
        if (digits.length < 4) return if (digits.isEmpty()) "" else "XXXX"
        return "XXXX-XXXX-${digits.takeLast(4)}"
    }

    fun maskPan(pan: String): String {
        val clean = pan.trim().uppercase()
        if (clean.length < 4) return clean
        return "XXXXXX${clean.takeLast(4)}"
    }

    fun maskAccount(account: String): String {
        val clean = account.trim()
        if (clean.length <= 4) return clean
        return "X".repeat((clean.length - 4).coerceAtLeast(4)) + clean.takeLast(4)
    }

    fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
