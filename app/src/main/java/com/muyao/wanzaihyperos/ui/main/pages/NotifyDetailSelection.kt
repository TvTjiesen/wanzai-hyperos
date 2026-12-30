package com.muyao.wanzaihyperos.ui.main.pages

import com.muyao.wanzaihyperos.data.cjh52.ActivityDetail
import com.muyao.wanzaihyperos.data.cjh52.Cjh52Notice
import com.muyao.wanzaihyperos.data.cjh52.DirectInfoItem
import com.muyao.wanzaihyperos.data.cjh52.LabourDetail
import com.muyao.wanzaihyperos.data.cjh52.Lecture
import com.muyao.wanzaihyperos.data.portal.PortalBroadcastItem

/** A single exclusive detail selection; full objects intentionally remain in composition state only. */
internal sealed interface NotifyDetailSelection {
    data class Notice(val item: Cjh52Notice) : NotifyDetailSelection
    data class Direct(val item: DirectInfoItem) : NotifyDetailSelection
    data class LectureItem(val item: Lecture) : NotifyDetailSelection
    data class Activity(val item: ActivityDetail) : NotifyDetailSelection
    data class Labour(val item: LabourDetail) : NotifyDetailSelection
    data class Broadcast(val item: PortalBroadcastItem) : NotifyDetailSelection
}

/** Pure reducer kept independently testable for cross-type selection transitions. */
internal fun selectNotifyDetail(
    current: NotifyDetailSelection?,
    next: NotifyDetailSelection?,
): NotifyDetailSelection? = if (current == next) current else next

