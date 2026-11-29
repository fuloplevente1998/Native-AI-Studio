package com.example.ui.theme

/*
 * Rim profile, directional lobes and bezel-only clipping adapted from
 * Matcher, patches/ExpressiveGlass.java (https://github.com/ryslavy/matcher).
 *
 * MIT License
 * 
 * Copyright (c) 2026 Gathin
 * 
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 * 
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 * 
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

internal fun matcherRimAllowed(glass: Boolean, sdk: Int, powerSave: Boolean, overlay: Boolean,
    clarity: Int, role: GlassMaterialRole, explicitMeasurement: Boolean, fullOptics: Boolean): Boolean =
    glass && sdk >= 33 && !powerSave && !overlay && clarity > 0 &&
        (fullOptics || explicitMeasurement) &&
        (role == GlassMaterialRole.Navigation || role == GlassMaterialRole.Selection ||
            role == GlassMaterialRole.Button || (explicitMeasurement && role == GlassMaterialRole.Performance))

/** One small static palette texture per scene/window, never a screenshot or personal photo.
 * Replaced on palette, size or phase change. The slowly drifting palette uses a
 * 2 Hz texture refresh rather than repeatedly evaluating four scene lights for each rim pixel.
 */
internal data class MatcherTextureKey(val paletteId: Int, val background: Color, val primary: Color,
    val width: Int, val height: Int, val seconds: Float)

internal fun matcherTextureSize(width: Int, height: Int): Pair<Int, Int> {
    val scale = minOf(1f, 320f / maxOf(width, height, 1))
    return (width * scale).roundToInt().coerceAtLeast(1) to (height * scale).roundToInt().coerceAtLeast(1)
}

/** Frozen scenes retain the exact phase. Living scenes drift slowly (53–79 s periods):
 * reuse a single texture for up to 500 ms, then replace it. No animation clock here.
 */
internal fun matcherTexturePhase(seconds: Float, frozen: Boolean): Float =
    if (frozen) seconds else floor(seconds * 2f) / 2f

/** The sharp and soft samples have the same window-space coordinates, but separate
 * cached images. Only the small soft image is convolved; shader sampling is constant cost. */
internal data class MatcherTextures(val sharp: BitmapShader, val soft: BitmapShader)

internal fun matcherSoftTextureSize(width: Int, height: Int): Pair<Int, Int> {
    val scale = minOf(1f, 160f / maxOf(width, height, 1))
    return (width * scale).roundToInt().coerceAtLeast(1) to (height * scale).roundToInt().coerceAtLeast(1)
}

/** Opaque palette scene, separable 3-tap tent filter with edge clamping. Preserve hue
 * and the existing sRGB luminance bound by averaging, never adding white. */
internal fun matcherBlurPixels(pixels: IntArray, w: Int, h: Int): IntArray {
    require(w > 0 && h > 0 && pixels.size == w * h)
    fun blend(a: Int, b: Int, c: Int): Int {
        fun channel(shift: Int): Int =
            (((a ushr shift) and 255) + 2 * ((b ushr shift) and 255) + ((c ushr shift) and 255)) / 4
        return (0xff shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    }
    val horizontal = IntArray(pixels.size)
    val result = IntArray(pixels.size)
    for (y in 0 until h) for (x in 0 until w) {
        val i = y * w + x
        horizontal[i] = blend(pixels[y * w + (x - 1).coerceAtLeast(0)], pixels[i],
            pixels[y * w + (x + 1).coerceAtMost(w - 1)])
    }
    for (y in 0 until h) for (x in 0 until w) {
        val i = y * w + x
        result[i] = blend(horizontal[(y - 1).coerceAtLeast(0) * w + x], horizontal[i],
            horizontal[(y + 1).coerceAtMost(h - 1) * w + x])
    }
    return result
}

internal class MatcherBackdropCache {
    private var key: MatcherTextureKey? = null
    private var texture: MatcherTextures? = null

    @RequiresApi(33)
    fun source(palette: TrainPilotPalette, width: Int, height: Int, seconds: Float): MatcherTextures {
        val next = MatcherTextureKey(palette.id, palette.background, palette.primary, width, height, seconds)
        if (key == next) texture?.let { return it }
        val (w, h) = matcherTextureSize(width, height)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val sx = w.toFloat() / width.coerceAtLeast(1)
        val sy = h.toFloat() / height.coerceAtLeast(1)
        canvas.scale(sx, sy)
        val fw = width.toFloat()
        val fh = height.toFloat()
        paint.shader = LinearGradient(0f, 0f, 0f, fh, GlassScene.base(palette, 0f).toArgb(),
            GlassScene.base(palette, 1f).toArgb(), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, fw, fh, paint)
        val tones = GlassScene.guardedTones(palette)
        val stops = floatArrayOf(0f, .20f, .40f, .60f, .80f, 1f)
        GlassScene.blobs(fw, fh, seconds).forEachIndexed { index, blob ->
            val colors = stops.map { t -> tones[index].copy(alpha = blob.strength * GlassScene.lightFalloff(t)).toArgb() }.toIntArray()
            paint.shader = RadialGradient(blob.x, blob.y, blob.radius.coerceAtLeast(1f), colors, stops, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, fw, fh, paint)
        }
        paint.shader = LinearGradient(0f, 0f, 0f, fh * GlassScene.TOP_LIGHT_END,
            Color.Black.copy(alpha = GlassScene.TOP_SHADE_ALPHA).toArgb(), Color.Transparent.toArgb(), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, fw, fh, paint)
        // Generate the smaller soft source once per cache key, not five times per rim pixel.
        val (bw, bh) = matcherSoftTextureSize(width, height)
        val reduced = Bitmap.createScaledBitmap(bitmap, bw, bh, true)
        val pixels = IntArray(bw * bh)
        reduced.getPixels(pixels, 0, bw, 0, 0, bw, bh)
        val blurred = Bitmap.createBitmap(matcherBlurPixels(pixels, bw, bh), bw, bh, Bitmap.Config.ARGB_8888)
        // Do not recycle old sources: a recorded GPU frame may still own them.
        fun bind(image: Bitmap): BitmapShader = BitmapShader(image, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply {
                setScale(width.toFloat() / image.width, height.toFloat() / image.height)
            })
            setFilterMode(BitmapShader.FILTER_MODE_LINEAR)
        }
        return MatcherTextures(bind(bitmap), bind(blurred)).also { texture = it; key = next }
    }
}

/** Matcher-style meniscus optics; separate AGSL program, no Kyant lens parameter adjustment.
 * Draw only the outer bezel before foreground content. The centre is untouched. Sampling
 * is restricted to the window's procedural palette scene, not other controls or windows.
 */
@Composable
internal fun Modifier.matcherCrystalRim(palette: TrainPilotPalette, shape: Shape, role: GlassMaterialRole,
    explicitMeasurement: Boolean = false): Modifier {
    val fullOptics = LocalGlassOpticsEnabled.current
    if (!matcherRimAllowed(palette.isLiquidGlass, Build.VERSION.SDK_INT, LocalGlassPowerSave.current,
            LocalGlassOverlay.current, palette.glassClarity, role, explicitMeasurement, fullOptics)) return this
    val scene = LocalGlassScene.current ?: return this
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val width = with(density) { config.screenWidthDp.dp.roundToPx() }.coerceAtLeast(1)
    val height = with(density) { config.screenHeightDp.dp.roundToPx() }.coerceAtLeast(1)
    val motion = rememberGlassMotionEnabled()
    val phase = remember(scene, fullOptics, motion) { derivedStateOf {
        matcherTexturePhase(scene.seconds, !fullOptics || !motion || scene.coveredBySheet)
    } }
    val origin = remember { mutableStateOf<Offset?>(null) }
    val tint = LiquidGlassPalettes.swatchColor(palette.id) ?: palette.primary
    return onGloballyPositioned { origin.value = it.positionInRoot() }.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val radii = outline.glassCornerRadii()
        val clear = palette.glassClarity.coerceIn(0, 100) / 100f
        val bezel = ((if (role == GlassMaterialRole.Performance) 9f else 7f) * (.55f + .45f * clear))
            .dp.toPx().coerceAtMost(size.minDimension * .23f)
        val supportedShape = outline is Outline.Rounded || outline is Outline.Rectangle
        onDrawWithContent {
            val at = origin.value
            if (supportedShape && at != null && scene.image == null && bezel >= 1f && Build.VERSION.SDK_INT >= 33) {
                drawIntoCanvas { canvas ->
                    if (canvas.nativeCanvas.isHardwareAccelerated && MatcherRimProgram33.usable) runCatching {
                        val source = scene.matcherBackdropCache.source(palette, width, height, phase.value)
                        MatcherRimProgram33.draw(canvas.nativeCanvas, size.width, size.height,
                            radii, bezel, density.density, clear, at, tint, source)
                    }.onFailure { MatcherRimProgram33.disable() }
                }
            }
            drawContent()
        }
    }
}

@RequiresApi(33)
private object MatcherRimProgram33 {
    private var disabled = false
    private val program by lazy {
        runCatching { RuntimeShader(MATCHER_RIM_AGSL) }.onFailure { disable() }.getOrNull()
    }
    val usable: Boolean get() = !disabled && program != null
    fun disable() {
        if (!disabled) Log.w("MatcherCrystalRim", "Experimental rim unavailable; existing material retained")
        disabled = true
    }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    fun draw(canvas: Canvas, width: Float, height: Float, radii: FloatArray, bezel: Float,
        density: Float, clarity: Float, origin: Offset, tint: Color, source: MatcherTextures) {
        val shader = program ?: return
        shader.setInputShader("uSharp", source.sharp)
        shader.setInputShader("uBlur", source.soft)
        shader.setFloatUniform("uPanelSize", width, height)
        shader.setFloatUniform("uScreenOrigin", origin.x, origin.y)
        shader.setFloatUniform("uRadii", radii[0], radii[1], radii[2], radii[3])
        shader.setFloatUniform("uBezel", bezel)
        shader.setFloatUniform("uPx", density)
        shader.setFloatUniform("uRefract", (16f + 38f * clarity) * density)
        shader.setFloatUniform("uChromatic", (1.5f + 5.5f * clarity) * density)
        shader.setFloatUniform("uStrength", clarity)
        shader.setFloatUniform("uRimTint", tint.red, tint.green, tint.blue)
        paint.shader = shader
        val save = canvas.save()
        try {
            // Conservative rectangular hole inside every rounded corner (Matcher bezel strategy).
            val r = radii.maxOrNull() ?: 0f
            val inset = ceil(maxOf(bezel + 2f, (bezel + 2f) * .70711f + r * .29289f))
            if (width > 2f * inset + 4f && height > 2f * inset + 4f)
                canvas.clipOutRect(inset, inset, width - inset, height - inset)
            canvas.drawRect(0f, 0f, width, height, paint)
        } finally {
            canvas.restoreToCount(save)
            paint.shader = null
        }
    }
}

/** Adapted Matcher panel rim: rational/circular curvature, five-channel spectral sampling,
 * diffuse/clear mixing and opposing directional highlights. Bounded body luminance, with
 * a narrow specular hairline; no external-app mode, noise, animated ripple or interior pass.
 */
internal const val MATCHER_RIM_AGSL = """
    uniform shader uSharp;
    uniform shader uBlur;
    uniform float2 uPanelSize;
    uniform float2 uScreenOrigin;
    uniform float4 uRadii;
    uniform float uBezel;
    uniform float uPx;
    uniform float uRefract;
    uniform float uChromatic;
    uniform float uStrength;
    uniform float3 uRimTint;

    float3 soft(float2 p) {
        return float3(uBlur.eval(p).rgb);
    }
    float3 limitLuma(float3 c) {
        c = clamp(c, 0.0, 1.0);
        float3 l = mix(c / 12.92, pow((c + .055) / 1.055, float3(2.4)), step(float3(.04045), c));
        float v = dot(l, float3(.2126,.7152,.0722));
        if (v <= .145) return c;
        l *= .145 / v;
        return mix(l * 12.92, 1.055 * pow(l, float3(1.0/2.4)) - .055, step(float3(.0031308), l));
    }
    half4 main(float2 p0) {
        float2 h = uPanelSize * .5;
        float2 p = p0-h;
        float r = p.y < 0.0 ? (p.x < 0.0 ? uRadii.x : uRadii.y) : (p.x < 0.0 ? uRadii.w : uRadii.z);
        r = clamp(r, 0.0, min(h.x,h.y));
        float2 q = abs(p)-h+float2(r);
        float2 qPos = max(q, float2(0.0));
        float d = length(qPos)+min(max(q.x,q.y),0.0)-r;
        float mask = 1.0-smoothstep(-.75,.75,d);
        float distIn = max(0.0,-d);
        if (mask <= .001 || distIn >= uBezel) return half4(0.0);
        float2 grad = (q.x > 0.0 || q.y > 0.0) ? normalize(qPos+float2(1e-5)) :
            (q.x > q.y ? float2(1.0,0.0) : float2(0.0,1.0));
        float2 n = grad*float2(p.x < 0.0 ? -1.0 : 1.0,p.y < 0.0 ? -1.0 : 1.0);
        float t = clamp(distIn/max(1.0,uBezel),0.0,1.0);
        float u = 1.0-t;
        float grav = (pow(1.0+4.0*t,-2.0)-.04)/.96;
        float circleProf = 1.0-sqrt(max(0.0,1.0-u*u));
        float curve = mix(grav,circleProf,.35);
        float corner = .28+.72*clamp(abs(p.x*p.y)/max(1.0,h.x*h.y)*1.65,0.0,1.0);
        float ca = curve*uChromatic*corner;
        float2 uv = uScreenOrigin+p0-n*curve*uRefract;
        float3 sR = float3(uSharp.eval(uv+n*ca).rgb);
        float3 sO = float3(uSharp.eval(uv+n*ca*.45).rgb);
        float3 sG = float3(uSharp.eval(uv).rgb);
        float3 sC = float3(uSharp.eval(uv-n*ca*.45).rgb);
        float3 sB = float3(uSharp.eval(uv-n*ca).rgb);
        float3 sharp = float3(sR.r*.55+sO.r*.45,sO.g*.22+sG.g*.56+sC.g*.22,sC.b*.45+sB.b*.55);
        float3 col = mix(soft(uv),sharp,clamp(pow(curve,.68)*uStrength,0.0,.92));
        float luma = dot(col,float3(.2126,.7152,.0722));
        col = limitLuma(mix(float3(luma),col,1.35));
        float ld = dot(n,float2(-.4472,-.8944));
        float front = pow(max(ld,0.0),3.6);
        float back = pow(max(-ld,0.0),3.8);
        float hair = clamp(1.0-abs(distIn-uPx)/(1.65*uPx),0.0,1.0);
        float glow = (1.0-smoothstep(0.0,uBezel*.58,distIn)) * (1.0-hair);
        float caustic = (1.0-smoothstep(0.0,uBezel*.36,abs(distIn-uBezel*.30))) * (.12*front+.06*back);
        col = limitLuma(mix(col,uRimTint,clamp(glow*.30+caustic,0.0,.42)));
        float strength = uStrength*(.72+.28*uStrength);
        float a = pow(1.0-smoothstep(0.0,1.0,t),1.08)*.84*strength;
        float spec = clamp(hair*(.07+.50*(front+back))*strength,0.0,.55);
        float3 shine = mix(float3(1.0),uRimTint,.24);
        float outA = spec+a*(1.0-spec);
        float3 premul = shine*spec+col*a*(1.0-spec);
        return half4(half3(premul*mask),half(outA*mask));
    }
"""
