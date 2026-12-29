package com.kalimat.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

const val API_URL = "https://kalimatapi.non1975-com.workers.dev"
const val NET_MSG = "تعذّر الاتصال بالخادم. تأكد من الإنترنت وحاول مجددًا."

/** مطابق لخطأ api() في النسخة الأصلية: net / code / msg / status */
class ApiException(
    val net: Boolean,
    val code: String,
    val msg: String,
    val status: Int,
) : Exception(code)

/** نفس سلوك الدالة api(path, {method, body, token, timeout}) في النسخة الأصلية. */
class ApiClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val jsonType = "application/json".toMediaType()

    suspend fun call(
        path: String,
        body: JsonObject? = null,
        token: String? = null,
        method: String? = null,
        timeoutMs: Long = 20_000,
    ): JsonObject = withContext(Dispatchers.IO) {
        val m = (method ?: if (body != null) "POST" else "GET").uppercase()
        val rb = when {
            body != null -> body.toString().toRequestBody(jsonType)
            m == "GET" || m == "HEAD" -> null
            else -> "".toRequestBody(jsonType)
        }
        val req = Request.Builder()
            .url(API_URL + path)
            .method(m, rb)
            .header("content-type", "application/json")
            .header("cache-control", "no-store")
            .apply { if (token != null) header("authorization", "Bearer $token") }
            .build()
        val call = http.newBuilder().callTimeout(timeoutMs, TimeUnit.MILLISECONDS).build().newCall(req)
        val (text, status, okHttp) = try {
            call.execute().use { r -> Triple(r.body?.string().orEmpty(), r.code, r.isSuccessful) }
        } catch (e: IOException) {
            throw ApiException(true, "net", NET_MSG, 0)
        }
        val j = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull()
        val okFlag = (j?.get("ok") as? JsonPrimitive)?.booleanOrNull
        if (!okHttp || j == null || okFlag == false) {
            val code = (j?.get("error") as? JsonPrimitive)?.contentOrNull ?: "http"
            val msg = (j?.get("message") as? JsonPrimitive)?.contentOrNull ?: "حدث خطأ، حاول لاحقًا."
            throw ApiException(false, code, msg, status)
        }
        j
    }

    /** rawChunk(): رفع جزء نصي (text/plain) مع ٣ محاولات عند أخطاء الشبكة/الخادم */
    suspend fun rawPost(path: String, text: String, token: String) = withContext(Dispatchers.IO) {
        var last: ApiException? = null
        for (t in 0 until 3) {
            try {
                val req = Request.Builder().url(API_URL + path).post(text.toRequestBody("text/plain".toMediaType()))
                    .header("authorization", "Bearer $token").build()
                val (body, code, ok) = http.newBuilder().callTimeout(120, TimeUnit.SECONDS).build().newCall(req).execute().use { r -> Triple(r.body?.string().orEmpty(), r.code, r.isSuccessful) }
                val j = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull()
                if (ok && j != null && (j["ok"] as? JsonPrimitive)?.booleanOrNull != false) return@withContext
                val e = ApiException(false, (j?.get("error") as? JsonPrimitive)?.contentOrNull ?: "http", (j?.get("message") as? JsonPrimitive)?.contentOrNull ?: "تعذّر رفع المقطع.", code)
                if (code < 500) throw e
                last = e
            } catch (e: IOException) { last = ApiException(true, "net", NET_MSG, 0) }
            kotlinx.coroutines.delay(800L * (t + 1))
        }
        throw last ?: ApiException(true, "net", NET_MSG, 0)
    }
}
