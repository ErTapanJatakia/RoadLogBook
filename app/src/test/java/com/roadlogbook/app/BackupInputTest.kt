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
    fun makesProgressWhenInputStreamReturnsZeroForBulkRead() {
        val source = "RoadLogBook backup".toByteArray(StandardCharsets.UTF_8)
        val delegate = ByteArrayInputStream(source)
        val intermittent = object : java.io.InputStream() {
            private var returnZero = true

            override fun read(): Int = delegate.read()

            override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                if (returnZero) {
                    returnZero = false
                    return 0
                }
                return delegate.read(buffer, offset, length)
            }
        }
        assertEquals(String(source, StandardCharsets.UTF_8), BackupInput.readUtf8(intermittent))
    }

    @Test
    fun rejectsMalformedUtf8InsteadOfSilentlyReplacingBytes() {
        val malformed = byteArrayOf(0xC3.toByte(), 0x28)
        assertThrows(CharacterCodingException::class.java) {
            BackupInput.readUtf8(ByteArrayInputStream(malformed))
        }
    }
}
