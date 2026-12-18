package com.mugenwatch.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.mugenwatch.app.data.model.CommentDto
import com.mugenwatch.app.data.model.UserDto
import com.mugenwatch.app.ui.AnimeCardUi
import com.mugenwatch.app.ui.theme.CerydraTheme
import kotlin.math.min

// ─── Formatting Helpers ──────────────────────────────────────────────
fun timeAgoSeconds(tsSeconds: Long): String {
    val diff = (System.currentTimeMillis() / 1000L) - tsSeconds
    if (diff < 60) return "just now"
    if (diff < 3600) return "${diff / 60}m ago"
    if (diff < 86400) return "${diff / 3600}h ago"
    return "${diff / 86400}d ago"
}

fun timeAgoMillis(tsMillis: Long): String {
    val diff = System.currentTimeMillis() - tsMillis
    val mins = diff / 60_000L
    if (mins < 1) return "just now"
    if (mins < 60) return "${mins}m ago"
    val hrs = mins / 60
    if (hrs < 24) return "${hrs}h ago"
    return "${hrs / 24}d ago"
}

fun formatNumber(num: Int?): String {
    if (num == null) return "0"
    return when {
        num >= 1_000_000 -> String.format("%.1fM", num / 1_000_000.0)
        num >= 1_000 -> String.format("%.1fK", num / 1_000.0)
        else -> num.toString()
    }
}

fun formatTimeMMSS(seconds: Double): String {
    if (!seconds.isFinite() || seconds < 0) return "0:00"
    val total = seconds.toInt()
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s)
    else String.format("%d:%02d", m, s)
}

fun resolveLiveTitle(
    english: String?,
    romaji: String?,
    native: String?,
    fallback: String,
    pref: String
): String = when (pref) {
    "english" -> english?.takeIf { it.isNotBlank() } ?: romaji?.takeIf { it.isNotBlank() } ?: fallback
    "native" -> native?.takeIf { it.isNotBlank() } ?: romaji?.takeIf { it.isNotBlank() } ?: fallback
    else -> romaji?.takeIf { it.isNotBlank() } ?: english?.takeIf { it.isNotBlank() } ?: fallback
}

// ─── Notched Bottom Navigation Bar (matches AppShell.tsx) ───────────
@Composable
fun NotchedBottomBar(
    activeTab: String,
    user: UserDto?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CerydraTheme.colors
    val barHeight = 76.dp
    val avatarSize = 52.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
    ) {
        // Exact SVG notch shape from AppShell.tsx
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val sx = w / 400f
            val sy = h / 76f

            val bgPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(130f * sx, 0f)
                cubicTo(155f * sx, 0f, 165f * sx, 24f * sy, 200f * sx, 44f * sy)
                cubicTo(235f * sx, 24f * sy, 245f * sx, 0f, 270f * sx, 0f)
                lineTo(w, 0f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(bgPath, color = colors.surface)

            val strokePath = Path().apply {
                moveTo(0f, 0.5f * sy)
                lineTo(130f * sx, 0.5f * sy)
                cubicTo(155f * sx, 0.5f * sy, 165f * sx, 24.5f * sy, 200f * sx, 44.5f * sy)
                cubicTo(235f * sx, 24.5f * sy, 245f * sx, 0.5f * sy, 270f * sx, 0.5f * sy)
                lineTo(w, 0.5f * sy)
            }
            drawPath(strokePath, color = colors.surfaceContainer, style = Stroke(width = 1.dp.toPx()))
        }

        // Raised center circular Profile button
        val isProfile = activeTab == "profile"
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(avatarSize)
                .shadow(elevation = 8.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(colors.surfaceContainer)
                .then(
                    if (isProfile) Modifier.border(2.dp, colors.primary, CircleShape)
                    else Modifier
                )
                .clickable { onSelect("profile") },
            contentAlignment = Alignment.Center
        ) {
            val avatar = user?.avatarUrl(64)
            if (avatar != null) {
                AsyncImage(
                    model = avatar,
                    contentDescription = "Profile",
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = if (isProfile) Icons.Filled.Person else Icons.Outlined.Person,
                    contentDescription = "Profile",
                    tint = if (isProfile) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Left & right nav items
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .align(Alignment.BottomCenter)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NotchedNavItem(
                    label = "Home",
                    active = activeTab == "home",
                    filledIcon = Icons.Filled.Home,
                    outlinedIcon = Icons.Outlined.Home,
                    onClick = { onSelect("home") }
                )
                NotchedNavItem(
                    label = "Schedule",
                    active = activeTab == "schedule",
                    filledIcon = Icons.Filled.CalendarMonth,
                    outlinedIcon = Icons.Outlined.CalendarMonth,
                    onClick = { onSelect("schedule") }
                )
            }
            Spacer(modifier = Modifier.width(68.dp))
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NotchedNavItem(
                    label = "Library",
                    active = activeTab == "library",
                    filledIcon = Icons.Filled.VideoLibrary,
                    outlinedIcon = Icons.Outlined.VideoLibrary,
                    onClick = { onSelect("library") }
                )
                NotchedNavItem(
                    label = "History",
                    active = activeTab == "history",
                    filledIcon = Icons.Filled.History,
                    outlinedIcon = Icons.Outlined.History,
                    onClick = { onSelect("history") }
                )
            }
        }
    }
}

@Composable
private fun NotchedNavItem(
    label: String,
    active: Boolean,
    filledIcon: ImageVector,
    outlinedIcon: ImageVector,
    onClick: () -> Unit
) {
    val colors = CerydraTheme.colors
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = if (active) filledIcon else outlinedIcon,
            contentDescription = label,
            tint = if (active) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier.size(23.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) colors.onSurface else colors.onSurfaceVariant,
            maxLines = 1
        )
    }
}

// ─── Incognito Overlay Pill ──────────────────────────────────────────
@Composable
fun IncognitoBanner(visible: Boolean, modifier: Modifier = Modifier) {
    if (!visible) return
    val colors = CerydraTheme.colors
    Row(
        modifier = modifier
            .background(colors.primaryContainer.copy(alpha = 0.92f), RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.VisibilityOff,
            contentDescription = null,
            tint = colors.onPrimaryContainer,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = "Incognito",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onPrimaryContainer
        )
    }
}

// ─── Section Header (UPPERCASE black heading + VIEW ALL ➔) ──────────
@Composable
fun SectionHeader(
    title: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = CerydraTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title.uppercase(),
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.6.sp,
            color = colors.onSurface
        )
        if (actionText != null && onAction != null) {
            Text(
                text = "$actionText ➔",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = colors.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

// ─── Rounded-Rect Perimeter Progress Ring (matches AnimeCard/HistoryPage) ─
@Composable
fun ProgressBorderBox(
    progressPercent: Double,
    cornerRadius: Dp = 12.dp,
    strokeWidth: Dp = 3.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = CerydraTheme.colors
    val pct = (progressPercent / 100.0).coerceIn(0.0, 1.0).toFloat()

    Box(modifier = modifier) {
        content()
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sw = strokeWidth.toPx()
            val half = sw / 2f
            val w = size.width
            val h = size.height
            val cr = min(cornerRadius.toPx(), min(w, h) / 2f)
            val rect = Rect(half, half, w - half, h - half)
            val path = Path().apply {
                // Start at bottom-center, go counter-clockwise around card
                moveTo(w / 2f, h - half)
                lineTo(w - half - cr, h - half)
                arcTo(Rect(w - half - 2 * cr, h - half - 2 * cr, w - half, h - half), 90f, -90f, false)
                lineTo(w - half, half + cr)
                arcTo(Rect(w - half - 2 * cr, half, w - half, half + 2 * cr), 0f, -90f, false)
                lineTo(half + cr, half)
                arcTo(Rect(half, half, half + 2 * cr, half + 2 * cr), -90f, -90f, false)
                lineTo(half, h - half - cr)
                arcTo(Rect(half, h - half - 2 * cr, half + 2 * cr, h - half), 180f, -90f, false)
                lineTo(w / 2f, h - half)
                close()
            }
            // Faint track
            drawRoundRect(
                color = Color.White.copy(alpha = 0.08f),
                topLeft = rect.topLeft,
                size = rect.size,
                cornerRadius = CornerRadius(cr, cr),
                style = Stroke(width = sw)
            )
            // Cyan progress segment
            if (pct > 0f) {
                val pm = PathMeasure()
                pm.setPath(path, false)
                val seg = Path()
                pm.getSegment(0f, pm.length * pct, seg, true)
                drawPath(seg, color = colors.primary, style = Stroke(width = sw, cap = StrokeCap.Round))
            }
        }
    }
}

// ─── AnimeCard (Exact replica of AnimeCard.tsx) ──────────────────────
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AnimeCard(
    title: String,
    thumbnail: String?,
    modifier: Modifier = Modifier,
    score: Double? = null,
    popularity: Int? = null,
    episodeCount: Int? = null,
    episodeText: String? = null,
    timeLabel: String? = null,
    statusLabel: String? = null,
    formatLabel: String? = null,
    progressPercent: Double? = null,
    showRating: Boolean = true,
    showEpisode: Boolean = true,
    showPopularity: Boolean = false,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val colors = CerydraTheme.colors
    val shape = RoundedCornerShape(12.dp)

    val cardContent: @Composable BoxScope.() -> Unit = {
        if (!thumbnail.isNullOrBlank()) {
            AsyncImage(
                model = thumbnail,
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Movie,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        // Bottom dark gradient overlay matching AnimeCard.tsx
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.40f to Color.Transparent,
                        0.72f to colors.background.copy(alpha = 0.80f),
                        1.0f to colors.background
                    )
                )
        )

        // Top-left badges (format + popularity)
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.primary else Color.Black.copy(alpha = 0.55f))
                        .border(2.dp, if (isSelected) colors.primary else Color.White.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(14.dp))
                    }
                }
            } else {
                if (!formatLabel.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .background(Color.White, RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = formatLabel.uppercase(),
                            color = Color.Black,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (showPopularity && popularity != null) {
                    Row(
                        modifier = Modifier
                            .background(colors.surfaceContainer, RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = colors.primary, modifier = Modifier.size(10.dp))
                        Text(
                            text = "#$popularity",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Top-right badge (timeLabel OR score)
        if (!timeLabel.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .background(colors.surfaceContainer, RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(text = timeLabel, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        } else if (showRating && score != null && score > 0) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .background(colors.surfaceContainer, RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = colors.star, modifier = Modifier.size(11.dp))
                Text(
                    text = String.format("%.2f", score).removeSuffix("0").removeSuffix("."),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Bottom overlaid title + episode/status
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val epLabel = episodeText ?: episodeCount?.let { "$it Episode" }
            if (showEpisode && (!epLabel.isNullOrBlank() || !statusLabel.isNullOrBlank())) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!epLabel.isNullOrBlank()) {
                        Text(
                            text = epLabel,
                            color = colors.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                    if (!epLabel.isNullOrBlank() && !statusLabel.isNullOrBlank()) {
                        Text(text = "•", color = Color.White.copy(alpha = 0.25f), fontSize = 11.sp)
                    }
                    if (!statusLabel.isNullOrBlank()) {
                        Text(
                            text = statusLabel.uppercase(),
                            color = if (statusLabel.equals("Ongoing", true)) colors.success else colors.primary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    val clickableModifier = modifier
        .aspectRatio(2f / 3f)
        .clip(shape)
        .background(colors.background)
        .combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick
        )
        .then(if (isSelected) Modifier.border(2.dp, colors.primary, shape) else Modifier)

    if (progressPercent != null) {
        ProgressBorderBox(
            progressPercent = progressPercent,
            cornerRadius = 12.dp,
            strokeWidth = 3.dp,
            modifier = clickableModifier,
            content = cardContent
        )
    } else {
        Box(modifier = clickableModifier, content = cardContent)
    }
}

// ─── ChessSpinner (matches ChessSpinner.tsx) ─────────────────────────
@Composable
fun ChessSpinner(modifier: Modifier = Modifier) {
    val colors = CerydraTheme.colors
    val infinite = rememberInfiniteTransition(label = "chess_spin")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "angle"
    )
    Box(modifier = modifier.size(56.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            modifier = Modifier
                .size(52.dp)
                .rotate(angle),
            color = colors.primary,
            trackColor = colors.surfaceContainerHigh,
            strokeWidth = 3.dp
        )
        Text(text = "♛", fontSize = 24.sp, color = colors.primary)
    }
}

// ─── Skeleton Box ────────────────────────────────────────────────────
@Composable
fun SkeletonBox(modifier: Modifier = Modifier, cornerRadius: Dp = 12.dp) {
    val colors = CerydraTheme.colors
    val infinite = rememberInfiniteTransition(label = "skeleton")
    val alpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(850, easing = LinearEasing), RepeatMode.Reverse),
        label = "alpha"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(colors.surfaceContainerHigh.copy(alpha = alpha))
    )
}

// ─── AnimeInfoModal (matches AnimeInfoModal.tsx) ────────────────────
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AnimeInfoModal(
    anime: AnimeCardUi,
    titlePref: String,
    onDismiss: () -> Unit,
    onGoToAnime: (Int) -> Unit
) {
    val colors = CerydraTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val title = anime.displayTitle(titlePref)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
            ) {
                AsyncImage(
                    model = anime.poster ?: anime.banner,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                        .width(40.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.9f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.5f to Color.Transparent,
                                1.0f to colors.surface
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    anime.format?.let {
                        Box(
                            modifier = Modifier
                                .background(Color.White, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(it.uppercase(), color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    anime.genres.take(4).forEach { g ->
                        Box(
                            modifier = Modifier
                                .background(colors.primary, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(g.uppercase(), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Text(title, fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White, lineHeight = 28.sp)

                if (!anime.nativeTitle.isNullOrBlank() && anime.nativeTitle != title) {
                    Text(anime.nativeTitle, fontSize = 14.sp, color = Color.White.copy(alpha = 0.7f))
                }
                if (!anime.romajiTitle.isNullOrBlank() && anime.romajiTitle != title && anime.romajiTitle != anime.nativeTitle) {
                    Text(anime.romajiTitle, fontSize = 12.sp, color = colors.primary.copy(alpha = 0.85f), fontStyle = FontStyle.Italic)
                }

                val quickInfo = listOfNotNull(
                    anime.year?.toString(),
                    anime.episodes?.let { "$it Eps" },
                    anime.statusLabel()
                )
                if (quickInfo.isNotEmpty()) {
                    Text(quickInfo.joinToString("  |  "), fontSize = 13.sp, color = colors.onSurfaceVariant, fontWeight = FontWeight.Medium)
                }

                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outline.copy(alpha = 0.2f)))

                // Stats Bento Grid
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStatTile("SCORE", anime.score?.let { "★ ${String.format("%.1f", it)}" } ?: "-", colors.primary, Modifier.weight(1f))
                    MiniStatTile("POPULARITY", anime.popularity?.let { "#$it" } ?: "-", Color.White, Modifier.weight(1f))
                    MiniStatTile("SEASON", anime.season?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "-", Color.White, Modifier.weight(1f))
                }

                if (!anime.synopsis.isNullOrBlank()) {
                    Text("SYNOPSIS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White, letterSpacing = 0.8.sp)
                    Text(
                        text = anime.synopsis.replace("[Written by MAL Rewrite]", "").trim(),
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = colors.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = { onGoToAnime(anime.id) },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
                ) {
                    Text("Go to Anime", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun MiniStatTile(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    val colors = CerydraTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.25f))
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(10.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant, letterSpacing = 0.6.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Black, color = valueColor, maxLines = 1)
    }
}

// ─── Filter & Sort Dialog (matches FilterSortModal.tsx) ──────────────
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterSortDialog(
    currentSort: String,
    sortOptions: List<Pair<String, String>> = listOf(
        "POPULARITY" to "Popular",
        "SCORE" to "Rate",
        "TITLE_ENGLISH" to "Name"
    ),
    currentSeason: String? = null,
    currentYear: Int? = null,
    seasons: List<String>? = null,
    years: List<Int>? = null,
    onDismiss: () -> Unit,
    onApply: (season: String?, year: Int?, sort: String) -> Unit
) {
    val colors = CerydraTheme.colors
    var tempSort by remember { mutableStateOf(currentSort) }
    var tempSeason by remember { mutableStateOf(currentSeason) }
    var tempYear by remember { mutableStateOf(currentYear) }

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
                    .heightIn(max = 560.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surfaceContainerHigh)
                    .clickable(enabled = false) {}
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "SORT & FILTER",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f))
                    ) {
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
                    // Sort By
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("SORT BY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant, letterSpacing = 0.8.sp)
                        sortOptions.forEach { (baseKey, label) ->
                            val isActive = tempSort.startsWith(baseKey)
                            val isDefaultDesc = !baseKey.startsWith("TITLE")
                            val isDesc = if (isActive) tempSort.endsWith("_DESC") else isDefaultDesc

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isActive) colors.primary.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f))
                                    .then(
                                        if (isActive) Modifier.border(1.dp, colors.primary, RoundedCornerShape(12.dp))
                                        else Modifier
                                    )
                                    .clickable {
                                        tempSort = if (isActive) {
                                            if (isDesc) baseKey else "${baseKey}_DESC"
                                        } else {
                                            if (isDefaultDesc) "${baseKey}_DESC" else baseKey
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = label,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isActive) colors.primary else colors.onSurface
                                    )
                                    if (isActive) {
                                        Icon(
                                            imageVector = if (isDesc) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (isActive) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // Season
                    if (!seasons.isNullOrEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("SEASON", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant, letterSpacing = 0.8.sp)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                seasons.forEach { s ->
                                    val selected = tempSeason == s
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) colors.primary else colors.surfaceContainerHighest)
                                            .clickable { tempSeason = s }
                                            .padding(horizontal = 18.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            text = s,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) colors.onPrimary else colors.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Year
                    if (!years.isNullOrEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("YEAR", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant, letterSpacing = 0.8.sp)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                years.forEach { y ->
                                    val selected = tempYear == y
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) colors.primary else colors.surfaceContainerHighest)
                                            .clickable { tempYear = y }
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = y.toString(),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) colors.onPrimary else colors.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Footer CTA
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Button(
                        onClick = { onApply(tempSeason, tempYear, tempSort) },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
                    ) {
                        Text("APPLY FILTERS", fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 0.8.sp)
                    }
                }
            }
        }
    }
}

// ─── Episode Range Grid (matches EpisodeList.tsx & WatchContent.tsx) ─
@Composable
fun EpisodeRangeGrid(
    episodes: List<String>,
    currentEpisode: String? = null,
    episodeProgress: Map<String, Double> = emptyMap(),
    chunkSize: Int = 100,
    onSelectEpisode: (String) -> Unit
) {
    val colors = CerydraTheme.colors
    val sorted = remember(episodes) { episodes.sortedBy { it.toFloatOrNull() ?: 9999f } }
    val totalRanges = ((sorted.size + chunkSize - 1) / chunkSize).coerceAtLeast(1)
    var epRange by remember(currentEpisode, sorted.size) {
        val idx = if (currentEpisode != null) sorted.indexOf(currentEpisode) else -1
        mutableStateOf(if (idx >= 0) idx / chunkSize else 0)
    }
    var showDropdown by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }
    var highlighted by remember { mutableStateOf<String?>(null) }

    val rangeEps = remember(sorted, epRange, chunkSize) {
        val from = (epRange * chunkSize).coerceAtMost(sorted.size)
        val to = ((epRange + 1) * chunkSize).coerceAtMost(sorted.size)
        sorted.subList(from, to)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (totalRanges > 1) {
                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surfaceContainer)
                            .clickable { showDropdown = true }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val start = epRange * chunkSize + 1
                        val end = min((epRange + 1) * chunkSize, sorted.size)
                        Text("$start–$end", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.onBackground)
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(
                        expanded = showDropdown,
                        onDismissRequest = { showDropdown = false },
                        modifier = Modifier.background(colors.surfaceContainerHigh)
                    ) {
                        for (i in 0 until totalRanges) {
                            val start = i * chunkSize + 1
                            val end = min((i + 1) * chunkSize, sorted.size)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "$start–$end",
                                        fontWeight = FontWeight.Bold,
                                        color = if (epRange == i) colors.primary else colors.onSurfaceVariant
                                    )
                                },
                                onClick = {
                                    epRange = i
                                    showDropdown = false
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = { Text("Find episode...", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    val found = sorted.indexOf(searchText.trim())
                    if (found >= 0) {
                        epRange = found / chunkSize
                        highlighted = sorted[found]
                    }
                }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceContainer,
                    unfocusedContainerColor = colors.surfaceContainer,
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = colors.onBackground,
                    unfocusedTextColor = colors.onBackground
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            )
        }

        // 6-column square grid matching WatchContent.tsx / EpisodeList.tsx
        val rows = remember(rangeEps) { rangeEps.chunked(6) }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowItems.forEach { ep ->
                        val isCurrent = ep == currentEpisode
                        val isHighlighted = ep == highlighted
                        val prog = episodeProgress[ep]
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isCurrent) colors.primary else colors.surfaceContainer)
                                .then(
                                    when {
                                        isHighlighted -> Modifier.border(2.dp, colors.primary, RoundedCornerShape(8.dp))
                                        prog != null && prog >= 95.0 -> Modifier.border(2.dp, colors.success.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                        prog != null && prog > 0.0 -> Modifier.border(2.dp, colors.primary.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                        else -> Modifier
                                    }
                                )
                                .clickable { onSelectEpisode(ep) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ep,
                                fontSize = if (isCurrent) 13.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) colors.onPrimary else colors.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    repeat(6 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

// ─── Comment Section (matches CommentSection.tsx) ────────────────────
@Composable
fun CommentSection(
    comments: List<CommentDto>,
    loading: Boolean,
    user: UserDto?,
    episode: String? = null,
    onPostComment: (String, (String?) -> Unit) -> Unit,
    onDeleteComment: (String) -> Unit,
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CerydraTheme.colors
    var draft by remember { mutableStateOf("") }
    var posting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceContainerLow)
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Forum, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                Text("Discussion", fontSize = 16.sp, fontWeight = FontWeight.Black, color = colors.onSurface)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.primary.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("${comments.size}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.primary)
                }
            }
            if (!episode.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.primary.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("Episode $episode", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.primary)
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))

        if (user != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                AsyncImage(
                    model = user.avatarUrl(64) ?: "https://cdn.discordapp.com/embed/avatars/0.png",
                    contentDescription = user.username,
                    modifier = Modifier.size(36.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 500) draft = it },
                        placeholder = {
                            Text(
                                if (episode != null) "Write a comment about Episode $episode..." else "Share your thoughts about this anime...",
                                fontSize = 13.sp,
                                color = colors.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.background,
                            unfocusedContainerColor = colors.background,
                            focusedBorderColor = colors.primary.copy(alpha = 0.5f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.1f),
                            focusedTextColor = colors.onSurface,
                            unfocusedTextColor = colors.onSurface
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    errorMsg?.let { Text(it, color = colors.errorLight, fontSize = 11.sp) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${draft.length}/500 characters", fontSize = 10.sp, color = colors.onSurfaceVariant.copy(alpha = 0.5f))
                        Button(
                            onClick = {
                                if (draft.isBlank() || posting) return@Button
                                posting = true
                                errorMsg = null
                                onPostComment(draft.trim()) { err ->
                                    posting = false
                                    if (err != null) errorMsg = err else draft = ""
                                }
                            },
                            enabled = draft.isNotBlank() && !posting,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
                        ) {
                            Text(if (posting) "Posting..." else "Post Comment", fontSize = 12.sp, fontWeight = FontWeight.Black)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.background)
                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(30.dp))
                    Column {
                        Text("Join the conversation", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                        Text("Log in with Discord to comment", fontSize = 11.sp, color = colors.onSurfaceVariant)
                    }
                }
                Button(
                    onClick = onLoginClick,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
                ) {
                    Icon(Icons.Filled.Login, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Login", fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        if (loading) {
            repeat(3) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    SkeletonBox(Modifier.size(36.dp), cornerRadius = 18.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        SkeletonBox(Modifier.width(90.dp).height(12.dp), cornerRadius = 4.dp)
                        SkeletonBox(Modifier.fillMaxWidth(0.8f).height(12.dp), cornerRadius = 4.dp)
                    }
                }
            }
        } else if (comments.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = colors.onSurfaceVariant.copy(alpha = 0.35f), modifier = Modifier.size(40.dp))
                Text("No comments yet", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant.copy(alpha = 0.6f))
                Text("Be the first to start the discussion!", fontSize = 11.sp, color = colors.onSurfaceVariant.copy(alpha = 0.45f))
            }
        } else {
            comments.forEach { comment ->
                val avatarUrl = if (!comment.user.avatar.isNullOrBlank()) {
                    "https://cdn.discordapp.com/avatars/${comment.userId}/${comment.user.avatar}.png?size=64"
                } else {
                    val idx = (comment.userId.toLongOrNull() ?: 0L).mod(5)
                    "https://cdn.discordapp.com/embed/avatars/$idx.png"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = comment.user.username,
                        modifier = Modifier.size(34.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(comment.user.username, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                                Text(timeAgoMillis(comment.createdAt), fontSize = 10.sp, color = colors.onSurfaceVariant.copy(alpha = 0.6f))
                            }
                            if (user?.userId == comment.userId) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete comment",
                                    tint = colors.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onDeleteComment(comment.id) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(comment.content, fontSize = 12.sp, color = colors.onSurfaceVariant, lineHeight = 17.sp)
                    }
                }
            }
        }
    }
}
