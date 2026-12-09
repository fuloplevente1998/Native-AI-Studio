package com.repforge.app.wear

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Text

/** OUTLINE: halvány, körvonalas gomb (óra vezérel → „📱 Átadás”), hogy ne vonja el a figyelmet. */
internal enum class WearHandoverTone { ACCENT, SECONDARY, DANGER, OUTLINE }

/** 40 dp magas, 12 dp sarkú gomb (a telefonos gombforma), az óra témájának kontrasztőrzött színeivel. */
@Composable
internal fun WearHandoverPill(
    text: String,
    description: String,
    tone: WearHandoverTone,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 40.dp,
    onClick: () -> Unit,
) {
    val theme = LocalWearHomeTheme.current
    val shape = RoundedCornerShape(12.dp)
    val background = when (tone) {
        WearHandoverTone.ACCENT -> theme.accentColor
        WearHandoverTone.SECONDARY -> theme.elevatedColor
        WearHandoverTone.DANGER -> Danger
        WearHandoverTone.OUTLINE -> Color.Transparent
    }
    val border = when (tone) {
        WearHandoverTone.ACCENT -> theme.accentColor
        WearHandoverTone.SECONDARY -> theme.outlineColor
        WearHandoverTone.DANGER -> Color(0xFFEF6670)
        WearHandoverTone.OUTLINE -> theme.accentColor
    }
    val content = when (tone) {
        WearHandoverTone.ACCENT -> theme.onAccentColor
        WearHandoverTone.SECONDARY -> theme.textColor
        WearHandoverTone.DANGER -> DangerText
        // a szöveg a téma kontrasztőrzött szövegszíne a háttéren (nem a kiemelőszín)
        WearHandoverTone.OUTLINE -> theme.textColor
    }
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(
        modifier.height(height).alpha(if (enabled) 1f else .45f)
            .background(background, shape).border(1.dp, border, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        // A felirat a tényleges szélességhez zsugorodik (8 sp alsó határ), nem lóg ki a kerek kijelzőn.
        val requested = 13f * density.fontScale.coerceAtMost(1.15f) / density.fontScale
        val fitted = remember(text, constraints.maxWidth, density, requested) {
            val width = measurer.measure(text, TextStyle(fontSize = requested.sp, fontWeight = FontWeight.SemiBold)).size.width
            if (width <= constraints.maxWidth || width == 0) requested
            else maxOf(8f / density.fontScale, requested * constraints.maxWidth / width)
        }
        Text(text, color = content, fontSize = fitted.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * „Átvétel kérése…” visszajelzés. Csak a meglévő állapotot mutatja: a kért átvételt, illetve a függő
 * handoff193-at; a kilépést a tartós ownership változása vezérli ([wearHandoverExitRoute]).
 */
@Composable
internal fun WearHandoverPendingScreen(action: WearHandoverAction, onBack: () -> Unit) {
    val theme = LocalWearHomeTheme.current
    val giving = action == WearHandoverAction.PENDING_TO_PHONE
    val transition = rememberInfiniteTransition(label = "handover-spinner")
    val angle by transition.animateFloat(0f, 360f,
        infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart), label = "handover-angle")
    BoxWithConstraints(Modifier.fillMaxSize().background(theme.backgroundColor).testTag("wear-handover-pending")) {
        val diameter = minOf(maxWidth, maxHeight)
        Column(
            Modifier.align(Alignment.Center).width(diameter * .78f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Canvas(Modifier.size(if (diameter < 180.dp) 30.dp else 36.dp)) {
                val stroke = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
                drawArc(theme.outlineColor, 0f, 360f, false, style = stroke)
                drawArc(theme.accentColor, angle - 90f, 80f, false, style = stroke)
            }
            Text(WearOwnershipText193.text(if (giving) "giving" else "requesting"), color = theme.textColor,
                fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2)
            Text(WearOwnershipText193.text(if (giving) "pending" else "requestingDetail"), color = theme.mutedColor,
                fontSize = 11.sp, lineHeight = 13.sp, textAlign = TextAlign.Center, maxLines = 4,
                overflow = TextOverflow.Ellipsis)
            WearHandoverPill(WearOwnershipText193.text("back"), WearOwnershipText193.text("back"), WearHandoverTone.SECONDARY,
                Modifier.width(diameter * .46f), height = 40.dp, onClick = onBack)
        }
    }
}
