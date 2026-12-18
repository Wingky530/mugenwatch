package com.mugenwatch.app.ui

import android.net.Uri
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
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
import com.mugenwatch.app.R
import com.mugenwatch.app.data.model.MergedSearchResult

private sealed class Route(val route: String, val labelRes: Int, val icon: ImageVector) {
    object Home : Route("home", R.string.nav_home, Icons.Filled.Home)
    object Search : Route("search", R.string.nav_search, Icons.Filled.Search)
    object Library : Route("library", R.string.nav_library, Icons.Filled.Bookmark)
    object History : Route("history", R.string.nav_history, Icons.Filled.History)
    object Profile : Route("profile", R.string.nav_profile, Icons.Filled.Person)
}

private val bottomRoutes = listOf(Route.Home, Route.Search, Route.Library, Route.History, Route.Profile)

@Composable
fun MugenWatchApp() {
    val navController = rememberNavController()
    val vm: MugenWatchViewModel = viewModel()

    fun navigateToTab(route: String) {
        val currentRoute = navController.currentDestination?.route
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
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
                        label = { Text(stringResource(item.labelRes)) },
                        selected = currentDestination?.hierarchy?.any { it.route == item.route } == true,
                        onClick = { navigateToTab(item.route) }
                    )
                }
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = Route.Home.route,
            modifier = Modifier.padding(paddingValues)
        ) {
            composable(Route.Home.route) {
                HomeScreen(
                    vm = vm,
                    onOpenSources = { navigateToTab(Route.Profile.route) },
                    onOpenSearch = { navigateToTab(Route.Search.route) }
                )
            }
            composable(Route.Search.route) {
                SearchScreen(
                    vm = vm,
                    onOpenDetail = { result ->
                        val route = "detail/${result.sourceId}/${Uri.encode(result.baseUrl)}/${Uri.encode(result.item.id)}/${Uri.encode(result.item.title)}/${Uri.encode(result.item.poster ?: "")}"
                        navController.navigate(route)
                    }
                )
            }
            composable(Route.Library.route) {
                SimpleMessageScreen("Library", "Bookmarks will appear here.")
            }
            composable(Route.History.route) {
                SimpleMessageScreen("History", "Watch history will appear here.")
            }
            composable(Route.Profile.route) {
                SourcesScreen(vm = vm)
            }
            composable(
                route = "detail/{sourceId}/{baseUrl}/{id}/{title}/{poster}",
                arguments = listOf(
                    navArgument("sourceId") { type = NavType.StringType },
                    navArgument("baseUrl") { type = NavType.StringType },
                    navArgument("id") { type = NavType.StringType },
                    navArgument("title") { type = NavType.StringType },
                    navArgument("poster") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val sourceId = backStackEntry.arguments?.getString("sourceId").orEmpty()
                val baseUrl = Uri.decode(backStackEntry.arguments?.getString("baseUrl").orEmpty())
                val id = Uri.decode(backStackEntry.arguments?.getString("id").orEmpty())
                val title = Uri.decode(backStackEntry.arguments?.getString("title").orEmpty())
                val poster = Uri.decode(backStackEntry.arguments?.getString("poster").orEmpty()).ifBlank { null }
                DetailScreen(
                    vm = vm,
                    sourceId = sourceId,
                    baseUrl = baseUrl,
                    id = id,
                    title = title,
                    poster = poster,
                    onPlay = { episodeNumber ->
                        val route = "player/${sourceId}/${Uri.encode(baseUrl)}/${Uri.encode(id)}/${Uri.encode(episodeNumber)}/${Uri.encode(title)}/${Uri.encode(poster ?: "")}"
                        navController.navigate(route)
                    }
                )
            }
            composable(
                route = "player/{sourceId}/{baseUrl}/{id}/{episode}/{title}/{poster}",
                arguments = listOf(
                    navArgument("sourceId") { type = NavType.StringType },
                    navArgument("baseUrl") { type = NavType.StringType },
                    navArgument("id") { type = NavType.StringType },
                    navArgument("episode") { type = NavType.StringType },
                    navArgument("title") { type = NavType.StringType },
                    navArgument("poster") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                PlayerScreen(
                    vm = vm,
                    sourceId = backStackEntry.arguments?.getString("sourceId").orEmpty(),
                    baseUrl = Uri.decode(backStackEntry.arguments?.getString("baseUrl").orEmpty()),
                    id = Uri.decode(backStackEntry.arguments?.getString("id").orEmpty()),
                    episode = Uri.decode(backStackEntry.arguments?.getString("episode").orEmpty()),
                    title = Uri.decode(backStackEntry.arguments?.getString("title").orEmpty()),
                    poster = Uri.decode(backStackEntry.arguments?.getString("poster").orEmpty()).ifBlank { null }
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(vm: MugenWatchViewModel, onOpenSources: () -> Unit, onOpenSearch: () -> Unit) {
    val sources by vm.sources.collectAsState()
    val enabled = sources.filter { it.enabled }
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Mugen Watch", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text("Source-driven anime streaming.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (enabled.isEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("No sources enabled", style = MaterialTheme.typography.titleLarge)
                    Text("Add or enable a source to start searching anime.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onOpenSources) { Text("Open Sources") }
                }
            }
        } else {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enabled sources", style = MaterialTheme.typography.titleLarge)
                    enabled.forEach { source ->
                        Text("${source.name} • ${source.language.uppercase()}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = onOpenSearch) { Text("Search Anime") }
                }
            }
        }
    }
}

@Composable
private fun SourcesScreen(vm: MugenWatchViewModel) {
    val sources by vm.sources.collectAsState()
    val catalog by vm.catalog.collectAsState()
    val savedBySource = remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Sources", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Text("Enable sources and set the provider URL.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (sources.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Sources unavailable", style = MaterialTheme.typography.titleMedium)
                        Text("Could not load the source catalog from Cerydra.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = vm::refreshCatalog) { Text("Retry") }
                    }
                }
            }
        }
        items(sources, key = { it.id }) { source ->
            var baseUrl by remember(source.id, source.baseUrl) { mutableStateOf(source.baseUrl) }
            val defaultUrl = catalog.firstOrNull { it.id == source.id }?.defaultBaseUrl ?: source.baseUrl
            val savedUrl = savedBySource.value[source.id]
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(source.name, style = MaterialTheme.typography.titleMedium)
                            Text(source.language.uppercase(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = source.enabled, onCheckedChange = { vm.setEnabled(source.id, it) })
                    }
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = {
                            baseUrl = it
                            if (savedUrl != null) savedBySource.value = savedBySource.value - source.id
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Provider URL") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done
                        )
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            vm.updateBaseUrl(source.id, baseUrl)
                            savedBySource.value = savedBySource.value + (source.id to baseUrl.trim())
                        }) { Text("Save") }
                        OutlinedButton(onClick = {
                            baseUrl = defaultUrl
                            vm.updateBaseUrl(source.id, defaultUrl)
                            savedBySource.value = savedBySource.value + (source.id to defaultUrl)
                        }) { Text("Reset") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { vm.moveUp(source.id) }) { Text("Up") }
                        OutlinedButton(onClick = { vm.moveDown(source.id) }) { Text("Down") }
                    }
                    if (savedUrl != null) {
                        Text("Saved", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchScreen(vm: MugenWatchViewModel, onOpenDetail: (MergedSearchResult) -> Unit) {
    val state by vm.search.collectAsState()
    val sources by vm.sources.collectAsState()
    val enabled = sources.any { it.enabled }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Search", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        if (!enabled) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("No sources enabled", style = MaterialTheme.typography.titleLarge)
                    Text("Enable a source in Profile first.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            return
        }
        OutlinedTextField(
            value = state.query,
            onValueChange = vm::updateQuery,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Search anime") },
            singleLine = true
        )
        Button(onClick = vm::search, enabled = !state.loading) { Text(if (state.loading) "Searching..." else "Search") }
        if (state.loading) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.results) { result ->
                Card(modifier = Modifier.fillMaxWidth().clickable { onOpenDetail(result) }) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = result.item.poster,
                            contentDescription = result.item.title,
                            modifier = Modifier.width(72.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(result.item.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            Text("${result.sourceName} • ${result.sourceLanguage.uppercase()}", color = MaterialTheme.colorScheme.primary)
                            result.item.episodes?.let {
                                Text("$it episodes", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailScreen(
    vm: MugenWatchViewModel,
    sourceId: String,
    baseUrl: String,
    id: String,
    title: String,
    poster: String?,
    onPlay: (String) -> Unit
) {
    val state by vm.detail.collectAsState()
    androidx.compose.runtime.LaunchedEffect(sourceId, id) {
        vm.loadDetail(sourceId, baseUrl, id, title, poster)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            if (state.loading) {
                Spacer(Modifier.height(12.dp))
                CircularProgressIndicator()
            }
            state.error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        val detail = state.detail
        if (detail != null) {
            item {
                if (detail.synopsis.isNotBlank()) {
                    Text(detail.synopsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(detail.episodes) { episode ->
                Card(modifier = Modifier.fillMaxWidth().clickable { onPlay(episode.number) }) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Episode ${episode.number}", modifier = Modifier.weight(1f))
                        Text("Play", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerScreen(
    vm: MugenWatchViewModel,
    sourceId: String,
    baseUrl: String,
    id: String,
    episode: String,
    title: String,
    poster: String?
) {
    val state by vm.player.collectAsState()
    androidx.compose.runtime.LaunchedEffect(sourceId, id, episode) {
        vm.loadPlayer(sourceId, baseUrl, id, episode, title, poster)
    }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(state.title.ifBlank { "$title - Episode $episode" }, style = MaterialTheme.typography.titleLarge)
        when {
            state.loading -> CircularProgressIndicator()
            state.error != null -> Text(state.error ?: "Error", color = MaterialTheme.colorScheme.onSurfaceVariant)
            state.videoUrl != null -> {
                Text("Server ready", color = MaterialTheme.colorScheme.primary)
                Text(state.videoUrl ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4, overflow = TextOverflow.Ellipsis)
                Text("In-app ExoPlayer playback can use this URL in the next pass.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            state.embedUrl != null -> {
                Text("Embed server selected", color = MaterialTheme.colorScheme.primary)
                Text(state.embedUrl ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
            else -> Text("No server selected", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SimpleMessageScreen(title: String, message: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text(message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
