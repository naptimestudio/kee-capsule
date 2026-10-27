package io.github.capsuleentropy.keecapsule.data.util

import io.github.capsuleentropy.keecapsule.data.model.RecentVault
import io.github.capsuleentropy.keecapsule.data.util.RecentVaultPreferences.droppedBy
import io.github.capsuleentropy.keecapsule.data.util.RecentVaultPreferences.withVault
import io.github.capsuleentropy.keecapsule.data.util.RecentVaultPreferences.withoutVault
import org.junit.Assert.assertEquals
import org.junit.Test

class RecentVaultPreferencesTest {
    private fun vault(n: Int) = RecentVault(uriString = "content://db/$n", name = "db$n.kdbx")

    @Test
    fun withVault_putsNewestFirst() {
        val result = listOf(vault(1), vault(2)).withVault(vault(3))
        assertEquals(listOf(vault(3), vault(1), vault(2)), result)
    }

    @Test
    fun withVault_movesDuplicateToTop() {
        val result = listOf(vault(1), vault(2), vault(3)).withVault(vault(3))
        assertEquals(listOf(vault(3), vault(1), vault(2)), result)
    }

    @Test
    fun withVault_keepsNoMoreThanTheCap() {
        val full = (1..RecentVaultPreferences.MAX_RECENT_VAULTS).map { vault(it) }
        val result = full.withVault(vault(99))
        assertEquals(RecentVaultPreferences.MAX_RECENT_VAULTS, result.size)
        assertEquals(vault(99), result.first())
    }

    @Test
    fun withoutVault_removesOnlyTheMatchingUri() {
        val result = listOf(vault(1), vault(2)).withoutVault(vault(1).uriString)
        assertEquals(listOf(vault(2)), result)
    }

    @Test
    fun withoutVault_ignoresUnknownUri() {
        val list = listOf(vault(1), vault(2))
        assertEquals(list, list.withoutVault("content://db/other"))
    }

    @Test
    fun `the database pushed off a full list is reported so its quick unlock can be forgotten`() {
        val full = (1..RecentVaultPreferences.MAX_RECENT_VAULTS).map { vault(it) }
        val dropped = full.droppedBy(full.withVault(vault(99)))
        assertEquals(listOf(vault(RecentVaultPreferences.MAX_RECENT_VAULTS)), dropped)
    }

    @Test
    fun `nothing is reported when a known database moves to the top`() {
        val list = listOf(vault(1), vault(2))
        assertEquals(emptyList<RecentVault>(), list.droppedBy(list.withVault(vault(2))))
    }
}
