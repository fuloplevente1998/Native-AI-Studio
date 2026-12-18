package com.repforge.app

import android.content.Context
import java.io.File

/**
 * 2809/1 B: path rules for the retired Liquid Glass background image. The feature was removed in
 * 1.7.9 (FIXES 189); what remains is the data-compatibility surface: settings and portable backups
 * may still hold a relative private path, and restores must keep validating it exactly as before,
 * so a backup can never point at another private file. The import/decode machinery and the photo
 * rendering path are gone; a stored value simply has no visual effect.
 */
internal object GlassBackdropImages {
    const val DIR = "glass_backdrop"
    const val PORTABLE_KEY = "glassBackdropImage2809"
    private val pathPattern = Regex("""glass_backdrop/backdrop_[0-9a-f]{32}\.jpg""")

    /** Only our own file names are accepted, so a backup can never point at another private file. */
    fun isValidPath(path: String): Boolean = pathPattern.matches(path)

    /** The portable (backup) value: the validated relative path, or "" for none. Never image bytes. */
    fun portable(path: String): String = if (isValidPath(path)) path else ""

    fun file(context: Context, path: String): File? = if (isValidPath(path)) File(context.filesDir, path) else null
}
