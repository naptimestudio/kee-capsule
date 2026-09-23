package io.github.capsulelabz.keecapsule.ui.home

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.net.toUri
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.data.util.SecurityUtils.toByteArray
import io.github.capsulelabz.keecapsule.databinding.DialogUnlockBinding
import io.github.capsulelabz.keecapsule.ui.util.applySecureFlag
import io.github.capsulelabz.keecapsule.ui.util.setLoadingState
import io.github.capsulelabz.keecapsule.ui.vault.VaultViewModel

class UnlockDialogFragment : DialogFragment() {
    private var _binding: DialogUnlockBinding? = null
    private val binding get() = _binding!!

    private val vaultViewModel: VaultViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = DialogUnlockBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val uriString = arguments?.getString(ARG_FILE_URI)
        val uri = uriString?.toUri()

        binding.buttonUnlock.setOnClickListener {
            val passEditable = binding.passwordInput.text
            if (passEditable.isNullOrEmpty()) {
                Toast.makeText(requireContext(), getString(R.string.password_cannot_be_empty), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val selectedUri = uri ?: return@setOnClickListener

            setUnlockingState(true)

            val passwordBytes = passEditable.toByteArray()
            passEditable.clear()

            vaultViewModel.unlock(
                context = requireContext(),
                uri = selectedUri,
                passwordBytes = passwordBytes,
                onSuccess = {
                    dismiss()
                    findNavController().navigate(R.id.action_homeFragment_to_vaultFragment)
                },
                onError = { errorMessage ->
                    setUnlockingState(false)
                    Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_LONG).show()
                }
            )
        }

        binding.buttonCancel.setOnClickListener {
            dismiss()
        }
    }

    private fun setUnlockingState(isUnlocking: Boolean) {
        isCancelable = !isUnlocking
        binding.loadingIndicator.progressBar.setLoadingState(
            isUnlocking,
            binding.buttonUnlock,
            binding.buttonCancel,
            binding.passwordInput
        )
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.applySecureFlag()
        dialog?.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_FILE_URI = "fileUri"

        fun newInstance(fileUri: Uri): UnlockDialogFragment {
            val frag = UnlockDialogFragment()
            val args = Bundle()
            args.putString(ARG_FILE_URI, fileUri.toString())
            frag.arguments = args
            return frag
        }
    }
}
