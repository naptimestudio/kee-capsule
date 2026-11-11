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
            password = ProtectedValue.fromText("hunter2"),
            notes = "pin 1234",
        )

        val text = entry.toString()

        assertFalse(text.contains("hunter2"))
        assertFalse(text.contains("1234"))
    }

    @Test
    fun `toString leaves out custom field values`() {
        val entry = KeePassEntry(
            uuid = "e1",
            title = "Bank",
            username = "steve",
            customFields = listOf(
                CustomField("PIN", ProtectedValue.fromText("4821")),
                CustomField("Account", ProtectedValue.fromText("98765", protected = false)),
            ),
        )

        val text = entry.toString()

        assertFalse(text.contains("4821"))
        assertFalse(text.contains("98765"))
        assertFalse(entry.customFields.toString().contains("4821"))
        assertFalse(entry.customFields.toString().contains("98765"))
    }
}
