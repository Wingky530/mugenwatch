package com.mugenwatch.app.ui

import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import com.mugenwatch.app.data.LibraryEntry

private sealed class Route(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Home : Route("home", "Home", Icons.Filled.Home)
    object Schedule : Route("schedule", "Schedule", Icons.Filled.CalendarMonth)
    object Library : Route("library", "Library", Icons.Filled.Bookmark)
    object History : Route("history", "History", Icons.Filled.History)
    object Profile : Route("profile", "Profile", Icons.Filled.Person)
}

private val bottomRoutes = listOf(Route.Home, Route.Schedule, Route.Library, Route.History, Route.Profile)

@Composable
fun MugenWatchApp() {
    val navController = rememberNavController()
    val vm: MugenWatchViewModel = viewModel()

    fun navigateToTab(route: String) {
        val currentRoute = navController.currentDestination?.route
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = currentRoute != route
        }
    }

    Scaffold(
        modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars),
        bottomBar = {
            NavigationBar {
                val currentDestination = navController.currentBackStackEntryAsState().value?.destination
                bottomRoutes.forEach { item ->
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = { Text(item.label) },
                        selected = currentDestination?.hierarchy?.any { it.route == item.route } == true,
                        onClick = { navigateToTab(item.route) }
                    )
                }
            }
        }
    ) { paddingValues ->
        NavHost(navController = navController, startDestination = Route.Home.route, modifier = Modifier.padding(paddingValues)) {
            composable(Route.Home.route) {
                HomeScreen(
                    vm = vm,
                    onOpenSearch = { navController.navigate("search") },
                    onOpenDetail = { id -> navController.navigate("detail/$id") },
                    onOpenSchedule = { navigateToTab(Route.Schedule.route) }
                )
            }
            composable("search") { SearchScreen(vm = vm, onOpenDetail = { id -> navController.navigate("detail/$id") }) }
            composable(Route.Schedule.route) { ScheduleScreen(vm = vm, onOpenDetail = { id -> navController.navigate("detail/$id") }) }
            composable(Route.Library.route) { LibraryScreen(vm = vm, onOpenDetail = { id -> navController.navigate("detail/$id") }) }
            composable(Route.History.route) { HistoryScreen(vm = vm, onOpenWatch = { animeId, anilistId, episode, title, poster -> navController.navigate("watch/${Uri.encode(animeId)}/${Uri.encode(episode)}/${anilistId ?: -1}/${Uri.encode(title)}/${Uri.encode(poster ?: "")}") }) }
            composable(Route.Profile.route) { ProfileScreen(vm = vm) }
            composable("detail/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { backStackEntry ->
                val id = backStackEntry.arguments?.getInt("id") ?: 0
                DetailScreen(vm = vm, anilistId = id, onPlay = { allanimeId, episode, title, poster, anilistId ->
                    navController.navigate("watch/${Uri.encode(allanimeId ?: "")}/${Uri.encode(episode)}/${anilistId}/${Uri.encode(title)}/${Uri.encode(poster ?: "")}")
                }, onOpenDetail = { navController.navigate("detail/$it") })
            }
            composable(
                "watch/{animeId}/{episode}/{anilistId}/{title}/{poster}",
                arguments = listOf(
                    navArgument("animeId") { type = NavType.StringType },
                    navArgument("episode") { type = NavType.StringType },
                    navArgument("anilistId") { type = NavType.IntType },
                    navArgument("title") { type = NavType.StringType },
                    navArgument("poster") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                WatchScreen(
                    vm = vm,
                    animeId = Uri.decode(backStackEntry.arguments?.getString("animeId").orEmpty()).ifBlank { null },
                    episode = Uri.decode(backStackEntry.arguments?.getString("episode").orEmpty()),
                    anilistId = backStackEntry.arguments?.getInt("anilistId")?.takeIf { it > 0 },
                    title = Uri.decode(backStackEntry.arguments?.getString("title").orEmpty()),
                    poster = Uri.decode(backStackEntry.arguments?.getString("poster").orEmpty()).ifBlank { null }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeScreen(vm: MugenWatchViewModel, onOpenSearch: () -> Unit, onOpenDetail: (Int) -> Unit, onOpenSchedule: () -> Unit) {
    val state by vm.home.collectAsState()
    val history by vm.history.collectAsState()
    val heroItems = state.hero.ifEmpty { state.trending.take(5) }
    val pagerState = rememberPagerState(pageCount = { heroItems.size.coerceAtLeast(1) })
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            Box(modifier = Modifier.fillMaxWidth().height(340.dp).background(MaterialTheme.colorScheme.surface)) {
                if (heroItems.isNotEmpty()) {
                    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                        val hero = heroItems[page]
                        Box(modifier = Modifier.fillMaxSize().clickable { onOpenDetail(hero.id) }) {
                            AsyncImage(model = hero.banner ?: hero.poster, contentDescription = hero.title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA0B0E1A), MaterialTheme.colorScheme.background))))
                            Column(modifier = Modifier.align(Alignment.BottomStart).padding(20.dp).padding(end = 40.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(hero.format ?: "ANIME", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                                Text(hero.title, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(listOfNotNull(hero.year?.toString(), hero.status, hero.score?.let { "★ ${"%.1f".format(it)}" }).joinToString(" • "), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onOpenDetail(hero.id) }) { Text("Watch") }
                                    OutlinedButton(onClick = onOpenSearch) { Text("Search") }
                                }
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Mugen Watch", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        Text("Watch anime without browser barriers.", style = MaterialTheme.typography.titleLarge)
                        Button(onClick = onOpenSearch) { Text("Search") }
                    }
                }
                if (heroItems.size > 1) {
                    Row(modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(heroItems.size) { index ->
                            Box(modifier = Modifier.size(if (pagerState.currentPage == index) 18.dp else 8.dp, 8.dp).clip(CircleShape).background(if (pagerState.currentPage == index) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.35f)))
                        }
                    }
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable { onOpenSearch() }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text("Search anime...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (state.loading) item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
        state.error?.let { msg -> item { Text(msg, modifier = Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        if (history.isNotEmpty()) {
            item { SectionTitle("Continue Watching") }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(history.take(10)) { entry ->
                        ContinueCard(entry = entry, onClick = { if ((entry.anilistId ?: 0) > 0) onOpenDetail(entry.anilistId!!) })
                    }
                }
            }
        }
        item { SectionHeader("Recently Updated", onClick = null) }
        item { AnimeRow(items = state.recentlyUpdated, onOpenDetail = onOpenDetail) }
        item {
            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable { onOpenSchedule() }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column { Text("Schedule"); Text("See what airs this week", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
        item { SectionHeader("This Season", onClick = null) }
        item { AnimeRow(items = state.seasonal, onOpenDetail = onOpenDetail) }
        item { SectionHeader("Upcoming", onClick = null) }
        item { AnimeRow(items = state.upcoming, onOpenDetail = onOpenDetail) }
        item { SectionHeader("Top Rated", onClick = null) }
        item { AnimeRow(items = state.topRated, onOpenDetail = onOpenDetail) }
        item { SectionHeader("Trending Now", onClick = null) }
        item { AnimeRow(items = state.trending, onOpenDetail = onOpenDetail) }
    }
}

@Composable private fun SectionTitle(text: String) { Text(text, modifier = Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.titleLarge) }
@Composable private fun SectionHeader(text: String, onClick: (() -> Unit)?) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (onClick != null) Text("See all", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable(onClick = onClick))
    }
}

@Composable
private fun AnimeRow(items: List<AnimeCardUi>, onOpenDetail: (Int) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(items) { item -> AnimePosterCard(item = item, onClick = { onOpenDetail(item.id) }) }
    }
}

@Composable
private fun AnimePosterCard(item: AnimeCardUi, onClick: () -> Unit) {
    Column(modifier = Modifier.width(140.dp).clickable(onClick = onClick)) {
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            AsyncImage(model = item.poster, contentDescription = item.title, modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f), contentScale = ContentScale.Crop)
        }
        Spacer(Modifier.height(8.dp))
        Text(item.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
        Text(listOfNotNull(item.format, item.year?.toString()).joinToString(" • "), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1)
    }
}

@Composable
private fun ContinueCard(entry: com.mugenwatch.app.data.model.WatchHistoryEntryDto, onClick: () -> Unit) {
    Column(modifier = Modifier.width(220.dp).clickable(onClick = onClick)) {
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            AsyncImage(model = entry.thumbnail, contentDescription = entry.animeName, modifier = Modifier.fillMaxWidth().height(124.dp), contentScale = ContentScale.Crop)
        }
        Spacer(Modifier.height(8.dp))
        Text(entry.animeName, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
        Text("Episode ${entry.episode}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SearchScreen(vm: MugenWatchViewModel, onOpenDetail: (Int) -> Unit) {
    val state by vm.search.collectAsState()
    val history by vm.searchHistory.collectAsState()
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Search", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(value = state.query, onValueChange = vm::updateQuery, modifier = Modifier.fillMaxWidth(), label = { Text("Search anime") }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = vm::search, enabled = !state.loading) { Text(if (state.loading) "Searching..." else "Search") }
            listOf("POPULARITY_DESC" to "Popular", "SCORE_DESC" to "Score", "TRENDING_DESC" to "Trending").forEach { (value, label) ->
                FilterChip(selected = state.sort == value, onClick = { vm.updateSort(value); if (state.query.isNotBlank()) vm.search() }, label = { Text(label) })
            }
        }
        if (state.query.isBlank() && history.isNotEmpty()) {
            Text("Recent searches", style = MaterialTheme.typography.titleMedium)
            history.take(8).forEach { item ->
                Row(modifier = Modifier.fillMaxWidth().clickable { vm.updateQuery(item); vm.search() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(item, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Use", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        if (state.loading) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.results) { item ->
                Card(modifier = Modifier.fillMaxWidth().clickable { onOpenDetail(item.id) }) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(model = item.poster, contentDescription = item.title, modifier = Modifier.width(76.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(listOfNotNull(item.format, item.status, item.year?.toString()).joinToString(" • "), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            item.score?.let { Text("Score ${"%.1f".format(it)}", color = MaterialTheme.colorScheme.primary) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleScreen(vm: MugenWatchViewModel, onOpenDetail: (Int) -> Unit) {
    val state by vm.schedule.collectAsState()
    val days = listOf("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")
    Column(modifier = Modifier.fillMaxSize()) {
        Text("Schedule", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        ScrollableTabRow(selectedTabIndex = days.indexOf(state.day).coerceAtLeast(0), edgePadding = 12.dp) {
            days.forEach { day ->
                Tab(selected = state.day == day, onClick = { vm.loadSchedule(day) }, text = { Text(day.replaceFirstChar { it.uppercase() }.take(3)) })
            }
        }
        if (state.loading) Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        state.error?.let { Text(it, modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.items) { item ->
                val title = item.title?.english ?: item.title?.romaji ?: item.title?.native ?: "Untitled"
                Card(modifier = Modifier.fillMaxWidth().clickable { item.id?.let(onOpenDetail) }) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(model = item.coverImage?.large ?: item.coverImage?.extraLarge, contentDescription = title, modifier = Modifier.width(72.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("Episode ${item.episode ?: "?"}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailScreen(vm: MugenWatchViewModel, anilistId: Int, onPlay: (String?, String, String, String?, Int) -> Unit, onOpenDetail: (Int) -> Unit) {
    val state by vm.detail.collectAsState()
    val library by vm.library.collectAsState()
    LaunchedEffect(anilistId) { vm.loadDetail(anilistId) }
    val media = state.media
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Box(modifier = Modifier.fillMaxWidth().height(260.dp)) {
                AsyncImage(model = state.banner ?: media?.poster, contentDescription = media?.title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background))))
            }
        }
        if (state.loading) item { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
        state.error?.let { msg -> item { Text(msg, modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        if (media != null) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(media.title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    Text(listOfNotNull(media.format, media.status, media.year?.toString(), media.score?.let { "★ ${"%.1f".format(it)}" }).joinToString(" • "), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (media.genres.isNotEmpty()) Text(media.genres.joinToString(", "), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (state.synopsis.isNotBlank()) Text(state.synopsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val inLibrary = library.any { it.anilistId == media.id }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            vm.toggleLibrary(LibraryEntry(animeId = state.allanimeId ?: "anilist:${media.id}", anilistId = media.id, title = media.title, poster = media.poster, banner = state.banner, score = media.score, format = media.format, status = media.status, episodes = media.episodes, genres = media.genres))
                        }) { Text(if (inLibrary) "In Library" else "Add to Library") }
                    }
                }
            }
            item { SectionTitle("Episodes") }
            if (state.mappingLoading) item { Text("Loading episodes...", modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (!state.mappingLoading && state.episodes.isEmpty()) item { Text("No episodes available yet.", modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(state.episodes) { ep ->
                Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable {
                    onPlay(state.allanimeId, ep, media.title, media.poster, media.id)
                }) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Episode $ep", modifier = Modifier.weight(1f))
                        Text("Play", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            if (state.relations.isNotEmpty()) {
                item { SectionTitle("Relations") }
                item { AnimeRow(items = state.relations, onOpenDetail = onOpenDetail) }
            }
            if (state.recommendations.isNotEmpty()) {
                item { SectionTitle("Recommendations") }
                item { AnimeRow(items = state.recommendations, onOpenDetail = onOpenDetail) }
            }
        }
    }
}

@Composable
private fun WatchScreen(vm: MugenWatchViewModel, animeId: String?, episode: String, anilistId: Int?, title: String, poster: String?) {
    val state by vm.player.collectAsState()
    LaunchedEffect(animeId, episode) { vm.loadPlayer(title, poster, anilistId, animeId, episode) }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text("Episode $episode", color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (state.loading) CircularProgressIndicator()
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        state.videoUrl?.let { url ->
            VideoPlayer(
                url = url,
                headers = state.headers,
                onProgress = { current, duration ->
                    vm.saveProgress(title, poster, anilistId, animeId ?: "", episode, current, duration)
                }
            )
            Text("Server: ${state.selectedServer?.name ?: "Unknown"}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (state.embedUrl != null && state.videoUrl == null) {
            Text("Embed URL: ${state.embedUrl}", color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }
        if (state.servers.isNotEmpty()) {
            Text("Servers", style = MaterialTheme.typography.titleMedium)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(220.dp)) {
                items(state.servers) { server ->
                    Card(modifier = Modifier.fillMaxWidth().clickable { vm.selectServer(server) }) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(server.name)
                                Text(server.kind + (server.quality?.let { " • $it" } ?: ""), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (state.selectedServer?.id == server.id) Text("Selected", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryScreen(vm: MugenWatchViewModel, onOpenDetail: (Int) -> Unit) {
    val library by vm.library.collectAsState()
    if (library.isEmpty()) { SimpleScreen("Library", "Your saved anime will appear here."); return }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Library", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary) }
        items(library) { entry ->
            Card(modifier = Modifier.fillMaxWidth().clickable { entry.anilistId?.let(onOpenDetail) }) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(model = entry.poster, contentDescription = entry.title, modifier = Modifier.width(72.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(entry.status ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryScreen(vm: MugenWatchViewModel, onOpenWatch: (String, Int?, String, String, String?) -> Unit) {
    val history by vm.history.collectAsState()
    if (history.isEmpty()) { SimpleScreen("History", "Your watch history will appear here."); return }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("History", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = { vm.deleteHistory(null) }) { Text("Clear") }
            }
        }
        items(history) { entry ->
            Card(modifier = Modifier.fillMaxWidth().clickable { onOpenWatch(entry.animeId, entry.anilistId, entry.episode, entry.animeName, entry.thumbnail) }) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(model = entry.thumbnail, contentDescription = entry.animeName, modifier = Modifier.width(90.dp).height(56.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.animeName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Episode ${entry.episode}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileScreen(vm: MugenWatchViewModel) {
    val user by vm.user.collectAsState()
    Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Profile", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        if (user == null) {
            Text("Not signed in.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Use the web login for now; native login can be added next.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text("Signed in as ${user?.username}")
            Text("MAL: ${user?.malUsername ?: "Not connected"}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        OutlinedButton(onClick = vm::refreshUser) { Text("Refresh") }
    }
}

@Composable
private fun SimpleScreen(title: String, message: String) {
    Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
