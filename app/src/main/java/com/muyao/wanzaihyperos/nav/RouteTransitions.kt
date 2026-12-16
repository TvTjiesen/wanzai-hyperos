package com.muyao.wanzaihyperos.nav

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.ui.main.pages.motionRevealRect
import com.muyao.wanzaihyperos.ui.main.pages.motionSourceVisible
import top.yukonga.miuix.kmp.nav.transition.NavMotion
import kotlin.math.abs
import top.yukonga.miuix.kmp.nav.transition.NavSettleSpec
import top.yukonga.miuix.kmp.nav.transition.NavTransition
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope
import top.yukonga.miuix.kmp.nav.transition.NavSwipeEdge
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.navDirectionalTransition
import top.yukonga.miuix.kmp.nav.transition.navGraphicsTransition

/**
 * 璺敱锛堜簩绾ч〉锛夊垏鎹㈠姩鏁堬細**鐓ф妱鍙傝€冿紙鍙樼劍鐜?`[local]\\hzr` MainActivity 鐨?AnimatedContent锛?*銆? *
 * ## 涓轰粈涔堣鎹㈡帀 `NavTransitions.MiuixDefault`
 *
 * 涓氫富瑕佺殑鏄€屽叏閮ㄥ鐢ㄥ彉鐒︾幆鐨勫姩鏁堛€嶏紝涓嶆槸鍙湁搴曢儴浜斾釜 tab 閭ｄ竴娈点€? * tab 閭ｆ鍦?`WanzaiMainShell` 鐨?`AnimatedContent` 閲岋紝鏁板€煎凡缁?1:1 鎶勮繃鍘讳簡锛? * 浣?*鐐硅繘浠讳綍涓€涓簩绾ч〉**锛堟牎鍘?/ 鎴愮哗 / 閫氱煡 / 寰呭姙 / 鎼滅储 / Web 澶栧３锛屽叡 13 鏉¤矾鐢憋級
 * 璧扮殑鏄?`NavDisplay`锛岄偅閲屽綋鏃惰繕鏄?Miuix 棰勮 鈥斺€?棰勮鍙湁浣嶇Щ + 杞诲井鍘嬫殫锛? * **娌℃湁缂╂斁銆佷篃娌℃湁鏁撮〉娣″叆**锛岀湅璧锋潵灏辨槸"纭垏"锛屽拰浠栭獋鐨勯偅鍙?闆烽渾鍔ㄦ晥"瀵瑰緱涓娿€? *
 * ## 涓轰粈涔堜笉鑳界洿鎺ュ啓 `slideInHorizontally(280) { it / 5 }`
 *
 * Miuix 鐨?nav 鍙毚闇?*鍩轰簬娣卞害**鐨?API锛坖avap 鏍歌繃 `miuix-nav` 0.9.4 浜х墿锛夛細
 * `navGraphicsTransition(opaqueDepth, dismissDirection, motion, scrim, block)`
 * + `navDirectionalTransition(push, pop, predictivePop)`锛? * `block` 閲岃兘鏀圭殑鍙湁 graphicsLayer銆傛墍浠ュ弬鑰冮偅濂? * `EnterTransition + ExitTransition` 鐨?*鏃堕暱**寰楁崲绠楁垚涓€鏉℃繁搴︽洸绾匡細
 *
 * - 鎬绘椂闀?= 浣嶇Щ鐨?280ms锛坄motion` 鍙湁涓€涓紝涓嶈兘姣忎釜灞炴€у悇缁欎竴鏉★級锛? * - 娣″叆鍦ㄥ弬鑰冮噷鏄?200ms 鈬?娣卞害姣忚蛋 `1 - 200/280` 灏卞凡缁忎笉閫忔槑浜嗭紝涔?1.4 鍐嶅す [0,1]锛? * - 娣″嚭 160ms 鈬?娣卞害璧板埌 `160/280 鈮?0.571` 灏辫鍏ㄩ€忔槑锛屼箻 1.75 鍐嶅す [0,1]銆? *
 * 浣嶇Щ/缂╂斁鐨勬瘮渚嬶紙1/5銆?/9銆?.97銆?.98锛変笌鍙傝€冮€愬瓧鐩稿悓锛岀紦鍔ㄥ悓涓? * `FastOutSlowInEasing`銆?*涓€娆″彧鏀硅繖涓€澶?*锛屽埆鐨勭幓鐠冨弬鏁颁竴寰嬫病鍔ㄣ€? *
 * ## 娣卞害绾﹀畾锛堜粠 `MiuixDefault$lambda$0` 鐨勫瓧鑺傜爜璇诲嚭鏉ョ殑锛屼笉鏄寽鐨勶級
 *
 * `relativeDepth = animatedTop - entryIndex`锛氬墠杩涢〉 -1 鈫?0锛岃瑕嗙洊椤?0 鈫?1锛? * 杩斿洖鏃堕《灞傞〉 0 鈫?-1锛屼笅闈竴椤?1 鈫?0銆傛墜鍔挎湡闂撮《灞傚皻鏈爣璁?removing锛? * `role` 鍙兘杩樻槸 Incoming锛屼笉鑳藉崟鍑?Outgoing/Covered 鍒ゆ柇璋佹鍦ㄩ€€鍑恒€? */
/**
 * @param motionMs 鏁存潯娣卞害鍔ㄧ敾鐨勬椂闀匡紙鐑皟閿?`wz_nav_ms`锛岃 [GlassTuning.navMs]锛夈€? *   **`<= 0` 涓嶅啀琛ㄧず"鐢?Miuix 榛樿鏇茬嚎"**锛堢 9 杞璁″ご鏉★級锛氶偅鏉¤矾浼氳"鍏虫帀鍔ㄦ晥"鍙樻垚
 *   "浣嶇Щ鐓ф棫銆佸彧鏄椂闀挎崲鎴愬簱鐨勯粯璁ゅ€? 鈥斺€?鐢ㄦ埛鍏虫帀鍔ㄧ敾鎯崇渷鎺夌殑姝ｆ槸"鏁撮〉鎺ㄤ竴閬?銆? * @param reducedMotion 鍑忓急鍔ㄦ晥 / 绯荤粺鍏充簡鍔ㄧ敾绋嬪簭鏃堕暱 鈬?**鍙暀 alpha 娣″叆娣″嚭**
 *   锛圼REDUCED_FADE_MS]锛屾爣鍑?搂6锛氫綅绉讳笌寮圭哀鍏ㄥ仠锛屾崲鎴?120鈥?60ms 绾?alpha锛?*鍙嶉瑕佺暀**锛夈€? */
fun wanzaiRouteTransitions(
    motionMs: Int,
    reducedMotion: Boolean = false,
    predictiveBack: Boolean = true,
): NavTransition {
    val ms = routeMotionMs(motionMs, reducedMotion)
    val slide = if (reducedMotion || motionMs <= 0) 0f else 1f
    // Use velocity-preserving springs for gesture commit/cancel so fast predictive-back flicks
    // never brake to zero velocity (which Tween + FastOutSlowInEasing caused).
    val motion = if (slide > 0f) {
        NavMotion(
            commit = NavSettleSpec.Spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = ROUTE_CLOSE_STIFFNESS,
                clampOvershoot = true,
            ),
            cancel = NavSettleSpec.Spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = ROUTE_CANCEL_STIFFNESS,
                clampOvershoot = true,
            ),
            programmatic = NavSettleSpec.Tween(ms, FastOutSlowInEasing),
        )
    } else {
        NavMotion(
            NavSettleSpec.Tween(ms, FastOutSlowInEasing),
            NavSettleSpec.Tween(ms, FastOutSlowInEasing),
            NavSettleSpec.Tween(ms, FastOutSlowInEasing),
        )
    }
    return navDirectionalTransition(
        // 鍓嶈繘锛氭柊椤典粠鍙宠鎺ㄨ繘鏉ワ紝鏃ч〉寰€宸﹁鎺ㄨ蛋
        wanzaiPageTransition(sign = 1f, motion = motion, slide = slide, predictiveBack = predictiveBack),
        wanzaiPageTransition(sign = -1f, motion = motion, slide = slide,
            predictiveBack = predictiveBack),
        wanzaiPredictivePageTransition(predictiveBack, motion, slide),
    )
}

private const val ROUTE_CLOSE_STIFFNESS = 760f
private const val ROUTE_CANCEL_STIFFNESS = 780f

internal const val MORPH_OPEN_DAMPING = Spring.DampingRatioNoBouncy
internal const val MORPH_OPEN_STIFFNESS = 580f
internal const val MORPH_CLOSE_DAMPING = Spring.DampingRatioNoBouncy
internal const val MORPH_CLOSE_STIFFNESS = 760f
internal const val MORPH_CANCEL_STIFFNESS = 780f
private const val MORPH_CONTENT_IN_START = 0.38f
private const val MORPH_CONTENT_IN_END = 0.82f
private const val MORPH_CONTENT_OUT_START = 0.22f
private const val MORPH_CONTENT_OUT_END = 0.68f

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    if (edge1 <= edge0) return if (x >= edge1) 1f else 0f
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

internal fun morphShellAlpha(progress: Float, closing: Boolean, fallbackAlpha: Float = 1f): Float {
    val p = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 1f
    val handoff = if (closing) smoothstep(0f, 0.08f, p) else 1f - smoothstep(0f, 0.08f, p) * 0.08f
    return fallbackAlpha * handoff
}

internal fun morphContentAlpha(progress: Float, closing: Boolean): Float {
    val p = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 1f
    return if (closing) 1f - smoothstep(MORPH_CONTENT_OUT_START, MORPH_CONTENT_OUT_END, p)
    else smoothstep(MORPH_CONTENT_IN_START, MORPH_CONTENT_IN_END, p)
}

internal fun morphContentScale(progress: Float, closing: Boolean): Float {
    val p = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 1f
    return if (closing) {
        val t = 1f - smoothstep(MORPH_CONTENT_OUT_START, MORPH_CONTENT_OUT_END, p)
        0.96f + 0.04f * t
    } else {
        0.96f + 0.04f * smoothstep(MORPH_CONTENT_IN_START, MORPH_CONTENT_IN_END, p)
    }
}

internal fun morphCornerRadius(sourceRadius: Float, progress: Float, closing: Boolean, density: Float): Float {
    val p = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 1f
    val t = if (closing) 1f - p else p
    val targetRadius = 28f * density
    val eased = smoothstep(0f, 1f, t)
    return sourceRadius + (targetRadius - sourceRadius) * eased
}

internal fun morphDisplayRadius(frameRadius: Float, sourceRadius: Float, progress: Float, validSource: Boolean): Float {
    if (!validSource || sourceRadius <= 0f || !progress.isFinite()) return frameRadius
    val p = progress.coerceIn(0f, 1f)
    return sourceRadius * kotlin.math.sqrt(1f - p)
}

internal fun morphForegroundScale(progress: Float, closing: Boolean): Float = 1f

internal val LocalMorphContentAlpha = compositionLocalOf<(() -> Float)?> { null }
internal val LocalMorphContentScale = compositionLocalOf<(() -> Float)?> { null }

internal class MorphNavTracker(
    val state: HomeMorphState,
    val currentTopRoute: () -> Any?,
)

internal val LocalMorphNavTracker = staticCompositionLocalOf<MorphNavTracker?> { null }

internal class MorphForegroundPhaseState {
    var closingPhase = false
}

/** Source and visible viewport are window-local; destination is already NavDisplay-local. */
internal fun homeMorphBounds(
    sourceInWindow: Rect,
    visibleViewportInWindow: Rect,
    hostOriginInWindow: Offset?,
    destinationInHost: Rect,
    progress: Float,
): Rect? {
    if (hostOriginInWindow == null || hostOriginInWindow == Offset.Unspecified ||
        !hostOriginInWindow.x.isFinite() || !hostOriginInWindow.y.isFinite()
    ) return null
    if (!motionSourceVisible(sourceInWindow, visibleViewportInWindow)) return null
    val sourceInHost = sourceInWindow.translate(-hostOriginInWindow.x, -hostOriginInWindow.y)
    return interpolateHomeMorphBounds(sourceInHost, destinationInHost, progress)
}

internal fun interpolateHomeMorphBounds(source: Rect, destination: Rect, progress: Float): Rect? {
    if (!validMorphRect(source) || !validMorphRect(destination) || !progress.isFinite()) return null
    return motionRevealRect(source, destination, progress)
}

private fun validMorphRect(rect: Rect): Boolean =
    rect.left.isFinite() && rect.top.isFinite() && rect.right.isFinite() && rect.bottom.isFinite() &&
        rect.width.isFinite() && rect.height.isFinite() && rect.width > 0f && rect.height > 0f

/** Immutable per-frame shape value: replacing it invalidates the graphics-layer outline. */
internal data class HomeMorphClipShape(
    val bounds: Rect,
    val cornerRadius: Float,
    val continuous: Boolean = false,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val clipped = Rect(
            bounds.left.coerceIn(0f, size.width),
            bounds.top.coerceIn(0f, size.height),
            bounds.right.coerceIn(0f, size.width),
            bounds.bottom.coerceIn(0f, size.height),
        )
        val radius = cornerRadius.coerceAtLeast(0f).coerceAtMost(minOf(clipped.width, clipped.height) / 2f)
        return if (radius == 0f) {
            Outline.Rectangle(clipped)
        } else {
            // Hardware-accelerated rounded rect outline avoids per-frame CPU path tessellation.
            Outline.Rounded(RoundRect(clipped, CornerRadius(radius, radius)))
        }
    }
}

/**
 * Morph only the clip outline; page content keeps its final layout size and unit scale.
 * Read NavDisplay's measured window origin at draw time without rebuilding the transition.
 */
internal fun homeRouteTransitions(
    state: HomeMorphState,
    fallback: NavTransition,
    reducedMotion: Boolean,
    activeRoute: Any?,
    hostOriginInWindow: () -> Offset?,
    predictiveBack: Boolean = true,
): NavTransition {
    val origin = state.resolveFor(activeRoute) ?: return fallback
    if (!origin.isValid()) return fallback
    val open = NavSettleSpec.Spring(MORPH_OPEN_DAMPING, MORPH_OPEN_STIFFNESS, clampOvershoot = true)
    val close = NavSettleSpec.Spring(MORPH_CLOSE_DAMPING, MORPH_CLOSE_STIFFNESS, clampOvershoot = true)
    val cancel = NavSettleSpec.Spring(MORPH_CLOSE_DAMPING, MORPH_CANCEL_STIFFNESS, clampOvershoot = true)
    fun transition(isPop: Boolean) = navGraphicsTransition(
        opaqueDepth = 1f,
        dismissDirection = if (predictiveBack) NavSwipeDirection.LeftToRight else NavSwipeDirection.None,
        motion = if (reducedMotion) reducedMotionBackMotion() else NavMotion(
            commit = close,
            cancel = cancel,
            programmatic = if (isPop) close else open,
        ),
        scrim = { 0f },
    ) { scope ->
        resetRouteLayer()
        val width = scope.layoutSize.width.toFloat().coerceAtLeast(1f)
        val height = scope.layoutSize.height.toFloat().coerceAtLeast(1f)
        val destination = Rect(0f, 0f, width, height)
        val host = hostOriginInWindow()
        val rawProgress = (1f + scope.relativeDepth).coerceIn(0f, 1f)
        val p = if (reducedMotion) rawProgress else morphTransformProgress(
            scope.relativeDepth, isPop, scope.gesture != null,
        )
        if (reducedMotion || host == null || host == Offset.Unspecified || !host.x.isFinite() || !host.y.isFinite() ||
            !origin.isValid() || !motionSourceVisible(origin.bounds, origin.viewport)
        ) {
            alpha = if (isPop) rawProgress else 1f
            return@navGraphicsTransition
        }
        val source = origin.bounds.translate(-host.x, -host.y)
        val frame = interpolateHomeMorphBounds(source, destination, p)
        if (frame == null) {
            alpha = if (isPop) rawProgress else 1f
            return@navGraphicsTransition
        }
        shape = HomeMorphClipShape(frame, morphCornerRadius(
            origin.corners.radiusPx(origin.bounds, scope.density.density), p, isPop, scope.density.density,
        ))
        clip = p < 0.999f
        alpha = if (isPop) (rawProgress / 0.22f).coerceIn(0f, 1f) else 1f
    }
    val pop = transition(true)
    return navDirectionalTransition(transition(false), pop, pop)
}

internal fun homeDetailProgress(depth: Float): Float? {
    if (!depth.isFinite() || depth > 0f) return null
    return (1f + depth).coerceIn(0f, 1f)
}

internal fun morphTransformProgress(depth: Float, isPop: Boolean, isGesture: Boolean): Float {
    val raw = if (!depth.isFinite() || depth > 0f) return if (isPop) 0f else 1f else (1f + depth).coerceIn(0f, 1f)
    return if (isGesture) raw else androidx.compose.ui.util.lerp(
        0f, 1f, FastOutSlowInEasing.transform(raw),
    )
}

private fun reducedMotionBackMotion(): NavMotion = NavMotion(
    NavSettleSpec.Tween(REDUCED_FADE_MS, FastOutSlowInEasing),
    NavSettleSpec.Tween(REDUCED_FADE_MS, FastOutSlowInEasing),
    NavSettleSpec.Tween(REDUCED_FADE_MS, FastOutSlowInEasing),
)

/** NavDisplay owns the event stream and cancellation; only its predictivePop branch follows it. */
private fun wanzaiPredictivePageTransition(followGesture: Boolean, motion: NavMotion, slide: Float = 1f): NavTransition =
    navGraphicsTransition(opaqueDepth = 1f, motion = motion, scrim = { 0f }, dismissDirection = if (followGesture) NavSwipeDirection.LeftToRight else NavSwipeDirection.None) { scope ->
        applyPredictivePageTransform(scope, followGesture, slide)
    }

private fun GraphicsLayerScope.resetRouteLayer() {
    translationX = 0f
    translationY = 0f
    scaleX = 1f
    scaleY = 1f
    alpha = 1f
    clip = false
    shape = RectangleShape
}

private fun GraphicsLayerScope.applyPredictivePageTransform(scope: NavTransitionScope, followGesture: Boolean, slide: Float) {
    resetRouteLayer()
    if (!scope.relativeDepth.isFinite()) return
    val top = scope.relativeDepth <= 0f
    if (!followGesture) {
        // This branch is ordinary pop (or predictive-back disabled): preserve visible content and fade it on settle.
        val p = abs(scope.relativeDepth).coerceIn(0f, 1f)
        alpha = if (top) (1f - p).coerceIn(0f, 1f) else 1f
    } else {
        val p = if (top) (-scope.relativeDepth).coerceIn(0f, 1f) else scope.relativeDepth.coerceIn(0f, 1f)
        if (top) {
            translationX = kotlin.math.round(scope.layoutSize.width * p * slide)
            alpha = if (slide > 0f) 1f else (1f - p).coerceIn(0f, 1f)
        } else {
            translationX = kotlin.math.round(-scope.layoutSize.width * COVERED_PARALLAX * p * slide)
        }
    }
}

/** 鍑忓急鍔ㄦ晥閭ｄ竴妗ｇ殑鏃堕暱锛堟爣鍑?搂6 鐨?120鈥?60ms 甯﹀唴锛夈€?*/
internal const val REDUCED_FADE_MS = 140

/**
 * 璺敱杞満鍒板簳璺戝灏戞绉?鈥斺€?鎶藉嚭鏉ユ槸鍥犱负"鍏虫帀鍔ㄦ晥"蹇呴』閽変綇锛? * 鐢ㄦ埛鍏虫帀鍔ㄧ敾鍚庝笉鑳芥剰澶栧洖鍒板簱鐨勯粯璁や綅绉汇€? */
internal fun routeMotionMs(motionMs: Int, reducedMotion: Boolean): Int =
    if (reducedMotion || motionMs <= 0) REDUCED_FADE_MS else motionMs

private const val COVERED_PARALLAX = 0.25f

private fun wanzaiPageTransition(sign: Float, motion: NavMotion, slide: Float = 1f, predictiveBack: Boolean = true): NavTransition =
    navGraphicsTransition(
        opaqueDepth = 1f,
        motion = motion,
        dismissDirection = if (predictiveBack && slide > 0f) NavSwipeDirection.LeftToRight else NavSwipeDirection.None,
    ) { scope ->
        if (scope.gesture != null) {
            applyPredictivePageTransform(scope, predictiveBack, slide)
            return@navGraphicsTransition
        }
        resetRouteLayer()
        if (!scope.relativeDepth.isFinite()) return@navGraphicsTransition
        val width = scope.layoutSize.width.toFloat()
        val depth = abs(scope.relativeDepth).coerceIn(0f, 1f)
        val leaving = if (sign > 0f) scope.relativeDepth >= 0f else scope.relativeDepth <= 0f
        if (leaving) {
            // Forward cover shifts bottom left with parallax; back pop slides top all the way out right.
            alpha = if (slide == 0f && sign < 0f) (1f - depth).coerceIn(0f, 1f) else 1f
            translationX = kotlin.math.round(width * depth * slide * (if (sign < 0f) 1f else -COVERED_PARALLAX))
            scaleX = 1f
            scaleY = 1f
        } else {
            // Forward push slides top in from the right (+width -> 0); back pop restores covered page from parallax.
            alpha = if (slide > 0f) 1f else (1f - depth).coerceIn(0f, 1f)
            translationX = kotlin.math.round(width * depth * slide * (if (sign > 0f) 1f else -COVERED_PARALLAX))
            scaleX = 1f
            scaleY = 1f
        }
    }
