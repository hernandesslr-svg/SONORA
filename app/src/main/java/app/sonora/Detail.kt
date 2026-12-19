package app.sonora

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun Tile(modifier: Modifier, art: Int, title: String, sub: String, circle: Boolean = false, onClick: () -> Unit) {
    Column(modifier = modifier.clip(RoundedCornerShape(14.dp)).clickable { onClick() }) {
        Art(art, Modifier.fillMaxWidth().aspectRatio(1f), if (circle) CircleShape else RoundedCornerShape(14.dp))
        T(title, 16f, true, S.TX, Modifier.padding(top = 6.dp), maxLines = 1)
        T(sub, 14f, false, S.MU, maxLines = 1)
    }
}

@Composable
private fun TileGrid(items: List<List<Any>>, onClick: (Int) -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        items.chunked(2).forEachIndexed { r, row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEachIndexed { k, it2 ->
                    Tile(Modifier.weight(1f), it2[0] as Int, it2[1] as String, it2[2] as String) { onClick(r * 2 + k) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

// ───────────── Listas das categorias do Explorar ─────────────
@Composable
fun ListScreen(c: Ctx, kind: String) {
    val title = when (kind) {
        "made" -> "Feito para você"; "mixes" -> "Mixes para você"; "playlists" -> "Playlists"; "albums" -> "Álbuns"
        "radios" -> "Ao Vivo"; "new" -> "Lançamentos"; "top" -> "Mais Ouvidas"; "foryou" -> "Para Você"
        "recent" -> "Ouça novamente"; "featured" -> "Playlists em destaque"; "artists" -> "Artistas populares"
        "news" -> "Novidades de quem você segue"; "newtracks" -> "Lançamentos da semana"; else -> "Categorias"
    }
    Page {
        DetailBar(c, title)
        when (kind) {
            "made", "mixes", "playlists", "featured" -> {
                val pls = when (kind) { "made" -> Catalog.made; "mixes" -> Catalog.mixes; "featured" -> Catalog.featured; else -> Catalog.allPlaylists }
                TileGrid(pls.map { listOf(it.art, it.title, "${it.trackIds.size} músicas") }) { c.openPlaylist(pls[it].id) }
            }
            "albums" -> {
                val al = Catalog.allAlbums
                TileGrid(al.map { listOf(it.art, it.title, Catalog.artist(it.artistId)?.name ?: "") }) { c.openAlbum(al[it].id) }
            }
            "new" -> {
                val al = Catalog.allAlbums.sortedByDescending { it.year }
                TileGrid(al.map { listOf(it.art, it.title, "${it.year} · " + (Catalog.artist(it.artistId)?.name ?: "")) }) { c.openAlbum(al[it].id) }
            }
            "artists" -> {
                val ar = Catalog.allArtists.sortedByDescending { Catalog.fansValue(it.fans) }
                TileGrid(ar.map { listOf(it.art + 1, it.name, it.fans + " ouvintes") }) { c.openArtist(ar[it].id) }
            }
            "newtracks" -> {
                val ids = (Catalog.extra.toList() + Catalog.tracks.reversed()).filter { !it.live }.take(30).map { it.id }
                ids.forEachIndexed { i, id -> TrackRow(c, id, ids, i, quick = true) }
            }
            "news" -> {
                val follows = c.app.followed.toSet()
                val ids = Catalog.allTracks.filter { !it.live && it.artistId in follows }.map { it.id }
                if (ids.isEmpty()) T("Siga artistas para ver as novidades deles aqui.", 16f, false, S.MU, Modifier.padding(24.dp), center = true)
                ids.forEachIndexed { i, id -> TrackRow(c, id, ids, i) }
            }
            "radios" -> {
                val ids = Catalog.radios.map { it.id }
                Catalog.radios.forEach { r ->
                    val cur = c.player.current?.id == r.id
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { c.player.playList(ids, ids.indexOf(r.id)) }.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Art(r.art, Modifier.size(68.dp), RoundedCornerShape(12.dp)) { Ic(Ico.Live, 30.dp, Color.White, ) }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            T(r.title, 19f, true, if (cur) S.PINK else S.TX)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(S.RED).padding(horizontal = 7.dp, vertical = 2.dp)) { T("AO VIVO", 11f, true, Color.White) }
                                Spacer(Modifier.width(8.dp))
                                T(r.genre, 15f, false, S.MU)
                            }
                        }
                        Ic(if (cur && c.player.playing) Ico.Pause else Ico.Play, 30.dp, S.TX)
                    }
                }
            }
            "top" -> {
                val ids = Catalog.allTracks.filter { !it.live }.sortedByDescending { c.app.playsOf(it) }.take(30).map { it.id }
                ids.forEachIndexed { i, id -> TrackRow(c, id, ids, i) }
            }
            "foryou" -> {
                val followed = c.app.followed.toSet()
                val ids = Catalog.allTracks.sortedByDescending { (if (it.artistId in followed) 1_000_000_000 else 0) + it.plays }.take(20).map { it.id }
                ids.forEachIndexed { i, id -> TrackRow(c, id, ids, i) }
            }
            "recent" -> {
                val ids = c.app.recents.toList()
                if (ids.isEmpty()) T("Você ainda não ouviu nada.", 16f, false, S.MU, Modifier.padding(24.dp), center = true)
                ids.forEachIndexed { i, id -> TrackRow(c, id, ids, i) }
            }
            else -> GenreGrid(c)
        }
    }
}

// ───────────── Playlist / álbum / favoritas ─────────────
@Composable
private fun CollectionPage(c: Ctx, title: String, desc: String, art: Int, ids: List<String>, menuKind: String, menuId: String, removable: (String) -> Unit = {}, canRemove: Boolean = false, sub: String = "", quick: Boolean = false, bar: @Composable () -> Unit = {}) {
    val total = ids.sumOf { Catalog.track(it)?.dur ?: 0 }
    Page(glow = true) {
        DetailBar(c, "") {
            bar()
            if (menuKind.isNotEmpty()) IconBtn(Ico.More, onClick = { c.sheet(menuKind, menuId) })
        }
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Art(art, Modifier.size(220.dp).border(1.dp, S.LN, RoundedCornerShape(20.dp)), RoundedCornerShape(20.dp))
            Spacer(Modifier.height(16.dp))
            T(title, 28f, true, S.TX, center = true)
            if (desc.isNotEmpty()) T(desc, 15f, false, S.MU, center = true)
            T(sub.ifEmpty { "${ids.size} músicas · ${total / 60} min" }, 14f, false, S.MU, Modifier.padding(top = 2.dp), center = true)
        }
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PinkButton("Tocar", Ico.Play, Modifier.weight(1f)) { if (ids.isNotEmpty()) c.player.playList(ids) else c.toast("Esta lista está vazia.") }
            GhostButton("Aleatório", Ico.Shuffle, Modifier.weight(1f)) { if (ids.isNotEmpty()) c.player.playList(ids, shuffleOn = true) else c.toast("Esta lista está vazia.") }
        }
        if (ids.isEmpty()) T("Nenhuma música ainda. Use o ⋮ de qualquer música e escolha “Adicionar à playlist”.", 16f, false, S.MU, Modifier.padding(24.dp), center = true)
        ids.forEachIndexed { i, id ->
            TrackRow(c, id, ids, i, onRemove = if (canRemove) ({ removable(id) }) else null, quick = quick)
        }
    }
}

@Composable
fun PlaylistScreen(c: Ctx, id: String) {
    when {
        id == "liked" -> CollectionPage(c, "Minhas favoritas", "Todas as músicas que você curtiu", 1, c.app.liked.toList(), "", "")
        id.startsWith("u:") -> {
            val p = c.app.userPlaylist(id.removePrefix("u:"))
            if (p == null) { Page { DetailBar(c, "Playlist"); T("Esta playlist não existe mais.", 16f, false, S.MU, Modifier.padding(24.dp)) } }
            else CollectionPage(c, p.name, "Playlist sua", 6, p.tracks.toList(), "plmenu", id, removable = { t -> p.tracks.remove(t); c.app.save() }, canRemove = true)
        }
        else -> {
            val p = Catalog.playlist(id)
            if (p == null) { Page { DetailBar(c, "Playlist"); T("Playlist não encontrada.", 16f, false, S.MU, Modifier.padding(24.dp)) } }
            else CollectionPage(c, p.title, p.desc, p.art, p.trackIds, "plmenu", id)
        }
    }
}

@Composable
fun AlbumScreen(c: Ctx, id: String) {
    val a = Catalog.album(id)
    if (a == null) { Page { DetailBar(c, "Álbum"); T("Álbum não encontrado.", 16f, false, S.MU, Modifier.padding(24.dp)) }; return }
    val artist = Catalog.artist(a.artistId)
    val plays = a.trackIds.sumOf { tid -> Catalog.track(tid)?.let { tt -> c.app.playsOf(tt) } ?: 0 }
    CollectionPage(
        c, a.title, "", a.art, a.trackIds, "album", id,
        sub = (artist?.name ?: "") + " · Álbum · ${a.year} · ${a.trackIds.size} músicas · " + playsText(plays), quick = true,
        bar = {
            if (a.artistId == "me") {
                val pill = RoundedCornerShape(16.dp)
                Row(
                    modifier = Modifier.padding(end = 4.dp).height(32.dp).clip(pill).border(1.dp, Color(0x59FFFFFF), pill).clickable { c.nav.open("albumedit", id) }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Ic(Ico.Edit, 15.dp, Color.White)
                    Spacer(Modifier.width(6.dp))
                    T("Editar", 14f, true, Color.White)
                }
            }
        }
    )
}

// ───────────── Artista ─────────────
@Composable
fun ArtistScreen(c: Ctx, id: String) {
    val a = Catalog.artist(id)
    if (a == null) { Page { DetailBar(c, "Artista"); T("Artista não encontrado.", 16f, false, S.MU, Modifier.padding(24.dp)) }; return }
    val following = c.app.followed.contains(id)
    val ids = Catalog.allTracks.filter { it.artistId == id }.map { it.id }
    Page(glow = true) {
        DetailBar(c, "") { IconBtn(Ico.Share, onClick = { c.share("Conheça ${a.name} no SONORA!") }) }
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Avatar(a.art, 150.dp)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                T(a.name, 30f, true, S.TX)
                if (a.id != "me" || c.app.isVerifiedArtist) {
                    Spacer(Modifier.width(8.dp))
                    Verified(22.dp)
                }
            }
            val totalPlays = Catalog.allTracks.filter { it.artistId == a.id }.sumOf { c.app.playsOf(it) }
            T(a.genre + " · " + a.fans + (if (a.fans == "1") " ouvinte" else " ouvintes") + " · " + playsText(totalPlays), 15f, false, S.MU)
        }
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PinkButton("Tocar", Ico.Play, Modifier.weight(1f)) { c.player.playList(ids) }
            GhostButton(if (following) "Seguindo" else "Seguir", if (following) Ico.Check else Ico.Plus, Modifier.weight(1f)) {
                c.app.toggle(c.app.followed, id)
                c.toast(if (following) "Você deixou de seguir ${a.name}" else "Agora você segue ${a.name}")
            }
        }
        Section("Populares")
        ids.forEachIndexed { i, tid -> TrackRow(c, tid, ids, i) }
        Section("Álbuns")
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Catalog.allAlbums.filter { it.artistId == id }.forEach { al ->
                CoverCard(al.art, al.title, "${al.year} · Álbum", 150, plays = playsText(al.trackIds.sumOf { tid -> Catalog.track(tid)?.let { tt -> c.app.playsOf(tt) } ?: 0 })) { c.openAlbum(al.id) }
            }
        }
        val clips = (c.app.myPosts.toList() + Catalog.allPosts).filter { it.artistId == id && it.video.isNotEmpty() }
        if (clips.isNotEmpty()) {
            Section("Mix")
            MixGrid(c, clips, own = false)
        }
        Section("Sobre")
        T(a.bio, 16f, false, Color(0xFFE6E0EE), Modifier.padding(horizontal = 16.dp))
    }
}

@Composable
fun GenreScreen(c: Ctx, genre: String) {
    val ids = Catalog.allTracks.filter { it.genre == genre }.map { it.id }
    val artists = Catalog.allArtists.filter { it.genre == genre }
    Page(glow = true) {
        DetailBar(c, "")
        Art(genreArtFor(c, genre), Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(140.dp), RoundedCornerShape(20.dp)) {
            Box(modifier = Modifier.matchParentSize().background(Brush.verticalGradient(0.3f to Color.Transparent, 1f to Color(0xAA000000))))
            T(genre, 36f, true, Color.White, Modifier.align(Alignment.BottomStart).padding(16.dp))
        }
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PinkButton("Tocar", Ico.Play, Modifier.weight(1f)) { c.player.playList(ids) }
            GhostButton("Aleatório", Ico.Shuffle, Modifier.weight(1f)) { c.player.playList(ids, shuffleOn = true) }
        }
        if (artists.isNotEmpty()) {
            Section("Artistas")
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                artists.forEach { a ->
                    Column(modifier = Modifier.width(100.dp).clickable { c.openArtist(a.id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Avatar(a.art, 90.dp)
                        T(a.name, 14f, true, S.TX, Modifier.padding(top = 4.dp), maxLines = 1, center = true)
                    }
                }
            }
        }
        Section("Músicas")
        ids.forEachIndexed { i, id -> TrackRow(c, id, ids, i) }
    }
}

// ───────────── Buscar ─────────────
@Composable
fun SearchScreen(c: Ctx) {
    var query by remember { mutableStateOf("") }
    val q = query.trim()
    // Já mostra opções desde a primeira letra: com 1 letra, só o que começa com ela.
    fun hit(s: String): Boolean = if (q.length == 1) s.startsWith(q, true) else s.contains(q, true)
    fun firstScore(s: String): Int = if (s.startsWith(q, true)) 1 else 0
    val songs = if (q.isEmpty()) emptyList() else Catalog.allTracks.filter { t -> !t.live && (hit(t.title) || hit(Catalog.artist(t.artistId)?.name ?: "") || (q.length > 1 && t.genre.contains(q, true))) }
        .sortedByDescending { t -> firstScore(t.title) * 2 + firstScore(Catalog.artist(t.artistId)?.name ?: "") }
    val albums = if (q.isEmpty()) emptyList() else Catalog.allAlbums.filter { a -> hit(a.title) || hit(Catalog.artist(a.artistId)?.name ?: "") }
    val artists = if (q.isEmpty()) emptyList() else Catalog.allArtists.filter { a -> hit(a.name) || (q.length > 1 && a.genre.contains(q, true)) }
    val lists = if (q.isEmpty()) emptyList() else Catalog.allPlaylists.filter { hit(it.title) }
    Page {
        TopBar { TopActions(c) }
        BigTitle("Buscar")
        Spacer(Modifier.height(10.dp))
        val fieldShape = RoundedCornerShape(28.dp)
        Row(
            modifier = Modifier.padding(horizontal = 14.dp).fillMaxWidth().height(56.dp).clip(fieldShape).background(Color(0xFF120B1C))
                .border(2.dp, PinkBrush, fieldShape).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Ic(Ico.Search, 28.dp, S.TX)
            Spacer(Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) T("Buscar músicas, artistas, álbuns ou playlists", 16f, false, S.MU, maxLines = 1)
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = S.TX, fontSize = 16.sp),
                    cursorBrush = SolidColor(S.TX),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { c.app.addSearch(query) }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) Box(modifier = Modifier.size(32.dp).clip(CircleShape).clickable { query = "" }, contentAlignment = Alignment.Center) { Ic(Ico.Close, 22.dp, S.TX) }
        }
        if (q.isEmpty()) {
            if (c.app.searches.isNotEmpty()) {
                Row(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    T("Buscas recentes", 20f, true, S.TX, Modifier.weight(1f))
                    Box(modifier = Modifier.clickable { c.app.searches.clear(); c.app.save() }) { T("Limpar tudo", 15f, false, S.PINK) }
                }
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    c.app.searches.toList().forEach { r ->
                        Row(
                            modifier = Modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF1E1B24)).border(1.dp, S.LN, RoundedCornerShape(22.dp))
                                .clickable { query = r }.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Ic(Ico.Clock, 22.dp, S.TX)
                            Spacer(Modifier.width(8.dp))
                            T(r, 16f, false, S.TX, maxLines = 1)
                            Spacer(Modifier.width(10.dp))
                            Box(modifier = Modifier.size(24.dp).clickable { c.app.searches.remove(r); c.app.save() }, contentAlignment = Alignment.Center) { Ic(Ico.Close, 20.dp, S.TX) }
                        }
                    }
                }
            }
            ExploreSections(c)
            val hot = Catalog.allTracks.filter { !it.live }.sortedByDescending { c.app.playsOf(it) }.take(5).map { it.id }
            if (hot.isNotEmpty()) {
                Section("Em alta")
                hot.forEachIndexed { i, id -> TrackRow(c, id, hot, i) }
            }
        } else {
            T("Resultados da busca", 22f, true, S.TX, Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp))
            if (songs.isEmpty() && albums.isEmpty() && artists.isEmpty() && lists.isEmpty()) {
                T("Nada encontrado para “$q”.", 16f, false, S.MU, Modifier.padding(16.dp))
            }
            if (songs.isNotEmpty()) {
                SearchHead(Ico.Note, "Músicas")
                val ids = songs.map { it.id }
                ids.take(8).forEach { id -> TrackRow(c, id, ids, quick = true) }
            }
            if (albums.isNotEmpty()) {
                SearchHead(Ico.Disc, "Álbuns")
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    albums.forEach { a -> CoverCard(a.art, a.title, Catalog.artist(a.artistId)?.name ?: "", 130, plays = playsText(a.trackIds.sumOf { tid -> Catalog.track(tid)?.let { tt -> c.app.playsOf(tt) } ?: 0 })) { c.app.addSearch(q); c.openAlbum(a.id) } }
                }
            }
            if (artists.isNotEmpty()) {
                SearchHead(Ico.User, "Artistas")
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    artists.forEach { a ->
                        Column(modifier = Modifier.width(96.dp).clickable { c.app.addSearch(q); c.openArtist(a.id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                            Avatar(a.art, 86.dp)
                            Row(modifier = Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                T(a.name, 13f, false, S.TX, Modifier.weight(1f, fill = false), maxLines = 1)
                                if (a.id != "me" || c.app.isVerifiedArtist) {
                                    Spacer(Modifier.width(3.dp))
                                    Verified(14.dp)
                                }
                            }
                        }
                    }
                }
            }
            if (lists.isNotEmpty()) {
                SearchHead(Ico.PlaylistAdd, "Playlists")
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    lists.forEach { p -> CoverCard(p.art, p.title, "${p.trackIds.size} músicas", 130) { c.app.addSearch(q); c.openPlaylist(p.id) } }
                }
            }
        }
    }
}

@Composable
private fun SearchHead(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Ic(icon, 24.dp, S.TX)
        Spacer(Modifier.width(10.dp))
        T(text, 19f, true, S.TX)
    }
}

// ───────────── Notificações ─────────────
@Composable
fun NotifsScreen(c: Ctx) {
    LaunchedEffect(Unit) {
        c.app.unread = 0
        c.app.save()
    }
    Page(glow = true) {
        DetailBar(c, "Notificações")
        if (Catalog.notes.isEmpty()) T("Nenhuma notificação por enquanto.", 16f, false, S.MU, Modifier.padding(24.dp), center = true)
        Catalog.notes.forEach { n ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { if (n.artistId != null) c.openArtist(n.artistId) else c.nav.goTab(Tab.Premium) }.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val a = n.artistId?.let { Catalog.artist(it) }
                if (a != null) Avatar(a.art, 52.dp) else Box(modifier = Modifier.size(52.dp).clip(CircleShape).background(Color(0x33FF8A1F)), contentAlignment = Alignment.Center) { Ic(Ico.Crown, 26.dp, S.PINK) }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    T(n.text, 16f, false, S.TX)
                    T(n.ago, 13f, false, S.MU)
                }
            }
        }
    }
}

// ───────────── Configurações / perfil ─────────────
private val GoldC = Color(0xFFFFC53D)

@Composable
fun SettingsScreen(c: Ctx) {
    Page(glow = true) {
        DetailBar(c, "Configurações")
        val cardShape = RoundedCornerShape(20.dp)
        // Cartão do perfil
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().clip(cardShape).background(S.CARD).border(1.dp, S.LN, cardShape).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(c.app.avatarIndex, 64.dp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T(c.app.name, 22f, true, S.TX, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                    if (c.app.premium) { Spacer(Modifier.width(8.dp)); Ic(Ico.CrownF, 22.dp, GoldC) }
                }
                T(maskMail(c.app.email), 14f, false, S.MU, maxLines = 1)
                Spacer(Modifier.height(6.dp))
                Box(modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF26222D)).padding(horizontal = 10.dp, vertical = 2.dp)) {
                    T((if (c.app.isArtist) "Artista · " else "") + (if (c.app.premium) "Premium ${c.app.plan}" else "Plano Grátis"), 12f, false, S.MU)
                }
            }
            Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(0x14FFFFFF)).clickable { c.sheet("name") }, contentAlignment = Alignment.Center) { Ic(Ico.Edit, 22.dp, S.TX) }
        }
        // Cartão dourado do Premium
        val gShape = RoundedCornerShape(20.dp)
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(gShape)
                .background(Brush.linearGradient(listOf(Color(0xFF5B3A0C), Color(0xFFB7791F), Color(0xFFE0A030))))
                .clickable { c.nav.goTab(Tab.Premium) }.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                T("PREMIUM", 12f, true, Color(0xFFFFE3A0))
                T(if (c.app.premium) "Plano ${c.app.plan} ativo" else "Em breve: offline e áudio em alta qualidade", 19f, true, Color.White)
                Spacer(Modifier.height(10.dp))
                Box(modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(Color.White).padding(horizontal = 18.dp, vertical = 9.dp)) {
                    T(if (c.app.premium) "Gerenciar assinatura" else "Lista de espera", 14f, true, Color(0xFF111111))
                }
            }
            Ic(Ico.CrownF, 54.dp, Color(0x66FFE3A0))
        }
        Spacer(Modifier.height(10.dp))
        SetGroup {
            SetItem(Ico.User, "Conta e segurança", "Perfil, senha e tipo de conta") { c.nav.open("setacc") }
            SetItem(Ico.Lock, "Privacidade", "Suas ouvidas e conteúdo explícito") { c.nav.open("setpriv") }
            SetItem(Ico.Headphones, "Reprodução", "Qualidade, equalizador e sono") { c.nav.open("setplay") }
            SetItem(Ico.Bell, "Notificações", "Lançamentos, seguidores e comentários") { c.nav.open("setnot") }
            SetItem(Ico.Eye, "Aparência", "Tamanho do texto e Início") { c.nav.open("setapp") }
            SetItem(Ico.ArrowDown, "Dados e armazenamento", "Wi-Fi e arquivos temporários", last = true) { c.nav.open("setdata") }
        }
        Spacer(Modifier.height(18.dp))
        Box(
            modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp)).background(S.CARD).border(1.dp, S.LN, RoundedCornerShape(25.dp)).clickable { c.sheet("logout") },
            contentAlignment = Alignment.Center
        ) { T("Sair da conta", 16f, false, S.TX) }
        T("SONORA · versão ${BuildConfig.VERSION_NAME}", 12f, false, S.MU, Modifier.fillMaxWidth().padding(top = 16.dp), center = true)
        Spacer(Modifier.height(24.dp))
    }
}

// Subtelas das Configurações: setacc, setpriv, setplay, setdata
@Composable
fun SettingsSub(c: Ctx, kind: String) {
    Page(glow = true) {
        when (kind) {
            "setacc" -> {
                DetailBar(c, "Conta e segurança")
                SetTitle("Perfil")
                SetGroup {
                    var showMail by remember { mutableStateOf(false) }
                    SetItem(Ico.Edit, "Editar perfil", "Nome e foto") { c.sheet("name") }
                    SetItem(Ico.User, "E-mail", if (showMail) c.app.email else maskMail(c.app.email), chevron = false) { showMail = !showMail }
                    if (c.app.isArtist) SetItem(Ico.Note, "Tipo de conta", "Artista · ${c.app.artistGenre}", last = true, chevron = false) { }
                    else SetItem(Ico.Note, "Virar artista", "Publique suas músicas e clipes", last = true) { c.sheet("beartist") }
                }
                if (!c.app.isGoogleAccount) {
                    SetTitle("Segurança")
                    SetGroup { SetItem(Ico.Lock, "Mudar senha", "Troca a senha e sai dos outros aparelhos", last = true) { c.sheet("chpass") } }
                }
                SetTitle("Zona de risco")
                val red = Color(0xFFC9525F)
                val rs = RoundedCornerShape(18.dp)
                Column(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(rs).background(S.CARD).border(1.dp, red.copy(alpha = 0.45f), rs).padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Ic(Ico.Trash, 20.dp, red); Spacer(Modifier.width(10.dp)); T("Excluir minha conta", 16f, true, red) }
                    T("Apaga a conta e tudo que você publicou (músicas, álbuns e clipes). Não dá para desfazer.", 13f, false, S.MU, Modifier.padding(top = 6.dp))
                    Spacer(Modifier.height(12.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(22.dp)).border(1.dp, red, RoundedCornerShape(22.dp)).clickable { c.sheet("delaccount") }, contentAlignment = Alignment.Center) {
                        T("Excluir conta", 15f, true, red)
                    }
                }
            }
            "setnot" -> {
                DetailBar(c, "Notificações")
                SetTitle("Avisos no celular")
                SetGroup {
                    SetSwitch("Lançamentos", "Quando um artista que você segue publica música, álbum ou clipe", c.app.notifRelease) { c.app.notifRelease = it; c.app.save() }
                    if (c.app.isArtist) {
                        SetSwitch("Novos seguidores", "Quando alguém começa a te seguir", c.app.notifFollow) { c.app.notifFollow = it; c.app.save() }
                        SetSwitch("Comentários", "Quando alguém comenta num clipe seu", c.app.notifComment) { c.app.notifComment = it; c.app.save() }
                        SetSwitch("Marcos de ouvidas", "Quando uma música sua chega a 10, 100, 1.000 ouvidas…", c.app.notifMilestone, last = true) { c.app.notifMilestone = it; c.app.save() }
                    } else {
                        SetSwitch("Novos seguidores", "Quando alguém começa a te seguir", c.app.notifFollow, last = true) { c.app.notifFollow = it; c.app.save() }
                    }
                }
            }
            "setpriv" -> {
                DetailBar(c, "Privacidade")
                SetTitle("Privacidade")
                SetGroup {
                    SetSwitch("Contar minhas ouvidas", "Desligue para ouvir sem entrar nos números dos artistas", c.app.shareListening) { c.app.shareListening = it; c.app.save() }
                    SetSwitch("Ocultar conteúdo explícito", "Esconde músicas marcadas como explícitas", c.app.hideExplicit, last = true) {
                        c.app.hideExplicit = it; Catalog.hideExplicitState.value = it; c.app.save()
                    }
                }
            }
            "setplay" -> {
                DetailBar(c, "Reprodução")
                SetTitle("Qualidade do áudio")
                Row(modifier = Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QualityCard("Normal", "128 kbps · gasta menos dados", c.app.quality == "Normal", false, Modifier.weight(1f)) { c.app.quality = "Normal"; c.app.save() }
                    QualityCard("Alta", "320 kbps · som melhor", c.app.quality == "Alta", true, Modifier.weight(1f)) {
                        if (c.isPremiumOr("O áudio de alta qualidade é do plano Premium.")) { c.app.quality = "Alta"; c.app.save() }
                    }
                }
                SetTitle("Ao tocar")
                SetGroup {
                    SetSwitch("Tocar músicas parecidas", "Quando a fila acabar, continua com o mesmo gênero", c.app.autoplaySimilar) { c.app.autoplaySimilar = it; c.app.save() }
                    SetSwitch("Clipes do Mix sem som", "Você liga o som em cada clipe", c.app.clipsMuted, last = true) { c.app.clipsMuted = it; c.app.save() }
                }
                SetTitle("Equalizador")
                val es = RoundedCornerShape(18.dp)
                Column(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(es).background(S.CARD).border(1.dp, S.LN, es).padding(16.dp)) {
                    T("Ajusta graves e agudos do som", 13f, false, S.MU)
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Desligado", "Graves", "Agudos", "Vocal", "Pop", "Rock").forEach { p ->
                            PinkChip(p, c.app.eqPreset == p) { c.player.setEq(p) }
                        }
                    }
                }
                SetTitle("Temporizador de sono")
                val left = kotlin.math.ceil(c.player.sleepLeft / 60f).toInt()
                val ss = RoundedCornerShape(18.dp)
                Column(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(ss).background(S.CARD).border(1.dp, S.LN, ss).padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Ic(Ico.Moon, 22.dp, S.TX); Spacer(Modifier.width(10.dp)); T("Pausar a música depois de", 16f, false, S.TX) }
                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Desligado", 15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "1 hora").forEach { (m, label) ->
                            PinkChip(label, c.player.sleepMin == m) { c.player.setSleep(m); if (m > 0) c.toast("A música para em $label.") }
                        }
                    }
                    if (c.player.sleepMin > 0) T("Faltam $left min para pausar", 13f, false, S.MU, Modifier.padding(top = 12.dp))
                }
            }
            "setapp" -> {
                DetailBar(c, "Aparência")
                SetTitle("Texto")
                val ts = RoundedCornerShape(18.dp)
                Column(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(ts).background(S.CARD).border(1.dp, S.LN, ts).padding(16.dp)) {
                    T("Tamanho do texto", 16f, false, S.TX)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Normal", "Grande", "Maior").forEach { s -> PinkChip(s, c.app.textSize == s) { c.app.changeTextSize(s) } }
                    }
                    T("Assim fica o texto no app todo.", 15f, false, S.MU, Modifier.padding(top = 14.dp))
                }
                SetTitle("Início")
                SetGroup {
                    SetSwitch("Banners no Início", "Mostra os destaques no topo", c.app.showBanners, last = true) { c.app.showBanners = it; c.app.save() }
                }
            }
            else -> {
                DetailBar(c, "Dados e armazenamento")
                var cacheMb by remember { mutableStateOf(Remote.cacheSize() / 1048576) }
                SetTitle("Dados")
                SetGroup {
                    SetSwitch("Economia de dados", "Não carrega as miniaturas dos clipes e atualiza o Início mais devagar", c.app.dataSaver) { c.app.dataSaver = it; c.app.applyLook(); c.app.save() }
                    SetSwitch("Enviar só no Wi-Fi", "Músicas, álbuns e clipes que você publica", c.app.wifiOnly, last = true) { c.app.wifiOnly = it; c.app.save() }
                }
                SetTitle("Armazenamento")
                SetGroup {
                    SetItem(Ico.ArrowDown, "Limpar arquivos temporários", "$cacheMb MB de músicas e clipes baixados") { Remote.clearCache(); cacheMb = 0; c.toast("Arquivos temporários apagados") }
                    SetItem(Ico.Trash, "Remover todos os downloads", last = true) { c.app.downloads.clear(); c.app.save(); c.toast("Downloads removidos") }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun QualityCard(title: String, sub: String, selected: Boolean, premium: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier.clip(shape).background(S.CARD).border(if (selected) 2.dp else 1.dp, if (selected) S.PINK else S.LN, shape).clickable { onClick() }.padding(14.dp)
    ) {
        T(title, 16f, true, S.TX)
        T(sub, 13f, false, S.MU)
        if (premium) {
            Row(modifier = Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Ic(Ico.CrownF, 14.dp, GoldC); Spacer(Modifier.width(5.dp)); T("Premium", 12f, true, GoldC)
            }
        }
    }
}

@Composable
private fun SetTitle(text: String) {
    T(text, 14f, true, S.MU, Modifier.padding(start = 20.dp, end = 16.dp, top = 18.dp, bottom = 8.dp))
}

@Composable
private fun SetGroup(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(shape).background(S.CARD).border(1.dp, S.LN, shape), content = content)
}

@Composable
private fun SetItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String = "",
    last: Boolean = false, chevron: Boolean = true, tint: Color = S.TX, onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(Color(0x14FFFFFF)), contentAlignment = Alignment.Center) { Ic(icon, 22.dp, tint) }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            T(title, 16f, false, S.TX, maxLines = 1)
            if (sub.isNotEmpty()) T(sub, 13f, false, S.MU, maxLines = 1)
        }
        if (chevron) Ic(Ico.ChevR, 18.dp, S.MU)
    }
    if (!last) Box(modifier = Modifier.padding(start = 66.dp).fillMaxWidth().height(1.dp).background(S.LN))
}

// ───────────── Fila ─────────────
@Composable
fun QueueScreen(c: Ctx) {
    val p = c.player
    Page {
        DetailBar(c, "Fila de reprodução") {
            Box(modifier = Modifier.clickable {
                if (p.queue.size > 1) {
                    for (i in p.queue.size - 1 downTo 0) if (i != p.index) p.removeAt(i)
                }
            }.padding(8.dp)) { T("Limpar", 15f, true, S.PINK) }
        }
        if (p.queue.isEmpty()) T("A fila está vazia.", 16f, false, S.MU, Modifier.padding(24.dp), center = true)
        p.queue.toList().forEachIndexed { i, id ->
            val t = Catalog.track(id)
            if (t != null) {
                val cur = i == p.index
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { p.playAt(i) }.padding(horizontal = 16.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Art(t.art, Modifier.size(52.dp), RoundedCornerShape(8.dp)) { if (cur) Ic(Ico.Wave, 22.dp, Color.White) }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        T(t.title, 17f, true, if (cur) S.PINK else S.TX, maxLines = 1)
                        T(if (cur) "Tocando agora" else (Catalog.artist(t.artistId)?.name ?: ""), 14f, false, S.MU, maxLines = 1)
                    }
                    if (!cur) Box(modifier = Modifier.size(44.dp).clip(CircleShape).clickable { p.removeAt(i) }, contentAlignment = Alignment.Center) { Ic(Ico.Close, 22.dp, S.MU) }
                }
            }
        }
    }
}

@Composable
private fun SetSwitch(title: String, sub: String, on: Boolean, last: Boolean = false, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onChange(!on) }.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            T(title, 16f, false, S.TX)
            if (sub.isNotEmpty()) T(sub, 13f, false, S.MU)
        }
        Spacer(Modifier.width(10.dp))
        androidx.compose.material3.Switch(
            checked = on, onCheckedChange = { onChange(it) },
            colors = androidx.compose.material3.SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = S.PINK, uncheckedThumbColor = S.MU, uncheckedTrackColor = Color(0xFF26222D), uncheckedBorderColor = S.LN)
        )
    }
    if (!last) Box(modifier = Modifier.padding(start = 14.dp).fillMaxWidth().height(1.dp).background(S.LN))
}

// Esconde o e-mail: h••••@gmail.com
private fun maskMail(e: String): String {
    val at = e.indexOf("@")
    if (at <= 0) return "••••••"
    val local = e.substring(0, at)
    return local.take(1) + "•".repeat(minOf(local.length - 1, 6).coerceAtLeast(2)) + e.substring(at)
}
