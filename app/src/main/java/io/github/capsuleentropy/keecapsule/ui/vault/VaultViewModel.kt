package io.github.capsuleentropy.keecapsule.ui.vault

import android.content.Context
import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.keemobile.kotpass.database.KeePassDatabase
import app.keemobile.kotpass.database.getGroupBy
import app.keemobile.kotpass.database.modifiers.modifyContent
import app.keemobile.kotpass.database.modifiers.modifyEntry
import app.keemobile.kotpass.database.modifiers.modifyGroup
import app.keemobile.kotpass.database.modifiers.removeEntry
import app.keemobile.kotpass.database.modifiers.removeGroup
import app.keemobile.kotpass.errors.CryptoError
import app.keemobile.kotpass.models.Entry
import app.keemobile.kotpass.models.Group
import io.github.capsuleentropy.keecapsule.data.model.CustomField
import io.github.capsuleentropy.keecapsule.data.model.KeePassEntry
import io.github.capsuleentropy.keecapsule.data.model.KeePassGroup
import io.github.capsuleentropy.keecapsule.data.model.ProtectedValue
import io.github.capsuleentropy.keecapsule.data.model.SearchResultItem
import io.github.capsuleentropy.keecapsule.data.model.VaultSession
import io.github.capsuleentropy.keecapsule.data.repository.KdbxRepository
import io.github.capsuleentropy.keecapsule.data.util.AutoLock
import io.github.capsuleentropy.keecapsule.data.util.CustomFields
import io.github.capsuleentropy.keecapsule.data.util.KdbxIconHelper
import io.github.capsuleentropy.keecapsule.data.util.LockDelay
import io.github.capsuleentropy.keecapsule.data.util.OtpEdit
import io.github.capsuleentropy.keecapsule.data.util.VaultSearch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * How Home's unlock or create is going. It lives in [VaultViewModel] rather than in Home, so it
 * carries on through a rotation and still reaches the Home screen that replaces the old one.
 */
sealed interface VaultOpening {
    data object Idle : VaultOpening
    data object Working : VaultOpening
    data object Opened : VaultOpening
    data class Failed(val message: String) : VaultOpening

    /** The password saved for quick unlock no longer opens [uriString], for instance after it was changed. */
    data class QuickUnlockRejected(val uriString: String) : VaultOpening
}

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

    private val _opening = MutableLiveData<VaultOpening>(VaultOpening.Idle)

    /** Home's unlock or create, from the start until Home has acted on how it ended. */
    val opening: LiveData<VaultOpening> get() = _opening

    private val _statusMessage = MutableLiveData<String?>()
    val statusMessage: LiveData<String?> get() = _statusMessage

    /** True while a database is open; false before unlocking and after [lockVault]. */
    val isUnlocked: Boolean get() = session != null

    private val _searchResults = MutableLiveData<List<SearchResultItem>?>(null)

    /** Whole-vault search results, or null when no search is active. */
    val searchResults: LiveData<List<SearchResultItem>?> get() = _searchResults
    private var searchJob: Job? = null

    private var autoLockJob: Job? = null

    // When the app left the screen; null while it is on screen.
    private var backgroundedAt: Long? = null

    // The "Lock after" choice in force since the app left the screen.
    private var lockDelayMs = LockDelay.MINUTE_1.millis

    // A lock that fired during a save and waits for the file to be written. Locking mid-save
    // would let the save's refresh put the vault back on screen after the lock.
    private var lockPending = false

    private val _locked = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /**
     * Fires on every lock, also while the app is in the background, when LiveData observers are
     * paused and a screen cannot be closed yet.
     */
    val locked: SharedFlow<Unit> get() = _locked

    private val _searchQuery = MutableLiveData("")

    /**
     * The search field's text. Kept here, beside the results it produced, so the two come back
     * together when the vault screen is left and returned to.
     */
    val searchQuery: LiveData<String> get() = _searchQuery

    /**
     * Toolbar title for [group]. At the root this is the database name from the file's
     * metadata, because some apps (KeePassXC, for one) name the root group literally "Root".
     */
    fun titleFor(group: KeePassGroup): String {
        val content = session?.database?.content ?: return group.name
        val isRoot = group.uuid == content.group.uuid.toString()
        return if (isRoot) content.meta.name.ifBlank { group.name } else group.name
    }

    /**
     * Searches the whole vault, not just the open group. A blank query ends the search.
     * Each call cancels the previous one, so results from an older, slower query never
     * overwrite newer ones.
     */
    fun search(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        val currentSession = session
        if (currentSession == null || query.isBlank()) {
            _searchResults.value = null
            return
        }

        val content = currentSession.database.content
        val customIcons = currentSession.customIcons
        val recycleBin = content.meta.recycleBinUuid.takeIf { content.meta.recycleBinEnabled }
        val rootTitle = content.meta.name.ifBlank { content.group.name }

        searchJob = viewModelScope.launch {
            val results = withContext(Dispatchers.Default) {
                VaultSearch.search(content.group, query, recycleBin).map { hit ->
                    val path = pathLabel(hit.path, rootTitle)
                    val group = hit.group
                    if (group != null) {
                        SearchResultItem(mapShallowGroup(group, customIcons), group.uuid.toString(), path)
                    } else {
                        SearchResultItem(mapEntry(hit.entry!!, customIcons), hit.parentUuid.toString(), path)
                    }
                }
            }
            _searchResults.value = results
        }
    }

    fun clearSearch() {
        _searchQuery.value = ""
        searchJob?.cancel()
        _searchResults.value = null
    }

    /**
     * Opens the group with [groupUuid] from anywhere in the tree. The Back history is rebuilt
     * from the group's ancestors, so Back goes to its real parent rather than to the group the
     * user searched from.
     */
    fun revealGroup(groupUuid: String) {
        val currentSession = session ?: return
        val path = findPath(currentSession.database.content.group, groupUuid) ?: return
        navigationHistory.clear()
        navigationHistory.addAll(path.dropLast(1).map { it.uuid.toString() })
        _currentGroup.value = mapGroup(path.last(), currentSession.customIcons)
        _canGoBack.value = navigationHistory.isNotEmpty()
    }

    /**
     * Where new items will be created: the open group's path, e.g. "Personal › Email", with
     * the root shown by the database name to match the vault title.
     */
    fun currentLocationLabel(): String {
        val content = session?.database?.content ?: return ""
        val currentUuid = _currentGroup.value?.uuid ?: return ""
        val path = findPath(content.group, currentUuid) ?: return ""
        return pathLabel(path, content.meta.name.ifBlank { content.group.name })
    }

    /** Joins group names with " › ", naming the root [rootTitle]. */
    private fun pathLabel(path: List<Group>, rootTitle: String): String =
        path.mapIndexed { index, group -> if (index == 0) rootTitle else group.name }.joinToString(" › ")

    /** Groups from [root] down to and including the one with [targetUuid], or null if absent. */
    private fun findPath(root: Group, targetUuid: String): List<Group>? {
        if (root.uuid.toString() == targetUuid) return listOf(root)
        for (child in root.groups) {
            findPath(child, targetUuid)?.let { return listOf(root) + it }
        }
        return null
    }

    // A copy of the password just typed, held only until quick unlock has encrypted it or the
    // user declined; the database keeps just a hash. Wiped by [takeEnrolmentPassword] (by the
    // caller), [discardEnrolmentPassword], on lock and when the view model is cleared.
    private var enrolmentPassword: ByteArray? = null

    /** The URI of the open database, or null when none is open. */
    val unlockedUriString: String? get() = session?.uri?.toString()

    /** True while a typed password waits to be encrypted for quick unlock. */
    val hasEnrolmentPassword: Boolean get() = enrolmentPassword != null

    /** Hands over the waiting password; the caller wipes it. Null when there is none. */
    fun takeEnrolmentPassword(): ByteArray? = enrolmentPassword.also { enrolmentPassword = null }

    fun discardEnrolmentPassword() {
        enrolmentPassword?.fill(0)
        enrolmentPassword = null
    }

    /**
     * Unlocks the KDBX database, initializes the session, and prepares UI models. How it goes is
     * reported through [opening].
     *
     * @param viaQuickUnlock The bytes came from quick unlock, so a wrong password is reported as
     *  [VaultOpening.QuickUnlockRejected].
     * @param keepForEnrolment Keep a copy of the password for [takeEnrolmentPassword] if the
     *  unlock works, because quick unlock is about to be set up.
     */
    fun unlock(
        context: Context,
        uri: Uri,
        passwordBytes: ByteArray,
        viaQuickUnlock: Boolean = false,
        keepForEnrolment: Boolean = false,
    ) {
        _opening.value = VaultOpening.Working
        discardEnrolmentPassword()
        val copy = if (keepForEnrolment) passwordBytes.copyOf() else null
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val repository = KdbxRepository(context)
                val database = repository.openDatabase(uri, passwordBytes)

                val customIcons = KdbxIconHelper.getCustomIcons(database)
                session =
                    VaultSession(
                        uri = uri,
                        database = database,
                        customIcons = customIcons,
                    )

                navigationHistory.clear()
                val rootGroupModel = mapGroup(database.content.group, customIcons)

                // Save to recent vaults using actual file name
                val fileName =
                    io.github.capsuleentropy.keecapsule.data.util.RecentVaultPreferences
                        .resolveFileName(context, uri)
                io.github.capsuleentropy.keecapsule.data.util.RecentVaultPreferences
                    .saveRecentVault(context, uri, fileName)

                withContext(Dispatchers.Main) {
                    enrolmentPassword = copy
                    _canGoBack.value = false
                    _currentGroup.value = rootGroupModel
                    _opening.value = VaultOpening.Opened
                    // Opened while the app is in the background: the clock is already running.
                    if (backgroundedAt != null) startAutoLockTimer()
                }
            } catch (e: Exception) {
                copy?.fill(0)
                withContext(Dispatchers.Main) {
                    _opening.value = if (viaQuickUnlock && e is CryptoError.InvalidKey) {
                        VaultOpening.QuickUnlockRejected(uri.toString())
                    } else {
                        VaultOpening.Failed(e.message ?: "Failed to unlock vault")
                    }
                }
            }
        }
    }

    /** Called by Home once it has moved on to the vault or shown the error. */
    fun acknowledgeOpening() {
        _opening.value = VaultOpening.Idle
    }

    /**
     * Creates a new KDBX database at the specified Uri, initializes session, and saves to recent.
     * How it goes is reported through [opening].
     */
    fun createVault(
        context: Context,
        uri: Uri,
        databaseName: String,
        passwordBytes: ByteArray,
        memoryInMb: Int = 32,
        iterations: Int = 2,
        parallelism: Int = 2,
    ) {
        _opening.value = VaultOpening.Working
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val repository = KdbxRepository(context)
                val database = repository.createDatabase(
                    fileUri = uri,
                    databaseName = databaseName,
                    passwordBytes = passwordBytes,
                    memoryInMb = memoryInMb,
                    iterations = iterations,
                    parallelism = parallelism,
                )

                session =
                    VaultSession(
                        uri = uri,
                        database = database,
                        customIcons = emptyMap(),
                    )

                navigationHistory.clear()
                val rootGroupModel = mapGroup(database.content.group, emptyMap())

                val fileName =
                    io.github.capsuleentropy.keecapsule.data.util.RecentVaultPreferences
                        .resolveFileName(context, uri)
                io.github.capsuleentropy.keecapsule.data.util.RecentVaultPreferences
                    .saveRecentVault(context, uri, fileName)

                withContext(Dispatchers.Main) {
                    _canGoBack.value = false
                    _currentGroup.value = rootGroupModel
                    _opening.value = VaultOpening.Opened
                    // Opened while the app is in the background: the clock is already running.
                    if (backgroundedAt != null) startAutoLockTimer()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _opening.value = VaultOpening.Failed(e.message ?: "Failed to create vault")
                }
            }
        }
    }

    fun navigateToGroup(group: KeePassGroup) {
        val currentSession = session ?: return
        // The list's group rows are shallow (no entries or subgroups loaded), so the group has
        // to be loaded in full from the database before it is shown.
        val node = currentSession.database.getGroupBy { uuid.toString() == group.uuid } ?: return
        _currentGroup.value?.let { navigationHistory.add(it.uuid) }
        _canGoBack.value = true
        _currentGroup.value = mapGroup(node, currentSession.customIcons)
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
     * [newCustomFields] replaces all of the entry's custom fields, so it has no default: an empty
     * list deletes them. [newOtp] decides the one-time code the same way, so it has no default either.
     */
    fun saveEntry(
        context: Context,
        uuidString: String?,
        newTitle: String,
        newUsername: String,
        newPassword: String,
        newUrl: String,
        newNotes: String,
        newCustomFields: List<CustomField>,
        newOtp: OtpEdit,
        onComplete: (Boolean) -> Unit = {},
    ) {
        val currentSession = session ?: return
        val currentGroupUuidStr = _currentGroup.value?.uuid ?: return

        _isSaving.value = true
        viewModelScope.launch(Dispatchers.IO) {
            var success = false
            try {
                val groupUuid = UUID.fromString(currentGroupUuidStr)
                val entryUuid = if (uuidString.isNullOrEmpty()) UUID.randomUUID() else UUID.fromString(uuidString)
                val protectedPassword = ProtectedValue.fromText(newPassword)

                val updatedDatabase = if (uuidString.isNullOrEmpty()) {
                    // Create new entry in current group
                    val newEntry = Entry(
                        uuid = entryUuid,
                        fields = CustomFields.write(
                            existing = null,
                            title = newTitle,
                            username = newUsername,
                            password = protectedPassword,
                            url = newUrl,
                            notes = newNotes,
                            custom = newCustomFields,
                            otp = newOtp,
                        ),
                    )
                    currentSession.database.modifyGroup(groupUuid) {
                        copy(entries = entries + newEntry)
                    }
                } else {
                    // Update existing entry. Only the fields change: attachments, the icon and the
                    // rest stay. Fields deleted or renamed in the app are gone from the file.
                    currentSession.database.modifyEntry(entryUuid) {
                        copy(
                            fields = CustomFields.write(
                                existing = fields,
                                title = newTitle,
                                username = newUsername,
                                password = protectedPassword,
                                url = newUrl,
                                notes = newNotes,
                                custom = newCustomFields,
                                otp = newOtp,
                            ),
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
                    // Locked while the file was written: nothing may bring the entry back.
                    if (session !== currentSession) return@withContext
                    val savedEntry = updatedDatabase.getGroupBy { uuid == groupUuid }
                        ?.entries?.find { it.uuid == entryUuid }
                    // Mapped like the list does, so the entry keeps its custom icon.
                    _selectedEntry.value =
                        savedEntry?.let { mapEntry(it, currentSession.customIcons) }
                            ?: KeePassEntry(
                                uuid = entryUuid.toString(),
                                title = newTitle,
                                username = newUsername,
                                password = protectedPassword,
                                url = newUrl,
                                notes = newNotes,
                                customFields = newCustomFields,
                                otp = CustomFields.otpValue(newOtp, newTitle, newUsername) ?: ProtectedValue.EMPTY,
                            )
                    _statusMessage.value =
                        if (uuidString.isNullOrEmpty()) "Entry created successfully" else "Entry saved successfully"
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _statusMessage.value = "Failed to save entry: ${e.message}"
                }
            } finally {
                withContext(Dispatchers.Main) {
                    endSave(success, onComplete)
                }
            }
        }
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
                    name = name,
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
                    endSave(success, onComplete)
                }
            }
        }
    }

    /** Renames the open group. At the root this renames only the root folder, never the database. */
    fun renameCurrentGroup(context: Context, newName: String, onComplete: (Boolean) -> Unit = {}) {
        val currentGroupUuidStr = _currentGroup.value?.uuid ?: return
        val groupUuid = UUID.fromString(currentGroupUuidStr)
        commitRename(context, newName, onComplete) { database ->
            database.modifyGroup(groupUuid) { copy(name = newName) }
        }
    }

    /**
     * Renames the database itself (the name stored in the file's metadata, shown as the root
     * title). The root folder keeps its own name, so the two can differ, as they do in files
     * from KeePassXC, whose root folder is called "Root".
     */
    fun renameDatabase(context: Context, newName: String, onComplete: (Boolean) -> Unit = {}) {
        commitRename(context, newName, onComplete) { database ->
            database.modifyContent { copy(meta = meta.copy(name = newName)) }
        }
    }

    /** Applies [change], saves the file, and refreshes the open group. Shared by both renames. */
    private fun commitRename(
        context: Context,
        newName: String,
        onComplete: (Boolean) -> Unit,
        change: (KeePassDatabase) -> KeePassDatabase,
    ) {
        val currentSession = session ?: return

        _isSaving.value = true
        viewModelScope.launch(Dispatchers.IO) {
            var success = false
            try {
                val updatedDatabase = change(currentSession.database)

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
                    endSave(success, onComplete)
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
                    endSave(success, onComplete)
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
                    endSave(success, onComplete)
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

    /** Ends a save: re-enables saving, reports the result, then applies a lock that waited for it. */
    private fun endSave(success: Boolean, onComplete: (Boolean) -> Unit) {
        _isSaving.value = false
        onComplete(success)
        if (lockPending) lockVault()
    }

    /**
     * The app left the screen. Locks after [delayMs] (the "Lock after" setting) unless it returns
     * first. [now] is a reading of a monotonic clock that keeps counting while the device sleeps.
     */
    fun onAppBackgrounded(now: Long, delayMs: Long) {
        backgroundedAt = now
        lockDelayMs = delayMs
        if (session != null) startAutoLockTimer()
    }

    private fun startAutoLockTimer() {
        autoLockJob?.cancel()
        autoLockJob = viewModelScope.launch {
            delay(lockDelayMs)
            lockWhenIdle()
        }
    }

    /**
     * The app is back on screen. The timer may not have fired if Android paused the app, so the
     * elapsed time is checked here, before any vault screen is shown.
     */
    fun onAppForegrounded(now: Long) {
        autoLockJob?.cancel()
        if (session != null && AutoLock.isDue(backgroundedAt, now, lockDelayMs)) lockWhenIdle()
        backgroundedAt = null
    }

    /** Locks now, or as soon as a save that is being written has finished. */
    private fun lockWhenIdle() {
        if (_isSaving.value == true) lockPending = true else lockVault()
    }

    fun lockVault() {
        autoLockJob?.cancel()
        lockPending = false
        session?.close()
        session = null
        discardEnrolmentPassword()
        navigationHistory.clear()
        _currentGroup.value = null
        _selectedEntry.value = null
        _canGoBack.value = false
        // An unlock that finished in the background must not send Home into an empty vault.
        if (_opening.value == VaultOpening.Opened) _opening.value = VaultOpening.Idle
        clearSearch()
        _locked.tryEmit(Unit)
    }

    override fun onCleared() {
        discardEnrolmentPassword()
        session?.close()
    }

    // --- Helpers using concrete Kotpass Group & Entry ---

    private fun mapGroup(group: Group, customIcons: Map<UUID, ByteArray>): KeePassGroup =
        mapShallowGroup(group, customIcons).copy(
            entries = group.entries.map { mapEntry(it, customIcons) },
            subGroups = group.groups.map { mapShallowGroup(it, customIcons) },
        )

    /** A group's own fields only; its entries and subgroups are left empty. */
    private fun mapShallowGroup(group: Group, customIcons: Map<UUID, ByteArray>): KeePassGroup = KeePassGroup(
        uuid = group.uuid.toString(),
        name = group.name.ifEmpty { "Unnamed Group" },
        iconIndex = group.icon.ordinal,
        customIcon = KdbxIconHelper.getGroupIconUuid(group)?.let { customIcons[it] },
        entryCount = group.entries.size,
        groupCount = group.groups.size,
    )

    private fun mapEntry(entry: Entry, customIcons: Map<UUID, ByteArray>): KeePassEntry = KeePassEntry(
        uuid = entry.uuid.toString(),
        title = entry.fields.title?.content?.ifEmpty { "Untitled" } ?: "Untitled",
        username = entry.fields.userName?.content ?: "",
        password = ProtectedValue.of(entry.fields.password),
        url = entry.fields.url?.content ?: "",
        notes = entry.fields.notes?.content ?: "",
        lastModified = entry.times?.lastModificationTime?.toEpochMilli() ?: 0L,
        iconIndex = entry.icon.ordinal,
        customIcon = KdbxIconHelper.getEntryIconUuid(entry)?.let { customIcons[it] },
        customFields = CustomFields.read(entry.fields),
        otp = ProtectedValue.of(entry.fields[CustomFields.OTP_FIELD]),
    )
}
