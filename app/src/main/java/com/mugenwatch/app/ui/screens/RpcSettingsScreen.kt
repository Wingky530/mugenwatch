package com.mugenwatch.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mugenwatch.app.data.DiscordRpc
import com.mugenwatch.app.data.RpcSettings
import com.mugenwatch.app.ui.MugenWatchViewModel
import com.mugenwatch.app.ui.theme.CerydraTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class SheetPos { HIDDEN, MINI, HALF }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RpcSettingsScreen(
    vm: MugenWatchViewModel,
    onBack: () -> Unit
) {
    val colors = CerydraTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val settings by vm.rpcSettings.collectAsState()
    val rpcEnabled by vm.discordRpcEnabled.collectAsState()
    val token by vm.discordToken.collectAsState()
    val previewPlaying by vm.rpcPreviewPlaying.collectAsState()
    val forceSummary by vm.rpcForceSummary.collectAsState()

    var showLargeMenu by remember { mutableStateOf(false) }
    var confirmForce by remember { mutableStateOf(false) }

    val sheetState = rememberStandardBottomSheetState(
        initialValue = SheetValue.Hidden,
        skipHiddenState = false
    )
    val scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = sheetState)
    val screenHeight = LocalConfiguration.current.screenHeightDp
    val halfHeight = (screenHeight * 0.5f).dp
    val miniHeight = 170.dp

    var sheetPos by remember { mutableStateOf(SheetPos.HIDDEN) }
    LaunchedEffect(sheetState.currentValue) {
        sheetPos = when (sheetState.currentValue) {
            SheetValue.Hidden -> SheetPos.HIDDEN
            SheetValue.PartiallyExpanded -> SheetPos.MINI
            SheetValue.Expanded -> SheetPos.HALF
        }
    }
    val listBottomPadding = when (sheetPos) {
        SheetPos.HIDDEN -> 32.dp
        SheetPos.MINI -> miniHeight + 16.dp
        // Sheet height = drag handle + content (halfHeight); keep the red button reachable.
        SheetPos.HALF -> halfHeight + 48.dp
    }

    val previewActivity = vm.buildRpcPreviewActivity()

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        sheetPeekHeight = miniHeight,
        sheetSwipeEnabled = true,
        sheetContainerColor = colors.surface,
        sheetContentColor = colors.onSurface,
        containerColor = colors.background,
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text("Pengaturan RPC", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = {
                        scope.launch {
                            if (sheetState.currentValue == SheetValue.Hidden) sheetState.expand()
                            else sheetState.hide()
                        }
                    }
                ) {
                    Icon(
                        if (sheetPos == SheetPos.HIDDEN) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = "Preview",
                        tint = colors.primary
                    )
                }
            }
        },
        sheetDragHandle = {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.outlineVariant)
                )
            }
        },
        sheetContent = {
            PreviewSheet(
                activity = previewActivity,
                playing = previewPlaying,
                hideOnPause = settings.hideOnPause,
                compact = sheetPos == SheetPos.MINI,
                onTogglePlaying = { vm.setRpcPreviewPlaying(!previewPlaying) },
                modifier = Modifier.height(halfHeight)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = listBottomPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Master switch
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.primaryContainer)
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Aktifkan RPC", color = colors.onPrimaryContainer, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            when {
                                token.isNullOrBlank() -> "Hubungkan Discord dulu"
                                rpcEnabled -> "Rich Presence aktif"
                                else -> "Rich Presence mati"
                            },
                            color = colors.onPrimaryContainer.copy(alpha = 0.8f),
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = rpcEnabled,
                        enabled = !token.isNullOrBlank(),
                        onCheckedChange = { vm.setDiscordRpcEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onPrimary,
                            checkedTrackColor = colors.primary,
                            uncheckedThumbColor = colors.onPrimaryContainer,
                            uncheckedTrackColor = colors.primary.copy(alpha = 0.25f)
                        )
                    )
                }
            }

            // 2. Large image dropdown
            item {
                SettingsCard {
                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showLargeMenu = true }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Gambar besar", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(
                                    if (settings.largeImageMode == RpcSettings.LARGE_IMAGE_LOGO) "Logo" else "Poster",
                                    color = colors.onSurfaceVariant,
                                    fontSize = 12.sp
                                )
                            }
                            Icon(Icons.Filled.ExpandMore, null, tint = colors.onSurfaceVariant)
                        }
                        DropdownMenu(
                            expanded = showLargeMenu,
                            onDismissRequest = { showLargeMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Poster", color = Color.White) },
                                onClick = {
                                    vm.updateRpcSettings { it.copy(largeImageMode = RpcSettings.LARGE_IMAGE_POSTER) }
                                    showLargeMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Logo", color = colors.onSurfaceVariant) },
                                onClick = {
                                    Toast.makeText(context, "Coming soon", Toast.LENGTH_SHORT).show()
                                    showLargeMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // 3. Small image (mutually exclusive)
            item {
                SettingsCard {
                    SwitchSetting(
                        title = "Tampilkan ikon app",
                        subtitle = "Ikon kecil = ikon MugenWatch",
                        checked = settings.showAppIcon,
                        onCheckedChange = { on ->
                            vm.updateRpcSettings {
                                it.copy(showAppIcon = on, showPlaybackStatus = if (on) false else it.showPlaybackStatus)
                            }
                        }
                    )
                    DividerThin()
                    SwitchSetting(
                        title = "Tampilkan status pemutaran",
                        subtitle = "Ikon kecil = play / pause",
                        checked = settings.showPlaybackStatus,
                        onCheckedChange = { on ->
                            vm.updateRpcSettings {
                                it.copy(showPlaybackStatus = on, showAppIcon = if (on) false else it.showAppIcon)
                            }
                        }
                    )
                }
            }

            // 4. Timestamps
            item {
                SettingsCard {
                    SwitchSetting(
                        title = "Aktifkan timestamp",
                        subtitle = "Nyala: hanya waktu berjalan (mis. 14:10). Mati: progress bar durasi penuh (mis. 01:00 sampai 22:00).",
                        checked = settings.timestampsEnabled,
                        onCheckedChange = { on -> vm.updateRpcSettings { it.copy(timestampsEnabled = on) } }
                    )
                }
            }

            // 5. Hide on pause
            item {
                SettingsCard {
                    SwitchSetting(
                        title = "Sembunyikan RPC saat pause",
                        subtitle = "Nyala: presence dihapus saat pause dan dikirim lagi saat play.",
                        checked = settings.hideOnPause,
                        onCheckedChange = { on -> vm.updateRpcSettings { it.copy(hideOnPause = on) } }
                    )
                }
            }

            // 6. Watch button
            item {
                SettingsCard {
                    SwitchSetting(
                        title = "Tampilkan tombol 'Watch on MugenWatch'",
                        subtitle = "Tombol tautan ke halaman rilis di kartu Discord.",
                        checked = settings.showWatchButton,
                        onCheckedChange = { on -> vm.updateRpcSettings { it.copy(showWatchButton = on) } }
                    )
                }
            }

            // 7. Force disable
            item {
                Button(
                    onClick = { confirmForce = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error.copy(alpha = 0.16f),
                        contentColor = colors.errorLight
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Paksa matikan RPC", fontWeight = FontWeight.Bold)
                }
                forceSummary?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(it, color = colors.onSurfaceVariant, fontSize = 11.sp)
                }
            }
        }
    }

    if (confirmForce) {
        AlertDialog(
            onDismissRequest = { confirmForce = false },
            containerColor = colors.surfaceContainerHigh,
            title = { Text("Paksa matikan RPC?", color = Color.White) },
            text = {
                Text(
                    "Semua sesi Rich Presence yang diketahui akan dihapus, token sesi & cache OAuth dibersihkan, lalu RPC dimatikan. " +
                        "Sesi yatim tanpa token mungkin tidak bisa dihapus dari app.",
                    color = colors.onSurfaceVariant,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmForce = false
                    vm.forceDisableRpc()
                }) { Text("Paksa matikan", color = colors.errorLight) }
            },
            dismissButton = {
                TextButton(onClick = { confirmForce = false }) { Text("Batal", color = colors.onSurfaceVariant) }
            }
        )
    }
}

@Composable
private fun PreviewSheet(
    activity: DiscordRpc.Activity,
    playing: Boolean,
    hideOnPause: Boolean,
    compact: Boolean,
    onTogglePlaying: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CerydraTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (hideOnPause && !playing) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceContainerHigh)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Presence disembunyikan saat pause", color = colors.onSurfaceVariant, fontSize = 12.sp)
            }
        } else {
            DiscordPreviewCard(activity = activity, playing = playing)
        }
        if (!compact) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onTogglePlaying,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainerHighest)
                ) {
                    Icon(
                        if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playing) "Pause preview" else "Play preview",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(if (playing) "Playing" else "Paused", color = colors.onSurfaceVariant, fontSize = 12.sp)
                Spacer(modifier = Modifier.weight(1f))
                Text("Pratinjau real-time", color = colors.onSurfaceVariant, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun DiscordPreviewCard(activity: DiscordRpc.Activity, playing: Boolean) {
    val colors = CerydraTheme.colors
    val start = activity.timestamps?.start
    val end = activity.timestamps?.end

    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(start, end, playing) {
        while (playing && start != null) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val elapsedMs = if (start != null) (now - start).coerceAtLeast(0L) else 0L
    val totalMs = if (start != null && end != null) (end - start).coerceAtLeast(1L) else 0L
    val fraction = if (totalMs > 0) (elapsedMs.toFloat() / totalMs).coerceIn(0f, 1f) else 0f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF2B2D31))
            .padding(12.dp)
    ) {
        Box {
            AsyncImage(
                model = activity.assets?.largeImage,
                contentDescription = "Large image",
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.surfaceContainerHighest),
                contentScale = ContentScale.Crop
            )
            val small = activity.assets?.smallImage
            if (small != null) {
                AsyncImage(
                    model = small,
                    contentDescription = "Small image",
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 6.dp, y = 6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2B2D31)),
                    contentScale = ContentScale.Crop
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("WATCHING MUGENWATCH", color = Color(0xFFB5BAC1), fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(
                activity.details ?: "MugenWatch",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                activity.state ?: "",
                color = Color(0xFFB5BAC1),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (playing && start != null) {
                if (end != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF4E5058))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.primary)
                        )
                    }
                    Text(
                        "${formatTime(elapsedMs)} / ${formatTime(totalMs)}",
                        color = Color(0xFFB5BAC1),
                        fontSize = 9.sp
                    )
                } else {
                    Text(formatTime(elapsedMs), color = Color(0xFFB5BAC1), fontSize = 9.sp)
                }
            }
        }
    }
    val buttonLabel = activity.buttons?.firstOrNull()?.label
    if (buttonLabel != null) {
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF2B2D31))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(buttonLabel, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.width(6.dp))
            Icon(Icons.Filled.OpenInNew, null, tint = Color(0xFFB5BAC1), modifier = Modifier.size(12.dp))
        }
    }
}

private fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return "%02d:%02d".format(m, s)
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    val colors = CerydraTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceContainerLow)
    ) {
        content()
    }
}

@Composable
private fun DividerThin() {
    val colors = CerydraTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(colors.outlineVariant.copy(alpha = 0.3f))
    )
}

@Composable
private fun SwitchSetting(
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
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = colors.onSurfaceVariant, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.primary,
                checkedTrackColor = colors.primary.copy(alpha = 0.4f)
            )
        )
    }
}
