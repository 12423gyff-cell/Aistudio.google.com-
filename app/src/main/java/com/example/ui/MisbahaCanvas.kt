package com.example.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BeadStyle
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pure arc-length–parameterized J-curve helper representing the hanging Misbaha string.
 * Runs from top-right edge gracefully down and across the lower arc to bottom-left,
 * matching the exact silhouette of the luxury Tasbeeh composition.
 */
internal data class CurvePoint(
    val x: Float,
    val y: Float,
    val tangentDeg: Float,
    val arcLength: Float
)

internal class MisbahaCurve(width: Float, height: Float) {
    private val samples: List<CurvePoint>
    val totalLength: Float

    init {
        // Two smooth C1-continuous cubic Bézier segments:
        // Segment 1: top-right vertical descent curving inward down the right margin
        // Segment 2: sweeping lower bowl curve across bottom-center to bottom-left
        val p0 = Offset(width * 0.935f, -height * 0.04f)
        val p1 = Offset(width * 0.945f, height * 0.24f)
        val p2 = Offset(width * 0.905f, height * 0.50f)
        val p3 = Offset(width * 0.725f, height * 0.665f)

        val q0 = p3
        val q1 = Offset(width * 0.545f, height * 0.830f)
        val q2 = Offset(width * 0.245f, height * 0.785f)
        val q3 = Offset(-width * 0.06f, height * 0.685f)

        val rawPoints = ArrayList<Offset>(241)
        val stepsPerSeg = 120
        for (i in 0..stepsPerSeg) {
            val t = i.toFloat() / stepsPerSeg
            rawPoints.add(cubicBezier(p0, p1, p2, p3, t))
        }
        for (i in 1..stepsPerSeg) {
            val t = i.toFloat() / stepsPerSeg
            rawPoints.add(cubicBezier(q0, q1, q2, q3, t))
        }

        val built = ArrayList<CurvePoint>(rawPoints.size)
        var accLen = 0f
        for (i in rawPoints.indices) {
            val cur = rawPoints[i]
            if (i > 0) {
                val prev = rawPoints[i - 1]
                accLen += hypot(cur.x - prev.x, cur.y - prev.y)
            }
            val prevPt = rawPoints[max(0, i - 1)]
            val nextPt = rawPoints[min(rawPoints.lastIndex, i + 1)]
            val deg = (atan2(nextPt.y - prevPt.y, nextPt.x - prevPt.x) * 180.0 / PI).toFloat()
            built.add(CurvePoint(cur.x, cur.y, deg, accLen))
        }
        samples = built
        totalLength = accLen
    }

    fun pointAt(distance: Float): CurvePoint {
        if (samples.isEmpty()) return CurvePoint(0f, 0f, 0f, 0f)
        val clamped = distance.coerceIn(0f, totalLength)
        var lo = 0
        var hi = samples.lastIndex
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (samples[mid].arcLength < clamped) lo = mid + 1 else hi = mid
        }
        if (lo == 0) return samples.first()
        val a = samples[lo - 1]
        val b = samples[lo]
        val seg = (b.arcLength - a.arcLength).coerceAtLeast(0.0001f)
        val f = ((clamped - a.arcLength) / seg).coerceIn(0f, 1f)
        // Shortest angular interpolation
        var dAngle = b.tangentDeg - a.tangentDeg
        while (dAngle > 180f) dAngle -= 360f
        while (dAngle < -180f) dAngle += 360f
        return CurvePoint(
            x = a.x + (b.x - a.x) * f,
            y = a.y + (b.y - a.y) * f,
            tangentDeg = a.tangentDeg + dAngle * f,
            arcLength = clamped
        )
    }

    private fun cubicBezier(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
        val u = 1f - t
        val uu = u * u
        val uuu = uu * u
        val tt = t * t
        val ttt = tt * t
        return Offset(
            x = uuu * p0.x + 3f * uu * t * p1.x + 3f * u * tt * p2.x + ttt * p3.x,
            y = uuu * p0.y + 3f * uu * t * p1.y + 3f * u * tt * p2.y + ttt * p3.y
        )
    }
}

/**
 * High-speed physics interactive Misbaha Canvas:
 * - Draws the real crimson braided cord curving seamlessly across the J-path
 * - Draws photorealistic beads (Amber / Cyan Galaxy / Golden Nebula) + antique gold spacers
 * - Animates each tap smoothly across a visible pull gap without ever freezing or stuttering,
 *   even under rapid consecutive taps (10+ taps/sec)
 * - Renders the luxury Pearl + Galaxy Crystal + Gold Tassel hanging at the lowest curve point
 *   with damped pendulum sway reacting to every bead snap
 */
@Composable
fun InteractiveMisbahaCanvas(
    tapSequence: Int,
    beadStyle: BeadStyle,
    modifier: Modifier = Modifier
) {
    val amberBitmap = ImageBitmap.imageResource(id = R.drawable.tasbeeh_bead_amber)
    val cyanBitmap = ImageBitmap.imageResource(id = R.drawable.tasbeeh_bead_galaxy_cyan)
    val goldBitmap = ImageBitmap.imageResource(id = R.drawable.tasbeeh_bead_galaxy_gold)
    val spacerBitmap = ImageBitmap.imageResource(id = R.drawable.tasbeeh_spacer_gold)
    val cordBitmap = ImageBitmap.imageResource(id = R.drawable.tasbeeh_cord)
    val tasselBitmap = ImageBitmap.imageResource(id = R.drawable.tasbeeh_tassel)

    val activeBeadBitmap = when (beadStyle) {
        BeadStyle.AMBER -> amberBitmap
        BeadStyle.GALAXY_CYAN -> cyanBitmap
        BeadStyle.GALAXY_GOLD -> goldBitmap
    }
    // Amber sprite has vertical hole (-90 deg from tangent); Galaxy sprites have horizontal filigree caps (0 deg)
    val beadAngleOffset = if (beadStyle == BeadStyle.AMBER) -90f else 0f
    val beadGlowColor = when (beadStyle) {
        BeadStyle.AMBER -> Color(0xFFFFA826)
        BeadStyle.GALAXY_CYAN -> Color(0xFF38D9F5)
        BeadStyle.GALAXY_GOLD -> Color(0xFFF6C667)
    }

    // Continuous animated phase that smoothly chases tapSequence with adaptive catch-up speed
    var animatedPhase by remember { mutableFloatStateOf(tapSequence.toFloat()) }
    var targetPhase by remember { mutableFloatStateOf(tapSequence.toFloat()) }
    var tasselAngle by remember { mutableFloatStateOf(0f) }
    var tasselVelocity by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(tapSequence) {
        if (tapSequence.toFloat() < targetPhase) {
            // Reset cleanly without rewinding dozens of beads
            animatedPhase = tapSequence.toFloat()
            targetPhase = tapSequence.toFloat()
        } else {
            val delta = tapSequence.toFloat() - targetPhase
            targetPhase = tapSequence.toFloat()
            if (delta > 0f) {
                // Impulse to the hanging tassel when a bead is pulled
                tasselVelocity = (tasselVelocity + 28f).coerceIn(-65f, 65f)
            }
        }
    }

    // Smooth 60/120fps physics loop: accelerates automatically during rapid tapping so it never lags or freezes
    LaunchedEffect(Unit) {
        var lastFrameNs = 0L
        while (true) {
            withFrameNanos { frameNs ->
                if (lastFrameNs != 0L) {
                    val dt = ((frameNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)

                    val backlog = targetPhase - animatedPhase
                    if (backlog > 0.0005f) {
                        // Adaptive speed: luxurious 5.6 beads/sec on single taps, smoothly scaling up to keep up with rapid taps
                        val speed = max(5.6f, backlog * 9.5f)
                        val step = min(backlog, speed * dt)
                        animatedPhase += step
                    } else if (backlog < 0f) {
                        animatedPhase = targetPhase
                    }

                    // Damped harmonic pendulum for hanging tassel
                    if (kotlin.math.abs(tasselAngle) > 0.05f || kotlin.math.abs(tasselVelocity) > 0.05f) {
                        val stiffness = 42f
                        val damping = 4.8f
                        val accel = -stiffness * tasselAngle - damping * tasselVelocity
                        tasselVelocity += accel * dt
                        tasselAngle = (tasselAngle + tasselVelocity * dt).coerceIn(-16f, 16f)
                    } else {
                        tasselAngle = 0f
                        tasselVelocity = 0f
                    }
                }
                lastFrameNs = frameNs
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas

        val curve = MisbahaCurve(size.width, size.height)
        val beadSize = (size.width * 0.145f).coerceIn(48.dp.toPx(), 74.dp.toPx())
        val spacerW = beadSize * 0.34f
        val spacerH = beadSize * 0.25f
        val pitch = beadSize + spacerH * 0.85f

        // 1. Draw the braided crimson cord smoothly along the entire curve
        drawBraidedCord(curve, cordBitmap, cordWidth = (beadSize * 0.14f).coerceAtLeast(6.dp.toPx()))

        // 2. Compute the pull gap location (right lower bend so the traveling bead is super visible!)
        val gapStart = curve.totalLength * 0.45f
        val gapWidth = pitch * 1.18f
        val gapEnd = gapStart + gapWidth

        // Continuous phase fraction in [0, 1)
        val frac = (animatedPhase - floor(animatedPhase)).coerceIn(0f, 1f)
        // Smooth ease-out-cubic for the bead sliding across the gap
        val slideEase = 1f - (1f - frac) * (1f - frac) * (1f - frac)
        val stackShift = frac * pitch

        // 3. Draw hanging pure golden chalice + silk tassel anchored at the bottom-center bowl of the curve
        val tasselAnchorDist = curve.totalLength * 0.72f
        val tasselAnchor = curve.pointAt(tasselAnchorDist)
        val srcTopY = (tasselBitmap.height * 0.504f).roundToInt().coerceIn(0, tasselBitmap.height - 1)
        val srcCropH = (tasselBitmap.height - srcTopY).coerceAtLeast(1)
        val tasselHeight = (size.height * 0.215f).coerceIn(130.dp.toPx(), 210.dp.toPx())
        val tasselWidth = tasselHeight * (tasselBitmap.width.toFloat() / srcCropH.toFloat())

        // Soft ambient golden glow behind tassel
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x44F6C667), Color.Transparent),
                center = Offset(tasselAnchor.x, tasselAnchor.y + tasselHeight * 0.48f),
                radius = tasselHeight * 0.52f
            ),
            radius = tasselHeight * 0.52f,
            center = Offset(tasselAnchor.x, tasselAnchor.y + tasselHeight * 0.48f)
        )

        rotate(degrees = tasselAngle, pivot = Offset(tasselAnchor.x, tasselAnchor.y + beadSize * 0.34f)) {
            drawImage(
                image = tasselBitmap,
                srcOffset = IntOffset(0, srcTopY),
                srcSize = IntSize(tasselBitmap.width, srcCropH),
                dstOffset = IntOffset(
                    x = (tasselAnchor.x - tasselWidth / 2f).roundToInt(),
                    y = (tasselAnchor.y + beadSize * 0.34f).roundToInt()
                ),
                dstSize = IntSize(
                    width = tasselWidth.roundToInt().coerceAtLeast(1),
                    height = tasselHeight.roundToInt().coerceAtLeast(1)
                )
            )
        }

        // 4. Draw UPPER stack of beads (from top-right down to gapStart)
        val upperCount = ((gapStart + pitch) / pitch).toInt().coerceAtLeast(6)
        for (i in upperCount downTo 1) {
            val s = gapStart - i * pitch + stackShift
            if (s < -beadSize || s > gapStart + pitch * 0.05f) continue
            drawBeadAndSpacerAt(
                curve = curve,
                distance = s,
                beadBitmap = activeBeadBitmap,
                spacerBitmap = spacerBitmap,
                beadSize = beadSize,
                spacerW = spacerW,
                spacerH = spacerH,
                beadAngleOffset = beadAngleOffset,
                glowColor = beadGlowColor,
                glowAlpha = 0.22f,
                drawLeadingSpacer = i > 1,
                beadStyle = beadStyle
            )
        }

        // 5. Draw LOWER stack of beads (from gapEnd down across the bottom curve to left edge)
        val lowerCount = ((curve.totalLength - gapEnd + pitch * 2f) / pitch).toInt().coerceAtLeast(6)
        for (i in 0..lowerCount) {
            val s = gapEnd + i * pitch + stackShift
            if (s < gapEnd - pitch * 0.05f || s > curve.totalLength + beadSize) continue
            drawBeadAndSpacerAt(
                curve = curve,
                distance = s,
                beadBitmap = activeBeadBitmap,
                spacerBitmap = spacerBitmap,
                beadSize = beadSize,
                spacerW = spacerW,
                spacerH = spacerH,
                beadAngleOffset = beadAngleOffset,
                glowColor = beadGlowColor,
                glowAlpha = 0.26f,
                drawLeadingSpacer = true,
                beadStyle = beadStyle
            )
        }

        // 6. Draw the ACTIVE TRAVELING BEAD sliding smoothly across the exposed braided cord gap!
        val travelingDist = gapStart + slideEase * gapWidth
        val activeScale = 1f + sin(frac * PI.toFloat()) * 0.085f
        val activeGlowAlpha = 0.30f + sin(frac * PI.toFloat()) * 0.38f
        drawBeadAndSpacerAt(
            curve = curve,
            distance = travelingDist,
            beadBitmap = activeBeadBitmap,
            spacerBitmap = spacerBitmap,
            beadSize = beadSize * activeScale,
            spacerW = spacerW,
            spacerH = spacerH,
            beadAngleOffset = beadAngleOffset,
            glowColor = beadGlowColor,
            glowAlpha = activeGlowAlpha,
            drawLeadingSpacer = false,
            beadStyle = beadStyle
        )
    }
}

private fun DrawScope.drawBraidedCord(
    curve: MisbahaCurve,
    cordBitmap: ImageBitmap,
    cordWidth: Float
) {
    val step = cordWidth * 1.45f
    val segLen = step * 1.45f
    var s = 0f
    while (s <= curve.totalLength) {
        val pt = curve.pointAt(s)
        rotate(degrees = pt.tangentDeg - 90f, pivot = Offset(pt.x, pt.y)) {
            drawImage(
                image = cordBitmap,
                srcOffset = IntOffset(0, ((s.toInt() * 2) % max(1, cordBitmap.height - 120))),
                srcSize = IntSize(cordBitmap.width, min(120, cordBitmap.height)),
                dstOffset = IntOffset(
                    x = (pt.x - cordWidth / 2f).roundToInt(),
                    y = (pt.y - segLen / 2f).roundToInt()
                ),
                dstSize = IntSize(
                    width = cordWidth.roundToInt().coerceAtLeast(2),
                    height = segLen.roundToInt().coerceAtLeast(2)
                )
            )
        }
        s += step
    }
}

private fun DrawScope.drawBeadAndSpacerAt(
    curve: MisbahaCurve,
    distance: Float,
    beadBitmap: ImageBitmap,
    spacerBitmap: ImageBitmap,
    beadSize: Float,
    spacerW: Float,
    spacerH: Float,
    beadAngleOffset: Float,
    glowColor: Color,
    glowAlpha: Float,
    drawLeadingSpacer: Boolean,
    beadStyle: BeadStyle
) {
    val pt = curve.pointAt(distance)

    // Draw ornate gold spacer right ahead of this bead (especially prominent on Amber style)
    if (drawLeadingSpacer) {
        val spacerDist = distance + beadSize * 0.54f
        if (spacerDist in 0f..curve.totalLength) {
            val sp = curve.pointAt(spacerDist)
            val sW = if (beadStyle == BeadStyle.AMBER) spacerW else spacerW * 0.72f
            val sH = if (beadStyle == BeadStyle.AMBER) spacerH else spacerH * 0.72f
            rotate(degrees = sp.tangentDeg - 90f, pivot = Offset(sp.x, sp.y)) {
                drawImage(
                    image = spacerBitmap,
                    dstOffset = IntOffset(
                        x = (sp.x - sW / 2f).roundToInt(),
                        y = (sp.y - sH / 2f).roundToInt()
                    ),
                    dstSize = IntSize(
                        width = sW.roundToInt().coerceAtLeast(1),
                        height = sH.roundToInt().coerceAtLeast(1)
                    )
                )
            }
        }
    }

    // Soft luminous cosmic halo behind the bead
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glowColor.copy(alpha = glowAlpha), Color.Transparent),
            center = Offset(pt.x, pt.y),
            radius = beadSize * 0.72f
        ),
        radius = beadSize * 0.72f,
        center = Offset(pt.x, pt.y)
    )

    // Preserve natural sprite aspect ratio (Galaxy beads are slightly wider due to gold side caps)
    val aspect = beadBitmap.width.toFloat() / beadBitmap.height.toFloat().coerceAtLeast(1f)
    val drawW = if (aspect >= 1f) beadSize * aspect else beadSize
    val drawH = if (aspect >= 1f) beadSize else beadSize / aspect

    rotate(degrees = pt.tangentDeg + beadAngleOffset, pivot = Offset(pt.x, pt.y)) {
        drawImage(
            image = beadBitmap,
            dstOffset = IntOffset(
                x = (pt.x - drawW / 2f).roundToInt(),
                y = (pt.y - drawH / 2f).roundToInt()
            ),
            dstSize = IntSize(
                width = drawW.roundToInt().coerceAtLeast(1),
                height = drawH.roundToInt().coerceAtLeast(1)
            )
        )
    }
}

/**
 * Lightweight zero-latency synthesized bead clack & completion chime using AudioTrack.
 * Produces an authentic soft amber-bead "tok" click without requiring external audio files.
 */
internal class BeadSoundPlayer {
    private val sampleRate = 22050
    private val clickPcm: ShortArray by lazy { synthesizeBeadClick() }
    private val chimePcm: ShortArray by lazy { synthesizeCompletionChime() }

    private fun synthesizeBeadClick(): ShortArray {
        val durationSec = 0.042
        val count = (sampleRate * durationSec).toInt()
        val buf = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            // Crisp amber/wood resonance: fast transient + warm mid harmonic
            val env = exp(-t * 145.0)
            val s1 = sin(2.0 * PI * 1280.0 * t) * 0.60
            val s2 = sin(2.0 * PI * 2560.0 * t) * 0.30
            val s3 = sin(2.0 * PI * 420.0 * t) * 0.25 * exp(-t * 90.0)
            val sample = ((s1 + s2 + s3) * env * 13500.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buf[i] = sample.toShort()
        }
        return buf
    }

    private fun synthesizeCompletionChime(): ShortArray {
        val durationSec = 0.42
        val count = (sampleRate * durationSec).toInt()
        val buf = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env1 = exp(-t * 7.5)
            val env2 = if (t > 0.11) exp(-(t - 0.11) * 7.0) else 0.0
            val note1 = (sin(2.0 * PI * 659.25 * t) * 0.55 + sin(2.0 * PI * 1318.5 * t) * 0.2) * env1
            val note2 = if (t > 0.11) (sin(2.0 * PI * 987.77 * (t - 0.11)) * 0.55 + sin(2.0 * PI * 1975.5 * (t - 0.11)) * 0.18) * env2 else 0.0
            val sample = ((note1 + note2) * 12000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buf[i] = sample.toShort()
        }
        return buf
    }

    suspend fun playBeadClick() = playPcm(clickPcm)
    suspend fun playCompletionChime() = playPcm(chimePcm)

    private suspend fun playPcm(pcm: ShortArray) = withContext(Dispatchers.IO) {
        var track: AudioTrack? = null
        try {
            val byteLen = pcm.size * 2
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteLen)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = ((pcm.size.toLong() * 1000L) / sampleRate) + 40L
            kotlinx.coroutines.delay(sleepMs)
        } catch (_: Exception) {
            // Gracefully ignore audio errors on headless/muted devices
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {}
        }
    }
}
