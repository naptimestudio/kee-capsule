package io.github.capsulelabz.keecapsule.data.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.edit
import io.github.capsulelabz.keecapsule.data.model.RecentVault
import org.json.JSONArray
import org.json.JSONObject

object RecentVaultPreferences {
    private const val PREFS_NAME = "keecapsule_prefs"
    private const val KEY_RECENT_VAULTS_JSON = "recent_vaults_list_json"
    private const val MAX_RECENT_VAULTS = 3

    /**
     * Saves a vault to the recent list (up to 3 items, newest first).
     */
    fun saveRecentVault(context: Context, uri: Uri, name: String) {
        val uriStr = uri.toString()

        val currentList = getRecentVaults(context).toMutableList()
        // Remove duplicate if already present so it gets promoted to top
        currentList.removeAll { it.uriString == uriStr }

        // Add to top
        currentList.add(0, RecentVault(uriString = uriStr, name = name))

        // Keep maximum of 3 items
        val trimmedList = currentList.take(MAX_RECENT_VAULTS)

        // Save JSON array
        val jsonArray = JSONArray()
        for (item in trimmedList) {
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
     * Retrieves up to the last 3 recently opened vaults.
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

    fun removeRecentVault(context: Context, uriString: String) {
        val currentList = getRecentVaults(context).filterNot { it.uriString == uriString }
        val jsonArray = JSONArray()
        for (item in currentList) {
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

    fun clearRecentVaults(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            remove(KEY_RECENT_VAULTS_JSON)
        }
    }
}
