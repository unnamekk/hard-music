package com.example.hardemusic

import com.example.hardemusic.gui.notifyUser
import com.example.hardemusic.gui.NoticeKind
import androidx.activity.viewModels
import com.example.hardemusic.viewmodel.PlaylistViewModel
import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.support.v4.media.session.MediaSessionCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.example.hardemusic.gui.screens.WelcomeScreen
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.rememberNavController
import com.example.hardemusic.NotificationHelper.Companion.CHANNEL_ID
import com.example.hardemusic.data.AppText
import com.example.hardemusic.data.Song
import com.example.hardemusic.gui.MainLayout
import com.example.hardemusic.ui.theme.HardeMusicTheme
import com.example.hardemusic.viewmodel.MainViewModel
import com.example.hardemusic.viewmodel.MainViewModel.ViewModelBridge


@Suppress("DEPRECATION")
class MainActivity : ComponentActivity() {
    private val onboarding by lazy { getSharedPreferences("onboarding", MODE_PRIVATE) }
    private val audioPermission get() = if (Build.VERSION.SDK_INT >= 33)
        Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE

    private var access by mutableStateOf(LibraryAccess())
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshAccess(continueToLibrary = true)
    }
    private val settingsLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshAccess(continueToLibrary = true)
    }

    private lateinit var deleteSongLauncher: ActivityResultLauncher<IntentSenderRequest>
    internal val playlistModel: PlaylistViewModel by viewModels()

    private lateinit var viewModel: MainViewModel



    lateinit var notificationHelper: NotificationHelper

    private lateinit var mediaSession: MediaSessionCompat
    private lateinit var noisyReceiver: NoisyAudioReceiver

    private var retryEdit: (() -> Unit)? = null
    private val editSongLauncher =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            val retry = retryEdit
            retryEdit = null
            if (result.resultCode == RESULT_OK) retry?.invoke()
            else notifyUser(AppText.notEditionToast)
        }

    @SuppressLint("UnspecifiedRegisterReceiverFlag", "LocalContextConfigurationRead")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.example.hardemusic.ui.theme.MusicDesign.restore(this)
        enableEdgeToEdge()

        viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        createNotificationChannel(this)
        mediaSession = MediaSessionCompat(this, "HardeMusicSession")
        mediaSession.setFlags(
            MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
                    MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS
        )
        mediaSession.isActive = false
        notificationHelper = NotificationHelper(applicationContext, mediaSession)
        mediaSession.setSessionActivity(notificationHelper.pendingIntent)

        mediaSession.setCallback(object : MediaSessionCompat.Callback() {
            override fun onPlay() {
                notificationHelper.transport("ACTION_PLAY")
            }

            override fun onPause() {
                notificationHelper.transport("ACTION_PAUSE")
            }

            override fun onSkipToNext() {
                notificationHelper.transport("ACTION_NEXT")
            }

            override fun onSkipToPrevious() {
                ViewModelBridge.mainViewModel?.playPrevious()
            }

            override fun onStop() = viewModel.dismissPlayback()
            override fun onSeekTo(pos: Long) = viewModel.seekTo(pos.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt())
            override fun onCustomAction(action: String?, extras: Bundle?) {
                if (action == "ACTION_CLOSE") viewModel.dismissPlayback()
            }
        })

        ViewModelBridge.mainViewModel = viewModel
        ViewModelBridge.notificationHelper = notificationHelper
        ViewModelBridge.mediaSession = mediaSession

        viewModel.refreshControls()
        if (savedInstanceState == null) handleWidget(intent)
        refreshAccess()
        setContent {
            HardeMusicTheme {
                com.example.hardemusic.gui.NoticeHost()
                if (access.showWelcome) {
                    WelcomeScreen(access = access, onContinue = ::continueFromWelcome)
                } else {
                    val navController = rememberNavController()
                    androidx.compose.runtime.LaunchedEffect(viewModel) { viewModel.initializeLibrary(playlistModel) }
                    MainLayout(viewModel = viewModel, navController = navController)
                }
            }
        }

        deleteSongLauncher =
            registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
                val accepted = result.resultCode == RESULT_OK
                val removed = viewModel.completeDeletion(accepted)
                if (accepted) {
                    if (removed.isEmpty()) viewModel.loadSongs()
                    else playlistModel.removeFiles(removed)
                    ViewModelProvider(this)[com.example.hardemusic.viewmodel.AlbumsViewModel::class.java].loadAlbums()
                    notifyUser(AppText.deletedCount(removed.size), NoticeKind.SUCCESS)
                } else notifyUser(AppText.songNotDeletedToast)
            }

        noisyReceiver = NoisyAudioReceiver()
        val noisyFilter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        registerReceiver(noisyReceiver, noisyFilter)

    }

    override fun onDestroy() {
        if (!isChangingConfigurations) {
            viewModel.dismissPlayback()
            MusicWidget.render(this, null, false, null)
        }
        if (ViewModelBridge.mediaSession === mediaSession) {
            ViewModelBridge.mediaSession = null
            ViewModelBridge.notificationHelper = null
        }
        mediaSession.release()
        super.onDestroy()
        if (::noisyReceiver.isInitialized) {
            unregisterReceiver(noisyReceiver)
        }
    }

    override fun onStop() {
        viewModel.checkpoint()
        super.onStop()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        handleWidget(intent)
    }

    private fun handleWidget(intent: android.content.Intent?) {
        val action = intent?.action ?: return
        if (action in listOf("widget.ACTION_PLAY", "widget.ACTION_NEXT", "widget.ACTION_PREVIOUS")) {
            viewModel.widgetCommand(action.removePrefix("widget."))
        }
    }

    private fun hasPermission(name: String) =
        ContextCompat.checkSelfPermission(this, name) == PackageManager.PERMISSION_GRANTED

    override fun onResume() {
        super.onResume()
        refreshAccess()
    }

    private fun refreshAccess(continueToLibrary: Boolean = false) {
        val granted = hasPermission(audioPermission)
        if (continueToLibrary && granted) {
            onboarding.edit().putBoolean("complete", true).apply()
        }
        val asked = onboarding.getBoolean("requested_$audioPermission", false)
        access = LibraryAccess(
            audioGranted = granted,
            completed = onboarding.getBoolean("complete", false),
            audioRequested = asked,
            needsSettings = !granted && asked && !shouldShowRequestPermissionRationale(audioPermission),
            offerNotifications = Build.VERSION.SDK_INT >= 33 &&
                !hasPermission(Manifest.permission.POST_NOTIFICATIONS)
        )
    }

    private fun continueFromWelcome(enableNotifications: Boolean) {
        if (access.needsSettings) {
            settingsLauncher.launch(android.content.Intent(
                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.fromParts("package", packageName, null)
            ))
            return
        }
        val missing = buildList {
            if (!access.audioGranted) {
                onboarding.edit().putBoolean("requested_$audioPermission", true).apply()
                add(audioPermission)
            }
            if (Build.VERSION.SDK_INT >= 33 && access.offerNotifications && enableNotifications) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (missing.isEmpty()) refreshAccess(continueToLibrary = true)
        else permissionLauncher.launch(missing.toTypedArray())
    }

    @RequiresApi(Build.VERSION_CODES.R)
    fun requestEditPermission(songs: List<Song>, retry: () -> Unit) {
        if (retryEdit != null) return
        try {
            val intent = MediaStore.createWriteRequest(contentResolver, songs.map { it.uri }.distinct())
            notifyUser(AppText.requiredPermissionToast, NoticeKind.PERMISSION)
            retryEdit = retry
            editSongLauncher.launch(IntentSenderRequest.Builder(intent.intentSender).build())
        } catch (e: Exception) {
            retryEdit = null
            notifyUser(AppText.errorPermissionToast)
        }
    }

    fun requestDeletion(songs: List<Song>) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            notifyUser(AppText.deleteDevice11Option)
            return
        }
        val uris = songs.mapTo(linkedSetOf()) { it.uri }
        if (uris.size > 2000 || !viewModel.beginDeletion(uris)) {
            notifyUser(AppText.deletionUnavailable)
            return
        }
        try {
            val intent = MediaStore.createDeleteRequest(contentResolver, uris)
            deleteSongLauncher.launch(IntentSenderRequest.Builder(intent.intentSender).build())
        } catch (e: Exception) {
            viewModel.completeDeletion(false)
            notifyUser(AppText.songNotDeletedToast)
        }
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                AppText.player,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = AppText.controls
            }

            val manager = context.getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
}
