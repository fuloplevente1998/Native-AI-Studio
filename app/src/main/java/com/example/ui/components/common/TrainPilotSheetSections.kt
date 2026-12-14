package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.LocalGlassOverlay
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.TrainPilotPalette
import com.example.ui.theme.markedSelectionSurface
import com.example.ui.theme.markedSelectionPaint
import com.example.ui.theme.overlayRoleRim
import com.example.ui.theme.selectionColors
import com.example.ui.theme.trainPilotGlassRim
import com.repforge.app.ui.theme.SoftShape
import com.repforge.app.ui.theme.trainPilotBorder

/**
 * FIXES 190: sheets used a bare title line and bare section labels, so a long picker read as one flat block.
 * A framed header and one card per section give the structure the Settings page already has. Liquid: translucent
 * glass paint and the shared rim (static vector paint, safe in a separate window); other themes: the flat card.
 */
@Composable
private fun Modifier.sheetPanel(p: TrainPilotPalette, shape: Shape, role: GlassMaterialRole, strong: Boolean): Modifier {
    if (!p.isLiquidGlass) return background(p.surfaceCard, shape).trainPilotBorder(1.dp, p.cardBorder, shape)
    val tint = if (p.isDark) Color.White else Color.Black
    val fill = Brush.verticalGradient(listOf(tint.copy(alpha = if (strong) .16f else .09f), tint.copy(alpha = if (strong) .07f else .04f)))
    val rim = if (LocalGlassOverlay.current) Modifier.overlayRoleRim(p, shape, role) else Modifier.trainPilotGlassRim(p, shape, role)
    return background(fill, shape).then(rim)
}

/** The state pill of a header or section ("Otthon", "4 / 20"). */
@Composable
internal fun TrainPilotSheetPill(text: String, modifier: Modifier = Modifier) {
    val p = LocalTrainPilotPalette.current
    val paint = remember(p) { p.markedSelectionPaint() }
    val selection = remember(p) { p.selectionColors() }
    // Liquid: the same accent fill and label colour as a selected chip, so the pill is readable over any scene.
    val fill = if (p.isLiquidGlass) Brush.verticalGradient(listOf(paint.glassTop, paint.glassBottom)) else SolidColor(selection.surface)
    Box(modifier.background(fill, CircleShape).then(if (p.isLiquidGlass) Modifier.border(1.dp, paint.rim, CircleShape) else Modifier)
        .padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
            color = if (p.isLiquidGlass) paint.onFill else selection.foreground, maxLines = 1)
    }
}

/** Framed sheet title: round accent badge, title and an optional live subtitle. */
@Composable
internal fun TrainPilotSheetHeader(title: String, modifier: Modifier = Modifier, subtitle: String? = null, icon: ImageVector? = null) {
    val p = LocalTrainPilotPalette.current
    val paint = remember(p) { p.markedSelectionPaint() }
    val shape = SoftShape(24.dp)
    Row(modifier.fillMaxWidth().sheetPanel(p, shape, GlassMaterialRole.Button, strong = true).padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (icon != null) {
            Box(Modifier.size(42.dp).then(if (p.isLiquidGlass) Modifier.markedSelectionSurface(paint, CircleShape)
                else Modifier.background(p.primary, CircleShape)), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp),
                    tint = if (p.isLiquidGlass) paint.onFill else p.onPrimary)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = p.textPrimary)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
        }
    }
}

/** One card per section: label, an optional state pill on the right, then the controls. */
@Composable
internal fun TrainPilotSheetSection(title: String, modifier: Modifier = Modifier, pill: String? = null,
    content: @Composable ColumnScope.() -> Unit) {
    val p = LocalTrainPilotPalette.current
    Column(modifier.fillMaxWidth().sheetPanel(p, SoftShape(22.dp), GlassMaterialRole.Panel, strong = false).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = p.textPrimary,
                modifier = Modifier.weight(1f))
            if (pill != null) TrainPilotSheetPill(pill)
        }
        content()
    }
}

/**
 * Title of a sheet in Liquid: the same framed capsule, without icon or subtitle. Other themes get [content] untouched
 * ([modifier] is a Liquid-only margin, so flat themes keep their exact layout).
 */
@Composable
internal fun TrainPilotSheetTitleFrame(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val p = LocalTrainPilotPalette.current
    if (!p.isLiquidGlass) { content(); return }
    Box(modifier.fillMaxWidth().sheetPanel(p, SoftShape(22.dp), GlassMaterialRole.Button, strong = true)
        .padding(horizontal = 16.dp, vertical = 10.dp)) { content() }
}
