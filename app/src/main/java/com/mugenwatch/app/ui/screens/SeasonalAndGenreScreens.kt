package com.mugenwatch.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mugenwatch.app.ui.MugenWatchViewModel
import com.mugenwatch.app.ui.components.AnimeCard
import com.mugenwatch.app.ui.components.FilterSortDialog
import com.mugenwatch.app.ui.components.SkeletonBox
import com.mugenwatch.app.ui.theme.CerydraTheme
import java.util.Calendar

@Composable
fun SeasonalScreen(
    vm: MugenWatchViewModel,
    initialSeason: String,
    initialYear: Int,
    onBack: () -> Unit,
    onOpenDetail: (Int) -> Unit
) {
    val colors = CerydraTheme.colors
    val state by vm.seasonal.collectAsState()
    val titlePref by vm.titlePref.collectAsState()
    var showSearch by remember { mutableStateOf(false) }
    var showFilter by remember { mutableStateOf(false) }

    val curYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val years = remember { (curYear + 1 downTo 2020).toList() }
    val seasons = listOf("WINTER", "SPRING", "SUMMER", "FALL")

    LaunchedEffect(initialSeason, initialYear) {
        vm.loadSeasonal(initialSeason, initialYear, reset = true)
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        // Header matching SeasonalPage.tsx
        Row(
            modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (showSearch) {
                    showSearch = false
                    vm.loadSeasonal(state.season, state.year, state.sort, "", reset = true)
                } else onBack()
            }) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = colors.onSurface)
            }
            if (showSearch) {
                TextField(
                    value = state.searchQuery,
                    onValueChange = { q -> vm.loadSeasonal(state.season, state.year, state.sort, q, reset = true) },
                    placeholder = { Text("Search in seasonal...", color = Color.White.copy(alpha = 0.35f)) },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = colors.onSurface,
                        unfocusedTextColor = colors.onSurface
                    ),
                    modifier = Modifier.weight(1f)
                )
            } else {
                Text("SEASONAL ANIME", fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 0.6.sp, color = colors.onSurface, modifier = Modifier.weight(1f))
                IconButton(onClick = { showSearch = true }) {
                    Icon(Icons.Filled.Search, contentDescription = "Search", tint = colors.onSurface)
                }
            }
            IconButton(onClick = { showFilter = true }) {
                Icon(Icons.Filled.FilterAlt, contentDescription = "Filter", tint = colors.onSurface)
            }
        }

        // Active filter pills
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.primary.copy(alpha = 0.12f))
                    .border(1.dp, colors.primary.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Filled.CalendarMonth, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                Text("${state.season} ${state.year}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.primary)
            }
        }

        when {
            state.loading -> LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(4) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SkeletonBox(Modifier.weight(1f).aspectRatio(2f / 3f))
                        SkeletonBox(Modifier.weight(1f).aspectRatio(2f / 3f))
                    }
                }
            }
            state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(state.error ?: "Error", color = colors.errorLight)
            }
            state.results.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No anime found", fontSize = 17.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
                    Text("No anime data available for ${state.season} ${state.year}.", fontSize = 13.sp, color = colors.onSurfaceVariant)
                }
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.results.chunked(2)) { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { anime ->
                            AnimeCard(
                                title = anime.displayTitle(titlePref),
                                thumbnail = anime.poster,
                                score = anime.score,
                                episodeCount = anime.episodes,
                                showPopularity = false,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenDetail(anime.id) }
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
                if (state.hasNextPage) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Button(
                                onClick = { vm.loadSeasonal(state.season, state.year, state.sort, state.searchQuery, reset = false) },
                                enabled = !state.loadingMore,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceContainerHigh, contentColor = colors.onSurface)
                            ) {
                                if (state.loadingMore) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.primary)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(if (state.loadingMore) "Loading..." else "LOAD MORE", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilter) {
        FilterSortDialog(
            currentSort = state.sort,
            currentSeason = state.season,
            currentYear = state.year,
            seasons = seasons,
            years = years,
            onDismiss = { showFilter = false },
            onApply = { s, y, sort ->
                showFilter = false
                vm.loadSeasonal(s ?: state.season, y ?: state.year, sort, state.searchQuery, reset = true)
            }
        )
    }
}

@Composable
fun GenreScreen(
    vm: MugenWatchViewModel,
    genreSlug: String,
    onBack: () -> Unit,
    onOpenDetail: (Int) -> Unit
) {
    val colors = CerydraTheme.colors
    val state by vm.genre.collectAsState()
    val titlePref by vm.titlePref.collectAsState()
    var showFilter by remember { mutableStateOf(false) }

    LaunchedEffect(genreSlug) { vm.loadGenre(genreSlug, reset = true) }

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Genre Hero matching GenreHero.tsx
            item {
                val hero = state.hero
                Box(modifier = Modifier.fillMaxWidth().height(290.dp)) {
                    if (hero != null) {
                        AsyncImage(
                            model = hero.banner ?: hero.poster,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize().alpha(0.45f),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to colors.background.copy(alpha = 0.2f),
                                    0.6f to colors.background.copy(alpha = 0.78f),
                                    1f to colors.background
                                )
                            )
                    )
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                    ) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }

                    if (hero != null) {
                        val hTitle = hero.displayTitle(titlePref)
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(hTitle, fontSize = 21.sp, fontWeight = FontWeight.Black, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    hero.score?.let { sc ->
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Icon(Icons.Filled.Star, null, tint = colors.star, modifier = Modifier.size(14.dp))
                                            Text(String.format("%.1f", sc), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    hero.episodes?.let { Text("$it Episodes", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp) }
                                }
                                hero.synopsis?.let {
                                    Text(it, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Button(
                                    onClick = { onOpenDetail(hero.id) },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("WATCH NOW", fontWeight = FontWeight.Black, fontSize = 12.sp)
                                }
                            }
                            AsyncImage(
                                model = hero.poster,
                                contentDescription = hTitle,
                                modifier = Modifier
                                    .width(108.dp)
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                                    .clickable { onOpenDetail(hero.id) },
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }

            // Section Title + Filter button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(modifier = Modifier.width(5.dp).height(24.dp).clip(RoundedCornerShape(999.dp)).background(colors.primary))
                        Text("EXPLORE ${state.genreName.uppercase()}", fontSize = 19.sp, fontWeight = FontWeight.Black, color = colors.onSurface)
                    }
                    IconButton(onClick = { showFilter = true }) {
                        Icon(Icons.Filled.FilterAlt, contentDescription = "Filter", tint = colors.onSurface)
                    }
                }
            }

            if (state.loading) {
                items(4) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SkeletonBox(Modifier.weight(1f).aspectRatio(2f / 3f))
                        SkeletonBox(Modifier.weight(1f).aspectRatio(2f / 3f))
                    }
                }
            } else {
                items(state.results.chunked(2)) { pair ->
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { anime ->
                            AnimeCard(
                                title = anime.displayTitle(titlePref),
                                thumbnail = anime.poster,
                                score = anime.score,
                                episodeCount = anime.episodes,
                                showPopularity = false,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenDetail(anime.id) }
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
                if (state.hasNextPage) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Button(
                                onClick = { vm.loadGenre(genreSlug, state.sort, reset = false) },
                                enabled = !state.loadingMore,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceContainerHigh, contentColor = colors.primary)
                            ) {
                                Text(if (state.loadingMore) "LOADING..." else "LOAD MORE", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilter) {
        FilterSortDialog(
            currentSort = state.sort,
            onDismiss = { showFilter = false },
            onApply = { _, _, sort ->
                showFilter = false
                vm.loadGenre(genreSlug, sort, reset = true)
            }
        )
    }
}
