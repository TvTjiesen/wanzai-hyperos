package com.muyao.wanzaihyperos.ui.about

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.muyao.wanzaihyperos.data.AboutLinks
import com.muyao.wanzaihyperos.ui.design.Dims
import com.muyao.wanzaihyperos.ui.design.SecondaryScaffold
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.pressScaleFeedback
import com.muyao.wanzaihyperos.ui.design.rememberHaptics
import com.muyao.wanzaihyperos.ui.design.rememberMotion
import com.muyao.wanzaihyperos.ui.design.rememberScrollProgress
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun DonatePage(
    onBack: () -> Unit,
    afdianUrl: String = AboutLinks.afdianUrl,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    var status by remember(afdianUrl) { mutableStateOf("") }
    AboutSupportScaffold("支持开发者", onBack, modifier) {
        SupportHeading("支持开发者（爱发电）")
        SupportBody("柒合院完全免费且开源。捐赠纯属自愿，不提供任何付费特权，也不会影响普通用户的功能与体验。感谢每一份理解与支持。")
        SupportCard {
            if (afdianUrl.isBlank()) {
                SupportHeading("爱发电收款码即将上线（作者待配置）")
                SupportBody("目前尚未配置爱发电链接或收款码，暂不提供捐赠入口。你也可以通过反馈问题、完善文档或贡献代码支持项目。")
            } else {
                SupportHeading("爱发电支持入口")
                SupportBody("将使用系统浏览器打开作者配置的链接；本页不生成或代收二维码。")
                SupportBody(afdianUrl)
                SupportAction("在浏览器打开爱发电") {
                    val uri = Uri.parse(afdianUrl.trim())
                    if (uri.scheme == "https" && uri.host?.let { it == "afdian.com" || it.endsWith(".afdian.com") || it == "afdian.net" || it.endsWith(".afdian.net") } == true) {
                        status = if (runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }.isSuccess) "已请求系统浏览器打开" else "暂时无法打开浏览器，请复制链接后重试"
                    } else status = "链接配置无效，请作者检查爱发电 HTTPS 地址"
                }
                SupportAction("复制爱发电链接") {
                    if (copySupportText(context, "爱发电链接", afdianUrl)) {
                        haptics.commit()
                        status = "链接已复制"
                    } else status = "复制失败，请稍后重试"
                }
            }
        }
        SupportBody("支持不附带服务承诺，请在外部平台核对收款方与相关规则后自行决定。")
        if (status.isNotBlank()) SupportBody(status)
    }
}

/** 两个关于族页面共享轻量纸面排版；不挂载额外玻璃采样或入场动画。 */
@Composable
internal fun AboutSupportScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    val veil by rememberScrollProgress(scroll)
    SecondaryScaffold(title = title, onBack = onBack, modifier = modifier, scrollProgress = veil) { inner ->
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll).padding(inner)
                .padding(horizontal = Dims.screenH, vertical = Dims.screenV),
            verticalArrangement = Arrangement.spacedBy(Dims.cardPadding),
            content = content,
        )
    }
}

@Composable
internal fun SupportCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Dims.cardCorner))
            .background(MiuixTheme.colorScheme.surface).padding(Dims.cardPadding),
        verticalArrangement = Arrangement.spacedBy(Dims.loose),
        content = content,
    )
}

@Composable
internal fun SupportHeading(text: String) {
    Text(text, fontSize = Type.title, fontWeight = Type.weightTitle,
        color = MiuixTheme.colorScheme.onBackground, modifier = Modifier.semantics { heading() })
}

@Composable
internal fun SupportBody(text: String) {
    Text(text, fontSize = Type.summary, lineHeight = Type.summary * 1.6f,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
}

@Composable
internal fun SupportAction(text: String, onClick: () -> Unit) {
    val canMove = rememberMotion().canMove
    Text(text, fontSize = Type.summary, fontWeight = Type.weightTitle,
        color = MiuixTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().pressScaleFeedback(enabled = canMove)
            .clip(RoundedCornerShape(Dims.cardCorner))
            .clickable(role = Role.Button, onClickLabel = text, onClick = onClick)
            .heightIn(min = Dims.minTouch).padding(Dims.cardPadding))
}

internal fun copySupportText(context: Context, label: String, text: String): Boolean = runCatching {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}.isSuccess
