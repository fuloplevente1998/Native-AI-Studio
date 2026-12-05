package com.example.ui.components.inappvideo

import android.animation.ValueAnimator
import android.graphics.BitmapFactory
import android.graphics.Outline
import android.view.TextureView
import android.view.View
import android.view.ViewOutlineProvider
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.localization.LocalTrainPilotStrings
import com.example.ui.components.ExerciseMediaAssets
import com.example.ui.components.ExerciseVideoLink
import com.example.ui.components.TrainPilotRedCloseButton
import com.example.ui.components.openExternalExerciseVideoUrl
import com.example.ui.screens.trW
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.photoViewerBackground
import com.example.ui.theme.trainPilotGlassRim
import com.repforge.app.ui.theme.TrainPilotFrames
import com.repforge.app.ui.theme.TrainPilotOutlinedButton
import com.repforge.app.ui.theme.trainPilotFrame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException

private val popupShape = RoundedCornerShape(28.dp)
private val videoCorner = 24.dp
private const val renderAspect = 784f / 576f

@Composable
internal fun OfflineExerciseVideoDialog(
    title: String,
    media: ExerciseMediaAssets,
    youtubeLink: ExerciseVideoLink?,
    youtubeFirst: Boolean,
    onDismiss: () -> Unit,
) {
    val palette = LocalTrainPilotPalette.current
    val strings = LocalTrainPilotStrings.current
    var fullscreen by rememberSaveable(media.clip) { mutableStateOf(false) }
    var youtube by rememberSaveable(media.clip, youtubeFirst) { mutableStateOf(youtubeFirst) }
    val showYouTube = youtube && youtubeLink != null

    Dialog(
        onDismissRequest = { if (fullscreen) fullscreen = false else onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        ExerciseVideoSystemBars(fullscreen)
        val frame = if (fullscreen) Modifier.fillMaxSize().background(Color(0xFF090B10)).safeDrawingPadding()
        else Modifier.widthIn(max = 560.dp).fillMaxWidth(.94f).clip(popupShape)
            .background(palette.photoViewerBackground(palette.surfaceCard))
            .then(if (palette.isLiquidGlass) Modifier.trainPilotGlassRim(palette, popupShape, GlassMaterialRole.Overlay)
                else Modifier.trainPilotFrame(TrainPilotFrames.page(palette.sectionBorder, palette.primary), popupShape))
        Box(Modifier.fillMaxSize().then(if (fullscreen) Modifier else Modifier.safeDrawingPadding().padding(vertical = 8.dp)),
            contentAlignment = Alignment.Center) {
            Column(frame.padding(horizontal = 12.dp, vertical = 8.dp).testTag("exercise_video_dialog"),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, modifier = Modifier.weight(1f), color = if (fullscreen) Color.White else palette.textPrimary,
                        style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    TrainPilotRedCloseButton(onClick = onDismiss, testTag = "exercise_video_close")
                }
                if (showYouTube && youtubeLink != null) {
                    YouTubeExerciseVideoContent(youtubeLink)
                } else {
                    BundledExerciseVideoContent(media, fullscreen) { fullscreen = !fullscreen }
                }
                if (!fullscreen && youtubeLink != null) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TrainPilotOutlinedButton(
                            onClick = { youtube = false },
                            enabled = showYouTube,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                .testTag("exercise_video_source_offline"),
                        ) { Text(strings.videoLabel) }
                        TrainPilotOutlinedButton(
                            onClick = { youtube = true },
                            enabled = !showYouTube,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                .testTag("exercise_video_source_youtube"),
                        ) { Text("YouTube") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.BundledExerciseVideoContent(
    media: ExerciseMediaAssets,
    fullscreen: Boolean,
    toggleFullscreen: () -> Unit,
) {
    val language = LocalTrainPilotStrings.current.language
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val playback = remember(context.assets, media.clip) {
        OfflineExercisePlayback(context.assets, media.clip, autoplay = ValueAnimator.areAnimatorsEnabled())
    }
    val poster by produceState<ImageBitmap?>(null, context.assets, media.poster) {
        value = withContext(Dispatchers.IO) {
            try {
                context.assets.open(media.poster).use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            } catch (_: IOException) {
                null
            }
        }
    }
    DisposableEffect(playback) { onDispose { playback.release() } }
    DisposableEffect(lifecycle, playback) {
        val observer = LifecycleEventObserver { _, _ ->
            playback.setForeground(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
        }
        lifecycle.addObserver(observer)
        playback.setForeground(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(playback, playback.playing) {
        while (playback.playing) {
            playback.samplePosition()
            delay(100)
        }
    }

    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f, fill = fullscreen), contentAlignment = Alignment.Center) {
        val width = minOf(maxWidth, maxHeight * renderAspect)
        val shape = RoundedCornerShape(if (fullscreen) 0.dp else videoCorner)
        val radiusPx = with(LocalDensity.current) { if (fullscreen) 0f else videoCorner.toPx() }
        Box(Modifier.size(width, width / renderAspect).clip(shape).background(Color.Black)
            .testTag(if (fullscreen) "exercise_video_fullscreen" else "exercise_video_rounded"),
            contentAlignment = Alignment.Center) {
            AndroidView(
                factory = { TextureView(it).apply { surfaceTextureListener = playback } },
                modifier = Modifier.fillMaxSize().testTag(
                    if (playback.videoVisible) "exercise_video_rendered" else "exercise_video_preparing"
                ),
                update = { view ->
                    view.clipToOutline = radiusPx > 0f
                    view.outlineProvider = object : ViewOutlineProvider() {
                        override fun getOutline(v: View, outline: Outline) {
                            outline.setRoundRect(0, 0, v.width, v.height, radiusPx)
                        }
                    }
                },
            )
            if (!playback.videoVisible || playback.failed) {
                poster?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
            }
            if (playback.failed) {
                Text(trW(language, "A videó nem játszható le.", "The video cannot be played.",
                    "Das Video kann nicht abgespielt werden.", "Videoclipul nu poate fi redat."),
                    modifier = Modifier.background(Color.Black.copy(alpha = .8f)).padding(8.dp)
                        .testTag("exercise_video_error"), color = Color.White)
            }
        }
    }
    ExerciseVideoControls(playback, fullscreen, toggleFullscreen)
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun ColumnScope.YouTubeExerciseVideoContent(link: ExerciseVideoLink) {
    val language = LocalTrainPilotStrings.current.language
    val languageCode = language.code.lowercase()
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
    val id = requireNotNull(link.youtubeId)
    val url = requireNotNull(link.externalUrl)
    val radiusPx = with(LocalDensity.current) { videoCorner.toPx() }
    var retryKey by remember(id) { mutableStateOf(0) }
    var mode by remember(id) { mutableStateOf(ExerciseVideoMode.EMBED) }
    var load by remember(id, retryKey) { mutableStateOf<ExerciseVideoLoad>(ExerciseVideoLoad.Loading) }
    var playerView by remember(id, retryKey) { mutableStateOf<View?>(null) }
    var previewChecked by remember(id, retryKey) { mutableStateOf(false) }
    val failure = load as? ExerciseVideoLoad.Failed
    val shape = RoundedCornerShape(videoCorner)
    LaunchedEffect(lifecycle, id, retryKey, load) {
        if (load == ExerciseVideoLoad.Loading || load == ExerciseVideoLoad.Starting) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                delay(18_000)
                load = exerciseVideoPlayerEvent(load, "timeout", languageCode)
            }
        }
    }
    LaunchedEffect(lifecycle, dialogWindow, playerView, mode, load) {
        val window = dialogWindow ?: return@LaunchedEffect
        val view = playerView ?: return@LaunchedEffect
        if (mode != ExerciseVideoMode.EMBED || previewChecked) return@LaunchedEffect
        if (load == ExerciseVideoLoad.Playing) {
            previewChecked = true
        } else if (load == ExerciseVideoLoad.Ready) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                if (previewChecked) return@repeatOnLifecycle
                delay(3_000)
                val first = youtubePreviewHasVisiblePixels(window, view)
                if (first == false) {
                    delay(1_500)
                    if (youtubePreviewHasVisiblePixels(window, view) == false && load == ExerciseVideoLoad.Ready) {
                        load = exerciseVideoPlayerEvent(load, "blank-preview", languageCode)
                    }
                }
                previewChecked = true
            }
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxWidth().weight(1f, fill = false),
        contentAlignment = Alignment.Center,
    ) {
        // The watch page needs more room for its browser controls and consent screen.
        val minHeight = if (mode == ExerciseVideoMode.BROWSER) 320.dp else 200.dp
        val height = minOf(maxHeight, maxOf(minHeight, maxWidth / (16f / 9f)))
        Box(
            Modifier.size(maxWidth, height).background(Color.Black, shape)
                .testTag(if (mode == ExerciseVideoMode.EMBED) "exercise_video_youtube_embedded"
                    else "exercise_video_youtube_browser_page"),
            contentAlignment = Alignment.Center,
        ) {
            if (failure == null) {
                key(id, retryKey) {
                    SecureExerciseVideoWebView(
                        mode = mode,
                        url = url,
                        youtubeId = id,
                        retryKey = retryKey,
                        modifier = Modifier.fillMaxSize(),
                        language = languageCode,
                        onLoad = { next -> if (load !is ExerciseVideoLoad.Failed) load = next },
                        onViewChanged = { view ->
                            playerView = view
                            view?.outlineProvider = object : ViewOutlineProvider() {
                                override fun getOutline(v: View, outline: Outline) {
                                    outline.setRoundRect(0, 0, v.width, v.height, radiusPx)
                                }
                            }
                            view?.clipToOutline = true
                        },
                        onSwitchToBrowser = {
                            load = ExerciseVideoLoad.Failed(trW(language,
                                "A videó nem nyitható meg a beágyazott lejátszóban.",
                                "The video could not open in the embedded player.",
                                "Das Video konnte im eingebetteten Player nicht geöffnet werden.",
                                "Videoclipul nu s-a putut deschide în playerul încorporat."))
                        },
                    )
                }
                if (load == ExerciseVideoLoad.Loading) {
                    Row(Modifier.background(Color.Black, shape).padding(10.dp)
                        .testTag("exercise_video_youtube_loading"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Text(trW(language, "YouTube betöltése…", "Loading YouTube…", "YouTube wird geladen…",
                            "Se încarcă YouTube…"), color = Color.White)
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp)
                        .testTag("exercise_video_youtube_error"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(failure.message, color = Color.White)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                        TrainPilotOutlinedButton(onClick = { retryKey++ }, modifier = Modifier.heightIn(min = 48.dp)
                            .testTag("exercise_video_youtube_retry")) {
                            Text(trW(language, "Újra", "Retry", "Erneut", "Încearcă din nou"))
                        }
                        if (canOpenVideoInAppBrowser(mode, failure, url)) {
                            TrainPilotOutlinedButton(onClick = {
                                mode = ExerciseVideoMode.BROWSER
                                retryKey++
                            }, modifier = Modifier.heightIn(min = 48.dp).testTag("exercise_video_youtube_browser")) {
                                Text(trW(language, "Belső böngésző", "In-app browser", "In-App-Browser",
                                    "Browser intern"))
                            }
                        }
                        TrainPilotOutlinedButton(onClick = {
                            if (!openExternalExerciseVideoUrl(context, url)) {
                                load = ExerciseVideoLoad.Failed(trW(language, "A YouTube-link nem nyitható meg.",
                                    "Could not open the YouTube link.", "Der YouTube-Link konnte nicht geöffnet werden.",
                                    "Linkul YouTube nu a putut fi deschis."))
                            }
                        }, modifier = Modifier.heightIn(min = 48.dp).testTag("exercise_video_youtube_external")) {
                            Text(trW(language, "Megnyitás YouTube-on", "Open on YouTube", "Auf YouTube öffnen",
                                "Deschide pe YouTube"))
                        }
                    }
                }
            }
        }
    }
    if (failure == null && mode == ExerciseVideoMode.EMBED && load == ExerciseVideoLoad.Ready) {
        TrainPilotOutlinedButton(onClick = {
            mode = ExerciseVideoMode.BROWSER
            retryKey++
        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .testTag("exercise_video_youtube_browser_ready")) {
            Text(trW(language, "Belső böngésző", "In-app browser", "In-App-Browser", "Browser intern"))
        }
    }
}

@Composable
private fun ExerciseVideoControls(playback: OfflineExercisePlayback, fullscreen: Boolean, toggleFullscreen: () -> Unit) {
    val palette = LocalTrainPilotPalette.current
    val language = LocalTrainPilotStrings.current.language
    val ready = playback.durationMs > 0
    val foreground = if (fullscreen) Color.White else palette.textPrimary
    val accent = if (fullscreen) Color(0xFFF0CB5A) else palette.primary
    var seekPreview by remember(playback) { mutableStateOf<Float?>(null) }
    val playLabel = if (playback.playing) trW(language, "Szünet", "Pause", "Pause", "Pauză")
        else trW(language, "Lejátszás", "Play", "Wiedergabe", "Redare")
    val expandLabel = if (fullscreen) trW(language, "Kilépés a teljes képernyőből", "Exit full screen",
        "Vollbild verlassen", "Ieșire din ecran complet")
        else trW(language, "Teljes képernyő", "Full screen", "Vollbild", "Ecran complet")
    val seekLabel = trW(language, "Lejátszási helyzet", "Playback position", "Wiedergabeposition", "Poziția redării")
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
        .background(if (fullscreen) Color(0xFF171A22) else palette.surfaceElevated), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = playback::togglePlayback, enabled = ready, modifier = Modifier.testTag("exercise_video_play_pause")) {
            Icon(if (playback.playing) Icons.Default.Pause else Icons.Default.PlayArrow, playLabel,
                tint = foreground.copy(alpha = if (ready) 1f else .45f))
        }
        Slider(value = seekPreview ?: playback.positionMs.toFloat(),
            onValueChange = { seekPreview = it },
            onValueChangeFinished = { seekPreview?.let { playback.seekTo(it.toInt()) }; seekPreview = null },
            valueRange = 0f..playback.durationMs.coerceAtLeast(1).toFloat(), enabled = ready,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = foreground.copy(alpha = .24f)),
            modifier = Modifier.weight(1f).semantics { contentDescription = seekLabel }.testTag("exercise_video_seek"))
        IconButton(onClick = toggleFullscreen, modifier = Modifier.testTag("exercise_video_expand")) {
            Icon(if (fullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen, expandLabel, tint = foreground)
        }
    }
}

@Composable
private fun ExerciseVideoSystemBars(fullscreen: Boolean) {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    DisposableEffect(window, fullscreen) {
        val controller = window?.let { WindowInsetsControllerCompat(it, it.decorView) }
        if (fullscreen) {
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { if (fullscreen) controller?.show(WindowInsetsCompat.Type.systemBars()) }
    }
}
