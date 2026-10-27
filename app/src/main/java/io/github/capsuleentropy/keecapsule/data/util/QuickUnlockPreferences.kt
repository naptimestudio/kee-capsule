package io.github.capsuleentropy.keecapsule.data.util

import android.content.Context
import androidx.core.content.edit
import io.github.capsuleentropy.keecapsule.data.repository.QuickUnlockKeystore

/**
 * Quick unlock state, kept in its own preferences file so that file alone can be left out of
 * backups. Records are keyed by the database URI.
 */
object QuickUnlockPreferences {
    private const val PREFS_NAME = "quick_unlock"
    private const val RECORD_PREFIX = "record:"
    private const val KEY_ENABLED = "enabled"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun record(context: Context, uriString: String): QuickUnlockRecord =
        QuickUnlockRecord.fromJson(prefs(context).getString(RECORD_PREFIX + uriString, null))

    @Synchronized
    fun save(context: Context, uriString: String, record: QuickUnlockRecord) {
        prefs(context).edit { putString(RECORD_PREFIX + uriString, record.toJson()) }
    }

    /** Deletes the key and the stored password of a database that is no longer known. */
    @Synchronized
    fun forget(context: Context, uriString: String) {
        QuickUnlockKeystore.deleteKey(uriString)
        prefs(context).edit { remove(RECORD_PREFIX + uriString) }
    }

    /** Switches [uriString] on in Settings; it is set up at the next password unlock. */
    @Synchronized
    fun switchOn(context: Context, uriString: String) {
        save(context, uriString, record(context, uriString).switchedOn())
    }

    /** Setting up was declined or did not finish: any new key goes, and the offer is not made again. */
    @Synchronized
    fun decline(context: Context, uriString: String) {
        QuickUnlockKeystore.deleteKey(uriString)
        save(context, uriString, record(context, uriString).declined())
    }

    /** Switches [uriString] off at once: the key and the stored password go, the switch stays off. */
    @Synchronized
    fun switchOff(context: Context, uriString: String) {
        QuickUnlockKeystore.deleteKey(uriString)
        save(context, uriString, record(context, uriString).switchedOff())
    }

    /** The key or saved password stopped working: drops them and waits for the next password. */
    @Synchronized
    fun invalidate(context: Context, uriString: String) {
        QuickUnlockKeystore.deleteKey(uriString)
        save(context, uriString, record(context, uriString).invalidated())
    }

    /** Whether quick unlock is offered and used at all. On until the user turns it off in Settings. */
    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, true)

    /**
     * Turns quick unlock on or off for the whole app. Off deletes every key and stored password and
     * switches every database off, so turning it on again starts with all of them off.
     */
    @Synchronized
    fun setEnabled(context: Context, enabled: Boolean) {
        if (!enabled) QuickUnlockKeystore.deleteAll()
        val prefs = prefs(context)
        prefs.edit {
            if (!enabled) {
                for ((key, value) in prefs.all) {
                    if (key.startsWith(RECORD_PREFIX) && value is String) {
                        putString(key, QuickUnlockRecord.fromJson(value).switchedOff().toJson())
                    }
                }
            }
            putBoolean(KEY_ENABLED, enabled)
        }
    }
}
