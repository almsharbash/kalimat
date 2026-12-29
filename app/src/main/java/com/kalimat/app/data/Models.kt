package com.kalimat.app.data

val TONES = longArrayOf(0xFF2F78D0, 0xFF1F9D8A, 0xFFD9922A, 0xFF7A5FC7, 0xFFD4627A, 0xFF4A8FD9, 0xFF16407C)

/** gradients STORY_BG (160deg) و COVERS (120deg) كما في الأصل */
val STORY_BG: List<List<Long>> = listOf(
    listOf(0xFF3C8DE6, 0xFF16407C), listOf(0xFF16407C, 0xFF0A2146), listOf(0xFF5FB0F5, 0xFF2563B0),
    listOf(0xFFF4B942, 0xFFC9791A), listOf(0xFF1F9D8A, 0xFF16407C), listOf(0xFF7A5FC7, 0xFF2F78D0),
)
val RX = linkedMapOf("love" to "❤️", "like" to "👍", "haha" to "😂", "wow" to "😮", "sad" to "😢")
val RX_LABEL = mapOf("love" to "أحببته", "like" to "أعجبني", "haha" to "أضحكني", "wow" to "أدهشني", "sad" to "أحزنني")
val EMOJIS = listOf("😀", "😂", "😍", "🥰", "😎", "🤔", "😢", "😮", "🙏", "👏", "💙", "❤️", "🔥", "✨", "🌿", "☕", "📖", "🎶", "🌙", "☀️", "🌸", "🎉", "👍", "💡")
val FEELINGS = listOf("😊 سعيد", "🥰 ممتن", "🤩 متحمس", "😢 حزين", "😴 متعب", "🌟 متفائل", "😌 مرتاح", "🤔 يفكّر")
/** VIS: المفتاح → (الاسم، الأيقونة) */
val VIS = linkedMapOf("public" to ("عام" to "globe"), "followers" to ("المتابعون" to "users"), "me" to ("أنا فقط" to "lock"))
const val WEB_BASE = "https://almsharbash.github.io/gogo1982/"

fun toneOf(id: String): Int {
    var h = 0L
    for (ch in id) h = (h * 31 + ch.code) and 0xFFFFFFFFL
    return (h % TONES.size).toInt()
}

data class User(
    val id: String, val name: String, val handle: String, val bio: String = "",
    val avatar: String? = null, val cover: String? = null, val coverI: Int? = null,
    val joined: Long = 0, val founder: Boolean = false, val verified: Boolean = false,
    val work: String = "", val city: String = "",
)

data class PollOpt(val t: String, val votes: Int)
data class Poll(val options: List<PollOpt>, val myVote: Int?)

data class Post(
    val id: String, val authorId: String, val text: String, val bg: Int?, val feeling: String,
    val poll: Poll?, val repostOf: String?, val createdAt: Long, val edited: Boolean,
    val visibility: String, val commentsOff: Boolean, val reactions: Map<String, Int>,
    val myReaction: String?, val groupId: String?, val saved: Boolean, val cc: Int,
    val hasImg: Boolean, val vid: Boolean, val vdur: Int, val ghost: Boolean = false,
) {
    val rxTotal get() = reactions.values.sum()
}

data class Comment(
    val id: String, val authorId: String, val text: String, val at: Long, val likes: Int,
    val liked: Boolean, val parentId: String?, val edited: Boolean, val hasAudio: Boolean, val dur: Int,
)

/** COVERS (linear-gradient 120deg) — تقريب لنقاط التوقف */
val COVERS: List<List<Long>> = listOf(
    listOf(0xFF3C8DE6, 0xFF16407C), listOf(0xFF16407C, 0xFFB38A3F), listOf(0xFF5FB0F5, 0xFF2563B0, 0xFF0F2D5C),
    listOf(0xFF1F9D8A, 0xFF2563B0), listOf(0xFF7A5FC7, 0xFF2F78D0), listOf(0xFF0F2D5C, 0xFF3C8DE6, 0xFFF4B942),
)
val REL = listOf("", "غير مرتبط", "في علاقة", "مخطوب/ة", "متزوج/ة", "الأمر معقّد")
val GENDERS = listOf("", "ذكر", "أنثى", "أفضّل عدم الذكر")
