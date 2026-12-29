package com.kalimat.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream

object ImageUtil {
    const val IMG_CAP = 250_000

    private fun toDataUri(bmp: Bitmap, q: Int): String {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, q, out)
        return "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    /** قراءة صورة من Uri وتصغيرها (أطول ضلع maxDim) مع تصحيح الدوران → data:image/jpeg */
    fun uriToDataUri(ctx: Context, uri: Uri, maxDim: Int = 1080, quality: Int = 80): String? {
        val cr = ctx.contentResolver
        val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, b) }
        if (b.outWidth <= 0) return null
        var sample = 1
        while (maxOf(b.outWidth, b.outHeight) / (sample * 2) >= maxDim) sample *= 2
        var bmp = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return null
        val rot = runCatching {
            cr.openInputStream(uri)?.use {
                when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }
        }.getOrNull() ?: 0f
        val scale = maxDim.toFloat() / maxOf(bmp.width, bmp.height)
        val m = Matrix().apply { if (scale < 1f) postScale(scale, scale); if (rot != 0f) postRotate(rot) }
        if (!m.isIdentity) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        return toDataUri(bmp, quality)
    }

    /** shrinkImg(src, maxChars) في الأصل: يُصغَّر ٠٫٨× وتنخفض الجودة حتى يدخل الحد */
    fun shrink(src: String, maxChars: Int = IMG_CAP): String? {
        if (src.length <= maxChars) return src
        val i = src.indexOf(',')
        val bytes = Base64.decode(src.substring(i + 1), Base64.DEFAULT)
        val orig = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        var w = orig.width; var h = orig.height; var q = 0.6f; var out = src
        var n = 0
        while (n < 8 && out.length > maxChars) {
            w = Math.round(w * 0.8f); h = Math.round(h * 0.8f); q = maxOf(0.35f, q - 0.04f)
            out = toDataUri(Bitmap.createScaledBitmap(orig, maxOf(1, w), maxOf(1, h), true), (q * 100).toInt())
            n++
        }
        return if (out.length > maxChars) null else out
    }
}
