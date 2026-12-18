package com.mugenwatch.app.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mugenwatch.app.data.model.ScheduleEntryDto
import com.mugenwatch.app.ui.MugenWatchViewModel
import com.mugenwatch.app.ui.components.SkeletonBox
import com.mugenwatch.app.ui.components.formatNumber
import com.mugenwatch.app.ui.theme.CerydraTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val DAY_ORDER = listOf("sunday", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday")
private val DAY_LABELS = mapOf(
    "sunday" to "Sun", "monday" to "Mon", "tuesday" to "Tue",
    "wednesday" to "Wed", "thursday" to "Thu", "friday" to "Fri", "saturday" to "Sat"
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ScheduleScreen(
    vm: MugenWatchViewModel,
    onBack: () -> Unit,
    onOpenDetail: (Int) -> Unit
) {
    val colors = CerydraTheme.colors
    val state by vm.schedule.collectAsState()
    val scope = rememberCoroutineScope()
    var showSearch by remember { mutableStateOf(false) }

    val initialPage = remember { DAY_ORDER.indexOf(state.activeDay).coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { DAY_ORDER.size })

    LaunchedEffect(pagerState.currentPage) {
        val day = DAY_ORDER[pagerState.currentPage]
        if (day != state.activeDay) vm.setScheduleDay(day)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Header matching ScheduleClient.tsx
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (showSearch) {
                    showSearch = false
                    vm.setScheduleSearch("")
                } else {
                    onBack()
                }
            }) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = colors.onSurface)
            }
            if (showSearch) {
                TextField(
                    value = state.searchQuery,
                    onValueChange = { vm.setScheduleSearch(it) },
                    placeholder = { Text("Search schedule...", color = Color.White.copy(alpha = 0.5f)) },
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
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { vm.setScheduleSearch("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear", tint = colors.onSurfaceVariant)
                    }
                }
            } else {
                Text(
                    "SCHEDULE",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showSearch = true }) {
                    Icon(Icons.Filled.Search, contentDescription = "Search Schedule", tint = colors.onSurface)
                }
            }
        }

        // Day selector with circular active date number + today dot
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.background)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val now = Calendar.getInstance()
            val todayJsIdx = now.get(Calendar.DAY_OF_WEEK) - 1 // Sunday=0
            DAY_ORDER.forEachIndexed { idx, day ->
                val isActive = pagerState.currentPage == idx
                val isToday = day == state.today
                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, idx - todayJsIdx) }
                val dateNum = cal.get(Calendar.DAY_OF_MONTH)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = DAY_LABELS[day] ?: day.take(3),
                        fontSize = 11.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        color = if (isActive) colors.primary else colors.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(if (isActive) colors.primary else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = dateNum.toString(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isActive) colors.onPrimary else colors.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (isToday) colors.primary else Color.Transparent)
                    )
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))

        // Swipeable day panels
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            val day = DAY_ORDER[page]
            val entriesRaw = state.map[day]
            val isLoading = entriesRaw == null || day in state.loadingDays
            val q = state.searchQuery.trim()
            val entries = (entriesRaw ?: emptyList()).filter {
                q.isBlank() || it.title.contains(q, ignoreCase = true)
            }

            when {
                isLoading && entriesRaw == null -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(8) {
                            SkeletonBox(Modifier.fillMaxWidth().height(92.dp), cornerRadius = 10.dp)
                        }
                    }
                }
                entries.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (q.isNotBlank()) "No schedule found for this search." else "No schedule for this day.",
                            color = colors.onSurfaceVariant,
                            fontSize = 14.sp
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(entries, key = { "${day}_${it.animeId}_${it.episode}" }) { entry ->
                            ScheduleTicketCard(
                                entry = entry,
                                onClick = {
                                    val intId = entry.animeId.toIntOrNull()
                                    if (intId != null && intId > 0) onOpenDetail(intId)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// Ticket-style card matching ScheduleCard.tsx!
@Composable
private fun ScheduleTicketCard(
    entry: ScheduleEntryDto,
    onClick: () -> Unit
) {
    val colors = CerydraTheme.colors
    val statusColor = when (entry.status) {
        "aired" -> colors.success
        "delayed" -> colors.errorLight
        else -> colors.onSurfaceVariant
    }
    val statusLabel = when (entry.status) {
        "aired" -> "Already Aired"
        "delayed" -> "Delayed / On Break / Ended"
        else -> "Waiting for Update"
    }
    val timeText = remember(entry.airingTimestamp, entry.airTimeJst) {
        entry.airingTimestamp?.let { ts ->
            SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(ts * 1000L))
        } ?: entry.airTimeJst ?: "--:--"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(98.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceContainer)
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        // Right-shifted banner background
        val img = entry.bannerUrl ?: entry.coverUrl
        if (!img.isNullOrBlank()) {
            AsyncImage(
                model = img,
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.76f)
                    .fillMaxHeight()
                    .alpha(0.32f),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to colors.surfaceContainer,
                            0.28f to colors.surfaceContainer.copy(alpha = 0.92f),
                            1.0f to Color.Transparent
                        )
                    )
            )
        }

        // Left status edge bar
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(5.dp)
                .fillMaxHeight()
                .background(statusColor)
        )

        // Perforated vertical divider (ticket stub!)
        Canvas(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 84.dp)
                .width(2.dp)
                .fillMaxHeight()
                .padding(vertical = 10.dp)
        ) {
            var y = 0f
            while (y < size.height) {
                drawCircle(Color.White.copy(alpha = 0.25f), radius = 1.5.dp.toPx(), center = Offset(size.width / 2f, y))
                y += 6.dp.toPx()
            }
        }

        // Content row
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Time Stub
            Box(
                modifier = Modifier.width(68.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = timeText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(18.dp))

            // Info Body
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = entry.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    entry.episode?.let { ep ->
                        Text("Episode $ep", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.9f))
                    }
                    entry.watchers?.let { w ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Filled.Visibility, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(12.dp))
                            Text(formatNumber(w), fontSize = 11.sp, color = colors.onSurfaceVariant)
                        }
                    }
                    entry.score?.let { s ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = colors.star, modifier = Modifier.size(12.dp))
                            Text(String.format("%.2f", s), fontSize = 11.sp, color = colors.onSurfaceVariant)
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(statusColor))
                    Text(statusLabel, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = statusColor)
                }
            }
        }
    }
}
