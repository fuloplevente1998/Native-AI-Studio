package com.example

import com.example.localization.StudioLocale
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayDateTest {
    @Test fun hungarianDateHasSpacesAndPaddedNumbers() {
        assertEquals("2026. 12. 19.", LocalDate.of(2026, 12, 19).format(StudioLocale.displayDate("HU")))
        assertEquals("2026. 02. 03.", LocalDate.of(2026, 2, 3).format(StudioLocale.displayDate("hu-HU")))
    }

    @Test fun otherLanguagesFollowTheirLocale() {
        val day = LocalDate.of(2026, 12, 19)
        for (tag in listOf("de", "ro", "es", "ja", "en-US")) {
            val expected = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.forLanguageTag(tag))
            assertEquals(day.format(expected), day.format(StudioLocale.displayDate(tag)))
        }
    }
}
