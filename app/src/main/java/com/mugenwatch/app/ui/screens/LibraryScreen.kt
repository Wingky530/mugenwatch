package com.mugenwatch.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.mugenwatch.app.data.model.LibraryCategoryDto
import com.mugenwatch.app.data.model.LibraryEntryDto
import com.mugenwatch.app.data.model.LibrarySettingsDto
import com.mugenwatch.app.ui.MugenWatchViewModel
import com.mugenwatch.app.ui.components.AnimeCard
import com.mugenwatch.app.ui.components.resolveLiveTitle
import com.mugenwatch.app.ui.theme.CerydraTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    vm: MugenWatchViewModel,
    onOpenDetail: (Int) -> Unit,
    onExplore: () -> Unit
) {
    val colors = CerydraTheme.colors
    val context = LocalContext.current
    val entries by vm.library.collectAsState()
    val categories by vm.categories.collectAsState()
    val settings by vm.librarySettings.collectAsState()
    val liveTitles by vm.liveTitles.collectAsState()
    val titlePref by vm.titlePref.collectAsState()
    val history by vm.history.collectAsState()
    val isSyncing by vm.librarySyncing.collectAsState()
    val syncProgress by vm.librarySyncProgress.collectAsState()

    val scope = rememberCoroutineScope()
    var searchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showHeaderMenu by remember { mutableStateOf(false) }
    var showFilterModal by remember { mutableStateOf(false) }
    var showCreateCat by remember { mutableStateOf(false) }
    var showCategoryModal by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var newCatName by remember { mutableStateOf("") }

    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val historyMap = remember(history) {
        val m = mutableMapOf<String, Long>()
        history.forEach { h ->
            val cur = m[h.animeId] ?: 0L
            if (h.timestamp > cur) m[h.animeId] = h.timestamp
        }
        m
    }

    val views = remember(categories) {
        listOf<LibraryCategoryDto?>(null) + categories
    }
    val pagerState = rememberPagerState(pageCount = { views.size })

    fun filterAndSort(catId: String?): List<LibraryEntryDto> {
        val filtered = entries.filter { e ->
            val matchesSearch = searchQuery.isBlank() ||
                e.animeName.contains(searchQuery, true) ||
                (e.englishName?.contains(searchQuery, true) == true)
            val matchesCat = catId == null || catId in e.categoryIds
            matchesSearch && matchesCat
        }
        val sorted = when (settings.sortBy) {
            "names" -> filtered.sortedBy { (it.englishName ?: it.animeName).lowercase() }
            "rated" -> filtered.sortedBy { it.score ?: 0.0 }
            "popular" -> filtered.sortedBy { it.popularity?.let { p -> -p } ?: -999_999 }
            "episodes" -> filtered.sortedBy { it.episodeCount ?: 0 }
            "last_watch" -> filtered.sortedBy { historyMap[it.animeId] ?: 0L }
            "last_updated" -> filtered.sortedBy { it.lastUpdated ?: it.dateAdded }
            "random" -> filtered.shuffled()
            else -> filtered.sortedBy { it.dateAdded }
        }
        return if (settings.sortOrder == "desc" && settings.sortBy != "random") sorted.reversed() else sorted
    }

    fun toggleSelect(id: String) {
        selectedIds = if (id in selectedIds) {
            val n = selectedIds - id
            if (n.isEmpty()) isSelectionMode = false
            n
        } else selectedIds + id
    }

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header OR Selection Mode Top Bar
            if (isSelectionMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .background(colors.surfaceContainerHigh)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { isSelectionMode = false; selectedIds = emptySet() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = Color.White)
                    }
                    Text("${selectedIds.size} Selected", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                    IconButton(onClick = { selectedIds = entries.map { it.animeId }.toSet() }) {
                        Icon(Icons.Filled.SelectAll, contentDescription = "Select all", tint = Color.White)
                    }
                    IconButton(onClick = {
                        selectedIds = entries.map { it.animeId }.filterNot { it in selectedIds }.toSet()
                    }) {
                        Icon(Icons.Filled.Deselect, contentDescription = "Inverse", tint = Color.White)
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = colors.errorLight)
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (searchActive) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceContainerHigh)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { searchActive = false; searchQuery = "" }) {
                                Icon(Icons.Filled.ArrowBack, contentDescription = "Close search", tint = colors.onSurfaceVariant)
                            }
                            TextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search in library...", color = Color.White.copy(alpha = 0.35f)) },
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
                            val titleText = if (!settings.showCategoryTabs) {
                                views.getOrNull(pagerState.currentPage)?.name?.uppercase() ?: "MY ANIME"
                            } else "LIBRARY"
                            Text(titleText, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 0.6.sp, color = Color.White)
                            if (settings.showItemCount && !settings.showCategoryTabs) {
                                Text("${entries.size} anime", fontSize = 12.sp, color = colors.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { searchActive = true }) {
                            Icon(Icons.Filled.Search, contentDescription = "Search", tint = colors.onSurfaceVariant)
                        }
                        IconButton(onClick = { showFilterModal = true }) {
                            Icon(Icons.Filled.FilterList, contentDescription = "Filter", tint = colors.onSurfaceVariant)
                        }
                        Box {
                            IconButton(onClick = { showHeaderMenu = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = colors.onSurfaceVariant)
                            }
                            DropdownMenu(
                                expanded = showHeaderMenu,
                                onDismissRequest = { showHeaderMenu = false },
                                modifier = Modifier.background(colors.surfaceContainerHigh)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Select items", color = Color.White) },
                                    leadingIcon = { Icon(Icons.Filled.SelectAll, null, tint = colors.onSurfaceVariant) },
                                    onClick = { showHeaderMenu = false; isSelectionMode = true; selectedIds = emptySet() }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isSyncing) "Syncing $syncProgress%" else "Sync Library", color = Color.White) },
                                    leadingIcon = { Icon(Icons.Filled.Sync, null, tint = colors.onSurfaceVariant) },
                                    onClick = { showHeaderMenu = false; vm.syncLibraryMetadata() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Create category", color = Color.White) },
                                    leadingIcon = { Icon(Icons.Filled.CreateNewFolder, null, tint = colors.onSurfaceVariant) },
                                    onClick = { showHeaderMenu = false; newCatName = ""; showCreateCat = true }
                                )
                            }
                        }
                    }
                }
            }

            // Category Tabs (horizontal scrollable)
            if (!isSelectionMode && categories.isNotEmpty() && settings.showCategoryTabs) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    views.forEachIndexed { idx, cat ->
                        val active = pagerState.currentPage == idx
                        val count = remember(entries, searchQuery, cat) { filterAndSort(cat?.id).size }
                        Column(
                            modifier = Modifier
                                .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(
                                    text = cat?.name ?: "All Anime",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) colors.primary else colors.onSurfaceVariant
                                )
                                if (settings.showItemCount) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (active) colors.primary.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f))
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text("$count", fontSize = 10.sp, color = if (active) colors.primary else colors.onSurfaceVariant)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (active) 36.dp else 0.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(colors.primaryContainer)
                            )
                        }
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))
            }

            // Swipeable category panels
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                val cat = views[page]
                val panelEntries = filterAndSort(cat?.id)

                if (panelEntries.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("♛", fontSize = 36.sp, color = colors.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            if (searchQuery.isNotBlank()) "No Pieces Found" else "No Pieces in Your Collection",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            if (searchQuery.isNotBlank()) "No anime found matching \"$searchQuery\"."
                            else "Build your arsenal. Save anime to your library and command them like a queen commands her board.",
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
                } else if (settings.displayMode == "grid") {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 110.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(panelEntries.chunked(2)) { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                pair.forEach { entry ->
                                    val intId = entry.anilistId ?: entry.animeId.toIntOrNull()
                                    val live = intId?.let { liveTitles[it] }
                                    val display = resolveLiveTitle(
                                        live?.first ?: entry.englishName,
                                        live?.second ?: entry.romajiName,
                                        live?.third ?: entry.nativeName,
                                        entry.animeName,
                                        titlePref
                                    )
                                    val isSel = entry.animeId in selectedIds
                                    AnimeCard(
                                        title = display,
                                        thumbnail = entry.thumbnail,
                                        score = entry.score,
                                        popularity = entry.popularity,
                                        episodeCount = entry.episodeCount,
                                        showRating = settings.showRating,
                                        showEpisode = settings.showEpisode,
                                        showPopularity = settings.showPopularity,
                                        isSelectionMode = isSelectionMode,
                                        isSelected = isSel,
                                        modifier = Modifier.weight(1f),
                                        onLongClick = {
                                            if (!isSelectionMode) {
                                                isSelectionMode = true
                                                selectedIds = setOf(entry.animeId)
                                            }
                                        },
                                        onClick = {
                                            if (isSelectionMode) toggleSelect(entry.animeId)
                                            else if (intId != null && intId > 0) onOpenDetail(intId)
                                        }
                                    )
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    // List Display Mode
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 110.dp)
                    ) {
                        items(panelEntries, key = { it.animeId }) { entry ->
                            val intId = entry.anilistId ?: entry.animeId.toIntOrNull()
                            val live = intId?.let { liveTitles[it] }
                            val display = resolveLiveTitle(
                                live?.first ?: entry.englishName,
                                live?.second ?: entry.romajiName,
                                live?.third ?: entry.nativeName,
                                entry.animeName,
                                titlePref
                            )
                            val isSel = entry.animeId in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isSel) colors.primary.copy(alpha = 0.1f) else Color.Transparent)
                                    .combinedClickable(
                                        onClick = {
                                            if (isSelectionMode) toggleSelect(entry.animeId)
                                            else if (intId != null && intId > 0) onOpenDetail(intId)
                                        },
                                        onLongClick = {
                                            if (!isSelectionMode) {
                                                isSelectionMode = true
                                                selectedIds = setOf(entry.animeId)
                                            }
                                        }
                                    )
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                AsyncImage(
                                    model = entry.thumbnail,
                                    contentDescription = display,
                                    modifier = Modifier.width(68.dp).height(98.dp).clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(display, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    if (settings.showEpisode && entry.episodeCount != null) {
                                        Text("${entry.episodeCount} Episodes", fontSize = 12.sp, color = colors.onSurfaceVariant)
                                    }
                                    if (settings.showRating && entry.score != null && entry.score > 0) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Icon(Icons.Filled.Star, contentDescription = null, tint = colors.star, modifier = Modifier.size(12.dp))
                                            Text(String.format("%.1f", entry.score), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                    if (settings.showPopularity && entry.popularity != null) {
                                        Text("#${entry.popularity}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.secondary)
                                    }
                                }
                                if (isSelectionMode) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (isSel) colors.primary else Color.Black.copy(alpha = 0.5f))
                                            .border(2.dp, if (isSel) colors.primary else Color.White.copy(alpha = 0.5f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSel) Icon(Icons.Filled.Check, null, tint = colors.onPrimary, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom selection action bar (Category + Share)
        if (isSelectionMode) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(colors.surfaceContainerHigh)
                    .border(1.dp, Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { showCategoryModal = true },
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
                ) {
                    Icon(Icons.Filled.Folder, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Category", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        val selected = entries.filter { it.animeId in selectedIds }
                        val text = "Anime Recommendations from Cerydra:\n" +
                            selected.mapIndexed { i, e -> "${i + 1}. ${e.animeName}" }.joinToString("\n") +
                            "\n\nWatch on Cerydra!"
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Library"))
                        isSelectionMode = false
                        selectedIds = emptySet()
                    },
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Icon(Icons.Filled.Share, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Create category dialog
    if (showCreateCat) {
        AlertDialog(
            onDismissRequest = { showCreateCat = false },
            containerColor = colors.surfaceContainerHigh,
            title = { Text("Create Category", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newCatName,
                    onValueChange = { newCatName = it },
                    placeholder = { Text("Category name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newCatName.isNotBlank()) vm.addCategory(newCatName)
                    showCreateCat = false
                }) { Text("Create", color = colors.primary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCat = false }) { Text("Cancel", color = colors.onSurfaceVariant) }
            }
        )
    }

    // Assign categories dialog
    if (showCategoryModal) {
        var localCats by remember(selectedIds, categories) {
            val selected = entries.filter { it.animeId in selectedIds }
            val common = categories.filter { c -> selected.isNotEmpty() && selected.all { c.id in it.categoryIds } }.map { it.id }.toSet()
            mutableStateOf(common)
        }
        AlertDialog(
            onDismissRequest = { showCategoryModal = false },
            containerColor = colors.surfaceContainer,
            title = { Text("Set Category", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (categories.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .clickable { showCategoryModal = false; newCatName = ""; showCreateCat = true }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Add, null, tint = colors.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create new category", color = colors.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        categories.forEach { cat ->
                            val checked = cat.id in localCats
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        localCats = if (checked) localCats - cat.id else localCats + cat.id
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { localCats = if (it) localCats + cat.id else localCats - cat.id },
                                    colors = CheckboxDefaults.colors(checkedColor = colors.primary)
                                )
                                Text(cat.name, color = Color.White, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.setCategoriesForEntries(selectedIds, localCats.toList())
                    showCategoryModal = false
                    isSelectionMode = false
                    selectedIds = emptySet()
                }) { Text("Save", color = colors.primary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCategoryModal = false }) { Text("Cancel", color = colors.onSurfaceVariant) }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.surfaceContainerHigh,
            title = { Text("Remove ${selectedIds.size} anime?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("Selected entries will be removed from your library.", color = colors.onSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = {
                    vm.removeFromLibrary(selectedIds)
                    selectedIds = emptySet()
                    isSelectionMode = false
                    showDeleteConfirm = false
                }) { Text("Remove", color = colors.errorLight, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel", color = colors.onSurfaceVariant) }
            }
        )
    }

    if (showFilterModal) {
        LibraryFilterModal(
            settings = settings,
            onSave = { vm.updateLibrarySettings(it) },
            onDismiss = { showFilterModal = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LibraryFilterModal(
    settings: LibrarySettingsDto,
    onSave: (LibrarySettingsDto) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = CerydraTheme.colors
    var tab by remember { mutableStateOf("SORT") }
    val sorts = listOf(
        "last_added" to "Date Added",
        "last_watch" to "Last Watched",
        "last_updated" to "Last Updated",
        "names" to "Alphabetical",
        "rated" to "Score",
        "popular" to "Popularity",
        "episodes" to "Episodes",
        "random" to "Random"
    )

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(onClick = onDismiss)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surfaceContainerHigh)
                    .clickable(enabled = false) {}
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    listOf("SORT", "DISPLAY").forEach { t ->
                        val active = tab == t
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { tab = t }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(t, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (active) colors.primary else colors.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(modifier = Modifier.width(if (active) 48.dp else 0.dp).height(2.dp).background(colors.primary))
                        }
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (tab == "SORT") {
                        sorts.forEach { (key, label) ->
                            val active = settings.sortBy == key
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) colors.primary.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f))
                                    .clickable {
                                        val nextOrder = if (active) {
                                            if (settings.sortOrder == "desc") "asc" else "desc"
                                        } else "desc"
                                        onSave(settings.copy(sortBy = key, sortOrder = nextOrder))
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(label, color = if (active) colors.primary else Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                if (active && key != "random") {
                                    Icon(
                                        if (settings.sortOrder == "desc") Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Text("DISPLAY MODE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("grid" to "Grid", "list" to "List").forEach { (mode, label) ->
                                val active = settings.displayMode == mode
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) colors.primary else colors.surfaceContainerHighest)
                                        .clickable { onSave(settings.copy(displayMode = mode)) }
                                        .padding(horizontal = 20.dp, vertical = 10.dp)
                                ) {
                                    Text(label, color = if (active) colors.onPrimary else Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LibraryToggleRow("Category Tabs", settings.showCategoryTabs) { onSave(settings.copy(showCategoryTabs = it)) }
                        LibraryToggleRow("Item Count", settings.showItemCount) { onSave(settings.copy(showItemCount = it)) }
                        LibraryToggleRow("Rating Badge", settings.showRating) { onSave(settings.copy(showRating = it)) }
                        LibraryToggleRow("Episode Count", settings.showEpisode) { onSave(settings.copy(showEpisode = it)) }
                        LibraryToggleRow("Popularity Rank", settings.showPopularity) { onSave(settings.copy(showPopularity = it)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = CerydraTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = colors.onPrimary, checkedTrackColor = colors.primary)
        )
    }
}
