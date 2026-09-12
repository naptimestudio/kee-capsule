package io.github.capsulelabz.keecapsule.ui.vault

import android.content.Context
import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.capsulelabz.keecapsule.data.model.KeePassEntry
import io.github.capsulelabz.keecapsule.data.model.KeePassGroup
import io.github.capsulelabz.keecapsule.data.model.VaultSession
import io.github.capsulelabz.keecapsule.data.repository.KdbxRepository
import io.github.capsulelabz.keecapsule.data.util.KdbxIconHelper
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.linguafranca.pwdb.kdbx.dom.DomEntryWrapper
import org.linguafranca.pwdb.kdbx.dom.DomGroupWrapper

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
    fun unlock(context: Context, uri: Uri, password: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val repository = KdbxRepository(context)
                val passwordBytes = password.toByteArray(Charsets.UTF_8)
                val database = repository.openDatabase(uri, passwordBytes.clone())

                val customIcons = KdbxIconHelper.getCustomIcons(database)
                session =
                    VaultSession(
                        uri = uri,
                        database = database,
                        credentials = passwordBytes,
                        customIcons = customIcons
                    )

                navigationHistory.clear()
                val rootGroupModel = mapGroup(database.rootGroup, customIcons)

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
    fun createVault(context: Context, uri: Uri, databaseName: String, password: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val repository = KdbxRepository(context)
                val passwordBytes = password.toByteArray(Charsets.UTF_8)
                val database = repository.createDatabase(uri, databaseName, passwordBytes.clone())

                session =
                    VaultSession(
                        uri = uri,
                        database = database,
                        credentials = passwordBytes,
                        customIcons = emptyMap()
                    )

                navigationHistory.clear()
                val rootGroupModel = mapGroup(database.rootGroup, emptyMap())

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
            val currentRoot = session?.database?.rootGroup ?: return false
            val customIcons = session?.customIcons ?: emptyMap()

            val foundGroup = findGroupInTree(currentRoot, previousUuid)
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
        val currentGroupUuid = _currentGroup.value?.uuid ?: return

        _isSaving.value = true
        viewModelScope.launch(Dispatchers.IO) {
            var success = false
            try {
                val entry: DomEntryWrapper
                if (uuidString.isNullOrEmpty()) {
                    // Create new entry in current group
                    val group =
                        findGroupInTree(currentSession.database.rootGroup, currentGroupUuid)
                            ?: throw IllegalArgumentException("Target group not found")
                    entry = currentSession.database.newEntry(newTitle)
                    group.addEntry(entry)
                } else {
                    // Update existing entry
                    val entryUuid = UUID.fromString(uuidString)
                    entry = findEntryByUuid(currentSession.database.rootGroup, entryUuid)
                        ?: throw IllegalArgumentException("Entry not found")
                    entry.title = newTitle
                }

                entry.username = newUsername
                entry.password = newPassword
                entry.url = newUrl
                entry.notes = newNotes

                // Save to file
                val repository = KdbxRepository(context)
                repository.saveDatabase(currentSession.uri, currentSession.database, currentSession.getCredentials())

                refreshCurrentView()
                success = true
                withContext(Dispatchers.Main) {
                    _selectedEntry.value =
                        KeePassEntry(
                            uuid = entry.uuid.toString(),
                            title = newTitle,
                            username = newUsername,
                            password = newPassword,
                            url = newUrl,
                            notes = newNotes,
                            iconIndex = entry.icon.index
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
        val currentGroupUuid = _currentGroup.value?.uuid ?: return

        _isSaving.value = true
        viewModelScope.launch(Dispatchers.IO) {
            var success = false
            try {
                val parentGroup =
                    findGroupInTree(currentSession.database.rootGroup, currentGroupUuid)
                        ?: throw IllegalArgumentException("Parent group not found")

                val newGroup: DomGroupWrapper = currentSession.database.newGroup(name)
                parentGroup.addGroup(newGroup)

                val repository = KdbxRepository(context)
                repository.saveDatabase(currentSession.uri, currentSession.database, currentSession.getCredentials())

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
        val currentGroupUuid = _currentGroup.value?.uuid ?: return

        _isSaving.value = true
        viewModelScope.launch(Dispatchers.IO) {
            var success = false
            try {
                val group =
                    findGroupInTree(currentSession.database.rootGroup, currentGroupUuid)
                        ?: throw IllegalArgumentException("Group not found")

                group.name = newName

                // If renaming the root group, update the database name property too
                if (group.isRootGroup) {
                    currentSession.database.name = newName
                }

                val repository = KdbxRepository(context)
                repository.saveDatabase(currentSession.uri, currentSession.database, currentSession.getCredentials())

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
                val entry =
                    findEntryByUuid(currentSession.database.rootGroup, entryUuid)
                        ?: throw IllegalArgumentException("Entry not found")

                val parent = entry.parent
                parent?.removeEntry(entry)

                val repository = KdbxRepository(context)
                repository.saveDatabase(currentSession.uri, currentSession.database, currentSession.getCredentials())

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
                val group =
                    findGroupInTree(currentSession.database.rootGroup, uuidString)
                        ?: throw IllegalArgumentException("Group not found")

                if (group.isRootGroup) {
                    throw IllegalArgumentException("Cannot delete root group")
                }

                val parent = group.parent
                parent?.removeGroup(group)

                val repository = KdbxRepository(context)
                repository.saveDatabase(currentSession.uri, currentSession.database, currentSession.getCredentials())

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
            findGroupInTree(currentSession.database.rootGroup, currentUuid)
                ?: currentSession.database.rootGroup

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

    // --- Helpers using concrete DomGroupWrapper & DomEntryWrapper ---

    private fun mapGroup(domGroup: DomGroupWrapper, customIcons: Map<UUID, ByteArray>): KeePassGroup {
        val groupCustomIcon = KdbxIconHelper.getGroupIconUuid(domGroup)?.let { customIcons[it] }
        return KeePassGroup(
            uuid = domGroup.uuid.toString(),
            name = domGroup.name ?: "Unnamed Group",
            iconIndex = domGroup.icon.index,
            customIcon = groupCustomIcon,
            entries =
            domGroup.entries.map { domEntry ->
                KeePassEntry(
                    uuid = domEntry.uuid.toString(),
                    title = domEntry.title ?: "Untitled",
                    username = domEntry.username ?: "",
                    password = domEntry.password ?: "",
                    url = domEntry.url ?: "",
                    notes = domEntry.notes ?: "",
                    iconIndex = domEntry.icon.index,
                    customIcon = KdbxIconHelper.getEntryIconUuid(domEntry)?.let { customIcons[it] }
                )
            },
            subGroups = domGroup.groups.map { subGroup -> mapGroup(subGroup, customIcons) }
        )
    }

    private fun findGroupInTree(root: DomGroupWrapper, targetUuid: String): DomGroupWrapper? {
        if (root.uuid.toString() == targetUuid) return root
        for (subGroup in root.groups) {
            val found = findGroupInTree(subGroup, targetUuid)
            if (found != null) return found
        }
        return null
    }

    private fun findEntryByUuid(root: DomGroupWrapper, targetUuid: UUID): DomEntryWrapper? {
        for (entry in root.entries) {
            if (entry.uuid == targetUuid) return entry
        }
        for (subGroup in root.groups) {
            val found = findEntryByUuid(subGroup, targetUuid)
            if (found != null) return found
        }
        return null
    }
}
