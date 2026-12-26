package com.qinglv.health.data

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Portable, versioned password-encrypted JSON backup. The password is never stored.
 *
 * Version 1: PBKDF2-HMAC-SHA256 (600,000 iterations, 256-bit key, random 16-byte
 * salt), AES-256-GCM (random 12-byte nonce, 128-bit authentication tag).
 * Header algorithms and iteration count are fixed for v1 rather than supplied
 * to the KDF by an untrusted import. The versioned header is authenticated.
 *
 * This only decrypts; the repository must validate and preview the recovered
 * backup before restoring it. Callers retain ownership of passwordChars and
 * should overwrite them once finished. Do not run crypto on the UI thread.
 */
object EncryptedBackup {
    const val MAX_RAW_BYTES: Int = 20 * 1024 * 1024
    const val MAX_ENVELOPE_BYTES: Int = 30 * 1024 * 1024
    const val MIN_PASSWORD_LENGTH: Int = 8
    const val MAX_PASSWORD_LENGTH: Int = 256

    private const val FORMAT = "qinglv-encrypted-backup"
    private const val ITERATIONS = 600_000
    private const val VERSION = 1
    private const val KDF = "PBKDF2-HMAC-SHA256"
    private const val ALGORITHM = "AES-256-GCM"
    private const val TAG_BITS = 128
    private const val TAG_BYTES = 16
    private val random = SecureRandom()
    private val aad = "$FORMAT|$VERSION|$KDF|$ITERATIONS|$ALGORITHM".toByteArray(Charsets.UTF_8)
    private val marker = Regex("""^\s*\{\s*"format"\s*:\s*"qinglv-encrypted-backup"""")
    // Strict, canonical v1 envelope. Only whitespace is variable; order and
    // known algorithms are fixed, and base64 fields contain no JSON escapes.
    private val envelope = Regex(
        """\s*\{\s*"format"\s*:\s*"qinglv-encrypted-backup"\s*,\s*"version"\s*:\s*1\s*,\s*"kdf"\s*:\s*"PBKDF2-HMAC-SHA256"\s*,\s*"iterations"\s*:\s*600000\s*,\s*"cipher"\s*:\s*"AES-256-GCM"\s*,\s*"salt"\s*:\s*"([A-Za-z0-9+/=]{24})"\s*,\s*"nonce"\s*:\s*"([A-Za-z0-9+/=]{16})"\s*,\s*"ciphertext"\s*:\s*"([A-Za-z0-9+/=]+)"\s*}\s*"""
    )

    /** True for our encrypted envelope, including truncated or newer versions. */
    fun isEncrypted(json: String): Boolean = marker.containsMatchIn(json)

    fun encrypt(rawJson: String, passwordChars: CharArray): String {
        requirePassword(passwordChars)
        require(rawJson.length <= MAX_RAW_BYTES) { "备份过大，暂不支持加密" }
        val plaintext = rawJson.toByteArray(Charsets.UTF_8)
        try {
            require(plaintext.size in 1..MAX_RAW_BYTES) { "备份为空或超过大小限制" }
            val salt = ByteArray(16).also(random::nextBytes)
            val nonce = ByteArray(12).also(random::nextBytes)
            val ciphertext = withCipher(passwordChars, salt, nonce, Cipher.ENCRYPT_MODE) { cipher ->
                cipher.doFinal(plaintext)
            }
            val encoder = Base64.getEncoder()
            return buildString {
                append("{\n")
                append("\"format\":\"").append(FORMAT).append("\",\n")
                append("\"version\":").append(VERSION).append(",\n")
                append("\"kdf\":\"").append(KDF).append("\",\n")
                append("\"iterations\":").append(ITERATIONS).append(",\n")
                append("\"cipher\":\"").append(ALGORITHM).append("\",\n")
                append("\"salt\":\"").append(encoder.encodeToString(salt)).append("\",\n")
                append("\"nonce\":\"").append(encoder.encodeToString(nonce)).append("\",\n")
                append("\"ciphertext\":\"").append(encoder.encodeToString(ciphertext)).append("\"\n}")
            }
        } finally {
            plaintext.fill(0)
        }
    }

    fun decrypt(json: String, passwordChars: CharArray): String {
        requirePassword(passwordChars)
        require(json.length <= MAX_ENVELOPE_BYTES) { "加密备份超过大小限制" }
        val match = envelope.matchEntire(json)
            ?: throw IllegalArgumentException("加密备份格式无效或版本不受支持")
        val decoder = Base64.getDecoder()
        val salt: ByteArray
        val nonce: ByteArray
        val ciphertext: ByteArray
        try {
            salt = decoder.decode(match.groupValues[1])
            nonce = decoder.decode(match.groupValues[2])
            ciphertext = decoder.decode(match.groupValues[3])
        } catch (_: IllegalArgumentException) {
            throw IllegalArgumentException("加密备份编码无效")
        }
        require(salt.size == 16 && nonce.size == 12 &&
            ciphertext.size in (TAG_BYTES + 1)..(MAX_RAW_BYTES + TAG_BYTES)) {
            "加密备份长度无效"
        }
        val plaintext = try {
            withCipher(passwordChars, salt, nonce, Cipher.DECRYPT_MODE) { cipher ->
                cipher.doFinal(ciphertext)
            }
        } catch (_: AEADBadTagException) {
            throw IllegalArgumentException("密码错误或加密备份已损坏")
        }
        return try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(plaintext))
                .toString()
        } finally {
            plaintext.fill(0)
        }
    }

    private fun requirePassword(passwordChars: CharArray) {
        require(passwordChars.size in MIN_PASSWORD_LENGTH..MAX_PASSWORD_LENGTH) {
            "密码需要 8 至 256 个字符"
        }
    }

    private inline fun <T> withCipher(
        password: CharArray,
        salt: ByteArray,
        nonce: ByteArray,
        mode: Int,
        action: (Cipher) -> T
    ): T {
        val spec = PBEKeySpec(password, salt, ITERATIONS, 256)
        val key = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, nonce))
            cipher.updateAAD(aad)
            return action(cipher)
        } finally {
            key.fill(0)
        }
    }
}
