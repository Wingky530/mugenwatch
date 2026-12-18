package com.mugenwatch.app.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mugenwatch.app.data.model.LibraryEntryDto
import com.mugenwatch.app.ui.MugenWatchViewModel
import com.mugenwatch.app.ui.components.AnimeCard
import com.mugenwatch.app.ui.components.ChessSpinner
import com.mugenwatch.app.ui.components.CommentSection
import com.mugenwatch.app.ui.components.EpisodeRangeGrid
import com.mugenwatch.app.ui.components.formatNumber
import com.mugenwatch.app.ui.theme.CerydraTheme
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    vm: MugenWatchViewModel,
    anilistId: Int,
    onBack: () -> Unit,
    onPlay: (allanimeId: String?, episode: String, title: String, poster: String?, anilistId: Int) -> Unit,
    onOpenDetail: (Int) -> Unit,
    onOpenLogin: () -> Unit
) {
    val colors = CerydraTheme.colors
    val context = LocalContext.current
    val state by vm.detail.collectAsState()
    val library by vm.library.collectAsState()
    val history by vm.history.collectAsState()
    val user by vm.user.collectAsState()
    val titlePref by vm.titlePref.collectAsState()

    var activeTab by remember { mutableStateOf("episodes") }
    var showAllChars by remember { mutableStateOf(false) }

    // MAL edit state
    var malEditing by remember { mutableStateOf(false) }
    var editStatus by remember { mutableStateOf("watching") }
    var editEpisode by remember { mutableStateOf("0") }
    var editScore by remember { mutableIntStateOf(0) }
    var statusDrop by remember { mutableStateOf(false) }
    var scoreDrop by remember { mutableStateOf(false) }

    LaunchedEffect(anilistId) { vm.loadDetail(anilistId) }
    LaunchedEffect(state.malTracking) {
        state.malTracking?.let {
            if (it.tracked) {
                editStatus = it.status ?: "watching"
                editEpisode = it.numWatchedEpisodes.toString()
                editScore = it.score
            }
        }
    }

    if (state.loading) {
        Box(modifier = Modifier.fillMaxSize().background(colors.background), contentAlignment = Alignment.Center) {
            ChessSpinner()
        }
        return
    }

    val media = state.media
    if (media == null) {
        Box(modifier = Modifier.fillMaxSize().background(colors.background), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(state.error ?: "Anime not found.", color = colors.onSurfaceVariant, fontSize = 16.sp)
                OutlinedButton(onClick = onBack) { Text("Go Back") }
            }
        }
        return
    }

    val displayTitle = media.displayTitle(titlePref)
    val nativeTitle = state.jikan?.titleJapanese ?: media.nativeTitle
    val romajiTitle = media.romajiTitle
    val inLibrary = library.any { it.anilistId == media.id || it.animeId == media.id.toString() }

    val animeHistory = remember(history, media.id, state.allanimeId) {
        history.filter { it.anilistId == media.id || it.animeId == media.id.toString() || (state.allanimeId != null && it.animeId == state.allanimeId) }
    }
    val epProgress = remember(animeHistory) {
        val m = mutableMapOf<String, Double>()
        animeHistory.forEach { e ->
            val dur = e.duration?.takeIf { it > 0 } ?: 1440.0
            val cur = e.currentTime ?: e.progressSeconds?.toDouble() ?: 0.0
            m[e.episode] = ((cur / dur) * 100.0).coerceIn(0.0, 100.0)
        }
        m
    }
    val latestWatched = remember(animeHistory) { animeHistory.maxByOrNull { it.timestamp } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.background),
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        // Full-bleed mobile poster hero (matches AnimeDetailPage.tsx)
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().height(420.dp)) {
                    AsyncImage(
                        model = media.poster ?: state.banner,
                        contentDescription = displayTitle,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to colors.background.copy(alpha = 0.25f),
                                    0.45f to Color.Transparent,
                                    0.72f to colors.background.copy(alpha = 0.85f),
                                    1.0f to colors.background
                                )
                            )
                    )
                }

                // Back button
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainer)
                        .border(1.dp, Color.White.copy(alpha = 0.1f), CircleShape)
                ) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Go Back", tint = Color.White)
                }

                // Overlaid title/badges/actions
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 290.dp, start = 20.dp, end = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (state.jikan?.type ?: media.format)?.let { fmt ->
                            Box(
                                modifier = Modifier
                                    .background(Color.White, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(fmt.uppercase(), color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        media.genres.take(5).forEach { g ->
                            Box(
                                modifier = Modifier
                                    .background(colors.primary, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(g.uppercase(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Text(
                        text = displayTitle,
                        fontSize = 26.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    if (!nativeTitle.isNullOrBlank() && nativeTitle != displayTitle) {
                        Text(nativeTitle, fontSize = 14.sp, color = Color.White.copy(alpha = 0.7f), textAlign = TextAlign.Center)
                    }
                    if (!romajiTitle.isNullOrBlank() && romajiTitle != displayTitle && romajiTitle != nativeTitle) {
                        Text(romajiTitle, fontSize = 12.sp, color = colors.secondary, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center)
                    }

                    val quick = listOfNotNull(
                        (state.jikan?.year ?: media.year)?.toString(),
                        (state.jikan?.episodes ?: media.episodes)?.let { "$it Eps" },
                        state.jikan?.status ?: media.statusLabel()
                    )
                    if (quick.isNotEmpty()) {
                        Text(quick.joinToString("  |  "), fontSize = 13.sp, color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.Medium)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Action Buttons: Watch + Save to List
                    val watchEp = latestWatched?.episode ?: state.episodes.firstOrNull()
                    if (watchEp != null && !state.allanimeId.isNullOrBlank()) {
                        Button(
                            onClick = { onPlay(state.allanimeId, watchEp, displayTitle, media.poster, media.id) },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
                        ) {
                            Icon(Icons.Filled.PlayArrow, null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (latestWatched != null) "Continue Ep. ${latestWatched.episode}" else "Watch Episode $watchEp",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (latestWatched != null) {
                            val pct = epProgress[latestWatched.episode] ?: 0.0
                            if (pct > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LinearProgressIndicator(
                                        progress = { (pct / 100.0).toFloat() },
                                        modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(999.dp)),
                                        color = colors.primaryContainer,
                                        trackColor = Color.White.copy(alpha = 0.1f)
                                    )
                                    Text("${pct.toInt()}%", fontSize = 10.sp, color = Color.White.copy(alpha = 0.4f), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                if (media.id > 0) onPlay(state.allanimeId, "1", displayTitle, media.poster, media.id)
                            },
                            enabled = !state.mappingLoading,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceContainerHigh, contentColor = Color.White)
                        ) {
                            Icon(Icons.Filled.PlayArrow, null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.mappingLoading) "Checking availability..." else "Try Fallback Player",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (inLibrary) {
                        Button(
                            onClick = {
                                vm.toggleLibrary(
                                    LibraryEntryDto(
                                        animeId = media.id.toString(),
                                        anilistId = media.id,
                                        animeName = media.romajiTitle ?: media.title,
                                        englishName = media.englishTitle,
                                        romajiName = media.romajiTitle,
                                        nativeName = media.nativeTitle,
                                        thumbnail = media.poster.orEmpty(),
                                        score = media.score,
                                        popularity = media.popularity,
                                        episodeCount = media.episodes
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceContainerHigh, contentColor = colors.primary)
                        ) {
                            Icon(Icons.Filled.Bookmark, null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Saved to List", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                vm.toggleLibrary(
                                    LibraryEntryDto(
                                        animeId = media.id.toString(),
                                        anilistId = media.id,
                                        animeName = media.romajiTitle ?: media.title,
                                        englishName = media.englishTitle,
                                        romajiName = media.romajiTitle,
                                        nativeName = media.nativeTitle,
                                        thumbnail = media.poster.orEmpty(),
                                        score = media.score,
                                        popularity = media.popularity,
                                        episodeCount = media.episodes
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Icon(Icons.Outlined.BookmarkBorder, null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save to List", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        // Tabs: Episodes / Overview
        item {
            Spacer(modifier = Modifier.height(22.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                listOf("episodes" to "Episodes", "overview" to "Overview").forEach { (key, label) ->
                    val active = activeTab == key
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { activeTab = key }
                            .padding(top = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = label,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) colors.primary else colors.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(if (active) colors.primary else Color.White.copy(alpha = 0.1f))
                        )
                    }
                }
            }
        }

        if (activeTab == "episodes") {
            item {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                    when {
                        state.mappingLoading -> Text("Loading episodes...", color = colors.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
                        state.episodes.isEmpty() -> Text("No episodes found or upcoming.", color = colors.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
                        else -> EpisodeRangeGrid(
                            episodes = state.episodes,
                            currentEpisode = latestWatched?.episode,
                            episodeProgress = epProgress,
                            chunkSize = 100,
                            onSelectEpisode = { ep ->
                                onPlay(state.allanimeId, ep, displayTitle, media.poster, media.id)
                            }
                        )
                    }
                }
            }
        } else {
            // Synopsis
            if (state.synopsis.isNotBlank() || !state.jikan?.synopsis.isNullOrBlank()) {
                item {
                    val syn = (state.jikan?.synopsis ?: state.synopsis).replace("[Written by MAL Rewrite]", "").trim()
                    Text(
                        text = syn,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                    )
                }
            }

            // Trailer CTA
            state.trailerUrl?.let { url ->
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DetailSectionTitle("Trailer")
                        Button(
                            onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceContainer, contentColor = colors.primary)
                        ) {
                            Icon(Icons.Filled.PlayArrow, null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Watch Trailer on YouTube", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Opening / Ending Songs from Jikan
            val themes = state.jikan?.theme
            if (themes != null && (themes.openings.isNotEmpty() || themes.endings.isNotEmpty())) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DetailSectionTitle("Opening / Ending Songs")
                        if (themes.openings.isNotEmpty()) {
                            Text("OPENINGS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.secondary, letterSpacing = 0.8.sp)
                            themes.openings.forEachIndexed { idx, song ->
                                Text("OP${idx + 1}  $song", fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
                            }
                        }
                        if (themes.endings.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("ENDINGS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.secondary, letterSpacing = 0.8.sp)
                            themes.endings.forEachIndexed { idx, song ->
                                Text("ED${idx + 1}  $song", fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
                            }
                        }
                    }
                }
            }

            // Characters
            if (state.characters.isNotEmpty()) {
                item {
                    val shown = if (showAllChars) state.characters else state.characters.take(8)
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DetailSectionTitle("Characters")
                        shown.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { ch ->
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.surfaceContainer)
                                            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AsyncImage(
                                            model = ch.image,
                                            contentDescription = ch.name,
                                            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ch.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(ch.role, fontSize = 10.sp, color = colors.onSurfaceVariant, maxLines = 1)
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                        if (state.characters.size > 8) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceContainer)
                                    .clickable { showAllChars = !showAllChars }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (showAllChars) "Show Less Characters" else "View All ${state.characters.size} Characters",
                                    color = colors.primary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Recommendations
            if (state.recommendations.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) { DetailSectionTitle("Recommendations") }
                        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(state.recommendations, key = { it.id }) { rec ->
                                AnimeCard(
                                    title = rec.displayTitle(titlePref),
                                    thumbnail = rec.poster,
                                    score = rec.score,
                                    formatLabel = rec.format,
                                    episodeCount = rec.episodes,
                                    showPopularity = false,
                                    modifier = Modifier.width(136.dp),
                                    onClick = { onOpenDetail(rec.id) }
                                )
                            }
                        }
                    }
                }
            }

            // Comments Section
            item {
                CommentSection(
                    comments = state.comments,
                    loading = state.commentsLoading,
                    user = user,
                    episode = null,
                    onPostComment = { text, cb -> vm.postComment(anilistId.toString(), null, text, cb) },
                    onDeleteComment = { vm.deleteComment(it, isEpisode = false) },
                    onLoginClick = onOpenLogin,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        }

        // Right Sidebar Content (shown below on mobile): Stats Grid + MAL Tracking + Information Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Stats 2x2 Grid
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceContainer)
                        .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                        .padding(vertical = 20.dp, horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        DetailStatCell(Icons.Filled.Star, "SCORE", (state.jikan?.score ?: media.score)?.let { String.format("%.2f", it) } ?: "N/A", colors.star, Modifier.weight(1f))
                        DetailStatCell(Icons.Filled.EmojiEvents, "RANK", state.jikan?.rank?.let { "#$it" } ?: "#?", Color.White, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        DetailStatCell(Icons.Filled.TrendingUp, "POPULARITY", (state.jikan?.popularity ?: media.popularity)?.let { "#$it" } ?: "#?", Color.White, Modifier.weight(1f))
                        DetailStatCell(Icons.Filled.Group, "MEMBERS", state.jikan?.members?.let { formatNumber(it) } ?: "0", Color.White, Modifier.weight(1f))
                    }
                }

                // MAL Tracking Card (only when logged in)
                if (user != null && user?.malUsername != null && state.malId != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceContainer)
                            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("MAL TRACKING", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White, letterSpacing = 0.8.sp)
                        if (malEditing) {
                            Box {
                                OutlinedButton(onClick = { statusDrop = true }, modifier = Modifier.fillMaxWidth()) {
                                    Text(editStatus.replace("_", " ").replaceFirstChar { it.uppercase() }, color = Color.White)
                                }
                                DropdownMenu(expanded = statusDrop, onDismissRequest = { statusDrop = false }) {
                                    listOf("watching", "completed", "plan_to_watch", "on_hold", "dropped").forEach { s ->
                                        DropdownMenuItem(text = { Text(s.replace("_", " ").replaceFirstChar { it.uppercase() }) }, onClick = { editStatus = s; statusDrop = false })
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = editEpisode,
                                    onValueChange = { if (it.all { ch -> ch.isDigit() }) editEpisode = it },
                                    label = { Text("Episode") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Box {
                                    OutlinedButton(onClick = { scoreDrop = true }) {
                                        Text(if (editScore > 0) "Score $editScore" else "Score -", color = Color.White)
                                    }
                                    DropdownMenu(expanded = scoreDrop, onDismissRequest = { scoreDrop = false }) {
                                        (0..10).forEach { sc ->
                                            DropdownMenuItem(text = { Text(if (sc == 0) "-" else "$sc") }, onClick = { editScore = sc; scoreDrop = false })
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        vm.updateMalEntry(
                                            state.malId!!,
                                            editStatus,
                                            editEpisode.toIntOrNull(),
                                            editScore.takeIf { it > 0 },
                                            media.episodes
                                        )
                                        malEditing = false
                                    },
                                    enabled = !state.malSaving,
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
                                ) { Text(if (state.malSaving) "Saving..." else "Save", fontWeight = FontWeight.Bold) }
                                OutlinedButton(onClick = { malEditing = false }) { Text("Cancel", color = Color.White) }
                            }
                        } else {
                            val tracking = state.malTracking
                            if (tracking?.tracked == true) {
                                InfoRow("Status", tracking.status?.replace("_", " ")?.replaceFirstChar { it.uppercase() } ?: "Unknown")
                                InfoRow("Progress", "${tracking.numWatchedEpisodes}${media.episodes?.let { " / $it" } ?: ""}")
                                if (tracking.score > 0) InfoRow("Score", "${tracking.score}/10", valueColor = colors.primary)
                                Button(
                                    onClick = { malEditing = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.1f), contentColor = Color.White)
                                ) { Text("Edit", fontWeight = FontWeight.Bold) }
                            } else {
                                Text("Not in your MAL list.", fontSize = 12.sp, color = colors.onSurfaceVariant)
                                Button(
                                    onClick = { vm.updateMalEntry(state.malId!!, "plan_to_watch", null, null, null) },
                                    enabled = !state.malSaving,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
                                ) { Text(if (state.malSaving) "Adding..." else "Add to MAL List", fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }

                // Information Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceContainer)
                        .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("INFORMATION", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White, letterSpacing = 0.8.sp)
                    if (state.nextAiringEpisode != null && state.nextAiringAt != null) {
                        var left by remember(state.nextAiringAt) { mutableStateOf(state.nextAiringAt!! - System.currentTimeMillis() / 1000L) }
                        LaunchedEffect(state.nextAiringAt) {
                            while (left > 0) {
                                delay(1000)
                                left = state.nextAiringAt!! - System.currentTimeMillis() / 1000L
                            }
                        }
                        val label = if (left <= 0) "Airing Now" else {
                            val d = left / 86400; val h = (left % 86400) / 3600; val m = (left % 3600) / 60
                            "Ep ${state.nextAiringEpisode} • ${d}d ${h}h ${m}m"
                        }
                        InfoRow("Airing Next", label, labelColor = colors.primary, valueColor = colors.primary)
                    }
                    state.startDateText?.let { InfoRow("Release Date", it) }
                    InfoRow("Format", state.jikan?.type ?: media.format ?: "Unknown")
                    InfoRow("Episodes", (state.jikan?.episodes ?: media.episodes)?.toString() ?: "Unknown")
                    InfoRow("Duration", state.jikan?.duration ?: media.duration?.let { "$it min" } ?: "Unknown")
                    InfoRow("Status", state.jikan?.status ?: media.statusLabel() ?: "Unknown")
                    InfoRow("Season", if (media.season != null && media.year != null) "${media.season.lowercase().replaceFirstChar { it.uppercase() }} ${media.year}" else "Unknown")
                    InfoRow("Source", state.jikan?.source ?: media.source?.replace("_", " ") ?: "Unknown")
                    val studios = state.jikan?.studios?.map { it.name }?.ifEmpty { state.studios } ?: state.studios
                    InfoRow("Studios", if (studios.isNotEmpty()) studios.joinToString(", ") else "Unknown", valueColor = colors.primary)
                }
            }
        }
    }
}

@Composable
private fun DetailSectionTitle(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Box(modifier = Modifier.weight(1f).height(1.dp).background(Color.White.copy(alpha = 0.1f)))
    }
}

@Composable
private fun DetailStatCell(icon: ImageVector, label: String, value: String, iconTint: Color, modifier: Modifier = Modifier) {
    val colors = CerydraTheme.colors
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(14.dp))
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant, letterSpacing = 0.6.sp)
        }
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White)
    }
}

@Composable
private fun InfoRow(label: String, value: String, labelColor: Color? = null, valueColor: Color = Color.White) {
    val colors = CerydraTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 13.sp, color = labelColor ?: colors.onSurfaceVariant, fontWeight = if (labelColor != null) FontWeight.Bold else FontWeight.Normal)
            Text(value, fontSize = 13.sp, color = valueColor, fontWeight = FontWeight.Medium, textAlign = TextAlign.End, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 16.dp))
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.05f)))
    }
}
