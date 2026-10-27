package io.github.capsuleentropy.keecapsule.data.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import io.github.capsuleentropy.keecapsule.R

/** Which colours the app uses. Stored by [key], so renaming a constant never loses a choice. */
enum class ThemeMode(val key: String, val nightMode: Int, val labelResId: Int) {
    SYSTEM("system", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, R.string.theme_system),
    LIGHT("light", AppCompatDelegate.MODE_NIGHT_NO, R.string.theme_light),
    DARK("dark", AppCompatDelegate.MODE_NIGHT_YES, R.string.theme_dark),
    ;

    companion object {
        /** The mode saved under [key]; a missing or unknown key gives [SYSTEM]. */
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

/** How long the app may stay in the background before the vault locks. Stored by [key]. */
enum class LockDelay(val key: String, val millis: Long, val labelResId: Int) {
    IMMEDIATELY("immediately", 0L, R.string.lock_immediately),
    SECONDS_30("30_seconds", 30_000L, R.string.lock_30_seconds),
    MINUTE_1("1_minute", 60_000L, R.string.lock_1_minute),
    MINUTES_5("5_minutes", 300_000L, R.string.lock_5_minutes),
    ;

    companion object {
        /** The delay saved under [key]; a missing or unknown key gives [MINUTE_1]. */
        fun fromKey(key: String?): LockDelay = entries.firstOrNull { it.key == key } ?: MINUTE_1
    }
}

/** The app's settings, kept in the same preferences file as the recent vaults. */
object AppPreferences {
    private const val PREFS_NAME = "keecapsule_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_LOCK_DELAY = "lock_delay"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun themeMode(context: Context): ThemeMode = ThemeMode.fromKey(prefs(context).getString(KEY_THEME_MODE, null))

    fun setThemeMode(context: Context, mode: ThemeMode) {
        prefs(context).edit { putString(KEY_THEME_MODE, mode.key) }
    }

    fun lockDelay(context: Context): LockDelay = LockDelay.fromKey(prefs(context).getString(KEY_LOCK_DELAY, null))

    fun setLockDelay(context: Context, delay: LockDelay) {
        prefs(context).edit { putString(KEY_LOCK_DELAY, delay.key) }
    }
}
