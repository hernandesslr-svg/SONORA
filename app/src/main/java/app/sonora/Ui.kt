package app.sonora

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Cores do app de música (tema escuro com rosa e roxo neon).
// Tamanho do texto escolhido em Configurações > Aparência.
object TextScale { val v = androidx.compose.runtime.mutableStateOf(1f) }

object S {
    val BG = Color(0xFF0B0A0E)
    val TX = Color(0xFFFFFFFF)
    val MU = Color(0xFFA29DAD)
    val CARD = Color(0xFF17151C)
    val LN = Color(0xFF25222B)
    val PINK = Color(0xFFFF8A1F) // cor de destaque (laranja): só botão principal, abas e itens ativos
    val MAG = Color(0xFFFF5A2B)
    val VIO = Color(0xFF6D4AFF)
    val RED = Color(0xFFFF2D3F) // só o coração curtido
    val GREEN = Color(0xFF34C759)
}

val PinkBrush: Brush = Brush.horizontalGradient(listOf(Color(0xFFFF9A2E), Color(0xFFFF5A2B)))

// ───────────── Ícones (grade 24x24, traço fino) ─────────────
private fun line(name: String, path: String, stroke: Float = 1.7f): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = stroke,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }.build()

private fun solid(name: String, path: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            fill = SolidColor(Color.Black),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }.build()

private const val P_HOME = "M12 3.2a1.6 1.6 0 0 1 1 .35l6.5 5.4a2 2 0 0 1 .7 1.55V19a1.5 1.5 0 0 1-1.5 1.5H15v-5.2a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v5.2H5.3A1.5 1.5 0 0 1 3.8 19v-8.5a2 2 0 0 1 .7-1.55l6.5-5.4A1.6 1.6 0 0 1 12 3.2z"
private const val P_HEART = "M12 20.5s-7.5-4.6-7.5-10.2A4.3 4.3 0 0 1 12 7.8a4.3 4.3 0 0 1 7.5 2.5c0 5.6-7.5 10.2-7.5 10.2z"
private const val P_SAVE = "M6.5 3.5h11a1 1 0 0 1 1 1V21L12 16.5 5.5 21V4.5a1 1 0 0 1 1-1z"
private const val P_CIRCLE = "M12 21a9 9 0 1 0 0-18a9 9 0 0 0 0 18z"

object Ico {
    val SearchB: ImageVector by lazy { line("search_b", "M18 10.5a7.5 7.5 0 1 1-15 0a7.5 7.5 0 1 1 15 0zM16.2 16.2L21 21", 3f) }
    val WaveB: ImageVector by lazy { line("wave_b", "M4 10v4M8 6.5v11M12 3v18M16 7v10M20 10v4", 3f) }
    val LibraryB: ImageVector by lazy { line("library_b", "M5 4v16M10 4v16M14.5 5.5l4.5 14", 3f) }
    val CrownF: ImageVector by lazy { solid("crown_f", "M3.5 9l4.3 3.8L12 5.5l4.2 7.3L20.5 9l-1.7 9.5H5.2zM6 21h12") }
    val Upload: ImageVector by lazy { line("upload", "M12 16V4M7 9l5-5 5 5M4 20h16", 1.9f) }
    val Home: ImageVector by lazy { line("home", P_HOME, 1.6f) }
    val HomeF: ImageVector by lazy { solid("home_f", P_HOME) }
    val Wave: ImageVector by lazy { line("wave", "M4 10v4M8 6.5v11M12 3v18M16 7v10M20 10v4", 2.2f) }
    val Search: ImageVector by lazy { line("search", "M18 10.5a7.5 7.5 0 1 1-15 0a7.5 7.5 0 1 1 15 0zM16.2 16.2L21 21", 1.8f) }
    val Compass: ImageVector by lazy { line("compass", "$P_CIRCLE M15.5 8.5l-2 5-5 2 2-5z", 1.6f) }
    val Library: ImageVector by lazy { line("library", "M5 4v16M10 4v16M14.5 5.5l4.5 14", 1.8f) }
    val Crown: ImageVector by lazy { line("crown", "M3.5 9l4.3 3.8L12 5.5l4.2 7.3L20.5 9l-1.7 9.5H5.2zM6 21h12", 1.6f) }
    val Bell: ImageVector by lazy { line("bell", "M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15zM10 20.5a2 2 0 0 0 4 0", 1.7f) }
    val Gear: ImageVector by lazy { line("gear", "M18.69 9.93 L21.03 10.26 L21.03 13.74 L18.69 14.07 L18.19 15.27 L19.62 17.16 L17.16 19.62 L15.27 18.19 L14.07 18.69 L13.74 21.03 L10.26 21.03 L9.93 18.69 L8.73 18.19 L6.84 19.62 L4.38 17.16 L5.81 15.27 L5.31 14.07 L2.97 13.74 L2.97 10.26 L5.31 9.93 L5.81 8.73 L4.38 6.84 L6.84 4.38 L8.73 5.81 L9.93 5.31 L10.26 2.97 L13.74 2.97 L14.07 5.31 L15.27 5.81 L17.16 4.38 L19.62 6.84 L18.19 8.73ZM12 15.2a3.2 3.2 0 1 0 0-6.4a3.2 3.2 0 0 0 0 6.4z", 1.7f) }
    val Plus: ImageVector by lazy { line("plus", "M12 5v14M5 12h14", 1.9f) }
    val Play: ImageVector by lazy { solid("play", "M8 5.5v13l11-6.5z") }
    val Pause: ImageVector by lazy { solid("pause", "M7 5h3.5v14H7zM13.5 5H17v14h-3.5z") }
    val Heart: ImageVector by lazy { line("heart", P_HEART, 1.7f) }
    val HeartF: ImageVector by lazy { solid("heart_f", P_HEART) }
    val Comment: ImageVector by lazy { line("comment", "M12 3.5a8.5 8.5 0 1 0 4.4 15.8L21 20.5l-1.4-4.4A8.5 8.5 0 0 0 12 3.5z", 1.6f) }
    val Send: ImageVector by lazy { line("send", "M19.6 3.9c1.1-.4 2.1.6 1.7 1.7l-4.2 12.3c-.5 1.3-2.2 1.4-2.8.2l-2.2-4.6-4.6-2.2c-1.2-.6-1.1-2.3.2-2.8zM13.6 12.6l1.6-1.6", 1.6f) }
    val Save: ImageVector by lazy { line("save", P_SAVE, 1.6f) }
    val More: ImageVector by lazy { line("more", "M12 5h.01M12 12h.01M12 19h.01", 2.6f) }
    val Dots: ImageVector by lazy { line("dots", "M5 12h.01M12 12h.01M19 12h.01", 2.6f) }
    val Clock: ImageVector by lazy { line("clock", "$P_CIRCLE M12 7v5l3 2", 1.6f) }
    val Close: ImageVector by lazy { line("close", "M6 6l12 12M18 6L6 18", 1.8f) }
    val Check: ImageVector by lazy { line("check", "M5 12.5l4.5 4.5L19 7.5", 2.4f) }
    val ChevR: ImageVector by lazy { line("chev_r", "M9 5l7 7-7 7", 2.2f) }
    val ChevD: ImageVector by lazy { line("chev_d", "M6 9l6 6 6-6", 2f) }
    val Sort: ImageVector by lazy { line("sort", "M7 20V4M7 4L3.5 7.5M7 4l3.5 3.5M17 4v16M17 20l-3.5-3.5M17 20l3.5-3.5", 1.7f) }
    val Grid: ImageVector by lazy { line("grid", "M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z", 1.8f) }
    val Moon: ImageVector by lazy { line("moon", "M20 14.5A8.5 8.5 0 1 1 9.5 4a7 7 0 0 0 10.5 10.5z", 1.7f) }
    val Note: ImageVector by lazy { line("note", "M9 18V5l11-2v13M9 18a3 3 0 1 1-6 0a3 3 0 0 1 6 0zM20 16a3 3 0 1 1-6 0a3 3 0 0 1 6 0z", 1.7f) }
    val Disc: ImageVector by lazy { line("disc", "$P_CIRCLE M12 14.2a2.2 2.2 0 1 0 0-4.4a2.2 2.2 0 0 0 0 4.4z", 1.6f) }
    val Live: ImageVector by lazy { line("live", "M12 13a1.4 1.4 0 1 0 0-2.8a1.4 1.4 0 0 0 0 2.8zM8.5 8.5a5 5 0 0 0 0 7M15.5 8.5a5 5 0 0 1 0 7M5.7 5.7a9 9 0 0 0 0 12.6M18.3 5.7a9 9 0 0 1 0 12.6", 1.6f) }
    val Rocket: ImageVector by lazy { line("rocket", "M14 4c3-.3 5.5-.2 6 .3.5.5.6 3-.3 6L14 16l-4-4zM10 12l-4 1-2 2 4 .5M12 14l-1 4-2 2-.5-4", 1.6f) }
    val Star: ImageVector by lazy { line("star", "M12 3.5l2.6 5.4 5.9.8-4.3 4.1 1 5.9L12 17l-5.2 2.7 1-5.9L3.5 9.7l5.9-.8z", 1.6f) }
    val Queue: ImageVector by lazy { line("queue", "M4 6.5h11M4 11.5h11M4 16.5h6M17.5 19a2.5 2.5 0 1 0 0-5a2.5 2.5 0 0 0 0 5zM20 16.5V8l-2.5.8", 1.7f) }
    val User: ImageVector by lazy { line("user", "M15.8 7.5a3.8 3.8 0 1 1-7.6 0a3.8 3.8 0 1 1 7.6 0zM5 20.5v-.5a4.8 4.8 0 0 1 4.8-4.8h4.4A4.8 4.8 0 0 1 19 20v.5z", 1.6f) }
    val Infinity: ImageVector by lazy { line("infinity", "M12 12c-1.5-2.2-3-3.5-4.8-3.5a3.5 3.5 0 0 0 0 7C9 15.5 10.5 14.2 12 12zM12 12c1.5 2.2 3 3.5 4.8 3.5a3.5 3.5 0 0 0 0-7C15 8.5 13.5 9.8 12 12z", 1.7f) }
    val Download: ImageVector by lazy { line("download", "$P_CIRCLE M12 7.5v8M8.5 12.5l3.5 3.5 3.5-3.5", 1.6f) }
    val NoAds: ImageVector by lazy { line("noads", "$P_CIRCLE M5.6 5.6l12.8 12.8", 1.6f) }
    val PlaylistAdd: ImageVector by lazy { line("playlist_add", "M4 6.5h12M4 11.5h12M4 16.5h7M17 13.5v7M13.5 17h7", 1.8f) }
    val Headphones: ImageVector by lazy { line("headphones", "M4 15v-3a8 8 0 0 1 16 0v3M4 15h3v5H5a1 1 0 0 1-1-1zM20 15h-3v5h2a1 1 0 0 0 1-1z", 1.6f) }
    val Mic: ImageVector by lazy { line("mic", "M12 3a3 3 0 0 1 3 3v6a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3zM5.5 11a6.5 6.5 0 0 0 13 0M12 17.5V21", 1.6f) }
    val Shuffle: ImageVector by lazy { line("shuffle", "M3 7h3.5a4 4 0 0 1 3.2 1.6l4.6 6.8A4 4 0 0 0 17.5 17H21M3 17h3.5a4 4 0 0 0 3.2-1.6M14.3 8.6A4 4 0 0 1 17.5 7H21M19 5l2 2-2 2M19 15l2 2-2 2", 1.7f) }
    val Repeat: ImageVector by lazy { line("repeat", "M17 3l3 3-3 3M4 11V9.5A3.5 3.5 0 0 1 7.5 6H20M7 21l-3-3 3-3M20 13v1.5a3.5 3.5 0 0 1-3.5 3.5H4", 1.7f) }
    val Prev: ImageVector by lazy { solid("prev", "M6 5h2.2v14H6zM19 5.5v13L9.5 12z") }
    val Next: ImageVector by lazy { solid("next", "M15.8 5H18v14h-2.2zM5 5.5v13L14.5 12z") }
    val Trash: ImageVector by lazy { line("trash", "M4 7h16M9 7V4.5h6V7M6.5 7l1 13h9l1-13M10 11v6M14 11v6", 1.6f) }
    val Lock: ImageVector by lazy { line("lock", "M6.5 11h11v9h-11zM8.5 11V8a3.5 3.5 0 0 1 7 0v3", 1.7f) }
    val ArrowDown: ImageVector by lazy { line("arrow_down", "M12 4v11M7.5 11l4.5 4.5 4.5-4.5M5 20h14", 1.8f) }
    val Share: ImageVector by lazy { line("share", "M18 8a3 3 0 1 0 0-6a3 3 0 0 0 0 6zM6 15a3 3 0 1 0 0-6a3 3 0 0 0 0 6zM18 22a3 3 0 1 0 0-6a3 3 0 0 0 0 6zM8.6 13.5l6.8 4M15.4 6.5l-6.8 4", 1.6f) }
    val Sun: ImageVector by lazy { line("sun", "M12 16.5a4.5 4.5 0 1 0 0-9a4.5 4.5 0 0 0 0 9zM12 2.5v2.5M12 19v2.5M2.5 12H5M19 12h2.5M5.3 5.3l1.8 1.8M16.9 16.9l1.8 1.8M5.3 18.7l1.8-1.8M16.9 7.1l1.8-1.8", 1.7f) }
    val Grip: ImageVector by lazy { line("grip", "M5 8h14M5 12h14M5 16h14", 2f) }
    val Edit: ImageVector by lazy { line("edit", "M4 20h4L19 9l-4-4L4 16zM13.5 6.5l4 4", 1.7f) }
    val Volume: ImageVector by lazy { line("volume", "M4 9v6h4l5 4V5L8 9H4zM16.5 8.5a5 5 0 0 1 0 7M19 6a8.5 8.5 0 0 1 0 12", 1.8f) }
    val Mute: ImageVector by lazy { line("mute", "M4 9v6h4l5 4V5L8 9H4zM17 9l5 6M22 9l-5 6", 1.8f) }
    val Eye: ImageVector by lazy { line("eye", "M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12zM15 12a3 3 0 1 1-6 0a3 3 0 1 1 6 0z", 1.8f) }
    val Back: ImageVector by lazy { line("back", "M15 5l-7 7 7 7", 1.9f) }
}

// ───────────── Peças de tela ─────────────
@Composable
fun Ic(v: ImageVector, size: Dp = 24.dp, tint: Color = S.TX) {
    Icon(imageVector = v, contentDescription = null, modifier = Modifier.size(size), tint = tint)
}

@Composable
fun T(
    text: String,
    size: Float = 15f,
    bold: Boolean = false,
    color: Color = S.TX,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    italic: Boolean = false,
    center: Boolean = false
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = (size * TextScale.v.value).sp,
        fontWeight = if (!bold) FontWeight.Normal else if (size >= 18f) FontWeight.Bold else FontWeight.SemiBold,
        fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
        lineHeight = (size * TextScale.v.value * 1.25f).sp,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (center) TextAlign.Center else TextAlign.Start
    )
}

@Composable
fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

// Capas de exemplo (degradês), no lugar das fotos.
internal val ARTS = listOf(
    listOf(0xFF6D4AFF, 0xFF4A7BFF, 0xFF2D9CFF),
    listOf(0xFF0FB5A6, 0xFF1A8FD0, 0xFF2D6BFF),
    listOf(0xFFE8478B, 0xFFB045C0, 0xFF7B3FE4),
    listOf(0xFF38D68A, 0xFF1FB28F, 0xFF0E8F9C),
    listOf(0xFFFFB02E, 0xFFFF7A2E, 0xFFFF5A2B),
    listOf(0xFFD6335A, 0xFF9A2A78, 0xFF5A1E8C),
    listOf(0xFF3AA0FF, 0xFF5A7CFF, 0xFF6A5CFF)
)

// Capas escolhidas da galeria: o número da capa vira 1000 + posição na lista.
object CoverStore {
    val paths = ArrayList<String>()
    private val cache = HashMap<Int, androidx.compose.ui.graphics.ImageBitmap>()

    fun artFor(path: String): Int {
        var k = paths.indexOf(path)
        if (k < 0) { paths.add(path); k = paths.lastIndex }
        return 1000 + k
    }

    fun pathOf(art: Int): String? = if (art >= 1000) paths.getOrNull(art - 1000) else null

    fun rawBitmap(art: Int, max: Int): android.graphics.Bitmap? {
        val path = pathOf(art) ?: return null
        return try {
            val o = android.graphics.BitmapFactory.Options()
            o.inJustDecodeBounds = true
            android.graphics.BitmapFactory.decodeFile(path, o)
            var s = 1
            while (o.outWidth / (s * 2) >= max && o.outHeight / (s * 2) >= max) s *= 2
            val o2 = android.graphics.BitmapFactory.Options()
            o2.inSampleSize = s
            android.graphics.BitmapFactory.decodeFile(path, o2)
        } catch (_: Exception) { null }
    }

    private val focus = HashMap<Int, Pair<Float, Float>>()

    // Procura um rosto de gente na imagem (já pequena) e devolve o centro dele (0..1).
    private fun faceIn(small: android.graphics.Bitmap): Pair<Float, Float>? {
        val bmp = small.copy(android.graphics.Bitmap.Config.RGB_565, false) ?: return null
        val w = bmp.width
        val h = bmp.height
        val faces = arrayOfNulls<android.media.FaceDetector.Face>(4)
        val n = android.media.FaceDetector(w, h, 4).findFaces(bmp, faces)
        var best: android.media.FaceDetector.Face? = null
        for (k in 0 until n) { val f = faces[k] ?: continue; if (best == null || f.eyesDistance() > best.eyesDistance()) best = f }
        val f = best ?: return null
        val mid = android.graphics.PointF()
        f.getMidPoint(mid)
        return Pair((mid.x / w).coerceIn(0f, 1f), ((mid.y + f.eyesDistance() * 0.35f) / h).coerceIn(0f, 1f))
    }

    // Sem rosto de gente (desenho, anime, bicho, arte): foca onde há mais detalhe e cor de pele, com preferência pelo alto.
    private fun salientFocus(b: android.graphics.Bitmap): Pair<Float, Float>? {
        val sc = 96f / maxOf(b.width, b.height).toFloat()
        val w = (b.width * sc).toInt().coerceAtLeast(8)
        val h = (b.height * sc).toInt().coerceAtLeast(8)
        val s = android.graphics.Bitmap.createScaledBitmap(b, w, h, true)
        val px = IntArray(w * h)
        s.getPixels(px, 0, w, 0, 0, w, h)
        val lum = FloatArray(w * h)
        val score = FloatArray(w * h)
        for (k in px.indices) {
            val r = (px[k] shr 16) and 255; val g = (px[k] shr 8) and 255; val bl = px[k] and 255
            lum[k] = (299 * r + 587 * g + 114 * bl) / 1000f
        }
        for (y in 0 until h) for (x in 0 until w) {
            val k = y * w + x
            val dx = if (x + 1 < w) kotlin.math.abs(lum[k] - lum[k + 1]) else 0f
            val dy = if (y + 1 < h) kotlin.math.abs(lum[k] - lum[k + w]) else 0f
            val r = ((px[k] shr 16) and 255).toFloat(); val g = ((px[k] shr 8) and 255).toFloat(); val bl = (px[k] and 255).toFloat()
            val cb = 128f - 0.168736f * r - 0.331264f * g + 0.5f * bl
            val cr = 128f + 0.5f * r - 0.418688f * g - 0.081312f * bl
            val skin = cb in 77f..127f && cr in 133f..173f && lum[k] > 40f
            score[k] = (dx + dy) / 255f + (if (skin) 0.8f else 0f)
        }
        // soma por janela (imagem integral)
        val ii = DoubleArray((w + 1) * (h + 1))
        for (y in 0 until h) for (x in 0 until w) {
            ii[(y + 1) * (w + 1) + x + 1] = score[y * w + x] + ii[y * (w + 1) + x + 1] + ii[(y + 1) * (w + 1) + x] - ii[y * (w + 1) + x]
        }
        val ww = (w * 0.5f).toInt().coerceAtLeast(4)
        val wh = (h * 0.5f).toInt().coerceAtLeast(4)
        var bestV = 0.0; var bx = (w - ww) / 2; var by = (h - wh) / 2
        for (y in 0..(h - wh)) for (x in 0..(w - ww)) {
            val sum = ii[(y + wh) * (w + 1) + x + ww] - ii[y * (w + 1) + x + ww] - ii[(y + wh) * (w + 1) + x] + ii[y * (w + 1) + x]
            val cx = (x + ww / 2f) / w; val cy = (y + wh / 2f) / h
            val prior = (1.0 + 0.25 * (1.0 - kotlin.math.abs(cy - 0.4) / 0.6) + 0.1 * (1.0 - kotlin.math.abs(cx - 0.5) / 0.5))
            val v = sum * prior
            if (v > bestV) { bestV = v; bx = x; by = y }
        }
        if (bestV < 1.0) return null
        return Pair(((bx + ww / 2f) / w).coerceIn(0f, 1f), ((by + wh / 2f) / h).coerceIn(0f, 1f))
    }

    // Ponto do rosto na capa, para os recortes sempre mostrarem a pessoa.
    // Tenta de pé e deitado; sem rosto achado, foto vertical fica focada no alto (onde costuma estar a cabeça).
    private fun findFace(b: android.graphics.Bitmap): Pair<Float, Float>? {
        return try {
            val sc = 320f / maxOf(b.width, b.height).toFloat()
            var w = (b.width * sc).toInt().coerceAtLeast(16)
            val h = (b.height * sc).toInt().coerceAtLeast(16)
            w -= w % 2
            val small = android.graphics.Bitmap.createScaledBitmap(b, w, h, true)
            faceIn(small)?.let { return it }
            for (deg in intArrayOf(90, 270)) {
                val m = android.graphics.Matrix()
                m.postRotate(deg.toFloat())
                var rot = android.graphics.Bitmap.createBitmap(small, 0, 0, small.width, small.height, m, true)
                if (rot.width % 2 != 0) rot = android.graphics.Bitmap.createBitmap(rot, 0, 0, rot.width - 1, rot.height)
                val r = faceIn(rot) ?: continue
                return if (deg == 90) Pair(r.second, 1f - r.first) else Pair(1f - r.second, r.first)
            }
            salientFocus(b)
        } catch (_: Throwable) { null }
    }

    fun focusOf(art: Int): Pair<Float, Float>? = focus[art]

    // Recorte pronto (sem esticar), centrado no rosto, para usar fora das telas do app (ex.: notificação do player).
    fun cropped(art: Int, w: Int, h: Int): android.graphics.Bitmap? {
        val b = rawBitmap(art, 1024) ?: return null
        val fc = focus[art] ?: (findFace(b) ?: Pair(0.5f, 0.5f)).also { focus[art] = it }
        val scale = maxOf(w.toFloat() / b.width, h.toFloat() / b.height)
        val sw = (w / scale).toInt().coerceIn(1, b.width)
        val sh = (h / scale).toInt().coerceIn(1, b.height)
        val sx = (fc.first * b.width - sw / 2f).toInt().coerceIn(0, b.width - sw)
        val sy = (fc.second * b.height - sh / 2f).toInt().coerceIn(0, b.height - sh)
        return android.graphics.Bitmap.createScaledBitmap(android.graphics.Bitmap.createBitmap(b, sx, sy, sw, sh), w, h, true)
    }

    fun bitmap(art: Int): androidx.compose.ui.graphics.ImageBitmap? {
        if (art < 1000) return null
        cache[art]?.let { return it }
        val b = rawBitmap(art, 600) ?: return null
        findFace(b)?.let { focus[art] = it }
        val ib = b.asImageBitmap()
        cache[art] = ib
        return ib
    }
}

@Composable
fun Art(i: Int, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(14.dp), content: @Composable BoxScope.() -> Unit = {}) {
    val c = ARTS[((i % ARTS.size) + ARTS.size) % ARTS.size]
    val bmp = if (i >= 1000) CoverStore.bitmap(i) else null
    Box(
        modifier = modifier.clip(shape).background(Brush.linearGradient(listOf(Color(c[0]), Color(c[1]), Color(c[2])))),
        content = {
            val fc = if (bmp != null) CoverStore.focusOf(i) else null
            if (bmp != null && fc != null) {
                // Recorte centrado no rosto
                androidx.compose.foundation.Canvas(modifier = Modifier.matchParentSize()) {
                    val dw = size.width.toInt().coerceAtLeast(1)
                    val dh = size.height.toInt().coerceAtLeast(1)
                    val scale = maxOf(dw.toFloat() / bmp.width, dh.toFloat() / bmp.height)
                    val sw = (dw / scale).toInt().coerceIn(1, bmp.width)
                    val sh = (dh / scale).toInt().coerceIn(1, bmp.height)
                    val sx = (fc.first * bmp.width - sw / 2f).toInt().coerceIn(0, bmp.width - sw)
                    val sy = (fc.second * bmp.height - sh / 2f).toInt().coerceIn(0, bmp.height - sh)
                    drawImage(
                        bmp, srcOffset = androidx.compose.ui.unit.IntOffset(sx, sy), srcSize = androidx.compose.ui.unit.IntSize(sw, sh),
                        dstSize = androidx.compose.ui.unit.IntSize(dw, dh), filterQuality = FilterQuality.Medium
                    )
                }
            } else if (bmp != null) androidx.compose.foundation.Image(
                bitmap = bmp, contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            content()
        }
    )
}

@Composable
fun PlayBadge(size: Dp = 34.dp, modifier: Modifier = Modifier, pause: Boolean = false) {
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(Color(0x99000000)),
        contentAlignment = Alignment.Center
    ) { Ic(if (pause) Ico.Pause else Ico.Play, size * 0.5f, Color.White) }
}

// Mesmo símbolo das barrinhas do app, mexendo enquanto a música toca e parado quando pausa.
@Composable
fun NowBars(playing: Boolean, size: Dp = 20.dp, color: Color = Color.White) {
    var phase by remember { mutableStateOf(0f) }
    androidx.compose.runtime.LaunchedEffect(playing) {
        if (playing) {
            var last = 0L
            while (true) {
                androidx.compose.runtime.withFrameNanos { t ->
                    if (last != 0L) phase += (t - last) / 1_000_000_000f
                    last = t
                }
            }
        }
    }
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.width
        val xs = floatArrayOf(4f, 8f, 12f, 16f, 20f)
        val hs = floatArrayOf(4f, 11f, 18f, 10f, 4f)
        val stroke = s * 1.8f / 24f
        for (i in 0 until 5) {
            val k = 0.5f + 0.5f * kotlin.math.sin(phase * (5.5f + i * 1.7f) + i * 1.9f)
            val scale = 0.55f + 0.95f * k
            val half = (hs[i] * scale / 24f * s / 2f).coerceAtMost(s / 2f - stroke / 2f)
            val x = xs[i] / 24f * s
            drawLine(color, Offset(x, s / 2f - half), Offset(x, s / 2f + half), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

@Composable
fun Avatar(i: Int, size: Dp, ring: Boolean = true) {
    val outer = if (ring) Modifier.size(size).border(2.dp, SolidColor(Color(0xFF3A3642)), CircleShape).padding(3.dp) else Modifier.size(size)
    Box(modifier = outer) {
        Art(i + 1, Modifier.fillMaxSize(), CircleShape) {
            if (i + 1 < 1000) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = size * 0.16f)
                        .size(size * 0.28f)
                        .clip(CircleShape)
                        .background(Color(0x99FFFFFF))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = size * 0.2f)
                        .size(width = size * 0.56f, height = size * 0.44f)
                        .clip(CircleShape)
                        .background(Color(0x99FFFFFF))
                )
            }
        }
    }
}

@Composable
fun Verified(size: Dp = 18.dp) {
    // Selo de pontas arredondadas, laranja suave, com o check branco.
    androidx.compose.foundation.Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension
        val k = s / 24f
        val n = 16
        val path = androidx.compose.ui.graphics.Path()
        for (i in 0 until n) {
            val r = if (i % 2 == 0) 11.2 else 9.4
            val a = Math.PI * 2 * i / n - Math.PI / 2
            val x = (12 + r * Math.cos(a)).toFloat() * k
            val y = (12 + r * Math.sin(a)).toFloat() * k
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        val brush = Brush.linearGradient(
            listOf(Color(0xFFF3B678), Color(0xFFE5834F)),
            start = androidx.compose.ui.geometry.Offset(0f, 0f),
            end = androidx.compose.ui.geometry.Offset(s, s)
        )
        drawPath(path, brush)
        drawPath(path, brush, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6f * k, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        val chk = androidx.compose.ui.graphics.Path()
        chk.moveTo(7.6f * k, 12.4f * k); chk.lineTo(10.6f * k, 15.4f * k); chk.lineTo(16.4f * k, 9.2f * k)
        drawPath(
            chk, Color.White,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 2.2f * k,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round
            )
        )
    }
}

// Mesmo ícone de ondas de sempre (5 barras), só que as barras se mexem como se estivesse tocando.
@Composable
fun EqIcon(size: Dp = 34.dp, color: Color = S.PINK) {
    val t = rememberInfiniteTransition(label = "eq")
    val periods = listOf(640, 520, 720, 560, 680)
    val phases = listOf(0, 330, 140, 450, 240)
    val base = listOf(2f, 5.5f, 9f, 5f, 2f) // meia altura de cada barra no ícone original (grade 24)
    val hs = periods.mapIndexed { i, p ->
        t.animateFloat(
            0.6f, 1.2f,
            infiniteRepeatable(tween(p, easing = FastOutSlowInEasing), RepeatMode.Reverse, StartOffset(phases[i], StartOffsetType.FastForward)),
            label = "b$i"
        )
    }
    Canvas(modifier = Modifier.size(size)) {
        val k = this.size.width / 24f
        for (i in 0 until 5) {
            val x = (4f + i * 4f) * k
            val half = base[i] * hs[i].value * k
            val cy = 12f * k
            drawLine(color, Offset(x, cy - half), Offset(x, cy + half), strokeWidth = 2.2f * k, cap = StrokeCap.Round)
        }
    }
}

@Composable
fun Logo() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        EqIcon(34.dp, S.PINK)
        Spacer(Modifier.width(6.dp))
        T("SONORA", 28f, true, S.TX)
    }
}

@Composable
fun IconBtn(icon: ImageVector, dot: Boolean = false, onClick: () -> Unit = {}) {
    Box(
        modifier = Modifier.size(44.dp).clip(CircleShape).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Ic(icon, 27.dp, S.TX)
        if (dot) Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 9.dp, end = 9.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(S.RED)
        )
    }
}

@Composable
fun TopBar(right: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(60.dp).padding(start = 16.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Logo()
        Spacer(Modifier.weight(1f))
        right()
    }
}

@Composable
fun Section(title: String, onAll: (() -> Unit)? = null, all: String = "Ver todos") {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EqMark()
        T(title, 21f, true, S.TX, Modifier.weight(1f))
        if (onAll != null) {
            val pill = RoundedCornerShape(15.dp)
            Row(
                modifier = Modifier.height(30.dp).clip(pill).border(1.dp, Color(0x59FFFFFF), pill).clickable { onAll() }.padding(start = 12.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                T(all, 13f, true, Color.White)
                Ic(Ico.ChevR, 14.dp, Color.White)
            }
        }
    }
}

// Marca do SONORA: três barrinhas de equalizador antes do título de cada seção.
@Composable
fun EqMark() {
    Row(modifier = Modifier.padding(end = 9.dp).height(18.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
        Box(modifier = Modifier.width(3.dp).height(8.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFFF9A2E)))
        Box(modifier = Modifier.width(3.dp).height(18.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFFF7A2B)))
        Box(modifier = Modifier.width(3.dp).height(12.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFFF5A2B)))
    }
}

// Linha de plays: branca e meio transparente.
@Composable
fun PlaysLine(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Ic(Ico.Play, 11.dp, Color(0x99FFFFFF))
        Spacer(Modifier.width(5.dp))
        T(text, 13f, false, Color(0x99FFFFFF), maxLines = 1)
    }
}

@Composable
fun PinkChip(text: String, selected: Boolean, icon: ImageVector? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(21.dp)
    val base = Modifier.height(42.dp).clip(shape)
    val styled = if (selected) base.background(PinkBrush) else base.background(Color(0xFF1E1B24)).border(1.dp, S.LN, shape)
    Row(
        modifier = styled.clickable { onClick() }.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Ic(icon, 20.dp, Color.White)
            Spacer(Modifier.width(8.dp))
        }
        T(text, 15f, true, if (selected) Color.White else Color(0xFFE6E0EE))
    }
}

// ───────────── Barra de baixo ─────────────
enum class Tab { Home, Mix, Search, Library, Premium }

@Composable
private fun NavItem(label: String, icon: ImageVector, iconOn: ImageVector, on: Boolean, onClick: () -> Unit) {
    val c = if (on) Color.White else S.MU
    Column(
        modifier = Modifier.width(72.dp).clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Ic(if (on) iconOn else icon, 27.dp, c)
        Spacer(Modifier.height(3.dp))
        T(label, 13f, on, c, maxLines = 1)
    }
}

// Início · Mix · Buscar · Biblioteca · Premium (o item ativo fica todo branco)
@Composable
fun BottomBar(active: Tab, onTab: (Tab) -> Unit, onCreate: (() -> Unit)? = null) {
    Column(modifier = Modifier.fillMaxWidth().background(S.BG)) {
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(S.LN))
        Row(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 10.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem("Início", Ico.Home, Ico.HomeF, active == Tab.Home) { onTab(Tab.Home) }
            NavItem("Mix", Ico.Wave, Ico.WaveB, active == Tab.Mix) { onTab(Tab.Mix) }
            NavItem("Buscar", Ico.Search, Ico.SearchB, active == Tab.Search) { onTab(Tab.Search) }
            NavItem("Biblioteca", Ico.Library, Ico.LibraryB, active == Tab.Library) { onTab(Tab.Library) }
            if (onCreate != null) NavItem("Criar", Ico.Plus, Ico.Plus, false) { onCreate() }
        }
    }
}
