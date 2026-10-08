package io.github.capsulelabz.keecapsule.data.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.edit
import io.github.capsulelabz.keecapsule.data.model.RecentVault
import org.json.JSONArray
import org.json.JSONObject
import java.io.FileNotFoundException

object RecentVaultPreferences {
    private const val PREFS_NAME = "keecapsule_prefs"
    private const val KEY_RECENT_VAULTS_JSON = "recent_vaults_list_json"
    internal const val MAX_RECENT_VAULTS = 5

    /**
     * Saves a vault to the known list (up to [MAX_RECENT_VAULTS] items, newest first).
     */
    @Synchronized
    fun saveRecentVault(context: Context, uri: Uri, name: String) {
        save(context, getRecentVaults(context).withVault(RecentVault(uriString = uri.toString(), name = name)))
    }

    /** Puts [vault] first, dropping any earlier entry for the same URI, and keeps at most [MAX_RECENT_VAULTS]. */
    internal fun List<RecentVault>.withVault(vault: RecentVault): List<RecentVault> =
        (listOf(vault) + filterNot { it.uriString == vault.uriString }).take(MAX_RECENT_VAULTS)

    /** Drops the entry with [uriString]; an unknown URI changes nothing. */
    internal fun List<RecentVault>.withoutVault(uriString: String): List<RecentVault> =
        filterNot { it.uriString == uriString }

    private fun save(context: Context, list: List<RecentVault>) {
        val jsonArray = JSONArray()
        for (item in list) {
            val jsonObject =
                JSONObject().apply {
                    put("uri", item.uriString)
                    put("name", item.name)
                }
            jsonArray.put(jsonObject)
        }

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_RECENT_VAULTS_JSON, jsonArray.toString())
        }
    }

    /**
     * Retrieves the known vaults, newest first.
     */
    fun getRecentVaults(context: Context): List<RecentVault> {
        val jsonString =
            context
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_RECENT_VAULTS_JSON, null) ?: return emptyList()

        val list = mutableListOf<RecentVault>()
        try {
            val jsonArray = JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val uriStr = obj.optString("uri", "")
                val name = obj.optString("name", "KeePass Vault")
                if (uriStr.isNotBlank()) {
                    list.add(RecentVault(uriString = uriStr, name = name))
                }
            }
        } catch (_: Exception) {
        }
        return list
    }

    /**
     * Resolves the actual display file name of a content URI via ContentResolver.
     */
    fun resolveFileName(context: Context, uri: Uri): String {
        if (uri.scheme == "content") {
            try {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (index != -1) {
                            val displayName = cursor.getString(index)
                            if (!displayName.isNullOrBlank()) {
                                return displayName
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "Passwords.kdbx"
    }

    /**
     * Resolves a human-readable storage location without manual hardcoded authority checks.
     */
    fun resolveLocation(uri: Uri): String {
        val segment = Uri.decode(uri.lastPathSegment ?: "")
        return when {
            segment.contains(":") -> {
                val pathAfterColon = segment.substringAfter(":")
                val folder = pathAfterColon.substringBeforeLast('/', "").ifBlank { pathAfterColon }
                if (folder.isNotBlank() && !folder.all { it.isDigit() }) folder else "Storage"
            }
            uri.path?.contains("/") == true -> {
                uri.path
                    ?.substringBeforeLast('/')
                    ?.substringAfterLast('/')
                    ?.takeIf { it.isNotBlank() } ?: "Storage"
            }
            else -> "Storage"
        }
    }

    /** Forgets a vault. The file itself is left alone. */
    @Synchronized
    fun removeRecentVault(context: Context, uriString: String) {
        save(context, getRecentVaults(context).withoutVault(uriString))
        releaseAccess(context, Uri.parse(uriString))
    }

    /** Gives back the persisted permission for [uri] so grants do not pile up toward Android's limit. */
    private fun releaseAccess(context: Context, uri: Uri) {
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.releasePersistableUriPermission(uri, flags)
        } catch (_: SecurityException) {
            // The permission was never held or is already gone.
        }
    }

    /**
     * Whether the file behind [uri] may still exist. Only a clear "not found" answers false: a
     * cloud provider that is offline or slow is kept, and unlocking reports the real error.
     * Does a query, so call it off the main thread.
     */
    fun isAvailable(context: Context, uri: Uri): Boolean {
        if (uri.scheme != "content") return true
        return try {
            context.contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { it.moveToFirst() } ?: true
        } catch (_: FileNotFoundException) {
            false
        } catch (_: Exception) {
            true
        }
    }

    /** Removes the vaults whose file is gone and returns what is left. Call off the main thread. */
    fun pruneMissing(context: Context): List<RecentVault> {
        // The slow queries run outside the lock; the list is re-read inside it, so a vault saved
        // or removed in the meantime is not overwritten.
        val missing = getRecentVaults(context)
            .filterNot { isAvailable(context, Uri.parse(it.uriString)) }
            .map { it.uriString }
            .toSet()
        return synchronized(this) {
            val current = getRecentVaults(context)
            if (missing.isEmpty()) return@synchronized current
            val kept = current.filterNot { it.uriString in missing }
            save(context, kept)
            current.filter { it.uriString in missing }.forEach { releaseAccess(context, Uri.parse(it.uriString)) }
            kept
        }
    }

    fun clearRecentVaults(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            remove(KEY_RECENT_VAULTS_JSON)
        }
    }
}
