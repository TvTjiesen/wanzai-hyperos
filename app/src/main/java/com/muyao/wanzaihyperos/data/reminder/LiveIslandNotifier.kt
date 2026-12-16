package com.muyao.wanzaihyperos.data.reminder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import com.muyao.wanzaihyperos.MainActivity
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.UiPrefs
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Calendar
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * 主流厂商灵动岛 / 实况通知统一适配层（柒合院暖纸 `#F4F0E8` + 青黛 `#2E6B64` 视觉体系）。
 *
 * 覆盖四类通道（按设备能力自动叠加、优雅降级，任何机型不崩溃）：
 * 1. **Android 16 / 17 原生 Live Updates（API 36+）**：
 *    反射安全构建 `Notification.ProgressStyle`（青黛进度段 + 暖沙轨道）+
 *    `setRequestPromotedOngoing(true)` + `setShortCriticalText(...)` + 鲸鱼圆徽标 + 倒计时 Chronometer。
 * 2. **小米 HyperOS 超级岛 / 焦点通知**：
 *    附带 `miui.focus.pic_brand` 鲸鱼圆徽标、`miui.focus.param`（`param_v2` + `progressInfo` + `param_island`）
 *    与明暗双套青黛/墨色令牌；未加白或旧版系统优雅回落至原生实况进度卡。
 * 3. **OPPO ColorOS / 一加 OxygenOS 流体云、vivo OriginOS 原子岛、华为/荣耀实况窗**：
 *    统一提供鲸鱼圆徽标、青黛着重色、进度条、倒计时 Chronometer、自动超时回收与「收起实况」按钮。
 */
enum class OemIslandPlatform {
    HYPEROS,
    COLOROS_OXYGENOS,
    ORIGINOS,
    HARMONYOS,
    ANDROID_LIVE_UPDATE,
    STANDARD,
    ;

    val displayName: String
        get() = when (this) {
            HYPEROS -> AppI18n.s(R.string.i18n_data_rem_0008)
            COLOROS_OXYGENOS -> AppI18n.s(R.string.i18n_data_rem_0009)
            ORIGINOS -> AppI18n.s(R.string.i18n_data_rem_0010)
            HARMONYOS -> AppI18n.s(R.string.i18n_data_rem_0011)
            ANDROID_LIVE_UPDATE -> AppI18n.s(R.string.i18n_data_rem_0012)
            STANDARD -> AppI18n.s(R.string.i18n_data_rem_0013)
        }

    val shortLabel: String
        get() = when (this) {
            HYPEROS -> AppI18n.s(R.string.i18n_data_rem_0014)
            COLOROS_OXYGENOS -> AppI18n.s(R.string.i18n_data_rem_0015)
            ORIGINOS -> AppI18n.s(R.string.i18n_data_rem_0016)
            HARMONYOS -> AppI18n.s(R.string.i18n_data_rem_0017)
            ANDROID_LIVE_UPDATE -> AppI18n.s(R.string.i18n_data_rem_0018)
            STANDARD -> AppI18n.s(R.string.i18n_data_rem_0019)
        }
}

data class LiveIslandPayload(
    val chipText: String,
    val title: String,
    val subtitle: String,
    val ticker: String,
    val targetEpochMillis: Long,
    val timeoutMillis: Long,
    val progressPercent: Int,
)

object LiveIslandNotifier {
    const val CHANNEL_ID = "wanzai_live_island"
    const val PREVIEW_NOTIFICATION_ID = 0x575A_1501
    internal const val ACTION_DISMISS = "com.muyao.wanzaihyperos.action.DISMISS_LIVE_ISLAND"
    internal const val EXTRA_NOTIFICATION_ID = "live_island_notification_id"
    internal const val FOCUS_PIC_BRAND_KEY = "miui.focus.pic_brand"

    // 柒合院视觉令牌：青黛主色 + 暖纸底色 + 墨色主字 + 暗色青黛高亮
    internal const val BRAND_TEAL_HEX = "#2E6B64"
    internal const val BRAND_TEAL_END_HEX = "#4D9A90"
    internal const val BRAND_TEAL_DARK_HEX = "#7FD1C6"
    internal const val BRAND_INK_HEX = "#1E2422"
    internal const val BRAND_PAPER_HEX = "#F4F0E8"

    private const val BRAND_TEAL_ARGB = 0xFF2E6B64.toInt()
    private const val BRAND_PAPER_ARGB = 0xFFF4F0E8.toInt()
    private const val DEFAULT_DURATION_MS = 20 * 60 * 1000L
    private const val MIN_TIMEOUT_MS = 2 * 60 * 1000L
    private const val MAX_TIMEOUT_MS = 90 * 60 * 1000L

    @Volatile
    private var cachedBrandBadge: Bitmap? = null

    fun detectPlatform(
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        brand: String = Build.BRAND.orEmpty(),
        sdkInt: Int = Build.VERSION.SDK_INT,
        miuiVersion: String = readSystemProperty("ro.miui.ui.version.name"),
    ): OemIslandPlatform {
        val m = manufacturer.lowercase()
        val b = brand.lowercase()
        return when {
            miuiVersion.isNotBlank() || m.contains("xiaomi") || b.contains("xiaomi") || b.contains("redmi") || b.contains("poco") ->
                OemIslandPlatform.HYPEROS
            m.contains("oppo") || m.contains("oneplus") || m.contains("realme") ||
                b.contains("oppo") || b.contains("oneplus") || b.contains("realme") ->
                OemIslandPlatform.COLOROS_OXYGENOS
            m.contains("vivo") || m.contains("iqoo") || b.contains("vivo") || b.contains("iqoo") ->
                OemIslandPlatform.ORIGINOS
            m.contains("huawei") || m.contains("honor") || b.contains("huawei") || b.contains("honor") ->
                OemIslandPlatform.HARMONYOS
            sdkInt >= 36 -> OemIslandPlatform.ANDROID_LIVE_UPDATE
            else -> OemIslandPlatform.STANDARD
        }
    }

    fun currentPlatformLabel(): String {
        val platform = detectPlatform()
        return if (Build.VERSION.SDK_INT >= 36 && platform != OemIslandPlatform.ANDROID_LIVE_UPDATE) {
            AppI18n.f(R.string.i18n_data_rem_0020, platform.shortLabel)
        } else {
            platform.displayName
        }
    }

    /** 构造脱敏后的灵动岛实况文案与进度百分比；开启隐私模式时不出现任何课名与教室。 */
    fun buildClassPayload(
        name: String,
        start: String,
        period: String,
        room: String,
        targetEpochMillis: Long,
        nowMillis: Long,
        privateMode: Boolean,
        isPreview: Boolean = false,
        leadMinutes: Int = 20,
    ): LiveIslandPayload {
        val remainingMs = (targetEpochMillis - nowMillis).coerceAtLeast(60_000L)
        val timeoutMs = (remainingMs + 10 * 60 * 1000L).coerceIn(MIN_TIMEOUT_MS, MAX_TIMEOUT_MS)
        val totalWindowMs = (leadMinutes.coerceIn(5, 60) * 60 * 1000L).toFloat()
        val elapsedFraction = (1f - (remainingMs.toFloat() / totalWindowMs)).coerceIn(0.12f, 0.94f)
        val progressPercent = (elapsedFraction * 100f).toInt().coerceIn(12, 94)

        val compactRoom = room.replace(" ", "")
        val chip = when {
            privateMode -> if (isPreview) AppI18n.s(R.string.i18n_data_rem_0021) else AppI18n.s(R.string.i18n_data_rem_0001)
            compactRoom.isNotBlank() -> compactRoom.take(6)
            name.isNotBlank() -> name.take(5)
            else -> AppI18n.s(R.string.i18n_data_rem_0001)
        }
        val title = if (privateMode) {
            if (isPreview) AppI18n.s(R.string.i18n_data_rem_0022) else AppI18n.s(R.string.i18n_data_rem_0001)
        } else {
            name.ifBlank { AppI18n.s(R.string.i18n_data_rem_0001) }
        }
        val subtitle = if (privateMode) {
            buildString {
                if (start.isNotBlank()) append(start).append(AppI18n.s(R.string.i18n_data_rem_0023))
                append(if (isPreview) AppI18n.s(R.string.i18n_data_rem_0024) else AppI18n.s(R.string.i18n_data_rem_0025))
            }
        } else {
            buildString {
                if (room.isNotBlank()) append(room)
                if (period.isNotBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append(period)
                }
                if (start.isNotBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append(start).append(AppI18n.s(R.string.i18n_data_rem_0026))
                }
            }.ifBlank { AppI18n.s(R.string.i18n_data_rem_0001) }
        }
        val ticker = if (privateMode) "$title · $chip" else "$title · ${room.ifBlank { start.ifBlank { "即将上课" } }}"
        return LiveIslandPayload(
            chipText = chip,
            title = title,
            subtitle = subtitle,
            ticker = ticker,
            targetEpochMillis = targetEpochMillis,
            timeoutMillis = timeoutMs,
            progressPercent = progressPercent,
        )
    }

    /** 生成小米 HyperOS 超级岛 / 焦点通知 `miui.focus.param`（柒合院暖纸青黛配色 + 鲸鱼圆徽标 + 进度条）。 */
    fun buildHyperOsFocusParam(payload: LiveIslandPayload, isPreview: Boolean = false): String {
        val obj = buildJsonObject {
            put("param_v2", buildJsonObject {
                put("business", if (isPreview) "wanzai_class_preview" else "wanzai_class_reminder")
                put("ticker", payload.ticker)
                put("enableFloat", true)
                put("updatable", true)
                put("islandFirstFloat", true)
                put("timeout", (payload.timeoutMillis / 1000L).coerceAtLeast(60L))
                put("baseInfo", buildJsonObject {
                    put("type", 1)
                    put("title", payload.title)
                    put("content", payload.subtitle)
                    put("subTitle", AppI18n.s(R.string.i18n_data_rem_0022))
                    put("picFunction", FOCUS_PIC_BRAND_KEY)
                    put("colorTitle", BRAND_INK_HEX)
                    put("colorTitleDark", BRAND_PAPER_HEX)
                    put("colorContent", BRAND_TEAL_HEX)
                    put("colorContentDark", BRAND_TEAL_DARK_HEX)
                })
                put("progressInfo", buildJsonObject {
                    put("progress", payload.progressPercent)
                    put("colorProgress", BRAND_TEAL_HEX)
                    put("colorProgressEnd", BRAND_TEAL_END_HEX)
                    put("isCCW", false)
                })
                put("param_island", buildJsonObject {
                    put("islandProperty", 1)
                    put("bigIslandArea", buildJsonObject {
                        put("imageTextInfoLeft", buildJsonObject {
                            put("type", 1)
                            put("picInfo", buildJsonObject {
                                put("type", 1)
                                put("pic", FOCUS_PIC_BRAND_KEY)
                            })
                            put("textInfo", buildJsonObject {
                                put("title", payload.title)
                                put("content", payload.chipText)
                            })
                        })
                        put("sameWidthDigitInfo", buildJsonObject {
                            put("timerInfo", buildJsonObject {
                                put("timerType", -1)
                                put("timerWhen", payload.targetEpochMillis)
                                put("timerSystemCurrent", System.currentTimeMillis())
                            })
                        })
                    })
                    put("smallIslandArea", buildJsonObject {
                        put("combinePicInfo", buildJsonObject {
                            put("picInfo", buildJsonObject {
                                put("type", 1)
                                put("pic", FOCUS_PIC_BRAND_KEY)
                            })
                            put("title", payload.chipText)
                        })
                    })
                })
            })
        }
        return obj.toString()
    }

    /** 根据 `"HH:mm"` 计算下一次触发对应的目标毫秒时间戳；解析失败回落当前时间 + 20 分钟。 */
    fun resolveStartEpochMillis(startClock: String, nowMillis: Long = System.currentTimeMillis()): Long {
        val parts = startClock.trim().split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()
        val minute = parts.getOrNull(1)?.toIntOrNull()
        if (hour == null || minute == null || hour !in 0..23 || minute !in 0..59) {
            return nowMillis + DEFAULT_DURATION_MS
        }
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis < nowMillis - 5 * 60 * 1000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis.coerceAtLeast(nowMillis + 60_000L)
    }

    fun showClassCountdown(
        context: Context,
        name: String,
        start: String,
        period: String,
        room: String,
        targetEpochMillis: Long = resolveStartEpochMillis(start),
        privateMode: Boolean = UiPrefs.reminderPrivate,
        quiet: Boolean = false,
        notificationId: Int = (name.ifBlank { start }.hashCode() and 0x7FFF) + 0x575A_0000,
        isPreview: Boolean = false,
    ): Boolean {
        com.muyao.wanzaihyperos.data.AppI18n.bind(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        ensureChannel(manager)

        val now = System.currentTimeMillis()
        val payload = buildClassPayload(
            name = name,
            start = start,
            period = period,
            room = room,
            targetEpochMillis = targetEpochMillis,
            nowMillis = now,
            privateMode = privateMode,
            isPreview = isPreview,
            leadMinutes = UiPrefs.classReminderLeadMinutes.coerceAtLeast(20),
        )
        val platform = detectPlatform()
        val brandBitmap = getOrCreateBrandBadge(context)

        val tapIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val dismissIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 1,
            Intent(context, LiveIslandDismissReceiver::class.java).apply {
                action = ACTION_DISMISS
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val extras = Bundle().apply {
            putBoolean("wanzai.live_island", true)
            putString("wanzai.live_island.platform", platform.name)
            if (platform == OemIslandPlatform.HYPEROS) {
                putBoolean("miui.focus.enable", true)
                putBoolean("miui.focus.updatable", true)
                putBoolean("miui.focus.float", !quiet)
                putString("miui.focus.ticker", payload.ticker)
                putString("miui.focus.param", buildHyperOsFocusParam(payload, isPreview))
                if (brandBitmap != null) {
                    putParcelable(FOCUS_PIC_BRAND_KEY, Icon.createWithBitmap(brandBitmap))
                }
            }
        }

        val notification = if (Build.VERSION.SDK_INT >= 36) {
            buildApi36PromotedNotification(
                context = context,
                payload = payload,
                brandBitmap = brandBitmap,
                quiet = quiet,
                tapIntent = tapIntent,
                dismissIntent = dismissIntent,
                extras = extras,
            )
        } else {
            buildCompatLiveNotification(
                context = context,
                payload = payload,
                brandBitmap = brandBitmap,
                quiet = quiet,
                tapIntent = tapIntent,
                dismissIntent = dismissIntent,
                extras = extras,
            )
        }

        return runCatching {
            manager.notify(notificationId, notification)
            true
        }.getOrDefault(false)
    }

    /** 发送一条 15 分钟倒计时的测试灵动岛，方便用户立刻在 HyperOS 超级岛 / Android 17 / 流体云上验收。 */
    fun showPreview(context: Context): Boolean {
        com.muyao.wanzaihyperos.data.AppI18n.bind(context)
        runCatching { UiPrefs.load(context) }
        val now = System.currentTimeMillis()
        val target = now + 15 * 60 * 1000L
        val cal = Calendar.getInstance().apply { timeInMillis = target }
        val startClock = "%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        return showClassCountdown(
            context = context,
            name = AppI18n.s(R.string.i18n_data_rem_0027),
            start = startClock,
            period = AppI18n.s(R.string.i18n_data_rem_0028),
            room = AppI18n.s(R.string.i18n_data_rem_0029),
            targetEpochMillis = target,
            privateMode = UiPrefs.reminderPrivate,
            quiet = false,
            notificationId = PREVIEW_NOTIFICATION_ID,
            isPreview = true,
        )
    }

    fun dismiss(context: Context, notificationId: Int = PREVIEW_NOTIFICATION_ID) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching { manager.cancel(notificationId) }
    }

    /** 生成 96×96 暖纸圆底 + 青黛细环 + 柒合院鲸鱼徽标，替代生硬的默认灰色时钟图标。 */
    private fun getOrCreateBrandBadge(context: Context): Bitmap? {
        cachedBrandBadge?.let { return it }
        return runCatching {
            val size = 96
            val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BRAND_PAPER_ARGB }
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = BRAND_TEAL_ARGB
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
            val r = size * 0.5f
            canvas.drawCircle(r, r, r - 2f, bgPaint)
            canvas.drawCircle(r, r, r - 3f, ringPaint)

            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
            val raw = BitmapFactory.decodeResource(context.resources, R.drawable.ic_brand, opts)
            if (raw != null) {
                val inset = 14f
                val dst = RectF(inset, inset, size - inset, size - inset)
                val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(raw, null, dst, imgPaint)
                raw.recycle()
            }
            cachedBrandBadge = out
            out
        }.getOrNull()
    }

    private fun buildApi36PromotedNotification(
        context: Context,
        payload: LiveIslandPayload,
        brandBitmap: Bitmap?,
        quiet: Boolean,
        tapIntent: PendingIntent,
        dismissIntent: PendingIntent,
        extras: Bundle,
    ): Notification {
        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_board_clock)
            .setContentTitle(payload.title)
            .setContentText(payload.subtitle)
            .setSubText(AppI18n.s(R.string.i18n_data_rem_0022))
            .setTicker(payload.ticker)
            .setCategory(Notification.CATEGORY_EVENT)
            .setColor(BRAND_TEAL_ARGB)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setWhen(payload.targetEpochMillis)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setTimeoutAfter(payload.timeoutMillis)
            .setContentIntent(tapIntent)
            .addExtras(extras)
            .addAction(
                Notification.Action.Builder(null, AppI18n.s(R.string.i18n_data_rem_0030), dismissIntent).build(),
            )

        if (brandBitmap != null) {
            builder.setLargeIcon(Icon.createWithBitmap(brandBitmap))
        }
        if (quiet) {
            builder.setOnlyAlertOnce(true)
        }

        // Reflection-safe Android 16/17 Notification.ProgressStyle (sleek Live Update progress card)
        val styledApplied = runCatching {
            val styleCls = Class.forName("android.app.Notification\$ProgressStyle")
            val segmentCls = Class.forName("android.app.Notification\$ProgressStyle\$Segment")
            val style = styleCls.getDeclaredConstructor().newInstance()
            val segment = segmentCls.getDeclaredConstructor(Int::class.javaPrimitiveType).newInstance(100)
            segmentCls.getMethod("setColor", Int::class.javaPrimitiveType).invoke(segment, BRAND_TEAL_ARGB)
            styleCls.getMethod("addProgressSegment", segmentCls).invoke(style, segment)
            styleCls.getMethod("setProgress", Int::class.javaPrimitiveType).invoke(style, payload.progressPercent)
            styleCls.getMethod("setStyledByProgress", Boolean::class.javaPrimitiveType).invoke(style, true)
            builder.setStyle(style as Notification.Style)
            true
        }.getOrDefault(false)

        if (!styledApplied) {
            builder.setProgress(100, payload.progressPercent, false)
        }

        runCatching {
            val promote = Notification.Builder::class.java.getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
            promote.invoke(builder, true)
        }
        runCatching {
            val chip = Notification.Builder::class.java.getMethod("setShortCriticalText", String::class.java)
            chip.invoke(builder, payload.chipText)
        }
        return builder.build()
    }

    private fun buildCompatLiveNotification(
        context: Context,
        payload: LiveIslandPayload,
        brandBitmap: Bitmap?,
        quiet: Boolean,
        tapIntent: PendingIntent,
        dismissIntent: PendingIntent,
        extras: Bundle,
    ): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_board_clock)
            .setContentTitle(payload.title)
            .setContentText(payload.subtitle)
            .setSubText(AppI18n.s(R.string.i18n_data_rem_0022))
            .setTicker(payload.ticker)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setColor(BRAND_TEAL_ARGB)
            .setProgress(100, payload.progressPercent, false)
            .setPriority(if (quiet) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_HIGH)
            .setSilent(quiet)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setWhen(payload.targetEpochMillis)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setTimeoutAfter(payload.timeoutMillis)
            .setContentIntent(tapIntent)
            .addExtras(extras)
            .addAction(0, AppI18n.s(R.string.i18n_data_rem_0030), dismissIntent)
        if (brandBitmap != null) {
            builder.setLargeIcon(brandBitmap)
        }
        return builder.build()
    }

    private fun ensureChannel(manager: NotificationManager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            AppI18n.s(R.string.i18n_data_rem_0031),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = AppI18n.s(R.string.i18n_data_rem_0032)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun readSystemProperty(key: String): String = runCatching {
        val sp = Class.forName("android.os.SystemProperties")
        val get = sp.getMethod("get", String::class.java, String::class.java)
        (get.invoke(null, key, "") as? String).orEmpty()
    }.getOrDefault("")
}

class LiveIslandDismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != LiveIslandNotifier.ACTION_DISMISS) return
        val id = intent.getIntExtra(
            LiveIslandNotifier.EXTRA_NOTIFICATION_ID,
            LiveIslandNotifier.PREVIEW_NOTIFICATION_ID,
        )
        LiveIslandNotifier.dismiss(context, id)
    }
}
