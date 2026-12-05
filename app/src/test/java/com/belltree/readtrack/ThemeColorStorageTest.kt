package com.belltree.readtrack

import com.belltree.readtrack.data.local.datastore.parseThemeColor
import com.belltree.readtrack.data.local.datastore.toStoredValue
import com.belltree.readtrack.domain.model.ThemeColor
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeColorStorageTest {

    @Test
    fun `stored value round-trips for every theme color`() {
        ThemeColor.entries.forEach {
            assertEquals(it, parseThemeColor(it.toStoredValue()))
        }
    }

    @Test
    fun `legacy labels saved in Japanese and English are recognized`() {
        assertEquals(ThemeColor.RED, parseThemeColor("赤"))
        assertEquals(ThemeColor.RED, parseThemeColor("Red"))
        assertEquals(ThemeColor.BLUE, parseThemeColor("青"))
        assertEquals(ThemeColor.BLUE, parseThemeColor("Blue"))
        assertEquals(ThemeColor.GREEN, parseThemeColor("緑"))
        assertEquals(ThemeColor.GREEN, parseThemeColor("Green"))
    }

    @Test
    fun `unknown or unset value falls back to default`() {
        assertEquals(ThemeColor.DEFAULT, parseThemeColor("unknown"))
        assertEquals(ThemeColor.DEFAULT, parseThemeColor(""))
    }
}
