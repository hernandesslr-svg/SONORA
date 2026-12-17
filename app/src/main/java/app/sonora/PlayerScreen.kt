package app.sonora

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.unit.dp

@Composable
fun MiniPlayer(c: Ctx) {
    val p = c.player
    val t = p.current ?: return
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp).clip(shape).background(S.CARD).border(1.dp, S.LN, shape)
    ) {
        if (p.adLeft > 0f) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 11.dp, bottom = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(46.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF2A2730)), contentAlignment = Alignment.Center) { T("AD", 15f, true, S.MU) }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    T("Anúncio · ${kotlin.math.ceil(p.adLeft).toInt()}s", 17f, true, S.TX, maxLines = 1)
                    T("Assine o Premium e ouça sem anúncios", 14f, false, S.MU, maxLines = 1)
                }
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(PinkBrush).clickable {
                        if (c.isPremiumOr("Pule os anúncios e ouça sem interrupções.")) p.skipAd()
                    }.padding(horizontal = 14.dp, vertical = 8.dp)
                ) { T("Pular", 14f, true, Color.White) }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { c.openPlayer() }.padding(start = 10.dp, end = 6.dp, top = 9.dp, bottom = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Art(t.art, Modifier.size(46.dp), RoundedCornerShape(8.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    T(t.title, 17f, true, S.TX, maxLines = 1)
                    T(Catalog.artist(t.artistId)?.name ?: "", 15f, false, S.MU, maxLines = 1)
                }
                if (!t.live) Box(modifier = Modifier.size(44.dp).clip(CircleShape).clickable {
                    val on = c.app.toggle(c.app.liked, t.id)
                    c.toast(if (on) "Adicionada às curtidas" else "Removida das curtidas")
                }, contentAlignment = Alignment.Center) {
                    val liked = c.app.isLiked(t.id)
                    Ic(if (liked) Ico.HeartF else Ico.Heart, 27.dp, if (liked) S.RED else S.TX)
                }
                Box(modifier = Modifier.size(44.dp).clip(CircleShape).clickable { p.toggle() }, contentAlignment = Alignment.Center) {
                    Ic(if (p.playing) Ico.Pause else Ico.Play, 28.dp, S.TX)
                }
                Box(modifier = Modifier.size(44.dp).clip(CircleShape).clickable { c.nav.open("queue") }, contentAlignment = Alignment.Center) { Ic(Ico.Queue, 26.dp, S.TX) }
            }
        }
        val frac = if (t.live || t.dur == 0) 0.5f else (p.pos / t.dur).coerceIn(0f, 1f)
        Box(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color(0xFF3A3642))) {
            Box(modifier = Modifier.fillMaxWidth(frac).fillMaxHeight().background(S.PINK))
        }
    }
}

@Composable
fun PlayerScreen(c: Ctx) {
    val p = c.player
    val t = p.current
    if (t == null) { c.nav.back(); return }
    val artist = Catalog.artist(t.artistId)
    var dragging by remember { mutableStateOf(false) }
    var drag by remember { mutableStateOf(0f) }
    val dur = if (t.live) 1 else t.dur
    val shown = if (dragging) drag else (p.pos / dur).coerceIn(0f, 1f)
    val liked = c.app.isLiked(t.id)
    val soft = Color(0xC7FFFFFF)
    // A capa preenche a tela toda; um escurecido cresce para baixo para o texto ficar legível.
    Box(modifier = Modifier.fillMaxSize()) {
        Art(t.art, Modifier.fillMaxSize(), androidx.compose.ui.graphics.RectangleShape)
        // Capa visível na tela toda: escurecido leve em cima e mais forte só embaixo, onde ficam os textos.
        Box(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(140.dp).background(Brush.verticalGradient(listOf(Color(0x660A090E), Color(0x000A090E)))))
        Box(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(520.dp).background(Brush.verticalGradient(listOf(Color(0x000A090E), Color(0xDB0A090E)))))
        if (p.adLeft > 0f) Box(modifier = Modifier.fillMaxSize().background(Color(0xDD000000)), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                T("Anúncio", 22f, true, S.TX)
                T("${kotlin.math.ceil(p.adLeft).toInt()}s", 36f, true, S.PINK)
                T("Assine o Premium para ouvir sem anúncios", 14f, false, S.MU, Modifier.padding(top = 6.dp, start = 20.dp, end = 20.dp), center = true)
            }
        }
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp)) {
            Row(modifier = Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(44.dp).clip(CircleShape).clickable { c.nav.back() }, contentAlignment = Alignment.Center) { Ic(Ico.ChevD, 30.dp, Color.White) }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    T("TOCANDO AGORA", 12f, true, soft)
                    T(if (t.live) "Rádio ao vivo" else "Fila de reprodução", 14f, false, Color.White, maxLines = 1)
                }
                Box(modifier = Modifier.size(44.dp).clip(CircleShape).clickable { c.sheet("track", t.id) }, contentAlignment = Alignment.Center) { Ic(Ico.More, 26.dp, Color.White) }
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    T(t.title, 28f, true, Color.White, maxLines = 1)
                    Box(modifier = Modifier.clickable { if (artist != null) c.openArtist(artist.id) }) { T(artist?.name ?: "", 17f, false, soft, maxLines = 1) }
                }
                if (!t.live) Box(modifier = Modifier.size(48.dp).clip(CircleShape).clickable {
                    val on = c.app.toggle(c.app.liked, t.id)
                    c.toast(if (on) "Adicionada às curtidas" else "Removida das curtidas")
                }, contentAlignment = Alignment.Center) { Ic(if (liked) Ico.HeartF else Ico.Heart, 30.dp, if (liked) S.RED else Color.White) }
            }
            Spacer(Modifier.height(6.dp))
            if (t.live) {
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(S.RED).padding(horizontal = 9.dp, vertical = 3.dp)) { T("AO VIVO", 13f, true, Color.White) }
                    Spacer(Modifier.width(10.dp))
                    T(mmss(p.pos.toInt()), 15f, false, soft)
                }
            } else {
                ThinSeek(
                    tint = coverTint(t.art),
                    value = shown,
                    onChange = { dragging = true; drag = it },
                    onDone = { p.seek(drag * dur); dragging = false }
                )
            }
            if (!t.live) Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
                T(mmss((shown * dur).toInt()), 13f, false, soft, Modifier.weight(1f))
                T("-" + mmss(((1f - shown) * dur).toInt()), 13f, false, soft)
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(52.dp).clip(CircleShape).clickable { p.shuffle = !p.shuffle }, contentAlignment = Alignment.Center) {
                    Ic(Ico.Shuffle, 28.dp, if (p.shuffle) S.PINK else soft)
                }
                Box(modifier = Modifier.size(60.dp).clip(CircleShape).clickable { p.prev() }, contentAlignment = Alignment.Center) { Ic(Ico.Prev, 36.dp, Color.White) }
                Box(modifier = Modifier.size(76.dp).clip(CircleShape).background(PinkBrush).clickable { p.toggle() }, contentAlignment = Alignment.Center) {
                    Ic(if (p.playing) Ico.Pause else Ico.Play, 40.dp, Color.White)
                }
                Box(modifier = Modifier.size(60.dp).clip(CircleShape).clickable { p.next() }, contentAlignment = Alignment.Center) { Ic(Ico.Next, 36.dp, Color.White) }
                Box(modifier = Modifier.size(52.dp).clip(CircleShape).clickable { p.repeat = (p.repeat + 1) % 3 }, contentAlignment = Alignment.Center) {
                    Ic(Ico.Repeat, 28.dp, if (p.repeat > 0) S.PINK else soft)
                    if (p.repeat == 2) T("1", 11f, true, S.PINK, Modifier.align(Alignment.Center))
                }
            }
            Spacer(Modifier.height(18.dp))
            // Só ícones: playlist na esquerda; compartilhar e fila juntos na direita.
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!t.live) Box(modifier = Modifier.size(48.dp).clip(CircleShape).clickable { c.sheet("addto", t.id) }, contentAlignment = Alignment.Center) {
                    Ic(Ico.PlaylistAdd, 28.dp, Color.White)
                }
                Spacer(Modifier.weight(1f))
                Box(modifier = Modifier.size(48.dp).clip(CircleShape).clickable { c.share("Ouça “${t.title}” de ${artist?.name ?: ""} no SONORA!") }, contentAlignment = Alignment.Center) {
                    Ic(Ico.Share, 22.dp, Color.White)
                }
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.size(48.dp).clip(CircleShape).clickable { c.nav.open("queue") }, contentAlignment = Alignment.Center) {
                    Ic(Ico.Queue, 28.dp, Color.White)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

// Cor da barra de progresso: pega o tom do meio da capa e deixa mais forte (mais saturado e vivo).
private fun coverTint(art: Int): Color {
    val c = ARTS[((art % ARTS.size) + ARTS.size) % ARTS.size][1]
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(c.toInt(), hsv)
    hsv[1] = (hsv[1] + 0.35f).coerceAtMost(1f)
    hsv[2] = 1f
    return Color(android.graphics.Color.HSVToColor(hsv))
}

// Barra de progresso fininha: trilho de 3dp, bolinha pequena, toca ou arrasta para mudar o ponto.
@Composable
private fun ThinSeek(tint: Color, value: Float, onChange: (Float) -> Unit, onDone: () -> Unit) {
    var w by remember { mutableStateOf(1f) }
    val v = value.coerceIn(0f, 1f)
    Box(
        modifier = Modifier.fillMaxWidth().height(26.dp)
            .onSizeChanged { w = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) { detectTapGestures { off -> onChange((off.x / w).coerceIn(0f, 1f)); onDone() } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { off -> onChange((off.x / w).coerceIn(0f, 1f)) },
                    onDragEnd = { onDone() },
                    onDragCancel = { onDone() }
                ) { change, _ ->
                    change.consume()
                    onChange((change.position.x / w).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x47FFFFFF)))
        Box(modifier = Modifier.fillMaxWidth(v).height(3.dp).clip(RoundedCornerShape(2.dp)).background(tint))
        Box(
            modifier = Modifier.offset { IntOffset((v * w - 6.dp.toPx()).roundToInt(), 0) }
                .size(12.dp).clip(CircleShape).background(Color.White)
        )
    }
}
