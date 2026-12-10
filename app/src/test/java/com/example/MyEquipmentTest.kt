package com.example

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.model.AlternativeFilter
import com.example.model.EquipmentFit
import com.example.model.ExerciseItem
import com.example.model.MyEquipment
import com.example.model.exerciseAlternatives
import com.example.ui.screens.MyEquipmentSheet
import com.example.model.AppLanguage
import com.example.ui.theme.TrainPilotTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

/** "Az eszközeim": a profil gear listája szűr/ajánl, de nem tilt és nem talál ki adatot. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class MyEquipmentTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val home = MyEquipment.presetHome.joinToString(", ")
    private val gym = MyEquipment.presetGym.joinToString(", ")

    @Test fun everyPlannerEquipmentNeedIsCoveredByTheGymList() {
        val policy = JSONObject(requireNotNull(javaClass.getResourceAsStream("/native-planner-main-7473.json"))
            .bufferedReader().use { it.readText() }).getJSONObject("needs")
        val needed = linkedSetOf<String>()
        policy.keys().forEach { id -> val a = policy.getJSONArray(id); for (i in 0 until a.length()) needed += a.getString(i) }
        val keys = MyEquipment.gearKeys(gym)
        assertTrue("uncovered: ${needed - keys}", keys.containsAll(needed))
        MyEquipment.labels.forEach { label ->
            val (k, bodyweight) = MyEquipment.parseGearKeys(label)
            assertTrue("label maps to nothing: $label", k.isNotEmpty() || bodyweight)
        }
    }

    @Test fun commaFreeLowBarLabelSurvivesTheProfileRoundTripAndLegacySplitIsRepaired() {
        assertEquals(EquipmentFit.YES, MyEquipment.fit("inverted-row", false, gym))
        val roundTrip = MyEquipment.presetGym.joinToString(",").split(',').joinToString(", ")
        assertEquals(MyEquipment.presetGym.size, MyEquipment.selectedLabels(roundTrip).size)
        val legacy = "Saját testsúly, Alacsony, stabil rúd"
        assertTrue("low-bar" in MyEquipment.gearKeys(legacy))
        assertTrue("support" !in MyEquipment.gearKeys(legacy))
        assertEquals(2, MyEquipment.selectedLabels(legacy).size)
    }

    @Test fun fitIsYesNoOrUnknownAndNeverGuessed() {
        assertEquals(EquipmentFit.YES, MyEquipment.fit("pushup", false, "Saját testsúly"))
        assertEquals(EquipmentFit.NO, MyEquipment.fit("leg-press", false, home))
        assertEquals(EquipmentFit.YES, MyEquipment.fit("leg-press", false, gym))
        assertEquals(EquipmentFit.NO, MyEquipment.fit("barbell-back-squat", false, home))
        assertEquals(EquipmentFit.UNKNOWN, MyEquipment.fit("pull-up", false, home))
        assertEquals(EquipmentFit.UNKNOWN, MyEquipment.fit("custom-1", true, home))
        assertEquals(false, MyEquipment.isConfigured(""))
    }

    @Test fun myEquipmentAlternativeFilterDropsOnlyKnownMismatches() {
        fun e(id: String) = ExerciseItem(id = id, nameHu = id, equipmentHu = "x", catalogMuscleKeys = listOf("legs"))
        val current = e("db-squat-x")
        val pool = listOf(current, e("pushup"), e("leg-press"), e("pull-up"))
        val ids = exerciseAlternatives(current, pool, emptySet(), AlternativeFilter.MY_EQUIPMENT, myGearText = home).map { it.id }
        assertEquals(listOf("pull-up", "pushup"), ids.sorted())
    }

    @Test fun sheetTogglesItemsAndSavesLocationAndGear() {
        var saved: Pair<String, List<String>>? = null
        compose.setContent { TrainPilotTheme {
            MyEquipmentSheet(AppLanguage.HU, "Otthon", "Saját testsúly", true, {}, { l, g -> saved = l to g })
        } }
        compose.onNodeWithTag("my_equipment_item_Kettlebell").performScrollTo().performClick()
        compose.onNodeWithTag("my_equipment_location_Edzőterem").performScrollTo().performClick()
        compose.onNodeWithTag("my_equipment_save").performScrollTo().performClick()
        compose.runOnIdle { assertEquals("Edzőterem" to listOf("Saját testsúly", "Kettlebell"), saved) }
    }
}
