package io.github.capsulelabz.keecapsule.data.model

import android.net.Uri
import java.util.Arrays
import java.util.UUID
import org.linguafranca.pwdb.kdbx.dom.DomDatabaseWrapper

class VaultSession(
    val uri: Uri,
    val database: DomDatabaseWrapper,
    private var credentials: ByteArray,
    val customIcons: Map<UUID, ByteArray> = emptyMap()
) {
    /**
     * Returns a copy of the credentials bytes.
     */
    fun getCredentials(): ByteArray = credentials.clone()

    /**
     * Wipes credentials and resets session on lock.
     */
    fun close() {
        Arrays.fill(credentials, 0.toByte())
    }
}
