package pl.sebastiankuzyk.playshelf.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import pl.sebastiankuzyk.playshelf.MainActivity
import pl.sebastiankuzyk.playshelf.PlayShelfApplication
import pl.sebastiankuzyk.playshelf.R
import pl.sebastiankuzyk.playshelf.domain.OwnedGame
import pl.sebastiankuzyk.playshelf.domain.belowPriceAlert
import pl.sebastiankuzyk.playshelf.domain.formatMoney
import java.time.LocalDate

class PriceAlertWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? PlayShelfApplication ?: return Result.success()
        val container = app.container
        val userId = container.auth.currentUserId()
        if (userId == 0L) return Result.success()
        if (!canNotify()) return Result.success()
        container.rates.refresh()
        val rate = container.rates.current() ?: return Result.retry()
        val alerts = container.alerts.all(userId)
        val prefs = applicationContext.getSharedPreferences("price-alerts", Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        alerts.forEach { alert ->
            val entry = container.library.get(userId, alert.gameId) ?: return@forEach
            val hit = runCatching {
                container.deals.saleFor(OwnedGame(entry.gameId, entry.title, entry.coverUrl))
            }.getOrNull() ?: return@forEach
            if (!belowPriceAlert(hit.salePriceUsd, rate, alert.maxPln)) return@forEach
            val key = "notified-${alert.gameId}"
            if (prefs.getString(key, null) == today) return@forEach
            notify(entry.title, hit.storeName, hit.salePriceUsd, rate, alert.gameId)
            prefs.edit().putString(key, today).apply()
        }
        return Result.success()
    }

    private fun canNotify(): Boolean {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT < 33) return true
        return ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun notify(title: String, store: String, usd: Double, rate: Double, gameId: Long) {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL, "Ceny", NotificationManager.IMPORTANCE_DEFAULT)
            manager.createNotificationChannel(channel)
        }
        val open = PendingIntent.getActivity(
            applicationContext,
            gameId.toInt(),
            Intent(applicationContext, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = applicationContext.getString(
            R.string.alert_notification,
            formatMoney(usd, rate),
            store
        )
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(gameId.toInt(), notification)
    }

    companion object {
        const val CHANNEL = "price-alerts"
    }
}
