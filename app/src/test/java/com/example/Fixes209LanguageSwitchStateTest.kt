package com.example

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.repforge.app.localization.I18nOverlay
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import java.io.File

/**
 * FIXES 209 (#601): an overlay-language switch must swap texts in place. The old
 * key(I18nOverlay.code) around the whole app discarded the composition subtree, so scroll
 * positions and remembered state were lost and the screen flashed (through English first).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class Fixes209LanguageSwitchStateTest {
    @get:Rule val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @After fun clearOverlay() = I18nOverlay.install(null)

    @Test fun overlaySwitchRecomposesInPlaceAndRememberedStateSurvives() {
        I18nOverlay.install(I18nOverlay.Table("es", mapOf("Home" to "Inicio")))
        compose.setContent {
            var taps by remember { mutableIntStateOf(0) }
            Column {
                // The same pattern the app root uses after FIXES 209: texts read the overlay's
                // snapshot state directly, with NO key() around the content.
                Text(I18nOverlay.en("Home"), Modifier.testTag("fixes209_text"))
                Text("taps=$taps", Modifier.testTag("fixes209_state")
                    .clickable { taps++ })
            }
        }
        compose.onNodeWithTag("fixes209_text").assertTextEquals("Inicio")
        compose.onNodeWithTag("fixes209_state").performClick()
        compose.onNodeWithTag("fixes209_state").assertTextEquals("taps=1")
        // Switching between two overlay languages (the base language stays English) recomposes the
        // text in place; the remembered counter is NOT reset, unlike the old key() rebuild.
        compose.runOnIdle { I18nOverlay.install(I18nOverlay.Table("fr", mapOf("Home" to "Accueil"))) }
        compose.onNodeWithTag("fixes209_text").assertTextEquals("Accueil")
        compose.onNodeWithTag("fixes209_state").assertTextEquals("taps=1")
        // Clearing the overlay (built-in language) is an in-place swap too.
        compose.runOnIdle { I18nOverlay.install(null) }
        compose.onNodeWithTag("fixes209_text").assertTextEquals("Home")
        compose.onNodeWithTag("fixes209_state").assertTextEquals("taps=1")
    }

    @Test fun appRootIsNotKeyedOnTheOverlayCodeAndTheSwitchIsAtomic() {
        val activity = File("src/main/java/com/repforge/app/MainActivity.kt").readText()
        assertFalse("the whole-tree key() rebuild must not come back",
            activity.contains("key(com.repforge.app.localization.I18nOverlay.code)"))
        // The table still loads from the stored code (cold start / system-menu changes).
        assertTrue(activity.contains("I18nOverlay.select(applicationContext,"))
        // The picker preloads the table before flipping the UI state: no intermediate English.
        val appearance = File("src/main/java/com/example/ui/viewmodel/VmAppearance.kt").readText()
        assertTrue(appearance.contains("I18nOverlay.select(context, code)"))
        assertTrue(appearance.contains("I18nOverlay.deactivate()"))
        // The one composable that cached overlay texts in remember{} keys on the overlay code.
        val heatmap = File("src/main/java/com/example/ui/components/visual/MuscleHeatmapCard.kt").readText()
        assertTrue(heatmap.contains("remember(title, lang, I18nOverlay.code)"))
        assertTrue(heatmap.contains("remember(lang, I18nOverlay.code)"))
    }
}
