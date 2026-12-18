package com.mugenwatch.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mugenwatch.app.ui.MugenWatchViewModel
import com.mugenwatch.app.ui.components.AnimeCard
import com.mugenwatch.app.ui.components.SkeletonBox
import com.mugenwatch.app.ui.theme.CerydraTheme
import com.mugenwatch.app.ui.theme.RoseExclude
import java.util.Calendar

private val FILTER_REGEX = Regex("^(-?)(genre|tag|format|season|year|status|region):(.+)$", RegexOption.IGNORE_CASE)
private val SEARCH_TIPS = listOf(
    "Hunting for something airing right now? Try" to "status:ongoing",
    "Just want a quick watch? Filter to movies with" to "format:movie",
    "Fresh romance from last year? Combine them" to "genre:romance",
    "Looking for something specific? Search by tags like" to "tag:isekai",
    "Hate a specific genre? Exclude it using minus (-)" to "-genre:romance",
    "Skip Chinese anime (donghua) by adding" to "-region:cn"
)

private val SEARCH_PREFIXES = listOf("genre", "format", "year", "season", "status", "tag", "region")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    vm: MugenWatchViewModel,
    onOpenDetail: (Int) -> Unit
) {
    val colors = CerydraTheme.colors
    val state by vm.search.collectAsState()
    val history by vm.searchHistory.collectAsState()
    val titlePref by vm.titlePref.collectAsState()

    var focused by remember { mutableStateOf(false) }
    var showSortModal by remember { mutableStateOf(false) }
    val randomTip = remember { SEARCH_TIPS.random() }
    val activeFilterCount = state.tokens.count { FILTER_REGEX.matches(it) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Sticky Search Header matching SearchPage.tsx
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.background)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.surfaceContainer)
                    .then(if (focused) Modifier.border(2.dp, colors.primary, RoundedCornerShape(999.dp)) else Modifier)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(22.dp))
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.tokens.forEachIndexed { idx, tok ->
                        val m = FILTER_REGEX.matchEntire(tok)
                        if (m != null) {
                            val excluded = m.groupValues[1] == "-"
                            val prefix = m.groupValues[2].lowercase()
                            val value = m.groupValues[3]
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (excluded) RoseExclude.copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.4f))
                                    .padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${if (excluded) "-" else ""}$prefix:",
                                    color = if (excluded) RoseExclude else colors.primary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = value,
                                    color = if (excluded) RoseExclude.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.8f),
                                    fontSize = 12.sp
                                )
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Remove token",
                                    tint = Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable {
                                            vm.removeSearchToken(idx)
                                            vm.executeSearch(resetPage = true)
                                        }
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(tok, color = Color.White, fontSize = 13.sp)
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Remove",
                                    tint = Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clickable {
                                            vm.removeSearchToken(idx)
                                            vm.executeSearch(resetPage = true)
                                        }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.width(if (state.tokens.isEmpty()) 180.dp else 120.dp)) {
                        if (state.currentInput.isEmpty() && state.tokens.isEmpty()) {
                            Text(
                                "Search or genre:action...",
                                color = colors.onSurfaceVariant,
                                fontSize = 15.sp,
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = state.currentInput,
                            onValueChange = { raw ->
                                if (raw.contains(" ")) {
                                    val parts = raw.split(Regex("\\s+")).filter { it.isNotBlank() }
                                    parts.forEach { vm.addSearchToken(it) }
                                    vm.executeSearch(resetPage = true)
                                } else {
                                    vm.setSearchInput(raw)
                                }
                            },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                            cursorBrush = SolidColor(colors.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                if (state.currentInput.isNotBlank()) vm.addSearchToken(state.currentInput)
                                vm.executeSearch(resetPage = true)
                                focused = false
                            }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focused = it.isFocused }
                        )
                    }
                }
            }

            // Filter button with active badge
            Box {
                IconButton(
                    onClick = { showSortModal = true },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainer)
                ) {
                    Icon(Icons.Filled.FilterAlt, contentDescription = "Filter", tint = colors.onSurfaceVariant)
                }
                if (activeFilterCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(colors.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$activeFilterCount", color = colors.onPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.surfaceContainer))

        // History + Filter prefixes dropdown when focused with empty input
        if (focused && state.currentInput.isBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceContainerHigh)
                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                    .padding(vertical = 8.dp)
            ) {
                if (history.isNotEmpty()) {
                    Text(
                        "RECENT SEARCHES",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.secondary,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                    history.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    vm.applySearchString(item)
                                    focused = false
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.History, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                Text(item, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Remove",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { vm.removeSearchHistory(item) }
                            )
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).height(1.dp).background(Color.White.copy(alpha = 0.06f)))
                }
                Text(
                    "FILTER BY",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.secondary,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
                FlowRow(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SEARCH_PREFIXES.forEach { p ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.4f))
                                .clickable { vm.setSearchInput("$p:") }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text("$p:", color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("...", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Main Body
        when {
            !state.hasSearched -> {
                // Empty search tip state (matches SearchPage.tsx)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 80.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = colors.onSurfaceVariant.copy(alpha = 0.45f), modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(randomTip.first, color = colors.onSurfaceVariant, fontSize = 14.sp, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(10.dp))
                    val code = randomTip.second
                    val isNeg = code.startsWith("-")
                    val parts = code.split(":")
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isNeg) RoseExclude.copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.45f))
                            .clickable { vm.applySearchString(code) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text("${parts[0]}:", color = if (isNeg) RoseExclude else colors.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(parts.getOrNull(1).orEmpty(), color = if (isNeg) RoseExclude.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                    }
                }
            }
            state.loading -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(4) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            SkeletonBox(Modifier.weight(1f).aspectRatio(2f / 3f))
                            SkeletonBox(Modifier.weight(1f).aspectRatio(2f / 3f))
                        }
                    }
                }
            }
            state.error != null -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(state.error ?: "Search failed", color = colors.errorLight, fontSize = 14.sp)
                }
            }
            state.results.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("♞", fontSize = 56.sp, color = colors.onSurfaceVariant.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No match found", fontSize = 18.sp, fontWeight = FontWeight.Medium, color = Color.White)
                    Text(
                        "Your knight couldn't find that target. Try a different opening.",
                        fontSize = 13.sp,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            else -> {
                val rows = state.results.chunked(2)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(rows) { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { anime ->
                                AnimeCard(
                                    title = anime.displayTitle(titlePref),
                                    thumbnail = anime.poster,
                                    score = anime.score,
                                    episodeCount = anime.episodes,
                                    showPopularity = false,
                                    modifier = Modifier.weight(1f),
                                    onClick = { if (anime.id > 0) onOpenDetail(anime.id) }
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    if (state.hasNextPage) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Button(
                                    onClick = { vm.executeSearch(resetPage = false) },
                                    enabled = !state.loadingMore,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceContainerHigh, contentColor = colors.primary)
                                ) {
                                    if (state.loadingMore) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.primary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(if (state.loadingMore) "Loading..." else "Load More", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSortModal) {
        SearchFilterModal(
            sort = state.sort,
            tokens = state.tokens,
            onSortChange = { vm.updateSearchSort(it) },
            onToggleChip = { prefix, value -> vm.toggleSearchFilterChip(prefix, value) },
            onDismiss = { showSortModal = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchFilterModal(
    sort: String,
    tokens: List<String>,
    onSortChange: (String) -> Unit,
    onToggleChip: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = CerydraTheme.colors
    var manualYear by remember { mutableStateOf("") }
    val curYear = remember { Calendar.getInstance().get(Calendar.YEAR) }

    val sortOptions = listOf(
        "POPULARITY" to "Popular",
        "SCORE" to "Score",
        "TRENDING" to "Trending",
        "TITLE_ROMAJI" to "Name"
    )
    val filterSections = listOf(
        Triple("Format", "format", listOf("TV", "Movie", "ONA", "OVA", "Special")),
        Triple("Status", "status", listOf("Ongoing", "Completed", "Upcoming")),
        Triple("Season", "season", listOf("Spring", "Summer", "Fall", "Winter")),
        Triple("Year", "year", listOf("$curYear", "${curYear - 1}", "${curYear - 2}", "${curYear - 3}"))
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
                    .heightIn(max = 580.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surfaceContainerHigh)
                    .clickable(enabled = false) {}
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("SORT & FILTER", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant, letterSpacing = 1.sp)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.06f))) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("SORT BY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant, letterSpacing = 0.8.sp)
                        sortOptions.forEach { (baseKey, label) ->
                            val isActive = sort.startsWith(baseKey)
                            val isDefaultDesc = baseKey != "TITLE_ROMAJI"
                            val isDesc = if (isActive) sort.endsWith("_DESC") else isDefaultDesc
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isActive) colors.primary.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f))
                                    .then(if (isActive) Modifier.border(1.dp, colors.primary, RoundedCornerShape(12.dp)) else Modifier)
                                    .clickable {
                                        val next = if (isActive) {
                                            if (isDesc) baseKey else "${baseKey}_DESC"
                                        } else {
                                            if (isDefaultDesc) "${baseKey}_DESC" else baseKey
                                        }
                                        onSortChange(next)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(label, color = if (isActive) colors.primary else colors.onSurface, fontWeight = FontWeight.Medium)
                                    if (isActive) {
                                        Icon(
                                            if (isDesc) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (isActive) Icon(Icons.Filled.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    filterSections.forEach { (label, prefix, values) ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(label.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant, letterSpacing = 0.8.sp)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                values.forEach { value ->
                                    val tok = "$prefix:${value.lowercase().replace(Regex("\\s+"), "_")}"
                                    val isActive = tokens.any { it.equals(tok, true) }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isActive) colors.primary else colors.surfaceContainerHighest)
                                            .clickable { onToggleChip(prefix, value) }
                                            .padding(horizontal = 15.dp, vertical = 10.dp)
                                    ) {
                                        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (isActive) colors.onPrimary else colors.onSurface)
                                    }
                                }
                            }
                            if (prefix == "year") {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = manualYear,
                                        onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) manualYear = it },
                                        placeholder = { Text("Manual Year (e.g. 2011)", fontSize = 12.sp, color = Color.White.copy(alpha = 0.35f)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                            unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                                            focusedBorderColor = colors.primary.copy(alpha = 0.5f),
                                            unfocusedBorderColor = Color.White.copy(alpha = 0.1f),
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.primary.copy(alpha = 0.2f))
                                            .clickable {
                                                if (manualYear.length == 4) {
                                                    onToggleChip("year", manualYear)
                                                    manualYear = ""
                                                }
                                            }
                                            .padding(horizontal = 16.dp, vertical = 14.dp)
                                    ) {
                                        Text("Add", color = colors.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
