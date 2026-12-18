package app.sonora

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class Artist(val id: String, val name: String, val genre: String, val art: Int, val bio: String, val fans: String)
data class Track(
    val id: String, val title: String, val artistId: String, val albumId: String, val art: Int,
    val dur: Int, val genre: String, val seed: Int, val live: Boolean = false, val plays: Int = 0,
    val explicit: Boolean = false, val file: String = "", val cover: String = "", val moods: List<String> = emptyList()
)
data class Album(val id: String, val title: String, val artistId: String, val art: Int, val year: Int, val trackIds: List<String>, val cover: String = "", val genre: String = "")
data class Playlist(val id: String, val title: String, val desc: String, val art: Int, val trackIds: List<String>)
data class Post(
    val id: String, val artistId: String, val kind: String, val text: String, val ago: String,
    val likes: Int, val comments: Int, val trackId: String?, val images: Int, val video: String = ""
)
data class Note(val id: String, val text: String, val ago: String, val artistId: String?)

fun mmss(sec: Int): String = "${sec / 60}:${(sec % 60).toString().padStart(2, '0')}"

fun playsText(n: Int): String = if (n == 1) "1 ouvida" else countText(n) + " ouvidas"

fun countText(n: Int): String = when {
    n >= 1_000_000 -> String.format(java.util.Locale("pt", "BR"), "%.1f mi", n / 1_000_000f)
    n >= 1_000 -> String.format(java.util.Locale("pt", "BR"), "%.1f mil", n / 1000f)
    else -> n.toString()
}

// Catálogo de exemplo: tudo inventado. O som é sintetizado no aparelho (Audio.kt).
object Catalog {
    // Sem conteúdo de exemplo: tudo que aparece vem das contas de verdade (servidor).
    val artists: List<Artist> = emptyList()

    val tracks: List<Track> = emptyList()
    val albums: List<Album> = emptyList()

    val radios: List<Track> = emptyList()

    private val byId: Map<String, Track> = (tracks + radios).associateBy { it.id }
    // Conteúdo de outros usuários, vindo do servidor.
    val remoteArtists = mutableStateListOf<Artist>()
    val remoteTracks = mutableStateListOf<Track>()
    val remoteAlbums = mutableStateListOf<Album>()
    val remotePosts = mutableStateListOf<Post>()
    val allPosts: List<Post> get() = posts + remotePosts
    private val artistById = artists.associateBy { it.id }
    private val albumById = albums.associateBy { it.id }
    val extraAlbums = mutableStateListOf<Album>()
    val allAlbums: List<Album> get() = albums + extraAlbums + remoteAlbums

    // Conteúdo do próprio usuário artista (músicas publicadas e o perfil dele).
    val extra = mutableStateListOf<Track>()
    var me by mutableStateOf<Artist?>(null)
    // Configuração "Ocultar conteúdo explícito" (as músicas do próprio artista continuam visíveis para ele).
    val hideExplicitState = androidx.compose.runtime.mutableStateOf(false)
    val allTracks: List<Track> get() = (tracks + extra + remoteTracks).let { l ->
        if (hideExplicitState.value) l.filter { !it.explicit || it.artistId == "me" } else l
    }
    val allArtists: List<Artist> get() = artists + listOfNotNull(me) + remoteArtists

    fun track(id: String): Track? = byId[id] ?: extra.firstOrNull { it.id == id } ?: remoteTracks.firstOrNull { it.id == id }
    fun artist(id: String): Artist? = artistById[id] ?: (if (id == "me") me else null) ?: remoteArtists.firstOrNull { it.id == id }
    fun album(id: String): Album? = albumById[id] ?: extraAlbums.firstOrNull { it.id == id } ?: remoteAlbums.firstOrNull { it.id == id }

    // Momentos: a pessoa escolhe até 3 ao publicar. Músicas de exemplo usam o gênero.
    val moods = listOf("Treinar", "Relaxar", "Festa", "Focar", "Dormir", "Dirigir")
    fun moodDesc(m: String): String = when (m) {
        "Treinar" -> "Músicas para não parar de se mexer"; "Relaxar" -> "Para desacelerar e respirar"
        "Festa" -> "Para a pista não esvaziar"; "Focar" -> "Para se concentrar de verdade"
        "Dormir" -> "Para descansar a cabeça"; else -> "Para a estrada ficar mais curta"
    }
    fun moodArt(m: String): Int = when (m) { "Treinar" -> 2; "Relaxar" -> 3; "Festa" -> 1; "Focar" -> 4; "Dormir" -> 6; else -> 5 }
    fun moodsOf(t: Track): List<String> = if (t.moods.isNotEmpty()) t.moods else when (t.genre) {
        "Pop" -> listOf("Festa", "Dirigir"); "Sertanejo" -> listOf("Dirigir", "Relaxar"); "Funk" -> listOf("Treinar", "Festa")
        "Rock" -> listOf("Treinar", "Dirigir"); "Trap" -> listOf("Treinar", "Focar"); "Rap" -> listOf("Focar", "Treinar")
        "Eletrônica" -> listOf("Festa", "Focar"); else -> listOf("Relaxar", "Dormir")
    }
    fun byMood(m: String): List<String> = allTracks.filter { !it.live && m in moodsOf(it) }.map { it.id }

    // "2,4 mi" / "980 mil" -> número, só para ordenar.
    fun fansValue(f: String): Float {
        val n = f.replace(",", ".").filter { it.isDigit() || it == '.' }.toFloatOrNull() ?: 0f
        return if (f.contains("mi")) n * 1_000_000f else if (f.contains("mil")) n * 1_000f else n
    }

    val genres = listOf("Pop", "Sertanejo", "Funk", "Rock", "Trap", "Rap", "Eletrônica", "MPB")
    fun genreArt(g: String): Int = when (g) { "Pop" -> 1; "Sertanejo" -> 5; "Funk" -> 4; "Rock" -> 2; "Trap" -> 6; "Rap" -> 3; "Eletrônica" -> 3; else -> 0 }

    val made: List<Playlist> = emptyList()
    val featured: List<Playlist> = emptyList()
    val mixes: List<Playlist> = emptyList()
    val allPlaylists: List<Playlist> = made + featured + mixes
    private val playlistById = allPlaylists.associateBy { it.id }
    fun playlist(id: String): Playlist? = playlistById[id]

    val posts: List<Post> = emptyList()
    val notes: List<Note> = emptyList()
}
