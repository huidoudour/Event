package me.huidoudour.event.data.sqlite

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.util.Log
import org.sqlite.database.sqlite.SQLiteDatabase

/**
 * 项目内 lib-sqlite 原生库（libSQLite.so）的唯一加载入口。
 *
 * 数据层只使用 lib-sqlite 模块编译出的 SQLite（sqlite3.c 3.53.4），
 * 不使用系统 framework SQLite，也不使用 requery sqlite-android 或
 * androidx 的 bundled SQLite 驱动。
 *
 * libSQLite.so 在 JNI_OnLoad 中向 org.sqlite.database.* 注册 native 方法，
 * 一旦实际加载的不是项目内产物，这里的加载与自检会立即失败，
 * 不会静默回退到其它 SQLite 实现。
 */
object SQLiteNative {

    private const val TAG = "SQLiteNative"
    private const val LIBRARY_NAME = "SQLite"

    /** 对应 AndroidManifest 中的 <meta-data android:name="SQLiteVersion"> */
    private const val MANIFEST_KEY_SQLITE_VERSION = "SQLiteVersion"

    /** 必须与 lib-sqlite/src/main/jni/sqlite/sqlite3.h 中的 SQLITE_VERSION 保持一致 */
    private const val EXPECTED_SQLITE_VERSION = "3.53.4"

    @Volatile
    private var libraryLoaded = false

    /** 首次读取后缓存，避免重复创建内存库 */
    private val sqliteVersion: String by lazy { queryVersion() }

    /**
     * 加载项目内 libSQLite.so。
     * 重复调用无副作用；必须在任何数据库操作前执行。
     */
    fun ensureLoaded() {
        if (libraryLoaded) return
        synchronized(this) {
            if (libraryLoaded) return
            System.loadLibrary(LIBRARY_NAME)
            libraryLoaded = true
        }
    }

    /**
     * Debug 构建下确认运行时 SQLite 版本与 lib-sqlite 内置源码一致。
     * Release 不做额外查询以免增加启动耗时：库加载失败本身会直接抛
     * UnsatisfiedLinkError，不存在静默改用系统 SQLite 的路径。
     */
    fun verifyInDebug(context: Context) {
        val debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!debuggable) return
        val actual = sqliteVersion
        check(actual == EXPECTED_SQLITE_VERSION) {
            "实际加载的 SQLite 版本为 $actual，与 lib-sqlite 内置的 " +
                "$EXPECTED_SQLITE_VERSION 不一致，说明没有使用项目内的 libSQLite.so"
        }
        // 元数据是给外部读取的声明值，升级 sqlite3.c 后忘记同步会在这里暴露
        val declared = manifestSqliteVersion(context)
        check(declared == null || declared == actual) {
            "AndroidManifest 中 $MANIFEST_KEY_SQLITE_VERSION=$declared " +
                "与运行期 SQLite $actual 不一致"
        }
        Log.i(TAG, "已加载项目内 libSQLite.so（SQLite $actual，Manifest 声明 ${declared ?: "未声明"}）")
    }

    @Suppress("DEPRECATION")
    private fun manifestSqliteVersion(context: Context): String? =
        context.packageManager
            .getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
            .metaData?.getString(MANIFEST_KEY_SQLITE_VERSION)

    /** 通过内存库查询原生实现自带的版本号 */
    private fun queryVersion(): String {
        ensureLoaded()
        return SQLiteDatabase.create(null).use { db ->
            db.rawQuery("SELECT sqlite_version()", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else "unknown"
            }
        }
    }
}
