package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.repforge.app.data.db.TrainPilotDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

/** Released 1.7.16 DDL, independent of the current Room compiler and entities. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomV1CompatibilityTest {
    @Test fun releasedV1SurvivesFirstOpenAndReopen() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "room-v1-${UUID.randomUUID()}.db"
        try {
            // Omit room_master_table deliberately. Room must validate the existing tables
            // before installing its identity, then check that identity on the second open.
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { sql ->
                sql.setForeignKeyConstraintsEnabled(true)
                for (file in listOf("trainpilot-room-v1.sql", "trainpilot-room-v1-sample.sql")) {
                    File("src/test/resources/$file").forEachLine { line ->
                        if (line.isNotBlank()) sql.execSQL(line)
                    }
                }
                sql.version = 1
            }
            repeat(2) {
                val db = Room.databaseBuilder(context, TrainPilotDatabase::class.java, name).build()
                try {
                    runBlocking {
                        val history = db.workoutHistoryDao()
                        val workout = requireNotNull(history.getWorkoutWithDetails("sync-id"))
                        assertEquals("w", workout.workout.id)
                        assertEquals(3L, workout.workout.ownerEpoch193)
                        val set = workout.exercises.single().sets.single()
                        assertEquals("set", set.setId)
                        assertEquals("route-reference", set.gpsRouteKey193)
                        assertTrue(set.done)
                        assertEquals("drive-id", workout.photos.single().driveFileId)
                        assertEquals(72.5, requireNotNull(db.bodyWeightDao().getWeightById("weight")).kg, 0.0)
                        assertEquals("old-key", history.getHistoryTombstone("removed")?.workoutKey)
                        assertEquals("""{"ok":true}""", db.keyValueDocumentDao().getDocument("sample")?.json)
                    }
                } finally {
                    db.close()
                }
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
