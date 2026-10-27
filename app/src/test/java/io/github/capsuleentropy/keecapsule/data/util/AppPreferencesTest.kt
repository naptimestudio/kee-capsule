package io.github.capsuleentropy.keecapsule.data.util

import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertEquals
import org.junit.Test

class AppPreferencesTest {
    @Test
    fun `every theme key round-trips`() {
        ThemeMode.entries.forEach { assertEquals(it, ThemeMode.fromKey(it.key)) }
    }

    @Test
    fun `a missing or unknown theme key gives system`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("sepia"))
    }

    @Test
    fun `theme modes map to the night modes`() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, ThemeMode.SYSTEM.nightMode)
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, ThemeMode.LIGHT.nightMode)
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, ThemeMode.DARK.nightMode)
    }

    @Test
    fun `every lock delay key round-trips`() {
        LockDelay.entries.forEach { assertEquals(it, LockDelay.fromKey(it.key)) }
    }

    @Test
    fun `a missing or unknown lock delay key gives one minute`() {
        assertEquals(LockDelay.MINUTE_1, LockDelay.fromKey(null))
        assertEquals(LockDelay.MINUTE_1, LockDelay.fromKey("never"))
    }

    @Test
    fun `lock delays last as long as their labels say`() {
        assertEquals(0L, LockDelay.IMMEDIATELY.millis)
        assertEquals(30_000L, LockDelay.SECONDS_30.millis)
        assertEquals(60_000L, LockDelay.MINUTE_1.millis)
        assertEquals(300_000L, LockDelay.MINUTES_5.millis)
    }
}
