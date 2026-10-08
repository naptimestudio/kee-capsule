package io.github.capsulelabz.keecapsule.data.util

import io.github.capsulelabz.keecapsule.data.model.RecentVault
import io.github.capsulelabz.keecapsule.data.util.RecentVaultPreferences.withVault
import io.github.capsulelabz.keecapsule.data.util.RecentVaultPreferences.withoutVault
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
}
