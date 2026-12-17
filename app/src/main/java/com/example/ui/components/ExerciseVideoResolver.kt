package com.example.ui.components

import com.repforge.app.localization.I18nOverlay
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.model.ExerciseItem
import com.repforge.app.data.db.TrainPilotDatabase
import java.net.URI
import java.util.Locale

/** Only exact YouTube IDs or recognised HTTPS YouTube video URLs are embeddable. */
private val youtubeIdPattern = Regex("^[A-Za-z0-9_-]{11}$")
private val dnsLabelPattern = Regex("^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$")
private val ipv4Pattern = Regex("^[0-9]+(?:\\.[0-9]+){3}$")

fun parseYouTubeVideoId(value: String): String? {
    val raw = value.trim()
    if (youtubeIdPattern.matches(raw)) return raw
    val uri = runCatching { URI(raw) }.getOrNull() ?: return null
    if (!uri.scheme.equals("https", ignoreCase = true) ||
        uri.userInfo != null || uri.port !in listOf(-1, 443) || '\\' in raw) return null
    val host = uri.host?.lowercase(Locale.ROOT)?.removePrefix("www.")?.removePrefix("m.")
        ?: return null
    val path = uri.path.orEmpty().trim('/')
    val candidate = when (host) {
        "youtu.be" -> path.takeIf { !it.contains('/') }
        "youtube.com", "youtube-nocookie.com" -> when {
            path == "watch" -> uri.rawQuery.orEmpty().split('&')
                .mapNotNull { part ->
                    val key = part.substringBefore('=')
                    if (key == "v") part.substringAfter('=', "") else null
                }.firstOrNull()
            path.startsWith("embed/") || path.startsWith("shorts/") || path.startsWith("live/") ->
                path.substringAfter('/').takeIf { !it.contains('/') }
            else -> null
        }
        else -> null
    }
    return candidate?.takeIf { youtubeIdPattern.matches(it) }
}

/**
 * URL must be an absolute, public DNS HTTPS URL without credentials or a
 * nonstandard port. Reject nonweb schemes, IPs, local hosts and URI tricks.
 */
fun safeExternalExerciseVideoUrl(value: String): String? {
    val raw = value.trim()
    if ('\\' in raw || raw.any { it.isISOControl() }) return null
    val uri = runCatching { URI(raw) }.getOrNull() ?: return null
    val host = uri.host?.lowercase(Locale.ROOT) ?: return null
    val labels = host.split('.')
    val safeHost = host.length <= 253 &&
        labels.size >= 2 &&
        labels.all { it.length in 1..63 && dnsLabelPattern.matches(it) } &&
        !ipv4Pattern.matches(host) &&
        !host.endsWith(".local") && !host.endsWith(".localhost") &&
        !host.endsWith(".internal") && !host.endsWith(".test") &&
        !host.endsWith(".invalid") &&
        labels.last().any { it in 'a'..'z' }
    return raw.takeIf {
        uri.isAbsolute && uri.scheme.equals("https", ignoreCase = true) &&
            uri.userInfo == null && uri.port in listOf(-1, 443) &&
            safeHost
    }
}

enum class ExerciseVideoState { YOUTUBE, EXTERNAL_ONLY, MISSING, INVALID }

data class ExerciseVideoLink(
    val state: ExerciseVideoState,
    val externalUrl: String? = null,
    val youtubeId: String? = null
)

/**
 * The selected Room/UI exercise URL wins. A malformed nonblank URL must NOT be
 * silently replaced by a catalog or generic video. Custom exercises have no fallback.
 */
fun resolveExerciseVideoLink(
    storedVideoUrl: String?,
    catalogVideoUrl: String?,
    isCustom: Boolean
): ExerciseVideoLink {
    val chosen = storedVideoUrl?.trim()?.takeIf { it.isNotEmpty() }
        ?: if (isCustom) null else catalogVideoUrl?.trim()?.takeIf { it.isNotEmpty() }
    if (chosen == null) return ExerciseVideoLink(ExerciseVideoState.MISSING)
    val videoId = parseYouTubeVideoId(chosen)
    if (videoId != null) {
        return ExerciseVideoLink(
            ExerciseVideoState.YOUTUBE,
            externalUrl = "https://www.youtube.com/watch?v=$videoId",
            youtubeId = videoId
        )
    }
    val external = safeExternalExerciseVideoUrl(chosen)
    return if (external != null) {
        ExerciseVideoLink(ExerciseVideoState.EXTERNAL_ONLY, externalUrl = external)
    } else {
        ExerciseVideoLink(ExerciseVideoState.INVALID)
    }
}

data class ExerciseVideoDetails(val link: ExerciseVideoLink, val notesHu: String)

internal fun resolveExerciseYouTubeLink(
    exercise: ExerciseItem?,
    requestedId: String?
): ExerciseVideoLink? {
    val id = exercise?.id ?: requestedId?.takeIf { it.isNotBlank() } ?: return null
    val isCustom = exercise?.isCustom == true
    val catalogUrl = if (isCustom) null else
        TrainPilotDatabase.defaultExercises().firstOrNull { it.id == id }?.videoUrl
    return resolveExerciseVideoLink(exercise?.videoUrl, catalogUrl, isCustom)
        .takeIf { it.state == ExerciseVideoState.YOUTUBE }
}

/**
 * Lookup by exact library ID, or (only without an ID) one unambiguous exact
 * localized title. No substring match, guessed ID, or universal video fallback.
 */
fun resolveExerciseVideoAndNotes(
    exerciseTitle: String,
    exerciseId: String? = null,
    storedVideoUrl: String? = null,
    isCustom: Boolean = false,
    selectedNotesHu: String? = null,
    allowCatalogByTitle: Boolean = true,
    language: String = "hu"
): ExerciseVideoDetails {
    val catalog = runCatching { TrainPilotDatabase.defaultExercises() }.getOrDefault(emptyList())
    val knownId = exerciseId?.takeIf { it.isNotBlank() }
    val match = if (knownId != null) {
        catalog.firstOrNull { it.id.equals(knownId, ignoreCase = true) }
    } else if (allowCatalogByTitle) {
        catalog.filter { entry ->
            listOf(entry.nameHu, entry.nameEn, entry.nameDe, entry.nameRo)
                .any { it.equals(exerciseTitle.trim(), ignoreCase = true) }
        }.singleOrNull()
    } else null
    val link = resolveExerciseVideoLink(storedVideoUrl, match?.videoUrl, isCustom)
    val langNorm = language.lowercase(Locale.ROOT)
    val fallbackNoNotes = when (langNorm) {
        "en" -> I18nOverlay.en("No execution description is available for this exercise.")
        "de" -> "Für diese Übung ist keine Ausführungsbeschreibung verfügbar."
        "ro" -> "Nu există o descriere de execuție pentru acest exercițiu."
        else -> "Ehhez a gyakorlathoz nincs végrehajtási leírás."
    }
    val matchLocalizedNotes = when (langNorm) {
        "en" -> (match?.notesEn?.takeIf { it.isNotBlank() } ?: match?.notesHu?.takeIf { it.isNotBlank() })?.let(I18nOverlay::en)
        "de" -> match?.notesDe?.takeIf { it.isNotBlank() } ?: match?.notesEn?.takeIf { it.isNotBlank() } ?: match?.notesHu?.takeIf { it.isNotBlank() }
        "ro" -> match?.notesRo?.takeIf { it.isNotBlank() } ?: match?.notesEn?.takeIf { it.isNotBlank() } ?: match?.notesHu?.takeIf { it.isNotBlank() }
        else -> match?.notesHu?.takeIf { it.isNotBlank() }
    }
    val notes = selectedNotesHu?.takeIf { it.isNotBlank() && (isCustom || matchLocalizedNotes == null) }
        ?: matchLocalizedNotes
        ?: selectedNotesHu?.takeIf { it.isNotBlank() }
        ?: fallbackNoNotes
    return ExerciseVideoDetails(link, notes)
}

/**
 * Builds a validated external ACTION_VIEW Intent for opening an exercise video
 * directly in the YouTube app or external browser without intermediate WebView modals.
 */
fun buildExternalExerciseVideoIntent(url: String?, context: Context? = null): Intent? {
    val safeUrl = url?.let { safeExternalExerciseVideoUrl(it) } ?: return null
    return Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}

/**
 * Immediately launches the verified external exercise video URL in the system browser
 * or YouTube app. Returns true if launched, false if invalid/missing or no handler exists.
 */
fun openExternalExerciseVideoUrl(context: Context, url: String?): Boolean {
    val intent = buildExternalExerciseVideoIntent(url, context) ?: return false
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
