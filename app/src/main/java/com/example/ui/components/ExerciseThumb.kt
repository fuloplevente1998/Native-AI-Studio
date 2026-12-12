package com.example.ui.components

import com.repforge.app.ui.theme.SoftShape

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.ExerciseItem
import com.example.ui.theme.LocalTrainPilotPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Kicsi, kis felbontásban dekódolt poszter (listák, alternatívák); a saját gyakorlatnak nincs képe, ikon jelenik meg. */
internal class ExerciseThumbCache(maxBytes: Int = 8 * 1024 * 1024) : LruCache<String, ImageBitmap>(maxBytes) {
    override fun sizeOf(key: String, value: ImageBitmap) = value.asAndroidBitmap().allocationByteCount
}

private val posters = ExerciseThumbCache()
private val posterDispatcher = Dispatchers.IO.limitedParallelism(2)

@Composable
internal fun rememberExercisePoster(poster: String?, sampleSize: Int): ImageBitmap? {
    val assets = LocalContext.current.assets
    if (poster == null) return null
    // produceState restarts its producer on key changes but retains the previous bitmap.
    return key(poster, sampleSize) {
        val cacheKey = remember { "$poster@$sampleSize" }
        val cached = remember { posters.get(cacheKey) }
        val image by produceState(cached) {
            if (value == null) value = withContext(posterDispatcher) {
                posters.get(cacheKey) ?: try {
                    assets.open(poster).use { stream ->
                        BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = sampleSize })
                    }?.asImageBitmap()?.also { posters.put(cacheKey, it) }
                } catch (_: java.io.IOException) { null }
            }
        }
        image
    }
}

@Composable
internal fun ExerciseThumb(exercise: ExerciseItem, size: Dp, modifier: Modifier = Modifier) =
    ExercisePoster(exercise, modifier.size(size), size / 2, sampleSize = 4)

/** Rácskártya: a szülő által megadott méretben (pl. négyzet), nagyobb felbontásban dekódolva; saját gyakorlatnak ikon. */
@Composable
internal fun ExercisePoster(exercise: ExerciseItem, modifier: Modifier, iconSize: Dp, sampleSize: Int = 2) {
    val palette = LocalTrainPilotPalette.current
    val poster = ExerciseMediaAssets.forExercise(exercise.id, exercise.isCustom)?.poster
    val image = rememberExercisePoster(poster, sampleSize)
    Box(
        modifier.clip(com.repforge.app.ui.theme.SoftShape(10.dp))
            .background(palette.textSecondary.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        image?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
            ?: Icon(Icons.Default.AccessibilityNew, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(iconSize))
    }
}
