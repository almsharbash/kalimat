package com.kalimat.app.util

import android.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * مطابق تماماً لـ derivePw(pw, email) في النسخة الأصلية:
 * PBKDF2-HMAC-SHA256، الملح = "kalimat:" + البريد، 150000 دورة، 256 بت، base64url بلا حشو.
 * (منفَّذ يدوياً عبر Mac ليعمل على API 24 فما فوق.)
 */
object Pbkdf2 {
    private const val ITER = 150_000

    fun derivePw(pw: String, email: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(pw.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val salt = ("kalimat:$email").toByteArray(Charsets.UTF_8)
        // 32 بايت = كتلة واحدة T1
        mac.update(salt)
        mac.update(byteArrayOf(0, 0, 0, 1))
        var u = mac.doFinal()
        val t = u.copyOf()
        for (i in 2..ITER) {
            u = mac.doFinal(u)
            for (k in t.indices) t[k] = (t[k].toInt() xor u[k].toInt()).toByte()
        }
        return Base64.encodeToString(t, Base64.NO_WRAP or Base64.NO_PADDING or Base64.URL_SAFE)
    }
}
