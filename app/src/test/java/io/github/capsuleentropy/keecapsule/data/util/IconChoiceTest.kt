package io.github.capsuleentropy.keecapsule.data.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID

class IconChoiceTest {

    private val image = byteArrayOf(1, 2, 3)
    private val other = byteArrayOf(4, 5, 6)
    private val stored = UUID.randomUUID()
    private val icons = mapOf(stored to image)

    @Test
    fun `picking the image an item already shows is no change`() {
        val choice = IconChoice.New(image.copyOf()).unlessSameAs(image, isDefault = false, icons)

        assertEquals(IconChoice.Unchanged, choice)
    }

    @Test
    fun `a stored icon with the image an item already shows is no change`() {
        val choice = IconChoice.Existing(stored).unlessSameAs(image, isDefault = false, icons)

        assertEquals(IconChoice.Unchanged, choice)
    }

    @Test
    fun `a stored icon with another image is a change`() {
        val choice = IconChoice.Existing(stored).unlessSameAs(other, isDefault = false, icons)

        assertEquals(IconChoice.Existing(stored), choice)
    }

    @Test
    fun `an image for an item without a custom icon is a change`() {
        val choice = IconChoice.New(image).unlessSameAs(null, isDefault = true, icons)

        assertEquals(IconChoice.New(image), choice)
    }

    @Test
    fun `the default for an item that has it is no change`() {
        val choice = IconChoice.Default.unlessSameAs(null, isDefault = true, icons)

        assertEquals(IconChoice.Unchanged, choice)
    }

    @Test
    fun `the default for an item with a custom icon is a change`() {
        val choice = IconChoice.Default.unlessSameAs(image, isDefault = false, icons)

        assertEquals(IconChoice.Default, choice)
    }
}
