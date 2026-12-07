package com.hush.focus.share

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.hush.focus.data.local.Sound
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Shares the cached preview audio of a soundscape through FileProvider. */
object ShareAudio {

    suspend fun sharePreview(context: Context, sound: Sound): Boolean {
        if (sound.previewUrl.isBlank()) return false
        return withContext(Dispatchers.IO) {
            val file = runCatching { cachePreview(context, sound) }.getOrNull() ?: return@withContext false
            withContext(Dispatchers.Main) { launchChooser(context, file) }
        }
    }

    private fun cachePreview(context: Context, sound: Sound): File {
        val directory = File(context.cacheDir, "audio").apply { mkdirs() }
        val isBundled = sound.previewUrl.startsWith("android.resource://")
        val isOgg = isBundled || sound.previewUrl.endsWith(".ogg", true)
        val isWav = sound.previewUrl.endsWith(".wav", true)
        val extension = when {
            isWav -> "wav"
            isOgg -> "ogg"
            else -> "mp3"
        }
        val file = File(directory, "hush-preview-${sound.id}.$extension")
        if (file.exists() && file.length() > 0L) return file

        val input = if (sound.previewUrl.startsWith("android.resource://")) {
            context.contentResolver.openInputStream(Uri.parse(sound.previewUrl))
                ?: error("Could not open bundled preview")
        } else {
            val connection = URL(sound.previewUrl).openConnection() as HttpURLConnection
            connection.connectTimeout = 15_000
            connection.readTimeout = 20_000
            connection.inputStream
        }
        input.use { source ->
            file.outputStream().use { output -> source.copyTo(output) }
        }
        return file
    }

    private fun launchChooser(context: Context, file: File): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val mime = when (file.extension.lowercase()) {
            "wav" -> "audio/wav"
            "ogg" -> "audio/ogg"
            else -> "audio/mpeg"
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("hush-preview", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, context.getString(com.hush.focus.R.string.share_chooser_title)).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)
}
