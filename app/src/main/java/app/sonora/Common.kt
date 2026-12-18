package app.sonora

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

class Route(val kind: String, val arg: String = "")
class Sheet(val kind: String, val arg: String = "", val arg2: String = "")

// Navegação: uma aba na base e uma pilha de telas por cima (detalhes, busca, player...).
class Nav {
    var tab by mutableStateOf(Tab.Home)
    var libTab by mutableStateOf("Playlists")
    val stack = mutableStateListOf<Route>()
    fun open(kind: String, arg: String = "") { stack.add(Route(kind, arg)) }
    fun goTab(t: Tab) { stack.clear(); tab = t }
    fun back(): Boolean {
        if (stack.isNotEmpty()) { stack.removeAt(stack.lastIndex); return true }
        if (tab != Tab.Home) { tab = Tab.Home; return true }
        return false
    }
}

class Host {
    var sheet by mutableStateOf<Sheet?>(null)
    var toast by mutableStateOf<String?>(null)
    // Tela cheia por cima de tudo (galeria e editores de foto e vídeo).
    var full by mutableStateOf<(@Composable () -> Unit)?>(null)
}

class Ctx(val context: Context, val app: AppState, val player: Player, val nav: Nav, val host: Host) {
    fun toast(m: String) { host.toast = m }
    fun sheet(kind: String, arg: String = "", arg2: String = "") { host.sheet = Sheet(kind, arg, arg2) }
    fun close() { host.sheet = null }
    fun share(text: String) {
        try {
            val link = (if (Remote.base.isNotEmpty()) Remote.base else "https://github.com/hernandesslr-svg/SONORA/releases/download/sonora-apk/SONORA.apk") +
                (if (Remote.base.isNotEmpty()) "/baixar?t=" + java.net.URLEncoder.encode(text, "UTF-8") else "")
            val full = text + "\n\nBaixe o SONORA grátis: " + link
            val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, full) }
            context.startActivity(Intent.createChooser(i, "Compartilhar"))
        } catch (e: Exception) { toast("Não foi possível compartilhar.") }
    }
    fun openArtist(id: String) { nav.open("artist", id) }
    fun openPlaylist(id: String) { nav.open("playlist", id) }
    fun openAlbum(id: String) { nav.open("album", id) }
    fun openPlayer() { nav.open("player") }
    fun isPremiumOr(reason: String): Boolean {
        if (app.premium) return true
        sheet("paywall", reason)
        return false
    }
}

// Página com rolagem e (opcional) brilho roxo no alto.
@Composable
fun Page(glow: Boolean = false, content: @Composable () -> Unit) {
    val bg = if (glow) Brush.verticalGradient(0f to Color(0xFF1A130C), 0.45f to S.BG) else Brush.verticalGradient(0f to S.BG, 1f to S.BG)
    Column(
        modifier = Modifier.fillMaxSize().background(bg).statusBarsPadding().verticalScroll(rememberScrollState())
    ) {
        content()
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun BigTitle(text: String, sub: String = "") {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        T(text, 38f, true, S.TX)
        if (sub.isNotEmpty()) T(sub, 16f, false, S.MU)
    }
}

@Composable
fun DetailBar(c: Ctx, title: String = "", right: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().height(56.dp).padding(start = 6.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBtn(Ico.Back, onClick = { c.nav.back() })
        T(title, 20f, true, S.TX, Modifier.weight(1f), maxLines = 1)
        right()
    }
}

@Composable
fun AvatarBtn(c: Ctx) {
    Box(
        modifier = Modifier.padding(start = 2.dp, end = 4.dp).clip(CircleShape).clickable { c.nav.open("profile") }
    ) { Avatar(c.app.avatarIndex, 46.dp) }
}

// Botão redondo laranja "+": só aparece para contas de artista e abre a tela de publicar.
@Composable
fun PublishBtn(c: Ctx) {
    Box(
        modifier = Modifier.padding(start = 4.dp, end = 16.dp).size(36.dp).clip(CircleShape).clickable { c.sheet("create") },
        contentAlignment = Alignment.Center
    ) { Ic(Ico.Plus, 28.dp, Color.White) }
}

// Foto da categoria: a capa da música mais ouvida do gênero (se não houver, o gradiente).
fun genreArtFor(c: Ctx, g: String): Int {
    val t = Catalog.allTracks.filter { it.genre == g && !it.live && it.art >= 1000 }.maxByOrNull { c.app.playsOf(it) }
    return t?.art ?: Catalog.genreArt(g)
}

// Ações do topo das abas: [+ só artista, só na aba Mix] sino e foto do perfil.
@Composable
fun TopActions(c: Ctx, plus: Boolean = false, bell: Boolean = false) {
    if (plus && c.app.isArtist) PublishBtn(c)
    if (bell) BellBtn(c)
    AvatarBtn(c)
}

@Composable
fun BellBtn(c: Ctx) {
    IconBtn(Ico.Bell, dot = c.app.unread > 0, onClick = { c.nav.open("notifs") })
}

// Linha de música: toque toca (com a lista como fila); ⋮ abre o menu da música.
@Composable
fun TrackRow(c: Ctx, id: String, queue: List<String>, index: Int? = null, onRemove: (() -> Unit)? = null, quick: Boolean = false) {
    val t = Catalog.track(id) ?: return
    val cur = c.player.current?.id == id
    val artist = Catalog.artist(t.artistId)?.name ?: ""
    Row(
        modifier = Modifier.fillMaxWidth()
            .clickable { c.player.playList(queue, queue.indexOf(id).coerceAtLeast(0)) }
            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (index != null) {
            Box(modifier = Modifier.width(28.dp), contentAlignment = Alignment.CenterStart) {
                if (cur) NowBars(c.player.playing, 20.dp, S.PINK) else T("${index + 1}", 15f, false, S.MU)
            }
        }
        Art(t.art, Modifier.size(52.dp), RoundedCornerShape(8.dp)) {
            if (cur && index == null) NowBars(c.player.playing, 24.dp, Color.White)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            T(t.title, 17f, true, if (cur) S.PINK else S.TX, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (c.app.downloads.contains(id)) {
                    Ic(Ico.ArrowDown, 14.dp, S.PINK)
                    Spacer(Modifier.width(4.dp))
                }
                T(if (t.live) "$artist · Ao vivo" else "$artist · ${mmss(t.dur)} · ${playsText(c.app.playsOf(t))}", 14f, false, S.MU, maxLines = 1)
            }
        }
        if (onRemove != null) Box(
            modifier = Modifier.size(44.dp).clip(CircleShape).clickable { onRemove() },
            contentAlignment = Alignment.Center
        ) { Ic(Ico.Close, 22.dp, S.MU) }
        if (quick && !t.live) {
            val fav = c.app.isLiked(id)
            Box(
                modifier = Modifier.size(width = 40.dp, height = 44.dp).clip(CircleShape).clickable {
                    c.app.toggle(c.app.liked, id)
                    c.toast(if (fav) "Removida das favoritas" else "Adicionada às favoritas")
                },
                contentAlignment = Alignment.Center
            ) { Ic(if (fav) Ico.HeartF else Ico.Heart, 22.dp, if (fav) S.RED else S.TX) }
            Box(
                modifier = Modifier.size(width = 40.dp, height = 44.dp).clip(CircleShape).clickable { c.sheet("addto", id) },
                contentAlignment = Alignment.Center
            ) { Ic(Ico.PlaylistAdd, 22.dp, S.TX) }
        } else Box(
            modifier = Modifier.size(44.dp).clip(CircleShape).clickable { c.sheet("track", id) },
            contentAlignment = Alignment.Center
        ) { Ic(Ico.More, 24.dp, S.TX) }
    }
}

// Capa quadrada com título e subtítulo embaixo (álbuns, playlists...).
@Composable
fun CoverCard(art: Int, title: String, sub: String, width: Int = 150, circle: Boolean = false, nowPlaying: Boolean? = null, plays: String? = null, onClick: () -> Unit) {
    Column(modifier = Modifier.width(width.dp).clip(RoundedCornerShape(14.dp)).clickable { onClick() }) {
        Art(art, Modifier.fillMaxWidth().aspectRatio(1f), if (circle) CircleShape else RoundedCornerShape(14.dp)) {
            if (nowPlaying != null) Box(modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) { NowBars(nowPlaying, 18.dp, Color.White) }
            if (!circle) PlayBadge(32.dp, Modifier.align(Alignment.BottomEnd).padding(8.dp), pause = nowPlaying == true)
        }
        T(title, 16f, true, S.TX, Modifier.padding(top = 6.dp), maxLines = 1, center = circle)
        T(sub, 14f, false, S.MU, maxLines = 1, center = circle)
        if (plays != null) PlaysLine(plays)
    }
}

@Composable
fun ChipRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) { content() }
}

@Composable
fun PinkButton(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier.height(52.dp).clip(RoundedCornerShape(26.dp)).background(PinkBrush).clickable { onClick() }.padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Ic(icon, 24.dp, Color.White)
            Spacer(Modifier.width(10.dp))
        }
        T(text, 17f, true, Color.White, maxLines = 1)
    }
}

@Composable
fun GhostButton(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Row(
        modifier = modifier.height(52.dp).clip(shape).border(1.dp, S.LN, shape).background(Color(0xFF1E1B24)).clickable { onClick() }.padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Ic(icon, 24.dp, S.TX)
            Spacer(Modifier.width(10.dp))
        }
        T(text, 17f, true, S.TX, maxLines = 1)
    }
}

// Folha que sobe de baixo (toque fora fecha).
@Composable
fun BottomSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xAA000000)).tap(onDismiss)) {
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(Color(0xFF17101F))
                .tap { }
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
            content = content
        )
    }
}

// Janela no meio da tela.
@Composable
fun Modal(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xAA000000)).tap(onDismiss), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(24.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xFF17101F))
                .border(1.dp, S.LN, RoundedCornerShape(22.dp)).tap { }.padding(20.dp),
            content = content
        )
    }
}

@Composable
fun SheetRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, tint: Color = S.TX, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onClick() }.padding(horizontal = 8.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Ic(icon, 24.dp, tint)
        Spacer(Modifier.width(16.dp))
        T(text, 17f, false, tint, maxLines = 1)
    }
}
