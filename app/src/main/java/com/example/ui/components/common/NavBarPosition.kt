package com.example.ui.components

import com.repforge.app.localization.I18nOverlay
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Where the five primary tabs live: the header (default, unchanged) or a bottom bar. */
enum class NavBarPosition {
    TOP, BOTTOM;
    companion object { fun parse(raw: String?): NavBarPosition = if (raw == BOTTOM.name) BOTTOM else TOP }
}

// Own small store: a presentation preference, kept out of the backup/sync settings schema.
private val Context.navBarStore: DataStore<Preferences> by preferencesDataStore(name = "nav_bar_position")
private val NAV_KEY = stringPreferencesKey("position")

internal fun Context.navBarPositionStore(): DataStore<Preferences> = navBarStore

internal fun navBarPositionFlow(store: DataStore<Preferences>): Flow<NavBarPosition> =
    store.data.map { NavBarPosition.parse(it[NAV_KEY]) }

internal suspend fun saveNavBarPosition(store: DataStore<Preferences>, position: NavBarPosition) {
    store.edit { it[NAV_KEY] = position.name }
}

/** Persist the choice (own store, never the backup settings schema). */
internal suspend fun setNavBarPosition(context: Context, position: NavBarPosition) =
    saveNavBarPosition(context.applicationContext.navBarPositionStore(), position)

@Composable
internal fun rememberNavBarPosition(): State<NavBarPosition> {
    val store = LocalContext.current.applicationContext.let { remember(it) { it.navBarPositionStore() } }
    return remember(store) { navBarPositionFlow(store) }.collectAsState(NavBarPosition.TOP)
}

/** Two chips for the settings page: header or bottom bar. */
@Composable
internal fun NavBarPositionSelector(
    language: AppLanguage, position: NavBarPosition, onChange: (NavBarPosition) -> Unit
) {
    fun tr(hu: String, en: String, de: String, ro: String) = when (language) {
        AppLanguage.HU -> hu; AppLanguage.EN -> I18nOverlay.en(en); AppLanguage.DE -> de; AppLanguage.RO -> ro
    }
    Row(Modifier.fillMaxWidth().testTag("nav_bar_position_selector"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            NavBarPosition.TOP to tr("Felül", "Top", "Oben", "Sus"),
            NavBarPosition.BOTTOM to tr("Alul", "Bottom", "Unten", "Jos")
        ).forEach { (option, label) ->
            TrainPilotFilterChip(
                selected = position == option, onClick = { onChange(option) },
                label = { Text(label, maxLines = 1) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("nav_bar_position_${option.name.lowercase()}"),
                liveGlass = false, prominentSelection = true
            )
        }
    }
}

/** Per-frame chrome state of the main shell: where the tabs are, and what the header's customise button does. */
internal class MainChrome(val navAtBottom: Boolean, val customizablePage: String?, val request: PageLayoutRequest) {
    fun customize(language: AppLanguage, banner: (String) -> Unit) {
        val page = customizablePage
        if (page != null) request.request(page) else banner(when (language) {
            AppLanguage.HU -> "Ezen az oldalon nincs testreszabás."
            AppLanguage.EN -> I18nOverlay.en("This page has no customisation.")
            AppLanguage.DE -> "Diese Seite lässt sich nicht anpassen."
            AppLanguage.RO -> "Această pagină nu se poate personaliza."
        })
    }
}

@Composable
internal fun rememberMainChrome(tab: com.example.model.MainTab, subScreen: com.example.model.SubScreen): MainChrome {
    val position by rememberNavBarPosition()
    val request = remember { PageLayoutRequest() }
    return MainChrome(position == NavBarPosition.BOTTOM, customizablePage(tab, subScreen), request)
}
