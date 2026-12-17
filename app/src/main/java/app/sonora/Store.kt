package app.sonora

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

class UserPlaylist(val id: String, name: String, ids: List<String>) {
    var name by mutableStateOf(name)
    val tracks = mutableStateListOf<String>().apply { addAll(ids) }
}

// Tudo que o usuário faz no app (curtir, seguir, criar playlist...) fica salvo no aparelho.
class AppState(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("sonora", Context.MODE_PRIVATE)
    // Contas ficam só neste aparelho (app de teste, sem servidor). A senha é guardada com hash + sal.
    private val accPrefs = ctx.getSharedPreferences("sonora_accounts", Context.MODE_PRIVATE)
    var email by mutableStateOf(accPrefs.getString("session", "") ?: "")
    val loggedIn: Boolean get() = email.isNotEmpty()
    private val dataKey: String get() = "data_" + email

    var name by mutableStateOf("João")
    var premium by mutableStateOf(false)
    var hadPremium by mutableStateOf(false)
    var plan by mutableStateOf("Mensal")
    var quality by mutableStateOf("Normal")
    var unread by mutableStateOf(3)
    // Tipo de conta: "" (ainda não escolheu), "user" (só ouve) ou "artist" (ouve e publica).
    var accountType by mutableStateOf("")
    var artistGenre by mutableStateOf("Pop")
    val myTracks = mutableStateListOf<Track>()
    val myPosts = mutableStateListOf<Post>()
    val myAlbums = mutableStateListOf<Album>()
    val trackPlays = mutableStateMapOf<String, Int>()
    val playedTracks = mutableStateListOf<String>()
    var lastTrack by mutableStateOf("")
    var lastPos by mutableStateOf(0)
    val isArtist: Boolean get() = accountType == "artist"
    // Selo de verificado: aparece automaticamente, só em conta de artista.
    val isVerifiedArtist: Boolean get() = isArtist
    // Gênero (f, m ou o) decide se aparece "Verificada" ou "Verificado".
    var gender by mutableStateOf("o")
    var about by mutableStateOf("")
    var photo by mutableStateOf("")
    val verifiedWord: String get() = if (gender == "f") "Verificada" else "Verificado"
    val avatarIndex: Int get() = if (photo.isNotEmpty()) CoverStore.artFor(photo) - 1 else 1

    val liked = mutableStateListOf<String>()
    val recents = mutableStateListOf<String>()
    val playlists = mutableStateListOf<UserPlaylist>()
    val savedPlaylists = mutableStateListOf<String>()
    val savedAlbums = mutableStateListOf<String>()
    val followed = mutableStateListOf<String>()
    val downloads = mutableStateListOf<String>()
    val searches = mutableStateListOf<String>()
    val likedPosts = mutableStateListOf<String>()
    val savedPosts = mutableStateListOf<String>()
    val comments = mutableStateMapOf<String, List<String>>()
    val clipViews = mutableStateMapOf<String, Int>()
    val viewedClips = mutableStateListOf<String>()
    val watchSecs = HashMap<String, Int>()

    init { load() }

    private fun strings(a: JSONArray?): List<String> {
        val out = ArrayList<String>()
        if (a != null) for (i in 0 until a.length()) out.add(a.getString(i))
        return out
    }

    private fun load() {
        if (!loggedIn) return
        val raw = prefs.getString(dataKey, null) ?: run {
            // Primeira vez: já começa seguindo dois artistas e com algumas músicas curtidas.
            followed.addAll(listOf("luna", "rafa"))
            liked.addAll(listOf("t0", "t28", "t24"))
            return
        }
        try {
            val o = JSONObject(raw)
            name = o.optString("name", "João")
            premium = o.optBoolean("premium")
            hadPremium = o.optBoolean("hadPremium")
            plan = o.optString("plan", "Mensal")
            quality = o.optString("quality", "Normal")
            unread = o.optInt("unread", 3)
            accountType = o.optString("accountType", "")
            artistGenre = o.optString("artistGenre", "Pop")
            gender = o.optString("gender", "o"); about = o.optString("about", ""); photo = o.optString("photo", "")
            if (photo.isNotEmpty() && !java.io.File(photo).exists()) photo = ""
            val mt = o.optJSONArray("myTracks")
            if (mt != null) for (i in 0 until mt.length()) {
                val t = mt.getJSONObject(i)
                myTracks.add(Track(t.getString("id"), t.getString("title"), "me", "", t.optString("cover", "").let { cv -> if (cv.isNotEmpty()) CoverStore.artFor(cv) else t.optInt("art") }, t.optInt("dur", 180), t.optString("genre", "Pop"), t.optInt("seed"), explicit = t.optBoolean("explicit"), file = t.optString("file", ""), cover = t.optString("cover", ""), moods = strings(t.optJSONArray("moods"))))
            }
            val ma = o.optJSONArray("myAlbums")
            if (ma != null) for (i in 0 until ma.length()) {
                val al = ma.getJSONObject(i)
                val cv = al.optString("cover", "")
                myAlbums.add(Album(al.getString("id"), al.getString("title"), "me", if (cv.isNotEmpty()) CoverStore.artFor(cv) else al.optInt("art"), al.optInt("year", 2026), strings(al.optJSONArray("tracks")), cv, al.optString("genre", "")))
            }
            playedTracks.addAll(strings(o.optJSONArray("playedTracks")))
            val tpo = o.optJSONObject("trackPlays")
            if (tpo != null) tpo.keys().forEach { k -> trackPlays[k] = tpo.optInt(k, 0) }
            lastTrack = o.optString("lastTrack", ""); lastPos = o.optInt("lastPos", 0)
            val mp = o.optJSONArray("myPosts")
            if (mp != null) for (i in 0 until mp.length()) {
                val p = mp.getJSONObject(i)
                val tid = p.optString("trackId", "")
                myPosts.add(Post(p.getString("id"), "me", p.optString("kind", "Novidade"), p.optString("text"), p.optString("ago", "Agora"), 0, 0, if (tid.isBlank()) null else tid, 0, p.optString("video", "")))
            }
            syncMe()
            liked.addAll(strings(o.optJSONArray("liked")))
            recents.addAll(strings(o.optJSONArray("recents")))
            savedPlaylists.addAll(strings(o.optJSONArray("savedPlaylists")))
            savedAlbums.addAll(strings(o.optJSONArray("savedAlbums")))
            followed.addAll(strings(o.optJSONArray("followed")))
            downloads.addAll(strings(o.optJSONArray("downloads")))
            searches.addAll(strings(o.optJSONArray("searches")))
            likedPosts.addAll(strings(o.optJSONArray("likedPosts")))
            savedPosts.addAll(strings(o.optJSONArray("savedPosts")))
            viewedClips.addAll(strings(o.optJSONArray("viewedClips")))
            val cvo = o.optJSONObject("clipViews")
            if (cvo != null) cvo.keys().forEach { k -> clipViews[k] = cvo.optInt(k, 0) }
            val pls = o.optJSONArray("playlists")
            if (pls != null) for (i in 0 until pls.length()) {
                val p = pls.getJSONObject(i)
                playlists.add(UserPlaylist(p.getString("id"), p.getString("name"), strings(p.optJSONArray("tracks"))))
            }
            val cm = o.optJSONObject("comments")
            if (cm != null) for (k in cm.keys()) comments[k] = strings(cm.optJSONArray(k))
        } catch (_: Exception) { }
    }

    fun save() {
        if (!loggedIn) return
        val o = JSONObject()
        o.put("name", name)
        o.put("premium", premium)
        o.put("hadPremium", hadPremium)
        o.put("plan", plan)
        o.put("quality", quality)
        o.put("unread", unread)
        o.put("accountType", accountType)
        o.put("artistGenre", artistGenre)
        o.put("gender", gender); o.put("about", about); o.put("photo", photo)
        val mt = JSONArray()
        myTracks.forEach { t ->
            val to = JSONObject()
            to.put("id", t.id); to.put("title", t.title); to.put("art", t.art); to.put("dur", t.dur)
            to.put("genre", t.genre); to.put("seed", t.seed); to.put("explicit", t.explicit)
            to.put("file", t.file); to.put("cover", t.cover); to.put("moods", JSONArray(t.moods))
            mt.put(to)
        }
        o.put("myTracks", mt)
        val ma = JSONArray()
        myAlbums.forEach { al ->
            val ao = JSONObject()
            ao.put("id", al.id); ao.put("title", al.title); ao.put("art", al.art); ao.put("year", al.year)
            ao.put("tracks", JSONArray(al.trackIds)); ao.put("cover", al.cover); ao.put("genre", al.genre)
            ma.put(ao)
        }
        o.put("myAlbums", ma)
        o.put("playedTracks", JSONArray(playedTracks.toList()))
        val tpj = JSONObject()
        trackPlays.forEach { (k, v) -> tpj.put(k, v) }
        o.put("trackPlays", tpj)
        o.put("lastTrack", lastTrack); o.put("lastPos", lastPos)
        val mp = JSONArray()
        myPosts.forEach { p ->
            val po = JSONObject()
            po.put("id", p.id); po.put("kind", p.kind); po.put("text", p.text); po.put("ago", p.ago); po.put("trackId", p.trackId ?: ""); po.put("video", p.video)
            mp.put(po)
        }
        o.put("myPosts", mp)
        o.put("liked", JSONArray(liked.toList()))
        o.put("recents", JSONArray(recents.toList()))
        o.put("savedPlaylists", JSONArray(savedPlaylists.toList()))
        o.put("savedAlbums", JSONArray(savedAlbums.toList()))
        o.put("followed", JSONArray(followed.toList()))
        o.put("downloads", JSONArray(downloads.toList()))
        o.put("searches", JSONArray(searches.toList()))
        o.put("likedPosts", JSONArray(likedPosts.toList()))
        o.put("savedPosts", JSONArray(savedPosts.toList()))
        val cvj = JSONObject()
        clipViews.forEach { (k, v) -> cvj.put(k, v) }
        o.put("clipViews", cvj)
        o.put("viewedClips", JSONArray(viewedClips.toList()))
        val pls = JSONArray()
        playlists.forEach { p ->
            val po = JSONObject()
            po.put("id", p.id)
            po.put("name", p.name)
            po.put("tracks", JSONArray(p.tracks.toList()))
            pls.put(po)
        }
        o.put("playlists", pls)
        val cm = JSONObject()
        comments.forEach { (k, v) -> cm.put(k, JSONArray(v)) }
        o.put("comments", cm)
        prefs.edit().putString(dataKey, o.toString()).apply()
    }

    // Atualiza o perfil do artista no catálogo (nome, gênero e músicas publicadas).
    fun syncMe() {
        Catalog.extra.clear()
        Catalog.extraAlbums.clear()
        if (isArtist || myTracks.isNotEmpty()) {
            Catalog.me = Artist("me", name, artistGenre, avatarIndex, if (about.isBlank()) "Artista no SONORA." else about, "0")
            Catalog.extra.addAll(myTracks)
            Catalog.extraAlbums.addAll(myAlbums)
        } else Catalog.me = null
    }

    fun becomeArtist(genre: String) {
        accountType = "artist"
        artistGenre = genre
        syncMe()
        save()
    }

    fun publishTrack(title: String, genre: String, explicit: Boolean, art: Int, dur: Int, file: String = "", cover: String = "", moods: List<String> = emptyList()): Track {
        val t = Track("m" + System.currentTimeMillis(), title, "me", "", art, dur.coerceAtLeast(30), genre, (title.hashCode() and 0x7fffffff) % 997, explicit = explicit, file = file, cover = cover, moods = moods)
        myTracks.add(0, t)
        syncMe()
        save()
        return t
    }

    fun removeTrack(id: String) {
        myTracks.firstOrNull { it.id == id }?.let { t ->
            try { if (t.file.isNotEmpty()) java.io.File(t.file).delete() } catch (_: Exception) { }
            try { if (t.cover.isNotEmpty()) java.io.File(t.cover).delete() } catch (_: Exception) { }
        }
        myPosts.removeAll { it.trackId == id }
        myTracks.removeAll { it.id == id }
        liked.remove(id); recents.remove(id); downloads.remove(id)
        playlists.forEach { it.tracks.remove(id) }
        for (i in myAlbums.indices) {
            val al = myAlbums[i]
            if (al.trackIds.contains(id)) myAlbums[i] = al.copy(trackIds = al.trackIds.filter { it != id })
        }
        trackPlays.remove(id); playedTracks.remove(id)
        if (lastTrack == id) { lastTrack = ""; lastPos = 0 }
        syncMe()
        save()
    }

    // Álbuns do artista.
    fun publishAlbum(title: String, year: Int, genre: String, art: Int, cover: String, ids: List<String>): Album {
        val al = Album("ma" + System.currentTimeMillis(), title.trim(), "me", art, year, ids, cover, genre)
        myAlbums.add(0, al)
        syncMe()
        save()
        return al
    }

    fun updateAlbum(al: Album) {
        val i = myAlbums.indexOfFirst { it.id == al.id }
        if (i >= 0) myAlbums[i] = al
        syncMe()
        save()
    }

    fun deleteAlbum(id: String) {
        myAlbums.removeAll { it.id == id }
        savedAlbums.remove(id)
        syncMe()
        save()
    }

    fun playsOf(t: Track): Int = t.plays + (trackPlays[t.id] ?: 0)

    // 1 play por usuário, depois de 30 segundos ouvidos.
    fun addPlay(id: String) {
        if (playedTracks.contains(id)) return
        playedTracks.add(id)
        trackPlays[id] = (trackPlays[id] ?: 0) + 1
        save()
    }

    fun publishPost(kind: String, text: String, trackId: String?, video: String = "") {
        myPosts.add(0, Post("mp" + System.currentTimeMillis(), "me", kind, text, "Agora", 0, 0, trackId, 0, video))
        save()
    }

    fun removePost(id: String) { myPosts.removeAll { it.id == id }; clipViews.remove(id); viewedClips.remove(id); watchSecs.remove(id); save() }
    // Uma visualização por usuário, só depois de 1 minuto assistido.
    fun addView(id: String) { if (viewedClips.contains(id)) return; viewedClips.add(id); clipViews[id] = (clipViews[id] ?: 0) + 1; save() }

    fun reset() {
        artistGenre = "Pop"; myTracks.clear(); myPosts.clear(); Catalog.extra.clear(); Catalog.me = null
        premium = false; plan = "Mensal"; quality = "Normal"; unread = 3
        liked.clear(); recents.clear(); playlists.clear(); savedPlaylists.clear(); savedAlbums.clear()
        followed.clear(); downloads.clear(); searches.clear(); likedPosts.clear(); savedPosts.clear(); comments.clear(); clipViews.clear(); viewedClips.clear(); watchSecs.clear(); myAlbums.clear(); Catalog.extraAlbums.clear(); trackPlays.clear(); playedTracks.clear(); lastTrack = ""; lastPos = 0
        followed.addAll(listOf("luna", "rafa"))
        liked.addAll(listOf("t0", "t28", "t24"))
        save()
    }

    // ───── Contas (login local) ─────
    private fun hash(pass: String, salt: String): String {
        val d = java.security.MessageDigest.getInstance("SHA-256").digest((salt + pass).toByteArray())
        return d.joinToString("") { "%02x".format(it) }
    }

    private fun accounts(): JSONObject = try { JSONObject(accPrefs.getString("accounts", "{}") ?: "{}") } catch (e: Exception) { JSONObject() }

    // Limpa tudo da memória (a conta atual continua guardada no aparelho).
    private fun wipe() {
        accountType = ""; artistGenre = "Pop"; gender = "o"; about = ""; photo = ""; myTracks.clear(); myPosts.clear(); Catalog.extra.clear(); Catalog.me = null
        name = "João"; premium = false; hadPremium = false; plan = "Mensal"; quality = "Normal"; unread = 3
        liked.clear(); recents.clear(); playlists.clear(); savedPlaylists.clear(); savedAlbums.clear()
        followed.clear(); downloads.clear(); searches.clear(); likedPosts.clear(); savedPosts.clear(); comments.clear(); clipViews.clear(); viewedClips.clear(); watchSecs.clear(); myAlbums.clear(); Catalog.extraAlbums.clear(); trackPlays.clear(); playedTracks.clear(); lastTrack = ""; lastPos = 0
    }

    // Cria a conta e já entra. Devolve a mensagem de erro, ou null se deu certo.
    fun register(nm: String, mail: String, pass: String, type: String, genre: String, gen: String = "o"): String? {
        val e = mail.trim().lowercase()
        val acc = accounts()
        if (acc.has(e)) return "Já existe uma conta com esse e-mail. Toque em Entrar."
        val salt = java.util.UUID.randomUUID().toString()
        acc.put(e, JSONObject().put("salt", salt).put("hash", hash(pass, salt)))
        accPrefs.edit().putString("accounts", acc.toString()).putString("session", e).apply()
        wipe()
        email = e
        name = nm.trim(); accountType = type; artistGenre = genre; gender = gen
        followed.addAll(listOf("luna", "rafa"))
        liked.addAll(listOf("t0", "t28", "t24"))
        syncMe()
        save()
        return null
    }

    // Entra (ou cria a conta) com o e-mail que o Google devolveu. A conta do Google não tem senha no app.
    fun googleSignIn(mail: String, nm: String): String? {
        val e = mail.trim().lowercase()
        if (e.isEmpty()) return "O Google não devolveu o e-mail."
        val acc = accounts()
        val novo = !acc.has(e)
        if (novo) acc.put(e, JSONObject().put("salt", "google").put("hash", ""))
        accPrefs.edit().putString("accounts", acc.toString()).putString("session", e).apply()
        wipe()
        email = e
        if (novo) {
            name = nm.trim().ifEmpty { e.substringBefore("@") }
            accountType = "user"
            followed.addAll(listOf("luna", "rafa"))
            liked.addAll(listOf("t0", "t28", "t24"))
            syncMe()
            save()
        } else {
            load()
            syncMe()
        }
        return null
    }

    // Entra numa conta que já existe. Devolve a mensagem de erro, ou null se deu certo.
    fun login(mail: String, pass: String): String? {
        val e = mail.trim().lowercase()
        val o = accounts().optJSONObject(e) ?: return "Não achamos conta com esse e-mail."
        if (hash(pass, o.optString("salt")) != o.optString("hash")) return "Senha incorreta."
        accPrefs.edit().putString("session", e).apply()
        wipe()
        email = e
        load()
        syncMe()
        return null
    }

    fun logout() {
        save()
        accPrefs.edit().remove("session").apply()
        wipe()
        email = ""
    }

    // Liga/desliga um item de uma lista e salva. Devolve true se ficou ligado.
    fun toggle(list: MutableList<String>, id: String, front: Boolean = true): Boolean {
        val on: Boolean
        if (list.contains(id)) { list.remove(id); on = false } else { if (front) list.add(0, id) else list.add(id); on = true }
        save()
        return on
    }

    fun isLiked(id: String) = liked.contains(id)

    fun addRecent(id: String) {
        recents.remove(id)
        recents.add(0, id)
        while (recents.size > 20) recents.removeAt(recents.lastIndex)
        save()
    }

    fun addSearch(q: String) {
        val t = q.trim()
        if (t.isEmpty()) return
        searches.remove(t)
        searches.add(0, t)
        while (searches.size > 8) searches.removeAt(searches.lastIndex)
        save()
    }

    fun newPlaylist(name: String, first: String? = null): UserPlaylist {
        val p = UserPlaylist("u" + System.currentTimeMillis(), name.trim().ifBlank { "Minha playlist" }, if (first != null) listOf(first) else emptyList())
        playlists.add(0, p)
        save()
        return p
    }

    fun userPlaylist(id: String): UserPlaylist? = playlists.firstOrNull { it.id == id }
}

// Controle de reprodução: fila, embaralhar, repetir, anúncios do plano grátis.
class Player(private val app: AppState) {
    val queue = androidx.compose.runtime.mutableStateListOf<String>()
    var index by mutableStateOf(-1)
    var playing by mutableStateOf(false)
    var pos by mutableStateOf(0f)
    var shuffle by mutableStateOf(false)
    var repeat by mutableStateOf(0)
    var adLeft by mutableStateOf(0f)
    private var changes = 0
    private var listened = 0f
    private var listenedId = ""
    private val engine = AudioEngine()

    val current: Track? get() = queue.getOrNull(index)?.let { Catalog.track(it) }

    fun playList(ids: List<String>, start: Int = 0, shuffleOn: Boolean = false) {
        val list = ids.filter { Catalog.track(it) != null }
        if (list.isEmpty()) return
        queue.clear()
        if (shuffleOn) {
            queue.addAll(list.shuffled())
            shuffle = true
            startAt(0)
        } else {
            queue.addAll(list)
            startAt(start.coerceIn(0, list.size - 1))
        }
    }

    private fun startAt(i: Int) {
        index = i
        pos = 0f
        val t = current ?: return
        engine.load(t.seed, 0f, t.file)
        if (!t.live) { app.lastTrack = t.id; app.lastPos = 0; app.addRecent(t.id) }
        changes++
        if (!app.premium && !t.live && changes % 4 == 0) {
            adLeft = 5f
            playing = true
            engine.setPlaying(false)
        } else {
            adLeft = 0f
            playing = true
            engine.setPlaying(true)
        }
    }

    // Tira da fila uma música que foi apagada.
    fun dropTrack(id: String) {
        val i = queue.indexOf(id)
        if (i < 0) return
        val wasCurrent = i == index
        queue.removeAt(i)
        if (i < index) index--
        if (wasCurrent) {
            if (queue.isEmpty()) {
                index = -1; playing = false; pos = 0f
                engine.setPlaying(false)
            } else {
                startAt(index.coerceIn(0, queue.size - 1))
                playing = false
                engine.setPlaying(false)
            }
        }
    }

    fun toggle() {
        if (current == null) return
        playing = !playing
        engine.setPlaying(playing && adLeft <= 0f)
        if (!playing) app.save()
    }

    fun next(auto: Boolean = false) {
        if (queue.isEmpty()) return
        if (auto && repeat == 2) { startAt(index); return }
        var n = if (shuffle && queue.size > 1) {
            var r = (0 until queue.size).random()
            while (r == index) r = (0 until queue.size).random()
            r
        } else index + 1
        if (n >= queue.size) {
            if (repeat == 1 || !auto) n = 0 else {
                playing = false
                pos = 0f
                engine.setPlaying(false)
                engine.seekTo(0f)
                return
            }
        }
        startAt(n)
    }

    fun prev() {
        if (queue.isEmpty()) return
        if (pos > 3f) { seek(0f); return }
        startAt(if (index > 0) index - 1 else 0)
    }

    fun seek(sec: Float) {
        pos = sec
        engine.seekTo(sec)
    }

    fun addNext(id: String) {
        if (queue.isEmpty()) { playList(listOf(id)); return }
        queue.add(index + 1, id)
    }

    fun addToQueue(id: String) {
        if (queue.isEmpty()) { playList(listOf(id)); return }
        queue.add(id)
    }

    // Deixa uma música pronta no mini player, sem tocar.
    fun preload(id: String) {
        val t = Catalog.track(id) ?: return
        if (queue.isNotEmpty()) return
        queue.add(id)
        index = 0
        pos = 0f
        playing = false
        engine.load(t.seed, 0f, t.file)
    }

    fun playAt(i: Int) { if (i in 0 until queue.size) startAt(i) }

    fun removeAt(i: Int) {
        if (i !in 0 until queue.size || i == index) return
        queue.removeAt(i)
        if (i < index) index--
    }

    fun skipAd() {
        if (adLeft > 0f) {
            adLeft = 0f
            engine.setPlaying(playing)
        }
    }

    // Chamado a cada 250 ms pela tela principal.
    fun tick(dt: Float) {
        if (adLeft > 0f) {
            adLeft -= dt
            if (adLeft <= 0f) { adLeft = 0f; engine.setPlaying(playing) }
            return
        }
        if (!playing) return
        pos = engine.positionSec()
        val t = current ?: return
        if (!t.live) {
            if (listenedId != t.id) { listenedId = t.id; listened = 0f }
            listened += dt
            if (listened >= 30f) app.addPlay(t.id)
            app.lastPos = pos.toInt()
        }
        val end = engine.fileDurationSec().let { if (it > 1f) it - 0.4f else t.dur.toFloat() }
        if (!t.live && pos >= end) next(true)
    }

    fun release() = engine.release()
}
