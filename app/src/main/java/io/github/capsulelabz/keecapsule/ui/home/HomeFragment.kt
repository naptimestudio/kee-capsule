package io.github.capsulelabz.keecapsule.ui.home

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.data.model.RecentVault
import io.github.capsulelabz.keecapsule.data.util.RecentVaultPreferences
import io.github.capsulelabz.keecapsule.ui.bottombar.CreateAction
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme
import io.github.capsulelabz.keecapsule.ui.util.applySecureFlag
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeFragment : Fragment() {
    // The known databases, shown by [HomeScreen]. Refreshed whenever Home comes back on screen.
    private var vaults by mutableStateOf<List<RecentVault>>(emptyList())
    private var refreshJob: Job? = null

    private val openFileLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            uri?.let { selectedUri ->
                takePersistablePermissions(selectedUri)
                showPasswordDialog(selectedUri)
            }
        }

    private val createFileLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri: Uri? ->
            uri?.let { selectedUri ->
                takePersistablePermissions(selectedUri)
                showCreateDialog(selectedUri)
            }
        }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                KeeCapsuleTheme {
                    HomeScreen(
                        vaults = vaults,
                        onUnlock = { showPasswordDialog(Uri.parse(it.uriString)) },
                        onRemove = ::confirmRemove,
                        onOpenFile = ::openExistingDatabase,
                        onCreateFile = ::createNewDatabase
                    )
                }
            }
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Shown at once from the saved list; the check for deleted files follows in onResume.
        vaults = RecentVaultPreferences.getRecentVaults(requireContext())

        // The bottom bar's create sheet asks Home to open the same file pickers.
        parentFragmentManager.setFragmentResultListener(FILE_ACTION_REQUEST_KEY, viewLifecycleOwner) { _, request ->
            when (CreateAction.valueOf(request.getString(FILE_ACTION)!!)) {
                CreateAction.NewDatabase -> createNewDatabase()
                CreateAction.OpenDatabase -> openExistingDatabase()
                else -> Unit
            }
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

    /** Removing only forgets the database; the file stays on the phone. */
    private fun confirmRemove(vault: RecentVault) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.remove_database_title)
            .setMessage(getString(R.string.remove_database_message, vault.name))
            .setPositiveButton(R.string.remove) { _, _ -> remove(vault) }
            .setNegativeButton(R.string.cancel, null)
            .show()
            .window
            ?.applySecureFlag()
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

    private fun showPasswordDialog(uri: Uri) {
        val dialog = UnlockDialogFragment.newInstance(uri)
        dialog.show(parentFragmentManager, "password_dialog")
    }

    private fun showCreateDialog(uri: Uri) {
        val dialog = CreateDatabaseDialogFragment.newInstance(uri)
        dialog.show(parentFragmentManager, "create_database_dialog")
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
    }
}
