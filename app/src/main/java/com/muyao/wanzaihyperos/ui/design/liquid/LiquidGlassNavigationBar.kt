// Copyright 2026, compose-miuix-ui contributors
// SPDX-License-Identifier: Apache-2.0

package com.muyao.wanzaihyperos.ui.design.liquid

// Adapted from Kyant0/AndroidLiquidGlass — https://github.com/Kyant0/AndroidLiquidGlass (Apache 2.0).

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterHorizontally
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.muyao.wanzaihyperos.ui.design.liquid.animation.DampedDragAnimation
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.liquid.animation.InteractiveHighlight
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NavigationItem
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.highlight.BloomStroke
import top.yukonga.miuix.kmp.blur.highlight.Highlight
import top.yukonga.miuix.kmp.blur.highlight.LightPosition
import top.yukonga.miuix.kmp.blur.highlight.LightSource
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.Platform
import top.yukonga.miuix.kmp.utils.platform

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import com.muyao.wanzaihyperos.ui.design.liquid.GlassTuning
import com.muyao.wanzaihyperos.ui.design.liquid.backdropIsLive
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

private val LocalIosTabScale = staticCompositionLocalOf { { 1f } }

/**
 * 底栏那颗滑块/容器共用的高光。
 *
 * ★ internal 而不是 private（业主 2026-10-20：「我要你照抄底栏玻璃的代码」）：
 *   右上角那颗钮之前自己写了一份 BloomStroke，参数抄得像，但**没有跟重力转**，
 *   两块玻璃的光源方向就不一致 —— 现在只有这一份，谁要用谁拿。
 */
internal val iosIndicatorSpecular: Highlight = Highlight(
    width = 1.dp,
    alpha = 1f,
    style = BloomStroke(
        color = Color.White.copy(alpha = 0.12f),
        innerBlurRadius = 2.0.dp,
        primaryLight = LightSource(
            position = LightPosition(0.5f, -0.3f, -0.05f),
            color = Color.White,
            intensity = 1f,
        ),
        secondaryLight = LightSource(
            position = LightPosition(0.5f, 0.8f, -0.5f),
            color = Color.White,
            intensity = 0.4f,
        ),
        dualPeak = true,
    ),
)

// Mirrors HighlightStyle.kt's LIGHT_REF — keep in sync.
private const val LIGHT_REF_X = 0.5f
private const val LIGHT_REF_Y = 0.7f

/** Tracks gravity for a `dualPeak` highlight's primary light, with an extra UV-clockwise offset on top. */
@Composable
internal fun rememberGravityRotatedHighlight(
    base: Highlight,
    extraDegrees: Float = 0f,
): Highlight {
    val baseStyle = base.style as BloomStroke
    // ★ 2026-10-25 真机定位：以前这里直接 `val tilt by rememberDeviceTilt()`，
    //   加速度计上报比帧还快 ⇒ 每次上报都换一份 Highlight
    //   ⇒ drawBackdrop 的 highlight lambda 失效 ⇒ 重画 ⇒ 重采样，
    //   首页/消息页静止也一直在出帧（90Hz 下实测 15s 695帧）。
    //   现在改走 glass/BarOptics.kt 那套已有的量化持有器（平放死区、低通、
    //   QUANT_STEPS 格）：光还是跟重力转，但静置时不再产生重组。
    val (dirX, dirY) = com.muyao.wanzaihyperos.ui.design.glass.rememberGravityLightDir(extraDegrees = extraDegrees)
    val rotatedPrimary = remember(dirX, dirY, baseStyle.primaryLight) {
        val basePrimary = baseStyle.primaryLight
        basePrimary.copy(
            position = LightPosition(
                x = LIGHT_REF_X + dirX,
                y = LIGHT_REF_Y + dirY,
                z = basePrimary.position.z,
            ),
        )
    }
    return remember(base, rotatedPrimary) {
        base.copy(style = baseStyle.copy(primaryLight = rotatedPrimary))
    }
}

/**
 * 角标上画的那个字：99 以上折成 99+（三位数会把 14dp 的圆撑破）。
 */
private fun badgeLabel(n: Int): String = if (n > 99) "99+" else "$n"

/**
 * 角标给读屏念的话。
 *
 * 与 [badgeLabel] 分开：屏幕上写「99+」，读屏要念「99 条以上未读」而不是「九九加」。
 */
private fun badgeSpoken(n: Int): String = if (n > 99) AppI18n.s(R.string.i18n_design_0095) else AppI18n.f(R.string.i18n_design_0096, n)

@Composable
internal fun IosLiquidGlassNavigationBar(
    items: List<NavigationItem>,
    selectedIndex: Int,
    onItemClick: (Int) -> Unit,
    backdrop: LayerBackdrop?,
    isBlurActive: Boolean,
    blurDp: Float = GlassTuning.BAR_DEFAULT_DP,
    lensDp: Float = GlassTuning.LENS_DEFAULT_DP,
    /**
     * 每个 tab 右上角那颗角标的数字，0 或越界一律不画。
     *
     * 为什么单开一支 list 而不是塞进 NavigationItem：那是 Miuix 的类型，
     * 加字段就得 fork 它；角标是我们自己的东西，留在自己的边界内。
     */
    badges: List<Int> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val isDark = isInDarkTheme()
    val pillShape = remember { CircleShape }
    val accentColor = MiuixTheme.colorScheme.primary
    val tabContentColor = MiuixTheme.colorScheme.onSurface
    // 角标面色取 error：深浅两档都被主题管着，不会出现「深色档看不见」。
    // 不新造令牌 —— 角标是底栏玻璃上的一颗点，不是第五套配色。
    val badgeFace = MiuixTheme.colorScheme.error
    val badgeInk = MiuixTheme.colorScheme.surface
    val surfaceContainer = MiuixTheme.colorScheme.surfaceContainer
    // ★ 同一道闸也管容器本体（下面 `effects` 里那三处 lens 用的是 `refract`）。
    // 磨砂 = 糊加重 + tint 更实 + 不折射（与 `glass/BarOptics.kt` 那条唯一的材质语义同一份配比；
    // 台账 v3 #12 第 2 轮 P1#4：以前 `liquid/` 栈只关 lens、不动 blur/tint ⇒ 两档画得一样）。
    val motion = com.muyao.wanzaihyperos.ui.design.rememberMotion()
    val refract = if (motion.refractsGlass) 1f else 0f
    // ★★ 第 9 轮审计必修 2：**底栏必须与顶栏读同一道降级闸**。
    //   这一页以前 `glassIsTranslucent` **全文命中 0 次**：减弱透明度 / 高对比时，
    //   顶栏纱（`IosChrome.kt`）、`GlassBar.kt`、`GlassSurface.kt` 全都退了实底、连采样层都不挂，
    //   只有底栏还是半透明玻璃、还在每帧采样 ⇒ 标准 §4 那句"两套栈都要接同一个降级，半套比没有更难看"。
    //   收口方式：并进 `barBlurActive`，下面所有 `isBlurActive` 的分支（容器色、三处 lens、滑块、
    //   高光、两处采样）**一次全部生效**，不用逐处补。
    val barBlurActive = isBlurActive && motion.glassIsTranslucent
    // 这一页的列表在不在滚（滚动期把折射关掉、模糊减半，见 `PageChrome.scrolling`）
    val scrolling = com.muyao.wanzaihyperos.ui.design.liquid.LocalPageChrome.current.scrolling
    val containerColor = if (!barBlurActive) surfaceContainer
        else surfaceContainer.copy(alpha = if (motion.refractsGlass) 0.4f else 0.62f)

    // ★ 独立审计（v3 #12 第 1 轮）：**磨砂档在底栏滑块上 0 生效**是业主点名禁的"假开关"。
    //   这一页以前没有 `motion` —— 三处 `lens(...)` 全写死折射量，不读 `motion.refractsGlass`，
    //   所以「液态 / 磨砂」在这颗滑块上是同一张画面（真机实测：磨砂 vs 液态 底栏 MAD 只有 0.505、
    //   531 个像素不同，而同一屏"关闭 vs 液态"是 12.355 / 86498 个）。
    //   现在三处都乘这道闸：0f = 不发 lens，只剩 blur（那才是磨砂）。

    val tabsBackdrop = rememberLayerBackdrop()
    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val animationScope = rememberCoroutineScope()
    val tabsCount = items.size

    var tabWidthPx by remember { mutableFloatStateOf(0f) }
    var totalWidthPx by remember { mutableFloatStateOf(0f) }

    val offsetAnimation = remember { Animatable(0f) }
    // 越界橡皮筋：4dp 被反馈"整条栏晃太多"，收到 2dp —— 只留一点"拽不动"的手感
    val rubberBandPx = with(density) { 2.dp.toPx() }
    val panelOffset by remember(rubberBandPx) {
        derivedStateOf {
            if (totalWidthPx == 0f) {
                0f
            } else {
                val fraction = (offsetAnimation.value / totalWidthPx).coerceIn(-1f, 1f)
                rubberBandPx * fraction.sign * EaseOut.transform(abs(fraction))
            }
        }
    }

    var currentIndex by remember { mutableIntStateOf(selectedIndex) }

    class DampedDragHolder {
        var instance: DampedDragAnimation? = null
    }

    val holder = remember { DampedDragHolder() }

    val dampedDrag = remember(animationScope, tabsCount, density, isLtr) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = selectedIndex.toFloat(),
            valueRange = 0f..(tabsCount - 1).toFloat(),
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = 78f / 56f,
            canDrag = { offset ->
                val anim = holder.instance ?: return@DampedDragAnimation true
                if (tabWidthPx == 0f) return@DampedDragAnimation false
                val currentValue = anim.value
                val indicatorX = currentValue * tabWidthPx
                val pad = with(density) { 4.dp.toPx() }
                val globalTouchX = if (isLtr) {
                    pad + indicatorX + offset.x
                } else {
                    totalWidthPx - pad - tabWidthPx - indicatorX + offset.x
                }
                globalTouchX in 0f..totalWidthPx
            },
            onDragStarted = {},
            onDragStopped = {
                val targetIndex = targetValue.roundToInt().coerceIn(0, tabsCount - 1)
                if (currentIndex != targetIndex) {
                    currentIndex = targetIndex
                } else {
                    animateToValue(targetIndex.toFloat())
                }
                animationScope.launch {
                    // ★ 第 9 轮审计必修 3：**位移也要过 `canMove`**（外壳 `WanzaiMainShell`
                    //   的 enter/exit 早就判了，只有底栏漏了）。关掉动效时不做回弹位移，
                    //   直接把偏移归零 —— 反馈仍在（这一下确实换了 tab），位移没有。
                    if (motion.canMove) {
                        offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                    } else {
                        offsetAnimation.snapTo(0f)
                    }
                }
            },
            onDrag = { _, dragAmount ->
                if (tabWidthPx > 0f) {
                    updateValue(
                        (targetValue + dragAmount.x / tabWidthPx * if (isLtr) 1f else -1f)
                            .coerceIn(0f, (tabsCount - 1).toFloat()),
                    )
                    animationScope.launch {
                        offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                    }
                }
            },
        ).also { holder.instance = it }
    }

    LaunchedEffect(selectedIndex) {
        if (currentIndex != selectedIndex) currentIndex = selectedIndex
    }
    val onItemClickUpdated by rememberUpdatedState(onItemClick)
    LaunchedEffect(dampedDrag) {
        snapshotFlow { currentIndex }.drop(1).collectLatest { index ->
            // ★ 同一道闸：滑块跟随 tab 的那段位移在"减弱动效"下要停掉（即时落位）。
            dampedDrag.animateToValue(index.toFloat(), canMove = motion.canMove)
            onItemClickUpdated(index)
        }
    }

    val interactiveHighlight = remember(animationScope, isLtr) {
        InteractiveHighlight(
            animationScope = animationScope,
            position = { layerSize, _ ->
                Offset(
                    x = if (isLtr) {
                        (dampedDrag.value + 0.5f) * tabWidthPx + panelOffset
                    } else {
                        layerSize.width - (dampedDrag.value + 0.5f) * tabWidthPx + panelOffset
                    },
                    y = layerSize.height / 2f,
                )
            },
        )
    }

    val baseHighlight = rememberGravityRotatedHighlight(iosIndicatorSpecular, extraDegrees = -45f)

    // 滑块自己的高光：把 spec 那条斜向镜面转 90°，跟着重力走，胶囊边缘才有一道"玻璃棱"。
    // 2026-10-16 我上一版把滑块拆成纯色胶囊时顺手删了它，这版滑块还回来，它也得回来。
    val pillHighlight = rememberGravityRotatedHighlight(iosIndicatorSpecular, extraDegrees = 90f)

    /**
     * 拖拽时整条底栏跟着形变的量，-1.4..1.4，符号 = 手指方向。算法在 [SmearMath]（有单测）。
     *
     * 两个来源叠起来：
     *  1) 手指累计位移（offsetAnimation 累的就是原始 dragAmount.x，松手会被 spring 拉回 0，
     *      所以形变也跟着自然回弹，不需要额外一份动画）；
     *  2) 滑块当前位置和它目标位置的差。滑块是欠阻尼弹过去追手指的，
     *      这个差值就是"滑块跑到容器前面去了"，点切页时它也非零，于是整条栏会朝新 tab 倾一下再落回。
     */
    fun smear(): Float = SmearMath.smear(
        rawDragPx = offsetAnimation.value,
        tabWidthPx = tabWidthPx,
        leadUnits = dampedDrag.targetValue - dampedDrag.value,
        tabsCount = tabsCount,
    )

    /**
     * 形变落到 graphicsLayer 上的那三个值。
     *
     * 2026-10-16：只有玻璃容器一处用。滑块自己**不**加这个形变——它原来是靠 spring 欠阻尼
     * 追手指的，来回过冲时叠上 scaleX/scaleY 就是他说的"奇怪的抖动"；滑块只平移。
     * 保留 [Modifier.deformed] 的写法是因为容器和它背后的内容必须同步。
     */
    fun Modifier.deformed(): Modifier = graphicsLayer {
        val s = smear()
        translationX = panelOffset
        transformOrigin = TransformOrigin(SmearMath.pivotX(s), 0.5f)
        scaleX = SmearMath.scaleX(s)
        scaleY = SmearMath.scaleY(s)
    }

    val combinedBackdrop = backdrop?.let { rememberCombinedBackdrop(it, tabsBackdrop) }

    // ★ 同一道闸门也给底栏（业主 2026-10-20 的「雷霆大黑色搜索框」根因是**新换上的采样层
    //   第一帧还是空缓冲**，Miuix 拿它去折射会画不透明黑）。底栏一直没人报黑，
    //   是因为它底下永远有内容在画；但换页那一瞬它和顶栏踩的是同一个窗口，
    //   所以这里一起补上，不留"顶栏修了底栏没修"的分叉。
    val sampleSettled = rememberSampleSettled(backdrop)
    // ★ 独立审计（禁令 1 真漏①）：滑块采的是 `CombinedBackdrop(页底, tabsBackdrop)` 两层，
    //   而 `tabsBackdrop` 是**条件挂载**的（只有那格 tab 真的 layerBackdrop 了它才有内容）。
    //   闸门只等 `backdrop` 那一份 ⇒ `tabsBackdrop` 出现的那一帧必然是空缓冲，
    //   Miuix 对空样本不是"没模糊"而是**画不透明黑**（T67 那条老根因）。补一份它自己的。
    val tabsSettled = rememberSampleSettled(tabsBackdrop)

    val navBarBottomPadding = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
    val bottomPaddingValue = when (platform()) {
        Platform.IOS -> 20.dp

        else -> {
            // 业主 2026-10-22：「位置稍微低一点」=> 余量 8dp->2dp、无内衬时 36dp->16dp
            if (navBarBottomPadding != 0.dp) 2.dp + navBarBottomPadding else 16.dp
        }
    }

    /**
     * 五个 tab 本体。选中态由滑块胶囊标出来，同时文字+图标也变 accent 色——
     * 因为胶囊是半透明玻璃，底下再糊一层自己的副本就会"看不清字"，所以内容只画一份。
     *
     * 权重、字号一律不随选中变化：加粗会让文字变宽，切页时整排字都会横向抖一下。
     */
    val tabsContent: @Composable RowScope.() -> Unit = {
        val tabScale = LocalIosTabScale.current
        items.forEachIndexed { index, item ->
            val on = index == currentIndex
            CompositionLocalProvider(
                LocalContentColor provides if (on) accentColor else tabContentColor
            ) {
                Column(
                    modifier = Modifier
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            role = Role.Tab,
                            onClick = { currentIndex = index },
                        )
                        .semantics { selected = on }
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            val sc = tabScale()
                            scaleX = sc
                            scaleY = sc
                        },
                    verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                    horizontalAlignment = CenterHorizontally,
                ) {
                    val badge = badges.getOrElse(index) { 0 }
                    // 外层不给 size：给了 22dp 就等于把角标的可用宽度也钉在 22dp，
                    // 「99+」比这宽，会被静默裁成「99」（2026-10-30 真机帧上抓到的）。
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            modifier = Modifier.size(22.dp),
                            imageVector = item.icon,
                            // Decorative: the adjacent label names the item; avoids TalkBack double-read.
                            contentDescription = null,
                        )
                        // 未读角标。**0 就不画**（不知道未读数时上层传 0，不画 0 也不画问号）。
                        if (badge > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    // 往图标右上角外面挪：压在图标身上会把图形咬掉一块。
                                    // 2026-11-08 真机帧量出来的两个边界：
                                    //   y=-8 时角标顶被底栏上沿裁掉（露半截「99+」）；
                                    //   x=6  时「99+」约 26dp 宽，左沿落回图标正中，把气泡开口盖住。
                                    // 所以纵向只让 5dp（再多就被裁），横向让到 12dp，
                                    // 让它只叠住图标的右上角一小块。
                                    .offset(x = 12.dp, y = (-5).dp)
                                    .height(13.dp)
                                    .widthIn(min = 13.dp)
                                    .clip(CircleShape)
                                    .background(badgeFace)
                                    .padding(horizontal = 3.dp)
                                    .clearAndSetSemantics { contentDescription = badgeSpoken(badge) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = badgeLabel(badge),
                                    fontSize = Type.micro,
                                    fontWeight = FontWeight.Normal,
                                    color = badgeInk,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Text(
                        text = item.label,
                        // 业主 2026-10-22：「字都很小」=> 11sp->12sp。
                        // 清单 #11 第 2 轮：这一档以前**硬编码 12sp**，#12 以后改字号阶梯它不跟着动，
                        // 所以改走 `Type.summary`（同值，但从令牌取）。守卫见 `TypeRatchetTest`。
                        fontSize = Type.summary,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .padding(bottom = bottomPaddingValue, start = 24.dp, end = 24.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.CenterStart,
        ) {
            /*
             * 底栏 = 三层，顺序就是遮挡关系（2026-10-16 深夜按 cfg27 原样还原）：
             *   1) 主 Row：玻璃容器 + 五个 tab 的图标文字；
             *   2) 镜像行：同一份 tabsContent，alpha(0f) 不显示，只负责被 layerBackdrop 录进
             *      tabsBackdrop，给滑块当折射素材；
             *   3) 滑块：采 combinedBackdrop（页面 + 镜像行），所以胶囊里能看到被折射的 tab 内容，
             *      并按按压/速度形变 —— 这就是他要的"之前那样"的玻璃滑块。
             *
             * 我之前两轮把它改坏的方式记录一下，别再犯：
             *   a) 以为"选中项发糊"是滑块的错，直接把滑块砍成纯色胶囊 —— 他要的是修糊 + 文字变色，
             *      不是删功能；
             *   b) 又自作主张把滑块降到文字底下、拆成三层 —— 那样滑块就只是一块糊玻璃，
             *      玻璃滑块的折射效果等于没有。
             * 保留下来的只有他自己要的"选中项文字/图标变 accent 色"（见 tabsContent）。
             */

            CompositionLocalProvider(LocalContentColor provides tabContentColor) {
                Row(
                    modifier = Modifier
                        .selectableGroup()
                        .onSizeChanged { coords ->
                            totalWidthPx = coords.width.toFloat()
                            val contentWidthPx = totalWidthPx - with(density) { 8.dp.toPx() }
                            tabWidthPx = (contentWidthPx / tabsCount).coerceAtLeast(0f)
                        }
                        .deformed()
                        .dropShadow(
                            shape = pillShape,
                            // 原来是硬黑 0.2 / 半径 10dp：深色页上贴边一圈发暗，
                            // 就是他说的"点击边缘有奇怪的黑条"。压低浓度、放宽半径当柔影用。
                            shadow = Shadow(
                                radius = 16.dp,
                                color = Color.Black,
                                alpha = if (isDark) 0.35f else 0.10f,
                            ),
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .then(
                            if (barBlurActive && backdrop != null && sampleSettled) {
                                Modifier.drawBackdrop(
                                    backdrop = backdrop,
                                    shape = { pillShape },
                                    effects = {
                                        // ★ 第 9 轮审计必修 4：滚动期降采样（见 `PageChrome.scrolling`）。
                                        //   底栏是每帧一次全屏采样里最厚的一层，滚动期间把折射整条关掉、
                                        //   模糊减半，停手恢复 —— kyant 没给降采样倍率，这是能拿到的把手。
                                        if (!scrolling) vibrancy()
                                        val barBlur = blurDp.dp.toPx() * (if (scrolling) 0.5f else 1f)
                                        blur(barBlur, barBlur)
                                        // 容器本体也要跟着档位（磨砂 = 只糊不折射）。
                                        if (refract > 0f && !scrolling) {
                                            lens(
                                                refractionHeight = lensDp.dp.toPx(),
                                                refractionAmount = lensDp.dp.toPx(),
                                            )
                                        }
                                    },
                                    highlight = { baseHighlight.copy(alpha = 0.75f) },
                                    layerBlock = {
                                        val width = size.width.coerceAtLeast(1f)
                                        val s = lerp(1f, 1f + 16.dp.toPx() / width, dampedDrag.pressProgress)
                                        scaleX = s
                                        scaleY = s
                                    },
                                    onDrawSurface = { drawRect(containerColor) },
                                )
                            } else {
                                // ★ 独立审计（v3 #12 第 1 轮）：「关闭」档以前是一块**无边无框**的实心底，
                                //   贴在同色页面上就"看不见边界"。材质标准那条写的是
                                //   "近实底 + 明确描边"，描边的值与 `IosChrome.kt:195` 同一份（不另造）：
                                //   深色 White@0.16 / 浅色 Black@0.10，1dp。
                                Modifier
                                    .background(containerColor, pillShape)
                                    .border(
                                        1.dp,
                                        if (isDark) Color.White.copy(alpha = 0.16f)
                                        else Color.Black.copy(alpha = 0.10f),
                                        pillShape,
                                    )
                            },
                        )
                        .then(if (barBlurActive) interactiveHighlight.modifier else Modifier)
                        .height(64.dp)
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = tabsContent,
                )
            }

            if (barBlurActive && backdrop != null && sampleSettled) {
                CompositionLocalProvider(
                    LocalIosTabScale provides { lerp(1f, 1.2f, dampedDrag.pressProgress) },
                    LocalContentColor provides accentColor,
                ) {
                    Row(
                        modifier = Modifier
                            .clearAndSetSemantics {}
                            .alpha(0f)
                            .layerBackdrop(tabsBackdrop)
                            // 和容器同一套形变：滑块折射到的这层内容必须跟着玻璃一起被拽长，
                            // 否则 pill 里的图标和外面那条会不同步
                            .deformed()
                            .drawBackdrop(
                                backdrop = backdrop,
                                shape = { pillShape },
                                effects = {
                                    // 滚动期降采样：与容器同一条口径（见 `PageChrome.scrolling`）
                                    if (!scrolling) vibrancy()
                                    val sliderBlur = blurDp.dp.toPx() * (if (scrolling) 0.5f else 1f)
                                    blur(sliderBlur, sliderBlur)
                                    // ★ 第 2 轮 P1 追补：这是**第四处** lens，上一轮我注释写
                                    //   「三处都乘这道闸」是虚报 —— 这一处漏了 ⇒ 磨砂档在
                                    //   「容器 + 选中胶囊」那一层仍有折射。现在补上（连同 vibrancy 也归磨砂语义：
                                    //   磨砂 = 糊 + 不折射 + 不做色彩振动）。
                                    if (refract > 0f && !scrolling) {
                                        lens(
                                            refractionHeight = lensDp.dp.toPx(),
                                            refractionAmount = lensDp.dp.toPx(),
                                        )
                                    }
                                },
                                onDrawSurface = { drawRect(containerColor) },
                            )
                            .then(interactiveHighlight.modifier)
                            .height(56.dp)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        content = tabsContent,
                    )
                }
            }

            if (tabWidthPx > 0f) {
                val tabWidthDp = with(density) { tabWidthPx.toDp() }
                if (barBlurActive && combinedBackdrop != null && backdropIsLive(tabsBackdrop) &&
                    sampleSettled && tabsSettled) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .graphicsLayer {
                                val singleTabWidth = tabWidthPx
                                val progressOffset = dampedDrag.value * singleTabWidth
                                translationX = if (isLtr) progressOffset + panelOffset else -progressOffset + panelOffset
                            }
                            .then(interactiveHighlight.gestureModifier)
                            .then(dampedDrag.modifier)
                            .drawBackdrop(
                                backdrop = combinedBackdrop,
                                shape = { pillShape },
                                effects = {
                                    val progress = dampedDrag.pressProgress
                                    if (refract > 0f && GlassTuning.depthLens >= 1f) {
                                        lens(
                                            refractionHeight = 10.dp.toPx() * progress,
                                            refractionAmount = 14.dp.toPx() * progress,
                                            depthEffect = true,
                                            chromaticAberration = 0.5f,
                                        )
                                    } else {
                                        // 2026-10-16 深夜：这里原来写死 blur(6dp)。静止时
                                        // pressProgress = 0 → 折射量也是 0，胶囊里那格 tab 只剩糊，
                                        // 就是他报的"选中的那个直接模糊"。改成热调值，默认 0（不糊），
                                        // 空样本画黑的风险由上面 backdropIsLive(tabsBackdrop) 闸门兜住。
                                        // A/B：adb shell settings put global hzr_glass_pill_blur 6
                                        val pillBlur = GlassTuning.pillBlurDp
                                        if (pillBlur > 0f) {
                                            blur(pillBlur.dp.toPx(), pillBlur.dp.toPx())
                                        }
                                        if (refract > 0f) {
                                            lens(
                                                refractionHeight = 10.dp.toPx() * progress * refract,
                                                refractionAmount = 14.dp.toPx() * progress * refract,
                                            )
                                        }
                                    }
                                },
                                highlight = { pillHighlight.copy(alpha = dampedDrag.pressProgress) },
                                layerBlock = {
                                    scaleX = dampedDrag.scaleX
                                    scaleY = dampedDrag.scaleY
                                    val v = dampedDrag.velocity / 10f
                                    scaleX /= 1f - (v * 0.75f).coerceIn(-0.2f, 0.2f)
                                    scaleY *= 1f - (v * 0.25f).coerceIn(-0.2f, 0.2f)
                                },
                                onDrawSurface = {
                                    val progress = dampedDrag.pressProgress
                                    drawRect(
                                        color = if (!isDark) Color.Black.copy(alpha = 0.1f) else Color.White.copy(alpha = 0.1f),
                                        alpha = 1f - progress,
                                    )
                                    drawRect(Color.Black.copy(alpha = 0.03f * progress))
                                },
                            )
                            .innerShadow(shape = pillShape) {
                                // 按下时长出来的这圈原来是纯黑 0.15，浅色下就是边缘一道黑；
                                // 深色下改成内侧提亮（玻璃受光），浅色下压到几乎看不出。
                                InnerShadow(
                                    radius = 8.dp * dampedDrag.pressProgress,
                                    color = if (isDark) Color.White.copy(alpha = 0.12f)
                                    else Color.Black.copy(alpha = 0.06f),
                                    alpha = dampedDrag.pressProgress,
                                )
                            }
                            .height(56.dp)
                            .width(tabWidthDp),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .graphicsLayer {
                                val progressOffset = dampedDrag.value * tabWidthPx
                                translationX = if (isLtr) progressOffset + panelOffset else -progressOffset + panelOffset
                            }
                            .then(dampedDrag.modifier)
                            .clip(pillShape)
                            .background(accentColor.copy(alpha = 0.15f), pillShape)
                            .height(56.dp)
                            .width(tabWidthDp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        CompositionLocalProvider(LocalContentColor provides accentColor) {
                            Row(
                                modifier = Modifier
                                    .clearAndSetSemantics {}
                                    .wrapContentWidth(align = Alignment.Start, unbounded = true)
                                    .requiredWidth(with(density) { (totalWidthPx - 8.dp.toPx()).toDp() })
                                    .height(56.dp)
                                    .graphicsLayer {
                                        val progressOffset = dampedDrag.value * tabWidthPx
                                        translationX = if (isLtr) -progressOffset else progressOffset
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                content = tabsContent,
                            )
                        }
                    }
                }
            }        }
    }
}
