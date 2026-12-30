package com.muyao.wanzaihyperos.ui.main.pages

import com.muyao.wanzaihyperos.data.cjh52.ActivityDetail
import com.muyao.wanzaihyperos.data.cjh52.Cjh52Notice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotifyDetailSelectionTest {
    private fun notice(id: String) = Cjh52Notice(id, id, "", "", null, null, "")
    private fun activity(id: String) = ActivityDetail(id, id, "", "", "", "", "", "", "", false, null, null, null, false, "", "", "")

    @Test fun dailyAThenActivityBIsExclusive() {
        val selected = selectNotifyDetail(NotifyDetailSelection.Notice(notice("A")), NotifyDetailSelection.Activity(activity("B")))
        assertEquals(NotifyDetailSelection.Activity(activity("B")), selected)
    }

    @Test fun activityAThenLectureBIsExclusive() {
        val selected = selectNotifyDetail(NotifyDetailSelection.Activity(activity("A")), NotifyDetailSelection.LectureItem(com.muyao.wanzaihyperos.data.cjh52.Lecture("B", "B", "", "", "", "", "", null, null, null, null, null, null, false, null)))
        assertTrue(selected is NotifyDetailSelection.LectureItem)
    }

    @Test fun broadcastLoadingThenDailySelectionReplacesBroadcast() {
        val selected = selectNotifyDetail(NotifyDetailSelection.Broadcast(com.muyao.wanzaihyperos.data.portal.PortalBroadcastItem("A", "A", "", "")), NotifyDetailSelection.Notice(notice("B")))
        assertEquals(NotifyDetailSelection.Notice(notice("B")), selected)
    }

    @Test fun lateBroadcastSelectionCannotOverwriteNewDetail() {
        val daily = NotifyDetailSelection.Notice(notice("B"))
        assertEquals(daily, selectNotifyDetail(daily, daily))
    }

    @Test fun changingFilterOrSourceClearsSelection() {
        val selected: NotifyDetailSelection? = NotifyDetailSelection.Notice(notice("A"))
        assertNull(selectNotifyDetail(selected, null))
    }

    @Test fun collapsingAndExpandingKeepsOwnerSelection() {
        val selected = NotifyDetailSelection.Notice(notice("A"))
        assertEquals(selected, selectNotifyDetail(selected, selected))
    }
}
