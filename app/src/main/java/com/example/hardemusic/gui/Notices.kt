package com.example.hardemusic.gui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import com.example.hardemusic.data.AppText
import com.example.hardemusic.ui.theme.MusicDesign as M
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest

internal enum class NoticeKind { SUCCESS, PERMISSION, ERROR }
private class Notice(val text: String, val kind: NoticeKind)
private val events = MutableSharedFlow<Notice>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

internal fun notifyUser(text: String, kind: NoticeKind = NoticeKind.ERROR) {
    events.tryEmit(Notice(text, kind))
}

@Composable
internal fun NoticeHost() {
    val accessibility = LocalAccessibilityManager.current
    var current by remember { mutableStateOf<Notice?>(null) }
    val language = AppText.language
    LaunchedEffect(language) {
        current = null
        events.collectLatest { notice ->
            current = notice
            val ms = if (notice.kind == NoticeKind.SUCCESS) 2600L else 4300L
            delay(accessibility?.calculateRecommendedTimeoutMillis(ms, true, true, true) ?: ms)
            current = null
        }
    }
    val motion = M.look.transitions
    // Overlay sheets without taking keyboard focus from the editor.
    val transition = androidx.compose.animation.core.updateTransition(current, label = "notices")
    if (transition.currentState == null && transition.targetState == null) return
    Popup(alignment = Alignment.TopCenter) {
        transition.AnimatedContent(transitionSpec = {
            if (motion) (fadeIn() + slideInVertically { -it / 3 }) togetherWith fadeOut()
            else EnterTransition.None togetherWith ExitTransition.None
        }) { item ->
            if (item != null) {
                val (icon, heading) = when (item.kind) {
                    NoticeKind.SUCCESS -> Icons.Default.CheckCircle to AppText.localized("Listo", "Done")
                    NoticeKind.PERMISSION -> Icons.Default.VerifiedUser to AppText.localized("Permiso de edición", "Edit permission")
                    NoticeKind.ERROR -> Icons.Default.ErrorOutline to AppText.localized("Atención", "Attention")
                }
                val ink = if (item.kind == NoticeKind.ERROR) M.Danger else M.Accent
                Surface(Modifier.statusBarsPadding().padding(horizontal = 14.dp, vertical = 12.dp)
                    .widthIn(max = 460.dp).fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                    shape = RoundedCornerShape(22.dp), shadowElevation = 10.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, ink.copy(alpha = .38f)),
                    color = M.Panel, contentColor = M.Primary) {
                    Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(42.dp).background(ink.copy(alpha = .14f), CircleShape), contentAlignment = Alignment.Center) {
                            Icon(icon, null, tint = ink)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(heading, style = MaterialTheme.typography.labelLarge, color = ink)
                            Text(item.text, style = MaterialTheme.typography.bodyMedium)
                        }
                        IconButton({ current = null }) {
                            Icon(Icons.Default.Close, AppText.localized("Cerrar", "Close"), tint = M.Secondary, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }
    }
}
