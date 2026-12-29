package com.example.hydrogram.presentation.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

suspend fun loadAvatarBitmap(client: OkHttpClient, url: String): Bitmap? = withContext(Dispatchers.IO) {
    if (url.isBlank()) return@withContext null
    try {
        if (url.startsWith("data:image")) {
            val base64String = url.substringAfter("base64,")
            val imageBytes = android.util.Base64.decode(base64String, android.util.Base64.DEFAULT)
            return@withContext BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
        }

        val request = Request.Builder().url(url).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext null
            response.body?.byteStream()?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }
    } catch (e: Exception) {
        android.util.Log.e("AVATAR_DEBUG", "Ошибка декодирования/загрузки аватара", e)
        null
    }
}
