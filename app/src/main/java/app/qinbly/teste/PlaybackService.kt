package app.qinbly.teste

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
import android.os.Build
import android.os.IBinder

// Mantém a música tocando com a tela apagada ou em outro app, com o player na notificação
// (capa em cor cheia no fundo e botões de anterior, pausar e próxima).
class PlaybackService : Service() {
    companion object {
        @Volatile var player: Player? = null
        const val A_PREV = "app.qinbly.teste.PREV"
        const val A_TOGGLE = "app.qinbly.teste.TOGGLE"
        const val A_NEXT = "app.qinbly.teste.NEXT"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val p = player
        when (intent?.action) {
            A_PREV -> p?.prev()
            A_TOGGLE -> p?.toggle()
            A_NEXT -> p?.next()
        }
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
        val bmp = cover(cols)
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
            .addAction(act(1, A_PREV, R.drawable.ic_np_prev, "Anterior"))
            .addAction(act(2, A_TOGGLE, if (playing) R.drawable.ic_np_pause else R.drawable.ic_np_play, if (playing) "Pausar" else "Tocar"))
            .addAction(act(3, A_NEXT, R.drawable.ic_np_next, "Próxima"))
            .setStyle(Notification.MediaStyle().setShowActionsInCompactView(0, 1, 2))
            .build()
        if (playing) {
            if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            else startForeground(1, n)
        } else {
            // Pausado: a notificação continua para dar play, mas pode ser dispensada.
            if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_DETACH) else stopForeground(false)
            nm.notify(1, n)
        }
        return START_NOT_STICKY
    }

    private fun cover(cols: List<Long>): Bitmap {
        val size = 256
        val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, size.toFloat(), size.toFloat(),
            intArrayOf(cols[0].toInt(), cols[1].toInt(), cols[2].toInt()), null, Shader.TileMode.CLAMP
        )
        Canvas(b).drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        return b
    }
}
