package com.example.hardemusic.gui.screens

import com.example.hardemusic.ui.theme.MusicDesign
import com.example.hardemusic.gui.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hardemusic.LibraryAccess
import com.example.hardemusic.data.AppText
import com.example.hardemusic.gui.BrandTitle

private val Accent get() = MusicDesign.Accent
private val Muted get() = MusicDesign.Secondary
private val Ink get() = MusicDesign.Black

@Composable
internal fun WelcomeScreen(access: LibraryAccess, onContinue: (Boolean) -> Unit) {
    var notifications by rememberSaveable { mutableStateOf(false) }
    val showOption = access.offerNotifications && !access.needsSettings
    val label = when {
        access.needsSettings -> AppText.openSettings
        !access.audioGranted && access.audioRequested -> AppText.retryAccess
        !access.audioGranted -> AppText.allowMusic
        notifications && showOption -> AppText.welcomeContinue
        else -> AppText.enterLibrary
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(Brush.verticalGradient(
            listOf(MusicDesign.Raised, Ink, Ink)
        )).systemBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val height = maxHeight
        Column(
            Modifier.widthIn(max = 510.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .heightIn(min = height).padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
        ) {
            BrandTitle()
            RecordArtwork(Modifier.fillMaxWidth().height((height * 0.28f).coerceIn(128.dp, 230.dp)))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(AppText.welcomeTitle, color = MusicDesign.Primary, fontSize = 28.sp,
                    lineHeight = 34.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(AppText.welcomeIntro, color = Muted, fontSize = 15.sp,
                    lineHeight = 22.sp, textAlign = TextAlign.Center)
            }
            val card = RoundedCornerShape(24.dp)
            Column(Modifier.fillMaxWidth().background(MusicDesign.Panel, card)
                .border(1.dp, MusicDesign.Line, card)) {
                AccessRow(Icons.Default.MusicNote, AppText.audioAccess,
                    if (access.audioGranted) AppText.audioEnabled else AppText.audioReason) {
                    if (access.audioGranted) Icon(Icons.Default.Check, null, tint = Accent)
                }
                if (showOption) {
                    HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = MusicDesign.Line)
                    AccessRow(Icons.Default.Notifications, AppText.notificationAccess,
                        AppText.notificationReason,
                        Modifier.toggleable(notifications, role = Role.Switch,
                            onValueChange = { notifications = it })) {
                        Switch(checked = notifications, onCheckedChange = null,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = Accent, checkedThumbColor = Ink,
                                uncheckedTrackColor = MusicDesign.Raised,
                                uncheckedBorderColor = Muted,
                                uncheckedThumbColor = Muted
                            ))
                    }
                }
            }
            if (!access.audioGranted && access.audioRequested) {
                Text(if (access.needsSettings) AppText.accessSettings else AppText.accessDenied,
                    color = MusicDesign.Danger, fontSize = 14.sp, textAlign = TextAlign.Center)
            }
            Button(onClick = { onContinue(showOption && notifications) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink)) {
                Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(10.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun AccessRow(
    icon: ImageVector, title: String, description: String,
    modifier: Modifier = Modifier, action: @Composable () -> Unit
) {
    Row(modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(40.dp).background(MusicDesign.Raised, CircleShape),
            contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Accent, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = MusicDesign.Primary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(3.dp))
            Text(description, color = Muted, fontSize = 13.sp, lineHeight = 18.sp)
        }
        action()
    }
}

@Composable
private fun RecordArtwork(modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxHeight().aspectRatio(1.1f).recordPanel(24.dp).padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Vinyl(Modifier.weight(1f).fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            SoundWave(Modifier.fillMaxWidth(.65f).height(16.dp), MusicDesign.Primary)
        }
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun WelcomePreview() {
    WelcomeScreen(LibraryAccess(offerNotifications = true)) {}
}
