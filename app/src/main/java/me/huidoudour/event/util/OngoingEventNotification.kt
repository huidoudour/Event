package me.huidoudour.event.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import me.huidoudour.event.R
import me.huidoudour.event.data.Event
import me.huidoudour.event.data.EventDatabase
import me.huidoudour.event.data.isFinal
import me.huidoudour.event.ui.MainActivity

/**
 * 事件常驻通知。
 *
 * 同一时间只保留一条：从事件长按菜单发起，通知内容为事件标题与正文（描述）；
 * 再次发起其它事件会直接替换旧通知，事件被标记为完成（或他人完成）后消除，
 * 直到下一次发起。当前通知对应的事件 id 会持久化，应用进程被系统回收后再次打开
 * 仍能正确完成「标记完成 → 消除通知」的联动。
 *
 * MIUI/HyperOS 会把长时间未更新的通知折叠为「过时通知」，因此通知发布后会安排
 * 定时重新 notify（见 [scheduleRefresh]）：既保持通知「新鲜」，又从数据库重新读取
 * 事件内容，保证常驻期间显示的始终是最新文案。
 */
object OngoingEventNotification {

    const val CHANNEL_ID = "event_ongoing"
    const val NOTIFICATION_ID = 3001

    private const val PREFS_NAME = "ongoing_event_notification"
    private const val KEY_ACTIVE_EVENT_ID = "active_event_id"

    /** 下一次计划刷新时刻（毫秒）：用于识别刷新链是否被 ROM 清除、打开应用时补偿 */
    private const val KEY_NEXT_REFRESH_AT = "next_refresh_at"

    /** 自动刷新间隔：每小时重新 notify 一次，避免 ROM 将常驻通知折叠为「过时通知」 */
    private const val REFRESH_INTERVAL_MS = 60 * 60 * 1000L

    /** 刷新闹钟的 requestCode（与通知 id 3001 区分，互不影响） */
    private const val REFRESH_REQUEST_CODE = 300101

    /** 是否已获得通知权限（Android 13+ 为运行时权限，低版本默认允许） */
    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    /** 系统通知总开关是否开启（用户可能在系统设置中关闭了本应用通知） */
    fun notificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** 创建低重要性渠道：无声音、无震动，用于常驻展示 */
    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.ongoing_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.ongoing_notification_channel_desc)
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * 发起（或刷新）常驻通知，通知内容为事件标题与正文。
     * 已存在其它事件的常驻通知时会被替换，保证同一时间只有一条。
     *
     * @return 是否成功发布（权限被拒绝或系统通知关闭时返回 false）
     */
    @SuppressLint("MissingPermission") // 已通过 hasPermission() 显式检查 POST_NOTIFICATIONS
    fun show(context: Context, event: Event): Boolean {
        if (!hasPermission(context) || !notificationsEnabled(context)) return false
        ensureChannel(context)

        // 正文优先使用事件描述；没有描述时给出占位，避免折叠态通知空白
        val body = event.description?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.notification_no_description)
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_event)
            .setContentTitle(event.title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setOngoing(true)
            // 替换/刷新同一条通知时不再重复提醒
            .setOnlyAlertOnce(true)
            // 不显示时间，但每次刷新都更新 when：通知数据真正变化，
            // ROM 的「过时通知」判定不会把本次重新 notify 当作无变化的重复发布
            .setShowWhen(false)
            .setWhen(System.currentTimeMillis())
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentIntent(context))

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
            prefs(context).edit().putLong(KEY_ACTIVE_EVENT_ID, event.id).apply()
            // 发布成功后安排下一次自动刷新，通知存续期间刷新链一直延续
            scheduleRefresh(context)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    /** 取消常驻通知并清除“当前通知对应事件”的记录 */
    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        cancelRefresh(context)
        prefs(context).edit().remove(KEY_ACTIVE_EVENT_ID).apply()
    }

    /** 仅当常驻通知正属于该事件时取消（标记完成后调用） */
    fun cancelIfActive(context: Context, eventId: Long) {
        if (activeEventId(context) == eventId) cancel(context)
    }

    /** 批量标记完成时：当前常驻通知的事件在完成列表中就取消 */
    fun cancelIfActive(context: Context, eventIds: Collection<Long>) {
        val active = activeEventId(context) ?: return
        if (active in eventIds) cancel(context)
    }

    /** 事件标题/正文被编辑时，同步刷新正在常驻的通知内容 */
    fun refreshIfActive(context: Context, event: Event) {
        if (activeEventId(context) == event.id) show(context, event)
    }

    fun isActiveFor(context: Context, eventId: Long): Boolean =
        activeEventId(context) == eventId

    /**
     * 当前常驻通知对应的事件 id。
     * 系统重启或用户通过系统界面移除通知后，记录会同步清理，避免菜单显示过期状态。
     */
    fun activeEventId(context: Context): Long? {
        val stored = prefs(context).getLong(KEY_ACTIVE_EVENT_ID, -1L).takeIf { it > 0 }
            ?: return null
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val stillShown = manager.activeNotifications.any { it.id == NOTIFICATION_ID }
        if (!stillShown) {
            prefs(context).edit().remove(KEY_ACTIVE_EVENT_ID).apply()
            return null
        }
        return stored
    }

    /**
     * 安排下一次自动刷新：触发后由接收器重新 notify 同一条通知，
     * 防止 MIUI/HyperOS 把长时间未更新的常驻通知折叠为「过时通知」。
     * 优先 setExactAndAllowWhileIdle 保证准时；无精确闹钟权限时改用 setAlarmClock
     * （系统闹钟 API 不受该权限限制，始终精确）；仍失败则降级为非精确并依赖
     * 打开应用/开机时补偿重排。
     */
    fun scheduleRefresh(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAtMillis = System.currentTimeMillis() + REFRESH_INTERVAL_MS
        prefs(context).edit().putLong(KEY_NEXT_REFRESH_AT, triggerAtMillis).apply()
        val intent = refreshPendingIntent(context)
        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, triggerAtMillis, intent
            )
        } catch (_: SecurityException) {
            try {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, contentIntent(context)), intent
                )
            } catch (_: Exception) {
                // 仍无法精确触发时降级为非精确（应用打开/开机时仍会补偿重排）
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerAtMillis, intent
                )
            }
        }
    }

    /**
     * 补偿刷新链（后台线程调用）：部分 ROM 深度休眠/清理后台会清除应用闹钟。
     * 只有在“已过计划刷新时刻却仍未刷新”时才补偿，避免每次打开应用都把
     * 刷新时间往后推迟、导致频繁打开应用时通知反而永不刷新。
     */
    fun rescheduleIfActive(context: Context) {
        if (activeEventId(context) == null) return
        val nextAt = prefs(context).getLong(KEY_NEXT_REFRESH_AT, 0L)
        if (nextAt > System.currentTimeMillis()) return
        // 闹钟已丢失：补做一次完整刷新（内含重新读取数据库与续排）
        refreshFromStore(context)
    }

    /** 取消下一次自动刷新（通知被取消时调用，停止刷新链） */
    private fun cancelRefresh(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(refreshPendingIntent(context))
        prefs(context).edit().remove(KEY_NEXT_REFRESH_AT).apply()
    }

    private fun refreshPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, OngoingNotificationRefreshReceiver::class.java)
            .setData(Uri.parse("event://ongoing-refresh"))
        return PendingIntent.getBroadcast(
            context,
            REFRESH_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * 定时刷新入口（必须在后台线程调用，会访问数据库）：
     * 重新读取当前常驻通知对应的事件，事件已删除或已进入终态时消除通知，
     * 否则重新 notify 一次（成功时会自动续排下一次刷新）。
     * 通知已被系统/用户移除时（[activeEventId] 会同步清理记录）只停止刷新链，
     * 不重新发起，重新发起仅限开机/应用更新的恢复路径。
     */
    fun refreshFromStore(context: Context) {
        val eventId = activeEventId(context) ?: return cancelRefresh(context)
        val event = loadEvent(context, eventId) ?: return cancel(context)
        if (event.status.isFinal()) {
            cancel(context)
            return
        }
        // 通知权限被关闭等导致发布失败时 show 返回 false 且不再续排，刷新链自然停止
        show(context, event)
    }

    /**
     * 开机/应用更新后恢复常驻通知：系统重启与覆盖安装会同时清除通知和闹钟，
     * 此时按持久化的记录重新发起（不走 activeEventId 的"通知仍然存在"校验），
     * 事件已删除、已终态或无法发布时清理记录。
     */
    fun restoreAfterReboot(context: Context) {
        val eventId = prefs(context).getLong(KEY_ACTIVE_EVENT_ID, -1L).takeIf { it > 0 } ?: return
        val event = loadEvent(context, eventId)
        if (event == null || event.status.isFinal() || !show(context, event)) {
            cancel(context)
        }
    }

    /** 按 id 从数据库读取事件（后台线程专用）；查询失败时返回 null */
    private fun loadEvent(context: Context, eventId: Long): Event? = try {
        EventDatabase.getDatabase(context).eventDao().getEventByIdSync(eventId)
    } catch (_: Exception) {
        null
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** 点击通知回到主界面（复用已存在的 Activity，避免叠出多份） */
    private fun contentIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
