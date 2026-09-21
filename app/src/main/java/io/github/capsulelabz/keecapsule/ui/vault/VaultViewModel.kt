package io.github.capsulelabz.keecapsule.ui.vault

import android.content.Context
import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.keemobile.kotpass.constants.BasicField
import app.keemobile.kotpass.cryptography.EncryptedValue
import app.keemobile.kotpass.database.getGroupBy
import app.keemobile.kotpass.database.modifiers.modifyContent
import app.keemobile.kotpass.database.modifiers.modifyEntry
import app.keemobile.kotpass.database.modifiers.modifyGroup
import app.keemobile.kotpass.database.modifiers.removeEntry
import app.keemobile.kotpass.database.modifiers.removeGroup
import app.keemobile.kotpass.models.Entry
import app.keemobile.kotpass.models.EntryFields
import app.keemobile.kotpass.models.EntryValue
import app.keemobile.kotpass.models.Group
import io.github.capsulelabz.keecapsule.data.model.KeePassEntry
import io.github.capsulelabz.keecapsule.data.model.KeePassGroup
import io.github.capsulelabz.keecapsule.data.model.VaultSession
import io.github.capsulelabz.keecapsule.data.repository.KdbxRepository
import io.github.capsulelabz.keecapsule.data.util.KdbxIconHelper
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class VaultViewModel : ViewModel() {
    private var session: VaultSession? = null
    private val navigationHistory = mutableListOf<String>() // Stack of Group UUIDs

    private val _currentGroup = MutableLiveData<KeePassGroup?>()
    val currentGroup: LiveData<KeePassGroup?> get() = _currentGroup

    private val _canGoBack = MutableLiveData(false)
    val canGoBack: LiveData<Boolean> get() = _canGoBack

    private val _selectedEntry = MutableLiveData<KeePassEntry?>()
    val selectedEntry: LiveData<KeePassEntry?> get() = _selectedEntry

    private val _isSaving = MutableLiveData(false)
    val isSaving: LiveData<Boolean> get() = _isSaving

    private val _statusMessage = MutableLiveData<String?>()
    val statusMessage: LiveData<String?> get() = _statusMessage

    /**
     * Unlocks the KDBX database, initializes the session, and prepares UI models.
     */
    fun unlock(context: Context, uri: Uri, passwordBytes: ByteArray, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val repository = KdbxRepository(context)
                val database = repository.openDatabase(uri, passwordBytes)

                val customIcons = KdbxIconHelper.getCustomIcons(database)
                session =
                    VaultSession(
                        uri = uri,
                        database = database,
                        customIcons = customIcons
                    )

                navigationHistory.clear()
                val rootGroupModel = mapGroup(database.content.group, customIcons)

                // Save to recent vaults using actual file name
                val fileName =
                    io.github.capsulelabz.keecapsule.data.util.RecentVaultPreferences
                        .resolveFileName(context, uri)
                io.github.capsulelabz.keecapsule.data.util.RecentVaultPreferences
                    .saveRecentVault(context, uri, fileName)

                withContext(Dispatchers.Main) {
                    _canGoBack.value = false
                    _currentGroup.value = rootGroupModel
                    onSuccess()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError(e.message ?: "Failed to unlock vault")
                }
            }
        }
    }

    /**
     * Creates a new KDBX database at the specified Uri, initializes session, and saves to recent.
     */
    fun createVault(
        context: Context,
        uri: Uri,
        databaseName: String,
        passwordBytes: ByteArray,
        memoryInMb: Int = 32,
        iterations: Int = 2,
        parallelism: Int = 2,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val repository = KdbxRepository(context)
                val database = repository.createDatabase(
                    fileUri = uri,
                    databaseName = databaseName,
                    passwordBytes = passwordBytes,
                    memoryInMb = memoryInMb,
                    iterations = iterations,
                    parallelism = parallelism
                )

                session =
                    VaultSession(
                        uri = uri,
                        database = database,
                        customIcons = emptyMap()
                    )

                navigationHistory.clear()
                val rootGroupModel = mapGroup(database.content.group, emptyMap())

                val fileName =
                    io.github.capsulelabz.keecapsule.data.util.RecentVaultPreferences
                        .resolveFileName(context, uri)
                io.github.capsulelabz.keecapsule.data.util.RecentVaultPreferences
                    .saveRecentVault(context, uri, fileName)

                withContext(Dispatchers.Main) {
                    _canGoBack.value = false
                    _currentGroup.value = rootGroupModel
                    onSuccess()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError(e.message ?: "Failed to create vault")
                }
            }
        }
    }

    fun navigateToGroup(group: KeePassGroup) {
        _currentGroup.value?.let { navigationHistory.add(it.uuid) }
        _canGoBack.value = true
        _currentGroup.value = group
    }

    fun selectEntry(entry: KeePassEntry?) {
        _selectedEntry.value = entry
    }

    fun goBack(): Boolean {
        if (navigationHistory.isNotEmpty()) {
            val previousUuid = navigationHistory.removeAt(navigationHistory.size - 1)
            val currentSession = session ?: return false
            val customIcons = currentSession.customIcons

            val foundGroup = currentSession.database.getGroupBy { uuid.toString() == previousUuid }
            if (foundGroup != null) {
                _currentGroup.value = mapGroup(foundGroup, customIcons)
                _canGoBack.value = navigationHistory.isNotEmpty()
                return true
            }
        }
        return false
    }

    /**
     * Updates an existing entry's properties (or creates a new one if uuid is null/empty) and saves to disk.
     */
    fun saveEntry(
        context: Context,
        uuidString: String?,
        newTitle: String,
        newUsername: String,
        newPassword: String,
        newUrl: String,
        newNotes: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val currentSession = session ?: return
        val currentGroupUuidStr = _currentGroup.value?.uuid ?: return

        _isSaving.value = true
        viewModelScope.launch(Dispatchers.IO) {
            var success = false
            try {
                val groupUuid = UUID.fromString(currentGroupUuidStr)
                val entryUuid = if (uuidString.isNullOrEmpty()) UUID.randomUUID() else UUID.fromString(uuidString)

                val updatedDatabase = if (uuidString.isNullOrEmpty()) {
                    // Create new entry in current group
                    val newEntry = Entry(
                        uuid = entryUuid,
                        fields = EntryFields.createDefault() + listOf(
                            BasicField.Title() to EntryValue.Plain(newTitle),
                            BasicField.UserName() to EntryValue.Plain(newUsername),
                            BasicField.Password() to EntryValue.Encrypted(EncryptedValue.fromString(newPassword)),
                            BasicField.Url() to EntryValue.Plain(newUrl),
                            BasicField.Notes() to EntryValue.Plain(newNotes)
                        )
                    )
                    currentSession.database.modifyGroup(groupUuid) {
                        copy(entries = entries + newEntry)
                    }
                } else {
                    // Update existing entry
                    currentSession.database.modifyEntry(entryUuid) {
                        copy(
                            fields = fields + listOf(
                                BasicField.Title() to EntryValue.Plain(newTitle),
                                BasicField.UserName() to EntryValue.Plain(newUsername),
                                BasicField.Password() to EntryValue.Encrypted(EncryptedValue.fromString(newPassword)),
                                BasicField.Url() to EntryValue.Plain(newUrl),
                                BasicField.Notes() to EntryValue.Plain(newNotes)
                            )
                        )
                    }
                }

                // Save to file
                val repository = KdbxRepository(context)
                repository.saveDatabase(currentSession.uri, updatedDatabase)
                currentSession.database = updatedDatabase

                refreshCurrentView()
                success = true
                withContext(Dispatchers.Main) {
                    val savedEntry = updatedDatabase.getGroupBy { uuid == groupUuid }
                        ?.entries?.find { it.uuid == entryUuid }
                    _selectedEntry.value =
                        KeePassEntry(
                            uuid = entryUuid.toString(),
                            title = newTitle,
                            username = newUsername,
                            password = newPassword,
                            url = newUrl,
                            notes = newNotes,
                            iconIndex = savedEntry?.icon?.ordinal ?: 0
                        )
                    _statusMessage.value = if (uuidString.isNullOrEmpty()) "Entry created successfully" else "Entry saved successfully"
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _statusMessage.value = "Failed to save entry: ${e.message}"
                }
            } finally {
                withContext(Dispatchers.Main) {
                    _isSaving.value = false
                    onComplete(success)
                }
            }
        }
    }

    /**
     * Updates an existing entry's properties and saves to disk.
     */
    fun updateEntry(
        context: Context,
        uuidString: String,
        newTitle: String,
        newUsername: String,
        newPassword: String,
        newUrl: String,
        newNotes: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        saveEntry(context, uuidString, newTitle, newUsername, newPassword, newUrl, newNotes, onComplete)
    }

    /**
     * Adds a new entry to the currently viewed group and saves to disk.
     */
    fun addEntry(context: Context, title: String, onComplete: (Boolean) -> Unit = {}) {
        saveEntry(context, null, title, "", "", "", "", onComplete)
    }

    /**
     * Adds a new child group to the currently viewed group and saves to disk.
     */
    fun addGroup(context: Context, name: String, onComplete: (Boolean) -> Unit = {}) {
        val currentSession = session ?: return
        val currentGroupUuidStr = _currentGroup.value?.uuid ?: return

        _isSaving.value = true
        viewModelScope.launch(Dispatchers.IO) {
            var success = false
            try {
                val parentGroupUuid = UUID.fromString(currentGroupUuidStr)
                val newGroup = Group(
                    uuid = UUID.randomUUID(),
                    name = name
                )

                val updatedDatabase = currentSession.database.modifyGroup(parentGroupUuid) {
                    copy(groups = groups + newGroup)
                }

                val repository = KdbxRepository(context)
                repository.saveDatabase(currentSession.uri, updatedDatabase)
                currentSession.database = updatedDatabase

                refreshCurrentView()
                success = true
                withContext(Dispatchers.Main) {
                    _statusMessage.value = "Group '$name' created"
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _statusMessage.value = "Failed to add group: ${e.message}"
                }
            } finally {
                withContext(Dispatchers.Main) {
                    _isSaving.value = false
                    onComplete(success)
                }
            }
        }
    }

    /**
     * Renames the current group (or root group/database name) and saves to disk.
     */
    fun renameCurrentGroup(context: Context, newName: String, onComplete: (Boolean) -> Unit = {}) {
        val currentSession = session ?: return
        val currentGroupUuidStr = _currentGroup.value?.uuid ?: return

        _isSaving.value = true
        viewModelScope.launch(Dispatchers.IO) {
            var success = false
            try {
                val groupUuid = UUID.fromString(currentGroupUuidStr)
                var updatedDatabase = currentSession.database.modifyGroup(groupUuid) {
                    copy(name = newName)
                }

                // If renaming the root group, update the database name property too
                if (groupUuid == currentSession.database.content.group.uuid) {
                    updatedDatabase = updatedDatabase.modifyContent {
                        copy(meta = meta.copy(name = newName))
                    }
                }

                val repository = KdbxRepository(context)
                repository.saveDatabase(currentSession.uri, updatedDatabase)
                currentSession.database = updatedDatabase

                refreshCurrentView()
                success = true
                withContext(Dispatchers.Main) {
                    _statusMessage.value = "Renamed to '$newName'"
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _statusMessage.value = "Failed to rename: ${e.message}"
                }
            } finally {
                withContext(Dispatchers.Main) {
                    _isSaving.value = false
                    onComplete(success)
                }
            }
        }
    }

    /**
     * Deletes an entry from its parent group and saves to disk.
     */
    fun deleteEntry(context: Context, uuidString: String, onComplete: (Boolean) -> Unit = {}) {
        val currentSession = session ?: return
        _isSaving.value = true
        viewModelScope.launch(Dispatchers.IO) {
            var success = false
            try {
                val entryUuid = UUID.fromString(uuidString)
                val updatedDatabase = currentSession.database.removeEntry(entryUuid)

                val repository = KdbxRepository(context)
                repository.saveDatabase(currentSession.uri, updatedDatabase)
                currentSession.database = updatedDatabase

                refreshCurrentView()
                success = true
                withContext(Dispatchers.Main) {
                    _statusMessage.value = "Entry deleted"
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _statusMessage.value = "Failed to delete entry: ${e.message}"
                }
            } finally {
                withContext(Dispatchers.Main) {
                    _isSaving.value = false
                    onComplete(success)
                }
            }
        }
    }

    /**
     * Deletes a group and all of its contents from its parent group and saves to disk.
     */
    fun deleteGroup(context: Context, uuidString: String, onComplete: (Boolean) -> Unit = {}) {
        val currentSession = session ?: return
        _isSaving.value = true
        viewModelScope.launch(Dispatchers.IO) {
            var success = false
            try {
                val groupUuid = UUID.fromString(uuidString)
                if (groupUuid == currentSession.database.content.group.uuid) {
                    throw IllegalArgumentException("Cannot delete root group")
                }

                val updatedDatabase = currentSession.database.removeGroup(groupUuid)

                val repository = KdbxRepository(context)
                repository.saveDatabase(currentSession.uri, updatedDatabase)
                currentSession.database = updatedDatabase

                refreshCurrentView()
                success = true
                withContext(Dispatchers.Main) {
                    _statusMessage.value = "Group deleted"
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _statusMessage.value = "Failed to delete group: ${e.message}"
                }
            } finally {
                withContext(Dispatchers.Main) {
                    _isSaving.value = false
                    onComplete(success)
                }
            }
        }
    }

    private fun refreshCurrentView() {
        val currentSession = session ?: return
        val currentUuid = _currentGroup.value?.uuid ?: return
        val currentGroupNode =
            currentSession.database.getGroupBy { uuid.toString() == currentUuid }
                ?: currentSession.database.content.group

        val mapped = mapGroup(currentGroupNode, currentSession.customIcons)
        _currentGroup.postValue(mapped)
    }

    fun lockVault() {
        session?.close()
        session = null
        navigationHistory.clear()
        _currentGroup.value = null
        _selectedEntry.value = null
        _canGoBack.value = false
    }

    override fun onCleared() {
        super.onCleared()
        session?.close()
    }

    // --- Helpers using concrete Kotpass Group & Entry ---

    private fun mapGroup(group: Group, customIcons: Map<UUID, ByteArray>): KeePassGroup {
        val groupCustomIcon = KdbxIconHelper.getGroupIconUuid(group)?.let { customIcons[it] }
        return KeePassGroup(
            uuid = group.uuid.toString(),
            name = group.name.ifEmpty { "Unnamed Group" },
            iconIndex = group.icon.ordinal,
            customIcon = groupCustomIcon,
            entries =
            group.entries.map { entry ->
                KeePassEntry(
                    uuid = entry.uuid.toString(),
                    title = entry.fields.title?.content?.ifEmpty { "Untitled" } ?: "Untitled",
                    username = entry.fields.userName?.content ?: "",
                    password = entry.fields.password?.content ?: "",
                    url = entry.fields.url?.content ?: "",
                    notes = entry.fields.notes?.content ?: "",
                    lastModified = entry.times?.lastModificationTime?.toEpochMilli() ?: 0L,
                    iconIndex = entry.icon.ordinal,
                    customIcon = KdbxIconHelper.getEntryIconUuid(entry)?.let { customIcons[it] }
                )
            },
            subGroups = group.groups.map { subGroup ->
                val subGroupCustomIcon = KdbxIconHelper.getGroupIconUuid(subGroup)?.let { customIcons[it] }
                KeePassGroup(
                    uuid = subGroup.uuid.toString(),
                    name = subGroup.name.ifEmpty { "Unnamed Group" },
                    iconIndex = subGroup.icon.ordinal,
                    customIcon = subGroupCustomIcon,
                    entries = emptyList(),
                    subGroups = emptyList()
                )
            }
        )
    }
}

