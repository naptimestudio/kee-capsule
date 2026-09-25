package io.github.capsulelabz.keecapsule.ui.util

import android.view.View
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

/**
 * Call from onStart(). Marks the sheet's own window FLAG_SECURE (a dialog does not inherit the
 * activity's flag) and opens the sheet fully expanded, skipping the half-open state.
 */
fun BottomSheetDialogFragment.secureAndExpand() {
    dialog?.window?.applySecureFlag()

    val bottomSheet = (dialog as? BottomSheetDialog)
        ?.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        ?: return
    BottomSheetBehavior.from(bottomSheet).apply {
        state = BottomSheetBehavior.STATE_EXPANDED
        skipCollapsed = true
    }
}
