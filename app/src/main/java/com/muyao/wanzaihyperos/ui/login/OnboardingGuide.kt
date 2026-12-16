package com.muyao.wanzaihyperos.ui.login

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.ui.components.WanzaiButton
import com.muyao.wanzaihyperos.ui.design.Motion
import com.muyao.wanzaihyperos.ui.design.rememberMotion
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.data.AppI18n

@Immutable
private data class OnboardingSlide(
    val eyebrow: String,
    val title: String,
    val description: String,
    val cardTitle: String,
    val cardSubtitle: String,
    val badgeText: String,
    val accent: Color,
)

private val Slides: List<OnboardingSlide> get() = listOf(
    OnboardingSlide(
        eyebrow = AppI18n.s(R.string.i18n_auth_0018),
        title = AppI18n.s(R.string.i18n_auth_0019),
        description = AppI18n.s(R.string.i18n_auth_0020),
        cardTitle = AppI18n.s(R.string.i18n_demo_0149),
        cardSubtitle = AppI18n.s(R.string.i18n_auth_0021),
        badgeText = AppI18n.s(R.string.i18n_auth_0022),
        accent = Color(0xFF2E6B64),
    ),
    OnboardingSlide(
        eyebrow = AppI18n.s(R.string.i18n_auth_0023),
        title = AppI18n.s(R.string.i18n_auth_0024),
        description = AppI18n.s(R.string.i18n_auth_0025),
        cardTitle = AppI18n.s(R.string.i18n_auth_0026),
        cardSubtitle = AppI18n.s(R.string.i18n_auth_0027),
        badgeText = AppI18n.s(R.string.i18n_auth_0028),
        accent = Color(0xFF2B6F8E),
    ),
    OnboardingSlide(
        eyebrow = AppI18n.s(R.string.i18n_auth_0029),
        title = AppI18n.s(R.string.i18n_auth_0030),
        description = AppI18n.s(R.string.i18n_auth_0031),
        cardTitle = AppI18n.s(R.string.i18n_demo_0168),
        cardSubtitle = AppI18n.s(R.string.i18n_auth_0032),
        badgeText = AppI18n.s(R.string.i18n_auth_0033),
        accent = Color(0xFF3E6E58),
    ),
)

/**
 * 首次启动 3 页交互引导页。
 */
@Composable
fun OnboardingGuide(
    onFinishToLogin: () -> Unit,
    onEnterDemo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = isSystemInDarkTheme()
    val colors = MiuixTheme.colorScheme
    val motion = rememberMotion()
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { Slides.size })
    val activeAccent by animateColorAsState(
        targetValue = Slides[pagerState.currentPage].accent,
        animationSpec = tween(durationMillis = if (motion.animationsEnabled) Motion.NORMAL_MS else 0),
        label = "onboardingAccent",
    )

    val bgBase = if (dark) Color(0xFF141817) else Color(0xFFF4F0E8)
    val cardBg = if (dark) Color(0xFF1F2524) else Color(0xFFFFFCF7)
    val cardBorder = if (dark) Color.White.copy(alpha = 0.08f) else activeAccent.copy(alpha = 0.14f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBase),
    ) {
        // 温润光晕背景
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(activeAccent.copy(alpha = if (dark) 0.22f else 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.26f),
                    radius = size.width * 0.85f,
                ),
                center = Offset(size.width * 0.5f, size.height * 0.26f),
                radius = size.width * 0.85f,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            // 顶部品牌标识 + 跳过
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_brand),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                    Text(
                        text = AppI18n.s(R.string.app_name),
                        style = MiuixTheme.textStyles.headline1,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                }
                TextButton(
                    text = AppI18n.s(R.string.i18n_auth_0034),
                    onClick = onFinishToLogin,
                )
            }

            // 中部滑动展示区
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { page ->
                val slide = Slides[page]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    // 精致特征预览卡片
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(cardBg)
                            .border(1.dp, cardBorder, RoundedCornerShape(24.dp))
                            .padding(20.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = slide.eyebrow,
                                    style = MiuixTheme.textStyles.footnote1,
                                    fontWeight = FontWeight.SemiBold,
                                    color = slide.accent,
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(slide.accent.copy(alpha = 0.12f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = slide.badgeText,
                                        style = MiuixTheme.textStyles.footnote2,
                                        fontWeight = FontWeight.Medium,
                                        color = slide.accent,
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(slide.accent.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_brand),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape),
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = slide.cardTitle,
                                        style = MiuixTheme.textStyles.headline1,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                    )
                                    Text(
                                        text = slide.cardSubtitle,
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = colors.onSurfaceVariantSummary,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(34.dp))

                    Text(
                        text = slide.title,
                        style = MiuixTheme.textStyles.title2,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = slide.description,
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
            }

            // 指示器 + 底部主次操作
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(Slides.size) { idx ->
                        val selected = idx == pagerState.currentPage
                        val pillWidth by animateDpAsState(
                            targetValue = if (selected) 24.dp else 8.dp,
                            animationSpec = tween(durationMillis = if (motion.animationsEnabled) Motion.FAST_MS else 0),
                            label = "pillWidth",
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(pillWidth)
                                .clip(CircleShape)
                                .background(
                                    if (selected) activeAccent
                                    else colors.onSurfaceVariantSummary.copy(alpha = 0.25f),
                                ),
                        )
                    }
                }

                val isLast = pagerState.currentPage == Slides.lastIndex
                WanzaiButton(
                    onClick = {
                        if (isLast) {
                            onFinishToLogin()
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    prominent = true,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = if (isLast) AppI18n.s(R.string.i18n_auth_0035) else AppI18n.s(R.string.i18n_auth_0036))
                }

                TextButton(
                    text = AppI18n.s(R.string.i18n_auth_0037),
                    onClick = onEnterDemo,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
