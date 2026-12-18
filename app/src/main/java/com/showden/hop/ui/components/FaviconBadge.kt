package com.showden.hop.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.showden.hop.HopApplication
import com.showden.hop.data.db.SpeedDialEntity
import com.showden.hop.domain.commands.CommandParser
import com.showden.hop.ui.icons.HopIcon
import com.showden.hop.ui.icons.HopIcons
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette
import com.showden.hop.ui.theme.contrastForeground
import com.showden.hop.ui.theme.parseHexColorOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URI

object FaviconLoader {
    private val memoryCache = LruCache<String, Bitmap>(120)

    suspend fun load(context: Context, hostOrUrl: String): Bitmap? {
        val host = extractCleanHost(hostOrUrl)
        if (host.isBlank()) return null

        memoryCache.get(host)?.let { return it }

        return withContext(Dispatchers.IO) {
            val cacheDir = File(context.cacheDir, "favicons").apply { mkdirs() }
            val safeName = host.replace(Regex("[^a-zA-Z0-9._-]"), "_") + ".png"
            val diskFile = File(cacheDir, safeName)
            if (diskFile.exists() && diskFile.length() > 32L) {
                runCatching { BitmapFactory.decodeFile(diskFile.absolutePath) }.getOrNull()?.let { bmp ->
                    memoryCache.put(host, bmp)
                    return@withContext bmp
                }
            }

            val client = (context.applicationContext as? HopApplication)?.httpClient ?: return@withContext null
            val candidates = listOf(
                "https://$host/favicon.ico",
                "https://www.google.com/s2/favicons?domain=$host&sz=64"
            )
            for (url in candidates) {
                val decoded = runCatching {
                    val req = Request.Builder().url(url).build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@use null
                        val bytes = resp.body?.bytes() ?: return@use null
                        if (bytes.size < 32 || bytes.size > 512_000) return@use null
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    }
                }.getOrNull()
                if (decoded != null) {
                    memoryCache.put(host, decoded)
                    runCatching {
                        FileOutputStream(diskFile).use { out ->
                            decoded.compress(Bitmap.CompressFormat.PNG, 90, out)
                        }
                    }
                    return@withContext decoded
                }
            }
            null
        }
    }

    fun extractCleanHost(urlOrHost: String): String {
        val trimmed = urlOrHost.trim()
        if (trimmed.isBlank() || trimmed.startsWith("hop://")) return ""
        val withScheme = if (trimmed.contains("://")) trimmed else "https://$trimmed"
        return runCatching { URI(withScheme).host.orEmpty().lowercase().removePrefix("www.") }
            .getOrDefault("")
    }
}

sealed class SpeedDialUrlValidation {
    data class Valid(val normalizedUrl: String, val host: String) : SpeedDialUrlValidation()
    data class Invalid(val message: String) : SpeedDialUrlValidation()
}

fun validateSpeedDialUrl(raw: String, httpsFirst: Boolean): SpeedDialUrlValidation {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) {
        return SpeedDialUrlValidation.Invalid("enter a website url, e.g. wikipedia.org")
    }
    if (trimmed.contains(" ")) {
        return SpeedDialUrlValidation.Invalid("url cannot contain spaces")
    }
    val lower = trimmed.lowercase()
    if (lower.startsWith("javascript:") || lower.startsWith("data:") || lower.startsWith("file:")) {
        return SpeedDialUrlValidation.Invalid("unsupported scheme — use https:// or a domain name")
    }
    val candidate = when {
        lower.startsWith("http://") || lower.startsWith("https://") -> trimmed
        httpsFirst -> "https://$trimmed"
        else -> "http://$trimmed"
    }
    val uri = runCatching { URI(candidate) }.getOrNull()
        ?: return SpeedDialUrlValidation.Invalid("invalid url format")
    val host = uri.host?.lowercase().orEmpty()
    val validHost = host == "localhost" ||
        (host.contains(".") && !host.startsWith(".") && !host.endsWith(".") && host.length >= 3) ||
        host.matches(Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+$"))
    if (!validHost) {
        return SpeedDialUrlValidation.Invalid("enter a valid domain like github.com")
    }
    return SpeedDialUrlValidation.Valid(normalizedUrl = candidate, host = host.removePrefix("www."))
}

@Composable
fun FaviconBadge(
    url: String,
    title: String,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    val palette = LocalHopPalette.current
    val context = LocalContext.current
    val host = remember(url) { FaviconLoader.extractCleanHost(url) }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, host) {
        value = if (host.isBlank()) null else FaviconLoader.load(context, host)?.asImageBitmap()
    }
    val badgeChar = (host.firstOrNull() ?: title.firstOrNull() ?: '~').uppercaseChar()

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(palette.cornerRadius))
            .background(palette.surfaceElevated),
        contentAlignment = Alignment.Center
    ) {
        if (url == "hop://start") {
            HopLogoMark(size = size * 0.72f)
        } else if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = badgeChar.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = palette.accent
            )
        }
    }
}

val speedDialIconCatalog: List<Pair<String, ImageVector>> = listOf(
    "terminal" to HopIcons.Terminal,
    "globe" to HopIcons.Globe,
    "search" to HopIcons.Search,
    "bookmark" to HopIcons.Bookmark,
    "code" to HopIcons.Code,
    "book" to HopIcons.BookOpen,
    "shield" to HopIcons.Shield,
    "folder" to HopIcons.Folder,
    "download" to HopIcons.Download,
    "clock" to HopIcons.Clock,
    "monitor" to HopIcons.Monitor,
    "moon" to HopIcons.Moon,
    "git" to HopIcons.GitBranch,
    "layers" to HopIcons.Layers,
    "sliders" to HopIcons.Sliders,
    "camera" to HopIcons.Camera,
    "volume" to HopIcons.Volume,
    "pin" to HopIcons.Pin,
    "qr" to HopIcons.QrCode,
    "share" to HopIcons.Share,
    "file" to HopIcons.FileText,
    "split" to HopIcons.Split,
    "focus" to HopIcons.FocusTarget,
    "info" to HopIcons.Info
)

val speedDialEmojiCatalog: List<String> = listOf(
    "⚡", "🦊", "🛰", "📡", "📚", "🔍", "🧭", "🛠", "☕", "🗞", "🎵", "🎬", "📷", "🧪", "🔐", "🗺", "📦", "📝"
)

@Composable
fun SpeedDialGlyph(
    dial: SpeedDialEntity,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalHopPalette.current
    val context = LocalContext.current
    val host = remember(dial.url) { FaviconLoader.extractCleanHost(dial.url) }
    val fallbackLetter = (dial.title.firstOrNull() ?: host.firstOrNull() ?: '?').uppercaseChar()

    val customBg = parseHexColorOrNull(dial.bgColorHex) ?: palette.surface
    val customFg = parseHexColorOrNull(dial.iconColorHex) ?: palette.accent

    val faviconBmp by produceState<ImageBitmap?>(initialValue = null, dial.iconType, host) {
        value = if (dial.iconType == "favicon" && host.isNotBlank()) {
            FaviconLoader.load(context, host)?.asImageBitmap()
        } else null
    }

    val customImgBmp by produceState<ImageBitmap?>(initialValue = null, dial.iconType, dial.iconValue) {
        value = if (dial.iconType == "image" && dial.iconValue.isNotBlank() && File(dial.iconValue).exists()) {
            withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(dial.iconValue)?.asImageBitmap() }.getOrNull()
            }
        } else null
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(palette.cornerRadius))
            .background(customBg)
            .border(1.dp, palette.divider.copy(alpha = 0.7f), RoundedCornerShape(palette.cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        when (dial.iconType) {
            "image" -> {
                if (customImgBmp != null) {
                    Image(
                        bitmap = customImgBmp!!,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = fallbackLetter.toString(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = customFg
                    )
                }
            }
            "favicon" -> {
                if (faviconBmp != null) {
                    Image(
                        bitmap = faviconBmp!!,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(size * 0.62f)
                    )
                } else {
                    Text(
                        text = fallbackLetter.toString(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = customFg
                    )
                }
            }
            "icon" -> {
                val vec = speedDialIconCatalog.firstOrNull { it.first == dial.iconValue }?.second ?: HopIcons.Globe
                HopIcon(
                    imageVector = vec,
                    contentDescription = null,
                    tint = customFg,
                    modifier = Modifier.size(size * 0.48f)
                )
            }
            "emoji" -> {
                Text(
                    text = dial.iconValue.ifBlank { fallbackLetter.toString() },
                    fontSize = (size.value * 0.44f).sp
                )
            }
            else -> {
                val letter = dial.iconValue.firstOrNull()?.uppercaseChar() ?: fallbackLetter
                Text(
                    text = letter.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = customFg
                )
            }
        }
    }
}

/**
 * Renders an authentic miniature Start Page visual inside Tab Overview cards and Hop List previews
 * when a tab is on `hop://start`.
 */
@Composable
fun StartPageMiniPreview(
    isPrivate: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalHopPalette.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isPrivate) "priv_start" else "hop_",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = palette.accent
            )
            Text(
                text = "~/start",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = palette.muted
            )
        }

        // Miniature horizon contour + prompt bar
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val w = size.width
            val h = size.height
            drawLine(palette.accent.copy(alpha = 0.65f), Offset(0f, h * 0.72f), Offset(w, h * 0.72f), strokeWidth = 1.5f)
            drawCircle(palette.accent.copy(alpha = 0.45f), radius = h * 0.34f, center = Offset(w * 0.75f, h * 0.55f))
            drawLine(palette.muted.copy(alpha = 0.45f), Offset(w * 0.08f, h * 0.50f), Offset(w * 0.42f, h * 0.50f), strokeWidth = 1f)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .background(palette.surface, RoundedCornerShape(palette.cornerRadius))
                .border(1.dp, palette.divider, RoundedCornerShape(palette.cornerRadius))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(">_", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = palette.accent)
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(2.dp)
                    .background(palette.divider)
            )
        }
    }
}
