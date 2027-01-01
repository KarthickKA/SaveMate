package com.savemate2027

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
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

    /**
     * Exports all entries and the three challenge enabled flags.
     * Schema: {"app":"SAVEMATE2027","version":1,"exportedAt":"<ISO instant>",
     * "entries":[{"amount":Int,"kind":String,"label":String,"date":String,
     * "entryKey":String|null},...],"enabled":{"daily":Bool,"weekly":Bool,"monthly":Bool}}
     * Bonus entries have entryKey null (JSON null, not the string "null").
     */
    fun exportJson(): String {
        val entriesArray = JSONArray()
        for (entry in entries()) {
            val obj = JSONObject()
            obj.put("amount", entry.amount)
            obj.put("kind", entry.kind)
            obj.put("label", entry.label)
            obj.put("date", entry.date)
            if (entry.entryKey == null) obj.put("entryKey", JSONObject.NULL) else obj.put("entryKey", entry.entryKey)
            entriesArray.put(obj)
        }
        val enabledObj = JSONObject()
        enabledObj.put("daily", isEnabled("daily"))
        enabledObj.put("weekly", isEnabled("weekly"))
        enabledObj.put("monthly", isEnabled("monthly"))
        val root = JSONObject()
        root.put("app", "SAVEMATE2027")
        root.put("version", 1)
        root.put("exportedAt", Instant.now().toString())
        root.put("entries", entriesArray)
        root.put("enabled", enabledObj)
        return try {
            root.toString(2)
        } catch (e: Exception) {
            root.toString()
        }
    }

    /**
     * Imports a backup produced by [exportJson].
     *
     * Validation happens fully before any writes: unparseable JSON, a missing/wrong
     * "app", a "version" present and != 1, a missing/non-array "entries", or a
     * non-object "enabled" (or a non-boolean flag in it) returns false and leaves
     * the existing database untouched. Individual entry rows that fail validation
     * (not an object, amount not a positive int, blank/missing kind or label,
     * unparseable date, or an entryKey that is neither a string nor null/missing)
     * are skipped; duplicate (kind, entry_key) rows are skipped via
     * CONFLICT_IGNORE. Missing "enabled" flags fall back to the current setting.
     *
     * On success all writes happen in ONE transaction: delete all entries,
     * insert the validated rows preserving entry_key and date, and upsert the
     * three challenge_settings flags. Any failure rolls the transaction back,
     * so the database is never left half-imported, and false is returned.
     */
    fun importJson(json: String): Boolean {
        if (json.isBlank()) return false

        // ---- Parse and validate everything before touching the database. ----
        val root: JSONObject = try {
            JSONObject(json)
        } catch (e: Exception) {
            return false
        }
        if (root.optString("app") != "SAVEMATE2027") return false
        if (root.has("version") && root.optInt("version", -1) != 1) return false
        if (!root.has("entries") || root.isNull("entries")) return false
        val entriesArray: JSONArray = try {
            root.getJSONArray("entries")
        } catch (e: Exception) {
            return false
        }

        if (root.has("enabled") && !root.isNull("enabled") && root.optJSONObject("enabled") == null) return false
        val enabledBackup: JSONObject? = root.optJSONObject("enabled")
        // Resolve flags up front (any missing flag keeps its current value).
        val enabledValues = linkedMapOf<String, Boolean>()
        for (kind in listOf("daily", "weekly", "monthly")) {
            if (enabledBackup != null && enabledBackup.has(kind) && !enabledBackup.isNull(kind)) {
                val raw = enabledBackup.opt(kind)
                if (raw !is Boolean) return false
                enabledValues[kind] = raw
            } else {
                enabledValues[kind] = isEnabled(kind)
            }
        }

        val prepared = mutableListOf<Entry>()
        for (i in 0 until entriesArray.length()) {
            val obj = entriesArray.optJSONObject(i) ?: continue
            if (!obj.has("amount") || !obj.has("kind") || !obj.has("label") || !obj.has("date")) continue
            var amount = 0
            try {
                amount = obj.getInt("amount")
            } catch (e: Exception) {
                continue
            }
            if (amount <= 0) continue
            val kind = obj.optString("kind")
            if (kind.isBlank()) continue
            val label = obj.optString("label")
            if (label.isBlank()) continue
            val date = obj.optString("date")
            try {
                LocalDate.parse(date)
            } catch (e: Exception) {
                continue
            }
            val rawEntryKey: Any? = if (!obj.has("entryKey") || obj.isNull("entryKey")) null else obj.opt("entryKey")
            if (rawEntryKey != null && rawEntryKey !is String) continue
            val entryKey: String? = (rawEntryKey as? String)?.ifBlank { null }
            prepared += Entry(0L, amount, kind, label, date, entryKey)
        }

        // ---- Apply atomically. ----
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("entries", null, null)
            for (entry in prepared) {
                val values = ContentValues().apply {
                    put("amount", entry.amount)
                    put("kind", entry.kind)
                    if (entry.entryKey == null) putNull("entry_key") else put("entry_key", entry.entryKey)
                    put("label", entry.label)
                    put("date", entry.date)
                }
                // -1 (duplicate kind+entry_key / CHECK failure) only skips this row.
                db.insertWithOnConflict("entries", null, values, SQLiteDatabase.CONFLICT_IGNORE)
            }
            for ((kind, enabled) in enabledValues) {
                val values = ContentValues().apply {
                    put("kind", kind)
                    put("enabled", if (enabled) 1 else 0)
                }
                db.insertWithOnConflict("challenge_settings", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
            return true
        } catch (e: Exception) {
            return false
        } finally {
            // Rolls back unless setTransactionSuccessful() was called above.
            db.endTransaction()
        }
    }
}
