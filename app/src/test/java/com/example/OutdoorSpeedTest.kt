package com.example

import com.example.ui.screens.outdoorSpeed
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class OutdoorSpeedTest {
    @Test fun currentSpeedUsesLocaleAndRoundsPaceBeforeSplittingMinutes() {
        val hu = Locale.forLanguageTag("hu-HU")
        val run = requireNotNull(outdoorSpeed(3.0, hu))
        assertEquals("10,8 km/h", run.kmh)
        assertEquals("5:33 /km", run.pace)
        assertEquals("6:00 /km", outdoorSpeed(1000.0 / 359.8, hu)?.pace)
        assertEquals("— /km", outdoorSpeed(0.0, hu)?.pace)
        assertNull(outdoorSpeed(Double.NaN, hu))
        assertNull(outdoorSpeed(20.1, hu))
    }
}
