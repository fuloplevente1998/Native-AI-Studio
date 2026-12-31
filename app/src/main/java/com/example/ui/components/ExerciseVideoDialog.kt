package com.example.ui.components

import com.example.ui.theme.liquidWindowMaterial

import com.repforge.app.localization.I18nOverlay
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.foundation.verticalScroll
import com.repforge.app.ui.theme.TrainPilotButton as Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.localization.LocalTrainPilotStrings
import com.example.model.ExerciseItem
import com.example.ui.components.inappvideo.OfflineExerciseVideoDialog
import com.example.ui.theme.LocalTrainPilotPalette
import com.repforge.app.ui.theme.TrainPilotOutlinedButton
import com.repforge.app.ui.theme.trainPilotSoftGlow

@Composable
internal fun ExerciseVideoModal(
    title: String,
    exerciseId: String?,
    exercises: List<ExerciseItem>,
    onDismiss: () -> Unit,
) {
    val language = LocalTrainPilotStrings.current.language
    val exercise = remember(exercises, title, exerciseId) { exercises.findExerciseForVideo(title, exerciseId) }
    val displayTitle = exercise?.localizedName(language) ?: title
    val media = remember(exercise, exerciseId) {
        ExerciseMediaAssets.forExercise(exercise?.id ?: exerciseId, exercise?.isCustom == true)
    }
    val youtubeLink = remember(exercise, exerciseId) { resolveExerciseYouTubeLink(exercise, exerciseId) }
    if (media != null) {
        OfflineExerciseVideoDialog(displayTitle, media, youtubeLink, onDismiss)
    } else {
        ExerciseYouTubeVideoModalDialog(
            exerciseTitle = displayTitle,
            storedVideoUrl = exercise?.takeIf { it.isCustom }?.videoUrl,
            isCustom = true,
            allowCatalogByTitle = false,
            selectedNotesHu = exercise?.localizedSteps(language)?.joinToString(" "),
            onDismiss = onDismiss,
        )
    }
}

/**
 * Execution notes for exercises without bundled media, including explicit custom links.
 */
@Composable
fun ExerciseYouTubeVideoModalDialog(
    exerciseTitle: String,
    onDismiss: () -> Unit,
    exerciseId: String? = null,
    storedVideoUrl: String? = null,
    isCustom: Boolean = false,
    selectedNotesHu: String? = null,
    allowCatalogByTitle: Boolean = true
) {
    val palette = LocalTrainPilotPalette.current
    val strings = LocalTrainPilotStrings.current
    val langCode = strings.language.code.lowercase()
    val context = androidx.compose.ui.platform.LocalContext.current
    val details = remember(
        exerciseTitle, exerciseId, storedVideoUrl, isCustom, selectedNotesHu, allowCatalogByTitle, langCode
    ) {
        resolveExerciseVideoAndNotes(
            exerciseTitle, exerciseId, storedVideoUrl, isCustom, selectedNotesHu, allowCatalogByTitle, langCode
        )
    }
    val url = details.link.externalUrl
    var copied by remember(url) { mutableStateOf(false) }
    var copyError by remember(url) { mutableStateOf(false) }
    var launchFailed by remember(url) { mutableStateOf(false) }

    val tutorialLabel = when (langCode) {
        "en" -> I18nOverlay.en("Tutorial video")
        "de" -> "Übungsvideo"
        "ro" -> "Videoclip demonstrativ"
        else -> "Oktatóvideó"
    }
    val openExternalLabel = when (langCode) {
        "en" -> I18nOverlay.en("Open in external browser / YouTube")
        "de" -> "Im externen Browser / YouTube öffnen"
        "ro" -> "Deschide în browser extern / YouTube"
        else -> "Megnyitás külső böngészőben / YouTube-on"
    }
    val copyLinkLabel = when (langCode) {
        "en" -> if (copied) I18nOverlay.en("Copied") else I18nOverlay.en("Copy link")
        "de" -> if (copied) "Kopiert" else "Link kopieren"
        "ro" -> if (copied) "Copiat" else "Copiază linkul"
        else -> if (copied) "Másolva" else "Link másolása"
    }
    val missingVideoLabel = when (langCode) {
        "en" -> I18nOverlay.en("No tutorial video is assigned to this exercise.")
        "de" -> "Dieser Übung ist kein Übungsvideo zugeordnet."
        "ro" -> "Acestui exercițiu nu îi este asociat niciun videoclip."
        else -> "Ehhez a gyakorlathoz nincs oktatóvideó hozzárendelve."
    }
    val invalidVideoLabel = when (langCode) {
        "en" -> I18nOverlay.en("The saved video link is invalid or unsafe.")
        "de" -> "Der gespeicherte Videolink ist ungültig oder unsicher."
        "ro" -> "Linkul video salvat este invalid sau nesigur."
        else -> "A mentett videóhivatkozás hibás vagy nem biztonságos."
    }
    val launchErrorLabel = when (langCode) {
        "en" -> I18nOverlay.en("Could not open external browser or YouTube app.")
        "de" -> "Externer Browser oder YouTube-App konnte nicht geöffnet werden."
        "ro" -> "Nu s-a putut deschide browserul extern sau aplicația YouTube."
        else -> "Nem sikerült megnyitni a külső böngészőt vagy a YouTube alkalmazást."
    }
    val copyFailedLabel = when (langCode) {
        "en" -> I18nOverlay.en("Failed to copy video link.")
        "de" -> "Videolink konnte nicht kopiert werden."
        "ro" -> "Nu s-a putut copia linkul video."
        else -> "Nem sikerült a hivatkozás másolása."
    }

    val copyLink: () -> Unit = {
        copyError = runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(tutorialLabel, url.orEmpty()))
            copied = true
        }.isFailure
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = true)
    ) {
        Surface(
            color = if (palette.isLiquidGlass) androidx.compose.ui.graphics.Color.Transparent else palette.surface,
            shape = SoftShape(16.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .liquidWindowMaterial(palette, SoftShape(16.dp))
                .trainPilotSoftGlow(palette.primary, SoftShape(16.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$tutorialLabel • $exerciseTitle",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TrainPilotRedCloseButton(onClick = onDismiss)
                }

                when (details.link.state) {
                    ExerciseVideoState.YOUTUBE, ExerciseVideoState.EXTERNAL_ONLY -> if (url != null) {
                        com.repforge.app.ui.theme.TrainPilotGlassPrimaryButton(
                            onClick = {
                                val opened = openExternalExerciseVideoUrl(context, url)
                                if (opened) {
                                    onDismiss()
                                } else {
                                    launchFailed = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary
                            )
                        ) {
                            Text(openExternalLabel, fontWeight = FontWeight.Bold)
                        }
                        TrainPilotOutlinedButton(
                            onClick = copyLink,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text(copyLinkLabel)
                        }
                    }
                    ExerciseVideoState.MISSING -> Text(missingVideoLabel, color = palette.textPrimary)
                    ExerciseVideoState.INVALID -> Text(invalidVideoLabel, color = palette.danger)
                }

                if (launchFailed) Text(launchErrorLabel, color = palette.danger)
                if (copyError) Text(copyFailedLabel, color = palette.danger)

                Surface(
                    shape = SoftShape(12.dp),
                    color = palette.surfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(strings.executionTitle, color = palette.primary, fontWeight = FontWeight.Bold)
                        Text(details.notesHu, color = palette.textPrimary)
                    }
                }

                com.repforge.app.ui.theme.TrainPilotGlassPrimaryButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary
                    )
                ) {
                    Text(strings.closeAction, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
