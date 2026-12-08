package com.meraj.nicealquran

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

internal data class RukhsarKalaam(
    val id: Int,
    val romanTitle: String,
    val urduTitle: String,
    val formType: String
)

internal data class RukhsarCouplet(
    val number: Int,
    val romanText: String,
    val urduText: String
)

/** Installs and validates the bundled Rukhsar-e-Riaz SQLite database for offline reading. */
internal class RukhsarRiazRepository(context: Context) {
    private val dbFile = File(context.filesDir, "rukhsar_e_riaz.sqlite").also { target ->
        val validExisting = target.isFile && target.length() > 0L && runCatching {
            SQLiteDatabase.openDatabase(target.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                isValid(db)
            }
        }.getOrDefault(false)
        if (!validExisting) {
            target.parentFile?.mkdirs()
            val temp = File(target.parentFile, target.name + ".new")
            if (temp.exists()) temp.delete()
            context.assets.open("rukhsar_e_riaz/rukhsar_e_riaz.db").use { input ->
                temp.outputStream().use { output -> input.copyTo(output) }
            }
            val checked = SQLiteDatabase.openDatabase(temp.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            val ok = try { isValid(checked) } finally { checked.close() }
            if (!ok) {
                temp.delete()
                throw IllegalStateException("Rukhsar-e-Riaz database failed integrity/schema validation")
            }
            if (target.exists() && !target.delete()) {
                temp.delete()
                throw IllegalStateException("Unable to replace old Rukhsar-e-Riaz database")
            }
            if (!temp.renameTo(target)) {
                temp.delete()
                throw IllegalStateException("Unable to install Rukhsar-e-Riaz database")
            }
        }
    }

    private fun isValid(db: SQLiteDatabase): Boolean {
        val integrity = db.rawQuery("PRAGMA integrity_check", null).use {
            it.moveToFirst() && it.getString(0) == "ok"
        }
        if (!integrity) return false
        val tables = mutableSetOf<String>()
        db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
            while (c.moveToNext()) tables += c.getString(0)
        }
        if (!tables.containsAll(setOf("books", "kalaam", "ashaar"))) return false
        fun columns(table: String): Set<String> {
            val result = mutableSetOf<String>()
            db.rawQuery("PRAGMA table_info($table)", null).use { c ->
                while (c.moveToNext()) result += c.getString(1)
            }
            return result
        }
        return columns("kalaam").containsAll(setOf("kalaam_id", "book_id", "title_roman", "title_urdu", "form_type")) &&
            columns("ashaar").containsAll(setOf("kalaam_id", "couplet_number", "roman_urdu", "urdu_script"))
    }

    fun loadKalaam(): List<RukhsarKalaam> = openDb().use { db ->
        db.rawQuery(
            "SELECT kalaam_id, title_roman, COALESCE(title_urdu,''), COALESCE(form_type,'') FROM kalaam ORDER BY kalaam_id",
            null
        ).use { c ->
            buildList {
                while (c.moveToNext()) add(RukhsarKalaam(c.getInt(0), c.getString(1), c.getString(2), c.getString(3)))
            }
        }
    }

    fun loadAshaar(kalaamId: Int): List<RukhsarCouplet> = openDb().use { db ->
        db.rawQuery(
            "SELECT couplet_number, roman_urdu, COALESCE(urdu_script,'') FROM ashaar WHERE kalaam_id=? ORDER BY couplet_number, ashaar_id",
            arrayOf(kalaamId.toString())
        ).use { c ->
            buildList {
                while (c.moveToNext()) add(RukhsarCouplet(c.getInt(0), c.getString(1), c.getString(2)))
            }
        }
    }

    private fun openDb() = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
}
