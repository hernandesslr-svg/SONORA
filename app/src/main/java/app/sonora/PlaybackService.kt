package app.sonora

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder

// Mantém a música tocando com a tela apagada ou em outro app, com o player na notificação
// (capa em cor cheia no fundo e botões de anterior, pausar e próxima).
class PlaybackService : Service() {
    companion object {
        @Volatile var player: Player? = null
        @Volatile var app: AppState? = null
        const val A_PREV = "app.sonora.PREV"
        const val A_TOGGLE = "app.sonora.TOGGLE"
        const val A_NEXT = "app.sonora.NEXT"
        const val A_SHUF = "app.sonora.SHUF"
        const val A_REP = "app.sonora.REP"
        const val A_LIKE = "app.sonora.LIKE"
    }

    private var session: MediaSession? = null

    // Curtir / descurtir a música que está tocando (botão do coração na notificação).
    private fun toggleLike() {
        val a = app
        val t = player?.current
        if (a != null && t != null && !t.live) a.toggle(a.liked, t.id)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // Sessão de mídia: é ela que faz o Android (e o Samsung) desenharem o player completo,
    // com a capa grande, a barra de progresso e os botões.
    private fun ensureSession(): MediaSession {
        session?.let { return it }
        val s = MediaSession(this, "SONORA")
        s.setCallback(object : MediaSession.Callback() {
            override fun onPlay() { val p = player; if (p != null && !p.playing) p.toggle(); render() }
            override fun onPause() { val p = player; if (p != null && p.playing) p.toggle(); render() }
            override fun onSkipToNext() { player?.next(); render() }
            override fun onSkipToPrevious() { player?.prev(); render() }
            override fun onSeekTo(pos: Long) { player?.seek(pos / 1000f); render() }
            override fun onCustomAction(action: String, extras: android.os.Bundle?) {
                when (action) {
                    A_SHUF -> player?.let { it.shuffle = !it.shuffle }
                    A_REP -> player?.let { it.repeat = (it.repeat + 1) % 3 }
                    A_LIKE -> toggleLike()
                }
                render()
            }
        })
        s.isActive = true
        session = s
        return s
    }

    override fun onDestroy() {
        session?.release()
        session = null
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val p = player
        when (intent?.action) {
            A_PREV -> p?.prev()
            A_TOGGLE -> p?.toggle()
            A_NEXT -> p?.next()
            A_SHUF -> p?.let { it.shuffle = !it.shuffle }
            A_REP -> p?.let { it.repeat = (it.repeat + 1) % 3 }
            A_LIKE -> toggleLike()
        }
        render(intent)
        return START_NOT_STICKY
    }

    private fun render(intent: Intent? = null) {
        val p = player
        val t = p?.current
        val title = t?.title ?: intent?.getStringExtra("title") ?: "SONORA"
        val artist = (t?.let { Catalog.artist(it.artistId)?.name }) ?: intent?.getStringExtra("artist") ?: ""
        val playing = p?.playing ?: true

        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("play", "Tocando agora", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        fun act(code: Int, action: String, icon: Int, label: String): Notification.Action {
            val pi = PendingIntent.getService(
                this, code, Intent(this, PlaybackService::class.java).setAction(action),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            return Notification.Action.Builder(Icon.createWithResource(this, icon), label, pi).build()
        }
        val cols = ARTS[(((t?.art ?: 0) % ARTS.size) + ARTS.size) % ARTS.size]
        val bmp = CoverStore.rawBitmap(t?.art ?: 0, 1024)?.let { Bitmap.createScaledBitmap(it, 1024, 460, true) } ?: cover(cols)
        val sess = ensureSession()
        sess.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, "SONORA")
                .putLong(MediaMetadata.METADATA_KEY_DURATION, if (t == null || t.live || t.dur <= 0) -1L else t.dur * 1000L)
                .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, bmp)
                .putBitmap(MediaMetadata.METADATA_KEY_ART, bmp)
                .build()
        )
        val shufOn = p?.shuffle == true
        val rep = p?.repeat ?: 0
        val shufIcon = if (shufOn) R.drawable.ic_np_shuffle_on else R.drawable.ic_np_shuffle
        val liked = t != null && app?.isLiked(t.id) == true
        val likeIcon = if (liked) R.drawable.ic_np_heart_on else R.drawable.ic_np_heart
        val repIcon = when (rep) { 1 -> R.drawable.ic_np_repeat_on; 2 -> R.drawable.ic_np_repeat_one; else -> R.drawable.ic_np_repeat }
        sess.setPlaybackState(
            PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or
                        PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_SEEK_TO
                )
                .addCustomAction(PlaybackState.CustomAction.Builder(A_LIKE, if (liked) "Descurtir" else "Curtir", likeIcon).build())
                .addCustomAction(PlaybackState.CustomAction.Builder(A_SHUF, "Aleatório", shufIcon).build())
                .setState(
                    if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                    ((p?.pos ?: 0f) * 1000f).toLong(), if (playing) 1f else 0f
                )
                .build()
        )
        val mid = cols[1].toInt()
        // Cor cheia da capa, um pouco escurecida, no fundo da notificação.
        val bg = android.graphics.Color.rgb(
            (android.graphics.Color.red(mid) * 0.62f).toInt(),
            (android.graphics.Color.green(mid) * 0.62f).toInt(),
            (android.graphics.Color.blue(mid) * 0.62f).toInt()
        )
        val n = Notification.Builder(this, "play")
            .setSmallIcon(R.drawable.ic_stat_sonora)
            .setContentTitle(title)
            .setContentText(artist)
            .setLargeIcon(bmp)
            .setContentIntent(open)
            .setOngoing(playing)
            .setOnlyAlertOnce(true)
            .setColor(bg)
            .setColorized(true)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .addAction(act(6, A_LIKE, likeIcon, if (liked) "Descurtir" else "Curtir"))
            .addAction(act(1, A_PREV, R.drawable.ic_np_prev, "Anterior"))
            .addAction(act(2, A_TOGGLE, if (playing) R.drawable.ic_np_pause else R.drawable.ic_np_play, if (playing) "Pausar" else "Tocar"))
            .addAction(act(3, A_NEXT, R.drawable.ic_np_next, "Próxima"))
            .addAction(act(4, A_SHUF, shufIcon, "Aleatório"))
            .setStyle(Notification.MediaStyle().setMediaSession(sess.sessionToken).setShowActionsInCompactView(1, 2, 3))
            .build()
        if (playing) {
            if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            else startForeground(1, n)
        } else {
            // Pausado: a notificação continua para dar play, mas pode ser dispensada.
            if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_DETACH) else stopForeground(false)
            nm.notify(1, n)
        }
    }

    private fun cover(cols: List<Long>): Bitmap {
        val w = 1024
        val h = 460
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(cols[0].toInt(), cols[1].toInt(), cols[2].toInt()), null, Shader.TileMode.CLAMP
        )
        Canvas(b).drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        return b
    }
}
