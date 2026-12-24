package io.github.naptimestudio.keecapsule.data.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import io.github.naptimestudio.keecapsule.R

enum class ThemeMode(val key: String, val nightMode: Int, val labelResId: Int) {
    SYSTEM("system", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, R.string.theme_system),
    LIGHT("light", AppCompatDelegate.MODE_NIGHT_NO, R.string.theme_light),
    DARK("dark", AppCompatDelegate.MODE_NIGHT_YES, R.string.theme_dark),
    ;

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class LockDelay(val key: String, val millis: Long, val labelResId: Int) {
    IMMEDIATELY("immediately", 0L, R.string.lock_immediately),
    SECONDS_30("30_seconds", 30_000L, R.string.lock_30_seconds),
    MINUTE_1("1_minute", 60_000L, R.string.lock_1_minute),
    MINUTES_5("5_minutes", 300_000L, R.string.lock_5_minutes),
    ;

    companion object {
        fun fromKey(key: String?): LockDelay = entries.firstOrNull { it.key == key } ?: MINUTE_1
    }
}

/** The app's settings, kept in the same preferences file as the recent vaults. */
object AppPreferences {
    private const val PREFS_NAME = "keecapsule_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_LOCK_DELAY = "lock_delay"

    private const val KEY_SHUFFLE_PIN_PAD = "shuffle_pin_pad"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun themeMode(context: Context): ThemeMode = ThemeMode.fromKey(prefs(context).getString(KEY_THEME_MODE, null))

    fun setThemeMode(context: Context, mode: ThemeMode) {
        prefs(context).edit { putString(KEY_THEME_MODE, mode.key) }
    }

    fun lockDelay(context: Context): LockDelay = LockDelay.fromKey(prefs(context).getString(KEY_LOCK_DELAY, null))

    fun setLockDelay(context: Context, delay: LockDelay) {
        prefs(context).edit { putString(KEY_LOCK_DELAY, delay.key) }
    }

    fun shufflePinPad(context: Context): Boolean = prefs(context).getBoolean(KEY_SHUFFLE_PIN_PAD, false)

    fun setShufflePinPad(context: Context, shuffle: Boolean) {
        prefs(context).edit { putBoolean(KEY_SHUFFLE_PIN_PAD, shuffle) }
    }
}
