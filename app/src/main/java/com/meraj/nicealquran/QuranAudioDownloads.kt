package com.meraj.nicealquran

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import java.io.File

internal object QuranAudioDownloads {
    private const val PREFS = "nice_quran_audio_downloads"
    private fun key(surah: Int) = "surah_$surah"

    fun enqueue(context: Context, surah: Int): Long {
        require(surah in 1..114)
        val fileName = "quran_surah_%03d_alafasy.mp3".format(surah)
        val target = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), fileName)
        if (target.exists() && target.length() > 0L) return -1L
        val request = DownloadManager.Request(
            Uri.parse("https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/$surah.mp3")
        ).setTitle("Surah $surah recitation")
            .setDescription("Downloading Mishary Rashid Alafasy recitation")
            .setMimeType("audio/mpeg")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_MUSIC, fileName)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
        val id = (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(key(surah), id).apply()
        return id
    }

    fun completedUri(context: Context, surah: Int): Uri? {
        val id = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(key(surah), -1L)
        if (id < 0L) return null
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
            if (!cursor.moveToFirst()) return null
            val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            if (status != DownloadManager.STATUS_SUCCESSFUL) return null
        }
        return manager.getUriForDownloadedFile(id)
    }

    fun isQueued(context: Context, surah: Int): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(key(surah), -1L) >= 0L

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
