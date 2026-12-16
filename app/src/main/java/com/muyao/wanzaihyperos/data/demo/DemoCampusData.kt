package com.muyao.wanzaihyperos.data.demo

import com.muyao.wanzaihyperos.data.CountValue
import com.muyao.wanzaihyperos.data.cjh52.Cjh52ActivityMonth
import com.muyao.wanzaihyperos.data.cjh52.Cjh52CreditProgress
import com.muyao.wanzaihyperos.data.cjh52.Cjh52Exam
import com.muyao.wanzaihyperos.data.cjh52.Cjh52GrowthParser
import com.muyao.wanzaihyperos.data.cjh52.Cjh52KqaScore
import com.muyao.wanzaihyperos.data.cjh52.Cjh52Notice
import com.muyao.wanzaihyperos.data.cjh52.Cjh52PhysiqueScore
import com.muyao.wanzaihyperos.data.cjh52.ClazzInfo
import com.muyao.wanzaihyperos.data.cjh52.Course
import com.muyao.wanzaihyperos.data.cjh52.CourseSlot
import com.muyao.wanzaihyperos.data.cjh52.GrowthSnapshot
import com.muyao.wanzaihyperos.data.cjh52.Lecture
import com.muyao.wanzaihyperos.data.jw.JwTimetableResult
import com.muyao.wanzaihyperos.data.portal.PortalAppEntry
import com.muyao.wanzaihyperos.data.portal.PortalAppGroup
import com.muyao.wanzaihyperos.data.portal.PortalBill
import com.muyao.wanzaihyperos.data.portal.PortalBroadcastDetail
import com.muyao.wanzaihyperos.data.portal.PortalBroadcastItem
import com.muyao.wanzaihyperos.data.portal.PortalCatalog
import com.muyao.wanzaihyperos.data.portal.PortalMessageGroup
import com.muyao.wanzaihyperos.data.portal.PortalMessageItem
import com.muyao.wanzaihyperos.data.portal.PortalNewsGroup
import com.muyao.wanzaihyperos.data.portal.PortalNewsItem
import com.muyao.wanzaihyperos.data.portal.PortalTodoCounts
import com.muyao.wanzaihyperos.data.szty.SztyAttendance
import com.muyao.wanzaihyperos.data.szty.SztyAttendanceSummary
import com.muyao.wanzaihyperos.data.szty.SztyFitnessItem
import com.muyao.wanzaihyperos.data.szty.SztyFitnessYear
import com.muyao.wanzaihyperos.data.szty.SztyPeClass
import com.muyao.wanzaihyperos.data.szty.SztyRun
import com.muyao.wanzaihyperos.data.szty.SztySnapshot
import com.muyao.wanzaihyperos.data.todo.TodoBoard
import com.muyao.wanzaihyperos.data.todo.TodoGroup
import com.muyao.wanzaihyperos.data.todo.TodoItem
import com.muyao.wanzaihyperos.data.todo.TodoSource
import com.muyao.wanzaihyperos.data.tronclass.ClassHomework
import com.muyao.wanzaihyperos.data.tronclass.HomeworkDetail
import com.muyao.wanzaihyperos.data.tronclass.ScheduleSource
import com.muyao.wanzaihyperos.data.tronclass.TronAttendance
import com.muyao.wanzaihyperos.data.tronclass.TronBulletin
import com.muyao.wanzaihyperos.data.tronclass.TronCourse
import com.muyao.wanzaihyperos.data.tronclass.TronCourseDetail
import com.muyao.wanzaihyperos.data.tronclass.TronCourseDetailBundle
import com.muyao.wanzaihyperos.data.tronclass.TronHomework
import com.muyao.wanzaihyperos.data.tronclass.TronHomeworkStatus
import com.muyao.wanzaihyperos.data.tronclass.TronMember
import com.muyao.wanzaihyperos.data.tronclass.TronMyStats
import com.muyao.wanzaihyperos.data.tronclass.TronOutlineField
import com.muyao.wanzaihyperos.data.tronclass.TronProfile
import com.muyao.wanzaihyperos.data.tronclass.TronResource
import com.muyao.wanzaihyperos.data.tronclass.TronRollcall
import com.muyao.wanzaihyperos.data.tronclass.TronRollcallScore
import com.muyao.wanzaihyperos.data.tronclass.TronSchedule
import com.muyao.wanzaihyperos.data.tronclass.TronScheduleSlot
import com.muyao.wanzaihyperos.data.tronclass.TronScore
import com.muyao.wanzaihyperos.data.tronclass.TronTodo
import com.muyao.wanzaihyperos.data.zy.ZyLiveInfo
import com.muyao.wanzaihyperos.data.zy.ZyScheduleItem
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * 完整演示模式的浙大城市学院纯内存数据集。
 *
 * 所有数据仅驻留内存，绝不写磁盘快照、绝不发网络请求、绝不触碰真实账号凭据。
 */
internal object DemoCampusData {

    const val DEMO_ACCOUNT = "20250000"
    const val DEMO_CURRENT_WEEK = 14
    val DEMO_TERM_LABEL: String
        get() = AppI18n.s(R.string.i18n_demo_0163)

    private val zone = ZoneId.systemDefault()
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private val dotDateTimeFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm")

    fun nowMillis(): Long = System.currentTimeMillis()

    fun todayDayOfWeek(): Int = LocalDate.now(zone).dayOfWeek.value

    private fun futureMillis(days: Long, hour: Int, minute: Int = 0): Long =
        LocalDate.now(zone).plusDays(days).atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

    private fun pastMillis(hours: Long): Long =
        LocalDateTime.now(zone).minusHours(hours).atZone(zone).toInstant().toEpochMilli()

    fun tronProfile(): TronProfile = TronProfile(
        name = AppI18n.s(R.string.i18n_demo_0164),
        userNo = DEMO_ACCOUNT,
        avatarUrl = null,
        role = "student",
        department = AppI18n.s(R.string.i18n_demo_0165),
        grade = AppI18n.s(R.string.i18n_demo_0166),
        klass = AppI18n.s(R.string.i18n_demo_0167),
        orgName = AppI18n.s(R.string.i18n_demo_0168),
    )

    fun tronCourses(): List<TronCourse> = listOf(
        TronCourse(
            id = 9101,
            name = AppI18n.s(R.string.i18n_demo_0149),
            courseCode = "SE20104",
            teachingClass = AppI18n.s(R.string.i18n_demo_0169),
            department = AppI18n.s(R.string.i18n_demo_0165),
            credit = "4.0",
            teachers = AppI18n.s(R.string.i18n_demo_0170),
            semesterName = DEMO_TERM_LABEL,
        ),
        TronCourse(
            id = 9102,
            name = AppI18n.s(R.string.i18n_demo_0158),
            courseCode = "SE20208",
            teachingClass = AppI18n.s(R.string.i18n_demo_0171),
            department = AppI18n.s(R.string.i18n_demo_0165),
            credit = "3.5",
            teachers = AppI18n.s(R.string.i18n_demo_0172),
            semesterName = DEMO_TERM_LABEL,
        ),
        TronCourse(
            id = 9103,
            name = AppI18n.s(R.string.i18n_demo_0173),
            courseCode = "SE20312",
            teachingClass = AppI18n.s(R.string.i18n_demo_0174),
            department = AppI18n.s(R.string.i18n_demo_0165),
            credit = "3.0",
            teachers = AppI18n.s(R.string.i18n_demo_0175),
            semesterName = DEMO_TERM_LABEL,
        ),
        TronCourse(
            id = 9104,
            name = AppI18n.s(R.string.i18n_demo_0176),
            courseCode = "SE20405",
            teachingClass = AppI18n.s(R.string.i18n_demo_0177),
            department = AppI18n.s(R.string.i18n_demo_0165),
            credit = "3.0",
            teachers = AppI18n.s(R.string.i18n_demo_0178),
            semesterName = DEMO_TERM_LABEL,
        ),
        TronCourse(
            id = 9105,
            name = AppI18n.s(R.string.i18n_demo_0179),
            courseCode = "PE10109",
            teachingClass = AppI18n.s(R.string.i18n_demo_0180),
            department = AppI18n.s(R.string.i18n_demo_0181),
            credit = "1.0",
            teachers = AppI18n.s(R.string.i18n_demo_0182),
            semesterName = DEMO_TERM_LABEL,
        ),
        TronCourse(
            id = 9106,
            name = AppI18n.s(R.string.i18n_demo_0183),
            courseCode = "GE10218",
            teachingClass = AppI18n.s(R.string.i18n_demo_0184),
            department = AppI18n.s(R.string.i18n_demo_0185),
            credit = "2.0",
            teachers = AppI18n.s(R.string.i18n_demo_0186),
            semesterName = DEMO_TERM_LABEL,
        ),
        TronCourse(
            id = 9107,
            name = AppI18n.s(R.string.i18n_demo_0187),
            courseCode = "CS10502",
            teachingClass = AppI18n.s(R.string.i18n_demo_0188),
            department = AppI18n.s(R.string.i18n_demo_0165),
            credit = "2.0",
            teachers = AppI18n.s(R.string.i18n_demo_0189),
            semesterName = DEMO_TERM_LABEL,
        ),
        TronCourse(
            id = 9108,
            name = AppI18n.s(R.string.i18n_demo_0190),
            courseCode = "SE20519",
            teachingClass = AppI18n.s(R.string.i18n_demo_0191),
            department = AppI18n.s(R.string.i18n_demo_0165),
            credit = "2.0",
            teachers = AppI18n.s(R.string.i18n_demo_0192),
            semesterName = DEMO_TERM_LABEL,
        ),
    )

    /**
     * 动态确保「今天」与整周都有自然且丰富的课程安排（含早/午/晚课），方便体验今日课表与课表动画。
     */
    fun scheduleSlots(): List<TronScheduleSlot> {
        val today = todayDayOfWeek()
        val base = mutableListOf(
            TronScheduleSlot(9101, AppI18n.s(R.string.i18n_demo_0149), 1, 1, 2, 1, 16, AppI18n.s(R.string.i18n_demo_0193), AppI18n.s(R.string.i18n_demo_0170), AppI18n.s(R.string.i18n_demo_0157), ScheduleSource.JIAOWU, AppI18n.s(R.string.i18n_demo_0194)),
            TronScheduleSlot(9103, AppI18n.s(R.string.i18n_demo_0173), 1, 6, 7, 1, 16, AppI18n.s(R.string.i18n_demo_0195), AppI18n.s(R.string.i18n_demo_0175), AppI18n.s(R.string.i18n_demo_0196), ScheduleSource.JIAOWU, AppI18n.s(R.string.i18n_demo_0197)),
            TronScheduleSlot(9106, AppI18n.s(R.string.i18n_demo_0183), 1, 10, 11, 1, 16, AppI18n.s(R.string.i18n_demo_0198), AppI18n.s(R.string.i18n_demo_0186), AppI18n.s(R.string.i18n_demo_0199), ScheduleSource.JIAOWU, AppI18n.s(R.string.i18n_demo_0200)),
            TronScheduleSlot(9102, AppI18n.s(R.string.i18n_demo_0158), 2, 3, 4, 1, 16, AppI18n.s(R.string.i18n_demo_0201), AppI18n.s(R.string.i18n_demo_0172), AppI18n.s(R.string.i18n_demo_0160), ScheduleSource.JIAOWU, AppI18n.s(R.string.i18n_demo_0194)),
            TronScheduleSlot(9101, AppI18n.s(R.string.i18n_demo_0149), 3, 3, 4, 1, 16, AppI18n.s(R.string.i18n_demo_0201), AppI18n.s(R.string.i18n_demo_0170), AppI18n.s(R.string.i18n_demo_0157), ScheduleSource.JIAOWU, AppI18n.s(R.string.i18n_demo_0194)),
            TronScheduleSlot(9104, AppI18n.s(R.string.i18n_demo_0176), 3, 6, 7, 1, 16, AppI18n.s(R.string.i18n_demo_0195), AppI18n.s(R.string.i18n_demo_0178), AppI18n.s(R.string.i18n_demo_0202), ScheduleSource.JIAOWU, AppI18n.s(R.string.i18n_demo_0197)),
            TronScheduleSlot(9107, AppI18n.s(R.string.i18n_demo_0187), 3, 10, 11, 1, 16, AppI18n.s(R.string.i18n_demo_0198), AppI18n.s(R.string.i18n_demo_0189), AppI18n.s(R.string.i18n_demo_0203), ScheduleSource.JIAOWU, AppI18n.s(R.string.i18n_demo_0200)),
            TronScheduleSlot(9102, AppI18n.s(R.string.i18n_demo_0158), 4, 1, 2, 1, 16, AppI18n.s(R.string.i18n_demo_0193), AppI18n.s(R.string.i18n_demo_0172), AppI18n.s(R.string.i18n_demo_0160), ScheduleSource.JIAOWU, AppI18n.s(R.string.i18n_demo_0194)),
            TronScheduleSlot(9105, AppI18n.s(R.string.i18n_demo_0179), 4, 6, 7, 1, 16, AppI18n.s(R.string.i18n_demo_0195), AppI18n.s(R.string.i18n_demo_0182), AppI18n.s(R.string.i18n_demo_0204), ScheduleSource.JIAOWU, AppI18n.s(R.string.i18n_demo_0197)),
            TronScheduleSlot(9108, AppI18n.s(R.string.i18n_demo_0190), 4, 10, 11, 1, 16, AppI18n.s(R.string.i18n_demo_0198), AppI18n.s(R.string.i18n_demo_0192), AppI18n.s(R.string.i18n_demo_0205), ScheduleSource.JIAOWU, AppI18n.s(R.string.i18n_demo_0200)),
            TronScheduleSlot(9103, AppI18n.s(R.string.i18n_demo_0173), 5, 3, 4, 1, 16, AppI18n.s(R.string.i18n_demo_0201), AppI18n.s(R.string.i18n_demo_0175), AppI18n.s(R.string.i18n_demo_0196), ScheduleSource.JIAOWU, AppI18n.s(R.string.i18n_demo_0194)),
        )
        // 若今天刚好是排课偏少的日子，补入贴合体验的今日课程，保证首页与课表饱满。
        val todayCount = base.count { it.dayOfWeek == today }
        if (todayCount < 2) {
            base += TronScheduleSlot(9101, AppI18n.s(R.string.i18n_demo_0206), today, 3, 4, 1, 16, AppI18n.s(R.string.i18n_demo_0201), AppI18n.s(R.string.i18n_demo_0170), AppI18n.s(R.string.i18n_demo_0207), ScheduleSource.JIAOWU, AppI18n.s(R.string.i18n_demo_0194))
            base += TronScheduleSlot(9103, AppI18n.s(R.string.i18n_demo_0208), today, 6, 7, 1, 16, AppI18n.s(R.string.i18n_demo_0195), AppI18n.s(R.string.i18n_demo_0175), AppI18n.s(R.string.i18n_demo_0209), ScheduleSource.JIAOWU, AppI18n.s(R.string.i18n_demo_0197))
        }
        // 确保「今天」一定包含一节晚课（第10-11节 18:30-20:05），便于随时展示晚课与过渡动画。
        if (base.none { it.dayOfWeek == today && it.periodStart >= 10 }) {
            base += TronScheduleSlot(9108, AppI18n.s(R.string.i18n_demo_0190), today, 10, 11, 1, 16, AppI18n.s(R.string.i18n_demo_0198), AppI18n.s(R.string.i18n_demo_0192), AppI18n.s(R.string.i18n_demo_0205), ScheduleSource.JIAOWU, AppI18n.s(R.string.i18n_demo_0200))
        }
        return base.sortedWith(compareBy({ it.dayOfWeek }, { it.periodStart }))
    }

    fun tronSchedule(): TronSchedule = TronSchedule(
        slots = scheduleSlots(),
        currentWeek = CountValue.Known(DEMO_CURRENT_WEEK),
        unparsed = emptyList(),
    )

    fun jwTimetable(): JwTimetableResult = JwTimetableResult(
        slots = scheduleSlots(),
        unparsed = emptyList(),
        strategy = AppI18n.s(R.string.i18n_demo_0210),
        rawLength = 2048,
        termLabel = DEMO_TERM_LABEL,
    )

    fun initialRollcalls(): List<TronRollcall> {
        val now = LocalDateTime.now(zone)
        return listOf(
            TronRollcall(
                id = 5001,
                courseId = 9103,
                title = AppI18n.s(R.string.i18n_demo_0211),
                source = "self_registration",
                status = "in_progress",
                expired = false,
                rollcallTime = now.minusMinutes(3).format(dateTimeFormatter),
                endTime = now.plusMinutes(12).format(dateTimeFormatter),
                numberCode = "",
                myStatus = "absent",
            ),
            TronRollcall(
                id = 5002,
                courseId = 9101,
                title = AppI18n.s(R.string.i18n_demo_0212),
                source = "qr",
                status = "finished",
                expired = true,
                rollcallTime = now.minusDays(1).format(dateTimeFormatter),
                endTime = now.minusDays(1).plusMinutes(10).format(dateTimeFormatter),
                numberCode = "",
                myStatus = "on_call",
            ),
            TronRollcall(
                id = 5003,
                courseId = 9102,
                title = AppI18n.s(R.string.i18n_demo_0213),
                source = "number",
                status = "finished",
                expired = true,
                rollcallTime = now.minusDays(3).format(dateTimeFormatter),
                endTime = now.minusDays(3).plusMinutes(8).format(dateTimeFormatter),
                numberCode = "2501",
                myStatus = "on_call",
            ),
        )
    }

    fun tronTodos(): List<TronTodo> {
        val d1 = futureMillis(1, 23, 59)
        val d2 = futureMillis(3, 22, 0)
        val d3 = futureMillis(5, 23, 59)
        return listOf(
            TronTodo(
                id = 7001,
                title = AppI18n.s(R.string.i18n_demo_0150),
                courseName = AppI18n.s(R.string.i18n_demo_0149),
                courseId = 9101,
                courseCode = "SE20104",
                type = "homework",
                endTimeMillis = d1,
                timeText = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(d1), zone).format(dotDateTimeFormatter),
                locked = false,
            ),
            TronTodo(
                id = 7002,
                title = AppI18n.s(R.string.i18n_demo_0214),
                courseName = AppI18n.s(R.string.i18n_demo_0173),
                courseId = 9103,
                courseCode = "SE20312",
                type = "homework",
                endTimeMillis = d2,
                timeText = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(d2), zone).format(dotDateTimeFormatter),
                locked = false,
            ),
            TronTodo(
                id = 7003,
                title = AppI18n.s(R.string.i18n_demo_0215),
                courseName = AppI18n.s(R.string.i18n_demo_0158),
                courseId = 9102,
                courseCode = "SE20208",
                type = "homework",
                endTimeMillis = d3,
                timeText = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(d3), zone).format(dotDateTimeFormatter),
                locked = false,
            ),
        )
    }

    fun portalBills(): List<PortalBill> {
        val t1 = LocalDateTime.now(zone).minusHours(4).format(dateTimeFormatter) + ":00"
        val t2 = LocalDateTime.now(zone).minusDays(1).format(dateTimeFormatter) + ":00"
        return listOf(
            PortalBill(
                id = "BILL-2026-8801",
                name = AppI18n.s(R.string.i18n_demo_0216),
                description = AppI18n.s(R.string.i18n_demo_0217),
                ownerId = DEMO_ACCOUNT,
                ownerName = AppI18n.s(R.string.i18n_demo_0155),
                createdAt = t1,
                state = 1,
                handledAt = null,
                detailUrl = null,
            ),
            PortalBill(
                id = "BILL-2026-8742",
                name = AppI18n.s(R.string.i18n_demo_0218),
                description = AppI18n.s(R.string.i18n_demo_0219),
                ownerId = DEMO_ACCOUNT,
                ownerName = AppI18n.s(R.string.i18n_demo_0155),
                createdAt = t2,
                state = 1,
                handledAt = null,
                detailUrl = null,
            ),
        )
    }

    fun todoBoard(): TodoBoard {
        val tronItems = tronTodos().map { t ->
            TodoItem(
                source = TodoSource.TRONCLASS,
                key = t.id.toString(),
                title = t.title,
                subtitle = t.courseName,
                sortTimeMillis = t.endTimeMillis,
                timeText = t.timeText,
                courseId = t.courseId,
                actionable = true,
                hasDeadline = true,
            )
        }
        val portalItems = portalBills().mapIndexed { idx, b ->
            TodoItem(
                source = TodoSource.PORTAL,
                key = b.id,
                title = b.name,
                subtitle = b.description,
                sortTimeMillis = pastMillis((idx + 1) * 5L),
                timeText = b.createdAt.take(16),
                courseId = 0,
                actionable = false,
                hasDeadline = false,
            )
        }
        return TodoBoard(
            groups = listOf(
                TodoGroup(TodoSource.TRONCLASS, tronItems, total = tronItems.size),
                TodoGroup(TodoSource.PORTAL, portalItems, total = portalItems.size),
            ),
        )
    }

    fun tronBulletins(): List<TronBulletin> = listOf(
        TronBulletin(
            id = 301,
            title = AppI18n.s(R.string.i18n_demo_0220),
            content = AppI18n.s(R.string.i18n_demo_0221),
            authorName = AppI18n.s(R.string.i18n_demo_0170),
            createdAt = LocalDateTime.now(zone).minusHours(3).toString(),
            isRead = false,
            courseName = AppI18n.s(R.string.i18n_demo_0149),
        ),
        TronBulletin(
            id = 302,
            title = AppI18n.s(R.string.i18n_demo_0222),
            content = AppI18n.s(R.string.i18n_demo_0223),
            authorName = AppI18n.s(R.string.i18n_demo_0175),
            createdAt = LocalDateTime.now(zone).minusDays(1).toString(),
            isRead = true,
            courseName = AppI18n.s(R.string.i18n_demo_0173),
        ),
    )

    fun notices(): List<Cjh52Notice> = listOf(
        Cjh52Notice(
            id = "n-101",
            title = AppI18n.s(R.string.i18n_demo_0224),
            publisher = AppI18n.s(R.string.i18n_demo_0181),
            detail = AppI18n.s(R.string.i18n_demo_0225),
            createdAt = pastMillis(2),
            publishedAt = pastMillis(2),
            level = AppI18n.s(R.string.i18n_demo_0226),
        ),
        Cjh52Notice(
            id = "n-102",
            title = AppI18n.s(R.string.i18n_demo_0227),
            publisher = AppI18n.s(R.string.i18n_demo_0025),
            detail = AppI18n.s(R.string.i18n_demo_0228),
            createdAt = pastMillis(14),
            publishedAt = pastMillis(14),
            level = AppI18n.s(R.string.i18n_demo_0229),
        ),
        Cjh52Notice(
            id = "n-103",
            title = AppI18n.s(R.string.i18n_demo_0230),
            publisher = AppI18n.s(R.string.i18n_demo_0165),
            detail = AppI18n.s(R.string.i18n_demo_0231),
            createdAt = pastMillis(36),
            publishedAt = pastMillis(36),
            level = AppI18n.s(R.string.i18n_demo_0229),
        ),
    )

    fun lectures(): List<Lecture> = listOf(
        Lecture(
            id = "lec-2026-01",
            title = AppI18n.s(R.string.i18n_demo_0232),
            speaker = AppI18n.s(R.string.i18n_demo_0233),
            speakerJob = AppI18n.s(R.string.i18n_demo_0234),
            unit = AppI18n.s(R.string.i18n_demo_0165),
            category = AppI18n.s(R.string.i18n_demo_0235),
            address = AppI18n.s(R.string.i18n_demo_0236),
            startMillis = futureMillis(2, 18, 30),
            endMillis = futureMillis(2, 20, 30),
            deadlineMillis = futureMillis(2, 12, 0),
            capacity = 200,
            registered = 156,
            standby = 0,
            registering = true,
            signed = null,
        ),
        Lecture(
            id = "lec-2026-02",
            title = AppI18n.s(R.string.i18n_demo_0237),
            speaker = AppI18n.s(R.string.i18n_demo_0238),
            speakerJob = AppI18n.s(R.string.i18n_demo_0239),
            unit = AppI18n.s(R.string.i18n_demo_0240),
            category = AppI18n.s(R.string.i18n_demo_0241),
            address = AppI18n.s(R.string.i18n_demo_0242),
            startMillis = futureMillis(4, 14, 0),
            endMillis = futureMillis(4, 16, 0),
            deadlineMillis = futureMillis(3, 18, 0),
            capacity = 300,
            registered = 248,
            standby = 0,
            registering = true,
            signed = null,
        ),
    )

    fun newsGroups(): List<PortalNewsGroup> = listOf(
        PortalNewsGroup("1", AppI18n.s(R.string.i18n_demo_0243), 101),
        PortalNewsGroup("2", AppI18n.s(R.string.i18n_demo_0244), 102),
    )

    fun newsItems(): List<PortalNewsItem> = listOf(
        PortalNewsItem(
            id = "news-1",
            title = AppI18n.s(R.string.i18n_demo_0245),
            createdDate = LocalDate.now(zone).toString(),
            openUrl = null,
        ),
        PortalNewsItem(
            id = "news-2",
            title = AppI18n.s(R.string.i18n_demo_0246),
            createdDate = LocalDate.now(zone).minusDays(1).toString(),
            openUrl = null,
        ),
        PortalNewsItem(
            id = "news-3",
            title = AppI18n.s(R.string.i18n_demo_0247),
            createdDate = LocalDate.now(zone).minusDays(2).toString(),
            openUrl = null,
        ),
    )

    fun messageGroups(): List<PortalMessageGroup> = listOf(
        PortalMessageGroup(AppI18n.s(R.string.i18n_demo_0248), unread = 2, isRead = false),
        PortalMessageGroup(AppI18n.s(R.string.i18n_demo_0249), unread = 1, isRead = false),
    )

    fun initialMessages(): List<PortalMessageItem> = listOf(
        PortalMessageItem(
            id = "msg-1",
            title = AppI18n.s(R.string.i18n_demo_0250),
            message = AppI18n.s(R.string.i18n_demo_0251),
            isRead = false,
            group = AppI18n.s(R.string.i18n_demo_0248),
            createdDate = LocalDateTime.now(zone).minusHours(1).format(dateTimeFormatter),
            lastUpdateDate = LocalDateTime.now(zone).minusHours(1).format(dateTimeFormatter),
            openUrl = null,
        ),
        PortalMessageItem(
            id = "msg-2",
            title = AppI18n.s(R.string.i18n_demo_0252),
            message = AppI18n.s(R.string.i18n_demo_0253),
            isRead = false,
            group = AppI18n.s(R.string.i18n_demo_0248),
            createdDate = LocalDateTime.now(zone).minusHours(5).format(dateTimeFormatter),
            lastUpdateDate = LocalDateTime.now(zone).minusHours(5).format(dateTimeFormatter),
            openUrl = null,
        ),
        PortalMessageItem(
            id = "msg-3",
            title = AppI18n.s(R.string.i18n_demo_0254),
            message = AppI18n.s(R.string.i18n_demo_0255),
            isRead = false,
            group = AppI18n.s(R.string.i18n_demo_0249),
            createdDate = LocalDateTime.now(zone).minusDays(1).format(dateTimeFormatter),
            lastUpdateDate = LocalDateTime.now(zone).minusDays(1).format(dateTimeFormatter),
            openUrl = null,
        ),
    )

    fun broadcasts(): List<PortalBroadcastItem> = listOf(
        PortalBroadcastItem(
            id = "bc-1",
            title = AppI18n.s(R.string.i18n_demo_0256),
            description = AppI18n.s(R.string.i18n_demo_0257),
            sendTime = LocalDate.now(zone).toString() + " 09:00",
        ),
        PortalBroadcastItem(
            id = "bc-2",
            title = AppI18n.s(R.string.i18n_demo_0258),
            description = AppI18n.s(R.string.i18n_demo_0259),
            sendTime = LocalDate.now(zone).minusDays(2).toString() + " 14:30",
        ),
    )

    fun broadcastDetail(id: String): PortalBroadcastDetail {
        val item = broadcasts().firstOrNull { it.id == id } ?: broadcasts().first()
        return PortalBroadcastDetail(
            item = item,
            content = AppI18n.f(R.string.i18n_demo_0260, item.description),
        )
    }

    fun sztySnapshot(): SztySnapshot = SztySnapshot(
        fitness = listOf(
            SztyFitnessYear(
                year = AppI18n.s(R.string.i18n_demo_0261),
                gradeText = "86.5",
                score = 86.5,
                level = AppI18n.s(R.string.i18n_demo_0262),
                items = listOf(
                    SztyFitnessItem(AppI18n.s(R.string.i18n_demo_0263), AppI18n.s(R.string.i18n_demo_0264), 88.0),
                    SztyFitnessItem(AppI18n.s(R.string.i18n_demo_0265), AppI18n.s(R.string.i18n_demo_0266), 85.0),
                    SztyFitnessItem(AppI18n.s(R.string.i18n_demo_0267), AppI18n.s(R.string.i18n_demo_0268), 86.0),
                    SztyFitnessItem(AppI18n.s(R.string.i18n_demo_0269), AppI18n.s(R.string.i18n_demo_0270), 87.0),
                ),
            ),
        ),
        run = SztyRun(
            runKm = 32.4,
            runTargetKm = 40.0,
            runCount = 22,
            totalKm = 36.8,
            totalCount = 25,
            totalTargetCount = 30,
        ),
        peClass = SztyPeClass(
            classId = 4102,
            name = AppI18n.s(R.string.i18n_demo_0271),
            week = AppI18n.s(R.string.i18n_demo_0272),
            periods = AppI18n.s(R.string.i18n_demo_0273),
            address = AppI18n.s(R.string.i18n_demo_0204),
        ),
        attendance = listOf(
            SztyAttendance(AppI18n.s(R.string.i18n_demo_0274), AppI18n.s(R.string.i18n_demo_0275)),
            SztyAttendance(AppI18n.s(R.string.i18n_demo_0276), AppI18n.s(R.string.i18n_demo_0275)),
            SztyAttendance(AppI18n.s(R.string.i18n_demo_0277), AppI18n.s(R.string.i18n_demo_0275)),
        ),
        attendanceSummary = SztyAttendanceSummary(
            signed = 13,
            late = 0,
            leave = 1,
            absent = 0,
            headStatistics = AppI18n.s(R.string.i18n_demo_0278),
        ),
        notes = emptyList(),
    )

    fun portalCatalog(): PortalCatalog {
        val studyApps = listOf(
            PortalAppEntry(60, AppI18n.s(R.string.i18n_app_0017), "https://cjh52.hzcu.edu.cn/#/course", AppI18n.s(R.string.i18n_demo_0279), AppI18n.s(R.string.i18n_demo_0280)),
            PortalAppEntry(1001, AppI18n.s(R.string.i18n_demo_0281), "https://jwxt.hzcu.edu.cn/", AppI18n.s(R.string.i18n_demo_0279), AppI18n.s(R.string.i18n_demo_0282)),
            PortalAppEntry(1002, AppI18n.s(R.string.i18n_app_0003), "https://courses.hzcu.edu.cn/", AppI18n.s(R.string.i18n_demo_0279), AppI18n.s(R.string.i18n_demo_0283)),
            PortalAppEntry(1003, AppI18n.s(R.string.i18n_demo_0054), "https://classroom.hzcu.edu.cn/", AppI18n.s(R.string.i18n_demo_0279), AppI18n.s(R.string.i18n_demo_0284)),
            PortalAppEntry(1004, AppI18n.s(R.string.i18n_demo_0010), "https://cjh52.hzcu.edu.cn/#/examination", AppI18n.s(R.string.i18n_demo_0279), AppI18n.s(R.string.i18n_demo_0285)),
            PortalAppEntry(1005, AppI18n.s(R.string.i18n_demo_0286), "https://cjh52.hzcu.edu.cn/#/development/home", AppI18n.s(R.string.i18n_demo_0279), AppI18n.s(R.string.i18n_demo_0287)),
        )
        val lifeApps = listOf(
            PortalAppEntry(2001, AppI18n.s(R.string.i18n_data_0117), "https://szty.hzcu.edu.cn/", AppI18n.s(R.string.i18n_demo_0288), AppI18n.s(R.string.i18n_demo_0289)),
            PortalAppEntry(2002, AppI18n.s(R.string.i18n_demo_0027), "https://zhgy.hzcu.edu.cn/", AppI18n.s(R.string.i18n_demo_0288), AppI18n.s(R.string.i18n_demo_0290)),
            PortalAppEntry(2003, AppI18n.s(R.string.i18n_demo_0291), "https://ecard.hzcu.edu.cn/", AppI18n.s(R.string.i18n_demo_0288), AppI18n.s(R.string.i18n_demo_0292)),
            PortalAppEntry(2004, AppI18n.s(R.string.i18n_demo_0293), "https://lib.hzcu.edu.cn/", AppI18n.s(R.string.i18n_demo_0288), AppI18n.s(R.string.i18n_demo_0294)),
            PortalAppEntry(2005, AppI18n.s(R.string.i18n_app_0019), "https://cjh52.hzcu.edu.cn/#/lecture", AppI18n.s(R.string.i18n_demo_0288), AppI18n.s(R.string.i18n_demo_0295)),
            PortalAppEntry(2006, AppI18n.s(R.string.i18n_demo_0040), "https://cjh52.hzcu.edu.cn/#/notice", AppI18n.s(R.string.i18n_demo_0288), AppI18n.s(R.string.i18n_demo_0296)),
        )
        val all = studyApps + lifeApps
        return PortalCatalog(
            groups = listOf(
                PortalAppGroup(1, AppI18n.s(R.string.i18n_demo_0279), studyApps),
                PortalAppGroup(2, AppI18n.s(R.string.i18n_demo_0288), lifeApps),
            ),
            allApps = all,
            skippedEntries = 0,
        )
    }

    fun frequentApps(): List<PortalAppEntry> = portalCatalog().allApps.take(6)

    fun cjh52Courses(): List<Course> = listOf(
        Course(
            id = 9101,
            name = AppI18n.s(R.string.i18n_demo_0149),
            classNo = "(2026-2027-1)-SE20104-01",
            collegeName = AppI18n.s(R.string.i18n_demo_0165),
            teacherName = AppI18n.s(R.string.i18n_demo_0170),
            courseCode = "SE20104",
            nature = AppI18n.s(R.string.i18n_demo_0297),
            slots = listOf(CourseSlot(AppI18n.s(R.string.i18n_demo_0298), "08:00:00", "09:35:00", "1", "16", AppI18n.s(R.string.i18n_demo_0157), AppI18n.s(R.string.i18n_demo_0157), AppI18n.s(R.string.i18n_demo_0299), 3204)),
        ),
        Course(
            id = 9102,
            name = AppI18n.s(R.string.i18n_demo_0158),
            classNo = "(2026-2027-1)-SE20208-01",
            collegeName = AppI18n.s(R.string.i18n_demo_0165),
            teacherName = AppI18n.s(R.string.i18n_demo_0172),
            courseCode = "SE20208",
            nature = AppI18n.s(R.string.i18n_demo_0297),
            slots = listOf(CourseSlot(AppI18n.s(R.string.i18n_demo_0300), "10:05:00", "11:40:00", "1", "16", AppI18n.s(R.string.i18n_demo_0160), AppI18n.s(R.string.i18n_demo_0160), AppI18n.s(R.string.i18n_demo_0299), 6310)),
        ),
        Course(
            id = 9103,
            name = AppI18n.s(R.string.i18n_demo_0173),
            classNo = "(2026-2027-1)-SE20312-01",
            collegeName = AppI18n.s(R.string.i18n_demo_0165),
            teacherName = AppI18n.s(R.string.i18n_demo_0175),
            courseCode = "SE20312",
            nature = AppI18n.s(R.string.i18n_demo_0297),
            slots = listOf(CourseSlot(AppI18n.s(R.string.i18n_demo_0301), "10:05:00", "11:40:00", "1", "16", AppI18n.s(R.string.i18n_demo_0196), AppI18n.s(R.string.i18n_demo_0196), AppI18n.s(R.string.i18n_demo_0299), 4108)),
        ),
    )

    fun clazzInfo(): ClazzInfo = ClazzInfo(
        name = AppI18n.s(R.string.i18n_demo_0167),
        specialty = AppI18n.s(R.string.i18n_demo_0302),
        grade = AppI18n.s(R.string.i18n_demo_0166),
        collegeName = AppI18n.s(R.string.i18n_demo_0165),
        headcount = 36,
        teacherName = AppI18n.s(R.string.i18n_demo_0175),
        counselorName = AppI18n.s(R.string.i18n_demo_0303),
    )

    fun exams(): List<Cjh52Exam> = listOf(
        Cjh52Exam(buildJsonObject {
            put("id", "ex-1")
            put("name", AppI18n.s(R.string.i18n_demo_0304))
            put("time", AppI18n.s(R.string.i18n_demo_0156))
            put("place", AppI18n.s(R.string.i18n_demo_0305))
        }),
        Cjh52Exam(buildJsonObject {
            put("id", "ex-2")
            put("name", AppI18n.s(R.string.i18n_demo_0306))
            put("time", AppI18n.s(R.string.i18n_demo_0159))
            put("place", AppI18n.s(R.string.i18n_demo_0307))
        }),
    )

    fun growthSnapshot(): GrowthSnapshot = GrowthSnapshot(
        kqa = Cjh52KqaScore(q = 91.2, gy = 88.5, k = 93.0),
        physique = listOf(Cjh52PhysiqueScore("ph-1", AppI18n.s(R.string.i18n_demo_0308), "2026-2027", 86.5, 86.5)),
        credits = Cjh52CreditProgress(
            totalCredits = 68.5,
            compulsoryCredits = 52.0,
            compulsoryRequirements = 64.0,
            avgScore = 88.4,
            compulsoryCourseNumber = 22,
            compulsoryCourseTotal = 27,
        ),
        activityMonths = listOf(
            Cjh52ActivityMonth("2026", "09", 18, 92.0),
            Cjh52ActivityMonth("2026", "10", 24, 95.0),
            Cjh52ActivityMonth("2026", "11", 21, 90.0),
            Cjh52ActivityMonth("2026", "12", 14, 88.0),
        ),
        completeUpdatedAtMillis = nowMillis(),
    )

    fun homeworksForCourse(courseId: Int): List<ClassHomework> {
        val matching = tronTodos().filter { it.courseId == courseId }
        val base = if (matching.isNotEmpty()) matching else tronTodos().take(1)
        return base.map { todo ->
            ClassHomework(
                homework = TronHomework(
                    id = todo.id,
                    title = todo.title,
                    deadline = todo.timeText,
                    endTime = todo.timeText,
                    closed = false,
                    inProgress = true,
                    homeworkType = AppI18n.s(R.string.i18n_demo_0309),
                    description = AppI18n.s(R.string.i18n_demo_0310),
                    submitTimes = null,
                    scorePercentage = "15%",
                    unlimitedSubmits = true,
                    submitByGroup = false,
                    allowRetract = true,
                ),
                myStatus = TronHomeworkStatus(todo.id, AppI18n.s(R.string.i18n_demo_0311), "absent", null),
            )
        }
    }

    fun homeworkDetail(courseId: Int, homeworkId: Int, courseName: String, title: String): HomeworkDetail {
        val hw = homeworksForCourse(courseId).first().homework
        return HomeworkDetail(
            courseId = courseId,
            courseName = courseName.ifBlank { AppI18n.s(R.string.i18n_demo_0312) },
            title = title.ifBlank { hw.title },
            homework = hw,
            listFailed = false,
            myStatus = TronHomeworkStatus(homeworkId, AppI18n.s(R.string.i18n_demo_0311), "absent", null),
            submissions = emptyList(),
            submissionsKnown = true,
            userId = 20250000,
        )
    }

    fun courseDetailBundle(course: TronCourse): TronCourseDetailBundle = TronCourseDetailBundle(
        course = course,
        detail = TronCourseDetail(
            id = course.id,
            name = course.name,
            courseCode = course.courseCode,
            credit = course.credit,
            department = course.department,
            teachers = course.teachers,
            semesterName = course.semesterName,
            startDate = "2026-09-07",
            outline = listOf(
                TronOutlineField(AppI18n.s(R.string.i18n_demo_0313), AppI18n.f(R.string.i18n_demo_0314, course.name)),
                TronOutlineField(AppI18n.s(R.string.i18n_demo_0315), AppI18n.s(R.string.i18n_demo_0316)),
            ),
        ),
        score = TronScore(
            totalScore = "89.5",
            rawScore = "89.5",
            published = true,
            percentageTotal = 100,
            percentageLeft = 60,
            unpublishedPercentage = "60",
        ),
        rollcallScore = TronRollcallScore(
            times = 14,
            count = 14,
            lastRollcallTime = LocalDate.now(zone).toString() + "T08:05:00Z",
            lastRollcallLocal = LocalDate.now(zone).toString() + " 08:05",
        ),
        attendance = listOf(
            TronAttendance(1, AppI18n.s(R.string.i18n_demo_0317), LocalDate.now(zone).toString() + " 08:05", "qr", "on_call"),
            TronAttendance(2, AppI18n.s(R.string.i18n_demo_0318), LocalDate.now(zone).minusWeeks(1).toString() + " 08:04", "number", "on_call"),
        ),
        homeworks = homeworksForCourse(course.id).map { it.homework },
        bulletins = tronBulletins(),
    )

    fun tronMembers(): List<TronMember> = listOf(
        TronMember(1, 1001, AppI18n.s(R.string.i18n_demo_0175), "T0021", listOf("instructor"), listOf(AppI18n.s(R.string.i18n_demo_0319)), AppI18n.s(R.string.i18n_demo_0165), "", "", false),
        TronMember(2, 1002, AppI18n.s(R.string.i18n_demo_0164), DEMO_ACCOUNT, listOf("student"), listOf(AppI18n.s(R.string.i18n_demo_0320)), AppI18n.s(R.string.i18n_demo_0165), AppI18n.s(R.string.i18n_demo_0166), AppI18n.s(R.string.i18n_demo_0167), false),
        TronMember(3, 1003, AppI18n.s(R.string.i18n_demo_0321), "32501243", listOf("student"), listOf(AppI18n.s(R.string.i18n_demo_0320)), AppI18n.s(R.string.i18n_demo_0165), AppI18n.s(R.string.i18n_demo_0166), AppI18n.s(R.string.i18n_demo_0167), false),
    )

    fun tronResources(): List<TronResource> = listOf(
        TronResource(1, AppI18n.s(R.string.i18n_demo_0322), "document", false, 3_480_000L, "2026-12-01 10:15"),
        TronResource(2, AppI18n.s(R.string.i18n_demo_0323), "file", false, 620_000L, "2026-11-28 16:40"),
    )

    fun zySchedule(): List<ZyScheduleItem> {
        val today = LocalDate.now(zone).toString()
        val secStart = (LocalDate.now(zone).atTime(8, 0).atZone(zone).toEpochSecond()).toString()
        val secEnd = (LocalDate.now(zone).atTime(9, 35).atZone(zone).toEpochSecond()).toString()
        return listOf(
            ZyScheduleItem("zy-1", "9101", AppI18n.s(R.string.i18n_demo_0149), secStart, secEnd, AppI18n.s(R.string.i18n_demo_0157), AppI18n.s(R.string.i18n_demo_0170), "6", AppI18n.s(R.string.i18n_demo_0324), "1", today),
            ZyScheduleItem("zy-2", "9103", AppI18n.s(R.string.i18n_demo_0173), secStart, secEnd, AppI18n.s(R.string.i18n_demo_0196), AppI18n.s(R.string.i18n_demo_0175), "6", AppI18n.s(R.string.i18n_demo_0324), "1", today),
        )
    }

    fun zyLiveInfo(item: ZyScheduleItem): ZyLiveInfo = ZyLiveInfo(
        id = item.id,
        title = item.title,
        thumb = "",
        startAt = item.startAt,
        endAt = item.endAt,
        teacher = item.teacher,
        status = item.status,
    )

    fun stats(): TronMyStats = TronMyStats(
        todoCount = tronTodos().size,
        courseCount = tronCourses().size,
        openRollcallCount = initialRollcalls().count { it.isOpen },
    )

    fun portalTodoCounts(): PortalTodoCounts = PortalTodoCounts(
        pending = portalBills().size,
        applied = 1,
        finished = 6,
    )

    fun kqaUnusedHint(): Cjh52KqaScore = Cjh52GrowthParser.parseKqaScore(null) ?: Cjh52KqaScore(91.2, 88.5, 93.0)
}
