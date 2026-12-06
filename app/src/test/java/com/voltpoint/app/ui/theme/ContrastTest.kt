package com.voltpoint.app.ui.theme

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class ContrastTest {

    private fun channel(c: Int): Double {
        val s = c / 255.0
        return if (s <= 0.04045) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(rgb: Int): Double =
        0.2126 * channel(rgb shr 16 and 0xFF) + 0.7152 * channel(rgb shr 8 and 0xFF) + 0.0722 * channel(rgb and 0xFF)

    private fun ratio(a: Int, b: Int): Double {
        val (l1, l2) = luminance(a) to luminance(b)
        return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
    }

    private fun assertContrast(name: String, fg: Int, bg: Int, min: Double) {
        val r = ratio(fg, bg)
        assertTrue("$name: %.2f < %.1f".format(r, min), r >= min)
    }

    @Test
    fun `text colors meet AA`() = with(Palette) {
        assertContrast("основний текст / фон", Text, Background, 4.5)
        assertContrast("основний текст / поверхня", Text, Surface, 4.5)
        assertContrast("другорядний текст / поверхня", TextSecondary, Surface, 4.5)
        assertContrast("другорядний текст / фон", TextSecondary, Background, 4.5)
        assertContrast("текст кнопки / AccentDark", White, AccentDark, 4.5)
        assertContrast("посилання AccentDark / поверхня", AccentDark, Surface, 4.5)
        assertContrast("вибраний пункт меню / індикатор", AccentDark, AccentContainer, 4.5)
        assertContrast("текст помилки / поверхня", ErrorText, Surface, 4.5)
        assertContrast("текст помилки / контейнер", ErrorText, ErrorContainer, 4.5)
        assertContrast("текст попередження / контейнер", WarningText, WarningContainer, 4.5)
        assertContrast("інфо-текст / контейнер", OnAccentContainer, AccentContainer, 4.5)
    }

    @Test
    fun `non text elements meet 3 to 1`() = with(Palette) {
        assertContrast("рамка поля / поверхня", Outline, Surface, 3.0)
        assertContrast("акцентні значки / поверхня", Accent, Surface, 3.0)
        assertContrast("значок помилки / поверхня", Error, Surface, 3.0)
    }

    @Test
    fun `base accent and warning are not used for small text`() = with(Palette) {

        assertTrue(ratio(White, Accent) < 4.5)
        assertTrue(ratio(Error, Surface) < 4.5)
        assertTrue(ratio(Warning, Surface) < 3.0)
    }
}
