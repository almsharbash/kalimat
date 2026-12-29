package com.kalimat.app.ui.common

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun ar(s: String) = s.map { if (it in '0'..'9') '\u0660' + (it - '0') else if (it == '.') '٫' else it }.joinToString("")
private fun trimNum(v: Double): String {
    val r = Math.round(v * 10) / 10.0
    return if (r == Math.floor(r)) r.toLong().toString() else r.toString()
}

/** fmt(n) في الأصل */
fun fmt(n0: Int): String {
    val n = maxOf(0, n0)
    return when {
        n >= 1_000_000 -> ar(trimNum(n / 1e6)) + " مليون"
        n >= 1_000 -> ar(trimNum(n / 1e3)) + " ألف"
        else -> ar(n.toString())
    }
}

/** unit(n, [واحد، اثنان، ٣–١٠، غير ذلك]) */
fun unit(n: Int, w: List<String>): String = when {
    n == 1 -> w[0]
    n == 2 -> w[1]
    n in 3..10 -> fmt(n) + " " + w[2]
    else -> fmt(n) + " " + w[3]
}

fun count(n: Int, w: List<String>, zero: String) = if (n == 0) zero else unit(n, w)

/** ago(t) في الأصل */
fun ago(t: Long): String {
    val s = maxOf(0L, (System.currentTimeMillis() - t) / 1000)
    if (s < 45) return "الآن"
    val m = (s / 60).toInt()
    if (m < 60) return "قبل " + unit(maxOf(1, m), listOf("دقيقة", "دقيقتين", "دقائق", "دقيقة"))
    val h = m / 60
    if (h < 24) return "قبل " + unit(h, listOf("ساعة", "ساعتين", "ساعات", "ساعة"))
    val d = h / 24
    if (d < 30) return "قبل " + unit(d, listOf("يوم", "يومين", "أيام", "يومًا"))
    return ar(SimpleDateFormat("d MMM yyyy", Locale("ar")).format(Date(t)))
}
