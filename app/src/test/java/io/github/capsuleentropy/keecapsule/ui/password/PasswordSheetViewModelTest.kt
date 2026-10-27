package io.github.capsuleentropy.keecapsule.ui.password

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordSheetViewModelTest {

    @Test
    fun isOpen_falseBeforeOpen() {
        assertFalse(PasswordSheetViewModel().isOpen)
    }

    @Test
    fun open_seedsEditedPasswordAndGenerates() {
        val viewModel = PasswordSheetViewModel()
        viewModel.open("abc")

        assertTrue(viewModel.isOpen)
        assertEquals("abc", viewModel.editedPassword)
        assertEquals(20, viewModel.config.length)
        assertEquals(20, viewModel.generatedPassword.length)
    }

    @Test
    fun updateConfig_generatesWithNewLength() {
        val viewModel = PasswordSheetViewModel()
        viewModel.open("abc")
        viewModel.updateConfig(viewModel.config.copy(length = 12))

        assertEquals(12, viewModel.generatedPassword.length)
    }

    @Test
    fun regenerate_keepsConfig() {
        val viewModel = PasswordSheetViewModel()
        viewModel.open("abc")
        val config = viewModel.config
        viewModel.regenerate()

        assertEquals(config, viewModel.config)
        assertEquals(20, viewModel.generatedPassword.length)
    }

    @Test
    fun close_dropsPasswords() {
        val viewModel = PasswordSheetViewModel()
        viewModel.open("abc")
        viewModel.close()

        assertFalse(viewModel.isOpen)
        assertEquals("", viewModel.editedPassword)
        assertEquals("", viewModel.generatedPassword)
    }

    @Test
    fun close_keepsChosenPassword() {
        val viewModel = PasswordSheetViewModel()
        viewModel.open("abc")
        viewModel.choose("secret")
        viewModel.close()

        assertEquals("secret", viewModel.chosenPassword.value)
    }

    @Test
    fun choose_isAvailableUntilConsumed() {
        val viewModel = PasswordSheetViewModel()
        viewModel.choose("secret")
        assertEquals("secret", viewModel.chosenPassword.value)

        viewModel.consumeChosen()
        assertNull(viewModel.chosenPassword.value)
    }
}
