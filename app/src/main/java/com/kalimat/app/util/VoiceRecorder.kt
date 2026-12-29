package com.kalimat.app.util

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import java.io.File

/** تسجيل صوتي AAC/MP4 بمعدل منخفض (٢٤ كيلوبت) كما في الأصل (audioBitsPerSecond: 24000). */
class VoiceRecorder(private val ctx: Context) {
    private var rec: MediaRecorder? = null
    private var file: File? = null
    private var t0 = 0L

    val running get() = rec != null
    fun seconds(): Int = ((System.currentTimeMillis() - t0) / 1000).toInt()

    fun start(): Boolean {
        stop(true)
        val f = File(ctx.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(ctx) else @Suppress("DEPRECATION") MediaRecorder()
        return try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(24000)
            r.setAudioSamplingRate(16000)
            r.setOutputFile(f.absolutePath)
            r.prepare(); r.start()
            rec = r; file = f; t0 = System.currentTimeMillis(); true
        } catch (e: Exception) { runCatching { r.release() }; false }
    }

    /** يعيد (data:audio/mp4;base64,…, المدة بالثواني) أو null عند الإلغاء/الفشل */
    fun stop(cancel: Boolean): Pair<String, Int>? {
        val r = rec ?: return null
        val f = file
        rec = null; file = null
        val dur = maxOf(1, Math.round((System.currentTimeMillis() - t0) / 1000f))
        val ok = runCatching { r.stop(); true }.getOrDefault(false)
        runCatching { r.release() }
        if (f == null) return null
        try {
            if (cancel || !ok || f.length() == 0L) return null
            return "data:audio/mp4;base64," + Base64.encodeToString(f.readBytes(), Base64.NO_WRAP) to dur
        } finally { f.delete() }
    }
}
