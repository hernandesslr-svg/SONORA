package app.sonora

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

private val SubtleRed = Color(0xFFC9525F)

@Composable
private fun AlbumLabel(text: String) {
    T(text, 13f, true, S.MU, Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp))
}

// ───────────── Momento (Treinar, Relaxar, Festa…) ─────────────
@Composable
fun MoodScreen(c: Ctx, mood: String) {
    val ids = Catalog.byMood(mood).sortedByDescending { id -> Catalog.track(id)?.let { c.app.playsOf(it) } ?: 0 }
    Page(glow = true) {
        DetailBar(c, "")
        Box(
            modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(150.dp).clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(moodColor(mood), Color(0xFF17101F))))
        ) {
            Column(modifier = Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                T(mood, 36f, true, Color.White)
                T(Catalog.moodDesc(mood), 15f, false, Color(0xFFF0EAF7))
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            PinkButton("Tocar tudo", Ico.Play, Modifier.weight(1f)) { if (ids.isNotEmpty()) c.player.playList(ids) else c.toast("Ainda não há músicas nesse momento.") }
            Spacer(Modifier.width(14.dp))
            T("${ids.size} músicas", 15f, false, S.MU)
        }
        if (ids.isEmpty()) T("Ainda não há músicas nesse momento.", 16f, false, S.MU, Modifier.padding(24.dp), center = true)
        ids.forEachIndexed { i, id -> TrackRow(c, id, ids, i, quick = true) }
    }
}

// ───────────── Escolher músicas (para o álbum) ─────────────
@Composable
fun TrackPickPage(c: Ctx, initial: List<String>, onBack: () -> Unit, onDone: (List<String>) -> Unit) {
    val picked = remember { mutableStateListOf<String>().also { it.addAll(initial) } }
    val mine = c.app.myTracks.toList()
    Page {
        Row(modifier = Modifier.fillMaxWidth().height(56.dp).padding(start = 6.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Ico.Back, onClick = { onBack() })
            T("Escolher músicas", 20f, true, S.TX, Modifier.weight(1f), maxLines = 1)
        }
        T("Escolha entre as músicas que você já publicou.", 14f, false, S.MU, Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        if (mine.isEmpty()) T("Você ainda não publicou músicas. Publique uma música primeiro.", 16f, false, S.MU, Modifier.padding(24.dp), center = true)
        mine.forEach { t ->
            val on = picked.contains(t.id)
            Row(
                modifier = Modifier.fillMaxWidth().clickable { if (on) picked.remove(t.id) else picked.add(t.id) }.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = on, onCheckedChange = { if (it) { if (!picked.contains(t.id)) picked.add(t.id) } else picked.remove(t.id) },
                    colors = CheckboxDefaults.colors(checkedColor = S.PINK, uncheckedColor = Color(0xFF8A8596), checkmarkColor = Color.White))
                Art(t.art, Modifier.size(48.dp), RoundedCornerShape(10.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    T(t.title, 16f, true, S.TX, maxLines = 1)
                    T("${mmss(t.dur)} · ${playsText(c.app.playsOf(t))}", 13f, false, S.MU, maxLines = 1)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancelar", modifier = Modifier.weight(1f)) { onBack() }
            PinkButton("Concluir (${picked.size})", modifier = Modifier.weight(1.4f)) { onDone(picked.toList()) }
        }
    }
}

// Lista com alça para arrastar e mudar a ordem; o X tira a música do álbum.
@Composable
fun ReorderTracks(c: Ctx, ids: androidx.compose.runtime.snapshots.SnapshotStateList<String>) {
    val rowH = 60.dp
    val rowPx = with(LocalDensity.current) { rowH.toPx() }
    var dragId by remember { mutableStateOf("") }
    var dy by remember { mutableStateOf(0f) }
    ids.toList().forEach { id ->
        key(id) {
            val t = Catalog.track(id)
            val dragging = dragId == id
            Row(
                modifier = Modifier.fillMaxWidth().height(rowH).zIndex(if (dragging) 1f else 0f)
                    .offset { IntOffset(0, if (dragging) dy.toInt() else 0) }
                    .background(if (dragging) Color(0xFF221F29) else Color.Transparent).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(width = 40.dp, height = rowH).pointerInput(id) {
                        detectDragGestures(
                            onDragStart = { dragId = id; dy = 0f },
                            onDrag = { change, amount ->
                                change.consume()
                                dy += amount.y
                                val from = ids.indexOf(id)
                                if (from >= 0) {
                                    if (dy > rowPx * 0.6f && from < ids.lastIndex) { ids.add(from + 1, ids.removeAt(from)); dy -= rowPx }
                                    else if (dy < -rowPx * 0.6f && from > 0) { ids.add(from - 1, ids.removeAt(from)); dy += rowPx }
                                }
                            },
                            onDragEnd = { dragId = ""; dy = 0f },
                            onDragCancel = { dragId = ""; dy = 0f }
                        )
                    },
                    contentAlignment = Alignment.Center
                ) { Ic(Ico.Grip, 22.dp, S.MU) }
                if (t != null) Art(t.art, Modifier.size(44.dp), RoundedCornerShape(10.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    T(t?.title ?: "Música apagada", 16f, true, S.TX, maxLines = 1)
                    T(if (t != null) "${mmss(t.dur)} · ${playsText(c.app.playsOf(t))}" else "", 13f, false, S.MU, maxLines = 1)
                }
                Box(modifier = Modifier.size(44.dp).clip(CircleShape).clickable { ids.remove(id) }, contentAlignment = Alignment.Center) { Ic(Ico.Close, 20.dp, S.TX) }
            }
        }
    }
}

// ───────────── Editar álbum ─────────────
@Composable
fun EditAlbumScreen(c: Ctx, id: String) {
    val a = c.app.myAlbums.firstOrNull { it.id == id }
    if (a == null) { Page { DetailBar(c, "Editar álbum"); T("Este álbum não existe mais.", 16f, false, S.MU, Modifier.padding(24.dp)) }; return }
    var title by remember { mutableStateOf(a.title) }
    var year by remember { mutableStateOf(a.year.toString()) }
    var cover by remember { mutableStateOf(a.cover) }
    var art by remember { mutableStateOf(a.art) }
    val ids = remember { mutableStateListOf<String>().also { l -> l.addAll(a.trackIds) } }
    var picking by remember { mutableStateOf(false) }
    if (picking) {
        TrackPickPage(c, ids.toList(), onBack = { picking = false }) { sel ->
            val keep = ids.filter { it in sel }
            val add = sel.filter { it !in ids }
            ids.clear(); ids.addAll(keep + add)
            picking = false
        }
        return
    }
    Page(glow = true) {
        Row(modifier = Modifier.fillMaxWidth().height(56.dp).padding(start = 6.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Ico.Back, onClick = { c.nav.back() })
            T("Editar álbum", 20f, true, S.TX, Modifier.weight(1f), maxLines = 1)
            Box(
                modifier = Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(PinkBrush).clickable {
                    val y = year.toIntOrNull() ?: a.year
                    if (title.isBlank()) c.toast("Dê um título ao álbum.")
                    else if (ids.isEmpty()) c.toast("O álbum precisa de pelo menos uma música.")
                    else {
                        c.app.updateAlbum(a.copy(title = title.trim(), year = y, art = art, cover = cover, trackIds = ids.toList()))
                        c.toast("Álbum salvo")
                        c.nav.back()
                    }
                }.padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) { T("Salvar", 15f, true, Color.White) }
        }
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(84.dp).clickable { editImageFlow(c, "Capa", false, cover, title.trim(), c.app.name, 0) { p -> cover = p; art = CoverStore.artFor(p) } }) {
                Art(art, Modifier.fillMaxSize(), RoundedCornerShape(14.dp))
                Box(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).size(26.dp).clip(CircleShape).background(PinkBrush),
                    contentAlignment = Alignment.Center
                ) { Ic(Ico.Edit, 14.dp, Color.White) }
            }
            Spacer(Modifier.width(14.dp))
            PinkButton("Escolher da galeria", modifier = Modifier.weight(1f)) { startImageFlow(c, "Capa", false, title.trim(), c.app.name, 0) { p -> cover = p; art = CoverStore.artFor(p) } }
        }
        AlbumLabel("TÍTULO")
        Box(modifier = Modifier.padding(horizontal = 16.dp)) { InputField(title, { title = it }, "Nome do álbum") }
        AlbumLabel("ANO")
        Box(modifier = Modifier.padding(horizontal = 16.dp)) { InputField(year, { v -> year = v.filter { ch -> ch.isDigit() }.take(4) }, "2026") }
        AlbumLabel("MÚSICAS (${ids.size}) · ARRASTE PARA MUDAR A ORDEM")
        ReorderTracks(c, ids)
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            GhostButton("Adicionar músicas", Ico.Plus, Modifier.fillMaxWidth()) { picking = true }
        }
        Box(modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 28.dp).clickable { c.sheet("delalbum", id) }.padding(12.dp), contentAlignment = Alignment.Center) {
            T("Apagar álbum", 13f, false, SubtleRed)
        }
    }
}

@Composable
fun DeleteAlbumModal(c: Ctx, id: String) {
    val a = c.app.myAlbums.firstOrNull { it.id == id } ?: return
    Modal(onDismiss = { c.close() }) {
        T("Apagar “${a.title}”?", 22f, true, S.TX)
        Spacer(Modifier.height(8.dp))
        T("O álbum sai do seu perfil. As músicas continuam publicadas. Não dá para desfazer.", 15f, false, S.MU)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancelar", modifier = Modifier.weight(1f)) { c.close() }
            Box(
                modifier = Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(26.dp)).background(S.RED).clickable {
                    c.app.deleteAlbum(id)
                    c.close()
                    c.nav.stack.removeAll { it.kind == "albumedit" || (it.kind == "album" && it.arg == id) }
                    c.toast("Álbum apagado")
                },
                contentAlignment = Alignment.Center
            ) { T("Apagar", 17f, true, Color.White) }
        }
    }
}
