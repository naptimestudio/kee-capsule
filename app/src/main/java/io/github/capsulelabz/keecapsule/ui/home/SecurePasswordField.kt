package io.github.capsulelabz.keecapsule.ui.home

import android.content.Context
import android.graphics.Typeface
import android.text.Editable
import android.text.InputType
import android.text.method.PasswordTransformationMethod
import android.util.TypedValue
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.widget.doAfterTextChanged
import io.github.capsulelabz.keecapsule.data.util.SecurityUtils.toByteArray
import io.github.capsulelabz.keecapsule.ui.components.PasswordVisibilityToggle
import io.github.capsulelabz.keecapsule.ui.theme.KeeCapsuleTheme
import java.nio.CharBuffer

/**
 * What a [SecurePasswordField] has typed in it. The password stays inside a classic [EditText]
 * and is never copied into Compose state or a String, so it can be overwritten once it is no
 * longer needed. Create it with [rememberSecurePasswordState].
 */
@Stable
internal class SecurePasswordState(context: Context) {
    /** Whether anything is typed; the only thing about the password that Compose observes. */
    var hasText by mutableStateOf(false)
        private set

    internal val input = EditText(context).apply {
        // A password must not be written to the saved state.
        isSaveEnabled = false
        doAfterTextChanged { hasText = !it.isNullOrEmpty() }
    }

    /** The password as UTF-8 bytes. The field is wiped; wiping the bytes is the caller's job. */
    fun takeBytes(): ByteArray {
        val bytes = input.text.toByteArray()
        wipe()
        return bytes
    }

    fun wipe() = input.text.wipe()

    fun matches(other: SecurePasswordState): Boolean = input.text.contentEquals(other.input.text)

    /** Moves the cursor here and opens the keyboard. */
    fun focus() {
        input.requestFocus()
        input.post {
            val keyboard = input.context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            keyboard.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT)
        }
    }
}

/** A [SecurePasswordState] that is wiped when it leaves the screen, e.g. on cancel or dismiss. */
@Composable
internal fun rememberSecurePasswordState(): SecurePasswordState {
    val context = LocalContext.current
    val state = remember { SecurePasswordState(context) }
    DisposableEffect(state) {
        onDispose { state.wipe() }
    }
    return state
}

/**
 * A password field that looks like FlatTextField but can be wiped: the same rounded card, white
 * to stand out on a dialog, and show/hide toggle around a classic [EditText]. A Compose text field holds its text in immutable
 * Strings, which stay in memory until the garbage collector gets to them.
 *
 * @param onImeAction Called for the keyboard's action key. When null the key does its default:
 *  Next moves to the following field and Done closes the keyboard.
 */
@Composable
internal fun SecurePasswordField(
    state: SecurePasswordState,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: (() -> Unit)? = null
) {
    val textColour = MaterialTheme.colorScheme.onSurface.toArgb()
    val hintColour = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val verticalPadding = with(LocalDensity.current) { 18.dp.roundToPx() }

    var visible by remember { mutableStateOf(false) }
    val currentOnImeAction by rememberUpdatedState(onImeAction)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(start = 16.dp, end = 4.dp)
    ) {
        AndroidView(
            factory = {
                state.input.apply {
                    (parent as? ViewGroup)?.removeView(this)
                    background = null
                    setPadding(0, verticalPadding, 0, verticalPadding)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                    setTextColor(textColour)
                    setHintTextColor(hintColour)
                    setSingleLine()
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                    // A password input type switches to monospace; keep the app's font.
                    typeface = Typeface.DEFAULT
                    setOnEditorActionListener { _, _, _ ->
                        val action = currentOnImeAction
                        action?.invoke()
                        action != null
                    }
                }
            },
            update = { input ->
                input.isEnabled = enabled
                input.hint = placeholder
                input.imeOptions = EditorInfoCompat.IME_FLAG_NO_PERSONALIZED_LEARNING or
                    if (imeAction == ImeAction.Next) EditorInfo.IME_ACTION_NEXT else EditorInfo.IME_ACTION_DONE
                val transformation = if (visible) null else PasswordTransformationMethod.getInstance()
                if (input.transformationMethod !== transformation) {
                    // Changing the transformation sends the cursor back to the start.
                    val cursor = input.selectionEnd
                    input.transformationMethod = transformation
                    input.setSelection(cursor)
                }
            },
            modifier = Modifier.weight(1f)
        )
        PasswordVisibilityToggle(
            visible = visible,
            onToggle = { visible = !visible },
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Overwrites the typed characters before removing them. clear() alone only marks the buffer as
 * empty and leaves the characters in memory.
 */
private fun Editable.wipe() {
    replace(0, length, CharBuffer.wrap(CharArray(length)))
    clear()
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F9, widthDp = 360, name = "Empty, then disabled")
@Composable
private fun SecurePasswordFieldPreview() {
    KeeCapsuleTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SecurePasswordField(state = rememberSecurePasswordState(), placeholder = "Password")
            SecurePasswordField(state = rememberSecurePasswordState(), placeholder = "Password", enabled = false)
        }
    }
}
