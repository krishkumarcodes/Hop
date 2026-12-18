package com.showden.hop.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.PowerManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.showden.hop.browser.SecurityHardening
import com.showden.hop.data.db.DailyStatEntity
import com.showden.hop.data.db.HistoryEntity
import com.showden.hop.data.db.SpeedDialEntity
import com.showden.hop.data.prefs.BarPosition
import com.showden.hop.data.prefs.HeroStyle
import com.showden.hop.data.prefs.HopSettings
import com.showden.hop.data.prefs.RouteMode
import com.showden.hop.data.prefs.SpeedDialStyle
import com.showden.hop.data.prefs.StartGreetingMode
import com.showden.hop.domain.commands.BuiltInData
import com.showden.hop.domain.commands.CommandParser
import com.showden.hop.route.RouteState
import com.showden.hop.route.RouteStatus
import com.showden.hop.ui.BrowserTab
import com.showden.hop.ui.icons.HopIcon
import com.showden.hop.ui.icons.HopIcons
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StartPage(
    isPrivate: Boolean,
    isMultiProfileSupported: Boolean,
    settings: HopSettings,
    speedDials: List<SpeedDialEntity>,
    recentTabs: List<BrowserTab>,
    recentHistory: List<HistoryEntity> = emptyList(),
    todayStat: DailyStatEntity,
    recentDailyStats: List<DailyStatEntity> = emptyList(),
    panelOpen: Boolean = false,
    onFocusCommand: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSelectTab: (String) -> Unit,
    onSaveSpeedDialFull: (
        id: Long?,
        title: String,
        url: String,
        folder: String,
        iconType: String,
        iconValue: String,
        iconColorHex: String,
        bgColorHex: String,
        position: Int
    ) -> Unit,
    onReorderSpeedDials: (List<Long>) -> Unit,
    onDeleteSpeedDial: (Long) -> Unit,
    onUpdateBlockOrder: (String) -> Unit,
    onSaveUserName: (String, Boolean) -> Unit,
    onOpenStatsDetail: () -> Unit,
    routeState: RouteState = RouteState(),
    onOpenSecurity: () -> Unit = {},
    onOpenRoute: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalHopPalette.current
    val context = LocalContext.current
    val corner = RoundedCornerShape(palette.cornerRadius)

    var showDialSheet by remember { mutableStateOf(false) }
    var editingDial by remember { mutableStateOf<SpeedDialEntity?>(null) }
    var selectedFolder by remember { mutableStateOf("all") }
    var reorderMode by remember { mutableStateOf(false) }
    var showNameDialog by remember { mutableStateOf(false) }
    var nameDraft by remember(settings.userName) { mutableStateOf(settings.userName) }

    LaunchedEffect(panelOpen) {
        if (panelOpen) reorderMode = false
    }

    LaunchedEffect(settings.userNamePrompted, isPrivate) {
        if (!settings.userNamePrompted && !isPrivate) {
            showNameDialog = true
        }
    }

    val wallpaperBitmap: Bitmap? = remember(settings.wallpaperPath) {
        if (settings.wallpaperPath.isNotBlank() && File(settings.wallpaperPath).exists()) {
            BitmapFactory.decodeFile(settings.wallpaperPath)
        } else null
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE -> isResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val powerManager = remember {
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    }
    var heroTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(settings.heroStyle, isResumed, panelOpen) {
        if (settings.heroStyle == HeroStyle.OFF) return@LaunchedEffect
        while (true) {
            val powerSave = powerManager?.isPowerSaveMode == true
            if (isResumed && !panelOpen && !powerSave) {
                heroTick = (heroTick + 1) % 3600
            }
            delay(100L)
        }
    }

    var currentTimeMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTimeMs = System.currentTimeMillis()
            delay(20_000L)
        }
    }

    val orderedBlocks = remember(settings.startBlockOrder) {
        val raw = settings.startBlockOrder.split(",")
            .map { if (it.trim() == "wordmark") "hero" else it.trim() }
            .filter { it in setOf("hero", "command", "speeddial", "recent", "stats") }
            .distinct()
        if (raw.isEmpty()) listOf("hero", "command", "speeddial", "recent", "stats") else raw
    }

    val folders = remember(speedDials) {
        val f = speedDials.map { it.folder.ifBlank { "general" } }.distinct()
        if (f.size <= 1) emptyList() else listOf("all") + f
    }

    val visibleDials = remember(speedDials, selectedFolder) {
        if (selectedFolder == "all" || folders.isEmpty()) speedDials
        else speedDials.filter { it.folder.ifBlank { "general" } == selectedFolder }
    }

    val greetingLine = remember(settings.startGreeting, settings.userName, isPrivate, currentTimeMs) {
        val namePart = settings.userName.trim().takeIf { it.isNotEmpty() && !isPrivate }?.let { ", $it" } ?: ""
        when (settings.startGreeting) {
            StartGreetingMode.TIME -> {
                val h = Calendar.getInstance().apply { timeInMillis = currentTimeMs }.get(Calendar.HOUR_OF_DAY)
                val base = when {
                    h < 12 -> "good morning"
                    h < 18 -> "good afternoon"
                    else -> "good evening"
                }
                "$base$namePart"
            }
            StartGreetingMode.PROMPT -> if (isPrivate) "private session" else "ready to hop_$namePart"
            StartGreetingMode.MINIMAL -> if (isPrivate) "private ~/start" else "~/start"
            StartGreetingMode.NONE -> ""
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        if (wallpaperBitmap != null) {
            Image(
                bitmap = wallpaperBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background.copy(alpha = settings.wallpaperDim.coerceIn(0.15f, 0.9f)))
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.background.copy(alpha = 0.65f),
                                Color.Transparent,
                                palette.background.copy(alpha = 0.72f)
                            )
                        )
                    )
            )
        }

        val bottomBarReserve = if (settings.barPosition == BarPosition.BOTTOM && !settings.focusMode) 96.dp else 28.dp
        val topBarReserve = if (settings.barPosition == BarPosition.TOP && !settings.focusMode) 88.dp else 16.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item { Spacer(Modifier.height(topBarReserve)) }

            if (reorderMode) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .clip(corner)
                            .background(palette.surface.copy(alpha = 0.9f))
                            .border(1.dp, palette.accent, corner)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "editing start layout",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent
                        )
                        HopButton(
                            text = "done",
                            primary = true,
                            onClick = { reorderMode = false }
                        )
                    }
                }
            }

            orderedBlocks.forEachIndexed { blockIdx, blockKey ->
                when (blockKey) {
                    "hero" -> if (settings.startShowWordmark || reorderMode) {
                        item(key = "block_hero") {
                            Column(
                                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (reorderMode) {
                                    BlockReorderBar(
                                        label = "hero",
                                        canMoveUp = blockIdx > 0,
                                        canMoveDown = blockIdx < orderedBlocks.lastIndex,
                                        onMoveUp = { onUpdateBlockOrder(swapOrder(orderedBlocks, blockIdx, blockIdx - 1)) },
                                        onMoveDown = { onUpdateBlockOrder(swapOrder(orderedBlocks, blockIdx, blockIdx + 1)) }
                                    )
                                }
                                HeroBanner(
                                    style = settings.heroStyle,
                                    tick = heroTick,
                                    isPrivate = isPrivate,
                                    isMultiProfileSupported = isMultiProfileSupported,
                                    currentTimeMs = currentTimeMs,
                                    greetingLine = greetingLine,
                                    onTapGreeting = {
                                        nameDraft = settings.userName
                                        showNameDialog = true
                                    }
                                )
                            }
                        }
                    }

                    "command" -> {
                        item(key = "block_command") {
                            Column(
                                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (reorderMode) {
                                    BlockReorderBar(
                                        label = "command",
                                        canMoveUp = blockIdx > 0,
                                        canMoveDown = blockIdx < orderedBlocks.lastIndex,
                                        onMoveUp = { onUpdateBlockOrder(swapOrder(orderedBlocks, blockIdx, blockIdx - 1)) },
                                        onMoveDown = { onUpdateBlockOrder(swapOrder(orderedBlocks, blockIdx, blockIdx + 1)) }
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("start_command_trigger")
                                        .clip(corner)
                                        .background(palette.surface.copy(alpha = if (wallpaperBitmap != null) 0.88f else 1f))
                                        .border(1.dp, palette.divider, corner)
                                        .clickable(onClick = onFocusCommand)
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = ">",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        color = palette.accent
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = if (isPrivate) "private search or :command" else "search or :command",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.muted,
                                        modifier = Modifier.weight(1f)
                                    )
                                    HopIcon(
                                        imageVector = HopIcons.Terminal,
                                        contentDescription = "Command",
                                        tint = palette.muted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    "speeddial" -> if (settings.startShowSpeedDial || reorderMode) {
                        item(key = "block_speeddial") {
                            Column(
                                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (reorderMode) {
                                    BlockReorderBar(
                                        label = "speeddial",
                                        canMoveUp = blockIdx > 0,
                                        canMoveDown = blockIdx < orderedBlocks.lastIndex,
                                        onMoveUp = { onUpdateBlockOrder(swapOrder(orderedBlocks, blockIdx, blockIdx - 1)) },
                                        onMoveDown = { onUpdateBlockOrder(swapOrder(orderedBlocks, blockIdx, blockIdx + 1)) }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "speed dial",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.muted
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = if (reorderMode) "done" else "reorder",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (reorderMode) palette.accent else palette.muted,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(corner)
                                                .clickable { reorderMode = !reorderMode }
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                        Text(
                                            text = "+ add",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.accent,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("speed_dial_add_button")
                                                .clip(corner)
                                                .clickable {
                                                    editingDial = null
                                                    showDialSheet = true
                                                }
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                if (folders.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(folders) { folder ->
                                            HopChip(
                                                label = folder,
                                                selected = selectedFolder == folder,
                                                onClick = { selectedFolder = folder }
                                            )
                                        }
                                    }
                                }

                                if (visibleDials.isEmpty()) {
                                    Text(
                                        text = "no speed dials in this folder yet. tap + add to pin a site.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.muted
                                    )
                                } else {
                                    when (settings.speedDialStyle) {
                                        SpeedDialStyle.ICONS -> {
                                            val rows = visibleDials.chunked(4)
                                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                                rows.forEach { rowItems ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        rowItems.forEach { dial ->
                                                            val globalIdx = speedDials.indexOfFirst { it.id == dial.id }
                                                            Column(
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .clip(corner)
                                                                    .combinedClickable(
                                                                        onClick = {
                                                                            if (!reorderMode) onOpenUrl(dial.url)
                                                                        },
                                                                        onLongClick = {
                                                                            editingDial = dial
                                                                            showDialSheet = true
                                                                        }
                                                                    )
                                                                    .padding(vertical = 4.dp),
                                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                                            ) {
                                                                SpeedDialGlyph(dial = dial, size = 46.dp)
                                                                Text(
                                                                    text = dial.title.lowercase(),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = palette.onSurface,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    textAlign = TextAlign.Center
                                                                )
                                                                if (reorderMode && globalIdx >= 0) {
                                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                        if (globalIdx > 0) {
                                                                            Text(
                                                                                text = "<",
                                                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                                                                color = palette.accent,
                                                                                modifier = Modifier.clickable {
                                                                                    onReorderSpeedDials(swapIdOrder(speedDials, globalIdx, globalIdx - 1))
                                                                                }.padding(horizontal = 4.dp)
                                                                            )
                                                                        }
                                                                        if (globalIdx < speedDials.lastIndex) {
                                                                            Text(
                                                                                text = ">",
                                                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                                                                color = palette.accent,
                                                                                modifier = Modifier.clickable {
                                                                                    onReorderSpeedDials(swapIdOrder(speedDials, globalIdx, globalIdx + 1))
                                                                                }.padding(horizontal = 4.dp)
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        repeat(4 - rowItems.size) {
                                                            Spacer(Modifier.weight(1f))
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        SpeedDialStyle.LIST -> {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(corner)
                                                    .background(palette.surface.copy(alpha = if (wallpaperBitmap != null) 0.85f else 1f))
                                                    .border(1.dp, palette.divider, corner)
                                            ) {
                                                visibleDials.forEachIndexed { idx, dial ->
                                                    val globalIdx = speedDials.indexOfFirst { it.id == dial.id }
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .combinedClickable(
                                                                onClick = { if (!reorderMode) onOpenUrl(dial.url) },
                                                                onLongClick = {
                                                                    editingDial = dial
                                                                    showDialSheet = true
                                                                }
                                                            )
                                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        SpeedDialGlyph(dial = dial, size = 32.dp)
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = dial.title,
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                color = palette.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = CommandParser.extractHost(dial.url).removePrefix("www."),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = palette.muted,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        if (reorderMode && globalIdx >= 0) {
                                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                                if (globalIdx > 0) {
                                                                    IconButton(
                                                                        onClick = { onReorderSpeedDials(swapIdOrder(speedDials, globalIdx, globalIdx - 1)) },
                                                                        modifier = Modifier.minimumInteractiveComponentSize().size(32.dp)
                                                                    ) {
                                                                        HopIcon(HopIcons.ChevronUp, contentDescription = "Move up", tint = palette.accent, modifier = Modifier.size(16.dp))
                                                                    }
                                                                }
                                                                if (globalIdx < speedDials.lastIndex) {
                                                                    IconButton(
                                                                        onClick = { onReorderSpeedDials(swapIdOrder(speedDials, globalIdx, globalIdx + 1)) },
                                                                        modifier = Modifier.minimumInteractiveComponentSize().size(32.dp)
                                                                    ) {
                                                                        HopIcon(HopIcons.ChevronDown, contentDescription = "Move down", tint = palette.accent, modifier = Modifier.size(16.dp))
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                    if (idx < visibleDials.lastIndex) HopDivider()
                                                }
                                            }
                                        }

                                        SpeedDialStyle.TILES -> {
                                            val rows = visibleDials.chunked(2)
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                rows.forEach { rowItems ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        rowItems.forEach { dial ->
                                                            val globalIdx = speedDials.indexOfFirst { it.id == dial.id }
                                                            Row(
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .clip(corner)
                                                                    .background(palette.surface.copy(alpha = if (wallpaperBitmap != null) 0.85f else 1f))
                                                                    .border(1.dp, palette.divider, corner)
                                                                    .combinedClickable(
                                                                        onClick = { if (!reorderMode) onOpenUrl(dial.url) },
                                                                        onLongClick = {
                                                                            editingDial = dial
                                                                            showDialSheet = true
                                                                        }
                                                                    )
                                                                    .padding(12.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                            ) {
                                                                SpeedDialGlyph(dial = dial, size = 36.dp)
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text(
                                                                        text = dial.title,
                                                                        style = MaterialTheme.typography.bodySmall,
                                                                        color = palette.onSurface,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                    Text(
                                                                        text = CommandParser.extractHost(dial.url).removePrefix("www."),
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = palette.muted,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                }
                                                                if (reorderMode && globalIdx >= 0 && globalIdx < speedDials.lastIndex) {
                                                                    Text(
                                                                        text = ">>",
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                                        color = palette.accent,
                                                                        modifier = Modifier.clickable {
                                                                            onReorderSpeedDials(swapIdOrder(speedDials, globalIdx, globalIdx + 1))
                                                                        }
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "recent" -> if (settings.startShowRecentTabs || reorderMode) {
                        val openPages = recentTabs.filter { !it.isPrivate && it.url != BuiltInData.START_URL }.take(6)
                        if (openPages.isNotEmpty() || reorderMode) {
                            item(key = "block_recent") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (reorderMode) {
                                        BlockReorderBar(
                                            label = "recent",
                                            canMoveUp = blockIdx > 0,
                                            canMoveDown = blockIdx < orderedBlocks.lastIndex,
                                            onMoveUp = { onUpdateBlockOrder(swapOrder(orderedBlocks, blockIdx, blockIdx - 1)) },
                                            onMoveDown = { onUpdateBlockOrder(swapOrder(orderedBlocks, blockIdx, blockIdx + 1)) }
                                        )
                                    }
                                    if (openPages.isNotEmpty()) {
                                        Text(
                                            text = "recent tabs",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.muted
                                        )
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(openPages, key = { it.id }) { tab ->
                                                Row(
                                                    modifier = Modifier
                                                        .clip(corner)
                                                        .background(palette.surface.copy(alpha = if (wallpaperBitmap != null) 0.86f else 1f))
                                                        .border(1.dp, palette.divider, corner)
                                                        .clickable { onSelectTab(tab.id) }
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    FaviconBadge(url = tab.url, title = tab.title, size = 18.dp)
                                                    Text(
                                                        text = tab.title.ifBlank { CommandParser.extractHost(tab.url) },
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = palette.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.widthIn(max = 140.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "stats" -> if (settings.startShowStats || reorderMode) {
                        item(key = "block_stats") {
                            Column(
                                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (reorderMode) {
                                    BlockReorderBar(
                                        label = "stats",
                                        canMoveUp = blockIdx > 0,
                                        canMoveDown = blockIdx < orderedBlocks.lastIndex,
                                        onMoveUp = { onUpdateBlockOrder(swapOrder(orderedBlocks, blockIdx, blockIdx - 1)) },
                                        onMoveDown = { onUpdateBlockOrder(swapOrder(orderedBlocks, blockIdx, blockIdx + 1)) }
                                    )
                                }
                                StartStatsCard(
                                    todayStat = todayStat,
                                    recentDailyStats = recentDailyStats,
                                    translucent = wallpaperBitmap != null,
                                    onClick = onOpenStatsDetail
                                )
                            }
                        }
                    }
                }
            }

            item(key = "block_security_posture") {
                SecurityPostureStartCard(
                    settings = settings,
                    routeState = routeState,
                    translucent = wallpaperBitmap != null,
                    onOpenSecurity = onOpenSecurity,
                    onOpenRoute = onOpenRoute,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
                )
            }

            item { Spacer(Modifier.height(bottomBarReserve)) }
        }
    }

    if (showDialSheet) {
        SpeedDialSheet(
            initial = editingDial,
            totalCount = speedDials.size,
            httpsFirst = settings.httpsFirst,
            openTabs = recentTabs,
            recentHistory = recentHistory,
            existingFolders = speedDials.map { it.folder.ifBlank { "general" } }.distinct(),
            onSave = { id, title, url, folder, iconType, iconValue, iconColorHex, bgColorHex, position ->
                onSaveSpeedDialFull(id, title, url, folder, iconType, iconValue, iconColorHex, bgColorHex, position)
                showDialSheet = false
                editingDial = null
            },
            onDelete = editingDial?.let { dial ->
                { id ->
                    onDeleteSpeedDial(id)
                    showDialSheet = false
                    editingDial = null
                }
            },
            onDismiss = {
                showDialSheet = false
                editingDial = null
            }
        )
    }

    if (showNameDialog) {
        HopDialog(
            onDismiss = {
                onSaveUserName(settings.userName, true)
                showNameDialog = false
            },
            title = "what should hop_ call you?",
            subtitle = "stored only on this device for your start page greeting.",
            buttons = {
                HopButton(
                    text = "skip",
                    onClick = {
                        onSaveUserName("", true)
                        showNameDialog = false
                    }
                )
                Spacer(Modifier.width(8.dp))
                HopButton(
                    text = "save",
                    primary = true,
                    onClick = {
                        onSaveUserName(nameDraft, true)
                        showNameDialog = false
                    }
                )
            }
        ) {
            HopTextField(
                value = nameDraft,
                onValueChange = { nameDraft = it },
                placeholder = "optional name",
                label = "display name"
            )
        }
    }
}

@Composable
private fun HeroBanner(
    style: HeroStyle,
    tick: Int,
    isPrivate: Boolean,
    isMultiProfileSupported: Boolean,
    currentTimeMs: Long,
    greetingLine: String,
    onTapGreeting: () -> Unit
) {
    val palette = LocalHopPalette.current
    val corner = RoundedCornerShape(palette.cornerRadius)
    val timeStr = remember(currentTimeMs) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(currentTimeMs)) }
    val dateStr = remember(currentTimeMs) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(currentTimeMs)).lowercase() }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (style != HeroStyle.OFF) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(corner)
                    .background(palette.surface)
                    .border(1.dp, palette.divider, corner)
            ) {
                HeroMotionCanvas(
                    style = style,
                    tick = tick,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    palette.background.copy(alpha = 0.25f),
                                    Color.Transparent,
                                    palette.background.copy(alpha = 0.82f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HopLogoMark(size = 24.dp)
                        Text(
                            text = "hop_",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = palette.onBackground
                        )
                        Text(
                            text = if (isPrivate) "private" else "~/start",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (isPrivate) palette.accent else palette.muted
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = timeStr,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = palette.onBackground
                        )
                        Text(
                            text = dateStr,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = palette.muted
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HopLogoMark(size = 24.dp)
                    Text(
                        text = "hop_",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = palette.onBackground
                    )
                    if (isPrivate) {
                        Text(
                            text = "private",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = palette.accent
                        )
                    }
                }
                Text(
                    text = "$timeStr · $dateStr",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = palette.muted
                )
            }
        }

        if (greetingLine.isNotEmpty()) {
            Text(
                text = greetingLine,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(corner)
                    .clickable(enabled = !isPrivate, onClick = onTapGreeting)
                    .padding(vertical = 2.dp)
            )
        }

        if (isPrivate) {
            Text(
                text = if (isMultiProfileSupported) {
                    "isolated private profile — history, cookies, and storage wipe on close."
                } else {
                    "private tab — history suppressed & WebView cleared on close."
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted
            )
        }
    }
}

@Composable
private fun HeroMotionCanvas(
    style: HeroStyle,
    tick: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalHopPalette.current
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val t = tick * 0.08f
        when (style) {
            HeroStyle.SUNSET -> {
                val horizonY = h * 0.64f
                val sunCenter = Offset(w * 0.72f, horizonY - h * 0.14f + sin(t) * 4f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accent.copy(alpha = 0.55f), palette.accent.copy(alpha = 0.06f), Color.Transparent),
                        center = sunCenter,
                        radius = h * 0.48f
                    ),
                    center = sunCenter,
                    radius = h * 0.48f
                )
                drawCircle(
                    color = palette.accent.copy(alpha = 0.78f),
                    center = sunCenter,
                    radius = h * 0.17f
                )
                for (i in 0..7) {
                    val y = horizonY + i * ((h - horizonY) / 7f)
                    val alpha = (0.45f - i * 0.05f).coerceAtLeast(0.1f)
                    drawLine(
                        color = palette.accent.copy(alpha = alpha),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.2f
                    )
                }
                for (col in 0..8) {
                    val xTop = w * 0.5f + (col - 4) * (w * 0.08f)
                    val xBot = w * 0.5f + (col - 4) * (w * 0.22f)
                    drawLine(
                        color = palette.divider.copy(alpha = 0.5f),
                        start = Offset(xTop, horizonY),
                        end = Offset(xBot, h),
                        strokeWidth = 1f
                    )
                }
            }

            HeroStyle.STARFIELD -> {
                for (i in 0..42) {
                    val rx = ((i * 73 + 19) % 100) / 100f
                    val ry = ((i * 41 + 7) % 100) / 100f
                    val pulse = 0.28f + 0.65f * ((sin(t * 1.4f + i) + 1f) * 0.5f)
                    val col = if (i % 7 == 0) palette.accent else palette.onSurface
                    drawCircle(
                        color = col.copy(alpha = pulse),
                        radius = if (i % 5 == 0) 2.6f else 1.5f,
                        center = Offset(rx * w, ry * h)
                    )
                }
            }

            HeroStyle.RAIN -> {
                for (i in 0..34) {
                    val x = ((i * 37) % 100) / 100f * w
                    val speed = 1.2f + (i % 4) * 0.4f
                    val y = (((i * 29 + tick * speed * 5f) % h.toInt().coerceAtLeast(100)))
                    val len = 14f + (i % 3) * 10f
                    drawLine(
                        color = (if (i % 6 == 0) palette.accent else palette.muted).copy(alpha = 0.45f),
                        start = Offset(x, y),
                        end = Offset(x - 3f, y + len),
                        strokeWidth = 1.5f
                    )
                }
            }

            HeroStyle.MOUNTAINS -> {
                for (layer in 0..2) {
                    val path = Path()
                    val baseY = h * (0.48f + layer * 0.14f)
                    path.moveTo(0f, h)
                    path.lineTo(0f, baseY)
                    val steps = 20
                    for (s in 0..steps) {
                        val px = w * (s.toFloat() / steps)
                        val wave = sin(s * 0.7f + layer * 1.6f + t * 0.35f) * (16f - layer * 3f)
                        val py = baseY + wave
                        path.lineTo(px, py)
                    }
                    path.lineTo(w, h)
                    path.close()
                    drawPath(
                        path = path,
                        color = if (layer == 2) palette.accent.copy(alpha = 0.16f) else palette.surfaceElevated.copy(alpha = 0.6f)
                    )
                    drawPath(
                        path = path,
                        color = if (layer == 2) palette.accent.copy(alpha = 0.6f) else palette.divider,
                        style = Stroke(width = 1.4f)
                    )
                }
            }

            HeroStyle.ORBIT -> {
                val center = Offset(w * 0.72f, h * 0.52f)
                val radii = listOf(28f, 52f, 78f)
                radii.forEachIndexed { idx, r ->
                    drawCircle(
                        color = palette.divider.copy(alpha = 0.55f),
                        radius = r,
                        center = center,
                        style = Stroke(width = 1.1f)
                    )
                    val angle = t * (0.9f - idx * 0.2f) + idx * 2.1f
                    val ox = center.x + cos(angle) * r
                    val oy = center.y + sin(angle) * r
                    drawCircle(
                        color = if (idx == 1) palette.accent else palette.onSurface.copy(alpha = 0.75f),
                        radius = if (idx == 1) 5f else 3.5f,
                        center = Offset(ox, oy)
                    )
                }
                drawCircle(color = palette.accent.copy(alpha = 0.85f), radius = 8f, center = center)
            }

            HeroStyle.OFF -> Unit
        }
    }
}

@Composable
private fun StartStatsCard(
    todayStat: DailyStatEntity,
    recentDailyStats: List<DailyStatEntity>,
    translucent: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalHopPalette.current
    val corner = RoundedCornerShape(palette.cornerRadius)
    val chartBars = remember(recentDailyStats, todayStat) {
        val list = if (recentDailyStats.isEmpty()) listOf(todayStat) else recentDailyStats.take(7).reversed()
        val maxVal = list.maxOfOrNull { it.trackersBlocked }?.coerceAtLeast(1L) ?: 1L
        list.map { it.dateKey.takeLast(2) to (it.trackersBlocked.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("start_stats_card")
            .clip(corner)
            .background(palette.surface.copy(alpha = if (translucent) 0.86f else 1f))
            .border(1.dp, palette.divider, corner)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "stats.today",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = palette.accent
            )
            Text(
                text = "${todayStat.trackersBlocked} blocked",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = palette.onBackground
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            chartBars.forEachIndexed { idx, (_, fraction) ->
                val animatedFraction by animateFloatAsState(
                    targetValue = fraction,
                    animationSpec = tween(palette.animDurationMs),
                    label = "stat_bar_$idx"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((30f * animatedFraction).dp.coerceAtLeast(3.dp))
                        .clip(RoundedCornerShape(1.dp))
                        .background(if (idx == chartBars.lastIndex) palette.accent else palette.accent.copy(alpha = 0.4f))
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "pages ${todayStat.pagesLoaded}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = palette.muted
            )
            Text(
                text = "active ${formatActiveDuration(todayStat.activeSeconds)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = palette.muted
            )
            Text(
                text = "saved (est.) ${formatByteSize(todayStat.dataSavedBytesEstimate)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = palette.muted
            )
        }
    }
}

@Composable
private fun BlockReorderBar(
    label: String,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val palette = LocalHopPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.accent
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (canMoveUp) {
                Text(
                    text = "up",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onSurface,
                    modifier = Modifier.clickable(onClick = onMoveUp).padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            if (canMoveDown) {
                Text(
                    text = "down",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onSurface,
                    modifier = Modifier.clickable(onClick = onMoveDown).padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun SecurityPostureStartCard(
    settings: HopSettings,
    routeState: RouteState,
    translucent: Boolean,
    onOpenSecurity: () -> Unit,
    onOpenRoute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHopPalette.current
    val corner = RoundedCornerShape(palette.cornerRadius)
    val posture = remember(settings, routeState) {
        SecurityHardening.computeSecurityPosture(settings, routeState)
    }
    val scoreColor = when {
        posture.score >= 85 -> palette.accent
        posture.score >= 60 -> palette.warning
        else -> palette.danger
    }
    val routeColor = when (routeState.status) {
        RouteStatus.CONNECTED -> palette.accent
        RouteStatus.CONNECTING -> palette.warning
        RouteStatus.FAILED -> palette.danger
        RouteStatus.DIRECT -> palette.muted
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(corner)
            .background(palette.surface.copy(alpha = if (translucent) 0.86f else 1f))
            .border(1.dp, palette.divider, corner)
            .clickable(onClick = onOpenSecurity)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("start_security_posture_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HopIcon(
            imageVector = HopIcons.Shield,
            contentDescription = "Security posture",
            tint = scoreColor,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "aegis // ${posture.gradeLabel.lowercase()}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = palette.onBackground
                )
                Text(
                    text = "${posture.score}/100",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = scoreColor
                )
            }
            Text(
                text = "tls · ${if (settings.blockMixedContent) "mixed-blocked" else "mixed-open"} · ${if (settings.globalPrivacyControl) "gpc" else "no-gpc"} · ${if (settings.blockWebRtcLeaks) "webrtc-off" else "webrtc-on"}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(corner)
                .background(routeColor.copy(alpha = 0.14f))
                .border(1.dp, routeColor.copy(alpha = 0.55f), corner)
                .clickable(onClick = onOpenRoute)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (routeState.mode == RouteMode.DIRECT) "direct" else routeState.mode.label,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = routeColor
            )
        }
    }
}

private fun swapOrder(items: List<String>, from: Int, to: Int): String {
    if (from !in items.indices || to !in items.indices) return items.joinToString(",")
    val m = items.toMutableList()
    val tmp = m[from]
    m[from] = m[to]
    m[to] = tmp
    return m.joinToString(",")
}

private fun swapIdOrder(dials: List<SpeedDialEntity>, from: Int, to: Int): List<Long> {
    if (from !in dials.indices || to !in dials.indices) return dials.map { it.id }
    val ids = dials.map { it.id }.toMutableList()
    val tmp = ids[from]
    ids[from] = ids[to]
    ids[to] = tmp
    return ids
}
