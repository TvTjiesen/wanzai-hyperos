package com.muyao.wanzaihyperos.ui.main.pages

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.ui.design.Dims
import com.muyao.wanzaihyperos.ui.design.SecondaryScaffold
import com.muyao.wanzaihyperos.ui.design.Tone
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.liquid.LocalNavBarVisible
import com.muyao.wanzaihyperos.ui.design.liquid.pageBottomInsetDp
import com.muyao.wanzaihyperos.ui.design.rememberScrollProgress
import com.muyao.wanzaihyperos.ui.main.pages.redesign.SettingsGroupTitle
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

enum class AppLanguageChoice(
    val id: String,
    val bcp47Tag: String?,
) {
    System("system", null),
    ZhCn("zh-CN", "zh-CN"),
    ZhTw("zh-TW", "zh-TW"),
    English("en", "en"),
    Japanese("ja", "ja"),
    Korean("ko", "ko"),
    ;

    val title: String
        get() = when (this) {
            System -> AppI18n.s(R.string.i18n_data_0048)
            ZhCn -> "简体中文"
            ZhTw -> "繁體中文"
            English -> "English"
            Japanese -> "日本語"
            Korean -> "한국어"
        }

    val nativeSubtitle: String
        get() = when (this) {
            System -> AppI18n.s(R.string.i18n_main_0220)
            ZhCn -> "中国大陆简体中文"
            ZhTw -> "臺灣繁體中文"
            English -> "English"
            Japanese -> "日本語"
            Korean -> "한국어"
        }

    companion object {
        fun of(id: String): AppLanguageChoice = entries.firstOrNull { it.id == id } ?: System
    }
}

internal fun applyAppLanguage(context: Context, choice: AppLanguageChoice) {
    UiPrefs.saveAppLanguage(choice.id)
    if (android.os.Build.VERSION.SDK_INT < 33) return
    val localeManager = context.getSystemService(LocaleManager::class.java) ?: return
    val current = localeManager.applicationLocales
    val currentTag = if (current.isEmpty) null else current[0]?.toLanguageTag()
    if (!com.muyao.wanzaihyperos.data.AppLocalePolicy.shouldUpdateSystemLocales(choice.id, currentTag)) {
        return
    }
    localeManager.applicationLocales = choice.bcp47Tag?.let { LocaleList.forLanguageTags(it) }
        ?: LocaleList.getEmptyLocaleList()
}

@Composable
fun LanguageSettingsPage(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val list = rememberLazyListState()
    val scrollProgress by rememberScrollProgress(list)
    val colors = MiuixTheme.colorScheme
    val current = AppLanguageChoice.of(UiPrefs.appLanguage)

    SecondaryScaffold(
        title = AppI18n.s(R.string.i18n_main_0221),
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
            item(key = "language-list") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsGroupTitle(AppI18n.s(R.string.i18n_main_0222))
                    GlasmioGroupedList {
                        AppLanguageChoice.entries.forEachIndexed { index, choice ->
                            Column(Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { applyAppLanguage(context, choice) }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(
                                        Modifier.weight(1f).padding(end = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            text = choice.title,
                                            fontSize = Type.body,
                                            fontWeight = Type.weightTitle,
                                            color = colors.onSurface,
                                        )
                                        Text(
                                            text = choice.nativeSubtitle,
                                            fontSize = Type.summary,
                                            color = colors.onSurfaceVariantSummary,
                                        )
                                    }
                                    Text(
                                        text = if (current == choice) AppI18n.s(R.string.i18n_main_0223) else AppI18n.s(R.string.i18n_main_0224),
                                        fontSize = Type.summary,
                                        fontWeight = if (current == choice) Type.weightTitle else Type.weightRegular,
                                        color = if (current == choice) Tone.ok else colors.onSurfaceVariantSummary,
                                    )
                                }
                                if (index != AppLanguageChoice.entries.lastIndex) {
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
                    }
                }
            }
            item(key = "language-note") {
                Text(
                    text = AppI18n.s(R.string.i18n_main_0225),
                    fontSize = Type.caption,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}
