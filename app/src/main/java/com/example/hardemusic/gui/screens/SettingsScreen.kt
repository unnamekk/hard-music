package com.example.hardemusic.gui.screens

import com.example.hardemusic.ui.theme.MusicDesign
import com.example.hardemusic.gui.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.ui.draw.clip
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.hardemusic.viewmodel.AlbumsViewModel
import com.example.hardemusic.viewmodel.MainViewModel
import com.example.hardemusic.data.AppText

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    navController: NavController,
    albumsViewModel: AlbumsViewModel
) {
    val context = LocalContext.current

    val selectedLanguage = if (AppText.language == "Es") AppText.spanish else AppText.english

    var expandedLanguage by remember { mutableStateOf(false) }
    val languages = listOf("Es" to AppText.spanish, "En" to AppText.english)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 10.dp)
    ) {

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = AppText.backLabel,
            tint = MusicDesign.Primary,
            modifier = Modifier
                .size(44.dp).clip(CircleShape).background(MusicDesign.Panel).clickable { navController.popBackStack() }.padding(10.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = AppText.SettingsTitle,
            fontSize = 24.sp,
            color = MusicDesign.Primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        androidx.compose.material3.FilledTonalButton(
            onClick = { navController.navigate("appearance") { launchSingleTop = true } },
            modifier = Modifier.fillMaxWidth()
        ) { Text(AppText.appearance) }
        listOf("audio" to AppText.localized("Sonido y ecualizador", "Sound and equalizer"),
            "insights" to AppText.localized("Tus estadísticas", "Your statistics")).forEach { (route, name) ->
            androidx.compose.material3.FilledTonalButton(
                onClick = { navController.navigate(route) { launchSingleTop = true } },
                modifier = Modifier.fillMaxWidth()
            ) { Text(name) }
        }
        Row(Modifier.fillMaxWidth().recordPanel().padding(horizontal = 16.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(AppText.localized("Vibración de controles", "Control haptics"), Modifier.weight(1f))
            Switch(viewModel.haptics, viewModel::changeHaptics)
        }
        SectionLetter(AppText.languageLabel)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .recordPanel(16.dp).padding(4.dp)
        ) {
            Button(
                onClick = { expandedLanguage = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = MusicDesign.Primary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(selectedLanguage, Modifier.weight(1f), fontSize = 16.sp)
                Icon(Icons.Default.ExpandMore, null, tint = MusicDesign.Accent)
            }

            DropdownMenu(
                expanded = expandedLanguage,
                onDismissRequest = { expandedLanguage = false }
            ) {
                languages.forEach { (code, lang) ->
                    DropdownMenuItem(
                        text = { Text(lang) },
                        onClick = {
                            expandedLanguage = false
                            if (AppText.language != code) {
                                viewModel.setLanguage(code)
                                (context as? com.example.hardemusic.MainActivity)?.createNotificationChannel(context)
                                albumsViewModel.loadAlbums()
                            }
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .recordPanel(16.dp).padding(16.dp)
        ) {
            Text(
                text = AppText.excludeAudios,
                color = MusicDesign.Primary,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = viewModel.excludeWhatsApp.collectAsState().value,
                onCheckedChange = { checked ->
                    viewModel.setExcludeWhatsApp(checked)
                    albumsViewModel.loadAlbums()
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MusicDesign.Black, checkedTrackColor = MusicDesign.Accent,
                    uncheckedThumbColor = MusicDesign.Secondary, uncheckedTrackColor = MusicDesign.Raised
                )
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/unnamekk/hard-music"))
                context.startActivity(intent)
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = MusicDesign.Raised,
                contentColor = MusicDesign.Primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Link,
                contentDescription = "GitHub",
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("GitHub")
        }
    }
}
