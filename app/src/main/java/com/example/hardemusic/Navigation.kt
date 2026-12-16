package com.example.hardemusic

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import com.example.hardemusic.gui.WaitForContent
import com.example.hardemusic.gui.AppearanceScreen
import com.example.hardemusic.ui.theme.MusicDesign
import android.annotation.SuppressLint
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.hardemusic.gui.screens.AlbumDetailScreen
import com.example.hardemusic.gui.screens.AlbumGroupDetailScreen
import com.example.hardemusic.gui.screens.AlbumsScreen
import com.example.hardemusic.gui.screens.ArtistDetailScreen
import com.example.hardemusic.gui.screens.ArtistsScreen
import com.example.hardemusic.gui.screens.CalendarScreen
import com.example.hardemusic.gui.screens.DailyHistoryScreen
import com.example.hardemusic.gui.screens.EditMultipleSongsScreen
import com.example.hardemusic.gui.screens.EditSongScreen
import com.example.hardemusic.gui.screens.MainScreen
import com.example.hardemusic.gui.screens.PlayerQueueScreen
import com.example.hardemusic.gui.screens.PlayerScreen
import com.example.hardemusic.gui.screens.PlaylistDetailScreen
import com.example.hardemusic.gui.screens.PlaylistsScreen
import com.example.hardemusic.gui.screens.RecentlyAddedScreen
import com.example.hardemusic.gui.screens.SearchScreen
import com.example.hardemusic.gui.screens.SettingsScreen
import com.example.hardemusic.gui.screens.SongSelectionScreen
import com.example.hardemusic.gui.screens.SongsScreen
import com.example.hardemusic.viewmodel.AlbumsViewModel
import com.example.hardemusic.viewmodel.ArtistsViewModel
import com.example.hardemusic.viewmodel.MainViewModel
import com.example.hardemusic.viewmodel.PlaylistViewModel
import com.example.hardemusic.viewmodel.SearchViewModel
import com.example.hardemusic.viewmodel.UserProfileViewModel


@RequiresApi(Build.VERSION_CODES.R)
@SuppressLint("StateFlowValueCalledInComposition")
@Composable
fun AppNavigation(
    navController: NavHostController,
    viewModel: MainViewModel,
    albumsViewModel: AlbumsViewModel = viewModel(),
    playlistViewModel: PlaylistViewModel
) {
    val userProfileViewModel: UserProfileViewModel = viewModel()
    val artistsViewModel = viewModel<ArtistsViewModel> { ArtistsViewModel(viewModel) }

    val searchViewModel = viewModel<SearchViewModel> {
        SearchViewModel(
            songsFlow = viewModel.songsList,
            artistsFlow = artistsViewModel.artists,
            albumsFlow = albumsViewModel.albums
        )
    }

    val animate = MusicDesign.look.transitions
    NavHost(navController = navController, startDestination = "home",
        enterTransition = { if (animate) fadeIn(tween(160)) + slideInHorizontally(tween(190)) { it / 12 } else EnterTransition.None },
        exitTransition = { if (animate) fadeOut(tween(115)) else ExitTransition.None },
        popEnterTransition = { if (animate) fadeIn(tween(160)) else EnterTransition.None },
        popExitTransition = { if (animate) fadeOut(tween(130)) + slideOutHorizontally(tween(155)) { it / 12 } else ExitTransition.None }
    ) {
        composable("audio") { com.example.hardemusic.gui.AudioOptions(viewModel) { navController.popBackStack() } }
        composable("insights") { com.example.hardemusic.gui.Insights(viewModel) { navController.popBackStack() } }
        composable("mix/{index}") { entry ->
            val index = entry.arguments?.getString("index")?.toIntOrNull()?.coerceIn(0, 7) ?: 0
            com.example.hardemusic.gui.MixScreen(index, viewModel, navController)
        }
        composable("appearance") { AppearanceScreen { navController.popBackStack() } }
        composable("home") { MainScreen(navController, viewModel, userProfileViewModel, albumsViewModel) }

        composable("historial") {
            DailyHistoryScreen(
                viewModel = viewModel,
                navController = navController,
                onBack = { navController.popBackStack() }
            )
        }

        composable("añadidos") {
            RecentlyAddedScreen(viewModel = viewModel,navController = navController, onBack = { navController.popBackStack() })
        }

        composable("settings") {
            SettingsScreen(viewModel = viewModel, navController = navController, albumsViewModel = albumsViewModel)
        }

        composable("songs") { SongsScreen(viewModel, navController) }

        composable("albums") {
            AlbumsScreen(
                viewModel = albumsViewModel,
                onAlbumClick = { album ->
                    navController.navigate("album_detail/${album.id}") { launchSingleTop = true }
                }
            )
        }

        composable("artists") {

            ArtistsScreen(
                artistsViewModel = artistsViewModel,
                navController = navController
            )
        }

        composable("calendar") {
            CalendarScreen(viewModel = viewModel, navController = navController)
        }

        composable(
            route = "day_songs/{date}",
            arguments = listOf(navArgument("date") { type = NavType.StringType })
        ) { backStackEntry ->
            val date = backStackEntry.arguments?.getString("date") ?: ""
            SongSelectionScreen(date = date, viewModel = viewModel, navController = navController) {
                navController.popBackStack()
            }
        }

        composable("edit_song") { entry ->
            androidx.compose.runtime.LaunchedEffect(entry) { albumsViewModel.loadAlbums() }
            val song = viewModel.editingSong.collectAsState().value
            val albums by albumsViewModel.albums.collectAsState()
            val context = LocalContext.current

            if (song == null) WaitForContent(true) { navController.popBackStack() }
            else {
                EditSongScreen(
                    song = song,
                    albums = albums,
                    onSave = { updatedSong, plan ->
                        viewModel.updateSong(context, updatedSong, plan) {
                            if (navController.currentBackStackEntry == entry) {
                                viewModel.clearSelection()
                                navController.popBackStack()
                            }
                        }
                    },
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }
        }

        composable("edit_multiple_songs") { entry ->
            androidx.compose.runtime.LaunchedEffect(entry) { albumsViewModel.loadAlbums() }
            val songs = viewModel.editingSongs.collectAsState().value
            val albums by albumsViewModel.albums.collectAsState()
            val context = LocalContext.current

            if (songs.isEmpty()) WaitForContent(true) { navController.popBackStack() }
            else {
                EditMultipleSongsScreen(
                    songs = songs,
                    albums = albums,
                    onSave = { updatedSongs, plan ->
                        viewModel.updateSongs(context, updatedSongs, plan) {
                            if (navController.currentBackStackEntry == entry) {
                                viewModel.clearSelection()
                                navController.popBackStack()
                            }
                        }
                    },
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }
        }


        composable(
            route = "artist_detail/{artistName}",
            arguments = listOf(navArgument("artistName") { type = NavType.StringType })
        ) { backStackEntry ->
            val artistName = backStackEntry.arguments?.getString("artistName") ?: return@composable
            ArtistDetailScreen(
                artistName = artistName,
                mainViewModel = viewModel,
                albumsViewModel = albumsViewModel,
                navController = navController,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = "album_group_detail/{albumName}/{artistName}",
            arguments = listOf(
                navArgument("albumName") { type = NavType.StringType },
                navArgument("artistName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val albumName = backStackEntry.arguments?.getString("albumName") ?: ""
            val artistName = backStackEntry.arguments?.getString("artistName") ?: ""

            AlbumGroupDetailScreen(
                albumName = albumName,
                artistName = artistName,
                mainViewModel = viewModel,
                albumsViewModel = albumsViewModel,
                navController = navController,
                onBack = { navController.popBackStack() },
                hasNowPlayingBarAppeared = viewModel.hasNowPlayingBarAppeared.value
            )
        }

        composable("search") {
            SearchScreen(
                navController = navController,
                mainViewModel = viewModel,
                searchViewModel = searchViewModel
            )
        }

        composable("playlists") {
            PlaylistsScreen(playlistViewModel, viewModel::updatePlaylistContext, { index ->
                navController.navigate("mix/$index") { launchSingleTop = true }
            }) { playlist ->
                navController.navigate("playlist_detail/" + Uri.encode(playlist.name)) { launchSingleTop = true }
            }
        }

        composable(
            route = "playlist_detail/{playlistName}",
            arguments = listOf(navArgument("playlistName") { type = NavType.StringType })
        ) { backStackEntry ->
            val playlistName = backStackEntry.arguments?.getString("playlistName") ?: return@composable

            PlaylistDetailScreen(
                playlistName = playlistName,
                playlistViewModel = playlistViewModel,
                onBack = { navController.popBackStack() },
                mainViewModel = viewModel,
                navController = navController
            )
        }

        composable("player") {
            PlayerScreen(viewModel = viewModel, navController = navController, onBack = { navController.popBackStack() })
        }

        composable("playback_queue") {
            PlayerQueueScreen(
                mainViewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = "album_detail/{albumId}",
            arguments = listOf(navArgument("albumId") { type = NavType.LongType })
        ) { backStackEntry ->
            val albumId = backStackEntry.arguments?.getLong("albumId") ?: return@composable

            val albums by albumsViewModel.albums.collectAsState()
            val allSongs by viewModel.songsList.collectAsState()
            val albumsReady by albumsViewModel.ready.collectAsState()
            val songsReady by viewModel.libraryReady.collectAsState()
            val album = remember(albums, albumId) { albums.firstOrNull { it.id == albumId } }
            val songs = remember(allSongs, albumId) { allSongs.filter { it.albumId == albumId } }
            if (album == null || songs.isEmpty()) {
                WaitForContent(albumsReady && songsReady) { navController.popBackStack() }
                return@composable
            }

            AlbumDetailScreen(
                album = album,
                songs = songs,
                onBack = { navController.popBackStack() },
                mainViewModel = viewModel,navController, viewModel.hasNowPlayingBarAppeared.value
            )
        }
    }

}
