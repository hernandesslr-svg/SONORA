package app.sonora

import android.media.MediaMetadataRetriever
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val NeutralBrush: Brush = SolidColor(Color(0xFF26222D))

fun handleOf(name: String): String = "@" + name.lowercase().filter { it.isLetterOrDigit() }.ifEmpty { "sonora" }

// ───────────── Entrar / Criar conta ─────────────
@Composable
private fun AuthField(
    label: String, value: String, onChange: (String) -> Unit, hint: String,
    kb: KeyboardType = KeyboardType.Text, cap: KeyboardCapitalization = KeyboardCapitalization.None,
    ime: ImeAction = ImeAction.Next, password: Boolean = false, onDone: () -> Unit = {}
) {
    val focus = LocalFocusManager.current
    var show by remember { mutableStateOf(false) }
    T(label, 13f, true, S.MU, Modifier.padding(start = 4.dp, top = 12.dp, bottom = 6.dp))
    Row(
        modifier = Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF241F2B)).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) T(hint, 16f, false, S.MU)
            BasicTextField(
                value = value, onValueChange = onChange, singleLine = true,
                textStyle = TextStyle(color = S.TX, fontSize = 16.sp),
                cursorBrush = SolidColor(S.TX),
                visualTransformation = if (password && !show) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(capitalization = cap, keyboardType = if (password) KeyboardType.Password else kb, imeAction = ime),
                keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }, onDone = { focus.clearFocus(); onDone() }),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (password) {
            T(if (show) "Ocultar" else "Mostrar", 13f, true, S.MU, Modifier.clickable { show = !show }.padding(8.dp))
        }
    }
}

@Composable
private fun TypePill(title: String, sub: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier.clip(shape).background(S.CARD).border(if (selected) 2.dp else 1.dp, if (selected) S.PINK else S.LN, shape)
            .clickable { onClick() }.padding(12.dp)
    ) {
        Ic(icon, 24.dp, if (selected) S.PINK else S.MU)
        Spacer(Modifier.height(6.dp))
        T(title, 16f, true, S.TX)
        T(sub, 13f, false, S.MU)
    }
}

// Conta nova do Google: pergunta como a pessoa vai usar o app (igual ao "Criar conta").
@Composable
private fun GoogleSetup(c: Ctx, mail: String, nm: String, onBack: () -> Unit) {
    var type by remember { mutableStateOf("user") }
    var genre by remember { mutableStateOf("Pop") }
    var gender by remember { mutableStateOf("o") }
    var error by remember { mutableStateOf("") }
    Box(modifier = Modifier.fillMaxSize()) {
        Page {
            Column(modifier = Modifier.padding(horizontal = 24.dp).padding(top = 40.dp, bottom = 30.dp)) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Logo()
                    T("Quase lá", 26f, true, S.TX, Modifier.padding(top = 18.dp), center = true)
                    T(mail, 15f, false, S.MU, Modifier.padding(top = 4.dp), center = true)
                }
                T("Gênero", 13f, true, S.MU, Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PinkChip("Feminino", gender == "f") { gender = "f" }
                    PinkChip("Masculino", gender == "m") { gender = "m" }
                    PinkChip("Outro", gender == "o") { gender = "o" }
                }
                T("Tipo de perfil", 13f, true, S.MU, Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TypePill("Usuário", "Só ouço", Ico.Headphones, type == "user", Modifier.weight(1f)) { type = "user" }
                    TypePill("Artista", "Publico músicas", Ico.Mic, type == "artist", Modifier.weight(1f)) { type = "artist" }
                }
                T("Escolha agora. Depois não dá para trocar.", 13f, false, S.MU, Modifier.padding(start = 4.dp, top = 8.dp))
                if (type == "artist") {
                    T("Gênero principal", 13f, true, S.MU, Modifier.padding(start = 4.dp, top = 14.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Catalog.genres.forEach { g -> PinkChip(g, genre == g) { genre = g } }
                    }
                }
                if (error.isNotEmpty()) T(error, 14f, true, S.RED, Modifier.padding(top = 6.dp, start = 4.dp))
                Spacer(Modifier.height(20.dp))
                PinkButton("Continuar", modifier = Modifier.fillMaxWidth()) {
                    val r = c.app.googleSignIn(mail, nm, type, genre, gender)
                    if (r == null) c.toast("Bem-vindo(a)!") else error = r
                }
                Spacer(Modifier.height(10.dp))
                GhostButton("Voltar", modifier = Modifier.fillMaxWidth()) { onBack() }
            }
        }
    }
}

@Composable
fun AuthScreen(c: Ctx) {
    var mode by remember { mutableStateOf("Entrar") }
    var name by remember { mutableStateOf("") }
    var mail by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("user") }
    var genre by remember { mutableStateOf("Pop") }
    var gender by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var gSetup by remember { mutableStateOf<Pair<String, String>?>(null) }
    val create = mode == "Criar conta"
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val gLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { res ->
        try {
            val acc = com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(res.data)
                .getResult(com.google.android.gms.common.api.ApiException::class.java)
            val gm = acc.email ?: ""; val gn = acc.displayName ?: ""
            if (gm.isNotEmpty() && !c.app.hasAccount(gm)) gSetup = Pair(gm, gn)
            else {
                val r = c.app.googleSignIn(gm, gn)
                error = r ?: ""
                if (r == null) c.toast("Bem-vindo(a)!")
            }
        } catch (e: com.google.android.gms.common.api.ApiException) {
            when (e.statusCode) {
                12501 -> { }
                10 -> error = "O Google ainda não reconhece este app (código 10). Falta registrar o app no Google Cloud."
                else -> error = "Não deu para entrar com o Google (código ${e.statusCode})."
            }
        }
    }
    fun googleLogin() {
        try {
            val opts = com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(
                com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN
            ).requestEmail().requestProfile().build()
            val client = com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(ctx, opts)
            // Limpa a conta lembrada para sempre mostrar a lista de contas do aparelho.
            client.signOut().addOnCompleteListener { gLauncher.launch(client.signInIntent) }
        } catch (e: Exception) {
            error = "Não deu para abrir o login do Google neste aparelho."
        }
    }

    fun submit() {
        val m = mail.trim()
        if (create && name.isBlank()) { error = "Escreva o seu nome."; return }
        if (!m.contains("@") || !m.substringAfter("@").contains(".")) { error = "Digite um e-mail válido."; return }
        if (create) {
            if (pass.length < 6) { error = "A senha precisa ter pelo menos 6 caracteres."; return }
            val r = c.app.register(name, m, pass, type, genre, gender.ifEmpty { "o" })
            error = r ?: ""
            if (r == null) c.toast("Conta criada. Bem-vindo(a)!")
        } else {
            if (pass.isEmpty()) { error = "Digite a sua senha."; return }
            val r = c.app.login(m, pass)
            error = r ?: ""
            if (r == null) c.toast("Que bom te ver de novo!")
        }
    }

    val gs = gSetup
    if (gs != null) { GoogleSetup(c, gs.first, gs.second) { gSetup = null }; return }

    Box(modifier = Modifier.fillMaxSize().imePadding()) {
        Page {
            Column(modifier = Modifier.padding(horizontal = 24.dp).padding(top = 40.dp, bottom = 30.dp)) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Logo()
                    T(if (create) "Crie sua conta" else "Bem-vindo de volta", 26f, true, S.TX, Modifier.padding(top = 18.dp), center = true)
                    T(if (create) "Leva menos de um minuto." else "Entre para ouvir suas músicas.", 15f, false, S.MU, Modifier.padding(top = 4.dp), center = true)
                }
                Spacer(Modifier.height(20.dp))
                val seg = RoundedCornerShape(24.dp)
                Row(modifier = Modifier.fillMaxWidth().clip(seg).background(S.CARD).border(1.dp, S.LN, seg).padding(4.dp)) {
                    listOf("Entrar", "Criar conta").forEach { t ->
                        val on = mode == t
                        Box(
                            modifier = Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(20.dp))
                                .background(if (on) PinkBrush else SolidColor(Color.Transparent))
                                .clickable { mode = t; error = "" },
                            contentAlignment = Alignment.Center
                        ) { T(t, 16f, true, if (on) Color.White else S.MU) }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(Color.White)
                        .clickable { error = ""; googleLogin() },
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(24.dp).clip(CircleShape).border(1.5.dp, Color(0xFFDADCE0), CircleShape), contentAlignment = Alignment.Center) {
                        T("G", 15f, true, Color(0xFF4285F4))
                    }
                    Spacer(Modifier.width(12.dp))
                    T(if (create) "Cadastrar com Google" else "Continuar com Google", 16f, true, Color(0xFF1F1F1F))
                }
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f).height(1.dp).background(S.LN))
                    T("  ou com e-mail  ", 13f, false, S.MU)
                    Box(modifier = Modifier.weight(1f).height(1.dp).background(S.LN))
                }
                if (create) {
                    AuthField("Nome", name, { name = it; error = "" }, "Como você quer aparecer", cap = KeyboardCapitalization.Words)
                }
                AuthField("E-mail", mail, { mail = it; error = "" }, "voce@email.com", kb = KeyboardType.Email)
                AuthField(
                    "Senha", pass, { pass = it; error = "" }, if (create) "Mínimo 6 caracteres" else "Sua senha",
                    password = true, ime = ImeAction.Done, onDone = { submit() }
                )
                if (create) {
                    T("Gênero", 13f, true, S.MU, Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PinkChip("Feminino", gender == "f") { gender = "f" }
                        PinkChip("Masculino", gender == "m") { gender = "m" }
                        PinkChip("Outro", gender == "o") { gender = "o" }
                    }
                    T("Tipo de perfil", 13f, true, S.MU, Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TypePill("Usuário", "Só ouço", Ico.Headphones, type == "user", Modifier.weight(1f)) { type = "user" }
                        TypePill("Artista", "Publico músicas", Ico.Mic, type == "artist", Modifier.weight(1f)) { type = "artist" }
                    }
                    T("Escolha agora. Depois não dá para trocar.", 13f, false, S.MU, Modifier.padding(start = 4.dp, top = 8.dp))
                    if (type == "artist") {
                        T("Gênero principal", 13f, true, S.MU, Modifier.padding(start = 4.dp, top = 14.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Catalog.genres.forEach { g -> PinkChip(g, genre == g) { genre = g } }
                        }
                    }
                } else {
                    T(
                        "Esqueci minha senha", 14f, true, S.TX,
                        Modifier.align(Alignment.End).clickable { c.toast("Ainda não dá para recuperar a senha. Crie outra conta com outro e-mail.") }.padding(vertical = 12.dp)
                    )
                }
                if (error.isNotEmpty()) {
                    T(error, 14f, true, S.RED, Modifier.padding(top = 6.dp, start = 4.dp))
                }
                Spacer(Modifier.height(14.dp))
                PinkButton(if (create) "Criar conta" else "Entrar", modifier = Modifier.fillMaxWidth()) { submit() }
                if (create) T("Ao criar a conta, você concorda em publicar só conteúdo seu ou que você tem autorização para usar.", 12f, false, S.MU, Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp))
            }
        }
    }
}

// ───────────── Perfil ─────────────
@Composable
private fun RowScope.Stat(n: String, label: String) {
    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        T(n, 21f, true, S.TX)
        T(label, 13f, false, S.MU)
    }
}

@Composable
private fun ProfileRow(icon: ImageVector, title: String, sub: String = "", onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(NeutralBrush), contentAlignment = Alignment.Center) { Ic(icon, 22.dp, S.TX) }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            T(title, 17f, true, S.TX)
            if (sub.isNotEmpty()) T(sub, 14f, false, S.MU)
        }
        Ic(Ico.ChevR, 20.dp, S.MU)
    }
}

// Clipes (Mix) em grade de 2 colunas: miniatura vertical com duração, visualizações e título.
@Composable
fun MixGrid(c: Ctx, posts: List<Post>, own: Boolean) {
    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        posts.chunked(2).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { p -> MixCard(c, p, own, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

// Primeiro quadro do clipe (e a duração), para mostrar como foto.
@Composable
fun clipThumb(video: String): androidx.compose.runtime.State<Pair<ImageBitmap?, Int>> =
    androidx.compose.runtime.produceState<Pair<ImageBitmap?, Int>>(Pair(null, 0), video) {
        value = withContext(Dispatchers.IO) {
            if (video.startsWith("http") && Remote.dataSaver) return@withContext Pair(null, 0)
            try {
                val r = MediaMetadataRetriever()
                if (video.startsWith("http")) r.setDataSource(video, HashMap<String, String>()) else r.setDataSource(video)
                val d = ((r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) / 1000L).toInt()
                val f = r.getFrameAtTime(0)
                r.release()
                Pair(f?.asImageBitmap(), d)
            } catch (_: Exception) { Pair(null, 0) }
        }
    }

@Composable
private fun MixCard(c: Ctx, p: Post, own: Boolean, modifier: Modifier) {
    val info by clipThumb(p.video)
    val shape = RoundedCornerShape(16.dp)
    Box(modifier = modifier.aspectRatio(0.72f).clip(shape).background(Color(0xFF17151C)).border(1.dp, S.LN, shape).clickable { c.nav.goTab(Tab.Mix) }) {
        val th = info.first
        if (th != null) androidx.compose.foundation.Image(bitmap = th, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color(0xCC000000))))
        if (info.second > 0) Box(modifier = Modifier.align(Alignment.TopStart).padding(8.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x99000000)).padding(horizontal = 6.dp, vertical = 2.dp)) {
            T(mmss(info.second), 11f, true, Color.White)
        }
        if (own) Box(modifier = Modifier.align(Alignment.TopEnd).padding(2.dp).size(40.dp).clip(CircleShape).clickable { c.sheet("mypost", p.id) }, contentAlignment = Alignment.Center) {
            Ic(Ico.More, 22.dp, Color.White)
        }
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)) {
            T(p.text.substringBefore("\n"), 14f, true, Color.White, maxLines = 2)
            Row(modifier = Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Ic(Ico.Eye, 13.dp, Color(0xB3FFFFFF))
                Spacer(Modifier.width(4.dp))
                T(countText(c.app.clipViews[p.id] ?: 0), 12f, false, Color(0xB3FFFFFF))
            }
        }
    }
}

@Composable
fun ProfileScreen(c: Ctx) {
    val a = c.app
    Page(glow = true) {
        DetailBar(c, "Perfil") {
            if (a.isArtist) IconBtn(Ico.Share, onClick = { c.share("Ouça minhas músicas no SONORA! — ${a.name}") })
            IconBtn(Ico.Gear, onClick = { c.nav.open("settings") })
        }
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Avatar(a.avatarIndex, 104.dp)
            Row(modifier = Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                T(a.name, 26f, true, S.TX, maxLines = 1)
                if (a.premium) {
                    Spacer(Modifier.width(8.dp))
                    Ic(Ico.CrownF, 24.dp, Color(0xFFFFC53D))
                }
                if (a.isVerifiedArtist) {
                    Spacer(Modifier.width(8.dp))
                    Verified(20.dp)
                }
                Box(modifier = Modifier.size(40.dp).clip(CircleShape).clickable { c.sheet("name") }, contentAlignment = Alignment.Center) { Ic(Ico.Edit, 20.dp, S.MU) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (a.isArtist) PinkBrush else NeutralBrush).padding(horizontal = 10.dp, vertical = 2.dp)) {
                    T(if (a.isArtist) "Artista" else "Usuário", 12f, true, Color.White)
                }
                if (a.isArtist) {
                    Spacer(Modifier.width(8.dp))
                    val vs = RoundedCornerShape(10.dp)
                    Box(modifier = Modifier.clip(vs).border(1.dp, Color(0xFFE5834F), vs).background(Color(0x1FE5834F)).padding(horizontal = 10.dp, vertical = 2.dp)) {
                        T(a.verifiedWord, 12f, true, Color(0xFFF3B678))
                    }
                }
            }
        }
        val statShape = RoundedCornerShape(16.dp)
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp).fillMaxWidth().clip(statShape).background(S.CARD).border(1.dp, S.LN, statShape).padding(vertical = 12.dp)) {
            if (a.isArtist) {
                Stat(a.myTracks.size.toString(), "Músicas")
                Stat(a.myPosts.count { it.video.isNotEmpty() }.toString(), "Clipes")
                Stat(a.playlists.size.toString(), "Playlists")
            } else {
                Stat(a.playlists.size.toString(), "Playlists")
                Stat(a.liked.size.toString(), "Curtidas")
                Stat(a.followed.size.toString(), "Seguindo")
            }
        }
        if (a.isArtist) {
            Row(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PinkButton("Criar", Ico.Plus, Modifier.weight(1f)) { c.sheet("create") }
                GhostButton("Editar perfil", modifier = Modifier.weight(1f)) { c.sheet("name") }
            }
        }
        val planShape = RoundedCornerShape(16.dp)
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp).fillMaxWidth().clip(planShape).background(S.CARD).border(1.dp, S.LN, planShape)
                .clickable { c.nav.goTab(Tab.Premium) }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Ic(Ico.Crown, 26.dp, S.PINK)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                T(if (a.premium) "Plano Premium ${a.plan}" else "Plano Grátis", 16f, true, S.TX)
                T(if (a.premium) "Gerenciar assinatura" else "Premium em breve · lista de espera", 14f, false, S.MU)
            }
            Ic(Ico.ChevR, 20.dp, S.MU)
        }
        ProfileRow(Ico.Heart, "Músicas curtidas", "${a.liked.size}") { c.openPlaylist("liked") }
        ProfileRow(Ico.Library, "Minhas playlists", "${a.playlists.size}") { c.nav.libTab = "Playlists"; c.nav.goTab(Tab.Library) }
        ProfileRow(Ico.Wave, "Qualidade do áudio", a.quality) { c.nav.open("settings") }

        if (a.isArtist) {
            Section("Suas músicas")
            if (a.myTracks.isEmpty()) {
                T("Você ainda não publicou nada. Toque em Publicar para enviar a primeira música.", 15f, false, S.MU, Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
            }
            val ids = a.myTracks.map { it.id }
            ids.forEachIndexed { i, id -> TrackRow(c, id, ids, i) }
            Section("Seus álbuns")
            val cardShape = RoundedCornerShape(20.dp)
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(cardShape)
                    .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF3A2410), Color(0xFF8A3F12), Color(0xFFFF8A1F))))
                    .clickable { c.nav.open("publish", "Álbum") }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(Color(0x33FFFFFF)), contentAlignment = Alignment.Center) { Ic(Ico.Disc, 28.dp, Color.White) }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    T("Criar álbum", 19f, true, Color.White)
                    T("Reúna suas músicas em um álbum", 13f, false, Color(0xFFFFE6C8))
                }
                Box(modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) { Ic(Ico.Plus, 22.dp, Color(0xFF0B0A0E)) }
            }
            if (a.myAlbums.isEmpty()) {
                T("Seus álbuns aparecem aqui.", 15f, false, S.MU, Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
            } else {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    a.myAlbums.toList().forEach { al ->
                        CoverCard(al.art, al.title, "${al.year} · ${al.trackIds.size} músicas", 130) { c.openAlbum(al.id) }
                    }
                }
            }
            Section("Seus mix")
            val clips = a.myPosts.filter { it.video.isNotEmpty() }
            if (clips.isEmpty()) {
                T("Seus clipes no Mix aparecem aqui.", 15f, false, S.MU, Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
            }
            if (clips.isNotEmpty()) MixGrid(c, clips, own = true)
        }
    }
}

// ───────────── Publicar (só artista) ─────────────
@Composable
private fun SwitchRow(text: String, sub: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            T(text, 16f, false, S.TX)
            if (sub.isNotEmpty()) T(sub, 13f, false, S.MU)
        }
        Switch(
            checked = on, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = S.PINK, checkedThumbColor = Color.White, uncheckedTrackColor = Color(0xFF3A3642), uncheckedThumbColor = Color.White, uncheckedBorderColor = Color(0xFF3A3642))
        )
    }
}

@Composable
private fun Label(text: String) {
    T(text, 13f, true, S.MU, Modifier.padding(start = 18.dp, top = 14.dp, bottom = 6.dp))
}

// Copia o arquivo escolhido para dentro do app (a permissão do seletor some depois).
private fun copyIn(ctx: android.content.Context, uri: android.net.Uri, dir: String, ext: String): String {
    return try {
        val d = java.io.File(ctx.filesDir, dir)
        d.mkdirs()
        val f = java.io.File(d, System.currentTimeMillis().toString() + "_" + (0..9999).random() + "." + ext)
        ctx.contentResolver.openInputStream(uri)?.use { ins -> f.outputStream().use { out -> ins.copyTo(out) } }
        if (f.length() > 0) f.absolutePath else ""
    } catch (_: Exception) { "" }
}

private fun extOf(name: String, def: String): String {
    val e = name.substringAfterLast('.', "").lowercase()
    return if (e.length in 2..5 && e.all { it.isLetterOrDigit() }) e else def
}

private fun nameOf(ctx: android.content.Context, uri: android.net.Uri): String {
    var nm = ""
    try {
        ctx.contentResolver.query(uri, null, null, null, null)?.use { cur ->
            val i = cur.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (i >= 0 && cur.moveToFirst()) nm = cur.getString(i) ?: ""
        }
    } catch (_: Exception) { }
    return nm
}

@Composable
fun PublishScreen(c: Ctx, start: String = "Música") {
    val ctx = LocalContext.current
    var tab by remember { mutableStateOf(if (start == "Mix" || start == "Álbum") start else "Música") }
    var title by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf(c.app.artistGenre) }
    var explicit by remember { mutableStateOf(false) }
    var rights by remember { mutableStateOf(false) }
    var fileName by remember { mutableStateOf("") }
    var fileDur by remember { mutableStateOf(0) }
    var audioUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var coverPath by remember { mutableStateOf("") }
    val randomCover = remember { (0 until ARTS.size).random() }
    var clipUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var clipName by remember { mutableStateOf("") }
    var clipTitle by remember { mutableStateOf("") }
    var clipCaption by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var moods by remember { mutableStateOf(listOf<String>()) }
    var albTitle by remember { mutableStateOf("") }
    var albYear by remember { mutableStateOf(java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toString()) }
    var albGenre by remember { mutableStateOf(c.app.artistGenre) }
    var albCover by remember { mutableStateOf("") }
    val albIds = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    var choosing by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val nm = nameOf(ctx, uri)
            var secs = 0
            try {
                val r = MediaMetadataRetriever()
                r.setDataSource(ctx, uri)
                secs = ((r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) / 1000L).toInt()
                r.release()
            } catch (_: Exception) { }
            fileName = if (nm.isBlank()) "áudio escolhido" else nm
            fileDur = secs
            audioUri = uri
            if (title.isBlank()) title = fileName.substringBeforeLast('.')
        }
    }
    var clipStart by remember { mutableStateOf(0L) }
    var clipEnd by remember { mutableStateOf(0L) }
    var clipTotal by remember { mutableStateOf(0L) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun editCover() { editImageFlow(c, "Capa", false, coverPath, title.trim(), c.app.name, fileDur) { p -> coverPath = p } }
    fun pickCover() { startImageFlow(c, "Capa", false, title.trim(), c.app.name, fileDur) { p -> coverPath = p } }
    val clipDone: (android.net.Uri, Long, Long, Long) -> Unit = { u, s0, e0, t0 ->
        clipUri = u
        clipStart = s0; clipEnd = e0; clipTotal = t0
        val nm = nameOf(ctx, u)
        clipName = if (nm.isBlank()) "vídeo escolhido" else nm
        if (clipTitle.isBlank()) clipTitle = clipName.substringBeforeLast('.')
    }

    if (choosing) {
        TrackPickPage(c, albIds.toList(), onBack = { choosing = false }) { sel ->
            val keep = albIds.filter { it in sel }
            val add = sel.filter { it !in albIds }
            albIds.clear(); albIds.addAll(keep + add)
            choosing = false
        }
        return
    }
    Page(glow = true) {
        DetailBar(c, when (tab) { "Álbum" -> "Criar álbum"; "Mix" -> "Adicionar ao Mix"; else -> "Adicionar música" })
        if (!c.app.isArtist) {
            T("Só contas de artista podem publicar. Escolha “Artista” ao criar a conta.", 16f, false, S.MU, Modifier.padding(24.dp), center = true)
            return@Page
        }
        if (tab == "Álbum") {
            Label("Capa")
            Row(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(84.dp).clickable { editImageFlow(c, "Capa", false, albCover, albTitle.trim(), c.app.name, 0) { p -> albCover = p } }) {
                    Art(if (albCover.isNotEmpty()) CoverStore.artFor(albCover) else randomCover, Modifier.fillMaxSize(), RoundedCornerShape(14.dp))
                    Box(
                        modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).size(26.dp).clip(CircleShape).background(PinkBrush),
                        contentAlignment = Alignment.Center
                    ) { Ic(Ico.Edit, 14.dp, Color.White) }
                }
                Spacer(Modifier.width(14.dp))
                PinkButton("Escolher da galeria", modifier = Modifier.weight(1f)) { startImageFlow(c, "Capa", false, albTitle.trim(), c.app.name, 0) { p -> albCover = p } }
            }
            Label("Título do álbum")
            Box(modifier = Modifier.padding(horizontal = 16.dp)) { InputField(albTitle, { albTitle = it }, "Nome do álbum") }
            Label("Ano")
            Box(modifier = Modifier.padding(horizontal = 16.dp)) { InputField(albYear, { v -> albYear = v.filter { ch -> ch.isDigit() }.take(4) }, "2026") }
            Label("Gênero")
            ChipRow { Catalog.genres.forEach { g -> PinkChip(g, albGenre == g) { albGenre = g } } }
            Label("Músicas do álbum (${albIds.size})")
            albIds.toList().forEach { id ->
                val t = Catalog.track(id)
                if (t != null) Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Art(t.art, Modifier.size(44.dp), RoundedCornerShape(10.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        T(t.title, 16f, true, S.TX, maxLines = 1)
                        T(mmss(t.dur), 13f, false, S.MU)
                    }
                    Box(modifier = Modifier.size(40.dp).clip(CircleShape).clickable { albIds.remove(id) }, contentAlignment = Alignment.Center) { Ic(Ico.Close, 20.dp, S.TX) }
                }
            }
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                GhostButton("Adicionar músicas", Ico.Plus, Modifier.fillMaxWidth()) { choosing = true }
            }
            T("O álbum usa músicas que você já publicou.", 13f, false, S.MU, Modifier.padding(horizontal = 20.dp))
            Box(modifier = Modifier.padding(16.dp)) {
                PinkButton("Publicar álbum", modifier = Modifier.fillMaxWidth()) {
                    if (albTitle.isBlank()) c.toast("Dê um título para o álbum.")
                    else if (albIds.isEmpty()) c.toast("Escolha pelo menos uma música para o álbum.")
                    else {
                        val art = if (albCover.isNotEmpty()) CoverStore.artFor(albCover) else randomCover
                        c.app.publishAlbum(albTitle, albYear.toIntOrNull() ?: 2026, albGenre, art, albCover, albIds.toList())
                        c.toast("Álbum publicado!")
                        c.nav.back()
                    }
                }
            }
        } else if (tab == "Música") {
            val boxShape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(boxShape).border(1.5.dp, if (fileName.isEmpty()) Color(0xFF5A5565) else S.PINK, boxShape)
                    .clickable { picker.launch(arrayOf("audio/*")) }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Ic(if (fileName.isEmpty()) Ico.Upload else Ico.Note, 26.dp, if (fileName.isEmpty()) S.TX else S.PINK)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    T(if (fileName.isEmpty()) "Escolher arquivo de áudio" else fileName, 15f, true, S.TX, maxLines = 1)
                    T(if (fileName.isEmpty()) "MP3, WAV, M4A ou FLAC" else if (fileDur > 0) mmss(fileDur) else "Toque para trocar", 13f, false, S.MU)
                }
            }
            Label("Capa")
            Row(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(84.dp).clickable { editCover() }) {
                    Art(if (coverPath.isNotEmpty()) CoverStore.artFor(coverPath) else randomCover, Modifier.fillMaxSize(), RoundedCornerShape(14.dp))
                    Box(
                        modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).size(26.dp).clip(CircleShape).background(PinkBrush),
                        contentAlignment = Alignment.Center
                    ) { Ic(Ico.Edit, 14.dp, Color.White) }
                }
                Spacer(Modifier.width(14.dp))
                PinkButton("Escolher da galeria", modifier = Modifier.weight(1f)) { pickCover() }
            }
            Label("Título")
            Box(modifier = Modifier.padding(horizontal = 16.dp)) { InputField(title, { title = it }, "Nome da música") }
            Label("Gênero")
            ChipRow { Catalog.genres.forEach { g -> PinkChip(g, genre == g) { genre = g } } }
            Label("Momentos (escolha até 3)")
            ChipRow {
                Catalog.moods.forEach { m ->
                    PinkChip(m, m in moods) {
                        if (m in moods) moods = moods - m
                        else if (moods.size >= 3) c.toast("Escolha no máximo 3 momentos.")
                        else moods = moods + m
                    }
                }
            }
            SwitchRow("Conteúdo explícito", "", explicit) { explicit = it }
            Row(modifier = Modifier.fillMaxWidth().clickable { rights = !rights }.padding(horizontal = 10.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = rights, onCheckedChange = { rights = it }, colors = CheckboxDefaults.colors(checkedColor = S.PINK, uncheckedColor = Color(0xFF8A8596), checkmarkColor = Color.White))
                T("Confirmo que a música é minha ou que tenho autorização para publicá-la.", 14f, false, S.TX, Modifier.weight(1f))
            }
            Box(modifier = Modifier.padding(16.dp)) {
                PinkButton(if (busy) "Publicando…" else "Publicar música", modifier = Modifier.fillMaxWidth()) {
                    if (busy) return@PinkButton
                    val au = audioUri
                    if (title.isBlank()) c.toast("Dê um título para a música.")
                    else if (au == null) c.toast("Escolha o arquivo de áudio.")
                    else if (!rights) c.toast("Confirme que você tem os direitos da música.")
                    else {
                        busy = true
                        val path = copyIn(ctx, au, "audio", extOf(fileName, "mp3"))
                        if (path.isEmpty()) {
                            busy = false
                            c.toast("Não consegui ler esse arquivo de áudio.")
                        } else if (java.io.File(path).length() > 100L * 1024 * 1024) {
                            java.io.File(path).delete()
                            busy = false
                            c.toast("O arquivo passa de 100 MB. Escolha um menor.")
                        } else {
                            val art = if (coverPath.isNotEmpty()) CoverStore.artFor(coverPath) else randomCover
                            val t = c.app.publishTrack(title.trim(), genre, explicit, art, if (fileDur > 0) fileDur else 180, path, coverPath, moods)
                            c.toast("Música publicada!")
                            c.nav.back()
                        }
                    }
                }
            }
        } else {
            Label("Vídeo do clipe")
            val dash = RoundedCornerShape(18.dp)
            val cu0 = clipUri
            if (cu0 == null) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(dash)
                        .border(1.5.dp, Color(0xFF5A5565), dash)
                        .clickable { startClipFlow(c, clipDone) }.padding(vertical = 26.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Ic(Ico.Live, 34.dp, S.TX)
                    Spacer(Modifier.height(8.dp))
                    T("Poste seu clipe no Mix", 17f, true, S.TX, maxLines = 1, center = true)
                    T("Toque para escolher o vídeo na galeria", 13f, false, S.MU, center = true)
                }
            } else {
                ClipPlayer(cu0, clipStart, clipEnd, Modifier.padding(horizontal = 16.dp).fillMaxWidth().aspectRatio(CLIP_RATIO))
                T(clipName, 15f, true, S.TX, Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp), maxLines = 1)
                T(mmss(((clipEnd - clipStart) / 1000).toInt()) + " de " + mmss((clipTotal / 1000).toInt()) + " · mínimo 1:00 · máximo 5:30", 13f, false, S.MU, Modifier.padding(start = 20.dp))
                Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GhostButton("Editar vídeo", modifier = Modifier.weight(1f)) { startClipEdit(c, cu0, clipDone) }
                    GhostButton("Trocar vídeo", modifier = Modifier.weight(1f)) { startClipFlow(c, clipDone) }
                }
            }
            Label("Título do clipe")
            Box(modifier = Modifier.padding(horizontal = 16.dp)) { InputField(clipTitle, { clipTitle = it }, "Nome do clipe") }
            Label("Legenda (opcional)")
            Box(modifier = Modifier.padding(horizontal = 16.dp)) { InputField(clipCaption, { clipCaption = it }, "Escreva algo sobre o clipe") }
            Box(modifier = Modifier.padding(16.dp)) {
                PinkButton(if (busy) "Publicando…" else "Publicar clipe", modifier = Modifier.fillMaxWidth()) {
                    if (busy) return@PinkButton
                    val cu = clipUri
                    if (cu == null) c.toast("Escolha o vídeo do clipe.")
                    else if (clipEnd - clipStart < CLIP_MIN_MS - 500L) c.toast("O clipe precisa ter no mínimo 1 minuto.")
                    else if (clipTitle.isBlank()) c.toast("Dê um título para o clipe.")
                    else {
                        busy = true
                        scope.launch {
                            val trimmed = clipStart > 500L || clipEnd < clipTotal - 500L
                            val path = withContext(Dispatchers.IO) {
                                if (trimmed) {
                                    val d = java.io.File(ctx.filesDir, "clips"); d.mkdirs()
                                    val o = java.io.File(d, System.currentTimeMillis().toString() + "_cut.mp4").absolutePath
                                    if (trimVideo(ctx, cu, clipStart, clipEnd, o)) o
                                    else if (clipTotal <= CLIP_MAX_MS) copyIn(ctx, cu, "clips", extOf(clipName, "mp4")) else ""
                                } else copyIn(ctx, cu, "clips", extOf(clipName, "mp4"))
                            }
                            if (path.isEmpty()) {
                                busy = false
                                c.toast("Não consegui preparar esse vídeo.")
                            } else {
                                val txt = if (clipCaption.isBlank()) clipTitle.trim() else clipTitle.trim() + "\n" + clipCaption.trim()
                                c.app.publishPost("Clipe", txt, null, path)
                                c.toast("Clipe publicado no Mix!")
                                c.nav.goTab(Tab.Mix)
                            }
                        }
                    }
                }
            }
        }
    }
}
