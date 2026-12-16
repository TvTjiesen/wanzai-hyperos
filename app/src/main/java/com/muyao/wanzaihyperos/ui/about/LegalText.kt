package com.muyao.wanzaihyperos.ui.about

import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * 一份法律文本里的一节：小标题 + 正文。
 *
 * 用「节」而不是一整段长文，是因为这两份东西实际会被读者当**查证工具**用
 * （「你没说我会上传吧？」），分节 + 小标题才找得到要的那一条。
 */
data class LegalSection(
    val title: String,
    val body: String,
)

/**
 * 用户协议与隐私政策的正文（2026-12-09 同步更新：涵盖演示模式、实况提醒与多源加密）。
 *
 * ## 为什么写在源码里，不做远程文档
 *
 * 断网、学校门户抽风、GitHub 被墙，这三种情况都可能发生，而这两份东西是
 * **用户点进来就要读到**的。写成本地常量最稳，代价是改一次要发一个版本 ——
 * 可接受：它们只应随真正的行为变化而变。
 *
 * ## 写的时候守着三条
 *
 * 1. **只写代码真做得到的事**。权限清单来自 `AndroidManifest.xml`，网络域名来自
 *    `data/` 下的常量（全部 `*.hzcu.edu.cn`），备份字段来自 `PrefsBackup.WHITELIST`，
 *    凭据存储来自 `session/SecureStore.kt`。没有一条是「业内通常如此」。
 * 2. **不写做不到的背书**。这是产品文案，不是法律意见。
 * 3. **不承诺做不到的事**。比如不写「绝不出现任何错误」——抓来的数据可能延迟，
 *    这一条必须如实写进免责。
 */
object LegalText {

    val terms: List<LegalSection>
        get() = listOf(
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0015),
            body = AppI18n.s(R.string.i18n_about_0016),
        ),
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0017),
            body = AppI18n.s(R.string.i18n_about_0018),
        ),
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0019),
            body = AppI18n.s(R.string.i18n_about_0020),
        ),
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0021),
            body = AppI18n.s(R.string.i18n_about_0022),
        ),
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0023),
            body = AppI18n.s(R.string.i18n_about_0024),
        ),
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0025),
            body = AppI18n.s(R.string.i18n_about_0026),
        ),
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0027),
            body = AppI18n.s(R.string.i18n_about_0028),
        ),
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0029),
            body = AppI18n.s(R.string.i18n_about_0030),
        ),
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0031),
            body = AppI18n.s(R.string.i18n_about_0032),
        ),
    )

    val privacy: List<LegalSection>
        get() = listOf(
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0033),
            body = AppI18n.s(R.string.i18n_about_0034),
        ),
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0035),
            body = AppI18n.s(R.string.i18n_about_0036),
        ),
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0037),
            body = AppI18n.s(R.string.i18n_about_0038),
        ),
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0039),
            body = AppI18n.s(R.string.i18n_about_0040),
        ),
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0041),
            body = AppI18n.s(R.string.i18n_about_0042),
        ),
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0043),
            body = AppI18n.s(R.string.i18n_about_0044),
        ),
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0045),
            body = AppI18n.s(R.string.i18n_about_0046),
        ),
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0047),
            body = AppI18n.s(R.string.i18n_about_0048),
        ),
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0049),
            body = AppI18n.s(R.string.i18n_about_0050),
        ),
        LegalSection(
            title = AppI18n.s(R.string.i18n_about_0051),
            body = AppI18n.s(R.string.i18n_about_0052),
        ),
    )
}
