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
import io.github.capsulelabz.keecapsule.databinding.DialogCreateDatabaseBinding
import io.github.capsulelabz.keecapsule.ui.util.setLoadingState
import io.github.capsulelabz.keecapsule.ui.vault.VaultViewModel

class CreateDatabaseDialogFragment : DialogFragment() {
    private var _binding: DialogCreateDatabaseBinding? = null
    private val binding get() = _binding!!

    private val vaultViewModel: VaultViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = DialogCreateDatabaseBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val uriString = arguments?.getString(ARG_FILE_URI)
        val uri = uriString?.toUri()

        binding.buttonCreate.setOnClickListener {
            val dbName =
                binding.inputDbName.text
                    .toString()
                    .trim()
            val password = binding.inputPassword.text.toString()
            val confirmPassword = binding.inputConfirmPassword.text.toString()
            val selectedUri = uri ?: return@setOnClickListener

            if (dbName.isEmpty()) {
                Toast.makeText(requireContext(), getString(R.string.title), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                Toast.makeText(requireContext(), getString(R.string.password_cannot_be_empty), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password != confirmPassword) {
                Toast.makeText(requireContext(), getString(R.string.passwords_do_not_match), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            setLoadingState(true)

            vaultViewModel.createVault(
                context = requireContext(),
                uri = selectedUri,
                databaseName = dbName,
                password = password,
                onSuccess = {
                    dismiss()
                    findNavController().navigate(R.id.action_homeFragment_to_vaultFragment)
                },
                onError = { errorMessage ->
                    setLoadingState(false)
                    Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_LONG).show()
                }
            )
        }

        binding.buttonCancel.setOnClickListener {
            dismiss()
        }
    }

    private fun setLoadingState(isLoading: Boolean) {
        isCancelable = !isLoading
        binding.loadingIndicator.progressBar.setLoadingState(
            isLoading,
            binding.buttonCreate,
            binding.buttonCancel,
            binding.inputDbName,
            binding.inputPassword,
            binding.inputConfirmPassword
        )
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_FILE_URI = "fileUri"

        fun newInstance(fileUri: Uri): CreateDatabaseDialogFragment {
            val frag = CreateDatabaseDialogFragment()
            val args = Bundle()
            args.putString(ARG_FILE_URI, fileUri.toString())
            frag.arguments = args
            return frag
        }
    }
}
