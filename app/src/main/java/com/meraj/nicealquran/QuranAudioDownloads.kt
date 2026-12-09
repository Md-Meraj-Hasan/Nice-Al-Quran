package com.meraj.nicealquran

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import java.io.File

/**
 * Mishary Rashid Alafasy audio streams when it is not yet downloaded.
 * Completed surah/ayah files are reused from local app storage after restarts.
 */
internal object QuranAudioDownloads {
    private const val PREFS = "nice_quran_audio_downloads"
    private const val RECITER = "ar.alafasy"
    private const val BASE = "https://cdn.islamic.network/quran"
    private fun surahKey(surah: Int) = "surah_$surah"
    private fun ayahKey(surah: Int, ayah: Int) = "ayah_${surah}_${ayah}"

    private val ayahCounts = intArrayOf(
        7,286,200,176,120,165,206,75,129,109,123,111,43,52,99,128,111,110,98,135,
        112,78,118,64,77,227,93,88,69,60,34,30,73,54,45,83,182,88,75,85,
        54,53,89,59,37,35,38,29,18,45,60,49,62,55,78,96,29,22,24,13,
        14,11,11,18,12,12,30,52,52,44,28,28,20,56,40,31,50,40,46,42,
        29,19,36,25,22,17,19,26,30,20,15,21,11,8,8,19,5,8,8,11,
        11,8,3,9,5,4,7,3,6,3,5,4,5,6
    )

    private fun musicDirectory(context: Context): File =
        (context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: File(context.filesDir, "music"))
            .apply { if (!exists()) mkdirs() }

    private fun surahFile(context: Context, surah: Int) =
        File(musicDirectory(context), "quran_surah_%03d_alafasy.mp3".format(surah))

    private fun ayahFile(context: Context, surah: Int, ayah: Int) =
        File(musicDirectory(context), "quran_ayah_%03d_%03d_alafasy.mp3".format(surah, ayah))

    private fun globalAyahNumber(surah: Int, ayah: Int): Int {
        require(surah in 1..114 && ayah in 1..ayahCounts[surah - 1])
        return ayahCounts.take(surah - 1).sum() + ayah
    }

    private fun hasActiveDownload(context: Context, key: String): Boolean {
        val id = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(key, -1L)
        if (id < 0L) return false
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
            if (!cursor.moveToFirst()) return false
            return cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) in
                setOf(DownloadManager.STATUS_PENDING, DownloadManager.STATUS_RUNNING, DownloadManager.STATUS_PAUSED)
        }
    }

    fun enqueue(context: Context, surah: Int): Long {
        require(surah in 1..114)
        val target = surahFile(context, surah)
        if (target.exists() && target.length() > 0L) return -1L
        if (hasActiveDownload(context, surahKey(surah))) return -1L
        val request = DownloadManager.Request(
            Uri.parse("$BASE/audio-surah/128/$RECITER/$surah.mp3")
        ).setTitle("Surah $surah • Mishary Alafasy")
            .setDescription("Saving recitation for offline playback")
            .setMimeType("audio/mpeg")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_MUSIC, target.name)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
        val id = (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(surahKey(surah), id).apply()
        return id
    }

    fun enqueueAyah(context: Context, surah: Int, ayah: Int): Long {
        val global = globalAyahNumber(surah, ayah)
        val target = ayahFile(context, surah, ayah)
        if (target.exists() && target.length() > 0L) return -1L
        if (hasActiveDownload(context, ayahKey(surah, ayah))) return -1L
        val request = DownloadManager.Request(
            Uri.parse("$BASE/audio/128/$RECITER/$global.mp3")
        ).setTitle("Surah $surah • Ayah $ayah")
            .setDescription("Mishary Alafasy • saving ayah for offline playback")
            .setMimeType("audio/mpeg")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_MUSIC, target.name)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
        val id = (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(ayahKey(surah, ayah), id).apply()
        return id
    }

    private fun downloadedUri(context: Context, key: String): Uri? {
        val id = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(key, -1L)
        if (id < 0L) return null
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
            if (!cursor.moveToFirst()) return null
            val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            if (status != DownloadManager.STATUS_SUCCESSFUL) return null
        }
        return manager.getUriForDownloadedFile(id)
    }

    fun completedUri(context: Context, surah: Int): Uri? {
        val file = surahFile(context, surah)
        if (!file.exists() || file.length() <= 0L) return null
        // Prefer the real saved file path. DownloadManager content URIs can become stale
        // after app/process restores even while the downloaded file is still present.
        return Uri.fromFile(file)
    }

    fun completedAyahUri(context: Context, surah: Int, ayah: Int): Uri? {
        globalAyahNumber(surah, ayah)
        val file = ayahFile(context, surah, ayah)
        if (!file.exists() || file.length() <= 0L) return null
        // Play the file that is actually on disk rather than depending on a DownloadManager
        // content URI/record that may no longer be available.
        return Uri.fromFile(file)
    }

    fun isQueued(context: Context, surah: Int): Boolean =
        hasActiveDownload(context, surahKey(surah))

    fun playSurah(context: Context, surah: Int) {
        // Prefer a single downloaded Surah file. If the user downloaded Ayat one by one,
        // play those local files in order as one continuous Surah instead.
        val fullSurah = completedUri(context, surah)
        if (fullSurah != null) {
            play(context, fullSurah)
            return
        }
        val ayahFiles = (1..ayahCounts[surah - 1]).map { ayahFile(context, surah, it) }
        if (ayahFiles.all { it.exists() && it.length() > 0L }) {
            playQueue(context, ayahFiles.map { Uri.fromFile(it) })
            return
        }
        // If the complete set of local Ayat is not available, retain the normal
        // whole-Surah stream fallback.
        play(context, Uri.parse("$BASE/audio-surah/128/$RECITER/$surah.mp3"))
    }

    private fun playQueue(context: Context, uris: List<Uri>) {
        val intent = Intent(context, QuranAudioService::class.java)
            .setAction(QuranAudioService.ACTION_PLAY)
            .putStringArrayListExtra(QuranAudioService.EXTRA_QUEUE, ArrayList(uris.map(Uri::toString)))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
        else context.startService(intent)
    }

    fun playAyah(context: Context, surah: Int, ayah: Int) {
        val global = globalAyahNumber(surah, ayah)
        val uri = completedAyahUri(context, surah, ayah)
            ?: Uri.parse("$BASE/audio/128/$RECITER/$global.mp3")
        play(context, uri)
    }

    fun play(context: Context, uri: Uri) {
        val intent = Intent(context, QuranAudioService::class.java)
            .setAction(QuranAudioService.ACTION_PLAY)
            .putExtra(QuranAudioService.EXTRA_PATH, uri.toString())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
        else context.startService(intent)
    }

    fun stop(context: Context) {
        context.startService(Intent(context, QuranAudioService::class.java).setAction(QuranAudioService.ACTION_STOP))
    }
}
