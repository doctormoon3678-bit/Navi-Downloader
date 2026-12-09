package com.navidownloader.data.repository

import com.navidownloader.data.model.DownloadItem
import com.navidownloader.data.model.DownloadProgress
import com.navidownloader.data.model.DownloadStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream
import kotlin.coroutines.coroutineContext

class DownloadRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private val _progress = MutableStateFlow<Map<String, DownloadProgress>>(emptyMap())
    val progress: StateFlow<Map<String, DownloadProgress>> = _progress

    @Volatile
    var isStopped = false
        private set

    fun stop() { isStopped = true }
    fun reset() { isStopped = false; _progress.value = emptyMap() }

    private fun updateProgress(item: DownloadItem, update: DownloadProgress.() -> DownloadProgress) {
        _progress.value = _progress.value.toMutableMap().apply {
            val current = this[item.url] ?: DownloadProgress(item)
            this[item.url] = current.update()
        }
    }

    suspend fun downloadAndExtract(
        item: DownloadItem,
        targetDir: File,
        onBytesCallback: ((Long) -> Unit)? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (isStopped) return@withContext false
        updateProgress(item) { copy(status = DownloadStatus.DOWNLOADING) }

        try {
            val request = Request.Builder().url(item.url).build()
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) throw Exception("HTTP ${response.code}")

            val body = response.body ?: throw Exception("Empty body")
            val totalBytes = body.contentLength()
            updateProgress(item) { copy(totalBytes = totalBytes) }

            val downloadDir = File(targetDir, ".downloading")
            downloadDir.mkdirs()
            val tempFile = File(downloadDir, item.name)

            var downloaded = 0L
            FileOutputStream(tempFile).use { fos ->
                body.byteStream().use { input ->
                    val buffer = ByteArray(8192)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        if (isStopped || !coroutineContext.isActive) {
                            tempFile.delete()
                            updateProgress(item) { copy(status = DownloadStatus.STOPPED) }
                            return@withContext false
                        }
                        fos.write(buffer, 0, read)
                        downloaded += read
                        onBytesCallback?.invoke(read.toLong())
                        updateProgress(item) { copy(bytesDownloaded = downloaded) }
                    }
                }
            }

            if (item.name.endsWith(".zip", ignoreCase = true)) {
                updateProgress(item) { copy(status = DownloadStatus.EXTRACTING) }
                val extractDir = if (item.extractPath.isNotBlank()) {
                    File(targetDir, item.extractPath)
                } else {
                    targetDir
                }
                extractZip(tempFile, extractDir)
                tempFile.delete()
            } else {
                val destFile = if (item.extractPath.isNotBlank()) {
                    File(targetDir, item.extractPath).also { it.parentFile?.mkdirs() }
                } else {
                    File(targetDir, item.name)
                }
                tempFile.renameTo(destFile)
            }

            updateProgress(item) { copy(status = DownloadStatus.COMPLETED) }
            true
        } catch (e: Exception) {
            updateProgress(item) { copy(status = DownloadStatus.FAILED) }
            false
        }
    }

    private fun extractZip(zipFile: File, targetDir: File) {
        targetDir.mkdirs()
        ZipInputStream(zipFile.inputStream()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val outFile = File(targetDir, entry.name)
                val canonicalTarget = targetDir.canonicalPath
                if (!outFile.canonicalPath.startsWith(canonicalTarget)) {
                    throw SecurityException("Zip entry outside target: ${entry.name}")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos ->
                        zis.copyTo(fos)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }
}
