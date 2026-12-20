package com.mugenwatch.app.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.mugenwatch.app.data.ApiConfig
import com.mugenwatch.app.ui.MugenWatchViewModel
import com.mugenwatch.app.ui.theme.CerydraTheme
import com.mugenwatch.app.ui.theme.RankBronze
import com.mugenwatch.app.ui.theme.RankGold
import com.mugenwatch.app.ui.theme.RankSilver

// ─── Profile Screen (matches ProfilePage.tsx) ────────────────────────
@Composable
fun ProfileScreen(
    vm: MugenWatchViewModel,
    onOpenStatistics: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenDiscordLogin: () -> Unit,
    onOpenMalConnect: () -> Unit,
    onOpenDiscordRpcLogin: () -> Unit = {},
    onOpenRpcSettings: () -> Unit = {},
    onOpenDebugSettings: () -> Unit = {}
) {
    val colors = CerydraTheme.colors
    val user by vm.user.collectAsState()
    val discordToken by vm.discordToken.collectAsState()
    val discordRpcEnabled by vm.discordRpcEnabled.collectAsState()
    val rpcStatus by vm.rpcStatus.collectAsState()
    var showTokenDialog by remember { mutableStateOf(false) }
    var tokenInput by remember { mutableStateOf("") }
    var confirmLogout by remember { mutableStateOf(false) }
    var confirmMalDisconnect by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.background),
        contentPadding = PaddingValues(bottom = 110.dp, start = 16.dp, end = 16.dp, top = 28.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Profile Header
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val avatar = user?.avatarUrl(128)
                if (user != null && avatar != null) {
                    AsyncImage(
                        model = avatar,
                        contentDescription = user?.username,
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .border(2.dp, colors.primary.copy(alpha = 0.35f), CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Person, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(48.dp))
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = user?.username ?: "Guest",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Text(
                    text = if (user != null) "Discord account"
                    else "Your watch progress and library are saved locally. Log in to sync across devices.",
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp, start = 20.dp, end = 20.dp)
                )
                if (user == null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onOpenDiscordLogin,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceContainerHigh, contentColor = colors.onSurface),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Icon(Icons.Filled.Login, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Login with Discord", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        // Section: Activity
        item {
            SettingsGroup(title = "Activity") {
                MenuRowItem(
                    icon = Icons.Filled.BarChart,
                    iconBg = colors.primary.copy(alpha = 0.14f),
                    iconTint = colors.primary,
                    title = "Statistics",
                    subtitle = "View your watch activity and top genres",
                    onClick = onOpenStatistics
                )
            }
        }

        // Section: Discord Rich Presence (only when signed in)
        if (user != null) {
            item {
                SettingsGroup(title = "Discord Rich Presence") {
                    val connected = !discordToken.isNullOrBlank()
                    MenuRowItem(
                        icon = Icons.Filled.Link,
                        iconBg = colors.primary.copy(alpha = 0.14f),
                        iconTint = colors.primary,
                        title = if (connected) "Discord connected" else "Connect Discord RPC",
                        subtitle = when {
                            !connected -> "Hubungkan token Discord untuk tampilkan status nonton"
                            discordRpcEnabled -> "Rich Presence aktif"
                            else -> "Rich Presence mati"
                        },
                        onClick = {
                            if (connected) vm.testDiscordPresence() else onOpenDiscordRpcLogin()
                        },
                        trailingIcon = if (connected) Icons.Filled.Check else Icons.Filled.ChevronRight
                    )
                    if (connected) {
                        MenuDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Show watching status", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Display anime & episode on Discord", fontSize = 11.sp, color = colors.onSurfaceVariant)
                            }
                            Switch(
                                checked = discordRpcEnabled,
                                onCheckedChange = { vm.setDiscordRpcEnabled(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = colors.primary, checkedTrackColor = colors.primary.copy(alpha = 0.4f))
                            )
                        }
                        MenuDivider()
                        MenuRowItem(
                            icon = Icons.Filled.PlayArrow,
                            title = "Test RPC",
                            subtitle = rpcStatus ?: "Kirim activity contoh ke Discord",
                            onClick = { vm.testDiscordPresence() },
                            showChevron = false
                        )
                        MenuDivider()
                        MenuRowItem(
                            icon = Icons.Filled.Tune,
                            title = "Pengaturan RPC",
                            subtitle = "Gambar, timestamp, tombol, dan pratinjau",
                            onClick = onOpenRpcSettings
                        )
                        MenuDivider()
                        MenuRowItem(
                            icon = Icons.Filled.Code,
                            title = "Paste token manual",
                            subtitle = "Kalau perlu ganti token secara manual",
                            onClick = { tokenInput = discordToken.orEmpty(); showTokenDialog = true },
                            showChevron = false
                        )
                        MenuDivider()
                        MenuRowItem(
                            icon = Icons.Filled.LinkOff,
                            title = "Disconnect Discord RPC",
                            subtitle = "Hapus token & matikan Rich Presence",
                            iconTint = colors.errorLight,
                            onClick = {
                                vm.setDiscordRpcEnabled(false)
                                vm.setDiscordToken(null)
                            },
                            showChevron = false
                        )
                    }
                }
            }
        }

        // Section: App
        item {
            SettingsGroup(title = "App") {
                MenuRowItem(
                    icon = Icons.Filled.Settings,
                    title = "Settings",
                    subtitle = "Playback, display, and data preferences",
                    onClick = onOpenSettings
                )
                MenuDivider()
                MenuRowItem(
                    icon = Icons.Filled.Info,
                    title = "About",
                    subtitle = "App info, legal, and contact",
                    onClick = onOpenAbout
                )
                if (com.mugenwatch.app.BuildConfig.DEBUG) {
                    MenuDivider()
                    MenuRowItem(
                        icon = Icons.Filled.Code,
                        title = "Debug Settings",
                        subtitle = "Diagnosa Discord RPC (debug only)",
                        onClick = onOpenDebugSettings
                    )
                }
            }
        }

        // Section: Integrations (only when signed in)
        if (user != null) {
            item {
                SettingsGroup(title = "Integrations") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("MyAnimeList", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(
                                text = user?.malUsername?.let { "Connected as $it" } ?: "Not connected",
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariant
                            )
                        }
                        if (user?.malUsername != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.error.copy(alpha = 0.12f))
                                    .clickable { confirmMalDisconnect = true }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Disconnect", color = colors.errorLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.primary.copy(alpha = 0.14f))
                                    .clickable(onClick = onOpenMalConnect)
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Connect", color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Logout
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.error.copy(alpha = 0.12f))
                        .clickable { confirmLogout = true }
                        .padding(vertical = 15.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Logout, null, tint = colors.errorLight, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("LOGOUT", color = colors.errorLight, fontWeight = FontWeight.Black, fontSize = 13.sp, letterSpacing = 1.sp)
                }
            }
        }

        // Logo + Version Footer
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Text("MW", fontSize = 22.sp, fontWeight = FontWeight.Black, color = colors.primary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("v.0.1.0", fontSize = 12.sp, color = colors.onSurfaceVariant.copy(alpha = 0.6f))
            }
        }
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            containerColor = colors.surfaceContainerHigh,
            title = { Text("Log out?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to log out?", color = colors.onSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = { confirmLogout = false; vm.logout() }) {
                    Text("Logout", color = colors.errorLight, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Cancel", color = colors.onSurfaceVariant) } }
        )
    }

    if (confirmMalDisconnect) {
        AlertDialog(
            onDismissRequest = { confirmMalDisconnect = false },
            containerColor = colors.surfaceContainerHigh,
            title = { Text("Disconnect MyAnimeList?", color = Color.White, fontWeight = FontWeight.Bold) },
            confirmButton = {
                TextButton(onClick = { confirmMalDisconnect = false; vm.disconnectMal() }) {
                    Text("Disconnect", color = colors.errorLight, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { confirmMalDisconnect = false }) { Text("Cancel", color = colors.onSurfaceVariant) } }
        )
    }

    if (showTokenDialog) {
        AlertDialog(
            onDismissRequest = { showTokenDialog = false },
            containerColor = colors.surfaceContainerHigh,
            title = { Text("Paste Discord token", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Ambil dari Discord desktop: DevTools (Ctrl+Shift+I) → Application → Local Storage → discord.com → nilai 'token'. Atau dari localStorage WebView.",
                        color = colors.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Discord token") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val t = tokenInput.trim()
                    if (t.length > 50) {
                        vm.setDiscordToken(t)
                        vm.setDiscordRpcEnabled(true)
                        showTokenDialog = false
                    }
                }) {
                    Text("Save", color = colors.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showTokenDialog = false }) { Text("Cancel", color = colors.onSurfaceVariant) } }
        )
    }
}

// ─── Statistics Screen (matches StatisticsPage.tsx) ──────────────────
@Composable
fun StatisticsScreen(vm: MugenWatchViewModel, onBack: () -> Unit) {
    val colors = CerydraTheme.colors
    val history by vm.history.collectAsState()

    val stats = remember(history) {
        data class Agg(val name: String, val thumb: String, val eps: MutableSet<String>, var genres: List<String>)
        val map = mutableMapOf<String, Agg>()
        var totalSec = 0.0
        history.forEach { e ->
            val key = e.anilistId?.let { "anilist-$it" } ?: e.animeId
            val agg = map.getOrPut(key) { Agg(e.animeName, e.thumbnail, mutableSetOf(), e.genres.orEmpty()) }
            if (agg.genres.isEmpty() && !e.genres.isNullOrEmpty()) agg.genres = e.genres
            if (agg.eps.add(e.episode)) {
                totalSec += (e.progressSeconds?.toDouble() ?: e.currentTime ?: 0.0)
            }
        }
        val totalAnime = map.size
        val totalEps = map.values.sumOf { it.eps.size }
        val hrs = (totalSec / 3600).toInt()
        val mins = ((totalSec % 3600) / 60).toInt()
        val durStr = if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"

        val genreCounts = mutableMapOf<String, Int>()
        var withGenres = 0
        map.values.forEach { a ->
            if (a.genres.isNotEmpty()) {
                withGenres++
                a.genres.forEach { g -> genreCounts[g] = (genreCounts[g] ?: 0) + 1 }
            }
        }
        val topGenres = genreCounts.entries.sortedByDescending { it.value }.take(3).mapIndexed { i, e ->
            Triple(e.key, e.value, if (withGenres > 0) (e.value * 100) / withGenres else 0) to (i + 1)
        }
        val topAnime = map.entries.map { Triple(it.value.name, it.value.thumb, it.value.eps.size) }
            .sortedByDescending { it.third }.take(5)
        listOf(totalAnime, totalEps, durStr, topGenres, topAnime)
    }

    val totalAnime = stats[0] as Int
    val totalEps = stats[1] as Int
    val durStr = stats[2] as String
    @Suppress("UNCHECKED_CAST")
    val topGenres = stats[3] as List<Pair<Triple<String, Int, Int>, Int>>
    @Suppress("UNCHECKED_CAST")
    val topAnime = stats[4] as List<Triple<String, String, Int>>

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null, tint = Color.White) }
            Text("Statistics", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant.copy(alpha = 0.3f)))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("OVERVIEW", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.secondary, letterSpacing = 0.8.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatOverviewCard(totalAnime.toString(), "ANIME", Color.White, Modifier.weight(1f))
                        StatOverviewCard(totalEps.toString(), "EPISODES", Color.White, Modifier.weight(1f))
                        StatOverviewCard(durStr, "WATCHED", colors.primary, Modifier.weight(1f))
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("TOP GENRES", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.secondary, letterSpacing = 0.8.sp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceContainerLow)
                            .border(1.dp, colors.outlineVariant.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                    ) {
                        if (topGenres.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(Modifier.size(56.dp).clip(CircleShape).background(colors.surfaceContainerHigh), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.History, null, tint = colors.onSurfaceVariant)
                                }
                                Text("Not enough genre data yet", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text(
                                    "Watch more anime to generate your top genres.",
                                    fontSize = 12.sp,
                                    color = colors.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            topGenres.forEachIndexed { i, (triple, rank) ->
                                val (name, count, pct) = triple
                                val rc = when (rank) { 1 -> RankGold; 2 -> RankSilver; else -> RankBronze }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                        Box(
                                            modifier = Modifier.size(40.dp).clip(CircleShape).background(rc.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("#$rank", fontWeight = FontWeight.Black, color = rc, fontSize = 15.sp)
                                        }
                                        Column {
                                            Text(name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            Text("$count anime", fontSize = 12.sp, color = colors.onSurfaceVariant)
                                        }
                                    }
                                    Text("$pct%", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.primary)
                                }
                                if (i < topGenres.lastIndex) MenuDivider()
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("TOP WATCHED ANIME", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.secondary, letterSpacing = 0.8.sp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceContainerLow)
                            .border(1.dp, colors.outlineVariant.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (topAnime.isEmpty()) {
                            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                Text("No history found", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        } else {
                            topAnime.forEachIndexed { idx, (name, thumb, count) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text("${idx + 1}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant, modifier = Modifier.width(18.dp), textAlign = TextAlign.Center)
                                    AsyncImage(
                                        model = thumb,
                                        contentDescription = name,
                                        modifier = Modifier.width(44.dp).height(62.dp).clip(RoundedCornerShape(8.dp)).background(colors.surfaceContainerHigh),
                                        contentScale = ContentScale.Crop
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("$count ${if (count == 1) "episode" else "episodes"}", fontSize = 11.sp, color = colors.onSurfaceVariant)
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

@Composable
private fun StatOverviewCard(value: String, label: String, valueColor: Color, modifier: Modifier = Modifier) {
    val colors = CerydraTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceContainerLow)
            .border(1.dp, colors.outlineVariant.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
            .padding(vertical = 18.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Black, color = valueColor)
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant, letterSpacing = 0.8.sp)
    }
}

// ─── Profile Settings Screen (matches ProfileSettingsPage.tsx) ───────
@Composable
fun ProfileSettingsScreen(vm: MugenWatchViewModel, onBack: () -> Unit) {
    val colors = CerydraTheme.colors
    val user by vm.user.collectAsState()
    val history by vm.history.collectAsState()
    val library by vm.library.collectAsState()
    val autoNext by vm.autoNext.collectAsState()
    val autoSync by vm.autoSync.collectAsState()
    val incognito by vm.incognito.collectAsState()
    val titlePref by vm.titlePref.collectAsState()

    var confirmClearHistory by remember { mutableStateOf(false) }
    var confirmClearLibrary by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null, tint = colors.onSurfaceVariant) }
            Text("Back to Profile", fontSize = 14.sp, color = colors.onSurfaceVariant, fontWeight = FontWeight.Medium)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            item {
                SettingsGroup("Playback") {
                    SettingSwitchRow(
                        title = "Autoplay Next Episode",
                        subtitle = "Automatically play the next episode",
                        checked = autoNext,
                        onCheckedChange = { vm.setAutoNext(it) }
                    )
                    if (user != null) {
                        MenuDivider()
                        SettingSwitchRow(
                            title = "Auto Sync MAL Progress",
                            subtitle = "Automatically update MAL when you finish an episode",
                            checked = autoSync,
                            onCheckedChange = { vm.setAutoSync(it) }
                        )
                    }
                    MenuDivider()
                    SettingSwitchRow(
                        title = "Incognito Mode",
                        subtitle = "Watch history will not be saved",
                        checked = incognito,
                        onCheckedChange = { vm.toggleIncognito() }
                    )
                }
            }

            item {
                SettingsGroup("Display") {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column {
                            Text("Preferred Title Display", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("Choose how anime names are shown", fontSize = 12.sp, color = colors.onSurfaceVariant)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                Triple("english", "English", "Attack on Titan"),
                                Triple("romaji", "Romaji", "Shingeki no Kyojin"),
                                Triple("native", "Kanji", "進撃の巨人")
                            ).forEach { (key, label, sample) ->
                                val active = titlePref == key
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) colors.primary.copy(alpha = 0.15f) else colors.surfaceContainerHigh)
                                        .then(if (active) Modifier.border(1.dp, colors.primary.copy(alpha = 0.4f), RoundedCornerShape(10.dp)) else Modifier)
                                        .clickable { vm.setTitlePreference(key) }
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (active) colors.primary else colors.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(sample, fontSize = 9.sp, color = if (active) colors.primary.copy(alpha = 0.8f) else colors.onSurfaceVariant.copy(alpha = 0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            item {
                SettingsGroup("Data & Storage") {
                    MenuRowItem(
                        icon = Icons.Filled.History,
                        title = "Clear Watch History",
                        subtitle = "Delete all watch progress (${history.size} items)",
                        showChevron = false,
                        onClick = { confirmClearHistory = true }
                    )
                    MenuDivider()
                    MenuRowItem(
                        icon = Icons.Filled.BookmarkRemove,
                        title = "Clear Library",
                        subtitle = "Remove all saved anime (${library.size} items)",
                        showChevron = false,
                        onClick = { confirmClearLibrary = true }
                    )
                }
            }
        }
    }

    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            containerColor = colors.surfaceContainerHigh,
            title = { Text("Clear Watch History?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("All watch progress will be deleted.", color = colors.onSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = { confirmClearHistory = false; vm.clearAllHistory() }) {
                    Text("Clear", color = colors.errorLight, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { confirmClearHistory = false }) { Text("Cancel", color = colors.onSurfaceVariant) } }
        )
    }

    if (confirmClearLibrary) {
        AlertDialog(
            onDismissRequest = { confirmClearLibrary = false },
            containerColor = colors.surfaceContainerHigh,
            title = { Text("Clear Library?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("All saved anime will be removed.", color = colors.onSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = { confirmClearLibrary = false; vm.clearLibrary() }) {
                    Text("Clear", color = colors.errorLight, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { confirmClearLibrary = false }) { Text("Cancel", color = colors.onSurfaceVariant) } }
        )
    }
}

// ─── About Screen (matches AboutPage.tsx) ────────────────────────────
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val colors = CerydraTheme.colors
    val context = LocalContext.current
    var legalDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null, tint = colors.onSurfaceVariant) }
            Text("Back to Profile", fontSize = 14.sp, color = colors.onSurfaceVariant, fontWeight = FontWeight.Medium)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            item {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.size(88.dp).clip(RoundedCornerShape(22.dp)).background(colors.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("MW", fontSize = 26.sp, fontWeight = FontWeight.Black, color = colors.primary)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Mugen Watch", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
                    Text("v0.1.0", fontSize = 13.sp, color = colors.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "A native Android anime streaming app.",
                        fontSize = 13.sp,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            item {
                SettingsGroup("App") {
                    MenuRowItem(
                        icon = Icons.Filled.Info,
                        title = "Build",
                        subtitle = "Mugen Watch Android",
                        onClick = {}
                    )
                }
            }

            item {
                SettingsGroup("Legal") {
                    MenuRowItem(Icons.Filled.Shield, "Privacy Policy", null, onClick = {
                        legalDialog = "Privacy Policy" to "Watch history and library are stored locally on your device unless you sign in to sync."
                    })
                    MenuDivider()
                    MenuRowItem(Icons.Filled.Description, "Terms of Service", null, onClick = {
                        legalDialog = "Terms of Service" to "This app is provided as-is for personal use."
                    })
                    MenuDivider()
                    MenuRowItem(Icons.Filled.Gavel, "DMCA", null, onClick = {
                        legalDialog = "DMCA" to "Mugen Watch does not host any copyrighted media files. All content is resolved from third-party sources."
                    })
                }
            }

            item {
                Text(
                    "Mugen Watch does not host copyrighted content. All content is streamed from third-party sources.",
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariant.copy(alpha = 0.6f),
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }
    }

    legalDialog?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { legalDialog = null },
            containerColor = colors.surfaceContainerHigh,
            title = { Text(title, color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text(body, color = colors.onSurfaceVariant, fontSize = 13.sp) },
            confirmButton = { TextButton(onClick = { legalDialog = null }) { Text("Close", color = colors.primary, fontWeight = FontWeight.Bold) } }
        )
    }
}

// ─── In-App WebView OAuth Screen (Discord / MAL Login) ───────────────
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AuthWebViewScreen(
    vm: MugenWatchViewModel,
    authPath: String,
    title: String,
    onDone: () -> Unit
) {
    val colors = CerydraTheme.colors
    val startUrl = "${ApiConfig.BASE_URL}$authPath"

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).background(colors.surface).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                val cm = CookieManager.getInstance()
                val cookieHeader = cm.getCookie(ApiConfig.BASE_URL)
                vm.api.cookieJar.syncFromWebView(ApiConfig.BASE_URL, cookieHeader)
                vm.refreshUser()
                onDone()
            }) {
                Icon(Icons.Filled.ArrowBack, null, tint = Color.White)
            }
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    val cm = CookieManager.getInstance()
                    cm.setAcceptCookie(true)
                    cm.setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            if (url != null && url.startsWith(ApiConfig.BASE_URL) && !url.contains("/api/auth/")) {
                                val cookieHeader = cm.getCookie(ApiConfig.BASE_URL)
                                vm.api.cookieJar.syncFromWebView(ApiConfig.BASE_URL, cookieHeader)
                                vm.refreshUser()
                                onDone()
                            }
                        }
                    }
                    loadUrl(startUrl)
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

// ─── Shared Settings Components ──────────────────────────────────────
@Composable
private fun SettingsGroup(title: String?, content: @Composable () -> Unit) {
    val colors = CerydraTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!title.isNullOrBlank()) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.secondary, modifier = Modifier.padding(horizontal = 6.dp))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surfaceContainerLow)
        ) {
            content()
        }
    }
}

@Composable
private fun MenuDivider() {
    val colors = CerydraTheme.colors
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant.copy(alpha = 0.3f)))
}

@Composable
private fun MenuRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    iconBg: Color? = null,
    iconTint: Color? = null,
    showChevron: Boolean = true,
    trailingIcon: ImageVector = Icons.Filled.ChevronRight,
    onClick: () -> Unit
) {
    val colors = CerydraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(iconBg ?: colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = iconTint ?: colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, fontSize = 12.sp, color = colors.onSurfaceVariant)
            }
        }
        if (showChevron) {
            Icon(trailingIcon, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = CerydraTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(subtitle, fontSize = 12.sp, color = colors.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = colors.onPrimary, checkedTrackColor = colors.primary)
        )
    }
}
