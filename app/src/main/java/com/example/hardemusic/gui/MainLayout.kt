package com.example.hardemusic.gui

import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.key
import androidx.compose.material3.MaterialTheme
import com.example.hardemusic.ui.theme.MusicDesign
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.hardemusic.AppNavigation
import com.example.hardemusic.MainActivity
import com.example.hardemusic.R
import com.example.hardemusic.data.Song
import com.example.hardemusic.gui.screens.loadEmbeddedPictureBytes
import com.example.hardemusic.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import com.example.hardemusic.data.AppText

private val hardMusicTitle get() = buildAnnotatedString {
    withStyle(SpanStyle(color = MusicDesign.Primary, fontWeight = FontWeight.SemiBold)) { append("Hard") }
    withStyle(SpanStyle(color = MusicDesign.Accent, fontWeight = FontWeight.Normal)) { append("Music") }
}

@RequiresApi(Build.VERSION_CODES.R)
@Composable
fun MainLayout(viewModel: MainViewModel, navController: NavHostController) {
    FollowArtwork(viewModel)
    val currentSong by viewModel.currentSong.collectAsState()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val hideBottomBarRoutes = listOf("historial", "añadidos", "settings","appearance","audio","insights","edit_song","edit_multiple_songs")
    val showBottomBar = currentRoute !in hideBottomBarRoutes
    val showTopBar = currentRoute !in hideBottomBarRoutes

    val topBarTitle = when (currentRoute) {
        "home" -> hardMusicTitle
        "songs" -> buildAnnotatedString { append(AppText.songsTitle) }
        "albums" -> buildAnnotatedString { append(AppText.albumsTitle) }
        "artists" -> buildAnnotatedString { append(AppText.artistsTitle) }
        "playlists" -> buildAnnotatedString { append(AppText.listLabel) }
        else -> null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MusicDesign.Page)
            .systemBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {

        val hideNowPlayingBarRoutes = listOf("player", "playback_queue")
        val shouldShowNowPlayingBar = currentRoute !in hideNowPlayingBarRoutes

        val hasNowPlayingBarAppeared by viewModel.hasNowPlayingBarAppeared.collectAsState()

        if (showTopBar && topBarTitle != null) {
            TopBar(title = topBarTitle, home = currentRoute == "home", navController = navController, viewModel = viewModel)
            Spacer(Modifier.height(6.dp))
        }

        val playlistViewModel = (LocalContext.current as MainActivity).playlistModel
        Box(modifier = Modifier.weight(1f)) {
            AppNavigation(
                navController = navController,
                viewModel = viewModel,
                playlistViewModel = playlistViewModel
            )
        }

        if (currentSong != null && shouldShowNowPlayingBar) {
            if (!hasNowPlayingBarAppeared) androidx.compose.runtime.LaunchedEffect(viewModel) {
                viewModel.markNowPlayingBarAsAppeared()
            }
            NowPlayingBar(viewModel = viewModel, navController = navController)
        }

        if (showBottomBar && shouldShowNowPlayingBar && currentRoute?.startsWith("mix/") != true) BottomNavBar(navController)
    }
}

@Composable
internal fun BrandTitle(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.CenterStart) {
        val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale
        val available = maxWidth.value / scale
        val showMark = available >= 174f
        val size = ((available - if (showMark) 33f else 0f) / 5.45f).coerceIn(16f, 28f)
        val accent = MusicDesign.Accent
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showMark) androidx.compose.foundation.Canvas(Modifier.size(24.dp)) {
                val step = this.size.width / 5f
                listOf(.27f, .62f, 1f, .47f, .73f).forEachIndexed { i, height ->
                    val x = (i + .5f) * step
                    val dy = center.y * height * .85f
                    drawLine(accent, center.copy(x = x, y = center.y - dy), center.copy(x = x, y = center.y + dy),
                        strokeWidth = step * .65f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                }
            }
            Text(hardMusicTitle, style = MaterialTheme.typography.headlineMedium, fontSize = size.sp,
                lineHeight = (size * 1.25f).sp, letterSpacing = (-.04f * size).sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun TopBar(
    title: AnnotatedString,
    home: Boolean,
    navController: NavHostController,
    viewModel: MainViewModel = viewModel()
) {
    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp, vertical = 6.dp)) {
        if (isSelectionMode) {
            SelectionActions(viewModel, navController, viewModel._songs.value)
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (home) BrandTitle(Modifier.weight(1f))
                else Text(title, style = MaterialTheme.typography.titleLarge, color = MusicDesign.Primary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                IconButton(onClick = { navController.navigate("search") { launchSingleTop = true } }) {
                    Icon(Icons.Default.Search, AppText.searchPlaceholder, tint = MusicDesign.Primary)
                }
                IconButton(onClick = { navController.navigate("calendar") { launchSingleTop = true } }) {
                    Icon(Icons.Default.CalendarToday, AppText.calendarTitle, tint = MusicDesign.Primary)
                }
                IconButton(onClick = { navController.navigate("settings") { launchSingleTop = true } }) {
                    Icon(Icons.Default.Settings, AppText.SettingsTitle, tint = MusicDesign.Primary)
                }
            }
        }
    }
}

@Composable
fun DetailTopBar(
    title: String,
    navController: NavController,
    mainViewModel: MainViewModel,
    songs: List<Song>,
    onBack: () -> Unit
) {
    val isSelectionMode by mainViewModel.isSelectionMode.collectAsState()
    if (isSelectionMode) {
        SelectionActions(mainViewModel, navController, songs)
    } else {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, AppText.backLabel, tint = MusicDesign.Primary)
            }
            Text(title, Modifier.weight(1f), color = MusicDesign.Primary, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun SelectionActions(model: MainViewModel, nav: NavController, songs: List<Song>) {
    val selected by model.selectedSongs.collectAsState()
    val activity = LocalContext.current as MainActivity
    androidx.activity.compose.BackHandler { model.clearSelection() }
    BulkBar(selected.size, model::clearSelection, { model.selectAll(songs) }, {
        model.setEditingSongs(selected)
        nav.navigate("edit_multiple_songs") { launchSingleTop = true }
    }, { activity.requestDeletion(selected) })
}

@Composable
fun NowPlayingBar(viewModel: MainViewModel, navController: NavHostController) {
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val imageModel by viewModel.artwork.collectAsState()

    currentSong?.let { song ->

        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).recordPanel()
            .padding(horizontal = 10.dp).padding(top = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).clickable {
                        navController.navigate("player") { launchSingleTop = true }
                    }
                ) {
                    Box(Modifier.size(48.dp).artwork()) {
                        imageModel?.let { CoverTile(it.image, it.title, Modifier.fillMaxSize()) }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 20.dp)
                        ) {
                            ScrollingText(song.title)
                        }
                        Text(
                            text = song.artist,
                            color = MusicDesign.Secondary,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                }

                TransportControls(viewModel, isPlaying, compact = true)
            }
            MiniProgress(viewModel)
        }
    }
}

@Composable
fun ScrollingText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 14.sp
) {
    Box(modifier.fillMaxWidth().clipToBounds()) {
        key(text) {
            Text(text, color = MusicDesign.Primary, fontWeight = FontWeight.SemiBold,
                fontSize = fontSize, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
                modifier = Modifier.fillMaxWidth().clipToBounds().basicMarquee())
        }
    }
}

@Composable
fun BottomNavBar(navController: NavHostController) {
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route

    val items = listOf(
        Triple("home", Icons.Default.Home, AppText.homeLabel),
        Triple("songs", Icons.Default.LibraryMusic, AppText.songsTitle),
        Triple("albums", Icons.Default.Album, AppText.albumsTitle),
        Triple("artists", Icons.Default.Mic, AppText.artistsTitle),
        Triple("playlists", Icons.AutoMirrored.Filled.QueueMusic, AppText.listLabel)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .recordPanel(22.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MusicDesign.look.nav.forEach { id ->
            val (route, icon, label) = items.first { it.first == id }
            val selected = currentRoute == route
            val ink = if (selected) MusicDesign.Accent else MusicDesign.Secondary
            Column(
                Modifier.weight(1f).selectable(selected, role = androidx.compose.ui.semantics.Role.Tab) {
                    if (!selected && route == "home") {
                        // Restoring the start destination can reopen Calendar on top of Home.
                        if (!navController.popBackStack("home", false)) {
                            navController.navigate("home") { launchSingleTop = true }
                        }
                    } else if (!selected) navController.navigate(route) {
                        popUpTo("home") { saveState = true }
                        restoreState = true
                        launchSingleTop = true
                    }
                }.padding(vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.size(44.dp, 29.dp).background(
                    if (selected) MusicDesign.Active else Color.Transparent, CircleShape
                ), contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = ink, modifier = Modifier.size(21.dp))
                }
                Text(label, color = ink, fontSize = 10.sp, lineHeight = 15.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun SongListView(
    songs: List<Song>,
    onSongClick: (Song) -> Unit,
    viewModel: MainViewModel,
    navController: NavController,
    modifier: Modifier = Modifier,
    showTitle: String? = null,
    groupByInitial: Boolean = false
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 8.dp)
    ) {
        val selecting by viewModel.isSelectionMode.collectAsState()
        androidx.compose.runtime.DisposableEffect(viewModel) { onDispose { viewModel.clearSelection() } }
        if (selecting) SelectionActions(viewModel, navController, songs)
        else showTitle?.let {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, AppText.backLabel, tint = MusicDesign.Primary)
                }
                Text(it, color = MusicDesign.Primary, style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(songs.size.toString(), color = MusicDesign.Accent, fontSize = 14.sp)
            }
        }

        if (songs.isEmpty()) {
            EmptyLibrary(AppText.noSongsTitle)
        } else {
            if (groupByInitial) {
                val grouped = androidx.compose.runtime.remember(songs) { songs.groupBy { it.title.firstOrNull()?.uppercaseChar() ?: '#' }.toSortedMap() }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    grouped.forEach { (initial, songsByLetter) ->
                        item {
                            SectionLetter(initial.toString())
                        }

                        items(songsByLetter) { song ->
                            SongRow(song, onSongClick, navController, viewModel)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    items(songs) { song ->
                        SongRow(song, onSongClick, navController, viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun SongRow(
    song: Song,
    onSongClick: (Song) -> Unit,
    navController: NavController,
    mainViewModel: MainViewModel
) {
    val hasNowPlayingBarAppeared by mainViewModel.hasNowPlayingBarAppeared.collectAsState()

    val selectedIds by mainViewModel.selectedIds.collectAsState()
    val isSelectionMode by mainViewModel.isSelectionMode.collectAsState()

    val nowPlaying by mainViewModel.currentSong.collectAsState()
    val current = song.uri == nowPlaying?.uri
    val isSelected = song.uri in selectedIds

    val backgroundColor by animateColorAsState(
        if (isSelected) MusicDesign.Active else if (current) MusicDesign.Raised else Color.Transparent,
        label = "song selection background"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(backgroundColor)
            .combinedClickable(
                onClick = {
                    if (isSelectionMode) {
                        mainViewModel.toggleSelection(song)
                    } else {
                        onSongClick(song)
                    }
                },
                onLongClick = {
                    mainViewModel.startSelection(song)
                }
            )
            .padding(vertical = 7.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    )  {
        CoverTile(song.albumArtUri, song.title, Modifier.size(48.dp).artwork())
        Spacer(modifier = Modifier.width(12.dp))
        TrackText(song.title, song.artist, Modifier.weight(1f), current || isSelected)
        if (isSelected) {
            Icon(Icons.Default.Check, null, tint = MusicDesign.Accent)
        } else if (!isSelectionMode) Heart(mainViewModel, song)

        var expanded by remember { mutableStateOf(false) }

        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = AppText.moreActions,
                tint = MusicDesign.Primary
            )
        }

        SongOptionsMenu(
            expanded = expanded,
            onDismiss = { expanded = false },
            song = song,
            navController = navController,
            mainViewModel = mainViewModel,
            hasNowPlayingBarAppeared = hasNowPlayingBarAppeared
        )

    }
}

@Composable
fun <T> AlphabetScrollbar(
    groupedItems: Map<Char, List<T>>,
    listState: LazyListState,
    modifier: Modifier = Modifier,
    onScrollToIndex: (Char) -> Int
) {
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = modifier
            .heightIn(max = 290.dp)
            .background(MusicDesign.Panel, RoundedCornerShape(12.dp))
            .padding(vertical = 6.dp, horizontal = 3.dp)
    ) {
        items(groupedItems.keys.toList()) { letter ->
            Text(
                text = letter.toString(),
                color = MusicDesign.Accent,
                fontSize = 12.sp,
                modifier = Modifier
                    .padding(vertical = 2.dp)
                    .clickable {
                        val index = onScrollToIndex(letter)
                        scope.launch {
                            listState.animateScrollToItem(index)
                        }
                    }
            )
        }
    }
}

@Composable
internal fun DayCover(context: Context, song: Song) {
    key(song.uri, song.albumArtUri) {
        val source by produceState<Any?>(Unit) {
            value = loadEmbeddedPictureBytes(context, song.uri) ?: song.albumArtUri
        }
        Box(Modifier.size(50.dp).artwork()) {
            if (source !== Unit) CoverTile(source, song.title, Modifier.fillMaxSize())
        }
    }
}
