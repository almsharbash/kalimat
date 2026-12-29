package com.kalimat.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

private fun JsonElement?.obj() = this as? JsonObject
private fun JsonElement?.arr() = this as? JsonArray
private fun JsonElement?.s(): String? = (this as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull
private fun JsonElement?.i(): Int = (this as? JsonPrimitive)?.let { it.intOrNull ?: it.doubleOrNull?.toInt() } ?: 0
private fun JsonElement?.l(): Long = (this as? JsonPrimitive)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() } ?: 0L
private fun JsonElement?.b(): Boolean = (this as? JsonPrimitive)?.booleanOrNull ?: false

/** مستودع البيانات: يعادل state.users / state.posts / ingestPost / sUser في الأصل. */
data class UserStats(val followers: Int = 0, val following: Int? = null, val posts: Int? = null, val friends: Int? = null)

/** تفاصيل ملفي المحلية فقط (education/relation/…): الخادم يخزّن work و city فقط، كما في الأصل */
data class About(
    val education: String = "", val hometown: String = "", val relation: String = "", val gender: String = "",
    val birthday: String = "", val website: String = "", val detailsVis: String = "public",
    val showBirthday: Boolean = true, val showEmail: Boolean = false,
)

data class Notif(val id: String, val type: String, val userId: String, val postId: String?, val at: Long, val read: Boolean)
data class Ann(val id: String, val title: String, val text: String, val link: String?, val until: Long = 0)
data class ModReport(val postId: String, val authorName: String, val authorHandle: String, val excerpt: String, val hasImage: Boolean, val reasons: Map<String, Int>, val count: Int, val status: String, val at: Long)
data class ModLogItem(val at: Long, val text: String)

data class Msg(val id: String, val from: String, val to: String, val text: String, val hasImg: Boolean, val hasAudio: Boolean, val dur: Int, val at: Long)

data class Group(val id: String, val name: String, val about: String, val members: Int, val joined: Boolean, val role: String, val owner: String?)

data class Story(val id: String, val authorId: String, val text: String, val bg: Int, val hasImg: Boolean, val createdAt: Long)

class KalimatRepo(context: Context, private val api: ApiClient, private val session: SessionStore) {
    private val prefs = context.getSharedPreferences("kalimat-local", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val appContext = context.applicationContext

    val users = MutableStateFlow<Map<String, User>>(emptyMap())
    private val postMap = LinkedHashMap<String, Post>()
    val posts = MutableStateFlow<List<Post>>(emptyList())
    val comments = MutableStateFlow<Map<String, List<Comment>>>(emptyMap())
    val followed = MutableStateFlow<Set<String>>(emptySet())
    val feedNext = MutableStateFlow<String?>(null)
    val syncing = MutableStateFlow(false)
    val loadingPost = MutableStateFlow<String?>(null)
    /** حالة الصداقة لكل مستخدم: friends / in / out (u.fr) */
    val fr = MutableStateFlow<Map<String, String>>(emptyMap())
    val stats = MutableStateFlow<Map<String, UserStats>>(emptyMap())
    val notifs = MutableStateFlow<List<Notif>>(emptyList())
    val announce = MutableStateFlow<List<Ann>>(emptyList())
    val blocked = MutableStateFlow<Set<String>>(emptySet())
    val muted = MutableStateFlow(readSet("muted-" + session.account.value?.id))
    val chats = MutableStateFlow<Map<String, List<Msg>>>(emptyMap())
    val readUp = MutableStateFlow<Map<String, Long>>(emptyMap())
    val chatRead = MutableStateFlow<Map<String, Long>>(emptyMap())
    private var msgSince = 0L
    private val chatCut = HashMap<String, Long>()
    private val srvRead = HashMap<String, Long>()
    val groups = MutableStateFlow<Map<String, Group>>(emptyMap())
    val groupsMine = MutableStateFlow<List<String>>(emptyList())
    val groupsMore = MutableStateFlow<List<String>>(emptyList())
    val groupsLoaded = MutableStateFlow(false)
    val groupMissing = MutableStateFlow<String?>(null)
    val stories = MutableStateFlow<List<Story>>(emptyList())
    val viewedStories = MutableStateFlow(readSet("viewed-stories"))
    private val reelPosts = LinkedHashMap<String, Post>()
    var reelsOld: Long = 0
    val reelsMore = MutableStateFlow(false)
    val modReports = MutableStateFlow<List<ModReport>>(emptyList())
    val modLog = MutableStateFlow<List<ModLogItem>>(emptyList())
    val modStats = MutableStateFlow<Map<String, Int>>(emptyMap())
    val modOv = MutableStateFlow<Map<String, Int>?>(null)
    val modTeam = MutableStateFlow<List<String>>(emptyList())
    val modRemoved = MutableStateFlow<Set<String>>(emptySet())
    val myTone = MutableStateFlow(prefs.getInt("myTone", -1).takeIf { it >= 0 })

    /** المنشورات المخفية محلياً (state.hidden) وعدّاد المشاهدات المحلي (p.views) */
    val hidden = MutableStateFlow(readSet("hidden"))
    val views = MutableStateFlow(readViews())
    private val seen = HashSet<String>()

    val meId get() = session.account.value?.id.orEmpty()

    private fun readSet(k: String): Set<String> =
        (runCatching { json.parseToJsonElement(prefs.getString(k, "[]")!!) as JsonArray }.getOrNull() ?: JsonArray(emptyList())).mapNotNull { it.s() }.toSet()

    private fun readViews(): Map<String, Int> =
        runCatching { (json.parseToJsonElement(prefs.getString("views", "{}")!!) as JsonObject).mapValues { it.value.i() } }.getOrDefault(emptyMap())

    fun hide(pid: String) {
        hidden.update { it + pid }
        prefs.edit().putString("hidden", buildJsonArray { hidden.value.forEach { add(JsonPrimitive(it)) } }.toString()).apply()
    }

    /** IntersectionObserver(0.6) في الأصل: مشاهدة واحدة لكل منشور في الجلسة لغير منشوراتي */
    fun markSeen(p: Post) {
        if (p.authorId == meId || !seen.add(p.id)) return
        views.update { it + (p.id to ((it[p.id] ?: 0) + 1)) }
        prefs.edit().putString("views", JsonObject(views.value.mapValues { JsonPrimitive(it.value) }).toString()).apply()
    }

    fun clearAll() {
        users.value = emptyMap(); postMap.clear(); reelPosts.clear(); stories.value = emptyList(); posts.value = emptyList(); comments.value = emptyMap()
        followed.value = emptySet(); feedNext.value = null; seen.clear(); fr.value = emptyMap(); stats.value = emptyMap(); notifs.value = emptyList(); groups.value = emptyMap(); groupsMine.value = emptyList(); groupsMore.value = emptyList(); groupsLoaded.value = false; chats.value = emptyMap(); readUp.value = emptyMap(); chatRead.value = emptyMap(); msgSince = 0; chatCut.clear(); srvRead.clear(); announce.value = emptyList(); modReports.value = emptyList(); modRemoved.value = emptySet(); blocked.value = emptySet(); muted.value = emptySet()
    }

    // ---------------- ingest ----------------
    fun sUser(a: JsonObject?): String {
        if (a == null) return ""
        val id = a["id"].s() ?: return ""
        users.update { map ->
            val old = map[id]
            val u = User(
                id = id,
                name = a["name"].s()?.takeIf { it.isNotEmpty() } ?: old?.name?.takeIf { it.isNotEmpty() } ?: "عضو",
                handle = a["handle"].s()?.takeIf { it.isNotEmpty() } ?: old?.handle?.takeIf { it.isNotEmpty() } ?: id,
                bio = if (a.containsKey("bio")) a["bio"].s().orEmpty().take(160) else old?.bio.orEmpty(),
                avatar = if (a.containsKey("avatar")) a["avatar"].s()?.takeIf(::imgOk) else old?.avatar,
                cover = if (a.containsKey("cover")) a["cover"].s()?.takeIf(::imgOk) else old?.cover,
                coverI = if (a["coverI"].s() != null) a["coverI"].i() % 6 else old?.coverI,
                joined = a["joined"].l().takeIf { it > 0 } ?: old?.joined ?: 0,
                founder = if (a.containsKey("founder")) a["founder"].b() else old?.founder ?: false,
                verified = if (a.containsKey("official")) a["official"].b() else old?.verified ?: false,
                work = if (a.containsKey("work")) a["work"].s().orEmpty() else old?.work.orEmpty(),
                city = if (a.containsKey("city")) a["city"].s().orEmpty() else old?.city.orEmpty(),
            )
            map + (id to u)
        }
        return id
    }

    private fun imgOk(x: String) = Regex("^data:image/(png|jpeg|webp);base64,").containsMatchIn(x)

    private fun put(p: Post) { postMap[p.id] = p }

    fun ingestPost(sp: JsonObject?): Post? {
        val id = sp?.get("id").s() ?: return null
        val authorId = sUser(sp["author"].obj())
        val prev = postMap[id]
        var repostOf: String? = null
        val r = sp["repostOf"].obj()
        if (r != null && r["id"].s() != null && !r["missing"].b()) {
            val rid = r["id"].s()!!
            repostOf = rid
            if (!postMap.containsKey(rid)) put(stub(rid, r))
        }
        val pl = sp["poll"].obj()
        val poll = pl?.let {
            val opts = it["options"].arr()?.map { o -> o.s().orEmpty() } ?: emptyList()
            val votes = it["votes"].arr()?.map { v -> v.i() } ?: emptyList()
            val o = opts.filter { t -> t.isNotBlank() }.take(4).mapIndexed { i, t -> PollOpt(t.take(60), votes.getOrElse(i) { 0 }) }
            val mine = it["mine"].s()?.let { _ -> it["mine"].i() }
            if (o.size < 2) null else Poll(o, mine?.takeIf { m -> m in o.indices })
        }
        val rx = RX.keys.associateWith { 0 }.toMutableMap()
        sp["reactions"].obj()?.forEach { (k, v) -> if (k in rx) rx[k] = v.i() }
        val bg = sp["bg"].s()?.let { sp["bg"].i() }?.takeIf { it in STORY_BG.indices }
        val my = sp["myReaction"].s()?.takeIf { it in RX }
        val o = Post(
            id = id, authorId = authorId, text = sp["text"].s().orEmpty(), bg = bg,
            feeling = sp["feeling"].s()?.takeIf { it in FEELINGS }.orEmpty(), poll = poll, repostOf = repostOf,
            createdAt = sp["createdAt"].l().takeIf { it > 0 } ?: System.currentTimeMillis(), edited = sp["edited"].b(),
            visibility = sp["visibility"].s()?.takeIf { it in VIS } ?: "public", commentsOff = sp["commentsOff"].b(),
            reactions = rx, myReaction = my, groupId = sp["groupId"].s(),
            saved = if (sp.containsKey("saved")) sp["saved"].b() else prev?.saved ?: false,
            cc = sp["comments"].i(), hasImg = sp["hasImg"].b(), vid = sp["vid"].let { v -> v != null && v !is JsonNull && !(v is JsonPrimitive && (v.contentOrNull in listOf("", "0", "false"))) },
            vdur = sp["vdur"].i(),
        )
        put(o)
        if (o.vid) reelPosts[o.id] = o
        return o
    }

    private fun stub(rid: String, r: JsonObject) = Post(
        id = rid, authorId = sUser(r["author"].obj()), text = r["text"].s().orEmpty(), bg = r["bg"].s()?.let { r["bg"].i() }?.takeIf { it in STORY_BG.indices },
        feeling = "", poll = null, repostOf = null, createdAt = r["createdAt"].l().takeIf { it > 0 } ?: System.currentTimeMillis(),
        edited = false, visibility = "public", commentsOff = false, reactions = RX.keys.associateWith { 0 },
        myReaction = null, groupId = null, saved = false, cc = 0, hasImg = false, vid = false, vdur = 0, ghost = true,
    )

    private fun publishPosts() { posts.value = postMap.values.toList() }

    // ---------------- visibility (canSee / canSeeFeed) ----------------
    fun canSee(p: Post, blocked: Set<String> = emptySet()): Boolean {
        if (p.ghost) return false
        if (p.id in hidden.value || p.id in modRemoved.value || p.authorId in blocked || p.authorId in this.blocked.value) return false
        if (p.authorId == meId) return true
        if (p.visibility == "me") return false
        if (p.visibility == "followers" && p.authorId !in followed.value) return false
        return true
    }

    // ---------------- sync ----------------
    private fun token() = session.account.value?.token

    suspend fun syncAll(quiet: Boolean = true) {
        val acc = session.account.value ?: return
        if (syncing.value) return
        syncing.value = true
        try {
            val f = api.call("/api/feed?limit=50", token = acc.token)
            val fg = runCatching { api.call("/api/users/${enc(acc.handle)}/following", token = acc.token) }.getOrNull()
            val fr = runCatching { api.call("/api/users/${enc(acc.handle)}/followers", token = acc.token) }.getOrNull()
            val sg = runCatching { api.call("/api/suggest", token = acc.token) }.getOrNull()
            val frs = runCatching { api.call("/api/friends", token = acc.token) }.getOrNull()
            if (session.account.value?.id != acc.id) return
            val old = postMap.values.toList()
            postMap.clear()
            f["posts"].arr()?.forEach { ingestPost(it.obj()) }
            old.filter { (it.saved || it.groupId != null) && !it.ghost && !postMap.containsKey(it.id) }.forEach { put(it) }
            // مرجع يتيم: أعد المنشورات الأصلية للمعاد نشرها إن لم تعد موجودة
            old.filter { it.ghost && !postMap.containsKey(it.id) }.forEach { put(it) }
            reelPosts.values.forEach { if (!postMap.containsKey(it.id)) put(it) }
            publishPosts()
            feedNext.value = f["next"].s()
            fg?.get("users")?.arr()?.let { a -> followed.value = a.map { sUser(it.obj()) }.toSet() }
            sg?.get("users")?.arr()?.forEach { sUser(it.obj()) }
            frs?.let { ingestFriends(it) }
            runCatching { syncNotifs() }; runCatching { syncBlocks() }; runCatching { syncAnnounce() }; runCatching { syncMessages() }; runCatching { syncStories() }; runCatching { syncMod(false) }
            fr?.get("users")?.arr()?.forEach { sUser(it.obj()) }
        } finally {
            syncing.value = false
        }
    }

    suspend fun loadMore() {
        val acc = session.account.value ?: return
        val next = feedNext.value ?: return
        val j = api.call("/api/feed?limit=50&before=$next", token = acc.token)
        j["posts"].arr()?.forEach { ingestPost(it.obj()) }
        feedNext.value = j["next"].s()
        publishPosts()
    }

    suspend fun loadPost(id: String) {
        val acc = session.account.value ?: return
        loadingPost.value = id
        try {
            val j = api.call("/api/posts/${enc(id)}", token = acc.token)
            ingestPost(j["post"].obj()); publishPosts()
        } finally { if (loadingPost.value == id) loadingPost.value = null }
    }

    suspend fun loadComments(pid: String) {
        val acc = session.account.value ?: return
        val j = api.call("/api/posts/${enc(pid)}/comments", token = acc.token)
        val list = j["comments"].arr()?.mapNotNull { e ->
            val c = e.obj() ?: return@mapNotNull null
            Comment(
                id = c["id"].s() ?: return@mapNotNull null, authorId = sUser(c["author"].obj()), text = c["text"].s().orEmpty(),
                at = c["createdAt"].l(), likes = c["likes"].i(), liked = c["liked"].b(), parentId = c["parentId"].s(),
                edited = c["edited"].b(), hasAudio = c["hasAudio"].b(), dur = c["dur"].i(),
            )
        } ?: emptyList()
        comments.update { it + (pid to list) }
        postMap[pid]?.let { put(it.copy(cc = list.size)); publishPosts() }
    }

    private fun enc(s: String) = java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    // ---------------- actions (تفاؤلية مع تراجع عند الفشل) ----------------
    private fun mutate(pid: String, f: (Post) -> Post) { postMap[pid]?.let { put(f(it)); publishPosts() } }

    suspend fun react(pid: String, typeIn: String) {
        val acc = session.account.value ?: return
        val p = postMap[pid] ?: return
        val type = if (typeIn == p.myReaction) null else typeIn
        val snap = p
        val r = p.reactions.toMutableMap()
        p.myReaction?.let { r[it] = maxOf(0, (r[it] ?: 0) - 1) }
        if (type != null) r[type] = (r[type] ?: 0) + 1
        mutate(pid) { it.copy(reactions = r, myReaction = type) }
        try {
            val j = api.call("/api/posts/${enc(pid)}/react", buildJsonObject { if (type == null) put("kind", JsonNull) else put("kind", type) }, acc.token)
            ingestPost(j["post"].obj()); publishPosts()
        } catch (x: ApiException) { mutate(pid) { snap }; throw x }
    }

    suspend fun vote(pid: String, i: Int) {
        val acc = session.account.value ?: return
        val p = postMap[pid] ?: return
        val pl = p.poll ?: return
        if (pl.myVote == i) return
        val opts = pl.options.mapIndexed { k, o ->
            when (k) { pl.myVote -> o.copy(votes = maxOf(0, o.votes - 1)); i -> o.copy(votes = o.votes + 1); else -> o }
        }
        mutate(pid) { it.copy(poll = Poll(opts, i)) }
        try {
            val j = api.call("/api/posts/${enc(pid)}/vote", buildJsonObject { put("opt", i) }, acc.token)
            ingestPost(j["post"].obj()); publishPosts()
        } catch (x: ApiException) { mutate(pid) { it.copy(poll = pl) }; throw x }
    }

    suspend fun toggleSave(pid: String) {
        val acc = session.account.value ?: return
        val p = postMap[pid] ?: return
        val now = !p.saved
        mutate(pid) { it.copy(saved = now) }
        try { api.call("/api/posts/${enc(pid)}/save", token = acc.token, method = if (now) "POST" else "DELETE") }
        catch (x: ApiException) { mutate(pid) { it.copy(saved = !now) }; throw x }
    }

    suspend fun addComment(pid: String, text: String, parentId: String?) {
        val acc = session.account.value ?: return
        api.call("/api/posts/${enc(pid)}/comments", buildJsonObject { put("text", text); if (parentId != null) put("parentId", parentId) }, acc.token)
        loadComments(pid)
    }

    suspend fun likeComment(pid: String, c: Comment) {
        val acc = session.account.value ?: return
        val was = c.liked
        fun set(liked: Boolean, likes: Int) = comments.update { m -> m + (pid to (m[pid] ?: emptyList()).map { if (it.id == c.id) it.copy(liked = liked, likes = likes) else it }) }
        set(!was, maxOf(0, c.likes + if (!was) 1 else -1))
        try {
            val j = api.call("/api/comments/${enc(c.id)}/like", token = acc.token, method = if (was) "DELETE" else "POST")
            set(j["liked"].b(), j["likes"].i())
        } catch (x: ApiException) { set(was, c.likes); throw x }
    }

    suspend fun editComment(pid: String, id: String, text: String) {
        val acc = session.account.value ?: return
        api.call("/api/comments/${enc(id)}", buildJsonObject { put("text", text) }, acc.token, "PATCH")
        loadComments(pid)
    }

    suspend fun deleteComment(pid: String, id: String) {
        val acc = session.account.value ?: return
        api.call("/api/comments/${enc(id)}", token = acc.token, method = "DELETE")
        loadComments(pid)
    }

    suspend fun editPost(pid: String, text: String) = patchPost(pid, buildJsonObject { put("text", text) })

    suspend fun patchPost(pid: String, body: JsonObject): Post? {
        val acc = session.account.value ?: return null
        val j = api.call("/api/posts/${enc(pid)}", body, acc.token, "PATCH")
        val p = ingestPost(j["post"].obj()); publishPosts()
        return p
    }

    suspend fun deletePost(pid: String) {
        val acc = session.account.value ?: return
        api.call("/api/posts/${enc(pid)}", token = acc.token, method = "DELETE")
        postMap.remove(pid); publishPosts()
    }

    suspend fun publish(body: JsonObject): Post? {
        val acc = session.account.value ?: return null
        val j = api.call("/api/posts", body, acc.token)
        val p = ingestPost(j["post"].obj()); publishPosts()
        return p
    }

    suspend fun report(pid: String, reason: String, details: String) {
        val acc = session.account.value ?: return
        api.call("/api/reports", buildJsonObject { put("postId", pid); put("reason", reason); put("details", details) }, acc.token)
        hide(pid)
    }

    suspend fun follow(handle: String, id: String, was: Boolean) {
        val acc = session.account.value ?: return
        followed.update { if (was) it - id else it + id }
        try { api.call("/api/users/${enc(handle)}/follow", token = acc.token, method = if (was) "DELETE" else "POST") }
        catch (x: ApiException) { followed.update { if (was) it + id else it - id }; throw x }
    }


    // ---------------- friends / profile / search ----------------
    fun ingestFriends(j: JsonObject) {
        val m = HashMap<String, String>()
        j["friends"].arr()?.forEach { val id = sUser(it.obj()); if (id != meId && id.isNotEmpty()) m[id] = "friends" }
        j["incoming"].arr()?.forEach { val id = sUser(it.obj()); if (id != meId && id.isNotEmpty()) m[id] = "in" }
        j["outgoing"].arr()?.forEach { val id = sUser(it.obj()); if (id != meId && id.isNotEmpty()) m[id] = "out" }
        fr.value = m
    }

    suspend fun syncFriends() {
        val acc = session.account.value ?: return
        ingestFriends(api.call("/api/friends", token = acc.token))
    }

    /** fr-add / fr-cancel / fr-accept / fr-decline / fr-remove */
    suspend fun friendAction(u: User, a: String) {
        val acc = session.account.value ?: return
        val was = fr.value[u.id].orEmpty()
        val next = when (a) { "fr-add" -> "out"; "fr-accept" -> "friends"; else -> "" }
        val wasF = u.id in followed.value
        fun setFr(v: String) = fr.update { if (v.isEmpty()) it - u.id else it + (u.id to v) }
        setFr(next)
        if (was == "friends" && next.isEmpty()) followed.update { it - u.id }
        try {
            val h = enc(u.handle)
            val r = api.call("/api/friends/$h" + if (a == "fr-accept") "/accept" else "", token = acc.token,
                method = if (a == "fr-add" || a == "fr-accept") "POST" else "DELETE")
            val v = r["fr"].s().orEmpty()
            setFr(v)
            if (v == "friends") followed.update { it + u.id }
            ToastBus_show(when (a) {
                "fr-add" -> if (v == "friends") "أصبحتما صديقين مع ${u.name}" else "أُرسل طلب الصداقة"
                "fr-cancel" -> "أُلغي الطلب"; "fr-accept" -> "أصبحتما صديقين مع ${u.name}"
                "fr-decline" -> "رُفض الطلب"; else -> "أُزيلت الصداقة"
            })
            runCatching { syncFriends() }
        } catch (x: ApiException) {
            setFr(was); followed.update { if (wasF) it + u.id else it - u.id }; throw x
        }
    }

    /** syncProfile(handle) */
    suspend fun syncProfile(handle: String) {
        val acc = session.account.value ?: return
        val hh = enc(handle)
        val pu = api.call("/api/users/$hh", token = acc.token)
        val pp = api.call("/api/users/$hh/posts", token = acc.token)
        val uo = pu["user"].obj() ?: return
        val id = sUser(uo)
        stats.update { it + (id to UserStats(uo["followers"].i(), uo["following"].s()?.let { _ -> uo["following"].i() }, uo["posts"].s()?.let { _ -> uo["posts"].i() }, uo["friends"].s()?.let { _ -> uo["friends"].i() })) }
        if (id != meId) {
            followed.update { if (uo["followed"].b()) it + id else it - id }
            val v = uo["fr"].s().orEmpty()
            fr.update { if (v.isEmpty()) it - id else it + (id to v) }
        }
        pp["posts"].arr()?.forEach { ingestPost(it.obj()) }
        publishPosts()
    }

    /** البحث عن بعد (بحث/وسم) — النتائج تُدمج في users/posts */
    suspend fun searchRemote(q: String) {
        val acc = session.account.value ?: return
        if (q.removePrefix("#").length < 2) return
        if (q.startsWith("#")) {
            val j = api.call("/api/feed?limit=50&tag=" + enc(q.drop(1)), token = acc.token)
            j["posts"].arr()?.forEach { ingestPost(it.obj()) }
        } else {
            val j = api.call("/api/search?q=" + enc(q), token = acc.token)
            j["users"].arr()?.forEach { sUser(it.obj()) }
            j["posts"].arr()?.forEach { ingestPost(it.obj()) }
        }
        publishPosts()
    }

    /** pushProfile(fields): PATCH /api/me */
    suspend fun pushProfile(fields: JsonObject) {
        val acc = session.account.value ?: return
        val j = api.call("/api/me", fields, acc.token, "PATCH")
        val u = j["user"].obj() ?: return
        sUser(u); session.updateUser(u)
    }

    val about = MutableStateFlow(readAbout())
    private fun readAbout(): About {
        val o = runCatching { json.parseToJsonElement(prefs.getString("about-" + session.account.value?.id, "{}")!!) as JsonObject }.getOrNull() ?: return About()
        return About(o["education"].s().orEmpty(), o["hometown"].s().orEmpty(), o["relation"].s().orEmpty(), o["gender"].s().orEmpty(),
            o["birthday"].s().orEmpty(), o["website"].s().orEmpty(), o["detailsVis"].s()?.takeIf { it in VIS } ?: "public",
            o["showBirthday"]?.let { it.b() } ?: true, o["showEmail"].b())
    }
    fun reloadAbout() { about.value = readAbout() }
    fun saveAbout(a: About) {
        about.value = a
        prefs.edit().putString("about-$meId", buildJsonObject {
            put("education", a.education); put("hometown", a.hometown); put("relation", a.relation); put("gender", a.gender)
            put("birthday", a.birthday); put("website", a.website); put("detailsVis", a.detailsVis)
            put("showBirthday", a.showBirthday); put("showEmail", a.showEmail)
        }.toString()).apply()
    }

    fun setMyTone(t: Int) { prefs.edit().putInt("myTone", t).apply(); myTone.value = t }

    // قوائم محلية: عمليات البحث الأخيرة و"أشخاص قد تعرفهم" المحذوفة (klm-recent-*, klm-pykdel-*)
    private fun uk() = meId
    fun recents(): List<String> = readList("recent-" + uk())
    fun recentAdd(q: String): List<String> {
        val t = q.trim(); if (t.length < 2) return recents()
        val r = (listOf(t) + recents().filter { it != t }).take(8)
        writeList("recent-" + uk(), r); return r
    }
    fun recentDel(q: String): List<String> { val r = recents().filter { it != q }; writeList("recent-" + uk(), r); return r }
    fun recentClear() = writeList("recent-" + uk(), emptyList())
    fun pykGone(): List<String> = readList("pykdel-" + uk())
    fun pykDel(id: String) { writeList("pykdel-" + uk(), pykGone() + id) }
    private fun readList(k: String): List<String> =
        (runCatching { json.parseToJsonElement(prefs.getString(k, "[]")!!) as JsonArray }.getOrNull() ?: JsonArray(emptyList())).mapNotNull { it.s() }
    private fun writeList(k: String, l: List<String>) { prefs.edit().putString(k, JsonArray(l.map { JsonPrimitive(it) }).toString()).apply() }

    private fun ToastBus_show(m: String) = com.kalimat.app.ui.common.ToastBus.show(m)


    // ---------------- notifications / blocks / announcements / saved ----------------
    suspend fun syncNotifs() {
        val acc = session.account.value ?: return
        val j = api.call("/api/notifs", token = acc.token)
        notifs.value = j["notifs"].arr()?.mapNotNull { e ->
            val n = e.obj() ?: return@mapNotNull null
            Notif(n["id"].s() ?: return@mapNotNull null, n["type"].s().orEmpty(), sUser(n["actor"].obj()), n["postId"].s(), n["at"].l(), n["read"].b())
        } ?: emptyList()
    }

    suspend fun syncBlocks() {
        val acc = session.account.value ?: return
        val j = api.call("/api/blocks", token = acc.token)
        blocked.value = j["users"].arr()?.map { sUser(it.obj()) }?.filter { it.isNotEmpty() && it != meId }?.toSet() ?: emptySet()
    }

    suspend fun syncAnnounce() {
        val acc = session.account.value ?: return
        val j = api.call("/api/announce", token = acc.token)
        announce.value = j["items"].arr()?.mapNotNull { e ->
            val a = e.obj() ?: return@mapNotNull null
            Ann(a["id"].s() ?: return@mapNotNull null, a["title"].s().orEmpty(), a["text"].s().orEmpty(), a["link"].s(), a["until"].l())
        } ?: emptyList()
    }

    suspend fun syncSaved() {
        val acc = session.account.value ?: return
        val j = api.call("/api/saved", token = acc.token)
        j["posts"].arr()?.forEach { ingestPost(it.obj()) }
        publishPosts()
    }

    fun annSeen(): Set<String> = readSet("annseen-$meId")
    fun annClose(id: String) { prefs.edit().putString("annseen-$meId", JsonArray((annSeen() + id).map { JsonPrimitive(it) }).toString()).apply() ; announce.update { it.toList() } }

    suspend fun markRead(ids: List<String>?) {
        val acc = session.account.value ?: return
        notifs.update { l -> l.map { if (ids == null || it.id in ids) it.copy(read = true) else it } }
        runCatching { api.call("/api/notifs/read", if (ids == null) buildJsonObject { } else buildJsonObject { put("ids", JsonArray(ids.map { JsonPrimitive(it) })) }, acc.token) }
    }
    suspend fun deleteNotif(id: String) {
        val acc = session.account.value ?: return
        notifs.update { l -> l.filter { it.id != id } }
        runCatching { api.call("/api/notifs/" + enc(id), token = acc.token, method = "DELETE") }
    }
    suspend fun clearNotifs() {
        val acc = session.account.value ?: return
        notifs.value = emptyList()
        runCatching { api.call("/api/notifs", token = acc.token, method = "DELETE") }
    }
    suspend fun toggleNotifGroup(group: String): Boolean {
        val acc = session.account.value ?: return false
        val off = acc.notifOff.toMutableList()
        val wasOff = group in off
        if (wasOff) off.remove(group) else off.add(group)
        val j = api.call("/api/me", buildJsonObject { put("notifOff", JsonArray(off.map { JsonPrimitive(it) })) }, acc.token, "PATCH")
        j["user"].obj()?.let { session.updateUser(it) }
        return !wasOff
    }


    // ---------------- mute / block / account ----------------
    fun reloadMuted() { muted.value = readSet("muted-$meId") }
    fun toggleMute(id: String): Boolean {
        val now = id !in muted.value
        muted.update { if (now) it + id else it - id }
        prefs.edit().putString("muted-$meId", JsonArray(muted.value.map { JsonPrimitive(it) }).toString()).apply()
        return now
    }
    /** canSeeFeed(p): غير مجموعة، مرئي، وليس من مكتوم */
    fun canSeeFeed(p: Post) = p.groupId == null && canSee(p) && p.authorId !in muted.value

    suspend fun block(u: User) {
        val acc = session.account.value ?: return
        api.call("/api/blocks/" + enc(u.id), token = acc.token, method = "POST")
        blocked.update { it + u.id }
        followed.update { it - u.id }
    }
    suspend fun unblock(id: String) {
        val acc = session.account.value ?: return
        api.call("/api/blocks/" + enc(id), token = acc.token, method = "DELETE")
        blocked.update { it - id }
    }

    suspend fun changePassword(cur: String, np: String) {
        val acc = session.account.value ?: return
        api.call("/api/me/password", buildJsonObject {
            put("pw", com.kalimat.app.util.Pbkdf2.derivePw(cur, acc.email)); put("newPw", com.kalimat.app.util.Pbkdf2.derivePw(np, acc.email))
        }, acc.token)
    }
    suspend fun requestEmailChange(newEmail: String, cur: String) {
        val acc = session.account.value ?: return
        api.call("/api/me/email", buildJsonObject { put("newEmail", newEmail); put("pw", com.kalimat.app.util.Pbkdf2.derivePw(cur, acc.email)) }, acc.token)
    }
    suspend fun verifyEmailChange(newEmail: String, code: String, cur: String) {
        val acc = session.account.value ?: return
        api.call("/api/me/email/verify", buildJsonObject {
            put("newEmail", newEmail); put("code", code)
            put("pw", com.kalimat.app.util.Pbkdf2.derivePw(cur, acc.email)); put("newPw", com.kalimat.app.util.Pbkdf2.derivePw(cur, newEmail))
        }, acc.token)
        session.updateUser(buildJsonObject { put("email", newEmail) })
    }
    suspend fun deleteAccount(pw: String) {
        val acc = session.account.value ?: return
        api.call("/api/me", buildJsonObject { put("pw", com.kalimat.app.util.Pbkdf2.derivePw(pw, acc.email)) }, acc.token, "DELETE")
    }
    /** نسخة JSON من بياناتي المحمّلة (منشوراتي والمحفوظات) */
    fun exportJson(): String {
        val me = users.value[meId]
        return JsonObject(mapOf(
            "exportedAt" to JsonPrimitive(System.currentTimeMillis()),
            "user" to (session.account.value?.raw ?: JsonObject(emptyMap())),
            "posts" to JsonArray(postMap.values.filter { it.authorId == meId && !it.ghost }.map { p ->
                buildJsonObject { put("id", p.id); put("text", p.text); put("createdAt", p.createdAt); put("visibility", p.visibility) } }),
            "savedIds" to JsonArray(postMap.values.filter { it.saved }.map { JsonPrimitive(it.id) }),
            "name" to JsonPrimitive(me?.name.orEmpty()),
        )).toString()
    }
    /** help-team: يجلب الحساب الرسمي kalimat1 */
    suspend fun openOfficial(): String? {
        val acc = session.account.value ?: return null
        val j = api.call("/api/users/kalimat1", token = acc.token)
        return sUser(j["user"].obj()).ifEmpty { null }
    }


    // ---------------- messages ----------------
    suspend fun syncMessages(): Boolean {
        val acc = session.account.value ?: return false
        val j = api.call("/api/messages?since=" + maxOf(0L, msgSince - 1), token = acc.token)
        j["users"].arr()?.forEach { sUser(it.obj()) }
        var chg = false
        val cur = chats.value.toMutableMap()
        j["messages"].arr()?.forEach { e ->
            val m = e.obj() ?: return@forEach
            val id = m["id"].s() ?: return@forEach
            val from = m["from"].s().orEmpty(); val to = m["to"].s().orEmpty(); val at = m["at"].l()
            val other = if (from == acc.id) to else from
            if (!users.value.containsKey(other)) return@forEach
            if (at <= (chatCut[other] ?: 0L)) return@forEach
            val arr = cur[other] ?: emptyList()
            if (arr.none { it.id == id }) {
                cur[other] = (arr + Msg(id, from, to, m["text"].s().orEmpty(), m["hasImg"].b(), m["hasAudio"].b(), m["dur"].i(), at)).sortedBy { it.at }
                chg = true
            }
            if (at > msgSince) msgSince = at
        }
        if (chg) chats.value = cur
        j["reads"].obj()?.let { r ->
            val nr = r.mapValues { it.value.l() }
            if (nr != readUp.value) { readUp.value = nr; chg = true }
        }
        return chg
    }

    fun lastRead(id: String) = chatRead.value[id] ?: 0L
    fun markChatOpen(id: String) { chatRead.update { it + (id to System.currentTimeMillis()) } }
    fun unreadIn(id: String) = (chats.value[id] ?: emptyList()).count { it.from != meId && it.at > lastRead(id) }
    fun unreadChats(): Int = chats.value.keys.filter { it !in blocked.value }.sumOf { unreadIn(it) }

    suspend fun markReadSrv(id: String) {
        val acc = session.account.value ?: return
        val lastIn = (chats.value[id] ?: emptyList()).filter { it.from != meId }.maxOfOrNull { it.at } ?: 0L
        if (lastIn == 0L || (srvRead[id] ?: 0L) >= lastIn) return
        srvRead[id] = lastIn
        try { api.call("/api/messages/read", buildJsonObject { put("from", id) }, acc.token) } catch (x: Exception) { srvRead[id] = 0 }
    }

    suspend fun sendMessage(to: String, text: String, img: String?, audio: String?, dur: Int): Boolean {
        val acc = session.account.value ?: return false
        val j = api.call("/api/messages", buildJsonObject {
            put("to", to); put("text", text)
            if (img != null) put("img", img) else put("img", JsonNull)
            if (audio != null) put("audio", audio) else put("audio", JsonNull)
            put("dur", dur)
        }, acc.token)
        val m = j["message"].obj() ?: return false
        val id = m["id"].s() ?: return false
        val msg = Msg(id, acc.id, to, text, img != null, audio != null, m["dur"].i(), m["at"].l())
        chats.update { it + (to to ((it[to] ?: emptyList()) + msg)) }
        if (img != null) MediaCache.putUri("msg:$id", img)
        if (audio != null) MediaCache.putRaw("msg:$id", audio)
        if (msg.at > msgSince) msgSince = msg.at
        markChatOpen(to)
        return true
    }

    suspend fun deleteMessage(peer: String, id: String) {
        val acc = session.account.value ?: return
        runCatching { api.call("/api/messages/" + enc(id), token = acc.token, method = "DELETE") }
        chats.update { it + (peer to (it[peer] ?: emptyList()).filter { m -> m.id != id }) }
    }

    fun clearChat(id: String) {
        chatCut[id] = System.currentTimeMillis()
        chats.update { it - id }
    }


    // ---------------- groups ----------------
    private fun gAdd(g: JsonObject?): String? {
        val id = g?.get("id").s() ?: return null
        val grp = Group(id, g["name"].s().orEmpty(), g["about"].s().orEmpty(), g["members"].i(), g["joined"].b(), g["role"].s().orEmpty(), g["owner"].s())
        groups.update { it + (id to grp) }
        return id
    }

    suspend fun syncGroups() {
        val acc = session.account.value ?: return
        val j = api.call("/api/groups", token = acc.token)
        groupsMine.value = j["mine"].arr()?.mapNotNull { gAdd(it.obj()) } ?: emptyList()
        groupsMore.value = j["more"].arr()?.mapNotNull { gAdd(it.obj()) } ?: emptyList()
        groupsLoaded.value = true
    }

    suspend fun loadGroup(id: String) {
        val acc = session.account.value ?: return
        try {
            val gi = api.call("/api/groups/" + enc(id), token = acc.token)
            val gp = api.call("/api/groups/" + enc(id) + "/posts", token = acc.token)
            gAdd(gi["group"].obj()); sUser(gi["owner"].obj())
            gp["posts"].arr()?.forEach { ingestPost(it.obj()) }
            publishPosts()
            groupMissing.value = null
        } catch (x: ApiException) {
            if (x.status == 404) { groups.update { it - id }; groupMissing.value = id } else throw x
        }
    }

    suspend fun joinGroup(id: String) {
        val acc = session.account.value ?: return
        val j = api.call("/api/groups/" + enc(id) + "/join", buildJsonObject { }, acc.token)
        gAdd(j["group"].obj())
    }
    suspend fun leaveGroup(id: String) {
        val acc = session.account.value ?: return
        val j = api.call("/api/groups/" + enc(id) + "/join", token = acc.token, method = "DELETE")
        gAdd(j["group"].obj())
    }
    suspend fun deleteGroup(id: String) {
        val acc = session.account.value ?: return
        api.call("/api/groups/" + enc(id), token = acc.token, method = "DELETE")
        groups.update { it - id }
        groupsMine.update { it - id }; groupsMore.update { it - id }
        postMap.entries.removeAll { it.value.groupId == id }
        publishPosts()
    }
    suspend fun createGroup(name: String, about: String): String? {
        val acc = session.account.value ?: return null
        val j = api.call("/api/groups", buildJsonObject { put("name", name); put("about", about) }, acc.token)
        return gAdd(j["group"].obj())
    }
    suspend fun postToGroup(gid: String, text: String) {
        val acc = session.account.value ?: return
        val j = api.call("/api/posts", buildJsonObject { put("text", text); put("groupId", gid) }, acc.token)
        ingestPost(j["post"].obj()); publishPosts()
        groups.value[gid]?.let { }  // العدّاد يأتي من الخادم عند التحديث
    }


    // ---------------- stories ----------------
    suspend fun syncStories() {
        val acc = session.account.value ?: return
        val j = api.call("/api/stories", token = acc.token)
        stories.value = j["stories"].arr()?.mapNotNull { e ->
            val x = e.obj() ?: return@mapNotNull null
            Story(x["id"].s() ?: return@mapNotNull null, sUser(x["author"].obj()), x["text"].s().orEmpty(), x["bg"].i().coerceIn(0, STORY_BG.size - 1), x["hasImg"].b(), x["createdAt"].l())
        } ?: emptyList()
    }

    /** activeStories(): آخر ٢٤ ساعة، من أتابعهم وأنا، دون المحظورين والمكتومين */
    fun activeStories(): List<Story> = stories.value.filter {
        System.currentTimeMillis() - it.createdAt < 86_400_000L && it.authorId !in blocked.value && it.authorId !in muted.value &&
            (it.authorId == meId || it.authorId in followed.value)
    }.sortedBy { it.createdAt }

    fun markStoryViewed(id: String) {
        if (id in viewedStories.value) return
        viewedStories.update { it + id }
        prefs.edit().putString("viewed-stories", JsonArray(viewedStories.value.map { JsonPrimitive(it) }).toString()).apply()
    }

    suspend fun postStory(text: String, bg: Int, img: String?) {
        val acc = session.account.value ?: return
        val j = api.call("/api/stories", buildJsonObject { put("text", text); put("bg", bg); if (img != null) put("img", img) else put("img", JsonNull) }, acc.token)
        val x = j["story"].obj() ?: return
        val st = Story(x["id"].s() ?: return, meId, x["text"].s().orEmpty(), x["bg"].i().coerceIn(0, STORY_BG.size - 1), x["hasImg"].b(), x["createdAt"].l())
        stories.update { it + st }
        if (img != null) MediaCache.putUri("story:${st.id}", img)
    }

    suspend fun deleteStory(id: String) {
        val acc = session.account.value ?: return
        stories.update { l -> l.filter { it.id != id } }
        runCatching { api.call("/api/stories/" + enc(id), token = acc.token, method = "DELETE") }
    }

    // ---------------- reels ----------------
    fun reelsAll(): List<Post> = (reelPosts.values + postMap.values.filter { it.vid }).distinctBy { it.id }
        .filter { it.authorId !in blocked.value && !it.ghost }.sortedByDescending { it.createdAt }

    suspend fun syncReels(more: Boolean) {
        val acc = session.account.value ?: return
        val j = api.call("/api/reels" + if (more && reelsOld > 0) "?before=$reelsOld" else "", token = acc.token)
        val ps = j["posts"].arr() ?: JsonArray(emptyList())
        ps.forEach { ingestPost(it.obj()) }
        if (ps.isNotEmpty()) reelsOld = ps.last().obj()?.get("createdAt").l()
        reelsMore.value = ps.size >= 12
        publishPosts()
    }

    /** reelBlob(id): ينزّل المقطع (base64) إلى ملف مؤقت ويُبقي آخر ٦ ملفات */
    suspend fun reelFile(id: String): java.io.File {
        val ctx = appContext
        val dir = java.io.File(ctx.cacheDir, "reels").apply { mkdirs() }
        dir.listFiles()?.firstOrNull { it.name.startsWith("r_" + id.hashCode() + ".") }?.let { it.setLastModified(System.currentTimeMillis()); return it }
        val acc = session.account.value ?: throw ApiException(false, "unauthorized", "", 401)
        val j = api.call("/api/video/" + enc(id), token = acc.token, timeoutMs = 90_000)
        val data = j["data"].s() ?: throw ApiException(false, "http", "تعذّر تحميل المقطع.", 0)
        val mime = j["mime"].s() ?: "video/webm"
        val f = java.io.File(dir, "r_" + id.hashCode() + "." + (if (mime.contains("mp4")) "mp4" else "webm"))
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { f.writeBytes(android.util.Base64.decode(data, android.util.Base64.DEFAULT)) }
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(6)?.forEach { it.delete() }
        return f
    }

    /** رفع الريل: init ثم أجزاء ٦٩٩٩٩٦ حرفاً ثم إنشاء المنشور */
    suspend fun uploadReel(file: java.io.File, dur: Int, mime: String, poster: String, caption: String, onProgress: (Float) -> Unit) {
        val acc = session.account.value ?: return
        val b64 = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { android.util.Base64.encodeToString(file.readBytes(), android.util.Base64.NO_WRAP) }
        val ini = api.call("/api/reels/init", token = acc.token, method = "POST")
        val rid = ini["id"].s() ?: throw ApiException(false, "http", "تعذّر رفع المقطع.", 0)
        val CH = 699_996
        val n = (b64.length + CH - 1) / CH
        for (i in 0 until n) { api.rawPost("/api/reels/up/$rid/$i", b64.substring(i * CH, minOf(b64.length, (i + 1) * CH)), acc.token); onProgress((i + 1f) / n) }
        val j = api.call("/api/reels", buildJsonObject {
            put("id", rid); put("chunks", n); put("dur", dur); put("mime", mime); put("text", caption); put("poster", poster)
            put("visibility", com.kalimat.app.KalimatApp.instance.prefs.defVis); put("commentsOff", !com.kalimat.app.KalimatApp.instance.prefs.defComments)
        }, acc.token)
        val o = ingestPost(j["post"].obj())
        if (o != null) { MediaCache.putUri("post:${o.id}", poster); reelPosts[o.id] = o }
        publishPosts()
    }

    suspend fun addVoiceComment(pid: String, audio: String, dur: Int, parentId: String?) {
        val acc = session.account.value ?: return
        api.call("/api/posts/" + enc(pid) + "/comments", buildJsonObject { put("audio", audio); put("dur", dur); if (parentId != null) put("parentId", parentId) }, acc.token)
        loadComments(pid)
    }


    // ---------------- moderation ----------------
    private val MODACT = mapOf("announce" to "نشر إعلانًا", "announce_stop" to "أوقف إعلانًا", "post_remove" to "أزال منشوراً", "post_restore" to "أعاد منشوراً", "post_dismiss" to "رفض بلاغاً", "post_note" to "أضاف ملاحظة", "mod_add" to "أضاف مشرفاً", "mod_remove" to "أزال مشرفاً", "user_ban" to "أوقف حساباً", "user_unban" to "أعاد حساباً", "comment_remove" to "أزال تعليقاً")

    suspend fun syncMod(full: Boolean) {
        val acc = session.account.value ?: return
        if (!acc.isMod) return
        val tk = acc.token
        val o = api.call("/api/mod/reports", token = tk)
        val dn = if (full) api.call("/api/mod/reports?status=done", token = tk) else null
        val st = if (full) api.call("/api/mod/stats", token = tk) else null
        val lg = if (full) api.call("/api/mod/log", token = tk) else null
        val tm = if (full && acc.isAdmin) api.call("/api/mod/team", token = tk) else null
        val removed = HashSet<String>()
        fun mk(g: JsonObject, open: Boolean): ModReport? {
            val pid = g["postId"].s() ?: return null
            val pp = g["post"].obj()
            val rs = HashMap<String, Int>()
            g["reasons"].arr()?.forEach { r -> val k = r.s().orEmpty(); rs[k] = (rs[k] ?: 0) + 1 }
            if (pp != null && pp["removed"].b()) removed.add(pid)
            val author = pp?.get("author").obj()
            val res = g["resolution"].s()
            return ModReport(pid, author?.get("name").s() ?: "—", author?.get("handle").s().orEmpty(), (pp?.get("text").s().orEmpty()).take(240), false, rs, g["count"].i(),
                if (open) "open" else if (res == "dismissed") "dismissed" else if (res == "restored") "restored" else "removed", g["last"].l())
        }
        val openList = o["reports"].arr()?.mapNotNull { mk(it.obj() ?: return@mapNotNull null, true) } ?: emptyList()
        val doneList = dn?.get("reports").arr()?.mapNotNull { mk(it.obj() ?: return@mapNotNull null, false) } ?: modReports.value.filter { it.status != "open" }
        modReports.value = openList + doneList
        if (full) modRemoved.value = removed else modRemoved.update { it + removed }
        st?.get("stats").obj()?.let { m -> modStats.value = m.mapValues { it.value.i() } }
        lg?.get("log").arr()?.let { a -> modLog.value = a.mapNotNull { e -> e.obj()?.let { l -> ModLogItem(l["at"].l(), l["actor"].s().orEmpty() + ": " + (MODACT[l["action"].s()] ?: l["action"].s().orEmpty())) } }.reversed() }
        tm?.get("team").arr()?.let { a -> modTeam.value = a.mapNotNull { it.obj()?.get("email").s() } }
    }

    suspend fun modAct(pid: String, action: String, note: String = ""): Boolean {
        val acc = session.account.value ?: return false
        api.call("/api/mod/posts/" + enc(pid), buildJsonObject { put("action", action); put("note", note) }, acc.token)
        syncMod(true)
        return true
    }
    suspend fun modOverview() {
        val acc = session.account.value ?: return
        if (!acc.isAdmin) return
        val j = api.call("/api/mod/overview", token = acc.token)
        modOv.value = j["stats"].obj()?.mapValues { it.value.i() }
    }
    suspend fun annPost(title: String, text: String, link: String, days: Int) {
        val acc = session.account.value ?: return
        api.call("/api/mod/announce", buildJsonObject { put("title", title); put("text", text); put("link", link); put("days", days) }, acc.token)
        syncAnnounce()
    }
    suspend fun annStop(id: String) {
        val acc = session.account.value ?: return
        api.call("/api/mod/announce/" + enc(id), token = acc.token, method = "DELETE")
        syncAnnounce()
    }
    suspend fun teamOp(email: String, op: String) {
        val acc = session.account.value ?: return
        api.call("/api/mod/team", buildJsonObject { put("email", email); put("op", op) }, acc.token)
        syncMod(true)
    }

    /** runBackup(): ينسخ كل الجداول على دفعات إلى ملف JSON في ذاكرة التخزين المؤقتة ويعيده */
    suspend fun backup(withVid: Boolean, say: (String) -> Unit): java.io.File {
        val acc = session.account.value ?: throw ApiException(false, "unauthorized", "", 401)
        val tk = acc.token
        val meta = api.call("/api/mod/backup", token = tk)
        val dir = java.io.File(appContext.cacheDir, "exports").apply { mkdirs() }
        val f = java.io.File(dir, "kalimat-backup-" + java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) + ".json")
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            f.bufferedWriter(Charsets.UTF_8).use { w ->
                w.write("{\"app\":\"kalimat\",\"at\":" + System.currentTimeMillis() + ",\"tables\":{")
                var firstT = true
                for (te in meta["tables"].arr() ?: JsonArray(emptyList())) {
                    val t = te.s() ?: continue
                    if (t == "post_video" && !withVid) continue
                    if (!firstT) w.write(","); firstT = false
                    w.write(JsonPrimitive(t).toString() + ":[")
                    var after = 0L; var count = 0; var firstR = true
                    for (i in 0 until 400) {
                        say("جارٍ نسخ: $t ($count)")
                        val r = api.call("/api/mod/backup?t=" + enc(t) + "&after=" + after, token = tk, timeoutMs = 60_000)
                        r["rows"].arr()?.forEach { row -> if (!firstR) w.write(","); firstR = false; w.write(row.toString()); count++ }
                        val nx = r["next"]
                        if (nx == null || nx is JsonNull) break
                        after = nx.l()
                    }
                    w.write("]")
                }
                w.write("}}")
            }
        }
        return f
    }

    fun post(id: String) = postMap[id]
    fun user(id: String): User = users.value[id] ?: User(id, "عضو", id)
}
