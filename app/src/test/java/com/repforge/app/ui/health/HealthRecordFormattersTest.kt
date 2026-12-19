package com.repforge.app.ui.health

import org.junit.Assert.assertEquals
import org.junit.Test

class HealthRecordFormattersTest {
    @Test fun durationRoundsOnceBeforeSplittingHoursAndMinutes() {
        assertEquals("0 perc", formatSleepDurationHero(-1.0, "hu"))
        assertEquals("59 perc", formatSleepDurationHero(59.4, "hu"))
        assertEquals("1 óra 0 perc", formatSleepDurationHero(59.5, "hu"))
        assertEquals("2 Std. 5 Min.", formatSleepDurationHero(125.0, "de"))
        assertEquals("2 ore 5 min", formatSleepDurationHero(125.0, "ro"))
    }

    @Test fun missingMetricIsDistinctFromZeroAndKeepsLocalDecimalSeparator() {
        assertEquals("—", healthRecordNumber(null, "hu"))
        assertEquals("0", healthRecordNumber(0.0, "hu"))
        assertEquals("72,25", healthRecordNumber(72.25, "hu"))
        assertEquals("72.25", healthRecordNumber(72.25, "en"))
    }
}
