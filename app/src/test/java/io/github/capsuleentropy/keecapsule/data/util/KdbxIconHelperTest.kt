package io.github.capsuleentropy.keecapsule.data.util

import app.keemobile.kotpass.constants.BasicField
import app.keemobile.kotpass.constants.PredefinedIcon
import app.keemobile.kotpass.cryptography.EncryptedValue
import app.keemobile.kotpass.database.Credentials
import app.keemobile.kotpass.database.KeePassDatabase
import app.keemobile.kotpass.database.getGroupBy
import app.keemobile.kotpass.database.modifiers.modifyParentGroup
import app.keemobile.kotpass.models.Entry
import app.keemobile.kotpass.models.EntryFields
import app.keemobile.kotpass.models.EntryValue
import app.keemobile.kotpass.models.Group
import app.keemobile.kotpass.models.Meta
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import java.util.UUID

class KdbxIconHelperTest {

    private val image = byteArrayOf(1, 2, 3)
    private val other = byteArrayOf(4, 5, 6)

    private fun database(): KeePassDatabase = KeePassDatabase.Ver4x
        .create("Root", Meta(), Credentials.from(EncryptedValue.fromString("password")))

    private fun KeePassDatabase.with(group: Group): KeePassDatabase = modifyParentGroup {
        copy(groups = groups + group)
    }

    private fun KeePassDatabase.group(id: UUID): Group = requireNotNull(getGroupBy { uuid == id })

    @Test
    fun `adding an image stores it in the custom icons`() {
        val (id, updated) = KdbxIconHelper.addCustomIcon(database(), image)

        assertArrayEquals(image, KdbxIconHelper.getCustomIcons(updated)[id])
    }

    @Test
    fun `adding the same image twice reuses its icon`() {
        val (first, once) = KdbxIconHelper.addCustomIcon(database(), image)
        val (second, twice) = KdbxIconHelper.addCustomIcon(once, image)

        assertEquals(first, second)
        assertEquals(1, KdbxIconHelper.getCustomIcons(twice).size)
    }

    @Test
    fun `adding a different image keeps the earlier icon`() {
        val (first, once) = KdbxIconHelper.addCustomIcon(database(), image)
        val (second, twice) = KdbxIconHelper.addCustomIcon(once, other)

        assertEquals(setOf(first, second), KdbxIconHelper.getCustomIcons(twice).keys)
    }

    @Test
    fun `setting an entry icon keeps its fields`() {
        val fields = EntryFields.createDefault() + (BasicField.Title() to EntryValue.Plain("Mail"))
        val entry = Entry(uuid = UUID.randomUUID(), fields = fields)
        val icon = UUID.randomUUID()

        val updated = KdbxIconHelper.setEntryIcon(entry, icon)

        assertEquals(icon, updated.customIconUuid)
        assertEquals(entry.fields, updated.fields)
        assertEquals(entry.uuid, updated.uuid)
    }

    @Test
    fun `choosing the default clears the custom icon`() {
        val entry =
            Entry(uuid = UUID.randomUUID(), fields = EntryFields.createDefault(), customIconUuid = UUID.randomUUID())

        assertNull(KdbxIconHelper.setEntryIcon(entry, null).customIconUuid)
    }

    @Test
    fun `setting a group icon changes only that group`() {
        val group = Group(uuid = UUID.randomUUID(), name = "Work")
        val icon = UUID.randomUUID()

        val updated = KdbxIconHelper.setGroupIcon(group, icon)

        assertEquals(icon, updated.customIconUuid)
        assertEquals("Work", updated.name)
        assertEquals(group.uuid, updated.uuid)
    }

    @Test
    fun `choosing the default puts the entry's standard icon back to the key`() {
        val entry = Entry(
            uuid = UUID.randomUUID(),
            fields = EntryFields.createDefault(),
            icon = PredefinedIcon.World,
            customIconUuid = UUID.randomUUID(),
        )

        assertEquals(PredefinedIcon.Key, KdbxIconHelper.setEntryIcon(entry, null).icon)
    }

    @Test
    fun `setting a custom icon keeps the entry's standard icon`() {
        val entry = Entry(uuid = UUID.randomUUID(), fields = EntryFields.createDefault(), icon = PredefinedIcon.World)

        assertEquals(PredefinedIcon.World, KdbxIconHelper.setEntryIcon(entry, UUID.randomUUID()).icon)
    }

    @Test
    fun `choosing the default puts the group's standard icon back to the folder`() {
        val group = Group(uuid = UUID.randomUUID(), name = "Work", icon = PredefinedIcon.World)

        assertEquals(PredefinedIcon.Folder, KdbxIconHelper.setGroupIcon(group, null).icon)
    }

    @Test
    fun `an unchanged choice resolves to nothing to set`() {
        assertNull(KdbxIconHelper.resolve(database(), IconChoice.Unchanged))
    }

    @Test
    fun `a new image choice stores the image and returns its icon`() {
        val icon = requireNotNull(KdbxIconHelper.resolve(database(), IconChoice.New(image)))

        assertArrayEquals(image, KdbxIconHelper.getCustomIcons(icon.database)[icon.uuid])
    }

    @Test
    fun `the default choice resolves to no icon`() {
        assertNull(requireNotNull(KdbxIconHelper.resolve(database(), IconChoice.Default)).uuid)
    }

    @Test
    fun `changing a group to a new image stores it and sets it`() {
        val group = Group(uuid = UUID.randomUUID(), name = "Work")

        val updated = KdbxIconHelper.changeGroupIcon(database().with(group), group.uuid, IconChoice.New(image))

        val id = updated.group(group.uuid).customIconUuid
        assertArrayEquals(image, KdbxIconHelper.getCustomIcons(updated)[id])
    }

    @Test
    fun `changing the root folder's icon sets it on the root`() {
        val (id, db) = KdbxIconHelper.addCustomIcon(database(), image)

        val updated = KdbxIconHelper.changeGroupIcon(db, db.content.group.uuid, IconChoice.Existing(id))

        assertEquals(id, updated.content.group.customIconUuid)
    }

    @Test
    fun `choosing the icon a group has leaves the database as it was`() {
        val (id, withIcon) = KdbxIconHelper.addCustomIcon(database(), image)
        val group = Group(uuid = UUID.randomUUID(), name = "Work", customIconUuid = id)
        val db = withIcon.with(group)

        assertSame(db, KdbxIconHelper.changeGroupIcon(db, group.uuid, IconChoice.Existing(id)))
    }

    @Test
    fun `picking the image a group already shows leaves the database as it was`() {
        val (id, withIcon) = KdbxIconHelper.addCustomIcon(database(), image)
        val group = Group(uuid = UUID.randomUUID(), name = "Work", customIconUuid = id)
        val db = withIcon.with(group)

        assertSame(db, KdbxIconHelper.changeGroupIcon(db, group.uuid, IconChoice.New(image.copyOf())))
    }

    @Test
    fun `choosing the default for a group that has it leaves the database as it was`() {
        val group = Group(uuid = UUID.randomUUID(), name = "Work")
        val db = database().with(group)

        assertSame(db, KdbxIconHelper.changeGroupIcon(db, group.uuid, IconChoice.Default))
    }

    @Test
    fun `choosing the default for a group with a standard icon resets it`() {
        val group = Group(uuid = UUID.randomUUID(), name = "Work", icon = PredefinedIcon.World)

        val updated = KdbxIconHelper.changeGroupIcon(database().with(group), group.uuid, IconChoice.Default)

        assertEquals(PredefinedIcon.Folder, updated.group(group.uuid).icon)
    }
}
