package io.github.capsuleentropy.keecapsule.ui.otp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import io.github.capsuleentropy.keecapsule.data.util.Totp
import io.github.capsuleentropy.keecapsule.data.util.TotpAlgorithm
import io.github.capsuleentropy.keecapsule.data.util.TotpSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The one-time code sheet's state: the key as typed, the options and the settings the user chose.
 *
 * Scoped to the entry screen, so the sheet keeps its state through rotation. It is kept in memory
 * only, never in saved instance state or a fragment argument or result, so no key is written out
 * with the app's state. After the process is killed the vault is locked anyway, so there would be
 * nothing to go back to.
 */
class OtpSheetViewModel : ViewModel() {
    /** True from [open] until the sheet is really closed. A rotation does not close it. */
    var isOpen by mutableStateOf(false)
        private set

    /** The key or link as typed. A pasted link is replaced by its key, so the key is held once. */
    var keyText by mutableStateOf("")
        private set

    /** The period as typed, so a half-typed or empty number can be shown as it is. */
    var periodText by mutableStateOf(Totp.DEFAULT_PERIOD.toString())
        private set

    var digits by mutableStateOf(Totp.DEFAULT_DIGITS)
        private set

    var algorithm by mutableStateOf(TotpAlgorithm.SHA1)
        private set

    var optionsExpanded by mutableStateOf(false)

    private val _chosen = MutableStateFlow<TotpSettings?>(null)

    /** The settings picked with Done, until [consumeChosen] is called. */
    val chosen: StateFlow<TotpSettings?> = _chosen

    /** The period, or null while [periodText] is not a number from 1 to 86400. */
    val period: Int?
        get() = periodText.trim().toIntOrNull()?.takeIf { it in 1..Totp.MAX_PERIOD }

    /** Whether something has been typed that is not a usable key, so an error is due. */
    val keyInvalid: Boolean get() = keyText.isNotBlank() && !Totp.isValidKey(keyText)

    /** The settings to save, or null while the key or the period is not valid. Disables Done. */
    val result: TotpSettings?
        get() {
            val validPeriod = period ?: return null
            if (!Totp.isValidKey(keyText)) return null
            return TotpSettings(Totp.normaliseKey(keyText), validPeriod, digits, algorithm)
        }

    /** Starts a new opening of the sheet, filled in from [existing], or empty and with the defaults. */
    fun open(existing: TotpSettings?) {
        keyText = existing?.secret ?: ""
        periodText = (existing?.period ?: Totp.DEFAULT_PERIOD).toString()
        digits = existing?.digits ?: Totp.DEFAULT_DIGITS
        algorithm = existing?.algorithm ?: TotpAlgorithm.SHA1
        optionsExpanded = false
        isOpen = true
    }

    /** Drops the key once the sheet is gone. */
    fun close() {
        keyText = ""
        periodText = Totp.DEFAULT_PERIOD.toString()
        isOpen = false
    }

    /** A pasted link that can be read replaces the text with its key and fills in the options. */
    fun onKeyChange(text: String) {
        val link = if (text.trim().startsWith("otpauth://", ignoreCase = true)) Totp.parse(text) else null
        if (link == null) {
            keyText = text
            return
        }
        keyText = link.secret
        periodText = link.period.toString()
        digits = link.digits
        algorithm = link.algorithm
    }

    fun onPeriodChange(text: String) {
        periodText = text.filter { it.isDigit() }.take(PERIOD_MAX_CHARS)
    }

    fun onDigitsChange(value: Int) {
        digits = value
    }

    fun onAlgorithmChange(value: TotpAlgorithm) {
        algorithm = value
    }

    /** Picks [result], if it is valid. */
    fun choose() {
        _chosen.value = result
    }

    fun consumeChosen() {
        _chosen.value = null
    }

    private companion object {
        const val PERIOD_MAX_CHARS = 5
    }
}
