package io.github.capsuleentropy.keecapsule.ui.home

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.data.model.RecentVault
import io.github.capsuleentropy.keecapsule.data.repository.QuickUnlockKeystore
import io.github.capsuleentropy.keecapsule.data.util.QuickUnlockPreferences
import io.github.capsuleentropy.keecapsule.data.util.QuickUnlockRecord
import io.github.capsuleentropy.keecapsule.data.util.QuickUnlockStatus
import io.github.capsuleentropy.keecapsule.data.util.RecentVaultPreferences
import io.github.capsuleentropy.keecapsule.data.util.keepPasswordForQuickUnlock
import io.github.capsuleentropy.keecapsule.ui.applock.AppLockViewModel
import io.github.capsuleentropy.keecapsule.ui.bottombar.CreateAction
import io.github.capsuleentropy.keecapsule.ui.components.ConfirmDialog
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme
import io.github.capsuleentropy.keecapsule.ui.util.QuickUnlockAvailability
import io.github.capsuleentropy.keecapsule.ui.vault.VaultOpening
import io.github.capsuleentropy.keecapsule.ui.vault.VaultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import javax.crypto.Cipher

/** The dialog Home is showing. Each one is found again from its URI after a rotation. */
private sealed interface HomeDialog {
    val uriString: String

    class Unlock(override val uriString: String) : HomeDialog
    class Create(override val uriString: String) : HomeDialog
    class Remove(override val uriString: String) : HomeDialog
    class QuickUnlockOffer(override val uriString: String) : HomeDialog
}

/** What the fingerprint prompt on screen is for. Kept across a rotation, like [HomeDialog]. */
private sealed interface PromptTarget {
    val uriString: String

    class Unlock(override val uriString: String) : PromptTarget
    class Setup(override val uriString: String) : PromptTarget
}

class HomeFragment : Fragment() {
    private val vaultViewModel: VaultViewModel by activityViewModels()
    private val appLockViewModel: AppLockViewModel by activityViewModels()

    // The fingerprint prompt, and what it is open for. Made once per screen in onCreate, not per
    // tap: after a rotation, this new prompt receives the result of the one still on screen.
    private lateinit var prompt: BiometricPrompt
    private var promptTarget: PromptTarget? = null

    private val promptCallback = object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            val target = promptTarget.also { promptTarget = null } ?: return
            val cipher = result.cryptoObject?.cipher
            when (target) {
                is PromptTarget.Unlock -> when (cipher) {
                    null -> dialog = HomeDialog.Unlock(target.uriString)
                    else -> unlockWith(target.uriString, cipher)
                }

                is PromptTarget.Setup -> when (cipher) {
                    null -> finishWithoutEnrolling(target.uriString)
                    else -> saveEnrolment(target.uriString, cipher)
                }
            }
        }

        // Cancelling, a lockout or any other error. A single wrong fingerprint is not one: the
        // prompt stays open for another try.
        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            val target = promptTarget.also { promptTarget = null } ?: return
            when (target) {
                is PromptTarget.Unlock -> dialog = HomeDialog.Unlock(target.uriString)
                is PromptTarget.Setup -> finishWithoutEnrolling(target.uriString)
            }
        }
    }

    // The known databases, shown by [HomeScreen]. Refreshed whenever Home comes back on screen.
    private var vaults by mutableStateOf<List<RecentVault>>(emptyList())
    private var refreshJob: Job? = null

    // The open dialog, if any, and whether it is busy unlocking or creating. The second mirrors
    // [VaultViewModel.opening], so it is still right after a rotation.
    private var dialog by mutableStateOf<HomeDialog?>(null)
    private var isWorking by mutableStateOf(false)

    private val openFileLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            appLockViewModel.holdLock = false
            uri?.let { selectedUri ->
                takePersistablePermissions(selectedUri)
                dialog = HomeDialog.Unlock(selectedUri.toString())
            }
        }

    private val createFileLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri: Uri? ->
            appLockViewModel.holdLock = false
            uri?.let { selectedUri ->
                takePersistablePermissions(selectedUri)
                dialog = HomeDialog.Create(selectedUri.toString())
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        promptTarget = savedInstanceState?.getString(STATE_PROMPT_URI)?.let { uri ->
            when (savedInstanceState.getString(STATE_PROMPT_KIND)) {
                KIND_PROMPT_UNLOCK -> PromptTarget.Unlock(uri)
                KIND_PROMPT_SETUP -> PromptTarget.Setup(uri)
                else -> null
            }
        }
        prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(requireContext()), promptCallback)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                KeeCapsuleTheme {
                    HomeScreen(
                        vaults = vaults,
                        onUnlock = ::onVaultTapped,
                        onRemove = { dialog = HomeDialog.Remove(it.uriString) },
                        onOpenFile = ::openExistingDatabase,
                        onCreateFile = ::createNewDatabase,
                    )
                    HomeDialogs()
                }
            }
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Shown at once from the saved list; the check for deleted files follows in onResume.
        vaults = RecentVaultPreferences.getRecentVaults(requireContext())

        // A dialog open before a rotation opens again with empty password fields. An unlock or
        // create it had started carries on, and the dialog shows it as busy until it ends.
        // Not while the app is locked: the dialog would show over the lock screen.
        savedInstanceState?.takeUnless { appLockViewModel.locked.value }?.getString(STATE_DIALOG_URI)?.let { uri ->
            dialog = when (savedInstanceState.getString(STATE_DIALOG_KIND)) {
                KIND_UNLOCK -> HomeDialog.Unlock(uri)
                KIND_CREATE -> HomeDialog.Create(uri)
                KIND_REMOVE -> HomeDialog.Remove(uri)
                KIND_OFFER -> HomeDialog.QuickUnlockOffer(uri)
                else -> null
            }
        }

        // A password kept for setting up quick unlock, with neither the offer nor the prompt left
        // to use it after the screen was rebuilt: it is wiped and the vault opens without it.
        val orphanedUri = vaultViewModel.unlockedUriString
        if (savedInstanceState != null && dialog == null && promptTarget == null &&
            vaultViewModel.hasEnrolmentPassword && orphanedUri != null
        ) {
            view.post { finishWithoutEnrolling(orphanedUri) }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                appLockViewModel.locked.collect { locked -> if (locked) onAppLocked() }
            }
        }

        vaultViewModel.opening.observe(viewLifecycleOwner) { opening ->
            isWorking = opening == VaultOpening.Working
            when (opening) {
                VaultOpening.Opened -> {
                    vaultViewModel.acknowledgeOpening()
                    closeDialog()
                    afterUnlock()
                }

                is VaultOpening.Failed -> {
                    vaultViewModel.acknowledgeOpening()
                    Toast.makeText(requireContext(), opening.message, Toast.LENGTH_LONG).show()
                }

                is VaultOpening.QuickUnlockRejected -> {
                    // The saved password was changed elsewhere: ask for the current one.
                    vaultViewModel.acknowledgeOpening()
                    QuickUnlockPreferences.invalidate(requireContext(), opening.uriString)
                    Toast.makeText(requireContext(), R.string.quick_unlock_password_changed, Toast.LENGTH_LONG).show()
                    dialog = HomeDialog.Unlock(opening.uriString)
                }

                VaultOpening.Idle, VaultOpening.Working, null -> Unit
            }
        }

        // The bottom bar's create sheet asks Home to open the same file pickers.
        parentFragmentManager.setFragmentResultListener(FILE_ACTION_REQUEST_KEY, viewLifecycleOwner) { _, request ->
            when (CreateAction.valueOf(request.getString(FILE_ACTION)!!)) {
                CreateAction.NewDatabase -> createNewDatabase()
                CreateAction.OpenDatabase -> openExistingDatabase()
                else -> Unit
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        dialog?.let {
            outState.putString(STATE_DIALOG_URI, it.uriString)
            outState.putString(
                STATE_DIALOG_KIND,
                when (it) {
                    is HomeDialog.Unlock -> KIND_UNLOCK
                    is HomeDialog.Create -> KIND_CREATE
                    is HomeDialog.Remove -> KIND_REMOVE
                    is HomeDialog.QuickUnlockOffer -> KIND_OFFER
                },
            )
        }
        promptTarget?.let {
            outState.putString(STATE_PROMPT_URI, it.uriString)
            outState.putString(
                STATE_PROMPT_KIND,
                when (it) {
                    is PromptTarget.Unlock -> KIND_PROMPT_UNLOCK
                    is PromptTarget.Setup -> KIND_PROMPT_SETUP
                },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        refreshVaults()
    }

    /** Drops databases whose file is gone. The check queries each file, so it runs off the main thread. */
    private fun refreshVaults() {
        val appContext = requireContext().applicationContext
        // One check at a time, so an older result never lands after a newer one.
        refreshJob?.cancel()
        refreshJob = viewLifecycleOwner.lifecycleScope.launch {
            vaults = withContext(Dispatchers.IO) { RecentVaultPreferences.pruneMissing(appContext) }
        }
    }

    @Composable
    private fun HomeDialogs() {
        when (val current = dialog) {
            is HomeDialog.Unlock -> UnlockDialog(
                isUnlocking = isWorking,
                onUnlock = { unlock(current.uriString.toUri(), it) },
                onCancel = ::closeDialog,
            )

            is HomeDialog.Create -> CreateDatabaseDialog(
                isCreating = isWorking,
                onCreate = { name, passwordBytes, memoryInMb, iterations, parallelism ->
                    create(current.uriString.toUri(), name, passwordBytes, memoryInMb, iterations, parallelism)
                },
                onCancel = ::closeDialog,
            )

            // Removing only forgets the database; the file stays on the phone.
            is HomeDialog.Remove -> {
                val vault = vaults.firstOrNull { it.uriString == current.uriString }
                if (vault == null) {
                    // The file went missing while the question was open.
                    SideEffect { closeDialog() }
                } else {
                    ConfirmDialog(
                        title = stringResource(R.string.remove_database_title),
                        message = stringResource(R.string.remove_database_message, vault.name),
                        confirmLabel = stringResource(R.string.remove),
                        onConfirm = {
                            closeDialog()
                            remove(vault)
                        },
                        onCancel = ::closeDialog,
                    )
                }
            }

            is HomeDialog.QuickUnlockOffer -> {
                val vault = vaults.firstOrNull { it.uriString == current.uriString }
                if (vault == null || !vaultViewModel.hasEnrolmentPassword) {
                    // The password is gone (the app locked) or so is the database: nothing to set up.
                    SideEffect {
                        vaultViewModel.discardEnrolmentPassword()
                        closeDialog()
                    }
                } else {
                    ConfirmDialog(
                        title = stringResource(R.string.quick_unlock),
                        message = stringResource(R.string.quick_unlock_offer_message, vault.name),
                        confirmLabel = stringResource(R.string.turn_on),
                        cancelLabel = stringResource(R.string.not_now),
                        onConfirm = {
                            closeDialog()
                            enrol(current.uriString)
                        },
                        onCancel = {
                            closeDialog()
                            finishWithoutEnrolling(current.uriString)
                        },
                    )
                }
            }

            null -> Unit
        }
    }

    private fun closeDialog() {
        dialog = null
    }

    /** A tap on a database: the fingerprint prompt if quick unlock is on and works, else the password dialog. */
    private fun onVaultTapped(vault: RecentVault) {
        val context = requireContext()
        val record = QuickUnlockPreferences.record(context, vault.uriString)
        val usable = QuickUnlockPreferences.isEnabled(context) && QuickUnlockAvailability.isAvailable(context)
        if (record.status == QuickUnlockStatus.ON && usable) {
            quickUnlock(vault, record)
        } else {
            dialog = HomeDialog.Unlock(vault.uriString)
        }
    }

    private fun quickUnlock(vault: RecentVault, record: QuickUnlockRecord) {
        val iv = record.ivBytes()
        val hasPassword = record.ciphertextBytes() != null
        val cipher = try {
            if (hasPassword && iv != null) QuickUnlockKeystore.decryptCipher(vault.uriString, iv) else null
        } catch (_: GeneralSecurityException) {
            // Typically KeyPermanentlyInvalidatedException after a new fingerprint.
            null
        }
        if (cipher == null) {
            quickUnlockInvalidated(vault.uriString)
            return
        }
        showPrompt(
            PromptTarget.Unlock(vault.uriString),
            getString(R.string.quick_unlock_prompt_title, vault.name),
            cipher,
        )
    }

    /** Decrypts the saved password with the [cipher] the prompt released, and unlocks with it. */
    private fun unlockWith(uriString: String, cipher: Cipher) {
        val context = context ?: return
        val ciphertext = QuickUnlockPreferences.record(context, uriString).ciphertextBytes()
        val passwordBytes = try {
            ciphertext?.let { cipher.doFinal(it) }
        } catch (_: GeneralSecurityException) {
            null
        }
        if (passwordBytes == null) {
            quickUnlockInvalidated(uriString)
            return
        }
        // Unlocks as if the password had been typed; the repository wipes the bytes.
        vaultViewModel.unlock(context.applicationContext, uriString.toUri(), passwordBytes, viaQuickUnlock = true)
    }

    private fun showPrompt(target: PromptTarget, title: String, cipher: Cipher, subtitle: String? = null) {
        promptTarget = target
        prompt.authenticate(
            quickUnlockPromptInfo(title, getString(R.string.use_password_instead), subtitle),
            BiometricPrompt.CryptoObject(cipher),
        )
    }

    /** The key no longer works: its data goes, and the password is needed to turn quick unlock on again. */
    private fun quickUnlockInvalidated(uriString: String) {
        val context = context ?: return
        QuickUnlockPreferences.invalidate(context, uriString)
        Toast.makeText(context, R.string.quick_unlock_invalidated, Toast.LENGTH_LONG).show()
        dialog = HomeDialog.Unlock(uriString)
    }

    // The application context, because the work can outlast this screen.
    private fun unlock(uri: Uri, passwordBytes: ByteArray) {
        val context = requireContext()
        val uriString = uri.toString()
        val record = QuickUnlockPreferences.record(context, uriString)
        // Turned off in Settings, quick unlock is neither offered nor set up.
        val available = QuickUnlockPreferences.isEnabled(context) && QuickUnlockAvailability.isAvailable(context)
        // A copy of the password is kept only when quick unlock is about to be set up.
        vaultViewModel.unlock(
            context = context.applicationContext,
            uri = uri,
            passwordBytes = passwordBytes,
            keepForEnrolment = keepPasswordForQuickUnlock(record, available),
        )
    }

    /**
     * Runs after a database opened: sets up quick unlock if it waits for the password (or asks
     * once), then shows the vault.
     */
    private fun afterUnlock() {
        val uriString = vaultViewModel.unlockedUriString
        if (uriString == null || !vaultViewModel.hasEnrolmentPassword) {
            openVault()
            return
        }
        // The database was just added to the known list, and the offer names it.
        vaults = RecentVaultPreferences.getRecentVaults(requireContext())
        if (QuickUnlockPreferences.record(requireContext(), uriString).status == QuickUnlockStatus.PENDING) {
            enrol(uriString)
        } else {
            dialog = HomeDialog.QuickUnlockOffer(uriString)
        }
    }

    /** Encrypts the waiting password under a new key, after the fingerprint (or screen lock) check. */
    private fun enrol(uriString: String) {
        val cipher = try {
            QuickUnlockKeystore.encryptCipher(uriString)
        } catch (_: GeneralSecurityException) {
            null
        }
        if (cipher == null) {
            finishWithoutEnrolling(uriString)
            return
        }
        val name = vaults.firstOrNull { it.uriString == uriString }?.name.orEmpty()
        showPrompt(
            PromptTarget.Setup(uriString),
            getString(R.string.quick_unlock_setup_prompt_title, name),
            cipher,
            // Says why the prompt comes straight after the password was typed.
            getString(R.string.quick_unlock_setup_prompt_subtitle),
        )
    }

    /** Encrypts the waiting password with the [cipher] the prompt released, then opens the vault. */
    private fun saveEnrolment(uriString: String, cipher: Cipher) {
        val password = vaultViewModel.takeEnrolmentPassword()
        val sealed = try {
            password?.let { cipher.doFinal(it) }
        } catch (_: GeneralSecurityException) {
            null
        } finally {
            password?.fill(0)
        }
        val context = context?.applicationContext
        if (sealed == null || context == null) {
            finishWithoutEnrolling(uriString)
            return
        }
        val record = QuickUnlockPreferences.record(context, uriString)
        QuickUnlockPreferences.save(context, uriString, record.enrolled(sealed, cipher.iv))
        openVault()
    }

    /**
     * Quick unlock was declined or could not be set up: the waiting password and any new key go,
     * the offer is not made again and the vault opens. A database that waited stays waiting.
     */
    private fun finishWithoutEnrolling(uriString: String) {
        val context = context?.applicationContext
        vaultViewModel.discardEnrolmentPassword()
        if (context != null) QuickUnlockPreferences.decline(context, uriString)
        openVault()
    }

    private fun openVault() {
        // The screen may be gone by now, for instance after a rotation during the prompt.
        if (view == null || !vaultViewModel.isUnlocked) return
        findNavController().navigate(R.id.action_homeFragment_to_vaultFragment)
    }

    private fun create(
        uri: Uri,
        name: String,
        passwordBytes: ByteArray,
        memoryInMb: Int,
        iterations: Int,
        parallelism: Int,
    ) {
        vaultViewModel.createVault(
            context = requireContext().applicationContext,
            uri = uri,
            databaseName = name,
            passwordBytes = passwordBytes,
            memoryInMb = memoryInMb,
            iterations = iterations,
            parallelism = parallelism,
        )
    }

    private fun remove(vault: RecentVault) {
        val context = requireContext()
        RecentVaultPreferences.removeRecentVault(context, vault.uriString)
        vaults = vaults.filterNot { it.uriString == vault.uriString }
    }

    private fun takePersistablePermissions(uri: Uri) {
        try {
            val takeFlags: Int =
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            requireContext().contentResolver.takePersistableUriPermission(uri, takeFlags)
        } catch (e: SecurityException) {
            Log.w("HomeFragment", "Could not take persistable URI permission: ${e.message}")
        }
    }

    private fun openExistingDatabase() {
        appLockViewModel.holdLock = true
        openFileLauncher.launch(arrayOf("application/octet-stream", "*/*"))
    }

    private fun createNewDatabase() {
        appLockViewModel.holdLock = true
        createFileLauncher.launch("Passwords.kdbx")
    }

    // Dialogs are windows of their own, which the lock screen does not cover.
    private fun onAppLocked() {
        val current = dialog ?: return
        closeDialog()
        if (current is HomeDialog.QuickUnlockOffer) finishWithoutEnrolling(current.uriString)
    }

    companion object {
        /** Fragment-result key for asking Home to create or open a database file. */
        const val FILE_ACTION_REQUEST_KEY = "request_home_file_action"

        /** The [CreateAction] name: NewDatabase or OpenDatabase. */
        const val FILE_ACTION = "file_action"

        private const val STATE_DIALOG_KIND = "dialog_kind"
        private const val STATE_DIALOG_URI = "dialog_uri"
        private const val KIND_UNLOCK = "unlock"
        private const val KIND_CREATE = "create"
        private const val KIND_REMOVE = "remove"
        private const val KIND_OFFER = "quick_unlock_offer"
        private const val STATE_PROMPT_KIND = "prompt_kind"
        private const val STATE_PROMPT_URI = "prompt_uri"
        private const val KIND_PROMPT_UNLOCK = "unlock"
        private const val KIND_PROMPT_SETUP = "setup"
    }
}
