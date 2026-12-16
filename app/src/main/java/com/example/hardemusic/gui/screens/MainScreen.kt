package com.example.hardemusic.gui.screens

import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import com.example.hardemusic.ui.theme.MusicDesign
import com.example.hardemusic.gui.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import coil.compose.rememberAsyncImagePainter
import com.example.hardemusic.gui.ScrollingText
import com.example.hardemusic.viewmodel.AlbumsViewModel
import com.example.hardemusic.viewmodel.MainViewModel
import com.example.hardemusic.viewmodel.UserProfileViewModel
import com.example.hardemusic.data.AppText

@Composable
fun MainScreen(
    navController: NavHostController,
    viewModel: MainViewModel,
    profileViewModel: UserProfileViewModel = viewModel(),
    albumsViewModel: AlbumsViewModel
) {
    val model = (LocalContext.current as com.example.hardemusic.MainActivity).playlistModel
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)) {
        MusicDesign.look.home.forEach { section ->
            androidx.compose.runtime.key(section) {
                when (section) {
                    "profile" -> WelcomeSection(profileViewModel)
                    "actions" -> MenuButtons(navController)
                    "shuffle" -> MenuButtonItem(AppText.shuffle, Modifier.fillMaxWidth().heightIn(min = 70.dp),
                        Icons.Default.Shuffle, featured = true) { viewModel.playRandomSong() }
                    "suggestions" -> SuggestionsSection(albumsViewModel, navController)
                    "history" -> {
                        val recent by viewModel.historyToday.collectAsState()
                        SectionLetter(AppText.history)
                        if (recent.isEmpty()) EmptyLibrary(AppText.noSongsTitle)
                        recent.take(3).forEach { track ->
                            TrackText(track.title, track.artist, Modifier.fillMaxWidth().recordPanel()
                                .clickable { viewModel.playFrom(track) }.padding(12.dp))
                        }
                    }
                    "queue" -> {
                        val queue by viewModel.playbackQueue.collectAsState()
                        val index by viewModel.currentIndexFlow.collectAsState()
                        val next = queue.getOrNull(index + 1) ?: queue.getOrNull(index)
                        MenuButtonItem(AppText.queueTitle + (next?.let { " · " + it.title.take(42) } ?: ""),
                            Modifier.fillMaxWidth(), Icons.Default.LibraryMusic) { navController.navigate("playback_queue") { launchSingleTop = true } }
                    }
                    "lists" -> {
                        val lists by model.playlists.collectAsState()
                        SectionLetter(AppText.listLabel)
                        if (lists.isEmpty()) TextButton({ navController.navigate("playlists") { launchSingleTop = true } }) { Text(AppText.newPlaylistTitle) }
                        lists.take(3).forEach { list ->
                            Row(Modifier.fillMaxWidth().recordPanel().clickable {
                                navController.navigate("playlist_detail/" + android.net.Uri.encode(list.name)) { launchSingleTop = true }
                            }.padding(10.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                PlaylistCover(list, Modifier.size(44.dp))
                                TrackText(list.name, AppText.tracks(list.songs.size), Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

}

@Composable
fun WelcomeSection(profileViewModel: UserProfileViewModel) {
    val name by profileViewModel.name.collectAsState()
    val imageUri by profileViewModel.imageUri.collectAsState()

    var editingName by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) profileViewModel.updateImage(uri)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().recordPanel(24.dp).padding(18.dp)
    ) {
        Box(
            modifier = Modifier
                .size(58.dp).clip(CircleShape)
                .background(MusicDesign.Raised)
                .clickable { imagePickerLauncher.launch("image/*") },
            contentAlignment = Alignment.Center
        ) {
            if (imageUri != null) {
                Image(
                    painter = rememberAsyncImagePainter(imageUri),
                    contentDescription = AppText.localized("Perfil", "Profile"),
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Vinyl(Modifier.size(56.dp))
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f).clickable { editingName = true }
            ) {
                Text(AppText.welcome, color = MusicDesign.Secondary, fontSize = 14.sp)

                if (editingName) {
                    BasicTextField(
                        value = name,
                        onValueChange = { profileViewModel.updateName(it) },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = MusicDesign.Primary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier
                            .background(MusicDesign.Raised, RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                } else {
                    Text(name, color = MusicDesign.Primary, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            }

            if (editingName) {
                Spacer(modifier = Modifier.width(8.dp))

                IconButton(onClick = { editingName = false }) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = AppText.saveName,
                        tint = MusicDesign.Primary
                    )
                }
            } else {
                IconButton(onClick = { editingName = true }) {
                    Icon(Icons.Default.Edit, AppText.namePlaceholder, tint = MusicDesign.Secondary, modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}

@Composable
private fun MenuButtons(navController: NavHostController) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MenuButtonItem(
                AppText.history, Modifier
                    .weight(1f)
                    .heightIn(min = 104.dp), Icons.Default.History
            ) {
                navController.navigate("historial") { launchSingleTop = true }
            }
            MenuButtonItem(
                AppText.newSongs, Modifier
                    .weight(1f)
                    .heightIn(min = 104.dp), Icons.Default.LibraryMusic
            ) {
                navController.navigate("añadidos") { launchSingleTop = true }
            }
        }
    }
}

@Composable
private fun MenuButtonItem(
    text: String, modifier: Modifier, icon: androidx.compose.ui.graphics.vector.ImageVector,
    featured: Boolean = false, onClick: () -> Unit
) {
    val base = if (featured) modifier.clip(MusicDesign.Shape).background(
        androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(MusicDesign.Accent, androidx.compose.ui.graphics.lerp(MusicDesign.Accent, MusicDesign.Primary, .35f)))
    ) else modifier.recordPanel()
    val tile = base.clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp)
    if (featured) {
        Row(tile, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, tint = MusicDesign.Black)
            Text(text, Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MusicDesign.Black)
            SoundWave(Modifier.size(78.dp, 32.dp), MusicDesign.Black.copy(alpha = .7f))
        }
    } else {
        Column(tile, verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, null, tint = MusicDesign.Accent, modifier = Modifier.size(25.dp))
            Spacer(Modifier.height(10.dp))
            Text(text, color = MusicDesign.Primary, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun SuggestionsSection(
    albumsViewModel: AlbumsViewModel,
    navController: NavHostController
) {
    val albums by albumsViewModel.albums.collectAsState()
    // Only five covers are displayed. Sample indices without copying the whole library.
    val shuffled = remember(albums) {
        if (albums.size <= 5) albums.shuffled()
        else generateSequence { albums.indices.random() }.distinct().take(5).map(albums::get).toList()
    }

    Column {
        Text(
            AppText.suggestions,
            color = MusicDesign.Primary,
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            shuffled.forEach { album ->
                Column(
                    modifier = Modifier
                        .width(148.dp)
                        .clickable {
                            navController.navigate("album_detail/${album.id}") { launchSingleTop = true }
                        }
                ) {
                    Image(
                        painter = rememberAsyncImagePainter(album.albumArtUri),
                        contentDescription = null,
                        modifier = Modifier
                            .size(148.dp).artwork(18.dp),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.height(9.dp))
                    ScrollingText(
                        text = album.name,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = album.artist,
                        color = MusicDesign.Secondary,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
    }
}
