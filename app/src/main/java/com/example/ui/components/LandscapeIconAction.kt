package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.glassHeaderControl
import com.example.ui.theme.selectionColors
import com.repforge.app.ui.theme.trainPilotCombinedClickable

/** Keep the same localized label for accessibility and the long-press hint. */
@Composable
internal fun LandscapeIconAction(
    label: String, icon: ImageVector, tag: String, modifier: Modifier = Modifier,
    selected: Boolean = false, enabled: Boolean = true, onClick: () -> Unit
) {
    val context = LocalContext.current
    val p = LocalTrainPilotPalette.current
    val selection = androidx.compose.runtime.remember(p) { p.selectionColors() }
    val shape = CircleShape
    val paint = if (p.isLiquidGlass) Modifier.glassHeaderControl(p, shape,
        if (selected) GlassMaterialRole.Selection else GlassMaterialRole.Button)
    else Modifier.background(if (selected) selection.surface else p.surfaceElevated, shape)
    Box(modifier.size(48.dp).alpha(if (enabled) 1f else .45f).then(paint)
        .trainPilotCombinedClickable(shape, enabled = enabled, onLongClickLabel = label,
            onLongClick = { Toast.makeText(context, label, Toast.LENGTH_SHORT).show() }, onClick = onClick)
        .testTag(tag), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = label, tint = if (selected) selection.foreground else p.textPrimary,
            modifier = Modifier.size(24.dp).testTag("${tag}_icon"))
    }
}
