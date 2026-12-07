package com.meraj.nicealquran

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.IBinder

class QuranAudioService : Service() {
    private var player: MediaPlayer? = null
    private val channelId = "quran_audio_playback"

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Quran audio", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                player?.release()
                player = null
                if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE) else stopForeground(true)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PLAY -> {
                val path = intent.getStringExtra(EXTRA_PATH) ?: return START_NOT_STICKY
                startForeground(41, buildNotification())
                player?.release()
                player = null
                try {
                    val mediaPlayer = MediaPlayer()
                    player = mediaPlayer
                    mediaPlayer.setAudioAttributes(AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    val audioUri = Uri.parse(path)
                    // Open app-owned file URIs directly from their real filesystem path.
                    if (audioUri.scheme == "file") {
                        val localPath = audioUri.path
                            ?: throw IllegalArgumentException("Downloaded audio file path is empty")
                        mediaPlayer.setDataSource(localPath)
                    } else {
                        mediaPlayer.setDataSource(this@QuranAudioService, audioUri)
                    }
                    mediaPlayer.setOnCompletionListener {
                        it.release()
                        player = null
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                    mediaPlayer.setOnErrorListener { mp, _, _ ->
                        mp.release()
                        player = null
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                        true
                    }
                    mediaPlayer.setOnPreparedListener { it.start() }
                    mediaPlayer.prepareAsync()
                } catch (error: Exception) {
                    player?.release()
                    player = null
                    if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE) else stopForeground(true)
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(): Notification {
        val stopIntent = PendingIntent.getService(
            this, 42, Intent(this, QuranAudioService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(this, channelId) else Notification.Builder(this)
        return builder.setContentTitle("Nice Al-Qur'an")
            .setContentText("Playing downloaded Quran recitation")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopIntent)
            .setOngoing(true).build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_PLAY = "com.meraj.nicealquran.PLAY"
        const val ACTION_STOP = "com.meraj.nicealquran.STOP"
        const val EXTRA_PATH = "audio_path"
    }
}
