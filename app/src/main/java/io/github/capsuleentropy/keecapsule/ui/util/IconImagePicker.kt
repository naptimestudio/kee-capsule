package io.github.capsuleentropy.keecapsule.ui.util

import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.ui.applock.AppLockViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Some photo pickers cover the app and stop the activity, so the locks are held while one is open.
 * Create it while [fragment] is being constructed, as with any activity result.
 */
internal class IconImagePicker(private val fragment: Fragment, private val onPicked: (ByteArray) -> Unit) {
    private val appLockViewModel: AppLockViewModel by fragment.activityViewModels()

    private val launcher = fragment.registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        appLockViewModel.holdLock = false
        if (uri == null) return@registerForActivityResult
        val context = fragment.requireContext().applicationContext
        fragment.viewLifecycleOwner.lifecycleScope.launch {
            val bytes = withContext(Dispatchers.IO) { IconImage.read(context, uri) }
            if (bytes == null) {
                Toast.makeText(context, R.string.error_read_image, Toast.LENGTH_SHORT).show()
            } else {
                onPicked(bytes)
            }
        }
    }

    fun launch() {
        appLockViewModel.holdLock = true
        launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
}
