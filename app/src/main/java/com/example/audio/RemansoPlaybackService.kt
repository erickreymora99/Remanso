package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow

private const val TAG = "RemansoPlaybackService"

/**
 * Snapshot published from the active ViewModel to the MediaSession foreground service.
 */
data class PlaybackSessionSnapshot(
    val active: Boolean = false,
    val isPlaying: Boolean = false,
    val hasMusicTrack: Boolean = false,
    val canSkipNext: Boolean = false,
    val title: String = "",
    val subtitle: String = "",
    val sleepTimerRemainingSeconds: Int = 0
)

/**
 * Lightweight in-process bridge connecting RemansoViewModel with RemansoPlaybackService
 * so lockscreen, notification, and Bluetooth headset controls drive the exact same
 * AmbientAudioEngine and NoiseBedEngine instances.
 */
object PlaybackBridge {
    internal val snapshot = MutableStateFlow(PlaybackSessionSnapshot())
    @Volatile var onPlayPause: (() -> Unit)? = null
    @Volatile var onNext: (() -> Unit)? = null
    @Volatile var onStop: (() -> Unit)? = null

    private var lastNotificationKey: String = ""

    fun sync(context: Context, next: PlaybackSessionSnapshot) {
        val prev = snapshot.value
        snapshot.value = next

        if (!next.active) {
            if (prev.active) {
                lastNotificationKey = ""
                stopService(context)
            }
            return
        }

        val notifKey = "${next.isPlaying}|${next.title}|${next.subtitle}|${next.canSkipNext}|${next.sleepTimerRemainingSeconds / 60}"
        val shouldStart = !prev.active || prev.isPlaying != next.isPlaying
        if (!shouldStart && notifKey == lastNotificationKey) return
        lastNotificationKey = notifKey

        val intent = Intent(context.applicationContext, RemansoPlaybackService::class.java).apply {
            action = RemansoPlaybackService.ACTION_SYNC
        }
        try {
            if (shouldStart) {
                ContextCompat.startForegroundService(context.applicationContext, intent)
            } else {
                context.applicationContext.startService(intent)
            }
        } catch (e: Exception) {
            // Android 12+ background start restrictions or headless test runners
            Log.w(TAG, "Unable to sync playback service: ${e.message}")
        }
    }

    fun stopService(context: Context) {
        lastNotificationKey = ""
        try {
            context.applicationContext.stopService(
                Intent(context.applicationContext, RemansoPlaybackService::class.java)
            )
        } catch (_: Exception) {
        }
    }
}

/**
 * Play-Policy compliant foreground playback service (foregroundServiceType="mediaPlayback")
 * providing native Android lockscreen, notification shade, and Bluetooth headset controls
 * using framework MediaSession + Notification.MediaStyle with zero extra library bloat.
 */
class RemansoPlaybackService : Service() {

    private var mediaSession: MediaSession? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var emblemBitmap: Bitmap? = null
    private var isInForeground = false

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        emblemBitmap = try {
            BitmapFactory.decodeResource(resources, R.drawable.ic_remanso_emblem)
        } catch (_: Exception) {
            null
        }
        mediaSession = MediaSession(this, "RemansoPlayback").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    PlaybackBridge.onPlayPause?.invoke()
                }

                override fun onPause() {
                    PlaybackBridge.onPlayPause?.invoke()
                }

                override fun onSkipToNext() {
                    PlaybackBridge.onNext?.invoke()
                }

                override fun onStop() {
                    PlaybackBridge.onStop?.invoke()
                    stopSelfSafely()
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_PLAY_PAUSE -> PlaybackBridge.onPlayPause?.invoke()
            ACTION_NEXT -> PlaybackBridge.onNext?.invoke()
            ACTION_STOP -> {
                PlaybackBridge.onStop?.invoke()
                stopSelfSafely()
                return START_NOT_STICKY
            }
            else -> {
                val snap = PlaybackBridge.snapshot.value
                if (!snap.active) {
                    stopSelfSafely()
                    return START_NOT_STICKY
                }
                renderState(snap)
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        releaseWakeLock()
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        emblemBitmap = null
        super.onDestroy()
    }

    private fun renderState(snap: PlaybackSessionSnapshot) {
        updateWakeLock(snap.isPlaying)
        updateMediaSession(snap)
        val notification = buildNotification(snap)
        if (!isInForeground) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceCompat.startForeground(
                        this,
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                isInForeground = true
            } catch (e: Exception) {
                Log.w(TAG, "startForeground failed: ${e.message}")
            }
        } else {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(NOTIFICATION_ID, notification)
        }
    }

    private fun updateMediaSession(snap: PlaybackSessionSnapshot) {
        val session = mediaSession ?: return
        val actions = PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_STOP or
            (if (snap.isPlaying) PlaybackState.ACTION_PAUSE else PlaybackState.ACTION_PLAY) or
            (if (snap.canSkipNext) PlaybackState.ACTION_SKIP_TO_NEXT else 0L)

        val playbackState = PlaybackState.Builder()
            .setActions(actions)
            .setState(
                if (snap.isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                PlaybackState.PLAYBACK_POSITION_UNKNOWN,
                1.0f
            )
            .build()
        session.setPlaybackState(playbackState)

        val metadata = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, snap.title.ifBlank { "Remanso" })
            .putString(MediaMetadata.METADATA_KEY_ARTIST, snap.subtitle.ifBlank { "Fondo sereno" })
            .apply {
                emblemBitmap?.let { putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, it) }
            }
            .build()
        session.setMetadata(metadata)
    }

    private fun buildNotification(snap: PlaybackSessionSnapshot): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val playPauseAction = Notification.Action.Builder(
            Icon.createWithResource(
                this,
                if (snap.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            ),
            if (snap.isPlaying) "Pausar" else "Reanudar",
            serviceIntent(ACTION_TOGGLE_PLAY_PAUSE, 1)
        ).build()

        val stopAction = Notification.Action.Builder(
            Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel),
            "Detener",
            serviceIntent(ACTION_STOP, 3)
        ).build()

        val subtitleText = buildString {
            append(snap.subtitle.ifBlank { "Remanso" })
            if (snap.sleepTimerRemainingSeconds > 0) {
                val minsLeft = ((snap.sleepTimerRemainingSeconds + 59) / 60).coerceAtLeast(1)
                append(" · Apaga en ${minsLeft} min")
            }
        }

        val builder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_remanso)
            .setContentTitle(snap.title.ifBlank { "Remanso" })
            .setContentText(subtitleText)
            .setContentIntent(openAppIntent)
            .setOngoing(snap.isPlaying)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(playPauseAction)

        if (snap.canSkipNext) {
            val nextAction = Notification.Action.Builder(
                Icon.createWithResource(this, android.R.drawable.ic_media_next),
                "Siguiente",
                serviceIntent(ACTION_NEXT, 2)
            ).build()
            builder.addAction(nextAction)
        }
        builder.addAction(stopAction)

        emblemBitmap?.let { builder.setLargeIcon(it) }

        val style = Notification.MediaStyle()
            .setMediaSession(mediaSession?.sessionToken)
        if (snap.canSkipNext) {
            style.setShowActionsInCompactView(0, 1, 2)
        } else {
            style.setShowActionsInCompactView(0, 1)
        }
        builder.setStyle(style)

        return builder.build()
    }

    private fun serviceIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, RemansoPlaybackService::class.java).setAction(action)
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_playback_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_playback_channel_desc)
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun updateWakeLock(isPlaying: Boolean) {
        if (isPlaying) {
            if (wakeLock == null) {
                val pm = getSystemService(PowerManager::class.java) ?: return
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Remanso:AudioPlayback").apply {
                    setReferenceCounted(false)
                }
            }
            try {
                if (wakeLock?.isHeld == false) {
                    wakeLock?.acquire(4L * 60L * 60L * 1000L)
                }
            } catch (_: Exception) {
            }
        } else {
            releaseWakeLock()
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        }
    }

    private fun stopSelfSafely() {
        releaseWakeLock()
        if (isInForeground) {
            try {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            } catch (_: Exception) {
            }
            isInForeground = false
        }
        stopSelf()
    }

    companion object {
        const val CHANNEL_ID = "remanso_playback"
        const val NOTIFICATION_ID = 4107
        const val ACTION_SYNC = "com.example.audio.ACTION_SYNC"
        const val ACTION_TOGGLE_PLAY_PAUSE = "com.example.audio.ACTION_TOGGLE_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.audio.ACTION_NEXT"
        const val ACTION_STOP = "com.example.audio.ACTION_STOP"
    }
}
