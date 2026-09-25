package io.github.capsulelabz.keecapsule.ui.vault

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.activity.OnBackPressedCallback
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.data.model.KeePassEntry
import io.github.capsulelabz.keecapsule.data.model.KeePassGroup
import io.github.capsulelabz.keecapsule.data.model.SearchResultItem
import io.github.capsulelabz.keecapsule.databinding.FragmentVaultBinding
import io.github.capsulelabz.keecapsule.ui.util.setLoadingState

class VaultFragment : Fragment() {
    private var _binding: FragmentVaultBinding? = null

    private val binding get() = _binding!!

    private val viewModel: VaultViewModel by activityViewModels()
    private lateinit var adapter: VaultAdapter
    private lateinit var searchAdapter: SearchResultsAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentVaultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupToolbar()
        setupSearch()
        observeViewModel()
        setupBackNavigation()
    }

    private fun setupRecyclerView() {
        adapter =
            VaultAdapter(
                onGroupClick = { group -> viewModel.navigateToGroup(group) },
                onEntryClick = { entry ->
                    viewModel.selectEntry(entry)
                    findNavController().navigate(R.id.action_vaultFragment_to_entryDetailsFragment)
                },
                onDeleteClick = { item, position ->
                    when (item) {
                        is KeePassEntry -> promptDeleteEntry(item, position)
                        is KeePassGroup -> promptDeleteGroup(item, position)
                    }
                }
            )
        searchAdapter = SearchResultsAdapter(onResultClick = ::openSearchResult)
        binding.recyclerViewVault.adapter = adapter
    }

    private fun promptDeleteEntry(entry: KeePassEntry, position: Int) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_entry)
            .setMessage(getString(R.string.confirm_delete_entry, entry.title))
            .setPositiveButton(R.string.delete) { _, _ ->
                adapter.closeSwipeAt(position)
                viewModel.deleteEntry(requireContext(), entry.uuid)
            }.setNegativeButton(R.string.cancel) { _, _ ->
                adapter.closeSwipeAt(position)
            }.setOnCancelListener {
                adapter.closeSwipeAt(position)
            }.show()
    }

    private fun promptDeleteGroup(group: KeePassGroup, position: Int) {
        val message =
            if (group.entries.isNotEmpty() || group.subGroups.isNotEmpty()) {
                getString(R.string.confirm_delete_group_warning, group.name, group.entries.size, group.subGroups.size)
            } else {
                getString(R.string.confirm_delete_group, group.name)
            }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_group)
            .setMessage(message)
            .setPositiveButton(R.string.delete) { _, _ ->
                adapter.closeSwipeAt(position)
                viewModel.deleteGroup(requireContext(), group.uuid)
            }.setNegativeButton(R.string.cancel) { _, _ ->
                adapter.closeSwipeAt(position)
            }.setOnCancelListener {
                adapter.closeSwipeAt(position)
            }.show()
    }

    private fun setupToolbar() {
        binding.toolbar.inflateMenu(R.menu.menu_vault)
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_rename -> {
                    showRenameDialog()
                    true
                }
                R.id.action_lock -> {
                    lockAndExit()
                    true
                }
                else -> false
            }
        }

        binding.toolbar.setNavigationOnClickListener { navigateUp() }
    }

    private fun showRenameDialog() {
        val currentGroup = viewModel.currentGroup.value ?: return
        val isRoot = viewModel.canGoBack.value != true
        val titleRes = if (isRoot) R.string.rename_database else R.string.rename_group
        // Pre-fill with what the title shows: the database name at the root, else the folder name.
        val currentName = viewModel.titleFor(currentGroup)

        val input =
            EditText(requireContext()).apply {
                setText(currentName)
                selectAll()
                setSingleLine()
            }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(titleRes)
            .setView(input)
            .setPositiveButton(R.string.rename) { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotBlank() && newName != currentName) {
                    // At the root only the database is renamed; the root folder keeps its name.
                    if (isRoot) {
                        viewModel.renameDatabase(requireContext(), newName)
                    } else {
                        viewModel.renameCurrentGroup(requireContext(), newName)
                    }
                }
            }.setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun lockAndExit() {
        viewModel.lockVault()
        findNavController().popBackStack(R.id.homeFragment, false)
    }

    private fun observeViewModel() {
        viewModel.currentGroup.observe(viewLifecycleOwner) { group ->
            group?.let {
                binding.toolbar.title = viewModel.titleFor(it)
                adapter.setData(it)
            }
        }

        // No arrow at the root: there is nowhere to go up to, and leaving the vault is done with
        // Lock, the bottom bar, or the system Back gesture.
        viewModel.canGoBack.observe(viewLifecycleOwner) { canGoBack ->
            if (canGoBack) {
                binding.toolbar.setNavigationIcon(R.drawable.ic_arrow_back)
            } else {
                binding.toolbar.navigationIcon = null
            }
        }

        viewModel.searchResults.observe(viewLifecycleOwner) { results ->
            val searching = results != null
            val listAdapter = if (searching) searchAdapter else adapter
            if (binding.recyclerViewVault.adapter !== listAdapter) {
                binding.recyclerViewVault.adapter = listAdapter
            }
            searchAdapter.submitList(results.orEmpty())
            binding.textNoResults.isVisible = searching && results.orEmpty().isEmpty()
        }

        viewModel.isSaving.observe(viewLifecycleOwner) { isSaving ->
            binding.loadingIndicator.progressBar.setLoadingState(isSaving)
        }
    }

    private fun setupSearch() {
        // Results update as the user types; the keyboard's search key just puts the keyboard away.
        binding.editSearch.doAfterTextChanged { text -> viewModel.search(text?.toString().orEmpty()) }
        binding.editSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard()
                true
            } else {
                false
            }
        }
    }

    /**
     * Opens a result where it lives: the vault first moves to the result's group, so Back leads
     * to that group's real parent, and an entry edited from here is saved in the right group.
     */
    private fun openSearchResult(result: SearchResultItem) {
        endSearch()
        viewModel.revealGroup(result.groupUuid)
        val item = result.item
        if (item is KeePassEntry) {
            viewModel.selectEntry(item)
            findNavController().navigate(R.id.action_vaultFragment_to_entryDetailsFragment)
        }
    }

    private fun isSearching(): Boolean =
        viewModel.searchResults.value != null || !binding.editSearch.text.isNullOrEmpty()

    /** Empties the search field, which returns the list to the open group, and hides the keyboard. */
    private fun endSearch() {
        binding.editSearch.setText("")
        viewModel.clearSearch()
        binding.editSearch.clearFocus()
        hideKeyboard()
    }

    /** Back and the toolbar arrow: end a search first, otherwise go up a group, or lock at the root. */
    private fun navigateUp() {
        if (isSearching()) {
            endSearch()
        } else if (!viewModel.goBack()) {
            lockAndExit()
        }
    }

    private fun hideKeyboard() {
        requireContext().getSystemService(InputMethodManager::class.java)
            ?.hideSoftInputFromWindow(binding.editSearch.windowToken, 0)
    }

    private fun setupBackNavigation() {
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (viewModel.isSaving.value == true) return
                    navigateUp()
                }
            }
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
