package com.example.hardemusic.gui.screens

import com.example.hardemusic.ui.theme.MusicDesign
import com.example.hardemusic.gui.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.ui.text.font.FontWeight
import com.example.hardemusic.data.AppText
import android.annotation.SuppressLint
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.example.hardemusic.gui.ScrollingText
import com.example.hardemusic.gui.SongOptionsMenu
import com.example.hardemusic.viewmodel.MainViewModel

@SuppressLint("DefaultLocale", "StateFlowValueCalledInComposition")
@Composable
fun PlayerScreen(viewModel: MainViewModel,navController: NavHostController, onBack: () -> Unit) {
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val cover by viewModel.artwork.collectAsState()
    val shuffleMode by viewModel.shuffleMode.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()

    LaunchedEffect(currentSong) {
        if (currentSong == null && navController.currentDestination?.route == "player") {
            navController.popBackStack()
            viewModel.markNowPlayingBarAsNotAppeared()
        }
    }

    currentSong?.let { song ->
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            PlayerBackdrop(cover?.image)
            val height = maxHeight
            val minimal = MusicDesign.look.player == 1
            val full = MusicDesign.look.player == 3
            Column(
                Modifier.widthIn(max = 510.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight).padding(horizontal = if (full) 0.dp else 8.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Column {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = AppText.backLabel,
                                tint = MusicDesign.Primary
                            )
                        }
                        Text(AppText.nowPlaying, Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = MusicDesign.Secondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        SoundWave(Modifier.size(48.dp, 22.dp), if (isPlaying) MusicDesign.Accent else MusicDesign.Secondary, isPlaying)
                    }
                    PlayerCover(cover, isPlaying, height)
                    Spacer(Modifier.height(10.dp))
                }
                ScrollingText(
                    text = song.title,
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = if (minimal) 30.sp else 24.sp
                )
                Text(
                    text = song.artist,
                    color = MusicDesign.Secondary,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                song.quality?.takeIf { it.isNotBlank() }?.let {
                    Text(it, Modifier.padding(top = 5.dp), color = MusicDesign.Accent,
                        style = androidx.compose.material3.MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.height(4.dp))
                SongProgress(viewModel)
                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when (repeatMode) {
                            1 -> Icons.Filled.Repeat
                            2 -> Icons.Filled.RepeatOne
                            else -> Icons.Outlined.Repeat
                        },
                        contentDescription = AppText.localized("Repetir", "Repeat"),
                        tint = if (repeatMode == 0) MusicDesign.Primary else MusicDesign.Accent,
                        modifier = Modifier
                            .size(44.dp).clickable { viewModel.toggleRepeatMode() }.padding(10.dp)
                    )
                    TransportControls(viewModel, isPlaying)
                    Icon(
                        imageVector = Icons.Filled.Shuffle,
                        contentDescription = AppText.shuffle,
                        tint = if (shuffleMode) MusicDesign.Accent else MusicDesign.Primary,
                        modifier = Modifier
                            .size(44.dp).clickable { viewModel.toggleShuffleMode() }.padding(10.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (minimal) Modifier else Modifier.recordPanel(18.dp)).padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Heart(viewModel, song)
                    SleepControl(viewModel)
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
                        mainViewModel = viewModel,
                        hasNowPlayingBarAppeared = viewModel.hasNowPlayingBarAppeared.value
                    )

                    androidx.compose.material3.TextButton(
                        onClick = { navController.navigate("playback_queue") { launchSingleTop = true } }, modifier = Modifier.weight(1f)
                    ) {
                        Text(AppText.queueTitle, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = MusicDesign.Primary, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Filled.QueueMusic, null, tint = MusicDesign.Accent)
                    }
                }
            }
        }
    }
}
