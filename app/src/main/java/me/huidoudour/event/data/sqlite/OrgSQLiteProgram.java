package me.huidoudour.event.data.sqlite;

import androidx.sqlite.db.SupportSQLiteProgram;

import org.sqlite.database.sqlite.SQLiteProgram;

/**
 * 把 SupportSQLiteProgram 的参数绑定转发给 org.sqlite 的 SQLiteProgram，
 * 用于在查询回调中把 SupportSQLiteQuery 的参数写入底层语句。
 */
final class OrgSQLiteProgram implements SupportSQLiteProgram {

    private final SQLiteProgram mDelegate;

    OrgSQLiteProgram(SQLiteProgram delegate) {
        mDelegate = delegate;
    }

    @Override
    public void bindNull(int index) {
        mDelegate.bindNull(index);
    }

    @Override
    public void bindLong(int index, long value) {
        mDelegate.bindLong(index, value);
    }

    @Override
    public void bindDouble(int index, double value) {
        mDelegate.bindDouble(index, value);
    }

    @Override
    public void bindString(int index, String value) {
        mDelegate.bindString(index, value);
    }

    @Override
    public void bindBlob(int index, byte[] value) {
        mDelegate.bindBlob(index, value);
    }

    @Override
    public void clearBindings() {
        mDelegate.clearBindings();
    }

    @Override
    public void close() {
        mDelegate.close();
    }
}
