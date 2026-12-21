package com.repforge.shared

/** Same bands in the journal and on Wear. Only a user-supplied maximum is eligible. */
fun pulseZone(bpm: Double, personalMax: Int?): Int? {
    if (personalMax == null || personalMax !in 80..250 || !bpm.isFinite() || bpm <= 0.0) return null
    return when (bpm / personalMax) {
        in 0.0..<0.5 -> 0
        in 0.5..<0.6 -> 1
        in 0.6..<0.7 -> 2
        in 0.7..<0.8 -> 3
        in 0.8..<0.9 -> 4
        else -> 5
    }
}
