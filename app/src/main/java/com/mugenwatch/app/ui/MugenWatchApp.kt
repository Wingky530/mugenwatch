package com.mugenwatch.app.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mugenwatch.app.ui.components.IncognitoBanner
import com.mugenwatch.app.ui.components.NotchedBottomBar
import com.mugenwatch.app.ui.screens.AboutScreen
import com.mugenwatch.app.ui.screens.AuthWebViewScreen
import com.mugenwatch.app.ui.screens.DetailScreen
import com.mugenwatch.app.ui.screens.DebugSettingsScreen
import com.mugenwatch.app.ui.screens.DiscordLoginScreen
import com.mugenwatch.app.ui.screens.GenreScreen
import com.mugenwatch.app.ui.screens.HistoryScreen
import com.mugenwatch.app.ui.screens.HomeScreen
import com.mugenwatch.app.ui.screens.LibraryScreen
import com.mugenwatch.app.ui.screens.ProfileScreen
import com.mugenwatch.app.ui.screens.ProfileSettingsScreen
import com.mugenwatch.app.ui.screens.RpcSettingsScreen
import com.mugenwatch.app.ui.screens.ScheduleScreen
import com.mugenwatch.app.ui.screens.SearchScreen
import com.mugenwatch.app.ui.screens.SeasonalScreen
import com.mugenwatch.app.ui.screens.StatisticsScreen
import com.mugenwatch.app.ui.screens.WatchScreen
import com.mugenwatch.app.ui.theme.CerydraTheme

@Composable
fun MugenWatchApp(vm: MugenWatchViewModel) {
    val navController = rememberNavController()
    val colors = CerydraTheme.colors
    val user by vm.user.collectAsState()
    val incognito by vm.incognito.collectAsState()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "home"

    fun navigateToTab(route: String) {
        if (route == "home") {
            val popped = navController.popBackStack("home", inclusive = false)
            if (!popped) {
                navController.navigate("home") {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                }
            }
            return
        }
        if (currentRoute == route) return
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
                inclusive = false
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openWatch(animeId: String?, anilistId: Int?, episode: String, title: String, poster: String?) {
        val safeId = Uri.encode(animeId.orEmpty().ifBlank { "_" })
        val safeEp = Uri.encode(episode)
        val safeTitle = Uri.encode(title)
        val safePoster = Uri.encode(poster.orEmpty().ifBlank { "_" })
        navController.navigate("watch/$safeId/$safeEp/${anilistId ?: -1}/$safeTitle/$safePoster")
    }

    val hideBottomBar = currentRoute.startsWith("watch/") || currentRoute.startsWith("auth/") || currentRoute == "rpc-settings"
    val activeTab = when {
        currentRoute == "home" -> "home"
        currentRoute == "schedule" -> "schedule"
        currentRoute == "library" -> "library"
        currentRoute == "history" -> "history"
        currentRoute.startsWith("profile") || currentRoute == "about" || currentRoute == "statistics" || currentRoute == "settings" -> "profile"
        else -> ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.systemBars)
            .imePadding()
    ) {
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.fillMaxSize()
        ) {
            composable("home") {
                HomeScreen(
                    vm = vm,
                    onOpenSearch = { navController.navigate("search") },
                    onOpenDetail = { id -> navController.navigate("detail/$id") },
                    onOpenWatch = { aid, alid, ep, title, poster -> openWatch(aid, alid, ep, title, poster) },
                    onOpenSchedule = { navigateToTab("schedule") },
                    onOpenLibrary = { navigateToTab("library") },
                    onOpenSeasonal = { season, year -> navController.navigate("seasonal/$season/$year") },
                    onOpenGenre = { slug -> navController.navigate("genre/${Uri.encode(slug)}") }
                )
            }

            composable("search") {
                SearchScreen(
                    vm = vm,
                    onOpenDetail = { id -> navController.navigate("detail/$id") }
                )
            }

            composable("schedule") {
                ScheduleScreen(
                    vm = vm,
                    onBack = { navigateToTab("home") },
                    onOpenDetail = { id -> navController.navigate("detail/$id") }
                )
            }

            composable("library") {
                LibraryScreen(
                    vm = vm,
                    onOpenDetail = { id -> navController.navigate("detail/$id") },
                    onExplore = { navigateToTab("home") }
                )
            }

            composable("history") {
                HistoryScreen(
                    vm = vm,
                    onOpenWatch = { aid, alid, ep, title, poster -> openWatch(aid, alid, ep, title, poster) },
                    onExplore = { navigateToTab("home") }
                )
            }

            composable("profile") {
                ProfileScreen(
                    vm = vm,
                    onOpenStatistics = { navController.navigate("statistics") },
                    onOpenSettings = { navController.navigate("settings") },
                    onOpenAbout = { navController.navigate("about") },
                    onOpenDiscordLogin = { navController.navigate("auth/discord") },
                    onOpenMalConnect = { navController.navigate("auth/mal") },
                    onOpenDiscordRpcLogin = { navController.navigate("auth/discord-rpc") },
                    onOpenRpcSettings = { navController.navigate("rpc-settings") },
                    onOpenDebugSettings = { navController.navigate("debug-settings") }
                )
            }

            composable("statistics") {
                StatisticsScreen(vm = vm, onBack = { navController.popBackStack() })
            }

            composable("settings") {
                ProfileSettingsScreen(vm = vm, onBack = { navController.popBackStack() })
            }

            composable("about") {
                AboutScreen(onBack = { navController.popBackStack() })
            }

            composable("rpc-settings") {
                RpcSettingsScreen(vm = vm, onBack = { navController.popBackStack() })
            }

            composable("debug-settings") {
                if (com.mugenwatch.app.BuildConfig.DEBUG) {
                    DebugSettingsScreen(vm = vm, onBack = { navController.popBackStack() })
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Not available", color = Color.White)
                    }
                }
            }

            composable("auth/discord") {
                DiscordLoginScreen(
                    vm = vm,
                    onDone = { navController.popBackStack() }
                )
            }

            composable("auth/mal") {
                AuthWebViewScreen(
                    vm = vm,
                    authPath = "/api/auth/mal",
                    title = "Connect MyAnimeList",
                    onDone = { navController.popBackStack() }
                )
            }

            composable("auth/discord-rpc") {
                DiscordLoginScreen(
                    vm = vm,
                    onDone = { navController.popBackStack() }
                )
            }

            composable(
                "seasonal/{season}/{year}",
                arguments = listOf(
                    navArgument("season") { type = NavType.StringType },
                    navArgument("year") { type = NavType.IntType }
                )
            ) { entry ->
                val season = entry.arguments?.getString("season") ?: "WINTER"
                val year = entry.arguments?.getInt("year") ?: 2026
                SeasonalScreen(
                    vm = vm,
                    initialSeason = season,
                    initialYear = year,
                    onBack = { navController.popBackStack() },
                    onOpenDetail = { id -> navController.navigate("detail/$id") }
                )
            }

            composable(
                "genre/{slug}",
                arguments = listOf(navArgument("slug") { type = NavType.StringType })
            ) { entry ->
                val slug = Uri.decode(entry.arguments?.getString("slug").orEmpty())
                GenreScreen(
                    vm = vm,
                    genreSlug = slug,
                    onBack = { navController.popBackStack() },
                    onOpenDetail = { id -> navController.navigate("detail/$id") }
                )
            }

            composable(
                "detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) { entry ->
                val id = entry.arguments?.getInt("id") ?: 0
                DetailScreen(
                    vm = vm,
                    anilistId = id,
                    onBack = { navController.popBackStack() },
                    onPlay = { allanimeId, ep, title, poster, anilistId ->
                        openWatch(allanimeId, anilistId, ep, title, poster)
                    },
                    onOpenDetail = { nextId -> navController.navigate("detail/$nextId") },
                    onOpenLogin = { navController.navigate("auth/discord") }
                )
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
            ) { entry ->
                val aidRaw = Uri.decode(entry.arguments?.getString("animeId").orEmpty())
                val ep = Uri.decode(entry.arguments?.getString("episode").orEmpty())
                val alid = entry.arguments?.getInt("anilistId")?.takeIf { it > 0 }
                val title = Uri.decode(entry.arguments?.getString("title").orEmpty())
                val posterRaw = Uri.decode(entry.arguments?.getString("poster").orEmpty())
                WatchScreen(
                    vm = vm,
                    animeId = aidRaw.takeIf { it != "_" && it.isNotBlank() },
                    episode = ep,
                    anilistId = alid,
                    title = title,
                    poster = posterRaw.takeIf { it != "_" && it.isNotBlank() },
                    onBack = { navController.popBackStack() },
                    onSwitchEpisode = { newAid, newEp, newAlid, newTitle, newPoster ->
                        openWatch(newAid, newAlid, newEp, newTitle, newPoster)
                    },
                    onOpenDetail = { id -> navController.navigate("detail/$id") },
                    onOpenLogin = { navController.navigate("auth/discord") }
                )
            }
        }

        // Subtle Incognito pill overlay
        IncognitoBanner(
            visible = incognito && !currentRoute.startsWith("watch/"),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 10.dp, end = 12.dp)
        )

        // Custom Notched Bottom Navigation Bar (exact match to AppShell.tsx)
        if (!hideBottomBar) {
            NotchedBottomBar(
                activeTab = activeTab,
                user = user,
                onSelect = { tab -> navigateToTab(tab) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
