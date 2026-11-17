package io.github.capsuleentropy.keecapsule.data.util

import app.keemobile.kotpass.models.Entry
import app.keemobile.kotpass.models.EntryFields
import app.keemobile.kotpass.models.Group
import app.keemobile.kotpass.models.TimeData
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.util.UUID

class VaultOrderTest {

    private val times = TimeData(
        creationTime = Instant.parse("2024-01-01T00:00:00Z"),
        lastAccessTime = Instant.parse("2024-01-02T00:00:00Z"),
        lastModificationTime = Instant.parse("2024-01-03T00:00:00Z"),
        locationChanged = Instant.parse("2024-01-04T00:00:00Z"),
        expiryTime = null,
        expires = false,
        usageCount = 0,
    )

    private fun entry() = Entry(uuid = UUID.randomUUID(), fields = EntryFields.createDefault(), times = times)

    private fun group(entries: List<Entry> = emptyList(), groups: List<Group> = emptyList()) =
        Group(uuid = UUID.randomUUID(), name = "Group", entries = entries, groups = groups, times = times)

    @Test
    fun `moving an item down puts it after its new neighbour`() {
        assertEquals(listOf("b", "a", "c"), VaultOrder.move(listOf("a", "b", "c"), from = 0, to = 1))
    }

    @Test
    fun `moving an item up puts it before its new neighbour`() {
        assertEquals(listOf("c", "a", "b"), VaultOrder.move(listOf("a", "b", "c"), from = 2, to = 0))
    }

    @Test
    fun `moving an item to its own place changes nothing`() {
        assertEquals(listOf("a", "b", "c"), VaultOrder.move(listOf("a", "b", "c"), from = 1, to = 1))
    }

    @Test
    fun `moving outside the list changes nothing`() {
        assertEquals(listOf("a", "b"), VaultOrder.move(listOf("a", "b"), from = 0, to = 2))
    }

    @Test
    fun `applying an order rearranges subgroups and entries`() {
        val (e1, e2) = listOf(entry(), entry())
        val (g1, g2) = listOf(group(), group())

        val ordered = VaultOrder.applyOrder(
            group(listOf(e1, e2), listOf(g1, g2)),
            listOf(g2.uuid, g1.uuid),
            listOf(e2.uuid, e1.uuid),
        )

        assertEquals(listOf(g2.uuid, g1.uuid), ordered.groups.map { it.uuid })
        assertEquals(listOf(e2.uuid, e1.uuid), ordered.entries.map { it.uuid })
    }

    @Test
    fun `applying an order leaves the times untouched`() {
        val (e1, e2) = listOf(entry(), entry())
        val parent = group(listOf(e1, e2))

        val ordered = VaultOrder.applyOrder(parent, emptyList(), listOf(e2.uuid, e1.uuid))

        assertEquals(parent.times, ordered.times)
        assertEquals(times, ordered.entries.first().times)
    }

    @Test
    fun `a child missing from the order stays at the end`() {
        val (e1, e2, e3) = listOf(entry(), entry(), entry())

        val ordered = VaultOrder.applyOrder(group(listOf(e1, e2, e3)), emptyList(), listOf(e3.uuid))

        assertEquals(listOf(e3.uuid, e1.uuid, e2.uuid), ordered.entries.map { it.uuid })
    }

    @Test
    fun `an unknown uuid in the order is ignored`() {
        val (e1, e2) = listOf(entry(), entry())

        val ordered = VaultOrder.applyOrder(
            group(listOf(e1, e2)),
            emptyList(),
            listOf(UUID.randomUUID(), e2.uuid, e1.uuid),
        )

        assertEquals(listOf(e2.uuid, e1.uuid), ordered.entries.map { it.uuid })
    }
}
