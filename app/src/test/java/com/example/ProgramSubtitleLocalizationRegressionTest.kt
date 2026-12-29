package com.example

import com.example.model.AppLanguage
import com.example.ui.screens.programCardShortSubtitle
import com.example.ui.viewmodel.TrainPilotViewModel
import com.example.ui.viewmodel.mapProgramRows
import com.repforge.app.data.db.ProgramDayEntity
import com.repforge.app.data.db.ProgramEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProgramSubtitleLocalizationRegressionTest {
    @Test fun savedProfilePlanCardShowsTheSummaryInTheSelectedLanguage() {
        val raw = "Újrakezdő • Heti 3 nap • 45 perc • Saját testsúly + Kézisúlyzó pár (2 db) (+1)"
        val program = restore(raw)
        assertEquals(raw, programCardShortSubtitle(program, AppLanguage.HU))
        assertEquals("Returning beginner • 3 days/week • 45 min • Body weight + Dumbbell pair (2) (+1)",
            programCardShortSubtitle(program, AppLanguage.EN))
        assertEquals("Wiedereinsteiger • 3 Tage/Woche • 45 Min. • Körpergewicht + Kurzhantelpaar (2) (+1)",
            programCardShortSubtitle(program, AppLanguage.DE))
        assertEquals("Reîncepător • 3 zile/săpt. • 45 min • Greutatea corpului + Pereche de gantere (2) (+1)",
            programCardShortSubtitle(program, AppLanguage.RO))
    }

    @Test fun oldProfileFormatAndUserDescriptionStillWork() {
        assertEquals("Beginner • 2 days/week • 30 min",
            programCardShortSubtitle(restore("Kezdő • 2 nap/hét • 30 perc"), AppLanguage.EN))
        assertEquals("Beginner • 2 days/week • 30 min • Mixed (home + gym)",
            programCardShortSubtitle(restore("Kezdő • Heti 2 nap • 30 perc • Vegyes (Otthon + Terem)"), AppLanguage.EN))
        assertEquals("Saját megjegyzésem • 1 workout days",
            programCardShortSubtitle(restore("Saját megjegyzésem"), AppLanguage.EN))
    }

    private fun restore(description: String) = TrainPilotViewModel().mapProgramRows(
        listOf(ProgramEntity("custom_plan_feedback", "Saját terv", "My plan", "Mein Plan", "Planul meu",
            "Otthon", "Újrakezdő", description, false, true, "custom", null, 1, "", 0, 0L, "{}")),
        listOf(ProgramDayEntity("custom_plan_feedback:A", "custom_plan_feedback", "A", "A nap",
            "Day A", "Tag A", "Ziua A", 0, "[]")),
        emptyMap(),
        null
    ).single()
}
