package com.example.hardemusic

import com.example.hardemusic.data.AppText
import android.app.*
import android.appwidget.*
import android.content.*
import android.graphics.Bitmap
import android.os.IBinder
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.example.hardemusic.data.Song
import com.example.hardemusic.viewmodel.MainViewModel.ViewModelBridge

class MusicWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ViewModelBridge.mainViewModel?.refreshWidget() ?: render(context, null, false, null)
    }

    companion object {
        fun render(context: Context, song: Song?, playing: Boolean, art: Bitmap?) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, MusicWidget::class.java))
            if (ids.isEmpty()) return
            val view = RemoteViews(context.packageName, R.layout.music_widget)
            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            fun open(action: String) = PendingIntent.getActivity(context, action.hashCode(),
                Intent(context, MainActivity::class.java).setAction(action)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP), flags)
            fun button(id: Int, command: String) {
                val request = if (song == null) open("widget.$command") else PendingIntent.getBroadcast(
                    context, command.hashCode(), Intent(context, MediaActionReceiver::class.java).setAction(command), flags)
                view.setOnClickPendingIntent(id, request)
            }
            view.setOnClickPendingIntent(R.id.widget_root, open("widget.open"))
            if (ViewModelBridge.mainViewModel == null) {
                val saved = context.getSharedPreferences("player_prefs", Context.MODE_PRIVATE)
                AppText.language = if (saved.getString("language", "Es") == "En") "En" else "Es"
            }
            view.setContentDescription(R.id.widget_play, if (playing) AppText.pause else AppText.play)
            view.setContentDescription(R.id.widget_prev, AppText.previousHint)
            view.setContentDescription(R.id.widget_next, AppText.next)
            view.setTextViewText(R.id.widget_title, song?.title ?: "HardMusic")
            view.setTextViewText(R.id.widget_artist, song?.artist ?: "")
            if (art != null) view.setImageViewBitmap(R.id.widget_cover, art)
            else view.setImageViewResource(R.id.widget_cover, R.drawable.ic_musicnote)
            view.setImageViewResource(R.id.widget_play, if (playing) R.drawable.ic_pause else R.drawable.ic_play)
            button(R.id.widget_play, if (playing) "ACTION_PAUSE" else "ACTION_PLAY")
            button(R.id.widget_prev, "ACTION_PREVIOUS")
            button(R.id.widget_next, "ACTION_NEXT")
            runCatching { manager.updateAppWidget(ids, view) }
        }
    }
}

// Only holds foreground status while the existing playback owner is active.
class MusicService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val helper = ViewModelBridge.notificationHelper
        val item = helper?.current ?: NotificationCompat.Builder(this, NotificationHelper.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_musicnote).setContentTitle("HardMusic").build()
        try {
            startForeground(NotificationHelper.NOTIFICATION_ID, item)
            helper?.service = this
            helper?.onPromoted(intent?.action)
            if (helper?.foreground != true) {
                stopForeground(if (helper?.current == null) STOP_FOREGROUND_REMOVE else STOP_FOREGROUND_DETACH)
                stopSelf(startId)
            }
        } catch (e: RuntimeException) {
            android.util.Log.w("HardMusic", "Foreground playback unavailable", e)
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }
    override fun onTaskRemoved(rootIntent: Intent?) {
        ViewModelBridge.mainViewModel?.dismissPlayback()
        stopSelf()
    }
    fun detach() {
        stopForeground(STOP_FOREGROUND_DETACH)
        stopSelf()
    }

    override fun onDestroy() {
        val helper = ViewModelBridge.notificationHelper
        if (helper?.service === this) helper.service = null
        super.onDestroy()
    }
}
