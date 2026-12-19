package app.sonora

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun InputField(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, password: Boolean = false) {
    Box(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF241F2B)).padding(horizontal = 14.dp, vertical = 13.dp)
    ) {
        if (value.isEmpty()) T(hint, 16f, false, S.MU)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            visualTransformation = if (password) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            textStyle = TextStyle(color = S.TX, fontSize = 16.sp),
            cursorBrush = SolidColor(S.TX),
            modifier = Modifier.fillMaxWidth()
        )
    }
}


@Composable
fun SheetHost(c: Ctx) {
    val s = c.host.sheet ?: return
    when (s.kind) {
        "track" -> TrackSheet(c, s.arg)
        "create" -> CreateSheet(c)
        "beartist" -> BeArtistModal(c)
        "syncpass" -> SyncPassModal(c)
        "addto" -> AddToSheet(c, s.arg)
        "newpl" -> NewPlaylistModal(c, s.arg)
        "plmenu" -> PlaylistMenu(c, s.arg)
        "album" -> AlbumMenu(c, s.arg)
        "comments" -> CommentsSheet(c, s.arg)
        "paywall" -> PaywallSheet(c, s.arg)
        "subscribe" -> SubscribeModal(c, s.arg)
        "rename" -> RenameModal(c, s.arg)
        "name" -> EditProfileSheet(c)
        "deltrack" -> DeleteTrackModal(c, s.arg)
        "delalbum" -> DeleteAlbumModal(c, s.arg)
        "logout" -> LogoutModal(c)
        "chpass" -> ChangePassModal(c)
        "delaccount" -> DeleteAccountModal(c)
        "confirmdel" -> ConfirmDeleteModal(c, s.arg)
        "post" -> PostMenu(c, s.arg)
        "mypost" -> MyPostMenu(c, s.arg)
    }
}

@Composable
private fun SheetHeader(art: Int, title: String, sub: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Art(art, Modifier.size(56.dp), RoundedCornerShape(10.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            T(title, 18f, true, S.TX, maxLines = 1)
            T(sub, 14f, false, S.MU, maxLines = 1)
        }
    }
}

@Composable
private fun TrackSheet(c: Ctx, id: String) {
    val t = Catalog.track(id) ?: return
    val artist = Catalog.artist(t.artistId)
    val liked = c.app.isLiked(id)
    val downloaded = c.app.downloads.contains(id)
    BottomSheet(onDismiss = { c.close() }) {
        SheetHeader(t.art, t.title, artist?.name ?: "")
        if (!t.live) {
            SheetRow(if (liked) Ico.HeartF else Ico.Heart, if (liked) "Remover das curtidas" else "Curtir", if (liked) S.RED else S.TX) {
                c.app.toggle(c.app.liked, id)
                c.toast(if (liked) "Removida das curtidas" else "Adicionada às músicas curtidas")
                c.close()
            }
            SheetRow(Ico.PlaylistAdd, "Adicionar à playlist") { c.sheet("addto", id) }
        }
        SheetRow(Ico.Play, "Tocar a seguir") { c.player.addNext(id); c.toast("Vai tocar a seguir"); c.close() }
        SheetRow(Ico.Queue, "Adicionar à fila") { c.player.addToQueue(id); c.toast("Adicionada à fila"); c.close() }
        if (!t.live) {
            SheetRow(Ico.ArrowDown, if (downloaded) "Remover download" else "Baixar (em breve)") {
                if (downloaded) {
                    c.app.toggle(c.app.downloads, id)
                    c.toast("Download removido")
                    c.close()
                } else if (c.isPremiumOr("Baixe suas músicas para ouvir offline.")) {
                    c.app.toggle(c.app.downloads, id)
                    c.toast("Baixada para ouvir offline")
                    c.close()
                }
            }
        }
        if (artist != null) SheetRow(Ico.User, "Ir para o artista") { c.close(); c.openArtist(artist.id) }
        if (t.albumId.isNotBlank()) SheetRow(Ico.Disc, "Ir para o álbum") { c.close(); c.openAlbum(t.albumId) }
        SheetRow(Ico.Share, "Compartilhar") { c.close(); c.share("Ouça “${t.title}” de ${artist?.name ?: ""} no SONORA!") }
        if (t.artistId == "me") {
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(S.LN))
            // Discreto de propósito: pequeno, sem ícone e depois ainda pede confirmação.
            Box(modifier = Modifier.fillMaxWidth().clickable { c.sheet("deltrack", id) }.padding(start = 48.dp, top = 12.dp, bottom = 12.dp)) {
                T("Apagar música", 14f, false, Color(0xFFC9525F))
            }
        }
    }
}

@Composable
private fun DeleteTrackModal(c: Ctx, id: String) {
    val t = Catalog.track(id) ?: return
    Modal(onDismiss = { c.close() }) {
        T("Apagar “${t.title}”?", 22f, true, S.TX)
        Spacer(Modifier.height(8.dp))
        T("Ela sai do seu perfil, das playlists e do Mix. Não dá para desfazer.", 15f, false, S.MU)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancelar", modifier = Modifier.weight(1f)) { c.close() }
            Box(
                modifier = Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(26.dp)).background(S.RED).clickable {
                    c.player.dropTrack(id)
                    c.app.playlists.forEach { p -> p.tracks.remove(id) }
                    c.app.removeTrack(id)
                    c.close()
                    c.toast("Música apagada")
                },
                contentAlignment = Alignment.Center
            ) { T("Apagar", 17f, true, Color.White) }
        }
    }
}

@Composable
private fun AddToSheet(c: Ctx, trackId: String) {
    BottomSheet(onDismiss = { c.close() }) {
        T("Adicionar à playlist", 20f, true, S.TX, Modifier.padding(bottom = 8.dp))
        SheetRow(Ico.Plus, "Nova playlist", S.PINK) { c.sheet("newpl", trackId) }
        Column(modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
            c.app.playlists.forEach { p ->
                val has = p.tracks.contains(trackId)
                SheetRow(if (has) Ico.Check else Ico.Note, p.name + if (has) " (já está)" else "") {
                    if (!has) {
                        p.tracks.add(trackId)
                        c.app.save()
                        c.toast("Adicionada a “${p.name}”")
                    }
                    c.close()
                }
            }
        }
    }
}

@Composable
private fun NewPlaylistModal(c: Ctx, trackId: String) {
    var name by remember { mutableStateOf("") }
    Modal(onDismiss = { c.close() }) {
        T("Nova playlist", 22f, true, S.TX)
        Spacer(Modifier.height(14.dp))
        InputField(name, { name = it }, "Nome da playlist")
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancelar", modifier = Modifier.weight(1f)) { c.close() }
            PinkButton("Criar", modifier = Modifier.weight(1f)) {
                val p = c.app.newPlaylist(name, trackId.ifBlank { null })
                c.close()
                c.toast("Playlist “${p.name}” criada")
                if (trackId.isBlank()) c.nav.open("playlist", "u:" + p.id)
            }
        }
    }
}

@Composable
private fun RenameModal(c: Ctx, id: String) {
    val p = c.app.userPlaylist(id) ?: return
    var name by remember { mutableStateOf(p.name) }
    Modal(onDismiss = { c.close() }) {
        T("Renomear playlist", 22f, true, S.TX)
        Spacer(Modifier.height(14.dp))
        InputField(name, { name = it }, "Nome da playlist")
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancelar", modifier = Modifier.weight(1f)) { c.close() }
            PinkButton("Salvar", modifier = Modifier.weight(1f)) {
                if (name.isNotBlank()) p.name = name.trim()
                c.app.save()
                c.close()
            }
        }
    }
}

@Composable
private fun EditProfileSheet(c: Ctx) {
    val a = c.app
    var name by remember { mutableStateOf(a.name) }
    var about by remember { mutableStateOf(a.about) }
    var gender by remember { mutableStateOf(a.gender) }
    var photo by remember { mutableStateOf(a.photo) }
    fun pickPhoto() { startImageFlow(c, "Foto do perfil", true) { p -> photo = p } }
    BottomSheet(onDismiss = { c.close() }) {
        Column(modifier = Modifier.heightIn(max = 620.dp).verticalScroll(rememberScrollState())) {
            T("Editar perfil", 20f, true, S.TX, Modifier.fillMaxWidth(), center = true)
            Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.clip(CircleShape).clickable { pickPhoto() }) {
                    Avatar(if (photo.isNotEmpty()) CoverStore.artFor(photo) - 1 else 1, 96.dp, ring = false)
                    Box(
                        modifier = Modifier.align(Alignment.BottomEnd).size(30.dp).clip(CircleShape).background(PinkBrush),
                        contentAlignment = Alignment.Center
                    ) { Ic(Ico.Edit, 16.dp, Color.White) }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(modifier = Modifier.clickable { pickPhoto() }) { T("Trocar foto", 14f, true, Color(0xFFF3B678)) }
                    if (photo.isNotEmpty()) Box(modifier = Modifier.clickable { photo = "" }) { T("Remover", 14f, true, S.MU) }
                }
            }
            T("NOME", 12f, true, S.MU, Modifier.padding(top = 12.dp, bottom = 6.dp))
            InputField(name, { name = it }, "Como devemos te chamar?")
            T("SOBRE VOCÊ", 12f, true, S.MU, Modifier.padding(top = 12.dp, bottom = 6.dp))
            InputField(about, { about = it }, "Fale um pouco sobre você")
            T("GÊNERO", 12f, true, S.MU, Modifier.padding(top = 14.dp, bottom = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PinkChip("Feminino", gender == "f") { gender = "f" }
                PinkChip("Masculino", gender == "m") { gender = "m" }
                PinkChip("Outro", gender == "o") { gender = "o" }
            }
            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("Cancelar", modifier = Modifier.weight(1f)) { c.close() }
                PinkButton("Salvar", modifier = Modifier.weight(1f)) {
                    if (name.isNotBlank()) a.name = name.trim()
                    a.about = about.trim()
                    a.gender = gender
                    a.photo = photo
                    a.syncMe()
                    a.save()
                    c.close()
                    c.toast("Perfil atualizado")
                }
            }
        }
    }
}

@Composable
private fun ChangePassModal(c: Ctx) {
    var old by remember { mutableStateOf("") }
    var new1 by remember { mutableStateOf("") }
    var new2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Modal(onDismiss = { if (!busy) c.close() }) {
        T("Mudar senha", 22f, true, S.TX)
        Spacer(Modifier.height(12.dp))
        InputField(old, { old = it; error = "" }, "Senha atual", password = true)
        Spacer(Modifier.height(8.dp))
        InputField(new1, { new1 = it; error = "" }, "Senha nova (mín. 6 caracteres)", password = true)
        Spacer(Modifier.height(8.dp))
        InputField(new2, { new2 = it; error = "" }, "Repita a senha nova", password = true)
        if (error.isNotEmpty()) T(error, 14f, true, S.RED, Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancelar", modifier = Modifier.weight(1f)) { if (!busy) c.close() }
            PinkButton(if (busy) "Trocando…" else "Trocar", modifier = Modifier.weight(1f)) {
                if (busy) return@PinkButton
                if (new1 != new2) { error = "As senhas novas não são iguais."; return@PinkButton }
                busy = true
                c.app.changePassword(old, new1) { err ->
                    busy = false
                    if (err == null) { c.close(); c.toast("Senha trocada.") } else error = err
                }
            }
        }
    }
}

@Composable
private fun DeleteAccountModal(c: Ctx) {
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    Modal(onDismiss = { if (!busy) c.close() }) {
        T("Excluir minha conta?", 22f, true, S.TX)
        Spacer(Modifier.height(8.dp))
        T("Sua conta, suas músicas, álbuns e clipes serão apagados para sempre, aqui e para todo mundo. Isso não pode ser desfeito.", 15f, false, S.MU)
        if (error.isNotEmpty()) T(error, 14f, true, S.RED, Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancelar", modifier = Modifier.weight(1f)) { if (!busy) c.close() }
            Box(
                modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFFC9525F))
                    .clickable {
                        if (busy) return@clickable
                        busy = true
                        c.app.deleteAccount { err ->
                            busy = false
                            if (err == null) {
                                if (c.player.playing) c.player.toggle()
                                c.close(); c.nav.stack.clear(); c.nav.tab = Tab.Home
                                c.toast("Conta excluída.")
                            } else error = err
                        }
                    },
                contentAlignment = Alignment.Center
            ) { T(if (busy) "Excluindo…" else "Excluir", 16f, true, Color.White) }
        }
    }
}

@Composable
private fun LogoutModal(c: Ctx) {
    Modal(onDismiss = { c.close() }) {
        T("Sair da conta?", 22f, true, S.TX)
        Spacer(Modifier.height(8.dp))
        T("Suas playlists e curtidas continuam salvas neste aparelho. É só entrar de novo.", 15f, false, S.MU)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancelar", modifier = Modifier.weight(1f)) { c.close() }
            PinkButton("Sair", modifier = Modifier.weight(1f)) {
                if (c.player.playing) c.player.toggle()
                c.close()
                c.nav.stack.clear()
                c.nav.tab = Tab.Home
                c.app.logout()
            }
        }
    }
}

@Composable
private fun ConfirmDeleteModal(c: Ctx, id: String) {
    val p = c.app.userPlaylist(id) ?: return
    Modal(onDismiss = { c.close() }) {
        T("Excluir “${p.name}”?", 22f, true, S.TX)
        Spacer(Modifier.height(8.dp))
        T("A playlist e a ordem das músicas serão apagadas.", 15f, false, S.MU)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancelar", modifier = Modifier.weight(1f)) { c.close() }
            PinkButton("Excluir", modifier = Modifier.weight(1f)) {
                c.app.playlists.remove(p)
                c.app.save()
                c.close()
                // Fecha a tela da playlist, se estiver aberta.
                if (c.nav.stack.isNotEmpty() && c.nav.stack.last().arg == "u:$id") c.nav.back()
                c.toast("Playlist excluída")
            }
        }
    }
}

@Composable
private fun PlaylistMenu(c: Ctx, id: String) {
    val mine = id.startsWith("u:")
    val pid = id.removePrefix("u:")
    BottomSheet(onDismiss = { c.close() }) {
        if (mine) {
            val p = c.app.userPlaylist(pid)
            T(p?.name ?: "Playlist", 20f, true, S.TX, Modifier.padding(bottom = 8.dp))
            SheetRow(Ico.Edit, "Renomear") { c.sheet("rename", pid) }
            SheetRow(Ico.Trash, "Excluir playlist", S.RED) { c.sheet("confirmdel", pid) }
        } else {
            val saved = c.app.savedPlaylists.contains(id)
            val pl = Catalog.playlist(id)
            T(pl?.title ?: "Playlist", 20f, true, S.TX, Modifier.padding(bottom = 8.dp))
            SheetRow(if (saved) Ico.Check else Ico.Plus, if (saved) "Remover da biblioteca" else "Salvar na biblioteca") {
                c.app.toggle(c.app.savedPlaylists, id)
                c.toast(if (saved) "Removida da biblioteca" else "Salva na biblioteca")
                c.close()
            }
            SheetRow(Ico.Share, "Compartilhar") { c.close(); c.share("Ouça a playlist “${pl?.title ?: ""}” no SONORA!") }
        }
    }
}

@Composable
private fun AlbumMenu(c: Ctx, id: String) {
    val a = Catalog.album(id) ?: return
    val saved = c.app.savedAlbums.contains(id)
    BottomSheet(onDismiss = { c.close() }) {
        SheetHeader(a.art, a.title, Catalog.artist(a.artistId)?.name ?: "")
        SheetRow(if (saved) Ico.Check else Ico.Plus, if (saved) "Remover da biblioteca" else "Salvar na biblioteca") {
            c.app.toggle(c.app.savedAlbums, id)
            c.toast(if (saved) "Álbum removido" else "Álbum salvo")
            c.close()
        }
        SheetRow(Ico.Play, "Tocar álbum") { c.close(); c.player.playList(a.trackIds) }
        SheetRow(Ico.User, "Ir para o artista") { c.close(); c.openArtist(a.artistId) }
        SheetRow(Ico.Share, "Compartilhar") { c.close(); c.share("Ouça o álbum “${a.title}” no SONORA!") }
    }
}

private class CItem(val id: String, val uid: String, val name: String, val text: String, val created: Long)

@Composable
private fun CommentsSheet(c: Ctx, postId: String) {
    var text by remember { mutableStateOf("") }
    var items by remember { mutableStateOf<List<CItem>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val enc = java.net.URLEncoder.encode(postId, "UTF-8")
    val mineUid = c.app.uid
    val myPost = c.app.myPosts.any { it.id == postId }
    fun load() {
        Remote.io.execute {
            val s = Remote.json("GET", "/comments/$enc", "", null)
            var list: List<CItem>? = null
            try {
                if (s != null) {
                    val a = org.json.JSONObject(s).optJSONArray("items")
                    val out = ArrayList<CItem>()
                    if (a != null) for (k in 0 until a.length()) {
                        val o = a.getJSONObject(k)
                        out.add(CItem(o.optString("id"), o.optString("uid"), o.optString("name"), o.optString("text"), o.optLong("created")))
                    }
                    list = out
                }
            } catch (_: Exception) { list = null }
            Remote.onMain { failed = list == null; items = list ?: emptyList() }
        }
    }
    androidx.compose.runtime.LaunchedEffect(postId) { load() }
    BottomSheet(onDismiss = { c.close() }) {
        T("Comentários", 20f, true, S.TX, Modifier.padding(bottom = 10.dp))
        Column(modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
            val list = items
            if (list == null) T("Carregando…", 15f, false, S.MU, Modifier.padding(vertical = 12.dp))
            else if (failed) T("Não consegui carregar os comentários. Confira a internet.", 15f, false, S.MU, Modifier.padding(vertical = 12.dp))
            else if (list.isEmpty()) T("Ainda não tem comentários. Seja o primeiro!", 15f, false, S.MU, Modifier.padding(vertical = 12.dp))
            else list.forEach { it ->
                Row(modifier = Modifier.padding(vertical = 7.dp), verticalAlignment = Alignment.Top) {
                    Avatar((it.uid.hashCode() and 0x7fffffff) % ARTS.size, 38.dp, ring = false)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            T(it.name, 14f, true, S.TX, maxLines = 1)
                            Spacer(Modifier.width(8.dp))
                            T(agoText(it.created), 12f, false, S.MU, maxLines = 1)
                        }
                        T(it.text, 15f, false, Color(0xFFE6E0EE))
                        if (it.uid == mineUid || myPost) {
                            Box(modifier = Modifier.clickable {
                                val cid = it.id
                                Remote.io.execute {
                                    Remote.ok("DELETE", "/comments/$cid", c.app.token)
                                    Remote.onMain { load() }
                                }
                            }) { T("Apagar", 12f, false, Color(0xFFC9525F), Modifier.padding(top = 2.dp)) }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.weight(1f)) { InputField(text, { text = it }, "Escreva um comentário…") }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier.size(48.dp).clip(CircleShape).background(PinkBrush).clickable {
                    val t = text.trim()
                    if (t.isEmpty() || busy) return@clickable
                    if (c.app.token.isEmpty()) { c.toast("Conectando… tente de novo em instantes."); return@clickable }
                    busy = true
                    Remote.io.execute {
                        val ok = Remote.ok("POST", "/comments/$enc", c.app.token, org.json.JSONObject().put("text", t).toString())
                        val err = Remote.lastError
                        Remote.onMain {
                            busy = false
                            if (ok) { text = ""; load() } else c.toast(if (err.isEmpty()) "Não foi possível comentar." else err.replaceFirstChar { ch -> ch.uppercase() } + ".")
                        }
                    }
                },
                contentAlignment = Alignment.Center
            ) { Ic(Ico.Send, 24.dp, Color.White) }
        }
    }
}

@Composable
private fun PaywallSheet(c: Ctx, reason: String) {
    BottomSheet(onDismiss = { c.close() }) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.size(64.dp).clip(CircleShape).background(Color(0x33FF2E93)), contentAlignment = Alignment.Center) {
                Ic(Ico.Crown, 34.dp, S.PINK)
            }
            Spacer(Modifier.height(12.dp))
            T("Em breve no Premium", 22f, true, S.TX)
            T(reason, 16f, false, S.MU, Modifier.padding(top = 4.dp, bottom = 16.dp), center = true)
            PinkButton(if (c.app.waitlist) "Você já está na lista" else "Entrar na lista de espera", Ico.Crown, Modifier.fillMaxWidth()) { c.app.joinWaitlist(); c.close(); c.toast("Você está na lista!") }
            Spacer(Modifier.height(8.dp))
            GhostButton("Agora não", modifier = Modifier.fillMaxWidth()) { c.close() }
        }
    }
}

@Composable
private fun SubscribeModal(c: Ctx, plan: String) {
    val price = if (plan == "Anual") "R$ 149,90 por ano" else "R$ 19,90 por mês"
    Modal(onDismiss = { c.close() }) {
        T("Assinar SONORA Premium", 22f, true, S.TX)
        Spacer(Modifier.height(8.dp))
        T("Plano $plan · $price", 17f, true, S.PINK)
        T("Este é um app de teste: nenhum pagamento de verdade é feito.", 14f, false, S.MU, Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancelar", modifier = Modifier.weight(1f)) { c.close() }
            PinkButton("Confirmar", modifier = Modifier.weight(1f)) {
                c.app.premium = true
                c.app.hadPremium = true
                c.app.plan = plan
                c.app.save()
                c.close()
                c.toast("Bem-vindo ao Premium! 👑")
            }
        }
    }
}

@Composable
private fun MyPostMenu(c: Ctx, postId: String) {
    val p = c.app.myPosts.firstOrNull { it.id == postId } ?: return
    BottomSheet(onDismiss = { c.close() }) {
        SheetHeader(1, p.text.substringBefore("\n"), "Clipe · " + p.ago)
        SheetRow(Ico.Share, "Compartilhar") { c.close(); c.share(p.text.replace("\n", " ") + " (no SONORA)") }
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(S.LN))
        SheetRow(Ico.Trash, "Apagar clipe", S.RED) {
            try { if (p.video.isNotEmpty()) java.io.File(p.video).delete() } catch (_: Exception) { }
            c.app.removePost(p.id)
            c.close()
            c.toast("Clipe apagado")
        }
    }
}

@Composable
private fun PostMenu(c: Ctx, postId: String) {
    val p = Catalog.allPosts.firstOrNull { it.id == postId } ?: return
    val artist = Catalog.artist(p.artistId) ?: return
    val following = c.app.followed.contains(artist.id)
    BottomSheet(onDismiss = { c.close() }) {
        SheetHeader(artist.art, artist.name, p.kind + " · " + p.ago)
        SheetRow(if (following) Ico.Check else Ico.Plus, if (following) "Deixar de seguir" else "Seguir ${artist.name}") {
            c.app.toggle(c.app.followed, artist.id)
            c.toast(if (following) "Você deixou de seguir ${artist.name}" else "Agora você segue ${artist.name}")
            c.close()
        }
        SheetRow(Ico.User, "Ver perfil do artista") { c.close(); c.openArtist(artist.id) }
        SheetRow(Ico.Share, "Compartilhar") { c.close(); c.share(artist.name + ": " + p.text) }
    }
}

// Menu do "+": cada opção abre a tela de publicar já na aba certa.
@Composable
private fun CreateSheet(c: Ctx) {
    BottomSheet(onDismiss = { c.close() }) {
        T("Criar", 20f, true, S.TX, Modifier.padding(bottom = 8.dp))
        SheetRow(Ico.Note, "Adicionar música") { c.close(); c.nav.open("publish", "Música") }
        SheetRow(Ico.Wave, "Adicionar ao Mix (clipe)") { c.close(); c.nav.open("publish", "Mix") }
        SheetRow(Ico.Disc, "Criar álbum") { c.close(); c.nav.open("publish", "Álbum") }
    }
}

@Composable
private fun BeArtistModal(c: Ctx) {
    Modal(onDismiss = { c.close() }) {
        T("Virar artista?", 22f, true, S.TX)
        Spacer(Modifier.height(8.dp))
        T("Sua conta passa a poder publicar músicas, álbuns e clipes no Mix. Suas playlists e curtidas continuam.", 15f, false, S.MU)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Agora não", modifier = Modifier.weight(1f)) { c.close() }
            PinkButton("Virar artista", modifier = Modifier.weight(1f)) {
                c.app.becomeArtist(c.app.artistGenre)
                c.close()
                c.toast("Agora você é artista! Use o + para criar.")
            }
        }
    }
}

// Contas criadas antes do servidor precisam da senha uma vez para entrar nele.
@Composable
private fun SyncPassModal(c: Ctx) {
    var pass by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    Modal(onDismiss = { c.close() }) {
        T("Sincronizar sua conta", 22f, true, S.TX)
        Spacer(Modifier.height(8.dp))
        T("Digite sua senha uma vez para salvar suas músicas e clipes. Assim eles aparecem nas outras contas.", 15f, false, S.MU)
        Spacer(Modifier.height(14.dp))
        InputField(pass, { pass = it }, "Sua senha", password = true)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Agora não", modifier = Modifier.weight(1f)) { c.close() }
            PinkButton("Sincronizar", modifier = Modifier.weight(1f)) {
                if (c.app.syncWithPass(pass) { err -> c.toast(if (err == null) "Conta sincronizada. Enviando suas coisas…" else "Não sincronizou: $err") }) { c.close(); c.toast("Sincronizando…") }
                else c.toast("Senha incorreta.")
            }
        }
    }
}
