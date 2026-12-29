// SPDX-License-Identifier: Apache-2.0 | Original work by TvTjiesen (https://github.com/TvTjiesen/wanzai-hyperos) — retain attribution on reuse.
package com.muyao.wanzaihyperos.data

import com.muyao.wanzaihyperos.R

/**
 * 「感谢」那一页的数据（v3 清单 #9）。
 *
 * ## 这些字符串是从哪儿来的（业主判据：「依赖名与许可证从 build.gradle + Gradle 依赖报告取，不凭记忆写」）
 *
 * 1. 名单 = `./gradlew :app:dependencies --configuration debugRuntimeClasspath` 的**直接依赖**，
 *    版本号取**解析后**的那个（`lifecycle 2.9.4 -> 2.11.0` 这种要写 2.11.0，那才是真正打进包里的）。
 * 2. 许可证 = 逐个抓该坐标在 Maven Central / Google Maven 上的 **`.pom`**，
 *    读它的 `<licenses><name>`。POM 里没有 `<license>` 段的（zxing），照实写"未单列"，
 *    不拿记忆补一个名字上去。
 * 3. 改写的代码（`ui/design/liquid/` 里那些 "Adapted from Kyant0/AndroidLiquidGlass"）
 *    单独一栏 —— 那是**衍生作品**的署名义务，比依赖更要紧。
 *
 * ⚠️ 这一页**不许手填**：升级依赖后重新生成，并让 `CreditsTest` 与 Gradle 报告对齐。
 */
data class Credit(
    val name: String,
    /** Maven 坐标 `group:artifact`。 */
    val coordinate: String,
    val version: String,
    val license: String,
)

object Credits {

    /** Apache-2.0 的简写：POM 里两种写法都有，界面上统一成一句人话。 */
    private const val APACHE = "Apache License 2.0"

    /** 本项目原始署名与许可证口径（由数据层统一持有，供开源许可页低调渲染）。 */
    const val projectAttribution: String =
        "Original project by TvTjiesen · github.com/TvTjiesen/wanzai-hyperos ($APACHE · NOTICE)"

    val dependencies: List<Credit>
        get() = listOf(
        Credit("Kotlin Standard Library", "org.jetbrains.kotlin:kotlin-stdlib", "2.4.20", APACHE),
        Credit("AndroidX Core KTX", "androidx.core:core-ktx", "1.18.0", APACHE),
        Credit("AndroidX Lifecycle Runtime KTX", "androidx.lifecycle:lifecycle-runtime-ktx", "2.11.0", APACHE),
        Credit("AndroidX Lifecycle ViewModel Compose", "androidx.lifecycle:lifecycle-viewmodel-compose", "2.11.0", APACHE),
        Credit("AndroidX Activity Compose", "androidx.activity:activity-compose", "1.13.0", APACHE),
        Credit("AndroidX Window", "androidx.window:window", "1.4.0", APACHE),
        Credit("Miuix UI", "top.yukonga.miuix.kmp:miuix-ui-android", "0.9.4", APACHE),
        Credit("Miuix Preference", "top.yukonga.miuix.kmp:miuix-preference-android", "0.9.4", APACHE),
        Credit("Miuix Icons", "top.yukonga.miuix.kmp:miuix-icons-android", "0.9.4", APACHE),
        Credit("Miuix Nav", "top.yukonga.miuix.kmp:miuix-nav-android", "0.9.4", APACHE),
        Credit("Miuix Blur", "top.yukonga.miuix.kmp:miuix-blur-android", "0.9.4", APACHE),
        Credit(AppI18n.s(R.string.i18n_data_0001), "io.github.kyant0:backdrop", "2.0.1", APACHE),
        Credit("kotlinx coroutines", "org.jetbrains.kotlinx:kotlinx-coroutines-android", "1.10.2", APACHE),
        Credit("kotlinx serialization JSON", "org.jetbrains.kotlinx:kotlinx-serialization-json", "1.11.0", APACHE),
        Credit("OkHttp", "com.squareup.okhttp3:okhttp", "5.1.0", APACHE),
        Credit("AndroidX Camera Core", "androidx.camera:camera-core", "1.4.2", AppI18n.f(R.string.i18n_data_0002, APACHE)),
        Credit("AndroidX Camera Camera2", "androidx.camera:camera-camera2", "1.4.2", APACHE),
        Credit("AndroidX Camera Lifecycle", "androidx.camera:camera-lifecycle", "1.4.2", APACHE),
        Credit("AndroidX Camera View", "androidx.camera:camera-view", "1.4.2", APACHE),
        Credit("ZXing Core", "com.google.zxing:core", "3.5.3", AppI18n.s(R.string.i18n_data_0003)),
    )

    /**
     * **改写自**别人的源码 —— 不是依赖，但必须署名。
     * 依据是这些文件自己的档头注释，不是我印象里的出处。
     */
    val derived: List<Credit>
        get() = listOf(
        Credit(
            name = AppI18n.s(R.string.i18n_data_0004),
            coordinate = "github.com/NEORUAA/Glasmio",
            version = AppI18n.s(R.string.i18n_data_0005),
            license = APACHE,
        ),
        Credit(
            name = AppI18n.s(R.string.i18n_data_0006),
            coordinate = "github.com/Kyant0/AndroidLiquidGlass",
            version = AppI18n.s(R.string.i18n_data_0007),
            license = APACHE,
        ),
        // AI 小球的表情向量与动画参数来自这个引擎（`ui/design/ai/AiBallState.kt:6`
        // 与 `ui/design/ai/AiBall.kt:68` 的档头注释写明"MIT，未改一行"）。
        // 2026-11-08 对稿发现：署名只躺在源码注释里 —— MIT 要求随分发保留，
        // 用户与商店审核都看不到，所以补进这一栏。
        Credit(
            name = AppI18n.s(R.string.i18n_data_0008),
            coordinate = "github.com/tycoding/grok-ball",
            version = AppI18n.s(R.string.i18n_data_0009),
            license = AppI18n.s(R.string.i18n_data_0010),
        ),
    )

    /**
     * 随包字体。
     *
     * ⚠️ 这里**只写我们确实知道的事实**，两家的处境不一样，所以两条的写法也不一样：
     *
     * - **MiSans**：仓库里放了 4 个字重的 ttf，而**授权文本没有随包存放** ——
     *   所以这一条不声明任何许可证名字，等业主把官方授权页/许可原文放进包内之后再补。
     * - **HarmonyOS Sans**：官方发行版 ttf 与《HarmonyOS Sans Fonts License Agreement》
     *   原文**都已经随包**（`assets/licenses/HarmonyOS_Sans_LICENSE.txt`），
     *   版权与协议名照原文写死，不需要"等以后补"。
     *
     * 两条都进了「设置 › 关于柒合院 › 开源与字体许可」（[Credit] 由 `LicensesPage` 逐条渲染），
     * 所以随包字体这件事在界面上是**看得见**的，不是只躺在源码注释里。
     */
    val fonts: List<Credit>
        get() = listOf(
        Credit(
            name = AppI18n.s(R.string.i18n_data_0011),
            coordinate = "app/src/main/res/font/misans_*.ttf",
            version = AppI18n.s(R.string.i18n_data_0012),
            license = AppI18n.s(R.string.i18n_data_0013),
        ),
        // HarmonyOS Sans 走的是华为官方发行版：**未修改**随包分发，许可原文一起进包，
        // 所以这里能照原文写出协议名与版权行（不是猜的名字）。
        Credit(
            name = AppI18n.s(R.string.i18n_data_0014),
            coordinate = "app/src/main/res/font/harmonyos_sans_sc_*.ttf",
            version = AppI18n.s(R.string.i18n_data_0015),
            license = AppI18n.s(R.string.i18n_data_0016),
        ),
    )
}

/**
 * 关于页要挂的两个外链（v3 #9：GitHub 项目地址 + 酷安主页）。
 *
 * ★ 两个都**留空**，因为业主还没定：仓库名与可见性由他决定（#14 明文），
 *   酷安主页他也还没给。这里写一个猜的域名，界面上就是一条打不开的死链，
 *   比"暂时没填"更糟。空着 ⇒ [com.muyao.wanzaihyperos.ui.about.AboutPage] 会把那一行
 *   显示成「尚未填写」并且不可点。
 */
object AboutLinks {
    /**
     * 他的 GitHub **主页**（业主 2026-10-23 给的身份：`TvTjiesen`，来源
     * `hzr/app/src/main/kotlin/xyz/nextalone/hyperzoomring/util/Links.kt:13-15`）。
     *
     * ⚠️ 那条来源给的是 **OmniRing（另一个 App）的仓库**；本 App 自己的库还没建（B4-09），
     * 这里指主页 ⇒ 打开是真页面，也不会把“这是本 App 的源码”说成假话。
     * B4-09 建完库把它换成仓库地址即可（`CreditsTest` 守着“非空且 https”）。
     */
    const val github = "https://github.com/TvTjiesen"

    /**
     * 本 App 自己的仓库（业主 2026-11-09：「保留原项目的 github 地址」）。
     *
     * 值取自工程 git remote `origin`：`git remote -v` 实得
     * `https://github.com/TvTjiesen/wanzai-hyperos.git`。仓库当前是**私有**的
     * （匿名 curl 得 404），业主自己登录后能打开；这里不猜别的地址，也不改包名。
     */
    const val repo = "https://github.com/TvTjiesen/wanzai-hyperos"

    /** 他的酷安主页（同一处来源）。 */
    const val coolapk = "https://www.coolapk.com/u/22174009"

    /** 爱发电主页链接；作者正式提供前保持为空，绝不编造收款链接或二维码。 */
    const val afdianUrl = ""

    /** 问题反馈 GitHub Issues 入口。 */
    const val feedbackIssuesUrl = "https://github.com/TvTjiesen/wanzai-hyperos/issues"
}
