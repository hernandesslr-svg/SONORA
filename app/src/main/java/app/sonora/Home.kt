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
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    val greet = if (hour in 5..11) "Bom dia" else if (hour in 12..17) "Boa tarde" else "Boa noite"
    val sub = if (hour in 5..11) "Que tal começar o dia com música boa?" else if (hour in 12..17) "Uma trilha para a sua tarde." else "Que tal uma boa música para relaxar?"
    val pad = PaddingValues(horizontal = 16.dp)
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

        // Continuar ouvindo
        val last = Catalog.track(c.app.lastTrack)?.takeIf { !it.live }
        if (last != null) {
            val on = c.player.current?.id == last.id
            val shownPos = if (on) c.player.pos.toInt() else c.app.lastPos
            val frac = if (last.dur > 0) (shownPos.toFloat() / last.dur).coerceIn(0f, 1f) else 0f
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp).clip(CardShape).background(S.CARD).border(1.dp, S.LN, CardShape)
                    .clickable {
                        if (on) c.player.toggle() else { c.player.playList(listOf(last.id)); if (c.app.lastPos > 3) c.player.seek(c.app.lastPos.toFloat()) }
                    }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Art(last.art, Modifier.size(64.dp), RoundedCornerShape(12.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    T("CONTINUAR OUVINDO", 11f, true, S.PINK)
                    T(last.title, 17f, true, S.TX, maxLines = 1)
                    T((Catalog.artist(last.artistId)?.name ?: "") + " · ${mmss(shownPos)} de ${mmss(last.dur)}", 13f, false, S.MU, maxLines = 1)
                    WaveBars(Modifier.padding(top = 6.dp).height(14.dp), 34, 14, 4, S.PINK, Color(0xFF3A3544), (34 * frac).toInt(), 2, 2)
                }
                Spacer(Modifier.width(10.dp))
                PlayBadge(44.dp, pause = on && c.player.playing)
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

        // Mais ouvidas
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

        // Playlists em destaque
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

        // Ouça novamente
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

        // Artistas populares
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

        // Novidades de quem você segue
        val follows = c.app.followed.toSet()
        val news = Catalog.allTracks.filter { !it.live && it.artistId in follows }.take(4).map { it.id }
        if (news.isNotEmpty()) {
            Section("Novidades de quem você segue", onAll = { c.nav.open("list", "news") }, all = "Ver tudo")
            news.forEachIndexed { i, id -> TrackRow(c, id, news, i) }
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

        // Categorias
        Section("Categorias", onAll = { c.nav.open("list", "genres") }, all = "Ver tudo")
        LazyRow(contentPadding = pad, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(Catalog.genres) { g ->
                Art(Catalog.genreArt(g), Modifier.width(108.dp).height(130.dp).clickable { c.nav.open("genre", g) }, CardShape) {
                    Box(modifier = Modifier.matchParentSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color(0x99000000))))
                    Ic(Ico.Note, 30.dp, Color(0xCCFFFFFF), )
                    T(g, 17f, true, Color.White, Modifier.align(Alignment.BottomStart).padding(10.dp), maxLines = 1)
                }
            }
        }

        // Novos álbuns
        Section("Novos álbuns", onAll = { c.nav.open("list", "new") }, all = "Ver tudo")
        val newAlbums = Catalog.allAlbums.sortedByDescending { it.year }.take(8)
        LazyRow(contentPadding = pad, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(newAlbums) { a ->
                CoverCard(a.art, a.title, Catalog.artist(a.artistId)?.name ?: "", 130, plays = playsText(sumPlays(c, a.trackIds))) { c.openAlbum(a.id) }
            }
        }

        // Rádios ao vivo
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

        // Clipes em alta
        val clips = (c.app.myPosts.toList() + Catalog.posts).filter { it.video.isNotEmpty() || it.kind == "Clipe" }.sortedByDescending { c.app.clipViews[it.id] ?: 0 }.take(6)
        if (clips.isNotEmpty()) {
            Section("Clipes em alta", onAll = { c.nav.goTab(Tab.Mix) }, all = "Ver tudo")
            LazyRow(contentPadding = pad, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(clips) { p ->
                    val ar = Catalog.artist(p.artistId)
                    Column(modifier = Modifier.width(250.dp).clickable { c.nav.goTab(Tab.Mix) }) {
                        Art((ar?.art ?: 0) + 2, Modifier.width(250.dp).height(141.dp), CardShape) {
                            Box(modifier = Modifier.matchParentSize().background(Color(0x33000000)))
                            PlayBadge(40.dp, Modifier.align(Alignment.Center))
                        }
                        T(ar?.name ?: "", 14f, true, S.TX, Modifier.padding(top = 6.dp), maxLines = 1)
                        PlaysLine(countText(c.app.clipViews[p.id] ?: 0) + " visualizações")
                    }
                }
            }
        }
    }
}
