package com.muyao.wanzaihyperos.ui.main.pages

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.data.reminder.LiveIslandNotifier
import com.muyao.wanzaihyperos.ui.design.Dims
import com.muyao.wanzaihyperos.ui.design.Motion
import com.muyao.wanzaihyperos.ui.design.PaperCard
import com.muyao.wanzaihyperos.ui.design.PillSwitch
import com.muyao.wanzaihyperos.ui.design.SettingIcon
import com.muyao.wanzaihyperos.ui.design.SettingRow
import com.muyao.wanzaihyperos.ui.design.Tone
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.springPress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.data.AppI18n

private object IslandBrandCache {
    @Volatile
    var bitmap: ImageBitmap? = null
}

@Composable
internal fun LiveIslandSection(context: Context) {
    val colors = MiuixTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f
    var islandHint by remember { mutableStateOf<String?>(null) }
    val islandPlatform = remember { LiveIslandNotifier.currentPlatformLabel() }
    val privateMode = UiPrefs.reminderPrivate

    val brandBmp by produceState<ImageBitmap?>(IslandBrandCache.bitmap, context) {
        if (value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_brand, opts)
                ?.asImageBitmap()
                ?.also { IslandBrandCache.bitmap = it }
        }
    }

    val islandPreviewPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val ok = LiveIslandNotifier.showPreview(context)
            islandHint = if (ok) AppI18n.s(R.string.i18n_main_0227) else AppI18n.s(R.string.i18n_main_0228)
        } else {
            islandHint = AppI18n.s(R.string.i18n_main_0229)
        }
    }

    val teal = Color(0xFF2E6B64)
    val tealBright = Color(0xFF7FD1C6)
    val warmPaper = if (isDark) Color(0xFF1C2220) else Color(0xFFF4F0E8)
    val warmTrack = if (isDark) Color(0xFF2B3532) else Color(0xFFDDD5C7)
    val pillInk = Color(0xFF141918)

    PaperCard {
        SettingRow(
            icon = SettingIcon.Clock,
            tint = if (UiPrefs.liveIslandEnabled) Tone.ok else Tone.quiet,
            title = AppI18n.s(R.string.i18n_main_0230),
            subtitle = islandPlatform,
            trailing = {
                PillSwitch(checked = UiPrefs.liveIslandEnabled, label = AppI18n.s(R.string.i18n_main_0230)) {
                    UiPrefs.saveLiveIslandEnabled(!UiPrefs.liveIslandEnabled)
                }
            },
        )

        // ── 柒合院暖纸青黛双态视觉预览（随开关平滑弹簧展开/收起） ──
        AnimatedVisibility(
            visible = UiPrefs.liveIslandEnabled,
            enter = expandVertically(spring(dampingRatio = Motion.OVERLAY_IN_DAMPING, stiffness = Motion.OVERLAY_IN_STIFFNESS)) + fadeIn(),
            exit = shrinkVertically(spring(dampingRatio = Motion.OVERLAY_OUT_DAMPING, stiffness = Motion.OVERLAY_OUT_STIFFNESS)) + fadeOut(),
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 1. 状态栏胶囊预览
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pillInk)
                        .border(1.dp, tealBright.copy(alpha = 0.25f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IslandBrandMedallion(brandBmp, sizeDp = 20)
                    Text(
                        text = if (privateMode) AppI18n.s(R.string.i18n_data_rem_0001) else AppI18n.s(R.string.i18n_main_0231),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFF4F0E8),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "15:00",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tealBright,
                        style = MiuixTheme.textStyles.footnote1.copy(fontFeatureSettings = Type.tabular),
                    )
                }
            }

            // 2. 展开实况卡片预览
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Dims.cardCorner))
                    .background(warmPaper)
                    .border(1.dp, teal.copy(alpha = if (isDark) 0.35f else 0.18f), RoundedCornerShape(Dims.cardCorner))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IslandBrandMedallion(brandBmp, sizeDp = 34)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (privateMode) AppI18n.s(R.string.i18n_data_rem_0022) else AppI18n.s(R.string.i18n_data_rem_0027),
                            fontSize = Type.bodyEmphasis,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (privateMode) AppI18n.s(R.string.i18n_main_0232) else AppI18n.s(R.string.i18n_main_0233),
                            fontSize = Type.caption,
                            color = if (isDark) tealBright else teal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(teal.copy(alpha = if (isDark) 0.32f else 0.12f))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "15:00",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) tealBright else teal,
                            style = MiuixTheme.textStyles.footnote1.copy(fontFeatureSettings = Type.tabular),
                        )
                    }
                }
                // 青黛进度条（对应 Android 16/17 ProgressStyle & HyperOS progressInfo）
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(warmTrack),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.28f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(if (isDark) tealBright else teal),
                    )
                }
            }

            // 3. 推送 / 收起双按钮
            val pushInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            val dismissInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .springPress(pushInteraction)
                        .clip(CircleShape)
                        .background(teal)
                        .clickable(
                            interactionSource = pushInteraction,
                            indication = null,
                            onClickLabel = AppI18n.s(R.string.i18n_main_0234),
                        ) {
                            val already = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!already) {
                                islandPreviewPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val ok = LiveIslandNotifier.showPreview(context)
                                islandHint = if (ok) AppI18n.s(R.string.i18n_main_0227) else AppI18n.s(R.string.i18n_main_0228)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = AppI18n.s(R.string.i18n_main_0234),
                        fontSize = Type.caption,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFF4F0E8),
                    )
                }
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .springPress(dismissInteraction)
                        .clip(CircleShape)
                        .border(1.dp, colors.dividerLine, CircleShape)
                        .clickable(
                            interactionSource = dismissInteraction,
                            indication = null,
                            onClickLabel = AppI18n.s(R.string.i18n_main_0235),
                        ) {
                            LiveIslandNotifier.dismiss(context)
                            islandHint = AppI18n.s(R.string.i18n_main_0236)
                        }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = AppI18n.s(R.string.i18n_home_0046),
                        fontSize = Type.caption,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }

            islandHint?.let { hint ->
                Text(
                    text = hint,
                    fontSize = Type.micro,
                    color = if (isDark) tealBright else teal,
                )
            }
        }
        }
    }
}

@Composable
private fun IslandBrandMedallion(bitmap: ImageBitmap?, sizeDp: Int) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Color(0xFFF4F0E8))
            .border(1.dp, Color(0xFF2E6B64), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size((sizeDp * 0.78f).dp),
            )
        }
    }
}
