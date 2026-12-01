package com.example.data.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.model.Order
import com.example.data.util.AdminOrderAlertHelper
import com.example.data.util.isQuotaExceededError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class AdminOrderSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (!AdminOrderAlertHelper.isAdminDeviceEnabled(applicationContext)) {
            return Result.success()
        }
        if (Firebase.auth.currentUser == null) {
            return Result.success()
        }

        return try {
            val db = FirebaseFirestore.getInstance(
                applicationContext.getString(R.string.firestore_database_id)
            )
            val snap = db.collection("orders")
                .whereEqualTo("orderStatus", "NEW")
                .limit(15)
                .get(Source.SERVER)
                .await()

            val newOrders = snap.documents.mapNotNull { doc ->
                runCatching {
                    doc.toObject(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.getOrNull()
            }.sortedByDescending { it.createdAt?.seconds ?: 0L }

            var notifiedCount = 0
            newOrders.forEach { order ->
                if (AdminOrderAlertHelper.markOrderNotifiedIfNew(applicationContext, order.id)) {
                    if (notifiedCount < 3) {
                        AdminOrderAlertHelper.notifyOwnerOfOrder(applicationContext, order)
                        notifiedCount++
                    }
                }
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e.isQuotaExceededError()) {
                Log.w("AdminOrderSyncWorker", "Skipping sync due to Firestore quota limit")
            } else {
                Log.w("AdminOrderSyncWorker", "Background order sync skipped: ${e.message}")
            }
            Result.success()
        }
    }
}
