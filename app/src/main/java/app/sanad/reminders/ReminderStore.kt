package app.sanad.reminders

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Reminders in a local SQLite file. No sync, no account, no network.
 * A plain helper is used instead of Room so the project has no annotation
 * processor in the build.
 */
class ReminderStore(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE reminders (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                at_millis INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS reminders")
        onCreate(db)
    }

    fun add(title: String, atMillis: Long): Reminder {
        val values = ContentValues().apply {
            put("title", title)
            put("at_millis", atMillis)
        }
        val id = writableDatabase.insert("reminders", null, values)
        return Reminder(id = id, title = title, atMillis = atMillis)
    }

    fun upcoming(nowMillis: Long = System.currentTimeMillis()): List<Reminder> {
        val out = mutableListOf<Reminder>()
        readableDatabase.query(
            "reminders",
            arrayOf("id", "title", "at_millis"),
            "at_millis >= ?",
            arrayOf(nowMillis.toString()),
            null,
            null,
            "at_millis ASC",
        ).use { cursor ->
            while (cursor.moveToNext()) {
                out += Reminder(
                    id = cursor.getLong(0),
                    title = cursor.getString(1),
                    atMillis = cursor.getLong(2),
                )
            }
        }
        return out
    }

    fun delete(id: Long) {
        writableDatabase.delete("reminders", "id = ?", arrayOf(id.toString()))
    }

    private companion object {
        const val DB_NAME = "sanad.db"
        const val DB_VERSION = 1
    }
}
