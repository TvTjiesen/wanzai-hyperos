package com.muyao.wanzaihyperos.ui.main.pages

import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.ui.components.WanzaiTextButton
import com.muyao.wanzaihyperos.ui.design.PeriodTimeEditor
import com.muyao.wanzaihyperos.ui.design.SecondaryScaffold
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.rememberScrollProgress
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * 节次时间表（返工总单 A4）。
 *
 * ### 为什么从首屏内联搬出来
 *
 * 稿 `screens/periods.png` 是一张**独立页**：有 hero、有说明、有底部动作。
 * 而我们把 12 行编辑器塞在设置项下面就地展开 —— 一展开就把「存储」「关于」两组
 * 顶到屏幕外，滚动位置还会跳。设置首屏现在只留一行摘要（右值「11 节」），
 * 点进来才是编辑。
 *
 * ### 这一页做三件稿上写了、原来没做的事
 *
 * 1. **说明说的是机制**，不是安慰：「你填写的优先，留空即回退学校时间」——
 *    这一句同时解释了为什么没有「删除」按钮：清空一格就是删除。
 * 2. **不合法的行要被标出来**。`PeriodTimeEditor` 只负责画格子，它不知道
 *    「结束早于开始」是错的；原来这种行会静静存进去，课表上就少一节课。
 * 3. **清除要二次确认**。整张表退回学校时间是不可撤销的（我们已经不存旧值），
 *    一颗无确认的按钮放在手指正下方，迟早会被误触。
 */
@Composable
fun PeriodsPage(
    onClose: () -> Unit,
    onSearch: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val listState = rememberLazyListState()
    val veil by rememberScrollProgress(listState)
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }

    // 稿上是「先改、再保存」：编辑只改草稿，点保存才写进偏好。
    // 原来一边输一边落盘，没有回退余地，也对不上稿上的两颗按钮。
    var draft by remember { mutableStateOf(UiPrefs.periodTimes) }
    val rows = draft
    // 只有一格填了时间是半张表：开始有、结束没有，同样算不合法。
    // 判定顺序按学校节次表的下标走，错误信息才和用户在编辑器里数到的行对得上。
    val brokenRows = rows.mapIndexedNotNull { index, (start, end) ->
        when {
            start.isBlank() && end.isBlank() -> null
            start.isBlank() || end.isBlank() -> index + 1 to AppI18n.f(R.string.i18n_main_0284, index + 1)
            end <= start -> index + 1 to AppI18n.f(R.string.i18n_main_0285, index + 1)
            else -> null
        }
    }
    val filled = rows.count { it.first.isNotBlank() || it.second.isNotBlank() }

    SecondaryScaffold(
        scrollProgress = veil,
        title = AppI18n.s(R.string.i18n_main_0286),
        onBack = onClose,
        onSearch = onSearch,
        modifier = modifier,
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                top = innerPadding.calculateTopPadding(),
                bottom = innerPadding.calculateBottomPadding(),
            ),
        ) {
            item(key = "hero") {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp)) {
                    Text(
                        text = AppI18n.s(R.string.i18n_main_0287),
                        fontSize = Type.secondary,
                        color = colors.onSurfaceVariantSummary,
                        lineHeight = Type.secondary * 1.65f,
                    )
                }
            }

            // 不合法行逐条点名（稿上没有这一块，但这是总单要求保留的红线：
            // 结束早于开始不许静默存进去，否则课表会少一节）。
            if (brokenRows.isNotEmpty()) {
                item(key = "broken") {
                    Text(
                        text = brokenRows.joinToString("；") { it.second },
                        fontSize = Type.caption,
                        color = colors.error,
                        lineHeight = Type.caption * 1.6f,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            }

            // 11 行输入。灰格是学校日历已有的时间，格子里的 --:-- 是双方都未知。
            item(key = "editor") {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp)) {
                    PeriodTimeEditor(rows = rows) { next ->
                        draft = next
                    }
                }
            }

            // Keep the primary save action and secondary clear action in the shared glass controls.
            item(key = "actions") {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    WanzaiTextButton(
                        text = if (saved) AppI18n.s(R.string.i18n_main_0288) else AppI18n.s(R.string.i18n_main_0289),
                        modifier = Modifier.fillMaxWidth(), tonal = true,
                        enabled = brokenRows.isEmpty(),
                        onClick = {
                            // 只有全表合法才落盘：不合法时按钮变灰，行内已经点名是哪几节。
                            UiPrefs.savePeriodTimes(draft)
                            saved = true
                        },
                    )
                    WanzaiTextButton(text = AppI18n.s(R.string.i18n_main_0290), enabled = filled > 0,
                        modifier = Modifier.fillMaxWidth(), onClick = { confirmClear = true })
                }
            }
        }
    }

    if (confirmClear) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { confirmClear = false },
            properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(colors.background, RoundedCornerShape(18.dp))
                    .padding(18.dp),
            ) {
                Text(
                    text = AppI18n.s(R.string.i18n_main_0291),
                    fontSize = Type.title,
                    fontWeight = Type.weightTitle,
                    color = colors.onBackground,
                )
                Text(
                    text = AppI18n.f(R.string.i18n_main_0292, filled),
                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = Type.tabular),
                    fontSize = Type.secondary,
                    color = colors.onSurfaceVariantSummary,
                    lineHeight = Type.secondary * 1.6f,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WanzaiTextButton(
                        text = AppI18n.s(R.string.action_cancel),
                        onClick = { confirmClear = false },
                        modifier = Modifier.weight(1f),
                    )
                    WanzaiTextButton(
                        text = AppI18n.s(R.string.i18n_main_0293), tonal = true,
                        onClick = {
                            UiPrefs.savePeriodTimes(emptyList())
                            confirmClear = false
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
