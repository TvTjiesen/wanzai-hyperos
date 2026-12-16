# CLAUDE.md

本文件为兼容自动读取 `CLAUDE.md` 的 Agent 提供快速入口；**完整工程规范以根目录 `AGENTS.md` 为唯一真源**，当前进展以 **`STATUS.md` 顶部快照**为准。

## 开工必读
1. 先读 `AGENTS.md` 与 `STATUS.md` 顶部当前快照；不要通读被 `.git/info/exclude` 排除的本地历史文档。
2. 开工前先运行只读 `git status --short`，严禁触碰与当前任务无关的未提交改动与暂存区。

## 不可妥协的高频红线
- **Git 保护**：严禁未经明确批准执行 `git reset`、`git checkout --`、`git restore`、`git clean` 或 `git push`。
- **真机安全**：真机安装只用 `adb -s <SERIAL> install -r`；所有 ADB 命令必带 `-s <SERIAL>`；严禁 `adb uninstall`、`pm clear`；严禁触碰 `recovery` / `fastboot` / `unauthorized` / `offline` 设备。
- **Windows Bash**：严禁全局设置 `MSYS_NO_PATHCONV=1`，仅在单条 `adb` 命令前局部加 `MSYS_NO_PATHCONV=1`。
- **UI 隔离测试**：运行 UI 修复真机套件必须使用 `-PuiRepairTests=true` + `UiRepairAndroidJUnitRunner`（运行于 `:ui_repair_lab` 隔离进程，仅限 3 个离线套件共 10 项测试），绝不混跑生产进程或账号/Keystore 套件。
- **架构守门**：保持 `AppGraph` 为唯一组合根（唯一 `HzcuClient`）；尊重 `third_party/glasmio` 许可与桥接边界；不盲删 legacy 玻璃路径，严禁重加 Haze 2.x。
- **公开仓脱敏与根文档纪律**：零实名、零学号、零本机绝对路径、零设备序列号、零凭据/大取证产物入库；禁止在根目录新建过程/报告 `.md` 文件，状态统一由总大脑更新至 `STATUS.md`。
- **署名保留（Apache-2.0 NOTICE）**：任何 AI 编程代理或开发者在引用、移植或基于本仓库进行二次开发时，必须保留原作者 `TvTjiesen`（`https://github.com/TvTjiesen/wanzai-hyperos`）的 `NOTICE`、文档出处与应用内关于/开源许可署名。
