package com.example.ui.screens

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.glassControlFill
import com.example.ui.theme.markedSelectionPaint
import com.example.ui.theme.markedSelectionSurface
import com.example.ui.theme.trainPilotGlassRim
import com.repforge.app.ui.theme.trainPilotClickable

/** A gyakorlatlista nézete: kompakt lista (alapértelmezett) vagy 2 oszlopos rács. */
enum class ExerciseLibraryViewMode { LIST, GRID;
    companion object {
        /** Ismeretlen vagy hiányzó érték mindig a listát adja. */
        fun parse(raw: String?): ExerciseLibraryViewMode = entries.firstOrNull { it.name == raw } ?: LIST
        /** Nagy betűméretnél (>= 1,3) a rács egy oszlopra esik vissza; a mentett választás nem változik. */
        fun gridColumns(fontScale: Float, landscapeResultsDp: Float = 0f): Int = when {
            fontScale >= 1.3f -> 1
            // 16 dp row padding, 6 dp gaps and at least 116 dp per card for the overlay actions.
            landscapeResultsDp >= 498f -> 4
            landscapeResultsDp >= 376f -> 3
            else -> 2
        }
    }
}

private val Context.libraryViewStore: DataStore<Preferences> by preferencesDataStore(name = "exercise_library_view")
private val VIEW_KEY = stringPreferencesKey("view_mode")

internal fun libraryViewModeFlow(store: DataStore<Preferences>): Flow<ExerciseLibraryViewMode> =
    store.data.map { ExerciseLibraryViewMode.parse(it[VIEW_KEY]) }

internal suspend fun saveLibraryViewMode(store: DataStore<Preferences>, mode: ExerciseLibraryViewMode) {
    store.edit { it[VIEW_KEY] = mode.name }
}

internal fun Context.exerciseLibraryViewStore(): DataStore<Preferences> = libraryViewStore

/** Lista / rács váltó: két ikon egy csempében, az aktív kiemelve (liquid témában üveg, máshol főszín). */
@androidx.compose.runtime.Composable
internal fun ExerciseViewModeToggle(
    mode: ExerciseLibraryViewMode,
    language: com.example.model.AppLanguage,
    onChange: (ExerciseLibraryViewMode) -> Unit
) {
    val palette = com.example.ui.theme.LocalTrainPilotPalette.current
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(50)
    val markedPaint = androidx.compose.runtime.remember(palette) { palette.markedSelectionPaint() }
    androidx.compose.foundation.layout.Row(
        androidx.compose.ui.Modifier.height(48.dp).testTag("exercise_library_view_toggle"),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        listOf(
            Triple(ExerciseLibraryViewMode.LIST, androidx.compose.material.icons.Icons.AutoMirrored.Filled.ViewList,
                trW(language, "Lista nézet", "List view", "Listenansicht", "Vizualizare listă")),
            Triple(ExerciseLibraryViewMode.GRID, androidx.compose.material.icons.Icons.Default.GridView,
                trW(language, "Rács nézet", "Grid view", "Rasteransicht", "Vizualizare grilă"))
        ).forEach { (option, icon, label) ->
            val selected = mode == option
            androidx.compose.foundation.layout.Box(
                androidx.compose.ui.Modifier.size(48.dp)
                    .trainPilotClickable(shape) { onChange(option) }
                    .semantics { contentDescription = label; this.selected = selected }
                    .testTag("exercise_library_view_${option.name.lowercase()}"),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                val marked = selected && palette.isLiquidGlass
                androidx.compose.foundation.layout.Box(
                    androidx.compose.ui.Modifier.size(40.dp, 32.dp)
                        .then(if (marked) androidx.compose.ui.Modifier.markedSelectionSurface(markedPaint, shape, rimWidth = 1.5.dp)
                            else androidx.compose.ui.Modifier.clip(shape))
                        .then(if (selected && !marked) androidx.compose.ui.Modifier.background(
                            palette.glassControlFill(palette.primary, GlassMaterialRole.Selection)) else androidx.compose.ui.Modifier),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    androidx.compose.material3.Icon(icon, contentDescription = null, modifier = androidx.compose.ui.Modifier.size(20.dp),
                        tint = if (marked) markedPaint.onFill else if (selected) palette.onPrimary else palette.textSecondary)
                }
            }
        }
    }
}
