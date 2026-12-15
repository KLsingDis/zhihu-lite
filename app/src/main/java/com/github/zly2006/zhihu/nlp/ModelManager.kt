/*
 * Zhihu++ - Free & Ad-Free Zhihu client for all platforms.
 * Copyright (C) 2024-2026, zly2006 <i@zly2006.me>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation (version 3 only).
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.zly2006.zhihu.nlp

import android.content.Context
import android.util.Log
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.onDownload
import io.ktor.client.request.head
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.contentLength
import io.ktor.http.etag
import io.ktor.utils.io.jvm.javaio.toInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest

object ModelManager {
    private const val TAG = "ModelManager"
    private const val VERIFICATION_INTERVAL_MS = 24L * 60 * 60 * 1000
    private val client = HttpClient(Android)

    data class RemoteFile(
        val url: String,
        val localFileName: String,
    )

    suspend fun downloadModel(
        context: Context,
        modelId: String,
        files: List<RemoteFile>,
        onProgress: (Float) -> Unit,
    ): Map<String, File> = withContext(Dispatchers.IO) {
        val modelDir = File(context.filesDir, "models/$modelId")
        if (!modelDir.exists()) modelDir.mkdirs()

        val result = mutableMapOf<String, File>()
        val fileSizes = mutableMapOf<String, Long>()
        var totalBytesToDownload = 0L

        // Check for updates and calculate total size
        val filesToDownload = mutableListOf<RemoteFile>()
        val metadataPrefs = context.getSharedPreferences("model_manager", Context.MODE_PRIVATE)

        for (file in files) {
            val destFile = File(modelDir, file.localFileName)
            val storedEtag = metadataPrefs.getString(storedMetadataKey(modelId, file.localFileName, "etag"), null)
            val storedSize = metadataPrefs.getLong(storedMetadataKey(modelId, file.localFileName, "size"), -1L)
            val storedSha256 = metadataPrefs.getString(storedMetadataKey(modelId, file.localFileName, "sha256"), null)
            val storedVerifiedAt = metadataPrefs.getLong(storedMetadataKey(modelId, file.localFileName, "verified_at"), 0L)
            val now = System.currentTimeMillis()
            val localSize = if (destFile.exists()) destFile.length() else -1L

            // 24 小时内已校验且大小未变的模型直接复用，跳过启动时的远程 HEAD 与整文件 SHA256。
            val withinVerificationWindow = destFile.exists() &&
                storedSha256 != null &&
                storedSize > 0 &&
                localSize == storedSize &&
                now - storedVerifiedAt in 0 until VERIFICATION_INTERVAL_MS
            if (withinVerificationWindow) {
                Log.d(TAG, "File ${file.localFileName} is verified recently, skipping remote check.")
                result[file.localFileName] = destFile
                continue
            }

            try {
                val head = client.head(file.url)
                val remoteEtag = head.etag()
                val remoteSize = head.contentLength() ?: 0L

                // Verify local file integrity: check size and SHA256
                val needsRedownload =
                    if (destFile.exists()) {
                        val sizeMatches = localSize == storedSize && localSize == remoteSize

                        if (!sizeMatches) {
                            Log.w(
                                TAG,
                                "File ${file.localFileName} size mismatch (local=$localSize, stored=$storedSize, remote=$remoteSize)",
                            )
                            true
                        } else if (storedSha256 != null) {
                            // Verify SHA256 if we have it stored
                            val localSha256 = calculateSha256(destFile)
                            if (localSha256 != storedSha256) {
                                Log.w(TAG, "File ${file.localFileName} SHA256 mismatch")
                                true
                            } else {
                                // Check if remote has newer version
                                remoteEtag == null || storedEtag != remoteEtag
                            }
                        } else {
                            // No SHA256 stored, just check ETag
                            remoteEtag == null || storedEtag != remoteEtag
                        }
                    } else {
                        true
                    }

                if (!needsRedownload) {
                    Log.d(TAG, "File ${file.localFileName} is up to date and verified.")
                    metadataPrefs.edit()
                        .putLong(storedMetadataKey(modelId, file.localFileName, "verified_at"), now)
                        .apply()
                    result[file.localFileName] = destFile
                } else {
                    Log.d(TAG, "File ${file.localFileName} needs download (local ETag=$storedEtag, remote=$remoteEtag).")
                    filesToDownload.add(file)
                    fileSizes[file.url] = remoteSize
                    totalBytesToDownload += remoteSize
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to check update for ${file.url}", e)
                // If we have a local file, verify its integrity before using it
                if (destFile.exists()) {
                    val storedSize = metadataPrefs.getLong(storedMetadataKey(modelId, file.localFileName, "size"), -1L)
                    if (storedSize > 0 && destFile.length() == storedSize) {
                        Log.w(TAG, "Using existing file ${file.localFileName} (network check failed)")
                        result[file.localFileName] = destFile
                    } else {
                        throw IllegalStateException("Local file ${file.localFileName} is corrupted and cannot verify remote version")
                    }
                } else {
                    throw e
                }
            }
        }

        if (filesToDownload.isEmpty()) {
            onProgress(1.0f)
            return@withContext result
        }

        var downloadedBytesGlobal = 0L

        for (file in filesToDownload) {
            val destFile = File(modelDir, file.localFileName)
            val tempFile = File(modelDir, file.localFileName + ".tmp")

            Log.d(TAG, "Downloading ${file.url}...")

            client
                .prepareGet(file.url) {
                    onDownload { bytesSentTotal, contentLength ->
                        // handled manually below for aggregated progress
                    }
                }.execute { httpResponse ->
                    val channel = httpResponse.bodyAsChannel()
                    val output = FileOutputStream(tempFile)
                    try {
                        val input = channel.toInputStream()
                        val buffer = ByteArray(8192)
                        var bytesRead = input.read(buffer)
                        while (bytesRead >= 0) {
                            output.write(buffer, 0, bytesRead)
                            downloadedBytesGlobal += bytesRead
                            if (totalBytesToDownload > 0) {
                                onProgress(downloadedBytesGlobal.toFloat() / totalBytesToDownload)
                            }
                            bytesRead = input.read(buffer)
                        }
                    } finally {
                        output.close()
                    }

                    // Verify downloaded file size
                    val expectedSize = fileSizes[file.url] ?: 0L
                    val actualSize = tempFile.length()
                    if (expectedSize > 0 && actualSize != expectedSize) {
                        tempFile.delete()
                        throw IllegalStateException(
                            "Downloaded file size mismatch for ${file.localFileName}: " +
                                "expected=$expectedSize, actual=$actualSize",
                        )
                    }

                    // Calculate and save SHA256
                    val sha256 = calculateSha256(tempFile)
                    metadataPrefs
                        .edit()
                        .apply {
                            putString(storedMetadataKey(modelId, file.localFileName, "sha256"), sha256)
                            httpResponse.etag()?.let { etag ->
                                putString(storedMetadataKey(modelId, file.localFileName, "etag"), etag)
                            }
                            putLong(storedMetadataKey(modelId, file.localFileName, "size"), tempFile.length())
                            putLong(storedMetadataKey(modelId, file.localFileName, "verified_at"), System.currentTimeMillis())
                        }.apply()
                }

            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                tempFile.delete()
                throw IllegalStateException("Failed to move downloaded file ${tempFile.name} to ${destFile.name}")
            }
            result[file.localFileName] = destFile
        }

        // Ensure all requested files are in result
        for (file in files) {
            if (!result.containsKey(file.localFileName)) {
                result[file.localFileName] = File(modelDir, file.localFileName)
            }
        }

        return@withContext result
    }

    private fun storedMetadataKey(modelId: String, fileName: String, suffix: String): String = "${modelId}_${fileName}_$suffix"

    private fun calculateSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { fis ->
            val buffer = ByteArray(8192)
            var bytesRead = fis.read(buffer)
            while (bytesRead != -1) {
                digest.update(buffer, 0, bytesRead)
                bytesRead = fis.read(buffer)
            }
        }
        val bytes = digest.digest()
        val hexChars = "0123456789abcdef"
        val builder = StringBuilder(bytes.size * 2)
        for (byte in bytes) {
            val value = byte.toInt() and 0xFF
            builder.append(hexChars[value ushr 4])
            builder.append(hexChars[value and 0x0F])
        }
        return builder.toString()
    }
}
