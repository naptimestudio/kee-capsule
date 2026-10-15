package io.github.capsulelabz.keecapsule.ui.password

import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.viewModels
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme
import io.github.capsulelabz.keecapsule.ui.util.applySecureFlag

/**
 * Hosts [PasswordSheet]. The fragment only exists to provide the bottom-sheet window; everything
 * visual lives in the composable, and the passwords live in [PasswordSheetViewModel], which this
 * shares with the entry screen so they never pass through saved state.
 */
class PasswordBottomSheetDialogFragment : BottomSheetDialogFragment() {
    private val viewModel: PasswordSheetViewModel by viewModels(ownerProducer = { requireParentFragment() })

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Android brings the sheet back after killing the process, but the passwords are gone.
        // Rotation keeps the view model, so it is still open then.
        if (!viewModel.isOpen) dismissAllowingStateLoss()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                KeeCapsuleTheme {
                    PasswordSheet(
                        editedPassword = viewModel.editedPassword,
                        onEditedPasswordChange = { viewModel.editedPassword = it },
                        generatedPassword = viewModel.generatedPassword,
                        config = viewModel.config,
                        onConfigChange = viewModel::updateConfig,
                        onRegenerate = viewModel::regenerate,
                        onUsePassword = { password ->
                            viewModel.choose(password)
                            dismiss()
                        },
                        onClose = { dismiss() }
                    )
                }
            }
        }

    override fun onStart() {
        super.onStart()
        // The sheet has its own window, which the activity's FLAG_SECURE does not cover.
        dialog?.window?.applySecureFlag()
        // Fully open straight away, skipping the half-open state.
        (dialog as? BottomSheetDialog)?.behavior?.apply {
            state = BottomSheetBehavior.STATE_EXPANDED
            skipCollapsed = true
        }
    }

    // Also called when the sheet is torn down for a rotation. The passwords are kept then, and go
    // once the sheet is really closed.
    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        if (activity?.isChangingConfigurations != true) viewModel.close()
    }
}
