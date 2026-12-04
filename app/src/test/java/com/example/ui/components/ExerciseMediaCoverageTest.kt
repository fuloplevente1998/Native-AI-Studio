package com.example.ui.components

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.ExerciseItem
import com.repforge.app.data.db.NativeBuiltinCatalog
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.security.MessageDigest
import java.util.HexFormat

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExerciseMediaCoverageTest {
    @Test fun everyNativeBuiltinHasItsOwnBundledClipAndPoster() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val assets = context.assets
        val relativeManifest = "docs/design/468/manifest.json"
        val manifest = listOf(File(relativeManifest), File("../$relativeManifest")).first(File::isFile)
        val entries = JSONObject(manifest.readText()).getJSONObject("exercises")
        val ids = NativeBuiltinCatalog.exercises.map { it.id }.toSet()
        assertEquals(ids, entries.keys().asSequence().toSet())
        val expectedFiles = ids.flatMap { listOf("$it/clip.mp4", "$it/poster.webp") }.toSet()
        // Android lists the child folders, while Robolectric also returns recursive asset paths.
        val files = assets.list("exercise-videos").orEmpty().flatMap { entry ->
            if ('/' in entry) listOf(entry) else assets.list("exercise-videos/$entry").orEmpty().map { "$entry/$it" }
        }
        assertEquals(expectedFiles, files.toSet())

        val digest = MessageDigest.getInstance("SHA-256")
        val seenClips = mutableSetOf<String>()
        for (id in ids) {
            val paths = requireNotNull(ExerciseMediaAssets.forExercise(id, isCustom = false))
            val video = entries.getJSONObject(id).getJSONObject("offlineVideo")
            for ((key, filename) in listOf("clip" to "clip.mp4", "poster" to "poster.webp")) {
                val expected = video.getJSONObject(key)
                val path = if (key == "clip") paths.clip else paths.poster
                assertEquals("exercise-videos/$id/$filename", path)
                assertEquals(path, expected.getString("asset"))
                val bytes = assets.open(path).use { it.readBytes() }
                assertEquals(path, expected.getInt("bytes"), bytes.size)
                val hash = HexFormat.of().formatHex(digest.digest(bytes))
                assertEquals(path, expected.getString("sha256"), hash)
                if (key == "clip") assertTrue("Duplicate exercise video: $id", seenClips.add(hash))
            }
        }
    }

    @Test fun anExplicitIdWinsAndAmbiguousNamesOrCustomIdsCannotBorrowMedia() {
        val builtin = ExerciseItem(id = "db-curl", nameHu = "Bicepszezés")
        val custom = builtin.copy(id = "my-curl", isCustom = true)
        val catalog = listOf(custom, builtin)
        assertEquals(builtin, catalog.findExerciseForVideo("Bicepszezés", "db-curl"))
        assertNull(catalog.findExerciseForVideo("Bicepszezés", "unknown"))
        assertNull(catalog.findExerciseForVideo("Bicepszezés", null))
        assertNull(ExerciseMediaAssets.forExercise(builtin.id, isCustom = true))
        assertNull(ExerciseMediaAssets.forExercise("../db-curl", isCustom = false))
    }
}
