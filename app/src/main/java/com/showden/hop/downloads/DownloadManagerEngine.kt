package com.showden.hop.downloads

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import androidx.core.content.FileProvider
import com.showden.hop.data.db.DiagnosticLogDao
import com.showden.hop.data.db.DiagnosticLogEntity
import com.showden.hop.data.db.DownloadDao
import com.showden.hop.data.db.DownloadEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URLDecoder
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class DownloadManagerEngine(
    private val context: Context,
    private val httpClient: OkHttpClient,
    private val downloadDao: DownloadDao,
    private val diagnosticLogDao: DiagnosticLogDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private fun downloadsDir(): File = File(context.filesDir, "downloads").apply { mkdirs() }

    fun enqueueHttpDownload(
        url: String,
        userAgent: String,
        contentDisposition: String?,
        mimeType: String?,
        contentLength: Long,
        referer: String? = null
    ): String {
        if (url.startsWith("data:", ignoreCase = true)) {
            return saveDataUrl(url, mimeType)
        }
        val guessedName = sanitizeFileName(
            URLUtil.guessFileName(url, contentDisposition, mimeType)
        )
        val uniqueName = makeUniqueFileName(downloadsDir(), guessedName)
        val targetFile = File(downloadsDir(), uniqueName)
        val id = UUID.randomUUID().toString()
        val cookie = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull().orEmpty()

        val entity = DownloadEntity(
            id = id,
            fileName = uniqueName,
            url = url,
            mimeType = mimeType ?: "application/octet-stream",
            localPath = targetFile.absolutePath,
            bytesDownloaded = 0L,
            totalBytes = contentLength,
            status = "QUEUED",
            supportsRange = false
        )
        scope.launch {
            downloadDao.upsert(entity)
            startJob(entity, userAgent, cookie, referer = referer, resume = false)
        }
        return id
    }

    fun saveDataUrl(dataUrl: String, fallbackMime: String? = null): String {
        val id = UUID.randomUUID().toString()
        scope.launch {
            try {
                val comma = dataUrl.indexOf(',')
                if (comma <= 5) error("Invalid data URL")
                val header = dataUrl.substring(5, comma)
                val payload = dataUrl.substring(comma + 1)
                val isBase64 = header.contains(";base64", ignoreCase = true)
                val mime = header.substringBefore(';').ifBlank { fallbackMime ?: "application/octet-stream" }
                val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "bin"
                val fileName = makeUniqueFileName(downloadsDir(), "hop_data_${System.currentTimeMillis()}.$ext")
                val outFile = File(downloadsDir(), fileName)

                var totalWritten = 0L
                FileOutputStream(outFile).use { fos ->
                    if (isBase64) {
                        val cleaned = payload.replace("\n", "").replace("\r", "")
                        // Decode in 256KB Base64-aligned blocks (multiple of 4) to handle large payloads cleanly
                        val blockChars = 256 * 1024
                        var idx = 0
                        while (idx < cleaned.length) {
                            val end = minOf(idx + blockChars, cleaned.length)
                            val chunk = cleaned.substring(idx, end)
                            val decoded = Base64.decode(chunk, Base64.DEFAULT)
                            fos.write(decoded)
                            totalWritten += decoded.size
                            idx = end
                        }
                    } else {
                        val decoded = URLDecoder.decode(payload, "UTF-8").toByteArray(Charsets.UTF_8)
                        fos.write(decoded)
                        totalWritten = decoded.size.toLong()
                    }
                }
                downloadDao.upsert(
                    DownloadEntity(
                        id = id,
                        fileName = fileName,
                        url = "data:$mime",
                        mimeType = mime,
                        localPath = outFile.absolutePath,
                        bytesDownloaded = totalWritten,
                        totalBytes = totalWritten,
                        status = "COMPLETED",
                        supportsRange = false
                    )
                )
                DownloadService.notifyComplete(context, fileName, true)
            } catch (e: Exception) {
                diagnosticLogDao.insert(
                    DiagnosticLogEntity(level = "ERROR", source = "DownloadDataUrl", message = e.message ?: "Data download failed")
                )
            }
        }
        return id
    }

    fun saveBlobBase64(base64Payload: String, fileNameHint: String, mimeType: String) {
        val id = UUID.randomUUID().toString()
        scope.launch {
            try {
                val cleanBase64 = base64Payload.substringAfter("base64,", base64Payload)
                val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
                val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: "bin"
                val safeHint = sanitizeFileName(fileNameHint.ifBlank { "hop_blob_${System.currentTimeMillis()}.$ext" })
                val fileName = makeUniqueFileName(downloadsDir(), safeHint)
                val outFile = File(downloadsDir(), fileName)
                outFile.writeBytes(bytes)
                downloadDao.upsert(
                    DownloadEntity(
                        id = id,
                        fileName = fileName,
                        url = "blob://local",
                        mimeType = mimeType.ifBlank { "application/octet-stream" },
                        localPath = outFile.absolutePath,
                        bytesDownloaded = bytes.size.toLong(),
                        totalBytes = bytes.size.toLong(),
                        status = "COMPLETED",
                        supportsRange = false
                    )
                )
                DownloadService.notifyComplete(context, fileName, true)
            } catch (e: Exception) {
                diagnosticLogDao.insert(
                    DiagnosticLogEntity(level = "ERROR", source = "DownloadBlob", message = e.message ?: "Blob decode failed")
                )
            }
        }
    }

    fun pause(id: String) {
        activeJobs[id]?.cancel()
        activeJobs.remove(id)
        scope.launch {
            val current = downloadDao.getById(id) ?: return@launch
            if (current.status == "RUNNING" || current.status == "QUEUED") {
                downloadDao.upsert(current.copy(status = "PAUSED"))
            }
            if (activeJobs.isEmpty()) DownloadService.stopNotification(context)
        }
    }

    fun resume(id: String, userAgent: String) {
        scope.launch {
            val current = downloadDao.getById(id) ?: return@launch
            val cookie = runCatching { CookieManager.getInstance().getCookie(current.url) }.getOrNull().orEmpty()
            startJob(current, userAgent, cookie, referer = null, resume = current.supportsRange && current.bytesDownloaded > 0)
        }
    }

    fun retry(id: String, userAgent: String) {
        scope.launch {
            val current = downloadDao.getById(id) ?: return@launch
            File(current.localPath).delete()
            val reset = current.copy(bytesDownloaded = 0L, status = "QUEUED", errorMessage = null)
            downloadDao.upsert(reset)
            val cookie = runCatching { CookieManager.getInstance().getCookie(current.url) }.getOrNull().orEmpty()
            startJob(reset, userAgent, cookie, referer = null, resume = false)
        }
    }

    fun delete(id: String) {
        activeJobs[id]?.cancel()
        activeJobs.remove(id)
        scope.launch {
            val current = downloadDao.getById(id)
            if (current != null) {
                File(current.localPath).delete()
                downloadDao.deleteById(id)
            }
            if (activeJobs.isEmpty()) DownloadService.stopNotification(context)
        }
    }

    private fun startJob(
        initial: DownloadEntity,
        userAgent: String,
        cookie: String,
        referer: String?,
        resume: Boolean
    ) {
        if (activeJobs.containsKey(initial.id)) return
        val job = scope.launch {
            var current = initial.copy(status = "RUNNING", errorMessage = null)
            downloadDao.upsert(current)
            try {
                val client = httpClient.newBuilder()
                    .connectTimeout(20, TimeUnit.SECONDS)
                    .readTimeout(60, TimeUnit.SECONDS)
                    .followRedirects(true)
                    .followSslRedirects(true)
                    .build()
                val reqBuilder = Request.Builder()
                    .url(current.url)
                    .header("User-Agent", userAgent.ifBlank { "Mozilla/5.0 (Android) HOP/3.0" })
                if (cookie.isNotBlank()) reqBuilder.header("Cookie", cookie)
                if (!referer.isNullOrBlank()) reqBuilder.header("Referer", referer)

                val outFile = File(current.localPath)
                val existingLen = if (resume && outFile.exists()) outFile.length() else 0L
                if (resume && existingLen > 0) {
                    reqBuilder.header("Range", "bytes=$existingLen-")
                }

                client.newCall(reqBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        error("HTTP ${response.code} ${response.message}")
                    }
                    val isPartial = response.code == 206
                    val acceptRanges = response.header("Accept-Ranges")?.contains("bytes", ignoreCase = true) == true || isPartial
                    val body = response.body ?: error("Empty response body")
                    val contentLen = body.contentLength()
                    val totalBytes = when {
                        isPartial && contentLen > 0 -> existingLen + contentLen
                        contentLen > 0 -> contentLen
                        else -> current.totalBytes
                    }

                    current = current.copy(
                        totalBytes = totalBytes,
                        supportsRange = acceptRanges,
                        bytesDownloaded = if (isPartial) existingLen else 0L
                    )
                    downloadDao.upsert(current)

                    val buffer = ByteArray(16 * 1024)
                    var downloaded = if (isPartial) existingLen else 0L
                    var lastUpdate = 0L

                    FileOutputStream(outFile, isPartial).use { fos ->
                        body.byteStream().use { input ->
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                fos.write(buffer, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastUpdate > 300L) {
                                    lastUpdate = now
                                    current = current.copy(bytesDownloaded = downloaded)
                                    downloadDao.upsert(current)
                                    val pct = if (totalBytes > 0) ((downloaded * 100) / totalBytes).toInt() else -1
                                    DownloadService.updateNotification(context, current.fileName, pct)
                                }
                            }
                        }
                    }

                    current = current.copy(
                        bytesDownloaded = downloaded,
                        totalBytes = if (totalBytes <= 0) downloaded else totalBytes,
                        status = "COMPLETED"
                    )
                    downloadDao.upsert(current)
                    DownloadService.notifyComplete(context, current.fileName, true)
                }
            } catch (ce: CancellationException) {
                // Paused or deleted cleanly
                throw ce
            } catch (e: Exception) {
                val msg = e.message ?: "Download failed"
                downloadDao.upsert(current.copy(status = "FAILED", errorMessage = msg))
                diagnosticLogDao.insert(
                    DiagnosticLogEntity(level = "ERROR", source = "Download", message = "${current.fileName}: $msg")
                )
                DownloadService.notifyComplete(context, current.fileName, false)
            } finally {
                activeJobs.remove(initial.id)
                if (activeJobs.isEmpty()) DownloadService.stopNotification(context)
            }
        }
        activeJobs[initial.id] = job
    }

    fun getShareUri(entity: DownloadEntity): Uri {
        val file = File(entity.localPath)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun openDownloadIntent(entity: DownloadEntity): Intent {
        val uri = getShareUri(entity)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, entity.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun shareDownloadIntent(entity: DownloadEntity): Intent {
        val uri = getShareUri(entity)
        return Intent(Intent.ACTION_SEND).apply {
            type = entity.mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return cleaned.ifBlank { "download_${System.currentTimeMillis()}.bin" }
    }

    private fun makeUniqueFileName(dir: File, name: String): String {
        if (!File(dir, name).exists()) return name
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var i = 1
        while (File(dir, "${base}_$i$ext").exists()) i++
        return "${base}_$i$ext"
    }
}
