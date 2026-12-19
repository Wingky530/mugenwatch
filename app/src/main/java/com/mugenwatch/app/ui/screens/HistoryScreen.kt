package com.mugenwatch.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mugenwatch.app.data.model.WatchHistoryEntryDto
import com.mugenwatch.app.ui.MugenWatchViewModel
import com.mugenwatch.app.ui.components.ProgressBorderBox
import com.mugenwatch.app.ui.components.formatTimeMMSS
import com.mugenwatch.app.ui.components.resolveLiveTitle
import com.mugenwatch.app.ui.theme.CerydraTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun formatHistoryDate(ts: Long): String {
    val date = Calendar.getInstance().apply { timeInMillis = ts }
    val now = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    return when {
        date.get(Calendar.YEAR) == now.get(Calendar.YEAR) && date.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) -> "Today"
        date.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) && date.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR) -> "Yesterday"
        else -> SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(ts))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryScreen(
    vm: MugenWatchViewModel,
    onOpenWatch: (animeId: String, anilistId: Int?, episode: String, title: String, poster: String?) -> Unit,
    onExplore: () -> Unit
) {
    val colors = CerydraTheme.colors
    val history by vm.history.collectAsState()
    val liveTitles by vm.liveTitles.collectAsState()
    val titlePref by vm.titlePref.collectAsState()

    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val filtered = remember(history, searchQuery) {
        if (searchQuery.isBlank()) history
        else history.filter { it.animeName.contains(searchQuery, ignoreCase = true) }
    }
    val latest = history.firstOrNull()
    val grouped = remember(filtered) {
        filtered.groupBy { formatHistoryDate(it.timestamp) }.entries.toList()
    }

    fun toggleSelect(key: String) {
        selectedKeys = if (key in selectedKeys) {
            val n = selectedKeys - key
            if (n.isEmpty()) isSelectionMode = false
            n
        } else selectedKeys + key
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        if (isSelectionMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .background(colors.surfaceContainerHigh)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { isSelectionMode = false; selectedKeys = emptySet() }) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                }
                Text("${selectedKeys.size} Selected", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                IconButton(onClick = { selectedKeys = filtered.map { "${it.animeId}|${it.episode}" }.toSet() }) {
                    Icon(Icons.Filled.SelectAll, contentDescription = "Select all", tint = Color.White)
                }
                IconButton(onClick = {
                    val all = filtered.map { "${it.animeId}|${it.episode}" }.toSet()
                    selectedKeys = all - selectedKeys
                }) {
                    Icon(Icons.Filled.Deselect, contentDescription = "Inverse", tint = Color.White)
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = colors.errorLight)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 104.dp)
        ) {
            // Edge-to-edge Hero Card for Latest Watch (matches HistoryPage.tsx)
            if (!isSelectionMode && latest != null) {
                item {
                    val id = latest.anilistId ?: latest.animeId.toIntOrNull()
                    val live = id?.let { liveTitles[it] }
                    val heroTitle = resolveLiveTitle(live?.first, live?.second, live?.third, latest.animeName, titlePref)
                    val cur = latest.currentTime ?: latest.progressSeconds?.toDouble() ?: 0.0
                    val dur = latest.duration?.takeIf { it > 0 } ?: 1440.0
                    val pct = ((cur / dur) * 100.0).coerceIn(0.0, 100.0)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                    ) {
                        AsyncImage(
                            model = latest.thumbnail,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize().alpha(0.45f),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to colors.background.copy(alpha = 0.65f),
                                        0.5f to colors.background.copy(alpha = 0.55f),
                                        1f to colors.background
                                    )
                                )
                        )

                        // Floating header over hero
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isSearchActive) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surfaceContainerHigh),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { isSearchActive = false; searchQuery = "" }) {
                                        Icon(Icons.Filled.ArrowBack, null, tint = Color.White)
                                    }
                                    TextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        placeholder = { Text("Search history...", color = Color.White.copy(alpha = 0.35f)) },
                                        singleLine = true,
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent,
                                            focusedIndicatorColor = Color.Transparent,
                                            unfocusedIndicatorColor = Color.Transparent,
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("HISTORY", fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp, color = Color.White)
                                    Text("${history.size} episodes watched", fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.Medium)
                                }
                                IconButton(onClick = { isSearchActive = true }) {
                                    Icon(Icons.Filled.Search, contentDescription = "Search history", tint = Color.White)
                                }
                            }
                        }

                        // Hero content row
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            ProgressBorderBox(
                                progressPercent = pct,
                                cornerRadius = 10.dp,
                                strokeWidth = 3.dp,
                                modifier = Modifier
                                    .width(106.dp)
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .combinedClickable(
                                        onClick = { onOpenWatch(latest.animeId, latest.anilistId, latest.episode, heroTitle, latest.thumbnail) },
                                        onLongClick = {
                                            isSelectionMode = true
                                            selectedKeys = setOf("${latest.animeId}|${latest.episode}")
                                        }
                                    )
                            ) {
                                AsyncImage(
                                    model = latest.thumbnail,
                                    contentDescription = heroTitle,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(heroTitle, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("Episode ${latest.episode}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                                if (cur > 0) {
                                    Text(
                                        "${formatTimeMMSS(cur)} / ${formatTimeMMSS(latest.duration ?: 0.0)}",
                                        fontSize = 12.sp,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(
                                    onClick = { onOpenWatch(latest.animeId, latest.anilistId, latest.episode, heroTitle, latest.thumbnail) },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("CONTINUE WATCHING", fontWeight = FontWeight.Black, fontSize = 12.sp, letterSpacing = 0.5.sp)
                                }
                            }
                        }
                    }
                }
            } else if (!isSelectionMode && latest == null) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)) {
                        Text("HISTORY", fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp, color = Color.White)
                        Text("0 episodes watched", fontSize = 13.sp, color = colors.onSurfaceVariant)
                    }
                }
            }

            if (grouped.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp, vertical = 80.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.size(76.dp).clip(CircleShape).background(colors.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(34.dp))
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            if (searchQuery.isNotBlank()) "No results found" else "No watch history yet",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            if (searchQuery.isNotBlank()) "No watch history found matching \"$searchQuery\"."
                            else "Episodes you watch will show up here.",
                            fontSize = 13.sp,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (searchQuery.isBlank()) {
                            Spacer(modifier = Modifier.height(20.dp))
                            OutlinedButton(
                                onClick = onExplore,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Text("Explore Anime", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                grouped.forEachIndexed { groupIdx, (dateLabel, itemsInGroup) ->
                    if (groupIdx == 0 && itemsInGroup.size == 1 && !isSelectionMode) return@forEachIndexed
                    item(key = "hdr_$dateLabel") {
                        Text(
                            text = dateLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.background)
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                    itemsIndexed(itemsInGroup, key = { _, e -> "${e.animeId}|${e.episode}" }) { idx, entry ->
                        if (!isSelectionMode && groupIdx == 0 && idx == 0) return@itemsIndexed
                        val key = "${entry.animeId}|${entry.episode}"
                        val isSelected = key in selectedKeys
                        val intId = entry.anilistId ?: entry.animeId.toIntOrNull()
                        val live = intId?.let { liveTitles[it] }
                        val display = resolveLiveTitle(live?.first, live?.second, live?.third, entry.animeName, titlePref)
                        val cur = entry.currentTime ?: entry.progressSeconds?.toDouble() ?: 0.0
                        val dur = entry.duration?.takeIf { it > 0 } ?: 1440.0
                        val pct = ((cur / dur) * 100.0).coerceIn(0.0, 100.0)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isSelected) colors.primary.copy(alpha = 0.1f) else Color.Transparent)
                                .combinedClickable(
                                    onClick = {
                                        if (isSelectionMode) toggleSelect(key)
                                        else onOpenWatch(entry.animeId, entry.anilistId, entry.episode, display, entry.thumbnail)
                                    },
                                    onLongClick = {
                                        if (!isSelectionMode) {
                                            isSelectionMode = true
                                            selectedKeys = setOf(key)
                                        }
                                    }
                                )
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (isSelectionMode) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) colors.primary else Color.Transparent)
                                        .border(2.dp, if (isSelected) colors.primary else colors.onSurfaceVariant, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) Icon(Icons.Filled.Check, null, tint = colors.onPrimary, modifier = Modifier.size(14.dp))
                                }
                            }
                            ProgressBorderBox(
                                progressPercent = pct,
                                cornerRadius = 6.dp,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier
                                    .width(64.dp)
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(6.dp))
                            ) {
                                AsyncImage(
                                    model = entry.thumbnail,
                                    contentDescription = display,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(display, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Episode ${entry.episode}", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.onSurfaceVariant)
                                if (cur > 0) {
                                    Text(
                                        "${formatTimeMMSS(cur)} / ${formatTimeMMSS(entry.duration ?: 0.0)}",
                                        fontSize = 11.sp,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.surfaceContainerHigh,
            title = { Text("Delete ${selectedKeys.size} history items?", color = Color.White, fontWeight = FontWeight.Bold) },
            confirmButton = {
                TextButton(onClick = {
                    val animeIds = selectedKeys.map { it.substringBefore("|") }.toSet()
                    vm.deleteHistoryEntries(animeIds)
                    selectedKeys = emptySet()
                    isSelectionMode = false
                    showDeleteConfirm = false
                }) { Text("Delete", color = colors.errorLight, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel", color = colors.onSurfaceVariant) }
            }
        )
    }
}
