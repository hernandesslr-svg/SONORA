package app.sonora

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

const val CLIP_MAX_MS = 330_000L
const val CLIP_MIN_MS = 60_000L

// ---------- Fluxos (galeria -> editor), mostrados em tela cheia por cima de tudo ----------

private class ImageFlow(val c: Ctx, val title: String, val circle: Boolean, val tt: String, val ts: String, val td: Int, val onDone: (String) -> Unit) {
    fun gallery() {
        c.host.full = { GalleryPicker(false, title, { c.host.full = null }, { u -> editor(u) }) }
    }
    fun editor(uri: Uri) {
        c.host.full = {
            PhotoEditor(uri, circle, tt, ts, td, { c.host.full = null }, { gallery() }, { p -> c.host.full = null; onDone(p) })
        }
    }
}

// Toque no lápis da capa: se já há foto escolhida, abre direto o editor dela (não a galeria).
fun editImageFlow(c: Ctx, title: String, circle: Boolean, path: String, trackTitle: String = "", trackSub: String = "", trackDur: Int = 0, onDone: (String) -> Unit) {
    val flow = ImageFlow(c, title, circle, trackTitle, trackSub, trackDur, onDone)
    val f = File(path)
    if (path.isNotEmpty() && f.exists()) flow.editor(Uri.fromFile(f)) else flow.gallery()
}

fun startImageFlow(c: Ctx, title: String, circle: Boolean, trackTitle: String = "", trackSub: String = "", trackDur: Int = 0, onDone: (String) -> Unit) {
    ImageFlow(c, title, circle, trackTitle, trackSub, trackDur, onDone).gallery()
}

private class ClipFlow(val c: Ctx, val onDone: (Uri, Long, Long, Long) -> Unit) {
    fun gallery() {
        c.host.full = { GalleryPicker(true, "Escolher vídeo", { c.host.full = null }, { u -> editor(u) }) }
    }
    fun editor(uri: Uri) {
        c.host.full = {
            ClipEditor(uri, { c.host.full = null }, { s, e, t -> c.host.full = null; onDone(uri, s, e, t) })
        }
    }
}

fun startClipFlow(c: Ctx, onDone: (Uri, Long, Long, Long) -> Unit) { ClipFlow(c, onDone).gallery() }
fun startClipEdit(c: Ctx, uri: Uri, onDone: (Uri, Long, Long, Long) -> Unit) { ClipFlow(c, onDone).editor(uri) }

// ---------- Galeria ----------

private class GItem(val uri: Uri, val durMs: Long)

private fun queryMedia(ctx: Context, video: Boolean): List<GItem> {
    val base = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    val cols = if (video) arrayOf(MediaStore.MediaColumns._ID, MediaStore.Video.Media.DURATION) else arrayOf(MediaStore.MediaColumns._ID)
    val out = ArrayList<GItem>()
    try {
        ctx.contentResolver.query(base, cols, null, null, MediaStore.MediaColumns.DATE_ADDED + " DESC")?.use { cur ->
            val idI = cur.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val dI = if (video) cur.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION) else -1
            while (cur.moveToNext() && out.size < 900) {
                out.add(GItem(ContentUris.withAppendedId(base, cur.getLong(idI)), if (dI >= 0) cur.getLong(dI) else 0L))
            }
        }
    } catch (_: Exception) { }
    return out
}

@Suppress("DEPRECATION")
private fun thumbOf(ctx: Context, uri: Uri, video: Boolean): ImageBitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= 29) {
            ctx.contentResolver.loadThumbnail(uri, android.util.Size(320, 320), null).asImageBitmap()
        } else {
            val id = ContentUris.parseId(uri)
            val b = if (video) MediaStore.Video.Thumbnails.getThumbnail(ctx.contentResolver, id, MediaStore.Video.Thumbnails.MINI_KIND, null)
            else MediaStore.Images.Thumbnails.getThumbnail(ctx.contentResolver, id, MediaStore.Images.Thumbnails.MINI_KIND, null)
            b?.asImageBitmap()
        }
    } catch (_: Exception) { null }
}

@Composable
fun GalleryPicker(video: Boolean, title: String, onClose: () -> Unit, onNext: (Uri) -> Unit) {
    val ctx = LocalContext.current
    BackHandler { onClose() }
    val perm = if (Build.VERSION.SDK_INT >= 33) {
        if (video) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_MEDIA_IMAGES
    } else Manifest.permission.READ_EXTERNAL_STORAGE
    val perms = if (Build.VERSION.SDK_INT >= 34) arrayOf(perm, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) else arrayOf(perm)
    fun hasAccess(): Boolean = ctx.checkSelfPermission(perm) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
        (Build.VERSION.SDK_INT >= 34 && ctx.checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == android.content.pm.PackageManager.PERMISSION_GRANTED)
    var granted by remember { mutableStateOf(hasAccess()) }
    var denied by remember { mutableStateOf(false) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
        granted = hasAccess()
        if (!granted) denied = true
    }
    LaunchedEffect(Unit) { if (!granted) permLauncher.launch(perms) }
    // Voltou das configurações: confere de novo.
    DisposableEffect(Unit) {
        var x: Context = ctx
        while (x is android.content.ContextWrapper && x !is androidx.activity.ComponentActivity) x = x.baseContext
        val lc = (x as? androidx.activity.ComponentActivity)?.lifecycle
        val obs = androidx.lifecycle.LifecycleEventObserver { _, ev ->
            if (ev == androidx.lifecycle.Lifecycle.Event.ON_RESUME) granted = hasAccess()
        }
        lc?.addObserver(obs)
        onDispose { lc?.removeObserver(obs) }
    }
    var items by remember { mutableStateOf<List<GItem>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(granted) {
        if (granted) {
            items = withContext(Dispatchers.IO) { queryMedia(ctx, video) }
            loaded = true
        }
    }
    var sel by remember { mutableStateOf<Uri?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(S.BG).statusBarsPadding()) {
        Row(modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(44.dp).clip(CircleShape).clickable { onClose() }, contentAlignment = Alignment.Center) { Ic(Ico.Close, 22.dp, S.TX) }
            T(title, 18f, true, S.TX, Modifier.weight(1f).padding(start = 4.dp))
            val on = sel != null
            Box(
                modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable(enabled = on) { sel?.let { onNext(it) } }.padding(horizontal = 14.dp, vertical = 10.dp)
            ) { T("Avançar", 16f, true, if (on) Color(0xFFFF9A2E) else S.MU) }
        }
        if (!granted && denied) {
            Column(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                T("Para escolher da galeria, o SONORA precisa de acesso às suas fotos e vídeos.", 15f, false, S.MU)
                Spacer(Modifier.height(16.dp))
                PinkButton("Abrir configurações", modifier = Modifier.fillMaxWidth()) {
                    ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)))
                }
            }
        }
        if (loaded && items.isEmpty()) {
            T(if (video) "Nenhum vídeo encontrado." else "Nenhuma foto encontrada.", 15f, false, S.MU, Modifier.padding(24.dp))
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding(),
            contentPadding = PaddingValues(1.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(items, key = { it.uri.toString() }) { g ->
                val thumb by produceState<ImageBitmap?>(null, g.uri) { value = withContext(Dispatchers.IO) { thumbOf(ctx, g.uri, video) } }
                val on = sel == g.uri
                Box(
                    modifier = Modifier.aspectRatio(1f).background(Color(0xFF1E1B24)).clickable { sel = if (on) null else g.uri }
                ) {
                    val tb = thumb
                    if (tb != null) Image(bitmap = tb, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    if (video && g.durMs > 0) {
                        Box(modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x99000000)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                            T(mmss((g.durMs / 1000).toInt()), 12f, true, Color.White)
                        }
                    }
                    if (on) {
                        Box(modifier = Modifier.fillMaxSize().border(3.dp, Color(0xFFFF9A2E)))
                        Box(
                            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp).clip(CircleShape).background(PinkBrush),
                            contentAlignment = Alignment.Center
                        ) { Ic(Ico.Check, 16.dp, Color.White) }
                    }
                }
            }
        }
    }
}

// ---------- Editor de foto (capa e perfil) ----------

private fun decodeUri(ctx: Context, uri: Uri, max: Int): Bitmap? {
    return try {
        val o = BitmapFactory.Options()
        o.inJustDecodeBounds = true
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
        var s = 1
        while (o.outWidth / (s * 2) >= max && o.outHeight / (s * 2) >= max) s *= 2
        val o2 = BitmapFactory.Options()
        o2.inSampleSize = s
        val b = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o2) } ?: return null
        var deg = 0
        try {
            ctx.contentResolver.openInputStream(uri)?.use { ins ->
                val ex = android.media.ExifInterface(ins)
                deg = when (ex.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) {
                    android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            }
        } catch (_: Exception) { }
        if (deg == 0) b else {
            val m = android.graphics.Matrix()
            m.postRotate(deg.toFloat())
            Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
        }
    } catch (_: Exception) { null }
}

@Composable
fun PhotoEditor(uri: Uri, circle: Boolean, tt: String, ts: String, td: Int, onCancel: () -> Unit, onChange: () -> Unit, onSave: (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    BackHandler { onCancel() }
    val bmp by produceState<Bitmap?>(null, uri) { value = withContext(Dispatchers.IO) { decodeUri(ctx, uri, 2048) } }
    var zoom by remember { mutableStateOf(1f) }
    var ox by remember { mutableStateOf(0f) }
    var oy by remember { mutableStateOf(0f) }
    var saving by remember { mutableStateOf(false) }
    val dens = LocalDensity.current

    fun doSave(b: Bitmap, base: Float, fW: Float, fH: Float) {
        if (saving) return
        saving = true
        val z = zoom
        val x = ox
        val y = oy
        scope.launch {
            val path = withContext(Dispatchers.IO) {
                try {
                    val outW = if (circle) 800 else 1080
                    val outH = if (circle) 800 else (1080f * fH / fW).toInt().coerceIn(1080, 2400)
                    val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                    val f = outW / fW
                    val m = android.graphics.Matrix()
                    m.postTranslate(-b.width / 2f, -b.height / 2f)
                    m.postScale(base * z * f, base * z * f)
                    m.postTranslate(outW / 2f + x * f, outH / 2f + y * f)
                    android.graphics.Canvas(out).drawBitmap(b, m, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
                    val d = File(ctx.filesDir, if (circle) "photos" else "covers")
                    d.mkdirs()
                    val fl = File(d, System.currentTimeMillis().toString() + "_" + (0..9999).random() + ".jpg")
                    fl.outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                    fl.absolutePath
                } catch (_: Exception) { "" }
            }
            saving = false
            if (path.isNotEmpty()) onSave(path)
        }
    }

    @Composable
    fun Frame(b: Bitmap, fW: Float, fH: Float, base: Float, modifier: Modifier) {
        val img = remember(b) { b.asImageBitmap() }
        Canvas(
            modifier = modifier.pointerInput(b, fW, fH) {
                detectTransformGestures { _, pan, z, _ ->
                    zoom = (zoom * z).coerceIn(1f, 5f)
                    ox += pan.x
                    oy += pan.y
                    val mx = maxOf(0f, (b.width * base * zoom - fW) / 2f)
                    val my = maxOf(0f, (b.height * base * zoom - fH) / 2f)
                    ox = ox.coerceIn(-mx, mx)
                    oy = oy.coerceIn(-my, my)
                }
            }
        ) {
            val dw = b.width * base * zoom
            val dh = b.height * base * zoom
            drawImage(
                img,
                dstOffset = IntOffset((size.width / 2f + ox - dw / 2f).toInt(), (size.height / 2f + oy - dh / 2f).toInt()),
                dstSize = IntSize(dw.toInt(), dh.toInt()),
                filterQuality = FilterQuality.Medium
            )
        }
    }

    if (circle) {
        // Foto do perfil: moldura redonda, com Cancelar e Trocar foto embaixo.
        val frame = 260.dp
        val fpx = with(dens) { frame.toPx() }
        val b = bmp
        Column(modifier = Modifier.fillMaxSize().background(S.BG).statusBarsPadding()) {
            Row(modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(44.dp).clip(CircleShape).clickable { onCancel() }, contentAlignment = Alignment.Center) { Ic(Ico.Back, 22.dp, S.TX) }
                T("Foto do perfil", 18f, true, S.TX, Modifier.weight(1f).padding(start = 4.dp))
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable(enabled = b != null && !saving) {
                        if (b != null) doSave(b, maxOf(fpx / b.width, fpx / b.height), fpx, fpx)
                    }.padding(horizontal = 14.dp, vertical = 10.dp)
                ) { T(if (saving) "Salvando…" else "Salvar", 16f, true, Color(0xFFFF9A2E)) }
            }
            Box(modifier = Modifier.fillMaxWidth().padding(top = 34.dp), contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.size(frame).clip(CircleShape).border(2.dp, Color.White, CircleShape).background(Color(0xFF17151C))) {
                    if (b != null) Frame(b, fpx, fpx, maxOf(fpx / b.width, fpx / b.height), Modifier.fillMaxSize())
                }
            }
            T("Arraste para centralizar", 13f, false, S.MU, Modifier.fillMaxWidth().padding(top = 16.dp), center = true)
            Row(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 34.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("Cancelar", modifier = Modifier.weight(1f)) { onCancel() }
                GhostButton("Trocar foto", modifier = Modifier.weight(1f)) { onChange() }
            }
        }
    } else {
        // Capa da música: a foto ocupa a tela toda, na proporção do player, com o player por cima.
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()
            val b = bmp
            if (b != null) {
                val base = maxOf(w / b.width, h / b.height)
                Frame(b, w, h, base, Modifier.fillMaxSize())
                // Degradê e player de mentira, só para ver como a capa vai ficar.
                Box(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(380.dp).background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0x000A090E), Color(0xDB0A090E)))))
                Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(start = 22.dp, end = 22.dp, bottom = 34.dp)) {
                    T(if (tt.isBlank()) "Sua música" else tt, 26f, true, Color.White, maxLines = 1)
                    T(ts, 16f, false, Color(0xD9FFFFFF), maxLines = 1)
                    Box(modifier = Modifier.padding(top = 16.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x47FFFFFF))) {
                        Box(modifier = Modifier.fillMaxWidth(0.42f).height(3.dp).background(Color.White))
                    }
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        val total = if (td > 0) td else 188
                        T(mmss((total * 0.42f).toInt()), 12f, false, Color(0xD9FFFFFF))
                        T(mmss(total), 12f, false, Color(0xD9FFFFFF))
                    }
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Ic(Ico.Heart, 28.dp, Color.White)
                        Ic(Ico.Prev, 32.dp, Color.White)
                        Box(modifier = Modifier.size(64.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) { Ic(Ico.Pause, 32.dp, Color(0xFF111111)) }
                        Ic(Ico.Next, 32.dp, Color.White)
                        Ic(Ico.Shuffle, 28.dp, Color.White)
                    }
                }
                // Faixa de cima com Cancelar e Salvar.
                val topPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                Box(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(topPad + 52.dp).background(Color(0x8C000000)))
                Row(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().height(52.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable { onCancel() }.padding(horizontal = 14.dp, vertical = 10.dp)) { T("Cancelar", 16f, true, Color.White) }
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable(enabled = !saving) { doSave(b, base, w, h) }.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) { T(if (saving) "Salvando…" else "Salvar", 16f, true, Color(0xFFFF9A2E)) }
                }
                Box(modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 64.dp)) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0x8C000000)).padding(horizontal = 14.dp, vertical = 8.dp)) {
                        T("Arraste para centralizar. Dois dedos para zoom.", 13f, false, Color.White)
                    }
                }
                Box(modifier = Modifier.align(Alignment.Center)) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0x8C000000)).clickable { onChange() }.padding(horizontal = 18.dp, vertical = 10.dp)) {
                        T("Trocar foto", 14f, true, Color.White)
                    }
                }
            } else {
                T("Abrindo…", 15f, false, S.MU, Modifier.align(Alignment.Center))
            }
        }
    }
}

// ---------- Editor de vídeo (aparar até 5:30) ----------

private fun videoDurationMs(ctx: Context, uri: Uri): Long {
    return try {
        val r = MediaMetadataRetriever()
        r.setDataSource(ctx, uri)
        val d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        r.release()
        d
    } catch (_: Exception) { 0L }
}

private fun videoFrames(ctx: Context, uri: Uri, total: Long, n: Int): List<ImageBitmap> {
    val out = ArrayList<ImageBitmap>()
    try {
        val r = MediaMetadataRetriever()
        r.setDataSource(ctx, uri)
        for (i in 0 until n) {
            val us = (total * 1000L * (2 * i + 1) / (2 * n))
            val f = r.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            if (f != null) {
                val sc = 160f / f.height
                out.add(Bitmap.createScaledBitmap(f, maxOf(1, (f.width * sc).toInt()), 160, true).asImageBitmap())
            }
        }
        r.release()
    } catch (_: Exception) { }
    return out
}

private fun frameAt(ctx: Context, uri: Uri, ms: Long): ImageBitmap? {
    return try {
        val r = MediaMetadataRetriever()
        r.setDataSource(ctx, uri)
        val f = r.getFrameAtTime(ms * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        r.release()
        f?.asImageBitmap()
    } catch (_: Exception) { null }
}

class ClipInfo(val poster: ImageBitmap?, val ratio: Float, val x0: Float, val y0: Float, val x1: Float, val y1: Float)

fun clipInfo(ctx: android.content.Context, uri: Uri): ClipInfo {
    val full = ClipInfo(null, videoRatio(ctx, uri), 0f, 0f, 1f, 1f)
    return try {
        val r = android.media.MediaMetadataRetriever()
        r.setDataSource(ctx, uri)
        val dur = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        var first: android.graphics.Bitmap? = null
        var x0 = 1f; var y0 = 1f; var x1 = 0f; var y1 = 0f
        for (k in listOf(0.0f, 0.2f, 0.4f, 0.6f, 0.8f)) {
            val f = r.getFrameAtTime((dur * 1000L * k).toLong(), android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: continue
            if (first == null) first = f
            val w = 80
            val h = (80f * f.height / f.width).toInt().coerceAtLeast(1)
            val sm = android.graphics.Bitmap.createScaledBitmap(f, w, h, true)
            val px = IntArray(w * h)
            sm.getPixels(px, 0, w, 0, 0, w, h)
            var rx0 = w; var rx1 = -1; var ry0 = h; var ry1 = -1
            for (y in 0 until h) for (x in 0 until w) {
                val p = px[y * w + x]
                val l = maxOf((p shr 16) and 255, (p shr 8) and 255, p and 255)
                if (l > 40) {
                    if (x < rx0) rx0 = x
                    if (x > rx1) rx1 = x
                    if (y < ry0) ry0 = y
                    if (y > ry1) ry1 = y
                }
            }
            if (rx1 >= 0) {
                x0 = minOf(x0, rx0 / w.toFloat()); x1 = maxOf(x1, (rx1 + 1) / w.toFloat())
                y0 = minOf(y0, ry0 / h.toFloat()); y1 = maxOf(y1, (ry1 + 1) / h.toFloat())
            }
        }
        r.release()
        val fb = first ?: return full
        val vr = fb.width.toFloat() / fb.height
        if (x1 <= x0 || y1 <= y0 || (x1 - x0) * (y1 - y0) < 0.2f) { x0 = 0f; y0 = 0f; x1 = 1f; y1 = 1f }
        if (x0 < 0.02f) x0 = 0f
        if (y0 < 0.02f) y0 = 0f
        if (x1 > 0.98f) x1 = 1f
        if (y1 > 0.98f) y1 = 1f
        ClipInfo(fb.asImageBitmap(), vr, x0, y0, x1, y1)
    } catch (_: Exception) { full }
}


// Proporção padrão dos clipes, igual à do YouTube (16:9), no Mix e nas telas de edição.
const val CLIP_RATIO = 16f / 9f

// Mostra só a parte com imagem do vídeo (sem faixas pretas gravadas no arquivo), preenchendo o quadro sem esticar.
@Composable
fun CropBox(inf: ClipInfo, modifier: Modifier, overlay: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    BoxWithConstraints(modifier = modifier) {
        val ratio = maxWidth / maxHeight
        val cr = (inf.x1 - inf.x0) * inf.ratio / (inf.y1 - inf.y0)
        val cw = if (cr >= ratio) maxHeight * cr else maxWidth
        val ch = if (cr >= ratio) maxHeight else maxWidth / cr
        val iw = cw / (inf.x1 - inf.x0)
        val ih = ch / (inf.y1 - inf.y0)
        Box(
            modifier = Modifier.androidx_wrap().size(iw, ih)
                .offset(-(iw * inf.x0) - (cw - maxWidth) / 2f, -(ih * inf.y0) - (ch - maxHeight) / 2f),
            content = content
        )
        overlay()
    }
}

private fun Modifier.androidx_wrap(): Modifier = this.wrapContentSize(Alignment.TopStart, unbounded = true)

// Controle de um vídeo desenhado numa TextureView (aceita corte, escala e cantos redondos).
class VideoCtl(private val ctx: Context, private val uri: Uri) {
    private var mp: android.media.MediaPlayer? = null
    private var prepared = false
    private var surface: android.view.Surface? = null
    private var want = false
    private var startAt = 0
    var muted = true
    var loop = false
    var onComplete: () -> Unit = {}

    fun attach(st: android.graphics.SurfaceTexture) {
        release()
        val m = android.media.MediaPlayer()
        mp = m
        try {
            val sf = android.view.Surface(st)
            surface = sf
            m.setDataSource(ctx, uri)
            m.setSurface(sf)
            m.isLooping = loop
            m.setOnPreparedListener {
                prepared = true
                val v = if (muted) 0f else 1f
                m.setVolume(v, v)
                if (startAt > 0) m.seekTo(startAt.toLong(), android.media.MediaPlayer.SEEK_CLOSEST)
                if (want) m.start()
            }
            m.setOnCompletionListener { onComplete() }
            m.setOnErrorListener { _, _, _ -> true }
            m.prepareAsync()
        } catch (_: Exception) { }
    }

    fun release() {
        try { mp?.release() } catch (_: Exception) { }
        try { surface?.release() } catch (_: Exception) { }
        mp = null
        surface = null
        prepared = false
    }

    fun play() {
        want = true
        if (prepared) try { mp?.start() } catch (_: Exception) { }
    }

    fun pause() {
        want = false
        if (prepared) try { mp?.pause() } catch (_: Exception) { }
    }

    fun seek(ms: Int) {
        startAt = ms
        if (prepared) try { mp?.seekTo(ms.toLong(), android.media.MediaPlayer.SEEK_CLOSEST) } catch (_: Exception) { }
    }

    fun applyMuted(b: Boolean) {
        muted = b
        if (prepared) try { val v = if (b) 0f else 1f; mp?.setVolume(v, v) } catch (_: Exception) { }
    }

    fun dur(): Int = if (prepared) try { mp?.duration ?: 0 } catch (_: Exception) { 0 } else 0
    fun pos(): Int = if (prepared) try { mp?.currentPosition ?: 0 } catch (_: Exception) { 0 } else 0
}

@Composable
fun VideoSurface(ctl: VideoCtl, modifier: Modifier = Modifier) {
    AndroidView(
        factory = { x ->
            android.view.TextureView(x).apply {
                surfaceTextureListener = object : android.view.TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(st: android.graphics.SurfaceTexture, w: Int, h: Int) { ctl.attach(st) }
                    override fun onSurfaceTextureSizeChanged(st: android.graphics.SurfaceTexture, w: Int, h: Int) { }
                    override fun onSurfaceTextureDestroyed(st: android.graphics.SurfaceTexture): Boolean { ctl.release(); return true }
                    override fun onSurfaceTextureUpdated(st: android.graphics.SurfaceTexture) { }
                }
            }
        },
        modifier = modifier
    )
}

// Proporção (largura / altura) do vídeo como aparece na tela, já com a rotação.
fun videoRatio(ctx: Context, uri: Uri): Float {
    return try {
        val r = MediaMetadataRetriever()
        r.setDataSource(ctx, uri)
        var w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toFloatOrNull() ?: 0f
        var h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toFloatOrNull() ?: 0f
        val rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        r.release()
        if (rot == 90 || rot == 270) { val t = w; w = h; h = t }
        if (w > 0f && h > 0f) w / h else 1.78f
    } catch (_: Exception) { 1.78f }
}

// Toca o trecho escolhido do vídeo, na proporção 16:9 do Mix. Toque no vídeo ou no botão para pausar e continuar.
@Composable
fun ClipPlayer(uri: Uri, startMs: Long, endMs: Long, modifier: Modifier = Modifier, thumb: ImageBitmap? = null, seekKey: Int = 0, seekMs: Long = 0L, onPos: (Long) -> Unit = {}) {
    val ctx = LocalContext.current
    val ctl = remember(uri) { VideoCtl(ctx, uri).also { it.muted = false } }
    var started by remember(uri) { mutableStateOf(false) }
    var playing by remember(uri) { mutableStateOf(false) }
    val info by produceState<ClipInfo?>(null, uri) { value = withContext(Dispatchers.IO) { clipInfo(ctx, uri) } }
    val s = rememberUpdatedState(startMs)
    val e = rememberUpdatedState(endMs)
    val cb = rememberUpdatedState(onPos)
    androidx.compose.runtime.DisposableEffect(uri) { onDispose { ctl.release() } }
    // Chegou no fim do trecho: volta para o começo e toca de novo, sozinho.
    ctl.onComplete = { ctl.seek(s.value.toInt()); if (playing) ctl.play() }
    LaunchedEffect(playing) {
        if (playing) ctl.play() else ctl.pause()
        while (playing) {
            delay(80)
            val p = ctl.pos().toLong()
            cb.value(p)
            if (p >= e.value - 60) {
                ctl.seek(s.value.toInt())
                cb.value(s.value)
            }
        }
    }
    // Pedido de quem está arrastando a linha de reprodução.
    LaunchedEffect(seekKey) {
        if (seekKey > 0) {
            started = true
            ctl.seek(seekMs.toInt())
            cb.value(seekMs)
        }
    }
    LaunchedEffect(startMs) {
        if (started && !playing) {
            ctl.seek(startMs.toInt())
            cb.value(startMs)
        } else if (!started) ctl.seek(startMs.toInt())
    }
    val inf = info
    val frame = modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xFF17151C))
    if (inf == null) {
        Box(modifier = frame)
        return
    }
    val overlay: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit = {
        Box(
            modifier = Modifier.fillMaxSize().clickable {
                if (!started) {
                    started = true
                    playing = true
                } else if (playing) {
                    playing = false
                } else {
                    if (ctl.pos() >= e.value - 100) ctl.seek(s.value.toInt())
                    playing = true
                }
            }
        )
        if (!playing) PlayBadge(56.dp, Modifier.align(Alignment.Center))
        else PlayBadge(40.dp, Modifier.align(Alignment.BottomStart).padding(10.dp), pause = true)
    }
    CropBox(inf, frame, overlay) {
        val t = thumb ?: inf.poster
        if (t != null) Image(bitmap = t, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
        if (started) VideoSurface(ctl, Modifier.fillMaxSize())
    }
}

@Composable
fun ClipEditor(uri: Uri, onCancel: () -> Unit, onSave: (Long, Long, Long) -> Unit) {
    val ctx = LocalContext.current
    BackHandler { onCancel() }
    val total by produceState(0L, uri) { value = withContext(Dispatchers.IO) { videoDurationMs(ctx, uri) } }
    val frames by produceState<List<ImageBitmap>>(emptyList(), total) {
        if (total > 0) value = withContext(Dispatchers.IO) { videoFrames(ctx, uri, total, 10) }
    }
    val maxF = if (total > 0) minOf(1f, CLIP_MAX_MS.toFloat() / total) else 1f
    val minF = if (total > 0) minOf(maxF, CLIP_MIN_MS.toFloat() / total) else 0f
    var a by remember { mutableStateOf(0f) }
    var b by remember { mutableStateOf(-1f) }
    if (b < 0f && total > 0) b = maxF
    var pos by remember { mutableStateOf(-1L) }
    var seekKey by remember { mutableStateOf(0) }
    var seekMs by remember { mutableStateOf(0L) }

    Column(modifier = Modifier.fillMaxSize().background(S.BG).statusBarsPadding()) {
        Row(modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(44.dp).clip(CircleShape).clickable { onCancel() }, contentAlignment = Alignment.Center) { Ic(Ico.Back, 22.dp, S.TX) }
            T("Editar vídeo", 18f, true, S.TX, Modifier.weight(1f).padding(start = 4.dp))
            Box(
                modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable(enabled = total > 0) {
                    onSave((a * total).toLong(), (b * total).toLong(), total)
                }.padding(horizontal = 14.dp, vertical = 10.dp)
            ) { T("Salvar", 16f, true, Color(0xFFFF9A2E)) }
        }
        val idx0 = if (frames.isNotEmpty()) (a * frames.size).toInt().coerceIn(0, frames.size - 1) else -1
        ClipPlayer(
            uri, (a * total).toLong(), (b * total).toLong(),
            Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp).fillMaxWidth().aspectRatio(CLIP_RATIO),
            thumb = if (idx0 >= 0) frames[idx0] else null,
            seekKey = seekKey, seekMs = seekMs,
            onPos = { pos = it }
        )
        T("APARAR", 12f, true, S.MU, Modifier.padding(start = 18.dp, top = 20.dp, bottom = 8.dp))
        BoxWithConstraints(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(86.dp)) {
            val wpx = constraints.maxWidth.toFloat()
            val dens = LocalDensity.current
            val edge = with(dens) { 28.dp.toPx() }
            val topPx = with(dens) { 22.dp.toPx() }
            val holder = remember { floatArrayOf(0f, 0f) } // 0: modo (1 esq, 2 dir, 3 meio, 4 linha), 1: posição x
            fun scrub(x: Float) {
                val f = (x / wpx).coerceIn(a, b)
                val ms = (f * total).toLong()
                pos = ms
                seekMs = ms
                seekKey++
            }
            Row(modifier = Modifier.padding(top = 22.dp).fillMaxWidth().height(64.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF17151C))) {
                frames.forEach { f -> Image(bitmap = f, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize()) }
            }
            Canvas(
                modifier = Modifier.fillMaxSize().pointerInput(total, maxF, minF) {
                    detectDragGestures(
                        onDragStart = { p ->
                            val x = p.x
                            val xa = a * wpx
                            val xb = b * wpx
                            holder[0] = when {
                                p.y < topPx + 6f -> 4f
                                kotlin.math.abs(x - xa) <= edge && kotlin.math.abs(x - xa) <= kotlin.math.abs(x - xb) -> 1f
                                kotlin.math.abs(x - xb) <= edge -> 2f
                                x > xa && x < xb -> 3f
                                else -> 0f
                            }
                            holder[1] = x
                            if (holder[0] == 4f) scrub(x)
                        },
                        onDrag = { change, drag ->
                            change.consume()
                            val dx = drag.x / wpx
                            when (holder[0].toInt()) {
                                1 -> a = (a + dx).coerceIn(maxOf(0f, b - maxF), b - minF)
                                2 -> b = (b + dx).coerceIn(a + minF, minOf(1f, a + maxF))
                                3 -> {
                                    val wd = b - a
                                    val na = (a + dx).coerceIn(0f, 1f - wd)
                                    a = na
                                    b = na + wd
                                }
                                4 -> {
                                    holder[1] += drag.x
                                    scrub(holder[1])
                                }
                            }
                        }
                    )
                }
            ) {
                val sw = size.width
                val t = 22.dp.toPx()
                val sh = size.height - t
                val xa = a * sw
                val xb = b * sw
                drawRect(Color(0xAD000000), Offset(0f, t), Size(xa, sh))
                drawRect(Color(0xAD000000), Offset(xb, t), Size(sw - xb, sh))
                val wcol = Color.White
                val hw = 12.dp.toPx()
                drawRoundRect(wcol, Offset(xa, t - 4.dp.toPx()), Size(maxOf(hw * 2, xb - xa), sh + 8.dp.toPx()), CornerRadius(10.dp.toPx()), style = Stroke(3.dp.toPx()))
                drawRoundRect(wcol, Offset(xa, t - 4.dp.toPx()), Size(hw, sh + 8.dp.toPx()), CornerRadius(10.dp.toPx()))
                drawRoundRect(wcol, Offset(maxOf(xb - hw, xa + hw), t - 4.dp.toPx()), Size(hw, sh + 8.dp.toPx()), CornerRadius(10.dp.toPx()))
                if (total > 0) {
                    val cur = if (pos >= 0) pos else (a * total).toLong()
                    val px = (cur.toFloat() / total * sw).coerceIn(xa, xb)
                    drawLine(Color.Black, Offset(px, 10.dp.toPx()), Offset(px, t + sh + 8.dp.toPx()), strokeWidth = 5.dp.toPx())
                    drawLine(Color.White, Offset(px, 10.dp.toPx()), Offset(px, t + sh + 8.dp.toPx()), strokeWidth = 3.dp.toPx())
                    drawCircle(Color.Black, 10.dp.toPx(), Offset(px, 11.dp.toPx()))
                    drawCircle(Color.White, 8.dp.toPx(), Offset(px, 11.dp.toPx()))
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            T(mmss(((b - a) * total / 1000f).toInt().coerceAtLeast(0)), 16f, true, Color(0xFFFF9A2E))
            T(mmss((total / 1000).toInt()), 16f, true, S.MU)
        }
    }
}

// Corta o vídeo sem recodificar. Devolve false se o aparelho não conseguiu.
fun trimVideo(ctx: Context, uri: Uri, startMs: Long, endMs: Long, outPath: String): Boolean {
    var ex: MediaExtractor? = null
    var mux: MediaMuxer? = null
    var started = false
    return try {
        ex = MediaExtractor()
        ex.setDataSource(ctx, uri, null)
        mux = MediaMuxer(outPath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        try {
            val r = MediaMetadataRetriever()
            r.setDataSource(ctx, uri)
            val rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            r.release()
            mux.setOrientationHint(rot)
        } catch (_: Exception) { }
        val map = HashMap<Int, Int>()
        for (i in 0 until ex.trackCount) {
            val f = ex.getTrackFormat(i)
            val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                map[i] = mux.addTrack(f)
                ex.selectTrack(i)
            }
        }
        if (map.isEmpty()) return false
        ex.seekTo(startMs * 1000L, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        mux.start()
        started = true
        val buf = java.nio.ByteBuffer.allocate(2 * 1024 * 1024)
        val info = android.media.MediaCodec.BufferInfo()
        val base = maxOf(0L, ex.sampleTime)
        val endUs = endMs * 1000L
        while (true) {
            val size = ex.readSampleData(buf, 0)
            if (size < 0) break
            val t = ex.sampleTime
            if (t > endUs) break
            val tr = map[ex.sampleTrackIndex]
            if (tr != null) {
                info.set(0, size, maxOf(0L, t - base), ex.sampleFlags)
                mux.writeSampleData(tr, buf, info)
            }
            ex.advance()
        }
        true
    } catch (_: Exception) {
        false
    } finally {
        try { ex?.release() } catch (_: Exception) { }
        try { if (started) mux?.stop() } catch (_: Exception) { }
        try { mux?.release() } catch (_: Exception) { }
    }
}
