package com.example

import com.example.model.BodyWeightLogItem
import com.example.ui.viewmodel.latestMeasuredKg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LatestMeasuredKgTest {
    @Test fun mappedMeasurementsSkipTheSummaryEvenWithSameDayEdits() {
        val first = BodyWeightLogItem("first", 80f, "2026-01-03", "")
        val updated = first.copy(id = "updated", kg = 79.5f)
        val result = listOf(first, updated).latestMeasuredKg { error("Unexpected summary query") }
        assertEquals(79.5f, requireNotNull(result), 0f)
    }

    @Test fun emptyListReadsSummaryOnceAndPreservesMissingValue() {
        val empty = emptyList<BodyWeightLogItem>()
        var queries = 0
        val fallback = empty.latestMeasuredKg { queries++; 81.25 }
        assertEquals(1, queries)
        assertEquals(81.25f, requireNotNull(fallback), 0f)
        assertNull(empty.latestMeasuredKg { null })
    }
}
