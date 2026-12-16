package com.muyao.wanzaihyperos.ui.main

import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.nav.MORPH_CLOSE_DAMPING
import com.muyao.wanzaihyperos.nav.MORPH_CLOSE_STIFFNESS
import com.muyao.wanzaihyperos.nav.MORPH_OPEN_DAMPING
import com.muyao.wanzaihyperos.nav.MORPH_OPEN_STIFFNESS
import com.muyao.wanzaihyperos.ui.design.containerBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal class SettingsHeroProgressState(
    val progress: () -> Float,
) {
    var closing by mutableStateOf(false)
}

internal val LocalSettingsHeroProgress = staticCompositionLocalOf<SettingsHeroProgressState?> { null }

/** The content stays mounted until its one entry/back/exit presentation reaches zero. */
@Composable
internal fun SettingsMotionPage(
    enabled: Boolean = true,
    useHeroContainer: Boolean = false,
    onClosed: () -> Unit,
    content: @Composable (close: () -> Unit, settled: Boolean) -> Unit,
) {
    var closing by remember { mutableStateOf(false) }
    var gestureClosing by remember { mutableStateOf(false) }
    var settled by remember { mutableStateOf(false) }
    val motion = com.muyao.wanzaihyperos.ui.design.rememberMotion()
    val heroActive = useHeroContainer && motion.canMove
    val openSpec = remember(heroActive) {
        if (heroActive) spring<Float>(dampingRatio = MORPH_OPEN_DAMPING, stiffness = MORPH_OPEN_STIFFNESS) else null
    }
    val closeSpec = remember(heroActive) {
        if (heroActive) spring<Float>(dampingRatio = MORPH_CLOSE_DAMPING, stiffness = MORPH_CLOSE_STIFFNESS) else null
    }
    val progress = rememberSecondaryScene(
        expanded = !closing,
        enabled = enabled,
        predictive = UiPrefs.themeCustomization.predictiveBack,
        onClose = { closing = true },
        onClosed = onClosed,
        onGestureStart = { gestureClosing = true },
        openSpec = openSpec,
        closeSpec = closeSpec,
    )
    val heroState = remember(progress) { SettingsHeroProgressState { progress.value } }
    heroState.closing = closing || gestureClosing
    LaunchedEffect(progress.value, progress.isRunning, closing) {
        if (!closing && !progress.isRunning && progress.value >= 0.999f) {
            settled = true
            gestureClosing = false
        }
    }
    val isDark = MiuixTheme.colorScheme.background.luminance() < .5f
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().clickable(
            interactionSource = remember { MutableInteractionSource() }, indication = null,
        ) { })
        val containerModifier = if (heroActive) {
            Modifier.fillMaxSize()
        } else {
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = progress.value.coerceIn(0f, 1f)
                    translationX = if (motion.canMove) kotlin.math.round(size.width * (1f - p)) else 0f
                    alpha = if (motion.canMove) 1f else p
                }
                .containerBackground(isDark)
        }
        Box(containerModifier) {
            CompositionLocalProvider(
                LocalSettingsHeroProgress provides (if (heroActive) heroState else null),
            ) {
                content({ closing = true }, settled)
            }
        }
    }
}
