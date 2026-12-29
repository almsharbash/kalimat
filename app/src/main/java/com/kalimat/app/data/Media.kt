package com.kalimat.app.data

import android.graphics.BitmapFactory
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.kalimat.app.KalimatApp
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** يعادل MEDIA / getMedia() في الأصل: صور المنشورات تُجلب عند الحاجة من /api/media/{kind}/{id}. */
object MediaCache {
    private val lru = object : LruCache<String, ImageBitmap>((Runtime.getRuntime().maxMemory() / 8 / 1024).toInt()) {
        override fun sizeOf(key: String, v: ImageBitmap) = maxOf(1, v.width * v.height * 4 / 1024)
    }

    fun peek(key: String): ImageBitmap? = lru.get(key)

    private val raw = object : LruCache<String, String>(4_000_000) {
        override fun sizeOf(key: String, v: String) = v.length
    }
    fun putRaw(key: String, v: String) { raw.put(key, v) }
    /** المقاطع الصوتية: تُجلب كنص data: ثم تُحفظ مؤقتاً */
    suspend fun fetchRaw(kind: String, id: String): String? {
        val key = "$kind:$id"
        raw.get(key)?.let { return it }
        val app = KalimatApp.instance
        val tk = app.session.account.value?.token ?: return null
        val j = app.api.call("/api/media/$kind/" + java.net.URLEncoder.encode(id, "UTF-8"), token = tk, timeoutMs = 90_000)
        val d = (j["data"] as? JsonPrimitive)?.contentOrNull ?: return null
        raw.put(key, d)
        return d
    }

    fun decode(key: String, dataUri: String): ImageBitmap? {
        lru.get(key)?.let { return it }
        val i = dataUri.indexOf(',')
        if (i < 0) return null
        val bytes = runCatching { Base64.decode(dataUri.substring(i + 1), Base64.DEFAULT) }.getOrNull() ?: return null
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() ?: return null
        lru.put(key, bmp)
        return bmp
    }

    suspend fun fetch(kind: String, id: String): ImageBitmap? {
        val key = "$kind:$id"
        peek(key)?.let { return it }
        val app = KalimatApp.instance
        val tk = app.session.account.value?.token ?: return null
        val j = app.api.call("/api/media/$kind/" + java.net.URLEncoder.encode(id, "UTF-8"), token = tk)
        val d = (j["data"] as? JsonPrimitive)?.contentOrNull ?: return null
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { decode(key, d) }
    }

    fun putUri(key: String, dataUri: String) { decode(key, dataUri) }
}
