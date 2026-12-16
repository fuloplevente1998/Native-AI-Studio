package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.Hiking
import androidx.compose.material.icons.filled.RollerSkating
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * FIXES 198: themed line icons for the outdoor activities, in place of the colour emojis
 * (🏃 🚶 🚴 🛼 🥾 ⚡). Keyed by the stored activity name, which is unchanged.
 */
@Suppress("DEPRECATION")
internal fun outdoorActivityIcon(storedName: String): ImageVector = when (storedName) {
    "Kültéri futás" -> Icons.AutoMirrored.Filled.DirectionsRun
    "Kültéri séta" -> Icons.AutoMirrored.Filled.DirectionsWalk
    "Kerékpározás" -> Icons.Filled.DirectionsBike
    "Görkorcsolyázás" -> Icons.Filled.RollerSkating
    "Kültéri túrázás" -> Icons.Filled.Hiking
    else -> Icons.Filled.Bolt
}
