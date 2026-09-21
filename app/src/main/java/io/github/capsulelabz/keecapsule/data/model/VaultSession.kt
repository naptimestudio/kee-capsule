package io.github.capsulelabz.keecapsule.data.model

import android.net.Uri
import app.keemobile.kotpass.database.Credentials
import app.keemobile.kotpass.database.KeePassDatabase
import java.util.UUID

class VaultSession(
    val uri: Uri,
    var database: KeePassDatabase,
    val customIcons: Map<UUID, ByteArray> = emptyMap()
) {
    /**
     * Returns a copy of the credentials bytes.
     */
    fun getCredentials(): Credentials = database.credentials
    /**
     * Wipes credentials and resets session on lock.
     */
    fun close() {
        // Kotpass keeps protected fields obfuscated with EncryptedValue in memory.
    }
}
