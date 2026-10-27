package io.github.capsuleentropy.keecapsule.data.model

import org.junit.Assert.assertFalse
import org.junit.Test

class KeePassEntryTest {

    @Test
    fun `toString leaves out the password and notes`() {
        val entry = KeePassEntry(
            uuid = "e1",
            title = "Bank",
            username = "steve",
            password = ProtectedPassword.fromText("hunter2"),
            notes = "pin 1234",
        )

        val text = entry.toString()

        assertFalse(text.contains("hunter2"))
        assertFalse(text.contains("1234"))
    }
}
