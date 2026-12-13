package me.huidoudour.event.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.kotlin.subscribeBy
import io.reactivex.rxjava3.schedulers.Schedulers

/**
 * 开机/应用更新恢复接收器：系统重启与覆盖安装会同时清除通知和闹钟，
 * 此时按持久化的记录重新发起常驻通知并续排刷新链（参考 app-work 模块的 BootReceiver）。
 *
 * 时间或时区变更不会清除通知，但统一走一遍恢复逻辑可顺带把闹钟重排到正确时刻。
 */
class OngoingNotificationBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val pending = goAsync()
                val appContext = context.applicationContext
                Single.fromCallable { OngoingEventNotification.restoreAfterReboot(appContext) }
                    .subscribeOn(Schedulers.io())
                    .subscribeBy(
                        onSuccess = { pending.finish() },
                        onError = { e ->
                            Log.e(TAG, "restore ongoing notification failed", e)
                            pending.finish()
                        }
                    )
            }
        }
    }

    companion object {
        private const val TAG = "OngoingRestore"
    }
}
