package com.example.ui.components.inappvideo

import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import android.view.Window
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/** Samples only the visible embed in its dialog. Pixels stay in memory and are discarded. */
internal suspend fun youtubePreviewHasVisiblePixels(window: Window, view: View): Boolean? {
    if (!view.isShown || view.width < 32 || view.height < 24) return null
    val location = IntArray(2)
    view.getLocationInWindow(location)
    val insetX = view.width / 12
    val insetY = view.height / 12
    val rect = Rect(location[0] + insetX, location[1] + insetY,
        location[0] + view.width - insetX, location[1] + view.height - insetY)
    return suspendCancellableCoroutine { continuation ->
        val sample = Bitmap.createBitmap(32, 24, Bitmap.Config.ARGB_8888)
        try {
            PixelCopy.request(window, rect, sample, { status ->
                val visible = if (status == PixelCopy.SUCCESS) {
                    val pixels = IntArray(sample.width * sample.height)
                    sample.getPixels(pixels, 0, sample.width, 0, 0, sample.width, sample.height)
                    hasVisibleYouTubePixels(pixels)
                } else null
                sample.recycle()
                if (continuation.isActive) continuation.resume(visible)
            }, Handler(Looper.getMainLooper()))
        } catch (_: IllegalArgumentException) {
            sample.recycle()
            continuation.resume(null)
        }
    }
}

internal fun hasVisibleYouTubePixels(pixels: IntArray): Boolean {
    // Ignore a few stray pixels on a black surface, but count the player's own controls.
    val visible = pixels.count { pixel ->
        val red = pixel ushr 16 and 255
        val green = pixel ushr 8 and 255
        val blue = pixel and 255
        maxOf(red, green, blue) > 24
    }
    return visible >= maxOf(1, pixels.size / 100)
}
