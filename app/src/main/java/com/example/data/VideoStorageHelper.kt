package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Copies a video selected via the zero-permission Android Photo Picker into app-private storage
 * so it remains playable with ExoPlayer across app restarts.
 */
suspend fun copyPickedVideoToInternalStorage(
    context: Context,
    sourceUri: Uri
): Result<String> = withContext(Dispatchers.IO) {
    try {
        val videosDir = File(context.applicationContext.filesDir, "paktok_videos")
        if (!videosDir.exists()) {
            videosDir.mkdirs()
        }
        val fileName = "clip_${UUID.randomUUID().toString().replace("-", "").take(12)}.mp4"
        val destFile = File(videosDir, fileName)
        context.applicationContext.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output, bufferSize = 64 * 1024)
            }
        } ?: return@withContext Result.failure(IllegalStateException("Unable to read selected video."))
        Result.success(Uri.fromFile(destFile).toString())
    } catch (e: Exception) {
        Result.failure(e)
    }
}
