package io.github.capsulelabz.keecapsule.ui.home

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.data.model.RecentVault
import io.github.capsulelabz.keecapsule.data.util.RecentVaultPreferences
import io.github.capsulelabz.keecapsule.ui.bottombar.CreateAction
import io.github.capsulelabz.keecapsule.ui.components.ConfirmDialog
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme
import io.github.capsulelabz.keecapsule.ui.vault.VaultOpening
import io.github.capsulelabz.keecapsule.ui.vault.VaultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The dialog Home is showing. Each one is found again from its URI after a rotation. */
private sealed interface HomeDialog {
    val uriString: String

    class Unlock(override val uriString: String) : HomeDialog
    class Create(override val uriString: String) : HomeDialog
    class Remove(override val uriString: String) : HomeDialog
}

class HomeFragment : Fragment() {
    private val vaultViewModel: VaultViewModel by activityViewModels()

    // The known databases, shown by [HomeScreen]. Refreshed whenever Home comes back on screen.
    private var vaults by mutableStateOf<List<RecentVault>>(emptyList())
    private var refreshJob: Job? = null

    // The open dialog, if any, and whether it is busy unlocking or creating. The second mirrors
    // [VaultViewModel.opening], so it is still right after a rotation.
    private var dialog by mutableStateOf<HomeDialog?>(null)
    private var isWorking by mutableStateOf(false)

    private val openFileLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            uri?.let { selectedUri ->
                takePersistablePermissions(selectedUri)
                dialog = HomeDialog.Unlock(selectedUri.toString())
            }
        }

    private val createFileLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri: Uri? ->
            uri?.let { selectedUri ->
                takePersistablePermissions(selectedUri)
                dialog = HomeDialog.Create(selectedUri.toString())
            }
        }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                KeeCapsuleTheme {
                    HomeScreen(
                        vaults = vaults,
                        onUnlock = { dialog = HomeDialog.Unlock(it.uriString) },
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
        savedInstanceState?.getString(STATE_DIALOG_URI)?.let { uri ->
            dialog = when (savedInstanceState.getString(STATE_DIALOG_KIND)) {
                KIND_UNLOCK -> HomeDialog.Unlock(uri)
                KIND_CREATE -> HomeDialog.Create(uri)
                KIND_REMOVE -> HomeDialog.Remove(uri)
                else -> null
            }
        }

        vaultViewModel.opening.observe(viewLifecycleOwner) { opening ->
            isWorking = opening == VaultOpening.Working
            when (opening) {
                VaultOpening.Opened -> {
                    vaultViewModel.acknowledgeOpening()
                    closeDialog()
                    findNavController().navigate(R.id.action_homeFragment_to_vaultFragment)
                }

                is VaultOpening.Failed -> {
                    vaultViewModel.acknowledgeOpening()
                    Toast.makeText(requireContext(), opening.message, Toast.LENGTH_LONG).show()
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

            null -> Unit
        }
    }

    private fun closeDialog() {
        dialog = null
    }

    // The application context, because the work can outlast this screen.
    private fun unlock(uri: Uri, passwordBytes: ByteArray) {
        vaultViewModel.unlock(
            context = requireContext().applicationContext,
            uri = uri,
            passwordBytes = passwordBytes,
        )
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
        openFileLauncher.launch(arrayOf("application/octet-stream", "*/*"))
    }

    private fun createNewDatabase() {
        createFileLauncher.launch("Passwords.kdbx")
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
    }
}
