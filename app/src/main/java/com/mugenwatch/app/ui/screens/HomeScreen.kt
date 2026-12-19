package com.mugenwatch.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.core.animateDpAsState
import com.mugenwatch.app.data.GenreBentoUi
import com.mugenwatch.app.ui.AnimeCardUi
import com.mugenwatch.app.ui.MugenWatchViewModel
import com.mugenwatch.app.ui.components.AnimeCard
import com.mugenwatch.app.ui.components.AnimeInfoModal
import com.mugenwatch.app.ui.components.SectionHeader
import com.mugenwatch.app.ui.components.SkeletonBox
import com.mugenwatch.app.ui.components.formatNumber
import com.mugenwatch.app.ui.components.resolveLiveTitle
import com.mugenwatch.app.ui.components.timeAgoSeconds
import com.mugenwatch.app.ui.theme.CerydraTheme
import com.mugenwatch.app.ui.theme.RankBronze
import com.mugenwatch.app.ui.theme.RankGold
import com.mugenwatch.app.ui.theme.RankSilver
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    vm: MugenWatchViewModel,
    onOpenSearch: () -> Unit,
    onOpenDetail: (Int) -> Unit,
    onOpenWatch: (animeId: String, anilistId: Int?, episode: String, title: String, poster: String?) -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSeasonal: (season: String, year: Int) -> Unit,
    onOpenGenre: (slug: String) -> Unit
) {
    val colors = CerydraTheme.colors
    val state by vm.home.collectAsState()
    val history by vm.history.collectAsState()
    val library by vm.library.collectAsState()
    val liveTitles by vm.liveTitles.collectAsState()
    val titlePref by vm.titlePref.collectAsState()

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var modalAnime by remember { mutableStateOf<AnimeCardUi?>(null) }

    val showFloatingIsland by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 2 }
    }

    val heroItems = state.hero
    val pagerState = rememberPagerState(pageCount = { heroItems.size.coerceAtLeast(1) })

    LaunchedEffect(heroItems.size, pagerState.isScrollInProgress) {
        if (heroItems.size <= 1 || pagerState.isScrollInProgress) return@LaunchedEffect
        while (true) {
            delay(7000)
            if (pagerState.isScrollInProgress) break
            val next = (pagerState.currentPage + 1) % heroItems.size
            pagerState.animateScrollToPage(
                page = next,
                animationSpec = androidx.compose.animation.core.tween(durationMillis = 520, easing = androidx.compose.animation.core.FastOutSlowInEasing)
            )
        }
    }

    val tips = remember {
        listOf(
            "Swipe the carousel to browse trending anime",
            "Add anime to your library to track your progress",
            "Use the schedule to find when your anime airs",
            "Browse genres to discover something new",
            "Keep watching where you left off with watch history"
        )
    }
    val randomTip = remember { tips.random() }

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp)
        ) {
            // 1. Hero Carousel (exact replica of HeroCarousel.tsx)
            item {
                if (state.loading && heroItems.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(235.dp)
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SkeletonBox(Modifier.width(90.dp).height(20.dp), 999.dp)
                            SkeletonBox(Modifier.fillMaxWidth(0.9f).height(28.dp), 8.dp)
                            SkeletonBox(Modifier.fillMaxWidth(0.7f).height(20.dp), 999.dp)
                            SkeletonBox(Modifier.fillMaxWidth().height(42.dp), 8.dp)
                        }
                        SkeletonBox(Modifier.width(116.dp).aspectRatio(2f / 3f), 14.dp)
                    }
                } else if (heroItems.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(248.dp)
                            .background(colors.background)
                    ) {
                        val activeHero = heroItems.getOrNull(pagerState.currentPage) ?: heroItems.first()
                        val hasBanner = !activeHero.banner.isNullOrBlank()
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(activeHero.banner ?: activeHero.poster)
                                .crossfade(180)
                                .size(960, 540)
                                .build(),
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(if (hasBanner) 0.58f else 0.35f),
                            contentScale = ContentScale.Crop
                        )
                        // Dual gradients matching HeroCarousel.tsx
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0f to colors.background,
                                        0.55f to colors.background.copy(alpha = 0.88f),
                                        1f to Color.Transparent
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to colors.background.copy(alpha = 0.15f),
                                        0.6f to colors.background.copy(alpha = 0.72f),
                                        1f to colors.background
                                    )
                                )
                        )

                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 18.dp, bottom = 24.dp)
                        ) { page ->
                            val hero = heroItems[page]
                            val heroTitle = hero.displayTitle(titlePref)
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Left: metadata + title + genres + synopsis
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .background(Color.White, RoundedCornerShape(6.dp))
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = hero.format ?: "TV",
                                                color = Color.Black,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        hero.score?.let { sc ->
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Icon(Icons.Filled.Star, contentDescription = null, tint = colors.star, modifier = Modifier.size(13.dp))
                                                Text(String.format("%.1f", sc), color = colors.onBackground, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                            }
                                        }
                                        hero.popularity?.takeIf { it > 0 }?.let { pop ->
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Icon(Icons.Filled.Visibility, contentDescription = null, tint = colors.onBackground, modifier = Modifier.size(13.dp))
                                                Text(formatNumber(pop), color = colors.onBackground, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                            }
                                        }
                                    }

                                    Text(
                                        text = heroTitle,
                                        color = Color.White,
                                        fontSize = 21.sp,
                                        lineHeight = 24.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.clickable { onOpenDetail(hero.id) }
                                    )

                                    if (hero.genres.isNotEmpty()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            hero.genres.take(3).forEach { g ->
                                                Box(
                                                    modifier = Modifier
                                                        .background(colors.primary, RoundedCornerShape(6.dp))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(g.uppercase(), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = hero.synopsis?.takeIf { it.isNotBlank() } ?: "No synopsis available.",
                                        color = Color.White.copy(alpha = 0.55f),
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.clickable { modalAnime = hero }
                                    )
                                }

                                // Right: 2:3 Poster
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(hero.poster)
                                        .crossfade(150)
                                        .size(360, 540)
                                        .build(),
                                    contentDescription = heroTitle,
                                    modifier = Modifier
                                        .width(114.dp)
                                        .aspectRatio(2f / 3f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                                        .clickable { onOpenDetail(hero.id) },
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(heroItems.size) { idx ->
                                val active = pagerState.currentPage == idx
                                val dotWidth by animateDpAsState(
                                    targetValue = if (active) 28.dp else 8.dp,
                                    animationSpec = androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                                    label = "heroDotWidth$idx"
                                )
                                val dotColor by androidx.compose.animation.animateColorAsState(
                                    targetValue = if (active) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.55f),
                                    animationSpec = androidx.compose.animation.core.tween(260),
                                    label = "heroDotColor$idx"
                                )
                                Box(
                                    modifier = Modifier
                                        .width(dotWidth)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(dotColor)
                                        .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                                )
                            }
                        }
                    }
                }
            }

            // 2. Inline Search Bar + Random Anime shuffle button (matches HomePage.tsx)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.surfaceContainerHigh)
                            .clickable(onClick = onOpenSearch)
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(22.dp))
                        Text("Search...", color = colors.onSurfaceVariant, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainerHigh)
                            .clickable { vm.pickRandomAnime(onOpenDetail) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Shuffle, contentDescription = "Random anime", tint = colors.onSurface, modifier = Modifier.size(22.dp))
                    }
                }
            }

            state.error?.let { err ->
                item {
                    Text(err, color = colors.errorLight, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp))
                }
            }

            // 3. CONTINUE WATCHING (with perimeter progress border)
            val continueItems = history.distinctBy { it.animeId }.take(8)
            if (continueItems.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader("CONTINUE WATCHING")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(continueItems, key = { "${it.animeId}|${it.episode}" }) { entry ->
                                val id = entry.anilistId ?: entry.animeId.toIntOrNull()
                                val live = id?.let { liveTitles[it] }
                                val display = resolveLiveTitle(live?.first, live?.second, live?.third, entry.animeName, titlePref)
                                val dur = entry.duration?.takeIf { it > 0 } ?: 1440.0
                                val cur = entry.currentTime ?: entry.progressSeconds?.toDouble() ?: 0.0
                                val pct = ((cur / dur) * 100.0).coerceIn(0.0, 100.0)
                                AnimeCard(
                                    title = display,
                                    thumbnail = entry.thumbnail,
                                    episodeText = "Ep ${entry.episode}",
                                    progressPercent = pct,
                                    showRating = false,
                                    showPopularity = false,
                                    modifier = Modifier.width(142.dp),
                                    onClick = { onOpenWatch(entry.animeId, entry.anilistId, entry.episode, display, entry.thumbnail) }
                                )
                            }
                        }
                    }
                }
            }

            // 4. LIBRARY row (matches LibraryRow.tsx)
            if (library.isNotEmpty()) {
                item {
                    val latestLib = library.reversed().take(8)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(
                            title = "LIBRARY",
                            actionText = if (library.size > 5) "GO TO LIBRARY" else null,
                            onAction = if (library.size > 5) onOpenLibrary else null
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(latestLib, key = { it.animeId }) { entry ->
                                val id = entry.anilistId ?: entry.animeId.toIntOrNull()
                                val live = id?.let { liveTitles[it] }
                                val display = resolveLiveTitle(
                                    live?.first ?: entry.englishName,
                                    live?.second ?: entry.romajiName,
                                    live?.third ?: entry.nativeName,
                                    entry.animeName,
                                    titlePref
                                )
                                AnimeCard(
                                    title = display,
                                    thumbnail = entry.thumbnail,
                                    episodeCount = entry.episodeCount,
                                    showRating = false,
                                    showPopularity = false,
                                    modifier = Modifier.width(142.dp),
                                    onClick = { if (id != null && id > 0) onOpenDetail(id) }
                                )
                            }
                        }
                    }
                }
            }

            // 5. RECENTLY UPDATED (matches RecentlyUpdated.tsx)
            if (state.recentlyUpdated.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader("RECENTLY UPDATED")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.recentlyUpdated, key = { it.animeIdOverride ?: it.id.toString() }) { entry ->
                                AnimeCard(
                                    title = entry.displayTitle(titlePref),
                                    thumbnail = entry.poster,
                                    episodeText = entry.episodeText,
                                    showEpisode = entry.episodeText != null,
                                    showRating = false,
                                    showPopularity = false,
                                    timeLabel = entry.updatedAt?.let { timeAgoSeconds(it) },
                                    modifier = Modifier.width(142.dp),
                                    onClick = { if (entry.id > 0) onOpenDetail(entry.id) }
                                )
                            }
                        }
                    }
                }
            }

            // 6. Mobile Schedule Link Card (matches HomePage.tsx)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceContainer)
                        .clickable(onClick = onOpenSchedule)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = colors.primary, modifier = Modifier.size(26.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Schedule", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colors.onBackground)
                        Text("Weekly airing schedule", fontSize = 13.sp, color = colors.onSurfaceVariant)
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(24.dp))
                }
            }

            // 7. Current Season 2-Column Grid (matches SeasonalAnime.tsx)
            item {
                SectionHeader(
                    title = "${state.currentSeason} ${state.currentYear}",
                    actionText = "VIEW ALL",
                    onAction = { onOpenSeasonal(state.currentSeason, state.currentYear) }
                )
            }
            if (state.loading && state.seasonal.isEmpty()) {
                item { TwoColSkeletonGrid(count = 6) }
            } else {
                val rows = state.seasonal.chunked(2)
                items(rows) { pair ->
                    TwoColAnimeRow(pair, titlePref, showRating = false, onOpenDetail = onOpenDetail)
                }
            }

            // 8. Upcoming Season 2-Column Grid (matches UpcomingSeason.tsx)
            if (state.upcoming.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "UPCOMING",
                        actionText = "VIEW ALL",
                        onAction = { onOpenSeasonal(state.nextSeason, state.nextYear) }
                    )
                }
                val rows = state.upcoming.chunked(2)
                items(rows) { pair ->
                    TwoColAnimeRow(pair, titlePref, showRating = false, showEpisode = false, onOpenDetail = onOpenDetail)
                }
            }

            // 9. TOP RATED Bento Podium + Grid + Load More (matches TopRatedAnime.tsx)
            if (state.topRated.isNotEmpty()) {
                item { SectionHeader("TOP RATED") }
                val top3 = state.topRated.take(3)
                if (top3.size == 3) {
                    item {
                        TopRatedBentoPodium(
                            top3 = top3,
                            titlePref = titlePref,
                            onOpenDetail = onOpenDetail
                        )
                    }
                }
                val rest = state.topRated.drop(3).take(state.topRatedVisibleCount)
                items(rest.chunked(2)) { pair ->
                    TwoColAnimeRow(pair, titlePref, showRating = true, showEpisode = true, onOpenDetail = onOpenDetail)
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable(enabled = !state.topRatedLoadingMore) { vm.loadMoreTopRated() },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (state.topRatedLoadingMore) "LOADING..." else "LOAD MORE",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = colors.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // 10. EXPLORE GENRES Bento Grid (matches GenreFilteredAnime.tsx)
            item { SectionHeader("EXPLORE GENRES") }
            item {
                ExploreGenresBentoGrid(
                    items = state.bentoGenres,
                    onOpenGenre = onOpenGenre
                )
            }

            // 11. Footer Tip + Back to Top (matches HomePage.tsx)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = randomTip,
                        color = colors.onSurfaceVariant,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.primary.copy(alpha = 0.12f))
                            .clickable { scope.launch { listState.animateScrollToItem(0) } }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                        Text("Back to Top", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Floating Island Search + Shuffle (slides down when scrolled past hero)
        AnimatedVisibility(
            visible = showFloatingIsland,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp, start = 20.dp, end = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .shadow(8.dp, RoundedCornerShape(999.dp))
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.surfaceContainerHigh)
                        .clickable(onClick = onOpenSearch)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(20.dp))
                    Text("Search...", color = colors.onSurfaceVariant, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(8.dp, CircleShape)
                        .clip(CircleShape)
                        .background(colors.surfaceContainerHigh)
                        .clickable { vm.pickRandomAnime(onOpenDetail) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Shuffle, contentDescription = "Random", tint = colors.onSurface, modifier = Modifier.size(20.dp))
                }
            }
        }
    }

    modalAnime?.let { anime ->
        AnimeInfoModal(
            anime = anime,
            titlePref = titlePref,
            onDismiss = { modalAnime = null },
            onGoToAnime = { id ->
                modalAnime = null
                onOpenDetail(id)
            }
        )
    }
}

@Composable
private fun TwoColAnimeRow(
    pair: List<AnimeCardUi>,
    titlePref: String,
    showRating: Boolean = true,
    showEpisode: Boolean = true,
    onOpenDetail: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        pair.forEach { anime ->
            AnimeCard(
                title = anime.displayTitle(titlePref),
                thumbnail = anime.poster,
                score = anime.score,
                episodeCount = anime.episodes,
                statusLabel = anime.statusLabel(),
                showRating = showRating,
                showEpisode = showEpisode,
                showPopularity = false,
                modifier = Modifier.weight(1f),
                onClick = { onOpenDetail(anime.id) }
            )
        }
        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun TwoColSkeletonGrid(count: Int) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(count / 2) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SkeletonBox(Modifier.weight(1f).aspectRatio(2f / 3f))
                SkeletonBox(Modifier.weight(1f).aspectRatio(2f / 3f))
            }
        }
    }
}

@Composable
private fun TopRatedBentoPodium(
    top3: List<AnimeCardUi>,
    titlePref: String,
    onOpenDetail: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BentoRankCard(top3[0], rank = 1, titlePref = titlePref, modifier = Modifier.fillMaxWidth().height(260.dp)) {
            onOpenDetail(top3[0].id)
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(155.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BentoRankCard(top3[1], rank = 2, titlePref = titlePref, modifier = Modifier.weight(1f).fillMaxHeight()) {
                onOpenDetail(top3[1].id)
            }
            BentoRankCard(top3[2], rank = 3, titlePref = titlePref, modifier = Modifier.weight(1f).fillMaxHeight()) {
                onOpenDetail(top3[2].id)
            }
        }
    }
}

@Composable
private fun BentoRankCard(
    anime: AnimeCardUi,
    rank: Int,
    titlePref: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = CerydraTheme.colors
    val badgeBg = when (rank) {
        1 -> RankGold
        2 -> RankSilver
        else -> RankBronze
    }
    val badgeText = when (rank) {
        1 -> Color.Black
        2 -> Color(0xFF27272A)
        else -> Color.White
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.background)
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = anime.poster,
            contentDescription = anime.displayTitle(titlePref),
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to colors.background.copy(alpha = 0.25f),
                        1f to colors.background
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .size(if (rank == 1) 40.dp else 34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Text("#$rank", color = badgeText, fontWeight = FontWeight.Bold, fontSize = if (rank == 1) 17.sp else 14.sp)
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = anime.displayTitle(titlePref),
                color = Color.White,
                fontSize = if (rank == 1) 19.sp else 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                anime.score?.let { sc ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = colors.star, modifier = Modifier.size(13.dp))
                        Text(String.format("%.2f", sc), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = anime.episodes?.let { "$it Episode" } ?: "Ongoing",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ExploreGenresBentoGrid(
    items: List<GenreBentoUi>,
    onOpenGenre: (String) -> Unit
) {
    // Build bento rows matching mobile 2-col layout (spanTwoCols gets full row)
    val rows = remember(items) {
        val result = mutableListOf<List<GenreBentoUi>>()
        var pending: GenreBentoUi? = null
        for (item in items) {
            if (item.spanTwoCols) {
                pending?.let {
                    result.add(listOf(it))
                    pending = null
                }
                result.add(listOf(item))
            } else {
                if (pending == null) {
                    pending = item
                } else {
                    result.add(listOf(pending!!, item))
                    pending = null
                }
            }
        }
        pending?.let { result.add(listOf(it)) }
        result
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { g ->
                    GenreBentoTile(
                        item = g,
                        modifier = Modifier.weight(1f).height(112.dp),
                        onClick = { onOpenGenre(g.slug) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GenreBentoTile(item: GenreBentoUi, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = CerydraTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.background)
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = item.image,
            contentDescription = item.name,
            modifier = Modifier.fillMaxSize().alpha(0.5f),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.5f to colors.background.copy(alpha = 0.72f),
                        1f to colors.background
                    )
                )
        )
        Icon(
            imageVector = Icons.Filled.ArrowForward,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.5f),
            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).size(16.dp)
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            if (item.animeTitle.isNotBlank()) {
                Text(
                    text = item.animeTitle,
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = item.name,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
