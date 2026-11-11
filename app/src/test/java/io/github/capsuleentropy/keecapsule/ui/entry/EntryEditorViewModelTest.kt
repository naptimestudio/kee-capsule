package io.github.capsuleentropy.keecapsule.ui.entry

import io.github.capsuleentropy.keecapsule.data.model.CustomField
import io.github.capsuleentropy.keecapsule.data.model.KeePassEntry
import io.github.capsuleentropy.keecapsule.data.model.ProtectedValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EntryEditorViewModelTest {

    private val entry = KeePassEntry(
        uuid = "e1",
        title = "Bank",
        username = "steve",
        password = ProtectedValue.fromText("hunter2"),
        customFields = listOf(
            CustomField("PIN", ProtectedValue.fromText("4821")),
            CustomField("Account", ProtectedValue.fromText("98765", protected = false)),
        ),
    )

    @Test
    fun `draft toString leaves out the password`() {
        assertFalse(EntryDraft.from(entry).toString().contains("hunter2"))
    }

    @Test
    fun `draft toString leaves out custom field values`() {
        val text = EntryDraft.from(entry).toString()

        assertFalse(text.contains("4821"))
        assertFalse(text.contains("98765"))
    }

    @Test
    fun `editing starts with the revealed password`() {
        val editor = EntryEditorViewModel()

        editor.beginEditing(entry)

        assertEquals("hunter2", editor.draft.password)
    }

    @Test
    fun `editing starts with the custom fields and their protection`() {
        val editor = EntryEditorViewModel()

        editor.beginEditing(entry)

        assertEquals(listOf("PIN", "Account"), editor.draft.customFields.map { it.name })
        assertEquals(listOf("4821", "98765"), editor.draft.customFields.map { it.value })
        assertEquals(listOf(true, false), editor.draft.customFields.map { it.isProtected })
    }

    @Test
    fun `an added field is protected`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry)

        editor.addField()

        val added = editor.draft.customFields.last()
        assertTrue(added.isProtected)
        assertEquals("", added.name)
        assertEquals("", added.value)
    }

    @Test
    fun `added fields get different ids`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry)

        editor.addField()
        editor.addField()

        val ids = editor.draft.customFields.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `a field name error disables saving`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry)
        editor.draft = editor.draft.copy(title = "Bank 2")
        assertTrue(editor.canSave)

        editor.addField()

        // The new field has no name yet.
        assertFalse(editor.canSave)
    }

    @Test
    fun `a standard field name disables saving`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry)
        editor.addField()
        val added = editor.draft.customFields.last()

        editor.draft = editor.draft.copy(
            customFields = editor.draft.customFields.map { if (it.id == added.id) it.copy(name = "Password") else it },
        )

        assertFalse(editor.canSave)
    }

    @Test
    fun `a named field can be saved`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry)
        editor.addField()
        val added = editor.draft.customFields.last()

        editor.draft = editor.draft.copy(
            customFields = editor.draft.customFields.map { if (it.id == added.id) it.copy(name = "Answer") else it },
        )

        assertTrue(editor.canSave)
    }

    @Test
    fun `ending edit mode clears the draft`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry)

        editor.stopEditing()

        assertEquals(EntryDraft(), editor.draft)
        assertFalse(editor.hasChanges)
    }

    @Test
    fun `ending edit mode clears the custom fields`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry)

        editor.stopEditing()

        assertTrue(editor.draft.customFields.isEmpty())
    }

    @Test
    fun `the section starts collapsed`() {
        assertFalse(EntryEditorViewModel().advancedExpanded)
    }

    @Test
    fun `ending edit mode keeps the section expanded`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry)
        editor.advancedExpanded = true

        editor.stopEditing()

        assertTrue(editor.advancedExpanded)
    }
}
