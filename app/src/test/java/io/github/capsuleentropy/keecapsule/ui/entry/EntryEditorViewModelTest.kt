package io.github.capsuleentropy.keecapsule.ui.entry

import io.github.capsuleentropy.keecapsule.data.model.CustomField
import io.github.capsuleentropy.keecapsule.data.model.KeePassEntry
import io.github.capsuleentropy.keecapsule.data.model.ProtectedValue
import io.github.capsuleentropy.keecapsule.data.util.IconChoice
import io.github.capsuleentropy.keecapsule.data.util.OtpEdit
import io.github.capsuleentropy.keecapsule.data.util.TotpSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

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
    fun `draft toString leaves out the one-time code key`() {
        val withOtp = entry.copy(otp = ProtectedValue.fromText("otpauth://totp/a:b?secret=JBSWY3DPEHPK3PXP"))
        val editor = EntryEditorViewModel()
        editor.beginEditing(withOtp)
        editor.setOtp(TotpSettings("MFRGGZDFMZTWQ2LK"))

        assertFalse(EntryDraft.from(withOtp).toString().contains("JBSWY3DPEHPK3PXP"))
        assertFalse(editor.draft.toString().contains("MFRGGZDFMZTWQ2LK"))
    }

    @Test
    fun `an untouched code is carried through as it was`() {
        val stored = ProtectedValue.fromText("otpauth://totp/a:b?secret=JBSWY3DPEHPK3PXP")
        val editor = EntryEditorViewModel()

        editor.beginEditing(entry.copy(otp = stored))

        assertEquals(OtpEdit.Unchanged(stored), editor.draft.otp)
    }

    @Test
    fun `setting up a code counts as a change`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry)

        editor.setOtp(TotpSettings("JBSWY3DPEHPK3PXP"))

        assertTrue(editor.hasChanges)
        assertTrue(editor.canSave)
    }

    @Test
    fun `removing a code counts as a change`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry.copy(otp = ProtectedValue.fromText("otpauth://x")))

        editor.removeOtp()

        assertEquals(OtpEdit.Removed, editor.draft.otp)
        assertTrue(editor.hasChanges)
    }

    @Test
    fun `removing a code that was only just set up is not a change`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry)
        editor.setOtp(TotpSettings("JBSWY3DPEHPK3PXP"))

        editor.removeOtp()

        assertEquals(OtpEdit.Unchanged(ProtectedValue.EMPTY), editor.draft.otp)
        assertFalse(editor.hasChanges)
    }

    @Test
    fun `removing a changed code still removes the stored one`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry.copy(otp = ProtectedValue.fromText("otpauth://totp/a:b?secret=JBSWY3DPEHPK3PXP")))
        editor.setOtp(TotpSettings("MFRGGZDFMZTWQ2LK"))

        editor.removeOtp()

        assertEquals(OtpEdit.Removed, editor.draft.otp)
    }

    @Test
    fun `setting the same code again is not a change`() {
        val stored = ProtectedValue.fromText("otpauth://totp/a:b?secret=JBSWY3DPEHPK3PXP&period=30&digits=6")
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry.copy(otp = stored))

        editor.setOtp(TotpSettings("JBSWY3DPEHPK3PXP"))

        assertEquals(OtpEdit.Unchanged(stored), editor.draft.otp)
        assertFalse(editor.hasChanges)
    }

    @Test
    fun `changing a stored code counts as a change`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry.copy(otp = ProtectedValue.fromText("otpauth://totp/a:b?secret=JBSWY3DPEHPK3PXP")))

        editor.setOtp(TotpSettings("JBSWY3DPEHPK3PXP", period = 60))

        assertEquals(OtpEdit.Set(TotpSettings("JBSWY3DPEHPK3PXP", period = 60)), editor.draft.otp)
        assertTrue(editor.hasChanges)
    }

    @Test
    fun `ending edit mode drops a code change`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry)
        editor.setOtp(TotpSettings("JBSWY3DPEHPK3PXP"))

        editor.stopEditing()

        assertEquals(OtpEdit.Unchanged(ProtectedValue.EMPTY), editor.draft.otp)
    }

    @Test
    fun `a custom field named otp disables saving`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry)
        editor.addField()
        editor.draft = editor.draft.copy(
            customFields = editor.draft.customFields.dropLast(1) +
                editor.draft.customFields.last().copy(name = "otp"),
        )

        assertFalse(editor.canSave)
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

    @Test
    fun `choosing another icon marks the draft as edited`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry)
        val stored = UUID.randomUUID()

        editor.setIcon(IconChoice.Existing(stored), mapOf(stored to byteArrayOf(1, 2, 3)))

        assertTrue(editor.hasChanges)
    }

    @Test
    fun `choosing the icon the entry already has is no change`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry.copy(customIcon = byteArrayOf(1, 2, 3)))
        val stored = UUID.randomUUID()

        editor.setIcon(IconChoice.Existing(stored), mapOf(stored to byteArrayOf(1, 2, 3)))

        assertFalse(editor.hasChanges)
    }

    @Test
    fun `choosing the default for an entry without a custom icon is no change`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry)

        editor.setIcon(IconChoice.Default, emptyMap())

        assertFalse(editor.hasChanges)
    }

    @Test
    fun `a new draft keeps the icon unchanged`() {
        val editor = EntryEditorViewModel()
        editor.beginEditing(entry)

        assertEquals(IconChoice.Unchanged, editor.draft.icon)
    }

    @Test
    fun `draft toString leaves out the image bytes`() {
        val text = EntryDraft(icon = IconChoice.New(byteArrayOf(7, 8, 9))).toString()

        assertFalse(text.contains("[B"))
        assertFalse(text.contains("7, 8, 9"))
        assertFalse(text.contains("070809"))
        assertFalse(text.contains("BwgJ"))
    }
}
