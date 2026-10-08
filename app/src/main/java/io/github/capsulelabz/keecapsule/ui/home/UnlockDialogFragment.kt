package io.github.capsulelabz.keecapsule.ui.home

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.net.toUri
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme
import io.github.capsulelabz.keecapsule.ui.util.applySecureFlag
import io.github.capsulelabz.keecapsule.ui.vault.VaultViewModel

class UnlockDialogFragment : DialogFragment() {
    private val vaultViewModel: VaultViewModel by activityViewModels()

    private var isUnlocking by mutableStateOf(false)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                KeeCapsuleTheme {
                    UnlockDialogContent(
                        isUnlocking = isUnlocking,
                        onUnlock = ::unlock,
                        onCancel = ::dismiss
                    )
                }
            }
        }

    private fun unlock(passwordBytes: ByteArray) {
        val uri = arguments?.getString(ARG_FILE_URI)?.toUri()
        if (uri == null) {
            passwordBytes.fill(0)
            return
        }

        setUnlockingState(true)

        vaultViewModel.unlock(
            context = requireContext(),
            uri = uri,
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

    private fun setUnlockingState(unlocking: Boolean) {
        isCancelable = !unlocking
        isUnlocking = unlocking
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.applySecureFlag()
        dialog?.window?.setBackgroundDrawableResource(R.drawable.bg_dialog_rounded)
        dialog?.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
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
