package com.example.hardemusic.gui.screens

import com.example.hardemusic.gui.notifyUser
import com.example.hardemusic.data.EditPlan
import com.example.hardemusic.ui.theme.MusicDesign
import com.example.hardemusic.gui.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.rememberAsyncImagePainter
import com.example.hardemusic.data.Album
import com.example.hardemusic.data.AppText
import com.example.hardemusic.data.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import androidx.compose.foundation.lazy.items

@RequiresApi(Build.VERSION_CODES.R)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSongScreen(
    song: Song,
    albums: List<Album>,
    onSave: (Song, EditPlan) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var title by remember { mutableStateOf(song.title) }
    var artists by remember { mutableStateOf(song.artist.split(", ").toMutableList()) }

    var albumArtUri by remember { mutableStateOf<Uri?>(song.albumArtUri) }

    val artistAlbums = remember(song, albums) {
        albums.filter { it.artist.equals(song.artist, ignoreCase = true) }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { albumArtUri = it }
    }

    var selectedAlbum by remember {
        mutableStateOf(albums.find { it.id == song.albumId })
    }

    var albumFieldText by remember { mutableStateOf(selectedAlbum?.name ?: song.albumName.orEmpty()) }
    var showAlbumMenu by remember { mutableStateOf(false) }

    var albumArtistField by remember { mutableStateOf(song.albumArtist ?: "") }
    var albumYearField by remember { mutableStateOf(song.year?.toString() ?: "") }
    var trackNumber by remember { mutableStateOf(song.trackNumber?.toString() ?: "") }

    val embeddedBytes by produceState<ByteArray?>(initialValue = null, key1 = song.uri) {
        value = loadEmbeddedPictureBytes(context, song.uri)
    }

    var review by remember { mutableStateOf<Song?>(null) }
    review?.let { pending ->
        ReviewEdits(listOf(song), listOf(pending), { review = null }) { plan ->
            review = null
            onSave(pending, plan)
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(AppText.editLabelScreen, color = MusicDesign.Primary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = AppText.backLabel,
                            tint = MusicDesign.Primary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val updatedSong = song.copy(
                            title = title,
                            artist = artists.joinToString(", "),
                            albumId = selectedAlbum?.id ?: song.albumId?.takeIf { albumFieldText == song.albumName },
                            albumName = albumFieldText,
                            albumArtist = albumArtistField,
                            year = albumYearField.toIntOrNull(),
                            trackNumber = trackNumber.toIntOrNull(),
                            albumArtUri = albumArtUri
                        )
                        review = updatedSong
                    }) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = AppText.saveButton,
                            tint = MusicDesign.Primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MusicDesign.Panel,
                    titleContentColor = MusicDesign.Primary
                )
            )
        },
        containerColor = MusicDesign.Black
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .padding(horizontal = 6.dp, vertical = 12.dp)
                .fillMaxSize()
        ) {
            item {
                Text(AppText.fileRouteTitle, color = MusicDesign.Accent)
                Text(song.path ?: song.title, color = MusicDesign.Secondary, fontSize = 12.sp, lineHeight = 16.sp)

                FileDetails(song.copy(title = title, artist = artists.joinToString(", "))) { match ->
                    title = match.title
                    artists = mutableListOf(match.artist)
                    selectedAlbum = albums.firstOrNull { it.name == match.albumName && it.artist == match.artist }
                    albumFieldText = match.albumName.orEmpty()
                    albumArtistField = match.albumArtist.orEmpty()
                    albumYearField = match.year?.toString().orEmpty()
                    trackNumber = match.trackNumber?.toString().orEmpty()
                }
                var useAlbumArt by remember { mutableStateOf(false) }

                Spacer(Modifier.height(16.dp))
                Text(
                    AppText.coverTitle,
                    color = MusicDesign.Accent,
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(Modifier.height(8.dp))

                val imageModel: Any? = when {
                    albumArtUri != song.albumArtUri -> albumArtUri
                    useAlbumArt -> selectedAlbum?.albumArtUri
                    else -> embeddedBytes ?: albumArtUri
                }

                Column(
                    modifier = Modifier.fillMaxWidth().recordPanel().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (imageModel != null) {
                        AsyncImage(
                            model = imageModel,
                            contentDescription = null,
                            modifier = Modifier
                                .size(174.dp).artwork(18.dp)
                                .clickable { pickImageLauncher.launch("image/*") },
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(174.dp).artwork(18.dp)
                                .clickable { pickImageLauncher.launch("image/*") },
                            contentAlignment = Alignment.Center
                        ) {
                            Vinyl(Modifier.size(132.dp))
                        }
                    }
                    CoverTools(imageModel) { albumArtUri = it }
                    OnlineCoverButton(artists.firstOrNull().orEmpty(), albumFieldText) {
                        albumArtUri = it
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (selectedAlbum?.albumArtUri != null) {
                    Button(
                        onClick = {
                            useAlbumArt = true
                            albumArtUri = selectedAlbum?.albumArtUri
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MusicDesign.Active,
                            contentColor = MusicDesign.Primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(
                            Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = MusicDesign.Primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(AppText.useCoverButton)
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(AppText.songTitleTitle, color = MusicDesign.Accent)
                TextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp), colors = textFieldColors()
                )

                Spacer(Modifier.height(16.dp))
                Text(AppText.artistsLabelTitle, color = MusicDesign.Accent)
            }

            itemsIndexed(artists) { index, artist ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextField(
                        value = artist,
                        onValueChange = { newValue ->
                            artists = artists.toMutableList().also { it[index] = newValue }
                        },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp), colors = textFieldColors()
                    )

                    if (artists.size > 1) {
                        IconButton(onClick = {
                            artists = artists.toMutableList().also { it.removeAt(index) }
                        }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = AppText.localized("Eliminar artista", "Remove artist"),
                                tint = MusicDesign.Danger
                            )
                        }
                    }

                    if (index == artists.lastIndex) {
                        IconButton(onClick = {
                            artists = artists.toMutableList().apply { add("") }
                        }) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = AppText.localized("Agregar artista", "Add artist"),
                                tint = MusicDesign.Primary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            item {
                Spacer(Modifier.height(8.dp))
                Text(AppText.albumLabelTitle, color = MusicDesign.Accent)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextField(
                        value = albumFieldText,
                        onValueChange = { newText ->
                            albumFieldText = newText; selectedAlbum = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp), colors = textFieldColors()
                    )

                    if (artistAlbums.isNotEmpty()) {
                        IconButton(onClick = { showAlbumMenu = true }) {
                            Icon(
                                Icons.Default.Album,
                                contentDescription = AppText.localized("Elegir álbum", "Choose album"),
                                tint = MusicDesign.Primary
                            )
                        }

                        DropdownMenu(
                            expanded = showAlbumMenu,
                            onDismissRequest = { showAlbumMenu = false }) {
                            artistAlbums.forEach { album ->
                                DropdownMenuItem(
                                    text = { Text(album.name) },
                                    onClick = {
                                        selectedAlbum = album
                                        albumFieldText = album.name
                                        showAlbumMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(AppText.artistAlbumLabelTitle, color = MusicDesign.Accent)
                TextField(
                    value = albumArtistField,
                    onValueChange = { albumArtistField = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp), colors = textFieldColors()
                )

                Spacer(Modifier.height(16.dp))
                Text(AppText.yearLabelTitle, color = MusicDesign.Accent)
                TextField(
                    value = albumYearField,
                    onValueChange = { albumYearField = it.filter { it.isDigit() } },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp), colors = textFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                Spacer(Modifier.height(16.dp))
                Text(AppText.trackNumberLabelTitle, color = MusicDesign.Accent)
                TextField(
                    value = trackNumber,
                    onValueChange = { trackNumber = it.filter { it.isDigit() } },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp), colors = textFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        }
    }
}

@Composable
private fun textFieldColors() = TextFieldDefaults.colors(
    focusedTextColor = MusicDesign.Primary,
    unfocusedTextColor = MusicDesign.Primary,
    focusedContainerColor = MusicDesign.Raised,
    unfocusedContainerColor = MusicDesign.Raised,
    cursorColor = MusicDesign.Accent,
    focusedIndicatorColor = MusicDesign.Accent,
    unfocusedIndicatorColor = Color.Transparent
)

private fun isInternetAvailable(context: Context): Boolean {
    return try {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = manager.activeNetwork ?: return false
        manager.getNetworkCapabilities(network)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    } catch (_: SecurityException) {
        false
    }
}

@Composable
private fun OnlineCoverButton(
    artist: String,
    album: String,
    choices: List<Pair<String, String>>? = null,
    onCover: (Uri) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var choosing by remember { mutableStateOf(false) }
    var covers by remember { mutableStateOf(emptyList<String>()) }
    var busy by remember { mutableStateOf(false) }

    fun report(message: String) {
        notifyUser(message)
    }

    fun runRequest(block: suspend () -> Unit) {
        if (busy) return
        if (!isInternetAvailable(context)) return report(AppText.internetRequired)
        busy = true
        scope.launch {
            try {
                block()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                report(AppText.coverError)
            } finally {
                busy = false
            }
        }
    }

    fun search(name: String, record: String) = runRequest {
        covers = CoverArtService.searchCovers(name, record)
        if (covers.isEmpty()) report(AppText.noCovers)
    }

    Button(
        enabled = !busy,
        onClick = {
            when {
                choices == null -> search(artist, album)
                choices.isEmpty() -> report(AppText.noCovers)
                else -> choosing = true
            }
        },
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(containerColor = MusicDesign.Active, contentColor = MusicDesign.Primary)
    ) {
        Icon(Icons.Default.Search, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text(AppText.searchOnlineButton)
    }
    if (choosing && choices != null) {
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text(AppText.artistsLabelTitle + " / " + AppText.albumLabelTitle) },
            text = {
                LazyColumn {
                    items(choices) { (name, record) ->
                        Text("$name — $record", Modifier.fillMaxWidth().clickable {
                            choosing = false
                            search(name, record)
                        }.padding(12.dp))
                    }
                }
            },
            confirmButton = {}
        )
    }
    if (covers.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { covers = emptyList() },
            title = { Text(AppText.coverTitle) },
            text = {
                LazyColumn {
                    items(covers) { url ->
                        AsyncImage(
                            model = url, contentDescription = AppText.coverTitle,
                            modifier = Modifier.fillMaxWidth().height(210.dp).artwork(16.dp).clickable(!busy) {
                                runRequest {
                                    onCover(CoverArtService.download(context, url))
                                    covers = emptyList()
                                }
                            }
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
            },
            confirmButton = {}
        )
    }
}

enum class EditMode { NO_CHANGE, NEW }

data class MultiEditField<T>(
    var mode: EditMode,
    var value: T? = null
)

private fun <T> MultiEditField<T>.orKeep(current: T): T {
    return if (mode == EditMode.NEW) (value ?: current) else current
}

private fun <T> MultiEditField<T>.orKeepNullable(current: T?): T? {
    return if (mode == EditMode.NEW) (value ?: current) else current
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditMultipleSongsScreen(
    songs: List<Song>,
    albums: List<Album>,
    onSave: (List<Song>, EditPlan) -> Unit,
    onBack: () -> Unit
) {

    fun <T> initField(): MultiEditField<T> {
        return MultiEditField(EditMode.NO_CHANGE, null)
    }

    var titleField by remember { mutableStateOf(initField<String>()) }
    var artistField by remember { mutableStateOf(initField<String>()) }
    var albumField by remember { mutableStateOf(initField<String>()) }
    var albumArtistField by remember { mutableStateOf(initField<String>()) }
    var yearField by remember { mutableStateOf(initField<Int>()) }
    var trackNumberField by remember { mutableStateOf(initField<Int>()) }

    var albumArtField by remember { mutableStateOf(initField<Uri>()) }

    val allArtists = remember(songs) {
        songs.flatMap { it.artist.split(", ") }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    val artistAlbumNames = remember(songs, albums) {
        albums.filter { album ->
            allArtists.any { artistName ->
                album.artist.equals(artistName, ignoreCase = true)
            }
        }.mapNotNull { it.name }
    }

    val songAlbumNames = remember(songs) { songs.mapNotNull { it.albumName } }

    val existingAlbumNames = remember(songAlbumNames, artistAlbumNames) {
        (songAlbumNames + artistAlbumNames).distinct()
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            albumArtField = albumArtField.copy(mode = EditMode.NEW, value = it)
        }
    }

    var review by remember { mutableStateOf<List<Song>?>(null) }
    review?.let { pending ->
        ReviewEdits(songs, pending, { review = null }) { plan ->
            review = null
            onSave(pending, plan)
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(AppText.mutipleEditionTitle, color = MusicDesign.Primary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = AppText.backLabel,
                            tint = MusicDesign.Primary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val updated = songs.map { song ->
                            song.copy(
                                title = titleField.orKeep(song.title),
                                artist = artistField.orKeep(song.artist),
                                albumName = albumField.orKeepNullable(song.albumName),
                                albumArtist = albumArtistField.orKeepNullable(song.albumArtist),
                                year = yearField.orKeepNullable(song.year),
                                trackNumber = trackNumberField.orKeepNullable(song.trackNumber),
                                albumArtUri = albumArtField.orKeepNullable(song.albumArtUri)
                            )
                        }
                        review = updated
                    }) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = AppText.saveButton,
                            tint = MusicDesign.Primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MusicDesign.Panel)
            )
        },
        containerColor = MusicDesign.Black
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 6.dp, vertical = 12.dp)
                .fillMaxSize()
        ) {
            item {

                val songsForPreview = remember(songs) { songs.map { it.title to it.uri } }

                val albumArtUris = remember(songs) { songs.mapNotNull { it.albumArtUri } }

                ImageFieldWithModeSelector(
                    label = AppText.coverTitle,
                    field = albumArtField,
                    onChange = { m, v -> albumArtField = albumArtField.copy(mode = m, value = v) },
                    albumArtUris = albumArtUris,
                    songsForPreview = songsForPreview,
                    onPickNewImage = { pickImageLauncher.launch("image/*") }
                )

                val pairs = remember(songs) {
                    songs.mapNotNull { song ->
                        song.albumName?.takeIf { it.isNotBlank() }?.let { song.artist to it }
                    }.distinct()
                }
                if (albumArtField.mode == EditMode.NEW) CoverTools(albumArtField.value) {
                    albumArtField = MultiEditField(EditMode.NEW, it)
                }
                OnlineCoverButton("", "", pairs) {
                    albumArtField = MultiEditField(EditMode.NEW, it)
                }

                FieldWithModeSelector(
                    label = AppText.songTitleTitle,
                    field = titleField,
                    onChange = { m, v -> titleField = titleField.copy(mode = m, value = v) },
                    existingValues = songs.map { it.title },
                    parse = { it }
                )

                FieldWithModeSelector(
                    label = AppText.artistsLabelTitle,
                    field = artistField,
                    onChange = { m, v -> artistField = artistField.copy(mode = m, value = v) },
                    existingValues = songs.map { it.artist },
                    parse = { it }
                )

                FieldWithModeSelector(
                    label = AppText.albumLabelTitle,
                    field = albumField,
                    onChange = { m, v -> albumField = albumField.copy(mode = m, value = v) },
                    existingValues = existingAlbumNames,
                    parse = { it }
                )

                FieldWithModeSelector(
                    label = AppText.artistAlbumLabelTitle,
                    field = albumArtistField,
                    onChange = { m, v ->
                        albumArtistField = albumArtistField.copy(mode = m, value = v)
                    },
                    existingValues = songs.map { it.albumArtist },
                    parse = { it }
                )

                FieldWithModeSelector(
                    label = AppText.yearLabelTitle,
                    field = yearField,
                    onChange = { m, v -> yearField = yearField.copy(mode = m, value = v) },
                    existingValues = songs.map { it.year },
                    parse = { s -> s.filter(Char::isDigit).take(4).toIntOrNull() }
                )

                FieldWithModeSelector(
                    label = AppText.trackNumberLabelTitle,
                    field = trackNumberField,
                    onChange = { m, v ->
                        trackNumberField = trackNumberField.copy(mode = m, value = v)
                    },
                    existingValues = songs.map { it.trackNumber },
                    parse = { s -> s.filter(Char::isDigit).toIntOrNull() }
                )

            }
        }
    }
}

@Composable
fun <T> FieldWithModeSelector(
    label: String,
    field: MultiEditField<T>,
    onChange: (EditMode, T?) -> Unit,
    existingValues: List<T?>,
    parse: (String) -> T?,
    display: (T) -> String = { it.toString() }
) {
    var expanded by remember { mutableStateOf(false) }
    val textValue = remember(field.value) { mutableStateOf(field.value?.let { display(it) } ?: "") }

    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).recordPanel(16.dp).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = MusicDesign.Primary, style = MaterialTheme.typography.titleMedium)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                Button(onClick = { expanded = true }, modifier = Modifier.widthIn(max = 128.dp), contentPadding = PaddingValues(10.dp), colors = ButtonDefaults.buttonColors(containerColor = MusicDesign.Active, contentColor = MusicDesign.Primary)) {
                    Text(
                        when (field.mode) {
                            EditMode.NO_CHANGE -> AppText.noChangeText
                            EditMode.NEW -> AppText.newText
                        }
                    )
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(
                        text = { Text(AppText.noChangeText) },
                        onClick = {
                            onChange(EditMode.NO_CHANGE, null)
                            textValue.value = ""
                            expanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(AppText.newText) },
                        onClick = {
                            onChange(EditMode.NEW, null)
                            textValue.value = ""
                            expanded = false
                        }
                    )

                    val nonNullValues = existingValues.filterNotNull().distinct()
                    if (nonNullValues.isNotEmpty()) {
                        HorizontalDivider()
                        nonNullValues.forEach { v ->
                            DropdownMenuItem(
                                text = { Text(display(v)) },
                                onClick = {
                                    onChange(EditMode.NEW, v)
                                    textValue.value = display(v)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            OutlinedTextField(
                value = textValue.value,
                onValueChange = {
                    textValue.value = it
                    onChange(field.mode, parse(it))
                },
                enabled = field.mode == EditMode.NEW,
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun ImageFieldWithModeSelector(
    label: String,
    field: MultiEditField<Uri>,
    onChange: (EditMode, Uri?) -> Unit,
    albumArtUris: List<Uri?>,
    songsForPreview: List<Pair<String, Uri>>,
    onPickNewImage: () -> Unit
) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).recordPanel(16.dp).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = MusicDesign.Primary, style = MaterialTheme.typography.titleMedium)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                Button(onClick = { expanded = true }, modifier = Modifier.widthIn(max = 128.dp), contentPadding = PaddingValues(10.dp), colors = ButtonDefaults.buttonColors(containerColor = MusicDesign.Active, contentColor = MusicDesign.Primary)) {
                    Text(if (field.mode == EditMode.NO_CHANGE) AppText.noChangeText else AppText.newText)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(
                        text = { Text(AppText.noChangeText) },
                        onClick = {
                            onChange(EditMode.NO_CHANGE, null)
                            expanded = false
                        }
                    )

                    DropdownMenuItem(
                        text = { Text(AppText.newImageText) },
                        onClick = {
                            expanded = false
                            onPickNewImage()
                        }
                    )

                    val nonNullAlbumArt = albumArtUris.filterNotNull().distinct()
                    if (nonNullAlbumArt.isNotEmpty()) {
                        HorizontalDivider()
                        nonNullAlbumArt.forEach { uri ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Image(
                                            painter = rememberAsyncImagePainter(uri),
                                            contentDescription = null,
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(AppText.albumCoverText)
                                    }
                                },
                                onClick = {
                                    onChange(EditMode.NEW, uri)
                                    expanded = false
                                }
                            )
                        }
                    }

                    val songsWithIndex = songsForPreview
                    if (songsWithIndex.isNotEmpty()) {
                        HorizontalDivider()
                        songsWithIndex.forEach { (title, songUri) ->
                            val embeddedBytes by produceState<ByteArray?>(
                                initialValue = null,
                                key1 = songUri
                            ) {
                                value = loadEmbeddedPictureBytes(context, songUri)
                            }

                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (embeddedBytes != null) {
                                            AsyncImage(
                                                model = embeddedBytes,
                                                contentDescription = null,
                                                modifier = Modifier.size(40.dp)
                                            )
                                        } else {
                                            Icon(
                                                Icons.Default.MusicNote,
                                                contentDescription = null,
                                                modifier = Modifier.size(40.dp),
                                                tint = MusicDesign.Secondary
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(title)
                                    }
                                },
                                onClick = {
                                    scope.launch {
                                        val bytes = loadEmbeddedPictureBytes(context, songUri)
                                        if (bytes != null) {
                                            val tmpUri = writeBytesToTempImageUri(
                                                context,
                                                bytes,
                                                prefix = "from_song"
                                            )
                                            onChange(EditMode.NEW, tmpUri)
                                        } else {
                                        }
                                    }
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            if (field.value != null) {
                Image(
                    painter = rememberAsyncImagePainter(field.value),
                    contentDescription = null,
                    modifier = Modifier.size(60.dp)
                )
            } else {
                Icon(
                    Icons.Default.MusicNote,
                    contentDescription = null,
                    modifier = Modifier.size(60.dp),
                    tint = MusicDesign.Secondary
                )
            }
        }
    }
}

suspend fun loadEmbeddedPictureBytes(context: Context, audioUri: Uri): ByteArray? =
    withContext(Dispatchers.IO) {
        try {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, audioUri)
                mmr.embeddedPicture
            } finally { mmr.release() }
        } catch (e: Exception) {
            null
        }
    }

suspend fun writeBytesToTempImageUri(
    context: Context,
    bytes: ByteArray,
    prefix: String = "embedded"
): Uri = withContext(Dispatchers.IO) {
    val tmp =
        File.createTempFile("${prefix}_${System.currentTimeMillis()}", ".jpg", context.cacheDir)
    tmp.outputStream().use { it.write(bytes) }
    Uri.fromFile(tmp)
}

internal object CoverArtService {
    private val client = OkHttpClient()

    suspend fun metadata(song: Song) = withContext(Dispatchers.IO) {
        val term = java.net.URLEncoder.encode((song.artist + " " + song.title).trim(), "UTF-8")
        val request = Request.Builder().url("https://itunes.apple.com/search?term=$term&entity=song&limit=12").build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful)
            val data = JSONObject(requireNotNull(response.body).string()).getJSONArray("results")
            (0 until data.length()).mapNotNull { i ->
                val item = data.optJSONObject(i) ?: return@mapNotNull null
                val title = item.optString("trackName").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                song.copy(title = title, artist = item.optString("artistName", song.artist),
                    albumName = item.optString("collectionName").ifBlank { song.albumName },
                    albumArtist = item.optString("collectionArtistName").ifBlank { song.albumArtist },
                    year = item.optString("releaseDate").take(4).toIntOrNull() ?: song.year,
                    trackNumber = item.optInt("trackNumber").takeIf { it > 0 } ?: song.trackNumber)
            }
        }
    }

    suspend fun searchCovers(artist: String, album: String) = withContext(Dispatchers.IO) {
        val term = java.net.URLEncoder.encode("$artist $album".trim(), "UTF-8")
        val request = Request.Builder()
            .url("https://itunes.apple.com/search?term=$term&entity=album").build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful)
            val results = JSONObject(requireNotNull(response.body).string()).getJSONArray("results")
            (0 until results.length()).mapNotNull { index ->
                results.optJSONObject(index)?.optString("artworkUrl100")
                    ?.takeIf { it.startsWith("https://") }?.replace("100x100", "600x600")
            }.distinct()
        }
    }

    suspend fun download(context: Context, url: String): Uri = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful)
            val body = requireNotNull(response.body)
            val file = File.createTempFile("cover_", ".jpg", context.cacheDir)
            try {
                file.outputStream().use { body.byteStream().copyTo(it) }
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeFile(file.absolutePath, bounds)
                check(bounds.outWidth > 0 && bounds.outHeight > 0)
                Uri.fromFile(file)
            } catch (e: Exception) {
                file.delete()
                throw e
            }
        }
    }
}
