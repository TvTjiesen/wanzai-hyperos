package com.muyao.wanzaihyperos.ui.main.pages

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muyao.wanzaihyperos.ui.design.Motion
import com.muyao.wanzaihyperos.ui.design.rememberMotion
import io.github.neoruaa.glasmio.core.GlassQuality
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

private data class BubbleParticle(
    val x: Float,
    val yBias: Float,
    val radiusDp: Float,
    val speedScale: Float,
    val tier: Int, // 0 = far pinpoint star, 1 = mid luminous pearl, 2 = near soft bokeh bubble
    val revealAt: Float,
    val alphaWeight: Float,
    val phase: Float,
)

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun halton(index: Int, base: Int): Float {
    var f = 1f
    var r = 0f
    var i = index
    while (i > 0) {
        f /= base
        r += f * (i % base)
        i /= base
    }
    return r
}

@Composable
internal fun LiquidGlassIntensityControl(
    selectedKey: String,
    reduceTransparency: Boolean,
    enabled: Boolean,
    onSelect: (GlassQuality) -> Unit,
) {
    val qualities = GlassQuality.entries
    val maxIdx = (qualities.size - 1).coerceAtLeast(1)
    val selected = GlassQuality.fromKey(selectedKey)
    val motion = rememberMotion()
    val colors = MiuixTheme.colorScheme
    val accent = colors.primary
    val isDark = colors.background.luminance() < 0.45f
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentCanMove by rememberUpdatedState(motion.canMove)
    val currentReduceTransparency by rememberUpdatedState(reduceTransparency)
    val currentSelected by rememberUpdatedState(selected)

    // UI label index updates cleanly on detent crossing without forcing page-wide recomposition.
    var previewIndex by remember { mutableIntStateOf(selected.ordinal) }
    var dragging by remember { mutableStateOf(false) }

    // Synchronous 0-latency drag position + spring Animatable for tap/release settle.
    // Both are read strictly in Canvas draw phase / frame loop -> 0 per-frame recompositions.
    var liveDragFraction by remember { mutableFloatStateOf(selected.ordinal.toFloat() / maxIdx) }
    val sliderPos = remember { Animatable(selected.ordinal.toFloat() / maxIdx) }
    val pressAnim = remember { Animatable(0f) }

    // Motion-driven backward flow & confirmation fade state; read only inside Canvas draw phase.
    var flowOffset by remember { mutableFloatStateOf(0f) }
    var flowSpeed by remember { mutableFloatStateOf(0f) }
    var motionEnergy by remember { mutableFloatStateOf(0f) }
    var bubbleVisibility by remember { mutableFloatStateOf(0f) }
    var inputSpeedNorm by remember { mutableFloatStateOf(0f) }
    var lastMotionNanos by remember { mutableLongStateOf(0L) }
    var flowActive by remember { mutableStateOf(false) }

    fun wakeFlow(boostSpeed: Float = 0.55f) {
        if (!currentCanMove || currentReduceTransparency) return
        lastMotionNanos = System.nanoTime()
        if (boostSpeed > inputSpeedNorm) inputSpeedNorm = boostSpeed
        if (!flowActive) flowActive = true
    }

    val settleSpring = remember {
        spring<Float>(dampingRatio = Motion.OVERLAY_IN_DAMPING, stiffness = Motion.OVERLAY_IN_STIFFNESS)
    }
    val pressSpring = remember {
        spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Motion.OVERLAY_IN_STIFFNESS)
    }

    // Sync external selectedKey changes only when user is not actively dragging.
    LaunchedEffect(selected.ordinal, dragging) {
        if (!dragging) {
            previewIndex = selected.ordinal
            val target = selected.ordinal.toFloat() / maxIdx
            liveDragFraction = target
            if (abs(sliderPos.value - target) > 0.001f) {
                if (currentCanMove) {
                    wakeFlow(0.65f)
                    sliderPos.animateTo(targetValue = target, animationSpec = settleSpring)
                } else {
                    sliderPos.snapTo(target)
                }
            }
        }
    }

    // Frame-integrated backward stream: blooms while adjusting/gliding, pauses in place
    // when finger holds still, and dissolves cleanly once detent is confirmed (0 idle draw).
    LaunchedEffect(flowActive) {
        if (!flowActive || !currentCanMove || currentReduceTransparency) {
            flowSpeed = 0f
            motionEnergy = 0f
            bubbleVisibility = 0f
            inputSpeedNorm = 0f
            flowActive = false
            return@LaunchedEffect
        }
        var prevNanos = 0L
        var prevPos = if (dragging) liveDragFraction else sliderPos.value
        while (flowActive) {
            var keepRunning = true
            withFrameNanos { frameNanos ->
                if (prevNanos != 0L) {
                    val dt = ((frameNanos - prevNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val pos = (if (dragging) liveDragFraction else sliderPos.value).coerceIn(0f, 1f)
                    val deltaPos = abs(pos - prevPos)
                    prevPos = pos

                    // Measure actual thumb velocity (either finger drag or spring glide).
                    if (deltaPos > 0.0003f) {
                        lastMotionNanos = frameNanos
                        val instantRate = (deltaPos / dt.coerceAtLeast(0.004f)).coerceIn(0f, 4.5f)
                        inputSpeedNorm += (instantRate - inputSpeedNorm) * (1f - exp(-dt * 16f))
                    } else {
                        inputSpeedNorm *= exp(-dt * 12f)
                    }

                    // Flow continuously while the finger is holding/dragging (or gliding to a tapped detent);
                    // once released and settled into the confirmed detent, smoothly decelerate and dissolve away.
                    val activelyFlowing = (dragging || sliderPos.isRunning) && pos > 0.02f
                    val shouldShowBubbles = activelyFlowing

                    // Higher intensity (farther right) streams noticeably faster; confirmed rest -> 0.
                    val intensityScale = 0.28f + 1.10f * pos * pos
                    val targetSpeed = if (activelyFlowing) {
                        intensityScale * (0.58f + (inputSpeedNorm * 0.36f).coerceIn(0f, 1.05f))
                    } else {
                        0f
                    }
                    val targetEnergy = if (activelyFlowing) {
                        (0.38f + (inputSpeedNorm * 0.34f).coerceIn(0f, 0.62f)) * smoothstep(0.02f, 0.20f, pos)
                    } else {
                        0f
                    }
                    val targetVisibility = if (shouldShowBubbles) 1f else 0f

                    val speedRate = if (targetSpeed > flowSpeed) 14f else 8.5f
                    val energyRate = if (targetEnergy > motionEnergy) 14f else 8.0f
                    val visRate = if (targetVisibility > bubbleVisibility) 14f else 6.5f
                    flowSpeed += (targetSpeed - flowSpeed) * (1f - exp(-dt * speedRate))
                    motionEnergy += (targetEnergy - motionEnergy) * (1f - exp(-dt * energyRate))
                    bubbleVisibility += (targetVisibility - bubbleVisibility) * (1f - exp(-dt * visRate))
                    flowOffset += dt * flowSpeed

                    if (!dragging && !activelyFlowing && !sliderPos.isRunning &&
                        flowSpeed < 0.0025f && motionEnergy < 0.004f && bubbleVisibility < 0.004f
                    ) {
                        flowSpeed = 0f
                        motionEnergy = 0f
                        bubbleVisibility = 0f
                        inputSpeedNorm = 0f
                        flowActive = false
                        keepRunning = false
                    }
                }
                prevNanos = frameNanos
            }
            if (!keepRunning) break
        }
    }

    val particles = remember {
        List(42) { i ->
            val h1 = halton(i + 3, 2)
            val h2 = halton(i + 5, 3)
            val h3 = halton(i + 7, 5)
            val tier = when {
                i % 5 == 0 -> 2 // near soft bokeh bubble
                i % 2 == 0 -> 1 // mid luminous pearl
                else -> 0       // far crisp pinpoint star
            }
            val radiusDp = when (tier) {
                0 -> 0.62f + h3 * 0.36f
                1 -> 1.05f + h3 * 0.52f
                else -> 1.65f + h3 * 0.85f
            }
            val speedScale = when (tier) {
                0 -> 0.58f + h3 * 0.28f
                1 -> 0.92f + h3 * 0.36f
                else -> 1.28f + h3 * 0.44f
            }
            BubbleParticle(
                x = h1,
                yBias = (h2 - 0.5f) * 1.48f,
                radiusDp = radiusDp,
                speedScale = speedScale,
                tier = tier,
                revealAt = (i / 42f) * 0.78f,
                alphaWeight = 0.62f + h3 * 0.38f,
                phase = h2 * 6.2831855f,
            )
        }
    }

    val label = qualities[previewIndex].label
    val description = when {
        reduceTransparency -> AppI18n.s(R.string.i18n_main_0129)
        qualities[previewIndex] == GlassQuality.Off -> AppI18n.s(R.string.i18n_main_0130)
        else -> qualities[previewIndex].description
    }

    // Derived optical palette from system accent (adaptive to both Dark & Light modes).
    val wellTop = remember(isDark) { if (isDark) Color(0xFF10121B) else Color(0xFFDCE2EE) }
    val wellBottom = remember(isDark) { if (isDark) Color(0xFF1A1E2B) else Color(0xFFEAEFF7) }
    val wellRim = remember(isDark) { if (isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.86f) }
    val tailDeep = remember(accent, isDark) {
        lerp(accent, Color(0xFF0A0D18), if (isDark) 0.72f else 0.44f)
    }
    val bodyRich = remember(accent, isDark) {
        lerp(accent, Color(0xFF13182A), if (isDark) 0.24f else 0.14f)
    }
    val headLuminous = remember(accent, isDark) {
        lerp(accent, Color.White, if (isDark) 0.22f else 0.16f)
    }
    val crestTint = remember(accent) { lerp(accent, Color.White, 0.60f) }

    Column(
        Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface, RoundedCornerShape(18.dp))
            .border(1.dp, colors.dividerLine, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                AppI18n.s(R.string.i18n_main_0131),
                fontSize = 15.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                label,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
        }

        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .semantics {
                    contentDescription = AppI18n.s(R.string.i18n_main_0131)
                    stateDescription = label
                    progressBarRangeInfo = ProgressBarRangeInfo(previewIndex.toFloat() / maxIdx, 0f..1f, previewIndex)
                    setProgress { value ->
                        val next = (value.coerceIn(0f, 1f) * maxIdx).roundToInt().coerceIn(0, maxIdx)
                        previewIndex = next
                        currentOnSelect(qualities[next])
                        true
                    }
                },
        ) {
            val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val density = LocalDensity.current
            val insetPx = with(density) { 4.dp.toPx() }
            val trackHeightPx = with(density) { 44.dp.toPx() }
            val baseThumbRadiusPx = with(density) { 18.dp.toPx() }
            val travelLeftPx = insetPx + baseThumbRadiusPx + with(density) { 4.dp.toPx() }
            val travelRightPx = (widthPx - insetPx - baseThumbRadiusPx - with(density) { 4.dp.toPx() }).coerceAtLeast(travelLeftPx + 1f)
            val travelSpanPx = (travelRightPx - travelLeftPx).coerceAtLeast(1f)
            val clipPathObj = remember { Path() }

            Canvas(Modifier.fillMaxSize()) {
                val pos = (if (dragging) liveDragFraction else sliderPos.value).coerceIn(0f, 1f)
                val press = pressAnim.value.coerceIn(0f, 1f)
                val energy = motionEnergy.coerceIn(0f, 1f)
                val visibility = bubbleVisibility.coerceIn(0f, 1f)
                val speed = flowSpeed
                val offset = flowOffset

                val cy = size.height / 2f
                val top = cy - trackHeightPx / 2f
                val trackLeft = insetPx
                val trackRight = size.width - insetPx
                val trackWidth = (trackRight - trackLeft).coerceAtLeast(1f)
                val corner = CornerRadius(trackHeightPx / 2f)
                val thumbX = travelLeftPx + travelSpanPx * pos

                // 1. Recessed optical capsule well.
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(wellTop, wellBottom),
                        startY = top,
                        endY = top + trackHeightPx,
                    ),
                    topLeft = Offset(trackLeft, top),
                    size = Size(trackWidth, trackHeightPx),
                    cornerRadius = corner,
                )
                // Subtle top concavity shadow + crisp bottom catchlight hairline.
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = if (isDark) 0.34f else 0.08f),
                            Color.Transparent,
                            wellRim,
                        ),
                        startY = top,
                        endY = top + trackHeightPx,
                    ),
                    topLeft = Offset(trackLeft + 0.5.dp.toPx(), top + 0.5.dp.toPx()),
                    size = Size(trackWidth - 1.dp.toPx(), trackHeightPx - 1.dp.toPx()),
                    cornerRadius = corner,
                    style = Stroke(0.9.dp.toPx()),
                )

                // Subtle recessed micro-detents along the unfilled portion of the capsule.
                val dotR = 1.35.dp.toPx()
                for (i in 1..maxIdx) {
                    val dotX = travelLeftPx + travelSpanPx * (i.toFloat() / maxIdx)
                    if (dotX > thumbX + baseThumbRadiusPx * 0.9f) {
                        drawCircle(
                            color = (if (isDark) Color.White else Color(0xFF4C5568)).copy(alpha = 0.16f),
                            radius = dotR,
                            center = Offset(dotX, cy),
                        )
                    }
                }

                // 2. Continuous luminous nebula fluid fill (clipped cleanly inside capsule).
                val fillAlpha = smoothstep(0.0f, 0.11f, pos)
                if (fillAlpha > 0.005f) {
                    val fillEnd = (thumbX + baseThumbRadiusPx + 4.dp.toPx()).coerceIn(trackLeft + trackHeightPx, trackRight)
                    val fillWidth = (fillEnd - trackLeft).coerceAtLeast(1f)
                    clipPathObj.reset()
                    clipPathObj.addRoundRect(RoundRect(trackLeft, top, fillEnd, top + trackHeightPx, corner))

                    clipPath(clipPathObj) {
                        val intensity = 0.32f + 0.68f * pos
                        val midStop = (0.58f - 0.12f * pos).coerceIn(0.35f, 0.7f)
                        // Deep obsidian-accent tail -> rich vibrant body -> luminous head.
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0.0f to tailDeep.copy(alpha = (0.94f * fillAlpha).coerceIn(0f, 1f)),
                                    midStop to bodyRich.copy(alpha = ((0.82f + 0.18f * intensity) * fillAlpha).coerceIn(0f, 1f)),
                                    1.0f to headLuminous.copy(alpha = ((0.86f + 0.14f * intensity) * fillAlpha).coerceIn(0f, 1f)),
                                ),
                                startX = trackLeft,
                                endX = fillEnd,
                            ),
                            topLeft = Offset(trackLeft, top),
                            size = Size(fillWidth, trackHeightPx),
                        )

                        // Refined internal sub-surface radial bloom anchored behind the knob (never leaks outside).
                        val bloomRadius = trackHeightPx * (1.25f + 0.55f * pos + 0.40f * energy)
                        val bloomCenterX = thumbX - baseThumbRadiusPx * (0.42f + 0.25f * energy)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colorStops = arrayOf(
                                    0.0f to crestTint.copy(alpha = ((0.24f + 0.24f * energy) * fillAlpha).coerceIn(0f, 1f)),
                                    0.42f to headLuminous.copy(alpha = ((0.14f + 0.16f * energy) * fillAlpha).coerceIn(0f, 1f)),
                                    1.0f to Color.Transparent,
                                ),
                                center = Offset(bloomCenterX, cy),
                                radius = bloomRadius,
                            ),
                            radius = bloomRadius,
                            center = Offset(bloomCenterX, cy),
                        )

                        // Delicate 3D cylindrical vault sheen (top) + faint internal bounce (bottom).
                        drawRect(
                            brush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.White.copy(alpha = ((0.22f + 0.08f * energy) * fillAlpha).coerceIn(0f, 1f)),
                                    0.32f to Color.White.copy(alpha = (0.04f * fillAlpha).coerceIn(0f, 1f)),
                                    0.65f to Color.Transparent,
                                    1.0f to crestTint.copy(alpha = ((0.16f + 0.08f * pos) * fillAlpha).coerceIn(0f, 1f)),
                                ),
                                startY = top,
                                endY = top + trackHeightPx,
                            ),
                            topLeft = Offset(trackLeft, top),
                            size = Size(fillWidth, trackHeightPx),
                        )

                        // Silky slipstream caustic sheen along the upper glass vault while actively moving.
                        if (energy > 0.01f) {
                            val causticWidth = trackHeightPx * 2.2f
                            val causticStart = (thumbX - causticWidth).coerceAtLeast(trackLeft)
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Transparent,
                                        0.58f to Color.White.copy(alpha = (0.16f * energy * fillAlpha).coerceIn(0f, 1f)),
                                        0.86f to crestTint.copy(alpha = (0.20f * energy * fillAlpha).coerceIn(0f, 1f)),
                                        1.0f to Color.Transparent,
                                    ),
                                    startX = causticStart,
                                    endX = fillEnd,
                                ),
                                topLeft = Offset(causticStart, top + 1.dp.toPx()),
                                size = Size((fillEnd - causticStart).coerceAtLeast(1f), trackHeightPx * 0.42f),
                            )
                        }

                        // 3. Multi-depth luminous starlight & micro-bubbles streaming BACKWARD (right -> left).
                        // Visible during active adjustment/glide, smoothly dissolves once detent is confirmed.
                        if (!reduceTransparency && visibility > 0.004f) {
                            val leftFadePx = 22.dp.toPx()
                            val rightFadePx = 24.dp.toPx()
                            val usableRight = (thumbX - baseThumbRadiusPx * 0.25f).coerceAtLeast(trackLeft + 1f)
                            val maxStreakPx = 10.dp.toPx()
                            val visScale = 0.72f + 0.28f * visibility

                            for (p in particles) {
                                val reveal = smoothstep(p.revealAt, p.revealAt + 0.18f, pos)
                                if (reveal <= 0.01f) continue

                                // Backward longitudinal coordinate (decreases as flowOffset increases: right -> left).
                                val u = (((p.x - offset * p.speedScale) % 1f) + 1f) % 1f
                                val px = trackLeft + u * trackWidth
                                if (px < trackLeft || px > usableRight) continue

                                val edgeLeft = ((px - trackLeft) / leftFadePx).coerceIn(0f, 1f)
                                val edgeRight = ((usableRight - px) / rightFadePx).coerceIn(0f, 1f)
                                val edgeMask = edgeLeft * edgeLeft * (3f - 2f * edgeLeft) * edgeRight

                                // Gentle vertical drift ONLY while moving (offset frozen when paused -> completely still).
                                val driftY = sin((offset * 4.2f * p.speedScale + p.phase).toDouble()).toFloat() * trackHeightPx * 0.045f
                                val py = cy + p.yBias * (trackHeightPx * 0.44f) + driftY
                                val rPx = p.radiusDp.dp.toPx() * visScale
                                val baseAlpha = reveal * edgeMask * p.alphaWeight * (0.48f + 0.52f * pos) * visibility

                                // Subtle trailing light streak pointing right (behind backward right->left velocity).
                                val streakLen = (speed * p.speedScale * 7.5.dp.toPx()).coerceAtMost(maxStreakPx)
                                if (streakLen > 0.9.dp.toPx() && p.tier >= 1) {
                                    drawLine(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = (baseAlpha * 0.44f).coerceIn(0f, 1f)),
                                                crestTint.copy(alpha = (baseAlpha * 0.14f).coerceIn(0f, 1f)),
                                                Color.Transparent,
                                            ),
                                            startX = px,
                                            endX = px + streakLen,
                                        ),
                                        start = Offset(px, py),
                                        end = Offset(px + streakLen, py),
                                        strokeWidth = rPx * 1.15f,
                                        cap = StrokeCap.Round,
                                    )
                                }

                                when (p.tier) {
                                    0 -> {
                                        // Crisp starlight pinpoint.
                                        drawCircle(
                                            color = Color.White.copy(alpha = (baseAlpha * 0.88f).coerceIn(0f, 1f)),
                                            radius = rPx,
                                            center = Offset(px, py),
                                        )
                                    }
                                    1 -> {
                                        // Mid luminous pearl with soft optical halo.
                                        drawCircle(
                                            color = crestTint.copy(alpha = (baseAlpha * 0.22f).coerceIn(0f, 1f)),
                                            radius = rPx * 2.0f,
                                            center = Offset(px, py),
                                        )
                                        drawCircle(
                                            color = Color.White.copy(alpha = (baseAlpha * 0.86f).coerceIn(0f, 1f)),
                                            radius = rPx,
                                            center = Offset(px, py),
                                        )
                                    }
                                    else -> {
                                        // Near soft bokeh optical sphere with radial luminance core.
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colorStops = arrayOf(
                                                    0.0f to Color.White.copy(alpha = (baseAlpha * 0.78f).coerceIn(0f, 1f)),
                                                    0.45f to crestTint.copy(alpha = (baseAlpha * 0.36f).coerceIn(0f, 1f)),
                                                    1.0f to Color.Transparent,
                                                ),
                                                center = Offset(px, py),
                                                radius = rPx * 1.95f,
                                            ),
                                            radius = rPx * 1.95f,
                                            center = Offset(px, py),
                                        )
                                    }
                                }
                            }
                        }

                        // Ultra-crisp inner top rim highlight on the filled fluid.
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = (0.08f * fillAlpha).coerceIn(0f, 1f)),
                                    Color.White.copy(alpha = ((0.28f + 0.14f * energy) * fillAlpha).coerceIn(0f, 1f)),
                                ),
                                startX = trackLeft,
                                endX = fillEnd,
                            ),
                            topLeft = Offset(trackLeft + 0.6.dp.toPx(), top + 0.6.dp.toPx()),
                            size = Size((fillWidth - 1.2.dp.toPx()).coerceAtLeast(1f), trackHeightPx - 1.2.dp.toPx()),
                            cornerRadius = corner,
                            style = Stroke(0.85.dp.toPx()),
                        )
                    }
                }

                // 4. Sculpted ceramic-white thumb knob (subtle press micro-scale, refined dual-layer shadow).
                val thumbR = baseThumbRadiusPx * (1f + 0.045f * press)
                val ambientShadowR = thumbR * 1.24f
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.45f to Color.Black.copy(alpha = if (isDark) 0.36f else 0.16f),
                            1.0f to Color.Transparent,
                        ),
                        center = Offset(thumbX, cy + 2.dp.toPx()),
                        radius = ambientShadowR,
                    ),
                    radius = ambientShadowR,
                    center = Offset(thumbX, cy + 2.dp.toPx()),
                )
                drawCircle(
                    color = Color.Black.copy(alpha = if (isDark) 0.24f else 0.10f),
                    radius = thumbR,
                    center = Offset(thumbX, cy + 0.8.dp.toPx()),
                )
                // Ceramic pearl body.
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White, Color(0xFFF1F4FA)),
                        startY = cy - thumbR,
                        endY = cy + thumbR,
                    ),
                    radius = thumbR,
                    center = Offset(thumbX, cy),
                )
                // Whisper-soft reflected tint on the left edge facing the luminous fluid.
                if (fillAlpha > 0.05f) {
                    drawCircle(
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to accent.copy(alpha = ((0.09f + 0.08f * press) * fillAlpha).coerceIn(0f, 1f)),
                                0.45f to Color.Transparent,
                            ),
                            startX = thumbX - thumbR,
                            endX = thumbX + thumbR,
                        ),
                        radius = thumbR,
                        center = Offset(thumbX, cy),
                    )
                }
                // Hairline specular rim for jewel-like crispness.
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White, Color.White.copy(alpha = 0.25f)),
                        startY = cy - thumbR,
                        endY = cy + thumbR,
                    ),
                    radius = thumbR - 0.5.dp.toPx(),
                    center = Offset(thumbX, cy),
                    style = Stroke(0.9.dp.toPx()),
                )
            }

            // Unified stepless gesture surface: zero deadzone jank, smooth 1:1 tracking,
            // commits onSelect once on release (or tap) so page-wide shaders never stutter mid-drag.
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(widthPx, enabled, maxIdx) {
                        if (!enabled) return@pointerInput
                        val slop = viewConfiguration.touchSlop
                        fun fractionAt(x: Float): Float = ((x - travelLeftPx) / travelSpanPx).coerceIn(0f, 1f)

                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var isHorizontal = false
                            var committed = false
                            var lastX = down.position.x
                            var totalDx = 0f
                            var totalDy = 0f
                            var currentFraction = if (dragging) liveDragFraction else sliderPos.value
                            val thumbCenterX = travelLeftPx + travelSpanPx * currentFraction
                            val grabOffsetX = if (abs(down.position.x - thumbCenterX) <= baseThumbRadiusPx * 1.35f) {
                                down.position.x - thumbCenterX
                            } else 0f

                            scope.launch {
                                pressAnim.animateTo(1f, pressSpring)
                            }

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break

                                    if (!change.pressed) {
                                        if (isHorizontal) {
                                            change.consume()
                                            committed = true
                                            val targetIdx = (currentFraction * maxIdx).roundToInt().coerceIn(0, maxIdx)
                                            previewIndex = targetIdx
                                            val targetFrac = targetIdx.toFloat() / maxIdx
                                            val releaseFrac = currentFraction
                                            scope.launch {
                                                sliderPos.snapTo(releaseFrac)
                                                dragging = false
                                                if (currentCanMove) {
                                                    wakeFlow(0.45f)
                                                    sliderPos.animateTo(targetValue = targetFrac, animationSpec = settleSpring)
                                                } else {
                                                    sliderPos.snapTo(targetFrac)
                                                }
                                            }
                                            currentOnSelect(qualities[targetIdx])
                                        } else if (!change.isConsumed) {
                                            // Clean tap -> smooth spring glide to tapped detent.
                                            val tappedFrac = fractionAt(change.position.x)
                                            val targetIdx = (tappedFrac * maxIdx).roundToInt().coerceIn(0, maxIdx)
                                            val prevIdx = previewIndex
                                            previewIndex = targetIdx
                                            if (targetIdx != prevIdx) {
                                                haptic.performHapticFeedback(
                                                    if (targetIdx == 0 || targetIdx == maxIdx) HapticFeedbackType.LongPress
                                                    else HapticFeedbackType.TextHandleMove,
                                                )
                                            }
                                            val targetFrac = targetIdx.toFloat() / maxIdx
                                            scope.launch {
                                                if (currentCanMove) {
                                                    wakeFlow(0.75f)
                                                    sliderPos.animateTo(targetValue = targetFrac, animationSpec = settleSpring)
                                                } else {
                                                    sliderPos.snapTo(targetFrac)
                                                }
                                            }
                                            currentOnSelect(qualities[targetIdx])
                                        }
                                        break
                                    }

                                    val stepDx = change.position.x - lastX
                                    totalDx += change.position.x - change.previousPosition.x
                                    totalDy += change.position.y - change.previousPosition.y
                                    lastX = change.position.x

                                    if (!isHorizontal) {
                                        if (abs(totalDy) > slop && abs(totalDy) > abs(totalDx) * 1.15f) {
                                            // Yield cleanly to vertical page scroll.
                                            break
                                        }
                                        // Ultra-low horizontal threshold so stepless tracking starts immediately.
                                        if (abs(totalDx) > slop * 0.22f && abs(totalDx) >= abs(totalDy) * 0.85f) {
                                            isHorizontal = true
                                            currentFraction = fractionAt(change.position.x - grabOffsetX)
                                            liveDragFraction = currentFraction
                                            dragging = true
                                            wakeFlow(0.65f)
                                            change.consume()
                                        }
                                    } else {
                                        change.consume()
                                        val nextFraction = fractionAt(change.position.x - grabOffsetX)
                                        if (abs(nextFraction - currentFraction) > 0.0002f) {
                                            currentFraction = nextFraction
                                            liveDragFraction = nextFraction
                                            if (abs(stepDx) > 0.35f) {
                                                val boost = (abs(stepDx) / 14f).coerceIn(0.35f, 1.35f)
                                                wakeFlow(boost)
                                            }
                                            val nearest = (nextFraction * maxIdx).roundToInt().coerceIn(0, maxIdx)
                                            if (nearest != previewIndex) {
                                                previewIndex = nearest
                                                haptic.performHapticFeedback(
                                                    if (nearest == 0 || nearest == maxIdx) HapticFeedbackType.LongPress
                                                    else HapticFeedbackType.TextHandleMove,
                                                )
                                            }
                                        }
                                    }
                                }
                            } finally {
                                if (isHorizontal && !committed) {
                                    val fallbackIdx = currentSelected.ordinal
                                    previewIndex = fallbackIdx
                                    val fallbackFrac = fallbackIdx.toFloat() / maxIdx
                                    val cancelFrac = currentFraction
                                    scope.launch {
                                        sliderPos.snapTo(cancelFrac)
                                        dragging = false
                                        if (currentCanMove) {
                                            sliderPos.animateTo(targetValue = fallbackFrac, animationSpec = settleSpring)
                                        } else {
                                            sliderPos.snapTo(fallbackFrac)
                                        }
                                    }
                                }
                                scope.launch {
                                    pressAnim.animateTo(0f, pressSpring)
                                }
                            }
                        }
                    },
            )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            qualities.forEachIndexed { index, quality ->
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 32.dp)
                        .clickable(enabled = enabled) {
                            previewIndex = index
                            val targetFrac = index.toFloat() / maxIdx
                            scope.launch {
                                if (currentCanMove) {
                                    wakeFlow(0.75f)
                                    sliderPos.animateTo(targetValue = targetFrac, animationSpec = settleSpring)
                                } else {
                                    sliderPos.snapTo(targetFrac)
                                }
                            }
                            currentOnSelect(quality)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        quality.label,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        fontWeight = if (index == previewIndex) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (index == previewIndex) accent else colors.onSurfaceVariantSummary,
                    )
                    if (quality == GlassQuality.Default) {
                        Text(AppI18n.s(R.string.i18n_main_0132), fontSize = 10.sp, lineHeight = 12.sp, color = colors.onSurfaceVariantSummary)
                    }
                }
            }
        }
        Text(description, fontSize = 11.sp, lineHeight = 14.sp, color = colors.onSurfaceVariantSummary)
    }
}
