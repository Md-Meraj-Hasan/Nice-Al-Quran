package com.meraj.nicealquran

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

internal data class QuranAyah(
    val surah: Int,
    val ayah: Int,
    val arabic: String,
    val translation: String,
    val footnotes: String
)

internal data class QuranTranslation(
    val language: String,
    val title: String,
    val translation: String,
    val source: String,
    val footnotes: String
)

internal data class QuranDescription(
    val language: String,
    val title: String,
    val description: String,
    val source: String
)

/** Reads the build-time generated offline Quran dataset from the APK; never uses network access. */
internal class QuranContentRepository(context: Context) {
    private val appContext = context.applicationContext
    private val databaseFile: File = File(context.filesDir, "quran-content.sqlite").also { target ->
        val expectedVersion = 3
        val installedVersion = if (target.isFile && target.length() > 0L) {
            try {
                val existing = SQLiteDatabase.openDatabase(
                    target.absolutePath, null, SQLiteDatabase.OPEN_READONLY
                )
                try { existing.version } finally { existing.close() }
            } catch (_: Exception) {
                -1
            }
        } else {
            -1
        }

        // Refresh an older/corrupt private copy after an APK update so newly bundled
        // translations are available without asking the user to uninstall the app.
        if (installedVersion != expectedVersion) {
            target.parentFile?.mkdirs()
            val temporary = File(target.parentFile, target.name + ".new")
            if (temporary.exists()) temporary.delete()
            context.assets.open("quran-content/quran-content.sqlite").use { input ->
                temporary.outputStream().use { output -> input.copyTo(output) }
            }
            val replacement = SQLiteDatabase.openDatabase(
                temporary.absolutePath, null, SQLiteDatabase.OPEN_READONLY
            )
            val valid = try {
                replacement.version == expectedVersion &&
                    replacement.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                        cursor.moveToFirst() && cursor.getString(0) == "ok"
                    }
            } finally {
                replacement.close()
            }
            if (!valid) {
                temporary.delete()
                throw IllegalStateException("Bundled Quran database failed version/integrity validation")
            }
            if (target.exists() && !target.delete()) {
                temporary.delete()
                throw IllegalStateException("Unable to replace outdated Quran database")
            }
            if (!temporary.renameTo(target)) {
                temporary.delete()
                throw IllegalStateException("Unable to install updated Quran database")
            }
        }
    }

    fun loadSurah(surah: Int, language: String, ayah: Int? = null): List<QuranAyah> {
        val db = SQLiteDatabase.openDatabase(databaseFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            // Use the selected translation's own footnote for this exact (Surah, Ayah).
            // If that edition has no footnote, fall back to the English source for the same key;
            // never reuse a neighbouring Ayah's description.
            val sql = if (ayah == null) {
                """
                    SELECT ar.sura, ar.aya, ar.arabic_uthmani,
                           COALESCE(tr.translation, ''),
                           COALESCE(NULLIF(TRIM(tr.footnotes), ''),
                               (SELECT NULLIF(TRIM(en.footnotes), '') FROM ayah_content en
                                WHERE en.sura=ar.sura AND en.aya=ar.aya
                                  AND en.language='en' LIMIT 1),
                               '') AS footnotes
                    FROM ayah_content ar
                    LEFT JOIN ayah_content tr
                      ON tr.sura=ar.sura AND tr.aya=ar.aya AND tr.language=?
                    WHERE ar.language='ur' AND ar.sura=?
                    ORDER BY ar.aya
                """.trimIndent()
            } else {
                """
                    SELECT ar.sura, ar.aya, ar.arabic_uthmani,
                           COALESCE(tr.translation, ''),
                           COALESCE(NULLIF(TRIM(tr.footnotes), ''),
                               (SELECT NULLIF(TRIM(en.footnotes), '') FROM ayah_content en
                                WHERE en.sura=ar.sura AND en.aya=ar.aya
                                  AND en.language='en' LIMIT 1),
                               '') AS footnotes
                    FROM ayah_content ar
                    LEFT JOIN ayah_content tr
                      ON tr.sura=ar.sura AND tr.aya=ar.aya AND tr.language=?
                    WHERE ar.language='ur' AND ar.sura=? AND ar.aya=?
                    ORDER BY ar.aya
                """.trimIndent()
            }
            val args = if (ayah == null) arrayOf(language, surah.toString())
                else arrayOf(language, surah.toString(), ayah.toString())
            db.rawQuery(sql, args).use { cursor ->
                val result = ArrayList<QuranAyah>(cursor.count)
                while (cursor.moveToNext()) {
                    result += QuranAyah(
                        surah = cursor.getInt(0),
                        ayah = cursor.getInt(1),
                        arabic = cursor.getString(2),
                        translation = cursor.getString(3),
                        footnotes = cursor.getString(4)
                    )
                }
                return result
            }
        } finally {
            db.close()
        }
    }

    /** Returns all non-empty original footnotes for the exact Ayah, across bundled editions. */
    fun loadAllDescriptions(surah: Int, ayah: Int): List<QuranDescription> {
        require(surah in 1..114 && ayah >= 1)
        val db = SQLiteDatabase.openDatabase(databaseFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            val sql = """
                SELECT a.language, COALESCE(m.title, a.translation_key),
                       a.footnotes, COALESCE(m.source, '')
                FROM ayah_content a
                LEFT JOIN source_metadata m ON m.language = a.language
                WHERE a.sura = ? AND a.aya = ? AND TRIM(a.footnotes) <> ''
                ORDER BY m.title, a.language
            """.trimIndent()
            db.rawQuery(sql, arrayOf(surah.toString(), ayah.toString())).use { cursor ->
                val result = ArrayList<QuranDescription>(cursor.count)
                while (cursor.moveToNext()) {
                    result += QuranDescription(
                        language = cursor.getString(0),
                        title = cursor.getString(1),
                        description = cursor.getString(2),
                        source = cursor.getString(3)
                    )
                }
                return result
            }
        } finally {
            db.close()
        }
    }
    /** Returns all exact-Ayah translations in preferred source order, entirely offline. */
    fun loadAllTranslations(surah: Int, ayah: Int): List<QuranTranslation> {
        require(surah in 1..114 && ayah >= 1)
        val preferred = buildList {
            // ALRATV Quran-e-Maknoon contains selected Ayat (some entries cover a range).
            runCatching { loadAlraTvTranslation(surah, ayah) }.getOrNull()?.let(::add)
            // Peer Muhammad Karam Shah's Zia-ul-Quran is a full Urdu Ayah-by-Ayah edition.
            runCatching { loadPeerKarimTranslation(surah, ayah) }.getOrNull()?.let(::add)
        }
        val db = SQLiteDatabase.openDatabase(databaseFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            val sql = """
                SELECT a.language, COALESCE(m.title, a.translation_key),
                       a.translation, COALESCE(m.source, ''), a.footnotes
                FROM ayah_content a
                LEFT JOIN source_metadata m ON m.language = a.language
                WHERE a.sura = ? AND a.aya = ?
                ORDER BY a.language
            """.trimIndent()
            db.rawQuery(sql, arrayOf(surah.toString(), ayah.toString())).use { cursor ->
                val result = ArrayList<QuranTranslation>(preferred.size + cursor.count)
                result.addAll(preferred)
                while (cursor.moveToNext()) {
                    result += QuranTranslation(
                        language = cursor.getString(0),
                        title = cursor.getString(1),
                        translation = cursor.getString(2),
                        source = cursor.getString(3),
                        footnotes = cursor.getString(4)
                    )
                }
                return result
            }
        } finally {
            db.close()
        }
    }

    private fun bundledDatabase(assetPath: String, fileName: String): File {
        val target = File(appContext.filesDir, fileName)
        if (!target.isFile || target.length() == 0L) {
            appContext.assets.open(assetPath).use { input ->
                target.parentFile?.mkdirs()
                target.outputStream().use { output -> input.copyTo(output) }
            }
        }
        return target
    }

    private fun loadAlraTvTranslation(surah: Int, ayah: Int): QuranTranslation? {
        val file = bundledDatabase(
            "quran-content/alratv/quran_e_maknoon_urdu.db",
            "quran-e-maknoon-alratv.sqlite"
        )
        val db = SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            db.rawQuery(
                "SELECT ayat_number, reference, tarjuma FROM quran_verses WHERE surah_number = ?",
                arrayOf(surah.toString())
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val ayatSpec = cursor.getString(0).trim()
                    val numbers = Regex("\\d+").findAll(ayatSpec).mapNotNull { it.value.toIntOrNull() }.toList()
                    val matches = if ('-' in ayatSpec && numbers.size >= 2) {
                        ayah in numbers.first()..numbers.last()
                    } else {
                        ayah in numbers
                    }
                    if (matches) {
                        return QuranTranslation(
                            language = "hi_alratv",
                            title = "ALRATV — Quran-e-Maknoon (Hindi)",
                            translation = cursor.getString(2),
                            source = cursor.getString(1),
                            footnotes = ""
                        )
                    }
                }
            }
        } finally {
            db.close()
        }
        return null
    }

    private fun loadPeerKarimTranslation(surah: Int, ayah: Int): QuranTranslation? {
        val file = bundledDatabase(
            "quran-content/peer-karim/zia_ul_quran.db",
            "zia-ul-quran-peer-karim.sqlite"
        )
        val db = SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            db.rawQuery(
                "SELECT translation_ur FROM quran_karam_shah WHERE surah = ? AND ayah = ? LIMIT 1",
                arrayOf(surah.toString(), ayah.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    return QuranTranslation(
                        language = "ur_karamsh",
                        title = "Peer Muhammad Karam Shah — Zia-ul-Quran (Urdu)",
                        translation = cursor.getString(0),
                        source = "Zia-ul-Quran",
                        footnotes = ""
                    )
                }
            }
        } finally {
            db.close()
        }
        return null
    }

    fun loadPara(para: Int, language: String): List<QuranAyah> {
        require(para in 1..30)
        val starts = arrayOf(
            1 to 1, 2 to 142, 2 to 253, 3 to 93, 4 to 24, 4 to 148,
            5 to 82, 6 to 111, 7 to 88, 8 to 41, 9 to 93, 11 to 6,
            12 to 53, 15 to 1, 17 to 1, 18 to 75, 21 to 1, 23 to 1,
            25 to 21, 27 to 56, 29 to 46, 33 to 31, 36 to 28, 39 to 32,
            41 to 47, 46 to 1, 51 to 31, 58 to 1, 67 to 1, 78 to 1
        )
        val start = starts[para - 1]
        val end = if (para == 30) 115 to 1 else starts[para]
        val db = SQLiteDatabase.openDatabase(databaseFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            val sql = """
                SELECT ar.sura, ar.aya, ar.arabic_uthmani,
                       COALESCE(tr.translation, ''),
                       COALESCE(NULLIF(TRIM(tr.footnotes), ''),
                           (SELECT NULLIF(TRIM(en.footnotes), '') FROM ayah_content en
                            WHERE en.sura=ar.sura AND en.aya=ar.aya AND en.language='en' LIMIT 1),
                           '') AS footnotes
                FROM ayah_content ar
                LEFT JOIN ayah_content tr
                  ON tr.sura=ar.sura AND tr.aya=ar.aya AND tr.language=?
                WHERE ar.language='ur'
                  AND (ar.sura > ? OR (ar.sura = ? AND ar.aya >= ?))
                  AND (ar.sura < ? OR (ar.sura = ? AND ar.aya < ?))
                ORDER BY ar.sura, ar.aya
            """.trimIndent()
            val args = arrayOf(
                language, start.first.toString(), start.first.toString(), start.second.toString(),
                end.first.toString(), end.first.toString(), end.second.toString()
            )
            db.rawQuery(sql, args).use { cursor ->
                val result = ArrayList<QuranAyah>(cursor.count)
                while (cursor.moveToNext()) {
                    result += QuranAyah(
                        surah = cursor.getInt(0),
                        ayah = cursor.getInt(1),
                        arabic = cursor.getString(2),
                        translation = cursor.getString(3),
                        footnotes = cursor.getString(4)
                    )
                }
                return result
            }
        } finally {
            db.close()
        }
    }
}
