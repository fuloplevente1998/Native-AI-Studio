package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.LocalTrainPilotStrings
import com.example.ui.theme.LocalTrainPilotPalette
import com.repforge.app.ui.theme.TrainPilotOutlinedButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainPilotFullHeightFormSheet(
    title: String,
    onDismiss: () -> Unit,
    closeTestTag: String = "",
    dismissEnabled: Boolean = true,
    content: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    headerExtra: (@Composable () -> Unit)? = null,
    footerExtra: (@Composable () -> Unit)? = null,
    inline: Boolean = false
) {
    val palette = LocalTrainPilotPalette.current
    val strings = LocalTrainPilotStrings.current
    val mayDismiss by rememberUpdatedState(dismissEnabled)
    val heading: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold, color = palette.textPrimary)
            TrainPilotRedCloseButton(onClick = onDismiss, testTag = closeTestTag, enabled = dismissEnabled)
        }
    }
    val cancel: @Composable () -> Unit = {
        TrainPilotOutlinedButton(onClick = onDismiss, enabled = dismissEnabled, modifier = Modifier.fillMaxWidth()) {
            Text(strings.cancelBtn, color = palette.textPrimary)
        }
    }
    val form: @Composable () -> Unit = {
        val window = Modifier.fillMaxWidth().fillMaxHeight().imePadding().navigationBarsPadding()
        if (inline && landscapeWindow()) {
            // Keep the entire height available for profile fields. Longer translations
            // and recommendation/error text can scroll separately from the editor.
            Row(window.padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(0.9f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    heading()
                    headerExtra?.invoke()
                    Column(Modifier.fillMaxWidth().testTag("full_height_form_footer"),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        confirmButton()
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.weight(1f)) { cancel() }
                            if (footerExtra != null) Box(Modifier.weight(1f)) { footerExtra() }
                        }
                    }
                }
                Box(Modifier.weight(1.1f).fillMaxHeight().testTag("full_height_form_body")) { content() }
            }
        } else {
            Column(window) {
                heading()
                headerExtra?.invoke()
                Box(Modifier.weight(1f).fillMaxWidth().testTag("full_height_form_body").padding(horizontal = 16.dp)) {
                    content()
                }
                Column(
                    modifier = Modifier.fillMaxWidth().testTag("full_height_form_footer").padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    confirmButton()
                    cancel()
                    footerExtra?.invoke()
                }
            }
        }
    }
    if (inline) {
        // First-run uses the same form in the activity window, not a second dialog window.
        BackHandler { if (mayDismiss) onDismiss() }
        Box(Modifier.fillMaxWidth().fillMaxHeight().windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("full_height_form_sheet")) {
            Box(Modifier.fillMaxWidth().fillMaxHeight().testTag("onboarding_inline_form")) { form() }
        }
    } else {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden || mayDismiss })
    TrainPilotModalBottomSheet(
        onDismissRequest = { if (mayDismiss) onDismiss() },
        modifier = Modifier.trainPilotSheetTopSafeArea().fillMaxHeight().testTag("full_height_form_sheet"),
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.textPrimary,
        dragHandle = null
    ) { form() }
    }
}
