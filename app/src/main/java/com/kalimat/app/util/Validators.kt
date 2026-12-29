package com.kalimat.app.util

import com.kalimat.app.util.CharClasses.L
import com.kalimat.app.util.CharClasses.M
import com.kalimat.app.util.CharClasses.N

/** نقل حرفي لدوال التحقق في النسخة الأصلية. */
object Validators {
    private val emailRe = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$")
    private val nameRe = Regex("^[$L$M][$L$M\\s.'-]{1,39}$")
    private val hasLetter = Regex("[$L]")
    private val hasDigit = Regex("[0-9]")
    private val hasSymbol = Regex("[^$L$N]")
    private val lower = Regex("[a-z\\u00DF-\\u00F6\\u00F8-\\u00FF]")
    private val upper = Regex("[A-Z\\u00C0-\\u00D6\\u00D8-\\u00DE]")

    fun normEmail(e: String?) = (e ?: "").trim().lowercase()
    fun emailOk(e: String) = emailRe.matches(e) && e.length <= 120
    fun validName(n: String) = nameRe.matches(n.trim())
    fun pwOk(p: String) = p.length >= 8 && hasLetter.containsMatchIn(p) && hasDigit.containsMatchIn(p)

    fun pwScore(p: String): Int {
        var s = 0
        if (p.length >= 8) s++
        if (p.length >= 12) s++
        if (lower.containsMatchIn(p) && upper.containsMatchIn(p)) s++
        if (hasDigit.containsMatchIn(p)) s++
        if (hasSymbol.containsMatchIn(p)) s++
        return minOf(4, if (p.length < 8) minOf(s, 1) else maxOf(1, s - 1))
    }

    /** latin(): تحويل الأرقام العربية/الفارسية إلى لاتينية ثم trim */
    fun latin(v: String?): String {
        val sb = StringBuilder()
        for (c in v.orEmpty()) sb.append(
            when (c) {
                in '\u0660'..'\u0669' -> ('0' + (c - '\u0660'))
                in '\u06F0'..'\u06F9' -> ('0' + (c - '\u06F0'))
                else -> c
            }
        )
        return sb.toString().trim()
    }

    /** الأرقام الهندية (ar-EG) كما يفعل fmt() في النسخة الأصلية للأعداد الصغيرة */
    fun arDigits(n: Int): String = n.toString().map { if (it in '0'..'9') '\u0660' + (it - '0') else it }.joinToString("")
}
