package com.example.data.util

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.model.Order
import com.example.data.worker.AdminOrderSyncWorker
import java.util.concurrent.TimeUnit

object AdminOrderAlertHelper {
    private const val PREFS_NAME = "bigbazer_admin_alerts"
    private const val KEY_ADMIN_ENABLED = "admin_device_enabled"
    private const val KEY_NOTIFIED_ORDER_IDS = "notified_order_ids_csv"
    private const val WORK_NAME = "bigbazer_admin_order_sync"
    private const val MAX_TRACKED_ORDER_IDS = 120

    private val lock = Any()

    fun isAdminDeviceEnabled(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_ADMIN_ENABLED, false)
    }

    fun setAdminDeviceEnabled(context: Context, enabled: Boolean) {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ADMIN_ENABLED, enabled).apply()

        val wm = WorkManager.getInstance(appCtx)
        if (enabled) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val workRequest = PeriodicWorkRequestBuilder<AdminOrderSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            wm.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
        } else {
            wm.cancelUniqueWork(WORK_NAME)
        }
    }

    fun markOrderNotifiedIfNew(context: Context, orderId: String): Boolean {
        if (orderId.isBlank()) return false
        val appCtx = context.applicationContext
        synchronized(lock) {
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val current = prefs.getString(KEY_NOTIFIED_ORDER_IDS, "")
                .orEmpty()
                .split(',')
                .filter { it.isNotBlank() }
                .toMutableList()

            if (orderId in current) {
                return false
            }
            current.add(orderId)
            val trimmed = if (current.size > MAX_TRACKED_ORDER_IDS) {
                current.takeLast(MAX_TRACKED_ORDER_IDS)
            } else {
                current
            }
            prefs.edit().putString(KEY_NOTIFIED_ORDER_IDS, trimmed.joinToString(",")).apply()
            return true
        }
    }

    fun markOrdersSeenSilently(context: Context, orderIds: Collection<String>) {
        orderIds.forEach { markOrderNotifiedIfNew(context, it) }
    }

    fun formatOrderItemsShort(order: Order): String {
        if (order.itemsSummary.isEmpty()) return "Order items"
        val preview = order.itemsSummary.take(2).joinToString(", ") { line ->
            val name = line["productNameEn"]?.toString()?.ifBlank { null }
                ?: line["productNameTe"]?.toString()
                ?: "Item"
            val qty = (line["quantity"] as? Number)?.toInt() ?: 1
            "$name x$qty"
        }
        val extra = if (order.itemsSummary.size > 2) " +${order.itemsSummary.size - 2} more" else ""
        return preview + extra
    }

    fun notifyOwnerOfOrder(context: Context, order: Order) {
        val itemsText = formatOrderItemsShort(order)
        val location = listOf(order.village, order.mandal)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
        val title = "కొత్త ఆర్డర్ #${order.orderNumber} • ₹${order.totalAmount.toInt()}"
        val body = buildString {
            append(order.customerName.ifBlank { "Customer" })
            if (order.customerPhone.isNotBlank()) append(" (${order.customerPhone})")
            if (location.isNotBlank()) append(" • $location")
            append("\n$itemsText • ${order.paymentMethod}")
        }

        LocalNotificationHelper.showNotification(
            context = context.applicationContext,
            id = ("admin_order_${order.id}").hashCode(),
            title = title,
            body = body,
            type = "ADMIN_ORDER",
            openTarget = LocalNotificationHelper.TARGET_ADMIN_ORDERS
        )
    }

    fun normalizeWhatsAppPhone(primary: String, fallback: String = ""): String {
        val raw = primary.ifBlank { fallback }.filter { it.isDigit() }
        return if (raw.length == 10) "91$raw" else raw
    }
}
