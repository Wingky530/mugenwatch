package com.mugenwatch.app.ui

import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
    object Search : Route("search", "Search", Icons.Filled.Search)
    object Library : Route("library", "Library", Icons.Filled.Bookmark)
    object History : Route("history", "History", Icons.Filled.History)
    object Profile : Route("profile", "Profile", Icons.Filled.Person)
}

private val bottomRoutes = listOf(Route.Home, Route.Search, Route.Library, Route.History, Route.Profile)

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
                HomeScreen(vm = vm, onOpenSearch = { navigateToTab(Route.Search.route) }, onOpenDetail = { id -> navController.navigate("detail/$id") })
            }
            composable(Route.Search.route) {
                SearchScreen(vm = vm, onOpenDetail = { id -> navController.navigate("detail/$id") })
            }
            composable(Route.Library.route) { LibraryScreen(vm = vm, onOpenDetail = { id -> navController.navigate("detail/$id") }) }
            composable(Route.History.route) { HistoryScreen(vm = vm, onOpenWatch = { animeId, anilistId, episode, title, poster -> navController.navigate("watch/${Uri.encode(animeId)}/${Uri.encode(episode)}/${anilistId ?: -1}/${Uri.encode(title)}/${Uri.encode(poster ?: "")}") }) }
            composable(Route.Profile.route) { ProfileScreen(vm = vm) }
            composable("detail/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { backStackEntry ->
                val id = backStackEntry.arguments?.getInt("id") ?: 0
                DetailScreen(vm = vm, anilistId = id, onPlay = { allanimeId, episode, title, poster, anilistId ->
                    navController.navigate("watch/${Uri.encode(allanimeId ?: "")}/${Uri.encode(episode)}/${anilistId}/${Uri.encode(title)}/${Uri.encode(poster ?: "")}")
                })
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

@Composable
private fun HomeScreen(vm: MugenWatchViewModel, onOpenSearch: () -> Unit, onOpenDetail: (Int) -> Unit) {
    val state by vm.home.collectAsState()
    val history by vm.history.collectAsState()
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            Box(modifier = Modifier.fillMaxWidth().height(280.dp).background(MaterialTheme.colorScheme.surface)) {
                val hero = state.hero.firstOrNull()
                if (hero?.banner != null || hero?.poster != null) {
                    AsyncImage(model = hero?.banner ?: hero?.poster, contentDescription = hero?.title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background))))
                }
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Mugen Watch", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Text(hero?.title ?: "Watch anime without browser barriers.", style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onOpenSearch) { Text("Search") }
                        hero?.let { OutlinedButton(onClick = { onOpenDetail(it.id) }) { Text("Open") } }
                    }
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
                        ContinueCard(entry = entry, onClick = { onOpenDetail(entry.anilistId ?: 0) })
                    }
                }
            }
        }
        item { SectionTitle("Trending Now") }
        item { AnimeRow(items = state.trending, onOpenDetail = onOpenDetail) }
        item { SectionTitle("Recently Updated") }
        item { AnimeRow(items = state.recentlyUpdated, onOpenDetail = onOpenDetail) }
        item { SectionTitle("This Season") }
        item { AnimeRow(items = state.seasonal, onOpenDetail = onOpenDetail) }
        item { SectionTitle("Top Rated") }
        item { AnimeRow(items = state.topRated, onOpenDetail = onOpenDetail) }
    }
}

@Composable private fun SectionTitle(text: String) {
    Text(text, modifier = Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.titleLarge)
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
        Text(item.format ?: item.status ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1)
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
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Search", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(value = state.query, onValueChange = vm::updateQuery, modifier = Modifier.fillMaxWidth(), label = { Text("Search anime") }, singleLine = true)
        Button(onClick = vm::search, enabled = !state.loading) { Text(if (state.loading) "Searching..." else "Search") }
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
                            Text(listOfNotNull(item.format, item.status).joinToString(" • "), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            item.score?.let { Text("Score ${"%.1f".format(it)}", color = MaterialTheme.colorScheme.primary) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailScreen(vm: MugenWatchViewModel, anilistId: Int, onPlay: (String?, String, String, String?, Int) -> Unit) {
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
                    Text(listOfNotNull(media.format, media.status, media.year?.toString()).joinToString(" • "), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (media.genres.isNotEmpty()) Text(media.genres.joinToString(", "), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (state.synopsis.isNotBlank()) Text(state.synopsis, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 6, overflow = TextOverflow.Ellipsis)
                    val inLibrary = library.any { it.anilistId == media.id }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            vm.toggleLibrary(LibraryEntry(animeId = state.allanimeId ?: "anilist:${media.id}", anilistId = media.id, title = media.title, poster = media.poster, banner = state.banner, score = media.score, format = media.format, status = media.status, episodes = media.episodes, genres = media.genres))
                        }) { Text(if (inLibrary) "In Library" else "Add to Library") }
                        OutlinedButton(onClick = vm::refreshUser) { Text("Refresh") }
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
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
    if (library.isEmpty()) {
        SimpleScreen("Library", "Your saved anime will appear here.")
        return
    }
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
    if (history.isEmpty()) {
        SimpleScreen("History", "Your watch history will appear here.")
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("History", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary) }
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
