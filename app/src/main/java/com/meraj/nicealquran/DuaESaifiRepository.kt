package com.meraj.nicealquran

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

internal data class DuaESaifiLine(
    val lineNo: Int,
    val arabicText: String
)

/** Loads only Arabic text from the bundled Dua-e-Saifi pages database. */
internal class DuaESaifiRepository(context: Context) {
    private val databaseFile = File(context.filesDir, "dua_e_saifi.sqlite")

    init {
        databaseFile.parentFile?.mkdirs()
        if (!isValidDatabase(databaseFile)) {
            databaseFile.delete()
            val temporary = File(databaseFile.parentFile, databaseFile.name + ".new")
            temporary.delete()
            context.assets.open("dua_e_saifi/dua_e_saifi.db").use { input ->
                temporary.outputStream().use { output -> input.copyTo(output) }
            }
            if (!isValidDatabase(temporary)) {
                temporary.delete()
                throw IllegalStateException("Dua-e-Saifi database is missing the expected dua_pages Arabic text.")
            }
            if (!temporary.renameTo(databaseFile)) {
                temporary.delete()
                throw IllegalStateException("Unable to install Dua-e-Saifi database")
            }
        }
    }

    fun loadLines(): List<DuaESaifiLine> {
        val db = SQLiteDatabase.openDatabase(
            databaseFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY
        )
        try {
            db.rawQuery(
                "SELECT page_no, arabic_text FROM dua_pages ORDER BY page_no",
                null
            ).use { cursor ->
                val pages = ArrayList<DuaESaifiLine>(cursor.count)
                while (cursor.moveToNext()) {
                    val arabic = cursor.getString(1)?.trim().orEmpty()
                    if (arabic.isNotEmpty()) {
                        pages += DuaESaifiLine(
                            lineNo = cursor.getInt(0),
                            arabicText = arabic
                        )
                    }
                }
                return pages
            }
        } finally {
            db.close()
        }
    }

    private fun isValidDatabase(file: File): Boolean {
        if (!file.isFile || file.length() == 0L) return false
        return runCatching {
            val db = SQLiteDatabase.openDatabase(
                file.absolutePath, null, SQLiteDatabase.OPEN_READONLY
            )
            try {
                val integrityOk = db.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                    cursor.moveToFirst() && cursor.getString(0) == "ok"
                }
                val tableOk = db.rawQuery(
                    "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='dua_pages'",
                    null
                ).use { cursor -> cursor.moveToFirst() && cursor.getInt(0) == 1 }
                val pagesOk = db.rawQuery(
                    "SELECT COUNT(*) FROM dua_pages WHERE arabic_text IS NOT NULL AND TRIM(arabic_text) <> ''",
                    null
                ).use { cursor -> cursor.moveToFirst() && cursor.getInt(0) == 34 }
                integrityOk && tableOk && pagesOk
            } finally {
                db.close()
            }
        }.getOrDefault(false)
    }
}
