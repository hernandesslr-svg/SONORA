package app.sonora

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

// Conversa com o servidor do SONORA (Cloudflare Worker). Tudo roda fora da tela principal.
// Sem endereço do servidor (API_URL vazio), o app continua funcionando só no aparelho.
object Remote {
    val base: String get() = BuildConfig.API_URL.trim().trimEnd('/')
    val enabled: Boolean get() = base.isNotEmpty()
    val io: java.util.concurrent.ExecutorService = java.util.concurrent.Executors.newFixedThreadPool(3)
    private val handler = Handler(Looper.getMainLooper())
    private var dir: File? = null

    private var appCtx: Context? = null

    // Está em Wi-Fi (ou cabo)? Usado pela opção "enviar só no Wi-Fi".
    fun onWifi(): Boolean {
        return try {
            val cm = appCtx?.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return true
            val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
            caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET)
        } catch (_: Exception) { true }
    }

    // Arquivos baixados do servidor (músicas, capas e clipes) guardados no aparelho.
    fun cacheSize(): Long = dir?.listFiles()?.sumOf { it.length() } ?: 0L
    fun clearCache() { dir?.listFiles()?.forEach { try { it.delete() } catch (_: Exception) { } } }

    fun init(ctx: Context) {
        appCtx = ctx.applicationContext
        if (dir == null) dir = File(ctx.cacheDir, "remote").also { it.mkdirs() }
    }

    fun onMain(f: () -> Unit) { handler.post { f() } }
    fun fileUrl(key: String): String = "$base/file/$key"

    private fun open(method: String, path: String, token: String): HttpURLConnection {
        val c = URL(base + path).openConnection() as HttpURLConnection
        c.requestMethod = method
        c.connectTimeout = 15000
        c.readTimeout = 60000
        if (token.isNotEmpty()) c.setRequestProperty("Authorization", "Bearer $token")
        return c
    }

    // Último erro de conversa com o servidor (para mostrar à pessoa).
    @Volatile var lastError: String = ""
    // "Economia de dados" ligada (copiado das Configurações).
    @Volatile var dataSaver: Boolean = false

    // Devolve o texto da resposta, ou null se deu erro.
    fun json(method: String, path: String, token: String, body: String?): String? {
        return try {
            val c = open(method, path, token)
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = c.responseCode
            val s = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
            c.disconnect()
            if (code in 200..299) s else {
                lastError = (try { JSONObject(s).optString("error", "") } catch (_: Exception) { "" }).ifEmpty { "erro $code" }
                null
            }
        } catch (e: Exception) { lastError = "sem conexão com a internet"; null }
    }

    fun ok(method: String, path: String, token: String, body: String? = null): Boolean = json(method, path, token, body) != null

    // Envia um arquivo e devolve a chave dele no servidor.
    fun upload(token: String, kind: String, f: File): String? {
        return try {
            if (!f.exists() || f.length() <= 0L) return null
            val ext = f.extension.lowercase().filter { it.isLetterOrDigit() }.take(5).ifEmpty { "bin" }
            val mime = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: when (kind) { "audio" -> "audio/mpeg"; "video" -> "video/mp4"; else -> "image/jpeg" }
            val c = open("PUT", "/upload?kind=$kind&ext=$ext", token)
            c.doOutput = true
            c.setFixedLengthStreamingMode(f.length())
            c.setRequestProperty("Content-Type", mime)
            f.inputStream().use { i -> c.outputStream.use { o -> i.copyTo(o) } }
            val code = c.responseCode
            val s = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
            c.disconnect()
            if (code in 200..299) JSONObject(s).optString("key", "").ifEmpty { null } else null
        } catch (_: Exception) { null }
    }

    private fun fileFor(url: String): File {
        val ext = url.substringAfterLast('.', "bin").filter { it.isLetterOrDigit() }.take(5).ifEmpty { "bin" }
        val name = java.security.MessageDigest.getInstance("SHA-1").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }
        return File(dir ?: File(System.getProperty("java.io.tmpdir") ?: "/tmp"), "$name.$ext")
    }

    // Caminho local de um arquivo do servidor, se já foi baixado.
    fun cachedPath(url: String): String? {
        val f = fileFor(url)
        return if (f.exists() && f.length() > 0L) f.absolutePath else null
    }

    // Baixa (se ainda não tem) e devolve o caminho local. Chamar fora da tela principal.
    fun ensureLocal(url: String): String? {
        cachedPath(url)?.let { return it }
        return try {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 15000
            c.readTimeout = 60000
            if (c.responseCode !in 200..299) { c.disconnect(); return null }
            val f = fileFor(url)
            val tmp = File(f.path + ".part")
            c.inputStream.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
            c.disconnect()
            if (tmp.renameTo(f)) f.absolutePath else null
        } catch (_: Exception) { null }
    }
}

fun agoText(ms: Long): String {
    val s = ((System.currentTimeMillis() - ms) / 1000L).coerceAtLeast(0L)
    return when {
        s < 60L -> "Agora"
        s < 3600L -> "Há ${s / 60L} min"
        s < 86400L -> "Há ${s / 3600L} h"
        else -> "Há ${s / 86400L} dias"
    }
}
