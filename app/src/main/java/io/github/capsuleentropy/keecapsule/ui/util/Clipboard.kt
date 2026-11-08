package io.github.capsuleentropy.keecapsule.ui.util

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import io.github.capsuleentropy.keecapsule.R
import io.github.capsuleentropy.keecapsule.service.ClipboardClearService

/**
 * Copies [value] to the clipboard, tells the user with a toast naming [label], and schedules the
 * clipboard clear. A [sensitive] value is marked so that Android hides it in its copy preview.
 */
fun Context.copyToClipboard(label: String, value: String, sensitive: Boolean) {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, value)
    if (sensitive) {
        // Keeps the value out of the system's clipboard preview and keyboard suggestions.
        val key = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ClipDescription.EXTRA_IS_SENSITIVE
        } else {
            "android.content.extra.IS_SENSITIVE"
        }
        clip.description.extras = PersistableBundle().apply { putBoolean(key, true) }
    }
    clipboard.setPrimaryClip(clip)
    Toast.makeText(this, getString(R.string.copied_to_clipboard, label), Toast.LENGTH_SHORT).show()
    ClipboardClearService.start(this)
}
