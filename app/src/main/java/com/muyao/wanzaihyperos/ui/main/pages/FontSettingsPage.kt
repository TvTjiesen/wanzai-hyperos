package com.muyao.wanzaihyperos.ui.main.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.ui.components.WanzaiSwitch
import com.muyao.wanzaihyperos.ui.design.AppFontChoice
import com.muyao.wanzaihyperos.ui.design.AppFontWeightScheme
import com.muyao.wanzaihyperos.ui.design.Dims
import com.muyao.wanzaihyperos.ui.design.LocalThemeCustomization
import com.muyao.wanzaihyperos.ui.design.SecondaryScaffold
import com.muyao.wanzaihyperos.ui.design.Tone
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.liquid.LocalNavBarVisible
import com.muyao.wanzaihyperos.ui.design.liquid.pageBottomInsetDp
import com.muyao.wanzaihyperos.ui.design.pressSpring
import com.muyao.wanzaihyperos.ui.design.rememberScrollProgress
import com.muyao.wanzaihyperos.ui.main.pages.redesign.SettingsGroupTitle
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

@Composable
fun FontSettingsPage(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val list = rememberLazyListState()
    val scrollProgress by rememberScrollProgress(list)
    val colors = MiuixTheme.colorScheme
    val snapshot = UiPrefs.appearanceSnapshot()
    val custom = LocalThemeCustomization.current
    val currentFont = AppFontChoice.of(custom.fontFamily)
    val currentWeight = AppFontWeightScheme.of(custom.fontWeightScheme)

    SecondaryScaffold(
        title = AppI18n.s(R.string.i18n_main_0120),
        onBack = onClose,
        scrollProgress = scrollProgress,
        modifier = modifier,
    ) { padding ->
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Dims.screenH,
                end = Dims.screenH,
                top = padding.calculateTopPadding() + 12.dp,
                bottom = padding.calculateBottomPadding() + pageBottomInsetDp(LocalNavBarVisible.current),
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "font-preview") {
                GlasmioGroupedList {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = AppI18n.s(R.string.i18n_main_0121),
                            fontFamily = currentFont.fontFamily(),
                            fontSize = Type.title,
                            fontWeight = currentWeight.titleWeight,
                            color = colors.onSurface,
                        )
                        Text(
                            text = AppI18n.s(R.string.i18n_main_0122),
                            fontFamily = currentFont.fontFamily(),
                            fontSize = Type.body,
                            fontWeight = currentWeight.bodyWeight,
                            color = colors.onSurface,
                        )
                        Text(
                            text = AppI18n.s(R.string.i18n_main_0123),
                            fontFamily = currentFont.fontFamily(),
                            fontSize = Type.summary,
                            fontWeight = currentWeight.regularWeight,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }
            }

            item(key = "font-family") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsGroupTitle(AppI18n.s(R.string.i18n_main_0124))
                    GlasmioGroupedList {
                        AppFontChoice.entries.forEachIndexed { index, choice ->
                            FontChoiceRow(
                                title = choice.title,
                                subtitle = choice.subtitle,
                                previewFont = choice.fontFamily(),
                                selected = currentFont == choice,
                                showDivider = index != AppFontChoice.entries.lastIndex,
                            ) {
                                UiPrefs.applyAppearance(
                                    snapshot.copy(customization = snapshot.customization.copy(fontFamily = choice.id)),
                                )
                            }
                        }
                    }
                }
            }

            item(key = "font-weight") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsGroupTitle(AppI18n.s(R.string.i18n_main_0125))
                    GlasmioGroupedList {
                        AppFontWeightScheme.entries.forEachIndexed { index, scheme ->
                            FontChoiceRow(
                                title = scheme.title,
                                subtitle = scheme.subtitle,
                                previewFont = currentFont.fontFamily(),
                                selected = currentWeight == scheme,
                                showDivider = index != AppFontWeightScheme.entries.lastIndex,
                            ) {
                                UiPrefs.applyAppearance(
                                    snapshot.copy(customization = snapshot.customization.copy(fontWeightScheme = scheme.id)),
                                )
                            }
                        }
                    }
                }
            }

            item(key = "high-contrast") {
                GlasmioGroupedList {
                    FontToggleRow(
                        title = AppI18n.s(R.string.i18n_main_0070),
                        subtitle = AppI18n.s(R.string.i18n_main_0071),
                        checked = snapshot.highContrast,
                        onToggle = {
                            UiPrefs.applyAppearance(snapshot.copy(highContrast = !snapshot.highContrast))
                        },
                    )
                }
            }

            item(key = "font-notice") {
                Text(
                    text = AppI18n.s(R.string.i18n_main_0126),
                    fontSize = Type.caption,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun FontChoiceRow(
    title: String,
    subtitle: String,
    previewFont: androidx.compose.ui.text.font.FontFamily,
    selected: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    fontFamily = previewFont,
                    fontSize = Type.body,
                    fontWeight = Type.weightTitle,
                    color = colors.onSurface,
                )
                Text(
                    text = subtitle,
                    fontSize = Type.summary,
                    color = colors.onSurfaceVariantSummary,
                )
            }
            Text(
                text = if (selected) AppI18n.s(R.string.i18n_main_0127) else AppI18n.s(R.string.i18n_main_0128),
                fontSize = Type.summary,
                fontWeight = if (selected) Type.weightTitle else Type.weightRegular,
                color = if (selected) Tone.ok else colors.onSurfaceVariantSummary,
            )
        }
        if (showDivider) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(0.5.dp)
                    .background(colors.dividerLine),
            )
        }
    }
}

@Composable
private fun FontToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = null,
                role = Role.Switch,
                onValueChange = { onToggle() },
            )
            .pressSpring(interaction)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                fontSize = Type.body,
                fontWeight = Type.weightTitle,
                color = colors.onSurface,
            )
            Text(
                text = subtitle,
                fontSize = Type.summary,
                color = colors.onSurfaceVariantSummary,
            )
        }
        Box(Modifier.clearAndSetSemantics { }) {
            WanzaiSwitch(
                checked = checked,
                label = title,
                onCheckedChange = { onToggle() },
            )
        }
    }
}
