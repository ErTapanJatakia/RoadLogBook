package com.roadlogbook.app

import java.io.ByteArrayInputStream
import java.nio.charset.CharacterCodingException
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupInputTest {
    @Test
    fun readsUtf8BackupWithoutChangingContent() {
        val json = """{"format":"roadlogbook-backup","vehicle":"वाहन"}"""
        assertEquals(json, BackupInput.readUtf8(ByteArrayInputStream(json.toByteArray(StandardCharsets.UTF_8))))
    }

    @Test
    fun acceptsFileExactlyAtSizeLimit() {
        val bytes = ByteArray(BackupInput.MAX_BACKUP_BYTES) { 'a'.code.toByte() }
        assertEquals(BackupInput.MAX_BACKUP_BYTES, BackupInput.readUtf8(ByteArrayInputStream(bytes)).length)
    }

    @Test
    fun rejectsFileLargerThanSizeLimit() {
        val bytes = ByteArray(BackupInput.MAX_BACKUP_BYTES + 1) { 'a'.code.toByte() }
        assertThrows(IllegalArgumentException::class.java) {
            BackupInput.readUtf8(ByteArrayInputStream(bytes))
        }
    }

    @Test
    fun rejectsMalformedUtf8InsteadOfSilentlyReplacingBytes() {
        val malformed = byteArrayOf(0xC3.toByte(), 0x28)
        assertThrows(CharacterCodingException::class.java) {
            BackupInput.readUtf8(ByteArrayInputStream(malformed))
        }
    }
}
