package io.github.capsuleentropy.keecapsule.ui.entry

import io.github.capsuleentropy.keecapsule.data.model.KeePassEntry
import io.github.capsuleentropy.keecapsule.data.model.ProtectedPassword
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class EntryEditorViewModelTest {

    private val entry = KeePassEntry(
        uuid = "e1",
        title = "Bank",
        username = "steve",
        password = ProtectedPassword.fromText("hunter2"),
    )

    @Test
    fun `draft toString leaves out the password`() {
        assertFalse(EntryDraft.from(entry).toString().contains("hunter2"))
    }

    @Test
    fun `editing starts with the revealed password`() {
        val editor = EntryEditorViewModel()

        editor.beginEditing(entry)

        assertEquals("hunter2", editor.draft.password)
    }

    @Test
    fun `ending edit mode clears the draft`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry)

        editor.stopEditing()

        assertEquals(EntryDraft(), editor.draft)
        assertFalse(editor.hasChanges)
    }
}
