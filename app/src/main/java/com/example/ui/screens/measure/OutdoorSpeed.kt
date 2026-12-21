package com.example.ui.screens

import java.util.Locale
import kotlin.math.roundToInt

internal data class OutdoorSpeed(val kmh: String, val pace: String)

internal fun outdoorSpeed(mps: Double, locale: Locale): OutdoorSpeed? {
    if (mps !in 0.0..20.0) return null
    val kmh = String.format(locale, "%.1f km/h", mps * 3.6)
    if (mps < 0.5) return OutdoorSpeed(kmh, "— /km")
    val sec = (1000.0 / mps).roundToInt()
    return OutdoorSpeed(kmh, String.format(locale, "%d:%02d /km", sec / 60, sec % 60))
}
