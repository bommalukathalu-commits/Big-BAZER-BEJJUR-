package com.example.data.util

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object LocalNotificationHelper {
    const val EXTRA_OPEN_TARGET = "extra_open_target"
    const val TARGET_ADMIN_ORDERS = "ADMIN_ORDERS"
    const val TARGET_MY_ORDERS = "MY_ORDERS"

    private const val CHANNEL_ORDERS = "bigbazer_orders"
    private const val CHANNEL_OFFERS = "bigbazer_offers"
    private const val CHANNEL_ADMIN = "bigbazer_admin"
    private const val CHANNEL_ADMIN_ORDERS = "bigbazer_admin_orders_v2"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channels = listOf(
                NotificationChannel(
                    CHANNEL_ORDERS,
                    "Order & Payment Updates",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Order status, tracking, and payment confirmations" },
                NotificationChannel(
                    CHANNEL_OFFERS,
                    "Offers & New Products",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Festival coupons and new arrivals at BIG BAZER BEJJUR" },
                NotificationChannel(
                    CHANNEL_ADMIN,
                    "Owner & Stock Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Low stock and backup alerts" },
                NotificationChannel(
                    CHANNEL_ADMIN_ORDERS,
                    "New Customer Orders (Owner Alert)",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Instant sound & vibration alerts whenever a customer places an order"
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0L, 350L, 150L, 350L)
                    enableLights(true)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setSound(soundUri, audioAttrs)
                }
            )
            channels.forEach { nm.createNotificationChannel(it) }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNotification(
        context: Context,
        id: Int,
        title: String,
        body: String,
        type: String,
        openTarget: String = ""
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val channelId = when (type) {
            "ADMIN_ORDER" -> CHANNEL_ADMIN_ORDERS
            "ORDER", "PAYMENT" -> CHANNEL_ORDERS
            "STOCK", "ADMIN" -> CHANNEL_ADMIN
            else -> CHANNEL_OFFERS
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (openTarget.isNotBlank()) {
                action = "com.example.ACTION_$openTarget"
                putExtra(EXTRA_OPEN_TARGET, openTarget)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // Permission revoked mid-session
        }
    }
}
