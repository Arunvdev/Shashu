package com.arun.ammaroutine

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

object MediaStorage {
    suspend fun importUri(context: Context, uri: Uri, category: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mime = resolver.getType(uri)
            val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                ?: when {
                    mime?.startsWith("image/") == true -> "jpg"
                    mime?.startsWith("video/") == true -> "mp4"
                    else -> "bin"
                }
            val dir = File(context.filesDir, "media/$category").apply { mkdirs() }
            val target = File(dir, "${System.currentTimeMillis()}_${UUID.randomUUID()}.$extension")
            resolver.openInputStream(uri)?.use { input ->
                target.outputStream().buffered().use { output -> input.copyTo(output) }
            } ?: return@runCatching null
            target.absolutePath
        }.getOrNull()
    }

    fun fileExists(path: String?): Boolean = !path.isNullOrBlank() && File(path).exists()
}
