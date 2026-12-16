package com.muyao.wanzaihyperos.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Alarm
import top.yukonga.miuix.kmp.icon.extended.Album
import top.yukonga.miuix.kmp.icon.extended.BankCards
import top.yukonga.miuix.kmp.icon.extended.Contacts
import top.yukonga.miuix.kmp.icon.extended.Create
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.File
import top.yukonga.miuix.kmp.icon.extended.Folder
import top.yukonga.miuix.kmp.icon.extended.GridView
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Layers
import top.yukonga.miuix.kmp.icon.extended.Location
import top.yukonga.miuix.kmp.icon.extended.Lock
import top.yukonga.miuix.kmp.icon.extended.Mic
import top.yukonga.miuix.kmp.icon.extended.Phone
import top.yukonga.miuix.kmp.icon.extended.Promotions
import top.yukonga.miuix.kmp.icon.extended.Scan
import top.yukonga.miuix.kmp.icon.extended.Store
import com.muyao.wanzaihyperos.R

/**
 * ⚠️ **本文件全部是「展示用示例数据」（demo data），不是真实接口数据。**
 *
 * A1 阶段只做 UI 骨架，**不接学校任何接口**（网络层属于 A2/A3）。
 * 这里的数据有两个来源，都不冒充实时数据：
 *
 * 1. **应用目录**：条目 id / 名称 / 域名 取自 Flutter 版逆向文档
 *    `docs/FEATURE_MAP.md`（2026-10-08 门户实测），属历史快照；
 *    **分组是我们按后端子系统整理的展示用分组，不是门户服务端下发的分组名**。
 * 2. **新闻 / 消息 / 待办计数**：纯构造的示例，**不代表学校当前内容**。
 *
 * 界面必须在显眼处标注这些数据是展示用（见 `DemoBanner`），
 * 服务端真实数据接进来后（A2/A3）整体替换本文件的实现，函数签名保持不变。
 */

/** 应用落在哪个后端子系统。分组展示与将来的登录态共用策略都按它区分。 */
enum class PortalSystem(val defaultTint: Color) {
    /** 一站式学工平台（最大子系统，单一 SPA、路径路由）。 */
    CJH52(Color(0xFF108EE9)),

    /** 传统 JSP 审批表单（名字叫 dingding，实为学校自建页面）。 */
    JSP(Color(0xFF6B7A99)),

    /** 各自独立域名的系统（一卡通 / 图书馆 / 公寓 …）。 */
    STANDALONE(Color(0xFF12A594)),

    /** 地址是字面内网 IP，校外必然打不开 —— 界面要优雅降级，不能崩。 */
    CAMPUS_ONLY(Color(0xFF8A6FD1)),
    ;

    val label: String
        get() = when (this) {
            CJH52 -> AppI18n.s(R.string.i18n_demo_0001)
            JSP -> AppI18n.s(R.string.i18n_demo_0002)
            STANDALONE -> AppI18n.s(R.string.i18n_demo_0003)
            CAMPUS_ONLY -> AppI18n.s(R.string.i18n_demo_0004)
        }
}

/**
 * 一条应用入口。
 *
 * @param id 门户下发的应用 id（来自 FEATURE_MAP 历史实测）。
 * @param name 应用名（门户下发的就是「学在城院」这种口语名，不美化）。
 * @param url 应用地址原样保留（将来要拼 tempcode，A3 才做）。
 * @param icon 本地推断的图标 —— **不下载门户的 `app_img`**：
 *   87 张外链图 = 87 次请求，直接踩 QPS≤1 红线（见 docs/FEATURE_MAP.md §四.4）。
 * @param tint 图标底色。门户给了 `app_color` 就用，缺省按子系统给一个。
 */
data class PortalApp(
    val id: Int,
    val name: String,
    val url: String,
    val system: PortalSystem,
    val subtitle: String? = null,
    val icon: ImageVector = MiuixIcons.GridView,
    val tint: Color? = null,
) {
    val effectiveTint: Color get() = tint ?: system.defaultTint

    /** 这条入口是不是「字面内网地址」—— 只有这种才必然校外打不开。 */
    val needsCampusNetwork: Boolean get() = system == PortalSystem.CAMPUS_ONLY
}

/** 应用页的一个分组。 */
data class AppGroup(val title: String, val apps: List<PortalApp>)

/** 新闻条目（展示用）。 */
data class DemoNews(
    val id: Int,
    val title: String,
    val group: String,
    val publishedAt: String,
)

/** 消息条目（展示用）。[unread] 决定是否画未读点。 */
data class DemoMessage(
    val id: String,
    val title: String,
    val summary: String,
    val group: String,
    val updatedAt: String,
    val unread: Boolean,
)

/** 消息分组 + 它的未读数（展示用）。 */
data class DemoMessageGroup(val name: String, val unread: Int)

/** 待办三计数。真实取不到时界面显示「—」而**不是 0**（见 [DemoCatalog.todoExplanation]）。 */
data class TodoCount(
    val pending: Int,
    val applied: Int,
    val finished: Int,
)

/** 图标推断：按应用名关键词命中。命中不了退回网格图标 —— **不猜**，也不加占位框。 */
internal fun iconFor(name: String): ImageVector {
    val rules: List<Pair<List<String>, ImageVector>> = listOf(
        listOf("课程", "课表", "教室", "课堂", "班级", "学习", "教学", "实验室", "双创") to MiuixIcons.GridView,
        listOf("考试", "成绩", "综测", "素质", "鉴定", "测评", "问卷", "成长", "发展") to MiuixIcons.File,
        listOf("图书馆", "借阅", "座位", "自习", "考研") to MiuixIcons.Album,
        listOf("一卡通", "缴费", "报销", "贷款", "账单", "水费") to MiuixIcons.BankCards,
        listOf("公寓", "宿舍", "寝室", "住宿", "后勤", "慧生活") to MiuixIcons.Home,
        listOf("心理") to MiuixIcons.Favorites,
        listOf("讲座", "宣传", "新闻", "通知", "公告", "广播") to MiuixIcons.Mic,
        listOf("活动", "二课堂", "劳动", "社团", "迎新") to MiuixIcons.Promotions,
        listOf("报修", "随手拍", "维修") to MiuixIcons.Create,
        listOf("请假", "离校", "准假", "手续", "申请", "审批", "办理", "证明") to MiuixIcons.Edit,
        listOf("电话", "联系") to MiuixIcons.Phone,
        listOf("公交", "班车", "停车", "车辆", "场馆", "功能房", "预约", "借用") to MiuixIcons.Alarm,
        listOf("就业", "招聘", "生涯", "规划", "实习") to MiuixIcons.Store,
        listOf("失物", "招领", "教材", "档案") to MiuixIcons.Folder,
        listOf("安全", "预警", "密码") to MiuixIcons.Lock,
        listOf("一码通", "二维码", "扫码") to MiuixIcons.Scan,
        listOf("信息", "个人", "服务大厅", "一站式") to MiuixIcons.Layers,
        listOf("课程") to MiuixIcons.Contacts,
    )
    for ((keywords, icon) in rules) {
        for (keyword in keywords) if (name.contains(keyword)) return icon
    }
    return MiuixIcons.GridView
}

// --- 构造辅助（把 URL 前缀/子系统/图标收在一处，条目本身只写 id+名字+路径）-----------

private fun demoIconForId(id: Int, fallbackName: String): ImageVector = when (id) {
    211, 106, 185, 183, 209, 259, 105 -> MiuixIcons.File
    264, 116 -> MiuixIcons.Album
    55, 258, 214, 240 -> MiuixIcons.BankCards
    160, 316, 274, 250, 87, 138, 151, 141 -> MiuixIcons.Home
    265 -> MiuixIcons.Favorites
    188, 54, 272, 100 -> MiuixIcons.Mic
    267, 51, 130, 271, 266 -> MiuixIcons.Promotions
    128 -> MiuixIcons.Create
    90, 88, 122, 61, 139, 66, 330, 248, 273, 169 -> MiuixIcons.Edit
    56 -> MiuixIcons.Phone
    333, 253, 72, 335, 172 -> MiuixIcons.Alarm
    224, 162, 280 -> MiuixIcons.Store
    315, 328, 92 -> MiuixIcons.Lock
    261 -> MiuixIcons.Scan
    191, 332 -> MiuixIcons.Layers
    else -> iconFor(fallbackName)
}

private fun cjh(id: Int, name: String, path: String, subtitle: String? = null, tint: Color? = null) =
    PortalApp(id, name, "https://cjh52.hzcu.edu.cn$path", PortalSystem.CJH52, subtitle, demoIconForId(id, name), tint)

private fun jsp(id: Int, name: String, path: String, subtitle: String? = null) =
    PortalApp(id, name, "https://dingding.hzcu.edu.cn$path", PortalSystem.JSP, subtitle, demoIconForId(id, name))

private fun solo(id: Int, name: String, url: String, subtitle: String? = null, tint: Color? = null) =
    PortalApp(id, name, url, PortalSystem.STANDALONE, subtitle, demoIconForId(id, name), tint)

private fun campus(id: Int, name: String, url: String) =
    PortalApp(id, name, url, PortalSystem.CAMPUS_ONLY, AppI18n.s(R.string.i18n_demo_0005), demoIconForId(id, name))

/**
 * 展示用目录。
 *
 * 分组是「按后端子系统整理的展示用分组」，**不是门户服务端的分组名**；
 * 条目本身来自 FEATURE_MAP 历史实测清单。
 */
object DemoCatalog {

    // ---- 分组 1：学工与课程（cjh52 高频项）------------------------------------------
    private val study: List<PortalApp>
        get() = listOf(
        cjh(60, AppI18n.s(R.string.i18n_app_0017), "/course/student", AppI18n.s(R.string.i18n_demo_0006)),
        cjh(153, AppI18n.s(R.string.i18n_demo_0007), "/course/search", AppI18n.s(R.string.i18n_demo_0008)),
        cjh(211, AppI18n.s(R.string.i18n_demo_0009), "/examination", AppI18n.s(R.string.i18n_demo_0010)),
        cjh(104, AppI18n.s(R.string.i18n_demo_0011), "/clazz/student"),
        cjh(106, AppI18n.s(R.string.i18n_demo_0012), "/development/home", AppI18n.s(R.string.i18n_demo_0013)),
        cjh(185, AppI18n.s(R.string.i18n_demo_0014), "/studyguide"),
        cjh(191, AppI18n.s(R.string.i18n_demo_0015), "/userInfo"),
        cjh(224, AppI18n.s(R.string.i18n_demo_0016), "/careerPlan/student/entrance", AppI18n.s(R.string.i18n_demo_0017)),
        cjh(264, AppI18n.s(R.string.i18n_demo_0018), "/studyRoom", AppI18n.s(R.string.i18n_demo_0019)),
        cjh(267, AppI18n.s(R.string.i18n_demo_0020), "/laborManage/stu"),
        cjh(333, AppI18n.s(R.string.i18n_demo_0021), "/functionRoomReservation", AppI18n.s(R.string.i18n_demo_0022)),
    )

    // ---- 分组 2：生活服务 ------------------------------------------------------------
    private val life: List<PortalApp>
        get() = listOf(
        solo(55, AppI18n.s(R.string.i18n_demo_0023), "http://etcard.hzcu.edu.cn:8088/easytong_app/LoginH5DK?jumpMode=homeIndex", AppI18n.s(R.string.i18n_demo_0024), Color(0xFFF5A623)),
        solo(116, AppI18n.s(R.string.i18n_demo_0025), "https://libres.hzcu.edu.cn/zucc/mylibrary", AppI18n.s(R.string.i18n_demo_0026), Color(0xFF7B61FF)),
        solo(160, AppI18n.s(R.string.i18n_demo_0027), "http://zhgy.hzcu.edu.cn/mob/zuccding/auth", AppI18n.s(R.string.i18n_demo_0028), Color(0xFF0491FF)),
        solo(316, AppI18n.s(R.string.i18n_demo_0029), "https://zhhq.hzcu.edu.cn/saas_wap/"),
        solo(274, AppI18n.s(R.string.i18n_demo_0030), "https://buyersh.hzcu.edu.cn/pages/org/door"),
        solo(253, AppI18n.s(R.string.i18n_demo_0031), "https://safety.hzcu.edu.cn:8087/h5/"),
        solo(265, AppI18n.s(R.string.i18n_demo_0032), "https://xlzxsd.hzcu.edu.cn/", AppI18n.s(R.string.i18n_demo_0033), Color(0xFFE06AA8)),
        solo(261, AppI18n.s(R.string.i18n_demo_0034), "http://iapp.hzcu.edu.cn/qr-code", AppI18n.s(R.string.i18n_demo_0035), Color(0xFF00B2A9)),
        cjh(128, AppI18n.s(R.string.i18n_demo_0036), "/repair/repairList", AppI18n.s(R.string.i18n_demo_0037)),
        cjh(183, AppI18n.s(R.string.i18n_demo_0038), "/questionnaire"),
        cjh(233, AppI18n.s(R.string.i18n_demo_0039), "/instructorSatisfactionSurvey"),
    )

    // ---- 分组 3：消息与通知 ----------------------------------------------------------
    private val notice: List<PortalApp>
        get() = listOf(
        cjh(188, AppI18n.s(R.string.i18n_demo_0040), "/notice"),
        cjh(315, AppI18n.s(R.string.i18n_demo_0041), "/myWarnInfo", AppI18n.s(R.string.i18n_demo_0042)),
        cjh(48, AppI18n.s(R.string.i18n_demo_0043), "/suggestion"),
        cjh(328, AppI18n.s(R.string.i18n_demo_0044), "/oneStopCommunity/studentSafetyEducation"),
        solo(114, AppI18n.s(R.string.i18n_demo_0045), "https://myd.hzcu.edu.cn"),
        solo(262, AppI18n.s(R.string.i18n_demo_0046), "https://freshman.hzcu.edu.cn"),
    )

    // ---- 分组 4：活动与讲座 ----------------------------------------------------------
    private val activity: List<PortalApp>
        get() = listOf(
        cjh(51, AppI18n.s(R.string.i18n_demo_0047), "/activity/activityList", AppI18n.s(R.string.i18n_demo_0048), Color(0xFFFF6B6B)),
        cjh(54, AppI18n.s(R.string.i18n_app_0019), "/lecture/lectureList", AppI18n.s(R.string.i18n_demo_0049), Color(0xFF00A3C4)),
        cjh(130, AppI18n.s(R.string.i18n_demo_0050), "/labour/labourList"),
        cjh(250, AppI18n.s(R.string.i18n_demo_0051), "/studentAffair/application"),
        solo(195, AppI18n.s(R.string.i18n_demo_0052), "https://ggkt.hzcu.edu.cn/", AppI18n.s(R.string.i18n_demo_0053)),
        solo(157, AppI18n.s(R.string.i18n_demo_0054), "https://livemobileapp.hzcu.edu.cn/#/", AppI18n.s(R.string.i18n_demo_0055)),
    )

    // ---- 分组 5：办事审批（JSP）-----------------------------------------------------
    private val approval: List<PortalApp>
        get() = listOf(
        jsp(49, AppI18n.s(R.string.i18n_demo_0056), "/default/dingding/leaveSchool/leave_school_apply_dingding.jsp"),
        jsp(90, AppI18n.s(R.string.i18n_demo_0057), "/default/dingding/leaveSchool/leave_school_apply_dingding.jsp"),
        jsp(88, AppI18n.s(R.string.i18n_demo_0058), "/default/dingding/unstudent_leave/unstudent_apply_dingding.jsp"),
        jsp(122, AppI18n.s(R.string.i18n_demo_0059), "/default/dingding/difficulty_pay_delay/apply_dingding.jsp"),
        jsp(87, AppI18n.s(R.string.i18n_demo_0060), "/default/dingding/out_school_live/out_school_live_apply_dingding.jsp"),
        jsp(138, AppI18n.s(R.string.i18n_demo_0061), "/default/dingding/big_electric/apply_dingding.jsp"),
        jsp(151, AppI18n.s(R.string.i18n_demo_0062), "/default/dingding/studentCultureRoom/student_culture_room_apply_dingding"),
        jsp(141, AppI18n.s(R.string.i18n_demo_0063), "/default/dingding/studentDefectFree/student_defect_free_apply_dingding.jsp"),
        jsp(142, AppI18n.s(R.string.i18n_demo_0064), "/default/dingding/studentStudy/student_studing_apply_dingding.jsp"),
        jsp(61, AppI18n.s(R.string.i18n_demo_0065), "/default/dingding/BKstudentleave/studentleave_apply_dingding.jsp"),
        jsp(139, AppI18n.s(R.string.i18n_demo_0066), "/default/dingding/heart_messenger/apply_dingding.jsp"),
        jsp(66, AppI18n.s(R.string.i18n_demo_0067), "/default/dingding/sport_hall/sport_hall_apply_dingding.jsp"),
        jsp(72, AppI18n.s(R.string.i18n_demo_0068), "/default/dingding/bus_reservation/bus_reservation_list.jsp"),
        jsp(272, AppI18n.s(R.string.i18n_demo_0069), "/default/dingding/public_window/public_window_apply_dingding.jsp"),
        jsp(100, AppI18n.s(R.string.i18n_demo_0070), "/default/dingding/public_window/public_window_apply_dingding.jsp"),
        jsp(92, AppI18n.s(R.string.i18n_demo_0071), "/default/dingding/BbEmail/BbEmail_apply_dingding.jsp"),
        jsp(297, AppI18n.s(R.string.i18n_demo_0072), "/default/dingding/supperCenterIndex.jsp"),
        jsp(56, AppI18n.s(R.string.i18n_demo_0073), "/default/dingding/phoneList.jsp"),
    )

    // ---- 分组 6：就业与成长 ----------------------------------------------------------
    private val career: List<PortalApp>
        get() = listOf(
        solo(162, AppI18n.s(R.string.i18n_demo_0074), "https://career.hzcu.edu.cn/"),
        cjh(280, AppI18n.s(R.string.i18n_demo_0075), "/highQualityEmployment/stuHome"),
        cjh(330, AppI18n.s(R.string.i18n_demo_0076), "/outstandingGraduate"),
        cjh(204, AppI18n.s(R.string.i18n_demo_0077), "/workstudy/student/recruit"),
        cjh(227, AppI18n.s(R.string.i18n_demo_0078), "/innovationForZUCC"),
        cjh(209, AppI18n.s(R.string.i18n_demo_0079), "/comprehensiveEvaluation"),
        cjh(259, AppI18n.s(R.string.i18n_demo_0080), "/comprehensiveEvaluation/appraisal"),
        cjh(105, AppI18n.s(R.string.i18n_demo_0081), "/collect/list", null, Color(0xFFE8A317)),
        cjh(155, AppI18n.s(R.string.i18n_demo_0082), "/studentCadre/StudentPostList"),
        cjh(230, AppI18n.s(R.string.i18n_demo_0083), "/characteristicClass"),
        cjh(258, AppI18n.s(R.string.i18n_demo_0084), "/stuLoanReceipt"),
        cjh(335, AppI18n.s(R.string.i18n_demo_0085), "/phd-consult/student/bookList"),
        cjh(332, AppI18n.s(R.string.i18n_demo_0086), "/oneStopCommunity/home"),
        solo(300, AppI18n.s(R.string.i18n_demo_0087), "https://ca.hzcu.edu.cn/cas/login?service=https://scsystem.hzcu.edu.cn:83/auth/private-auth-login"),
        solo(214, AppI18n.s(R.string.i18n_demo_0088), "https://ijw.hzcu.edu.cn/sso/ddszLogin?url=jcjsgl%2FjcjfMobile"),
        solo(248, AppI18n.s(R.string.i18n_demo_0089), "https://report.hzcu.edu.cn/pluto/index4.jsp"),
        solo(273, AppI18n.s(R.string.i18n_demo_0090), "https://report.hzcu.edu.cn/pluto/index4.jsp"),
        solo(240, AppI18n.s(R.string.i18n_demo_0091), "https://hzcubuy.icaifang.cn/mobile/hzcuddpage"),
        solo(172, AppI18n.s(R.string.i18n_demo_0092), "https://eoa.hzcu.edu.cn:9000/wui/cas-entrance.jsp"),
        jsp(169, AppI18n.s(R.string.i18n_demo_0093), "/default/dingding/phoneList.jsp", AppI18n.s(R.string.i18n_demo_0094)),
    )

    // ---- 分组 7：仅校园网内可开 ------------------------------------------------------
    private val campusOnly: List<PortalApp>
        get() = listOf(
        campus(271, AppI18n.s(R.string.i18n_demo_0095), "https://sjfx-hzcu-edu-cn-s.webvpn1.hzcu.edu.cn:8118/goto/88867d22c3a2821f7fe1d879a07a5e70"),
        campus(266, AppI18n.s(R.string.i18n_demo_0096), "https://sjfx-hzcu-edu-cn-s.webvpn1.hzcu.edu.cn:8118/goto/192d7e2e"),
        campus(174, AppI18n.s(R.string.i18n_demo_0097), "https://lab-hzcu-edu-cn.webvpn1.hzcu.edu.cn:8118/admin/caslogin?loginType=mobile"),
        campus(317, AppI18n.s(R.string.i18n_demo_0098), "http://10.61.132.121/thirdlogin.html#/index?typeCode=22"),
        solo(156, AppI18n.s(R.string.i18n_app_0003), "https://mobile.hzcu.edu.cn/", AppI18n.s(R.string.i18n_demo_0099)),
    )

    /** 7 个展示用分组。 */
    val groups: List<AppGroup>
        get() = listOf(
            AppGroup(AppI18n.s(R.string.i18n_demo_0100), study),
            AppGroup(AppI18n.s(R.string.i18n_demo_0101), life),
            AppGroup(AppI18n.s(R.string.i18n_demo_0102), notice),
            AppGroup(AppI18n.s(R.string.i18n_demo_0103), activity),
            AppGroup(AppI18n.s(R.string.i18n_demo_0002), approval),
            AppGroup(AppI18n.s(R.string.i18n_demo_0104), career),
            AppGroup(AppI18n.s(R.string.i18n_demo_0105), campusOnly),
        )

    /** 全部条目（分组内可能有重复 id，这里按 id 去重，与门户「跨分组有重复」的实测一致）。 */
    val all: List<PortalApp>
        get() = groups.flatMap { it.apps }.distinctBy { it.id }

    /** 首页宫格：门户首页是「常用 14 个 + 更多」。 */
    val frequent: List<PortalApp>
        get() {
            val catalog = all
            return listOf(
                catalog.first { it.id == 156 }, // 学在城院
                catalog.first { it.id == 60 },  // 我的课程
                catalog.first { it.id == 153 }, // 查课表
                catalog.first { it.id == 211 }, // 我的考试
                catalog.first { it.id == 55 },  // 一卡通
                catalog.first { it.id == 116 }, // 图书馆
                catalog.first { it.id == 261 }, // 一码通
                catalog.first { it.id == 106 }, // 我的成长
                catalog.first { it.id == 188 }, // 日常通知
                catalog.first { it.id == 51 },  // 爱活动
                catalog.first { it.id == 54 },  // 爱讲座
                catalog.first { it.id == 49 },  // 学生课程请假
                catalog.first { it.id == 105 }, // 素质申报
                catalog.first { it.id == 160 }, // 智慧公寓
            )
        }

    /** 新闻分组名 —— 这 5 个是门户 `listnewsgroup` 的实测分组名。 */
    val newsGroups: List<String>
        get() = listOf(AppI18n.s(R.string.i18n_demo_0106), AppI18n.s(R.string.i18n_demo_0107), AppI18n.s(R.string.i18n_demo_0108), AppI18n.s(R.string.i18n_demo_0109), AppI18n.s(R.string.i18n_demo_0110))

    /** 展示用新闻条目（构造，不代表学校当前内容）。 */
    val news: List<DemoNews>
        get() = listOf(
        DemoNews(1, AppI18n.s(R.string.i18n_demo_0111), AppI18n.s(R.string.i18n_demo_0106), "10-10 09:20"),
        DemoNews(2, AppI18n.s(R.string.i18n_demo_0112), AppI18n.s(R.string.i18n_demo_0106), "10-09 16:45"),
        DemoNews(3, AppI18n.s(R.string.i18n_demo_0113), AppI18n.s(R.string.i18n_demo_0108), "10-08 14:10"),
        DemoNews(4, AppI18n.s(R.string.i18n_demo_0114), AppI18n.s(R.string.i18n_demo_0107), "10-08 10:02"),
        DemoNews(5, AppI18n.s(R.string.i18n_demo_0115), AppI18n.s(R.string.i18n_demo_0109), "10-07 17:30"),
        DemoNews(6, AppI18n.s(R.string.i18n_demo_0116), AppI18n.s(R.string.i18n_demo_0110), "10-07 11:05"),
    )

    /** 展示用消息分组 + 未读数（构造）。 */
    val messageGroups: List<DemoMessageGroup>
        get() = listOf(
        DemoMessageGroup(AppI18n.s(R.string.i18n_demo_0117), 2),
        DemoMessageGroup(AppI18n.s(R.string.i18n_demo_0002), 1),
        DemoMessageGroup(AppI18n.s(R.string.i18n_demo_0118), 3),
        DemoMessageGroup(AppI18n.s(R.string.i18n_demo_0119), 0),
        DemoMessageGroup(AppI18n.s(R.string.i18n_demo_0042), 1),
        DemoMessageGroup(AppI18n.s(R.string.i18n_demo_0025), 0),
        DemoMessageGroup(AppI18n.s(R.string.i18n_demo_0023), 0),
        DemoMessageGroup(AppI18n.s(R.string.i18n_demo_0120), 0),
        DemoMessageGroup(AppI18n.s(R.string.i18n_demo_0121), 0),
    )

    /** 展示用消息条目（构造）。 */
    val messages: List<DemoMessage>
        get() = listOf(
        DemoMessage("m1", AppI18n.s(R.string.i18n_demo_0122), AppI18n.s(R.string.i18n_demo_0123), AppI18n.s(R.string.i18n_demo_0117), "10-10 09:25", true),
        DemoMessage("m2", AppI18n.s(R.string.i18n_demo_0124), AppI18n.s(R.string.i18n_demo_0125), AppI18n.s(R.string.i18n_demo_0002), "10-10 08:40", true),
        DemoMessage("m3", AppI18n.s(R.string.i18n_demo_0126), AppI18n.s(R.string.i18n_demo_0127), AppI18n.s(R.string.i18n_demo_0118), "10-09 19:10", true),
        DemoMessage("m4", AppI18n.s(R.string.i18n_demo_0128), AppI18n.s(R.string.i18n_demo_0129), AppI18n.s(R.string.i18n_demo_0119), "10-09 15:00", false),
        DemoMessage("m5", AppI18n.s(R.string.i18n_demo_0130), AppI18n.s(R.string.i18n_demo_0131), AppI18n.s(R.string.i18n_demo_0042), "10-09 10:30", true),
        DemoMessage("m6", AppI18n.s(R.string.i18n_demo_0132), AppI18n.s(R.string.i18n_demo_0133), AppI18n.s(R.string.i18n_demo_0025), "10-08 20:15", false),
        DemoMessage("m7", AppI18n.s(R.string.i18n_demo_0134), AppI18n.s(R.string.i18n_demo_0135), AppI18n.s(R.string.i18n_demo_0023), "10-08 12:36", false),
        DemoMessage("m8", AppI18n.s(R.string.i18n_demo_0136), AppI18n.s(R.string.i18n_demo_0137), AppI18n.s(R.string.i18n_demo_0120), "10-07 18:00", false),
        DemoMessage("m9", AppI18n.s(R.string.i18n_demo_0138), AppI18n.s(R.string.i18n_demo_0139), AppI18n.s(R.string.i18n_demo_0117), "10-07 07:30", true),
        DemoMessage("m10", AppI18n.s(R.string.i18n_demo_0140), AppI18n.s(R.string.i18n_demo_0141), AppI18n.s(R.string.i18n_demo_0118), "10-06 16:20", true),
        DemoMessage("m11", AppI18n.s(R.string.i18n_demo_0142), AppI18n.s(R.string.i18n_demo_0143), AppI18n.s(R.string.i18n_demo_0118), "10-06 09:05", true),
        DemoMessage("m12", AppI18n.s(R.string.i18n_demo_0144), AppI18n.s(R.string.i18n_demo_0145), AppI18n.s(R.string.i18n_demo_0117), "10-05 14:00", false),
    )

    /** 待办三计数（展示用构造值）。真实取不到时界面显示「—」。 */
    val todoCount = TodoCount(pending = 1, applied = 1, finished = 1)

    /** 待办卡片底部说明。措辞必须说清「这个数字从哪来、有多新」。 */
    val todoExplanation: String
        get() = AppI18n.s(R.string.i18n_demo_0146)

    /** 未读数展示值与新鲜度文案。真实未读数有 15 分钟硬下限，所以「多久前取的」是必要信息。 */
    val unreadTotal: Int
        get() = messageGroups.sumOf { it.unread }

    /** 数据新鲜度文案（展示用，模拟「数据过期」状态）。 */
    val freshnessLabel: String
        get() = AppI18n.s(R.string.i18n_demo_0147)

    /** 展示用搜索：按名字/副标题过滤。 */
    fun search(query: String): List<PortalApp> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return all.filter { it.name.contains(q, ignoreCase = true) || (it.subtitle?.contains(q, ignoreCase = true) == true) }
    }
}
