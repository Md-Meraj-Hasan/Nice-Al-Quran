package com.meraj.nicealquran

import android.content.Context

internal data class AyahBookmark(val surah: Int, val ayah: Int) {
    val key: String get() = "$surah:$ayah"
}

internal object QuranBookmarkStore {
    private const val PREFS = "nice_quran_bookmarks"
    private const val KEY = "saved_ayahs"

    fun all(context: Context): List<AyahBookmark> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY, emptySet()).orEmpty()
            .mapNotNull { value ->
                val parts = value.split(":")
                val surah = parts.getOrNull(0)?.toIntOrNull()
                val ayah = parts.getOrNull(1)?.toIntOrNull()
                if (surah != null && ayah != null && surah in 1..114 && ayah > 0)
                    AyahBookmark(surah, ayah) else null
            }
            .sortedWith(compareBy<AyahBookmark> { it.surah }.thenBy { it.ayah })

    fun contains(context: Context, surah: Int, ayah: Int): Boolean =
        all(context).any { it.surah == surah && it.ayah == ayah }

    fun remove(context: Context, surah: Int, ayah: Int) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = prefs.getStringSet(KEY, emptySet()).orEmpty().toMutableSet()
        saved.remove("$surah:$ayah")
        prefs.edit().putStringSet(KEY, saved).apply()
    }

    fun toggle(context: Context, surah: Int, ayah: Int): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = prefs.getStringSet(KEY, emptySet()).orEmpty().toMutableSet()
        val key = "$surah:$ayah"
        val nowSaved = if (saved.contains(key)) { saved.remove(key); false } else { saved.add(key); true }
        prefs.edit().putStringSet(KEY, saved).apply()
        return nowSaved
    }
}
