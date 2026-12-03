package me.huidoudour.event

import android.app.Application
import me.huidoudour.event.data.sqlite.SQLiteNative
import me.huidoudour.event.util.LocaleHelper

/**
 * 应用入口。
 *
 * 在应用启动时执行一次旧版本语言设置迁移：
 * 将历史上保存在 SharedPreferences（locale_prefs）中的语言迁移到
 * AppCompatDelegate 公共 API（Android 13+ 写入系统、低版本写入 autoStoreLocales）。
 */
class App : Application() {

    override fun onCreate() {
        super.onCreate()
        // 数据库统一使用项目内 lib-sqlite 编译的 libSQLite.so，
        // 在任何数据库访问之前完成加载，避免遗漏原生库导致后台线程崩溃
        SQLiteNative.ensureLoaded()
        SQLiteNative.verifyInDebug(this)
        LocaleHelper.migrateLegacyLanguageIfNeeded(this)
    }
}
