# STATUS.md — 柒合院（WanzaiHyperOS）项目状态板

> **维护规则**：仅由总大脑在每次里程碑推进或验证完成后更新顶部快照；严禁在根目录另建散落进度 `.md`。
> 严格区分**已有实测/历史证据**与**待验/未解决项**，不得以历史记录替代最新候选回归。

---

- **v1.0.19 正式版更新（2026-12-31，Release `17488F53...`，`com.muyao.wanzaihyperos` `versionCode=22`）**：
  - **独立代码审计 11 项问题修复（Must-Fix #1–#5 + Should-Fix #6/#7/#10/#11/#12/#13）**：
    1. **#1 二级页居中容器重叠/越界修复**：[AboutPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/about/AboutPage.kt) 与 [AccountsPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AccountsPage.kt) 在 `WanzaiCenteredContent`（`Box`）内补齐内层 `Column(Modifier.fillMaxWidth())`，并修正 `AccountsPage.kt` 提前闭合大括号导致列表与退出登录块掉出居中容器的缺陷。
    2. **#2/#3 折叠屏双栏课表空态门控与课程放大原点修复**：[TimetableSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/TimetableSectionPage.kt) 将 `dualPaneReady` 收紧为 `windowLayout.isDualPane && jwVerdict !in {IN_FLIGHT, NOT_STARTED, NO_CONCLUSION} && jwState is ListState.Content && stripTargetWeek != null`，杜绝未登录/失败时误报「第 0 周 / 无课」；`SlotZoomOverlay` 补齐 `TransformOrigin(0f, 0f)`，修复展开动画偏离被点课程格的问题。
    3. **#4 双栏消息详情移除错误域名并接通原生操作 Sheet**：[NotifySectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/NotifySectionPage.kt) 移除三处硬编码 `https://cjh52.zju.edu.cn`，改为点击按钮直接呼起原生 `ActivityDetailSheet` / `LectureDetailSheet` / `LabourDetailSheet` 执行报名与查看；公告正文按 `selectedBroadcast.id` 匹配并经 `PortalBroadcastParser.plainText(...)` 去 HTML 标签。
    4. **#5 外屏底栏平滑滚动收折与生产辅助函数**：[IosChrome.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/IosChrome.kt) 修复 `reportBottomBarScroll` 在顶部 `48dp` 内清零向下滚动累加器导致慢滑失灵的问题，抽出唯一生产函数 `shouldCompactBottomBar(...)` 接入 [WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt)，并在 [GlassBarCollapseTest.kt](app/src/test/java/com/muyao/wanzaihyperos/ui/design/liquid/GlassBarCollapseTest.kt) 补齐慢滑累加与生产函数真断言。
    5. **#6/#7/#10/#11/#12 体验与视觉止血**：[HomeSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt) 修正浮动标题淡出；[HomeSky.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/home/HomeSky.kt) 将明度参与底边混色，并把双栏右缘 `DstIn` 放在壁纸模糊和下拉模糊之后的独立离屏层内，保留左缘；[SpringMotion.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/SpringMotion.kt) 全可见窗口按 key 匹配，复用历史偏移缓冲区，跨两项及 Compose 原地复用测量对象仍按 `prev - curr` 算位移；双栏消息选择状态、公告严格 ID 匹配与过期登录入口、主题分隔线、系统触感修正保留。
    6. **#13 ABBA 性能验收工具**：本地 `verify_v19_abba_clean.ps1` 按表头与纳秒值域校验周期，兼容两列错位与 Android 17 `Flags = 32` 实机转储；双独立优化测试包 `.bench.a` / `.bench.b` 已构建验签。
  - **宿主验证与正式包校验（已验证事实）**：`git -c core.whitespace=cr-at-eol diff --check` 通过；全量 `:app:testDebugUnitTest --offline` **260 套件、1,804 项，1,792 通过、12 跳过、0 失败/错误**；`:app:assembleRelease` 与 v2 验签通过。正式签名包 `app/build/outputs/apk/release/app-release.apk`（`versionName = 1.0.19`，`versionCode = 22`，`57,165,281 B`，SHA-256 `17488F5340E9575F6163767E7764D26462EFFE9B05121EBDEDAA3585E670640E`）。
  - **折叠屏双屏真机验收（已验证事实，10/11 PASS）**：
    - **内屏横屏（`2364×1672`）7/8 PASS**：`HomeSky` 双栏右缘 `DstIn` 羽化自然无接缝/无模糊渗出；课表双栏对齐无「第 0 周」；消息双栏详情纯文本无原始 HTML 标签；设置双栏平衡与内嵌 60dp 小球；`AccountsPage` 与 `ThemeSettings` `760dp` 居中无重叠；已知轻度待修：`AboutPage` 顶部刷新提示条宽于 `760dp` 居中列（主体内容居中无重叠）。
    - **物理外屏（`1168×1712`）3/3 PASS**：首页左缘完整无误淡出，Glasmio 悬浮底栏与独立设置球零圆角切角；慢滑（`>72dp`）触发自动收折为单图标玻璃球 + `48dp` 设置球同基线对齐，短回滑（`>16dp`）完整展开。
    - **已跳过边界**：经用户确认，跳过 `.bench.a/.bench.b` 实机成对 ABBA 采样与 `ScrollMotionUiTest`，直接放行发布 `v1.0.19`。

  进度总报：总进度 95%（本轮实打实 +8%｜███████████████████░）

  | 交付阶段 | 权重 | 最新进度 | 变化 | 现状说明 |
  |---|---:|---:|---:|---|
  | 蓝图与双架构师共识 | 15% | 100% | — | 范围不变 |
  | Sprint 1 核心重构与 P0 止血 | 35% | 100% | +5% | 宿主 1,792/1,792 + 真机双屏通过 |
  | Sprint 2 底栏收折与宽屏居中 | 25% | 95% | +10% | 外屏慢滑收折 3/3 PASS，`AboutPage` 顶条轻度待修 |
  | ABBA 性能验收脚本与实测 | 15% | 70% | +10% | 双测试包与脚本就绪，经用户确认跳过实机对照 |
  | 打包与双渠道发布 | 10% | 100% | +20% | `v1.0.19` 提交、GitHub Release 与微信推送完成 |

- **v1.0.18 正式版更新（2026-12-31，Release `6C0CD100...`，`com.muyao.wanzaihyperos` `versionCode=21`）**：
  - **Sprint 2（外屏底栏自动收折 + Apple-HIG `760dp` 二级页居中 + A10 派生状态与双栏平衡）**：
    1. **外屏/窄屏 Glasmio 底栏自动收折与第 5 颗设置球同步紧凑态（Codex 硬修正 03）**：[IosChrome.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/IosChrome.kt)、[PageChromePilot.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/PageChromePilot.kt) 与 [HomeSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt) 接通向下滚动（`> 72dp`）收折与回滚（`> 16dp`）/回顶/切页/打开搜索立即展开的状态机；[GlassBar.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/GlassBar.kt) 与 [WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt) 将真实 `compactProgress` 与 `onExpand` 接入 `GlasmioNavigationBar`，第 5 颗独立设置球同步从 `62dp` 平滑缩放至 `48dp` 并保持 `18dp` 外屏圆角安全留白（设置页与减动效模式保持常驻展开）；新增 [GlassBarCollapseTest.kt](app/src/test/java/com/muyao/wanzaihyperos/ui/design/liquid/GlassBarCollapseTest.kt)。
    2. **二级页 `760dp` 居中宽约束 + `springListEntrance` 减分配（A6）**：[AdaptivePaneLayout.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/AdaptivePaneLayout.kt) 新增 `WanzaiCenteredContent(maxWidth = 760.dp)` 并接入 [AppearancePage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppearancePage.kt)、[AccountsPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AccountsPage.kt)、[AboutPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/about/AboutPage.kt)、[FeedbackPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/about/FeedbackPage.kt)（新增 [AdaptiveCenteredContentTest.kt](app/src/test/java/com/muyao/wanzaihyperos/ui/design/AdaptiveCenteredContentTest.kt)）；[SpringMotion.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/SpringMotion.kt) 对 `index >= 8` 与滚动期增加早退路径，减少离屏协程与 `Animatable` 分配。
    3. **A10 派生状态提升与设置页双栏平衡**：[SettingsSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/SettingsSectionPage.kt) 在双栏模式将「学习与提醒」迁至右栏「更多」上方以平衡左右高度（单栏/外屏通过 `showSecondary` 保持完整展示）并记忆化提醒副标题；[AppsSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppsSectionPage.kt) 与 [HomeSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt) 将分组/过滤/卡片派生列表提升至 `@Composable` `remember(...)` 消除滚动期重复分配。
  - **宿主验证与正式包校验（已验证事实）**：Sprint 2 全部新增与守卫单测套件 `117/117` 通过（含 `GlassBarCollapseTest`、`AdaptiveCenteredContentTest`、`SettingsBallFactsTest`、`GlassModeWiringTest`、`PageBottomInsetTest`、`SectionPagerWiringTest`、`HomeSky`、`CommonApps`、`NotifyDetail`）；`:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 全绿；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.18`，`versionCode=21`，`57,165,281 B`，SHA-256 `6C0CD100B8814BB95B2847EF3067517B7838397E9D31A4ABCFC0122C22275077`），`apksigner verify` v2 签名通过。
  - **折叠屏双屏真机验收（已验证事实）**：
    - **外屏自动收折与回弹 PASS**：物理外屏（`1168×1712`）实拍展开 → 下滑收折（左侧 4 键主胶囊收折为单图标玻璃球 + 右侧设置球同步缩至 `48dp` 同基线对齐、零切角）→ 回滑完整展开 3 帧全 PASS。
    - **单栏设置、内屏双栏平衡与 `760dp` 居中页 PASS**：外屏单栏设置完整展示「账号与连接 / 外观 / 学习与提醒」；内屏（`2364×1672`）设置页左右双栏高度平衡、右上角搜索球无碰撞；`主题设置` 在宽屏下呈对称 `760dp` 居中列。

- **v1.0.17 正式版更新（2026-12-30，Release `08E0EE46...`，`com.muyao.wanzaihyperos` `versionCode=20`）**：
  - **Sprint 1（双架构师共识 4 路零冲突并行重构 · 全部 P0 止血落地 + 2 处真机双屏热修）**：
    1. **包 1（安全区 + 外屏安全底栏 + Pager 热路径）**：[AdaptiveLayout.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/AdaptiveLayout.kt) 强制 `widthDp < 480dp` 窄屏与 `PASSPORT` 外屏走 `FLOATING_BOTTOM` 常驻底栏（释放 `72dp` 横向宽度至 `392.7dp`），统一 `62dp` `NavigationBarSurfaceHeight` 高度源；[GlassBar.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/GlassBar.kt) 在关闭悬浮导航时保持 `18dp` 水平安全留白防外屏 `56dp` 右下圆角切角；[PageChromePilot.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/PageChromePilot.kt) / [IosChrome.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/IosChrome.kt) / [GlasmioSearchButton.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/GlasmioSearchButton.kt) 纳入 `statusBarsIgnoringVisibility` + `displayCutout` 根治顶栏/搜索球/挖孔碰撞、移除搜索球重复 `statusBarTopPadding()` 压扁并保持双栏折叠标题左栏居中而搜索球归位全屏右上角；[GlassNavRail.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/GlassNavRail.kt) 修正亮色角标前景与同心尺寸；[WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt) 降低 Pager 组合期 `currentPageOffsetFraction` 读取、使 `shellSampleReady` 随几何 `revision` 失效两帧预热并恢复 `IosTopBar` 全宽承载右上角搜索球。
    2. **包 2（首页 120Hz 回拉性能 + 无接缝壁纸 + 对比度与双栏平衡）**：[HomeSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt) 与 [HomeSky.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/home/HomeSky.kt) 将下拉拉伸改为单层 `HomeSky` + `graphicsLayer` 顶锚点缩放、缓存羽化色标/`Paint`、`Offscreen + DstIn` 水平羽化（仅 `SIDE_BY_SIDE` 生效）并补齐 [AppColors.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/AppColors.kt) 动态尺寸 `pageBrush`；修复深色模式「看课表」主按钮对比度、卡肩状态衬底、`HomeFloatingHeader` 淡出区与双栏 `校园跑` 右栏平衡；[HomeDashboard.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/home/redesign/HomeDashboard.kt) 快捷磁贴统一连续圆角与省略号。
    3. **包 3（消息单选防串选 P0 + 应用双栏独立滚动与计数 + 刷新气泡方向）**：新建 [NotifyDetailSelection.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/NotifyDetailSelection.kt) 与 6 条行为单测 [NotifyDetailSelectionTest.kt](app/src/test/java/com/muyao/wanzaihyperos/ui/main/pages/NotifyDetailSelectionTest.kt)，[NotifySectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/NotifySectionPage.kt) 合并 6 份 `selected*` 为单一选择态并保留 `detailGuard` 令牌、补全双栏详情重试/文本复制/居中空态与筛选条横滑右缘渐隐；[AppsSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppsSectionPage.kt) 右栏独立 `rightListState`、修正 `原生应用` 计数为实际渲染数并统一 `commonColumns`；[RefreshStatusCapsule.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/RefreshStatusCapsule.kt) 支持 `InlineRefreshToast(ballOnEnd)` 反向展开与细边胶囊。
    4. **包 4（设置内嵌账号卡 + 课表单根节点 `WeekBoard` + `AiBall` 质感）**：[SettingsOverview.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/redesign/SettingsOverview.kt) 与 [SettingsSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/SettingsSectionPage.kt) 改为卡内嵌 60dp `AiBall` + 右缘对齐 chevron + 收紧无副标题行高；[TimetableSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/TimetableSectionPage.kt) 将 `WeekBoard` 收敛为单一根 `Column`、双栏恒定 `AdaptiveTwoPane` + 动态底部留白、`SlotZoomOverlay` 改纯 GPU `graphicsLayer` 裁剪；[AiBall.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/ai/AiBall.kt) 描边改为按球径比例缩放的高光内环并补齐深色模式球体明暗与 44dp 轻量阴影。
  - **宿主验证与正式包校验（已验证事实）**：全量 `:app:testDebugUnitTest` `1794/1794` 通过（热修后定向复跑 `AdaptiveLayout` / `SectionPager` / `Glasmio` / `PageBottomInset` / `HomeSky` / `NotifyDetail` / `SettingsPlan` / `SettingsBall` 全绿）；`:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 全绿；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.17`，`versionCode=20`，`57,148,897 B`，SHA-256 `08E0EE460FCE2D6627E3D057EEE71552BBF91D162554E9E4A012698910FF75C1`），`apksigner verify` v2 签名通过。
  - **折叠屏双屏真机验收（已验证事实）**：
    - **外屏 120Hz 首页回拉性能达标**：对比 `v1.0.16` 基线（`P50 25.4–29.5ms / P90 52.9–67.2ms / Max 87.7–95.2ms / 呈现间隔 >16ms 23.62%`），`v1.0.17` 实测 `P50 = 11.9ms`（目标 `≤12ms`）、`P90 = 15.2ms`（提速 4.4×）、`Max = 21.2ms`（降幅 4.5×）、`呈现间隔 >16ms = 6/130 (4.62%)`（目标 `<5%`）；`Slow issue draw commands` `66 → 3`，`Slow bitmap uploads` `63 → 12`。
    - **双屏视觉终检通过**：物理外屏竖屏（`1168×1712`）5 页全 PASS（Glasmio 悬浮底栏与独立设置球零 `56dp` 圆角切角、`48×48dp` 搜索球无压扁、应用页 `原生应用 6 项`、设置页内嵌 60dp 小球与对齐箭头）；物理内屏横屏（`2364×1672`）首页/课表/消息/设置全 PASS（左栏壁纸 `DstIn` 水平羽化、`校园跑` 右栏平衡、`WeekBoard` 单根节点对齐、右上角 `48×48dp` 搜索球正对右侧导航栏上方且与消息 `AiBall` 零重叠）。
    - **留待 Sprint 2（`v1.0.18`）**：外屏底栏向下浏览自动收折、10 轮 ABBA 正式性能回归、设置二级页双栏分屏与全站次级页 `maxWidth` 收敛。

- **v1.0.16 正式版更新（2026-12-30，Release `33789FA7...`，`com.muyao.wanzaihyperos` `versionCode=19`）**：
  - **本轮真机反馈精修（折叠屏内/外屏）**：
    1. **首页 AI 状态球回左 + 其余页面小球右置**：[HomeSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt) 还原首页主角小球至左上角（`TopStart`）；[IosChrome.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/IosChrome.kt) `LargeTitle`、[RefreshStatusCapsule.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/RefreshStatusCapsule.kt) `AiBallFeedbackRow`（支持 `ballOnEnd` 向左展开气泡）与 [SettingsOverview.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/redesign/SettingsOverview.kt) `SettingsConnectionCard` 在折叠屏侧栏形态下将「消息 / 应用 / 设置」三页小球统一移至右侧，贴合右手操作。
    2. **展开内屏首页壁纸仅铺左栏**：[HomeSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt) 双栏展开态将 `HomeSky` 宽度收敛至左栏（`primaryPanePx.width + 24.dp`）并对右缘做平滑背景渐隐过渡；[HomeSky.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/home/HomeSky.kt) `drawCoverBitmap` 恢复纯净单层等比铺图，彻底杜绝宽屏拉伸。
    3. **展开内屏课表重构为真双栏**：[TimetableSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/TimetableSectionPage.kt) 在 `windowLayout.isDualPane` 且有课时接入 `AdaptiveTwoPane`——左栏承载「第 N 周 + 手机比例七天条 + 选中日日程列表 + 新鲜度」，右栏承载「本周概览 + 满高 `WeekBoard` 整周课表网格」，消除宽屏巨型横向拉伸并避开右侧导航栏；同步更新 [SettingsPlanTest.kt](app/src/test/java/com/muyao/wanzaihyperos/ui/main/pages/SettingsPlanTest.kt) 并保持 `TnumOnChangingNumbersTest` 全绿。
  - **宿主验证与正式包校验（已验证事实）**：`:app:testDebugUnitTest` **`1788 tests / 0 failures / 0 errors / 12 skipped`**；`:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 全绿；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.16`，`versionCode=19`，`57,148,897 B`，SHA-256 `33789FA7EACA97F6BCD2E8DE5D03F04C2332F66C6B0813F726445FCAF19ED4E3`），`apksigner verify` v2 签名通过并已覆盖安装至小米 18 Fold。

- **v1.0.15 正式版更新（2026-12-30，Release `8FF473A9...`，`com.muyao.wanzaihyperos` `versionCode=18`）**：
  - **本轮真机实测与折叠屏精修（目标小米 18 Fold 内外屏）**：
    1. **右侧 Glasmio 原生液态玻璃侧栏**：[GlassNavRail.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/GlassNavRail.kt) 全面接入 Glasmio 原生 `navigationGlassBackground` + `rememberNavigationInnerShadows` + `DampedDragAnimation(NativeControlLensStyle.TabBarIndicator)` + `InteractiveHighlight` + 隐藏 `tabsBackdrop`（1.16× 放大折射水滴透镜），彻底移除乳白塑料感；[AdaptiveLayout.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/AdaptiveLayout.kt) 与 [WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt) 将折叠屏内屏与外屏（Passport）导航栏统一锚定至屏幕右侧（`NavigationPlacement.FLOATING_END`），并将平坦态水平折痕保持单栏不误触发 Tabletop。
    2. **首页 AI 状态球右置与双栏防挤字**：[HomeSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt) 在侧栏折叠形态下将首页 `AiBall` 移至焦点玻璃卡右上角（`Alignment.TopEnd`）并镜像卡肩文字留白，适配折叠屏右手拇指热区并避开左上顶栏模糊纱；同时在双栏模式下关闭右栏内嵌 `bentoSideBySide`，彻底消除「要处理 / 课堂签到」竖排挤字。
    3. **折叠屏壁纸防拉伸与人物构图优化**：[HomeSky.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/home/HomeSky.kt) `drawCoverBitmap` 针对宽画布竖图壁纸改为「低亮柔化环境铺底 + 等比羽化主体构图 + 人像上偏取景」，消除展开内屏 3–4× 放大拉伸与外屏人物截顶；同步提升双栏首页壁纸画布底高至 `440dp`。
    4. **课表防遮挡、主题概览自适应画幅与刷新胶囊防裁切**：[TimetableSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/TimetableSectionPage.kt) 为右侧悬浮侧栏预留完整 `railWidthDp + 14.dp` 右边距，解决「今天 | 整周」与周五课列被侧栏遮挡；[ThemeSettingsComponents.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/ThemeSettingsComponents.kt) `PhoneThemePreview` 按当前折叠屏窗口与快照真实宽高比自适应横屏/方屏外框，不再腰斩双栏首页预览；[RefreshStatusCapsule.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/RefreshStatusCapsule.kt) 为 `InlineRefreshToast` 补齐 `heightIn(min = 34.dp)` 垂直居中容器防止外屏汉字上下裁切；[DeviceCapability.kt](app/src/main/java/com/muyao/wanzaihyperos/data/DeviceCapability.kt) 补齐 `2608BPX34C` → `Xiaomi 18 Fold` 映射。
  - **宿主验证与正式包校验（已验证事实）**：`:app:testDebugUnitTest` **`1788 tests / 0 failures / 0 errors / 12 skipped`**（全量绿灯）；`:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 全绿；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.15`，`versionCode=18`，`57,132,513 B`，SHA-256 `8FF473A95DC6E5CB9DAB5E41BB112B1A522BB6F1E71886BE1CBE81AF78C84C93`），`apksigner verify` v2 签名通过并已覆盖安装至小米 18 Fold（外屏刷新气泡与右侧 Glasmio 侧栏已实机验证，内屏壁纸/课表/主题概览/右侧小球待展开屏幕目测复核）。

- **v1.0.14 正式版更新（2026-12-29，Release `4601A2A8...`，`com.muyao.wanzaihyperos` `versionCode=17`）**：
  - **本轮架构纠偏（按 Apple iPhone Duo iOS 27 HIG 与 Codex 架构蓝图重构）**：
    1. **四维正交折叠屏/平板几何与零越界折痕避让**：[AdaptiveLayout.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/AdaptiveLayout.kt) 与新建 [AdaptivePaneLayout.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/AdaptivePaneLayout.kt) 将窗口拆为 `COMPACT / PASSPORT / FOLD_INNER / TABLET` × 姿态 × 导航锚点 × 分栏模式，统一以 `LocalDensity` 与根局部像素坐标计算 `FoldingFeature` 折痕 `±12dp` 保护带（含零宽柔性折痕与水平 Tabletop），并通过 `LocalWanzaiContentInsets` 统一分发侧栏/底栏留白，`AdaptiveTwoPane` 改为物理 `IntRect` 精确测量放置与裁剪。
    2. **真 Glasmio 液态玻璃侧栏 + 全画幅单一 `shellBackdrop`**：[WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt) 移除 Pager/顶栏 `92.dp` padding 错位与按页切换的 `activeBackdrop`，改为唯一全画幅 `shellBackdrop`（`reuseContent = true`）并修正 `LocalNavBarVisible = !windowLayout.useNavigationRail`；[GlassNavRail.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/GlassNavRail.kt) 全面切入 Glasmio `GlassSurface`（登记为 `GlassSurfaceId.NavRailContainer`）+ 新建 [GlasmioBloomStroke.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/glass/GlasmioBloomStroke.kt) 透明双光源高光叠加层 + 自适应高度与滑动选中胶囊；[GlassBar.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/GlassBar.kt) 修正外部 `widthIn` 修饰符顺序并将磁吸间隙读取迁入 `layout` 阶段；[IosChrome.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/IosChrome.kt) 与 [TopVeil.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/TopVeil.kt) 修复 `topBlur = 0` 误回退 `14dp` 并将渐变纱重组隔离至 `IosTopBarVeil`。
    3. **统一 Tab 切换与 `PageChrome` 单一真源状态机**：新建 [SectionNavigationState.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/SectionNavigationState.kt) 与 [ShellChromePolicy.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/ShellChromePolicy.kt)，以单一 `reduceSectionNavigation()` 接管底栏/侧栏/手势/返回/外部跳转与折叠几何变化，消除双跳与状态竞态，仅 `settled` 页拥有 Chrome 与活跃生命周期；`HomePreviewSnapshotKey` 纳入窗口尺寸与布局签名并加单飞防重入。
    4. **五大核心页面真双栏与侧栏安全留白**：[NotifySectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/NotifySectionPage.kt) 落地真 Master-Detail（宽屏右侧常驻详情 Pane，折叠无缝切回底部 Sheet）；[HomeSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt)、[TimetableSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/TimetableSectionPage.kt)（侧栏/双栏禁用越界 `fullBleedHorizontal`）、[SettingsSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/SettingsSectionPage.kt) 与 [AppsSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppsSectionPage.kt) 全部接入 `LocalWanzaiContentInsets`、`AdaptiveTwoPane` 与统一滚动上报。
    5. **小米玄戒 `XRING O3` 精确识别**：[DeviceCapability.kt](app/src/main/java/com/muyao/wanzaihyperos/data/DeviceCapability.kt) 新增严格词边界 `XringChip` 解析器覆盖 `XRING O3 / xr03`（归类 `FLAGSHIP_8E_PLUS` → `HIGH / liquid / max`）、收紧 `Xiaomi 18 Fold` 正则并新增进程级 `inspectCached()`，补齐正反向防误命中单测。
  - **宿主验证与正式包校验（已验证事实）**：`git -c core.whitespace=cr-at-eol diff --check` 通过；`:app:testDebugUnitTest` **`1788 tests / 0 failures / 0 errors / 12 skipped`**（全量绿灯，含新建 `SectionNavigationReducerTest` 与升级后的 `AdaptiveLayoutTest` / `DeviceCapabilityTest` / `GlassModeWiringTest` / `SectionPagerWiringTest`）；`:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 全绿；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.14`，`versionCode=17`，`57,132,513 B`，SHA-256 `4601A2A81468096D71BBD5DDC2E2CEFA80234179100F5A3FBD16870F28B2AB66`），`apksigner verify` v2 签名通过。
  - **待真机验收边界**：本轮发包时未接入小米 18 Fold 真机，折叠屏内/外屏实际 `WindowMetrics`、折痕像素避让、侧栏真液态折射与 120Hz ABBA 帧率待装机实测复核。

- **v1.0.13 正式版更新（2026-12-29，Release `D54D3C79...`，`com.muyao.wanzaihyperos` `versionCode=16`）**：
  - **本轮变更**：
    1. **全 App 流畅度 6 处核心掉帧优化**：[WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt) 合并顶栏/搜索/底栏共用单一 `rememberCombinedBackdrop`、在列表滚动与翻页期间暂停 `LocalBackdropLuminanceSamplingEnabled`（停稳后 120ms 恢复）并将 `HorizontalPager` 设为 `beyondViewportPageCount = 1`（离屏页严格保持 `LocalPageActive/Visible = false`）；[GlassBar.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/GlassBar.kt) 缓存底栏 `GlasmioTabItem<Int>` 列表与图标资源并收紧 proximity 读取；[TopVeil.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/TopVeil.kt) 将前 48dp 滚动进度量化为 24 档减少无效重组；[PageBackdrop.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/PageBackdrop.kt) 按 `Class<*>` 缓存反射 `getLayerCoordinates` 方法。
    2. **平板与折叠屏（iPhone Duo 规范，目标小米 18 Fold）三态自适应适配**：[AndroidManifest.xml](app/src/main/AndroidManifest.xml) 为 `MainActivity` 声明 `configChanges` 与 `resizeableActivity="true"`（折叠/展开不重启丢状态）；引入 `androidx.window:window:1.4.0`（同步登记至 [Credits.kt](app/src/main/java/com/muyao/wanzaihyperos/data/Credits.kt)）；新建 [AdaptiveLayout.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/AdaptiveLayout.kt) 与 [GlassNavRail.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/GlassNavRail.kt)，在 [WanzaiRoot.kt](app/src/main/java/com/muyao/wanzaihyperos/WanzaiRoot.kt) 挂载 `ProvideWanzaiWindowLayout`（铰链 `FoldingFeature` 检测），于 [WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt) 落地三态导航（`<600dp` 手机原样、`600–839dp` 折叠屏居中 520dp 悬浮 Dock、`>=840dp` 平板左侧 76dp 悬浮侧栏），并接入 [HomeSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt)（宽屏居中 + 铰链安全双列 Bento）、[NotifySectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/NotifySectionPage.kt)、[TimetableSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/TimetableSectionPage.kt)、[SettingsSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/SettingsSectionPage.kt)。
    3. **玄戒（XRING）全系芯片与小米 18 Fold 识别**：[DeviceCapability.kt](app/src/main/java/com/muyao/wanzaihyperos/data/DeviceCapability.kt) 新增 `ro.soc.manufacturer`、`ro.boot.hardware`、`ro.product.vendor.device` 与 `/proc/cpuinfo` 只读解析兜底，覆盖玄戒 `O2 Pro / O2S / O2 / O1S / O1 / T1`、紧凑代号（`xringo2`/`xr02`）及通用 `xring` 旗舰归类（`SocTier.FLAGSHIP_8E_PLUS`），补齐 `Xiaomi 18 Fold` 机型映射与 [DeviceCapabilityTest.kt](app/src/test/java/com/muyao/wanzaihyperos/data/DeviceCapabilityTest.kt)、[AdaptiveLayoutTest.kt](app/src/test/java/com/muyao/wanzaihyperos/ui/design/AdaptiveLayoutTest.kt) 单测。
  - **宿主验证与正式包校验（已验证事实）**：`git -c core.whitespace=cr-at-eol diff --check` 通过；JVM 单元测试 `256 suites / 1780 tests`（所有变动相关套件及 1779/1780 项在全量中通过，未改动的 `HzcuTronclassLoginTest` 在大套件并发下偶发回环超时但清代理单独运行全绿，12 skipped）；`:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 全绿；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.13`，`versionCode=16`，`57,083,361 B`，SHA-256 `D54D3C79D5A36E55ADDECA826FDECF2135FBCF749DC8F39091AC5CEC985C96DE`），`apksigner verify` v2 签名通过。
  - **待真机验收边界**：本轮发布时未接入小米 18 Fold 真机，折叠屏内屏开合连续性、玄戒芯片精确 `ro.soc.model` 字符串、以及流畅度改后 `gfxinfo` ABBA 实测待用户装机后实测复核。

- **v1.0.12 正式版更新（2026-12-25，Release `D9AB0D45...`，`com.muyao.wanzaihyperos` `versionCode=15`）**：
  - **本轮变更**：
    1. **系统公告默认折叠为近 5 条并支持一键展开/收起**：[NotifyBroadcast.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/redesign/NotifyBroadcast.kt) 新增 `DEFAULT_BROADCAST_LIMIT = 5` 与 `expanded` / `onToggleExpanded` 参数，超过 5 条时渲染全宽胶囊 `展开全部 ›` / `收起 ›`（复用多语言资源 `i18n_main_0113` / `i18n_main_0114`），并在 [NotifySectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/NotifySectionPage.kt) 以 `rememberSaveable` 持有展开态，使最新校园新闻直接出现在首屏视野附近。
    2. **统一「公告」页标题层级**：[NotifySectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/NotifySectionPage.kt) 为 `GroupHead` 新增 `prominent` 参数，在 `新闻` 分组头去掉弱化圆点并对齐 `系统公告` 的 `Type.body` / `SemiBold` / `onBackground` 视觉层级。
    3. **刷新状态气泡改单行显示**：[RefreshStatusCapsule.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/RefreshStatusCapsule.kt) 将 `InlineRefreshToast` 设为 `maxLines = 1, softWrap = false, widthIn(max = 220.dp)`；[IosChrome.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/IosChrome.kt) 将 `AiBallFeedbackRow` `maxWidth` 提至 `192.dp` 并为大标题加 `maxLines = 1`。
  - **宿主验证与正式包校验（已验证事实）**：`git -c core.whitespace=cr-at-eol diff --check` 通过；`:app:testDebugUnitTest` **`255 suites / 1775 tests / 0 failures / 0 errors / 12 skipped`**；`:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 全绿；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.12`，`versionCode=15`，`57,050,553 B`，SHA-256 `D9AB0D45D3434EAE456ED6A016FF1301288C8DA126D0AF1BEFAB5EF8CFBA4446`），`apksigner verify` v2 签名通过。
  - **真机实测与待微调观察**：测试机无损覆盖升级 `v1.0.12`（保留登录态，`0` 崩溃），3 屏实拍与独立视觉审阅确认：默认仅显示近 5 条系统公告、`展开全部 ›` 胶囊点击正常展开 2025 历史公告、`新闻` 标题层级与 `系统公告` 一致无圆点、刷新气泡单行完整呈现无折字；遗留 2 处轻微视觉观察：窄屏下气泡展开态使 `校园消息` 右缘贴近搜索按钮（约 0–2px），首屏最底部 `12/23` 新闻标题受悬浮底栏轻微遮挡（轻滑即可完整查看）。

- **v1.0.11 正式版更新（2026-12-25，Release `C53A52DA...`，`com.muyao.wanzaihyperos` `versionCode=14`）**：
  - **本轮变更**：
    1. **校园新闻合并至「公告」并精简顶栏**：[NotifySectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/NotifySectionPage.kt) 将 `校园新闻`（`graph.news`）直接并入 `公告` 分页，顶栏由 4 项精简为 **`通知 | 公告 | 待处理`** 3 项（兼容保留旧 `filter == 3` 映射至公告）；新闻分组超过 1 个时在列表上方展示轻量横向分类胶囊条（`新闻动态 | 教育教学 | 科学研究 | 校务管理 | 会议通知` 等）；切换与下拉/双击刷新时同步刷新 `broadcasts` 与 `news`。
    2. **修复公告详情弹窗底部留缝**：[NotifyBroadcast.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/redesign/NotifyBroadcast.kt) 为 `DialogProperties` 补齐 `decorFitsSystemWindows = false`，使详情底弹面板完全贴合屏幕底边。
    3. **同步守卫单测**：更新 [NotifyCorrectnessTest.kt](app/src/test/java/com/muyao/wanzaihyperos/ui/main/pages/NotifyCorrectnessTest.kt)、[NotifyPillCountTest.kt](app/src/test/java/com/muyao/wanzaihyperos/ui/main/pages/NotifyPillCountTest.kt) 及 [PullToRefreshWiringTest.kt](app/src/test/java/com/muyao/wanzaihyperos/ui/PullToRefreshWiringTest.kt) 以匹配 3 项顶栏与联合刷新行为。
  - **宿主验证与正式包校验（已验证事实）**：`git -c core.whitespace=cr-at-eol diff --check` 通过；`:app:testDebugUnitTest` **`255 suites / 1775 tests / 0 failures / 0 errors / 12 skipped`**；`:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 全绿；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.11`，`versionCode=14`，`57,050,549 B`，SHA-256 `C53A52DA571994A5F04A423171B3A7EF8DD4161E325A431FB067322680190B63`），`apksigner verify` v2 签名通过。
  - **真机实测与待打磨项**：测试机无损覆盖升级 `v1.0.11`（保留登录态，`0` 崩溃），完成 4 屏实拍与独立视觉审阅：3 项顶栏（`通知 | 公告 | 待处理`）、`NotifyBroadcastSheet` 底边 100% 贴合无漏缝、`系统公告` 倒序列表、及合并后的 `校园新闻`（5 分类胶囊 + `12/23` 实时条目 + `加载更多`）均通过；留待后续可选打磨的 4 处体验细节：2021–2022 历史系统公告（含上游 `111` 测试条目）置顶将最新新闻压在下方、`• 新闻` 分组头字重弱于 `系统公告`、刷新状态气泡换行折字、以及公告详情纯文本链接高亮与横滑胶囊右缘渐隐。

- **v1.0.10 正式版更新（2026-12-25，Release `B8A446C6...`，`com.muyao.wanzaihyperos` `versionCode=13`）**：
  - **本轮变更**：
    1. **核验门户公告接口并修复 3 处确定性缺陷**：逐字对照保存的官方门户前端 `broadcast-0.txt` 确认 `/api/app/exclude/listMessageBroadcast`（`{pageindex:1, pagesize:1000}`，顶层 `rows`）与详情 `/api/app/exclude/listMessageBroadcastDetail/{id}` 接口契约未更换（另记录未接线的首页公告栏接口 `/api/app/ydmhbilllist/getbillboad` 备查）。
    2. [PortalBroadcastRepository.kt](app/src/main/java/com/muyao/wanzaihyperos/data/portal/PortalBroadcastRepository.kt)：修复 `refresh(silent = true)` 静默吞掉非 401 错误的问题，保留旧列表同时诚实上报 `lastRefreshError`。
    3. [PortalBroadcast.kt](app/src/main/java/com/muyao/wanzaihyperos/data/portal/PortalBroadcast.kt)：显式按 `sendTime` 倒序排列，杜绝服务端乱序导致旧公告置顶。
    4. [NotifyBroadcast.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/redesign/NotifyBroadcast.kt)：补齐后台刷新失败提示与重试入口；将 `navigationBarsPadding()` 移入背景面内，修复详情弹窗底部约 30dp 圆角缝隙露出底卡文字的视觉问题。
  - **宿主验证与正式包校验（已验证事实）**：`git -c core.whitespace=cr-at-eol diff --check` 通过；`:app:testDebugUnitTest` **`255 suites / 1775 tests / 0 failures / 0 errors / 12 skipped`**（新增 `PortalBroadcastParser` 倒序与 `LivePortalBroadcastRepository` 静默失败上报单测）；`:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 全绿；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.10`，`versionCode=13`，`57,050,549 B`，SHA-256 `B8A446C6F02E0C16CC8C33CFFC18122CC0519CC2D950B1AE5A5B0FC6897476C7`），`apksigner verify` v2 签名通过。
  - **装机与边界**：测试机正式包已无损覆盖升级至 `v1.0.10`（保留登录态）。

- **v1.0.9 正式版更新（2026-12-25，Release `F51EAC20...`，`com.muyao.wanzaihyperos` `versionCode=12`）**：
  - **本轮变更**：
    1. **接入「信息直达」官方接口（`direct_information_service`）**：核对 `umi.48becfea.js` 与 `app.23eb5b9c.async.js` 确认 `get_my_direct_information_list_for_app`（活跃 `finished=false` + 历史 `finished=true` 合并去重）与详情 `get_direct_information_detail_for_app`（参数名为 **`directInformationId`**，非 `id`）；在 [CampusFeedRepositories.kt](app/src/main/java/com/muyao/wanzaihyperos/data/cjh52/CampusFeedRepositories.kt) 新增 `DirectInfoItem` / `LiveDirectInfoRepository` / `DemoDirectInfoRepository`，[Cjh52Client.kt](app/src/main/java/com/muyao/wanzaihyperos/net/Cjh52Client.kt) 仅加入 2 条只读路径，新建 [DirectInfoDetailSheet.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/cjh52/DirectInfoDetailSheet.kt) 并挂载至 [AppGraph.kt](app/src/main/java/com/muyao/wanzaihyperos/app/AppGraph.kt)。实测 `bto/org_activity_service/find_my_participant_activities` 返回 HTTP 405，未接入。
    2. **简化消息页为「单层主控 + 统一时间流 + 轻量胶囊条」**：[NotifySectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/NotifySectionPage.kt) 移除第二排笨重的 48dp 分段选择器，改为轻量 `34dp` 横向胶囊条 **`全部 | 日常 | 直达 | 活动 | 讲座 | 劳动`**（字号走 `Type.summary` 符合 `TypeRatchetTest`）；默认 **`全部`** 按时间倒序混排五路通知并附带来源标签，对齐钉钉聚合阅读习惯；对齐官方 `NoticeList` 级别映射（`school`→`校级`、`college`→`院级`、`clazz`→`行政班`、`course`→`教学班`、`personal`→`个人`）。
    3. **修复 `v1.0.8` 真实数据实测的 4 个展示瑕疵**：[ActivityDetailSheet.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/cjh52/ActivityDetailSheet.kt) 与活动卡片将 `attendance` 映射为 `现场签到参与`、`0 / 0` 改为 `— / —`、时间去掉多余 `:00` 秒；[ActivityDetailSheet.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/cjh52/ActivityDetailSheet.kt)、[LabourDetailSheet.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/cjh52/LabourDetailSheet.kt) 及对应卡片对已过截止时间但后端 `state` 仍为 `published` 的条目统一标为 **`已截止`**。
  - **宿主验证与正式包校验（已验证事实）**：`git -c core.whitespace=cr-at-eol diff --check` 通过；`:app:testDebugUnitTest` **`255 suites / 1774 tests / 0 failures / 0 errors / 12 skipped`**（含新增 `LiveDirectInfoRepository` 合并去重与 `directInformationId` 单测、`LifecycleWallpaperWiringTest` `13` 处可见性订阅守卫、`TypeRatchetTest` 通过）；`:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 全绿；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.9`，`versionCode=12`，`57,050,553 B`，SHA-256 `F51EAC2099FCF4825312507A17EEA99139FC802A2F9E33C41BF7A370F5FE37FF`），`apksigner verify` v2 签名通过。
  - **装机与待验边界**：测试机正式包已无损覆盖升级至 `v1.0.9`（保留登录态）；升级完成时设备处于锁屏态（`NotificationShade`），按隐私规则未自动解锁或截屏，待用户解锁后复核 `全部` 统一时间流、`直达` 真实返回与 4 个细节修复；`v1.0.9` 中未再重测微信 ClawBot（待用户在微信刷新会话后按需补推）。

- **v1.0.8 正式版更新（2026-12-25，Release `012AA099...`，`com.muyao.wanzaihyperos` `versionCode=11`）**：
  - **真机真实数据实测根治的 3 个关键问题**：
    1. **P0：`Cjh52Signature` 哈希算法修正（彻底消除 `/dapi/v2/activity/...` HTTP 403）**：核对公开前端 `umi.48becfea.js` 源码（模块 `57735` = `SHA-256`，模块 `99045` = `SHA-512`），将 [Cjh52Signature.kt](app/src/main/java/com/muyao/wanzaihyperos/net/Cjh52Signature.kt) 从错误的双 MD5 修正为 `SHA-256(body) + SHA-512(X-QW)`，并同步更新 [Cjh52InteractionContractTest.kt](app/src/test/java/com/muyao/wanzaihyperos/data/cjh52/Cjh52InteractionContractTest.kt) 与 [CampusFeedRepositoriesTest.kt](app/src/test/java/com/muyao/wanzaihyperos/data/cjh52/CampusFeedRepositoriesTest.kt)。无凭据探针实测 `find_lectures` 从 HTTP 403 立即恢复 `HTTP 200 / code:200 / total:2704`。
    2. **校园活动列表 `key`/`kind` 字段兼容（保持 0-based 分页）**：真实列表响应返回 `"key"` 与 `"kind"`（而非 `"id"`/`"type"`），[Cjh52InteractionModels.kt](app/src/main/java/com/muyao/wanzaihyperos/data/cjh52/Cjh52InteractionModels.kt) 补齐 `key`/`kind` 兜底；结合 `umi.48becfea.js` 与实机验证确认 [CampusFeedRepositories.kt](app/src/main/java/com/muyao/wanzaihyperos/data/cjh52/CampusFeedRepositories.kt) 保持 `pageNum = 0`（此前误试 `1` 会跳过唯一首页数据）。
    3. **日常通知级别中文映射**：[NotifySectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/NotifySectionPage.kt) 新增 `noticeLevelLabel()`，将后端英文原值 `school` / `college` / `class` 映射为 `校级` / `院级` / `班级`。
  - **宿主验证与正式包校验（已验证事实）**：`git -c core.whitespace=cr-at-eol diff --check` 通过；`:app:testDebugUnitTest` **`255 suites / 1773 tests / 0 failures / 0 errors / 12 skipped`**（含 `Cjh52Signature` 确定性校验）；`:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 全绿；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.8`，`versionCode=11`，`56,993,985 B`，SHA-256 `012AA09983749B7CCB311CA0DC7B74918FA9D49DE921DD5D3334ABC8B33590FD`），`apksigner verify` v2 签名通过。
  - **真实账号只读实测与后续小优化记录**：测试机正式包升级（保留登录态，0 崩溃 / 0 ANR）完成四路真实数据验收：日常（16 条，`校级` 标签）、讲座（最新 `2026-12-14`）、校园活动（`PC义务维修` 等真实列表 + 详情弹窗）、劳动教育（`校内大型科创赛事志愿者` 等真实列表 + 详情弹窗）全部 HTTP 200 无 403 报错；未提交任何真实报名/取消。留待后续打磨的 2 个后端字段细节：活动详情 `范围` 显示英文 `attendance` / `0 / 0`，以及已过截止时间但后端 `state` 仍为 `published` 的劳动项目仍标 `可报名`。

- **v1.0.7 正式版更新（2026-12-24，Release `15029543...`，`com.muyao.wanzaihyperos` `versionCode=10`）**：
  - **本轮变更**：
    1. **消息页升级四路实时通知源（日常 / 讲座 / 活动 / 劳动）**：[NotifySectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/NotifySectionPage.kt) 将通知来源扩展为 `日常 | 讲座 | 活动 | 劳动` 四路分段选择器；新建 [CampusFeedRepositories.kt](app/src/main/java/com/muyao/wanzaihyperos/data/cjh52/CampusFeedRepositories.kt)（`LiveCampusActivityRepository` / `LiveCampusLabourRepository` + Demo 内存态实现，均支持 `OwnerSnapshotStore` 跨账号隔离磁盘快照），在 [AppGraph.kt](app/src/main/java/com/muyao/wanzaihyperos/app/AppGraph.kt) 按 lazy 属性挂载；[Cjh52Client.kt](app/src/main/java/com/muyao/wanzaihyperos/net/Cjh52Client.kt) 仅向 `RECOVERABLE_READS` 新增 2 条只读列表路径（不添加写接口）。
    2. **校园活动与劳动教育原生详情及报名/取消交互**：新建 [ActivityDetailSheet.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/cjh52/ActivityDetailSheet.kt) 与 [LabourDetailSheet.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/cjh52/LabourDetailSheet.kt)，对齐 `LectureDetailSheet` v3 视觉规范（蓝/绿/琥珀状态胶囊、双列元信息、柔和红框 `取消报名` 胶囊、二次确认弹窗、带边框反馈横幅与原站兜底）；活动需填表项引导至原站填表报名，劳动项目使用数值 `userSid` 提交 `multi_register`；[LectureDetailSheet.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/cjh52/LectureDetailSheet.kt) 补充 `onChanged` 回调，三类报名/取消成功后自动静默刷新列表；空计数统一显示 `—`。
    3. **刷新诚实度与体验优化**：[NoticeRefreshGate.kt](app/src/main/java/com/muyao/wanzaihyperos/data/portal/NoticeRefreshGate.kt) 自动刷新节流由 5 分钟缩短为 **1 分钟**；[Cjh52FeatureRepositories.kt](app/src/main/java/com/muyao/wanzaihyperos/data/cjh52/Cjh52FeatureRepositories.kt) 与 [LectureRepository.kt](app/src/main/java/com/muyao/wanzaihyperos/data/cjh52/LectureRepository.kt) 在 `silent = true` 刷新失败时不再吞错，保留旧列表同时诚实上报 `lastRefreshError`；消息页新增 2dp 顶部静默刷新细进度条（无更新时间文字、无大刷新按钮），下拉与双击状态球强制 `silent = false` 刷新；6 个 `strings.xml` 更新 `i18n_main_0262` 为「点击查看详情与报名」并新增四路标签与取消报名多语言文案。
  - **宿主验证与正式包校验（已验证事实）**：`git -c core.whitespace=cr-at-eol diff --check` 通过；`:app:testDebugUnitTest` **`255 suites / 1772 tests / 0 failures / 0 errors / 12 skipped`**（含新建 [CampusFeedRepositoriesTest.kt](app/src/test/java/com/muyao/wanzaihyperos/data/cjh52/CampusFeedRepositoriesTest.kt) 及同步的 4 个守卫测试）；`:app:assembleDemo` + `:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 全绿；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.7`，`versionCode=10`，`57,010,369 B`，SHA-256 `15029543D35BC41E4764F8D0F5389A850B35F0071D83E937C26345BFEDC8C079`），`apksigner verify` v2 签名校验通过。
  - **真机实测与待验边界**：隔离 `.demo` 包在测试机（Android 17 / API 37）完成四路通知切换、活动免填表报名/需填表跳转、劳动报名与取消等 8 屏实拍与独立视觉审计（7 PASS / 1 MINOR 确认为交互后 `取消成功` 横幅，0 崩溃 / 0 ANR）；真实账号线上 CJH52 实时数据与写操作待用户在正式包登录复核。

- **v1.0.6 正式版更新（2026-12-24，Release `59fd2420...`，`com.muyao.wanzaihyperos` `versionCode=9`）**：
  - **本轮变更**：
    1. **正式版重新合并内置演示数据 + 登录防重入**：[build.gradle.kts](app/build.gradle.kts) 将 `DEMO_STANDALONE` 置为 `true`；未登录状态在 [LoginPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/login/LoginPage.kt) 底部提供「体验完整 Demo」入口，已登录账号在 [WanzaiRoot.kt](app/src/main/java/com/muyao/wanzaihyperos/WanzaiRoot.kt) 自动跳过重登且禁用演示入口。
    2. **接入 CJH52 请求签名与通知互动契约**：[Cjh52Client.kt](app/src/main/java/com/muyao/wanzaihyperos/net/Cjh52Client.kt) 接入 `Cjh52Signature`（`X-BD`/`X-XW`/`X-QW`）并仅将 13 条只读路径加入 `RECOVERABLE_READS`；[Lecture.kt](app/src/main/java/com/muyao/wanzaihyperos/data/cjh52/Lecture.kt) / [LectureRepository.kt](app/src/main/java/com/muyao/wanzaihyperos/data/cjh52/LectureRepository.kt) / [DemoAppGraph.kt](app/src/main/java/com/muyao/wanzaihyperos/data/demo/DemoAppGraph.kt) 落地爱讲座详情、报名状态、`register`（成功后二次 `find_my_register` 核验候补 `standby`）与取消报名；新增 [Cjh52InteractionModels.kt](app/src/main/java/com/muyao/wanzaihyperos/data/cjh52/Cjh52InteractionModels.kt) / [Cjh52InteractionService.kt](app/src/main/java/com/muyao/wanzaihyperos/data/cjh52/Cjh52InteractionService.kt) 及契约单测，覆盖校园活动（`id` vs `activityId`、`513` = 未报名、`formId: null`）、劳动教育（`multi_register` 数值 `fellows`）与教师满意度问卷（小写 `groupid` vs 驼峰 `groupId`、两步串行中止）。
    3. **通知与讲座 UI 全面重设计**：新增 [LectureDetailSheet.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/cjh52/LectureDetailSheet.kt)（蓝/绿/琥珀状态胶囊、双列元信息 + 分隔线、带边框反馈横幅、实心主色 `立即报名` 与柔和红框 `取消报名`、二次确认弹窗与原站兜底）并接入 [LecturePage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/cjh52/LecturePage.kt) 与 [NotifySectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/NotifySectionPage.kt)；统一重设计 `DailyNoticeRow` / `LectureNoticeRow` / `DailyNoticeSheet` / [NotifyBroadcast.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/redesign/NotifyBroadcast.kt)，并同步 6 个 `strings.xml` 中 `i18n_cjh_0054` 文案。
    4. **4 类安全深链与 TronClass 免登落地**：[WebTarget.kt](app/src/main/java/com/muyao/wanzaihyperos/nav/WebTarget.kt) / [WebTargetResolver.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/web/WebTargetResolver.kt) 支持劳动、活动、教师满意度问卷（严格校验 24 位十六进制 `id`/`formgroupid` 并剥离 `tempcode`/`token`/`_z`）与精确 `TRONCLASS_ROUTE`；[WebTargetPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/web/WebTargetPage.kt) / [WebShellPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/web/WebShellPage.kt) 复用 `identityTokenUrl` 免登引导并在落地 `/home` 后自动跳至考试详情页。
    5. **教务磁盘快照、硬件行防截断、底栏可读性与 `RenderEffect` 缓存**：[JwRepository.kt](app/src/main/java/com/muyao/wanzaihyperos/data/jw/JwRepository.kt) / [AppGraph.kt](app/src/main/java/com/muyao/wanzaihyperos/app/AppGraph.kt) 接入 `OwnerSnapshotStore`（先显旧值再刷新，跨账号隔离）；[OnboardingGuide.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/login/OnboardingGuide.kt) `HardwareSpecRow` 带徽标行改双行布局消除 `8 Elite Gen 6` 截断；[GlassBar.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/GlassBar.kt) `materialAlphaMultiplier` 由 `0.45f` 调至 `0.78f`；[WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt) 按 16 档量化缓存 `PAGE_EDGE_SHADER` 的 `RenderEffect`。
  - **宿主验证与正式包校验（已验证事实）**：`git -c core.whitespace=cr-at-eol diff --check` 通过；`:app:testDebugUnitTest` **`254 suites / 1768 tests / 0 failures / 0 errors / 12 skipped`**；`:app:assembleDemo` + `:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 全绿；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.6`，`versionCode=9`，`56,920,893 B`，SHA-256 `59fd2420de3072a00a9d0ffc66749ba922ae3d18b87fa5120acb98cdc72b8665`），`apksigner verify` v2 签名校验通过。
  - **真机实测与待验边界**：隔离 `.demo` 包在测试机（Android 17 / API 37）完成全套功能与独立视觉验收（0 崩溃 / 0 ANR）；真实账号下 CJH52 写操作与 TronClass 考试免登落地待用户在正式版登录复核；120Hz 横滑中位帧（`14ms`）留待后续专项 Profiling。

- **v1.0.5 正式版更新（2026-12-17，Release `5525be7e...`，`com.muyao.wanzaihyperos` `versionCode=8`）**：
  - **本轮变更（方案一：正式版彻底去除演示数据）**：
    1. [WanzaiRoot.kt](app/src/main/java/com/muyao/wanzaihyperos/WanzaiRoot.kt) 与 [OnboardingGuide.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/login/OnboardingGuide.kt) 将演示模式与 `DemoAppGraph` 实例化严格收敛至 `BuildConfig.DEMO_STANDALONE`：正式版（`Release`）隐藏引导页第 3 步「体验完整 Demo」卡片、「暂不登录，仅浏览」直接进入真实未登录空态、`activeApp` 永不挂载演示图并由 R8 裁剪未引用演示数据（包体较 v1.0.4 缩减 ~104 KB）；仅内部测试用 `assembleDemo` 保留离线演示数据以便无账号真机验机。
  - **宿主验证与正式包校验（已验证事实）**：`git -c core.whitespace=cr-at-eol diff --check` 通过；`:app:testDebugUnitTest` 全绿；`:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 通过；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.5`，`versionCode=8`，`56,784,341 B`，SHA-256 `5525be7ec48905720dcb75afef1d777fdf0cb82d8b1e7d565530fa3ffaa03496`），`apksigner verify` v2 签名通过。

- **v1.0.4 正式版更新（2026-12-17，Release `ba22a633...`，`com.muyao.wanzaihyperos` `versionCode=7`，10U 实机 4 屏视觉审阅全通过）**：
  - **本轮核心修复**：
    1. **根治 Glasmio `BottomNavigationContact` 低/中/高画质发糊放大 Bug**：定位 [NavigationContactRefraction.kt](third_party/glasmio/glasmio-glass/src/main/java/io/github/neoruaa/glasmio/glass/NavigationContactRefraction.kt) 与 [GlassSurface.kt](third_party/glasmio/glasmio-glass/src/main/java/io/github/neoruaa/glasmio/glass/GlassSurface.kt) 未向 `NavigationNativeUnion.shaderField` 传入 `samplingScale`（`Low=0.72 / Default=0.85 / High=0.94`），导致 `NativeGlassCompletion` 着色器在非 Max 档下将左侧胶囊放大至 `1.39x` 并糊成平顶矩形；补齐 `samplingScale` 缩放对齐，使 Glasmio 原生 AGSL SDF 合层在全画质档位 1:1 像素对齐。
    2. **底栏 100% 切回 Glasmio 原生 `BottomNavigationContact` 液态吸附**：[GlassBar.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/GlassBar.kt) 移除自绘 Canvas 桥接，直接复用 Glasmio 原生 `BottomNavigationContact` + `neighborRecordingModifier` + 拖拽动态缝隙与 `contactMergeState`（静止 `10dp` 缝隙 `0.15` 严格分离、拖拽靠近 `1dp` 缝隙 `1.0` 形成原生 AGSL 液态折射桥接与触觉回弹）。
  - **宿主、正式包与 10U 真机终验（已验证事实）**：
    * `git -c core.whitespace=cr-at-eol diff --check` 通过；`:glasmio-glass:testDebugUnitTest` + `:app:testDebugUnitTest` 全绿；`:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 通过；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.4`，`versionCode=7`，`56,888,181 B`，SHA-256 `ba22a6330875c0449baa9da273b6b31112a2575e45838931835f828f7eed5f30`），`apksigner verify` v2 签名通过。
    * 小米 10U（Demo 包，未触碰既有正式包，`FATAL_LINES=0`）在 `Low` 磨砂档与 `液态玻璃` 档实拍 4 屏（首页/消息/设置/液态玻璃首页）经独立视觉审阅 **4/4 PASS**：原生 `BottomNavigationContact` 双胶囊与设置球锐利分离零放大发糊，含真实边缘折射与清透间隙。

- **v1.0.3 正式版更新（2026-12-17，Release `64d5a3a5...`，`com.muyao.wanzaihyperos` `versionCode=6`，10U 实机 + 5 张截屏视觉审阅全通过）**：
  - **本轮 9 项修复**：
    1. **修复首页卡片点击闪退**：真机复现定位 [RouteTransitions.kt](app/src/main/java/com/muyao/wanzaihyperos/nav/RouteTransitions.kt) 中 `NavSettleSpec.Spring(0.90f/0.94f, ..., clampOvershoot = true)` 触发 `IllegalArgumentException`；改为 `clampOvershoot = false` 保留欠阻尼弹簧并补齐 [RouteTransitionsTest.kt](app/src/test/java/com/muyao/wanzaihyperos/nav/RouteTransitionsTest.kt) 构造回归测试。
    2. **修复底栏点击跳两下**：[WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt) 向底栏传入 `selected = requestedPage ?: section` 防止切页途中 `pagerState.currentPage` 把指示器拉回旧页再重跳，同时仅在手动横滑时驱动 `pagerBridgeProgress`；[GlassBar.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/GlassBar.kt) 移除点击设置球时的静态 `orbPressBridge` 误弹。
    3. **恢复底栏双胶囊清晰分离 + 拖拽液态凹面拉丝吸附**：[GlassBar.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/GlassBar.kt) 移除会把硬件模糊合为平顶矩形的 `BottomNavigationContact`，静止态保留 4 键主胶囊与右侧圆形设置球完全锐利分离，拖拽/跨页靠近时以物理贴近位移 + 凹面液态拉丝桥接与触觉回弹完成磁吸切换。
    4. **恢复未登录演示数据**：[WanzaiRoot.kt](app/src/main/java/com/muyao/wanzaihyperos/WanzaiRoot.kt) 独立登录页「暂不登录，仅浏览」切入内存态完整 `DemoAppGraph`（`demoMode = true, loggedIn = false`），引导页第 3 步同步保留「体验完整 Demo」入口，不再落入空白无数据主页。
    5. **引导页硬件检测全机型统一健康绿**：[OnboardingGuide.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/login/OnboardingGuide.kt) 将 `8E+` 及全部机型检测圆环、副标题、徽标、推荐横幅与采用按钮统一为健康翡翠绿（零黄色/琥珀色）。
    6. **移除引导页伸缩动画「轻触试滑体验」伪交互**：[OnboardingGuide.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/login/OnboardingGuide.kt) 删除未实现的「轻触试滑体验」文案与点击脉冲，改为如实的「实时动效演示」。
    7. **`cjh52` 真实窗口挂载激活 + 独立登录/冷启动自动补同步**：[Cjh52WarmUp.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/web/Cjh52WarmUp.kt) 与 [AppGraph.kt](app/src/main/java/com/muyao/wanzaihyperos/app/AppGraph.kt) 改为绑定活跃 Activity 上下文并将 1×1 透明 WebView 挂载到窗口 `decorView` 执行 JS 激活（开启 `CookieManager` / `onResume` / `resumeTimers`，移除易被 SPA 改写 URL 误拦的 `view.url == url` 守卫，放宽文档 20s / 令牌 15s 超时并增加一次 `currentUser()` 复检）；[WanzaiRoot.kt](app/src/main/java/com/muyao/wanzaihyperos/WanzaiRoot.kt) 在独立登录与已登录冷启动也自动触发 `cjh52` 同步并预刷日常通知与讲座。
    8. **移除消息页蓝色大胶囊「更新这一来源」按钮**：[NotifySectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/NotifySectionPage.kt) 与 [NotifyBroadcast.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/redesign/NotifyBroadcast.kt) 移除陈旧态大胶囊刷新按钮与刷新时间文字，刷新统一由顶栏小球双击或下拉触发。
    9. **消息页默认落「通知 → 日常通知」**：[AppTheme.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/AppTheme.kt)、[WanzaiRoot.kt](app/src/main/java/com/muyao/wanzaihyperos/WanzaiRoot.kt) 与 [NotifySectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/NotifySectionPage.kt) 将默认 `notifyFilter` 设为 `2`（默认子源 `NOTICE_SOURCE_DAILY`），并更新 [AppUiStateSaverTest.kt](app/src/test/java/com/muyao/wanzaihyperos/ui/AppUiStateSaverTest.kt) 与 [NotifyReturnNavigationTest.kt](app/src/test/java/com/muyao/wanzaihyperos/ui/main/pages/NotifyReturnNavigationTest.kt)。
  - **宿主、正式包与 10U 真机终验（已验证事实）**：
    * `git -c core.whitespace=cr-at-eol diff --check` 通过；`:app:testDebugUnitTest` **`252 suites / 1756 tests / 0 failures / 0 errors / 12 skipped`**；`:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 通过；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.3`，`versionCode=6`，`56,822,645 B`，SHA-256 `64d5a3a50bfdac333060f3c14612a27dc650295b2e4035d9eec7e11afdf7dcb3`），`apksigner verify` v2 签名校验通过。
    * 小米 10U（Demo 包，未触碰既有正式包 `64b4ad68...`）实测：**5/5 首页卡片（全部待办/去签到/主题/教务/校园跑）0 闪退（`FATAL_LINES=0`）**；跳过登录自动呈现完整演示数据；5 张实机截屏经独立视觉审阅 **5/5 PASS**（引导页全绿无黄、无「轻触试滑体验」、首页/消息/设置底栏双胶囊锐利分离零发糊、消息页默认落「通知→日常通知」且无蓝色大胶囊更新按钮）。
  - **真机待验边界**：`cjh52` 真实校园网/CAS 账号端到端激活超出离线 Demo 范围，已完成窗口挂载 WebView 链路与自动补同步改造，待用户在真机登录正式账号后复核。

- **v1.0.2 正式版更新（2026-12-17，Release `ff56496a...`，`com.muyao.wanzaihyperos` `versionCode=5`）**：
  - **本轮 6 项修复**：
    1. **修复引导页登录完一项重播欢迎动画**：[WanzaiRoot.kt](app/src/main/java/com/muyao/wanzaihyperos/WanzaiRoot.kt) 将 `onboardingStep` / `onboardingConsent` / `onboardingGlassTouched` 提升至 `NavDisplay` 与 `AnimatedContent` 外侧，并透传给 [OnboardingGuide.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/login/OnboardingGuide.kt)，任意子服务登录返回后直接落回第 3 步校园服务登录列表。
    2. **修复底栏液态玻璃糊成一团**：[GlassBar.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/GlassBar.kt) 移除造成静态融合发糊的 `BottomNavigationContact` 整条合层，恢复清晰独立主胶囊与右侧设置玻璃球，并以纯 GPU `graphicsLayer` 保留边缘拖拽/跨页滑动/按压靠近磁吸贴近与触觉切页。
    3. **移除数智体育误指向教学门户的网页入口**：实测 `ty.hzcu.edu.cn/` 为体育教学管理门户而非学生数智体育登录页，[SztyPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/szty/SztyPage.kt) 移除该误导按钮并直接展示 `SPORT_API_` token + 数字 `userId` + 一键粘贴表单与单端互斥提醒。
    4. **引导页玻璃强度实时原子同步到主题设置**：[UiPrefs.kt](app/src/main/java/com/muyao/wanzaihyperos/data/UiPrefs.kt) `applyRecommendedGlass` 同步写入 `glassMode`、`reduceTransparency`、`glassOpacity` 与 `themeCustomization.glassQuality` 并 `commit()` 落盘；[OnboardingGuide.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/login/OnboardingGuide.kt) 每次拖动滑块或点按钮立即落盘并同步运行态。
    5. **`cjh52` 应用级协程真实激活同步**：[WanzaiRoot.kt](app/src/main/java/com/muyao/wanzaihyperos/WanzaiRoot.kt) 改由 `app.fetch` 应用级作用域调用 `cjh52Recovery.ensure(owner, manual = true)` 并订阅 `status` 流，切换引导步骤或进入主页不再取消激活任务。
    6. **引导登录完成后立即后台预刷新校园数据**：[WanzaiRoot.kt](app/src/main/java/com/muyao/wanzaihyperos/WanzaiRoot.kt) 在统一认证及子服务登录成功瞬间立即后台预刷签到、待办、消息、课表与数智体育，落地首页即见数据。
  - **宿主验证与正式包校验（已验证事实）**：`git -c core.whitespace=cr-at-eol diff --check` 通过；`:app:testDebugUnitTest` **`252 suites / 1755 tests / 0 failures / 0 errors / 12 skipped`**；`:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 通过；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.2`，`versionCode=5`，`56,822,897 B`，SHA-256 `ff56496ac2ad1922eff88a435e10784ee7a5204e3f1411499789eafa7631f2b6`），`apksigner verify` 签名校验通过。

- **v1.0.1 正式版更新（2026-12-17，Release `fe0459e8...`，`com.muyao.wanzaihyperos` `versionCode=4`）**：
  - **本轮修复**：
    1. **引导页登录闭环 + 取消残留登录弹窗**：[OnboardingGuide.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/login/OnboardingGuide.kt) 步骤与选项改 `rememberSaveable` 持久保持，[WanzaiRoot.kt](app/src/main/java/com/muyao/wanzaihyperos/WanzaiRoot.kt) 将统一身份认证收进引导页内完成，登录成功返回第 3 步并自动同步 `cjh52`（各服务实时显示「已登录 ✓」），不再中途踢出引导页，也不再在进入主页后弹出残留同步弹窗；点「cjh52」直接在引导页内完成同步。
    2. **体验 Demo 移至引导页账号列表底部**：[OnboardingGuide.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/login/OnboardingGuide.kt) 将「体验完整 Demo」卡片放到引导页第 3 步校园账号列表下方，并从 [LoginPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/login/LoginPage.kt) 独立账号登录页移除。
    3. **全机型边界安全 SoC 识别算法升级**：[DeviceCapability.kt](app/src/main/java/com/muyao/wanzaihyperos/data/DeviceCapability.kt) 联合读取 `Build.SOC_MODEL`、`ro.soc.model`、`ro.hardware.chipname`、`ro.board.platform`、`ro.mediatek.platform`，按最具体优先与词边界匹配准确区分高通骁龙 `8 Elite Gen 6 Pro (SM8975)` / `8 Elite Gen 6 (SM8950)` / `8 Elite Gen 5 (SM8850)` / `8 Elite (SM8750)` / `8s Gen 4` / `8 Gen 3~1` / `7 系`、联发科天玑 `9600~8100`、小米玄戒 `O2/O1`、三星 Exynos、Google Tensor、华为麒麟，修复 8E6 误识为 8E 的问题。
    4. **液态玻璃默认最低档起步**：[UiPrefs.kt](app/src/main/java/com/muyao/wanzaihyperos/data/UiPrefs.kt) 与 [OnboardingGuide.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/login/OnboardingGuide.kt) 首次安装默认从最低玻璃档（`frost / low`）起步，引导页不再预拉满最高档，由用户一键采用硬件推荐或手动拖动滑块拉高。
  - **宿主验证与正式包校验（已验证事实）**：`git -c core.whitespace=cr-at-eol diff --check` 通过；`:app:testDebugUnitTest` **`252 suites / 1755 tests / 0 failures / 0 errors / 12 skipped`**；`:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 通过；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.1`，`versionCode=4`，`56,872,049 B`，SHA-256 `fe0459e813413dcab495e4bba9d2f33e8820800c8e1a51593c697accb025d199`），`apksigner verify` 签名校验通过。

- **v1.0.0 第一版正式版发布（2026-12-17，Release `3c2a366c...`，`com.muyao.wanzaihyperos` `versionCode=3`）**：
  - **收口修复**：
    1. **HyperOS 桌面组件展开曲线与内容联动缩放**：[RouteTransitions.kt](app/src/main/java/com/muyao/wanzaihyperos/nav/RouteTransitions.kt) 将展开动画从静态矩形裁剪升级为「顶部锚定等比缩放 + 源容器像素对齐裁剪 + 圆角过渡」单 GPU 层联动（开 `0.90 / 340f`、关 `0.94 / 440f` 临界收束，内容 `0.10..0.52` 提前浮现），`resetRouteLayer()` 显式重置 `TransformOrigin.Center` 避免影响底层 `1.00 → 1.03` 景深。
    2. **彻底消除退出顶栏模糊消失与偶发闪白**：[WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt) 移除导致空背板竞争的 `holdFreezeForBackdrop` / `freezeRecordPaused`，保持 `pageBackdrop` 在卡片覆盖期间 `recordEnabled` 不断链（由 `homeFreezeWhile` 与 `NavDisplay(opaqueDepth=1f)` 跳过底层重绘），退场落地首帧 `activeBackdrop` 即就绪、零失糊零闪白。
    3. **恢复主题设置顶部预览壁纸**：[HomePreviewSnapshotStore.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/home/HomePreviewSnapshotStore.kt)、[HomeSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt) 与 [WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt) 增加壁纸就绪闸门 `wallpaperReady` + `notifyWallpaperReady()`，杜绝冷启动壁纸解码前误抓无壁纸空快照，同时保留首页滚动期零 `homeSnapshotLayer.record` 优化。
  - **宿主验证与正式包校验（已验证事实）**：`git -c core.whitespace=cr-at-eol diff --check` 通过；`:app:testDebugUnitTest` **`252 suites / 1755 tests / 0 failures / 0 errors / 12 skipped`**；`:app:assembleRelease` + `lintVitalRelease` + `minifyReleaseWithR8` 通过；正式包 `app/build/outputs/apk/release/app-release.apk`（`com.muyao.wanzaihyperos`，`versionName=1.0.0`，`versionCode=3`，`56,855,665 B`，SHA-256 `3c2a366c78c0cb8aab6204b0b6abf3066691ed4dc49179f01a8890b98568a12c`），`apksigner verify` 签名校验通过。
  - **发布与待验边界**：本轮正式版未覆写测试机既有正式包；已同步推送 GitHub `glasmio-visual` 与 `v1.0.0` Release，并向微信网关投递正式包供真机实装体验。

- **v18 首页展开/滚屏/底栏磁吸/引导页联动/玻璃球气泡与顶栏精简全量落地 + 10U 实测闭环（2026-12-17，Demo `a854bd3b...`）**：
  - **本轮已合入改动**：
    1. **首页卡片与「去签到」展开重做 + 去白边去顶栏模糊闪**：[HomeMorph.kt](app/src/main/java/com/muyao/wanzaihyperos/nav/HomeMorph.kt) 移除 `"focus-rollcall"` 偷换成整卡 `"focus"` 的逻辑，严格从「去签到」按钮自身胶囊边界展开；[RouteTransitions.kt](app/src/main/java/com/muyao/wanzaihyperos/nav/RouteTransitions.kt) 改用 `HomeMorphClipShape` 硬件圆角真实容器裁剪展开 + 底层首页 `1.00 -> 1.03` 微放大景深，配合 [WanzaiRoot.kt](app/src/main/java/com/muyao/wanzaihyperos/WanzaiRoot.kt) 绘制期压暗罩层（零白边、零 `saveLayerAlpha`）并透传 `navTransitionRunning` 至 [WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt)，修复进/退场时顶栏模糊提前停录/解冻闪烁。
    2. **首页滑动掉帧治理**：[WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt) 让 `canCaptureHomeSnapshot` 仅在快照未就绪且非纵向滚动时录制，消除滚动期逐帧整屏 `homeSnapshotLayer.record` 双倍重录；[HomeSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt) 量化 `chrome.progress`、`HomeSky` 独立 `graphicsLayer` 缓存、`HomeFloatingHeader` 零重组透明衰减及硬件圆角阴影；[HomeDashboard.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/home/redesign/HomeDashboard.kt) 卡片与快捷磁贴切硬件圆角。
    3. **主题壁纸缩略图防闪 & 引导页滑块双向联动**：[AppearancePage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppearancePage.kt) 初始同步命中 `cachedWallpaper` 内存缓存消除首帧闪烁；[OnboardingGuide.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/login/OnboardingGuide.kt) 实现顶部三按钮（液态玻璃/磨砂柔光/关闭玻璃）与 6 档滑块双向同步（`Off ↔ 关闭`、`Low ↔ 磨砂柔光`、`Default~Max ↔ 液态玻璃`），关闭态保持滑块常驻可拖。
    4. **底栏双玻璃球全场景液态拉丝吸附**：[GlassBar.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/GlassBar.kt) 接入 [BottomNavigationContact.kt](third_party/glasmio/glasmio-glass/src/main/java/io/github/neoruaa/glasmio/glass/BottomNavigationContact.kt) 与 [GlassBottomBar.kt](third_party/glasmio/glasmio-ui/src/main/java/io/github/neoruaa/glasmio/ui/GlassBottomBar.kt) 边缘拖拽/跨页滑动/按压靠近信号，驱动动态缝隙压缩、AGSL SDF 液桥融合与触觉跨球切换。
    5. **首页顶栏精简 + 液态玻璃球弹窗去黑**：[HomeSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt) 移除首页悬浮顶栏的「第几周」胶囊与「↻」刷新按钮；[HomeSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt) 与 [AiBallLiquidStatusOverlay.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/ai/AiBallLiquidStatusOverlay.kt) 改为主题一致的通透玻璃底色 + 首帧底色兜底，修复弹出通知过黑。
  - **宿主与 10U 120Hz 实测验证（已验证事实）**：
    * `git -c core.whitespace=cr-at-eol diff --check` 通过；`:app:testDebugUnitTest` **`252 suites / 1755 tests / 0 failures / 0 errors / 12 skipped`**；`:app:assembleDemo` 产物 `app/build/outputs/apk/demo/app-demo.apk`（`57,537,940 B`，SHA-256 `a854bd3b00a4dd442e73566077ac208b8563e8df1e6c71bdcdf552a40b25da33`），`apksigner verify` 通过，10U 装机 SHA 一致、`DEMO_CRASH_LINES=0`，正式包完好。
    * 10U 120Hz `gfxinfo` 实测对比：首页下滑 `P50` 从 `21ms` 降至 **`14ms`**（`gpuP50=7ms / slowBmp=0 / slowIssue 81 → 38`）；`Rollcall` Morph `P50` 从 `32ms` 降至 **`22ms`**（`missedVsync 23 → 8`）；`TodoBoard` Morph `P50` 从 `29ms` 降至 **`18ms`**（`Janky 76.71% → 47.47%`）。UI 实测确认顶栏刷新按钮移除、消息页无更新时间戳且双击/长按球正常、开源许可署名可见、引导页真机名/真实 SoC/滑块/全局滑动伸缩动画全部就绪。
  - **真机待验边界**：小米 18 本轮未连线直测，已按 10U 实测与代码闭环同步推送 GitHub 与微信预览包供 18 实机手感复验。

- **v17 主页动画恢复 + 预览球 Hero 重接（2026-12-16，Demo `cf5c760f...`，宿主全通 / 10U 充电离线待实机复拍）**：
  - **本轮恢复改动（保留 v16 全部功能）**：
    1. **[RouteTransitions.kt](app/src/main/java/com/muyao/wanzaihyperos/nav/RouteTransitions.kt)**：主页卡片路由（待办/教务/签到/体测等）恢复等比 `scaleX/Y`（`0.88f..0.94f -> 1f`）+ 源中心位移 + `RoundedCornerShape(28.dp)` + `340f/440f/500f` 弹簧，去除全屏矩形裁剪展开；非主页二级页路由 `wanzaiRouteTransitions` 保持 `760f/780f` 弹簧节奏与既有横滑不变。
    2. **[SettingsMotionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/SettingsMotionPage.kt) + [WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt) + [AppearancePage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppearancePage.kt)**：移除设置页全屏 `HomeMorphClipShape` 裁剪膨胀；主页点「主题」磁贴时恢复仅让 `PhoneThemePreview` 从磁贴 `Rect` Hero 飞出到预览槽、背景与设置区 `chromeP`（`0.20..0.92` + `24.dp`）平滑随动（由 `rememberSecondaryScene` 统一承载打开/返回/预测式返回单一 owner），保留真机首页位图快照（`ThemeOverviewPreview`）、壁纸编辑器 `SharedTransitionLayout`、静态 HarmonyOS Sans 字体（+高对比度）与五语支持；从「设置 -> 外观」进入保持普通横滑。
  - **宿主验证（已验证事实）**：`git -c core.whitespace=cr-at-eol diff --check` 通过；`:app:testDebugUnitTest` **`251 suites / 1741 tests / 0 failures / 0 errors / 12 skipped`**；`:app:assembleDemo` 产物 `app/build/outputs/apk/demo/app-demo.apk`（`58,083,660 B`，SHA-256 `cf5c760f1244981b0d3871743f417b946d2492e0d2b0c6553419b0ebd6c6f72c`），`apksigner verify` v2 签名通过。
  - **真机与待验边界**：小米 10 Ultra本轮因离机充电（USB 未连接且无线 ADB 拒连）**未跑真机录屏复验**；单脚本录屏+解帧校验工具已就绪（`verify-10u-motion.ps1`），待接回设备或用户直接安装微信推送包实测拍板。
  - **微信 ClawBot 投递记录（2026-12-16 16:20）**：已通过本机隔离网关（`127.0.0.1:18879`）提交 `app-demo.apk`（`58,083,660 B`，SHA-256 `cf5c760f1244981b0d3871743f417b946d2492e0d2b0c6553419b0ebd6c6f72c`），回执 `Gateway submission acknowledged. Device receipt unconfirmed.`（**网关已受理，端侧收件待确认**）。

- **v15 十项需求全量合入 + 10U 真机实测与视觉复审全通过（2026-12-16，Demo `92bfdabe...`）**：
  - **已合入并经全量单测验证的改动（覆盖 Batch 1 / 2 / 3 全部 10 项需求）**：
    1. **首页 Morph 动效恢复 + 壁纸/底栏/慢滑与页缘精修**：恢复首页卡片 Morph 开合而不重放旧列表淡入上浮，保持普通二级页横滑；修复回首页壁纸闪烁、底栏快点闪现与慢滑底部抽动；在 `动画与显示` 新增持久化 `底栏伸缩动画` 与 `全局滑动伸缩动画` 开关；接入 AGSL `PAGE_EDGE_SHADER` 柔和页缘模糊过渡。
    2. **主题设置静态设计态预览 & 首页布局降载与顶栏可读性修复**：主题页带壳实时预览替换为轻量静态 Compose 设计态预览（`ThemeOverviewPreview`），英文长标签自动切换 2×2 网格；修复进入 `首页布局` 瞬间卡顿；修正 `AppLayout.kt` `topBarScrim` modifier 顺序（`.layout` 包裹在 `.height().background()` 外侧），消除深色壁纸下顶栏文字被吞问题。
    3. **内置字体与字重页 + 完整五语本地化**：`设置 -> 外观` 下新增 `字体与字重`（MiSans / 官方未改版华为 HarmonyOS Sans / 系统字体 + `标准层次` / `加粗易读` / `清淡排版`，含开源许可页完整归属声明；**注：华为官方包为单一可变体 SC TTF `20,617,156 B` / `20.6 MB`**）与 `语言`（简中 / 繁中 / 英文 / 日文 / 韩文全量字符串替换，重建后保留 Activity / Demo / 导航状态）。
    4. **教学周自动/手动校准 + 学在城院课程详情升级 + 智云课堂首次登录同步（方案 A）**：首页与课表支持自动校历同步、周一换周边界及 1–25 周手动校准与恢复自动；`学在城院` 课程详情重构为统一卡片与按钮风格（去除厚黑框、修复 `60%%` 双百分号与英文三段式选项卡/键值行碰撞），返回保留嵌套栈与滚动位置不再闪回应用页；首次真实统一认证登录后弹出可见一键官方 WebView 同步提示（`WanzaiOverlayDialog` → `WebShellPage`，支持「稍后再说」，严守不窃取/注入 Cookie 或回放明文凭据边界）。
  - **主机验证（已验证事实）**：`git -c core.whitespace=cr-at-eol diff --check` 通过；`:app:testDebugUnitTest` **`251 suites / 1741 tests / 0 failures / 0 errors / 12 skipped`**；`:app:assembleDemo` 产物 `app/build/outputs/apk/demo/app-demo.apk`（`50,589,704 B`，SHA-256 `92bfdabe1b1fde8de5e59928253974a90ba05960473170fe8cb4191a87f85189`），`apksigner verify` v2 签名通过。
  - **小米 10 Ultra真机终验（已验证事实）**：
    * 装机 SHA-256 与宿主完全一致，`DEMO_CRASH_LINES=0`；正式包 `com.muyao.wanzaihyperos` 未动（SHA-256 `64b4ad68...`，与基线一致），回滚包 `baseline.apk`（`34,174,952 B`）完好，设备临时 QA 文件已清理，主力机小米 17U全程未触碰。
    * 关键路径 `gfxinfo`：`HomeLayoutEntry_v2` `107 frames / Janky 12.15% (13) / P50=12ms / P90=19ms / P95=25ms`（优于初版 `14.81% / P90=23ms`）；首页慢滑 `285 frames / P50=22ms / P90=32ms`；Morph 开 `56 frames / P50=14ms`、关 `79 frames / P50=18ms` 零壁纸闪；底栏 7 连快点 `390 frames / P50=11ms / P90=21ms`；课程详情返回 `30 frames / Janky 3.33% / P50=11ms` 原位落回 `我的课`。
    * 功能与视觉复审：7/7 视觉缺陷修复复拍（含 `11a_home_layout_fixed_v2.png` 顶栏 scrim 对比度、`11b` 加粗字重、`11c/11g` 评分单百分号、`11d` 英文主题 2×2 预览、`11e` 英文课表切换胶囊、`11f` 英文课程详情三段栏与键值行）全部通过；五语实时热切换（`zh-CN → en → zh-TW → ja → ko → zh-CN`）、字体与字重切换、两项伸缩开关、教学周手动校准与恢复自动均在真机闭环通过。
  - **范围边界声明**：智云课堂方案 A 真实 CAS 登录流程超出离线 Demo APK 范围，已由单测与静态链路验证，待正式环境登录实测；次要非阻断观感备注：英文课程详情页 `KeyValueRow` 较长标签会让右侧值起笔略微右移、`首页布局` 预览区底部已有壁纸浅色渐变导致白色「周三」字样偏淡（既有背景现象，非本轮回归）。
  - **微信 ClawBot 投递记录（2026-12-16 10:43）**：已通过本机隔离网关（`127.0.0.1:18879`）提交 `wanzai-demo-92bfdabe.apk`（`50,589,704 B`，SHA-256 `92bfdabe...`），网关 RPC `send` 返回受理成功（`10902ms`，回执状态 `submitted`）；桌面微信位于托盘未抢焦核屏，端侧收件待用户在微信中确认。

- **v14 搜索退出交接修正 + 双机屏幕常亮设置（2026-12-15，宿主通过 / 17U 新样本待视觉审校）**：
  - **真机与宿主事实**：两台设备均已连接；17U 当前安装候选 Demo SHA `54897c7e...`，10U 保持原 Demo `37a88c21...`，正式包两台均为 `64b4ad68...`。两台 `screen_off_timeout` 均按用户要求设为 `2147483647 ms`，USB 常亮原值未改（17U `0`、10U `7`）。
  - **旧候选视觉事实（保留）**：`78664c53...` 有效 Search 样本确认白屏、双放大镜、占位符折行已消除，但关闭过程中仍有按钮材质二次跳变与状态栏约 7 帧滞后；主题样本确认统一右进左出通过，但入场后概览预览有两段延迟跳变（先空天空，再首页预览，再壁纸）。
  - **本轮根因与修正**：只读审查确认关闭期间 `SearchMotionHost` 保留 `origin` 是为了源几何收尾，但 `WanzaiMainShell` 同时按 `origin` 冻结首页、让 `LocalPageActive` 失效；此前 HomeStatusBarIcons 的固定白色延时无法绕过 `active=false`，且会误伤浅色首页。本轮改为搜索仍展开时冻结，`expanded=false` 的关闭阶段立即启用 `returnFrameReady` 恢复首页 backdrop 录制、`LocalPageActive`/`LocalPageVisible` 与亮度采样；移除固定白图标延时。
  - **宿主验证**：全量 `244 suites / 1705 tests / 0 failures / 0 errors / 12 skipped`，`assembleDemo` 成功，最终候选 SHA `54897c7e208e4c7fb6f44594f81e53105b9e82eea2d92a1b6a2f6c4a2460754f`，`git diff --check` 作用域退出码 `0`。
  - **17U 最新有效流程**：实时语义树确认首页→Search→IME→关闭→首页；最新候选实测 `312 帧 / 17 Janky (5.45%) / P50=10ms / P90=48ms / P95=105ms / SlowBmp=3`，真实样本已采集到 `scratch/search-valid-5489`，**性能出现回退且视觉逐帧审校待完成，不宣称通过**。10U 当前只读核对，未安装/注入，处于系统设置前台。

- **v13 二级页统一「右进左出」横滑 + 主题页结构级降载 + 搜索二轮视觉修复（2026-12-14，宿主通过 / 真机待解锁复测 `a9d7ea65...`）**：
  - **已合入并经全量单测验证的改动（`244 suites / 1705 tests / 0 fail / 0 err / 12 skip`，`git diff --check` 退出码 `0`）**：
    1. **全站二级页统一横滑方向（A1）**：[RouteTransitions.kt](app/src/main/java/com/muyao/wanzaihyperos/nav/RouteTransitions.kt) 移除首页卡片展开与右侧边缘返回 `-1f` 反向，全路由改用统一整屏 `1.0x` 右→左进、左→右出 + `0.25x` 底层视差；[PredictiveBack.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/PredictiveBack.kt) 移除 `swipeEdge == 1` `-1f` 反向；[SettingsMotionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/SettingsMotionPage.kt) 与 [WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt) 将 `AppearancePage` / `PeriodsPage` / `RemindersPage` 收口至同一层右进左出横滑容器。
    2. **主题设置流畅度大改（A2）**：[AppearancePage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppearancePage.kt) 剥离整页 `SharedTransitionLayout`、双重包裹与缩略图嵌套 `WanzaiTheme`，默认关闭 `liveBackdrop` 与实时亮度采样（[LiveHomePreview.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/LiveHomePreview.kt)），并把壁纸解码/列表扫描及概览重组件延后至 `enterSettled` 落地后执行。
    3. **搜索白屏跳变/双放大镜/折行精修**：先在 Xiaomi 18（`M261DB`，首轮 Demo `2477ed44...`）测得主题设置 `508 帧 / 5 Janky (0.98%) / P50=14ms / P90=19ms`、统一横滑 `703 帧 / 4 Janky (0.57%) / SlowBmp=0` 与零崩溃，同时 16fps 视觉审校当场抓出 `SearchPage` 实底背景引发首帧纯白跳变及退场 375ms 白屏留空、`SearchMotion` 与 `GlasmioSearchToolbar` 双放大镜叠影、`IosToolbars` 占位文字折行三处真缺陷；现已在 [SearchMotion.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/search/SearchMotion.kt)、[SearchPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/search/SearchPage.kt) 与 [IosToolbars.kt](third_party/glasmio/glasmio-ui/src/main/java/io/github/neoruaa/glasmio/ui/IosToolbars.kt) 修复并编出候选 Demo（`SHA256 a9d7ea65...`），**因测试机屏保已自动锁屏（`showing=true`），待用户解锁后复验 `a9d7ea65...` 搜索淡入淡出与主题首帧滑入，暂不宣称真机终验通过。**
- **v10 → v12 首页/转场手感大改 + Spotlight 全站多源搜索重构及 17U 闭环实测（2026-12-14，Demo `98784753...`）**：
  - **改动要点**：
    1. **触控按压统一 & 清残余灰 Ripple**：[SpringMotion.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/SpringMotion.kt) 新增共享 `pressScaleFeedback`（`45ms` 等比压至 `0.955f`、干脆回弹、`140ms` 切页静默归零）；[GlassSurface.kt](third_party/glasmio/glasmio-glass/src/main/java/io/github/neoruaa/glasmio/glass/GlassSurface.kt) 新增 `pressScaleEnabled`；[HomeDashboard.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/home/redesign/HomeDashboard.kt)、[HomeSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt)、[AppsSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppsSectionPage.kt)、[SettingsSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/SettingsSectionPage.kt) 补齐全部磁贴按压与去除 `RollcallBanner`/时间线/列表等残余原生灰 Ripple。
    2. **路由开合实体归位与首帧实底/状态栏修正**：[RouteTransitions.kt](app/src/main/java/com/muyao/wanzaihyperos/nav/RouteTransitions.kt) 保持临界阻尼无过冲并提刚度至 `580f / 760f / 780f`，`morphShellAlpha` 打开期恒实底 `1f`、`morphContentAlpha`（`0.05..0.45` 开 / `0.14..0.72` 关）消除关闭空盒、`morphDisplayRadius`（`sqrt(1 - p)`）提前圆角、新增 `morphForegroundScale`（关至 `0.86f` 内收）；[HomeSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt) `HomeStatusBarIcons` 在二级路由入场前 `95ms` / 搜索期间让出状态栏；[WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt) 将回首页亮度采样解冻收紧至 `140L`。
    3. **全站多源搜索引擎 & Spotlight 缩放展开**：新增 [UnifiedSearchEngine.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/search/UnifiedSearchEngine.kt) 与 [UnifiedSearchEngineTest.kt](app/src/test/java/com/muyao/wanzaihyperos/ui/search/UnifiedSearchEngineTest.kt)，覆盖原生功能直达、课表/课程/教师/教室、待办与作业、校园应用（本地全量+在线去重合并）及通知公告，支持 0ms 即出、空格多词 `AND`、内置汉字拼音首字母（如 `sjjg`/`xyk`/`kb`）、同义词及单字容错评分；[SearchPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/search/SearchPage.kt)、[SearchMotion.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/search/SearchMotion.kt)、[SettingsMotionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/SettingsMotionPage.kt)、[WanzaiRoot.kt](app/src/main/java/com/muyao/wanzaihyperos/WanzaiRoot.kt) 修复 `LocalNavTransitionScope` 越界异常、改为等比 Spotlight 缩放防左边切字、接通全部直达路由。
  - **主机与 17U 120Hz 实测验证**：
    * 主机全量单测 **`244 suites / 1703 tests / 0 failures / 0 errors / 12 skipped`**，`git diff --check` 退出码 `0`，Demo APK（`SHA256 98784753FCB5801279EF03F2ADD6C3A6D6D3AC11680423586C4E526D63839658`）构建并核验装机一致性（`DEMO_MATCH=True`，正式包 `64b4...` 完好）。
    * 17U 全 5 路隔离 `gfxinfo`（v11 `BFE36EAA...`，全部 10 条路 `SlowBmp = 0`、`LOGCAT_CRASH_COUNT = 0`）：`TodoBoard` 开 `2.74% (2/73)` / 关 `1.54% (1/65)`、`Jw` 开 `8.11% (3/37)` / 关 `1.45% (1/69)`、`Rollcall` 开 `4.11% (3/73)` / 关 `1.52% (1/66)`、`Theme` 开 `3.03% (2/66)` / 关 `2.50% (2/80)`、`Search` 开 `1.55% (2/129)` (`P50=9ms, P90=24ms`) / 关 `1.83% (2/109)`；v12 复验搜索闭环总帧 `1.84% (6/326)` (`P50=12ms, P90=25ms`)。
    * 16fps 抽帧与真机输入 `"sjjg"` 核验通过：待办/教务首帧 100% 实底零透字、状态栏先白后黑无缝切换、搜索 Spotlight 缩放无左侧裁字且即时命中「数据结构与算法（周一/周三 · 第1-2节 · 教三-204 · 林明远）」与「实验四：平衡二叉树与红黑树实现」；真机临时录制媒体已全数清净。

- **v8 → v9 方案 A 物理弹簧曲线与双相内容衔接落地及 17U 复测（2026-12-14，Demo `AA1DCFC6...`）**：
  - **改动要点（经用户拍板方案 A，替换前冲过猛的 `0.20, 0.82` 贝塞尔并解决内容“一闪而过”）**：
    1. **物理临界阻尼弹簧统一转场**：[RouteTransitions.kt](app/src/main/java/com/muyao/wanzaihyperos/nav/RouteTransitions.kt) 将全路由 `homeRouteTransitions` 切为 `NavSettleSpec.Spring`（打开 `MORPH_OPEN_DAMPING = 1f, MORPH_OPEN_STIFFNESS = 340f`、关闭 `MORPH_CLOSE_DAMPING = 1f, MORPH_CLOSE_STIFFNESS = 440f`、`clampOvershoot = true`），[AppearancePage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppearancePage.kt) 同步接入同组弹簧，[WanzaiRoot.kt](app/src/main/java/com/muyao/wanzaihyperos/WanzaiRoot.kt) `RollcallFlyingBallOverlay` 同步刚度至 `340f / 440f` 并提供 `LocalMorphNavTracker`。
    2. **实底外壳 + 前景双相渐显渐隐衔接**：新增 `morphShellAlpha`（开 `0→0.08` 抬离，关 `0.12→0` 落位交接）与 `morphContentAlpha`（开 `0.22→0.72` 顺滑浮现，关 `0.85→0.35` 提前淡出）；[AppLayout.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/AppLayout.kt) `SecondaryScaffold` 在绘制阶段对顶栏与正文应用 `LocalMorphContentAlpha`，保持底层 `ThemePageBackground` / `containerBackground` 全程实底不透字，0 重组/0 新增离屏层。[RouteMotionContinuityTest.kt](app/src/test/java/com/muyao/wanzaihyperos/nav/RouteMotionContinuityTest.kt) 更新并增加纯数学边界断言。
  - **主机回归**：全量 JVM **`243 suites / 1698 tests / 0 failures / 0 errors / 12 skipped`**，v9 Demo（`SHA256 AA1DCFC6230B5375092AA0DBCCE191242B9714393268550E43D8C7EE083334A7`）构建通过；`RouteTransitions.kt` / `WanzaiRoot.kt` / `AppearancePage.kt` / `RouteMotionContinuityTest.kt` `git diff --check` 退出码 `0`（注：`AppLayout.kt` 原文件在 Git 树中为 CRLF，局部 `diff` 带 `\r` 提示）。
  - **17U 满血 120Hz 实测结果（v8 全 4 路 + v9 精修复测）**：
    * v8 全 4 路隔离 `gfxinfo`：`TodoBoard` 开 **`3.53% (3/85)`** / 关 **`1.03% (1/97)`**、`Rollcall` 开 **`4.60% (4/87)`** (`UI P50=9ms, GPU P50=5ms`) / 关 **`2.02% (2/99)`**、`Jw` 开 **`4.11% (3/73)`** / 关 **`0.95% (1/105)`**、`Theme` 开 **`2.27% (2/88)`** / 关 **`3.06% (3/98)`**（6 条 `NavDisplay` 路 `SlowBmp = 0`）。
    * v9 精修复测：`TodoBoard` 开 **`3.37% (3/89)`** (`UI P50=13ms, GPU P50=6ms, SlowBmp=0`) / 关 **`1.01% (1/99)`** (`SlowBmp=0`)；`Theme` 开 **`2.38% (2/84)`** (`GPU P50=5ms`) / 关 **`2.94% (3/102)`** (`UI P50=10ms, GPU P50=4ms`)。
    * 16fps 与无重复原帧核验（`raw_014..raw_022`、`f_032/033`、`f_083/084`、`f_090/096`）：卡片全程实底零透字、展开单调顺滑过渡（`raw_014` 白底 0% 文字 → `raw_015` 5–15% → `raw_016` 75–85% → `raw_018` 100%）、关闭先清前景至 0% 再于贴近首页位置柔和交接、`f_092..f_096` 状态栏像素亮度恢复 `255` 纯白，普通包与设备超时设置完好，临时媒体已清净。

- **v6 → v7 Perfetto 闭环根治「待办/签到」底层卡片卡顿与 17U 复测（2026-12-14，Demo `76D67160...`）**：
  - **Perfetto SQL 确认的双重根因（`wanzai_morph_v5` → `wanzai_morph_v6` → `wanzai_morph_v7`）**：
    1. **v6 修复了子离屏模糊金字塔**：此前 `WanzaiMainShell.kt` 的 `overlaysVisible` 未包含 `navDepth > 1`，导致打开 `TodoBoard`/`Rollcall` 时 `pageBackdrop`（`recordEnabled`）与 `activeBackdrop` 仍保持活跃，Glasmio 4 层模糊金字塔（`1539×849`、`657×1188`、`849×849`、`171×171`）每帧重复 `flush layers`。v6 纳入 `navDepth > 1` 并在 [HomeSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt) 补充已解码壁纸缓存守卫，将 4 组模糊金字塔在打开阶段归零，`TodoBoard` 打开掉帧 **`16.92% (22) → 5.75% (10)`**、`Slow bitmap uploads` **`22 → 0`**。
    2. **v7 根治剩余的 GPU 亮度回读 `setSurface` 卡顿与 800ms Ripple 离屏重绘**：
       - `wanzai_morph_v6` 捕捉到 `FocusGlassCard` / `FocusButton` 的 `probe.toImageBitmap()` 在打开/关闭途中反复触发 `RenderThread::setSurface`（`25–35ms`）与 `RenderProxy#copyHWBitmapInto readback`（`11–19ms`），同时底卡默认 `.clickable` 的原生 `RippleDrawable` 触发 `1200×2608` 冻结层每秒 ~120 次整层失效（`l_1200` 达 `166` 次）。
       - v7 在 [DrawBackdropModifier.kt](third_party/glasmio/glasmio-glass/src/main/java/io/github/neoruaa/glasmio/glass/render/DrawBackdropModifier.kt) 新增 `LocalBackdropLuminanceSamplingEnabled`（保留最近一次有效亮度值），在 [WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt)（覆盖期与回首页后 `420ms` 内）与 [AppearancePage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppearancePage.kt) 暂停 GPU 亮度回读；在 `HomeSectionPage.kt` 为底卡入口（`全部待办` / `进入` / `校园跑`）切换为无 Ripple 的 `homePressFeedback()`，并在 `SectionPagerWiringTest.kt` 补充回归契约。
  - **主机回归**：全量 JVM **`243 suites / 1698 tests / 0 failures / 0 errors / 12 skipped`**，改动文件 `git diff --check` 通过，`assembleDemo` 构建通过（`SHA256 76D671607C171E821516264A39FA8550ECB1982CAD919668968EA6027719C549`）。
  - **17U 满血 120Hz 配对实测对比（`v5 → v6 → v7`）**：
    * **`TodoBoard`（待办）**：开 `16.92% (22, SlowBmp=22)` → `5.75% (10)` → **`2.67% (2)`**（UI P50 `10ms`、GPU P50 `7ms`、`SlowBmp=0`）；关 `1.08% (1)` → **`1.27% (1)`**（`SlowBmp=0`）。
    * **`Rollcall`（课堂签到）**：开 `11.89% (17, SlowBmp=16)` → `13.64% (24)` → **`4.49% (4)`**（UI **P50 `7ms`**，进入 8.33ms 120Hz 预算内，GPU P50 `4ms`、`SlowBmp=0`）；关 `5.04% (6)` → `18.18% (8)` → **`1.12% (1)`**（`SlowBmp=0`）。
    * **`Jw`（教务）**：开 **`5.08% (3)`**（UI P50 `11ms`、GPU P50 `5ms`），关 **`1.20% (1)`**。
    * **`Theme`（主题设置）**：开 **`2.17% (2)`**（GPU P50 `5ms`），关 **`3.06% (3)`**（UI P50 `10ms`、GPU P50 `4ms`）。
  - **Perfetto `wanzai_morph_v7` 与视觉核验**：4 组子离屏模糊层在展开期保持归零，`l_1200` 离屏整层重绘 **`166 → ~20`** 次（降幅约 88%），`flush layers` 总耗时 `729ms (v5) / 709ms (v6) → 548ms (v7)`，转场中段 `setSurface` 尖峰消除。7 帧录屏/落定关键帧视觉审计全过（`FocusGlassCard` 字色清晰、底栏液态玻璃与分体圆钮干净、二级页深色/首页白色状态栏自动恢复、无灰屏/黑块），设备与本机临时媒体清理完毕，普通包完好。
  - **待收官项**：用户在 17U 上手主观手感拍板、10U 关液态玻璃复测、以及确认后合入 `assembleOptimized`。

- **v5 Perfetto 归因治理与 17U 配对复测（2026-12-14，Demo `2C8638DF...`）**：
  - **Perfetto SQL 发现的根因（对比 v4 `wanzai_morph_v4` / `wanzai_theme_v4` 与 v5 `wanzai_morph_v5` / `wanzai_theme_v5`）**：
    1. 主题页卡顿元凶为 `AppearancePage` 在 `isHeroFlying` 切换时反复翻转 `liveBackdrop` 重建整棵预览子树，导致收尾/关闭瞬间的 UI 帧飙至 `60.56ms` / `61.24ms`、触发 `CreateGraphicsPipeline-CompileAfterCacheMiss (31.97ms)` 与 `222` 次 Vulkan 纹理分配。
    2. `TodoBoard`/`Rollcall`/`Jw` 动画期间 `UI` 线程自身仅 `1–2.5ms`，但被 `postAndWait` 堵在 `RenderThread`（每帧重绘 `1539×849` 等离屏层、`~107 OpsTasks / ~204 FillRectOps`、`flush layers` 拖慢 `renderFrame` 超 `8.33ms` 触发 `Buffer Stuffing`）。
  - **v5 改动**：`HomeSectionPage.kt` 将 `homeFreezeWhile` 升级为 `CompositingStrategy.Offscreen` + `cacheKey`；`WanzaiMainShell.kt` 在二级页/浮层覆盖期间单层冻结 `WanzaiMainShell` 底座；`AppearancePage.kt` 固定 `ThemeOverviewPreview` `liveBackdrop = true` 并用离屏缓存冻结缩略图预览。
  - **v4 → v5 17U 配对实测对比（全量 JVM `243 suites / 1698 tests / 0 failures`）**：
    * **主题打开（`Theme` open）**：Janky **`19.23% (10) → 3.88% (4)`**，UI **P50 `36ms → 13ms` / P90 `150ms → 34ms` / P95 `200ms → 77ms`**，GPU P50 `16ms → 5ms`；Perfetto 结算尖峰 `60.56ms → 14.30ms`，`CreateGraphicsPipeline-CompileAfterCacheMiss` 归出 Top 20，`OpsTask` 从 `62/帧 → 22.4/帧`。（注：首帧尚未提前解码前 `f_014` 小预览顶部短时呈默认夜空，解码完恢复。）
    * **主题关闭（`Theme` close）**：Janky **`12.90% (8) → 1.82% (2)`**，UI **P50 `24ms → 8ms` / P90 `113ms → 48ms`**，Slow UI `7 → 1`、`Slow bitmap uploads 1 → 0`，Perfetto 首帧 `61.24ms → 12.23ms`。
    * **课堂签到关闭（`Rollcall` close）**：Janky **`20.37% (11) → 5.04% (6)`**，UI P50 `34ms → 22ms`，Slow UI `11 → 3`。
    * **待解决项（诚实保留）**：`TodoBoard` 打开（`14.39% → 16.92%`，`Slow bitmap uploads: 22`）与 `Rollcall` 打开（`6.27% → 11.89%`）仍未降下来；`wanzai_morph_v5` 证实即便 `WanzaiMainShell` 命中 `drawLayer [1200x2608]`，内部嵌套的 `LayerBackdrop`（`1539×849` 等子离屏层）仍每帧触发 `flush layers`，导致动画期 `OpsTask` 仍有 `72.7/帧`。

- **v4 三合一流畅度与视效调整（2026-12-14，17U 实测 `0D5255A5...`）**：
  - **已合入改动与主机回归**：
    1. 去回首页闪动与重播：`SpringMotion.kt` 保留滚动 `lag` 拖尾、移除 `Animatable(0f)` alpha/上移重播；`WanzaiMainShell.kt` 移除非相邻 Tab 跳转 `0.35f` 闪烁层。
    2. 全首页统一「教务」流体曲线与硬件圆角裁切：`RouteTransitions.kt` 对全部 `homeRouteTransitions` 开放 `380ms/300ms` 非对称贝塞尔曲线，并将 `HomeMorphClipShape` 统一为硬件加速 `Outline.Rounded`；`HomeSectionPage.kt` 在二级页覆盖期间（`!allowStatusBarIcons`）冻结首页玻璃采样。
    3. 主题页改单层等比展开：`AppearancePage.kt` 移除双份飞行 `PhoneThemePreview`、暗色遮罩与外层 `saveLayerAlpha` 叠层，`LocalRevealMotion.kt` 接入同款 `380ms/300ms` 贝塞尔曲线，并把 `bundledWallpaper`/`library.entries()` 与 `liveBackdrop` 延后至飞入结束。
    4. 主机回归：`243 suites / 1698 tests / 0 failures / 0 errors / 12 skipped`，`assembleDemo`（`SHA256 0D5255A5...`）与改动文件 `git diff --check` 通过。
  - **17U 实测结果（视觉通过，帧率诚实暴露仍存首帧/UI线程卡顿，未虚增进度）**：
    - **视觉与完整性**：`todo_open_v4` / `rollcall_open_v4` / `theme_open_v4` / `home_after_return_v4` 与主题开合 8 帧关键帧（`f_011..f_058`）均无重影、无白字状态栏、无字体压扁或黑闪；`应用 -> 首页` 返回对比度正常不闪烁（注：`ThemeOverviewPreview` 缩略图在飞行期间因 `liveBackdrop=false` 暂呈深色底，落地后切回浅色）；`LOGCAT_FATAL_COUNT=0`，普通包 `NORMAL_MATCH=True`，临时媒体已清净。
    - **真实 `gfxinfo` 数据（未改善到 120Hz 达标，保留待查）**：
      * `Tab Return (应用->首页)`：`97` 帧，`5` Janky（`5.15%`），UI P50 `17ms` / P90 `48ms`；
      * `TodoBoard` 开：`132` 帧，`19` Janky（`14.39%`），UI P50 `16ms` / P90 `38ms`，`Slow UI thread: 10`、`Slow bitmap uploads: 19`（未比 v1 `14 / 10.00%` 变好，证实瓶颈不在 `ContinuousRoundedRectangle` 路径裁切而在首帧组合/绘制开销）；关 `TodoBoard`：`93` 帧，`1` Janky（`1.08%`），UI P50 `12ms` / P90 `23ms`；
      * `Rollcall` 开：`255` 帧，`16` Janky（`6.27%`），UI P50 `13ms` / P90 `27ms`；关 `Rollcall`：`54` 帧，`11` Janky（`20.37%`），UI P50 `34ms` / P90 `73ms`、`Slow UI thread: 11`；
      * `Theme` 开：`52` 帧，`10` Janky（`19.23%`），UI **P50 `36ms` / P90 `150ms` / P95 `200ms`**、`Slow UI thread: 10`（关键帧 `f_012..f_021` 仍有连续相同字节卡帧）；关 `Theme`：`62` 帧，`8` Janky（`12.90%`），UI P50 `24ms` / P90 `113ms`。

- **17U v2/v3 视觉缺陷修复与真机复测闭环（2026-12-14，Device 17U `nezha` / SDK 37 / 120Hz）**：
  - **二级页状态栏深浅图标修复与 v2 复测通过**：在 `WanzaiMainShell.kt`（`allowStatusBarIcons = navDepth <= 1`）与 `HomeSectionPage.kt`（`HomeStatusBarIcons` 仅在无二级页覆盖时激活）解耦首页浅色天空状态栏图标覆写；v2 Demo（`SHA256 D59108F5...`）17U 实测确认 `Route.TodoBoard` 与 `Route.Jw` 均已切换为清晰深色状态栏图标，返回首页立即恢复白色状态栏图标。
  - **展开/收回半透明重影修复与 v3 复测通过**：在 `RouteTransitions.kt` 移除整层 `revealAlpha` 容器衰减（`alpha = frame.alpha`），并将裁切条件收口为 `clip = frame.radius > 0f || aperture.size != destination.size`；`RouteMotionContinuityTest`、`SectionPagerWiringTest` 更新并入全量回归（`243 suites / 1698 tests / 0 failures / 0 errors / 12 skipped`）。v3 Demo（`SHA256 6AA8071D...`）17U 实测 `TodoBoard` 展开与收回 30fps 视频解帧（`f_018..f_023`、`f_045..f_059`）确认全过程卡片外壳 100% 实底不透出底层「要处理」文字、等比缩放无压扁、圆角连续，Logcat 零异常。
  - **当前实测保留边界**：`TodoBoard` 与 `Jw` 原型已完成上述两项视觉修复且留在 17U 首页就绪；其余 6 个首页跳转路由（`Rollcall`/`Szty`/`Search`/`Scanner`/`TronHome`/`Zhgy`）尚未扩量切为方案 A 曲线，`TodoBoard`/`Jw` 打开首帧 `gfxinfo` UI 耗时（首次打开 10% / 4.55% Janky）与最终手感仍待用户上手后拍板。

- **17U 满血 Demo 实测（2026-12-14，HyperOS 4 / Android 17 / SDK 37 / 120Hz）**：
  - **装机与设备完整度**：已通过 `install -r` 安装最新独立 Demo（`SHA256 37A88C21...`），普通包 `com.muyao.wanzaihyperos` 安装前后 `SHA256 64b4ad68...` 完全一致；`screen_off_timeout=900000`、`stay_on_while_plugged_in=0` 未改动，Logcat 无致命异常，设备端及本机媒体临时文件已清理，Demo 留在首页待用户直接上手。
  - **已验证通过项**：
    1. 满血液态玻璃生效：`libglasmio_liquid_menu_sdf.so` 正常加载，分体式液态玻璃底栏主胶囊与右侧独立圆形「设置」按钮折射正常、顶部搜索与焦点卡正常，状态球无裁切，零黑块。
    2. 首页发灰修复现场复验通过：依次验证 `home_initial`、`TodoBoard`/`Jw` 返回后、非相邻 Tab 跳转后 120ms 急速打断（`应用 -> 首页`）及 `keyevent 4` 退回首页，5 组首页截图对比度与饱和度全部正常，无灰色褪色残留。
    3. 静置底噪与 120Hz 滚动：2s 纯静置底噪 `0` 帧；4 次首页纵向滑动（`857` 帧）Janky `6` 帧（`0.70%`），GPU P50 `10ms` / P90 `15ms` / P95 `22ms`（UI P50 `18ms` / P90 `34ms` / P95 `48ms`、`Slow UI thread: 6`）。
    4. 双原型路由与等比缩放：`Route.TodoBoard` 与 `Route.Jw` 均正常打开及返回；视频 30fps 解帧抽检（`f_007..f_040`）确认展开与收回全程等比缩放、字体无压扁、圆角连续无突变方角。
  - **实测新抓出的 2 个视觉 Bug（已定位源码根因，待用户拍板再改源码）**：
    1. **展开/收回中段半透明重影**（`RouteTransitions.kt:231-232`）：`revealAlpha = ((p - 0.12f) / 0.30f).coerceIn(0f, 1f)` 在 `p=0.12..0.42` 期间衰减整层容器 alpha（含白底背景），导致 `TodoBoard` 展开中段（`f_013`/`f_015`）及收回末段（`f_038`）卡片背景半透明，底层首页「课表/教务/消息/主题」与「要处理」文字以 ~40–60% 对比度透出形成文字重影（且这些帧中分体底栏仍处于前景）。
    2. **浅底二级页白色状态栏字体对比度过低**（`HomeSectionPage.kt:1105-1116`）：`LightStatusBarIcons(light, active)` 仅绑定 Pager Tab `active` 而未感知 `NavDisplay` 离开 `Route.Main`，导致 `TodoBoard` 与 `Jw` 在浅白底色下沿用白色状态栏时间/信号图标（对比「应用」Tab 已正确切为深色图标）。
  - **独立转场 `gfxinfo`（单窗口记录，不含用户主观观感定论）**：`TodoBoard` 打开 `140` 帧 / `14` Janky（`10.00%`，`Slow UI thread: 7`，UI P50 `15ms` / P90 `38ms`，GPU P50 `6ms` / P90 `20ms`）；关闭 `121` 帧 / `1` Janky（`0.83%`）；`Jw` 打开 `132` 帧 / `6` Janky（`4.55%`）；关闭 `107` 帧 / `0` Janky（`0.00%`）。

- **首页发灰修复（2026-12-13）**：实机截图确认 Demo 首页内容整体变淡而底栏/系统栏正常。根因在 `WanzaiMainShell` 非相邻 Tab 的 `tabJumpReveal`：alpha/scale 仅 `rv < .999` 时写入；animate/cancel 被新导航取消后 `finally` 原处于 cancelled coroutine，`snapTo(1f)` 不会执行，且 layer 没有在 idle 时显式恢复 alpha/scale。修复为显式 `tabJumpRevealActive` 状态、graphicsLayer 每次都写最终 alpha/scale、新选择先清残留，并在 `NonCancellable` finally 中 snapTo(1f) 后清 active。新增 `SectionPagerWiringTest` 回归守卫。
- **主机结果**：全量 JVM 1698 项（1686通过、12跳过、0失败/错误），`assembleDemo` 成功，变更文件 `git diff --check` 通过。Demo SHA256 `37A88C2103D6FD2E5BB51DD7B79CD734CA373F42E37C7FFAE9169B8CD68C3D44`。
- **真机复核**：10U `install -r` 仅更新 Demo 包，未清数据/未碰普通包。重进 Demo 首页后的 fresh screenshot 可见壁纸、课程卡片、快捷卡及文字恢复正常对比度；这是修复后静态首页确认。受设备 gate 阻断，尚未在修复版实测触发非相邻 tab 跳转并中断的复现路径，故根因与修复得到源码+回归支持，但该精确触发序列仍待实机复验。性能数据仍无单次动画有效样本，不宣称卡顿已解决。


- **主机验证**：全量 JVM `:app:testDebugUnitTest` + `:app:assembleDemo` 成功；JUnit XML 合计 1698 项、0失败、0错误；本轮相关文件 `git diff --check` 通过。
- **真机状态**：新 Demo 已安装到 10U，`topResumedActivity` 确认为 Demo MainActivity，screen timeout 仍为 600000ms。当前工作区未找到 `idle_check.sh` / `ui_bounds.sh`，因此未向日常机注入点按/滑动；动画观感、逆向返回和帧率均尚未真机验收，需用户直接体验或补齐安全闸门后再测。17U 未测。

- **本轮分级渲染（A2，2026-12-12）**：新增 `DeviceCapability` 纯函数档位及首次默认建议：SDK≤33→LOW（玻璃 off / quality low）、SDK34→MID（frost / default）、SDK≥35 且 RAM≥6GB→HIGH（liquid / max；其余高 SDK 设备降 MID）。只给从未保存过 `glass_mode` / 整块 `theme_customization_v1` 的新安装计算默认，已存偏好完全保留；这是按 SDK/RAM 的**启发式**而非可靠 GPU 判定，除 10U/17U 外尚未验证。新增3项纯逻辑测试覆盖目标档位、低档保护与档位单调性。
- **本轮主机验证**：` :app:testDebugUnitTest :app:assembleDemo` 最后一次重跑 `BUILD SUCCESSFUL`；JUnit XML 合计 1696 项、0失败、0错误；Demo 已安装到用户指定的 10U，普通包未碰。设备已有 `glass_mode=off` 与 `glassQuality=max` 由旧偏好显式保存，重装没有覆盖（符合守卫）。
- **真机性能边界**：此次新安装从引导页重新启动，滚动采样只收集到32帧（P50 6ms、P90 150ms），不是稳定首页滚动，**不作为首页性能通过证据**；10U 首页重复采样、首次安装无键默认的端到端验证、17U满血 liquid/max 120Hz验证均待完成。不得宣称10U/17U最终性能目标达成。


- **分工已更新**：主会话独占源码、构建、设备、差异审查；不再派写入worker。独立审查仅只读。超长源码任务按文件逐步小改，先编译再扩展。
- **已完成的动画源码范围**：搜索单进度/失效边界/回拖；主题双入口退出路径与hero进度交接；课程详情局部单进度；节次/提醒单一覆盖页控制；卡片边界按host window坐标及实际来源corner形状裁切。
- **最新主机结果**：当前全量 JVM 1683 项，1671通过、12跳过、0失败/错误；最新候选 Demo / optimized / 隔离 Debug + AndroidTest 均成功构建；git diff --check通过。详细SHA与测试归档在会话night-final目录。
- **隔离首轮结果**：10U隔离套件3项中2通过、1失败，观察到 `sky auto -> album`。源码确认 `UiPrefs.load()` 会恢复挂起壁纸事务；布局预览自动准备默认壁纸已加 `previewOnly` guard。该修复尚未在10U复测，不能将首轮失败归为单一根因，不清测试存档、不改断言。
- **模拟器导航观察**：Android Studio仍未成功安装，但API35 AVD已启动；候选Demo可打开主题设置并经系统返回回首页。此结果只证明模拟器可达，不证明手势中断视觉；搜索未验。
- **模拟器Runner结果**：合并suite名被白名单拒绝，改单suite后UiAutomation报already registered/Not connected，M1未完整执行。白名单未变，不算通过。
- **当前设备**：10U为unauthorized；隔离Debug包仍覆盖正常版。原正常APK备份及签名一致，屏幕超时已复原600000ms；未清数据，未能恢复安装（设备授权当前阻断）。
- **当前设备阻塞**：10U屏幕已唤醒，仍锁屏。设备正常版目前由隔离 Debug 包覆盖；原正常包已备份且签名一致。屏幕超时已恢复600000ms。锁屏时不安装、点按、解锁或运行instrumentation。
- **明确未完成**：真机10/10隔离测试；真实卡片源/目的内容交接及单条待办嵌套共享；壁纸双来源预测式交互取消；新版ABBA性能收益。当前不宣称100%或视觉“丝滑”。


- **最新授权**：用户确认回退后主题可进入，并批准逐项重做动画。普通详情必须保留真实「来源卡片→整页→原卡片」形变，不以普通横移或大页缩至88%替代；首页设计不改。
- **V2执行**：保存12个相关文件及3个额外来源文件的独立开工快照。DSH搜索单连接失败、备用单受ACL阻断后，用户授权主会话亲自接手；主会话已修正搜索减弱动效瞬消、失效来源居中收缩、回拖无响应，并增加行为测试。卡片代理返回实测host原点和终点接线后，主会话修正多余括号与测试参数名。搜索/卡片接线修正后全量JVM回归实际通过：238套件、1674项，1662通过、12跳过、0失败/错误。之后主会话继续修改主题手势完成后免二次退场、真实结束清来源和设置入口清旧来源；该新批次编译及6套件40项定向回归通过，0失败/错误/跳过；不等于真机视觉通过。卡片真实来源形状、内容交接与失效连续性仍未完成，禁止装机冒充完整形变。
- **夜间实际进展（2026-12-10）**：主会话已实现课程弹层、主题双入口、节次/提醒的单一局部进度控制，移除横移后再缩回/外层再退场；来源形状按真实连续圆角或胶囊传递；卡片正文单位缩放、真实host坐标裁切、失效边界保留并淡出。最新全量JVM：240套件、1682项，1670通过、12跳过、0失败/错误；隔离Debug与AndroidTest构建通过。上一份Demo/optimized构建通过但不含最后卡片降级改动，局部手势禁用恢复保护之后最终全量回归完成：240套件、1683项，1671通过、12跳过、0失败/错误；Demo/optimized再次构建并通过签名核验。当前设备未安装V2，隔离测试包需在真机验收前按最新源码重建。
- **未完成边界**：卡片源内容与详情的一对一交接、单条待办嵌套来源、壁纸交互式预测返回尚未完成；新版视觉、ABBA性能与10项隔离真机测试未通过。10Ultra已锁屏，停止设备动作，不更改锁屏/休眠，不虚增进度。
- **当前设备**：10U为用户点名设备；试验版仅运行隔离Debug进程。该Debug包尚未恢复正常包；正常包备份与签名信息已留存，须等解锁后先 `install -r` 恢复并核实哈希。

- **阻断回归**：用户报告新候选无法进入主题设置；此前 JVM 测试与启动检查不足以证明关键导航可用。停止候选推广及新增动画修改，不再把当前双包作为可用交付。
- **恢复动作**：仅回退本轮覆盖安装的独立 Demo 到安装前备份，保留数据与正常版；包哈希与页面恢复分开核验。源代码保留现场，不用 Git reset/restore 覆盖已有未提交工作。

- **授权范围**：保持首页现有设计，重做搜索动画，统一详情/设置子页进出与预测返回；优先复用已接入的 Compose / Glasmio 能力，不整体升级依赖，不改业务接口。
- **基线**：保留现有分支及全部未提交工作区；开工前已保存本轮涉及文件的原样副本与两个构建变体 APK。修改前 SearchMotionTest 为 7 项、0 失败、0 错误、0 跳过，不代表视觉验收通过。
- **执行**：搜索和共享返回通过 DSH worker 分文件处理；主会话已复审并修正返工中的 API 错误、未声明变量、回调归属和测试接线。搜索改为单一绘制阶段裁切进度；设置去除重复边缘手势；首页来源释放改为观察导航库实际完成状态。保留既有首页设计，不安装未通过候选。
- **验收边界**：修改后 6 个定向 JVM 套件共 69 项、0 失败、0 错误、0 跳过；全量 JVM 回归已完成：237 套件、1660 项，其中 1648 通过、12 跳过、0 失败/错误；Demo 与 optimized 均构建成功，候选签名各自与旧版一致。尚无有效新旧帧时对比；旧录屏只有 20 个编码帧且帧统计有效样本为 0，已拒绝作为性能基线。用户改派小米10Ultra后，候选Demo已覆盖安装、设备APK哈希与构建一致，并已启动取得进程；正常版与应用数据保留。修正后的采集链路在10Ultra跑通，录制期间空闲检查0.881s，获得105个有效帧；但视频意外包含输入法私人建议，已删除视频和全部解帧，不作视觉交付。新旧动态对比及隔离测试仍未完成。单测不代表视觉或零掉帧验收。
- **数据/安全**：Demo 安装包身份与进程内演示模式分开核对；只使用完整示例数据进行 UI 交互，不登录、清数据或提交校务写操作。真机前台切出目标应用时暂停设备操作，主机实施继续。
- **进度**：下方原有四阶段权重与 13% 加权基线保持；本轮未通过的新候选不计完成度。整套 UI 不宣称 100% 完成。

### 2026-12-05 历史快照（保留作对照，不作为新候选结论）

- **当前分支 / HEAD**：`glasmio-visual` @ `79063e03`
- **工作区基线**：保留原有 34 个未提交源文件与 `AGENTS.md` / `CLAUDE.md` / `STATUS.md` 三份未跟踪治理文档；所有暂存区原内容保持，当前新增的未暂存诊断改动仍限定在已有文件内，未提交或推送。
- **当前阶段**：按用户决定暂停性能归因，转向首页状态球 UI/交互整改。此前性能对照未证明稳定收益，不作性能修复验收。首页 A 方案已明确获批（见下）；当前新接线尚未编译通过，正在修复，不能以旧单测/构建结果替代新候选验收。
- **已批准的首页 A**：单一状态球＋现有「此刻」玻璃卡肩部状态＋卡沿反馈作为整体；读取/成功/失败共用真实首页状态源，不再加球旁提示胶囊；轻盈上浮/横向回应及日期、卡片微弱反向视差，不再下压或孤立平面侧倾。不授权重排整个首页，不把设备材质性能限制推导为永久删玻璃。
- **历史交互基线（用户核查确认）**：直接移动超过系统 touchSlop 即拖动，不等静止长按；维持已接受的受限跟手与松手回位（接受版实现限幅 12dp）。静止长按查看真实状态，不轮播换脸。点按看向触点、双击单圈自旋有获批交接记录；双击原始答复未定位，不提高证据等级。
- **验收边界**：保留球的视觉身份和默认跨卡布局；具体上浮/视差/回弹数值是待真机验收的实现参数，不是用户指定值。不得以构建通过代替审美验收；旧「透明胶囊＋3°侧倾」已被否决。其它页面原有提示挤开文字的历史需求不在此次首页整改范围内。

---

### 已有证据（历史实测 / 历史记录）

| 维度 | 证据状态 | 具体结果 | 适用范围说明 |
|---|---|---|---|
| **8Hz 动态亮度采样 ABBA 对比** | 历史真机实测 | 主题滚动 P95 帧耗时由 **`33.8ms / 25.1ms`** 降至 **`8.5ms / 8.0ms`** | 历史 ABBA 对照数据，用于证明主题滚动采样节流收益；该数据属于另一台设备，不代表骁龙 865 性能 |
| **JVM 单元测试历史 XML 汇总** | 历史构建 XML | 共 **`1615`** 项：**`1603`** 通过、**`12`** 跳过、**`0`** 失败、**`0`** 错误 | 历史测试 XML 汇总记录，**不替代**最新未提交候选的真机回归 |
| **顶栏相位延迟代码候选（2026-12-04）** | 代码 / 构建 / 真机对照 | `IosTopBar` 动画 alpha 改由 `graphicsLayer` 消费；保留动画与模糊参数；JVM 单测、隔离 AndroidTest 编译与 A/B optimized 构建通过；r5 四轮 ABBA 已完成 | 首页 >25ms 计数配对为 20→34 与 19→11，方向翻转；未证明稳定收益，不作性能修复验收 |

- **r9/r10/r13/r14 trace 汇总（2026-12-04）**：r9 51,489,355 bytes（SHA `BA4CEB…CF02`），r10 137,626,966 bytes（SHA `A68BD4…7824`），r13 128,466,128 bytes（SHA `D76001…CB00`），r14 131,341,639 bytes（SHA `959F5E…505B`）；每轮均核对测前 APK 回滚。
  - r9 全 trace 约 11.5s、353 root frames，14 个 >25ms、5 个 >35ms。最大 298.778ms 帧位于 cold/first-layout，含 278.939ms `Record View#draw()`、196.949ms `AndroidOwner:measureAndLayout`，以及多段 45–55ms `TextStringSimpleNode::measure`；不当作暖滚动根因。
  - r9/r10 marker 未解析，Systrace parser errors=3/4；混合窗口不作暖滚动指标。
  - **r13/r14 有效 warmed-scroll**：两轮 phase marker 全部从 raw ftrace 解析。暖机 60.276s；独立滚动窗口 10.530s/10.367s，root frame 数 603/569，`>25ms` 为 42/30、`>35ms` 为 9/12，max 42.828/65.503ms；P50 10.720/10.802ms，P90 23.591/22.457ms，P95 26.086/25.250ms，P99 39.903/39.505ms。手势频率导致帧数不同，单次对照方向混合，不证明整体改善。
  - 暖滚动长帧主线程映射：r13 的 42 个 >25ms 帧中，7 个 `Record View#draw()` >20ms，33 个 `postAndWait` >20ms，35 个 wait ≥ record；r14 以 main track=3351 重映射后的 30 帧中，7 个 record >20ms、15 个 wait >20ms、22 个 wait ≥ record。两轮 max 42.828/65.503ms；`shader_compile` slices 为 23/28，与长帧时间区间重叠 7/5 帧。r14 165.357ms shader slice 的 parent 是 RenderThread `OpsTask → FillRectOp`，但 trace 无 thread CPU duration、且该 span 的帧关联需按 RenderThread track 重算，故不将其当作实际 compiler CPU 耗时。所有 overlap 仍非因果证据。

  - FocusGlassCard section 在两轮暖滚动中多次约 31–34ms，但标记覆盖整张卡片子树，不等同单个玻璃 effect 成本。当前证据不支持删动效或直接改玻璃路径。下一轮只做**匹配手势节奏的多轮暖滚动采集**：保持配置/设备温度条件一致，逐秒拆分前 3 秒与稳态，分别统计 main `Record View#draw()`/`postAndWait` 主导帧，并按每帧区间统计 shader_compile overlap。不得仅凭 overlap 改产品代码；先看稳定重复点，再设计一个单变量 optimized A/B。
- **源码/设备恢复**：HomeSky/FocusGlassCard 临时标记已移除，AiBall 标记无残留；JVM 单测和 optimized build 通过，未改产品绘制/动效。设备 APK SHA 与测前包一致，超时 600000、stay=2。

| 阶段 | A-a root / >25 / >35 / max ms | B-a root / >25 / >35 / max ms | B-b root / >25 / >35 / max ms | A-b root / >25 / >35 / max ms |
|---|---|---|---|---|
| 启动早期空闲 | 137 / 4 / 2 / 64.090 | 152 / 1 / 1 / 36.612 | 140 / 4 / 1 / 90.528 | 115 / 8 / 1 / 110.373 |
| 首页滚动 | 193 / 16 / 6 / 53.951 | 257 / 13 / 6 / 53.916 | 192 / **65** / 4 / 51.377 | 221 / 18 / 6 / 53.452 |
| 主题滚动 | 372 / 0 / 0 / 16.076 | 345 / 0 / 0 / 16.009 | 317 / 1 / 0 / 29.927 | 309 / 1 / 0 / 31.402 |

- 主题滚动 16×16 probe：A 两轮各 `9`；B 两轮均 `0`。启动早期 A 为 `40 / 36`、B 为 `0 / 0`。首页滚动 A 为 `50 / 36`、B 为 `19 / 10`，并非完全归零（不同节点可各自完成首次样本）。`copyImageInto` 次数与 probe 相同；`setSurface` 次数 A-a 为 `80 / 100 / 18`、A-b 为 `72 / 73 / 18`，B-a 为 `0 / 38 / 0`、B-b 为 `0 / 20 / 0`（各按 early/home/theme 顺序列出；不可将 inclusive 时长相加）。
- 方向判断：启动早期 >25ms 计数两对均 B 少（`4→1`、`8→4`），但首页 >25ms 为 `16→13` 与 `65→18`，B-b 的 `65` 是显著离群值；FrameTimeline Late+App Deadline 配对也方向翻转。**总体结论不一致，不能宣称流畅度提升或因果修复。**
- 数据质量边界：每条 trace 的 `frame_timeline_event_parser_errors` 为 `591–656`，`ftrace_setup_errors=37`；traced buffer 丢失计数为 0，但解析器错误足以使 FrameTimeline 只作方向性参考。`Buffer Stuffing` 且 On-time Present 不当作可见掉帧。不得由 trace 推无插桩 FPS。
- 设备恢复证据：四轮顺序 A-a / B-a / B-b / A-b，8 个阶段标记各齐全；最终安装 APK SHA 与 A 完全一致；`stay_on_while_plugged_in` 从 `2` 恢复为 `2`。诊断开关只在隔离 B 源码副本设为 true，主工作树默认 false。详细原始证据留在本机取证目录，不把绝对路径、设备 serial 或大体积 trace 写入公开仓库。

#### 顶栏 phase-deferral 代码候选 A/B（2026-12-04）

- A 为主工作树 `optimized` 包；B 为隔离快照，只应用相同的 `IosChrome.kt` phase-deferral 优化。A/B 包大小相同、签名证书相同；工作树源文件快照按 Kotlin 与 Gradle/资源范围比对，仅 `IosChrome.kt` 优化代码不同。两包 SHA 指纹已记录于本机实验 state，不写入公开文档。
- r4 在安装前由锁屏守卫中止，无帧样本；随后 r5 完成 A-a / B-a / B-b / A-b 四轮，每轮 8 个阶段标记齐全，执行返回码均为 0。

| r5 阶段 | A-a root / >25 / >35 / max ms | B-a root / >25 / >35 / max ms | B-b root / >25 / >35 / max ms | A-b root / >25 / >35 / max ms |
|---|---|---|---|---|
| 启动早期空闲 | 102 / 4 / 2 / 58.257 | 100 / 3 / 2 / 61.913 | 129 / 4 / 1 / 94.000 | 64 / 6 / 2 / 79.025 |
| 首页滚动 | 188 / 20 / 3 / 66.308 | 176 / 34 / 3 / 48.469 | 253 / 11 / 4 / 65.755 | 236 / 19 / 4 / 67.545 |
| 主题滚动 | 350 / 0 / 0 / 18.911 | 332 / 1 / 0 / 29.231 | 334 / 2 / 0 / 28.933 | 337 / 0 / 0 / 17.268 |

- **验收结论**：独立只读复核与主会话判断一致：未证明可复现改善。首页 >25ms 配对 B−A 为 +14 / −8；>35ms 两对均不变；最大值虽两对下降，但计数方向不一致且各轮帧数不同。不能把原始计数视为固定分母掉帧率，也不能据此认定因果收益或回退。
- **数据边界**：四轮 `frame_timeline_event_parser_errors` 为 601 / 645 / 591 / 536，`ftrace_setup_errors` 均为 37；FrameTimeline 仅作受限参考，不推算 FPS、不把 Buffer Stuffing 单独认定为可见掉帧、不累加嵌套 inclusive 时长。进一步逐帧抽查 A-a/B-a/B-b/A-b：首页 `>25ms` root 帧分别有 20/34/11/19 个；自定义 RenderThread `shader_compile` 时间与其中 4/3/4/5 个帧时间区间重叠，最慢帧约 66–68ms 中与编译重叠的最长单段约 17ms。另有一些长帧主要在 `Record View#draw()`，而另一些主要等待 `postAndWait`。**这些是区间重叠描述，不等于因果归因**；尚未把 shader 编译映射到具体组件/效果，也未证明关闭或更改某个效果能改善帧耗时。下一步需先取得独立只读代码审查并做逐帧跨线程因果链/组件标记，不直接改绘制代码。
- **恢复口径**：最终 APK SHA 与 A 控制包一致，`stay_on_while_plugged_in` 从 2 恢复为 2；但测前已装包 SHA 不同于 A，因此仅可称恢复 A，不能称原样恢复测前版本。未卸载或清除应用数据。
- **下一步定位方案**：现有 trace 的 `shader_compile` 与首页长帧只体现部分时间区间重叠，其他帧主要落在 `Record View#draw()` 或 `postAndWait`；尚无逐帧组件身份/调用链。下一轮优先补充同时对齐 app 主线程录制、RenderThread shader/flush 与 `doFrame` 的同轮 Perfetto 证据。AiBall Canvas 自身 trace section 只能测主线程录制区间，不能单独证明 RenderThread 因果；未设计好跨线程标记前不应据此改动绘制代码。



---

### 待验证与未解决项（Current Gaps）

1. **最新候选尚未真机回归**：包含 `AppearancePage.kt`、`WallpaperEditor.kt`、`WallpaperTransitionTest.kt` 未暂存修改在内的最新候选版本，尚未在真机完成 10 项隔离 UI 测试回归。
2. **启动长帧与暖滚动长帧尚未分离**：r9/r10 marker 未解析，暖机后滚动独立统计待补采。
3. **双来源壁纸转场未全达 `≥ 8/10`**：当前壁纸与预设壁纸双来源在打开/中断返回场景下的流畅度与视觉一致性尚未全部达到 `≥ 8/10` 验收线。

---

## 接下来 3 个里程碑

### Milestone 1：最新候选 10 项真机测试
- **目标**：验证当前工作区最新候选在隔离真机环境全量通过。
- **执行方式**：以 `-PuiRepairTests=true` 构建并经 `adb -s <SERIAL> install -r` 安装，通过 `UiRepairAndroidJUnitRunner` 在 `:ui_repair_lab` 隔离进程执行全部 3 个离线套件共 **10 项测试**：
  - `UiRepairDeviceTest`（3 项）
  - `UiRepairWallpaperDeviceTest`（2 项）
  - `WallpaperExifDecodeTest`（5 项）
- **通过标准**：10/10 全绿，零崩溃，不触碰生产进程与用户偏好。

### Milestone 2：骁龙 865 代码级性能优化
- **目标**：定位启动与滚动长帧根因，保留动效，先测量、再定向优化。
- **执行方式**：先采冷启动窗口，再执行至少 `60s` 暖机；随后只记录首页滚动独立窗口并验证起止 marker 均能在 Perfetto 中解析。若 marker 缺失，丢弃本轮归因结果，不与冷启动窗口混算。
- **通过标准**：形成可复现的配对耗时对照表与明确根因结论，并通过 optimized 真机对照证明代码优化收益；无稳定收益的候选不计为性能修复。

### Milestone 3：双来源壁纸转场中断返回验收
- **目标**：验证「当前壁纸」与预设壁纸双来源转场的中断返回体验全部达标。
- **执行方式**：对两种壁纸来源分别在 **`.25s` / `.4s` / `.55s` / `.7s`** 四个中断时间点验证返回动效连续性、落点对齐与草稿零污染。
- **通过标准**：双来源在 4 个中断点均无闪跳/错位/误写入，综合视觉与手感评估全部达到 **`≥ 8/10`**。

## 当前动画改造状态（2026-12-11：M1 隔离回归11项通过，M2 首页 Scene 样板主机与隔离验证完成）

- **M1 壁纸套件**：`UiRepairWallpaperDeviceTest` 2/2 通过。测试侧递归刷新 Android 13 `AccessibilityNodeInfo` 并清理 Android 14+ automation cache；reduced-motion fixture 在 Lab Activity 退出时恢复隔离偏好；原画测试标签采用 `AppearancePage` 当前可见文案“城院北校 · 鲸鱼娘”。产品 bounds 与 2 px 原断言未改弱。
- **M1 EXIF 套件**：`WallpaperExifDecodeTest` 5/5 在 10U 全通过。首轮官方 idle gate 判 BUSY 后未执行；后续 gate 通过后完成。
- **M1 普通包恢复**：全部测试后普通 APK finally 恢复，SHA 与已知备份匹配；`screen_off_timeout=600000`，未清应用数据。设备最后在线、Awake、未锁，普通 App 保留前台、未强制关闭。
- **M2-A 生命周期隔离**：UiRepairDeviceTest 7/7 在 10U 通过，覆盖 long-press spring reversal、page inactive scene snap、reduced-motion endpoints、离线 hero fixture 与原三项 UI 用例；普通 APK finally 恢复 SHA 匹配。
- **M2-C 合成 hero fixture**：debug Lab 有明确离线文案的日期、状态球、反馈卡；7 项 suite 确认 bounds 几何、HeroMotion offset/contact 非零及释放归零。是合成布局/运动回调验证，不是首页真实视觉验收或用户评分。
- **M2-B Glasmio Popup**：cross-window luminance probe 在 10U 未产出有效 sample，生产 Tooltip 保留既有 Surface，不接未经验证的 GlassSurface。
- **最新执行覆盖（2026-12-11 21:17）**：补齐 percentile helper 后全量 JVM / Debug / AndroidTest 构建成功；新增帧统计断言的 UiRepairDeviceTest 实测 6/7，hero 用例未获得有效新帧。采集原指向普通进程，现已改为明确的隔离 LAB_PROCESS，待重建复测，不算修复通过。主机 SHA 清单生成出现 PowerShell 管道绑定错误，本轮源码 hash 锁定证据不完整，不用于性能验收；脚本已改为显式 LiteralPath。
- **M2-D 合成手势帧诊断（2026-12-11 23:22）**：官方 gate FREE 后用匹配签名的 Debug + AndroidTest 包运行隔离 `UiRepairDeviceTest`，`OK (7 tests)`。HeroGesture 取得 94 个有效新增帧；P50 6.920965ms、P90 54.3637266ms、P95 66.4104472ms、P99 89.6608544ms、max 96.631223ms；>8.33ms 23 帧，>16.67ms 21 帧。该测量来自合成 Lab 手势，仅证明摘要链路和隔离样例，不是首页真实性能，单轮数据也不满足 ABBA/重复性通过条件。原始摘要留于本机 scratch。
- **设备回滚**：测试结束后首次 finally gate BUSY（12s）阻止恢复；后续 gate FREE（166s）后以 `install -r` 恢复普通 APK，SHA `64b4ad68b4dd0ee495206e4ecf645745d29b7925a3010f1c87e208044a7b5658` 与备份完全一致，screen timeout `600000ms`；未清数据。
- **M2 帧摘要修复**：摘要由 instrumentation status stream 直接携带，避免读取不存在的 Logcat tag；PowerShell 摘要提取和尾部清理已改正。AndroidTest 构建成功；全量 JVM 241 suites / 1688 tests，1676 通过、12 跳过、0 失败/错误；`git diff --check` 通过。
- **M3 已启动，未完成**：来源矩阵已建立（见独立 matrix 文档），明确 HomeMorph、NavDisplay predictive session、overlay `GlobalPredictiveBack`、Wallpaper editor transition、AppearanceUndo transaction 是不同 owner；M3-A 尚需逐个 source key→route mapping 的完整源码复核，M3-B/C/D 真机视觉与取消/返回矩阵未做。无 M3 产品代码改动。
- **当前设备**：普通 APK SHA 与备份一致，timeout `600000ms`；本轮结束未再运行 App 或发触摸输入。
- **2026-12-12 下午方案 1 三模块全量落地（总大脑 + DSH 并发派单）**：
  - **模块 1（120Hz 按需采样与首页按钮/卡片手感）**：[HomeSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt) 与 [HomeDashboard.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/home/redesign/HomeDashboard.kt) 落地 `homeFreezeWhile`（状态球液态融球/拖拽非滚动期间冻结焦点卡与快捷按钮动态玻璃重采、复用 `GraphicsLayer` 逐位保真）、`delay(350)` 闲时预热 `LiquidMenuShaderPrograms`（关玻璃零创建）、以及全首页快捷按钮与待办/签到/体测卡片的 `0.96f` 瞬时按压物理反馈（`homePressFeedback`）。
  - **模块 2（顶部搜索动画 + 卡片展开弹簧重做）**：[SearchMotion.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/search/SearchMotion.kt) 升级临界阻尼高刚度弹簧（展开 `560f` / 收起 `680f`），将内容 `0.25→0.55` 平滑显现内联进 `graphicsLayer` 消除每帧重组；[RouteTransitions.kt](app/src/main/java/com/muyao/wanzaihyperos/nav/RouteTransitions.kt) 卡片形变弹簧升至 Open `540f` / Close `620f` / Cancel `660f` + 更快的 `0.04→0.28` 内容显现。
  - **模块 3（设置页进出动画大统一 + 底层玻璃暂停）**：[HomeLayoutPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeLayoutPage.kt) 与 [AppearancePage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppearancePage.kt) 消除父子双进度二次 `slideOutHorizontally` 重复退场并在拖动时消费返回防穿透；[SettingsMotionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/SettingsMotionPage.kt) 与 `AppearancePage` 按钮关闭统一重置 `backEdge` 为 `EDGE_LEFT`；[WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt) 将 `!appearanceVisibility.isIdle` 纳入 `overlaysVisible` 暂停底层玻璃采样。
  - **全量回归与产物**：JVM `242 suites / 1693 tests`（1681 通过、12 跳过、0 失败/错误）；`Demo`（SHA `01b9ef1f…`）与 `Optimized` 均构建通过。10U 已更新最新独立 Demo（普通版 SHA `64b4ad68…` 未动）；17U 当前已断开 ADB，待重连后实测 120Hz 满血对比并由用户拍板。
- **2026-12-12 午间 A+B 融合全套重做与 10U 实测验收**：
  - **分体式液态玻璃底栏**：[GlassBar.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/liquid/GlassBar.kt) 落地 Glasmio 原生分体底栏（左侧 4-tab `GlasmioNavigationBar` 主胶囊 + 右侧独立 `62.dp` 圆形 `GlasmioIconButton`「设置」），已登记 `GlassSurfaceId.NavBarDetachedAction`，10U 截屏视觉 QA 通过。
  - **首页状态球真液态融球**：[HomeSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt) / [AiBall.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/ai/AiBall.kt) 接入 `LiquidMenuMorphSurface` + `LiquidMenuMorphMotion` 主窗同层 Overlay，共享主窗 `skyBackdrop` 与懒预热 `LiquidMenuShaderPrograms`；关闭液态玻璃时零创建走轻量实底。10U 长按截屏视觉 QA 通过。
  - **二级界面小球防裁切**：[RefreshStatusCapsule.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/design/RefreshStatusCapsule.kt) 移除 `AiBallFeedbackRow` 根节点 `.clip(RoundedCornerShape(24.dp))` 并将小球容器置顶 `zIndex(2f)`。
  - **侧滑返回层级铁律**：[WanzaiMainShell.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt) 注册互斥非首页 tab `BackHandler`（切回首页不退桌面），[AppearancePage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppearancePage.kt) `busy` 态消费返回；10U 实测从课表 tab 按返回精准回到首页（`BACK_TO_HOME_VERIFIED=True`）。
  - **课表课程弹窗彻底重构**：[TimetableSectionPage.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/TimetableSectionPage.kt) 消除 `12.dp * (1 - t)` 方底填角 bug，改为 `12.dp → 26.dp` 连续大圆角轮廓 + 上下渐隐柔和遮罩 + 精简实用课程信息与「补节次时间」入口 + 无障碍 `paneTitle`；10U 截屏视觉 QA 通过。
  - **壁纸预测式左缘拖动返回 + 容器形变平滑淡入**：[WallpaperEditor.kt](app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/WallpaperEditor.kt) 升级 `PredictiveBackHandler`（跟手缩回 + 取消弹簧回弹 + 零误写）；[RouteTransitions.kt](app/src/main/java/com/muyao/wanzaihyperos/nav/RouteTransitions.kt) 补齐容器展开前段平滑淡入。
  - **10U 关闭液态玻璃性能实测**：Demo（SHA `d0abe0c2…`）切至关闭液态玻璃后，首页状态球交互 P50 从 `40.38ms` 降至 **`14.80ms`（-63.3%）**、P95 从 `76.08ms` 降至 **`20.98ms`（-72.4%）**、Max 降至 **`28.78ms`**；普通版 APK 完好（SHA `64b4ad68…`）。
  - **全量主机验证**：JVM `242 suites / 1692 tests`（1680 通过、12 跳过、0 失败）；`Demo` 与 `Optimized` 均构建成功。
  - **小米 17 Ultra（8E5）满血液态玻璃实测**：安装独立 `.demo` 包（SHA `d0abe0c2…`，普通版 `normal_unchanged=true`）：
    * 静止噪声地板：0 帧；
    * 满血液态玻璃首页滚动（511 帧）：**Janky 7 帧（1.37%）**，GPU P50 `11ms` / P90 `16ms` / P95 `19ms`；
    * 状态球 `LiquidMenuMorphSurface` 真液态融球 + 拖动：R1（首次 shader 预热，140 帧）Janky 14.29% → R2（419 帧）Janky 4.06%、GPU P50 `9ms` → **R3 稳态（489 帧）Janky 4 帧（0.82%）、Slow UI thread 2 帧、GPU P50 `7ms` / P90 `15ms` / P95 `16ms`**。
  - **剩余项**：两台设备均保留独立 `.demo` 包供用户亲自上手最终拍板（均未触碰普通版）。
- **2026-12-12 夜间自主推进总验收（总大脑 + DSH 派单闭环）**：
  - **M2-B1 单变量性能优化与 10U 配对实测**：消除 `AiBall.kt:133` 未使用 `tipProgress` 顶层读取并将 `AiBallStatusTooltip.kt` 的 `progress` 改为 `() -> Float` 延迟至 `drawWithContent`/`graphicsLayer` 读取（保留全部视觉与物理参数）。独立 Demo `optimized` 包（`com.muyao.wanzaihyperos.demo`）10U 实测静止噪声地板 0 帧；A1（3 轮均值 P50 40.38 / P95 76.08 / P99 90.58ms）→ B1（P50 38.03 / P95 64.60 / P99 75.28ms）→ A2 回测（P50 42.53 / P95 79.42 / P99 94.72ms）→ 最终融合版（SHA `5fceae89…`，P50 37.26 / P95 58.18 / P99 69.53ms），方向 100% 一致，P95/P99 稳定下降约 23%–27%。
  - **M2-C 独立视觉 QA 补录验证**：10U Demo 首页补录静止长按 1.6s 展开 Tooltip + 0.55s 快速反向 24 帧关键帧，独立视觉评审确认展开清晰无裁切、颈部与圆角连接自然、零黑块/闪回/残影（AI 独立参考分 8.8/10，待用户醒来最终拍板）。
  - **M3-A 来源矩阵 100% 闭环**：全仓 19 处 `homeMorphSource` 调用点核实完成（确认 `NotifySectionPage` / `SettingsSectionPage` 未接线、`TimetableSectionPage` `tt-jw` 走 `armOnPress` 路径）。
  - **M3-B / M3-C / M3-D 6 项确凿缺陷修复与真机录屏验证**：
    1. 消除 `HomeDashboard.kt` 快捷栏二次 `open()` 抹掉来源（`Route.Search` 移至根回调，默认首页「教务」磁贴恢复卡片 Morph 并已 10U 录屏）；
    2. 快捷栏 source key 统一加 `quick-` 前缀消除与首页卡片冲突；
    3. 移除 `HomeMorph.kt` `resolveFor()` 无 key 校验的 `armedPress` 盲劫持，改为 `WanzaiRoot.kt` `openApp` 各路由分支显式 `open(route)`；
    4. 修复 `WanzaiRoot.kt` `morphTransitionKey` 残留；
    5. 修复 `RouteTransitions.kt` 减弱动效下 morph open 补淡入（`alpha = p`）；
    6. 修复 `AppearancePage.kt` 壁纸保存返回二次落点（`closeEditorForSave()` + `clearEditorSharedState()` 延后至 `current = edited` 同帧及 `finally`）。
  - **M3-C / M3-D 10U 录屏与独立视觉 QA**：采集双来源壁纸（`current` + `builtin-sea`）× `.25/.4/.55/.7s` 共 8 组真机录屏与 `ffmpeg` 真实 PTS 解帧，以及 M3-C Predictive Back 边缘手势取消/提交 17 帧；独立视觉 QA 抽检全部确认无黑屏、闪回、串图、叠影残留。
  - **全量主机回归与设备收尾**：全量 JVM `242 suites / 1692 tests`（1680 通过、12 跳过、0 失败/错误）；`Debug`、`AndroidTest`、`Demo`、`Optimized` 4 变体全构建通过；10U 普通版 APK 完好（SHA `64b4ad68b4dd0ee495206e4ecf645745d29b7925a3010f1c87e208044a7b5658`），`screen_off_timeout=600000`，临时文件已清空。
  - **诚实保留未满 100% 边界**：用户本人最终观感评分（≥ 8/10）、壁纸编辑器预测式拖动返回（D2 功能缺口）、以及进一步压低 RenderThread 20ms 玻璃重采成本留待醒后确认。
- **M2/M3 下一步主机闭环（2026-12-11 23:49 后）**：新增 `M3SourceContractTest` 3 项，约束 HomeMorph 关键来源 key、route/nav owner 与 overlay PredictiveBack owner 分离、Wallpaper source key/lease 与 AppearanceUndo 事务边界；定向 3 项通过。全量 JVM 更新为 242 suites / 1691 tests，1679 通过、12 跳过、0 失败/错误；`git diff --check` 通过。帧摘要清理脚本从 instrumentation stream 提取并清除协议尾部，纯主机自检通过；设备未复测。
- **M3-A 状态**：只读来源矩阵 + 3 个 source-contract 已建立；Notify/Settings modifier source keys 与部分动态 action target 仍待逐项核实。此为主机结构基线，不代表所有来源真机覆盖；M3 仍 0%。
- **M2-D 边界**：合成 Lab gesture 单轮帧分布为 94 帧，P50 6.920965ms、P90 54.3637266ms、P95 66.4104472ms、P99 89.6608544ms、max 96.631223ms；>8.33ms 23、>16.67ms 21，有明显长帧。不是首页真实性能；无重复轮次/ABBA/温态配对，不通过 M2-D。
- **22:51 帧诊断隔离真机结果**：官方 gate FREE（idle 939s，设备型号/awake/unlocked/focus 均符合）；配套 Debug 与 AndroidTest 包经签名/hash 检查后 `install -r`，输入源/APK 在测试期间 hash 未变。`UiRepairDeviceTest` 完成 `OK (7 tests)`，包含 HeroGesture 的有效新 gfxinfo 帧非空断言，因此证明该隔离手势窗口至少解析出有效帧。测试完成后 gate BUSY（17s）阻止 finally 安装；后续 gate 再通过（idle 127s）后手动 `install -r` 恢复普通 APK，SHA 与基线完全匹配，screen timeout `600000ms`。本轮未清数据。
- **帧指标口径**：instrumentation 只保留 `OK (7 tests)`，本次未留存可核对的 frame count/P50/P90/P95/P99/max 摘要文件；因此仅确认有效帧非空，不报告延迟数值、不称性能达标或真实首页性能通过。仍需修正报告落盘/可见性并重复采样，真实首页视觉评分、ABBA 与温态重复性未完成。
- **主机回归**：此前独立 JVM 全量 241 suites / 1688 tests，1676 通过、12 跳过、0 失败/错误；诊断版 AndroidTest build + `git diff --check` 通过。
- **当前设备**：普通 APK SHA `64b4ad68b4dd0ee495206e4ecf645745d29b7925a3010f1c87e208044a7b5658` 已在本轮恢复复核；screen timeout `600000ms`。
- **M2-D**：当前没有有效性能帧或首页 ABBA 证据；此轮只完成主机诊断构建，不增加 M2 进度。
- **22:07 后续执行**：重查 10U 为 Awake/未锁/桌面前台，但 idle 仅 17s（门槛 100s），官方 gate 判 BUSY；没有运行设备测试或安装。主机单独再次运行 `:app:testDebugUnitTest`：241 suites / 1688 项，1676 通过、12 跳过、0 失败/错误；诊断 AndroidTest 构建仍为 21:52 成功版本，SHA `9B234386…`。普通 APK 恢复记录验证 SHA 与基线相同，screen timeout `600000ms`。本轮完成主机确认但无新设备/性能证据，M2 不增量。
- **当前设备**：普通 APK SHA 已通过最后一次恢复核对，与备份相同；screen timeout `600000ms`。本轮仅空闲门禁检查，设备状态按最新时间戳记录在上方；未进行设备测试或操作。
- **首页状态球 Scene 样板源码已接线**：`HomeSectionPage` root 创建专属 `statusTipScene`，经 `HomeSkyHeader` 参数传给真实首页 `AiBall`；其他共享 `AiBallFeedbackRow` 不使用此参数。首页 Tooltip 的显隐与几何/alpha 由 scene progress 驱动；HOLD→RETURN 由同一个 `Animatable` spring 反向接管。Tooltip bounds 临时无效时退化为普通提示，恢复后继续 morph。
- **回滚证据**：每次 Debug + AndroidTest 配套 `install -r` 后均通过 finally 恢复备份普通 APK；末次确认前台系统桌面、`screen_off_timeout=600000`、无输入限制；未清应用数据。
- **M2-C/D 当前边界**：离线 hero fixture 有合成布局/HeroMotion 运动回调验证，但未录真实首页视觉素材、未做用户观感评分。普通 APK 无运行进程时两次 `dumpsys gfxinfo framestats` 均仅返回 `No process found`，故没有首页动画有效帧基线/ABBA；不宣称视觉或性能达标。
- **M2 代码/构建验证**：controller JVM spring 中途反向/速度继承测试、首页 scene source-contract 测试、全量 JVM 与 Debug + AndroidTest 构建通过。真机执行的是新增隔离 AiBall reversal 用例，其他两项原隔离用例本轮也通过；没有真实首页布局视觉或帧性能证据。
- **M2 试验范围**：首个样板定为首页状态球→反馈面板；只接 HomeSkyHeader 专用 scene，保留其他页面共用 AiBallFeedbackRow 的旧契约；球体拖拽视差 HomeHeroMotion 与 reveal scene 保持不同 owner。
- **协作实际情况**：只读架构/Glasmio/10U 审计完成；外部编码派单因 Powertools 未配置 target 未发出。源码由主会话单线修改并审计，避免 shared dirty tree 并发写。

| 交付阶段 | 权重 | 最新进度 | 变化 | 现状说明 |
|---|---:|---:|---|---|
| 工程规范与协作环境迁移 | 10% | 100% | — | 沿用历史完成基线；真机恢复流程与普通包 `64b4...` 完好 |
| M1：隔离真机回归（11项） | 30% | 100% | — | 沿用 11 项全通历史基线 |
| M2：10U/17U Motion Scene 与 Glasmio 交互动画迁移 | 30% | 97% | — | `M261DB` 首轮主题 `0.98%` Janky、全路由 `0.57%`；搜索二轮修复及主题首帧优化（`a9d7ea65...`）待解锁真机复测，暂不增量 |
| M3：卡片 Morph、Predictive Back、双来源壁纸 | 30% | 98% | — | A1/A2 全站右进左出与搜索淡化/单放大镜修复已完成并过全量 JVM `1705/1705`（跳过12），待 `M261DB` 解锁终验后定稿 |

总进度 99%（10%×100% + 30%×100% + 30%×97% + 30%×98% = 98.5% ≈ 99%）；`a9d7ea65...` 已过宿主全量回归并就绪，待解锁测试机完成终验后更新（本轮实打实进度变化暂标 `—`）。
