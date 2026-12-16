package com.example.hardemusic.gui

import com.example.hardemusic.gui.screens.PlaylistEditor
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.hardemusic.MainActivity
import com.example.hardemusic.data.*
import com.example.hardemusic.ui.theme.MusicDesign as M
import com.example.hardemusic.viewmodel.MainViewModel

@Composable
internal fun BulkBar(count: Int, close: () -> Unit, all: () -> Unit, edit: () -> Unit, delete: () -> Unit) {
    Row(Modifier.fillMaxWidth().recordPanel(18.dp, active = true), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = close) { Icon(Icons.Default.Close, AppText.cancelButton, tint = M.Primary) }
        Text(count.toString(), Modifier.weight(1f), color = M.Accent, fontWeight = FontWeight.Bold)
        IconButton(onClick = all) { Icon(Icons.Default.SelectAll, AppText.selectAllAction, tint = M.Primary) }
        IconButton(onClick = edit, enabled = count > 0) { Icon(Icons.Default.Edit, AppText.editAction, tint = M.Primary) }
        IconButton(onClick = delete, enabled = count > 0) { Icon(Icons.Default.DeleteOutline, AppText.deleteAction, tint = M.Danger) }
    }
}

@Composable
internal fun PlaylistCover(playlist: Playlist, modifier: Modifier) {
    val covers = remember(playlist) {
        playlist.imageUri?.let { listOf(it) } ?: playlist.songs.asSequence()
            .mapNotNull { it.albumArtUri?.toString() }.distinct().take(4).toList()
    }
    Box(modifier.artwork()) {
        if (covers.size < 4) CoverTile(covers.firstOrNull(), playlist.name, Modifier.fillMaxSize())
        else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            repeat(2) { row ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    repeat(2) { col ->
                        CoverTile(covers[row * 2 + col], playlist.name, Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }
}

@Composable
internal fun Option(icon: ImageVector, label: String, destructive: Boolean = false, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = click).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Icon(icon, null, tint = if (destructive) M.Danger else M.Accent)
        Text(label, color = if (destructive) M.Danger else M.Primary, style = MaterialTheme.typography.titleSmall)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongOptionsMenu(
    expanded: Boolean, onDismiss: () -> Unit, song: Song, navController: NavController,
    mainViewModel: MainViewModel, hasNowPlayingBarAppeared: Boolean
) {
    if (!expanded) return
    key(song.uri) {
        val activity = LocalContext.current as MainActivity
        val model = activity.playlistModel
        val route = navController.currentDestination?.route.orEmpty()
        val playlist = navController.currentBackStackEntry?.arguments?.getString("playlistName")
        var choosing by remember { mutableStateOf(false) }
        var query by remember { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = onDismiss, containerColor = M.Panel, contentColor = M.Primary,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(Modifier.fillMaxWidth().imePadding().navigationBarsPadding().padding(horizontal = 14.dp)) {
                Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CoverTile(song.albumArtUri, song.title, Modifier.size(56.dp).artwork())
                    Column(Modifier.weight(1f)) {
                        TrackText(song.title, song.artist)
                        song.quality?.let { Text(it, color = M.Accent, style = MaterialTheme.typography.labelSmall) }
                    }
                    Heart(mainViewModel, song)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, AppText.cancelButton) }
                }
                HorizontalDivider(color = M.Line)
                if (choosing) {
                    val ready by model.ready.collectAsState()
                    if (!ready) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        return@Column
                    }
                    var creating by remember { mutableStateOf(false) }
                    BackHandler { choosing = false }
                    if (creating) PlaylistEditor(emptyList(), model, { creating = false }, song) {
                        notifyUser(AppText.playlistSaved, NoticeKind.SUCCESS)
                        onDismiss()
                    }
                    val playlists by model.playlists.collectAsState()
                    val matches = remember(playlists, query) {
                        val terms = SearchKey.terms(query)
                        if (terms.isEmpty()) playlists else playlists.filter { SearchKey.matches(SearchKey.of(it.name), terms) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { choosing = false }) { Icon(Icons.Default.ExpandLess, AppText.cancelButton) }
                        Text(AppText.selectPlaylistOption, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { creating = true }) { Icon(Icons.Default.Add, AppText.newPlaylistTitle) }
                    }
                    if (playlists.isNotEmpty()) {
                        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                            leadingIcon = { Icon(Icons.Default.Search, null) }, placeholder = { Text(AppText.searchPlaceholder) })
                    }
                    LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false), contentPadding = PaddingValues(vertical = 12.dp)) {
                        if (matches.isEmpty()) item {
                            Text(if (playlists.isEmpty()) AppText.noPlaylistsTitle else AppText.noResults,
                                Modifier.padding(12.dp), color = M.Secondary)
                        }
                        items(matches) { list ->
                            val added = remember(list, song.uri) { list.songs.any { it.uri == song.uri } }
                            Row(Modifier.fillMaxWidth().clickable(enabled = !added) {
                                model.addSongToPlaylist(list.name, song) { text, success ->
                                    notifyUser(text, if (success) NoticeKind.SUCCESS else NoticeKind.ERROR)
                                }
                                onDismiss()
                            }.padding(vertical = 9.dp, horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                PlaylistCover(list, Modifier.size(52.dp))
                                TrackText(list.name, AppText.tracks(list.songs.size), Modifier.weight(1f))
                                Icon(if (added) Icons.Default.CheckCircle else Icons.Default.AddCircleOutline,
                                    if (added) AppText.inPlaylist else AppText.addPlaylistOption,
                                    tint = if (added) M.Accent else M.Secondary)
                            }
                        }
                    }
                } else {
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 10.dp).recordPanel()) {
                        if (hasNowPlayingBarAppeared && route != "player" && mainViewModel.currentSong.value != null) {
                            Option(Icons.AutoMirrored.Filled.PlaylistPlay, AppText.nextQueueOption) {
                                onDismiss()
                                mainViewModel.enqueueNext(song)
                            }
                        }
                        Option(Icons.AutoMirrored.Filled.PlaylistAdd, AppText.addPlaylistOption) { choosing = true }
                        if (!route.startsWith("album_detail") && song.albumId != null) {
                            Option(Icons.Default.Album, AppText.goAlbumOption) {
                                onDismiss()
                                navController.navigate("album_detail/${song.albumId}") { launchSingleTop = true }
                            }
                        }
                        if (!route.startsWith("artist_detail")) Option(Icons.Default.Person, AppText.goArtistOption) {
                            onDismiss()
                            navController.navigate("artist_detail/${Uri.encode(song.artist)}") { launchSingleTop = true }
                        }
                        Option(Icons.Default.Edit, AppText.editLabelOption) {
                            onDismiss()
                            mainViewModel.setEditingSong(song)
                            navController.navigate("edit_song") { launchSingleTop = true }
                        }
                        HorizontalDivider(color = M.Line)
                        if (playlist != null) Option(Icons.Default.PlaylistRemove, AppText.removeOnly) {
                            onDismiss()
                            model.removeSongFromPlaylist(playlist, song)
                        }
                        Option(Icons.Default.DeleteOutline, AppText.deleteDeviceOption, true) {
                            onDismiss()
                            activity.requestDeletion(listOf(song))
                        }
                    }
                }
            }
        }
    }
}
