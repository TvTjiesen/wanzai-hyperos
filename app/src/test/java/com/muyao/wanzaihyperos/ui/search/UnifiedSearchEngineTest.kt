package com.muyao.wanzaihyperos.ui.search

import com.muyao.wanzaihyperos.data.PortalApp
import com.muyao.wanzaihyperos.data.PortalSystem
import com.muyao.wanzaihyperos.data.cjh52.Cjh52Notice
import com.muyao.wanzaihyperos.data.portal.PortalBroadcastItem
import com.muyao.wanzaihyperos.data.portal.PortalMessageItem
import com.muyao.wanzaihyperos.data.todo.TodoBoard
import com.muyao.wanzaihyperos.data.todo.TodoGroup
import com.muyao.wanzaihyperos.data.todo.TodoItem
import com.muyao.wanzaihyperos.data.todo.TodoSource
import com.muyao.wanzaihyperos.data.tronclass.ScheduleSource
import com.muyao.wanzaihyperos.data.tronclass.TronScheduleSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnifiedSearchEngineTest {

    private val sampleCorpus = SearchCorpus(
        catalogApps = listOf(
            PortalApp(id = 55, name = "一卡通", url = "https://portal/card", system = PortalSystem.STANDALONE, subtitle = "余额与消费查询"),
            PortalApp(id = 156, name = "学在城院", url = "https://portal/tron", system = PortalSystem.STANDALONE),
            PortalApp(id = 88, name = "校园卡充值中心", url = "https://portal/pay", system = PortalSystem.JSP),
        ),
        scheduleSlots = listOf(
            TronScheduleSlot(
                courseId = 1,
                courseName = "城市与电影",
                dayOfWeek = 1,
                periodStart = 10,
                periodEnd = 11,
                weekStart = 1,
                weekEnd = 16,
                raw = "",
                teacher = "陆知行",
                room = "教五-110",
                source = ScheduleSource.JIAOWU,
            ),
            TronScheduleSlot(
                courseId = 2,
                courseName = "数据结构与算法",
                dayOfWeek = 2,
                periodStart = 1,
                periodEnd = 2,
                weekStart = 1,
                weekEnd = 16,
                raw = "",
                teacher = "王老师",
                room = "教四-201",
                source = ScheduleSource.JIAOWU,
            ),
        ),
        todoBoard = TodoBoard(
            groups = listOf(
                TodoGroup(
                    source = TodoSource.TRONCLASS,
                    items = listOf(
                        TodoItem(
                            source = TodoSource.TRONCLASS,
                            key = "101",
                            title = "实验四：平衡二叉树与红黑树实现",
                            subtitle = "数据结构与算法",
                            sortTimeMillis = null,
                            timeText = "2026.12.15 23:59",
                        ),
                    ),
                    total = 1,
                ),
            ),
        ),
        broadcasts = listOf(
            PortalBroadcastItem(
                id = "b1",
                title = "关于冬季校园长跑打卡时间调整的通知",
                description = "体育部提醒合理安排时间",
                sendTime = "2026-12-14",
            ),
        ),
        messages = listOf(
            PortalMessageItem(
                id = "m1",
                title = "选课结果确认提醒",
                message = "请在周五前登录教务系统确认选课名单",
                isRead = false,
                group = "教务通知",
                createdDate = "2026-12-13",
                lastUpdateDate = "2026-12-13",
            ),
        ),
        notices = listOf(
            Cjh52Notice(id = "n1", title = "图书馆期末延长开放公告", publisher = "图书馆", detail = "开放至23:00", createdAt = 1000L, publishedAt = 1000L, level = "普通"),
        ),
    )

    @Test fun searchesCoursesByNameTeacherAndMultiWordRoomQuery() {
        val byTeacher = UnifiedSearchEngine.search("陆知行", sampleCorpus)
        assertTrue(byTeacher.any { it.category == SearchCategory.COURSE && it.title == "城市与电影" })

        val byMultiWord = UnifiedSearchEngine.search("教五 电影", sampleCorpus)
        assertTrue(byMultiWord.any { it.category == SearchCategory.COURSE && it.title == "城市与电影" })
    }

    @Test fun searchesTodosByPartialKeywordsAndSubsequence() {
        val hits = UnifiedSearchEngine.search("平衡红黑树", sampleCorpus)
        assertTrue(hits.any { it.category == SearchCategory.TODO && it.title.contains("平衡二叉树") })
    }

    @Test fun supportsPinyinInitialsAndCampusSynonyms() {
        val xykHits = UnifiedSearchEngine.search("xyk", sampleCorpus)
        assertTrue(xykHits.any { it.category == SearchCategory.APP && it.title == "一卡通" })

        val sjjgHits = UnifiedSearchEngine.search("sjjg", sampleCorpus)
        assertTrue(sjjgHits.any { it.category == SearchCategory.COURSE && it.title == "数据结构与算法" })

        val wallpaperHits = UnifiedSearchEngine.search("壁纸", sampleCorpus)
        assertTrue(wallpaperHits.any { it.action == UnifiedSearchAction.OpenShellOverlay("appearance") })
    }

    @Test fun searchesNoticesAndBroadcastsAndRanksExactTitleFirst() {
        val exactHits = UnifiedSearchEngine.search("一卡通", sampleCorpus)
        assertEquals("一卡通", exactHits.first().title)

        val noticeHits = UnifiedSearchEngine.search("图书馆", sampleCorpus)
        assertTrue(noticeHits.any { it.category == SearchCategory.NOTICE && it.title.contains("图书馆期末延长开放") })
    }

    @Test fun respectsCategoryFilterAndDeduplicatesCatalogVsRemoteApps() {
        val remoteDup = PortalApp(id = 55, name = "一卡通", url = "https://portal/card", system = PortalSystem.CJH52)
        val corpusWithDup = sampleCorpus.copy(remoteApps = listOf(remoteDup))
        val hits = UnifiedSearchEngine.search("一卡通", corpusWithDup, categoryFilter = SearchCategory.APP)
        assertEquals(1, hits.count { it.id == "app:55" })
    }
}
