package app.sonora

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp

private val CardShape = RoundedCornerShape(16.dp)

// ───────────── Início ─────────────
@Composable
fun HomeScreen(c: Ctx) {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    val greet = if (hour in 5..11) "Bom dia" else if (hour in 12..17) "Boa tarde" else "Boa noite"
    val sub = if (hour in 5..11) "Que tal começar o dia com música boa?" else if (hour in 12..17) "Uma trilha para a sua tarde." else "Que tal uma boa música para relaxar?"
    Page(glow = true) {
        TopBar { TopActions(c) }
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(54.dp).clip(CircleShape).background(Color(0x33FF8A1F)), contentAlignment = Alignment.Center) {
                Ic(if (greet == "Boa noite") Ico.Moon else Ico.Sun, 28.dp, Color(0xFFFFC98A))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                T("$greet, ${c.app.name}", 28f, true, S.TX, maxLines = 1)
                T(sub, 15f, false, S.MU)
            }
        }
        Section("Feito para você", onAll = { c.nav.open("list", "made") }, all = "Ver tudo")
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(Catalog.made) { p ->
                val on = c.player.current != null && c.player.queue.toList() == p.trackIds
                Box(
                    modifier = Modifier.width(150.dp).height(215.dp).clip(CardShape).border(1.dp, S.LN, CardShape).clickable { c.openPlaylist(p.id) }
                ) {
                    Art(p.art, Modifier.fillMaxWidth().height(215.dp), CardShape)
                    Box(modifier = Modifier.fillMaxWidth().height(215.dp).background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color(0xCC000000))))
                    if (on) Box(modifier = Modifier.align(Alignment.TopStart).padding(10.dp)) { NowBars(c.player.playing, 20.dp, Color.White) }
                    Box(modifier = Modifier.align(Alignment.Center).padding(top = 20.dp).clickable { if (on) c.player.toggle() else c.player.playList(p.trackIds) }) { PlayBadge(40.dp, pause = on && c.player.playing) }
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                        T(p.title, 18f, true, S.TX, maxLines = 2)
                        T(p.desc, 13f, false, Color(0xFFE6E0EE), maxLines = 2)
                    }
                }
            }
        }
        Section("Ouça novamente", onAll = { c.nav.open("list", "recent") }, all = "Ver tudo")
        val again = if (c.app.recents.isNotEmpty()) c.app.recents.toList().take(8) else Catalog.allTracks.sortedByDescending { it.plays }.take(8).map { it.id }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(again) { id ->
                val t = Catalog.track(id)
                if (t != null) CoverCard(t.art, t.title, Catalog.artist(t.artistId)?.name ?: "", 112, nowPlaying = if (c.player.current?.id == id) c.player.playing else null) {
                    if (c.player.current?.id == id) c.player.toggle() else c.player.playList(again, again.indexOf(id))
                }
            }
        }
        if (c.app.myTracks.isNotEmpty()) {
            Section("Seus lançamentos")
            val mine = c.app.myTracks.map { it.id }
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(mine) { id ->
                    val t = Catalog.track(id)
                    if (t != null) CoverCard(t.art, t.title, "Publicada por você", 112, nowPlaying = if (c.player.current?.id == id) c.player.playing else null) {
                        if (c.player.current?.id == id) c.player.toggle() else c.player.playList(mine, mine.indexOf(id))
                    }
                }
            }
        }
        Section("Mixes para você", onAll = { c.nav.open("list", "mixes") }, all = "Ver tudo")
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Catalog.mixes.forEach { p ->
                Art(p.art, Modifier.weight(1f).height(130.dp).clickable { c.openPlaylist(p.id) }, CardShape) {
                    Ic(if (p.id == "x2") Ico.Star else if (p.id == "x3") Ico.Crown else Ico.Headphones, 34.dp, Color(0xCCFFFFFF))
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                        T(p.title, 19f, true, S.TX, maxLines = 1)
                        T(p.desc, 12f, false, Color(0xFFF0EAF7), maxLines = 3)
                    }
                }
            }
        }
    }
}

// ───────────── Mix (publicações e clipes dos artistas) ─────────────
// Clipe publicado pelo artista. Toca sozinho (com som) quando está no meio da tela; toque pausa.
// Se o arquivo já tem faixas pretas gravadas, o card mostra só a parte com imagem.
object ClipFocus {
    val cand = androidx.compose.runtime.mutableStateMapOf<String, Float>()
    val active: String? get() = cand.minByOrNull { it.value }?.key
}

@Composable
private fun ClipView(c: Ctx, postId: String, path: String) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val uri = remember(path) { android.net.Uri.fromFile(java.io.File(path)) }
    val info by androidx.compose.runtime.produceState<ClipInfo?>(null, path) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { clipInfo(ctx, uri) }
    }
    val ctl = remember(path) { VideoCtl(ctx, uri).also { it.loop = true; it.muted = false } }
    var userPaused by remember(path) { mutableStateOf(false) }
    var muted by remember(path) { mutableStateOf(false) }
    val active = ClipFocus.active == path
    val screenH = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * androidx.compose.ui.platform.LocalDensity.current.density
    androidx.compose.runtime.DisposableEffect(path) { onDispose { ClipFocus.cand.remove(path); ctl.release() } }
    // Controles (pausar e barra) ficam escondidos; aparecem ao tocar na tela.
    var ui by remember(path) { mutableStateOf(false) }
    var tapKey by remember(path) { mutableStateOf(0) }
    var dragging by remember(path) { mutableStateOf(false) }
    var pos by remember(path) { mutableStateOf(0) }
    var dur by remember(path) { mutableStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(active) {
        if (!active) { userPaused = false; ui = false }
    }
    // Conta 1 visualização depois de 1 minuto assistido (uma vez por usuário).
    androidx.compose.runtime.LaunchedEffect(playing) {
        while (playing && !c.app.viewedClips.contains(postId)) {
            kotlinx.coroutines.delay(1000)
            val t = (c.app.watchSecs[postId] ?: 0) + 1
            c.app.watchSecs[postId] = t
            if (t >= 60) c.app.addView(postId)
        }
    }
    androidx.compose.runtime.LaunchedEffect(ui, tapKey, dragging) {
        if (ui && !dragging) { kotlinx.coroutines.delay(3000); ui = false }
    }
    androidx.compose.runtime.LaunchedEffect(active, ui) {
        while (active && ui) {
            if (!dragging) { pos = ctl.pos(); dur = ctl.dur() }
            kotlinx.coroutines.delay(120)
        }
    }
    // Saiu do app (home, outro app, tela apagada): o clipe para. Voltou: continua.
    var inBg by remember(path) { mutableStateOf(false) }
    androidx.compose.runtime.DisposableEffect(path) {
        var x: android.content.Context = ctx
        while (x is android.content.ContextWrapper && x !is androidx.activity.ComponentActivity) x = x.baseContext
        val lc = (x as? androidx.activity.ComponentActivity)?.lifecycle
        val obs = androidx.lifecycle.LifecycleEventObserver { _, ev ->
            if (ev == androidx.lifecycle.Lifecycle.Event.ON_STOP) { inBg = true; ctl.pause() }
            else if (ev == androidx.lifecycle.Lifecycle.Event.ON_START) inBg = false
        }
        lc?.addObserver(obs)
        onDispose { lc?.removeObserver(obs) }
    }
    val playing = active && !userPaused && !inBg
    androidx.compose.runtime.LaunchedEffect(playing) {
        if (playing) {
            // O clipe toca com som: pausa a música que estiver tocando.
            if (c.player.playing) c.player.toggle()
            ctl.play()
        } else ctl.pause()
    }
    androidx.compose.runtime.LaunchedEffect(muted) {
        ctl.applyMuted(muted)
    }
    val inf = info
    val frame = Modifier.padding(horizontal = 10.dp).fillMaxWidth().aspectRatio(CLIP_RATIO).clip(RoundedCornerShape(12.dp)).background(Color(0xFF17151C))
        .androidx_onPositioned(path, screenH)
    val overlay: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit = {
        Box(
            modifier = Modifier.fillMaxSize().clickable {
                if (active) { ui = true; tapKey++ } else ClipFocus.cand[path] = -1f
            }
        )
        if (!playing || ui) Box(
            modifier = Modifier.align(Alignment.Center).clip(CircleShape).clickable {
                if (active) { userPaused = !userPaused; tapKey++ } else ClipFocus.cand[path] = -1f
            }
        ) { PlayBadge(56.dp, pause = playing) }
        if (active && ui) {
            val frac = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
            var w by remember { mutableStateOf(0) }
            val dens = androidx.compose.ui.platform.LocalDensity.current.density
            val seekTo: (Float) -> Unit = { x ->
                if (w > 0 && dur > 0) {
                    pos = ((x / w).coerceIn(0f, 1f) * dur).toInt()
                    ctl.seek(pos)
                }
            }
            Row(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(28.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight()
                        .onSizeChanged { w = it.width }
                        .pointerInput(Unit) { detectTapGestures { o -> seekTo(o.x); tapKey++ } }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { o -> dragging = true; seekTo(o.x) },
                                onDragEnd = { dragging = false },
                                onDragCancel = { dragging = false },
                                onHorizontalDrag = { ch, _ -> seekTo(ch.position.x) }
                            )
                        }
                ) {
                    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(6.dp).background(Color(0x59FFFFFF)))
                    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(frac).height(6.dp).background(PinkBrush))
                    Box(
                        Modifier.align(Alignment.BottomStart)
                            .offset { IntOffset((w * frac - 5 * dens).toInt(), 0) }
                            .size(10.dp).clip(CircleShape).background(Color.White)
                    )
                }
                Box(Modifier.height(6.dp).padding(start = 8.dp, end = 10.dp), contentAlignment = Alignment.Center) {
                    T(mmss(dur / 1000), 10f, true, Color.White,
                        Modifier.wrapContentHeight(Alignment.CenterVertically, unbounded = true))
                }
            }
        }
        if (active) Box(
            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).size(36.dp).clip(CircleShape).background(Color(0x99000000)).clickable { muted = !muted },
            contentAlignment = Alignment.Center
        ) { Ic(if (muted) Ico.Mute else Ico.Volume, 20.dp, Color.White) }
    }
    if (inf != null) {
        CropBox(inf, frame, overlay) {
            if (inf.poster != null) androidx.compose.foundation.Image(
                bitmap = inf.poster, contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
            if (active) VideoSurface(ctl, Modifier.fillMaxSize())
        }
    } else Box(modifier = frame)
}

private fun Modifier.androidx_onPositioned(id: String, screenH: Float): Modifier = this.onGloballyPositioned { co ->
    val b = co.boundsInWindow()
    val h = b.bottom - b.top
    if (h > 0f) {
        val vis = (minOf(b.bottom, screenH) - maxOf(b.top, 0f)) / h
        if (vis >= 0.6f) ClipFocus.cand[id] = kotlin.math.abs((b.top + b.bottom) / 2f - screenH / 2f)
        else ClipFocus.cand.remove(id)
    }
}

@Composable
private fun PostCard(c: Ctx, p: Post) {
    val artist = Catalog.artist(p.artistId) ?: return
    val liked = c.app.likedPosts.contains(p.id)
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).fillMaxWidth().clip(CardShape).background(S.CARD).border(1.dp, S.LN, CardShape)) {
        Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.clip(CircleShape).clickable { c.openArtist(artist.id) }) { Avatar(artist.art, 52.dp) }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f).clickable { c.openArtist(artist.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T(artist.name, 18f, true, S.TX, maxLines = 1)
                    if (artist.id != "me" || c.app.isVerifiedArtist) {
                        Spacer(Modifier.width(6.dp))
                        Verified(18.dp)
                    }
                }
                T(p.ago + " · " + p.kind, 14f, false, S.MU)
            }
        }
        T(p.text, 16f, false, S.TX, Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
        if (p.trackId != null) {
            val t = Catalog.track(p.trackId)
            Art(t?.art ?: (artist.art + 1), Modifier.padding(horizontal = 10.dp).fillMaxWidth().aspectRatio(1.75f).clickable { c.player.playList(listOf(p.trackId)) }, RoundedCornerShape(12.dp)) {
                Box(modifier = Modifier.align(Alignment.Center), contentAlignment = Alignment.Center) { PlayBadge(64.dp) }
                if (t != null) T(t.title, 16f, true, Color.White, Modifier.align(Alignment.BottomStart).padding(12.dp), maxLines = 1)
                Box(modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp).clip(RoundedCornerShape(8.dp)).background(Color(0x99000000)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                    T(mmss(t?.dur ?: 0), 14f, true, Color.White)
                }
            }
        } else if (p.video.isNotEmpty()) {
            ClipView(c, p.id, p.video)
        } else if (p.images > 0) {
            Row(modifier = Modifier.padding(horizontal = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Art(artist.art, Modifier.weight(1f).aspectRatio(0.9f), RoundedCornerShape(12.dp))
                Art(artist.art + 2, Modifier.weight(1f).aspectRatio(0.9f), RoundedCornerShape(12.dp))
                Art(artist.art + 4, Modifier.weight(1f).aspectRatio(0.9f).clickable { c.openArtist(artist.id) }, RoundedCornerShape(12.dp)) {
                    Box(modifier = Modifier.align(Alignment.Center).clip(CircleShape).background(Color(0x99000000)).padding(horizontal = 12.dp, vertical = 8.dp)) { T("+${p.images}", 20f, true, Color.White) }
                }
            }
        }
        // Só uma ação: curtir (coração vermelho).
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.weight(1f).clickable {
                c.app.toggle(c.app.likedPosts, p.id)
            }, verticalAlignment = Alignment.CenterVertically) {
                Ic(if (liked) Ico.HeartF else Ico.Heart, 26.dp, if (liked) S.RED else S.TX)
                Spacer(Modifier.width(6.dp))
                T(countText(p.likes + if (liked) 1 else 0), 14f, false, S.TX, maxLines = 1)
            }
            if (p.video.isNotEmpty()) {
                val vw = c.app.clipViews[p.id] ?: 0
                Ic(Ico.Eye, 20.dp, S.MU)
                Spacer(Modifier.width(6.dp))
                T(countText(vw) + if (vw == 1) " visualização" else " visualizações", 14f, false, S.MU, maxLines = 1)
            }
        }
    }
}

@Composable
fun MixScreen(c: Ctx) {
    var tab by remember { mutableStateOf("Para você") }
    val all = (c.app.myPosts.toList() + Catalog.posts).filter { it.video.isNotEmpty() }
    val list = when (tab) {
        "Seguindo" -> all.filter { c.app.followed.contains(it.artistId) }
        else -> all
    }
    Page(glow = true) {
        TopBar { TopActions(c) }
        BigTitle("Mix", "Clipes dos artistas")
        ChipRow {
            listOf("Para você", "Seguindo").forEach { t -> PinkChip(t, tab == t) { tab = t } }
        }
        if (list.isEmpty()) {
            T(
                if (tab == "Seguindo") "Você ainda não segue ninguém. Abra a página de um artista e toque em Seguir." else "Nenhum clipe por aqui ainda.",
                16f, false, S.MU, Modifier.padding(24.dp), center = true
            )
        }
        list.forEach { PostCard(c, it) }
    }
}

// ───────────── Categorias e destaques (aparecem na aba Buscar) ─────────────
@Composable
fun ExploreSections(c: Ctx) {
    run {
        Section("Categorias")
        val cats = listOf(
            Triple("Playlists", Ico.Note, 1) to "playlists", Triple("Álbuns", Ico.Disc, 2) to "albums", Triple("Ao Vivo", Ico.Live, 3) to "radios",
            Triple("Lançamentos", Ico.Rocket, 6) to "new", Triple("Mais Ouvidas", Ico.Star, 2) to "top", Triple("Para Você", Ico.Heart, 1) to "foryou"
        )
        Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            cats.chunked(3).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (info, kind) ->
                        Art(info.third, Modifier.weight(1f).aspectRatio(2.1f).clickable { c.nav.open("list", kind) }, RoundedCornerShape(14.dp)) {
                            Column(modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                                Ic(info.second, 26.dp, Color.White)
                                Spacer(Modifier.height(4.dp))
                                T(info.first, 15f, true, Color.White, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
        Section("Gêneros Musicais", onAll = { c.nav.open("list", "genres") })
        GenreGrid(c)
        Section("Playlists em Destaque", onAll = { c.nav.open("list", "playlists") })
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(Catalog.featured) { p ->
                CoverCard(p.art, p.title, "${p.trackIds.size} músicas", 150) { c.openPlaylist(p.id) }
            }
        }
        Section("Álbuns em Destaque", onAll = { c.nav.open("list", "albums") })
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(Catalog.albums.take(5)) { a ->
                Column(modifier = Modifier.width(150.dp).clip(RoundedCornerShape(14.dp)).clickable { c.openAlbum(a.id) }) {
                    Art(a.art, Modifier.fillMaxWidth().aspectRatio(1f), RoundedCornerShape(14.dp))
                    Row(modifier = Modifier.padding(top = 6.dp), verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            T(a.title, 16f, true, S.TX, maxLines = 1)
                            T(Catalog.artist(a.artistId)?.name ?: "", 14f, false, S.MU, maxLines = 1)
                        }
                        Box(modifier = Modifier.size(28.dp).clip(CircleShape).clickable { c.sheet("album", a.id) }, contentAlignment = Alignment.Center) { Ic(Ico.More, 22.dp, S.TX) }
                    }
                }
            }
        }
    }
}

@Composable
fun GenreGrid(c: Ctx) {
    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Catalog.genres.chunked(4).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { g ->
                    Art(Catalog.genreArt(g), Modifier.weight(1f).aspectRatio(1.5f).clickable { c.nav.open("genre", g) }, RoundedCornerShape(12.dp)) {
                        T(g, 14.5f, true, Color.White, Modifier.align(Alignment.CenterStart).padding(start = 10.dp), maxLines = 1)
                    }
                }
            }
        }
    }
}

// ───────────── Biblioteca ─────────────
private class LibItem(val kind: String, val id: String, val title: String, val sub: String, val art: Int, val circle: Boolean = false)

@Composable
fun LibraryScreen(c: Ctx) {
    val tab = c.nav.libTab
    var az by remember { mutableStateOf(false) }
    var grid by remember { mutableStateOf(false) }
    Page {
        TopBar { TopActions(c) }
        BigTitle("Sua biblioteca")
        ChipRow {
            PinkChip("Playlists", tab == "Playlists", Ico.PlaylistAdd) { c.nav.libTab = "Playlists" }
            PinkChip("Salvos", tab == "Salvos", Ico.Save) { c.nav.libTab = "Salvos" }
            PinkChip("Artistas", tab == "Artistas", Ico.User) { c.nav.libTab = "Artistas" }
            PinkChip("Álbuns", tab == "Álbuns", Ico.Disc) { c.nav.libTab = "Álbuns" }
            PinkChip("Músicas", tab == "Músicas", Ico.Note) { c.nav.libTab = "Músicas" }
            PinkChip("Baixadas", tab == "Baixadas", Ico.ArrowDown) { c.nav.libTab = "Baixadas" }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.clickable { az = !az }, verticalAlignment = Alignment.CenterVertically) {
                Ic(Ico.Sort, 26.dp, S.TX)
                Spacer(Modifier.width(10.dp))
                T(if (az) "A–Z" else "Recentes", 16f, false, S.TX)
                Spacer(Modifier.width(4.dp))
                Ic(Ico.ChevD, 20.dp, S.TX)
            }
            Spacer(Modifier.weight(1f))
            Box(modifier = Modifier.clip(CircleShape).clickable { grid = !grid }.padding(4.dp)) { Ic(if (grid) Ico.Queue else Ico.Grid, 26.dp, S.TX) }
        }
        if (tab == "Salvos") {
            val saved = c.app.savedPosts.toList().mapNotNull { id -> (c.app.myPosts + Catalog.posts).firstOrNull { it.id == id } }
            if (saved.isEmpty()) {
                T("Salve publicações do Mix (ícone de marcador) e elas aparecem aqui.", 16f, false, S.MU, Modifier.padding(24.dp), center = true)
            }
            saved.forEach { p ->
                val ar = Catalog.artist(p.artistId)
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(S.CARD)
                        .border(1.dp, S.LN, RoundedCornerShape(16.dp)).clickable { if (ar != null) c.openArtist(ar.id) }.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Art((ar?.art ?: 0) + 1, Modifier.size(64.dp), RoundedCornerShape(10.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        T(ar?.name ?: "", 17f, true, S.TX, maxLines = 1)
                        T(p.text.replace("\n", " "), 14f, false, S.MU, maxLines = 2)
                    }
                    Box(modifier = Modifier.size(44.dp).clip(CircleShape).clickable { c.app.toggle(c.app.savedPosts, p.id); c.toast("Removido dos salvos") }, contentAlignment = Alignment.Center) {
                        Ic(Ico.Save, 24.dp, S.PINK)
                    }
                }
            }
        } else if (tab == "Músicas" || tab == "Baixadas") {
            val ids = if (tab == "Músicas") c.app.liked.toList() else c.app.downloads.toList()
            val shown = if (az) ids.sortedBy { Catalog.track(it)?.title ?: "" } else ids
            if (shown.isEmpty()) {
                T(
                    if (tab == "Músicas") "Curta músicas com o coração e elas aparecem aqui." else "As músicas baixadas (Premium) aparecem aqui.",
                    16f, false, S.MU, Modifier.padding(24.dp), center = true
                )
            } else {
                Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PinkButton("Tocar tudo", Ico.Play, Modifier.weight(1f)) { c.player.playList(shown) }
                    GhostButton("Aleatório", Ico.Shuffle, Modifier.weight(1f)) { c.player.playList(shown, shuffleOn = true) }
                }
                shown.forEachIndexed { i, id -> TrackRow(c, id, shown, i) }
            }
        } else {
            val items = ArrayList<LibItem>()
            when (tab) {
                "Playlists" -> {
                    items.add(LibItem("playlist", "liked", "Minhas favoritas", "${c.app.liked.size} músicas", 1))
                    c.app.playlists.forEach { items.add(LibItem("playlist", "u:" + it.id, it.name, "${it.tracks.size} músicas", 6)) }
                    c.app.savedPlaylists.forEach { id -> Catalog.playlist(id)?.let { items.add(LibItem("playlist", id, it.title, "${it.trackIds.size} músicas", it.art)) } }
                }
                "Artistas" -> c.app.followed.forEach { id -> Catalog.artist(id)?.let { items.add(LibItem("artist", id, it.name, it.genre, it.art, true)) } }
                else -> c.app.savedAlbums.forEach { id -> Catalog.album(id)?.let { items.add(LibItem("album", id, it.title, Catalog.artist(it.artistId)?.name ?: "", it.art)) } }
            }
            val shown = if (az) items.sortedBy { it.title } else items
            if (shown.isEmpty()) {
                T(
                    if (tab == "Artistas") "Siga artistas pela página deles ou pelo Mix." else "Salve álbuns pelo menu ⋮ para vê-los aqui.",
                    16f, false, S.MU, Modifier.padding(24.dp), center = true
                )
            }
            val open: (LibItem) -> Unit = { it2 -> c.nav.open(it2.kind, it2.id) }
            if (grid) {
                Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    shown.chunked(2).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { it2 ->
                                Column(modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { open(it2) }) {
                                    Art(it2.art, Modifier.fillMaxWidth().aspectRatio(1f), if (it2.circle) CircleShape else RoundedCornerShape(14.dp))
                                    T(it2.title, 16f, true, S.TX, Modifier.padding(top = 6.dp), maxLines = 1)
                                    T(it2.sub, 14f, false, S.MU, maxLines = 1)
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                shown.forEach { it2 ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { open(it2) }.padding(horizontal = 16.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Art(it2.art, Modifier.size(68.dp), if (it2.circle) CircleShape else RoundedCornerShape(10.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (it2.id == "liked") {
                                    Ic(Ico.HeartF, 22.dp, S.RED)
                                    Spacer(Modifier.width(6.dp))
                                }
                                T(it2.title, 20f, true, S.TX, maxLines = 1)
                            }
                            T(it2.sub, 16f, false, S.MU, maxLines = 1)
                        }
                        if (it2.kind == "playlist" && it2.id != "liked") {
                            Box(modifier = Modifier.size(44.dp).clip(CircleShape).clickable { c.sheet("plmenu", it2.id) }, contentAlignment = Alignment.Center) { Ic(Ico.More, 24.dp, S.TX) }
                        } else if (it2.kind == "album") {
                            Box(modifier = Modifier.size(44.dp).clip(CircleShape).clickable { c.sheet("album", it2.id) }, contentAlignment = Alignment.Center) { Ic(Ico.More, 24.dp, S.TX) }
                        }
                    }
                }
            }
            if (tab == "Playlists") {
                Box(modifier = Modifier.padding(16.dp)) { GhostButton("Nova playlist", Ico.Plus, Modifier.fillMaxWidth()) { c.sheet("newpl", "") } }
            }
        }
    }
}

// ───────────── Premium ─────────────
@Composable
private fun Perk(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) { Ic(icon, 34.dp, S.PINK) }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            T(title, 18f, true, S.TX)
            T(sub, 14f, false, Color(0xFFD9D2E3))
        }
        Box(modifier = Modifier.size(26.dp).clip(CircleShape).background(S.PINK), contentAlignment = Alignment.Center) { Ic(Ico.Check, 16.dp, Color.White) }
    }
}

@Composable
fun PremiumScreen(c: Ctx) {
    var plan by remember { mutableStateOf("Mensal") }
    Page(glow = true) {
        TopBar { TopActions(c) }
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Ic(Ico.Crown, 40.dp, Color(0xFFFFB86B))
            Row(verticalAlignment = Alignment.CenterVertically) {
                T("SONORA ", 40f, true, S.TX)
                T("Premium", 40f, true, S.PINK, italic = true)
            }
            T(if (c.app.premium) "Você é Premium. Aproveite sem limites!" else "Música sem limites, do seu jeito.", 18f, false, Color(0xFFE6E0EE), center = true)
            Box(
                modifier = Modifier.fillMaxWidth().height(200.dp).background(Brush.radialGradient(listOf(Color(0x55FF2E93), Color.Transparent))),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Ic(Ico.Wave, 64.dp, Color(0x66FF2E93))
                    Ic(Ico.Headphones, 130.dp, S.PINK)
                    Ic(Ico.Wave, 64.dp, Color(0x66FF2E93))
                }
            }
        }
        Column(
            modifier = Modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(Color(0xCC160C20)).border(1.dp, S.LN, RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Perk(Ico.NoAds, "Ouça sem anúncios", "Música contínua, sem interrupções.")
            Perk(Ico.Download, "Baixe suas músicas", "Ouça offline, onde e quando quiser.")
            Perk(Ico.Wave, "Áudio de alta qualidade", "Som nítido e imersivo (até 320 kbps).")
            Perk(Ico.Infinity, "Acesso ilimitado", "Milhões de músicas, playlists e rádios.")
            Perk(Ico.PlaylistAdd, "Recursos exclusivos", "Playlists personalizadas, lançamentos antecipados e mais.")
        }
        Spacer(Modifier.height(18.dp))
        if (c.app.premium) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).border(1.5.dp, S.PINK, RoundedCornerShape(18.dp)).padding(16.dp)
            ) {
                T("Plano ${c.app.plan}", 20f, true, S.TX)
                T(if (c.app.plan == "Anual") "R$ 149,90 por ano · renova automaticamente" else "R$ 19,90 por mês · renova automaticamente", 15f, false, S.MU)
                Spacer(Modifier.height(14.dp))
                GhostButton("Cancelar assinatura", modifier = Modifier.fillMaxWidth()) {
                    c.app.premium = false
                    c.app.save()
                    c.toast("Assinatura cancelada")
                }
            }
        } else {
            Row(modifier = Modifier.padding(horizontal = 14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(Triple("Mensal", "R$ 19,90", "/mês"), Triple("Anual", "R$ 149,90", "/ano")).forEach { (name, price, per) ->
                    val on = plan == name
                    Box(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(18.dp))
                                .background(if (on) Color(0x1FFF2E93) else Color(0xFF130E1B))
                                .border(if (on) 1.5.dp else 1.dp, if (on) S.PINK else S.LN, RoundedCornerShape(18.dp))
                                .clickable { plan = name }.padding(start = 14.dp, end = 14.dp, top = 20.dp, bottom = 14.dp)
                        ) {
                            T("Plano $name", 16f, true, S.TX)
                            Row(verticalAlignment = Alignment.Bottom) {
                                T(price, 24f, true, S.TX)
                                T(per, 14f, false, S.TX, Modifier.padding(start = 3.dp, bottom = 3.dp))
                            }
                            T(if (name == "Anual") "Economize 37%" else "Cancele quando quiser.", 13f, false, S.MU)
                        }
                        Box(modifier = Modifier.padding(start = 14.dp).clip(RoundedCornerShape(8.dp)).background(S.PINK).padding(horizontal = 10.dp, vertical = 3.dp)) {
                            T(if (name == "Mensal") "Mais popular" else "Melhor preço", 12f, true, Color.White)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            PinkButton("Assinar SONORA Premium", Ico.Crown, Modifier.padding(horizontal = 14.dp).fillMaxWidth()) { c.sheet("subscribe", plan) }
            Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.Center) {
                T("Já tem uma assinatura?  ", 16f, false, Color(0xFFE6E0EE))
                Box(modifier = Modifier.clickable {
                    if (c.app.hadPremium) {
                        c.app.premium = true
                        c.app.save()
                        c.toast("Assinatura restaurada")
                    } else c.toast("Nenhuma assinatura encontrada neste aparelho.")
                }) { T("Restaurar compra", 16f, true, S.PINK) }
            }
        }
    }
}
