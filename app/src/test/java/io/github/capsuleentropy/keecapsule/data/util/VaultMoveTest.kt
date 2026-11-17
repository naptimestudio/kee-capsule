package io.github.capsuleentropy.keecapsule.data.util

import app.keemobile.kotpass.models.Entry
import app.keemobile.kotpass.models.EntryFields
import app.keemobile.kotpass.models.Group
import app.keemobile.kotpass.models.TimeData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.util.UUID

class VaultMoveTest {

    private val times = TimeData(
        creationTime = Instant.parse("2024-01-01T00:00:00Z"),
        lastAccessTime = Instant.parse("2024-01-02T00:00:00Z"),
        lastModificationTime = Instant.parse("2024-01-03T00:00:00Z"),
        locationChanged = Instant.parse("2024-01-04T00:00:00Z"),
        expiryTime = null,
        expires = false,
        usageCount = 0,
    )

    private val now = Instant.parse("2025-06-01T12:00:00Z")

    private fun entry(times: TimeData? = this.times) =
        Entry(uuid = UUID.randomUUID(), fields = EntryFields.createDefault(), times = times)

    private fun group(name: String, entries: List<Entry> = emptyList(), groups: List<Group> = emptyList()) =
        Group(uuid = UUID.randomUUID(), name = name, entries = entries, groups = groups, times = times)

    private fun Group.find(uuid: UUID): Group? =
        if (this.uuid == uuid) this else groups.firstNotNullOfOrNull { it.find(uuid) }

    @Test
    fun `an entry moves to the end of the other group`() {
        val moved = entry()
        val existing = entry()
        val target = group("Target", entries = listOf(existing))
        val root = group("Root", entries = listOf(moved), groups = listOf(target))

        val result = VaultMove.moveEntry(root, moved.uuid, target.uuid)!!

        assertEquals(emptyList<Entry>(), result.entries)
        assertEquals(listOf(existing.uuid, moved.uuid), result.find(target.uuid)!!.entries.map { it.uuid })
    }

    @Test
    fun `an entry moves up to a parent group`() {
        val moved = entry()
        val child = group("Child", entries = listOf(moved))
        val root = group("Root", groups = listOf(child))

        val result = VaultMove.moveEntry(root, moved.uuid, root.uuid)!!

        assertEquals(listOf(moved.uuid), result.entries.map { it.uuid })
        assertEquals(emptyList<Entry>(), result.find(child.uuid)!!.entries)
    }

    @Test
    fun `a moved entry gets the time of the move as its location time`() {
        val moved = entry()
        val target = group("Target")
        val root = group("Root", entries = listOf(moved), groups = listOf(target))

        val result = VaultMove.moveEntry(root, moved.uuid, target.uuid, now)!!

        assertEquals(times.copy(locationChanged = now), result.find(target.uuid)!!.entries.single().times)
    }

    @Test
    fun `a moved entry remembers the group it came from`() {
        val moved = entry()
        val source = group("Source", entries = listOf(moved))
        val target = group("Target")
        val root = group("Root", groups = listOf(source, target))

        val result = VaultMove.moveEntry(root, moved.uuid, target.uuid, now)!!

        assertEquals(source.uuid, result.find(target.uuid)!!.entries.single().previousParentGroup)
    }

    @Test
    fun `a moved entry with no times gets them all set to the time of the move`() {
        val moved = entry(times = null)
        val target = group("Target")
        val root = group("Root", entries = listOf(moved), groups = listOf(target))

        val result = VaultMove.moveEntry(root, moved.uuid, target.uuid, now)!!

        assertEquals(TimeData.create(now), result.find(target.uuid)!!.entries.single().times)
    }

    @Test
    fun `moving an unknown entry gives nothing`() {
        val root = group("Root")

        assertNull(VaultMove.moveEntry(root, UUID.randomUUID(), root.uuid))
    }

    @Test
    fun `a group moves with its contents`() {
        val inner = entry()
        val moved = group("Moved", entries = listOf(inner))
        val target = group("Target")
        val root = group("Root", groups = listOf(moved, target))

        val result = VaultMove.moveGroup(root, moved.uuid, target.uuid)!!

        assertEquals(listOf(target.uuid), result.groups.map { it.uuid })
        assertEquals(listOf(moved.uuid), result.find(target.uuid)!!.groups.map { it.uuid })
        assertEquals(listOf(inner.uuid), result.find(moved.uuid)!!.entries.map { it.uuid })
    }

    @Test
    fun `a moved group gets the time of the move as its location time`() {
        val moved = group("Moved")
        val target = group("Target")
        val root = group("Root", groups = listOf(moved, target))

        val result = VaultMove.moveGroup(root, moved.uuid, target.uuid, now)!!

        assertEquals(times.copy(locationChanged = now), result.find(moved.uuid)!!.times)
    }

    @Test
    fun `a moved group remembers the group it came from`() {
        val moved = group("Moved")
        val source = group("Source", groups = listOf(moved))
        val target = group("Target")
        val root = group("Root", groups = listOf(source, target))

        val result = VaultMove.moveGroup(root, moved.uuid, target.uuid, now)!!

        assertEquals(source.uuid, result.find(moved.uuid)!!.previousParentGroup)
    }

    @Test
    fun `what is inside a moved group keeps its times`() {
        val inner = group("Inner", entries = listOf(entry()))
        val moved = group("Moved", entries = listOf(entry()), groups = listOf(inner))
        val target = group("Target")
        val root = group("Root", groups = listOf(moved, target))

        val result = VaultMove.moveGroup(root, moved.uuid, target.uuid, now)!!

        val movedResult = result.find(moved.uuid)!!
        assertEquals(times, movedResult.entries.single().times)
        assertEquals(times, movedResult.groups.single().times)
        assertEquals(times, movedResult.groups.single().entries.single().times)
    }

    @Test
    fun `a group cannot move into itself`() {
        val moved = group("Moved")
        val root = group("Root", groups = listOf(moved))

        assertNull(VaultMove.moveGroup(root, moved.uuid, moved.uuid))
    }

    @Test
    fun `a group cannot move into one of its own subgroups`() {
        val inner = group("Inner")
        val moved = group("Moved", groups = listOf(inner))
        val root = group("Root", groups = listOf(moved))

        assertNull(VaultMove.moveGroup(root, moved.uuid, inner.uuid))
    }

    @Test
    fun `the root group cannot be moved`() {
        val target = group("Target")
        val root = group("Root", groups = listOf(target))

        assertNull(VaultMove.moveGroup(root, root.uuid, target.uuid))
    }

    @Test
    fun `targets leave out the current parent`() {
        val child = group("Child")
        val root = group("Root", groups = listOf(child))

        val targets = VaultMove.targets(root, "Database", currentParent = root.uuid)

        assertEquals(listOf("Child"), targets.map { it.name })
    }

    @Test
    fun `targets name the root after the database`() {
        val child = group("Child")
        val root = group("Root", groups = listOf(child))

        val targets = VaultMove.targets(root, "Database", currentParent = child.uuid)

        assertEquals(listOf("Database"), targets.map { it.name })
    }

    @Test
    fun `targets for a group leave out the group and what is inside it`() {
        val inner = group("Inner")
        val moved = group("Moved", groups = listOf(inner))
        val other = group("Other")
        val root = group("Root", groups = listOf(moved, other))

        val targets = VaultMove.targets(root, "Database", currentParent = root.uuid, movingGroup = moved.uuid)

        assertEquals(listOf("Other"), targets.map { it.name })
    }

    @Test
    fun `targets are in tree order with their depth`() {
        val inner = group("Inner")
        val first = group("First", groups = listOf(inner))
        val second = group("Second")
        val root = group("Root", groups = listOf(first, second))

        val targets = VaultMove.targets(root, "Database", currentParent = UUID.randomUUID())

        assertEquals(
            listOf("Database" to 0, "First" to 1, "Inner" to 2, "Second" to 1),
            targets.map {
                it.name to
                    it.depth
            },
        )
    }
}
