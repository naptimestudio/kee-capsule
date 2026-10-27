package io.github.capsuleentropy.keecapsule.ui.entry

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import io.github.capsuleentropy.keecapsule.data.model.KeePassEntry

/** The editable fields of an entry. */
data class EntryDraft(
    val title: String = "",
    val username: String = "",
    val password: String = "",
    val url: String = "",
    val notes: String = "",
) {
    /** Leaves the password and notes out. */
    override fun toString(): String = "EntryDraft(title=$title, username=$username, url=$url)"

    companion object {
        fun from(entry: KeePassEntry) =
            EntryDraft(entry.title, entry.username, entry.password.reveal(), entry.url, entry.notes)
    }
}

/**
 * The entry screen's edit state: whether it is editing, and the fields as typed so far.
 *
 * Scoped to the entry screen, so a half-typed edit survives rotation. It is kept in memory only,
 * never in saved instance state, so the typed password is not written out with the app's state.
 * After the process is killed the vault is locked anyway, so there would be nothing to go back to.
 */
class EntryEditorViewModel : ViewModel() {
    var isEditing by mutableStateOf(false)
        private set

    var draft by mutableStateOf(EntryDraft())

    /** The draft's starting point, to tell whether anything was changed. */
    private var original = EntryDraft()
    private var started = false

    /** Called when the screen opens. A new entry ([entry] null) starts in edit mode. */
    fun start(entry: KeePassEntry?) {
        if (started) return
        started = true
        if (entry == null) beginEditing(null)
    }

    fun beginEditing(entry: KeePassEntry?) {
        original = entry?.let(EntryDraft::from) ?: EntryDraft()
        draft = original
        isEditing = true
    }

    /** Ends edit mode, saved or cancelled, and drops the draft with its password. */
    fun stopEditing() {
        isEditing = false
        original = EntryDraft()
        draft = original
    }

    val hasChanges: Boolean get() = draft != original

    val canSave: Boolean get() = draft.title.isNotBlank() && hasChanges
}
