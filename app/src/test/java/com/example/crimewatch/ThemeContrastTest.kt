package com.example.crimewatch

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.crimewatch.ui.theme.Grey
import com.example.crimewatch.ui.theme.GreyDark
import com.example.crimewatch.ui.theme.Mist
import com.example.crimewatch.ui.theme.Navy
import com.example.crimewatch.ui.theme.RedOnDark
import com.example.crimewatch.ui.theme.SafetyRed
import com.example.crimewatch.ui.theme.Slate
import com.example.crimewatch.ui.theme.White
import org.junit.Assert.assertTrue
import org.junit.Test

/*
 * Local unit test: checks that text colours in both themes meet the
 * WCAG AA contrast ratio of 4.5:1 against the background they sit on,
 * so every screen stays readable in light and dark mode.
 */
class ThemeContrastTest {

    // WCAG contrast ratio: (lighter + 0.05) / (darker + 0.05)
    private fun contrast(a: Color, b: Color): Double {
        val l1 = a.luminance().toDouble()
        val l2 = b.luminance().toDouble()
        return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
    }

    private fun assertReadable(name: String, text: Color, background: Color) {
        val ratio = contrast(text, background)
        assertTrue("$name contrast is $ratio, needs 4.5", ratio >= 4.5)
    }

    @Test
    fun lightThemeTextIsReadable() {
        assertReadable("Heading on background", Navy, Mist)
        assertReadable("Card title on card", Navy, White)
        assertReadable("Secondary text on card", GreyDark, White)
        assertReadable("Category label on card", SafetyRed, White)
        assertReadable("Button text on red button", White, SafetyRed)
    }

    @Test
    fun darkThemeTextIsReadable() {
        assertReadable("Heading on background", White, Navy)
        assertReadable("Card title on card", White, Slate)
        assertReadable("Secondary text on card", Grey, Slate)
        assertReadable("Category label on card", RedOnDark, Slate)
        assertReadable("Button text on red button", White, SafetyRed)
    }
}