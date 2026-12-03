package me.huidoudour.event.data.sqlite;

import android.content.Context;

import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;

import org.sqlite.database.DatabaseErrorHandler;
import org.sqlite.database.sqlite.SQLiteDatabase;
import org.sqlite.database.sqlite.SQLiteOpenHelper;

import java.io.File;

/**
 * 把 SupportSQLiteOpenHelper 的调用转发到 org.sqlite 的 SQLiteOpenHelper，
 * 并在生命周期回调里把底层数据库包装成 SupportSQLiteDatabase 交给 Room。
 */
final class OrgSQLiteOpenHelper implements SupportSQLiteOpenHelper {

    private final OpenHelper mDelegate;

    OrgSQLiteOpenHelper(Context context, String name,
            SupportSQLiteOpenHelper.Callback callback, boolean useNoBackupDirectory) {
        mDelegate = new OpenHelper(context, name, callback, useNoBackupDirectory);
    }

    @Override
    public String getDatabaseName() {
        return mDelegate.getDatabaseName();
    }

    @Override
    public void setWriteAheadLoggingEnabled(boolean enabled) {
        mDelegate.setWriteAheadLoggingEnabled(enabled);
    }

    @Override
    public SupportSQLiteDatabase getWritableDatabase() {
        return new OrgSQLiteDatabase(mDelegate.getWritableDatabase());
    }

    @Override
    public SupportSQLiteDatabase getReadableDatabase() {
        return new OrgSQLiteDatabase(mDelegate.getReadableDatabase());
    }

    @Override
    public void close() {
        mDelegate.close();
    }

    /** noBackupDirectory 场景下 database 文件放到 no_backup 目录，其余沿用默认数据库目录 */
    private static String resolveName(Context context, String name, boolean useNoBackupDirectory) {
        if (name == null || !useNoBackupDirectory) {
            return name;
        }
        return new File(context.getNoBackupFilesDir(), name).getAbsolutePath();
    }

    private static final class OpenHelper extends SQLiteOpenHelper {

        private final SupportSQLiteOpenHelper.Callback mCallback;

        OpenHelper(Context context, String name,
                SupportSQLiteOpenHelper.Callback callback, boolean useNoBackupDirectory) {
            super(context, resolveName(context, name, useNoBackupDirectory), null,
                    callback.version, new ErrorHandler(callback));
            mCallback = callback;
        }

        @Override
        public void onConfigure(SQLiteDatabase db) {
            mCallback.onConfigure(new OrgSQLiteDatabase(db));
        }

        @Override
        public void onCreate(SQLiteDatabase db) {
            mCallback.onCreate(new OrgSQLiteDatabase(db));
        }

        @Override
        public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            mCallback.onUpgrade(new OrgSQLiteDatabase(db), oldVersion, newVersion);
        }

        @Override
        public void onDowngrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            mCallback.onDowngrade(new OrgSQLiteDatabase(db), oldVersion, newVersion);
        }

        @Override
        public void onOpen(SQLiteDatabase db) {
            mCallback.onOpen(new OrgSQLiteDatabase(db));
        }
    }

    /** org.sqlite 的损坏处理入口，转交给 androidx 的回调让 Room 自行清理数据 */
    private static final class ErrorHandler implements DatabaseErrorHandler {

        private final SupportSQLiteOpenHelper.Callback mCallback;

        ErrorHandler(SupportSQLiteOpenHelper.Callback callback) {
            mCallback = callback;
        }

        @Override
        public void onCorruption(SQLiteDatabase dbObj) {
            mCallback.onCorruption(new OrgSQLiteDatabase(dbObj));
        }
    }
}
