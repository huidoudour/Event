package me.huidoudour.event.data.sqlite;

import androidx.sqlite.db.SupportSQLiteOpenHelper;

/**
 * 让 Room 使用项目内编译的 org.sqlite 实现（lib-sqlite 模块）作为底层数据库。
 *
 * <p>lib-sqlite 的 ndk-build 产物为 libSQLite.so，加载时会通过 JNI_OnLoad
 * 注册 org.sqlite.database.* 的本地方法，因此必须在任何数据库操作之前加载。</p>
 */
public final class OrgSQLiteOpenHelperFactory implements SupportSQLiteOpenHelper.Factory {

    static {
        // 统一由 SQLiteNative 加载项目内 libSQLite.so，避免出现第二处加载入口
        SQLiteNative.INSTANCE.ensureLoaded();
    }

    @Override
    public SupportSQLiteOpenHelper create(SupportSQLiteOpenHelper.Configuration configuration) {
        return new OrgSQLiteOpenHelper(
                configuration.context,
                configuration.name,
                configuration.callback,
                configuration.useNoBackupDirectory);
    }
}
