package io.github.capsuleentropy.keecapsule.data.model

import android.net.Uri
import app.keemobile.kotpass.database.Credentials
import app.keemobile.kotpass.database.KeePassDatabase
import java.util.UUID

class VaultSession(val uri: Uri, var database: KeePassDatabase, var customIcons: Map<UUID, ByteArray> = emptyMap()) {
    fun getCredentials(): Credentials = database.credentials

    /**
     * Called on lock. Wipes nothing: kotpass keeps the credentials and protected fields obfuscated
     * with EncryptedValue in memory.
     */
    fun close() = Unit
}
