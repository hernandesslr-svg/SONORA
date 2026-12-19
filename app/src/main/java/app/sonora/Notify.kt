package app.sonora

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONObject

// Avisos no celular: lançamento de quem a pessoa segue, seguidor novo e marcos de ouvidas.
// Roda com o app aberto (a cada minuto) e fechado (a cada ~15 min, pelo WorkManager).
object Notifier {
    private const val CH = "avisos"

    private fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CH, "Avisos", NotificationManager.IMPORTANCE_DEFAULT))
    }

    @Synchronized
    fun check(ctx: Context) {
        try {
            if (!Remote.enabled) return
            val accPrefs = ctx.getSharedPreferences("sonora_accounts", Context.MODE_PRIVATE)
            val email = accPrefs.getString("session", "") ?: ""
            if (email.isEmpty()) return
            val raw = ctx.getSharedPreferences("sonora", Context.MODE_PRIVATE).getString("data_$email", null) ?: return
            val o = JSONObject(raw)
            val token = o.optString("token", "")
            if (token.isEmpty()) return
            val np = ctx.getSharedPreferences("sonora_notif", Context.MODE_PRIVATE)
            val key = "after_$email"
            val after = np.getLong(key, -1L)
            val body = Remote.json("GET", "/notifs?after=$after", token, null) ?: return
            val j = JSONObject(body)
            val last = j.optLong("last", after)
            val items = j.optJSONArray("items")
            val canShow = android.os.Build.VERSION.SDK_INT < 33 ||
                ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (items != null && items.length() > 0 && canShow) {
                ensureChannel(ctx)
                val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val open = PendingIntent.getActivity(
                    ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                for (i in 0 until items.length()) {
                    val it = items.getJSONObject(i)
                    val on = when (it.optString("kind")) {
                        "release" -> o.optBoolean("notifRelease", true)
                        "follow" -> o.optBoolean("notifFollow", true)
                        "milestone" -> o.optBoolean("notifMilestone", true)
                        "comment" -> o.optBoolean("notifComment", true)
                        else -> false
                    }
                    if (!on) continue
                    val n = NotificationCompat.Builder(ctx, CH)
                        .setSmallIcon(R.drawable.ic_stat_sonora)
                        .setContentTitle(it.optString("title"))
                        .setContentText(it.optString("body"))
                        .setStyle(NotificationCompat.BigTextStyle().bigText(it.optString("body")))
                        .setContentIntent(open)
                        .setAutoCancel(true)
                        .build()
                    nm.notify(10_000 + (it.optLong("id") % 100_000L).toInt(), n)
                }
            }
            if (last != after) np.edit().putLong(key, last).apply()
        } catch (_: Exception) { }
    }
}

class NotifyWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        Notifier.check(applicationContext)
        return Result.success()
    }
}
