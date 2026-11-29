package com.example.ui.theme

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.view.View
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import java.util.WeakHashMap

/** Explicit opt-in; no live effects on dense rows, measurement or reduced-motion paths. */
internal fun glassDomeLensAllowed(optIn: Boolean, fullOptics: Boolean, powerSave: Boolean,
    motion: Boolean, overlay: Boolean, supported: Boolean, hardware: Boolean): Boolean =
    optIn && fullOptics && !powerSave && motion && !overlay && supported && hardware

/** One transient dome per recording window, even during overlapping release/next press. */
internal class GlassDomeOwner {
    var current by mutableStateOf<Any?>(null)
        private set

    fun claim(token: Any) { current = token }
    fun release(token: Any) { if (current === token) current = null }
}

private val domeOwners = WeakHashMap<View, GlassDomeOwner>()

internal fun glassDomeOwner(view: View): GlassDomeOwner =
    domeOwners.getOrPut(view) { GlassDomeOwner() }

/** The local control's own drawing, not a new screenshot or backdrop capture.
 * The caller installs this modifier only while the opted-in control owns the press. */
internal fun Modifier.glassPressedDome(view: View, shape: Shape?,
    point: () -> Offset, progress: () -> Float): Modifier {
    if (Build.VERSION.SDK_INT < 33) return this
    return graphicsLayer {
        val raw = point()
        val strength = GlassTouchBubble.alpha(progress())
        if (shape != null) {
            this.shape = shape
            clip = true
        }
        renderEffect = if (!raw.isSpecified || strength <= .001f || !view.isHardwareAccelerated) null
        else GlassPressedDome33.effect(view, GlassTouchBubble.clampToBounds(raw, size),
            GlassTouchBubble.radiusPx(size, density) * GlassTouchBubble.radiusFactor(progress()), strength)
    }
}

/** #378 dome profile: preserve alpha; outside the radius return the original content.
 * Shader is prepared on the first opted-in press, retained per window, never per row. */
@RequiresApi(33)
private object GlassPressedDome33 {
    private const val MAGNIFY = .14f
    private const val SOURCE = """
        uniform shader content;
        uniform float2 center;
        uniform float radius;
        uniform float strength;
        uniform float magnify;
        half4 main(float2 pos) {
            float2 d = pos - center;
            float r = length(d) / max(radius, 1.0);
            if (r >= 1.0 || strength <= 0.0) return content.eval(pos);
            // A smooth meniscus: zero displacement and slope at the outer edge.
            float dome = 1.0 - r * r;
            float k = 1.0 - magnify * strength * dome * dome;
            half4 c = content.eval(center + d * k);
            return c;
        }
    """
    private class Program {
        var failed = false
        var shader: RuntimeShader? = null
    }
    private val programs = WeakHashMap<View, Program>()

    fun effect(view: View, center: Offset, radius: Float, strength: Float): androidx.compose.ui.graphics.RenderEffect? {
        val program = programs.getOrPut(view) { Program() }
        if (program.failed) return null
        val shader = program.shader ?: runCatching { RuntimeShader(SOURCE) }
            .onFailure { program.failed = true }.getOrNull()?.also { program.shader = it } ?: return null
        return runCatching {
            shader.setFloatUniform("center", center.x, center.y)
            shader.setFloatUniform("radius", radius)
            shader.setFloatUniform("strength", strength)
            shader.setFloatUniform("magnify", MAGNIFY)
            RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
        }.onFailure { program.failed = true }.getOrNull()
    }
}
