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
// Anúncios entre as músicas: desligados até existir anúncio de verdade.
const val ADS_ENABLED = false

class AppState(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("sonora", Context.MODE_PRIVATE)
    // Contas ficam só neste aparelho (app de teste, sem servidor). A senha é guardada com hash + sal.
    private val accPrefs = ctx.getSharedPreferences("sonora_accounts", Context.MODE_PRIVATE)
    var email by mutableStateOf(accPrefs.getString("session", "") ?: "")
    val loggedIn: Boolean get() = email.isNotEmpty()
    private val dataKey: String get() = "data_" + email

    var name by mutableStateOf("João")
    var premium by mutableStateOf(false)
    var waitlist by mutableStateOf(false)
    var notifRelease by mutableStateOf(true)
    var notifFollow by mutableStateOf(true)
    var notifMilestone by mutableStateOf(true)
    var notifComment by mutableStateOf(true)
    var followsSynced by mutableStateOf(false)
    fun joinWaitlist() { if (waitlist) return; waitlist = true; pendingPings.add("/waitlist"); save() }
    var hadPremium by mutableStateOf(false)
    var plan by mutableStateOf("Mensal")
    var quality by mutableStateOf("Normal")
    var clipsMuted by mutableStateOf(false)
    var wifiOnly by mutableStateOf(false)
    var shareListening by mutableStateOf(true)
    var hideExplicit by mutableStateOf(false)
    var resumeLast by mutableStateOf(true)
    var autoplaySimilar by mutableStateOf(true)
    var textSize by mutableStateOf("Normal")
    var showBanners by mutableStateOf(true)
    var dataSaver by mutableStateOf(false)
    var eqPreset by mutableStateOf("Desligado")
    fun changeTextSize(s: String) { textSize = s; applyLook(); save() }
    fun applyLook() {
        TextScale.v.value = when (textSize) { "Grande" -> 1.12f; "Maior" -> 1.25f; else -> 1f }
        Remote.dataSaver = dataSaver
    }
    var unread by mutableStateOf(0)
    // Tipo de conta: "" (ainda não escolheu), "user" (só ouve) ou "artist" (ouve e publica).
    var accountType by mutableStateOf("")
    var artistGenre by mutableStateOf("Pop")
    val myTracks = mutableStateListOf<Track>()
    val myPosts = mutableStateListOf<Post>()
    val myAlbums = mutableStateListOf<Album>()
    // Servidor: sessão, o que já foi enviado e o que falta apagar lá.
    var token by mutableStateOf("")
    var uid by mutableStateOf("")
    val synced = mutableStateListOf<String>()
    val pendingDel = mutableStateListOf<String>()
    // Ouvidas e visualizações ainda não avisadas ao servidor (tentam de novo até dar certo).
    val pendingPings = mutableStateListOf<String>()
    var myListeners by mutableStateOf(0)
    private var pushing = false
    private var photoSynced = ""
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

    init { Remote.init(ctx); load() }

    private fun strings(a: JSONArray?): List<String> {
        val out = ArrayList<String>()
        if (a != null) for (i in 0 until a.length()) out.add(a.getString(i))
        return out
    }

    private fun load() {
        if (!loggedIn) return
        val raw = prefs.getString(dataKey, null) ?: run {
            return
        }
        try {
            val o = JSONObject(raw)
            name = o.optString("name", "João")
            premium = false // Premium ainda não existe de verdade: ninguém começa com ele
            waitlist = o.optBoolean("waitlist", false)
            notifRelease = o.optBoolean("notifRelease", true); notifFollow = o.optBoolean("notifFollow", true); notifMilestone = o.optBoolean("notifMilestone", true); notifComment = o.optBoolean("notifComment", true); followsSynced = o.optBoolean("followsSynced", false)
            hadPremium = o.optBoolean("hadPremium")
            plan = o.optString("plan", "Mensal")
            quality = o.optString("quality", "Normal"); clipsMuted = o.optBoolean("clipsMuted", false); wifiOnly = o.optBoolean("wifiOnly", false); shareListening = o.optBoolean("shareListening", true); hideExplicit = o.optBoolean("hideExplicit", false); resumeLast = o.optBoolean("resumeLast", true); autoplaySimilar = o.optBoolean("autoplaySimilar", true); textSize = o.optString("textSize", "Normal"); showBanners = o.optBoolean("showBanners", true); dataSaver = o.optBoolean("dataSaver", false); eqPreset = o.optString("eqPreset", "Desligado"); applyLook(); Catalog.hideExplicitState.value = hideExplicit
            unread = o.optInt("unread", 0)
            accountType = o.optString("accountType", "")
            artistGenre = o.optString("artistGenre", "Pop")
            gender = o.optString("gender", "o"); about = o.optString("about", ""); photo = o.optString("photo", ""); photoSynced = o.optString("photoSynced", "")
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
            token = o.optString("token", ""); uid = o.optString("uid", "")
            synced.addAll(strings(o.optJSONArray("synced"))); pendingDel.addAll(strings(o.optJSONArray("pendingDel"))); pendingPings.addAll(strings(o.optJSONArray("pendingPings")))
            val wso = o.optJSONObject("watchSecs")
            if (wso != null) wso.keys().forEach { k -> watchSecs[k] = wso.optInt(k, 0) }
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
            // Tira o que sobrou do catálogo de exemplo que já foi apagado do app.
            val sampleTrack = Regex("t\\d+")
            val sampleList = Regex("[mfx]\\d")
            val sampleArtists = setOf("luna", "duo", "hari", "bia", "zeca", "bruno", "nova", "rafa")
            liked.removeAll { sampleTrack.matches(it) }
            recents.removeAll { sampleTrack.matches(it) }
            downloads.removeAll { sampleTrack.matches(it) }
            playlists.forEach { p -> p.tracks.removeAll { sampleTrack.matches(it) } }
            followed.removeAll { it in sampleArtists }
            savedAlbums.removeAll { it.startsWith("al_") }
            savedPlaylists.removeAll { sampleList.matches(it) }
            if (sampleTrack.matches(lastTrack)) { lastTrack = ""; lastPos = 0 }
        } catch (_: Exception) { }
    }

    fun save() {
        if (!loggedIn) return
        val o = JSONObject()
        o.put("name", name)
        o.put("premium", premium); o.put("waitlist", waitlist); o.put("notifRelease", notifRelease); o.put("notifFollow", notifFollow); o.put("notifMilestone", notifMilestone); o.put("notifComment", notifComment); o.put("followsSynced", followsSynced)
        o.put("hadPremium", hadPremium)
        o.put("plan", plan)
        o.put("quality", quality); o.put("clipsMuted", clipsMuted); o.put("wifiOnly", wifiOnly); o.put("shareListening", shareListening); o.put("hideExplicit", hideExplicit); o.put("resumeLast", resumeLast); o.put("autoplaySimilar", autoplaySimilar); o.put("textSize", textSize); o.put("showBanners", showBanners); o.put("dataSaver", dataSaver); o.put("eqPreset", eqPreset)
        o.put("unread", unread)
        o.put("accountType", accountType)
        o.put("artistGenre", artistGenre)
        o.put("gender", gender); o.put("about", about); o.put("photo", photo); o.put("photoSynced", photoSynced)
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
        o.put("token", token); o.put("uid", uid)
        o.put("synced", JSONArray(synced.toList())); o.put("pendingDel", JSONArray(pendingDel.toList())); o.put("pendingPings", JSONArray(pendingPings.toList()))
        val wsj = JSONObject(); watchSecs.forEach { (k, v) -> wsj.put(k, v) }; o.put("watchSecs", wsj)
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
            Catalog.me = Artist("me", name, artistGenre, avatarIndex, if (about.isBlank()) "Artista no SONORA." else about, countText(myListeners))
            Catalog.extra.addAll(myTracks)
            Catalog.extraAlbums.addAll(myAlbums)
        } else Catalog.me = null
    }

    fun becomeArtist(genre: String) {
        accountType = "artist"
        artistGenre = genre
        syncMe()
        save()
        val tk = token
        if (Remote.enabled && tk.isNotEmpty()) Remote.io.execute { Remote.ok("POST", "/type", tk, JSONObject().put("type", "artist").put("genre", genre).put("name", name).toString()) }
    }

    fun publishTrack(title: String, genre: String, explicit: Boolean, art: Int, dur: Int, file: String = "", cover: String = "", moods: List<String> = emptyList()): Track {
        val t = Track("m" + System.currentTimeMillis(), title, "me", "", art, dur.coerceAtLeast(30), genre, (title.hashCode() and 0x7fffffff) % 997, explicit = explicit, file = file, cover = cover, moods = moods)
        myTracks.add(0, t)
        syncMe()
        save()
        pushPending()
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
        queueDelete("t:" + id)
        syncMe()
        save()
    }

    // Álbuns do artista.
    fun publishAlbum(title: String, year: Int, genre: String, art: Int, cover: String, ids: List<String>): Album {
        val al = Album("ma" + System.currentTimeMillis(), title.trim(), "me", art, year, ids, cover, genre)
        myAlbums.add(0, al)
        syncMe()
        save()
        pushPending()
        return al
    }

    fun updateAlbum(al: Album) {
        val i = myAlbums.indexOfFirst { it.id == al.id }
        if (i >= 0) myAlbums[i] = al
        synced.remove("al:" + al.id)
        syncMe()
        save()
        pushPending()
    }

    fun deleteAlbum(id: String) {
        myAlbums.removeAll { it.id == id }
        savedAlbums.remove(id)
        queueDelete("a:" + id)
        syncMe()
        save()
    }

    // ───── Servidor ─────
    private fun pingServer(path: String) {
        val tk = token
        if (Remote.enabled && tk.isNotEmpty()) Remote.io.execute { Remote.ok("POST", path, tk) }
    }

    private fun queueDelete(code: String) {
        synced.remove(code.substring(2)); synced.remove("al:" + code.substring(2))
        if (token.isNotEmpty() && Remote.enabled) {
            if (!pendingDel.contains(code)) pendingDel.add(code)
            pushPending()
        }
    }

    // Não precisa mais pedir senha: a conta entra sozinha (ver serverCred).
    fun needsServerLogin(): Boolean = false

    // Segredo usado para entrar no servidor, tirado da própria conta salva no aparelho.
    private fun serverCred(): String {
        val acc = accounts()
        val o = acc.optJSONObject(email) ?: return ""
        if (o.optString("salt") == "google") {
            // Conta do Google não tem senha: guarda um segredo próprio, criado uma vez neste aparelho.
            var s = o.optString("gsecret")
            if (s.isEmpty()) {
                s = java.util.UUID.randomUUID().toString() + java.util.UUID.randomUUID().toString()
                o.put("gsecret", s)
                accPrefs.edit().putString("accounts", acc.toString()).apply()
            }
            return "sonora-g-$s"
        }
        val h = o.optString("hash")
        return if (h.isEmpty()) "" else "sonora-$h"
    }

    private var authing = false
    // Entra no servidor sozinho (sem pedir senha), se ainda não entrou.
    fun autoServerLogin() {
        if (loggedIn && Remote.enabled && token.isEmpty()) serverAuth("")
    }

    // Confere a senha local e, se estiver certa, entra no servidor com ela.
    fun syncWithPass(pass: String, onDone: (String?) -> Unit = {}): Boolean {
        val o = accounts().optJSONObject(email) ?: return false
        if (hash(pass, o.optString("salt")) != o.optString("hash")) return false
        serverAuth(pass, onDone)
        return true
    }

    // Entra no servidor com o mesmo e-mail e senha (se a conta ainda não existe lá, ela é criada).
    fun serverAuth(pass: String, onDone: (String?) -> Unit = {}) {
        val cred = serverCred()
        if (!Remote.enabled || cred.isEmpty() || authing) return
        authing = true
        val mail = email; val nm = name; val ty = accountType; val g = artistGenre
        Remote.io.execute {
            val r = Remote.json("POST", "/auth", "", JSONObject().put("email", mail).put("password", cred).put("name", nm).put("type", ty).put("genre", g).toString())
            Remote.onMain { authing = false }
            val o = try { if (r != null) JSONObject(r) else null } catch (_: Exception) { null }
            val tk = o?.optString("token", "") ?: ""
            val id = o?.optString("uid", "") ?: ""
            val err = Remote.lastError
            if (tk.isNotEmpty()) Remote.onMain {
                if (email == mail) {
                    token = tk; uid = id
                    save()
                    pushPending()
                    pullFeed()
                }
                onDone(null)
            } else Remote.onMain { onDone(if (err.isNotEmpty()) err else "sem resposta, tente de novo") }
        }
    }

    // Manda para o servidor o que ainda não foi (músicas, álbuns, clipes) e apaga o que foi apagado aqui.
    fun pushPending() {
        val tk = token
        if (!Remote.enabled || tk.isEmpty() || pushing) return
        // Primeira vez: avisa o servidor de quem a pessoa já seguia (para os avisos de lançamento).
        if (!followsSynced) { followed.filter { it.startsWith("r_") }.forEach { pendingPings.add("/follow/" + it.removePrefix("r_")) }; followsSynced = true; save() }
        val heavyOk = !wifiOnly || Remote.onWifi()
        val tracks = if (!heavyOk) emptyList() else myTracks.filter { it.id !in synced && it.file.isNotEmpty() && !it.file.startsWith("http") }
        val albums = if (!heavyOk) emptyList() else myAlbums.filter { ("al:" + it.id) !in synced }
        val posts = if (!heavyOk) emptyList() else myPosts.filter { it.id !in synced && it.video.isNotEmpty() && !it.video.startsWith("http") }
        val dels = pendingDel.toList()
        val pings = pendingPings.toList()
        val ph = photo
        val photoDirty = heavyOk && ph != photoSynced && (ph.isEmpty() || java.io.File(ph).exists())
        if (tracks.isEmpty() && albums.isEmpty() && posts.isEmpty() && dels.isEmpty() && pings.isEmpty() && !photoDirty) return
        pushing = true
        val tyNow = accountType; val gNow = artistGenre; val nmNow = name
        Remote.io.execute {
            try {
                for (pth in pings) if (Remote.ok("POST", pth, tk)) Remote.onMain { pendingPings.remove(pth); save() }
                if (photoDirty) {
                    val pk = if (ph.isEmpty()) "" else (Remote.upload(tk, "image", java.io.File(ph)) ?: "?")
                    if (pk != "?" && Remote.ok("POST", "/type", tk, JSONObject().put("type", tyNow).put("genre", gNow).put("name", nmNow).put("photo_key", pk).toString())) Remote.onMain { photoSynced = ph; save() }
                }
                for (code in dels) {
                    val path = when (code.substring(0, 2)) { "t:" -> "/tracks/"; "a:" -> "/albums/"; else -> "/posts/" } + code.substring(2)
                    if (Remote.ok("DELETE", path, tk)) Remote.onMain { pendingDel.remove(code); save() }
                }
                for (t in tracks) {
                    val ak = Remote.upload(tk, "audio", java.io.File(t.file)) ?: continue
                    val ck = if (t.cover.isNotEmpty()) (Remote.upload(tk, "image", java.io.File(t.cover)) ?: "") else ""
                    val b = JSONObject().put("id", t.id).put("title", t.title).put("genre", t.genre).put("explicit", t.explicit).put("art", t.art)
                        .put("dur", t.dur).put("moods", JSONArray(t.moods)).put("audio_key", ak).put("cover_key", ck)
                    if (Remote.ok("POST", "/tracks", tk, b.toString())) Remote.onMain { if (t.id !in synced) synced.add(t.id); save() }
                }
                for (al in albums) {
                    val ck = if (al.cover.isNotEmpty()) (Remote.upload(tk, "image", java.io.File(al.cover)) ?: "") else ""
                    val b = JSONObject().put("id", al.id).put("title", al.title).put("year", al.year).put("genre", al.genre).put("art", al.art)
                        .put("cover_key", ck).put("track_ids", JSONArray(al.trackIds))
                    if (Remote.ok("POST", "/albums", tk, b.toString())) Remote.onMain { if (("al:" + al.id) !in synced) synced.add("al:" + al.id); save() }
                }
                for (p in posts) {
                    val vk = Remote.upload(tk, "video", java.io.File(p.video)) ?: continue
                    val b = JSONObject().put("id", p.id).put("kind", p.kind).put("text", p.text).put("video_key", vk)
                    if (Remote.ok("POST", "/posts", tk, b.toString())) Remote.onMain { if (p.id !in synced) synced.add(p.id); save() }
                }
            } finally {
                Remote.onMain { pushing = false }
            }
        }
    }

    // Busca o que todo mundo publicou (público, não precisa de login no servidor).
    fun pullFeed() {
        if (!Remote.enabled) return
        val me = uid
        val gone = pendingDel.toList()
        Remote.io.execute {
            val txt = Remote.json("GET", "/feed", "", null) ?: return@execute
            val o = try { JSONObject(txt) } catch (_: Exception) { return@execute }
            val covers = HashMap<String, String>()
            fun cover(key: String): String {
                if (key.isEmpty()) return ""
                return covers.getOrPut(key) { Remote.ensureLocal(Remote.fileUrl(key)) ?: "" }
            }
            class RT(val id: String, val uid: String, val title: String, val genre: String, val explicit: Boolean, val art: Int, val dur: Int, val moods: List<String>, val url: String, val cover: String, val plays: Int)
            class RA(val id: String, val uid: String, val title: String, val year: Int, val genre: String, val art: Int, val cover: String, val ids: List<String>)
            class RP(val id: String, val uid: String, val kind: String, val text: String, val url: String, val views: Int, val created: Long, val comments: Int = 0)
            val tl = ArrayList<RT>(); val al = ArrayList<RA>(); val pl = ArrayList<RP>()
            val ar = o.optJSONArray("artists"); val ta = o.optJSONArray("tracks"); val aa = o.optJSONArray("albums"); val pa = o.optJSONArray("posts")
            if (ta != null) for (i in 0 until ta.length()) {
                val t = ta.getJSONObject(i)
                tl.add(RT(t.getString("id"), t.optString("uid"), t.optString("title"), t.optString("genre"), t.optInt("explicit") == 1, t.optInt("art"), t.optInt("dur"),
                    try { strings(JSONArray(t.optString("moods", "[]"))) } catch (_: Exception) { emptyList() },
                    Remote.fileUrl(t.getString("audio_key")), cover(t.optString("cover_key")), t.optInt("plays")))
            }
            if (aa != null) for (i in 0 until aa.length()) {
                val a = aa.getJSONObject(i)
                al.add(RA(a.getString("id"), a.optString("uid"), a.optString("title"), a.optInt("year", 2026), a.optString("genre"), a.optInt("art"), cover(a.optString("cover_key")),
                    try { strings(JSONArray(a.optString("track_ids", "[]"))) } catch (_: Exception) { emptyList() }))
            }
            if (pa != null) for (i in 0 until pa.length()) {
                val p = pa.getJSONObject(i)
                if (p.optString("video_key").isEmpty()) continue
                pl.add(RP(p.getString("id"), p.optString("uid"), p.optString("kind"), p.optString("text"), Remote.fileUrl(p.getString("video_key")), p.optInt("views"), p.optLong("created"), p.optInt("comments")))
            }
            val artists = ArrayList<Artist>()
            var myL = 0
            if (ar != null) for (i in 0 until ar.length()) {
                val a = ar.getJSONObject(i)
                val u = a.optString("uid")
                if (u == me) { myL = a.optInt("listeners"); continue }
                val pp = cover(a.optString("photo_key"))
                val av = if (pp.isNotEmpty()) CoverStore.artFor(pp) - 1 else (u.hashCode() and 0x7fffffff) % ARTS.size
                artists.add(Artist("r_" + u, a.optString("name"), a.optString("genre", "Pop"), av, "Artista no SONORA.", countText(a.optInt("listeners"))))
            }
            Remote.onMain {
                // O que é meu e não está neste aparelho (outro celular, app reinstalado) volta para cá.
                var changed = false
                if (myL != myListeners) { myListeners = myL; changed = true }
                for (t in tl) if (t.uid == me && me.isNotEmpty()) {
                    if (("t:" + t.id) in gone) continue
                    if (myTracks.none { it.id == t.id }) {
                        val art = if (t.cover.isNotEmpty()) CoverStore.artFor(t.cover) else t.art
                        myTracks.add(Track(t.id, t.title, "me", "", art, t.dur, t.genre, (t.title.hashCode() and 0x7fffffff) % 997, explicit = t.explicit, file = t.url, cover = t.cover, moods = t.moods))
                        if (t.id !in synced) synced.add(t.id)
                        changed = true
                    }
                    if (t.plays > (trackPlays[t.id] ?: 0)) trackPlays[t.id] = t.plays
                }
                for (a in al) if (a.uid == me && me.isNotEmpty()) {
                    if (("a:" + a.id) in gone) continue
                    if (myAlbums.none { it.id == a.id }) {
                        val art = if (a.cover.isNotEmpty()) CoverStore.artFor(a.cover) else a.art
                        myAlbums.add(Album(a.id, a.title, "me", art, a.year, a.ids, a.cover, a.genre))
                        if (("al:" + a.id) !in synced) synced.add("al:" + a.id)
                        changed = true
                    }
                }
                for (p in pl) if (p.uid == me && me.isNotEmpty()) {
                    if (("p:" + p.id) in gone) continue
                    if (myPosts.none { it.id == p.id }) {
                        myPosts.add(Post(p.id, "me", p.kind, p.text, agoText(p.created), 0, p.comments, null, 0, p.url))
                        if (p.id !in synced) synced.add(p.id)
                        changed = true
                    }
                    if (p.views > (clipViews[p.id] ?: 0)) clipViews[p.id] = p.views
                }
                // O que é dos outros.
                Catalog.remoteArtists.clear(); Catalog.remoteArtists.addAll(artists)
                Catalog.remoteTracks.clear()
                for (t in tl) if (t.uid != me) {
                    val art = if (t.cover.isNotEmpty()) CoverStore.artFor(t.cover) else t.art
                    val mine = if (t.id in playedTracks) 1 else 0
                    Catalog.remoteTracks.add(Track(t.id, t.title, "r_" + t.uid, "", art, t.dur, t.genre, (t.title.hashCode() and 0x7fffffff) % 997, plays = (t.plays - mine).coerceAtLeast(0), explicit = t.explicit, file = t.url, cover = t.cover, moods = t.moods))
                }
                Catalog.remoteAlbums.clear()
                for (a in al) if (a.uid != me) {
                    val art = if (a.cover.isNotEmpty()) CoverStore.artFor(a.cover) else a.art
                    Catalog.remoteAlbums.add(Album(a.id, a.title, "r_" + a.uid, art, a.year, a.ids, a.cover, a.genre))
                }
                Catalog.remotePosts.clear()
                for (p in pl) if (p.uid != me) {
                    Catalog.remotePosts.add(Post(p.id, "r_" + p.uid, p.kind, p.text, agoText(p.created), 0, p.comments, null, 0, p.url))
                    if (p.views > (clipViews[p.id] ?: 0)) clipViews[p.id] = p.views
                }
                if (changed) { syncMe(); save() }
            }
        }
    }

    fun playsOf(t: Track): Int = t.plays + (trackPlays[t.id] ?: 0)

    // 1 play por usuário, depois de 30 segundos ouvidos.
    fun addPlay(id: String) {
        if (playedTracks.contains(id)) return
        playedTracks.add(id)
        trackPlays[id] = (trackPlays[id] ?: 0) + 1
        save()
        if (shareListening) pendingPings.add("/play/$id")
        save(); pushPending()
    }

    fun publishPost(kind: String, text: String, trackId: String?, video: String = "") {
        myPosts.add(0, Post("mp" + System.currentTimeMillis(), "me", kind, text, "Agora", 0, 0, trackId, 0, video))
        save()
        pushPending()
    }

    fun removePost(id: String) { myPosts.removeAll { it.id == id }; clipViews.remove(id); viewedClips.remove(id); watchSecs.remove(id); queueDelete("p:" + id); save() }
    // Uma visualização por usuário, só depois de 1 minuto assistido.
    fun addView(id: String) { if (viewedClips.contains(id)) return; viewedClips.add(id); clipViews[id] = (clipViews[id] ?: 0) + 1; if (shareListening) pendingPings.add("/view/$id")
            save(); pushPending() }

    fun reset() {
        artistGenre = "Pop"; myTracks.clear(); myPosts.clear(); Catalog.extra.clear(); Catalog.me = null
        premium = false; waitlist = false; notifRelease = true; notifFollow = true; notifMilestone = true; followsSynced = false; plan = "Mensal"; quality = "Normal"; clipsMuted = false; wifiOnly = false; shareListening = true; hideExplicit = false; resumeLast = true; autoplaySimilar = true; textSize = "Normal"; showBanners = true; dataSaver = false; eqPreset = "Desligado"; TextScale.v.value = 1f; Remote.dataSaver = false; Catalog.hideExplicitState.value = false; unread = 0
        liked.clear(); recents.clear(); playlists.clear(); savedPlaylists.clear(); savedAlbums.clear()
        followed.clear(); downloads.clear(); searches.clear(); likedPosts.clear(); savedPosts.clear(); comments.clear(); clipViews.clear(); viewedClips.clear(); watchSecs.clear(); pendingPings.clear(); myListeners = 0; myAlbums.clear(); Catalog.extraAlbums.clear(); trackPlays.clear(); playedTracks.clear(); lastTrack = ""; lastPos = 0; token = ""; uid = ""; synced.clear(); pendingDel.clear()
        save()
    }

    // ───── Contas (login local) ─────
    val isGoogleAccount: Boolean get() = accounts().optJSONObject(email)?.optString("salt") == "google"

    // Troca a senha: confere a atual, avisa o servidor e só depois muda aqui. Devolve o erro, ou null se deu certo.
    fun changePassword(oldP: String, newP: String, onDone: (String?) -> Unit) {
        val acc = accounts()
        val o = acc.optJSONObject(email) ?: return onDone("Conta não encontrada.")
        if (o.optString("salt") == "google") return onDone("Conta do Google não tem senha.")
        if (hash(oldP, o.optString("salt")) != o.optString("hash")) return onDone("Senha atual incorreta.")
        if (newP.length < 6) return onDone("A senha nova precisa ter pelo menos 6 caracteres.")
        val salt = java.util.UUID.randomUUID().toString()
        val nh = hash(newP, salt)
        val mail = email
        fun applyLocal() {
            val a2 = accounts()
            a2.put(mail, JSONObject().put("salt", salt).put("hash", nh))
            accPrefs.edit().putString("accounts", a2.toString()).apply()
        }
        if (!Remote.enabled || token.isEmpty()) {
            // Se a conta nunca chegou ao servidor, só muda aqui; o servidor recebe a senha nova no primeiro envio.
            if (Remote.enabled) return onDone("Sem conexão com a internet. Tente de novo em instantes.")
            applyLocal(); return onDone(null)
        }
        val oldCred = serverCred(); val newCred = "sonora-$nh"; val tk = token
        Remote.io.execute {
            val ok = Remote.ok("POST", "/password", tk, JSONObject().put("old", oldCred).put("new", newCred).toString())
            val err = Remote.lastError
            Remote.onMain { if (ok) { applyLocal(); onDone(null) } else onDone(if (err.isNotEmpty()) err else "Não deu para trocar agora. Tente de novo.") }
        }
    }

    // Apaga a conta aqui e no servidor (músicas, álbuns e clipes dela também).
    fun deleteAccount(onDone: (String?) -> Unit) {
        val mail = email; val tk = token
        fun local() {
            val a2 = accounts(); a2.remove(mail)
            accPrefs.edit().putString("accounts", a2.toString()).remove("session").apply()
            prefs.edit().remove("data_" + mail).apply()
            wipe()
            email = ""
        }
        if (!Remote.enabled || tk.isEmpty()) {
            if (Remote.enabled && !isGoogleAccount && tk.isEmpty()) { autoServerLogin(); return onDone("Conectando… tente de novo em alguns segundos.") }
            local(); return onDone(null)
        }
        Remote.io.execute {
            val ok = Remote.ok("DELETE", "/account", tk)
            Remote.onMain { if (ok) { local(); onDone(null) } else onDone("Sem conexão com a internet. Tente de novo.") }
        }
    }
    private fun hash(pass: String, salt: String): String {
        val d = java.security.MessageDigest.getInstance("SHA-256").digest((salt + pass).toByteArray())
        return d.joinToString("") { "%02x".format(it) }
    }

    private fun accounts(): JSONObject = try { JSONObject(accPrefs.getString("accounts", "{}") ?: "{}") } catch (e: Exception) { JSONObject() }

    // Limpa tudo da memória (a conta atual continua guardada no aparelho).
    private fun wipe() {
        accountType = ""; artistGenre = "Pop"; gender = "o"; about = ""; photo = ""; photoSynced = ""; myTracks.clear(); myPosts.clear(); Catalog.extra.clear(); Catalog.me = null
        name = "João"; premium = false; waitlist = false; notifRelease = true; notifFollow = true; notifMilestone = true; followsSynced = false; hadPremium = false; plan = "Mensal"; quality = "Normal"; clipsMuted = false; wifiOnly = false; shareListening = true; hideExplicit = false; resumeLast = true; autoplaySimilar = true; textSize = "Normal"; showBanners = true; dataSaver = false; eqPreset = "Desligado"; TextScale.v.value = 1f; Remote.dataSaver = false; Catalog.hideExplicitState.value = false; unread = 0
        liked.clear(); recents.clear(); playlists.clear(); savedPlaylists.clear(); savedAlbums.clear()
        followed.clear(); downloads.clear(); searches.clear(); likedPosts.clear(); savedPosts.clear(); comments.clear(); clipViews.clear(); viewedClips.clear(); watchSecs.clear(); pendingPings.clear(); myListeners = 0; myAlbums.clear(); Catalog.extraAlbums.clear(); trackPlays.clear(); playedTracks.clear(); lastTrack = ""; lastPos = 0; token = ""; uid = ""; synced.clear(); pendingDel.clear()
        Catalog.remoteArtists.clear(); Catalog.remoteTracks.clear(); Catalog.remoteAlbums.clear(); Catalog.remotePosts.clear()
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
        syncMe()
        save()
        serverAuth(pass)
        return null
    }

    // Entra (ou cria a conta) com o e-mail que o Google devolveu. A conta do Google não tem senha no app.
    fun hasAccount(mail: String): Boolean = accounts().has(mail.trim().lowercase())

    fun googleSignIn(mail: String, nm: String, type: String = "user", genre: String = "Pop", gen: String = "o"): String? {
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
            accountType = type; artistGenre = genre; gender = gen
            syncMe()
            save()
        } else {
            load()
            syncMe()
        }
        autoServerLogin()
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
        serverAuth(pass)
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
        if (list === followed && id.startsWith("r_")) pendingPings.add((if (on) "/follow/" else "/unfollow/") + id.removePrefix("r_"))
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
    // Temporizador de sono: pausa a música quando o tempo acaba.
    var sleepLeft by mutableStateOf(0f)
    var sleepMin by mutableStateOf(0)
    fun setSleep(min: Int) { sleepMin = min; sleepLeft = min * 60f }
    val queue = androidx.compose.runtime.mutableStateListOf<String>()
    var index by mutableStateOf(-1)
    var playing by mutableStateOf(false)
    var pos by mutableStateOf(0f)
    var shuffle by mutableStateOf(false)
    var repeat by mutableStateOf(0)
    var adLeft by mutableStateOf(0f)
    private var changes = 0
    private var listened = 0f
    private var waitingFile = false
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

    // Quando a fila acaba, coloca músicas parecidas (mesmo gênero) para continuar tocando.
    private fun addSimilar(): Boolean {
        val cur = current ?: return false
        if (cur.live) return false
        val pool = Catalog.allTracks.filter { it.genre == cur.genre && !it.live && it.id !in queue }.shuffled().take(10)
        if (pool.isEmpty()) return false
        queue.addAll(pool.map { it.id })
        return true
    }

    fun setEq(p: String) { app.eqPreset = p; app.save(); engine.eqPreset = p; engine.applyEq() }

    private fun startAt(i: Int) {
        engine.eqPreset = app.eqPreset
        index = i
        pos = 0f
        val t = current ?: return
        waitingFile = false
        val f0 = t.file
        if (f0.startsWith("http")) {
            val local = Remote.cachedPath(f0)
            if (local != null) engine.load(t.seed, 0f, local)
            else {
                // Música de outro usuário: baixa para o aparelho e só então toca.
                waitingFile = true
                engine.load(t.seed, 0f, "")
                Remote.io.execute {
                    val p = Remote.ensureLocal(f0)
                    Remote.onMain {
                        if (current?.id == t.id) {
                            waitingFile = false
                            if (p != null) { engine.load(t.seed, 0f, p); engine.setPlaying(playing && adLeft <= 0f) }
                            else { playing = false; engine.setPlaying(false) }
                        }
                    }
                }
            }
        } else engine.load(t.seed, 0f, f0)
        if (!t.live) { app.lastTrack = t.id; app.lastPos = 0; app.addRecent(t.id) }
        changes++
        if (ADS_ENABLED && !app.premium && !t.live && changes % 4 == 0) {
            adLeft = 5f
            playing = true
            engine.setPlaying(false)
        } else {
            adLeft = 0f
            playing = true
            engine.setPlaying(true)
        }
        if (waitingFile) engine.setPlaying(false)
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
        engine.setPlaying(playing && adLeft <= 0f && !waitingFile)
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
            if (repeat == 1 || !auto) n = 0 else if (app.autoplaySimilar && addSimilar()) {
                n = index + 1
            } else {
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
        if (t.file.startsWith("http")) return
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
        if (sleepLeft > 0f) {
            sleepLeft -= dt
            if (sleepLeft <= 0f) { sleepLeft = 0f; sleepMin = 0; if (playing) toggle() }
        }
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
