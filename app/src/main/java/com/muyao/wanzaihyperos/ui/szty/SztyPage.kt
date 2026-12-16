package com.muyao.wanzaihyperos.ui.szty

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import com.muyao.wanzaihyperos.ui.design.BodyMark
import com.muyao.wanzaihyperos.ui.design.Mark
import com.muyao.wanzaihyperos.ui.design.MarkIcon
import com.muyao.wanzaihyperos.ui.design.OdometerText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.agoLabel
import com.muyao.wanzaihyperos.data.items
import com.muyao.wanzaihyperos.data.metaOrNull
import com.muyao.wanzaihyperos.data.szty.SztyAttendance
import com.muyao.wanzaihyperos.data.szty.SztyAttendanceSummary
import com.muyao.wanzaihyperos.data.szty.SztyFitnessYear
import com.muyao.wanzaihyperos.data.szty.SztyPeClass
import com.muyao.wanzaihyperos.data.szty.SztyRepository
import com.muyao.wanzaihyperos.data.szty.SztyRun
import com.muyao.wanzaihyperos.data.szty.SztySnapshot
import com.muyao.wanzaihyperos.session.SztySession
import com.muyao.wanzaihyperos.ui.common.FreshnessNote
import com.muyao.wanzaihyperos.ui.common.kmText
import com.muyao.wanzaihyperos.ui.design.AppCard
import com.muyao.wanzaihyperos.ui.design.AppList
import com.muyao.wanzaihyperos.ui.design.Dims
import com.muyao.wanzaihyperos.ui.design.HintText
import com.muyao.wanzaihyperos.ui.design.KeyValueRow
import com.muyao.wanzaihyperos.ui.design.ResultBanner
import com.muyao.wanzaihyperos.ui.design.SecondaryScaffold
import com.muyao.wanzaihyperos.ui.design.Tone
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.rememberScrollProgress
import kotlinx.coroutines.launch
import com.muyao.wanzaihyperos.ui.components.WanzaiButton as Button
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * **数智体育**原生页：体测结果 / 校园跑公里数 / 体育课签到（全部只读）。
 *
 * ## 为什么要有「粘贴 token」这一层
 *
 * 这座系统没有可用的账密登录：真密码与乱写密码返回**一字不差**的
 * 「登录失败，使用统一身份认证账号密码登录！」，假学号才是「登录名不存在」。
 * 它把账密丢给学校统一身份认证，而那一跳现在一律拒（实测见 [SztySession] 的档头）。
 *
 * 所以这里只做一件事：让使用者在数智体育官方 App 里登录一次，
 * 把它的 token 与数字 userId 贴过来。**不做代登** —— 做了也只是把一个
 * 必然失败的密码再交一次给学校。
 *
 * ## 为什么 token 与 userId 是两个框
 *
 * 服务端**不按 token 认人，按请求体里的数字 userId 认人**：
 * `{"userId":80000}` 成功、`{"userId":32500000}`（学号）失败。
 * 而 userId 在 token 里解不出来（32 字节随机数）。缺 userId 时服务端回 HTTP 500，
 * 不是业务码 —— 所以这两样必须都问，且界面上要说清「userId 是哪个数字」。
 *
 * ## 一块失败不拖垮另外两块
 *
 * 三块数据各自可能失败（token 半路过期、这学期没开体育课、某个接口抽风）。
 * 失败的那块在 [SztySnapshot.notes] 里逐条说明，另外两块照常显示。
 */
@Composable
fun SztyPage(
    repository: SztyRepository,
    session: SztySession,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 与 JwPage / ZhgyGatePage 同一种写法：remember 住「现在有没有凭据」，
    // 存进去之后就地切换成内容（不必导航到另一个路由）。
    var hasCredential by remember { mutableStateOf(session.hasCredentialPair) }
    var credentialRevision by remember { mutableStateOf(session.credentialRevision()) }
    androidx.compose.runtime.DisposableEffect(session) {
        val listener = {
            hasCredential = session.hasCredentialPair
            credentialRevision = session.credentialRevision()
        }
        session.addListener(listener)
        onDispose { session.removeListener(listener) }
    }
    var tokenInput by remember { mutableStateOf("") }
    var userIdInput by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }
    var showWebLogin by remember { mutableStateOf(false) }
    var showManualFallback by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val context = LocalContext.current

    /**
     * 一键把剪贴板里的 token 与 userId 填进来。
     *
     * ### ★ 为什么非得有这个按钮
     *
     * token 是 54 个字符、里面带 `+` `/` `=` `_`。让用户在手机上照着敲，
     * 敲错一个字符服务端只会回一条「token 失效」，谁也不知道错在哪。
     * 而这两个值在抓包里本来就挨在一起（请求头那一行 + 请求体里的 `userId`），
     * 所以这里不要求「只复制 token」—— 整段粘进来，用正则把两样捞出来。
     *
     * ⚠️ 只在用户主动点按这一刻读剪贴板，读到的东西除了这两样之外不落任何地方。
     */
    fun pasteFromClipboard() {
        val clip = runCatching {
            context.getSystemService(android.content.ClipboardManager::class.java)
                ?.primaryClip?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)?.coerceToText(context)?.toString()
        }.getOrNull()
        if (clip.isNullOrBlank()) {
            inputError = AppI18n.s(R.string.i18n_szty_0001)
            return
        }
        val pasted = com.muyao.wanzaihyperos.data.szty.parseSztyPaste(clip)
        if (pasted.isEmpty) {
            inputError = AppI18n.s(R.string.i18n_szty_0002)
            return
        }
        pasted.token?.let { tokenInput = it }
        pasted.userId?.let { userIdInput = it.toString() }
        inputError = when {
            pasted.token == null -> AppI18n.f(R.string.i18n_szty_0003, pasted.userId)
            pasted.userId == null -> AppI18n.s(R.string.i18n_szty_0004)
            else -> null
        }
    }

    val state by repository.state.collectAsState()

    LaunchedEffect(hasCredential, credentialRevision) {
        // ★ 冷启动播种出来的旧快照也要在进页后自己更新一次。
        //   以前只认 FirstLoad：播种后状态是 Content(stale)，这一页永远不会自己去取，
        //   屏幕上就一直挂着「这是上次存的」，除非用户手动下拉。
        val current = state
        if (hasCredential && (current is ListState.FirstLoad || current.metaOrNull?.stale == true)) {
            com.muyao.wanzaihyperos.data.repo.catchingActive { repository.refresh() }
        }
    }

    // 稿（sports.png）把三块只读内容做成三段式；默认落在「校园跑」。
    var tab by remember { mutableStateOf(SztyTab.RUN) }

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val veilProgress by rememberScrollProgress(listState)

    SecondaryScaffold(
        title = AppI18n.s(R.string.i18n_data_0117),
        subtitle = AppI18n.s(R.string.i18n_szty_0005),
        onBack = onExit,
        scrollProgress = veilProgress,
        onRefresh = if (hasCredential) {
            { scope.launch { com.muyao.wanzaihyperos.data.repo.catchingActive { repository.refresh() } } }
        } else null,
        modifier = modifier,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize(),
        ) {
            AppList(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                topInset = innerPadding.calculateTopPadding(),
            ) {
                item(key = "szty-hero") {
                    SecHero(
                        eyebrow = AppI18n.s(R.string.i18n_data_0117),
                        title = AppI18n.s(R.string.i18n_szty_0006),
                        sub = AppI18n.s(R.string.i18n_szty_0007),
                    )
                }
                if (!hasCredential) {
                    item(key = "gate-intro") { HintText(AppI18n.s(R.string.i18n_szty_0008)) }
                    item(key = "gate-notice") { SecNotice(AppI18n.s(R.string.i18n_szty_0009)) }
                    item(key = "gate-official-login") {
                        Column(verticalArrangement = Arrangement.spacedBy(Dims.normal)) {
                            HintText(AppI18n.s(R.string.i18n_szty_0009))
                            val officialLoginLabel = "登录数智体育（官方网页认证）"
                            Button(onClick = { showWebLogin = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(officialLoginLabel)
                            }
                            val manualLabel = "手动粘贴 token 与 userId（高级兜底）"
                            Text(manualLabel, color = MiuixTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth().clickable { showManualFallback = !showManualFallback }
                                    .padding(vertical = Dims.normal))
                        }
                    }
                    if (showManualFallback) {
                    inputError?.let { msg ->
                        item(key = "gate-error") { ResultBanner(message = msg, ok = false) }
                    }
                    item(key = "gate-help") {
                        HintText(
                            AppI18n.s(R.string.i18n_szty_0010),
                        )
                    }
                    item(key = "gate-token") {
                        TextField(
                            value = tokenInput,
                            onValueChange = { tokenInput = it; inputError = null },
                            label = "token（SPORT_API_…）",
                            singleLine = false,
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item(key = "gate-userid") {
                        TextField(
                            value = userIdInput,
                            onValueChange = { userIdInput = it.filter { c -> c.isDigit() } },
                            label = AppI18n.s(R.string.i18n_szty_0011),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    // ★ 一键粘贴：token 54 个字符带 + / = _，让用户在手机上照着敲
                    // 等于让他把一个必然打错的东西打一遍，错了还只会回「token 失效」。
                    item(key = "gate-paste") {
                        Button(
                            onClick = { pasteFromClipboard() },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(AppI18n.s(R.string.i18n_szty_0012)) }
                    }
                    item(key = "gate-save") {
                        Button(
                            onClick = {
                                val token = tokenInput.trim()
                                val userId = userIdInput.trim().toIntOrNull()
                                when {
                                    token.isBlank() ->
                                        inputError = AppI18n.s(R.string.i18n_szty_0013)
                                    !token.startsWith(com.muyao.wanzaihyperos.data.szty.SPORT_TOKEN_PREFIX) ->
                                        inputError = AppI18n.s(R.string.i18n_szty_0014)
                                    userId == null || userId <= 0 ->
                                        inputError = AppI18n.s(R.string.i18n_szty_0015)
                                    else -> {
                                        session.save(token, userId, System.currentTimeMillis())
                                        // 输入框清掉 —— 画面上不该继续留着凭据。
                                        tokenInput = ""
                                        userIdInput = ""
                                        inputError = null
                                        hasCredential = true
                                    }
                                }
                            },
                            enabled = tokenInput.isNotBlank() && userIdInput.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(AppI18n.s(R.string.i18n_szty_0016)) }
                    }
                    item(key = "gate-scope") {
                        HintText(
                            AppI18n.s(R.string.i18n_szty_0017),
                        )
                    }
                    }
                } else {
                    sztyContent(
                        state = state,
                        tab = tab,
                        onTab = { tab = it },
                        onClear = {
                            session.clear()
                            hasCredential = false
                        },
                    )
                }
            }
        }
    }
    if (showWebLogin) {
        SztyWebLoginOverlay(
            onSuccess = { token, userId ->
                session.save(token, userId, System.currentTimeMillis())
                showWebLogin = false
                hasCredential = true
                tokenInput = ""
                userIdInput = ""
                inputError = null
            },
            onClose = { showWebLogin = false },
        )
    }
}

/** 已填凭据之后的三块内容 + 各种失败形态。抽出来只为让上面那层 if 读得清。 */
private fun androidx.compose.foundation.lazy.LazyListScope.sztyContent(
    state: ListState<SztySnapshot>,
    tab: SztyTab,
    onTab: (SztyTab) -> Unit,
    onClear: () -> Unit,
) {
    val meta = state.metaOrNull
    val snapshot = state.items.firstOrNull()
    val failed = state as? ListState.Failed

    if (state is ListState.SessionExpired) {
        item(key = "expired") {
            ResultBanner(
                message = AppI18n.s(R.string.i18n_szty_0018),
                ok = false,
            )
        }
        item(key = "expired-reset") {
            Button(onClick = onClear, modifier = Modifier.fillMaxWidth()) { Text(AppI18n.s(R.string.i18n_szty_0019)) }
        }
        return
    }

    if (failed != null) {
        item(key = "failed") { ResultBanner(message = failed.error.userText, ok = false) }
        item(key = "failed-hint") { HintText(AppI18n.s(R.string.i18n_szty_0020)) }
        item(key = "failed-reset") {
            Button(onClick = onClear, modifier = Modifier.fillMaxWidth()) { Text(AppI18n.s(R.string.i18n_szty_0019)) }
        }
        return
    }

    if (snapshot == null) {
        // FirstLoad 与 Empty 在这里长得一样，但话不一样：
        // Empty = 服务端每条都应了、却一条内容都没给（那是「没有」，不是「还在取」）。
        if (state is ListState.Empty) {
            item(key = "nothing") { HintText(AppI18n.s(R.string.i18n_szty_0021)) }
            item(key = "nothing-refresh") { HintText(AppI18n.s(R.string.i18n_szty_0022)) }
        } else {
            item(key = "loading") { HintText(AppI18n.s(R.string.i18n_szty_0023)) }
        }
        return
    }

    item(key = "freshness") {
        // ★ 三件事必须分开说（业主 2026-10-20 的纪律：快照与新鲜度提示是一件事的两半）：
        //   刚成功取过 → 只有时间；这份是播种出来的 → 说明它是旧的；
        //   正在重取 → 说明转圈去哪儿了。以前这里只画时间，于是「上次存的」和
        //   「刚取的」在屏幕上长得一模一样 —— 后者是「他不知道自己在看三天前的数」。
        FreshnessNote(
            agoLabel(meta?.updatedAtMillis, System.currentTimeMillis()) +
                when {
                    meta?.refreshing == true -> AppI18n.s(R.string.i18n_szty_0024)
                    meta?.stale == true -> AppI18n.s(R.string.i18n_szty_0025)
                    else -> ""
                },
        )
    }

    // ★ 有旧内容、但这一次刷新失败了，必须把原因写出来。
    //   以前这里只画「N 分钟前更新」—— 那个时间停在上一次成功的那一刻，看起来一切正常，
    //   而刚刚那次到底为什么失败（网络不通 / token 被顶下线 / 服务端 500）一个字都没有：
    //   等于替服务端把失败藏了。内容还在，所以不整体降级成 Failed（那是别处的事），
    //   这里只补一句真话。同一判据在课表页是 TimetableSectionPage.kt:1225 的 stale 分支。
    meta?.lastRefreshError?.let { problem ->
        item(key = "refresh-problem") {
            // ★ 这里用 message 而不是 userText：userText 会把最深一层异常的类名与原文
            //   （SocketTimeoutException: failed to connect to /127.x.x.x (port …) after 20000ms）
            //   整段糊上来，真机实测占掉四行红字，读的人还得自己翻译。
            //   仓库侧各条查询的 message 本来就是人话（「体测：连不上数智体育」/「HTTP 500 …」），
            //   已经指明是哪一块、为什么。要更细的诊断去看 notes，不该塞在这句话里。
            val why = problem.message?.takeIf { it.isNotBlank() } ?: problem.userText
            Text(
                text = AppI18n.s(R.string.i18n_szty_0026) + why + AppI18n.s(R.string.i18n_szty_0027),
                fontSize = Type.caption,
                color = MiuixTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = Dims.tight),
            )
        }
    }

    // ★ 哪一块没取到都要写出来，不能拿空白冒充「没有」。
    snapshot.notes.forEachIndexed { index, note ->
        item(key = "note-" + index) { HintText(note) }
    }

    // ★ 三个只读域做成三段式（稿 sports.png）：
    //   以前三块竖着摞，找「体测」要往下翻过一整张跑步卡；而这三个域
    //   平时只关心其中一个（学期中看跑步，期末看体测）。分格之后默认只看一块。
    item(key = "szty-tabs") {
        SztySegmented(selected = tab, onSelect = onTab)
    }

    when (tab) {
        SztyTab.RUN -> {
            item(key = "run-card") { RunCard(snapshot.run) }
        }

        SztyTab.FITNESS -> {
            if (snapshot.fitness.isEmpty()) {
                item(key = "fitness-empty") {
                    HintText(AppI18n.s(R.string.i18n_szty_0028))
                }
            } else {
                snapshot.fitness.forEachIndexed { index, year ->
                    item(key = "fitness-" + index) { FitnessCard(year) }
                }
            }
        }

        SztyTab.ATTENDANCE -> {
            item(key = "pe-card") {
                AttendanceCard(snapshot.peClass, snapshot.attendanceSummary, snapshot.attendance)
            }
        }
    }

    item(key = "tail") {
        HintText(
            AppI18n.s(R.string.i18n_szty_0029),
        )
    }
}

/**
 * 三个只读域。**顺序就是稿上的顺序**（校园跑 → 体测 → 体育课签到）。
 *
 * 用一个枚举而不是三个 boolean：加第四个域时只改这里与 [SztySegmented] 的循环，
 * 不会出现「多一个 tab 但没有内容」或者反过来的情况。
 */
private enum class SztyTab(val mark: MarkIcon) {
    RUN(MarkIcon.Run),
    FITNESS(MarkIcon.Data),
    ATTENDANCE(MarkIcon.Clock),
    ;

    val label: String
        get() = when (this) {
            RUN -> AppI18n.s(R.string.i18n_data_0061)
            FITNESS -> AppI18n.s(R.string.i18n_net_0042)
            ATTENDANCE -> AppI18n.s(R.string.i18n_szty_0030)
        }
}

/**
 * 三段式分段控件（稿 `sports.png` 的 `.segmented`：一条圆角槽，选中项浮起来）。
 *
 * 没直接用 `TabRow`：那是「宽度固定、居中排」的下划线式标签，
 * 而稿这里是**三等分满宽**的胶囊槽。每一格都撑到 [Dims.minTouch]，
 * 窄屏上也不会把字挤没。
 */
@Composable
private fun SztySegmented(selected: SztyTab, onSelect: (SztyTab) -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(percent = 50))
            .background(colors.background)
            .border(1.dp, colors.dividerLine, RoundedCornerShape(percent = 50))
            .padding(Dims.tight),
        horizontalArrangement = Arrangement.spacedBy(Dims.tight),
    ) {
        SztyTab.entries.forEach { item ->
            val on = item == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Dims.minTouch)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(if (on) colors.surface else Color.Transparent)
                    .clickable(onClick = { onSelect(item) }),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BodyMark(
                        icon = item.mark,
                        tint = if (on) colors.primary else colors.onSurfaceVariantSummary,
                        size = Mark.size,
                    )
                    Text(
                        text = item.label,
                        fontSize = Type.caption,
                        fontWeight = if (on) Type.weightTitle else Type.weightBody,
                        color = if (on) colors.primary else colors.onSurfaceVariantSummary,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** 页头三行：眉题 / 大标题 / 一句副题（照稿 `.eyebrow` + `.hero-title` + `.muted`）。 */
@Composable
private fun SecHero(eyebrow: String, title: String, sub: String) {
    val colors = MiuixTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = eyebrow,
            fontSize = Type.caption,
            fontWeight = Type.weightTitle,
            letterSpacing = 0.10.em,
            color = Tone.quiet,
            style = TextStyle(fontFeatureSettings = Type.tabular),
        )
        Text(
            text = title,
            fontSize = Type.displayTitle,
            lineHeight = Type.lineDisplayTitle,
            fontWeight = Type.weightTitle,
            letterSpacing = (-0.02).em,
            color = colors.onBackground,
            modifier = Modifier.padding(top = Dims.tight, bottom = Dims.tight),
        )
        Text(
            text = sub,
            fontSize = Type.caption,
            lineHeight = Type.lineCaption,
            color = colors.onSurfaceVariantSummary,
            textAlign = TextAlign.Start,
        )
    }
}

/** 说明条：左侧一道竖线 + 淡底（照稿 `.notice`，不是一张卡片）。 */
@Composable
private fun SecNotice(text: String, error: Boolean = false) {
    val colors = MiuixTheme.colorScheme
    val tint = if (error) colors.error else colors.onSurfaceVariantSummary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp))
            .background(colors.surfaceContainer.copy(alpha = 0.55f)),
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .fillMaxHeight()
                .background(tint),
        )
        Text(
            text = text,
            fontSize = Type.caption,
            lineHeight = Type.lineCaption,
            color = tint,
            modifier = Modifier.padding(
                start = Dims.loose,
                end = Dims.cardPadding,
                top = Dims.normal,
                bottom = Dims.normal,
            ),
        )
    }
}

/** 校园跑。**「跑步」与「总目标」是两条不能相加的数**，分开画。 */
@Composable
private fun RunCard(run: SztyRun?) {
    val colors = MiuixTheme.colorScheme
    AppCard {
        Column(
            modifier = Modifier.padding(Dims.cardPadding),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (run == null) {
                Text(
                    text = AppI18n.s(R.string.i18n_szty_0031),
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                )
                return@Column
            }
            val km = run.runKm
            val target = run.runTargetKm
            // 这三个数是这一页唯一会「刷新后变」的东西 ⇒ 走码表滚动，
            // 变了能看见（2026-11-01 抖音那条的「滚动码表」）。
            OdometerText(
                text = if (km == null) AppI18n.s(R.string.i18n_szty_0032) else kmText(km) + AppI18n.s(R.string.i18n_main_0215),
                fontSize = MiuixTheme.textStyles.title2.fontSize,
                fontWeight = MiuixTheme.textStyles.title2.fontWeight,
                color = colors.primary,
                style = MiuixTheme.textStyles.title2.copy(fontFeatureSettings = Type.tabular),
            )
            if (km != null && target != null && target > 0) {
                // 进度条：项目里没有现成的线性进度条，用两层 Box 画
                //（范本见 ui/cjh52/GrowthPage.kt 的「学分达成」）。
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(colors.dividerLine),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((km / target).toFloat().coerceIn(0f, 1f))
                            .height(6.dp)
                            .background(colors.primary),
                    )
                }
            }
            Text(
                text = runText(run),
                style = MiuixTheme.textStyles.footnote2.copy(fontFeatureSettings = Type.tabular),
                color = colors.onSurfaceVariantSummary,
            )
            if (run.totalKm != null) {
                Text(
                    text = AppI18n.s(R.string.i18n_szty_0033) + kmText(run.totalKm) + AppI18n.s(R.string.i18n_main_0215) +
                        (run.totalCount?.let { "（" + it + AppI18n.s(R.string.i18n_szty_0034) } ?: "") +
                        AppI18n.s(R.string.i18n_szty_0035),
                    style = MiuixTheme.textStyles.footnote2.copy(fontFeatureSettings = Type.tabular),
                    color = Tone.quiet,
                )
            }
        }
    }
}

/** 「已跑 16.8 公里 · 要求 120 公里 · 4 次」；缺哪一段就不写那一段。 */
private fun runText(run: SztyRun): String {
    val parts = mutableListOf<String>()
    run.runKm?.let { parts += AppI18n.s(R.string.i18n_szty_0036) + kmText(it) + AppI18n.s(R.string.i18n_main_0215) }
    run.runTargetKm?.let { parts += AppI18n.s(R.string.i18n_main_0217) + kmText(it) + AppI18n.s(R.string.i18n_main_0215) }
    run.runCount?.let { parts += it.toString() + AppI18n.s(R.string.i18n_main_0218) }
    return if (parts.isEmpty()) AppI18n.s(R.string.i18n_szty_0037) else parts.joinToString(" · ")
}

/** 一个学年的体测。grade 可能是「缺项」，原样显示 —— 那是学校还没录完，不是我们没取到。 */
@Composable
private fun FitnessCard(year: SztyFitnessYear) {
    val colors = MiuixTheme.colorScheme
    AppCard {
        Column(modifier = Modifier.padding(Dims.cardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = year.year,
                    style = MiuixTheme.textStyles.body1,
                    color = colors.onSurface,
                )
                Text(
                    text = fitnessScoreText(year),
                    style = MiuixTheme.textStyles.body1.copy(fontFeatureSettings = Type.tabular),
                    color = if (year.score == null) colors.onSurfaceVariantSummary else colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            year.items.forEach { item ->
                // ★ 空串 = 未测，**不是 0**：服务端给 50 米 / 1000 米的 data 就是空串。
                KeyValueRow(
                    label = item.name,
                    value = item.value ?: AppI18n.s(R.string.i18n_szty_0038),
                    labelWidth = Dims.labelColumnLong,
                )
            }
        }
    }
}

private fun fitnessScoreText(year: SztyFitnessYear): String {
    val grade = year.gradeText?.takeIf { it.isNotBlank() }
    val level = year.level?.takeIf { it.isNotBlank() }
    return when {
        grade != null && level != null -> grade + " · " + level
        grade != null -> grade
        level != null -> level
        else -> AppI18n.s(R.string.i18n_szty_0039)
    }
}

/** 体育课 + 每次签到 + 服务端自己写的那句汇总。 */
@Composable
private fun AttendanceCard(
    peClass: SztyPeClass?,
    summary: SztyAttendanceSummary?,
    records: List<SztyAttendance>,
) {
    val colors = MiuixTheme.colorScheme
    AppCard {
        Column(modifier = Modifier.padding(Dims.cardPadding)) {
            if (peClass == null) {
                Text(
                    text = AppI18n.s(R.string.i18n_szty_0040),
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                )
                return@Column
            }
            Text(
                text = peClass.name,
                style = MiuixTheme.textStyles.body1,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val where = listOfNotNull(
                peClass.week?.takeIf { it.isNotBlank() },
                peClass.periods?.takeIf { it.isNotBlank() }?.let { AppI18n.f(R.string.i18n_szty_0041, it) },
                peClass.address?.takeIf { it.isNotBlank() },
            ).joinToString("　")
            if (where.isNotBlank()) {
                Text(
                    text = where,
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            // 服务端自己写的那句话直接用，不自己拼（它的口径是学校口径）。
            summary?.headStatistics?.takeIf { it.isNotBlank() }?.let { line ->
                Text(
                    text = line,
                    style = MiuixTheme.textStyles.footnote2.copy(fontFeatureSettings = Type.tabular),
                    color = colors.primary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            if (summary == null) {
                Text(
                    text = AppI18n.s(R.string.i18n_szty_0042),
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            if (records.isEmpty()) {
                Text(
                    text = AppI18n.s(R.string.i18n_szty_0043),
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            } else {
                // 服务端是按 stageId 给的，不是按日期 —— 这里按标题倒序
                //（标题前 10 位就是 YYYY-MM-DD，实测「2026-10-23 第6次课 考勤」）。
                records.sortedByDescending { it.title }.forEach { record ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = record.title,
                            style = MiuixTheme.textStyles.footnote2
                                .copy(fontFeatureSettings = Type.tabular),
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Text(
                            text = record.status,
                            style = MiuixTheme.textStyles.footnote2,
                            color = attendanceColor(record.status),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

/** 签到状态的颜色：签到成功用主色，请假用静音色，其余（未签到 / 旷课）用警示色。 */
@Composable
private fun attendanceColor(status: String) = when {
    status.contains("已签到") -> MiuixTheme.colorScheme.primary
    status.contains("请假") -> Tone.quiet
    else -> Tone.warn
}
