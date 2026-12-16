package com.muyao.wanzaihyperos.data.zy

/**
 * 智云课堂首次真实登录后的同步引导策略（方案 A：显式一键 WebView 官方登录交接）。
 *
 * 安全边界：
 * - 不从 OkHttp CookieJar 抽取、复制或注入任何 CAS Cookie 到 WebView CookieManager；
 * - 不保存或回放明文账号密码；
 * - 仅打开官方已验证的智云课堂入口，让用户在可见 WebView 中走学校官方统一身份认证完成一次同步。
 */
object ZyFirstLoginSync {
    /** 与 [com.muyao.wanzaihyperos.ui.zy.ZyPage] 保持完全一致的官方已验证登录入口。 */
    const val LOGIN_URL: String =
        "${ZyEngine.BASE}/#/pages/liveCourse/index?tenant_code=${ZyEngine.TENANT}"

    /**
     * 仅在「首次真实统一身份认证登录成功」时返回 true：
     * - 演示模式（[demoMode]）绝不弹出；
     * - 跳过登录（[skipped]）绝不弹出；
     * - 本次登录会话已提示过（[alreadyPrompted]）绝不重复打扰；退出登录后重置为 false。
     */
    fun shouldPromptAfterLogin(
        demoMode: Boolean,
        skipped: Boolean,
        alreadyPrompted: Boolean,
    ): Boolean = !demoMode && !skipped && !alreadyPrompted
}
