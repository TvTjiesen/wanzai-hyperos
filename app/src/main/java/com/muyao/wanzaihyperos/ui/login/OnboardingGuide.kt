// SPDX-License-Identifier: Apache-2.0 | Original work by TvTjiesen (https://github.com/TvTjiesen/wanzai-hyperos) — retain attribution on reuse.
package com.muyao.wanzaihyperos.ui.login

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.withFrameNanos
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n
import com.muyao.wanzaihyperos.data.DeviceCapability
import com.muyao.wanzaihyperos.data.DeviceHardwareReport
import com.muyao.wanzaihyperos.data.SocTier
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.ui.components.WanzaiButton
import com.muyao.wanzaihyperos.ui.design.BodyMark
import com.muyao.wanzaihyperos.ui.design.MarkIcon
import com.muyao.wanzaihyperos.ui.design.Motion
import com.muyao.wanzaihyperos.ui.design.PillSwitch
import com.muyao.wanzaihyperos.ui.design.SettingBadgeColors
import com.muyao.wanzaihyperos.ui.design.Tone
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.pressScaleFeedback
import com.muyao.wanzaihyperos.ui.design.rememberHaptics
import com.muyao.wanzaihyperos.ui.design.rememberMotion
import com.muyao.wanzaihyperos.ui.main.pages.LiquidGlassIntensityControl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

enum class OnboardingAccountTarget { UNIFIED_CAS, TRONCLASS, JW, CJH52, SZTY }

/** Pure flow rules shared by UI and JVM unit tests. */
internal object OnboardingFlowRules {
    const val STEP_WELCOME = 0
    const val STEP_LEGAL = 1
    const val STEP_HARDWARE = 2
    const val STEP_ACCOUNTS = 3
    const val STEP_READY = 4
    const val TOTAL_STEPS = 5

    val STEP_TITLES = listOf(
        "认识柒合院",
        "用户协议与隐私政策",
        "系统与硬件检测",
        "接入校园服务",
        "一切就绪",
    )

    const val SZTY_COEXISTENCE_WARNING =
        "当前版本登录数智体育会将原设备 / 官方客户端的登录态顶掉，无法共存。你可以安全跳过此项，不影响其余任何功能。"

    fun canAdvance(step: Int, legalAccepted: Boolean, replayMode: Boolean): Boolean = when {
        step == STEP_LEGAL && !replayMode -> legalAccepted
        else -> step in 0 until TOTAL_STEPS
    }

    fun nextStep(step: Int): Int = (step + 1).coerceAtMost(STEP_READY)
    fun prevStep(step: Int): Int = (step - 1).coerceAtLeast(STEP_WELCOME)
}

private data class OnboardingPalette(
    val canvasTop: Color,
    val canvasBottom: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val accent: Color,
    val accentSoft: Color,
    val flagshipGold: Color,
    val flagshipBg: Color,
    val warnAccent: Color,
    val warnBg: Color,
    val title: Color,
    val body: Color,
    val muted: Color,
)

@Composable
private fun rememberOnboardingPalette(): OnboardingPalette {
    val colors = MiuixTheme.colorScheme
    val isDark = colors.background.luminance() < 0.35f
    return remember(isDark, colors) {
        if (isDark) {
            OnboardingPalette(
                canvasTop = Color(0xFF10131C),
                canvasBottom = Color(0xFF0B0D14),
                cardBg = Color(0xFF181C28).copy(alpha = 0.92f),
                cardBorder = Color(0xFF333D5C).copy(alpha = 0.65f),
                accent = Color(0xFF7B8DF0),
                accentSoft = Color(0xFF7B8DF0).copy(alpha = 0.16f),
                flagshipGold = Color(0xFFE5B55A),
                flagshipBg = Color(0xFF2A2416),
                warnAccent = Color(0xFFF09A52),
                warnBg = Color(0xFF2B1F15),
                title = Color(0xFFF2F4FA),
                body = Color(0xFFCFD4E4),
                muted = Color(0xFF8F98B0),
            )
        } else {
            OnboardingPalette(
                canvasTop = Color(0xFFF6F7FB),
                canvasBottom = Color(0xFFECEFF6),
                cardBg = Color.White.copy(alpha = 0.90f),
                cardBorder = Tone.ok.copy(alpha = 0.14f),
                accent = Tone.ok,
                accentSoft = Tone.ok.copy(alpha = 0.10f),
                flagshipGold = Color(0xFFB77B18),
                flagshipBg = Color(0xFFFFF7E6),
                warnAccent = Tone.warn,
                warnBg = Color(0xFFFFF3E8),
                title = Color(0xFF161B2E),
                body = Color(0xFF394158),
                muted = Color(0xFF696E74),
            )
        }
    }
}

/**
 * Five-step first-run guide with HyperLight-inspired pacing, hardware detection ritual,
 * and semantic system haptics. All new callbacks are optional for legacy call sites.
 */
@Composable
fun OnboardingGuide(
    onFinishToLogin: () -> Unit,
    onEnterDemo: () -> Unit,
    modifier: Modifier = Modifier,
    replayMode: Boolean = false,
    onReplayClose: (() -> Unit)? = null,
    onSelectLanguage: ((String) -> Unit)? = null,
    onOpenAccountSetup: ((OnboardingAccountTarget) -> Unit)? = null,
    onApplyGlassPreset: ((mode: String, quality: String) -> Unit)? = null,
    onToggleScrollSpring: ((Boolean) -> Unit)? = null,
    onOpenFullTerms: (() -> Unit)? = null,
    onOpenFullPrivacy: (() -> Unit)? = null,
    connectedTargets: Set<OnboardingAccountTarget> = emptySet(),
    busyTarget: OnboardingAccountTarget? = null,
    accountStatusNote: String? = null,
    isMainAccountLoggedIn: Boolean = false,
    externalStep: Int? = null,
    onStepChange: ((Int) -> Unit)? = null,
    externalConsent: Boolean? = null,
    onConsentChange: ((Boolean) -> Unit)? = null,
    preserveSavedGlass: Boolean = false,
) {
    val context = LocalContext.current
    val report = remember(context) { DeviceCapability.inspect(context) }
    val motion = rememberMotion()
    val haptics = rememberHaptics()
    val palette = rememberOnboardingPalette()

    var internalStep by rememberSaveable { mutableIntStateOf(OnboardingFlowRules.STEP_WELCOME) }
    val step = externalStep ?: internalStep
    fun setStep(next: Int) {
        internalStep = next
        onStepChange?.invoke(next)
    }
    var internalConsent by rememberSaveable { mutableStateOf(replayMode) }
    val consent = if (replayMode) true else (externalConsent ?: internalConsent)
    fun setConsent(next: Boolean) {
        internalConsent = next
        onConsentChange?.invoke(next)
    }
    var selectedLanguage by rememberSaveable { mutableStateOf(UiPrefs.appLanguage) }
    // Fresh onboarding starts from the lowest glass tier (frost / low) until touched; once adjusted
    // or in replay mode, keep synced with UiPrefs so returning from Step 3 login preserves the choice.
    val useSavedGlass = replayMode || preserveSavedGlass
    var selectedMode by rememberSaveable(useSavedGlass) {
        mutableStateOf(if (useSavedGlass) UiPrefs.glassMode else "frost")
    }
    var selectedQuality by rememberSaveable(useSavedGlass) {
        mutableStateOf(
            if (useSavedGlass) {
                if (UiPrefs.glassMode == "off") "off" else UiPrefs.themeCustomization.glassQuality
            } else {
                "low"
            },
        )
    }
    var scrollSpringEnabled by rememberSaveable { mutableStateOf(UiPrefs.themeCustomization.scrollSpringEnabled) }
    var presetAppliedNotice by rememberSaveable { mutableStateOf(false) }
    var scanNonce by remember { mutableIntStateOf(0) }

    val progressTarget = (step + 1f) / OnboardingFlowRules.TOTAL_STEPS.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = if (motion.canMove) {
            spring(Motion.FEEDBACK_DAMPING, Motion.FEEDBACK_STIFFNESS)
        } else {
            tween(Motion.FAST_MS)
        },
        label = "onboardingProgress",
    )

    val canContinue = OnboardingFlowRules.canAdvance(step, consent, replayMode)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.canvasTop, palette.canvasBottom))),
    ) {
        // Subtle ambient top aura
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accent.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.08f),
                    radius = size.width * 0.72f,
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.85f, size.height * 0.08f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            // ── Top progress chrome ─────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.accentSoft)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "${step + 1} / ${OnboardingFlowRules.TOTAL_STEPS}",
                            fontSize = Type.summary,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent,
                        )
                    }
                    Text(
                        text = if (replayMode) "重温引导" else "首次设置",
                        fontSize = Type.secondary,
                        color = palette.muted,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .pressScaleFeedback()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                haptics.tick()
                                if (replayMode) (onReplayClose ?: onFinishToLogin)() else onFinishToLogin()
                            },
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = if (replayMode) "关闭" else "跳过",
                        fontSize = Type.bodyEmphasis,
                        fontWeight = FontWeight.Medium,
                        color = palette.muted,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Smooth spring progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.accent.copy(alpha = 0.14f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress.coerceIn(0.05f, 1f))
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accent),
                )
            }

            Spacer(Modifier.height(16.dp))

            // ── Step Content with Directional Spring / Reduced-Motion Alpha ─
            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    if (!motion.canMove) {
                        ContentTransform(
                            targetContentEnter = fadeIn(tween(140)),
                            initialContentExit = fadeOut(tween(140)),
                        )
                    } else {
                        val forward = targetState >= initialState
                        val dir = if (forward) 1 else -1
                        ContentTransform(
                            targetContentEnter = slideInHorizontally(
                                animationSpec = spring(Motion.OVERLAY_IN_DAMPING, Motion.OVERLAY_IN_STIFFNESS),
                                initialOffsetX = { full -> (full * 0.18f * dir).roundToInt() },
                            ) + fadeIn(tween(220, easing = FastOutSlowInEasing)),
                            initialContentExit = slideOutHorizontally(
                                animationSpec = tween(180, easing = FastOutSlowInEasing),
                                targetOffsetX = { full -> (-full * 0.12f * dir).roundToInt() },
                            ) + fadeOut(tween(150)),
                        )
                    }
                },
                label = "onboardingStepContent",
            ) { currentStep ->
                val scroll = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scroll)
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    when (currentStep) {
                        OnboardingFlowRules.STEP_WELCOME -> WelcomeStep(
                            palette = palette,
                            selectedLanguage = selectedLanguage,
                            motionCanMove = motion.canMove,
                            onSelectLanguage = { langId ->
                                selectedLanguage = langId
                                haptics.tick()
                                UiPrefs.saveAppLanguage(langId)
                                onSelectLanguage?.invoke(langId)
                            },
                        )

                        OnboardingFlowRules.STEP_LEGAL -> LegalStep(
                            palette = palette,
                            accepted = consent,
                            replayMode = replayMode,
                            onToggleAccept = { next ->
                                setConsent(next)
                                haptics.commit()
                            },
                            onOpenFullTerms = onOpenFullTerms,
                            onOpenFullPrivacy = onOpenFullPrivacy,
                        )

                        OnboardingFlowRules.STEP_HARDWARE -> HardwareCheckStep(
                            report = report,
                            palette = palette,
                            selectedMode = selectedMode,
                            selectedQuality = selectedQuality,
                            scrollSpringEnabled = scrollSpringEnabled,
                            presetAppliedNotice = presetAppliedNotice,
                            scanNonce = scanNonce,
                            motionCanMove = motion.canMove,
                            onRescan = {
                                haptics.tick()
                                scanNonce++
                            },
                            onSelectTier = { mode, quality ->
                                selectedMode = mode
                                selectedQuality = quality
                                presetAppliedNotice = false
                                UiPrefs.applyRecommendedGlass(mode, quality)
                                onApplyGlassPreset?.invoke(mode, quality)
                                haptics.commit()
                            },
                            onToggleScrollSpring = { enabled ->
                                scrollSpringEnabled = enabled
                                UiPrefs.saveScrollSpringEnabled(enabled)
                                onToggleScrollSpring?.invoke(enabled)
                                if (enabled) haptics.commit() else haptics.tick()
                            },
                            onApplyRecommended = {
                                selectedMode = report.recommendedGlassMode
                                selectedQuality = if (report.recommendedGlassMode == "off") "off" else report.recommendedGlassQuality
                                presetAppliedNotice = true
                                UiPrefs.applyRecommendedGlass(selectedMode, selectedQuality)
                                onApplyGlassPreset?.invoke(selectedMode, selectedQuality)
                                haptics.success()
                            },
                            onRowTick = { haptics.tick() },
                            onScanComplete = { haptics.success() },
                        )

                        OnboardingFlowRules.STEP_ACCOUNTS -> AccountsHubStep(
                            palette = palette,
                            connectedTargets = connectedTargets,
                            busyTarget = busyTarget,
                            statusNote = accountStatusNote,
                            showDemoCard = !replayMode,
                            onOpenAccount = { target ->
                                haptics.commit()
                                onOpenAccountSetup?.invoke(target)
                            },
                            onEnterDemo = {
                                haptics.commit()
                                onEnterDemo()
                            },
                        )

                        else -> ReadyStep(
                            palette = palette,
                            report = report,
                            selectedLanguage = selectedLanguage,
                            selectedMode = selectedMode,
                            selectedQuality = selectedQuality,
                            scrollSpringEnabled = scrollSpringEnabled,
                            motionCanMove = motion.canMove,
                            onArrived = { haptics.success() },
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // ── Bottom Navigation Bar ───────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step > OnboardingFlowRules.STEP_WELCOME) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .pressScaleFeedback()
                            .background(palette.cardBg)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    haptics.tick()
                                    setStep(OnboardingFlowRules.prevStep(step))
                                },
                            )
                            .padding(vertical = 15.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "上一步",
                            fontSize = Type.body,
                            fontWeight = FontWeight.Medium,
                            color = palette.title,
                        )
                    }
                }

                val primaryLabel = when {
                    step == OnboardingFlowRules.STEP_READY && replayMode -> "返回关于页"
                    step == OnboardingFlowRules.STEP_READY && isMainAccountLoggedIn -> "开始使用柒合院"
                    step == OnboardingFlowRules.STEP_READY -> "进入登录"
                    step == OnboardingFlowRules.STEP_LEGAL && !canContinue -> "请先阅读并同意"
                    step == OnboardingFlowRules.STEP_HARDWARE -> "应用档位并继续"
                    else -> "继续"
                }

                WanzaiButton(
                    onClick = {
                        if (!canContinue) {
                            haptics.failure()
                            return@WanzaiButton
                        }
                        when (step) {
                            OnboardingFlowRules.STEP_HARDWARE -> {
                                UiPrefs.applyRecommendedGlass(selectedMode, selectedQuality)
                                onApplyGlassPreset?.invoke(selectedMode, selectedQuality)
                                haptics.commit()
                                setStep(OnboardingFlowRules.nextStep(step))
                            }
                            OnboardingFlowRules.STEP_READY -> {
                                haptics.success()
                                if (replayMode) (onReplayClose ?: onFinishToLogin)() else onFinishToLogin()
                            }
                            else -> {
                                haptics.tick()
                                setStep(OnboardingFlowRules.nextStep(step))
                            }
                        }
                    },
                    prominent = canContinue,
                    modifier = Modifier
                        .weight(if (step > 0) 1.75f else 1f)
                        .semantics {
                            contentDescription = if (!canContinue) {
                                "Continue disabled until consent"
                            } else {
                                primaryLabel
                            }
                        },
                ) {
                    Text(
                        text = primaryLabel,
                        fontSize = Type.body,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeStep(
    palette: OnboardingPalette,
    selectedLanguage: String,
    motionCanMove: Boolean,
    onSelectLanguage: (String) -> Unit,
) {
    val context = LocalContext.current
    val brandBitmap by produceState<ImageBitmap?>(null, context) {
        value = withContext(Dispatchers.IO) {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_brand, opts)?.asImageBitmap()
        }
    }

    var breathe by remember { mutableStateOf(1f) }
    LaunchedEffect(motionCanMove) {
        if (!motionCanMove) {
            breathe = 1f
            return@LaunchedEffect
        }
        val startNs = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val sec = (now - startNs) / 1_000_000_000.0
                breathe = (1.0 + 0.04 * kotlin.math.sin(sec * 2.4)).toFloat()
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(124.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accent.copy(alpha = 0.22f), Color.Transparent),
                    ),
                    radius = (size.minDimension * 0.5f) * breathe,
                )
            }
            val bmp = brandBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = AppI18n.s(R.string.app_name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(102.dp),
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "认识柒合院",
            fontSize = Type.displayTitle,
            fontWeight = FontWeight.Bold,
            color = palette.title,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "浙大城市学院非官方校园聚合客户端 · 原生流畅与液态玻璃美学",
            fontSize = Type.bodyEmphasis,
            lineHeight = Type.bodyEmphasis * 1.45f,
            color = palette.muted,
        )
    }

    OnboardingCard(palette) {
        FeatureHighlightRow(palette, MarkIcon.Schedule, "课表、待办与课堂签到", "首屏一眼看清下节课与作业截止，支持快捷直达。")
        FeatureHighlightRow(palette, MarkIcon.App, "多校园系统统一聚合", "统一认证、学在城院、教务、cjh52 与数智体育收进同一套交互。")
        FeatureHighlightRow(palette, MarkIcon.Appearance, "硬件自适应液态玻璃", "依据设备芯片与系统能力推荐合适档位，兼顾通透与丝滑。")
    }

    OnboardingCard(palette) {
        Text(
            text = "界面语言",
            fontSize = Type.body,
            fontWeight = FontWeight.SemiBold,
            color = palette.title,
        )
        Text(
            text = "可随时在「设置 → 语言」中重新切换。",
            fontSize = Type.summary,
            color = palette.muted,
        )
        val choices = listOf(
            "跟随系统" to "system",
            "简体中文" to "zh-CN",
            "繁體中文" to "zh-TW",
            "English" to "en",
            "日本語" to "ja",
            "한국어" to "ko",
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            choices.forEach { (label, id) ->
                val active = selectedLanguage == id
                val chipBg by animateColorAsState(
                    targetValue = if (active) palette.accent else palette.accentSoft,
                    animationSpec = tween(180),
                    label = "langBg",
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .pressScaleFeedback()
                        .background(chipBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectLanguage(id) },
                        )
                        .padding(horizontal = 13.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = label,
                        fontSize = Type.secondary,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (active) Color.White else palette.title,
                    )
                }
            }
        }
    }
}

@Composable
private fun LegalStep(
    palette: OnboardingPalette,
    accepted: Boolean,
    replayMode: Boolean,
    onToggleAccept: (Boolean) -> Unit,
    onOpenFullTerms: (() -> Unit)?,
    onOpenFullPrivacy: (() -> Unit)?,
) {
    Text(
        text = "用户协议与隐私政策",
        fontSize = Type.homeDateCompact,
        fontWeight = FontWeight.Bold,
        color = palette.title,
    )
    Text(
        text = "正式使用前，请确认你已了解本应用的非官方性质、本地加密存储方式与数据直连边界。",
        fontSize = Type.bodyEmphasis,
        lineHeight = Type.bodyEmphasis * 1.45f,
        color = palette.muted,
    )

    OnboardingCard(palette) {
        LegalSummaryBullet(palette, "1. 非官方客户端与免责声明", "柒合院为独立开发者（TvTjiesen）维护的非官方校园聚合工具，与浙大城市学院官方无隶属关系。所有业务数据与服务可用性均以学校官方系统为准。")
        LegalSummaryBullet(palette, "2. 凭据仅存本机安全加密区", "登录凭据与会话令牌仅在你的设备本地经 Android Keystore 加密保存，绝不会上传至开发者或任何第三方服务器。")
        LegalSummaryBullet(palette, "3. 仅直连校园官方域名", "业务网络请求仅直连 *.hzcu.edu.cn 等官方站点，不内置广告 SDK，不采集任何行为统计或遥测信息。")
        LegalSummaryBullet(palette, "4. 完整条款随时可查", "协议与隐私全文均内置于客户端本地，断网也可在「设置 → 关于柒合院」中完整查阅。")

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LinkPill(
                palette = palette,
                label = AppI18n.s(R.string.i18n_onboard_0004),
                modifier = Modifier.weight(1f),
                onClick = { onOpenFullTerms?.invoke() },
            )
            LinkPill(
                palette = palette,
                label = AppI18n.s(R.string.i18n_onboard_0005),
                modifier = Modifier.weight(1f),
                onClick = { onOpenFullPrivacy?.invoke() },
            )
        }
    }

    val boxBg by animateColorAsState(
        targetValue = if (accepted) palette.accentSoft else palette.cardBg,
        animationSpec = tween(200),
        label = "consentCardBg",
    )
    val boxBorder by animateColorAsState(
        targetValue = if (accepted) palette.accent else palette.cardBorder,
        animationSpec = tween(200),
        label = "consentCardBorder",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .pressScaleFeedback()
            .background(boxBg)
            .border(1.2.dp, boxBorder, RoundedCornerShape(18.dp))
            .clickable(
                enabled = !replayMode,
                role = Role.Checkbox,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onToggleAccept(!accepted) },
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AnimatedCheckBadge(checked = accepted, accent = palette.accent, border = palette.muted)
        Column(Modifier.weight(1f)) {
            Text(
                text = if (replayMode) "已同意《用户协议》与《隐私政策》" else "我已完整阅读并同意《用户协议与免责声明》及《隐私政策》",
                fontSize = Type.bodyEmphasis,
                fontWeight = FontWeight.SemiBold,
                color = palette.title,
            )
            if (replayMode) {
                Text(
                    text = "当前为重温模式，不会重置你的登录态或设置。",
                    fontSize = Type.summary,
                    color = palette.muted,
                )
            }
        }
    }
}

@Composable
private fun HardwareCheckStep(
    report: DeviceHardwareReport,
    palette: OnboardingPalette,
    selectedMode: String,
    selectedQuality: String,
    scrollSpringEnabled: Boolean,
    presetAppliedNotice: Boolean,
    scanNonce: Int,
    motionCanMove: Boolean,
    onRescan: () -> Unit,
    onSelectTier: (mode: String, quality: String) -> Unit,
    onToggleScrollSpring: (Boolean) -> Unit,
    onApplyRecommended: () -> Unit,
    onRowTick: () -> Unit,
    onScanComplete: () -> Unit,
) {
    // Staged detection ritual: 0=scanning -> 1=model -> 2=android -> 3=soc -> 4=ram -> 5=recommendation unlocked
    var revealPhase by remember(scanNonce) { mutableIntStateOf(if (motionCanMove) 0 else 5) }

    LaunchedEffect(scanNonce, motionCanMove) {
        if (!motionCanMove) {
            revealPhase = 5
            return@LaunchedEffect
        }
        revealPhase = 0
        delay(170)
        revealPhase = 1
        onRowTick()
        delay(150)
        revealPhase = 2
        onRowTick()
        delay(150)
        revealPhase = 3
        onRowTick()
        delay(150)
        revealPhase = 4
        onRowTick()
        delay(220)
        revealPhase = 5
        onScanComplete()
    }

    var scanSweep by remember { mutableStateOf(0f) }
    LaunchedEffect(motionCanMove, revealPhase < 5) {
        if (!motionCanMove || revealPhase >= 5) {
            scanSweep = 0f
            return@LaunchedEffect
        }
        val startNs = withFrameNanos { it }
        while (revealPhase < 5) {
            withFrameNanos { now ->
                val sec = (now - startNs) / 1_000_000_000.0
                scanSweep = ((sec * 360.0) % 360.0).toFloat()
            }
        }
    }

    val coreColor = when {
        revealPhase < 5 -> palette.accent
        report.isFlagship8EliteOrAbove -> palette.flagshipGold
        else -> palette.accent
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "系统与硬件检测",
                fontSize = Type.homeDateCompact,
                fontWeight = FontWeight.Bold,
                color = palette.title,
            )
            Text(
                text = if (revealPhase < 5) "正在读取机型、系统版本与处理器规格…" else "检测完成 · 已为你匹配最佳液态玻璃档位",
                fontSize = Type.secondary,
                color = palette.muted,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .pressScaleFeedback()
                .background(palette.accentSoft)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onRescan,
                )
                .padding(horizontal = 11.dp, vertical = 6.dp),
        ) {
            Text(
                text = "重新检测",
                fontSize = Type.summary,
                fontWeight = FontWeight.Medium,
                color = palette.accent,
            )
        }
    }

    // ── Animated Hardware Scanner Hero Card ─────────────────────────────────
    OnboardingCard(palette) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(color = coreColor.copy(alpha = 0.16f), style = stroke)
                    if (revealPhase < 5) {
                        drawArc(
                            color = coreColor,
                            startAngle = scanSweep,
                            sweepAngle = 110f,
                            useCenter = false,
                            style = stroke,
                        )
                    } else {
                        drawCircle(color = coreColor.copy(alpha = 0.22f))
                        drawCircle(color = coreColor, style = stroke)
                    }
                }
                Text(
                    text = when {
                        revealPhase < 5 -> "…"
                        report.isFlagship8EliteOrAbove -> "8E+"
                        else -> "OK"
                    },
                    fontSize = Type.body,
                    fontWeight = FontWeight.Bold,
                    color = coreColor,
                )
            }

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (revealPhase < 5) "实时硬件画像扫描中" else report.displayDeviceName.ifBlank { "当前 Android 设备" },
                    fontSize = Type.rowTitle,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.title,
                )
                Text(
                    text = when {
                        revealPhase < 5 -> "评估 Shader 折射与 120Hz 渲染余量"
                        report.isFlagship8EliteOrAbove -> "旗舰处理器已验证，支持满血液态玻璃折射"
                        else -> report.reason
                    },
                    fontSize = Type.secondary,
                    color = if (revealPhase >= 5 && report.isFlagship8EliteOrAbove) palette.flagshipGold else palette.muted,
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        val ramGb = if (report.totalRamMb > 0) {
            String.format(java.util.Locale.US, "%.1f GB", report.totalRamMb / 1024f)
        } else {
            "未知"
        }
        val socLabel = report.displaySocName.ifBlank { "未公开型号（按系统/内存估算）" }

        HardwareSpecRow(
            visible = revealPhase >= 1,
            motionCanMove = motionCanMove,
            palette = palette,
            label = AppI18n.s(R.string.i18n_onboard_0006),
            value = report.displayDeviceName.ifBlank { "未知型号" },
        )
        HardwareSpecRow(
            visible = revealPhase >= 2,
            motionCanMove = motionCanMove,
            palette = palette,
            label = AppI18n.s(R.string.i18n_onboard_0007),
            value = "Android ${report.androidRelease.ifBlank { "?" }} · API ${report.sdkInt}",
        )
        HardwareSpecRow(
            visible = revealPhase >= 3,
            motionCanMove = motionCanMove,
            palette = palette,
            label = AppI18n.s(R.string.i18n_onboard_0008),
            value = socLabel,
            badge = if (report.isFlagship8EliteOrAbove) "8E+ 旗舰" else null,
            badgeColor = palette.flagshipGold,
        )
        HardwareSpecRow(
            visible = revealPhase >= 4,
            motionCanMove = motionCanMove,
            palette = palette,
            label = AppI18n.s(R.string.i18n_onboard_0009),
            value = ramGb,
        )
    }

    // ── Recommendation Crescendo Banner ─────────────────────────────────────
    AnimatedVisibility(
        visible = revealPhase >= 5,
        enter = if (motionCanMove) {
            fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.94f, animationSpec = spring(Motion.OVERLAY_IN_DAMPING, Motion.OVERLAY_IN_STIFFNESS))
        } else {
            fadeIn(tween(Motion.FAST_MS))
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val isFlagship = report.isFlagship8EliteOrAbove
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (isFlagship) palette.flagshipBg else palette.accentSoft)
                    .border(
                        width = 1.2.dp,
                        color = if (isFlagship) palette.flagshipGold.copy(alpha = 0.45f) else palette.accent.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(20.dp),
                    )
                    .padding(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isFlagship) {
                            "推荐开启：液态玻璃 · 最高档（Max）"
                        } else {
                            "推荐档位：${glassLabel(report.recommendedGlassMode)} · ${qualityLabel(report.recommendedGlassQuality)}"
                        },
                        fontSize = Type.body,
                        fontWeight = FontWeight.Bold,
                        color = if (isFlagship) palette.flagshipGold else palette.accent,
                    )
                    Text(
                        text = if (isFlagship) {
                            "检测到 ${report.displaySocName} 旗舰处理器，默认从最低档起步；推荐一键开启实时着色器折射液态玻璃与最高渲染画质，也可在下方手动拖动调节。"
                        } else {
                            "${report.reason}。默认从最低档起步，你可以一键采用推荐或手动拖动调节，稍后随时可在「设置 → 外观」调整。"
                        },
                        fontSize = Type.secondary,
                        lineHeight = Type.secondary * 1.45f,
                        color = palette.body,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .pressScaleFeedback()
                                .background(if (isFlagship) palette.flagshipGold else palette.accent)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onApplyRecommended,
                                )
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = if (presetAppliedNotice) "已应用推荐档位 ✓" else "一键采用推荐档位",
                                fontSize = Type.secondary,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // Glass mode selector and shared intensity control.
            OnboardingCard(palette) {
                Text(
                    text = "玻璃显示模式",
                    fontSize = Type.bodyEmphasis,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.title,
                )
                val modes = listOf("liquid" to "液态玻璃", "frost" to "磨砂柔光", "off" to "关闭玻璃")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    modes.forEach { (mode, label) ->
                        val active = selectedMode == mode
                        Box(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(999.dp))
                                .background(if (active) palette.accent else palette.accentSoft)
                                .clickable {
                                    onSelectTier(mode, onboardingQualityForMode(mode))
                                }
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, fontSize = Type.summary, fontWeight = FontWeight.SemiBold,
                                color = if (active) Color.White else palette.title)
                        }
                    }
                }
                LiquidGlassIntensityControl(
                    selectedKey = selectedQuality,
                    reduceTransparency = false,
                    enabled = true,
                    onSelect = { quality ->
                        onSelectTier(onboardingModeForQuality(quality.key), quality.key)
                    },
                )
            }

            // Global elastic scroll stretch animation showcase & toggle
            ScrollSpringShowcaseCard(
                palette = palette,
                enabled = scrollSpringEnabled,
                motionCanMove = motionCanMove,
                onToggle = onToggleScrollSpring,
                onPulseTick = onRowTick,
            )
        }
    }
}

@Composable
private fun ScrollSpringShowcaseCard(
    palette: OnboardingPalette,
    enabled: Boolean,
    motionCanMove: Boolean,
    onToggle: (Boolean) -> Unit,
    onPulseTick: () -> Unit,
) {
    val elasticMix by animateFloatAsState(
        targetValue = if (enabled) 1f else 0f,
        animationSpec = if (motionCanMove) {
            spring(Motion.FEEDBACK_DAMPING, Motion.FEEDBACK_STIFFNESS)
        } else {
            tween(Motion.FAST_MS)
        },
        label = "scrollSpringElasticMix",
    )
    var impulseNonce by remember { mutableIntStateOf(0) }
    var phaseRad by remember { mutableStateOf(0f) }
    var springVelocity by remember { mutableStateOf(0f) }
    var impulseBoost by remember { mutableStateOf(0f) }

    LaunchedEffect(motionCanMove, impulseNonce) {
        if (!motionCanMove) {
            phaseRad = 0f
            springVelocity = 0f
            impulseBoost = 0f
            return@LaunchedEffect
        }
        val startNs = withFrameNanos { it }
        var lastNs = startNs
        var boost = if (impulseNonce > 0) 1f else 0f
        while (true) {
            withFrameNanos { now ->
                val dt = ((now - lastNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.032f)
                lastNs = now
                val elapsed = ((now - startNs) / 1_000_000_000.0).toFloat()
                // Smooth 3.2s organic glide cadence (pause gently at peaks like a human thumb)
                val omega = (2.0 * kotlin.math.PI / 3.2).toFloat()
                val rawPhase = elapsed * omega
                phaseRad = rawPhase
                // Derivative of sin(t) + 0.18*sin(2t) gives smooth acceleration/deceleration profile
                val waveVel = kotlin.math.cos(rawPhase) + 0.36f * kotlin.math.cos(2f * rawPhase)
                boost = (boost * kotlin.math.exp(-4.2f * dt)).let { if (it < 0.004f) 0f else it }
                impulseBoost = boost
                springVelocity = waveVel + boost * 1.45f
            }
        }
    }

    val previewItems = remember {
        listOf(
            Triple("高等数学 · 教三 204", "08:00 – 09:35 · 正在进行", SettingBadgeColors.appearance),
            Triple("数据结构实验报告", "今日 23:59 截止 · 学在城院", SettingBadgeColors.timetable),
            Triple("课堂签到提醒", "实时响应 · 一键扫码直达", SettingBadgeColors.reminders),
            Triple("数智体育阳光长跑", "本周已完成 3/4 次目标", SettingBadgeColors.periods),
        )
    }

    OnboardingCard(palette) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = AppI18n.s(R.string.i18n_main_0057),
                    fontSize = Type.bodyEmphasis,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.title,
                )
                Text(
                    text = "列表滑动时的物理弹簧惯性拖尾与回弹手感，可随时在设置中开关。",
                    fontSize = Type.summary,
                    lineHeight = Type.summary * 1.4f,
                    color = palette.muted,
                )
            }
            PillSwitch(
                checked = enabled,
                label = AppI18n.s(R.string.i18n_main_0057),
                onToggle = { onToggle(!enabled) },
            )
        }

        val stageShape = RoundedCornerShape(18.dp)
        val stageBg by animateColorAsState(
            targetValue = if (enabled) palette.accentSoft.copy(alpha = 0.55f) else palette.cardBg,
            animationSpec = tween(220),
            label = "scrollStageBg",
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(194.dp)
                .clip(stageShape)
                .background(stageBg)
                .border(
                    width = 1.dp,
                    color = if (enabled) palette.accent.copy(alpha = 0.28f) else palette.cardBorder,
                    shape = stageShape,
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        onPulseTick()
                        impulseNonce++
                    },
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            // Subtle top status pill inside preview stage
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (enabled) palette.accent else palette.muted.copy(alpha = 0.45f)),
                    )
                    Text(
                        text = if (enabled) "弹簧阻尼拖尾已开启" else "标准刚性滚动",
                        fontSize = Type.caption,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) palette.accent else palette.muted,
                    )
                }
                Text(
                    text = if (motionCanMove) "轻触试滑体验" else "已遵循减弱动效",
                    fontSize = Type.caption,
                    color = palette.muted,
                )
            }

            // Cascading 4-card list preview driven by real spring-lag weight distribution
            // (reads animation state inside graphicsLayer only -> zero per-frame recomposition)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(top = 24.dp, end = 18.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                previewItems.forEachIndexed { index, (itemTitle, itemSub, gradient) ->
                    val weight = 0.18f + 0.82f * (index / 3f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                val baseShiftPx = if (motionCanMove) {
                                    (kotlin.math.sin(phaseRad) + 0.18f * kotlin.math.sin(2f * phaseRad)) * 13f
                                } else 0f
                                val lagBasePx = if (motionCanMove) (springVelocity * 11.5f * elasticMix) else 0f
                                val stretchAmt = (kotlin.math.abs(lagBasePx) * 0.0024f * (0.5f + 0.5f * weight)).coerceIn(0f, 0.045f)
                                translationY = baseShiftPx + lagBasePx * weight
                                scaleY = 1f + stretchAmt
                                scaleX = 1f - stretchAmt * 0.35f
                            }
                            .clip(RoundedCornerShape(11.dp))
                            .background(palette.cardBg.copy(alpha = 0.96f))
                            .border(0.75.dp, palette.cardBorder.copy(alpha = 0.7f), RoundedCornerShape(11.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Box(
                            Modifier
                                .size(width = 4.dp, height = 20.dp)
                                .clip(CircleShape)
                                .background(Brush.verticalGradient(listOf(gradient.first, gradient.second))),
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = itemTitle,
                                fontSize = Type.caption,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.title,
                                maxLines = 1,
                            )
                            Text(
                                text = itemSub,
                                fontSize = Type.caption,
                                color = palette.muted,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Sleek virtual finger-glide track on right edge
            Canvas(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = 24.dp, end = 2.dp)
                    .width(10.dp)
                    .height(132.dp),
            ) {
                val trackX = size.width / 2f
                drawLine(
                    color = palette.muted.copy(alpha = 0.18f),
                    start = Offset(trackX, 10.dp.toPx()),
                    end = Offset(trackX, size.height - 10.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                val baseShiftPx = if (motionCanMove) {
                    (kotlin.math.sin(phaseRad) + 0.18f * kotlin.math.sin(2f * phaseRad)) * 13f
                } else 0f
                val normY = 0.5f + (baseShiftPx / 28f).coerceIn(-0.42f, 0.42f)
                val dotY = size.height * normY
                val orbColor = if (enabled) palette.accent else palette.muted
                if (enabled && motionCanMove) {
                    drawCircle(
                        color = orbColor.copy(alpha = 0.22f + impulseBoost * 0.25f),
                        radius = (7.dp.toPx() + impulseBoost * 3.dp.toPx()),
                        center = Offset(trackX, dotY),
                    )
                }
                drawCircle(
                    color = orbColor,
                    radius = 3.6.dp.toPx(),
                    center = Offset(trackX, dotY),
                )
            }
        }
    }
}

@Composable
private fun AccountsHubStep(
    palette: OnboardingPalette,
    connectedTargets: Set<OnboardingAccountTarget>,
    busyTarget: OnboardingAccountTarget?,
    statusNote: String?,
    showDemoCard: Boolean,
    onOpenAccount: (OnboardingAccountTarget) -> Unit,
    onEnterDemo: () -> Unit,
) {
    Text(
        text = "接入校园服务",
        fontSize = Type.homeDateCompact,
        fontWeight = FontWeight.Bold,
        color = palette.title,
    )
    Text(
        text = "登录任一服务后都会回到本页继续配置，无需中途跳出；也可以直接点底部「继续」跳过，随时在「设置 → 账号」中补登。",
        fontSize = Type.bodyEmphasis,
        lineHeight = Type.bodyEmphasis * 1.45f,
        color = palette.muted,
    )

    if (!statusNote.isNullOrBlank()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.accentSoft)
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            Text(
                text = statusNote,
                fontSize = Type.summary,
                color = palette.accent,
                fontWeight = FontWeight.Medium,
            )
        }
    }

    val services = listOf(
        Triple(OnboardingAccountTarget.UNIFIED_CAS, "统一身份认证（CAS 门户）", "主账号总入口，打通门户待办、通知与单点登录。"),
        Triple(OnboardingAccountTarget.TRONCLASS, "学在城院（TronClass）", "实时查看课程作业、课件资料与课堂扫码签到。"),
        Triple(OnboardingAccountTarget.JW, "教务系统（ZFSoft）", "同步完整学期课表、考试安排与成绩查询。"),
        Triple(OnboardingAccountTarget.CJH52, "cjh52 学生服务", "聚合校园通知、爱讲座、班级与第二课堂成长记录，在本页直接完成同步登录。"),
        Triple(OnboardingAccountTarget.SZTY, "数智体育（SZTY）", "只读查看体测成绩、校园跑与体育课签到（需粘贴官方 App 的 SPORT_API_ token 与 userId，可跳过）。"),
    )

    services.forEach { (target, title, desc) ->
        val isSzty = target == OnboardingAccountTarget.SZTY
        val isConnected = target in connectedTargets
        val isBusy = busyTarget == target
        OnboardingCard(palette) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .pressScaleFeedback(enabled = !isBusy)
                    .clickable(
                        enabled = !isBusy,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onOpenAccount(target) },
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = title,
                        fontSize = Type.body,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.title,
                    )
                    Text(
                        text = desc,
                        fontSize = Type.summary,
                        lineHeight = Type.summary * 1.45f,
                        color = palette.muted,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isConnected) palette.accent else palette.accentSoft)
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = when {
                            isBusy -> "同步中…"
                            isConnected -> "已登录 ✓"
                            else -> "去登录"
                        },
                        fontSize = Type.summary,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isConnected) Color.White else palette.accent,
                    )
                }
            }

            if (isSzty) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.warnBg)
                        .border(1.dp, palette.warnAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = "⚠ 单端互斥提醒：${OnboardingFlowRules.SZTY_COEXISTENCE_WARNING}",
                        fontSize = Type.summary,
                        lineHeight = Type.summary * 1.5f,
                        fontWeight = FontWeight.Medium,
                        color = palette.warnAccent,
                    )
                }
            }
        }
    }

    if (showDemoCard) {
        OnboardingCard(palette) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .pressScaleFeedback()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onEnterDemo,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = AppI18n.s(R.string.i18n_auth_0014),
                        fontSize = Type.body,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent,
                    )
                    Text(
                        text = AppI18n.s(R.string.i18n_auth_0016),
                        fontSize = Type.summary,
                        lineHeight = Type.summary * 1.45f,
                        color = palette.muted,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accentSoft)
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = AppI18n.s(R.string.i18n_auth_0015),
                        fontSize = Type.summary,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadyStep(
    palette: OnboardingPalette,
    report: DeviceHardwareReport,
    selectedLanguage: String,
    selectedMode: String,
    selectedQuality: String,
    scrollSpringEnabled: Boolean,
    motionCanMove: Boolean,
    onArrived: () -> Unit,
) {
    val badgeScale = remember { Animatable(if (motionCanMove) 0.92f else 1f) }
    LaunchedEffect(Unit) {
        onArrived()
        if (motionCanMove) {
            badgeScale.animateTo(1f, spring(Motion.OVERLAY_IN_DAMPING, Motion.OVERLAY_IN_STIFFNESS))
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .graphicsLayer {
                    scaleX = badgeScale.value
                    scaleY = badgeScale.value
                }
                .clip(CircleShape)
                .background(palette.accentSoft)
                .border(2.dp, palette.accent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "✓",
                fontSize = Type.largeTitle,
                fontWeight = FontWeight.Bold,
                color = palette.accent,
            )
        }
        Text(
            text = "一切就绪",
            fontSize = Type.displayTitle,
            fontWeight = FontWeight.Bold,
            color = palette.title,
        )
        Text(
            text = "你的外观与偏好已保存，随时可在「设置」或「关于柒合院」中重新查看本引导。",
            fontSize = Type.bodyEmphasis,
            lineHeight = Type.bodyEmphasis * 1.45f,
            color = palette.muted,
        )
    }

    OnboardingCard(palette) {
        SummaryKeyValue(palette, "界面语言", languageDisplayName(selectedLanguage))
        SummaryKeyValue(palette, "液态玻璃档位", "${glassLabel(selectedMode)} · ${qualityLabel(selectedQuality)}")
        SummaryKeyValue(palette, "全局伸缩动画", if (scrollSpringEnabled) "已开启（物理弹簧拖尾）" else "已关闭（标准滚动）")
        SummaryKeyValue(
            palette,
            "硬件检测建议",
            if (report.socTierBadge().isNotBlank()) {
                "${glassLabel(report.recommendedGlassMode)}（${report.socTierBadge()}）"
            } else {
                glassLabel(report.recommendedGlassMode)
            },
        )
    }
}

@Composable
private fun OnboardingCard(
    palette: OnboardingPalette,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.cardBg)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
private fun FeatureHighlightRow(
    palette: OnboardingPalette,
    icon: MarkIcon,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            BodyMark(icon = icon, tint = palette.accent, size = 18.dp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, fontSize = Type.bodyEmphasis, fontWeight = FontWeight.SemiBold, color = palette.title)
            Text(text = subtitle, fontSize = Type.summary, lineHeight = Type.summary * 1.45f, color = palette.muted)
        }
    }
}

@Composable
private fun LegalSummaryBullet(palette: OnboardingPalette, title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(text = title, fontSize = Type.bodyEmphasis, fontWeight = FontWeight.SemiBold, color = palette.title)
        Text(text = body, fontSize = Type.summary, lineHeight = Type.summary * 1.5f, color = palette.body)
    }
}

@Composable
private fun LinkPill(
    palette: OnboardingPalette,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .pressScaleFeedback()
            .background(palette.accentSoft)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, fontSize = Type.summary, fontWeight = FontWeight.SemiBold, color = palette.accent)
        Icon(
            imageVector = MiuixIcons.ChevronForward,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(13.dp),
        )
    }
}

@Composable
private fun AnimatedCheckBadge(checked: Boolean, accent: Color, border: Color) {
    val bg by animateColorAsState(
        targetValue = if (checked) accent else Color.Transparent,
        animationSpec = tween(180),
        label = "checkBg",
    )
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.5.dp, if (checked) accent else border.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Text(text = "✓", fontSize = Type.secondary, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
private fun HardwareSpecRow(
    visible: Boolean,
    motionCanMove: Boolean,
    palette: OnboardingPalette,
    label: String,
    value: String,
    badge: String? = null,
    badgeColor: Color = palette.accent,
) {
    AnimatedVisibility(
        visible = visible,
        enter = if (motionCanMove) {
            fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                slideInVertically(
                    animationSpec = spring(Motion.OVERLAY_IN_DAMPING, Motion.OVERLAY_IN_STIFFNESS),
                    initialOffsetY = { it / 3 },
                )
        } else {
            fadeIn(tween(120))
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.accent.copy(alpha = 0.05f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, fontSize = Type.secondary, color = palette.muted)
            Spacer(Modifier.width(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (badge != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(badgeColor.copy(alpha = 0.16f))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(text = badge, fontSize = Type.caption, fontWeight = FontWeight.SemiBold, color = badgeColor)
                    }
                }
                Text(
                    text = value,
                    fontSize = Type.secondary,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.title,
                )
            }
        }
    }
}

@Composable
private fun SummaryKeyValue(palette: OnboardingPalette, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, fontSize = Type.secondary, color = palette.muted)
        Text(text = value, fontSize = Type.bodyEmphasis, fontWeight = FontWeight.SemiBold, color = palette.title)
    }
}

private fun DeviceHardwareReport.socTierBadge(): String = when (DeviceCapability.classifySoc(socModel)) {
    SocTier.FLAGSHIP_8E_PLUS -> "8E+ 旗舰"
    SocTier.FLAGSHIP_PREV -> "旗舰"
    SocTier.MID -> "中端"
    SocTier.ENTRY -> "轻量"
    SocTier.UNKNOWN -> ""
}

internal fun onboardingQualityForMode(mode: String): String = when (mode) {
    "liquid" -> "max"
    "frost" -> "low"
    else -> "off"
}

internal fun onboardingModeForQuality(qualityKey: String): String = when (qualityKey) {
    "off" -> "off"
    "low" -> "frost"
    else -> "liquid"
}

private fun glassLabel(mode: String): String = when (mode) {
    "liquid" -> "液态玻璃"
    "frost" -> "磨砂柔光"
    else -> "关闭玻璃"
}

private fun qualityLabel(quality: String): String = when (quality) {
    "max" -> "最高"
    "default" -> "均衡"
    else -> "流畅"
}

private fun languageDisplayName(id: String): String = when (id) {
    "zh-CN" -> "简体中文"
    "zh-TW" -> "繁體中文"
    "en" -> "English"
    "ja" -> "日本語"
    "ko" -> "한국어"
    else -> "跟随系统"
}
