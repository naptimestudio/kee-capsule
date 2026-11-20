package io.github.capsuleentropy.keecapsule.data.util

import app.keemobile.kotpass.constants.BasicField
import app.keemobile.kotpass.cryptography.EncryptedValue
import app.keemobile.kotpass.database.Credentials
import app.keemobile.kotpass.database.KeePassDatabase
import app.keemobile.kotpass.database.modifiers.modifyContent
import app.keemobile.kotpass.models.DeletedObject
import app.keemobile.kotpass.models.Entry
import app.keemobile.kotpass.models.EntryFields
import app.keemobile.kotpass.models.EntryValue
import app.keemobile.kotpass.models.Group
import app.keemobile.kotpass.models.Meta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.util.UUID

class VaultEditTest {

    private fun entry() = Entry(uuid = UUID.randomUUID(), fields = EntryFields.createDefault())

    private fun group(entries: List<Entry> = emptyList(), groups: List<Group> = emptyList()) =
        Group(uuid = UUID.randomUUID(), name = "Group", entries = entries, groups = groups)

    private fun database(root: Group, deleted: List<DeletedObject> = emptyList()): KeePassDatabase =
        KeePassDatabase.Ver4x
            .create("Root", Meta(), Credentials.from(EncryptedValue.fromString("password")))
            .modifyContent { copy(group = root, deletedObjects = deleted) }

    @Test
    fun `an edited entry keeps its place in the group`() {
        val entries = List(3) { entry() }
        val edited = VaultEdit.modifyEntry(database(group(entries)), entries[0].uuid) {
            copy(fields = fields + (BasicField.Title() to EntryValue.Plain("Renamed")))
        }

        assertEquals(entries.map { it.uuid }, edited.content.group.entries.map { it.uuid })
    }

    @Test
    fun `deleting a group keeps the earlier deletion records`() {
        val earlier = DeletedObject(UUID.randomUUID(), Instant.parse("2024-01-01T00:00:00Z"))
        val doomed = group()

        val after = VaultEdit.removeGroup(database(group(groups = listOf(doomed)), listOf(earlier)), doomed.uuid)

        assertEquals(listOf(earlier.id, doomed.uuid), after.content.deletedObjects.map { it.id })
    }

    @Test
    fun `deleting a group records everything that was in it`() {
        val inner = entry()
        val nested = group(entries = listOf(inner))
        val doomed = group(groups = listOf(nested))

        val after = VaultEdit.removeGroup(database(group(groups = listOf(doomed))), doomed.uuid)

        val recorded = after.content.deletedObjects.map { it.id }
        assertTrue(recorded.containsAll(listOf(doomed.uuid, nested.uuid, inner.uuid)))
    }
}
