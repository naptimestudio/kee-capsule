package io.github.capsulelabz.keecapsule.ui.vault

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.setFragmentResult
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme
import io.github.capsulelabz.keecapsule.ui.util.applySecureFlag

/**
 * Hosts [PasswordSheet]. The fragment only exists to provide the bottom-sheet window and
 * the fragment-result contract; everything visual lives in the composable.
 */
class PasswordBottomSheetDialogFragment : BottomSheetDialogFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val initialPassword = arguments?.getString(ARG_INITIAL_PASSWORD).orEmpty()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                KeeCapsuleTheme {
                    PasswordSheet(
                        initialPassword = initialPassword,
                        onUsePassword = { password ->
                            val result = Bundle().apply { putString(RESULT_PASSWORD, password) }
                            setFragmentResult(REQUEST_KEY, result)
                            dismiss()
                        },
                        onClose = { dismiss() }
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.applySecureFlag()

        val dialog = dialog as? BottomSheetDialog
        val bottomSheet = dialog?.findViewById<View>(
            com.google.android.material.R.id.design_bottom_sheet
        )
        if (bottomSheet != null) {
            val behavior = BottomSheetBehavior.from(bottomSheet)
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
            behavior.skipCollapsed = true
        }
    }

    companion object {
        const val REQUEST_KEY = "request_password_edit"
        const val RESULT_PASSWORD = "result_password"
        private const val ARG_INITIAL_PASSWORD = "arg_initial_password"

        fun newInstance(initialPassword: String): PasswordBottomSheetDialogFragment {
            val fragment = PasswordBottomSheetDialogFragment()
            fragment.arguments = Bundle().apply {
                putString(ARG_INITIAL_PASSWORD, initialPassword)
            }
            return fragment
        }
    }
}
