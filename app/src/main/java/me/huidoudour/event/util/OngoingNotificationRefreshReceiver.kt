package me.huidoudour.event.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.kotlin.subscribeBy
import io.reactivex.rxjava3.schedulers.Schedulers

/**
 * 常驻通知定时刷新接收器：由 [OngoingEventNotification.scheduleRefresh] 安排的闹钟触发，
 * 重新 notify 同一条常驻通知，避免 MIUI/HyperOS 把长时间未更新的通知折叠为「过时通知」。
 *
 * 刷新逻辑会从数据库重新读取事件内容，并在成功后继续安排下一次刷新；
 * 数据库访问不能在主线程进行，因此用 goAsync() 保证 onReceive 返回后任务仍能完成。
 */
class OngoingNotificationRefreshReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val appContext = context.applicationContext
        Single.fromCallable { OngoingEventNotification.refreshFromStore(appContext) }
            .subscribeOn(Schedulers.io())
            .subscribeBy(
                onSuccess = { pending.finish() },
                onError = { e ->
                    Log.e(TAG, "refresh ongoing notification failed", e)
                    pending.finish()
                }
            )
    }

    companion object {
        private const val TAG = "OngoingRefresh"
    }
}
