package com.savemate2027

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate

data class Entry(val id: Long, val amount: Int, val kind: String, val label: String, val date: String, val entryKey: String?)

class SavingsStore(context: Context) : SQLiteOpenHelper(context, "savemate.db", null, 2) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE entries(
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            amount INTEGER NOT NULL CHECK(amount > 0),
            kind TEXT NOT NULL,
            entry_key TEXT,
            label TEXT NOT NULL,
            date TEXT NOT NULL,
            UNIQUE(kind, entry_key)
        )""")
        createSettings(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createSettings(db)
    }

    private fun createSettings(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS challenge_settings(kind TEXT PRIMARY KEY, enabled INTEGER NOT NULL DEFAULT 1)")
        listOf("daily", "weekly", "monthly").forEach { kind ->
            val values = ContentValues().apply { put("kind", kind); put("enabled", 1) }
            db.insertWithOnConflict("challenge_settings", null, values, SQLiteDatabase.CONFLICT_IGNORE)
        }
    }

    fun isEnabled(kind: String): Boolean = readableDatabase.rawQuery(
        "SELECT enabled FROM challenge_settings WHERE kind=?", arrayOf(kind)
    ).use { if (it.moveToFirst()) it.getInt(0) == 1 else true }

    fun setEnabled(kind: String, enabled: Boolean) {
        val values = ContentValues().apply { put("kind", kind); put("enabled", if (enabled) 1 else 0) }
        writableDatabase.insertWithOnConflict("challenge_settings", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun total(): Int = readableDatabase.rawQuery("SELECT COALESCE(SUM(amount),0) FROM entries", null).use {
        if (it.moveToFirst()) it.getInt(0) else 0
    }

    fun totalFor(kind: String): Int = readableDatabase.rawQuery(
        "SELECT COALESCE(SUM(amount),0) FROM entries WHERE kind=?", arrayOf(kind)
    ).use { if (it.moveToFirst()) it.getInt(0) else 0 }

    fun entries(): List<Entry> {
        val result = mutableListOf<Entry>()
        readableDatabase.rawQuery("SELECT id,amount,kind,label,date,entry_key FROM entries ORDER BY date DESC,id DESC", null).use { c ->
            while (c.moveToNext()) result += Entry(c.getLong(0), c.getInt(1), c.getString(2), c.getString(3), c.getString(4), if (c.isNull(5)) null else c.getString(5))
        }
        return result
    }

    fun hasKey(kind: String, key: String): Boolean = readableDatabase.rawQuery(
        "SELECT id FROM entries WHERE kind=? AND entry_key=?", arrayOf(kind, key)
    ).use { it.moveToFirst() }

    fun add(amount: Int, kind: String, label: String, key: String? = null, date: LocalDate = LocalDate.now()): Boolean {
        if (amount <= 0) return false
        val values = ContentValues().apply {
            put("amount", amount); put("kind", kind); put("entry_key", key)
            put("label", label); put("date", date.toString())
        }
        return writableDatabase.insertWithOnConflict("entries", null, values, SQLiteDatabase.CONFLICT_IGNORE) != -1L
    }

    fun delete(id: Long) { writableDatabase.delete("entries", "id=?", arrayOf(id.toString())) }

    /** Permanently removes only this challenge's records and leaves all other savings untouched. */
    fun permanentlyDeleteChallenge(kind: String) {
        writableDatabase.beginTransaction()
        try {
            writableDatabase.delete("entries", "kind=?", arrayOf(kind))
            setEnabled(kind, false)
            writableDatabase.setTransactionSuccessful()
        } finally { writableDatabase.endTransaction() }
    }
}
