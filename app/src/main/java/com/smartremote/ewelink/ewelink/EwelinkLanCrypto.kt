package com.smartremote.ewelink.ewelink

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object EwelinkLanCrypto {
    private val random = SecureRandom()

    data class EncryptedPayload(
        val ivBase64: String,
        val dataBase64: String
    )

    fun encrypt(plainJson: String, deviceKey: String): EncryptedPayload {
        val keyBytes = md5(deviceKey)
        val iv = ByteArray(16).apply { random.nextBytes(this) }
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(iv))
        val encrypted = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))
        return EncryptedPayload(
            ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
            dataBase64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        )
    }

    fun decrypt(dataBase64: String, ivBase64: String, deviceKey: String): String? {
        if (deviceKey.isBlank() || dataBase64.isBlank() || ivBase64.isBlank()) return null
        return runCatching {
            val keyBytes = md5(deviceKey)
            val iv = Base64.decode(ivBase64, Base64.DEFAULT)
            val cipherBytes = Base64.decode(dataBase64, Base64.DEFAULT)
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrNull()
    }

    private fun md5(input: String): ByteArray {
        return MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
    }
}
