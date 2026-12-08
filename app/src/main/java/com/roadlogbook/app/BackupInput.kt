package com.roadlogbook.app

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets

/**
 * Reads user-selected backup documents with a hard byte ceiling before JSON parsing.
 * This prevents unexpectedly large files from being fully buffered into app memory.
 */
internal object BackupInput {
    const val MAX_BACKUP_BYTES: Int = 20 * 1024 * 1024
    private const val BUFFER_SIZE = 8 * 1024

    fun readUtf8(input: InputStream): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_SIZE)
        var total = 0

        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count == 0) {
                // Some custom/provider streams may temporarily return zero for a non-empty read.
                // Fall back to a single-byte read so the loop always makes progress.
                val single = input.read()
                if (single < 0) break
                require(total < MAX_BACKUP_BYTES) {
                    "Backup file exceeds the 20 MB size limit."
                }
                output.write(single)
                total++
                continue
            }
            require(count <= MAX_BACKUP_BYTES - total) {
                "Backup file exceeds the 20 MB size limit."
            }
            output.write(buffer, 0, count)
            total += count
        }

        val decoder = StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return decoder.decode(ByteBuffer.wrap(output.toByteArray())).toString()
    }
}
