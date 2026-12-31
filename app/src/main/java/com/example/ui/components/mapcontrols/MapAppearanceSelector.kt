package com.example.ui.components.mapcontrols

import com.repforge.app.localization.I18nOverlay
import com.example.ui.components.TrainPilotMenuItem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import com.example.ui.components.TrainPilotDropdownMenu as DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.repforge.app.ui.theme.TrainPilotTextButton as TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.liquidWindowMaterial
import com.example.ui.theme.GlassMaterialRole
import androidx.compose.ui.graphics.Color
import com.repforge.app.data.store.MapAppearance
import com.repforge.app.ui.theme.trainPilotBorder

/**
 * One opaque, compact, high-contrast map style control instead of two floating
 * labels that cover the route and Google Maps gestures/zoom buttons.
 * The caller persists the selected choice; this component does not touch GPS.
 */
@Composable
internal fun MapAppearanceSelector(
    appearance: MapAppearance,
    onSelect: (MapAppearance) -> Unit,
    modifier: Modifier = Modifier,
    outdoorLiquidControls: Boolean = false
) {
    val palette = LocalTrainPilotPalette.current
    val lang = com.example.localization.LocalTrainPilotStrings.current.language
    var expanded by remember { mutableStateOf(false) }
    val shape = SoftShape(12.dp)
    val useMapLiquidPaint = outdoorLiquidControls && palette.isLiquidGlass
    fun labelFor(choice: MapAppearance): String = when (choice) {
        MapAppearance.FOLLOW_APP -> when (lang) {
            com.example.model.AppLanguage.HU -> "App témája"
            com.example.model.AppLanguage.EN -> I18nOverlay.en("Follow app")
            com.example.model.AppLanguage.DE -> "App-Design"
            com.example.model.AppLanguage.RO -> "Tema aplicației"
        }
        MapAppearance.LIGHT -> when (lang) {
            com.example.model.AppLanguage.HU -> "Világos térkép"
            com.example.model.AppLanguage.EN -> I18nOverlay.en("Light map")
            com.example.model.AppLanguage.DE -> "Helle Karte"
            com.example.model.AppLanguage.RO -> "Hartă luminoasă"
        }
        MapAppearance.DARK -> when (lang) {
            com.example.model.AppLanguage.HU -> "Sötét térkép"
            com.example.model.AppLanguage.EN -> I18nOverlay.en("Dark map")
            com.example.model.AppLanguage.DE -> "Dunkle Karte"
            com.example.model.AppLanguage.RO -> "Hartă întunecată"
        }
    }
    val mapPrefix = when (lang) {
        com.example.model.AppLanguage.HU -> "Térkép"
        com.example.model.AppLanguage.EN -> I18nOverlay.en("Map")
        com.example.model.AppLanguage.DE -> "Karte"
        com.example.model.AppLanguage.RO -> "Hartă"
    }
    val currentLabel = labelFor(appearance)
    Box(modifier) {
        Surface(
            shape = shape,
            color = if (useMapLiquidPaint) Color.Transparent
                else palette.surfaceCard.copy(alpha = 0.97f),
            modifier = (if (useMapLiquidPaint) Modifier.liquidWindowMaterial(palette, shape, GlassMaterialRole.Button) else Modifier)
                .trainPilotBorder(0.75.dp,
                if (useMapLiquidPaint) palette.sectionBorder else palette.cardBorder, shape)
                .testTag("route_map_style_surface")
        ) {
            TextButton(
                onClick = { expanded = true },
                modifier = Modifier.heightIn(min = 48.dp).testTag("route_map_style_toggle")
            ) {
                Text("$mapPrefix: $currentLabel", style = MaterialTheme.typography.labelMedium,
                    color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(" ▾", color = palette.textPrimary)
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf(
                MapAppearance.FOLLOW_APP,
                MapAppearance.LIGHT,
                MapAppearance.DARK
            ).forEach { choice ->
                val label = labelFor(choice)
                TrainPilotMenuItem(
                    text = {
                        Text(label + if (appearance == choice) " ✓" else "",
                            color = palette.textPrimary)
                    },
                    onClick = {
                        expanded = false
                        onSelect(choice)
                    },
                    modifier = Modifier.testTag(when (choice) {
                        MapAppearance.FOLLOW_APP -> "route_map_follow_app"
                        MapAppearance.LIGHT -> "route_map_choose_light"
                        MapAppearance.DARK -> "route_map_choose_dark"
                    })
                )
            }
        }
    }
}
