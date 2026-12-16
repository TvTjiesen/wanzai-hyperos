package com.muyao.wanzaihyperos.ui.search

import com.muyao.wanzaihyperos.data.PortalApp
import com.muyao.wanzaihyperos.data.cjh52.Cjh52Notice
import com.muyao.wanzaihyperos.data.cjh52.Course
import com.muyao.wanzaihyperos.data.cjh52.Lecture
import com.muyao.wanzaihyperos.data.portal.PortalBroadcastItem
import com.muyao.wanzaihyperos.data.portal.PortalMessageItem
import com.muyao.wanzaihyperos.data.portal.PortalNewsItem
import com.muyao.wanzaihyperos.data.todo.TodoBoard
import com.muyao.wanzaihyperos.data.tronclass.TronScheduleSlot
import com.muyao.wanzaihyperos.nav.Route
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

enum class SearchCategory(val priorityBoost: Int) {
    FEATURE(16),
    COURSE(12),
    TODO(10),
    APP(6),
    NOTICE(4),
    ;

    val label: String
        get() = when (this) {
            FEATURE -> AppI18n.s(R.string.i18n_search_0019)
            COURSE -> AppI18n.s(R.string.i18n_data_0058)
            TODO -> AppI18n.s(R.string.i18n_search_0020)
            APP -> AppI18n.s(R.string.i18n_search_0021)
            NOTICE -> AppI18n.s(R.string.i18n_search_0022)
        }
}

sealed interface UnifiedSearchAction {
    data class OpenPortalApp(val app: PortalApp) : UnifiedSearchAction
    data class OpenTab(val tabIndex: Int) : UnifiedSearchAction
    data class OpenRoute(val route: Route) : UnifiedSearchAction
    data class OpenShellOverlay(val key: String) : UnifiedSearchAction
    data class OpenWebUrl(val url: String, val title: String) : UnifiedSearchAction
    data class ShowInfo(val title: String, val detail: String) : UnifiedSearchAction
}

data class UnifiedSearchHit(
    val id: String,
    val category: SearchCategory,
    val title: String,
    val subtitle: String,
    val badge: String,
    val score: Int,
    val action: UnifiedSearchAction,
)

data class SearchCorpus(
    val catalogApps: List<PortalApp> = emptyList(),
    val remoteApps: List<PortalApp> = emptyList(),
    val scheduleSlots: List<TronScheduleSlot> = emptyList(),
    val courses: List<Course> = emptyList(),
    val todoBoard: TodoBoard? = null,
    val broadcasts: List<PortalBroadcastItem> = emptyList(),
    val messages: List<PortalMessageItem> = emptyList(),
    val news: List<PortalNewsItem> = emptyList(),
    val notices: List<Cjh52Notice> = emptyList(),
    val lectures: List<Lecture> = emptyList(),
)

private data class IndexedEntry(
    val id: String,
    val category: SearchCategory,
    val title: String,
    val subtitle: String,
    val badge: String,
    val keywords: String,
    val action: UnifiedSearchAction,
)

object UnifiedSearchEngine {

    private val nativeShortcuts: List<IndexedEntry>
        get() = listOf(
        IndexedEntry(
            id = "feat:timetable",
            category = SearchCategory.FEATURE,
            title = AppI18n.s(R.string.i18n_search_0014),
            subtitle = AppI18n.s(R.string.i18n_search_0023),
            badge = AppI18n.s(R.string.i18n_search_0024),
            keywords = "课表 课程 周课表 schedule timetable kb kecheng",
            action = UnifiedSearchAction.OpenTab(1),
        ),
        IndexedEntry(
            id = "feat:todos",
            category = SearchCategory.FEATURE,
            title = AppI18n.s(R.string.i18n_search_0015),
            subtitle = AppI18n.s(R.string.i18n_search_0025),
            badge = AppI18n.s(R.string.i18n_search_0024),
            keywords = "待办 作业 审批 ddl todo db zy",
            action = UnifiedSearchAction.OpenRoute(Route.TodoBoard),
        ),
        IndexedEntry(
            id = "feat:rollcall",
            category = SearchCategory.FEATURE,
            title = AppI18n.s(R.string.i18n_main_0194),
            subtitle = AppI18n.s(R.string.i18n_search_0026),
            badge = AppI18n.s(R.string.i18n_search_0024),
            keywords = "签到 点名 扫码 数字 rollcall qd",
            action = UnifiedSearchAction.OpenRoute(Route.Rollcall()),
        ),
        IndexedEntry(
            id = "feat:jw",
            category = SearchCategory.FEATURE,
            title = AppI18n.s(R.string.i18n_search_0027),
            subtitle = AppI18n.s(R.string.i18n_search_0028),
            badge = AppI18n.s(R.string.i18n_search_0024),
            keywords = "教务 成绩 绩点 gpa 学分 考试 jw cj",
            action = UnifiedSearchAction.OpenRoute(Route.Jw),
        ),
        IndexedEntry(
            id = "feat:szty",
            category = SearchCategory.FEATURE,
            title = AppI18n.s(R.string.i18n_search_0029),
            subtitle = AppI18n.s(R.string.i18n_search_0030),
            badge = AppI18n.s(R.string.i18n_search_0024),
            keywords = "体育 校园跑 跑步 体测 阳光长跑 szty ty tc pao",
            action = UnifiedSearchAction.OpenRoute(Route.Szty),
        ),
        IndexedEntry(
            id = "feat:tron",
            category = SearchCategory.FEATURE,
            title = AppI18n.s(R.string.i18n_app_0003),
            subtitle = AppI18n.s(R.string.i18n_search_0031),
            badge = AppI18n.s(R.string.i18n_search_0024),
            keywords = "学在城院 课程 资料 课件 tronclass xzcy",
            action = UnifiedSearchAction.OpenRoute(Route.TronHome()),
        ),
        IndexedEntry(
            id = "feat:notify",
            category = SearchCategory.FEATURE,
            title = AppI18n.s(R.string.i18n_search_0032),
            subtitle = AppI18n.s(R.string.i18n_search_0033),
            badge = AppI18n.s(R.string.i18n_search_0024),
            keywords = "消息 通知 公告 新闻 notify message xx tz",
            action = UnifiedSearchAction.OpenTab(2),
        ),
        IndexedEntry(
            id = "feat:appearance",
            category = SearchCategory.FEATURE,
            title = AppI18n.s(R.string.i18n_search_0034),
            subtitle = AppI18n.s(R.string.i18n_search_0035),
            badge = AppI18n.s(R.string.i18n_search_0036),
            keywords = "主题 外观 壁纸 液态玻璃 字体 深色 zt wg bz bl",
            action = UnifiedSearchAction.OpenShellOverlay("appearance"),
        ),
        IndexedEntry(
            id = "feat:periods",
            category = SearchCategory.FEATURE,
            title = AppI18n.s(R.string.i18n_search_0037),
            subtitle = AppI18n.s(R.string.i18n_search_0038),
            badge = AppI18n.s(R.string.i18n_search_0039),
            keywords = "节次 作息 上课时间 下课时间 periods jc",
            action = UnifiedSearchAction.OpenShellOverlay("periods"),
        ),
        IndexedEntry(
            id = "feat:reminders",
            category = SearchCategory.FEATURE,
            title = AppI18n.s(R.string.i18n_data_rem_0006),
            subtitle = AppI18n.s(R.string.i18n_search_0040),
            badge = AppI18n.s(R.string.i18n_search_0039),
            keywords = "提醒 闹钟 通知 上课提醒 reminder tx",
            action = UnifiedSearchAction.OpenShellOverlay("reminders"),
        ),
        IndexedEntry(
            id = "feat:accounts",
            category = SearchCategory.FEATURE,
            title = AppI18n.s(R.string.i18n_search_0041),
            subtitle = AppI18n.s(R.string.i18n_search_0042),
            badge = AppI18n.s(R.string.i18n_main_0001),
            keywords = "账号 登录 认证 cookie 会话 account zh dl",
            action = UnifiedSearchAction.OpenRoute(Route.AccountSources),
        ),
        IndexedEntry(
            id = "feat:preferences",
            category = SearchCategory.FEATURE,
            title = AppI18n.s(R.string.i18n_search_0043),
            subtitle = AppI18n.s(R.string.i18n_search_0044),
            badge = AppI18n.s(R.string.i18n_main_0001),
            keywords = "偏好 动效 备份 导入 导出 settings preferences",
            action = UnifiedSearchAction.OpenRoute(Route.Preferences),
        ),
        IndexedEntry(
            id = "feat:scan",
            category = SearchCategory.FEATURE,
            title = AppI18n.s(R.string.i18n_search_0045),
            subtitle = AppI18n.s(R.string.i18n_search_0046),
            badge = AppI18n.s(R.string.i18n_data_0073),
            keywords = "扫一扫 二维码 扫码 scan sys",
            action = UnifiedSearchAction.OpenRoute(Route.Scanner),
        ),
        IndexedEntry(
            id = "feat:apps",
            category = SearchCategory.FEATURE,
            title = AppI18n.s(R.string.i18n_search_0047),
            subtitle = AppI18n.s(R.string.i18n_search_0048),
            badge = AppI18n.s(R.string.i18n_search_0049),
            keywords = "全部应用 应用 目录 门户 apps yy",
            action = UnifiedSearchAction.OpenTab(3),
        ),
        IndexedEntry(
            id = "feat:cjhhome",
            category = SearchCategory.FEATURE,
            title = AppI18n.s(R.string.i18n_search_0050),
            subtitle = AppI18n.s(R.string.i18n_search_0051),
            badge = AppI18n.s(R.string.i18n_search_0052),
            keywords = "六项 讲座 成长 考试 班级 cjh52",
            action = UnifiedSearchAction.OpenRoute(Route.CjhHome),
        ),
    )

    fun search(
        query: String,
        corpus: SearchCorpus,
        categoryFilter: SearchCategory? = null,
        maxResults: Int = 50,
    ): List<UnifiedSearchHit> {
        val normalizedQuery = normalizeText(query)
        if (normalizedQuery.isEmpty()) return emptyList()
        val rawTokens = query.trim().lowercase().split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
        val expandedTokens = rawTokens.map { expandToken(it) }

        val entries = buildIndex(corpus, categoryFilter)
        val hits = ArrayList<UnifiedSearchHit>(entries.size.coerceAtMost(maxResults))
        for (entry in entries) {
            val score = scoreEntry(normalizedQuery, expandedTokens, entry)
            if (score > 0) {
                hits += UnifiedSearchHit(
                    id = entry.id,
                    category = entry.category,
                    title = entry.title,
                    subtitle = entry.subtitle,
                    badge = entry.badge,
                    score = score + entry.category.priorityBoost,
                    action = entry.action,
                )
            }
        }
        return hits.sortedWith(
            compareByDescending<UnifiedSearchHit> { it.score }
                .thenBy { it.title.length }
                .thenBy { it.title },
        ).take(maxResults)
    }

    private fun buildIndex(corpus: SearchCorpus, categoryFilter: SearchCategory?): List<IndexedEntry> {
        val out = ArrayList<IndexedEntry>(64)

        if (categoryFilter == null || categoryFilter == SearchCategory.FEATURE) {
            out += nativeShortcuts
        }

        if (categoryFilter == null || categoryFilter == SearchCategory.COURSE) {
            val seenCourses = HashSet<String>()
            val groupedSlots = corpus.scheduleSlots.groupBy { it.courseName.trim() }
            for ((name, slots) in groupedSlots) {
                if (name.isEmpty()) continue
                seenCourses += name.lowercase()
                val first = slots.first()
                val days = slots.map { weekdayShort(it.dayOfWeek) }.distinct().joinToString("/")
                val daysFull = slots.map { weekdayFull(it.dayOfWeek) }.distinct().joinToString(" ")
                val rooms = slots.mapNotNull { it.room.trim().ifEmpty { null } }.distinct().joinToString(" · ")
                val teachers = slots.mapNotNull { it.teacher.trim().ifEmpty { null } }.distinct().joinToString(" · ")
                val sub = listOfNotNull(
                    days.ifEmpty { null },
                    AppI18n.f(R.string.i18n_data_tron_0090, first.periodStart, first.periodEnd),
                    rooms.ifEmpty { null },
                    teachers.ifEmpty { null },
                ).joinToString(" · ")
                out += IndexedEntry(
                    id = "course:slot:$name",
                    category = SearchCategory.COURSE,
                    title = name,
                    subtitle = sub,
                    badge = first.source.label,
                    keywords = "$name $teachers $rooms $days $daysFull 课表 课程 ${first.slotLabel}",
                    action = UnifiedSearchAction.OpenTab(1),
                )
            }
            for (course in corpus.courses) {
                val name = course.name.trim()
                if (name.isEmpty() || !seenCourses.add(name.lowercase())) continue
                val rooms = course.slots.mapNotNull {
                    it.location.ifBlank { it.classroomName }.ifBlank { null }
                }.distinct().joinToString(" · ")
                val sub = listOfNotNull(
                    course.teacherName.ifBlank { null },
                    rooms.ifEmpty { null },
                    course.nature.ifBlank { null },
                ).joinToString(" · ").ifEmpty { course.collegeName }
                out += IndexedEntry(
                    id = "course:cjh:${course.id}",
                    category = SearchCategory.COURSE,
                    title = name,
                    subtitle = sub,
                    badge = AppI18n.s(R.string.i18n_search_0053),
                    keywords = "$name ${course.teacherName} $rooms ${course.collegeName} ${course.courseCode}",
                    action = UnifiedSearchAction.OpenTab(1),
                )
            }
        }

        if (categoryFilter == null || categoryFilter == SearchCategory.TODO) {
            val groups = corpus.todoBoard?.groups.orEmpty()
            for (group in groups) {
                for (item in group.items) {
                    val sub = listOfNotNull(
                        item.subtitle.ifBlank { null },
                        item.timeText.ifBlank { null },
                    ).joinToString(" · ").ifEmpty { group.source.label }
                    out += IndexedEntry(
                        id = "todo:${group.source.name}:${item.key}",
                        category = SearchCategory.TODO,
                        title = item.title,
                        subtitle = sub,
                        badge = group.source.label,
                        keywords = "${item.title} ${item.subtitle} ${item.timeText} ${group.source.label} 待办 作业",
                        action = UnifiedSearchAction.OpenRoute(Route.TodoBoard),
                    )
                }
            }
        }

        if (categoryFilter == null || categoryFilter == SearchCategory.APP) {
            val seenAppIds = HashSet<Int>()
            // Merge local catalog first (full directory + rich aliases), then remote hits so online-only apps appear too.
            for (app in corpus.catalogApps + corpus.remoteApps) {
                if (!seenAppIds.add(app.id)) continue
                val alias = appAliases(app.name)
                val sub = app.subtitle?.takeIf { it.isNotBlank() } ?: app.system.label
                out += IndexedEntry(
                    id = "app:${app.id}",
                    category = SearchCategory.APP,
                    title = app.name,
                    subtitle = sub,
                    badge = app.system.label,
                    keywords = "${app.name} $sub $alias ID${app.id}",
                    action = UnifiedSearchAction.OpenPortalApp(app),
                )
            }
        }

        if (categoryFilter == null || categoryFilter == SearchCategory.NOTICE) {
            for (b in corpus.broadcasts) {
                val desc = b.description.trim().ifEmpty { b.sendTime }
                out += IndexedEntry(
                    id = "broadcast:${b.id}",
                    category = SearchCategory.NOTICE,
                    title = b.title,
                    subtitle = desc,
                    badge = AppI18n.s(R.string.i18n_search_0054),
                    keywords = "${b.title} ${b.description} ${b.sendTime} 公告 通知",
                    action = UnifiedSearchAction.OpenTab(2),
                )
            }
            for (m in corpus.messages) {
                val action = m.openUrl?.let { UnifiedSearchAction.OpenWebUrl(it, m.title) }
                    ?: UnifiedSearchAction.OpenTab(2)
                out += IndexedEntry(
                    id = "msg:${m.id}",
                    category = SearchCategory.NOTICE,
                    title = m.title,
                    subtitle = listOfNotNull(m.group.ifBlank { null }, m.createdDate.ifBlank { null }).joinToString(" · "),
                    badge = AppI18n.s(R.string.i18n_search_0055),
                    keywords = "${m.title} ${m.message} ${m.group} 消息",
                    action = action,
                )
            }
            for (n in corpus.news) {
                val action = n.openUrl?.let { UnifiedSearchAction.OpenWebUrl(it, n.title) }
                    ?: UnifiedSearchAction.OpenTab(2)
                out += IndexedEntry(
                    id = "news:${n.id}",
                    category = SearchCategory.NOTICE,
                    title = n.title,
                    subtitle = n.createdDate.ifBlank { AppI18n.s(R.string.i18n_main_0238) },
                    badge = AppI18n.s(R.string.i18n_main_0238),
                    keywords = "${n.title} 新闻",
                    action = action,
                )
            }
            for (notice in corpus.notices) {
                out += IndexedEntry(
                    id = "cjhnotice:${notice.id}",
                    category = SearchCategory.NOTICE,
                    title = notice.title,
                    subtitle = notice.publisher.ifBlank { notice.detail.take(48) },
                    badge = AppI18n.s(R.string.i18n_demo_0040),
                    keywords = "${notice.title} ${notice.publisher} ${notice.detail} 通知",
                    action = UnifiedSearchAction.OpenRoute(Route.Cjh52Feature("NOTICE")),
                )
            }
            for (lec in corpus.lectures) {
                val sub = listOfNotNull(
                    lec.speaker.ifBlank { null },
                    lec.address.ifBlank { null },
                    lec.startLocal.ifBlank { null },
                ).joinToString(" · ")
                out += IndexedEntry(
                    id = "lecture:${lec.id}",
                    category = SearchCategory.NOTICE,
                    title = lec.title,
                    subtitle = sub.ifEmpty { lec.category },
                    badge = AppI18n.s(R.string.i18n_app_0019),
                    keywords = "${lec.title} ${lec.speaker} ${lec.address} ${lec.category} 讲座",
                    action = UnifiedSearchAction.OpenRoute(Route.Lectures()),
                )
            }
        }

        return out
    }

    private fun scoreEntry(
        normalizedQuery: String,
        expandedTokens: List<List<String>>,
        entry: IndexedEntry,
    ): Int {
        val titleNorm = normalizeText(entry.title)
        val subNorm = normalizeText(entry.subtitle)
        val kwNorm = normalizeText(entry.keywords)
        val combined = "$titleNorm $subNorm $kwNorm"
        val titleInitials = ChinesePinyin.initialsOf(entry.title)
        val combinedInitials = ChinesePinyin.initialsOf("${entry.title} ${entry.subtitle} ${entry.keywords}")

        var bestScore = when {
            titleNorm == normalizedQuery -> 120
            titleNorm.startsWith(normalizedQuery) -> 96
            titleNorm.contains(normalizedQuery) -> 80
            subNorm.contains(normalizedQuery) -> 62
            kwNorm.contains(normalizedQuery) -> 54
            normalizedQuery.all { it in 'a'..'z' || it in '0'..'9' } && titleInitials.contains(normalizedQuery) -> 68
            normalizedQuery.all { it in 'a'..'z' || it in '0'..'9' } && combinedInitials.contains(normalizedQuery) -> 48
            else -> 0
        }

        // Every space-separated or alias-expanded token must match at least once.
        if (expandedTokens.isNotEmpty()) {
            var totalTokenScore = 0
            var allMatched = true
            for (variants in expandedTokens) {
                var variantScore = 0
                for (tok in variants) {
                    val s = scoreSingleToken(tok, titleNorm, subNorm, kwNorm, combined, titleInitials, combinedInitials)
                    if (s > variantScore) variantScore = s
                }
                if (variantScore == 0) {
                    allMatched = false
                    break
                }
                totalTokenScore += variantScore
            }
            if (allMatched) {
                val multiScore = (totalTokenScore / expandedTokens.size) + (if (expandedTokens.size > 1) 10 else 0)
                if (multiScore > bestScore) bestScore = multiScore
            }
        }

        return bestScore
    }

    private fun scoreSingleToken(
        token: String,
        titleNorm: String,
        subNorm: String,
        kwNorm: String,
        combined: String,
        titleInitials: String,
        combinedInitials: String,
    ): Int {
        if (token.isEmpty()) return 0
        if (titleNorm == token) return 100
        if (titleNorm.startsWith(token)) return 86
        if (titleNorm.contains(token)) return 74
        if (subNorm.contains(token)) return 58
        if (kwNorm.contains(token)) return 50

        val isAscii = token.all { it in 'a'..'z' || it in '0'..'9' }
        if (isAscii) {
            if (titleInitials.startsWith(token)) return 76
            if (titleInitials.contains(token)) return 64
            if (combinedInitials.contains(token)) return 44
        }

        // Ordered character subsequence match (e.g., "平红黑" matching "平衡二叉树与红黑树").
        if (token.length >= 2 && isSubsequence(token, titleNorm)) return 46
        if (token.length >= 3 && isSubsequence(token, combined)) return 36

        // Single-character edit tolerance for 4+ char queries (e.g., mistyped character or spelling).
        if (token.length >= 4 && containsWithinOneEdit(token, titleNorm)) return 34
        return 0
    }

    private fun expandToken(rawToken: String): List<String> {
        val norm = normalizeText(rawToken)
        val out = ArrayList<String>(4)
        out += norm
        CAMPUS_SYNONYMS[norm]?.forEach { syn ->
            val sn = normalizeText(syn)
            if (sn.isNotEmpty() && sn !in out) out += sn
        }
        return out
    }

    private fun appAliases(name: String): String {
        val hits = ArrayList<String>()
        for ((k, extra) in APP_KEYWORD_HINTS) {
            if (name.contains(k, ignoreCase = true)) hits += extra
        }
        return hits.joinToString(" ")
    }

    private fun weekdayShort(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> AppI18n.s(R.string.i18n_data_sched_0019)
        2 -> AppI18n.s(R.string.i18n_data_sched_0020)
        3 -> AppI18n.s(R.string.i18n_data_sched_0021)
        4 -> AppI18n.s(R.string.i18n_demo_0272)
        5 -> AppI18n.s(R.string.i18n_data_sched_0022)
        6 -> AppI18n.s(R.string.i18n_data_sched_0023)
        7 -> AppI18n.s(R.string.i18n_data_sched_0024)
        else -> ""
    }

    private fun weekdayFull(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> AppI18n.s(R.string.i18n_demo_0298)
        2 -> AppI18n.s(R.string.i18n_demo_0300)
        3 -> AppI18n.s(R.string.i18n_search_0056)
        4 -> AppI18n.s(R.string.i18n_search_0057)
        5 -> AppI18n.s(R.string.i18n_demo_0301)
        6 -> AppI18n.s(R.string.i18n_search_0058)
        7 -> AppI18n.s(R.string.i18n_search_0059)
        else -> ""
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        var ni = 0
        for (ch in haystack) {
            if (ch == needle[ni]) {
                ni++
                if (ni == needle.length) return true
            }
        }
        return false
    }

    private fun containsWithinOneEdit(token: String, text: String): Boolean {
        val len = token.length
        if (text.length < len - 1) return false
        for (windowLen in (len - 1)..(len + 1).coerceAtMost(text.length)) {
            if (windowLen <= 0) continue
            for (start in 0..(text.length - windowLen)) {
                val slice = text.substring(start, start + windowLen)
                if (editDistanceAtMostOne(token, slice)) return true
            }
        }
        return false
    }

    private fun editDistanceAtMostOne(a: String, b: String): Boolean {
        val la = a.length
        val lb = b.length
        if (kotlin.math.abs(la - lb) > 1) return false
        var i = 0
        var j = 0
        var edits = 0
        while (i < la && j < lb) {
            if (a[i] == b[j]) {
                i++
                j++
            } else {
                edits++
                if (edits > 1) return false
                when {
                    la > lb -> i++
                    lb > la -> j++
                    else -> {
                        i++
                        j++
                    }
                }
            }
        }
        if (i < la || j < lb) edits++
        return edits <= 1
    }

    private fun normalizeText(s: String): String =
        s.trim().lowercase().replace(PUNCTUATION_REGEX, "")

    private val WHITESPACE_REGEX = Regex("""\s+""")
    private val PUNCTUATION_REGEX = Regex("""[·•:：\-—_/\\()（）\[\]【】《》“”"'‘’,，.。!！?？]+""")

    private val CAMPUS_SYNONYMS: Map<String, List<String>> = mapOf(
        "kb" to listOf("课表", "课程表"),
        "kebiao" to listOf("课表", "课程表"),
        "schedule" to listOf("课表", "课程"),
        "timetable" to listOf("课表"),
        "jw" to listOf("教务", "教务系统"),
        "jiaowu" to listOf("教务"),
        "gpa" to listOf("成绩", "绩点", "教务"),
        "score" to listOf("成绩", "教务"),
        "chengji" to listOf("成绩", "教务"),
        "cj" to listOf("成绩", "教务"),
        "xyk" to listOf("一卡通", "校园卡"),
        "fanka" to listOf("一卡通", "校园卡"),
        "饭卡" to listOf("一卡通", "校园卡"),
        "校园卡" to listOf("一卡通"),
        "tsg" to listOf("图书馆"),
        "library" to listOf("图书馆"),
        "qd" to listOf("签到", "课堂签到"),
        "qiandao" to listOf("签到"),
        "sign" to listOf("签到"),
        "qj" to listOf("请假"),
        "qingjia" to listOf("请假"),
        "db" to listOf("待办", "作业", "全部待办"),
        "todo" to listOf("待办", "作业"),
        "ddl" to listOf("待办", "作业"),
        "szty" to listOf("数智体育", "校园跑", "体测"),
        "pao" to listOf("校园跑", "数智体育"),
        "跑步" to listOf("校园跑", "数智体育"),
        "体测" to listOf("数智体育"),
        "tc" to listOf("体测", "数智体育"),
        "zt" to listOf("主题", "外观"),
        "bz" to listOf("壁纸", "外观"),
        "壁纸" to listOf("主题", "外观"),
        "液态玻璃" to listOf("主题", "外观"),
        "玻璃" to listOf("主题", "外观"),
        "jc" to listOf("节次"),
        "tx" to listOf("提醒", "上课提醒"),
        "tz" to listOf("通知", "消息"),
        "xx" to listOf("消息", "通知"),
        "jz" to listOf("讲座", "爱讲座"),
        "xl" to listOf("心理"),
        "ks" to listOf("考试"),
        "scan" to listOf("扫一扫"),
        "sys" to listOf("扫一扫"),
        "xzcy" to listOf("学在城院"),
    )

    private val APP_KEYWORD_HINTS: Map<String, String> = mapOf(
        "一卡通" to "饭卡 充值 校园卡 消费",
        "图书馆" to "借书 座位 馆藏 研习室",
        "课表" to "上课 教室 课程 排课",
        "教务" to "成绩 绩点 选课 学分 评教",
        "请假" to "出校 销假 审批",
        "学在城院" to "作业 课程 课件 签到",
        "体育" to "长跑 校园跑 体测 锻炼",
        "心理" to "咨询 预约",
        "讲座" to "学术 素质分",
        "网费" to "校园网 宽带 联网",
        "校园网" to "网费 宽带 联网 wifi",
        "报修" to "宿舍 维修 后勤 水电",
    )
}

/**
 * 轻量纯 Kotlin 汉字拼音首字母与数字归一化提取（覆盖校园高频学科、楼宇、事务词汇，零外部依赖）。
 */
internal object ChinesePinyin {

    fun initialsOf(text: String): String {
        if (text.isEmpty()) return ""
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when {
                ch in 'a'..'z' || ch in '0'..'9' -> sb.append(ch)
                ch in 'A'..'Z' -> sb.append(ch.lowercaseChar())
                else -> CHAR_INITIALS[ch]?.let { sb.append(it) }
            }
        }
        return sb.toString()
    }

    private val CHAR_INITIALS: Map<Char, Char> = buildMap {
        val groups: Array<Pair<Char, String>> = arrayOf(
            'a' to "啊爱安按案",
            'b' to "白百办班帮包保报北备本比必边变表别宾病播不部补步",
            'c' to "才材采参餐仓操草测层查差产长常场车陈成城程吃池持出初除处传窗创春词次从促存错",
            'd' to "答打大代带待单但当党导道到得德的等低地第点电店调掉定东冬懂动都读度短断队对多夺",
            'e' to "额恶饿儿而耳二",
            'f' to "发法番反返饭方房防访放飞非分风封丰峰风服浮福辅付复负副",
            'g' to "改概盖干感刚钢高告哥歌格革各给根跟更工公功攻供共构购够估古谷骨股故顾固瓜关观官管贯广规归轨鬼柜贵国果过",
            'h' to "还孩海害含寒汉好号喝合何和河核盒贺黑很恨红宏洪候后呼胡湖虎护互花华划画话怀坏欢环换黄灰回会汇婚活火或获货",
            'j' to "机积基及极级即集几己计记纪际季技系寄加家佳假价架间坚检减简见建件健渐江将讲降交角较教接节结解姐界借介今金斤津仅紧近进尽京经精景警静镜净九久酒旧就居局举矩句巨具剧据距聚决绝军均",
            'k' to "开刊看康考靠科可克客课肯空控口扣苦库夸跨快宽款框况亏矿困扩",
            'l' to "拉啦来兰蓝览懒烂朗浪劳老乐勒雷类累冷离礼李理力历立丽利例粒连联怜莲脸练炼亮凉量两聊辽料列劣林临邻淋灵铃零领令另流留刘六龙楼漏路陆录旅绿律虑率略轮论罗落",
            'm' to "马码吗买麦卖满慢漫忙毛矛没每美妹门们梦米密秘免面苗描妙民明名命摸模磨末莫默谋母木目牧墓",
            'n' to "拿哪那纳南男难囊脑闹呢内嫩能你年念娘鸟尿您宁牛农浓弄努怒女暖",
            'p' to "拍排牌派盘判盼旁胖跑配培赔佩朋碰批披皮疲脾匹篇片便偏骗票漂品平凭评瓶破迫扑铺普",
            'q' to "七期欺漆齐奇骑棋企启起气汽弃器千签前钱潜浅欠枪强墙抢悄桥敲巧切且亲侵勤青轻清情晴请庆穷秋求球区曲驱屈取去趣圈全权泉拳劝缺却确群",
            'r' to "然染让饶绕热人仁忍认任仍日荣容融柔肉如入软锐瑞润若弱",
            's' to "撒洒赛三散扫色森杀沙纱啥晒山删闪陕扇善伤商赏上尚少烧稍舍设社射涉申身深神审申升生声胜师十石时实拾食史使始士世市示式事试势视室适释收手守首寿受授瘦书殊舒输叔熟暑署属术述树竖数刷衰双水税睡顺说硕思丝私司死四似送搜苏俗诉素速算虽随岁碎损缩所索",
            't' to "他它她塔踏台太态泰谈坛弹坦叹探汤堂糖趟逃桃陶讨套特腾疼梯提题体替天添田甜条跳贴铁厅听停庭挺通同铜统痛偷头投透突图徒涂途土吐团推退腿吞托拖脱妥拓",
            'w' to "挖哇瓦外弯湾完玩晚碗万汪王网往忘望危威微为围违唯维伟伪尾纬未位味喂胃温文闻问稳翁我握卧污乌屋无吴五午舞伍武务物误悟雾",
            'x' to "西希息吸惜稀溪锡习席袭洗喜戏系细下夏先鲜闲显险现献县线限相香箱详响想向象项像消销小晓笑效校协斜写泄谢心新欣信兴星行形型醒兴省性幸姓兄胸雄修休宿秀袖绣虚需须许序叙绪续宣玄选学雪血寻巡旬训讯迅",
            'y' to "压呀押鸦牙芽崖哑亚严言岩研延颜盐演厌宴验扬羊阳杨洋仰养样腰邀摇遥咬药要耀耶也野业叶页一衣依医仪宜移遗已以尾椅亿义艺议亦异役译易意益因阴音银引饮印应英迎营影映硬用优幽悠邮由游犹油友有又右幼余鱼愉渔与宇羽雨语玉育域预遇喻御愈冤元员园原圆源远愿院约月岳悦越云匀允运孕",
            'z' to "杂灾栽载再在咱暂赞脏遭早枣造燥责择则泽增赠扎渣闸眨炸摘宅窄债沾展占战站张章涨掌丈帐障招找召照遮折哲者这真阵振镇震争征整正证政之支枝知织肢汁值职植执指止只纸至志制治质智置中忠终钟种重周洲州舟骤珠株诸猪竹逐主煮嘱住助注驻柱祝著筑抓专砖转赚装庄壮状追准捉桌着仔子自字总纵走租足族阻组祖钻嘴最罪尊遵昨左作坐座做",
        )
        for ((initial, chars) in groups) {
            for (c in chars) put(c, initial)
        }
    }
}
