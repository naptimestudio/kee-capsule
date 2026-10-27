package io.github.capsuleentropy.keecapsule.ui.password

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import io.github.capsuleentropy.keecapsule.data.util.PasswordGenerator
import io.github.capsuleentropy.keecapsule.data.util.PasswordGeneratorConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The password sheet's state: the entry's password as edited, the generated one, the generator
 * settings and the password the user chose.
 *
 * Scoped to the entry screen, so the sheet keeps its state through rotation. It is kept in memory
 * only, never in saved instance state or a fragment argument or result, so no password is written
 * out with the app's state. After the process is killed the vault is locked anyway, so there would
 * be nothing to go back to.
 */
class PasswordSheetViewModel : ViewModel() {
    /** True from [open] until the sheet is really closed. A rotation does not close it. */
    var isOpen by mutableStateOf(false)
        private set

    var editedPassword by mutableStateOf("")

    var generatedPassword by mutableStateOf("")
        private set

    var config by mutableStateOf(PasswordGeneratorConfig(length = DEFAULT_LENGTH))
        private set

    private val _chosenPassword = MutableStateFlow<String?>(null)

    /** The password picked with "Use password", until [consumeChosen] is called. */
    val chosenPassword: StateFlow<String?> = _chosenPassword

    /** Starts a new opening of the sheet from [initialPassword] and the default settings. */
    fun open(initialPassword: String) {
        editedPassword = initialPassword
        config = PasswordGeneratorConfig(length = DEFAULT_LENGTH)
        generatedPassword = PasswordGenerator.generate(config)
        isOpen = true
    }

    /** Drops the passwords once the sheet is gone. */
    fun close() {
        editedPassword = ""
        generatedPassword = ""
        isOpen = false
    }

    fun updateConfig(newConfig: PasswordGeneratorConfig) {
        config = newConfig
        generatedPassword = PasswordGenerator.generate(newConfig)
    }

    /** A new password from unchanged settings. */
    fun regenerate() {
        generatedPassword = PasswordGenerator.generate(config)
    }

    fun choose(password: String) {
        _chosenPassword.value = password
    }

    fun consumeChosen() {
        _chosenPassword.value = null
    }

    private companion object {
        const val DEFAULT_LENGTH = 20
    }
}
