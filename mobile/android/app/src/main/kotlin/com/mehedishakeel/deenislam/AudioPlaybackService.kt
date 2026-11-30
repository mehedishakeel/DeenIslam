package com.mehedishakeel.deenislam

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat

class AudioPlaybackService : Service() {
    companion object {
        const val CHANNEL_ID = "deenislam_audio_playback_v1"
        const val NOTIFICATION_ID = 4101

        const val ACTION_PLAY = "com.mehedishakeel.deenislam.action.PLAY"
        const val ACTION_PAUSE = "com.mehedishakeel.deenislam.action.PAUSE"
        const val ACTION_RESUME = "com.mehedishakeel.deenislam.action.RESUME"
        const val ACTION_STOP = "com.mehedishakeel.deenislam.action.STOP"

        const val EXTRA_URL = "extra_url"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_SUBTITLE = "extra_subtitle"

        interface Listener {
            fun onPrepared(url: String, duration: Int)
            fun onCompleted(url: String)
            fun onPaused()
            fun onResumed()
            fun onStopped()
            fun onError(what: Int, extra: Int)
        }

        @Volatile
        var listener: Listener? = null

        @Volatile
        var isServicePlaying: Boolean = false
            private set

        @Volatile
        var currentActiveUrl: String? = null
            private set

        fun startPlay(context: Context, url: String, title: String?, subtitle: String?) {
            val intent = Intent(context, AudioPlaybackService::class.java).apply {
                action = ACTION_PLAY
                putExtra(EXTRA_URL, url)
                putExtra(EXTRA_TITLE, title ?: "আল-কুরআন তিলাওয়াত")
                putExtra(EXTRA_SUBTITLE, subtitle ?: "দ্বীন ইসলাম অডিও প্লেয়ার")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun sendAction(context: Context, action: String) {
            val intent = Intent(context, AudioPlaybackService::class.java).apply {
                this.action = action
            }
            context.startService(intent)
        }
    }

    private var mediaPlayer: MediaPlayer? = null
    private var currentTitle: String = "আল-কুরআন তিলাওয়াত"
    private var currentSubtitle: String = "দ্বীন ইসলাম অডিও প্লেয়ার"
    private var isPrepared: Boolean = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> {
                val url = intent.getStringExtra(EXTRA_URL)
                currentTitle = intent.getStringExtra(EXTRA_TITLE) ?: currentTitle
                currentSubtitle = intent.getStringExtra(EXTRA_SUBTITLE) ?: currentSubtitle
                if (!url.isNullOrEmpty()) {
                    startForegroundNotification(isPlaying = true)
                    playUrl(url)
                }
            }
            ACTION_PAUSE -> {
                try {
                    if (mediaPlayer?.isPlaying == true) {
                        mediaPlayer?.pause()
                        isServicePlaying = false
                        startForegroundNotification(isPlaying = false)
                        listener?.onPaused()
                    }
                } catch (_: Exception) {}
            }
            ACTION_RESUME -> {
                try {
                    if (isPrepared && mediaPlayer?.isPlaying == false) {
                        mediaPlayer?.start()
                        isServicePlaying = true
                        startForegroundNotification(isPlaying = true)
                        listener?.onResumed()
                    }
                } catch (_: Exception) {}
            }
            ACTION_STOP -> {
                stopAndRelease()
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun playUrl(url: String) {
        releasePlayer()
        currentActiveUrl = url
        isPrepared = false
        isServicePlaying = false
        try {
            val mp = MediaPlayer()
            mediaPlayer = mp
            mp.setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            mp.setDataSource(url)
            mp.setOnPreparedListener { player ->
                isPrepared = true
                isServicePlaying = true
                player.start()
                startForegroundNotification(isPlaying = true)
                listener?.onPrepared(url, player.duration)
            }
            mp.setOnCompletionListener {
                isServicePlaying = false
                listener?.onCompleted(url)
            }
            mp.setOnErrorListener { _, what, extra ->
                isServicePlaying = false
                isPrepared = false
                listener?.onError(what, extra)
                true
            }
            mp.prepareAsync()
        } catch (_: Exception) {
            isServicePlaying = false
            listener?.onError(-1, -1)
        }
    }

    private fun startForegroundNotification(isPlaying: Boolean) {
        ensureNotificationChannel()

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleAction = if (isPlaying) ACTION_PAUSE else ACTION_RESUME
        val toggleLabel = if (isPlaying) "বিরতি" else "চালু"
        val toggleIcon = if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val togglePending = PendingIntent.getService(
            this,
            1,
            Intent(this, AudioPlaybackService::class.java).apply { action = toggleAction },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopPending = PendingIntent.getService(
            this,
            2,
            Intent(this, AudioPlaybackService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(currentTitle)
            .setContentText(currentSubtitle)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentIntent)
            .addAction(toggleIcon, toggleLabel, togglePending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "বন্ধ", stopPending)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "কুরআন তিলাওয়াত অডিও প্লেয়ার",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "ব্যাকগ্রাউন্ড কুরআন তিলাওয়াত ও অডিও নিয়ন্ত্রণ"
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun stopAndRelease() {
        releasePlayer()
        currentActiveUrl = null
        isPrepared = false
        isServicePlaying = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        listener?.onStopped()
    }

    private fun releasePlayer() {
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.stop()
            }
        } catch (_: Exception) {}
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
    }

    override fun onDestroy() {
        releasePlayer()
        isServicePlaying = false
        currentActiveUrl = null
        super.onDestroy()
    }
}
