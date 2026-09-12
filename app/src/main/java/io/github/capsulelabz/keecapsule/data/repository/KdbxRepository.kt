package io.github.capsulelabz.keecapsule.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.Arrays
import org.linguafranca.pwdb.kdbx.KdbxCreds
import org.linguafranca.pwdb.kdbx.dom.DomDatabaseWrapper

class KdbxRepository(private val context: Context) {
    /**
     * Opens and decrypts a KDBX database from a content Uri in a single stream pass.
     * Overwrites the credentials byte array after use for memory safety.
     */
    fun openDatabase(fileUri: Uri, credentialsBytes: ByteArray): DomDatabaseWrapper = try {
        val stream: InputStream =
            context.contentResolver.openInputStream(fileUri)
                ?: throw IllegalStateException("Unable to open input stream for Uri: $fileUri")

        stream.use { inputStream ->
            val creds = KdbxCreds(credentialsBytes)
            AndroidDomDatabase.load(creds, inputStream)
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to load database: ${e.message}", e)
        throw e
    } finally {
        // Overwrite sensitive credential bytes in memory
        Arrays.fill(credentialsBytes, 0.toByte())
    }

    /**
     * Convenience method for opening with a password String.
     */
    fun openDatabase(fileUri: Uri, password: String): DomDatabaseWrapper {
        val passwordBytes = password.toByteArray(Charsets.UTF_8)
        return openDatabase(fileUri, passwordBytes)
    }

    /**
     * Saves the modified database atomically to the specified content Uri.
     * First serializes in-memory; only writes to disk if serialization succeeds 100%.
     */
    fun saveDatabase(fileUri: Uri, database: DomDatabaseWrapper, credentialsBytes: ByteArray) {
        try {
            // 1. Serialize in-memory first (prevent file corruption if serialization fails)
            val byteOut = ByteArrayOutputStream()
            val creds = KdbxCreds(credentialsBytes)
            AndroidDomDatabase.save(database, creds, byteOut)
            val databaseBytes = byteOut.toByteArray()

            // 2. Only if serialized cleanly, open the file stream and write
            val stream: OutputStream =
                context.contentResolver.openOutputStream(fileUri, "wt")
                    ?: throw IllegalStateException("Unable to open output stream for Uri: $fileUri")

            stream.use { outputStream ->
                outputStream.write(databaseBytes)
                outputStream.flush()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save database: ${e.message}", e)
            throw e
        } finally {
            Arrays.fill(credentialsBytes, 0.toByte())
        }
    }

    /**
     * Convenience method for saving with a password String.
     */
    fun saveDatabase(fileUri: Uri, database: DomDatabaseWrapper, password: String) {
        val passwordBytes = password.toByteArray(Charsets.UTF_8)
        saveDatabase(fileUri, database, passwordBytes)
    }

    /**
     * Creates and initializes a new empty KDBX database and saves it to the specified Uri.
     */
    fun createDatabase(fileUri: Uri, databaseName: String, credentialsBytes: ByteArray): DomDatabaseWrapper {
        val db = DomDatabaseWrapper()
        db.name = databaseName
        db.rootGroup.name = databaseName
        saveDatabase(fileUri, db, credentialsBytes)
        return db
    }

    companion object {
        private const val TAG = "KdbxRepository"
    }
}
