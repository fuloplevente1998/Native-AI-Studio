package com.example.ui.screens

import com.repforge.shared.DistanceUnit
import java.util.Locale
import kotlin.math.roundToInt

internal data class OutdoorSpeed(val kmh: String, val pace: String)

internal fun outdoorSpeed(mps: Double, locale: Locale, unit: DistanceUnit = DistanceUnit.KM): OutdoorSpeed? {
    if (mps !in 0.0..20.0) return null
    val speed = String.format(locale, "%.1f %s/h", unit.speed(mps), unit.symbol)
    if (mps < 0.5) return OutdoorSpeed(speed, "— /${unit.symbol}")
    val sec = (unit.metersPerUnit / mps).roundToInt()
    return OutdoorSpeed(speed, String.format(locale, "%d:%02d /%s", sec / 60, sec % 60, unit.symbol))
}
