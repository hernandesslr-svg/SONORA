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

fun playsText(n: Int): String = if (n == 1) "1 play" else countText(n) + " plays"

fun countText(n: Int): String = when {
    n >= 1_000_000 -> String.format(java.util.Locale("pt", "BR"), "%.1f mi", n / 1_000_000f)
    n >= 1_000 -> String.format(java.util.Locale("pt", "BR"), "%.1f mil", n / 1000f)
    else -> n.toString()
}

// Catálogo de exemplo: tudo inventado. O som é sintetizado no aparelho (Audio.kt).
object Catalog {
    val artists = listOf(
        Artist("luna", "Luna Vega", "Pop", 1, "Pop com batida de pista e refrão grudento.", "2,4 mi"),
        Artist("duo", "Duo Estrela", "Sertanejo", 5, "Dupla de viola, saudade e estrada.", "1,8 mi"),
        Artist("hari", "MC Hari", "Funk", 4, "Funk de baile, direto da quebrada.", "3,1 mi"),
        Artist("bia", "Bia Lis", "Rock", 2, "Guitarra alta e letra sem medo.", "980 mil"),
        Artist("zeca", "Zeca Trap", "Trap", 6, "Trap sombrio com melodia pesada.", "1,2 mi"),
        Artist("bruno", "Bruno Maré", "Rap", 3, "Versos do mar e da cidade.", "1,5 mi"),
        Artist("nova", "Nova Aurora", "Eletrônica", 3, "Sintetizadores e pista até o amanhecer.", "2,0 mi"),
        Artist("rafa", "Rafa Costa", "MPB", 0, "MPB moderna, voz e violão.", "1,1 mi")
    )

    private val titles = mapOf(
        "luna" to listOf("Luzes da Cidade", "Coração de Neon", "Noite Sem Fim", "Dança Comigo"),
        "duo" to listOf("Evidências do Amor", "Estrada de Terra", "Saudade Boa", "Viola e Luar"),
        "hari" to listOf("Batida Pesada", "Baile da Madrugada", "Passinho Perfeito", "Funk do Verão"),
        "bia" to listOf("Eletricidade", "Rua Sem Saída", "Fogo no Palco", "Pássaro de Pena"),
        "zeca" to listOf("Capuz Preto", "Trap da Quebrada", "Gelo no Pulso", "Madrugada 111"),
        "bruno" to listOf("Maré Alta", "Linha de Frente", "Versos do Mar", "Divisão"),
        "nova" to listOf("After Hours", "Luzes Cegas", "Pulso Digital", "Aurora Boreal"),
        "rafa" to listOf("Eu, Você e o Mar", "Flores no Mar", "Raiz", "Boa Sorte")
    )
    private val albumTitles = mapOf(
        "luna" to "Neon", "duo" to "Estrada", "hari" to "Baile", "bia" to "Voltagem",
        "zeca" to "Gelo", "bruno" to "Maré", "nova" to "Aurora", "rafa" to "Raiz"
    )

    val tracks: List<Track> = artists.flatMapIndexed { ai, a ->
        titles.getValue(a.id).mapIndexed { k, title ->
            val idx = ai * 4 + k
            Track(
                id = "t$idx", title = title, artistId = a.id, albumId = "al_" + a.id, art = (a.art + k) % 7,
                dur = 140 + (idx * 13) % 100, genre = a.genre, seed = idx * 7 + 3,
                plays = ((idx * 7919) % 97 + 3) * 12345
            )
        }
    }

    val albums: List<Album> = artists.mapIndexed { ai, a ->
        Album("al_" + a.id, albumTitles.getValue(a.id), a.id, a.art, 2021 + ai % 5, tracks.filter { it.artistId == a.id }.map { it.id })
    }

    // Rádios ao vivo: tocam sem parar.
    val radios: List<Track> = listOf(
        Track("r_pop", "Rádio Pop", "luna", "", 1, 86400, "Pop", 101, live = true),
        Track("r_rock", "Rádio Rock", "bia", "", 2, 86400, "Rock", 202, live = true),
        Track("r_funk", "Rádio Funk", "hari", "", 4, 86400, "Funk", 303, live = true),
        Track("r_mpb", "Rádio MPB", "rafa", "", 0, 86400, "MPB", 404, live = true)
    )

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
    val allTracks: List<Track> get() = tracks + extra + remoteTracks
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

    private fun pick(vararg genres: String, take: Int = 10): List<String> =
        tracks.filter { it.genre in genres }.map { it.id }.take(take)

    val genres = listOf("Pop", "Sertanejo", "Funk", "Rock", "Trap", "Rap", "Eletrônica", "MPB")
    fun genreArt(g: String): Int = when (g) { "Pop" -> 1; "Sertanejo" -> 5; "Funk" -> 4; "Rock" -> 2; "Trap" -> 6; "Rap" -> 3; "Eletrônica" -> 3; else -> 0 }

    val made: List<Playlist> = listOf(
        Playlist("m1", "Vibes da Noite", "Hits, chill e boa energia", 0, pick("Pop", "Eletrônica", "MPB", take = 12)),
        Playlist("m2", "Seu Mix Diário", "Músicas que você mais curte", 1, tracks.filterIndexed { i, _ -> i % 3 == 0 }.map { it.id }),
        Playlist("m3", "Foco & Treino", "Batidas para manter o ritmo", 2, pick("Funk", "Rap", "Trap", "Rock", take = 14)),
        Playlist("m4", "Acústico Relax", "Voz e violão para relaxar", 5, pick("MPB", "Sertanejo", take = 8))
    )
    val featured: List<Playlist> = listOf(
        Playlist("f1", "Vibe Verão", "Sol, mar e refrão fácil", 0, tracks.filterIndexed { i, _ -> i % 2 == 0 }.map { it.id }.take(12)),
        Playlist("f2", "Treino Total", "Para não parar de se mexer", 2, pick("Funk", "Rock", "Trap", take = 12)),
        Playlist("f3", "Games Hits", "Trilha para jogar", 3, pick("Eletrônica", "Trap", "Rap", take = 12)),
        Playlist("f4", "Românticas", "Para ouvir a dois", 1, pick("Pop", "MPB", "Sertanejo", take = 12))
    )
    val mixes: List<Playlist> = listOf(
        Playlist("x1", "Mix Pop", "Com Luna Vega, Nova Aurora e mais", 1, pick("Pop", "Eletrônica")),
        Playlist("x2", "Mix Sertanejo", "Com Duo Estrela, Rafa Costa e mais", 5, pick("Sertanejo", "MPB")),
        Playlist("x3", "Mix Funk", "Com MC Hari, Bruno Maré e mais", 4, pick("Funk", "Rap", "Trap"))
    )
    val allPlaylists: List<Playlist> = made + featured + mixes
    private val playlistById = allPlaylists.associateBy { it.id }
    fun playlist(id: String): Playlist? = playlistById[id]

    val posts = listOf(
        Post("p1", "luna", "Clipe", "Novo clipe no ar! 🎬💜\nConfira agora “Coração de Neon” no Sonora! 🔥", "Há 2 horas", 12400, 1300, "t1", 0),
        Post("p2", "nova", "Bastidores", "Nos bastidores da nova turnê. 🎤\n#TurnêAurora", "Há 5 horas", 28700, 2900, null, 3),
        Post("p3", "hari", "Lançamento", "Saiu “Funk do Verão”! Aumenta o som. 🔊", "Há 8 horas", 41200, 5200, "t11", 0),
        Post("p4", "rafa", "Clipe", "Gravamos “Eu, Você e o Mar” de frente pro mar. 🌊", "Ontem", 9800, 640, "t28", 0),
        Post("p5", "bia", "Bastidores", "Passagem de som antes do show de hoje. 🎸", "Ontem", 7300, 410, null, 3),
        Post("p6", "duo", "Lançamento", "Álbum novo na área: “Estrada”. Ouve com a gente! 🤠", "2 dias", 15100, 980, "t5", 0),
        Post("p7", "zeca", "Clipe", "Clipe de “Capuz Preto” saiu. Vem ver. 🖤", "3 dias", 18900, 2100, "t16", 0),
        Post("p8", "bruno", "Bastidores", "Estúdio até de madrugada, escrevendo o próximo disco. ✍️", "4 dias", 6200, 330, null, 3)
    )

    val notes = listOf(
        Note("n1", "Luna Vega lançou um clipe novo: Coração de Neon.", "2 h", "luna"),
        Note("n2", "MC Hari lançou “Funk do Verão”.", "8 h", "hari"),
        Note("n3", "Sua playlist “Vibes da Noite” foi atualizada.", "Ontem", null),
        Note("n4", "Nova Aurora publicou fotos dos bastidores.", "Ontem", "nova"),
        Note("n5", "Experimente o Premium: sem anúncios e com downloads.", "2 dias", null),
        Note("n6", "Duo Estrela lançou o álbum Estrada.", "2 dias", "duo")
    )
}
