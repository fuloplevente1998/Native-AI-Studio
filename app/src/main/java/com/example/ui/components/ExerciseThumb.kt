package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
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
private object ExerciseThumbCache {
    private val cache = LruCache<String, ImageBitmap>(80)
    fun get(path: String): ImageBitmap? = synchronized(cache) { cache.get(path) }
    fun put(path: String, image: ImageBitmap) { synchronized(cache) { cache.put(path, image) } }
}

@Composable
internal fun ExerciseThumb(exercise: ExerciseItem, size: Dp, modifier: Modifier = Modifier) {
    val palette = LocalTrainPilotPalette.current
    val assets = LocalContext.current.assets
    val poster = ExerciseMediaAssets.forExercise(exercise.id, exercise.isCustom)?.poster
    val image by produceState(poster?.let(ExerciseThumbCache::get), poster) {
        if (poster != null && value == null) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    assets.open(poster).use { stream ->
                        BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = 4 })
                    }?.asImageBitmap()?.also { ExerciseThumbCache.put(poster, it) }
                }.getOrNull()
            }
        }
    }
    Box(
        modifier.size(size).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
            .background(palette.textSecondary.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        image?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size)) }
            ?: Icon(Icons.Default.AccessibilityNew, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(size / 2))
    }
}
