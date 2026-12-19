package com.repforge.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Legacy private paths can still occur in settings and portable backups. */
internal object GlassBackdropImages {
    const val DIR = "glass_backdrop"
    const val PORTABLE_KEY = "glassBackdropImage2809"
    private const val MAX_EDGE = 1440
    private val pathPattern = Regex("""glass_backdrop/backdrop_[0-9a-f]{32}\.jpg""")

    /** Only our own file names are accepted, so a backup can never point at another private file. */
    fun isValidPath(path: String): Boolean = pathPattern.matches(path)

    /** The portable (backup) value: the validated relative path, or "" for none. Never image bytes. */
    fun portable(path: String): String = if (isValidPath(path)) path else ""

    fun file(context: Context, path: String): File? = if (isValidPath(path)) File(context.filesDir, path) else null

    /** Decoded image for the backdrop; null when missing (e.g. restored on another device) or unreadable. */
    fun load(context: Context, path: String): Bitmap? {
        val file = file(context, path)?.takeIf { it.isFile } ?: return null
        return BitmapFactory.decodeFile(file.absolutePath)
    }

    /** Pixel size after downscaling, for tests: the longer edge never exceeds [MAX_EDGE]. */
    fun storedSize(width: Int, height: Int): Pair<Int, Int> {
        val scale = min(1f, MAX_EDGE.toFloat() / max(width, height).coerceAtLeast(1))
        return max(1, (width * scale).roundToInt()) to max(1, (height * scale).roundToInt())
    }
}
