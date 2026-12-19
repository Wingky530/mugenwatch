package com.mugenwatch.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mugenwatch.app.ui.IframeWebViewPlayer
import com.mugenwatch.app.ui.Md3VideoPlayer
import com.mugenwatch.app.ui.MugenWatchViewModel
import com.mugenwatch.app.ui.components.CommentSection
import com.mugenwatch.app.ui.components.EpisodeRangeGrid
import com.mugenwatch.app.ui.theme.CerydraTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WatchScreen(
    vm: MugenWatchViewModel,
    animeId: String?,
    episode: String,
    anilistId: Int?,
    title: String,
    poster: String?,
    onBack: () -> Unit,
    onSwitchEpisode: (animeId: String?, episode: String, anilistId: Int?, title: String, poster: String?) -> Unit,
    onOpenDetail: (Int) -> Unit,
    onOpenLogin: () -> Unit
) {
    val colors = CerydraTheme.colors
    val context = LocalContext.current
    val state by vm.player.collectAsState()
    val history by vm.history.collectAsState()
    val user by vm.user.collectAsState()
    val autoNext by vm.autoNext.collectAsState()
    val titlePref by vm.titlePref.collectAsState()

    var isFullscreen by remember { mutableStateOf(false) }
    var mobileTab by remember { mutableStateOf("episodes") }
    var showMenu by remember { mutableStateOf(false) }
    var showReportModal by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var customSubtitleInput by remember { mutableStateOf(state.customSubtitleUrl ?: "") }
    val subtitleFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {}
            val name = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "Custom subtitle"
            vm.setCustomSubtitle(uri.toString(), name)
            showSubtitleDialog = false
        }
    }

    LaunchedEffect(animeId, episode, anilistId) {
        vm.loadPlayer(title, poster, anilistId, animeId, episode)
    }

    val initialPosMs = remember(history, animeId, anilistId, episode) {
        val match = history.firstOrNull {
            (it.animeId == animeId || (anilistId != null && it.anilistId == anilistId)) && it.episode == episode
        }
        val sec = match?.currentTime ?: match?.progressSeconds?.toDouble() ?: 0.0
        val dur = match?.duration ?: 0.0
        if (sec > 5.0 && (dur == 0.0 || sec / dur < 0.95)) (sec * 1000.0).toLong() else 0L
    }

    val sortedEps = remember(state.episodeList) { state.episodeList.sortedBy { it.toFloatOrNull() ?: 9999f } }
    val curIdx = sortedEps.indexOf(episode)
    val prevEp = if (curIdx > 0) sortedEps[curIdx - 1] else null
    val nextEp = if (curIdx >= 0 && curIdx < sortedEps.lastIndex) sortedEps[curIdx + 1] else null

    val megaPlayUrl = if (state.useMegaPlayFallback && anilistId != null) {
        val m = if (state.mode == "dub") "dub" else "sub"
        "https://megaplay.buzz/stream/ani/$anilistId/$episode/$m"
    } else null

    // Fullscreen player takes the whole screen
    if (isFullscreen) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            when {
                state.videoUrl != null -> Md3VideoPlayer(
                    url = state.videoUrl!!,
                    headers = state.headers,
                    animeTitle = title,
                    episode = episode,
                    prevEp = prevEp,
                    nextEp = nextEp,
                    autoNext = autoNext,
                    isFullscreen = true,
                    initialPositionMs = initialPosMs,
                    subtitleUrl = state.subtitleUrl,
                    subtitleLabel = state.subtitleLabel,
                    subtitleMode = state.subtitleMode,
                    subtitleTracks = state.subtitles,
                    customSubtitleUrl = state.customSubtitleUrl,
                    preferredAudioLanguage = when (state.mode) { "dub" -> "en"; "sub-id" -> "ja"; else -> "ja" },
                    onSelectSubtitle = { url ->
                        if (url == null) vm.setSubtitleUrl(null) else vm.setSubtitleUrl(url)
                    },
                    onSelectCustomSubtitle = { customSubtitleInput = state.customSubtitleUrl ?: ""; showSubtitleDialog = true },
                    onToggleSubtitleOff = { vm.toggleSubtitleOff() },
                    onMinimize = { isFullscreen = false },
                    onToggleFullscreen = { isFullscreen = false },
                    onToggleAutoNext = { vm.setAutoNext(!autoNext) },
                    onPrevEp = prevEp?.let { ep -> { onSwitchEpisode(state.animeId.ifBlank { animeId }, ep, anilistId, title, poster) } },
                    onNextEp = nextEp?.let { ep -> { onSwitchEpisode(state.animeId.ifBlank { animeId }, ep, anilistId, title, poster) } },
                    onEnded = { if (autoNext && nextEp != null) onSwitchEpisode(state.animeId.ifBlank { animeId }, nextEp, anilistId, title, poster) },
                    onError = { vm.tryNextServerOrFallback() },
                    onProgress = { cur, dur -> vm.saveProgress(title, poster, anilistId, state.animeId.ifBlank { animeId.orEmpty() }, episode, cur, dur) }
                )
                megaPlayUrl != null || state.embedUrl != null -> IframeWebViewPlayer(
                    url = megaPlayUrl ?: state.embedUrl!!,
                    isFullscreen = true,
                    onError = { if (megaPlayUrl == null) vm.tryNextServerOrFallback() }
                )
            }
            if (showSubtitleDialog) {
                SubtitleDialog(
                    value = customSubtitleInput,
                    onValueChange = { customSubtitleInput = it },
                    onDismiss = { showSubtitleDialog = false },
                    onPickFile = { subtitleFilePicker.launch(arrayOf("text/vtt", "application/x-subrip", "text/plain", "*/*")) },
                    onApply = {
                        val v = customSubtitleInput.trim()
                        if (v.isNotBlank()) vm.setCustomSubtitle(v, "Custom URL")
                        showSubtitleDialog = false
                    },
                    onClear = { vm.clearCustomSubtitle(); customSubtitleInput = ""; showSubtitleDialog = false }
                )
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        // Header matching WatchContent.tsx
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .background(colors.background)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Minimize", tint = colors.onSurfaceVariant, modifier = Modifier.size(28.dp))
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Options", tint = colors.onSurfaceVariant)
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    modifier = Modifier.background(colors.surfaceContainerHigh)
                ) {
                    DropdownMenuItem(
                        text = { Text("Report Link", color = colors.errorLight, fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Filled.Flag, null, tint = colors.errorLight) },
                        onClick = { showMenu = false; showReportModal = true }
                    )
                }
            }
        }

        // Player area (16:9)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            when {
                state.loading -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(color = colors.primary, trackColor = colors.surfaceContainer, strokeWidth = 3.dp)
                    Text("Loading...", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.onSurfaceVariant)
                }
                state.videoUrl != null -> Md3VideoPlayer(
                    url = state.videoUrl!!,
                    headers = state.headers,
                    animeTitle = title,
                    episode = episode,
                    prevEp = prevEp,
                    nextEp = nextEp,
                    autoNext = autoNext,
                    isFullscreen = false,
                    initialPositionMs = initialPosMs,
                    subtitleUrl = state.subtitleUrl,
                    subtitleLabel = state.subtitleLabel,
                    subtitleMode = state.subtitleMode,
                    subtitleTracks = state.subtitles,
                    customSubtitleUrl = state.customSubtitleUrl,
                    preferredAudioLanguage = when (state.mode) { "dub" -> "en"; "sub-id" -> "ja"; else -> "ja" },
                    onSelectSubtitle = { url ->
                        if (url == null) vm.setSubtitleUrl(null) else vm.setSubtitleUrl(url)
                    },
                    onSelectCustomSubtitle = { customSubtitleInput = state.customSubtitleUrl ?: ""; showSubtitleDialog = true },
                    onToggleSubtitleOff = { vm.toggleSubtitleOff() },
                    onMinimize = { isFullscreen = false },
                    onToggleFullscreen = { isFullscreen = true },
                    onToggleAutoNext = { vm.setAutoNext(!autoNext) },
                    onPrevEp = prevEp?.let { ep -> { onSwitchEpisode(state.animeId.ifBlank { animeId }, ep, anilistId, title, poster) } },
                    onNextEp = nextEp?.let { ep -> { onSwitchEpisode(state.animeId.ifBlank { animeId }, ep, anilistId, title, poster) } },
                    onEnded = { if (autoNext && nextEp != null) onSwitchEpisode(state.animeId.ifBlank { animeId }, nextEp, anilistId, title, poster) },
                    onError = { vm.tryNextServerOrFallback() },
                    onProgress = { cur, dur -> vm.saveProgress(title, poster, anilistId, state.animeId.ifBlank { animeId.orEmpty() }, episode, cur, dur) }
                )
                megaPlayUrl != null || state.embedUrl != null -> {
                    IframeWebViewPlayer(
                        url = megaPlayUrl ?: state.embedUrl!!,
                        isFullscreen = false,
                        onError = { if (megaPlayUrl == null) vm.tryNextServerOrFallback() }
                    )
                }
                state.externalUrl != null -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(20.dp)
                ) {
                    Icon(Icons.Filled.OpenInNew, null, tint = colors.primary, modifier = Modifier.size(38.dp))
                    Text(state.selectedServer?.name ?: "External Player", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Source ini tidak bisa di-embed di dalam app (proteksi situs sumber). Buka di browser / app eksternal untuk menonton.", color = colors.onSurfaceVariant, fontSize = 12.sp, textAlign = TextAlign.Center)
                    Button(
                        onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(state.externalUrl))) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
                    ) {
                        Icon(Icons.Filled.PlayCircle, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Player", fontWeight = FontWeight.Bold)
                    }
                }
                else -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(20.dp)
                ) {
                    Icon(Icons.Filled.ErrorOutline, null, tint = colors.errorLight, modifier = Modifier.size(34.dp))
                    Text(state.error ?: "Stream unavailable", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    if (anilistId != null) {
                        TextButton(onClick = { vm.enableMegaPlayFallback() }) {
                            Text("Try Alternative Server", color = colors.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Scrollable below player
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 36.dp)
        ) {
            // Title + Mode Selector (Sub EN / Dub EN / Sub ID matching WatchContent.tsx!)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column {
                        Text(title, fontSize = 18.sp, fontWeight = FontWeight.Black, color = colors.onBackground, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("Episode $episode", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurfaceVariant)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModeButton("Sub (EN)", Icons.Filled.ClosedCaption, state.mode == "sub", Modifier.weight(1f)) { vm.switchPlayerMode("sub") }
                        ModeButton("Dub (EN)", Icons.Filled.Mic, state.mode == "dub", Modifier.weight(1f)) { vm.switchPlayerMode("dub") }
                    }
                    ModeButton("Sub (ID)", Icons.Filled.ClosedCaption, state.mode == "sub-id", Modifier.fillMaxWidth()) { vm.switchPlayerMode("sub-id") }

                    val idResolutions = remember(state.servers, state.mode) {
                        if (state.mode != "sub-id") emptyList()
                        else state.servers.mapNotNull { s ->
                            val text = listOfNotNull(s.quality, s.name, s.id).joinToString(" ")
                            Regex("""(\d{3,4})p""", RegexOption.IGNORE_CASE).find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()
                                ?: when {
                                    text.contains("1080", true) -> 1080
                                    text.contains("720", true) -> 720
                                    text.contains("480", true) -> 480
                                    text.contains("360", true) -> 360
                                    else -> null
                                }
                        }.distinct().sortedDescending()
                    }
                    val selectedIdRes = remember(state.selectedServer) {
                        val s = state.selectedServer ?: return@remember null
                        val text = listOfNotNull(s.quality, s.name, s.id).joinToString(" ")
                        Regex("""(\d{3,4})p""", RegexOption.IGNORE_CASE).find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()
                            ?: when {
                                text.contains("1080", true) -> 1080
                                text.contains("720", true) -> 720
                                text.contains("480", true) -> 480
                                text.contains("360", true) -> 360
                                else -> null
                            }
                    }
                    if (state.mode == "sub-id") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (idResolutions.isNotEmpty()) {
                                Text("Quality", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    QualityChip("Auto", selectedIdRes == null) { vm.selectAutoServer() }
                                    idResolutions.forEach { h ->
                                        QualityChip("${h}p", selectedIdRes == h) { vm.selectServerByResolution(h) }
                                    }
                                }
                            } else if (state.servers.size > 1) {
                                Text("Source", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    state.servers.forEach { srv ->
                                        val selected = srv.id == state.selectedServer?.id
                                        QualityChip(srv.name, selected) { vm.selectServer(srv) }
                                    }
                                }
                            } else {
                                Text("Quality: Auto", fontSize = 12.sp, color = colors.onSurfaceVariant)
                            }
                        }
                    } else {
                        Text("Quality: Auto (HLS)", fontSize = 12.sp, color = colors.onSurfaceVariant)
                    }
                }
            }

            // Tabs: Episodes / Details
            item {
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.surfaceContainer))
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    listOf("episodes" to "Episodes", "details" to "Details").forEach { (key, label) ->
                        val active = mobileTab == key
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { mobileTab = key }
                                .padding(top = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (active) colors.primary else colors.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(if (active) colors.primary else Color.Transparent))
                        }
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.surfaceContainer))
            }

            if (mobileTab == "episodes") {
                item {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        if (state.episodeList.isEmpty()) {
                            Text("No episode list available.", color = colors.onSurfaceVariant, fontSize = 13.sp)
                        } else {
                            val epProgress = remember(history, animeId, anilistId) {
                                val m = mutableMapOf<String, Double>()
                                history.filter { it.animeId == state.animeId || (anilistId != null && it.anilistId == anilistId) }.forEach { e ->
                                    val dur = e.duration?.takeIf { it > 0 } ?: 1440.0
                                    val cur = e.currentTime ?: e.progressSeconds?.toDouble() ?: 0.0
                                    m[e.episode] = ((cur / dur) * 100.0).coerceIn(0.0, 100.0)
                                }
                                m
                            }
                            EpisodeRangeGrid(
                                episodes = state.episodeList,
                                currentEpisode = episode,
                                episodeProgress = epProgress,
                                chunkSize = 50,
                                onSelectEpisode = { ep ->
                                    onSwitchEpisode(state.animeId.ifBlank { animeId }, ep, anilistId, title, poster)
                                }
                            )
                        }
                    }
                }
            } else {
                // Details tab matching WatchContent.tsx renderDetails()
                item {
                    val m = state.media
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (m != null) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                m.format?.let {
                                    Box(modifier = Modifier.background(Color.White, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                                        Text(it.uppercase(), color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                m.genres.forEach { g ->
                                    Box(modifier = Modifier.background(colors.primaryContainer, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                                        Text(g.uppercase(), color = colors.onPrimaryContainer, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Text(m.displayTitle(titlePref), fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WatchStatBox("SCORE", m.score?.let { "★ ${String.format("%.1f", it)}" } ?: "-", colors.primary, Modifier.weight(1f))
                                WatchStatBox("POPULARITY", m.popularity?.let { "#$it" } ?: "-", Color.White, Modifier.weight(1f))
                                WatchStatBox("DURATION", m.duration?.let { "${it}m" } ?: "-", Color.White, Modifier.weight(1f))
                            }
                        }
                        val syn = state.episodeSynopsis.ifBlank { m?.synopsis.orEmpty() }
                        if (syn.isNotBlank()) {
                            Text("SYNOPSIS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White, letterSpacing = 0.8.sp)
                            Text(syn, fontSize = 13.sp, lineHeight = 20.sp, color = colors.onSurfaceVariant)
                        }
                        if (state.recommendations.isNotEmpty()) {
                            Text("MORE LIKE THIS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White, letterSpacing = 0.8.sp)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(state.recommendations, key = { it.id }) { rec ->
                                    Column(modifier = Modifier.width(96.dp).clickable { onOpenDetail(rec.id) }) {
                                        AsyncImage(
                                            model = rec.poster,
                                            contentDescription = rec.displayTitle(titlePref),
                                            modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(rec.displayTitle(titlePref), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        if (anilistId != null) {
                            CommentSection(
                                comments = state.comments,
                                loading = state.commentsLoading,
                                user = user,
                                episode = episode,
                                onPostComment = { text, cb -> vm.postComment(anilistId.toString(), episode, text, cb) },
                                onDeleteComment = { vm.deleteComment(it, isEpisode = true) },
                                onLoginClick = onOpenLogin
                            )
                        }
                    }
                }
            }
        }
    }

    // Report Link / Alternative Server Modal (matches WatchContent.tsx)
    if (showReportModal) {
        AlertDialog(
            onDismissRequest = { showReportModal = false },
            containerColor = colors.surfaceContainer,
            icon = {
                Box(
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(colors.error.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Flag, null, tint = colors.errorLight, modifier = Modifier.size(28.dp))
                }
            },
            title = { Text("Video Error / Not Playing?", color = Color.White, fontWeight = FontWeight.Black, textAlign = TextAlign.Center) },
            text = {
                Text(
                    "If all servers are currently down or unavailable, try the alternative embed server.",
                    color = colors.onSurfaceVariant,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.enableMegaPlayFallback()
                        showReportModal = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Try Alternative Server", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportModal = false }) { Text("Close", color = colors.onSurfaceVariant) }
            }
        )
    }

    if (showSubtitleDialog) {
        SubtitleDialog(
            value = customSubtitleInput,
            onValueChange = { customSubtitleInput = it },
            onDismiss = { showSubtitleDialog = false },
            onPickFile = { subtitleFilePicker.launch(arrayOf("text/vtt", "application/x-subrip", "text/plain", "*/*")) },
            onApply = {
                val v = customSubtitleInput.trim()
                if (v.isNotBlank()) vm.setCustomSubtitle(v, "Custom URL")
                showSubtitleDialog = false
            },
            onClear = { vm.clearCustomSubtitle(); customSubtitleInput = ""; showSubtitleDialog = false }
        )
    }
}

@Composable
private fun QualityChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = CerydraTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) colors.primary else colors.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (selected) colors.onPrimary else colors.onSurfaceVariant)
    }
}

@Composable
private fun ModeButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = CerydraTheme.colors
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.primary else colors.surfaceContainer)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) colors.onPrimary else colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (selected) colors.onPrimary else colors.onSurfaceVariant)
    }
}

@Composable
private fun WatchStatBox(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    val colors = CerydraTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceContainerHigh)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant, letterSpacing = 0.6.sp)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Black, color = valueColor)
    }
}
 
@Composable
private fun SubtitleDialog(
    value: String,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onPickFile: () -> Unit,
    onApply: () -> Unit,
    onClear: () -> Unit
) {
    val colors = CerydraTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceContainer,
        title = { Text("Custom Subtitle (Jimaku)", color = Color.White, fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Paste .vtt/.srt URL atau pilih file dari storage.", color = colors.onSurfaceVariant, fontSize = 12.sp)
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Subtitle URL") },
                    placeholder = { Text("https://.../subtitle.vtt") }
                )
                TextButton(onClick = onPickFile) {
                    Text("Pilih file (.vtt/.srt)", color = colors.primary, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(onClick = onApply, colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)) {
                Text("Apply URL", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onClear) { Text("Clear", color = colors.errorLight) }
                TextButton(onClick = onDismiss) { Text("Cancel", color = colors.onSurfaceVariant) }
            }
        }
    )
}
