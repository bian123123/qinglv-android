package com.qinglv.health.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EncryptedBackupTest {
    private val backup = """{"app":"QingLv","schemaVersion":5,"weights":[{"date":"2026-01-01","weightKg":70,"note":"本地记录"}]}"""

    @Test fun roundTripChineseAndUnicode() {
        val password = "可靠密码-abc-🙂".toCharArray()
        val encrypted = EncryptedBackup.encrypt(backup, password)
        assertTrue(EncryptedBackup.isEncrypted(encrypted))
        assertFalse(encrypted.contains("本地记录"))
        assertEquals(backup, EncryptedBackup.decrypt(encrypted, password))
        password.fill('\u0000')
    }

    @Test fun randomizedEnvelopes() {
        val pwd = "strong-passphrase".toCharArray()
        val a = EncryptedBackup.encrypt(backup, pwd)
        val b = EncryptedBackup.encrypt(backup, pwd)
        assertNotEquals(a, b)
        assertEquals(backup, EncryptedBackup.decrypt(a, pwd))
        assertEquals(backup, EncryptedBackup.decrypt(b, pwd))
    }

    @Test fun wrongPasswordAndTamperingFail() {
        val pwd = "strong-passphrase".toCharArray()
        val encrypted = EncryptedBackup.encrypt(backup, pwd)
        assertTrue(runCatching { EncryptedBackup.decrypt(encrypted, "wrong-password".toCharArray()) }.isFailure)
        val value = Regex("""("ciphertext"\s*:\s*")([A-Za-z0-9+/=]+)""").find(encrypted)!!
        val first = value.groups[2]!!.range.first
        val changed = encrypted.replaceRange(first, first + 1, if (encrypted[first] == 'A') "B" else "A")
        assertTrue(runCatching { EncryptedBackup.decrypt(changed, pwd) }.isFailure)
    }

    @Test fun invalidSchemaAndShortPasswordRejected() {
        val pwd = "strong-passphrase".toCharArray()
        assertFalse(EncryptedBackup.isEncrypted(backup))
        assertTrue(runCatching { EncryptedBackup.encrypt(backup, "short".toCharArray()) }.isFailure)
        val encrypted = EncryptedBackup.encrypt(backup, pwd)
        assertTrue(runCatching { EncryptedBackup.decrypt(encrypted.replace("600000", "1"), pwd) }.isFailure)
        assertTrue(runCatching { EncryptedBackup.decrypt(encrypted.replace("\"version\":1", "\"version\":2"), pwd) }.isFailure)
        assertTrue(runCatching { EncryptedBackup.decrypt(encrypted.take(100), pwd) }.isFailure)
    }
}
