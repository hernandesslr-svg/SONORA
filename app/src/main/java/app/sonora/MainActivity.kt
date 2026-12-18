package app.sonora

import android.graphics.Color as AColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private var player: Player? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT)
        )
        val app = AppState(applicationContext)
        val p = Player(app)
        player = p
        PlaybackService.player = p
        PlaybackService.app = app
        try {
            val req = androidx.work.PeriodicWorkRequest.Builder(NotifyWorker::class.java, 15, java.util.concurrent.TimeUnit.MINUTES)
                .setConstraints(androidx.work.Constraints.Builder().setRequiredNetworkType(androidx.work.NetworkType.CONNECTED).build())
                .build()
            androidx.work.WorkManager.getInstance(applicationContext).enqueueUniquePeriodicWork("avisos", androidx.work.ExistingPeriodicWorkPolicy.KEEP, req)
        } catch (_: Exception) { }
        setContent { SonoraApp(app, p) }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            PlaybackService.player = null
            PlaybackService.app = null
            stopService(android.content.Intent(this, PlaybackService::class.java))
            player?.release()
        }
    }
}

@Composable
fun SonoraApp(app: AppState, player: Player) {
    val context = LocalContext.current
    val nav = remember { Nav() }
    val host = remember { Host() }
    val c = remember { Ctx(context, app, player, nav, host) }

    // Deixa uma música pronta no mini player (sem tocar).
    LaunchedEffect(Unit) {
        val first = app.lastTrack.ifEmpty { app.recents.firstOrNull() ?: "" }
        if (first.isNotEmpty() && app.resumeLast) player.preload(first)
    }
    // Conta antiga (sem sessão no servidor): pede a senha uma vez para sincronizar.
    LaunchedEffect(app.email, app.token) {
        kotlinx.coroutines.delay(2000)
        if (app.needsServerLogin() && host.sheet == null) c.sheet("syncpass")
    }
    // Servidor: manda o que falta e busca o que os outros publicaram (a cada minuto).
    LaunchedEffect(app.email) {
        while (app.loggedIn) {
            app.autoServerLogin()
            app.pushPending()
            app.pullFeed()
            Remote.io.execute { Notifier.check(context) }
            kotlinx.coroutines.delay(if (app.dataSaver) 300_000L else 60_000L)
        }
    }
    // Pede as autorizações do app logo na primeira vez que a pessoa entra.
    val permLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { }
    LaunchedEffect(app.loggedIn) {
        if (app.loggedIn) {
            val sdk = android.os.Build.VERSION.SDK_INT
            val want = ArrayList<String>()
            if (sdk >= 33) {
                want.add(android.Manifest.permission.POST_NOTIFICATIONS)
                want.add(android.Manifest.permission.READ_MEDIA_AUDIO)
                want.add(android.Manifest.permission.READ_MEDIA_IMAGES)
            } else {
                want.add(android.Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            if (sdk >= 31) want.add(android.Manifest.permission.BLUETOOTH_CONNECT)
            val missing = want.filter { context.checkSelfPermission(it) != android.content.pm.PackageManager.PERMISSION_GRANTED }
            if (missing.isNotEmpty()) permLauncher.launch(missing.toTypedArray())
        }
    }
    // Enquanto toca, mantém o serviço de reprodução ligado (música continua com a tela apagada).
    LaunchedEffect(Unit) {
        var svcOn = false
        androidx.compose.runtime.snapshotFlow { player.playing to player.current }.collect { (playing, t) ->
            val svc = android.content.Intent(context, PlaybackService::class.java)
            if (t != null && (playing || svcOn)) {
                svcOn = true
                svc.putExtra("title", t.title)
                svc.putExtra("artist", Catalog.artist(t.artistId)?.name ?: "")
                try {
                    if (playing) context.startForegroundService(svc) else context.startService(svc)
                } catch (e: Exception) { }
            } else {
                svcOn = false
                context.stopService(svc)
            }
        }
    }
    // Relógio do player: avança a barra, troca de música e conta o anúncio.
    LaunchedEffect(Unit) {
        while (true) {
            delay(250)
            player.tick(0.25f)
        }
    }
    LaunchedEffect(host.toast) {
        if (host.toast != null) {
            delay(2200)
            host.toast = null
        }
    }

    // Voltar: fecha a folha aberta; depois a tela de cima; depois volta para o Início.
    BackHandler(enabled = host.sheet != null || nav.stack.isNotEmpty() || nav.tab != Tab.Home) {
        if (host.sheet != null) host.sheet = null else nav.back()
    }

    val top = nav.stack.lastOrNull()
    Box(modifier = Modifier.fillMaxSize().background(S.BG)) {
        if (!app.loggedIn) {
            AuthScreen(c)
        } else if (top?.kind == "player") {
            PlayerScreen(c)
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    if (top != null) {
                        when (top.kind) {
                            "profile" -> ProfileScreen(c)
                            "publish" -> PublishScreen(c, top.arg)
                            "playlist" -> PlaylistScreen(c, top.arg)
                            "album" -> AlbumScreen(c, top.arg)
                            "artist" -> ArtistScreen(c, top.arg)
                            "genre" -> GenreScreen(c, top.arg)
                            "mood" -> MoodScreen(c, top.arg)
                            "albumedit" -> EditAlbumScreen(c, top.arg)
                            "list" -> ListScreen(c, top.arg)
                            "notifs" -> NotifsScreen(c)
                            "settings" -> SettingsScreen(c)
                            "setacc", "setpriv", "setplay", "setdata", "setapp", "setnot" -> SettingsSub(c, top.kind)
                            "queue" -> QueueScreen(c)
                            else -> HomeScreen(c)
                        }
                    } else {
                        when (nav.tab) {
                            Tab.Home -> HomeScreen(c)
                            Tab.Mix -> MixScreen(c)
                            Tab.Search -> SearchScreen(c)
                            Tab.Library -> LibraryScreen(c)
                            Tab.Premium -> PremiumScreen(c)
                        }
                    }
                }
                if (top?.kind != "publish") MiniPlayer(c)
                BottomBar(active = nav.tab, onTab = { nav.goTab(it) }, onCreate = if (app.isArtist) ({ c.sheet("create") }) else null)
            }
        }
        SheetHost(c)
        host.full?.invoke()
        val msg = host.toast
        if (msg != null) {
            Box(
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 150.dp, start = 24.dp, end = 24.dp)
                    .clip(RoundedCornerShape(24.dp)).background(Color(0xEE2A2730)).padding(horizontal = 18.dp, vertical = 12.dp)
            ) { T(msg, 15f, true, S.TX, center = true) }
        }
    }
}
