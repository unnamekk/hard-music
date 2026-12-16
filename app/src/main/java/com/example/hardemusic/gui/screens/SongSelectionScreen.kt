package com.example.hardemusic.gui.screens

import com.example.hardemusic.data.AppText
import com.example.hardemusic.gui.SelectionActions
import com.example.hardemusic.ui.theme.MusicDesign
import com.example.hardemusic.gui.*
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.runtime.collectAsState
import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.hardemusic.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("StateFlowValueCalledInComposition")
@Composable
fun SongSelectionScreen(
    date: String,
    viewModel: MainViewModel,
    navController: NavController,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val songs by viewModel.selectedSongsForDay.collectAsState()
    val ready by viewModel.libraryReady.collectAsState()
    LaunchedEffect(date, ready) {
        if (ready && songs.isEmpty()) {
            val day = runCatching { java.time.LocalDate.parse(date,
                java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy")) }.getOrNull()
            viewModel.setSelectedSongsForDay(viewModel.songsList.value.filter {
                it.isMusic && it.timestamp.toLocalDate() == day
            }.sortedByDescending { it.timestamp })
        }
    }
    val selectedIds by viewModel.selectedIds.collectAsState()
    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    androidx.compose.runtime.DisposableEffect(viewModel) { onDispose { viewModel.clearSelection() } }

    Scaffold(
        topBar = {
            if (isSelectionMode) SelectionActions(viewModel, navController, songs)
            else TopAppBar(
                title = { Text(date) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, AppText.backLabel, tint = MusicDesign.Primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MusicDesign.Panel)
            )
        },
        containerColor = MusicDesign.Black
    ) { innerPadding ->
        LazyColumn(contentPadding = innerPadding) {
            if (songs.isEmpty()) item { if (ready) EmptyLibrary(com.example.hardemusic.data.AppText.noSongsTitle) else LibraryLoading() }
            items(songs) { song ->
                val isSelected = song.uri in selectedIds


                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp)).background(if (isSelected) MusicDesign.Active else Color.Transparent)
                        .combinedClickable(
                            onClick = {
                                if (isSelectionMode) {
                                    viewModel.toggleSelection(song)
                                } else {
                                    viewModel.setEditingSong(song)
                                    navController.navigate("edit_song") { launchSingleTop = true }
                                }
                            },
                            onLongClick = {
                                viewModel.startSelection(song)
                            }
                        )
                        .padding(8.dp)
                ) {
                    DayCover(context, song)
                    Spacer(modifier = Modifier.width(8.dp))

                    TrackText(song.title, song.artist, Modifier.weight(1f), isSelected)
                    if (isSelected) Icon(Icons.Default.Check, null, tint = MusicDesign.Accent)
                }
            }
        }
    }
}
