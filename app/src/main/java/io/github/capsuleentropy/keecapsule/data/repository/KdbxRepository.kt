package io.github.capsuleentropy.keecapsule.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import app.keemobile.kotpass.constants.GroupOverride
import app.keemobile.kotpass.cryptography.EncryptedValue
import app.keemobile.kotpass.database.Credentials
import app.keemobile.kotpass.database.KeePassDatabase
import app.keemobile.kotpass.database.decode
import app.keemobile.kotpass.database.encode
import app.keemobile.kotpass.database.header.DatabaseHeader
import app.keemobile.kotpass.database.header.DatabaseInnerHeader
import app.keemobile.kotpass.database.header.KdfParameters
import app.keemobile.kotpass.models.DatabaseContent
import app.keemobile.kotpass.models.Group
import app.keemobile.kotpass.models.Meta
import io.github.capsuleentropy.keecapsule.data.util.FileOverwrite
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.security.SecureRandom
import java.util.Arrays
import java.util.UUID

class KdbxRepository(private val context: Context) {
    /** Wipes [passwordBytes] once the database is open. */
    fun openDatabase(fileUri: Uri, passwordBytes: ByteArray): KeePassDatabase = try {
        val credentials = Credentials.from(EncryptedValue.fromBinary(passwordBytes))
        val stream: InputStream =
            context.contentResolver.openInputStream(fileUri)
                ?: throw IllegalStateException("Unable to open input stream for Uri: $fileUri")

        stream.use { inputStream ->
            KeePassDatabase.decode(inputStream, credentials)
        }
    } finally {
        Arrays.fill(passwordBytes, 0.toByte())
    }

    fun saveDatabase(fileUri: Uri, database: KeePassDatabase) {
        try {
            // Encoded first: opening with "wt" empties the file.
            val byteOut = ByteArrayOutputStream()
            database.encode(byteOut)

            FileOverwrite.write(byteOut.toByteArray(), previous = readOrNull(fileUri)) {
                context.contentResolver.openOutputStream(fileUri, "wt")
                    ?: throw IllegalStateException("Unable to open output stream for Uri: $fileUri")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save database: ${e.message}", e)
            throw e
        }
    }

    // Best effort: it is only used to undo a failed write.
    private fun readOrNull(fileUri: Uri): ByteArray? = try {
        context.contentResolver.openInputStream(fileUri)?.use { it.readBytes() }
    } catch (e: IOException) {
        null
    }

    /** Wipes [passwordBytes] once the database is created. */
    fun createDatabase(
        fileUri: Uri,
        databaseName: String,
        passwordBytes: ByteArray,
        memoryInMb: Int = 32,
        iterations: Int = 2,
        parallelism: Int = 2,
    ): KeePassDatabase = try {
        val credentials = Credentials.from(EncryptedValue.fromBinary(passwordBytes))
        val meta = Meta(name = databaseName)

        val random = SecureRandom()
        val defaultHeader = DatabaseHeader.Ver4x.create(random)
        val argon2Params = (defaultHeader.kdfParameters as? KdfParameters.Argon2)?.copy(
            parallelism = parallelism.toUInt(),
            memory = (memoryInMb.toULong() * 1024UL * 1024UL),
            iterations = iterations.toULong(),
        ) ?: defaultHeader.kdfParameters

        val header = defaultHeader.copy(kdfParameters = argon2Params)
        val rootGroup = Group(
            uuid = UUID.randomUUID(),
            name = databaseName,
            enableAutoType = GroupOverride.Enabled,
            enableSearching = GroupOverride.Enabled,
        )
        val db = KeePassDatabase.Ver4x(
            credentials = credentials,
            header = header,
            content = DatabaseContent(meta = meta, group = rootGroup, deletedObjects = listOf()),
            innerHeader = DatabaseInnerHeader.create(random),
        )

        saveDatabase(fileUri, db)
        db
    } finally {
        Arrays.fill(passwordBytes, 0.toByte())
    }

    companion object {
        private const val TAG = "KdbxRepository"
    }
}
