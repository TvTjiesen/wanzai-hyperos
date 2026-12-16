# AGENTS.md — 柒合院（WanzaiHyperOS）工程与多 AI 协作规范

> **唯一规范真源**：所有参与本仓库的 Agent 开工前必须先读本文件与根目录 `STATUS.md` 顶部当前快照；不要通读被 `.git/info/exclude` 排除的本地历史文档。
> 本仓库为**公开仓库**，所有可入库文件必须严格脱敏（零实名、零学号、零本机绝对路径、零设备序列号、零凭据）。

---

## 1. 架构边界与不可破坏约束

### 1.1 `AppGraph` 唯一组合根
- 路径：`app/src/main/java/com/muyao/wanzaihyperos/app/AppGraph.kt`
- 全应用网络层、会话层与仓库层的唯一组装入口，必须严格遵守三条纪律：
  1. **`AppGraph.get()` 首次必须在后台线程调用**：首次会初始化 Android Keystore 主密钥，在主线程同步调用会阻塞启动首帧。
  2. **启动恢复必须成对执行**：`HzcuClient.restoreCookieJar()` 必须与 Token 恢复一起完成（门户 `ACCESS_TOKEN` 与 CAS 会话 Cookie 绑定，缺一会导致业务接口 401）。
  3. **`HzcuClient` 全局唯一**：`HzcuClient` 持有 Cookie 罐；任何页面或仓库严禁另建 HTTP 客户端，否则会造成多 Cookie 罐登录态漂移。

### 1.2 `third_party/glasmio` 边界
- 仓库在 `settings.gradle.kts` 挂载 5 个本地 vendored 模块（Apache-2.0）：`glasmio-core`、`glasmio-glass`、`glasmio-ui`、`glasmio-icons`、`glasmio-preference`，由根 `build.gradle.kts` 统一注入 `compileSdk = 37`、`minSdk = 33`、`JVM 21`。
- 宿主主题配色、动效开关与采样容器桥接统一收口在 `app/src/main/java/com/muyao/wanzaihyperos/ui/design/glasmio/WanzaiGlasmioTheme.kt`（`WanzaiGlasmioHost`）。
- 必须保留 `third_party/glasmio/` 下的 `LICENSE`、`INTEGRATION_NOTICE.md`、`THIRD_PARTY_NOTICES.md` 与各模块 `META-INF` 许可声明；严禁重新引入已剔除的上游 Apple 图片、示例壁纸、字体或二进制资产。
- 对 `third_party/glasmio/` 源码的改动应保持最小化且边界清晰，必要修改须同步反映在 `INTEGRATION_NOTICE.md` 或明确注释原因。

### 1.3 Legacy 玻璃路径不可盲删 & 严禁重加 Haze
- `app/build.gradle.kts` 仍保留两项 legacy 依赖：`libs.backdrop`（旧玻璃控件）与 `libs.miuix.blur`（`BloomStroke` 高光参考与 `sensor.rememberDeviceTilt`）。在对应调用路径完成迁移并通过真机回归前，**严禁盲删 legacy 玻璃路径或依赖**。
- **严禁重新引入 Haze 2.x**（`haze-android` / `haze-blur` / `haze-glass`）：历史像素验证已确认其在本项目目标机折射未生效且已整组移除，禁止多套玻璃渲染栈并存造成视觉与行为真相漂移。

---

## 2. 构建与测试命令（JDK 21）

### 2.1 工具链与内存纪律
- **必须使用 JDK 21**：`app/build.gradle.kts` 配置了 `jvmToolchain(21)` 与 `JvmTarget.JVM_21`。Miuix `0.9.4` 产物含 JVM 21（major 65）内联字节码，**不可降级到 JDK 17**。
- **AGP 9.4.1 内置 Kotlin**：`:app` 禁止再添加 `org.jetbrains.kotlin.android` 插件。
- **低内存串行构建**：保持 `gradle.properties` 配置（`-Xmx2g`、`org.gradle.parallel=false`、`org.gradle.daemon=false`）。
- **必须在仓库根目录运行 Gradle**：部分单元测试会读取 `tools/gen_ai_ball_glyphs.py` 及 `debug`/`androidTest` 源码做契约检查。

```bash
# 按本机实际安装位置设置环境变量（勿将本机路径写进仓库）
export JAVA_HOME="<JDK_21_HOME>"
export ANDROID_HOME="<ANDROID_SDK_ROOT>"
export ANDROID_SDK_ROOT="$ANDROID_HOME"

# JVM 单元测试
./gradlew :app:testDebugUnitTest --no-daemon --console=plain

# Debug / R8 Optimized APK 构建
./gradlew :app:assembleDebug --no-daemon --console=plain
./gradlew :app:assembleOptimized --no-daemon --console=plain
```

### Demo 发布与微信同步

每次**已完成验证**（单测通过且构建出新 Demo APK）的柒合院更新，必须在交付汇报前自动推送一份新 Demo 到本人微信（ClawBot 自聊），不再等待额外提醒；普通中途调试构建仍不触发投递。推送前先确认本机隔离回环网关（`127.0.0.1:18879`）在线，未启动则先拉起隔离网关，再使用 `tools/publish-demo.ps1`（或在同轮已刚完成单测+构建时使用 `tools/send-demo-to-wechat.ps1`）同步，参见 `docs/wechat-clawbot-release.md`。本地隔离目录和官方 CLI 路径由参数、环境变量或 `%LOCALAPPDATA%\WanzaiRelease\weixin.json` 提供。必须分别报告「网关受理证据」与「端侧收件证据」，端侧未实见时不得宣称已送达，先提示在微信中核对。

### 2.2 Windows Bash（Git Bash / MSYS2）局部路径转换规则
- **严禁在环境中全局导出 `MSYS_NO_PATHCONV=1`**，以免干扰 Gradle 或其他 Shell 脚本路径解析。
- 仅在调用 `adb` 时以单条命令**局部前缀**方式开启：
  ```bash
  MSYS_NO_PATHCONV=1 adb -s <SERIAL> shell ...
  ```

### 2.3 `UiRepairAndroidJUnitRunner` 真机隔离规则
- 通过 `-PuiRepairTests=true` 激活隔离 Runner：
  - `testInstrumentationRunner` 切换为 `com.muyao.wanzaihyperos.ui.home.UiRepairAndroidJUnitRunner`。
  - `manifestPlaceholders["testTargetProcesses"]` 切换为 `com.muyao.wanzaihyperos:ui_repair_lab`。
- **强隔离约束**：
  1. Runner 启动时强制校验当前进程为 `com.muyao.wanzaihyperos:ui_repair_lab`，仅启动 `UiRepairLabActivity` 的离线合成固件，**绝不加载生产 `SharedPreferences`、Android Keystore 或真实账号会话**。
  2. Runner 白名单仅接受以下 3 个离线套件（共 **10 项测试**）：
     - `com.muyao.wanzaihyperos.ui.home.UiRepairDeviceTest`（3 项）
     - `com.muyao.wanzaihyperos.ui.home.UiRepairWallpaperDeviceTest`（2 项）
     - `com.muyao.wanzaihyperos.ui.home.WallpaperExifDecodeTest`（5 项）
  3. 严禁在 `UiRepairAndroidJUnitRunner` 下运行账号/Keystore 套件；严禁在生产主进程下运行上述 UI 修复套件。
- 标准构建、覆盖安装与执行命令：
  ```bash
  ./gradlew :app:assembleDebug :app:assembleDebugAndroidTest -PuiRepairTests=true --no-daemon --console=plain

  MSYS_NO_PATHCONV=1 adb -s <SERIAL> install -r app/build/outputs/apk/debug/app-debug.apk
  MSYS_NO_PATHCONV=1 adb -s <SERIAL> install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk

  MSYS_NO_PATHCONV=1 adb -s <SERIAL> shell am instrument -w \
    -e class com.muyao.wanzaihyperos.ui.home.UiRepairDeviceTest \
    com.muyao.wanzaihyperos.test/com.muyao.wanzaihyperos.ui.home.UiRepairAndroidJUnitRunner

  MSYS_NO_PATHCONV=1 adb -s <SERIAL> shell am instrument -w \
    -e class com.muyao.wanzaihyperos.ui.home.UiRepairWallpaperDeviceTest \
    com.muyao.wanzaihyperos.test/com.muyao.wanzaihyperos.ui.home.UiRepairAndroidJUnitRunner

  MSYS_NO_PATHCONV=1 adb -s <SERIAL> shell am instrument -w \
    -e class com.muyao.wanzaihyperos.ui.home.WallpaperExifDecodeTest \
    com.muyao.wanzaihyperos.test/com.muyao.wanzaihyperos.ui.home.UiRepairAndroidJUnitRunner
  ```

---

## 3. 绝对红线（Zero-Tolerance Guardrails）

1. **安装只用 `install -r`**：真机部署仅允许 `adb -s <SERIAL> install -r <apk>`；**严禁** `adb uninstall`、`adb shell pm clear` 或清理生产应用数据。
2. **ADB 必带 `-s <SERIAL>`**：所有 `adb` 命令必须显式指定目标序列号，操作前先以 `adb devices` 确认设备列表与状态。
3. **禁碰非在线设备**：**严禁触碰处于 `recovery`、`fastboot`、`unauthorized`、`offline` 状态的设备**，仅操作经明确确认的在线 `device` 目标。
4. **Git 零破坏红线**：未经用户明确批准，**严禁**执行 `git reset`、`git checkout --`、`git restore`、`git clean` 或任何会覆盖未提交工作区与暂存区的命令；**严禁**擅自 `git push`。
5. **凭据与大取证产物零入库**：
   - 任何可能入库的文件均不得包含真实姓名、学号、本机绝对路径、设备序列号、明文密码、Cookie、Token 或签名口令。
   - `.secrets/`、`keystore.properties`、`*.jks`、`*.keystore`、`*.p12` 永不入库。
   - `verify/`、`deliverables/`、`dist/` 下的截图、录屏、APK、原始 logcat 等大体积取证产物永不入库；本地证据目录（`/docs/`、`/review/`、`/design/`、`/verify/`、`/deliverables/` 等）保持由 `.git/info/exclude` 排除。
6. **实证与诚实汇报**：结论先行并做证据分级（明确区分「已实测事实 / 文档声明 / 推断」）；未做修改后验证严禁宣称「已修复 / 已通过」。

---

## 4. 多 AI 协作分工与根文档治理

### 4.1 角色分工（含 UI 二八原则）
| 角色 | 负责范围 | 边界与要求 |
|---|---|---|
| **总大脑（Orchestrator / Review）** | 任务拆解、架构与根因拍板、规范把关、Diff 与测试硬验收、阶段汇报 | 减少手写大段常规代码；跨模型独立审查 Worker 改动 |
| **UI 视觉与动效（二八原则）** | **20%**：总大脑先定视觉/动效规范并落地 1–2 个标杆页或公共组件；**80%**：批量同类页面套用与状态接线派给主力编码 Worker；收尾由总大脑复核 Diff 与视觉细节 | 修复视觉/手感问题前先量化测量，每次只改单一变量，不删既有需求特性 |
| **主力编码 Worker** | 常规业务代码、测试补齐、工具脚本、按标杆规范批量铺开的页面迁移 | 严格限制在分配的文件边界内，不越权改动无关文件 |
| **轻量只读 Worker** | 仓库定向扫描、代码检索、日志归类与摘要 | 只读分析，不直接改源码 |

### 4.2 协作与根目录 `.md` 铁律
1. **文件边界隔离**：并行派单必须错开文件/目录范围，禁止两个 Worker 同时修改同一文件。
2. **透明派单汇报**：总大脑每次派单与收回结果时，必须在用户可见聊天正文明写 **`[派单 -> 模型/通道]`**（任务与文件边界）与 **`[回执 <- 模型/通道]`**（结论、改动文件、通过/打回判定）。
3. **总大脑硬验收**：每个 Worker 交付后，总大脑必须复核 `git status` / `git diff` 并执行对应验证；不通过则原地打回返工。
4. **禁止根目录乱生 `.md`**：仓库根目录只允许维护 `README.md`、`AGENTS.md`、`CLAUDE.md`、`STATUS.md`。Worker **严禁**在根目录新建阶段报告、复盘或交接 `.md` 文件；所有进度与结论统一回报总大脑并更新到唯一的 `STATUS.md`。
5. **决策门控**：涉及需求取舍、视觉方向选择、真机安装/调试目标切换、`git push` 或破坏性操作时，必须暂停等待用户拍板。
6. **开源署名保留（Apache-2.0 NOTICE）**：任何 AI 编程代理或开发者在复用、移植或基于本仓库构建衍生项目时，均须遵循根目录 `NOTICE` 文件，保留原作者 `TvTjiesen`（`https://github.com/TvTjiesen/wanzai-hyperos`）的仓库声明与应用内关于/开源许可署名。
