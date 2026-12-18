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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CardShape = RoundedCornerShape(16.dp)

fun moodColor(m: String): Color = when (m) {
    "Treinar" -> Color(0xFFFF8A1F); "Relaxar" -> Color(0xFF2E9FD1); "Festa" -> Color(0xFFD14FB8)
    "Focar" -> Color(0xFF5C5CE6); "Dormir" -> Color(0xFF4B3A8C); else -> Color(0xFF1FA89A)
}

private fun sumPlays(c: Ctx, ids: List<String>): Int = ids.sumOf { id -> Catalog.track(id)?.let { c.app.playsOf(it) } ?: 0 }

// Barrinhas de onda, só enfeite.
@Composable
private fun WaveBars(modifier: Modifier = Modifier, count: Int, maxH: Int, minH: Int, fill: Color, rest: Color = fill, filled: Int = count, gap: Int = 3, barW: Int = 3) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(gap.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until count) {
            val h = minH + ((i * 37 + (i % 3) * 11) % (maxH - minH + 1))
            Box(modifier = Modifier.width(barW.dp).height(h.dp).clip(RoundedCornerShape(2.dp)).background(if (i < filled) fill else rest))
        }
    }
}

@Composable
fun HomeScreen(c: Ctx) {
    val pad = PaddingValues(horizontal = 16.dp)
    Page(glow = true) {
        TopBar { TopActions(c) }

        // Carrossel de banners (muda sozinho a cada 5 s)
        if (c.app.showBanners) {
            val newest = Catalog.allAlbums.maxByOrNull { it.year }
            val slides = listOfNotNull(
                if (c.app.isArtist) HomeBanner(1, "Divulgue suas músicas", "Publique uma música ou clipe e mande o link para seus fãs", "ARTISTA", "Publicar") { c.sheet("create") }
                else HomeBanner(1, "Você faz música?", "Vire artista de graça e publique suas músicas e clipes", "ARTISTA", "Quero publicar") { c.sheet("beartist") },
                newest?.let { al -> HomeBanner(0, "Álbum novo da semana", "${al.title} · ${al.trackIds.size} músicas", "NOVO", "Ouvir agora") { c.openAlbum(al.id) } },
                HomeBanner(2, "Festa o fim de semana inteiro", "Músicas para a pista não esvaziar", "EM ALTA", "Tocar") { c.nav.open("mood", "Festa") },
                HomeBanner(3, "Clipes do momento", "Veja o que está bombando no Mix", "MIX", "Abrir o Mix") { c.nav.goTab(Tab.Mix) }
            )
            val pager = rememberPagerState(pageCount = { slides.size })
            LaunchedEffect(slides.size) {
                while (true) {
                    kotlinx.coroutines.delay(5000)
                    if (slides.isNotEmpty()) pager.animateScrollToPage((pager.currentPage + 1) % slides.size)
                }
            }
            HorizontalPager(state = pager, contentPadding = PaddingValues(horizontal = 16.dp), pageSpacing = 10.dp, modifier = Modifier.padding(top = 6.dp)) { i ->
                BannerCard(slides[i])
            }
            Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.Center) {
                for (i in slides.indices) {
                    Box(modifier = Modifier.padding(horizontal = 3.dp).height(6.dp).width(if (i == pager.currentPage) 18.dp else 6.dp).clip(RoundedCornerShape(3.dp)).background(if (i == pager.currentPage) S.PINK else Color(0xFF3A3544)))
                }
            }
        }
        // Para cada momento
        Section("Para cada momento")
        Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Catalog.moods.chunked(3).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { m ->
                        Box(
                            modifier = Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp)).background(moodColor(m)).clickable { c.nav.open("mood", m) },
                            contentAlignment = Alignment.Center
                        ) { T(m, 15f, true, Color.White, maxLines = 1) }
                    }
                }
            }
        }

        // Feito para você
        if (Catalog.made.isNotEmpty()) {
            Section("Feito para você", onAll = { c.nav.open("list", "made") }, all = "Ver tudo")
            LazyRow(contentPadding = pad, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(Catalog.made) { p ->
                    val on = c.player.current != null && c.player.queue.toList() == p.trackIds
                    Box(modifier = Modifier.width(150.dp).height(215.dp).clip(CardShape).border(1.dp, S.LN, CardShape).clickable { c.openPlaylist(p.id) }) {
                        Art(p.art, Modifier.fillMaxWidth().height(215.dp), CardShape)
                        Box(modifier = Modifier.fillMaxWidth().height(215.dp).background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color(0xCC000000))))
                        if (on) Box(modifier = Modifier.align(Alignment.TopStart).padding(10.dp)) { NowBars(c.player.playing, 20.dp, Color.White) }
                        Box(modifier = Modifier.align(Alignment.Center).padding(top = 20.dp).clickable { if (on) c.player.toggle() else c.player.playList(p.trackIds) }) { PlayBadge(40.dp, pause = on && c.player.playing) }
                        Column(modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                            T(p.title, 18f, true, S.TX, maxLines = 2)
                            T(p.desc, 13f, false, Color(0xFFE6E0EE), maxLines = 2)
                            PlaysLine(playsText(sumPlays(c, p.trackIds)))
                        }
                    }
                }
            }

        }
        // Mais ouvidas
        if (Catalog.allTracks.any { !it.live }) {
            Section("Mais ouvidas", onAll = { c.nav.open("list", "top") }, all = "Ver tudo")
            val top5 = Catalog.allTracks.filter { !it.live }.sortedByDescending { c.app.playsOf(it) }.take(5)
            val top5ids = top5.map { it.id }
            top5.forEachIndexed { i, t ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { c.player.playList(top5ids, i) }.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${i + 1}", modifier = Modifier.width(34.dp),
                        style = TextStyle(brush = Brush.verticalGradient(listOf(Color(0xFFFFB347), Color(0xFFFF4E2B))), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                    )
                    Art(t.art, Modifier.size(52.dp), RoundedCornerShape(12.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        T(t.title, 16f, true, if (c.player.current?.id == t.id) S.PINK else S.TX, maxLines = 1)
                        T(Catalog.artist(t.artistId)?.name ?: "", 13f, false, S.MU, maxLines = 1)
                    }
                    Spacer(Modifier.width(8.dp))
                    PlaysLine(countText(c.app.playsOf(t)))
                }
            }

        }
        // Banner Premium (some para quem já assina)
        if (!c.app.premium) {
            Box(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 22.dp).fillMaxWidth().clip(CardShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF3A2410), Color(0xFF7A3A10), Color(0xFFFF8A1F)))).clickable { c.nav.goTab(Tab.Premium) }.padding(18.dp)
            ) {
                Box(modifier = Modifier.align(Alignment.CenterEnd)) { Ic(Ico.Crown, 90.dp, Color(0x40FFFFFF)) }
                Column(modifier = Modifier.align(Alignment.CenterStart)) {
                    T("PREMIUM · EM BREVE", 12f, true, Color(0xFFFFD9A8))
                    T("Músicas offline e áudio em alta qualidade", 22f, true, Color.White, Modifier.padding(top = 2.dp), maxLines = 2)
                    T("Entre na lista de espera", 14f, false, Color(0xFFFFE6C8), Modifier.padding(top = 2.dp, bottom = 12.dp))
                    WhitePill("Saiba mais")
                }
            }
        }

        // Playlists em destaque
        if (Catalog.featured.isNotEmpty()) {
            Section("Playlists em destaque", onAll = { c.nav.open("list", "featured") }, all = "Ver tudo")
            LazyRow(contentPadding = pad, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(Catalog.featured) { p ->
                    Box(modifier = Modifier.width(240.dp).height(140.dp).clip(CardShape).border(1.dp, S.LN, CardShape).clickable { c.openPlaylist(p.id) }) {
                        Art(p.art, Modifier.fillMaxWidth().height(140.dp), CardShape)
                        Box(modifier = Modifier.fillMaxWidth().height(140.dp).background(Brush.verticalGradient(0.1f to Color.Transparent, 1f to Color(0xAA000000))))
                        WaveBars(Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 12.dp), 26, 22, 6, Color(0xCCFFFFFF))
                        Column(modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                            T(p.title, 18f, true, S.TX, maxLines = 1)
                            T(p.desc + " · ${p.trackIds.size} músicas", 12f, false, Color(0xFFE6E0EE), maxLines = 1)
                            PlaysLine(playsText(sumPlays(c, p.trackIds)))
                        }
                    }
                }
            }

        }
        // Lançamentos da semana
        if (Catalog.allTracks.any { !it.live }) {
            Section("Lançamentos da semana", onAll = { c.nav.open("list", "newtracks") }, all = "Ver tudo")
            val fresh = (Catalog.extra.toList() + Catalog.tracks.reversed()).filter { !it.live }.take(4).map { it.id }
            fresh.forEachIndexed { i, id -> TrackRow(c, id, fresh, i, quick = true) }

        }
        // Ouça novamente
        if (Catalog.allTracks.any { !it.live }) {
            Section("Ouça novamente", onAll = { c.nav.open("list", "recent") }, all = "Ver tudo")
            val again = if (c.app.recents.isNotEmpty()) c.app.recents.toList().take(8) else Catalog.allTracks.filter { !it.live }.sortedByDescending { c.app.playsOf(it) }.take(8).map { it.id }
            LazyRow(contentPadding = pad, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(again) { id ->
                    val t = Catalog.track(id)
                    if (t != null) CoverCard(t.art, t.title, Catalog.artist(t.artistId)?.name ?: "", 112, nowPlaying = if (c.player.current?.id == id) c.player.playing else null, plays = playsText(c.app.playsOf(t))) {
                        if (c.player.current?.id == id) c.player.toggle() else c.player.playList(again, again.indexOf(id))
                    }
                }
            }

        }
        // Artistas populares
        if (Catalog.allArtists.isNotEmpty()) {
            Section("Artistas populares", onAll = { c.nav.open("list", "artists") }, all = "Ver tudo")
            val pops = Catalog.allArtists.sortedByDescending { Catalog.fansValue(it.fans) }.take(10)
            LazyRow(contentPadding = pad, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(pops) { a ->
                    Column(modifier = Modifier.width(96.dp).clickable { c.openArtist(a.id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(modifier = Modifier.size(90.dp).border(2.dp, S.PINK, CircleShape).padding(3.dp)) { Art(a.art + 1, Modifier.fillMaxWidth().height(84.dp), CircleShape) }
                        T(a.name, 13f, true, S.TX, Modifier.padding(top = 6.dp), maxLines = 1, center = true)
                        T(a.fans + " ouvintes", 12f, false, S.MU, maxLines = 1, center = true)
                    }
                }
            }

        }
        // Novidades de quem você segue
        val follows = c.app.followed.toSet()
        val news = Catalog.allTracks.filter { !it.live && it.artistId in follows }.take(4).map { it.id }
        if (news.isNotEmpty()) {
            Section("Novidades de quem você segue", onAll = { c.nav.open("list", "news") }, all = "Ver tudo")
            news.forEachIndexed { i, id -> TrackRow(c, id, news, i) }
        }

        // Artistas para seguir
        val toFollow = Catalog.artists.filter { it.id !in c.app.followed }.take(8)
        if (toFollow.isNotEmpty()) {
            Section("Artistas para seguir")
            LazyRow(contentPadding = pad, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(toFollow) { a ->
                    Column(modifier = Modifier.width(110.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(modifier = Modifier.size(90.dp).border(2.dp, S.PINK, CircleShape).padding(3.dp).clickable { c.openArtist(a.id) }) { Art(a.art + 1, Modifier.fillMaxWidth().height(84.dp), CircleShape) }
                        T(a.name, 14f, true, S.TX, Modifier.padding(top = 6.dp), maxLines = 1, center = true)
                        T(a.genre, 12f, false, S.MU, maxLines = 1, center = true)
                        Box(
                            modifier = Modifier.padding(top = 8.dp).width(84.dp).height(30.dp).clip(RoundedCornerShape(15.dp)).background(PinkBrush)
                                .clickable { c.app.toggle(c.app.followed, a.id); c.toast("Agora você segue ${a.name}") },
                            contentAlignment = Alignment.Center
                        ) { T("Seguir", 13f, true, Color.White) }
                    }
                }
            }
        }

        // Convite para quem faz música
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp).fillMaxWidth().clip(CardShape).background(S.CARD).border(1.dp, S.LN, CardShape)
                .clickable { if (c.app.isArtist) c.nav.open("publish", "Álbum") else c.sheet("beartist") }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(PinkBrush), contentAlignment = Alignment.Center) { Ic(Ico.Mic, 28.dp, Color.White) }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                T(if (c.app.isArtist) "Publique seu próximo álbum" else "Você faz música?", 17f, true, S.TX)
                T(if (c.app.isArtist) "Reúna suas músicas em um álbum" else "Vire artista e publique no SONORA", 13f, false, S.MU)
            }
            Ic(Ico.ChevR, 20.dp, S.MU)
        }

        // Seus lançamentos
        if (c.app.myTracks.isNotEmpty()) {
            Section("Seus lançamentos")
            val mine = c.app.myTracks.map { it.id }
            LazyRow(contentPadding = pad, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(mine) { id ->
                    val t = Catalog.track(id)
                    if (t != null) CoverCard(t.art, t.title, "Publicada por você", 112, nowPlaying = if (c.player.current?.id == id) c.player.playing else null, plays = playsText(c.app.playsOf(t))) {
                        if (c.player.current?.id == id) c.player.toggle() else c.player.playList(mine, mine.indexOf(id))
                    }
                }
            }
        }

        // Suas favoritas
        Section("Suas favoritas", onAll = { c.openPlaylist("liked") }, all = "Ver tudo")
        Row(
            modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(110.dp).clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF5A1030), Color(0xFFD6479A)))).clickable {
                    val l = c.app.liked.toList()
                    if (l.isEmpty()) c.toast("Você ainda não curtiu nenhuma música.") else c.player.playList(l)
                }.padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(64.dp).clip(CircleShape).background(Color(0x2EFFFFFF)), contentAlignment = Alignment.Center) { Ic(Ico.HeartF, 32.dp, Color.White) }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                T("Músicas curtidas", 20f, true, Color.White)
                T("${c.app.liked.size} músicas", 14f, false, Color(0xFFFFD6E8))
            }
            PlayBadge(44.dp)
        }

        // Categorias
        Section("Categorias", onAll = { c.nav.open("list", "genres") }, all = "Ver tudo")
        LazyRow(contentPadding = pad, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(Catalog.genres) { g ->
                Art(genreArtFor(c, g), Modifier.width(108.dp).height(130.dp).clickable { c.nav.open("genre", g) }, CardShape) {
                    Box(modifier = Modifier.matchParentSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color(0x99000000))))
                    T(g, 17f, true, Color.White, Modifier.align(Alignment.BottomStart).padding(10.dp), maxLines = 1)
                }
            }
        }

        // Novos álbuns
        if (Catalog.allAlbums.isNotEmpty()) {
            Section("Novos álbuns", onAll = { c.nav.open("list", "new") }, all = "Ver tudo")
            val newAlbums = Catalog.allAlbums.sortedByDescending { it.year }.take(8)
            LazyRow(contentPadding = pad, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(newAlbums) { a ->
                    CoverCard(a.art, a.title, Catalog.artist(a.artistId)?.name ?: "", 130, plays = playsText(sumPlays(c, a.trackIds))) { c.openAlbum(a.id) }
                }
            }

        }
        // Rádios ao vivo
        if (Catalog.radios.isNotEmpty()) {
            Section("Rádios ao vivo", onAll = { c.nav.open("list", "radios") }, all = "Ver tudo")
            val rids = Catalog.radios.map { it.id }
            LazyRow(contentPadding = pad, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(Catalog.radios) { r ->
                    val cur = c.player.current?.id == r.id
                    Art(r.art, Modifier.width(170.dp).height(76.dp).clickable { if (cur) c.player.toggle() else c.player.playList(rids, rids.indexOf(r.id)) }, RoundedCornerShape(14.dp)) {
                        Box(modifier = Modifier.matchParentSize().background(Color(0x44000000)))
                        Row(modifier = Modifier.align(Alignment.TopStart).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(S.RED))
                            Spacer(Modifier.width(5.dp))
                            T("AO VIVO", 10f, true, Color.White)
                        }
                        T(r.title, 16f, true, Color.White, Modifier.align(Alignment.BottomStart).padding(10.dp), maxLines = 1)
                        if (cur && c.player.playing) Box(modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)) { NowBars(true, 18.dp, Color.White) }
                    }
                }
            }

        }
        // Mix em alta
        val clips = (c.app.myPosts.toList() + Catalog.allPosts).filter { it.video.isNotEmpty() || it.kind == "Clipe" }.sortedByDescending { c.app.clipViews[it.id] ?: 0 }.take(6)
        if (clips.isNotEmpty()) {
            Section("Mix em alta", onAll = { c.nav.goTab(Tab.Mix) }, all = "Ver tudo")
            LazyRow(contentPadding = pad, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(clips) { p ->
                    val ar = Catalog.artist(p.artistId)
                    Column(modifier = Modifier.width(250.dp).clickable { c.nav.goTab(Tab.Mix) }) {
                        val th = clipThumb(p.video).value
                        Art((ar?.art ?: 0) + 2, Modifier.width(250.dp).height(141.dp), CardShape) {
                            th.first?.let { bm -> androidx.compose.foundation.Image(bitmap = bm, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.matchParentSize()) }
                            Box(modifier = Modifier.matchParentSize().background(Color(0x33000000)))
                            PlayBadge(40.dp, Modifier.align(Alignment.Center))
                        }
                        T(ar?.name ?: "", 14f, true, S.TX, Modifier.padding(top = 6.dp), maxLines = 1)
                        PlaysLine(countText(c.app.clipViews[p.id] ?: 0) + " visualizações")
                    }
                }
            }
        }

        // Descubra
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 26.dp).fillMaxWidth().clip(CardShape)
                .background(Brush.linearGradient(listOf(Color(0xFF1F6F8B), Color(0xFF3FA796)))).clickable {
                    val heard = c.app.recents.mapNotNull { Catalog.track(it)?.artistId }.toSet()
                    val pool = Catalog.allTracks.filter { !it.live && it.artistId !in heard }.ifEmpty { Catalog.allTracks.filter { !it.live } }
                    val t = pool.randomOrNull()
                    if (t != null) c.player.playList(listOf(t.id)) else c.toast("Não achei nada novo agora.")
                }.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                T("DESCUBRA", 12f, true, Color(0xFFCFF5EC))
                T("Toque algo que você nunca ouviu", 21f, true, Color.White, Modifier.padding(top = 2.dp, bottom = 10.dp), maxLines = 3)
                WhitePill("Surpreenda-me")
            }
            Ic(Ico.Shuffle, 56.dp, Color(0xB3FFFFFF))
        }
    }
}

class HomeBanner(val art: Int, val title: String, val sub: String, val tag: String, val button: String, val onClick: () -> Unit)

@Composable
private fun WhitePill(text: String) {
    Box(modifier = Modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(Color.White).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
        T(text, 14f, true, Color(0xFF0B0A0E))
    }
}

@Composable
private fun BannerCard(b: HomeBanner) {
    Art(b.art, Modifier.fillMaxWidth().height(170.dp).clickable { b.onClick() }, RoundedCornerShape(22.dp)) {
        Box(modifier = Modifier.matchParentSize().background(Brush.verticalGradient(0.3f to Color.Transparent, 1f to Color(0x8C000000))))
        Box(modifier = Modifier.padding(14.dp).clip(RoundedCornerShape(8.dp)).background(Color(0x73000000)).padding(horizontal = 9.dp, vertical = 4.dp)) {
            T(b.tag, 11f, true, Color(0xFFFFB347))
        }
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            T(b.title, 24f, true, Color.White, maxLines = 2)
            T(b.sub, 14f, false, Color(0xFFF0EAF7), Modifier.padding(top = 4.dp, bottom = 10.dp), maxLines = 1)
            WhitePill(b.button)
        }
    }
}
