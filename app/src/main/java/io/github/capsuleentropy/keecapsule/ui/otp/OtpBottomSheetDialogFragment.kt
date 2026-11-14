package io.github.capsuleentropy.keecapsule.ui.otp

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
import io.github.capsuleentropy.keecapsule.ui.theme.KeeCapsuleTheme
import io.github.capsuleentropy.keecapsule.ui.util.applySecureFlag

/**
 * Hosts [OtpSheet]. The fragment only exists to provide the bottom-sheet window; everything
 * visual lives in the composable, and the key lives in [OtpSheetViewModel], which this shares with
 * the entry screen so it never passes through saved state.
 */
class OtpBottomSheetDialogFragment : BottomSheetDialogFragment() {
    private val viewModel: OtpSheetViewModel by viewModels(ownerProducer = { requireParentFragment() })

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Android brings the sheet back after killing the process, but the key is gone.
        // Rotation keeps the view model, so it is still open then.
        if (!viewModel.isOpen) dismissAllowingStateLoss()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                KeeCapsuleTheme {
                    OtpSheet(
                        keyText = viewModel.keyText,
                        onKeyChange = viewModel::onKeyChange,
                        keyInvalid = viewModel.keyInvalid,
                        periodText = viewModel.periodText,
                        onPeriodChange = viewModel::onPeriodChange,
                        digits = viewModel.digits,
                        onDigitsChange = viewModel::onDigitsChange,
                        algorithm = viewModel.algorithm,
                        onAlgorithmChange = viewModel::onAlgorithmChange,
                        optionsExpanded = viewModel.optionsExpanded,
                        onToggleOptions = { viewModel.optionsExpanded = !viewModel.optionsExpanded },
                        result = viewModel.result,
                        onDone = {
                            viewModel.choose()
                            dismiss()
                        },
                        onClose = { dismiss() },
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

    // Also called when the sheet is torn down for a rotation. The key is kept then, and goes once
    // the sheet is really closed.
    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        if (activity?.isChangingConfigurations != true) viewModel.close()
    }
}
