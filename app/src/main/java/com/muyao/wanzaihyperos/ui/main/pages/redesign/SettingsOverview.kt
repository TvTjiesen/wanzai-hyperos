package com.muyao.wanzaihyperos.ui.main.pages.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import com.muyao.wanzaihyperos.ui.design.SettingGlyph
import com.muyao.wanzaihyperos.ui.design.SettingIcon
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.liquid.PageChromePilot
import com.muyao.wanzaihyperos.ui.design.liquid.statusBarTopPadding
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.glasmioGroupedListSeparator
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

fun LazyListScope.settingsTitleItem(pilot: PageChromePilot) {
    item(key = "large_title") {
        Column(
            Modifier.fillMaxWidth()
                .onSizeChanged { if (it.height > 0) pilot.titleHeightPx = it.height.toFloat() }
                .padding(top = statusBarTopPadding() + 18.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(end = 60.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    AppI18n.s(R.string.i18n_main_0001),
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = IosTypography.largeTitle.copy(fontWeight = FontWeight.Bold),
                    color = GlasmioTheme.colors.content,
                )
            }
        }
    }
}

@Composable
fun SettingsConnectionCard(
    configuration: com.muyao.wanzaihyperos.data.account.AccountConfigurationSummary,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
) {
    val colors = GlasmioTheme.colors
    val density = LocalDensity.current
    val ballOnEnd = com.muyao.wanzaihyperos.ui.design.LocalWanzaiWindowLayout.current.useNavigationRail
    val ballBox = 72.dp
    var feedbackSize by remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val feedbackWidth = maxWidth / 2
        val cardTop = with(density) {
            if (feedbackSize.height.toDp() > ballBox) feedbackSize.height.toDp() + 8.dp else ballBox / 2
        }
        Box(Modifier.fillMaxWidth().padding(top = cardTop)) {
            GlasmioGroupedList {
                Column(
                    Modifier.fillMaxWidth()
                        .clickable(role = Role.Button, onClickLabel = AppI18n.s(R.string.i18n_redesign_0025), onClick = onClick)
                        .heightIn(min = 116.dp).padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(
                            start = if (ballOnEnd) 0.dp else 76.dp,
                            end = if (ballOnEnd) 76.dp else 0.dp,
                        ),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(AppI18n.s(R.string.i18n_main_0002), style = IosTypography.title2, color = colors.content)
                            Text(configuration.countText(), style = IosTypography.subheadline.merge(TextStyle(fontFeatureSettings = Type.tabular)), color = colors.accent)
                        }
                        SfIcon("chevron.forward", null, size = 18.dp, tint = colors.accent)
                    }
                    Text(configuration.boundaryText(), style = IosTypography.subheadline, color = colors.secondaryContent)
                }
            }
        }
        com.muyao.wanzaihyperos.ui.design.AiBallFeedbackRow(
            modifier = Modifier
                .align(if (ballOnEnd) Alignment.TopEnd else Alignment.TopStart)
                .padding(start = if (ballOnEnd) 0.dp else 12.dp, end = if (ballOnEnd) 12.dp else 0.dp)
                .onSizeChanged { feedbackSize = it },
            maxWidth = feedbackWidth,
            stackToast = true,
            ballOnEnd = ballOnEnd,
            ball = { Box(Modifier.size(ballBox), contentAlignment = Alignment.Center) { leading() } },
        )
    }
}

internal data class SettingsCacheClearPlan(val domain: String?, val entries: Int, val bytes: Long) {
    val title: String get() = if (domain == null) AppI18n.s(R.string.i18n_redesign_0026) else AppI18n.f(R.string.i18n_redesign_0027, domain)

    fun impactText(): String = AppI18n.f(R.string.i18n_redesign_0028, entries, settingsCacheSizeLabel(bytes))

    fun observedResult(domains: List<com.muyao.wanzaihyperos.net.CacheDomain>): String {
        val remaining = domains.filter { domain == null || it.name == domain }.sumOf { it.entries }
        return if (remaining == 0) {
            AppI18n.s(R.string.i18n_redesign_0029)
        } else {
            AppI18n.f(R.string.i18n_redesign_0030, remaining)
        }
    }
}

internal fun settingsCacheSizeLabel(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> "${(bytes / 104857.6).toLong() / 10.0} MB"
    bytes > 0 -> "${(bytes + 1023) / 1024} KB"
    else -> "0 KB"
}

@Composable
fun SettingsGroupTitle(title: String) {
    Text(
        title,
        modifier = Modifier.fillMaxWidth().padding(start = 6.dp, top = 10.dp, bottom = 8.dp).semantics { heading() },
        style = IosTypography.headline,
        color = GlasmioTheme.colors.secondaryContent,
    )
}

/** Native list typography and separators, with growing rows instead of the fixed 68dp cell. */
@Composable
fun SettingsOverviewRow(
    icon: SettingIcon,
    tint: Color,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailingChevron: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    badgeGradient: Pair<Color, Color>? = null,
) {
    val colors = GlasmioTheme.colors
    val largeText = LocalDensity.current.fontScale >= 1.2f
    val accessory: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            trailing?.invoke()
            if (trailingChevron) SfIcon("chevron.forward", null, size = 16.dp, tint = colors.tertiaryContent)
        }
    }
    Column(
        Modifier.fillMaxWidth()
            .glasmioGroupedListSeparator(colors.separator, horizontalInset = 58.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClickLabel = title, onClick = onClick) else Modifier)
            .heightIn(min = 72.dp).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (badgeGradient != null) {
                val badgeShape = com.kyant.capsule.ContinuousRoundedRectangle(9.5.dp)
                Box(
                    Modifier
                        .size(32.dp)
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(badgeGradient.first, badgeGradient.second),
                            ),
                            badgeShape,
                        )
                        .border(
                            0.6.dp,
                            Color.White.copy(alpha = 0.28f),
                            badgeShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) { SettingGlyph(icon = icon, tint = Color.White) }
            } else {
                Box(
                    Modifier.size(30.dp).background(tint.copy(alpha = 0.10f), GlasmioTheme.shapes.small),
                    contentAlignment = Alignment.Center,
                ) { SettingGlyph(icon = icon, tint = tint) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, style = IosTypography.body, color = colors.content)
                subtitle?.let { Text(it, style = IosTypography.subheadline, color = colors.secondaryContent) }
            }
            if (!largeText && (trailing != null || trailingChevron)) accessory()
        }
        if (largeText && (trailing != null || trailingChevron)) {
            Box(Modifier.fillMaxWidth().padding(start = 44.dp), contentAlignment = Alignment.CenterEnd) { accessory() }
        }
    }
}
