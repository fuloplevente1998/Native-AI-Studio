package com.example.ui.components.inappvideo

import android.content.res.AssetManager
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.IOException

internal enum class ExercisePlaybackSpeed(val factor: Float) {
    HALF(.5f), THREE_QUARTERS(.75f), NORMAL(1f);

    fun label(english: Boolean): String {
        val number = factor.toString().removeSuffix(".0")
        return (if (english) number else number.replace('.', ',')) + "×"
    }
}

/** Owns one decoder for the open dialog, including both window sizes. Called on the main thread. */
internal class OfflineExercisePlayback(
    private val assets: AssetManager,
    private val assetPath: String,
    autoplay: Boolean,
) : TextureView.SurfaceTextureListener {
    private var decoder: MediaPlayer? = null
    private var surface: Surface? = null
    private var startWhenPrepared = autoplay
    private var foreground = false
    private var disposed = false

    var speed by mutableStateOf(ExercisePlaybackSpeed.NORMAL)
        private set
    private var appliedSpeed = ExercisePlaybackSpeed.NORMAL

    var failed by mutableStateOf(false)
        private set
    var videoVisible by mutableStateOf(false)
        private set
    var playing by mutableStateOf(false)
        private set
    var durationMs by mutableIntStateOf(0)
        private set
    var positionMs by mutableIntStateOf(0)
        private set

    fun setForeground(active: Boolean) {
        foreground = active
        if (!active && playing) {
            decoder?.pause()
            playing = false
        } else if (active && startWhenPrepared && durationMs > 0) {
            play()
        }
    }

    fun togglePlayback() {
        val player = decoder ?: return
        if (durationMs <= 0 || !foreground) return
        if (playing) {
            player.pause()
            playing = false
            samplePosition()
        } else play()
    }

    fun selectSpeed(rate: ExercisePlaybackSpeed) {
        val player = decoder ?: return
        if (durationMs <= 0) return
        speed = rate
        // MediaPlayer resumes when nonzero playback params are set. Defer while paused.
        if (playing) applySpeed(player)
    }

    private fun applySpeed(player: MediaPlayer) {
        if (speed == appliedSpeed) return
        try {
            player.playbackParams = player.playbackParams.setSpeed(speed.factor)
            appliedSpeed = speed
        } catch (_: RuntimeException) {
            // Some vendor decoders reject rate changes. Keep the last working rate.
            speed = appliedSpeed
        }
    }

    fun seekTo(ms: Int) {
        if (durationMs <= 0) return
        positionMs = ms.coerceIn(0, durationMs - 1)
        decoder?.seekTo(positionMs.toLong(), MediaPlayer.SEEK_CLOSEST)
    }

    fun samplePosition() {
        if (durationMs > 0) decoder?.let { positionMs = it.currentPosition }
    }

    private fun play() {
        if (!foreground || surface == null) return
        val player = decoder ?: return
        player.start()
        applySpeed(player)
        playing = true
        startWhenPrepared = false
    }

    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
        if (disposed || failed) return
        val target = Surface(texture)
        surface = target
        decoder?.let {
            it.setSurface(target)
            if (startWhenPrepared && durationMs > 0) play()
            return
        }
        val player = MediaPlayer()
        decoder = player
        try {
            assets.openFd(assetPath).use { fd ->
                player.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
            }
            player.setSurface(target)
            player.setOnErrorListener { _, _, _ -> fail(); true }
            player.setOnInfoListener { _, what, _ ->
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) videoVisible = true
                false
            }
            player.setOnPreparedListener {
                durationMs = it.duration.coerceAtLeast(0)
                it.isLooping = true
                it.setVolume(0f, 0f)
                if (startWhenPrepared) play()
            }
            player.prepareAsync()
        } catch (_: IOException) {
            fail()
        } catch (_: RuntimeException) {
            fail()
        }
    }

    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
        if (playing) {
            decoder?.pause()
            playing = false
            startWhenPrepared = foreground
        }
        decoder?.setSurface(null)
        surface?.release()
        surface = null
        videoVisible = false
        return true
    }

    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = Unit
    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit

    private fun fail() {
        failed = true
        playing = false
        durationMs = 0
        decoder?.release()
        decoder = null
    }

    fun release() {
        disposed = true
        decoder?.release()
        decoder = null
        surface?.release()
        surface = null
    }
}
