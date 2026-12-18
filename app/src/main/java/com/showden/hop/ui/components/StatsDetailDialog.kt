package com.showden.hop.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.showden.hop.data.db.BlockedDomainEntity
import com.showden.hop.data.db.DailyStatEntity
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette

private enum class StatsRange(val label: String, val days: Int) {
    DAY("day", 1),
    WEEK("week", 7),
    MONTH("month", 30)
}

@Composable
fun StatsDetailScreen(
    todayStat: DailyStatEntity,
    allDailyStats: List<DailyStatEntity>,
    topBlockedDomains: List<BlockedDomainEntity>,
    totalBlockedLifetime: Long,
    totalDataSavedLifetime: Long,
    onResetStats: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    val corner = RoundedCornerShape(palette.cornerRadius)
    var selectedRange by remember { mutableStateOf(StatsRange.WEEK) }
    var confirmReset by remember { mutableStateOf(false) }

    BackHandler { onDismiss() }

    val rangeStats = remember(allDailyStats, todayStat, selectedRange) {
        val base = if (allDailyStats.isEmpty()) listOf(todayStat) else allDailyStats
        base.take(selectedRange.days).reversed()
    }
    val rangeBlocked = rangeStats.sumOf { it.trackersBlocked }
    val rangePages = rangeStats.sumOf { it.pagesLoaded }
    val rangeActive = rangeStats.sumOf { it.activeSeconds }
    val rangeSaved = rangeStats.sumOf { it.dataSavedBytesEstimate }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        HopTopBar(
            title = "stats.today",
            onBackOrClose = onDismiss,
            actions = {
                Text(
                    text = "reset",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.danger,
                    modifier = Modifier
                        .clip(corner)
                        .clickable { confirmReset = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatsRange.entries.forEach { r ->
                        HopChip(
                            label = r.label,
                            selected = selectedRange == r,
                            onClick = { selectedRange = r }
                        )
                    }
                }
            }

            item {
                val maxVal = rangeStats.maxOfOrNull { it.trackersBlocked }?.coerceAtLeast(1L) ?: 1L
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(corner)
                        .background(palette.surface)
                        .border(1.dp, palette.divider, corner)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedRange.label} blocked",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.muted
                        )
                        Text(
                            text = rangeBlocked.toString(),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = palette.accent
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(86.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        rangeStats.forEachIndexed { idx, day ->
                            val frac = (day.trackersBlocked.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                            val animFrac by animateFloatAsState(
                                targetValue = frac,
                                animationSpec = tween(palette.animDurationMs),
                                label = "detail_bar_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height((78f * animFrac).dp.coerceAtLeast(4.dp))
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(if (idx == rangeStats.lastIndex) palette.accent else palette.accent.copy(alpha = 0.45f))
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatMiniMetric("pages", rangePages.toString())
                        StatMiniMetric("active", formatActiveDuration(rangeActive))
                        StatMiniMetric("saved (est.)", formatByteSize(rangeSaved))
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(corner)
                        .background(palette.surface)
                        .border(1.dp, palette.divider, corner)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "lifetime totals",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatMiniMetric("trackers blocked", totalBlockedLifetime.toString())
                        StatMiniMetric("data saved (est.)", formatByteSize(totalDataSavedLifetime))
                    }
                }
            }

            item {
                Text(
                    text = "top blocked domains",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (topBlockedDomains.isEmpty()) {
                item {
                    Text(
                        text = "no blocked tracker domains recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                }
            } else {
                val topMax = topBlockedDomains.maxOf { it.count }.coerceAtLeast(1L)
                items(topBlockedDomains, key = { it.domain }) { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(corner)
                            .background(palette.surface)
                            .border(1.dp, palette.divider, corner)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.domain,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = palette.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = item.count.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = palette.accent
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(palette.divider)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((item.count.toFloat() / topMax.toFloat()).coerceIn(0.05f, 1f))
                                    .height(3.dp)
                                    .background(palette.accent)
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    if (confirmReset) {
        HopDialog(
            onDismiss = { confirmReset = false },
            title = "reset browser stats?",
            subtitle = "clears daily history charts and top blocked domain counters.",
            buttons = {
                HopButton(text = "cancel", onClick = { confirmReset = false })
                Spacer(Modifier.width(8.dp))
                HopButton(
                    text = "reset",
                    primary = true,
                    danger = true,
                    onClick = {
                        confirmReset = false
                        onResetStats()
                    }
                )
            }
        ) {
            Text(
                text = "your bookmarks, open tabs, and filter rules stay untouched.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted
            )
        }
    }
}

@Composable
private fun StatMiniMetric(label: String, value: String) {
    val palette = LocalHopPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.muted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = palette.onBackground
        )
    }
}

fun formatActiveDuration(totalSeconds: Long): String {
    if (totalSeconds < 60) return "${totalSeconds}s"
    val mins = totalSeconds / 60
    val hrs = mins / 60
    val remMins = mins % 60
    return if (hrs > 0) "${hrs}h ${remMins}m" else "${mins}m"
}
