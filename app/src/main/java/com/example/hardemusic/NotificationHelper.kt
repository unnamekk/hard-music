package com.example.hardemusic

import com.example.hardemusic.data.AppText
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.support.v4.media.session.MediaSessionCompat
import androidx.core.app.NotificationCompat
import com.example.hardemusic.data.Song
import com.example.hardemusic.viewmodel.MainViewModel.ViewModelBridge

class NotificationHelper(
    private val context: Context,
    private val mediaSession: MediaSessionCompat
) {

    companion object {
        const val CHANNEL_ID = "media_playback_channel"
        const val NOTIFICATION_ID = 1
    }

    val contentIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
        context,
        0,
        contentIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    internal var current: android.app.Notification? = null
        private set
    internal var foreground = false
        private set

    private var pendingCommand: String? = null

    internal fun transport(action: String) {
        val owner = ViewModelBridge.mainViewModel ?: return
        pendingCommand = null
        // Android 15 requires a foreground owner before requesting audio focus.
        if (android.os.Build.VERSION.SDK_INT >= 35 && !foreground && !owner.playWhenReady &&
            owner.currentSong.value != null && (action == "ACTION_PLAY" || action == "ACTION_NEXT")
        ) {
            val request = Intent(context, MusicService::class.java).setAction(action)
            if (runCatching { context.startForegroundService(request) }.getOrNull() != null) {
                pendingCommand = action
                return
            }
        }
        owner.widgetCommand(action)
    }

    internal fun onPromoted(action: String?) {
        if (action == null || action != pendingCommand) return
        pendingCommand = null
        val owner = ViewModelBridge.mainViewModel ?: return
        foreground = true
        owner.widgetCommand(action)
        if (!owner.playWhenReady) foreground = false
    }

    internal var service: MusicService? = null

    private fun post() {
        current?.let { notification ->
            runCatching { notificationManager.notify(NOTIFICATION_ID, notification) }
                .onFailure { android.util.Log.w("HardMusic", "Notification unavailable", it) }
        }
    }

    fun showNotification(song: Song, isPlaying: Boolean, artwork: Bitmap? = null) {
        val mediaStyle = androidx.media.app.NotificationCompat.MediaStyle()
            .setMediaSession(mediaSession.sessionToken)
            .setShowActionsInCompactView(0, 1, 2)

        val playPauseAction = if (isPlaying) {
            NotificationCompat.Action(
                R.drawable.ic_pause,
                AppText.pause,
                createPendingIntent("ACTION_PAUSE")
            )
        } else {
            NotificationCompat.Action(
                R.drawable.ic_play,
                AppText.play,
                createPendingIntent("ACTION_PLAY")
            )
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(song.title)
            .setContentText(song.artist)
            .setContentIntent(pendingIntent)
            .setSmallIcon(R.drawable.ic_musicnote)
            .setLargeIcon(artwork)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(isPlaying)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setColor(com.example.hardemusic.ui.theme.MusicDesign.Accent.let { android.graphics.Color.rgb(it.red, it.green, it.blue) })
            .setDeleteIntent(createPendingIntent("ACTION_CLOSE"))
            .setStyle(mediaStyle)
            .addAction(
                NotificationCompat.Action(
                    R.drawable.ic_previous,
                    AppText.previousHint,
                    createPendingIntent("ACTION_PREVIOUS")
                )
            )
            .addAction(playPauseAction)
            .addAction(
                NotificationCompat.Action(
                    R.drawable.ic_next,
                    AppText.next,
                    createPendingIntent("ACTION_NEXT")
                )
            )
            .addAction(R.drawable.ic_close_player, AppText.localized("Cerrar", "Close"), createPendingIntent("ACTION_CLOSE"))
            .build()

        current = builder
        post()
        if (isPlaying && !foreground) {
            foreground = runCatching {
                context.startForegroundService(Intent(context, MusicService::class.java))
            }.isSuccess
        } else if (!isPlaying && foreground) {
            foreground = false
            service?.detach()
        }
    }

    fun cancelNotification() {
        pendingCommand = null
        current = null
        foreground = false
        context.stopService(Intent(context, MusicService::class.java))
        notificationManager.cancel(NOTIFICATION_ID)
    }

    private fun createPendingIntent(action: String): PendingIntent {
        val intent = Intent(context, MediaActionReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            action.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

}

class MediaActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val model = ViewModelBridge.mainViewModel
        if (model != null) ViewModelBridge.notificationHelper?.transport(action) ?: model.widgetCommand(action)
        else {
            context.getSystemService(NotificationManager::class.java).cancel(NotificationHelper.NOTIFICATION_ID)
            MusicWidget.render(context, null, false, null)
            if (action == "ACTION_PLAY") runCatching {
                context.startActivity(Intent(context, MainActivity::class.java)
                    .setAction("widget.ACTION_PLAY").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }
}

class NoisyAudioReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if (action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
            val viewModel = ViewModelBridge.mainViewModel ?: return
            if (viewModel.playWhenReady) {
                viewModel.togglePlayPause()
            }
        }
    }
}
