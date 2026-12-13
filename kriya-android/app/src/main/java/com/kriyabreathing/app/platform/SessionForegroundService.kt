package com.kriyabreathing.app.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat.MediaStyle
import com.kriyabreathing.app.R

/**
 * Session reliability core (v0.2.0): a media-playback foreground
 * service that keeps a sitting alive through screen lock, app
 * switching and OEM battery savers. It owns:
 *  - the ongoing notification (Pause/Resume + End actions),
 *  - a MediaSession (lock-screen & headset controls),
 *  - audio focus (pause on calls, duck on transient sounds),
 *  - a partial WakeLock held only while the session runs.
 *
 * The service never drives the session itself: user actions are
 * forwarded to [SessionServiceController.commands] for the UI/engine.
 */
class SessionForegroundService : Service() {

    private var mediaSession: MediaSessionCompat? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var title: String = "Kriya Breathing"
    private var techniqueId: String = ""
    private var paused: Boolean = false
    private var started: Boolean = false

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (!paused) {
                    applyPaused(true)
                    SessionServiceController.onCommand(SessionCommand.PAUSE)
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK ->
                SessionServiceController.onCommand(SessionCommand.DUCK)
            AudioManager.AUDIOFOCUS_GAIN ->
                SessionServiceController.onCommand(SessionCommand.UNDUCK)
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        audioManager = getSystemService(AudioManager::class.java)
        mediaSession = MediaSessionCompat(this, "KriyaSession").apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() {
                    // No live session (e.g. after task removal): a
                    // stray headset/lock-screen play must not revive
                    // anything.
                    if (!started) return
                    applyPaused(false)
                    SessionServiceController.onCommand(SessionCommand.RESUME)
                }

                override fun onPause() {
                    if (!started) return
                    applyPaused(true)
                    SessionServiceController.onCommand(SessionCommand.PAUSE)
                }

                override fun onStop() {
                    SessionServiceController.onCommand(SessionCommand.END)
                    stopSession()
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                title = intent.getStringExtra(EXTRA_TITLE) ?: title
                techniqueId = intent.getStringExtra(EXTRA_TECHNIQUE_ID) ?: ""
                paused = false
                started = true
                mediaSession?.isActive = true
                requestAudioFocus()
                acquireWakeLock()
                startForegroundWith(buildNotification())
                updatePlaybackState()
                publishState()
            }
            ACTION_PAUSE -> {
                if (!started) { stopSelf(); return START_NOT_STICKY }
                applyPaused(true)
                SessionServiceController.onCommand(SessionCommand.PAUSE)
            }
            ACTION_RESUME -> {
                if (!started) { stopSelf(); return START_NOT_STICKY }
                requestAudioFocus()
                applyPaused(false)
                SessionServiceController.onCommand(SessionCommand.RESUME)
            }
            ACTION_STOP -> stopSession()
            // Null intent (a sticky-restart attempt) or unknown action
            // with no live session: there is nothing to resume — a
            // session only ever starts from an explicit user action
            // in the UI, so die instead of resurrecting.
            else -> if (!started) stopSelf()
        }
        // START_NOT_STICKY: if the system kills this service, it must
        // NOT be recreated. A breathing session is never resumed
        // behind the user's back.
        return START_NOT_STICKY
    }

    /**
     * The user swiped the app away from recents. This is terminal:
     * stop the engine, voice, bells and ambience, drop the
     * notification/MediaSession/WakeLock, and stop the service.
     * Combined with `android:stopWithTask="true"` in the manifest
     * and START_NOT_STICKY, nothing continues and nothing restarts.
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        ActiveSessionRegistry.terminateAll()
        stopSession()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        releaseWakeLock()
        abandonAudioFocus()
        mediaSession?.run { isActive = false; release() }
        mediaSession = null
        SessionServiceController.onServiceState(SessionServiceState.Idle)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ------------------------------------------------------------ internals

    private fun applyPaused(value: Boolean) {
        paused = value
        if (value) releaseWakeLock() else acquireWakeLock()
        if (started) {
            getSystemService(NotificationManager::class.java)
                .notify(NOTIFICATION_ID, buildNotification())
            updatePlaybackState()
            publishState()
        }
    }

    private fun stopSession() {
        started = false
        paused = false
        // Release everything here, not only in onDestroy: lock-screen
        // controls and the WakeLock must be gone the moment the
        // session ends, however it ended.
        releaseWakeLock()
        abandonAudioFocus()
        mediaSession?.run {
            setPlaybackState(
                PlaybackStateCompat.Builder()
                    .setState(
                        PlaybackStateCompat.STATE_STOPPED,
                        PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN, 0f
                    )
                    .build()
            )
            isActive = false
        }
        SessionServiceController.onServiceState(SessionServiceState.Idle)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun publishState() {
        SessionServiceController.onServiceState(
            SessionServiceState.Active(title, techniqueId, paused)
        )
    }

    private fun startForegroundWith(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 10,
            DeepLinks.session(this, techniqueId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val toggleAction = if (paused) ACTION_RESUME else ACTION_PAUSE
        val toggleLabel = if (paused) "Resume" else "Pause"
        val toggle = PendingIntent.getService(
            this, 11,
            Intent(this, SessionForegroundService::class.java).setAction(toggleAction),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val end = PendingIntent.getService(
            this, 12,
            Intent(this, SessionForegroundService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(
                if (paused) "Paused — your sitting is held gently."
                else "Your sitting is in progress."
            )
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            // Text-labelled actions: TalkBack reads these directly.
            .addAction(0, toggleLabel, toggle)
            .addAction(0, "End session", end)
        mediaSession?.let { session ->
            builder.setStyle(
                MediaStyle()
                    .setMediaSession(session.sessionToken)
                    .setShowActionsInCompactView(0, 1)
            )
            session.setMetadata(
                MediaMetadataCompat.Builder()
                    .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
                    .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, "Kriya Breathing")
                    .build()
            )
        }
        return builder.build()
    }

    private fun updatePlaybackState() {
        val state = if (paused) PlaybackStateCompat.STATE_PAUSED
        else PlaybackStateCompat.STATE_PLAYING
        mediaSession?.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setState(state, PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN, 1f)
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or
                        PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_PLAY_PAUSE or
                        PlaybackStateCompat.ACTION_STOP
                )
                .build()
        )
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID, "Session", NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps your sitting running and shows pause/end controls."
                setShowBadge(false)
            }
        )
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusListener)
                .setWillPauseWhenDucked(false)
                .build()
            focusRequest = request
            am.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN
            )
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { am.abandonAudioFocusRequest(it) }
            focusRequest = null
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(focusListener)
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(PowerManager::class.java)
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK, "KriyaBreathing:session"
        ).apply {
            setReferenceCounted(false)
            acquire(MAX_SESSION_MS)
        }
    }

    private fun releaseWakeLock() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
    }

    companion object {
        const val ACTION_START = "com.kriyabreathing.app.session.START"
        const val ACTION_PAUSE = "com.kriyabreathing.app.session.PAUSE"
        const val ACTION_RESUME = "com.kriyabreathing.app.session.RESUME"
        const val ACTION_STOP = "com.kriyabreathing.app.session.STOP"
        const val EXTRA_TITLE = "session_title"
        const val EXTRA_TECHNIQUE_ID = "session_technique_id"
        const val CHANNEL_ID = "session"
        const val NOTIFICATION_ID = 4301

        /** Safety cap: no sitting holds the CPU longer than 2 hours. */
        private const val MAX_SESSION_MS = 2 * 60 * 60 * 1000L
    }
}
