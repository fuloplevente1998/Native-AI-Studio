package com.repforge.app.wear

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Edzés közbeni átvétel/átadás gomb (mockup 4). A [WorkoutPager] adja a meglévő ownership-állapotból és
 * belépési pontból; a [WorkoutPanel] csak akkor továbbítja, ha a súly/ismétlés sor mellett elfér
 * ([wearHandoverChipFits]). Kis kijelzőn a vezérlő-overlay középső gombja és az edzésmenü marad a belépési pont.
 */
internal data class WearWorkoutHandoverUi(val action: WearHandoverAction, val enabled: Boolean, val onClick: () -> Unit)

internal val LocalWorkoutHandover = compositionLocalOf<WearWorkoutHandoverUi?> { null }

@Composable
internal fun WearWorkoutHandoverChip() {
    val ui = LocalWorkoutHandover.current ?: return
    if (ui.action == WearHandoverAction.NONE) return
    // A „Kész” gomb a rögzített alsó helyen marad; a gomb a fejléc alatt, a testben áll (nem az akció mellett).
    WearHandoverPill(
        WearOwnershipText193.text(wearHandoverLabelKey(ui.action)),
        WearOwnershipText193.text(wearHandoverDescriptionKey(ui.action)),
        wearHandoverChipTone(ui.action),
        Modifier.fillMaxWidth(.62f).testTag("wear-workout-handover-chip"),
        enabled = ui.enabled,
        height = WEAR_HANDOVER_CHIP_DP.dp,
        onClick = ui.onClick,
    )
}
