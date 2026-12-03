package io.github.capsuleentropy.keecapsule.ui.entry

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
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
import io.github.capsuleentropy.keecapsule.data.util.IconChoice
import io.github.capsuleentropy.keecapsule.data.util.TotpSettings
import io.github.capsuleentropy.keecapsule.ui.components.ConfirmDialog
import io.github.capsuleentropy.keecapsule.ui.otp.OtpBottomSheetDialogFragment
import io.github.capsuleentropy.keecapsule.ui.otp.OtpSheetViewModel
import io.github.capsuleentropy.keecapsule.ui.password.PasswordBottomSheetDialogFragment
import io.github.capsuleentropy.keecapsule.ui.password.PasswordSheetViewModel
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme
import io.github.capsuleentropy.keecapsule.ui.util.IconImagePicker
import io.github.capsuleentropy.keecapsule.ui.util.copyToClipboard
import io.github.capsuleentropy.keecapsule.ui.vault.VaultViewModel
import kotlinx.coroutines.launch
import java.util.UUID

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
    private val otpSheet: OtpSheetViewModel by viewModels()

    private var entry by mutableStateOf<KeePassEntry?>(null)
    private var isSaving by mutableStateOf(false)

    private var confirmingDiscard by mutableStateOf(false)

    private var confirmingDelete by mutableStateOf(false)

    private val iconPicker = IconImagePicker(this) { bytes -> onChooseIcon(IconChoice.New(bytes)) }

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
                        advancedExpanded = editor.advancedExpanded,
                        fieldErrors = editor.fieldErrors,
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

        // Seeded so the first frame already shows the entry.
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
                otpSheet.close()
                otpSheet.consumeChosen()
                entry = null
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                otpSheet.chosen.collect { settings ->
                    if (settings != null) {
                        editor.setOtp(settings)
                        otpSheet.consumeChosen()
                    }
                }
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
        findNavController().popBackStack()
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

    override fun onCancelEdit() {
        if (isSaving) return
        if (editor.hasChanges) confirmingDiscard = true else leaveEditing()
    }

    private fun leaveEditing() {
        if (entry == null) findNavController().popBackStack() else editor.stopEditing()
    }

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
            newCustomFields = draft.customFields.map { it.toCustomField() },
            newOtp = draft.otp,
            newIcon = draft.icon,
            onComplete = { success -> if (success) editor.stopEditing() },
        )
    }

    override fun onDraftChange(draft: EntryDraft) {
        editor.draft = draft
    }

    override fun onToggleAdvanced() {
        editor.advancedExpanded = !editor.advancedExpanded
    }

    override fun onAddField() {
        editor.addField()
    }

    override fun onGeneratePassword() {
        // A quick second tap would open a second sheet over the same state.
        if (passwordSheet.isOpen) return
        passwordSheet.open(editor.draft.password)
        PasswordBottomSheetDialogFragment()
            .show(childFragmentManager, "PasswordBottomSheetDialogFragment")
    }

    override fun availableIcons(): Map<UUID, ByteArray> = viewModel.availableCustomIcons()

    override fun onChooseIcon(choice: IconChoice) = editor.setIcon(choice, viewModel.availableCustomIcons())

    override fun onPickIconFromGallery() = iconPicker.launch()

    override fun onSetUpOtp() = openOtpSheet(null)

    /** An unreadable code opens an empty sheet: its raw value is never shown. */
    override fun onEditOtp() = openOtpSheet(editor.draft.otp.settingsOrNull())

    override fun onRemoveOtp() {
        editor.removeOtp()
    }

    private fun openOtpSheet(existing: TotpSettings?) {
        // A quick second tap would open a second sheet over the same state.
        if (otpSheet.isOpen) return
        otpSheet.open(existing)
        OtpBottomSheetDialogFragment()
            .show(childFragmentManager, "OtpBottomSheetDialogFragment")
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
        requireContext().copyToClipboard(label, value, sensitive)
    }
}
