package com.muyao.wanzaihyperos.ui.main.pages

import com.muyao.wanzaihyperos.data.ListMeta
import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.failWith
import com.muyao.wanzaihyperos.data.portal.PortalNewsItem
import com.muyao.wanzaihyperos.data.startRefresh
import com.muyao.wanzaihyperos.net.HzcuException
import com.muyao.wanzaihyperos.ui.SourceScan
import com.muyao.wanzaihyperos.ui.TestI18nSource
import com.muyao.wanzaihyperos.ui.main.pages.redesign.notifyFreshnessLabel
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class NotifyCorrectnessTest {
    private fun source(name: String): String = TestI18nSource.resolveZhCn(SourceScan.sources().first { it.first == name }.second)
    private fun page(): String = source("main/ui/main/pages/NotifySectionPage.kt")
    private fun redesign(): String = source("main/ui/main/pages/redesign/NotifyOverview.kt")

    @Test fun noticeSourcesAreOnlyCjh52AndOldPortalMessagesAreDetached() {
        val src = page()
        val chips = src.substringAfter("private fun NoticeSourceChips(").substringBefore("private fun PendingRow(")
        assertTrue(chips.contains("NOTICE_SOURCE_ALL to \"全部\""))
        assertTrue(chips.contains("NOTICE_SOURCE_DAILY to \"日常\""))
        assertTrue(chips.contains("NOTICE_SOURCE_DIRECT to \"直达\""))
        assertTrue(chips.contains("NOTICE_SOURCE_LECTURE to \"讲座\""))
        assertTrue(chips.contains("NOTICE_SOURCE_ACTIVITY to \"活动\""))
        assertTrue(chips.contains("NOTICE_SOURCE_LABOUR to \"劳动\""))
        assertFalse(src.contains("graph.messages"))
        assertFalse(src.contains("NOTICE_SOURCE_PORTAL"))
        assertFalse(src.contains("ReadAllAction("))
        assertFalse(src.contains("confirmReadAll"))
        assertFalse(src.contains("localFullText"))
        assertTrue("公告保持可见", src.contains("notifyBroadcastItems("))
        assertTrue("新闻仓库保留", src.contains("graph.news"))
        assertTrue("待处理保留", src.contains("todoGroups.forEach"))
    }

    @Test fun refreshUsesSelectedCjh52SourceAndPreservesOtherPortalSections() {
        val src = page()
        assertTrue(src.contains("NOTICE_SOURCE_DAILY -> graph.notices.refresh(silent = false)"))
        assertTrue(src.contains("NOTICE_SOURCE_DIRECT -> graph.directInfos.refresh(silent = false)"))
        assertTrue(src.contains("NOTICE_SOURCE_LECTURE -> graph.lectures.refresh(silent = false)"))
        assertTrue(src.contains("NOTICE_SOURCE_ACTIVITY -> graph.campusActivities.refresh(silent = false)"))
        assertTrue(src.contains("NOTICE_SOURCE_LABOUR -> graph.campusLabours.refresh(silent = false)"))
        assertTrue(src.contains("graph.lectures.loadMore()"))
        assertTrue(src.contains("graph.news.loadMore()"))
        assertTrue(src.contains("graph.broadcasts.refresh()"))
        assertFalse(src.contains("graph.messages"))
    }

    @Test fun refreshFailureKeepsContentAndOriginalTimestamp() {
        val row = PortalNewsItem("1", "普通新闻", "2026-11-11")
        val initial = ListState.Content(listOf(row), ListMeta(updatedAtMillis = 0L, hasMore = true))
        val failure = initial.startRefresh().failWith(HzcuException.Transport()) as ListState.Content
        assertSame(row, failure.items.single())
        assertEquals(initial.meta.updatedAtMillis, failure.meta.updatedAtMillis)
        assertTrue(failure.meta.stale)
        assertEquals("更新失败 · 01-01 00:00", notifyFreshnessLabel(failure.meta, ZoneId.of("UTC")))
        assertTrue(notifyFreshnessLabel(ListMeta(stale = true)).contains("暂未更新"))
        assertEquals("", notifyFreshnessLabel(ListMeta()))
        assertTrue(notifyFreshnessLabel(initial.startRefresh().let { (it as ListState.Content).meta }).contains("正在更新"))
    }

    @Test fun knownEmptyRefreshFailureRemainsEmptyAndLoginExpiryIsNotEmpty() {
        val empty = ListState.Empty(ListMeta(updatedAtMillis = 0L, hasMore = false))
        val failedEmpty = empty.startRefresh().failWith(HzcuException.Transport()) as ListState.Empty
        assertEquals(empty.meta.updatedAtMillis, failedEmpty.meta.updatedAtMillis)
        assertTrue(failedEmpty.meta.stale)
        assertTrue(notifyFreshnessLabel(failedEmpty.meta, ZoneId.of("UTC")).contains("更新失败"))
        assertSame(ListState.SessionExpired, ListState.Content(listOf(PortalNewsItem("1", "x", ""))).failWith(HzcuException.LoginExpired("替身会话失效")))
    }

    @Test fun notificationHeroSubtitleIsOnlyTheSourceClock() {
        val src = page()
        assertFalse("通知页不得读取 unread 状态", src.contains("graph.unread"))
        assertTrue("副行不再放置更新时间文本，改由顶栏小球驱动", "val heroSubtitle = \"\"" in src)
        assertTrue("消息页刷新改由双击小球触发", "onDoubleTap = ::refreshCurrent" in src)
        assertTrue("通知页不应请求 unread", !src.contains("graph.unread.refresh"))
    }

    @Test fun filtersAndImportantActionsRemainReachable() {
        val src = page()
        val filters = src.substringAfter("private fun NotifyFilters(").substringBefore("private const val NOTICE_SOURCE_DAILY")
        val selector = source("main/ui/main/pages/ScheduleNoticeControls.kt")
        for (label in listOf("通知", "公告", "待处理", "新闻")) assertTrue(filters.contains("\"$label\""))
        assertTrue(filters.contains("ScheduleNoticeSelector("))
        assertTrue(selector.contains("GlasmioSegmentedControl("))
        assertTrue(selector.contains("selectOnIndicatorTap = selectOnIndicatorTap"))
        assertTrue(selector.contains("indication = null"))
        assertTrue("full-row actions remain accessible buttons", selector.contains("role = Role.Button"))
        assertTrue("row action cues are not nested focusable controls", selector.contains("clearAndSetSemantics"))
        assertTrue(src.contains("onClick = onOpenTodos"))
        assertTrue(src.contains("openRollcalls.forEach"))
        assertFalse("通知页面不请求 unread", src.contains("graph.unread"))
        assertTrue(src.contains("notifyBroadcastItems("))
        assertTrue(src.contains("graph.news"))
        assertFalse(src.contains("graph.messages"))
    }
}
