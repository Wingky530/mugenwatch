package com.mugenwatch.app.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.mugenwatch.app.data.model.ServerDto
import com.mugenwatch.app.ui.components.formatTimeMMSS
import com.mugenwatch.app.ui.theme.CerydraTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

// ─── WaveSeekbar (matches WaveSeekbar.tsx) ───────────────────────────
@Composable
fun WaveSeekbar(
    progress: Float,
    buffered: Float,
    durationSeconds: Double,
    onSeekRatio: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CerydraTheme.colors
    var dragging by remember { mutableStateOf(false) }
    var dragRatio by remember { mutableFloatStateOf(progress) }
    val activeProgress = if (dragging) dragRatio else progress.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val r = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekRatio(r)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        dragRatio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragRatio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        dragging = false
                        onSeekRatio(dragRatio)
                    },
                    onDragCancel = { dragging = false }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val cy = size.height / 2f
            val amp = 4.dp.toPx()
            val period = 32.dp.toPx()
            val sw = 2.5.dp.toPx()
            val playedPx = activeProgress * w
            val bufferedPx = buffered.coerceIn(0f, 1f) * w

            // Unplayed sine wave
            if (playedPx < w) {
                val wave = Path().apply {
                    moveTo(playedPx, cy)
                    var x = playedPx
                    while (x <= w) {
                        val y = cy + amp * sin((x / period) * PI * 2.0).toFloat()
                        lineTo(x, y)
                        x += 3f
                    }
                }
                drawPath(
                    wave,
                    color = Color.White.copy(alpha = 0.2f),
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Buffered sine wave
            if (bufferedPx > playedPx + 2f) {
                val bufWave = Path().apply {
                    moveTo(playedPx, cy)
                    var x = playedPx
                    while (x <= bufferedPx) {
                        val y = cy + amp * sin((x / period) * PI * 2.0).toFloat()
                        lineTo(x, y)
                        x += 3f
                    }
                }
                drawPath(
                    bufWave,
                    color = Color.White.copy(alpha = 0.4f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Played straight line
            if (playedPx > 0f) {
                drawLine(
                    color = colors.primary,
                    start = Offset(0f, cy),
                    end = Offset(playedPx, cy),
                    strokeWidth = if (dragging) sw + 1f else sw,
                    cap = StrokeCap.Round
                )
            }

            // Glow halo while dragging
            if (dragging) {
                drawCircle(
                    color = colors.primary.copy(alpha = 0.2f),
                    radius = 12.dp.toPx(),
                    center = Offset(playedPx, cy)
                )
            }

            // Playhead dot
            val thumbR = if (dragging) 7.dp.toPx() else 5.dp.toPx()
            drawCircle(
                color = Color(0xD90A0C14),
                radius = thumbR + 1.5.dp.toPx(),
                center = Offset(playedPx, cy)
            )
            drawCircle(
                color = colors.primary,
                radius = thumbR,
                center = Offset(playedPx, cy)
            )
        }

        if (dragging && durationSeconds > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = formatTimeMMSS(dragRatio * durationSeconds),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ─── Custom MD3 ExoPlayer (matches Md3VideoPlayer.tsx) ───────────────
@OptIn(UnstableApi::class)
@Composable
fun Md3VideoPlayer(
    url: String,
    headers: Map<String, String>,
    animeTitle: String,
    episode: String,
    prevEp: String?,
    nextEp: String?,
    servers: List<ServerDto>,
    selectedServer: ServerDto?,
    autoNext: Boolean,
    isFullscreen: Boolean,
    initialPositionMs: Long = 0L,
    subtitleUrl: String? = null,
    subtitleLabel: String = "Subtitle",
    onToggleFullscreen: () -> Unit,
    onToggleAutoNext: () -> Unit,
    onSelectServer: (ServerDto) -> Unit,
    onPrevEp: (() -> Unit)?,
    onNextEp: (() -> Unit)?,
    onEnded: () -> Unit,
    onError: () -> Unit,
    onProgress: (current: Double, duration: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val colors = CerydraTheme.colors

    var controlsVisible by remember { mutableStateOf(true) }
    var locked by remember { mutableStateOf(false) }
    var isStretch by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var isEnded by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    var currentPos by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var bufferedPos by remember { mutableLongStateOf(0L) }
    var speed by remember { mutableFloatStateOf(1f) }
    var showSettings by remember { mutableStateOf(false) }
    var toastText by remember { mutableStateOf<String?>(null) }
    var interactionTick by remember { mutableLongStateOf(0L) }

    val exoPlayer = remember(url, headers, subtitleUrl) {
        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setUserAgent("MugenWatch/1.0")
            .setDefaultRequestProperties(headers)

        val mediaItemBuilder = MediaItem.Builder().setUri(Uri.parse(url))
        if (!subtitleUrl.isNullOrBlank()) {
            val subType = when {
                subtitleUrl.contains(".vtt", ignoreCase = true) -> MimeTypes.TEXT_VTT
                subtitleUrl.contains(".srt", ignoreCase = true) -> MimeTypes.APPLICATION_SUBRIP
                else -> MimeTypes.TEXT_VTT
            }
            mediaItemBuilder.setSubtitleConfigurations(
                listOf(
                    MediaItem.SubtitleConfiguration.Builder(Uri.parse(subtitleUrl))
                        .setMimeType(subType)
                        .setLanguage("en")
                        .setLabel(subtitleLabel)
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                        .build()
                )
            )
        }
        val mediaItem = mediaItemBuilder.build()
        val mediaSource = if (url.contains(".m3u8", ignoreCase = true)) {
            HlsMediaSource.Factory(dataSourceFactory).createMediaSource(mediaItem)
        } else {
            ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(mediaItem)
        }

        ExoPlayer.Builder(context).build().apply {
            setMediaSource(mediaSource)
            if (initialPositionMs > 0L) seekTo(initialPositionMs)
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                isEnded = playbackState == Player.STATE_ENDED
                if (playbackState == Player.STATE_ENDED) {
                    onEnded()
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                onError()
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Handle fullscreen orientation + system bars
    LaunchedEffect(isFullscreen) {
        activity?.let { act ->
            val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
            if (isFullscreen) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.let { act ->
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Poll position/duration + save progress every 5s
    LaunchedEffect(exoPlayer) {
        var tick = 0
        while (true) {
            currentPos = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            bufferedPos = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            if (tick % 10 == 0 && durationMs > 0 && currentPos > 0) {
                onProgress(currentPos / 1000.0, durationMs / 1000.0)
            }
            tick++
            delay(500)
        }
    }

    // Auto-hide controls after 3s
    LaunchedEffect(controlsVisible, interactionTick, isPlaying, showSettings) {
        if (controlsVisible && isPlaying && !showSettings) {
            delay(3000)
            controlsVisible = false
        }
    }

    // Clear toast
    LaunchedEffect(toastText) {
        if (toastText != null) {
            delay(900)
            toastText = null
        }
    }

    val containerModifier = if (isFullscreen) {
        modifier.fillMaxSize().background(Color.Black)
    } else {
        modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)
    }

    Box(
        modifier = containerModifier
            .pointerInput(locked) {
                detectTapGestures(
                    onTap = {
                        controlsVisible = !controlsVisible
                        interactionTick++
                    },
                    onDoubleTap = { offset ->
                        if (locked) return@detectTapGestures
                        val left = offset.x < size.width / 2f
                        if (left) {
                            exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                            toastText = "-10s"
                        } else {
                            exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(exoPlayer.duration.coerceAtLeast(0L)))
                            toastText = "+10s"
                        }
                        interactionTick++
                    }
                )
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            modifier = Modifier.fillMaxSize(),
            update = { pv ->
                pv.player = exoPlayer
                pv.resizeMode = if (isStretch) AspectRatioFrameLayout.RESIZE_MODE_FILL else AspectRatioFrameLayout.RESIZE_MODE_FIT
            }
        )

        // Buffering spinner
        if (isBuffering) {
            CircularProgressIndicator(
                color = colors.primary,
                trackColor = Color.White.copy(alpha = 0.2f),
                strokeWidth = 3.dp,
                modifier = Modifier.align(Alignment.Center).size(48.dp)
            )
        }

        // Skip toast feedback
        toastText?.let { msg ->
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(msg, color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
            }
        }

        // Controls overlay (hidden when locked)
        AnimatedVisibility(
            visible = controlsVisible && !locked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top gradient overlay (in fullscreen shows title + episode)
                if (isFullscreen) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.8f), Color.Transparent)))
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Text(animeTitle, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Episode $episode", color = colors.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Center controls: Prev, -10s, Play/Pause/Replay, +10s, Next
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(if (isFullscreen) 28.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onPrevEp?.invoke(); interactionTick++ },
                        enabled = prevEp != null && onPrevEp != null
                    ) {
                        Icon(
                            Icons.Filled.SkipPrevious,
                            contentDescription = "Previous Episode",
                            tint = Color.White.copy(alpha = if (prevEp != null) 1f else 0.3f),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    IconButton(onClick = {
                        exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                        toastText = "-10s"
                        interactionTick++
                    }) {
                        Icon(Icons.Filled.Replay10, contentDescription = "-10s", tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    IconButton(
                        onClick = {
                            if (isEnded) {
                                exoPlayer.seekTo(0L)
                                exoPlayer.play()
                            } else if (isPlaying) {
                                exoPlayer.pause()
                            } else {
                                exoPlayer.play()
                            }
                            interactionTick++
                        },
                        modifier = Modifier.size(58.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                isEnded -> Icons.Filled.Replay
                                isPlaying -> Icons.Filled.Pause
                                else -> Icons.Filled.PlayArrow
                            },
                            contentDescription = "Play/Pause",
                            tint = Color.White,
                            modifier = Modifier.size(50.dp)
                        )
                    }
                    IconButton(onClick = {
                        exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(exoPlayer.duration.coerceAtLeast(0L)))
                        toastText = "+10s"
                        interactionTick++
                    }) {
                        Icon(Icons.Filled.Forward10, contentDescription = "+10s", tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    IconButton(
                        onClick = { onNextEp?.invoke(); interactionTick++ },
                        enabled = nextEp != null && onNextEp != null
                    ) {
                        Icon(
                            Icons.Filled.SkipNext,
                            contentDescription = "Next Episode",
                            tint = Color.White.copy(alpha = if (nextEp != null) 1f else 0.3f),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                // Bottom bar + WaveSeekbar
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f), Color.Black.copy(alpha = 0.9f))))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    muted = !muted
                                    exoPlayer.volume = if (muted) 0f else 1f
                                    interactionTick++
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = if (muted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                    contentDescription = "Mute",
                                    tint = Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = "${formatTimeMMSS(currentPos / 1000.0)} / ${formatTimeMMSS(durationMs / 1000.0)}",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Autonext toggle
                            IconButton(
                                onClick = {
                                    onToggleAutoNext()
                                    toastText = if (!autoNext) "Autoplay On" else "Autoplay Off"
                                    interactionTick++
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    Icons.Filled.PlayCircle,
                                    contentDescription = "Autoplay Next",
                                    tint = if (autoNext) colors.primary else Color.White.copy(alpha = 0.55f),
                                    modifier = Modifier.size(21.dp)
                                )
                            }

                            // Settings menu (Speed + Server)
                            Box {
                                IconButton(
                                    onClick = { showSettings = true; interactionTick++ },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(20.dp))
                                }
                                DropdownMenu(
                                    expanded = showSettings,
                                    onDismissRequest = { showSettings = false },
                                    modifier = Modifier.background(colors.surfaceContainerHigh)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("SPEED (${speed}x)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant) },
                                        onClick = {},
                                        enabled = false
                                    )
                                    listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { sp ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "${sp}x",
                                                    fontWeight = if (speed == sp) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (speed == sp) colors.primary else colors.onSurface
                                                )
                                            },
                                            onClick = {
                                                speed = sp
                                                exoPlayer.setPlaybackSpeed(sp)
                                                showSettings = false
                                            }
                                        )
                                    }
                                    if (servers.isNotEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text("SERVERS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant) },
                                            onClick = {},
                                            enabled = false
                                        )
                                        servers.forEach { srv ->
                                            val sel = srv.id == selectedServer?.id
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        "${srv.name} (${srv.kind}${srv.quality?.let { " • $it" } ?: ""})",
                                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (sel) colors.primary else colors.onSurface
                                                    )
                                                },
                                                onClick = {
                                                    onSelectServer(srv)
                                                    showSettings = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            if (isFullscreen) {
                                IconButton(
                                    onClick = {
                                        isStretch = !isStretch
                                        toastText = if (isStretch) "Stretch Video" else "Fit Video"
                                        interactionTick++
                                    },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isStretch) Icons.Filled.CloseFullscreen else Icons.Filled.OpenInFull,
                                        contentDescription = "Stretch/Fit",
                                        tint = Color.White.copy(alpha = 0.75f),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onToggleFullscreen(); interactionTick++ },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                    contentDescription = "Fullscreen",
                                    tint = Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    val prog = if (durationMs > 0) (currentPos.toFloat() / durationMs.toFloat()) else 0f
                    val buf = if (durationMs > 0) (bufferedPos.toFloat() / durationMs.toFloat()) else 0f
                    WaveSeekbar(
                        progress = prog,
                        buffered = buf,
                        durationSeconds = durationMs / 1000.0,
                        onSeekRatio = { ratio ->
                            if (durationMs > 0) {
                                exoPlayer.seekTo((ratio * durationMs).toLong())
                            }
                            interactionTick++
                        },
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }

        // Lock button (sibling of controls, always visible when controls visible OR locked)
        if (controlsVisible || locked) {
            IconButton(
                onClick = { locked = !locked; interactionTick++ },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
            ) {
                Icon(
                    imageVector = if (locked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                    contentDescription = "Lock controls",
                    tint = if (locked) colors.primary else Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ─── Iframe / MegaPlay Fallback WebView Player ───────────────────────
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun IframeWebViewPlayer(
    url: String,
    isFullscreen: Boolean,
    modifier: Modifier = Modifier
) {
    val boxModifier = if (isFullscreen) {
        modifier.fillMaxSize().background(Color.Black)
    } else {
        modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)
    }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                webChromeClient = WebChromeClient()
                webViewClient = WebViewClient()
                setBackgroundColor(android.graphics.Color.BLACK)
                loadUrl(url)
            }
        },
        update = { wv ->
            if (wv.url != url) wv.loadUrl(url)
        },
        modifier = boxModifier
    )
}
