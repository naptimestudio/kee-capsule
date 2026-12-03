package io.github.capsuleentropy.keecapsule.ui.vault

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.data.model.KeePassEntry
import io.github.capsuleentropy.keecapsule.data.model.KeePassGroup
import io.github.capsuleentropy.keecapsule.data.model.SearchResultItem
import io.github.capsuleentropy.keecapsule.data.util.IconChoice
import io.github.capsuleentropy.keecapsule.data.util.OtpEdit
import io.github.capsuleentropy.keecapsule.data.util.Totp
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme
import io.github.capsuleentropy.keecapsule.ui.util.IconImagePicker
import io.github.capsuleentropy.keecapsule.ui.util.copyToClipboard
import java.util.UUID

/**
 * Hosts [VaultScreen]. The screen only draws; this fragment carries out what it asks for,
 * through the activity-scoped [VaultViewModel].
 */
class VaultFragment :
    Fragment(),
    VaultActions {
    private val viewModel: VaultViewModel by activityViewModels()

    private var currentGroup by mutableStateOf<KeePassGroup?>(null)
    private var title by mutableStateOf<String?>(null)
    private var canGoBack by mutableStateOf(false)
    private var searchResults by mutableStateOf<List<SearchResultItem>?>(null)
    private var query by mutableStateOf("")
    private var isSaving by mutableStateOf(false)
    private var reorderDraft by mutableStateOf<ReorderDraft?>(null)

    private var clearFocusSignal by mutableIntStateOf(0)

    // Saved, as Android may recreate the activity while the picker is open.
    private var iconGroupUuid: String? = null

    private val iconPicker = IconImagePicker(this) { bytes ->
        iconGroupUuid?.let { viewModel.setGroupIcon(requireContext(), it, IconChoice.New(bytes)) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        iconGroupUuid = savedInstanceState?.getString(STATE_ICON_GROUP)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_ICON_GROUP, iconGroupUuid)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                KeeCapsuleTheme {
                    VaultScreen(
                        title = title ?: getString(R.string.vault),
                        canGoBack = canGoBack,
                        group = currentGroup,
                        searchResults = searchResults,
                        query = query,
                        clearFocusSignal = clearFocusSignal,
                        isSaving = isSaving,
                        reorderDraft = reorderDraft,
                        actions = this@VaultFragment,
                    )
                }
            }
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Restored by Android after the process was killed: nothing is unlocked, so go Home.
        if (!viewModel.isUnlocked) {
            findNavController().popBackStack(R.id.homeFragment, false)
            return
        }

        // Seeded so the first frame already shows the vault.
        query = viewModel.searchQuery.value.orEmpty()
        showGroup(viewModel.currentGroup.value)
        canGoBack = viewModel.canGoBack.value == true
        searchResults = viewModel.searchResults.value
        isSaving = viewModel.isSaving.value == true
        reorderDraft = viewModel.reorderDraft.value
        viewModel.currentGroup.observe(viewLifecycleOwner, ::showGroup)
        viewModel.canGoBack.observe(viewLifecycleOwner) { canGoBack = it == true }
        viewModel.searchResults.observe(viewLifecycleOwner) { searchResults = it }
        viewModel.searchQuery.observe(viewLifecycleOwner) { query = it }
        viewModel.isSaving.observe(viewLifecycleOwner) { isSaving = it == true }
        viewModel.reorderDraft.observe(viewLifecycleOwner) { reorderDraft = it }

        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (reorderDraft != null) {
                        viewModel.cancelReorder()
                        return
                    }
                    navigateUp()
                }
            },
        )
    }

    // The title is recomputed on every publish: renaming the database changes it, not the group.
    private fun showGroup(group: KeePassGroup?) {
        currentGroup = group
        title = group?.let(viewModel::titleFor)
    }

    override fun onBack() = navigateUp()

    override fun onLock() = lockAndExit()

    override fun onRename(newName: String) {
        val trimmed = newName.trim()
        val group = currentGroup ?: return
        if (trimmed.isBlank() || trimmed == viewModel.titleFor(group)) return
        // At the root only the database is renamed; the root folder keeps its name.
        if (!canGoBack) {
            viewModel.renameDatabase(requireContext(), trimmed)
        } else {
            viewModel.renameCurrentGroup(requireContext(), trimmed)
        }
    }

    override fun availableIcons(): Map<UUID, ByteArray> = viewModel.availableCustomIcons()

    override fun onChooseGroupIcon(choice: IconChoice) {
        val group = currentGroup ?: return
        viewModel.setGroupIcon(requireContext(), group.uuid, choice)
    }

    override fun onPickGroupIconFromGallery() {
        iconGroupUuid = currentGroup?.uuid ?: return
        iconPicker.launch()
    }

    override fun onQueryChange(query: String) = viewModel.search(query)

    override fun onOpenGroup(group: KeePassGroup) = viewModel.navigateToGroup(group)

    override fun onOpenEntry(entry: KeePassEntry) {
        viewModel.selectEntry(entry)
        findNavController().navigate(R.id.action_vaultFragment_to_entryDetailsFragment)
    }

    // Moves to the result's group first, so Back leads to its real parent and edits save in the right group.
    override fun onOpenSearchResult(result: SearchResultItem) {
        endSearch()
        viewModel.revealGroup(result.groupUuid)
        val item = result.item
        if (item is KeePassEntry) {
            onOpenEntry(item)
        }
    }

    override fun onDeleteGroup(group: KeePassGroup) {
        viewModel.deleteGroup(requireContext(), group.uuid)
    }

    override fun onDeleteEntry(entry: KeePassEntry) {
        viewModel.deleteEntry(requireContext(), entry.uuid)
    }

    override fun onCopyUsername(entry: KeePassEntry) {
        requireContext().copyToClipboard(getString(R.string.username), entry.username, sensitive = false)
    }

    // The password is revealed only here, straight into the clipboard.
    override fun onCopyPassword(entry: KeePassEntry) {
        requireContext().copyToClipboard(getString(R.string.password), entry.password.reveal(), sensitive = true)
    }

    // The secret is revealed only here, and only the code made from it goes to the clipboard.
    override fun onCopyOneTimeCode(entry: KeePassEntry) {
        val settings = OtpEdit.Unchanged(entry.otp).settingsOrNull()
        if (settings == null) {
            Toast.makeText(requireContext(), R.string.one_time_code_unreadable, Toast.LENGTH_SHORT).show()
            return
        }
        requireContext().copyToClipboard(
            getString(R.string.one_time_code),
            Totp.generate(settings, System.currentTimeMillis()),
            sensitive = true,
        )
    }

    override fun onStartReorder() = viewModel.startReorder()

    override fun onMoveInDraft(isGroup: Boolean, from: Int, to: Int) = viewModel.moveInDraft(isGroup, from, to)

    override fun onDoneReorder() = viewModel.saveReorder(requireContext())

    override fun onCancelReorder() = viewModel.cancelReorder()

    override fun moveTargets(movingGroupUuid: String?) = viewModel.moveTargets(movingGroupUuid)

    override fun onMoveEntry(entry: KeePassEntry, targetUuid: String) {
        viewModel.moveEntry(requireContext(), entry.uuid, targetUuid)
    }

    override fun onMoveGroup(group: KeePassGroup, targetUuid: String) {
        viewModel.moveGroup(requireContext(), group.uuid, targetUuid)
    }

    private fun lockAndExit() {
        viewModel.lockVault()
        findNavController().popBackStack(R.id.homeFragment, false)
    }

    private fun isSearching(): Boolean = viewModel.searchResults.value != null || query.isNotEmpty()

    private fun endSearch() {
        viewModel.clearSearch()
        clearFocusSignal++
    }

    private fun navigateUp() {
        if (isSearching()) {
            endSearch()
        } else if (!viewModel.goBack()) {
            lockAndExit()
        }
    }

    private companion object {
        const val STATE_ICON_GROUP = "icon_group"
    }
}
