package me.huidoudour.event.data.sqlite;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteTransactionListener;
import android.os.CancellationSignal;
import android.util.Pair;

import androidx.sqlite.db.SimpleSQLiteQuery;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteQuery;
import androidx.sqlite.db.SupportSQLiteStatement;

import org.sqlite.database.sqlite.SQLiteCursor;
import org.sqlite.database.sqlite.SQLiteCursorDriver;
import org.sqlite.database.sqlite.SQLiteDatabase;
import org.sqlite.database.sqlite.SQLiteQuery;

import java.util.List;
import java.util.Locale;

/**
 * 把 androidx 的 SupportSQLiteDatabase 调用逐项转发给 org.sqlite 的 SQLiteDatabase。
 */
final class OrgSQLiteDatabase implements SupportSQLiteDatabase {

    private static final String[] EMPTY_STRING_ARRAY = new String[0];

    private final SQLiteDatabase mDelegate;

    OrgSQLiteDatabase(SQLiteDatabase delegate) {
        mDelegate = delegate;
    }

    @Override
    public SupportSQLiteStatement compileStatement(String sql) {
        return new OrgSQLiteStatement(mDelegate.compileStatement(sql));
    }

    @Override
    public void beginTransaction() {
        mDelegate.beginTransaction();
    }

    @Override
    public void beginTransactionNonExclusive() {
        mDelegate.beginTransactionNonExclusive();
    }

    @Override
    public void beginTransactionWithListener(SQLiteTransactionListener listener) {
        mDelegate.beginTransactionWithListener(toOrgListener(listener));
    }

    @Override
    public void beginTransactionWithListenerNonExclusive(SQLiteTransactionListener listener) {
        mDelegate.beginTransactionWithListenerNonExclusive(toOrgListener(listener));
    }

    @Override
    public void endTransaction() {
        mDelegate.endTransaction();
    }

    @Override
    public void setTransactionSuccessful() {
        mDelegate.setTransactionSuccessful();
    }

    @Override
    public boolean inTransaction() {
        return mDelegate.inTransaction();
    }

    @Override
    public boolean isDbLockedByCurrentThread() {
        return mDelegate.isDbLockedByCurrentThread();
    }

    @Override
    public boolean yieldIfContendedSafely() {
        return mDelegate.yieldIfContendedSafely();
    }

    @Override
    public boolean yieldIfContendedSafely(long sleepAfterYieldDelay) {
        return mDelegate.yieldIfContendedSafely(sleepAfterYieldDelay);
    }

    @Override
    public int getVersion() {
        return mDelegate.getVersion();
    }

    @Override
    public void setVersion(int version) {
        mDelegate.setVersion(version);
    }

    @Override
    public long getMaximumSize() {
        return mDelegate.getMaximumSize();
    }

    @Override
    public long setMaximumSize(long numBytes) {
        return mDelegate.setMaximumSize(numBytes);
    }

    @Override
    public long getPageSize() {
        return mDelegate.getPageSize();
    }

    @Override
    public void setPageSize(long numBytes) {
        mDelegate.setPageSize(numBytes);
    }

    @Override
    public Cursor query(String query) {
        return mDelegate.rawQuery(query, null);
    }

    @Override
    public Cursor query(String query, Object[] bindArgs) {
        return query(new SimpleSQLiteQuery(query, bindArgs));
    }

    @Override
    public Cursor query(SupportSQLiteQuery query) {
        return query(query, null);
    }

    @Override
    public Cursor query(final SupportSQLiteQuery query, CancellationSignal cancellationSignal) {
        // org.sqlite 的 SQLiteQuery 构造方法是包级私有，只能通过 CursorFactory 拿到实例，
        // 在这里把 SupportSQLiteQuery 的参数绑定进底层语句（与 FrameworkSQLiteDatabase 的做法一致）
        SQLiteDatabase.CursorFactory factory = new SQLiteDatabase.CursorFactory() {
            @Override
            public Cursor newCursor(SQLiteDatabase db, SQLiteCursorDriver masterQuery,
                    String editTable, SQLiteQuery sqliteQuery) {
                query.bindTo(new OrgSQLiteProgram(sqliteQuery));
                return new SQLiteCursor(masterQuery, editTable, sqliteQuery);
            }
        };
        return mDelegate.rawQueryWithFactory(
                factory, query.getSql(), EMPTY_STRING_ARRAY, null, cancellationSignal);
    }

    @Override
    public long insert(String table, int conflictAlgorithm, ContentValues values) throws SQLException {
        return mDelegate.insertWithOnConflict(table, null, values, conflictAlgorithm);
    }

    @Override
    public int delete(String table, String whereClause, Object[] whereArgs) {
        return mDelegate.delete(table, whereClause, toStringArgs(whereArgs));
    }

    @Override
    public int update(String table, int conflictAlgorithm, ContentValues values,
            String whereClause, Object[] whereArgs) {
        return mDelegate.updateWithOnConflict(
                table, values, whereClause, toStringArgs(whereArgs), conflictAlgorithm);
    }

    @Override
    public void execSQL(String sql) throws SQLException {
        mDelegate.execSQL(sql);
    }

    @Override
    public void execSQL(String sql, Object[] bindArgs) throws SQLException {
        mDelegate.execSQL(sql, bindArgs);
    }

    @Override
    public boolean isReadOnly() {
        return mDelegate.isReadOnly();
    }

    @Override
    public boolean isOpen() {
        return mDelegate.isOpen();
    }

    @Override
    public boolean needUpgrade(int newVersion) {
        return mDelegate.needUpgrade(newVersion);
    }

    @Override
    public String getPath() {
        return mDelegate.getPath();
    }

    @Override
    public void setLocale(Locale locale) {
        mDelegate.setLocale(locale);
    }

    @Override
    public void setMaxSqlCacheSize(int cacheSize) {
        mDelegate.setMaxSqlCacheSize(cacheSize);
    }

    @Override
    public void setForeignKeyConstraintsEnabled(boolean enable) {
        mDelegate.setForeignKeyConstraintsEnabled(enable);
    }

    @Override
    public boolean enableWriteAheadLogging() {
        return mDelegate.enableWriteAheadLogging();
    }

    @Override
    public void disableWriteAheadLogging() {
        mDelegate.disableWriteAheadLogging();
    }

    @Override
    public boolean isWriteAheadLoggingEnabled() {
        return mDelegate.isWriteAheadLoggingEnabled();
    }

    @Override
    public List<Pair<String, String>> getAttachedDbs() {
        return mDelegate.getAttachedDbs();
    }

    @Override
    public boolean isDatabaseIntegrityOk() {
        return mDelegate.isDatabaseIntegrityOk();
    }

    @Override
    public void close() {
        mDelegate.close();
    }

    /** org.sqlite 的 whereArgs 只接受字符串，调用方（Room）生成的都是字符串数组 */
    private static String[] toStringArgs(Object[] args) {
        if (args == null) {
            return null;
        }
        String[] result = new String[args.length];
        for (int i = 0; i < args.length; i++) {
            result[i] = args[i] == null ? null : args[i].toString();
        }
        return result;
    }

    private static org.sqlite.database.sqlite.SQLiteTransactionListener toOrgListener(
            final SQLiteTransactionListener listener) {
        if (listener == null) {
            return null;
        }
        return new org.sqlite.database.sqlite.SQLiteTransactionListener() {
            @Override
            public void onBegin() {
                listener.onBegin();
            }

            @Override
            public void onCommit() {
                listener.onCommit();
            }

            @Override
            public void onRollback() {
                listener.onRollback();
            }
        };
    }
}
