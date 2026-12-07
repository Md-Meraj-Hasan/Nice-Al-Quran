package com.meraj.nicealquran

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

internal data class Qaseeda(
    val id: Int,
    val title: String,
    val writer: String,
    val language: String,
    val lyrics: String
) {
    val isUrduScript: Boolean
        get() = language.equals("Urdu", ignoreCase = true)
}

/** Installs and reads the bundled Qaseeda database for offline Reading Mode. */
internal class QaseedaRepository(context: Context) {
    private val databaseFile = File(context.filesDir, "qaseeda_db.sqlite").also { target ->
        if (!target.isFile || target.length() == 0L) {
            target.parentFile?.mkdirs()
            val temporary = File(target.parentFile, target.name + ".new")
            if (temporary.exists()) temporary.delete()
            context.assets.open("qaseeda/qaseeda_db.db").use { input ->
                temporary.outputStream().use { output -> input.copyTo(output) }
            }

            val check = SQLiteDatabase.openDatabase(
                temporary.absolutePath, null, SQLiteDatabase.OPEN_READONLY
            )
            val valid = try {
                val integrityOk = check.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                    cursor.moveToFirst() && cursor.getString(0) == "ok"
                }
                val tableOk = check.rawQuery(
                    "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='qaseedas'",
                    null
                ).use { cursor -> cursor.moveToFirst() && cursor.getInt(0) == 1 }
                val contentOk = check.rawQuery(
                    "SELECT COUNT(*) FROM qaseedas WHERE title IS NOT NULL AND lyrics IS NOT NULL AND TRIM(lyrics) <> ''",
                    null
                ).use { cursor -> cursor.moveToFirst() && cursor.getInt(0) == 10 }
                val languageCountsOk = check.rawQuery(
                    "SELECT COUNT(*) FROM qaseedas WHERE language='Urdu'",
                    null
                ).use { cursor -> cursor.moveToFirst() && cursor.getInt(0) == 1 } &&
                    check.rawQuery(
                        "SELECT COUNT(*) FROM qaseedas WHERE language='Roman Urdu'",
                        null
                    ).use { cursor -> cursor.moveToFirst() && cursor.getInt(0) == 9 }
                integrityOk && tableOk && contentOk && languageCountsOk
            } finally {
                check.close()
            }

            if (!valid) {
                temporary.delete()
                throw IllegalStateException("Qaseeda database validation failed (expected 10 complete entries)")
            }
            if (!temporary.renameTo(target)) {
                temporary.delete()
                throw IllegalStateException("Unable to install Qaseeda database")
            }
        }
    }

    fun loadQaseedas(): List<Qaseeda> {
        val db = SQLiteDatabase.openDatabase(
            databaseFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY
        )
        try {
            db.rawQuery(
                "SELECT id, title, writer, language, lyrics FROM qaseedas ORDER BY id",
                null
            ).use { cursor ->
                val entries = ArrayList<Qaseeda>(cursor.count)
                while (cursor.moveToNext()) {
                    entries += Qaseeda(
                        id = cursor.getInt(0),
                        title = cursor.getString(1),
                        writer = cursor.getString(2),
                        language = cursor.getString(3),
                        lyrics = cursor.getString(4)
                    )
                }
                return entries
            }
        } finally {
            db.close()
        }
    }
}
