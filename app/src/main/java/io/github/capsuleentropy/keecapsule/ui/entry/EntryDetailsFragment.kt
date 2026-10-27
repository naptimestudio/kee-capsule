package io.github.capsuleentropy.keecapsule.ui.entry

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.data.model.KeePassEntry
import io.github.capsuleentropy.keecapsule.ui.components.ConfirmDialog
import io.github.capsuleentropy.keecapsule.ui.password.PasswordBottomSheetDialogFragment
import io.github.capsuleentropy.keecapsule.ui.password.PasswordSheetViewModel
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme
import io.github.capsuleentropy.keecapsule.ui.vault.VaultViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Hosts [EntryDetailsScreen] for the selected entry, or for a new one when none is selected.
 * The screen only draws; this fragment carries out what it asks for.
 */
class EntryDetailsFragment :
    Fragment(),
    EntryDetailsActions {
    private val viewModel: VaultViewModel by activityViewModels()
    private val editor: EntryEditorViewModel by viewModels()
    private val passwordSheet: PasswordSheetViewModel by viewModels()

    // The view model's LiveData, mirrored as Compose state for the screen.
    private var entry by mutableStateOf<KeePassEntry?>(null)
    private var isSaving by mutableStateOf(false)

    // True while the "Discard changes?" dialog is up.
    private var confirmingDiscard by mutableStateOf(false)

    // True while the "Delete Entry" dialog is up.
    private var confirmingDelete by mutableStateOf(false)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                KeeCapsuleTheme {
                    EntryDetailsScreen(
                        entry = entry,
                        isEditing = editor.isEditing,
                        draft = editor.draft,
                        canSave = editor.canSave,
                        isSaving = isSaving,
                        actions = this@EntryDetailsFragment,
                    )
                    entry?.takeIf { confirmingDelete }?.let { current ->
                        ConfirmDialog(
                            title = stringResource(R.string.delete_entry),
                            message = stringResource(R.string.confirm_delete_entry, current.title),
                            confirmLabel = stringResource(R.string.delete),
                            onConfirm = {
                                confirmingDelete = false
                                deleteEntry(current)
                            },
                            onCancel = { confirmingDelete = false },
                        )
                    }
                    if (confirmingDiscard) {
                        ConfirmDialog(
                            title = stringResource(R.string.discard_changes),
                            message = stringResource(R.string.discard_changes_message),
                            confirmLabel = stringResource(R.string.discard),
                            onConfirm = {
                                confirmingDiscard = false
                                leaveEditing()
                            },
                            onCancel = { confirmingDiscard = false },
                            cancelLabel = stringResource(R.string.keep_editing),
                        )
                    }
                }
            }
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Seeded now so the first frame already shows the entry, not an empty screen.
        entry = viewModel.selectedEntry.value
        isSaving = viewModel.isSaving.value == true
        editor.start(entry)
        viewModel.selectedEntry.observe(viewLifecycleOwner) { entry = it }
        viewModel.isSaving.observe(viewLifecycleOwner) { isSaving = it == true }

        // A lock can come while the app is in the background, when this screen cannot be closed
        // yet. The typed and generated passwords are dropped now; MainActivity closes the screen
        // when the app comes back.
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.locked.collect {
                editor.stopEditing()
                passwordSheet.close()
                passwordSheet.consumeChosen()
                entry = null
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                passwordSheet.chosenPassword.collect { password ->
                    if (password != null) {
                        editor.draft = editor.draft.copy(password = password)
                        passwordSheet.consumeChosen()
                    }
                }
            }
        }

        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (editor.isEditing) onCancelEdit() else onBack()
                }
            },
        )
    }

    override fun onBack() {
        if (!isSaving) findNavController().popBackStack()
    }

    override fun onEdit() {
        editor.beginEditing(entry)
    }

    override fun onDelete() {
        if (entry != null) confirmingDelete = true
    }

    private fun deleteEntry(current: KeePassEntry) {
        viewModel.deleteEntry(requireContext(), current.uuid) { success ->
            if (success && isAdded) findNavController().popBackStack()
        }
    }

    /** Leaves edit mode, asking first if something was changed. A new entry leaves the screen. */
    override fun onCancelEdit() {
        if (isSaving) return
        if (editor.hasChanges) confirmingDiscard = true else leaveEditing()
    }

    private fun leaveEditing() {
        if (entry == null) findNavController().popBackStack() else editor.stopEditing()
    }

    /** Saves, then shows the saved entry. A new entry is shown too, rather than leaving. */
    override fun onSave() {
        if (!editor.canSave || isSaving) return
        val draft = editor.draft
        viewModel.saveEntry(
            context = requireContext(),
            uuidString = entry?.uuid,
            newTitle = draft.title.trim(),
            newUsername = draft.username,
            newPassword = draft.password,
            newUrl = draft.url.trim(),
            newNotes = draft.notes,
            onComplete = { success -> if (success) editor.stopEditing() },
        )
    }

    override fun onDraftChange(draft: EntryDraft) {
        editor.draft = draft
    }

    override fun onGeneratePassword() {
        // A quick second tap would open a second sheet over the same state.
        if (passwordSheet.isOpen) return
        passwordSheet.open(editor.draft.password)
        PasswordBottomSheetDialogFragment()
            .show(childFragmentManager, "PasswordBottomSheetDialogFragment")
    }

    override fun onOpenUrl(url: String) {
        // Entries often hold a bare domain ("adobe.com"), which no browser would accept.
        val uri = (if (url.contains("://")) url else "https://$url").toUri()
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(requireContext(), R.string.cannot_open_link, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCopy(label: String, value: String, sensitive: Boolean) {
        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, value)
        if (sensitive) {
            // Keeps the value out of the system's clipboard preview and keyboard suggestions.
            val key = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ClipDescription.EXTRA_IS_SENSITIVE
            } else {
                "android.content.extra.IS_SENSITIVE"
            }
            clip.description.extras = PersistableBundle().apply { putBoolean(key, true) }
        }
        clipboard.setPrimaryClip(clip)
        // Android 13+ shows its own confirmation when something is copied.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(requireContext(), getString(R.string.copied_to_clipboard, label), Toast.LENGTH_SHORT).show()
        }
        scheduleClipboardClear()
    }

    private fun scheduleClipboardClear() {
        clearClipboardJob?.cancel()

        // Runs on the activity so it still fires after leaving this screen.
        val activity = activity ?: return
        val appContext = activity.applicationContext
        clearClipboardJob =
            activity.lifecycleScope.launch {
                delay(CLIPBOARD_CLEAR_DELAY_MS)
                val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    clipboard.clearPrimaryClip()
                } else {
                    clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
                }
                Toast.makeText(appContext, R.string.clipboard_cleared, Toast.LENGTH_SHORT).show()
            }
    }

    companion object {
        private const val CLIPBOARD_CLEAR_DELAY_MS = 15_000L
        private var clearClipboardJob: Job? = null
    }
}
