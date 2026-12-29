package com.kalimat.app.util

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.Presentation
import androidx.media3.transformer.AudioEncoderSettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class ReelTooBig : Exception("big")
class ReelUnreadable : Exception("unreadable")

data class EncodedReel(val file: File, val dur: Int, val mime: String, val poster: String)

/**
 * يعادل reelEncode(): مقطع حتى ٣٠ ثانية، أطول ضلع ٦٤٠ بكسل، ضغط H.264/AAC ليبقى ≤ ٣٫١ ميغابايت.
 */
object ReelEncoder {
    const val REEL_SEC = 30
    const val REEL_SIDE = 640
    const val MAX_BYTES = 3_100_000L

    suspend fun encode(ctx: Context, uri: Uri, onProgress: (Float) -> Unit): EncodedReel {
        val mmr = MediaMetadataRetriever()
        val w: Int; val h: Int; val durMs: Long
        try {
            mmr.setDataSource(ctx, uri)
            val rot = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val rw = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: throw ReelUnreadable()
            val rh = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: throw ReelUnreadable()
            w = if (rot == 90 || rot == 270) rh else rw; h = if (rot == 90 || rot == 270) rw else rh
            durMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: throw ReelUnreadable()
        } catch (e: ReelUnreadable) { mmr.release(); throw e } catch (e: Exception) { mmr.release(); throw ReelUnreadable() }

        val scale = minOf(1f, REEL_SIDE.toFloat() / maxOf(w, h))
        val tw = (Math.round(w * scale) / 2) * 2; val th = (Math.round(h * scale) / 2) * 2
        val dur = minOf(durMs, REEL_SEC * 1000L)

        // الملصق (poster) من الإطار الأول تقريباً بعرض ٣٦٠
        val poster = withContext(Dispatchers.IO) {
            val fr = mmr.getFrameAtTime(minOf(500_000L, durMs * 500), MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: mmr.getFrameAtTime(0) ?: throw ReelUnreadable()
            val pw = 360; val ph = Math.round(pw * fr.height.toFloat() / fr.width)
            val sm = Bitmap.createScaledBitmap(fr, pw, maxOf(1, ph), true)
            val bo = ByteArrayOutputStream(); sm.compress(Bitmap.CompressFormat.JPEG, 72, bo)
            "data:image/jpeg;base64," + Base64.encodeToString(bo.toByteArray(), Base64.NO_WRAP)
        }
        mmr.release()

        for ((n, bitrate) in listOf(550_000, 340_000).withIndex()) {
            val out = File(ctx.cacheDir, "reel_out_${System.currentTimeMillis()}.mp4")
            runTransform(ctx, uri, out, dur, tw, th, bitrate) { onProgress((n * 0.5f + it * 0.5f).coerceAtMost(1f)) }
            if (out.length() <= MAX_BYTES) return EncodedReel(out, maxOf(1, Math.round(dur / 1000f)), "video/mp4", poster)
            out.delete()
        }
        throw ReelTooBig()
    }

    private suspend fun runTransform(ctx: Context, uri: Uri, out: File, durMs: Long, w: Int, h: Int, videoBitrate: Int, onProgress: (Float) -> Unit) {
        withContext(Dispatchers.Main) {
            val item = MediaItem.Builder().setUri(uri)
                .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setStartPositionMs(0).setEndPositionMs(durMs).build()).build()
            val effects: List<Effect> = listOf(Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_SCALE_TO_FIT))
            val edited = EditedMediaItem.Builder(item).setEffects(Effects(emptyList(), effects)).build()
            val enc = DefaultEncoderFactory.Builder(ctx)
                .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(videoBitrate).build())
                .setRequestedAudioEncoderSettings(AudioEncoderSettings.Builder().setBitrate(48_000).build())
                .build()
            suspendCancellableCoroutine<Unit> { cont ->
                val t = Transformer.Builder(ctx).setVideoMimeType(MimeTypes.VIDEO_H264).setAudioMimeType(MimeTypes.AUDIO_AAC).setEncoderFactory(enc)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) { if (cont.isActive) cont.resume(Unit) }
                        override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) { if (cont.isActive) cont.resumeWithException(exportException) }
                    }).build()
                t.start(edited, out.absolutePath)
                cont.invokeOnCancellation { t.cancel() }
                val holder = ProgressHolder()
                val handler = android.os.Handler(android.os.Looper.getMainLooper())
                val poll = object : Runnable { override fun run() {
                    if (!cont.isActive) return
                    if (t.getProgress(holder) != Transformer.PROGRESS_STATE_NOT_STARTED) onProgress(holder.progress / 100f)
                    handler.postDelayed(this, 250)
                } }
                handler.post(poll)
            }
        }
    }
}
