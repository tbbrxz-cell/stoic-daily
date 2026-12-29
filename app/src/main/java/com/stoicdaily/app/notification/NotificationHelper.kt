package com.stoicdaily.app.notification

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
import com.stoicdaily.app.MainActivity
import com.stoicdaily.app.R
import com.stoicdaily.app.data.ContentKind
import com.stoicdaily.app.data.Quote
import com.stoicdaily.app.data.QuoteCategories
import com.stoicdaily.app.receiver.QuoteActionReceiver

/**
 * Silent, low-priority quote notifications.  Notifications are off by default
 * and only appear when the user explicitly enables them in settings.
 */
object NotificationHelper {

    const val CHANNEL_ID = "daily_quotes"
    private const val NOTIFICATION_ID = 4201
    private const val CHANNEL_NAME = "Daily quotes"

    fun createChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "A quiet quote for focus, resilience and calm"
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
        }
        manager.createNotificationChannel(channel)
    }

    fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun showQuote(context: Context, quote: Quote) {
        if (!canPost(context)) return
        createChannel(context)

        val contentIntent = PendingIntent.getActivity(
            context,
            4202,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val saveIntent = PendingIntent.getBroadcast(
            context,
            4203,
            Intent(context, QuoteActionReceiver::class.java).apply {
                action = QuoteActionReceiver.ACTION_SAVE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val nextIntent = PendingIntent.getBroadcast(
            context,
            4204,
            Intent(context, QuoteActionReceiver::class.java).apply {
                action = QuoteActionReceiver.ACTION_NEXT
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val category = QuoteCategories.displayName(quote.primaryCategory)
        val isHadith = quote.kind == ContentKind.HADITH
        val sourceLine = if (quote.source.isNotBlank()) "\n${quote.source}" else ""
        val title = when {
            quote.personal -> "Stoic Daily · My journal"
            isHadith -> "Stoic Daily · Hadith"
            else -> "Stoic Daily · $category"
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(quote.text)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "\"${quote.text}\"\n\n— ${quote.author}$sourceLine",
                ),
            )
            .setContentIntent(contentIntent)
            .addAction(R.drawable.ic_notification, "Save", saveIntent)
            .addAction(R.drawable.ic_notification, "Next", nextIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // The permission can be revoked while the app is running.
        }
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }
}
