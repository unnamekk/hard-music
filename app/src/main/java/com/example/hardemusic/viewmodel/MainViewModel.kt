package com.example.hardemusic.viewmodel

import com.example.hardemusic.gui.notifyUser
import com.example.hardemusic.gui.NoticeKind
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.example.hardemusic.data.SleepPlan
import com.example.hardemusic.data.M4aIssue
import com.example.hardemusic.data.EditPlan
import com.example.hardemusic.data.ListeningStore
import com.example.hardemusic.R
import com.example.hardemusic.MusicWidget
import android.os.SystemClock
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import android.annotation.SuppressLint
import android.app.Application
import android.app.RecoverableSecurityException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.annotation.RequiresApi
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.hardemusic.MainActivity
import com.example.hardemusic.NotificationHelper
import com.example.hardemusic.data.AppText
import com.example.hardemusic.data.DayEntry
import com.example.hardemusic.data.HistoryStorage
import com.example.hardemusic.data.MonthEntry
import com.example.hardemusic.data.Song
import com.example.hardemusic.data.Mp3Editor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month
import java.time.Year
import java.time.ZoneId


class MainViewModel(application: Application) : AndroidViewModel(application) {

    object ViewModelBridge {
        var mainViewModel: MainViewModel? = null

        @SuppressLint("StaticFieldLeak")
        var notificationHelper: NotificationHelper? = null
        var mediaSession: MediaSessionCompat? = null
    }

    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong

    private val previousButton = PreviousButton()
    private var mediaPlayer: MediaPlayer? = null
    private val currentIndex get() = _currentIndex.value

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private val _currentDuration = MutableStateFlow(0)
    val currentDuration: StateFlow<Int> = _currentDuration

    private val _currentPosition = MutableStateFlow(0)
    val currentPosition: StateFlow<Int> = _currentPosition

    private val _allHistory = MutableStateFlow<List<Song>>(emptyList())
    val historyToday: StateFlow<List<Song>> = _allHistory
        .map { list ->
            val today = LocalDate.now()
            list
                .filter { it.timestamp.toLocalDate() == today }
                .sortedByDescending { it.timestamp }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.Companion.Eagerly,
            emptyList()
        )

    private val historyStorage = HistoryStorage(application)

    private val _selectedSongsForDay = MutableStateFlow<List<Song>>(emptyList())
    val selectedSongsForDay = _selectedSongsForDay.asStateFlow()

    private val _selectedSongs = MutableStateFlow<List<Song>>(emptyList())
    val selectedSongs = _selectedSongs.asStateFlow()
    internal val selectedIds = selectedSongs.map<List<Song>, Set<Uri>> { songs -> songs.mapTo(hashSetOf()) { it.uri } }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000, 0), emptySet<Uri>())

    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode = _isSelectionMode.asStateFlow()

    val _songs = MutableStateFlow<List<Song>>(emptyList())

    private var currentAlbumSongs: List<Song> = emptyList()

    private val _shuffleMode = MutableStateFlow(false)
    val shuffleMode: StateFlow<Boolean> = _shuffleMode

    private var queueJob: Job? = null
    private var playerJob: Job? = null
    private var artworkJob: Job? = null
    private val fileAccess = Mutex()
    private val historyLock = Mutex()
    internal val listening = ListeningStore(application)
    internal val sound = Sound(application)
    private val transition = Transition(sound, viewModelScope, fileAccess)
    private val timer = MutableStateFlow<SleepPlan?>(null)
    internal val sleep: StateFlow<SleepPlan?> = timer
    private var sleepJob: Job? = null

    internal fun setSleep(minutes: Int?) {
        sleepJob?.cancel()
        sleepJob = null
        if (timer.value?.atEnd == true || minutes == 0) transition.reset()
        val plan = minutes?.let { SleepPlan(it.coerceIn(0, 180), SystemClock.elapsedRealtime()) }
        timer.value = plan
        if (plan != null && !plan.atEnd) sleepJob = viewModelScope.launch {
            delay(plan.remaining(SystemClock.elapsedRealtime()))
            if (timer.value === plan) checkSleep()
        }
    }

    private fun checkSleep(completed: Boolean = false): Boolean {
        val plan = timer.value ?: return false
        if (!plan.due(SystemClock.elapsedRealtime(), completed)) return false
        setSleep(null)
        cancelOrder()
        transition.reset()
        if (completed) {
            playWhenReady = false
            _isPlaying.value = false
            _currentSong.value?.let(listening::begin)
            abandonFocus()
            seekTo(0)
            refreshControls(false)
        } else if (playWhenReady) togglePlayPause()
        return true
    }

    private var dismissed = true
    private var widgetAction: String? = null
    private var savedAt = 0L
    private val audioManager = application.getSystemService(android.media.AudioManager::class.java)
    private val focus = android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(android.media.AudioAttributes.Builder()
            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC).build())
        .setOnAudioFocusChangeListener { change ->
            if (change < 0 && change != android.media.AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK &&
                playWhenReady) togglePlayPause()
        }.build()
    private var hasFocus = false
    private fun requestFocus(): Boolean {
        if (!hasFocus) hasFocus = runCatching {
            audioManager.requestAudioFocus(focus) == android.media.AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }.getOrDefault(false)
        return hasFocus
    }
    private fun abandonFocus() {
        if (hasFocus) audioManager.abandonAudioFocusRequest(focus)
        hasFocus = false
    }

    fun options(seconds: Int, gapless: Boolean) {
        transition.reset()
        sound.configure(seconds, gapless)
    }

    fun checkpoint() {
        if (mediaPlayer == null) return
        saveCurrentPlaybackState()
        listening.tick(_isPlaying.value, _currentDuration.value, true)
    }

    fun dismissPlayback() {
        setSleep(null)
        cancelOrder()
        widgetAction = null
        transition.reset()
        dismissed = true
        if (playWhenReady) togglePlayPause()
        checkpoint()
        ViewModelBridge.mediaSession?.isActive = false
        ViewModelBridge.notificationHelper?.cancelNotification()
        refreshWidget()
    }

    fun widgetCommand(action: String) {
        if (_currentSong.value == null) {
            if (action == "ACTION_CLOSE" || action == "ACTION_PAUSE") {
                widgetAction = null
                return
            }
            widgetAction = action
            if (_libraryReady.value && songsList.value.isNotEmpty() && queueJob?.isActive != true) {
                if (action in listOf("ACTION_PLAY", "ACTION_PREVIOUS", "ACTION_NEXT")) {
                    widgetAction = null
                    playFrom(songsList.value.first())
                }
            }
            return
        }
        when (action) {
            "ACTION_PLAY" -> if (!playWhenReady) togglePlayPause()
            "ACTION_PAUSE" -> if (playWhenReady) togglePlayPause()
            "ACTION_NEXT" -> playNext()
            "ACTION_PREVIOUS" -> playPrevious()
            "ACTION_CLOSE" -> dismissPlayback()
        }
    }

    fun refreshWidget() = MusicWidget.render(getApplication(), _currentSong.value, _isPlaying.value, notificationArt)

    fun refreshControls(metadataChanged: Boolean = true) {
        val song = _currentSong.value ?: return
        val session = ViewModelBridge.mediaSession
        publishPlaybackState(_isPlaying.value, _currentPosition.value)
        if (session != null && session.isActive == dismissed) session.isActive = !dismissed
        if (metadataChanged) session?.setMetadata(MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, song.title)
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, song.artist)
            .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, _currentDuration.value.toLong())
            .putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, notificationArt).build())
        if (!dismissed) ViewModelBridge.notificationHelper?.showNotification(song, _isPlaying.value, notificationArt)
        refreshWidget()
    }
    var playWhenReady = false
        private set
    private var notificationArt: Bitmap? = null
    // Null means loading. A resolved cover can legitimately have no image.
    internal data class Cover(val image: Bitmap?, val thumbnail: Bitmap?, val title: String)
    private val _artwork = MutableStateFlow<Cover?>(null)
    internal val artwork = _artwork.asStateFlow()
    private var pendingPosition = 0
    private var orderVersion = 0L
    var pendingDeletion: Set<Uri> = emptySet()
        private set

    private val _repeatMode = MutableStateFlow(0)
    val repeatMode: StateFlow<Int> = _repeatMode

    private val preferences =
        getApplication<Application>().getSharedPreferences("player_prefs", Context.MODE_PRIVATE)

    internal var haptics by androidx.compose.runtime.mutableStateOf(preferences.getBoolean("haptics", true))
        private set
    fun changeHaptics(value: Boolean) {
        haptics = value
        preferences.edit { putBoolean("haptics", value) }
    }

    private val _hasNowPlayingBarAppeared = MutableStateFlow(false)
    val hasNowPlayingBarAppeared: StateFlow<Boolean> = _hasNowPlayingBarAppeared

    private val _playbackQueue = MutableStateFlow<List<Song>>(emptyList())
    val playbackQueue: StateFlow<List<Song>> = _playbackQueue

    private val currentPlaybackQueue: List<Song>
        get() = _playbackQueue.value



    private val _currentIndex = MutableStateFlow(-1)
    val currentIndexFlow: StateFlow<Int> = _currentIndex

    private var currentContextSongs: List<Song>? = null
    private var currentArtistName: String? = null

    private val _editingSongs = MutableStateFlow<List<Song>>(emptyList())
    val editingSongs: StateFlow<List<Song>> = _editingSongs


    private val _editingSong = MutableStateFlow<Song?>(null)
    val editingSong: StateFlow<Song?> = _editingSong

    private var currentPlaylistName: String? = null

    private val _excludeWhatsApp = MutableStateFlow(
        preferences.getBoolean("exclude_whatsapp", false)
    )

    val excludeWhatsApp: StateFlow<Boolean> = _excludeWhatsApp

    private val _libraryReady = MutableStateFlow(false)
    val libraryReady: StateFlow<Boolean> = _libraryReady
    val songsList: StateFlow<List<Song>> = _songs
        .map { list -> list.sortedBy { it.title.lowercase() } }
        .flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            emptyList()
        )

    private var initialized = false
    private var editingUri: Uri? = null
    private var saving = false

    private var playlistSource: StateFlow<List<com.example.hardemusic.data.Playlist>>? = null

    fun initializeLibrary(model: PlaylistViewModel) {
        playlistSource = model.playlists
        if (initialized) return
        initialized = true
        loadSongs()
        viewModelScope.launch {
            songsList.first { it.isNotEmpty() }
            if (preferences.getString("last_context", null) == "playlist") model.ready.first { it }
            if (_currentSong.value == null && queueJob?.isActive != true) restoreLastPlaybackState()
        }
    }

    init {
        loadHistoryFromStorage()
        ViewModelBridge.mainViewModel = this
        _shuffleMode.value = preferences.getBoolean("shuffle_mode", false)
        _repeatMode.value = preferences.getInt("repeat_mode", 0)

        val savedLang = preferences.getString("language", "Es") ?: "Es"
        AppText.language = if (savedLang == "En") "En" else "Es"


    }

    fun markNowPlayingBarAsAppeared() {
        _hasNowPlayingBarAppeared.value = true
    }

    fun markNowPlayingBarAsNotAppeared() {
        _hasNowPlayingBarAppeared.value = false
    }

    fun setExcludeWhatsApp(exclude: Boolean) {
        _excludeWhatsApp.value = exclude
        preferences.edit().putBoolean("exclude_whatsapp", exclude).apply()
        loadSongs()
    }

    fun setLanguage(langCode: String) {
        if (langCode == AppText.language || (langCode != "Es" && langCode != "En")) return
        AppText.language = langCode
        preferences.edit().putString("language", langCode).apply()
        if (currentSong.value == null) refreshWidget() else refreshControls(metadataChanged = false)
    }

    fun toggleSelection(song: Song) {
        val current = _selectedSongs.value.toMutableList()
        if (current.any { it.uri == song.uri }) {
            current.removeAll { it.uri == song.uri }
        } else {
            current.add(song)
        }
        _selectedSongs.value = current
        _isSelectionMode.value = current.isNotEmpty()
    }

    fun startSelection(song: Song) {
        if (!_isSelectionMode.value) {
            _isSelectionMode.value = true
            _selectedSongs.value = listOf(song)
        }
    }

    fun clearSelection() {
        _selectedSongs.value = emptyList()
        _isSelectionMode.value = false
    }

    fun selectAll(songs: List<Song>) {
        _selectedSongs.value = songs.distinctBy { it.uri }
        _isSelectionMode.value = songs.isNotEmpty()
    }

    private var loadJob: kotlinx.coroutines.Job? = null

    fun loadSongs() {
        loadJob?.cancel()
        covers.evictAll()
        loadJob = viewModelScope.launch {
            try {
                _songs.value = withContext(Dispatchers.IO) { querySongs() }
            } catch (_: SecurityException) {
                _songs.value = emptyList()
            }
            songsList.first { it.size == _songs.value.size }
            _libraryReady.value = true
        }
    }

    private fun querySongs(): List<Song> {
        val resolver = getApplication<Application>().contentResolver
        val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM_ID, MediaStore.Audio.Media.DATE_ADDED, MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.ALBUM_ARTIST, MediaStore.Audio.Media.YEAR, MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DATA, MediaStore.Audio.Media.DURATION, MediaStore.Audio.Media.IS_MUSIC,
            MediaStore.Audio.Media.MIME_TYPE, MediaStore.Audio.Media.SIZE
        ) + if (Build.VERSION.SDK_INT >= 30) arrayOf("genre", "bitrate") else emptyArray<String>()
        val cursor = try { resolver.query(uri, projection, null, null, null) }
        catch (_: IllegalArgumentException) {
            resolver.query(uri, projection.filterNot { it == "genre" || it == "bitrate" }.toTypedArray(), null, null, null)
        }

        val loadedSongs = mutableListOf<Song>()

        cursor?.use {
            val genre = it.getColumnIndex("genre")
            val bitrate = it.getColumnIndex("bitrate")
            val size = it.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val mime = it.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val musicColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_MUSIC)
            val durationColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val pathColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val titleColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val albumIdColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val dateAddedColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val trackColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val albumArtistColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ARTIST)
            val yearColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val albumColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)

            while (it.moveToNext()) {
                val id = it.getLong(idColumn)
                val songUri = Uri.withAppendedPath(uri, id.toString())
                val title = it.getString(titleColumn).orEmpty()
                val artist = it.getString(artistColumn).orEmpty()
                val rawTrackNumber = it.getInt(trackColumn)
                val albumArtist = it.getString(albumArtistColumn)
                val year = it.getInt(yearColumn)
                val trackNumber = rawTrackNumber % 1000
                val albumName = it.getString(albumColumn)
                val path = it.getString(pathColumn).orEmpty()

                val dateAddedSeconds = it.getLong(dateAddedColumn)
                val timestamp = LocalDateTime.ofInstant(
                    Instant.ofEpochSecond(dateAddedSeconds),
                    ZoneId.systemDefault()
                )

                val albumId = it.getLong(albumIdColumn)

                if (_excludeWhatsApp.value && path.contains("WhatsApp/Media/WhatsApp Audio")) {
                    continue
                }

                val albumArtUri = "content://media/external/audio/albumart/$albumId".toUri()
                val ms = it.getLong(durationColumn)
                val rate = if (bitrate >= 0) it.getLong(bitrate) / 1000 else 0
                val format = path.substringAfterLast('.', "").takeIf { ext -> ext.length in 2..5 }
                    ?.uppercase() ?: it.getString(mime)?.substringAfterLast('/')?.uppercase().orEmpty()
                val quality = when {
                    rate > 0 -> "$format · $rate kbps"
                    ms > 0 && it.getLong(size) > 0 -> format + " · ≈" + it.getLong(size) * 8 / ms + " kbps"
                    else -> format
                }
                loadedSongs.add(
                    Song(
                        title,
                        artist,
                        songUri,
                        timestamp,
                        albumArtUri,
                        trackNumber = trackNumber,
                        albumId = albumId,
                        albumArtist = albumArtist,
                        year = year,
                        albumName = albumName,
                        durationMs = ms,
                        genre = if (genre >= 0) it.getString(genre) else null, quality = quality,
                        isMusic = it.getInt(musicColumn) != 0,
                        path=path
                    )
                )
            }
        }
        return loadedSongs
    }

    fun togglePlayPause() {
        if (_currentSong.value == null) return
        playWhenReady = !playWhenReady
        val player = mediaPlayer ?: return
        if (playWhenReady && !requestFocus()) {
            playWhenReady = false
            notifyUser(AppText.playbackError)
            return
        }
        if (playWhenReady) {
            dismissed = false
            player.start()
        } else {
            transition.pause()
            player.pause()
        }
        _isPlaying.value = playWhenReady
        _currentPosition.value = player.currentPosition
        refreshControls(metadataChanged = false)
        if (playWhenReady) recordHistory(_currentSong.value ?: return) else abandonFocus()
        checkpoint()
    }

    fun setEditingSong(song: Song) {
        val fullSong = _songs.value.find { it.uri == song.uri } ?: song
        _editingSong.value = fullSong
    }

    private fun cancelOrder() {
        orderVersion++
        queueJob?.cancel()
    }

    private fun releasePlayer() {
        transition.reset()
        listening.finish()
        playerJob?.cancel()
        artworkJob?.cancel()
        previousButton.reset()
        mediaPlayer?.setOnCompletionListener(null)
        mediaPlayer?.release()
        mediaPlayer = null
        notificationArt = null
        _isPlaying.value = false
    }

    private fun goTo(index: Int, autoplay: Boolean = true, prepared: MediaPlayer? = null, position: Int = 0) {
        val song = currentPlaybackQueue.getOrNull(index) ?: return
        if (timer.value?.atEnd == true && _currentSong.value?.uri != song.uri) setSleep(null)
        _currentIndex.value = index
        _currentSong.value = song
        playMedia(position = position, autoplay = autoplay, ready = prepared)
    }

    fun stopPlaybackCompletely() {
        setSleep(null)
        cancelOrder()
        releasePlayer()
        abandonFocus()
        playWhenReady = false
        _currentPosition.value = 0
        _currentDuration.value = 0
        currentPlaylistName = null
        publishPlaybackState(false, 0)
        ViewModelBridge.mediaSession?.setMetadata(null)
        ViewModelBridge.notificationHelper?.cancelNotification()
        _artwork.value = null
        _currentSong.value = null
        sound.release()
        dismissed = true
        ViewModelBridge.mediaSession?.isActive = false
        refreshWidget()
        _isPlaying.value = false
        _currentIndex.value = -1

        _playbackQueue.value = emptyList()

        currentContextSongs = null
        currentAlbumSongs = emptyList()
        currentArtistName = null

        preferences.edit {
            listOf("last_song_uri", "last_song_title", "last_song_artist", "last_song_album_art_uri",
                "last_position", "last_album_id", "last_context", "last_artist_name",
                "last_playlist_name").forEach { remove(it) }
        }
    }


    fun playRandomSong(
        source: List<Song>? = null, artistName: String? = null, contextType: String? = null
    ) {
        val list = source ?: songsList.value
        if (list.isEmpty()) return
        var pick = list.indices.random()
        if (list.size > 1 && list[pick].uri == currentSong.value?.uri) pick = (pick + 1) % list.size
        startQueue(list[pick], source, artistName, contextType, null, autoplay = true, random = true)
    }

    private fun publishPlaybackState(playing: Boolean, position: Int) {
        val state = if (playing) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED
        ViewModelBridge.mediaSession?.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackStateCompat.ACTION_SEEK_TO or PlaybackStateCompat.ACTION_STOP
                )
                .addCustomAction("ACTION_CLOSE", AppText.localized("Cerrar", "Close"), R.drawable.ic_close_player)
                .setState(state, position.toLong(), if (playing) 1f else 0f)
                .build()
        )
    }

    fun playPrevious() {
        if (currentSong.value == null) return
        cancelOrder()
        when (previousButton.press(android.os.SystemClock.elapsedRealtime(), currentIndex > 0)) {
            PreviousButton.Action.RESTART -> {
                transition.reset()
                pendingPosition = 0
                mediaPlayer?.seekTo(0L, MediaPlayer.SEEK_CLOSEST_SYNC)
                _currentPosition.value = 0
                saveCurrentPlaybackState(0)
                publishPlaybackState(_isPlaying.value, 0)
            }
            PreviousButton.Action.PREVIOUS -> goTo(currentIndex - 1, playWhenReady)
        }
    }

    fun playNext() = advance(completed = false)

    private fun advance(completed: Boolean) {
        if (currentPlaybackQueue.isEmpty()) return
        if (completed && checkSleep(true)) return
        if (!completed) {
            if (_isPlaying.value) listening.skip()
            cancelOrder()
        }
        val next = QueueOrder.next(currentIndex, currentPlaybackQueue.size, repeatMode.value, completed)
        if (next != null) {
            val ready = if (completed) transition.take(currentPlaybackQueue[next].uri) else null
            goTo(next, if (completed) playWhenReady else true, ready)
        }
        else if (completed && queueJob?.isActive == true) {
            // A new order is being built. Do not let completion cancel the new selection.
            val pending = queueJob
            val old = mediaPlayer
            viewModelScope.launch {
                pending?.join()
                if (old === mediaPlayer && old != null) advance(true)
            }
        } else stopPlaybackCompletely()
    }

    private fun playMedia(position: Int = 0, autoplay: Boolean = true, reopening: Boolean = false, ready: MediaPlayer? = null) {
        releasePlayer()
        val song = currentSong.value ?: return
        playWhenReady = autoplay
        pendingPosition = position
        _currentPosition.value = position
        _currentDuration.value = 0
        if (song.uri == editingUri) { ready?.release(); return }
        playerJob = viewModelScope.launch {
            var prepared: MediaPlayer? = ready
            try {
                // Hold the same lock during file rewrites. Release a cancelled result even if
                // the blocking Android prepare call finishes after the next tap.
                if (prepared == null) withContext(Dispatchers.IO) {
                    fileAccess.withLock {
                        prepared = sound.create(song.uri)
                    }
                }
                val player = prepared ?: error("Cannot open audio")
                _currentDuration.value = player.duration.coerceAtLeast(0)
                sound.attach(player)
                _currentPosition.value = if (ready != null) player.currentPosition else pendingPosition.coerceIn(0, _currentDuration.value)
                if (ready == null && _currentPosition.value > 0) player.seekTo(_currentPosition.value.toLong(), MediaPlayer.SEEK_CLOSEST)
                player.setOnCompletionListener { if (it === mediaPlayer) advance(true) }
                player.setOnErrorListener { failed, _, _ ->
                    if (failed === mediaPlayer) playbackFailed()
                    true
                }
                mediaPlayer = player
                prepared = null
                if (playWhenReady && !requestFocus()) {
                    playWhenReady = false
                    notifyUser(AppText.playbackError)
                }
                if (playWhenReady) {
                    dismissed = false
                    if (!player.isPlaying) player.start()
                } else if (player.isPlaying) player.pause()
                listening.begin(song)
                listening.tick(playWhenReady, player.duration)
                _isPlaying.value = playWhenReady
                publishTrack(song)
                saveCurrentPlaybackState(_currentPosition.value)
                if (!reopening && playWhenReady) recordHistory(song)
                widgetAction?.let { widgetAction = null; widgetCommand(it) }
                while (mediaPlayer === player) {
                    if (!_isPlaying.value) _isPlaying.first { it }
                    if (checkSleep()) continue
                    var interval = 400L
                    val playing = player.isPlaying
                    if (playing) {
                        val pos = player.currentPosition
                        val left = _currentDuration.value - pos
                        if (!saving && timer.value?.atEnd != true && left <= sound.fade * 1000 + 8000) {
                            val next = QueueOrder.next(currentIndex, currentPlaybackQueue.size, repeatMode.value, true)
                            if (next != null) {
                                transition.tick(player, left, currentPlaybackQueue[next].uri)
                                if (sound.fade > 0 && left <= sound.fade * 1000 + 500) interval = 40L
                            }
                        }
                        if (kotlin.math.abs(_currentPosition.value - pos) >= 250) _currentPosition.value = pos
                        if (SystemClock.elapsedRealtime() - savedAt >= 3000) saveCurrentPlaybackState()
                    }
                    listening.tick(playing, _currentDuration.value)
                    delay(interval)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("HardMusic", "Playback failed", e)
                playbackFailed()
            } finally {
                prepared?.release()
            }
        }
    }

    private fun playbackFailed() {
        stopPlaybackCompletely()
        notifyUser(AppText.playbackError)
    }

    private fun publishTrack(song: Song) {
        fun publish(cover: Cover) {
            _artwork.value = cover
            notificationArt = cover.thumbnail
            refreshControls()
        }
        covers.get(song.uri)?.let { publish(it); return }
        // Keep the previous frame until the new image (or confirmed fallback) is ready.
        refreshControls()
        artworkJob = viewModelScope.launch {
            val cover = withContext(Dispatchers.IO) {
                val full = loadAlbumArt(song)
                val thumbnail = full?.let {
                    val scale = minOf(1f, 256f / maxOf(it.width, it.height))
                    Bitmap.createScaledBitmap(it, (it.width * scale).toInt().coerceAtLeast(1),
                        (it.height * scale).toInt().coerceAtLeast(1), true)
                }
                Cover(full, thumbnail, song.title)
            }
            if (currentSong.value?.uri == song.uri) {
                covers.put(song.uri, cover)
                if (cover.image == null) _artwork.value = cover else publish(cover)
            }
        }
    }

    private fun recordHistory(song: Song) {
        if (_allHistory.value.any { it.uri == song.uri && it.timestamp.toLocalDate() == LocalDate.now() }) return
        _allHistory.value = _allHistory.value + song.copy(timestamp = LocalDateTime.now())
        persistHistory()
    }

    private fun persistHistory() {
        viewModelScope.launch(Dispatchers.IO) { historyLock.withLock { historyStorage.saveHistory(_allHistory.value) } }
    }

    fun playFrom(
        song: Song, albumSongs: List<Song>? = null, artistName: String? = null,
        contextType: String? = null, playlistName: String? = null, autoplay: Boolean = true
    ) = startQueue(song, albumSongs, artistName, contextType, playlistName, autoplay, shuffleMode.value)

    private fun startQueue(
        song: Song, source: List<Song>?, artist: String?, type: String?, playlist: String?,
        autoplay: Boolean, random: Boolean, reorderOnly: Boolean = false, position: Int = 0
    ) {
        val items = source ?: songsList.value
        if (items.isEmpty() || song.uri == editingUri) return
        cancelOrder()
        val version = orderVersion
        queueJob = viewModelScope.launch {
            val (order, index) = withContext(Dispatchers.Default) {
                val ordered = when {
                    random || source == null || type == "playlist" -> items
                    type == "ordered" -> items
                    type == "album" -> items.sortedBy { it.trackNumber ?: Int.MAX_VALUE }
                    else -> items.sortedBy { it.title.lowercase() }
                }
                val anchor = ordered.indexOfFirst { it.uri == song.uri }
                if (random) QueueOrder.shuffled(ordered, anchor) to 0 else ordered to anchor
            }
            if (version != orderVersion || index < 0 || order[index].uri != song.uri) return@launch
            if (reorderOnly && currentSong.value?.uri != song.uri) return@launch
            currentContextSongs = source
            currentAlbumSongs = if (type == "album") source.orEmpty() else emptyList()
            currentArtistName = artist.takeIf { type == "artist" }
            currentPlaylistName = playlist.takeIf { type == "playlist" }
            transition.reset()
            _playbackQueue.value = order
            if (reorderOnly) {
                _currentIndex.value = index
            } else goTo(index, autoplay, position = position)
        }
    }

    fun playFromQueue(song: Song, index: Int = -1) {
        cancelOrder()
        goTo(if (currentPlaybackQueue.getOrNull(index)?.uri == song.uri) index
            else currentPlaybackQueue.indexOfFirst { it.uri == song.uri })
    }

    fun enqueueNext(song: Song) {
        if (currentIndex !in currentPlaybackQueue.indices) return
        cancelOrder()
        transition.reset()
        val queue = currentPlaybackQueue.toMutableList()
        queue.add(currentIndex + 1, song)
        _playbackQueue.value = queue
        notifyUser(AppText.songQueueToast, NoticeKind.SUCCESS)
    }

    fun updatePlaylistContext(changes: Map<String, String?>) {
        val name = currentPlaylistName ?: return
        if (name !in changes) return
        currentPlaylistName = changes[name]
        saveCurrentPlaybackState()
    }

    fun toggleShuffleMode() {
        transition.reset()
        val enabled = !_shuffleMode.value
        _shuffleMode.value = enabled
        preferences.edit { putBoolean("shuffle_mode", enabled) }
        val song = currentSong.value ?: return
        val type = when {
            currentPlaylistName != null -> "playlist"
            currentArtistName != null -> "artist"
            currentAlbumSongs.isNotEmpty() -> "album"
            else -> null
        }
        startQueue(song, currentContextSongs, currentArtistName, type, currentPlaylistName,
            playWhenReady, enabled, reorderOnly = true)
    }

    fun toggleRepeatMode() {
        transition.reset()
        _repeatMode.value = (_repeatMode.value + 1) % 3
        preferences.edit { putInt("repeat_mode", _repeatMode.value) }
    }

    fun seekTo(requested: Int) {
        val position = requested.coerceIn(0, _currentDuration.value.coerceAtLeast(0))
        previousButton.reset()
        transition.reset()
        pendingPosition = position
        mediaPlayer?.seekTo(position.toLong(), MediaPlayer.SEEK_CLOSEST)
        _currentPosition.value = position
        publishPlaybackState(_isPlaying.value, position)
        saveCurrentPlaybackState(position)
    }

    private fun saveCurrentPlaybackState(at: Int? = null) {
        val song = _currentSong.value ?: return
        val position = at ?: mediaPlayer?.currentPosition ?: pendingPosition
        savedAt = SystemClock.elapsedRealtime()

        preferences.edit().apply {
            putString("last_song_uri", song.uri.toString())
            putInt("last_position", position)

            putString(
                "last_context", when {
                    currentPlaylistName != null -> "playlist"
                    currentArtistName != null -> "artist"
                    !currentAlbumSongs.isNullOrEmpty() -> "album"
                    else -> "none"
                }
            )
            putString("last_artist_name", currentArtistName)
            putString("last_playlist_name", currentPlaylistName)

            apply()
        }
    }

    private fun restoreLastPlaybackState() {
        val uriString = preferences.getString("last_song_uri", null)
        val saved = songsList.value.firstOrNull { it.uri.toString() == uriString }
        if (saved == null) {
            val action = widgetAction
            widgetAction = null
            if (action in listOf("ACTION_PLAY", "ACTION_PREVIOUS", "ACTION_NEXT")) playFrom(songsList.value.first())
            return
        }
        val type = preferences.getString("last_context", null)
        val artist = preferences.getString("last_artist_name", null)
        val playlist = preferences.getString("last_playlist_name", null)
        val source = when (type) {
            "playlist" -> playlistSource?.value?.find { it.name == playlist }?.songs
            "album" -> saved.albumId?.let { id -> songsList.value.filter { it.albumId == id } }
            "artist" -> songsList.value.filter { it.artist == saved.artist }
            else -> null
        }
        val queue = source?.takeIf { list -> list.any { it.uri == saved.uri } }
        val position = preferences.getInt("last_position", 0).coerceAtLeast(0)
        startQueue(saved, queue, artist, type.takeIf { queue != null }, playlist,
            autoplay = false, random = shuffleMode.value, position = position)
    }

    private val covers = object : android.util.LruCache<Uri, Cover>(8 * 1024 * 1024) {
        override fun sizeOf(key: Uri, value: Cover): Int {
            val full = value.image ?: return 4096
            return full.allocationByteCount + if (full === value.thumbnail) 0 else value.thumbnail?.allocationByteCount ?: 0
        }
    }

    private fun loadAlbumArt(song: Song): Bitmap? {
        val context = getApplication<Application>()
        val bytes = runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, song.uri)
                retriever.embeddedPicture
            } finally { retriever.release() }
        }.getOrNull()
        fun decode(data: ByteArray?): Bitmap? = runCatching {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            fun read() = if (data != null) BitmapFactory.decodeByteArray(data, 0, data.size, options)
                else song.albumArtUri?.let { uri ->
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                }
            read()
            options.inJustDecodeBounds = false
            options.inSampleSize = 1
            while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 1024) options.inSampleSize *= 2
            read()
        }.getOrNull()
        return bytes?.let { decode(it) } ?: decode(null)
    }

    fun beginDeletion(uris: Set<Uri>): Boolean {
        if (pendingDeletion.isNotEmpty() || uris.isEmpty() || saving) return false
        pendingDeletion = uris
        return true
    }

    fun completeDeletion(accepted: Boolean): Set<Uri> {
        val removed = pendingDeletion
        pendingDeletion = emptySet()
        if (!accepted || removed.isEmpty()) return emptySet()
        cancelOrder()
        transition.reset()
        removed.forEach { covers.remove(it) }
        listening.remove(removed.map { it.toString() }.toSet())
        clearSelection()
        loadJob?.cancel()
        fun List<Song>.remaining() = filterNot { it.uri in removed }
        _songs.value = _songs.value.remaining()
        _selectedSongsForDay.value = _selectedSongsForDay.value.remaining()
        _allHistory.value = _allHistory.value.remaining()
        persistHistory()
        currentContextSongs = currentContextSongs?.remaining()
        currentAlbumSongs = currentAlbumSongs.remaining()
        val (kept, index) = QueueOrder.remove(currentPlaybackQueue, currentIndex) { it.uri in removed }
        val lostActive = currentSong.value?.uri in removed
        _playbackQueue.value = kept
        when {
            lostActive && kept.isEmpty() -> stopPlaybackCompletely()
            lostActive -> goTo(index, playWhenReady)
            else -> _currentIndex.value = index
        }
        return removed
    }

    // Build the date index only when a screen needs it.
    private val byDate = _songs.map { songs ->
        songs.filter { it.isMusic }.sortedByDescending { it.timestamp }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSongs = byDate.map { it.take(30) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun loadHistoryFromStorage() {
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = historyLock.withLock { historyStorage.loadHistory() }
            val today = LocalDate.now()
            val todayOnly = loaded.filter { it.timestamp.toLocalDate() == today }

            withContext(Dispatchers.Main) {
                _allHistory.value = (todayOnly + _allHistory.value).distinctBy { it.uri }
                if (loaded != _allHistory.value) persistHistory()
            }
        }
    }

    suspend fun getTotalDuration(songs: List<Song>): Long = withContext(Dispatchers.Default) {
        songs.sumOf { it.durationMs.coerceAtLeast(0L) }
    }

    val downloadedSongsByMonth = byDate.map { allSongs ->
        val groupedByDay = allSongs.groupBy { it.timestamp.toLocalDate() }

        val months = groupedByDay
            .keys
            .map { it.withDayOfMonth(1) }
            .distinct()

        months.map { month ->
            val year = month.year
            val monthValue = month.monthValue
            val daysInMonth = Month.of(monthValue).length(Year.of(year).isLeap)

            val dayEntries = (1..daysInMonth).map { day ->
                val date = LocalDate.of(year, monthValue, day)
                val songsForDay = groupedByDay[date] ?: emptyList()
                DayEntry(day = day, songs = songsForDay)
            }

            MonthEntry(year = year, month = monthValue, days = dayEntries)
        }.sortedByDescending { it.year * 100 + it.month }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSelectedSongsForDay(songs: List<Song>) {
        _selectedSongsForDay.value = songs
    }

    fun setEditingSongs(songs: List<Song>) {
        _editingSongs.value = songs.toList()
    }

    @RequiresApi(Build.VERSION_CODES.R)
    fun updateSong(context: Context, updated: Song, plan: EditPlan = EditPlan(), onSaved: () -> Unit = {}) =
        saveEdits(context, listOf(updated), onSaved, plan)

    @RequiresApi(Build.VERSION_CODES.R)
    fun updateSongs(context: Context, updatedSongs: List<Song>, plan: EditPlan = EditPlan(), onSaved: () -> Unit = {}) =
        saveEdits(context, updatedSongs.distinctBy { it.uri }, onSaved, plan)

    @RequiresApi(Build.VERSION_CODES.R)
    private fun saveEdits(
        context: Context, songs: List<Song>, onSaved: () -> Unit, plan: EditPlan, retry: Boolean = false
    ) {
        if (saving || pendingDeletion.isNotEmpty() || songs.isEmpty()) return
        val activity = context as? MainActivity ?: return
        transition.reset()
        saving = true
        viewModelScope.launch {
            val completed = mutableMapOf<Uri, Song>()
            try {
                if (!retry && songs.size > 1) {
                    val missing = withContext(Dispatchers.IO) {
                        songs.filter {
                            context.checkUriPermission(it.uri, android.os.Process.myPid(),
                                android.os.Process.myUid(), Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                            ) != PackageManager.PERMISSION_GRANTED
                        }
                    }
                    if (missing.isNotEmpty()) {
                        activity.requestEditPermission(missing) { saveEdits(context, songs, onSaved, plan, true) }
                        return@launch
                    }
                }
                for (song in songs) {
                    completed[song.uri] = writeSong(song, plan)
                }
                val text = if (songs.size == 1) AppText.songSuccessToast else AppText.SuccessSongsToast
                notifyUser(text, NoticeKind.SUCCESS)
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (e: RecoverableSecurityException) {
                if (!retry) {
                    val remaining = songs.filterNot { it.uri in completed }
                    activity.requestEditPermission(remaining) { saveEdits(context, remaining, onSaved, plan, true) }
                } else notifyUser(AppText.errorPermissionToast)
            } catch (e: Exception) {
                val text = when {
                    e is M4aIssue -> AppText.editIssue(e)
                    e is UnsupportedOperationException -> AppText.notSupportedToast
                    songs.size > 1 -> AppText.errorUpdatesToast
                    else -> AppText.errorUpdateToast
                }
                notifyUser(text)
            } finally {
                saving = false
                if (completed.isNotEmpty()) {
                    fun List<Song>.refreshed() = map { completed[it.uri] ?: it }
                    loadJob?.cancel()
                    _songs.value = _songs.value.refreshed()
                    activity.playlistModel.refreshMetadata(completed.toMap())
                    _selectedSongsForDay.value = _selectedSongsForDay.value.refreshed()
                    transition.reset()
                    _playbackQueue.value = currentPlaybackQueue.refreshed()
                    currentContextSongs = currentContextSongs?.refreshed()
                    currentAlbumSongs = currentAlbumSongs.refreshed()
                }
            }
        }
    }

    private suspend fun writeSong(song: Song, plan: EditPlan): Song {
        val previous = _songs.value.firstOrNull { it.uri == song.uri }
        val wasCurrent = _currentSong.value?.uri == song.uri
        val active = mediaPlayer?.takeIf { wasCurrent }
        val position = active?.currentPosition ?: if (wasCurrent) pendingPosition else 0
        editingUri = song.uri
        if (wasCurrent) releasePlayer()
        try {
            val saved = withContext(Dispatchers.IO) {
                fileAccess.withLock {
                    Mp3Editor.write(getApplication(), song, previous?.albumArtUri != song.albumArtUri, plan)
                }
            }
            covers.remove(song.uri)
            if (_currentSong.value?.uri == song.uri) _currentSong.value = saved
            return saved
        } finally {
            editingUri = null
            if (_currentSong.value?.uri == song.uri && mediaPlayer == null) {
                playMedia(position, playWhenReady, reopening = wasCurrent)
            }
        }
    }

    override fun onCleared() {
        checkpoint()
        releasePlayer()
        abandonFocus()
        sound.release()
        covers.evictAll()
        listening.shutdown()
        if (ViewModelBridge.mainViewModel === this) ViewModelBridge.mainViewModel = null
        super.onCleared()
    }
}
