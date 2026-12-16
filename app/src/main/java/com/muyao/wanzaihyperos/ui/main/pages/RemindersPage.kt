package com.muyao.wanzaihyperos.ui.main.pages

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.ui.design.Dims
import com.muyao.wanzaihyperos.ui.design.Motion
import com.muyao.wanzaihyperos.ui.design.PaperCard
import com.muyao.wanzaihyperos.ui.design.PillSwitch
import com.muyao.wanzaihyperos.ui.design.SecondaryScaffold
import com.muyao.wanzaihyperos.ui.design.SettingIcon
import com.muyao.wanzaihyperos.ui.design.SettingRow
import com.muyao.wanzaihyperos.ui.design.Tone
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.liquid.LocalNavBarVisible
import com.muyao.wanzaihyperos.ui.design.liquid.pageBottomInsetDp
import com.muyao.wanzaihyperos.ui.design.rememberScrollProgress
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * 上课提醒（返工总单 A5 + 暖纸青黛视觉重构）。
 *
 * ### 层级与秩序
 * - 顶部轻量状态胶囊（实时同步开启态与提前分钟数）
 * - 第一组：课前提醒主开关 + 弹簧折叠提前量选择 + 状态提示条
 * - 第二组：灵动岛与实况通知（内嵌胶囊 + 展开卡双态实时预览）
 * - 第三组：隐私保护与静音时段（弹簧折叠时段选择器）
 * - 第四组：排程诊断（纯标题 + 旋转箭头弹簧展开）
 */
@Composable
fun RemindersPage(
    onClose: () -> Unit,
    onSearch: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f
    val teal = if (isDark) Color(0xFF7FD1C6) else Color(0xFF2E6B64)
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val veil by rememberScrollProgress(listState)
    var showDiag by remember { mutableStateOf(false) }

    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        UiPrefs.saveClassReminderEnabled(granted)
    }

    val expandAnim = expandVertically(
        animationSpec = spring(dampingRatio = Motion.OVERLAY_IN_DAMPING, stiffness = Motion.OVERLAY_IN_STIFFNESS),
    ) + fadeIn()
    val collapseAnim = shrinkVertically(
        animationSpec = spring(dampingRatio = Motion.OVERLAY_OUT_DAMPING, stiffness = Motion.OVERLAY_OUT_STIFFNESS),
    ) + fadeOut()

    SecondaryScaffold(
        scrollProgress = veil,
        title = AppI18n.s(R.string.i18n_data_rem_0006),
        onBack = onClose,
        onSearch = onSearch,
        modifier = modifier,
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 6.dp,
                bottom = pageBottomInsetDp(LocalNavBarVisible.current) + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ── 第一组：主开关（PaperCard #1） ───────────────────────────
            item(key = "reminder-rows") {
                PaperCard {
                    SettingRow(
                        icon = SettingIcon.Alarm,
                        tint = if (UiPrefs.classReminderEnabled) Tone.ok else Tone.quiet,
                        title = AppI18n.s(R.string.i18n_data_rem_0006),
                        subtitle = reminderSubtitle(context),
                        trailing = {
                            PillSwitch(
                                checked = UiPrefs.classReminderEnabled,
                                label = AppI18n.s(R.string.i18n_data_rem_0006),
                            ) {
                                val on = !UiPrefs.classReminderEnabled
                                val already = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (on && !already) {
                                    UiPrefs.saveClassReminderEnabled(true)
                                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    UiPrefs.saveClassReminderEnabled(on)
                                }
                            }
                        },
                    )
                }
            }

            // ── 提前量胶囊（保留 key = "lead-chips" 合约 + 弹簧展开） ────
            item(key = "lead-chips") {
                AnimatedVisibility(
                    visible = UiPrefs.classReminderEnabled,
                    enter = expandAnim,
                    exit = collapseAnim,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Dims.cardCorner))
                            .background(colors.surface)
                            .border(1.dp, colors.dividerLine.copy(alpha = 0.55f), RoundedCornerShape(Dims.cardCorner))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = AppI18n.s(R.string.i18n_main_0320),
                            fontSize = Type.caption,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurfaceVariantSummary,
                            modifier = Modifier.semantics { heading() },
                        )
                        ReminderLeadPicker(
                            selected = UiPrefs.classReminderLeadMinutes,
                            onSelect = { UiPrefs.saveReminderLead(it) },
                        )
                    }
                }
            }

            // ── 排程状态提示条（保留 key = "lead-notice" 合约） ──────────
            item(key = "lead-notice") {
                AnimatedVisibility(
                    visible = UiPrefs.classReminderEnabled,
                    enter = expandAnim,
                    exit = collapseAnim,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Dims.cardCorner))
                            .background(colors.surface)
                            .border(1.dp, teal.copy(alpha = if (isDark) 0.28f else 0.16f), RoundedCornerShape(Dims.cardCorner))
                            .height(IntrinsicSize.Min),
                    ) {
                        Box(
                            Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(teal.copy(alpha = 0.72f)),
                        )
                        Text(
                            text = reminderNotice(context),
                            fontSize = Type.caption,
                            color = colors.onSurfaceVariantSummary,
                            lineHeight = Type.caption * 1.55f,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                        )
                    }
                }
            }

            // ── 第二组：灵动岛与实况通知 ─────────────────────────────────
            item(key = "live-island-heading") {
                ReminderSectionTitle(AppI18n.s(R.string.i18n_main_0321))
            }
            item(key = "live-island-card") {
                LiveIslandSection(context = context)
            }

            // ── 第三组：隐私与静音（PaperCard #2） ───────────────────────
            item(key = "privacy-block") {
                AnimatedVisibility(
                    visible = UiPrefs.classReminderEnabled,
                    enter = expandAnim,
                    exit = collapseAnim,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReminderSectionTitle(AppI18n.s(R.string.i18n_main_0322))
                        PaperCard {
                            SettingRow(
                                icon = SettingIcon.Shield,
                                tint = if (UiPrefs.reminderPrivate) Tone.ok else Tone.quiet,
                                title = AppI18n.s(R.string.i18n_main_0323),
                                subtitle = if (UiPrefs.reminderPrivate) {
                                    AppI18n.s(R.string.i18n_main_0324)
                                } else {
                                    AppI18n.s(R.string.i18n_main_0325)
                                },
                                trailing = {
                                    PillSwitch(checked = UiPrefs.reminderPrivate, label = AppI18n.s(R.string.i18n_main_0326)) {
                                        UiPrefs.saveReminderPrivate(!UiPrefs.reminderPrivate)
                                    }
                                },
                            )
                            ReminderHairline(Modifier.padding(horizontal = 14.dp))
                            SettingRow(
                                icon = SettingIcon.Clock,
                                tint = if (UiPrefs.quietHoursEnabled) Tone.ok else Tone.quiet,
                                title = AppI18n.s(R.string.i18n_main_0327),
                                subtitle = if (UiPrefs.quietHoursEnabled) {
                                    val s = "%02d:00".format(UiPrefs.quietHoursStart)
                                    val e = "%02d:00".format(UiPrefs.quietHoursEnd)
                                    AppI18n.f(R.string.i18n_main_0328, s, e)
                                } else {
                                    AppI18n.s(R.string.i18n_main_0329)
                                },
                                trailing = {
                                    PillSwitch(checked = UiPrefs.quietHoursEnabled, label = AppI18n.s(R.string.i18n_main_0327)) {
                                        UiPrefs.saveQuietHoursEnabled(!UiPrefs.quietHoursEnabled)
                                    }
                                },
                            )
                            AnimatedVisibility(
                                visible = UiPrefs.quietHoursEnabled,
                                enter = expandAnim,
                                exit = collapseAnim,
                            ) {
                                Box(Modifier.padding(bottom = 8.dp)) {
                                    QuietHoursPicker(
                                        start = UiPrefs.quietHoursStart,
                                        end = UiPrefs.quietHoursEnd,
                                        onSelect = { s, e -> UiPrefs.saveQuietHours(s, e) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ── 第四组：排程诊断（PaperCard #3，纯标题合约） ─────────────
            item(key = "diag-block") {
                AnimatedVisibility(
                    visible = UiPrefs.classReminderEnabled,
                    enter = expandAnim,
                    exit = collapseAnim,
                ) {
                    val chevronAngle by animateFloatAsState(
                        targetValue = if (showDiag) 90f else 0f,
                        animationSpec = spring(dampingRatio = Motion.OVERLAY_IN_DAMPING, stiffness = Motion.OVERLAY_IN_STIFFNESS),
                        label = "diag-chevron",
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = AppI18n.s(R.string.i18n_main_0330),
                            fontSize = Type.title,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onBackground,
                            modifier = Modifier
                                .padding(top = 6.dp, start = 2.dp)
                                .semantics { heading() },
                        )
                        PaperCard {
                            SettingRow(
                                icon = SettingIcon.Info,
                                tint = if (showDiag) Tone.ok else Tone.quiet,
                                title = AppI18n.s(R.string.i18n_main_0331),
                                subtitle = AppI18n.s(R.string.i18n_main_0332),
                                onClick = { showDiag = !showDiag },
                                trailing = {
                                    Text(
                                        text = "›",
                                        fontSize = Type.title,
                                        color = colors.onSurfaceVariantSummary,
                                        modifier = Modifier.graphicsLayer { rotationZ = chevronAngle },
                                    )
                                },
                            )
                            AnimatedVisibility(
                                visible = showDiag,
                                enter = expandAnim,
                                exit = collapseAnim,
                            ) {
                                ReminderDiagnostics(context)
                            }
                        }
                    }
                }
            }

            item(key = "footnote") {
                Text(
                    text = AppI18n.s(R.string.i18n_main_0333),
                    fontSize = Type.micro,
                    color = colors.onSurfaceVariantSummary,
                    lineHeight = Type.micro * 1.6f,
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun ReminderSectionTitle(text: String) {
    Text(
        text = text,
        fontSize = Type.title,
        fontWeight = FontWeight.SemiBold,
        color = MiuixTheme.colorScheme.onBackground,
        modifier = Modifier
            .padding(top = 6.dp, start = 2.dp)
            .semantics { heading() },
    )
}

@Composable
private fun ReminderHairline(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(0.75.dp)
            .background(MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.55f)),
    )
}
