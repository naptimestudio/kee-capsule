package io.github.capsuleentropy.keecapsule.data.util

import app.keemobile.kotpass.cryptography.EncryptedValue
import app.keemobile.kotpass.models.Entry
import app.keemobile.kotpass.models.EntryFields
import app.keemobile.kotpass.models.EntryValue
import io.github.capsuleentropy.keecapsule.data.model.CustomField
import io.github.capsuleentropy.keecapsule.data.model.ProtectedValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class CustomFieldsTest {

    private fun plain(text: String) = EntryValue.Plain(text)

    private fun encrypted(text: String) = EntryValue.Encrypted(EncryptedValue.fromString(text))

    private fun fieldsOf(vararg pairs: Pair<String, EntryValue>) = EntryFields.of(*pairs)

    private fun write(
        existing: EntryFields? = null,
        title: String = "Bank",
        username: String = "steve",
        password: String = "hunter2",
        url: String = "https://bank.example",
        notes: String = "a note",
        custom: List<CustomField> = emptyList(),
    ) = CustomFields.write(existing, title, username, ProtectedValue.fromText(password), url, notes, custom)

    // Reading

    @Test
    fun `reading leaves out the standard fields`() {
        val fields = fieldsOf(
            "Title" to plain("Bank"),
            "UserName" to plain("steve"),
            "Password" to encrypted("hunter2"),
            "URL" to plain("https://bank.example"),
            "Notes" to plain("a note"),
            "PIN" to encrypted("4821"),
        )

        assertEquals(listOf("PIN"), CustomFields.read(fields).map { it.name })
    }

    @Test
    fun `reading keeps the file's order`() {
        val fields = fieldsOf(
            "Title" to plain("Bank"),
            "Zebra" to plain("1"),
            "Apple" to plain("2"),
            "Mango" to plain("3"),
        )

        assertEquals(listOf("Zebra", "Apple", "Mango"), CustomFields.read(fields).map { it.name })
    }

    @Test
    fun `reading keeps each field's protection`() {
        val fields = fieldsOf(
            "PIN" to encrypted("4821"),
            "Account" to plain("98765"),
        )

        val read = CustomFields.read(fields)

        assertTrue(read[0].value.isProtected)
        assertEquals("4821", read[0].value.reveal())
        assertFalse(read[1].value.isProtected)
        assertEquals("98765", read[1].value.reveal())
    }

    // Saving

    @Test
    fun `a protected field is saved encrypted`() {
        val saved = write(custom = listOf(CustomField("PIN", ProtectedValue.fromText("4821"))))

        assertTrue(saved["PIN"] is EntryValue.Encrypted)
        assertEquals("4821", saved["PIN"]?.content)
    }

    @Test
    fun `an unprotected field is saved plain`() {
        val saved = write(custom = listOf(CustomField("Account", ProtectedValue.fromText("98765", protected = false))))

        assertTrue(saved["Account"] is EntryValue.Plain)
        assertEquals("98765", saved["Account"]?.content)
    }

    @Test
    fun `a deleted field is gone after saving`() {
        val existing = fieldsOf("Title" to plain("Bank"), "PIN" to encrypted("4821"), "Account" to plain("1"))

        val saved =
            write(existing = existing, custom = listOf(CustomField("Account", ProtectedValue.fromText("1", false))))

        assertNull(saved["PIN"])
        assertEquals(listOf("Account"), CustomFields.read(saved).map { it.name })
    }

    @Test
    fun `a renamed field leaves no field under the old name`() {
        val existing = fieldsOf("Title" to plain("Bank"), "PIN" to encrypted("4821"))

        val saved = write(existing = existing, custom = listOf(CustomField("Code", ProtectedValue.fromText("4821"))))

        assertNull(saved["PIN"])
        assertEquals("4821", saved["Code"]?.content)
    }

    @Test
    fun `saved fields keep their order`() {
        val saved = write(
            custom = listOf("Zebra", "Apple", "Mango").map { CustomField(it, ProtectedValue.fromText("x")) },
        )

        assertEquals(listOf("Zebra", "Apple", "Mango"), CustomFields.read(saved).map { it.name })
    }

    @Test
    fun `a protected title stays protected`() {
        val saved = write(existing = fieldsOf("Title" to encrypted("Old")), title = "New")

        assertTrue(saved["Title"] is EntryValue.Encrypted)
        assertEquals("New", saved["Title"]?.content)
    }

    @Test
    fun `a protected username stays protected`() {
        val saved = write(existing = fieldsOf("UserName" to encrypted("old")), username = "new")

        assertTrue(saved["UserName"] is EntryValue.Encrypted)
    }

    @Test
    fun `a protected website stays protected`() {
        val saved = write(existing = fieldsOf("URL" to encrypted("old")), url = "new")

        assertTrue(saved["URL"] is EntryValue.Encrypted)
    }

    @Test
    fun `protected notes stay protected`() {
        val saved = write(existing = fieldsOf("Notes" to encrypted("old")), notes = "new")

        assertTrue(saved["Notes"] is EntryValue.Encrypted)
    }

    @Test
    fun `unprotected standard fields stay plain`() {
        val existing = fieldsOf(
            "Title" to plain("a"),
            "UserName" to plain("b"),
            "URL" to plain("c"),
            "Notes" to plain("d"),
        )

        val saved = write(existing = existing)

        listOf("Title", "UserName", "URL", "Notes").forEach { assertTrue(saved[it] is EntryValue.Plain) }
    }

    @Test
    fun `a new entry saves the standard fields plain`() {
        val saved = write(existing = null)

        listOf("Title", "UserName", "URL", "Notes").forEach { assertTrue(saved[it] is EntryValue.Plain) }
    }

    @Test
    fun `the password is always saved encrypted`() {
        val plainPassword = fieldsOf("Password" to plain("old"))

        assertTrue(write(existing = plainPassword)["Password"] is EntryValue.Encrypted)
        assertTrue(write(existing = null)["Password"] is EntryValue.Encrypted)
    }

    @Test
    fun `saving keeps the attachments`() {
        val entry = Entry(uuid = UUID.randomUUID(), fields = fieldsOf("Title" to plain("Bank")))

        val saved = entry.copy(fields = write(existing = entry.fields))

        assertEquals(entry.binaries, saved.binaries)
        assertEquals(entry.uuid, saved.uuid)
        assertEquals(entry.icon, saved.icon)
    }

    // Name checks

    @Test
    fun `a blank name is an error`() {
        assertEquals(listOf(NameError.Blank, NameError.Blank), CustomFields.nameErrors(listOf("", "   ")))
    }

    @Test
    fun `a duplicate name is an error on every field that has it`() {
        assertEquals(
            listOf(NameError.Duplicate, null, NameError.Duplicate),
            CustomFields.nameErrors(listOf("PIN", "Answer", "PIN")),
        )
    }

    @Test
    fun `names that differ only in the spaces around them are duplicates`() {
        assertEquals(listOf(NameError.Duplicate, NameError.Duplicate), CustomFields.nameErrors(listOf("PIN", " PIN ")))
    }

    @Test
    fun `a standard name is an error`() {
        val errors = CustomFields.nameErrors(listOf("Title", "UserName", "Password", "URL", "Notes"))

        assertTrue(errors.all { it == NameError.Standard })
    }

    @Test
    fun `names that differ only in case are allowed`() {
        assertEquals(listOf(null, null, null), CustomFields.nameErrors(listOf("pin", "PIN", "password")))
    }
}
