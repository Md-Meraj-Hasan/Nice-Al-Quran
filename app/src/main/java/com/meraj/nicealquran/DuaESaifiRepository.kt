package com.meraj.nicealquran

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

internal data class DuaESaifiLine(
    val lineNo: Int,
    val arabicText: String
)

/** Loads the bundled Arabic-only Dua-e-Saifi database for offline reading. */
internal class DuaESaifiRepository(context: Context) {
    private val databaseFile = File(context.filesDir, "dua_e_saifi.sqlite").also { target ->
        if (!target.isFile || target.length() == 0L) {
            target.parentFile?.mkdirs()
            val temporary = File(target.parentFile, target.name + ".new")
            if (temporary.exists()) temporary.delete()
            context.assets.open("dua_e_saifi/dua_e_saifi.db").use { input ->
                temporary.outputStream().use { output -> input.copyTo(output) }
            }
            val check = SQLiteDatabase.openDatabase(
                temporary.absolutePath, null, SQLiteDatabase.OPEN_READONLY
            )
            val valid = try {
                check.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                    cursor.moveToFirst() && cursor.getString(0) == "ok"
                } && check.rawQuery(
                    "SELECT COUNT(*) FROM dua_e_saifi_arabic", null
                ).use { cursor ->
                    cursor.moveToFirst() && cursor.getInt(0) > 0
                }
            } finally {
                check.close()
            }
            if (!valid) {
                temporary.delete()
                throw IllegalStateException("Dua-e-Saifi database validation failed")
            }
            if (!temporary.renameTo(target)) {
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
                "SELECT line_no, arabic_text FROM dua_e_saifi_arabic ORDER BY line_no",
                null
            ).use { cursor ->
                val lines = ArrayList<DuaESaifiLine>(cursor.count)
                while (cursor.moveToNext()) {
                    lines += DuaESaifiLine(
                        lineNo = cursor.getInt(0),
                        arabicText = cursor.getString(1)
                    )
                }
                return lines
            }
        } finally {
            db.close()
        }
    }
}
