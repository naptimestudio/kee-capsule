package io.github.capsulelabz.keecapsule.ui.vault

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.databinding.FragmentEntryDetailsBinding
import io.github.capsulelabz.keecapsule.ui.util.setLoadingState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class EntryDetailsFragment : Fragment() {
    private var _binding: FragmentEntryDetailsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: VaultViewModel by activityViewModels()
    private var isInitialLoad = true

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentEntryDetailsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupBackHandling()

        binding.toolbar.setNavigationOnClickListener {
            if (viewModel.isSaving.value != true) {
                findNavController().popBackStack()
            }
        }

        binding.buttonExit.setOnClickListener {
            if (viewModel.isSaving.value != true) {
                findNavController().popBackStack()
            }
        }

        binding.buttonCopyUsername.setOnClickListener {
            copyToClipboard("Username", binding.editUsername.text.toString())
        }

        binding.buttonEditPassword.setOnClickListener {
            val currentPassword = binding.editPassword.text?.toString().orEmpty()
            val bottomSheet = PasswordBottomSheetDialogFragment.newInstance(currentPassword)
            bottomSheet.show(childFragmentManager, "PasswordBottomSheetDialogFragment")
        }

        childFragmentManager.setFragmentResultListener(
            PasswordBottomSheetDialogFragment.REQUEST_KEY,
            viewLifecycleOwner
        ) { _, bundle ->
            val newPassword = bundle.getString(PasswordBottomSheetDialogFragment.RESULT_PASSWORD)
            if (newPassword != null) {
                binding.editPassword.setText(newPassword)
            }
        }

        binding.buttonCopyPassword.setOnClickListener {
            copyToClipboard("Password", binding.editPassword.text.toString())
        }

        binding.buttonSave.setOnClickListener {
            Log.d("EntryDetailsFragment", "Save button clicked")
            updateEntry()
        }

        viewModel.selectedEntry.observe(viewLifecycleOwner) { entry ->
            isInitialLoad = true
            if (entry != null) {
                binding.toolbar.title = getString(R.string.entry_details)
                binding.editTitle.setText(entry.title)
                binding.editUsername.setText(entry.username)
                binding.editPassword.setText(entry.password)
                binding.editUrl.setText(entry.url)
                binding.editNotes.setText(entry.notes)
                binding.buttonSave.visibility = View.GONE
            } else {
                binding.toolbar.title = getString(R.string.add_entry)
                binding.editTitle.setText("")
                binding.editUsername.setText("")
                binding.editPassword.setText("")
                binding.editUrl.setText("")
                binding.editNotes.setText("")
                binding.buttonSave.visibility = View.VISIBLE
            }
            isInitialLoad = false
        }

        viewModel.isSaving.observe(viewLifecycleOwner) { isSaving ->
            binding.loadingIndicator.progressBar.setLoadingState(
                isSaving,
                binding.buttonSave,
                binding.buttonExit,
                binding.editTitle,
                binding.editUsername,
                binding.editPassword,
                binding.editUrl,
                binding.editNotes,
                binding.buttonCopyUsername,
                binding.buttonEditPassword,
                binding.buttonCopyPassword
            )
        }

        setupTextChangeListeners()
    }

    private fun setupBackHandling() {
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (viewModel.isSaving.value != true) {
                        isEnabled = false
                        requireActivity().onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        )
    }

    private fun setupTextChangeListeners() {
        val watcher: (CharSequence?, Int, Int, Int) -> Unit = { _, _, _, _ ->
            if (!isInitialLoad) {
                updateSaveButtonVisibility()
            }
        }

        binding.editTitle.addTextChangedListener(onTextChanged = watcher)
        binding.editUsername.addTextChangedListener(onTextChanged = watcher)
        binding.editPassword.addTextChangedListener(onTextChanged = watcher)
        binding.editUrl.addTextChangedListener(onTextChanged = watcher)
        binding.editNotes.addTextChangedListener(onTextChanged = watcher)
    }

    private fun updateSaveButtonVisibility() {
        val original = viewModel.selectedEntry.value
        if (original == null) {
            val hasTitle =
                binding.editTitle.text
                    .toString()
                    .isNotBlank()
            binding.buttonSave.visibility = if (hasTitle) View.VISIBLE else View.GONE
            return
        }

        val hasChanges =
            binding.editTitle.text.toString() != original.title ||
                binding.editUsername.text.toString() != original.username ||
                binding.editPassword.text.toString() != original.password ||
                binding.editUrl.text.toString() != original.url ||
                binding.editNotes.text.toString() != original.notes

        binding.buttonSave.visibility = if (hasChanges) View.VISIBLE else View.GONE
    }

    private fun copyToClipboard(label: String, text: String) {
        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(requireContext(), "$label copied to clipboard (will clear in 15s)", Toast.LENGTH_SHORT).show()

        scheduleClipboardClear()
    }

    private fun scheduleClipboardClear() {
        clearClipboardJob?.cancel()

        val appContext = activity?.applicationContext ?: return
        clearClipboardJob =
            activity?.lifecycleScope?.launch {
                delay(15000)
                val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
                Toast.makeText(appContext, "Clipboard cleared for security", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateEntry() {
        val original = viewModel.selectedEntry.value
        val titleText =
            binding.editTitle.text
                .toString()
                .trim()
        if (titleText.isEmpty()) {
            Toast.makeText(requireContext(), "Title cannot be empty", Toast.LENGTH_SHORT).show()
            return
        }

        viewModel.saveEntry(
            context = requireContext(),
            uuidString = original?.uuid,
            newTitle = titleText,
            newUsername = binding.editUsername.text.toString(),
            newPassword = binding.editPassword.text.toString(),
            newUrl = binding.editUrl.text.toString(),
            newNotes = binding.editNotes.text.toString(),
            onComplete = { success ->
                if (success) {
                    findNavController().popBackStack()
                }
            }
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private var clearClipboardJob: Job? = null
    }
}
