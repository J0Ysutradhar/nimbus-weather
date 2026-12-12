package com.joy.nimbus.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.joy.nimbus.MainActivity
import com.joy.nimbus.R
import com.joy.nimbus.data.Alerts
import com.joy.nimbus.data.Prefs
import com.joy.nimbus.data.WeatherApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Checks the forecast every 3 hours in the background and posts a
 * notification only when something significant is coming (storm, heavy
 * rain, dangerous wind, extreme heat, unhealthy air, dense fog…).
 * The same alert is never repeated within 12 hours.
 */
class WeatherWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!Prefs.notificationsEnabled(applicationContext)) return Result.success()
        val place = Prefs.place(applicationContext)
        val result = try {
            withContext(Dispatchers.IO) { WeatherApi.fetch(place) }
        } catch (e: Exception) {
            return Result.retry()
        }
        Prefs.saveCache(applicationContext, result.forecastJson, result.airJson)
        com.joy.nimbus.widget.NimbusWidget.renderAll(applicationContext)

        val top = Alerts.evaluate(result.data).firstOrNull() ?: return Result.success()
        val lastKey = Prefs.lastAlertKey(applicationContext)
        val lastTime = Prefs.lastAlertTime(applicationContext)
        val recentlySent = System.currentTimeMillis() - lastTime < TimeUnit.HOURS.toMillis(12)
        if (top.key == lastKey && recentlySent) return Result.success()

        notify(top.title, top.body)
        Prefs.saveAlert(applicationContext, top.key)
        return Result.success()
    }

    private fun notify(title: String, body: String) {
        val context = applicationContext
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Significant weather",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Storms, heavy rain, extreme heat and other important weather changes"
        }
        manager?.createNotificationChannel(channel)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pending = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        private const val CHANNEL_ID = "significant_weather"
        private const val NOTIFICATION_ID = 1001
        private const val WORK_NAME = "nimbus_weather_checks"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val periodic = PeriodicWorkRequestBuilder<WeatherWorker>(3, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                periodic,
            )
        }

        /** Immediate check, used right after the user turns notifications on. */
        fun checkNow(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val once = OneTimeWorkRequestBuilder<WeatherWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueue(once)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
