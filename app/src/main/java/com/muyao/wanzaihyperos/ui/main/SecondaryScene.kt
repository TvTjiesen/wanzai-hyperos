package com.muyao.wanzaihyperos.ui.main

import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.ui.design.containerBackground
import com.muyao.wanzaihyperos.ui.design.rememberLocalReveal

/**
 * Shared owner for all shell-level secondary pages.
 *
 * Search and NavDisplay routes keep their own transport for now; settings overlays
 * all come through this owner so entry, predictive-back, cancellation and close
 * completion use one protocol before ordinary routes migrate in phase two.
 */
@Composable
internal fun rememberSecondaryScene(
    expanded: Boolean,
    enabled: Boolean,
    predictive: Boolean = UiPrefs.themeCustomization.predictiveBack,
    onClose: () -> Unit,
    onClosed: suspend () -> Unit,
    onGestureStart: (Int) -> Unit = {},
    openSpec: AnimationSpec<Float>? = null,
    closeSpec: AnimationSpec<Float>? = null,
    progress: Animatable<Float, AnimationVector1D> = remember { Animatable(0f) },
): Animatable<Float, AnimationVector1D> = rememberLocalReveal(
    expanded = expanded,
    enabled = enabled,
    predictive = predictive,
    onClose = onClose,
    onClosed = onClosed,
    onGestureStart = onGestureStart,
    openSpec = openSpec,
    closeSpec = closeSpec,
    progress = progress,
)
