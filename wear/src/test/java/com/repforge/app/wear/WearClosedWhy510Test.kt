package com.repforge.app.wear

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** #510: az óra megmondja, honnan jött egy edzés lezárt jelölése (kód + kor, azonosító nélkül). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WearClosedWhy510Test {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    @Test fun closureRecordsItsOriginAndKeepsTheClosedBehaviour() {
        WearClosureStore.rememberClosed193(context, "w-a", "inactiveSnapshot")
        assertTrue(WearClosureStore.isClosed(context, "w-a"))
        assertTrue(WearClosureStore.closedWhy(context, "w-a").startsWith("inactiveSnapshot "))
        assertTrue(WearClosureStore.closedWhy(context, "w-a").endsWith("s"))
        // A régi hívási alak továbbra is lezár, ok nélkül.
        WearClosureStore.rememberClosed193(context, "w-b")
        assertTrue(WearClosureStore.isClosed(context, "w-b"))
        assertTrue(WearClosureStore.closedWhy(context, "w-b").startsWith("unknown "))
    }

    @Test fun unknownWorkoutHasNoClosureOrigin() {
        assertFalse(WearClosureStore.isClosed(context, "w-never"))
        assertEquals("unknownOrigin", WearClosureStore.closedWhy(context, "w-never"))
    }
}
