package com.muyao.wanzaihyperos.ui.design.ai

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalAccessibilityManager
import kotlinx.coroutines.delay
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

internal enum class AiBallNoticeTone(val face: AiBallState) {
    Information(AiBallState.Curious),
    Success(AiBallState.Done),
    Warning(AiBallState.Error),
    ;

    val title: String
        get() = when (this) {
            Information -> AppI18n.s(R.string.i18n_design_0053)
            Success -> AppI18n.s(R.string.i18n_design_0054)
            Warning -> AppI18n.s(R.string.i18n_design_0055)
        }
}

internal class AiBallNotice(val text: String, val tone: AiBallNoticeTone)

/** Transient, latest-wins feedback, scoped to this app window. */
internal class AiBallNoticeState {
    var current by mutableStateOf<AiBallNotice?>(null)
        private set

    fun show(text: String, tone: AiBallNoticeTone = AiBallNoticeTone.Information) {
        if (text.isNotBlank()) current = AiBallNotice(text, tone)
    }

    fun clear() { current = null }

    fun expire(notice: AiBallNotice) {
        if (current === notice) clear()
    }
}

/** Only owns lifetime; the page's original ball renders the shared feedback inline. */
@Composable
internal fun AiBallNoticeHost(state: AiBallNoticeState) {
    val notice = state.current ?: return
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(notice, accessibility) {
        val duration = if (notice.text.length > 28) 5400L else 3600L
        delay(accessibility?.calculateRecommendedTimeoutMillis(duration, containsIcons = true, containsText = true) ?: duration)
        state.expire(notice)
    }
}
