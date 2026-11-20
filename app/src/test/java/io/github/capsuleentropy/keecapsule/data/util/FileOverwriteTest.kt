package io.github.capsuleentropy.keecapsule.data.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException
import java.io.OutputStream

class FileOverwriteTest {

    // Emptied when opened, like "wt". The writes listed in [failing] (1 for the first) stop halfway.
    private class FakeFile(content: String, private vararg val failing: Int) {
        var content: ByteArray = content.toByteArray()
        private var writes = 0

        fun open(): OutputStream {
            val number = ++writes
            content = ByteArray(0)
            return object : OutputStream() {
                override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)

                override fun write(b: ByteArray, off: Int, len: Int) {
                    if (number !in failing) {
                        content += b.copyOfRange(off, off + len)
                        return
                    }
                    content += b.copyOfRange(off, off + len / 2)
                    throw IOException("Write $number failed")
                }
            }
        }
    }

    private val old = "old database".toByteArray()
    private val new = "new database".toByteArray()

    @Test
    fun `a write that works leaves the new content`() {
        val file = FakeFile("old database")

        FileOverwrite.write(new, old, file::open)

        assertEquals("new database", String(file.content))
    }

    @Test
    fun `a write that fails partway puts the old content back`() {
        val file = FakeFile("old database", 1)

        assertThrows(IOException::class.java) { FileOverwrite.write(new, old, file::open) }

        assertEquals("old database", String(file.content))
    }

    @Test
    fun `the write's own error is reported when the old content cannot be put back either`() {
        val file = FakeFile("old database", 1, 2)

        val error = assertThrows(IOException::class.java) { FileOverwrite.write(new, old, file::open) }

        assertEquals("Write 1 failed", error.message)
    }
}
