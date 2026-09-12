package io.github.capsulelabz.keecapsule.ui.vault

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.data.model.KeePassEntry
import io.github.capsulelabz.keecapsule.data.model.KeePassGroup
import io.github.capsulelabz.keecapsule.databinding.FragmentVaultBinding
import io.github.capsulelabz.keecapsule.ui.util.setLoadingState

class VaultFragment : Fragment() {
    private var _binding: FragmentVaultBinding? = null

    private val binding get() = _binding!!

    private val viewModel: VaultViewModel by activityViewModels()
    private lateinit var adapter: VaultAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentVaultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupToolbar()
        observeViewModel()
        setupBackNavigation()

        binding.fabAdd.setOnClickListener {
            showAddOptions()
        }
    }

    private fun showAddOptions() {
        val options = arrayOf(getString(R.string.add_group), getString(R.string.add_entry))
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.add_entry)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showInputDialog(R.string.add_group) { name -> viewModel.addGroup(requireContext(), name) }
                    1 -> {
                        viewModel.selectEntry(null)
                        findNavController().navigate(R.id.action_vaultFragment_to_entryDetailsFragment)
                    }
                }
            }.show()
    }

    private fun showInputDialog(titleRes: Int, onConfirm: (String) -> Unit) {
        val input = EditText(requireContext())
        input.setSingleLine()
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(titleRes)
            .setView(input)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val text = input.text.toString()
                if (text.isNotBlank()) onConfirm(text)
            }.setNegativeButton(R.string.cancel, null)
            .show()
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

        binding.toolbar.setNavigationOnClickListener {
            if (!viewModel.goBack()) {
                lockAndExit()
            }
        }
    }

    private fun showRenameDialog() {
        val currentGroup = viewModel.currentGroup.value ?: return
        val isRoot = viewModel.canGoBack.value != true
        val titleRes = if (isRoot) R.string.rename_database else R.string.rename_group

        val input =
            EditText(requireContext()).apply {
                setText(currentGroup.name)
                selectAll()
                setSingleLine()
            }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(titleRes)
            .setView(input)
            .setPositiveButton(R.string.rename) { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotBlank() && newName != currentGroup.name) {
                    viewModel.renameCurrentGroup(requireContext(), newName)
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
                binding.toolbar.title = it.name
                adapter.setData(it)
            }
        }

        viewModel.canGoBack.observe(viewLifecycleOwner) { canGoBack ->
            binding.toolbar.setNavigationIcon(R.drawable.ic_arrow_back)
        }

        viewModel.isSaving.observe(viewLifecycleOwner) { isSaving ->
            binding.loadingIndicator.progressBar.setLoadingState(isSaving, binding.fabAdd)
        }
    }

    private fun setupBackNavigation() {
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (viewModel.isSaving.value == true) return
                    if (!viewModel.goBack()) {
                        lockAndExit()
                    }
                }
            }
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
