package io.github.capsuleentropy.keecapsule.data.util

import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.io.SyncFailedException

object FileOverwrite {

    /**
     * Writes [bytes] to a stream from [open], which empties the file ("wt"). If the write fails
     * partway, [previous] is written back so the file isn't left broken, and the error is thrown.
     */
    fun write(bytes: ByteArray, previous: ByteArray?, open: () -> OutputStream) {
        try {
            open().use { writeAndSync(it, bytes) }
        } catch (e: IOException) {
            if (previous != null) {
                try {
                    open().use { writeAndSync(it, previous) }
                } catch (restoreFailure: Exception) {
                    e.addSuppressed(restoreFailure)
                }
            }
            throw e
        }
    }

    private fun writeAndSync(stream: OutputStream, bytes: ByteArray) {
        stream.write(bytes)
        stream.flush()
        // So a power cut right after the save can't lose it.
        if (stream is FileOutputStream) {
            try {
                stream.fd.sync()
            } catch (e: SyncFailedException) {
                // Pipes from some storage providers can't be synced.
            }
        }
    }
}
