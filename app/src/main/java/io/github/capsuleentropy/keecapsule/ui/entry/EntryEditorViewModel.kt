package io.github.capsuleentropy.keecapsule.ui.entry

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import app.keemobile.kotpass.constants.PredefinedIcon
import io.github.capsuleentropy.keecapsule.data.model.CustomField
import io.github.capsuleentropy.keecapsule.data.model.KeePassEntry
import io.github.capsuleentropy.keecapsule.data.model.ProtectedValue
import io.github.capsuleentropy.keecapsule.data.util.CustomFields
import io.github.capsuleentropy.keecapsule.data.util.IconChoice
import io.github.capsuleentropy.keecapsule.data.util.NameError
import io.github.capsuleentropy.keecapsule.data.util.OtpEdit
import io.github.capsuleentropy.keecapsule.data.util.TotpSettings
import io.github.capsuleentropy.keecapsule.data.util.unlessSameAs
import java.util.UUID

/**
 * An extra field as typed so far. [id] is a stable key for its row and its reveal state, as the
 * name can change and the list can be reordered by deleting.
 */
data class CustomFieldDraft(
    val id: Long,
    val name: String = "",
    val value: String = "",
    val isProtected: Boolean = true,
) {
    /** Leaves the value out. */
    override fun toString(): String = "CustomFieldDraft(id=$id, name=$name, isProtected=$isProtected)"

    fun toCustomField() = CustomField(name.trim(), ProtectedValue.fromText(value, isProtected))
}

data class EntryDraft(
    val title: String = "",
    val username: String = "",
    val password: String = "",
    val url: String = "",
    val notes: String = "",
    val customFields: List<CustomFieldDraft> = emptyList(),
    val otp: OtpEdit = OtpEdit.Unchanged(ProtectedValue.EMPTY),
    val icon: IconChoice = IconChoice.Unchanged,
) {
    /** Leaves the password, notes, the custom fields' values and the one-time code's key out. */
    override fun toString(): String =
        "EntryDraft(title=$title, username=$username, url=$url, customFields=$customFields, otp=$otp, icon=$icon)"

    companion object {
        fun from(entry: KeePassEntry) = EntryDraft(
            title = entry.title,
            username = entry.username,
            password = entry.password.reveal(),
            url = entry.url,
            notes = entry.notes,
            customFields = entry.customFields.mapIndexed { index, field ->
                CustomFieldDraft(index.toLong(), field.name, field.value.reveal(), field.value.isProtected)
            },
            otp = OtpEdit.Unchanged(entry.otp),
        )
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

    /**
     * Whether the Advanced section is open. Collapsed when an entry opens, and kept as it is when
     * switching between viewing and editing, and through rotation.
     */
    var advancedExpanded by mutableStateOf(false)

    private var original = EntryDraft()
    private var originalIcon: ByteArray? = null
    private var hasDefaultIcon = true
    private var started = false
    private var nextFieldId = 0L

    fun start(entry: KeePassEntry?) {
        if (started) return
        started = true
        if (entry == null) beginEditing(null)
    }

    fun beginEditing(entry: KeePassEntry?) {
        original = entry?.let(EntryDraft::from) ?: EntryDraft()
        originalIcon = entry?.customIcon
        hasDefaultIcon = entry == null || (entry.customIcon == null && entry.iconIndex == PredefinedIcon.Key.ordinal)
        draft = original
        nextFieldId = original.customFields.size.toLong()
        isEditing = true
    }

    /** Picking the icon the entry already has is not a change, so Save stays as it was. */
    fun setIcon(choice: IconChoice, icons: Map<UUID, ByteArray>) {
        draft = draft.copy(icon = choice.unlessSameAs(originalIcon, hasDefaultIcon, icons))
    }

    fun addField() {
        draft = draft.copy(customFields = draft.customFields + CustomFieldDraft(id = nextFieldId++))
    }

    /**
     * Sets up or changes the one-time code. The same settings the entry started with keep the
     * stored code as it was, so Done without a change is not a change.
     */
    fun setOtp(settings: TotpSettings) {
        val unchanged = settings == original.otp.settingsOrNull()
        draft = draft.copy(otp = if (unchanged) original.otp else OtpEdit.Set(settings))
    }

    /**
     * Removes the one-time code when the entry is saved. If the entry started without one, this
     * only undoes setting one up, so KeePassXC's older fields stay.
     */
    fun removeOtp() {
        draft = draft.copy(otp = if (original.otp.isPresent()) OtpEdit.Removed else original.otp)
    }

    /**
     * Ends edit mode and drops the draft with its password and custom fields.
     */
    fun stopEditing() {
        isEditing = false
        original = EntryDraft()
        originalIcon = null
        hasDefaultIcon = true
        draft = original
        nextFieldId = 0L
    }

    val hasChanges: Boolean get() = draft != original

    /** Why each custom field's name cannot be saved, in the draft's order; null where it is fine. */
    val fieldErrors: List<NameError?> get() = CustomFields.nameErrors(draft.customFields.map { it.name })

    val canSave: Boolean get() = draft.title.isNotBlank() && hasChanges && fieldErrors.all { it == null }
}
