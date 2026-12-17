package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.CustomerWallet
import com.example.data.model.Order
import com.example.data.model.ReferralRecord
import com.example.data.model.RewardSettings
import com.example.data.model.SpinGrant
import com.example.data.model.SpinSegmentConfig
import com.example.data.model.WalletTransaction
import com.example.data.util.OperationType
import com.example.data.util.RewardCalculations
import com.example.data.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class RewardsRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required")

    // --- Real-time Streams ---

    fun observeRewardSettings(): Flow<RewardSettings> =
        db.collection("settings").document("rewards")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) RewardSettings()
                else parseRewardSettings(snap)
            }
            .catch { error ->
                if (auth.currentUser != null) handleFirestoreError(error, OperationType.GET, "settings/rewards")
                emit(RewardSettings())
            }

    fun observeWallet(userId: String): Flow<CustomerWallet> =
        db.collection("wallets").document(userId)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) CustomerWallet(id = userId, userId = userId)
                else snap.toObject(CustomerWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: CustomerWallet(id = userId, userId = userId)
            }
            .catch { error ->
                if (auth.currentUser != null) handleFirestoreError(error, OperationType.GET, "wallets/$userId")
                throw error
            }

    fun observeWalletTransactions(userId: String): Flow<List<WalletTransaction>> =
        db.collection("walletTransactions")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.getOrNull()
                }.sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                if (auth.currentUser != null) handleFirestoreError(error, OperationType.LIST, "walletTransactions")
                throw error
            }

    fun observeUserSpinGrants(userId: String): Flow<List<SpinGrant>> =
        db.collection("spinGrants")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(SpinGrant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.getOrNull()
                }.sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                if (auth.currentUser != null) handleFirestoreError(error, OperationType.LIST, "spinGrants")
                throw error
            }

    fun observeUserReferralsAsReferrer(userId: String): Flow<List<ReferralRecord>> =
        db.collection("referrals")
            .whereEqualTo("referrerUserId", userId)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.getOrNull()
                }.sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                if (auth.currentUser != null) handleFirestoreError(error, OperationType.LIST, "referrals")
                throw error
            }

    fun observeMyAppliedReferral(userId: String): Flow<ReferralRecord?> =
        db.collection("referrals").document(userId)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else runCatching {
                    snap.toObject(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.getOrNull()
            }
            .catch { error ->
                if (auth.currentUser != null) handleFirestoreError(error, OperationType.GET, "referrals/$userId")
                throw error
            }

    // --- Admin Streams ---

    fun observeAllWallets(): Flow<List<CustomerWallet>> =
        db.collection("wallets")
            .orderBy("balance", Query.Direction.DESCENDING)
            .limit(150)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(CustomerWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.getOrNull()
                }
            }
            .catch { error ->
                if (auth.currentUser != null) handleFirestoreError(error, OperationType.LIST, "wallets")
                throw error
            }

    fun observeAllWalletTransactions(): Flow<List<WalletTransaction>> =
        db.collection("walletTransactions")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(150)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.getOrNull()
                }
            }
            .catch { error ->
                if (auth.currentUser != null) handleFirestoreError(error, OperationType.LIST, "walletTransactions")
                throw error
            }

    fun observeAllSpinGrants(): Flow<List<SpinGrant>> =
        db.collection("spinGrants")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(150)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(SpinGrant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.getOrNull()
                }
            }
            .catch { error ->
                if (auth.currentUser != null) handleFirestoreError(error, OperationType.LIST, "spinGrants")
                throw error
            }

    fun observeAllReferrals(): Flow<List<ReferralRecord>> =
        db.collection("referrals")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(150)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.getOrNull()
                }
            }
            .catch { error ->
                if (auth.currentUser != null) handleFirestoreError(error, OperationType.LIST, "referrals")
                throw error
            }

    // --- Setup & Profile Referral Initialization ---

    suspend fun ensureCustomerReferralAndWallet(userId: String, displayName: String): Result<String> = runCatching {
        val uid = requireUserId()
        require(uid == userId) { "Authenticated user mismatch" }

        val userRef = db.collection("users").document(uid)
        val walletRef = db.collection("wallets").document(uid)
        val userSnap = userRef.get().await()
        val existingCode = userSnap.getString("referralCode")?.trim().orEmpty()

        val walletSnap = walletRef.get().await()
        if (!walletSnap.exists()) {
            runCatching {
                walletRef.set(
                    mapOf(
                        "userId" to uid,
                        "balance" to 0.0,
                        "spinRewardsTotal" to 0.0,
                        "referralRewardsTotal" to 0.0,
                        "totalCredited" to 0.0,
                        "totalDebited" to 0.0,
                        "lastTransactionId" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

        if (existingCode.isNotBlank()) {
            val idxRef = db.collection("referralCodes").document(existingCode)
            val idxSnap = runCatching { idxRef.get().await() }.getOrNull()
            if (idxSnap == null || !idxSnap.exists()) {
                runCatching {
                    idxRef.set(
                        mapOf(
                            "code" to existingCode,
                            "userId" to uid,
                            "ownerName" to displayName.ifBlank { "Customer" },
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            return@runCatching existingCode
        }

        var chosenCode = ""
        for (salt in 0..8) {
            val candidate = RewardCalculations.generateReferralCodeForUid(uid, salt)
            val codeRef = db.collection("referralCodes").document(candidate)
            val existingIndex = runCatching { codeRef.get().await() }.getOrNull()
            if (existingIndex == null || !existingIndex.exists() || existingIndex.getString("userId") == uid) {
                chosenCode = candidate
                break
            }
        }
        if (chosenCode.isBlank()) {
            chosenCode = "BBB${UUID.randomUUID().toString().replace("-", "").uppercase().take(5)}"
        }

        val codeRef = db.collection("referralCodes").document(chosenCode)
        db.runTransaction { tx ->
            val freshUser = tx.get(userRef)
            val freshCode = freshUser.getString("referralCode")?.trim().orEmpty()
            if (freshCode.isNotBlank()) {
                chosenCode = freshCode
                return@runTransaction
            }
            val idxSnap = tx.get(codeRef)
            if (!idxSnap.exists()) {
                tx.set(
                    codeRef,
                    mapOf(
                        "code" to chosenCode,
                        "userId" to uid,
                        "ownerName" to displayName.ifBlank { "Customer" },
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (freshUser.exists()) {
                tx.update(
                    userRef,
                    mapOf(
                        "referralCode" to chosenCode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()

        chosenCode
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "users/$userId")
    }

    // --- Apply Referral Code (with Anti-Self & Single-Use Guards) ---

    suspend fun applyReferralCode(
        rawCode: String,
        refereeName: String,
        refereeEmail: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val code = RewardCalculations.normalizeReferralCode(rawCode)
        require(code.length in 5..20) { "Enter a valid referral code" }

        val codeSnap = db.collection("referralCodes").document(code).get().await()
        require(codeSnap.exists()) { "Referral code '$code' not found" }

        val referrerUid = codeSnap.getString("userId").orEmpty()
        val referrerName = codeSnap.getString("ownerName").orEmpty().ifBlank { "Friend" }

        val deliveredSnap = db.collection("orders")
            .whereEqualTo("userId", uid)
            .whereEqualTo("orderStatus", "DELIVERED")
            .limit(1)
            .get()
            .await()

        val existingRefSnap = db.collection("referrals").document(uid).get().await()

        val check = RewardCalculations.canApplyReferral(
            currentUserId = uid,
            targetReferrerUid = referrerUid,
            existingReferralExists = existingRefSnap.exists(),
            hasDeliveredOrdersAlready = !deliveredSnap.isEmpty
        )
        check.getOrThrow()

        // Circular referral defense: block if target referrer was referred by current user
        val reverseSnap = runCatching { db.collection("referrals").document(referrerUid).get().await() }.getOrNull()
        if (reverseSnap != null && reverseSnap.exists() && reverseSnap.getString("referrerUserId") == uid) {
            throw IllegalStateException("Circular referral is not allowed")
        }

        val referralRef = db.collection("referrals").document(uid)
        try {
            referralRef.set(
                mapOf(
                    "referrerUserId" to referrerUid,
                    "referrerName" to referrerName,
                    "referrerCode" to code,
                    "refereeUserId" to uid,
                    "refereeName" to refereeName.ifBlank { "Customer" },
                    "refereeEmail" to refereeEmail,
                    "status" to "PENDING",
                    "qualifyingOrderId" to "",
                    "qualifyingOrderNumber" to "",
                    "referrerRewardAmount" to 0.0,
                    "refereeRewardAmount" to 0.0,
                    "rewardCredited" to false,
                    "referrerTxnId" to "",
                    "refereeTxnId" to "",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, referralRef.path)
            throw e
        }
    }

    // --- Idempotent Reward Settlement on Delivered Orders (Spin Grant + Referral ₹20 + ₹20) ---

    suspend fun reconcileDeliveredOrders(orders: List<Order>, settings: RewardSettings) {
        orders.filter {
            RewardCalculations.isOrderEligibleForRewards(
                orderStatus = it.orderStatus,
                paymentStatus = it.paymentStatus,
                orderSubtotalPlusShipping = it.totalAmount + it.walletUsedAmount,
                minOrderAmount = minOf(settings.minOrderAmountForSpin, settings.minOrderAmountForReferral)
            )
        }.forEach { order ->
            reconcileSingleDeliveredOrder(order, settings)
        }
    }

    suspend fun reconcileSingleDeliveredOrder(order: Order, settingsOverride: RewardSettings? = null) {
        val uid = auth.currentUser?.uid ?: return
        if (order.id.isBlank() || order.userId.isBlank()) return

        val settings = settingsOverride ?: runCatching {
            val snap = db.collection("settings").document("rewards").get().await()
            if (snap.exists()) parseRewardSettings(snap) else RewardSettings()
        }.getOrDefault(RewardSettings())

        val grossOrderValue = order.totalAmount + order.walletUsedAmount

        // 1. Grant 1 Spin per completed eligible order (idempotent via spinGrants/{orderId})
        if (settings.spinEnabled &&
            RewardCalculations.isOrderEligibleForRewards(
                orderStatus = order.orderStatus,
                paymentStatus = order.paymentStatus,
                orderSubtotalPlusShipping = grossOrderValue,
                minOrderAmount = settings.minOrderAmountForSpin
            )
        ) {
            val orderRef = db.collection("orders").document(order.id)
            val spinRef = db.collection("spinGrants").document(order.id)
            runCatching {
                db.runTransaction { tx ->
                    val freshOrder = tx.get(orderRef)
                    val freshSpin = tx.get(spinRef)
                    val status = freshOrder.getString("orderStatus").orEmpty()
                    val payStatus = freshOrder.getString("paymentStatus").orEmpty()
                    if (freshOrder.exists() &&
                        !freshSpin.exists() &&
                        RewardCalculations.isOrderEligibleForRewards(status, payStatus, grossOrderValue, settings.minOrderAmountForSpin)
                    ) {
                        tx.set(
                            spinRef,
                            mapOf(
                                "userId" to order.userId,
                                "orderId" to order.id,
                                "orderNumber" to order.orderNumber,
                                "orderAmount" to grossOrderValue,
                                "status" to "PENDING",
                                "rewardAmount" to 0.0,
                                "rewardLabel" to "",
                                "segmentId" to "",
                                "transactionId" to "",
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }.await()
            }.onFailure { e ->
                if (e is CancellationException) throw e
            }
        }

        // 2. Credit Referral ₹20 + ₹20 after Referee completes first qualifying DELIVERED order
        if (settings.referralEnabled &&
            RewardCalculations.isOrderEligibleForRewards(
                orderStatus = order.orderStatus,
                paymentStatus = order.paymentStatus,
                orderSubtotalPlusShipping = grossOrderValue,
                minOrderAmount = settings.minOrderAmountForReferral
            )
        ) {
            val referralRef = db.collection("referrals").document(order.userId)
            val orderRef = db.collection("orders").document(order.id)
            val refereeTxnId = "txn_ref_referee_${order.userId}"
            val referrerTxnId = "txn_ref_referrer_${order.userId}"
            val refereeTxnRef = db.collection("walletTransactions").document(refereeTxnId)
            val referrerTxnRef = db.collection("walletTransactions").document(referrerTxnId)
            val refereeWalletRef = db.collection("wallets").document(order.userId)

            runCatching {
                val preRefSnap = referralRef.get().await()
                if (!preRefSnap.exists() || preRefSnap.getString("status") != "PENDING") return@runCatching
                val referrerUid = preRefSnap.getString("referrerUserId").orEmpty()
                if (referrerUid.isBlank() || referrerUid == order.userId) return@runCatching
                // Only settle if current user is the referee OR isAdmin (enforced identically by firestore.rules)
                val referrerWalletRef = db.collection("wallets").document(referrerUid)

                val settledPair = db.runTransaction { tx ->
                    val refSnap = tx.get(referralRef)
                    val ordSnap = tx.get(orderRef)
                    val reeTxnSnap = tx.get(refereeTxnRef)
                    val rorTxnSnap = tx.get(referrerTxnRef)
                    val reeWalletSnap = tx.get(refereeWalletRef)
                    val rorWalletSnap = tx.get(referrerWalletRef)

                    if (!refSnap.exists() || refSnap.getString("status") != "PENDING") return@runTransaction null
                    if (!ordSnap.exists() || ordSnap.getString("orderStatus") != "DELIVERED") return@runTransaction null
                    val pStatus = ordSnap.getString("paymentStatus").orEmpty()
                    if (pStatus == "FAILED" || pStatus == "REFUNDED") return@runTransaction null
                    if (reeTxnSnap.exists() || rorTxnSnap.exists()) return@runTransaction null

                    val referrerBonus = settings.referrerRewardAmount.coerceIn(0.0, 50.0)
                    val refereeBonus = settings.refereeRewardAmount.coerceIn(0.0, 50.0)

                    val reePrevBal = reeWalletSnap.getDouble("balance") ?: 0.0
                    val reePrevRefTotal = reeWalletSnap.getDouble("referralRewardsTotal") ?: 0.0
                    val reePrevSpinTotal = reeWalletSnap.getDouble("spinRewardsTotal") ?: 0.0
                    val reePrevCred = reeWalletSnap.getDouble("totalCredited") ?: 0.0
                    val reePrevDeb = reeWalletSnap.getDouble("totalDebited") ?: 0.0
                    val reeNewBal = reePrevBal + refereeBonus

                    val rorPrevBal = rorWalletSnap.getDouble("balance") ?: 0.0
                    val rorPrevRefTotal = rorWalletSnap.getDouble("referralRewardsTotal") ?: 0.0
                    val rorPrevSpinTotal = rorWalletSnap.getDouble("spinRewardsTotal") ?: 0.0
                    val rorPrevCred = rorWalletSnap.getDouble("totalCredited") ?: 0.0
                    val rorPrevDeb = rorWalletSnap.getDouble("totalDebited") ?: 0.0
                    val rorNewBal = rorPrevBal + referrerBonus

                    tx.update(
                        referralRef,
                        mapOf(
                            "status" to "COMPLETED",
                            "qualifyingOrderId" to order.id,
                            "qualifyingOrderNumber" to order.orderNumber,
                            "referrerRewardAmount" to referrerBonus,
                            "refereeRewardAmount" to refereeBonus,
                            "rewardCredited" to true,
                            "referrerTxnId" to referrerTxnId,
                            "refereeTxnId" to refereeTxnId,
                            "completedAt" to FieldValue.serverTimestamp()
                        )
                    )

                    tx.set(
                        refereeTxnRef,
                        mapOf(
                            "transactionId" to refereeTxnId,
                            "userId" to order.userId,
                            "type" to "REFERRAL_BONUS",
                            "direction" to "CREDIT",
                            "amount" to refereeBonus,
                            "balanceAfter" to reeNewBal,
                            "referenceId" to order.id,
                            "descriptionEn" to "Welcome Referral Bonus (Order #${order.orderNumber})",
                            "descriptionTe" to "రిఫరల్ స్వాగత బోనస్ (ఆర్డర్ #${order.orderNumber})",
                            "performedBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )

                    tx.set(
                        referrerTxnRef,
                        mapOf(
                            "transactionId" to referrerTxnId,
                            "userId" to referrerUid,
                            "type" to "REFERRAL_BONUS",
                            "direction" to "CREDIT",
                            "amount" to referrerBonus,
                            "balanceAfter" to rorNewBal,
                            "referenceId" to order.userId,
                            "descriptionEn" to "Friend Referral Reward (${refSnap.getString("refereeName").orEmpty().ifBlank { "Friend" }})",
                            "descriptionTe" to "స్నేహితుల రిఫరల్ రివార్డ్ (${refSnap.getString("refereeName").orEmpty().ifBlank { "స్నేహితుడు" }})",
                            "performedBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )

                    if (reeWalletSnap.exists()) {
                        tx.update(
                            refereeWalletRef,
                            mapOf(
                                "balance" to reeNewBal,
                                "referralRewardsTotal" to (reePrevRefTotal + refereeBonus),
                                "totalCredited" to (reePrevCred + refereeBonus),
                                "lastTransactionId" to refereeTxnId,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        tx.set(
                            refereeWalletRef,
                            mapOf(
                                "userId" to order.userId,
                                "balance" to reeNewBal,
                                "spinRewardsTotal" to reePrevSpinTotal,
                                "referralRewardsTotal" to (reePrevRefTotal + refereeBonus),
                                "totalCredited" to (reePrevCred + refereeBonus),
                                "totalDebited" to reePrevDeb,
                                "lastTransactionId" to refereeTxnId,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }

                    if (rorWalletSnap.exists()) {
                        tx.update(
                            referrerWalletRef,
                            mapOf(
                                "balance" to rorNewBal,
                                "referralRewardsTotal" to (rorPrevRefTotal + referrerBonus),
                                "totalCredited" to (rorPrevCred + referrerBonus),
                                "lastTransactionId" to referrerTxnId,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        tx.set(
                            referrerWalletRef,
                            mapOf(
                                "userId" to referrerUid,
                                "balance" to rorNewBal,
                                "spinRewardsTotal" to rorPrevSpinTotal,
                                "referralRewardsTotal" to (rorPrevRefTotal + referrerBonus),
                                "totalCredited" to (rorPrevCred + referrerBonus),
                                "totalDebited" to rorPrevDeb,
                                "lastTransactionId" to referrerTxnId,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }

                    Triple(referrerUid, referrerBonus, refereeBonus)
                }.await()

                if (settledPair != null) {
                    val (rUid, rBonus, eBonus) = settledPair
                    runCatching {
                        db.collection("notifications").document("notif_ref_ee_${order.userId}").set(
                            mapOf(
                                "targetUserId" to order.userId,
                                "titleEn" to "₹${eBonus.toInt()} Referral Bonus Credited!",
                                "titleTe" to "₹${eBonus.toInt()} రిఫరల్ బోనస్ జమ అయింది!",
                                "bodyEn" to "₹${eBonus.toInt()} added to your BIG BAZER Wallet for completing your first order.",
                                "bodyTe" to "మీ మొదటి ఆర్డర్ పూర్తయినందుకు ₹${eBonus.toInt()} వాలెట్‌లో జమ అయ్యాయి.",
                                "type" to "OFFER",
                                "referenceId" to order.id,
                                "isRead" to false,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        db.collection("notifications").document("notif_ref_rr_${order.userId}").set(
                            mapOf(
                                "targetUserId" to rUid,
                                "titleEn" to "₹${rBonus.toInt()} Earned from Referral!",
                                "titleTe" to "రిఫరల్ ద్వారా ₹${rBonus.toInt()} గెలుచుకున్నారు!",
                                "bodyEn" to "Your invited friend completed their first order. ₹${rBonus.toInt()} added to your Wallet.",
                                "bodyTe" to "మీ స్నేహితుడి మొదటి ఆర్డర్ పూర్తయింది. ₹${rBonus.toInt()} మీ వాలెట్‌లో జమ అయ్యాయి.",
                                "type" to "OFFER",
                                "referenceId" to order.userId,
                                "isRead" to false,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
            }
        }
    }

    // --- Atomic Single-Use Spin & Win Execution ---

    suspend fun executeSpinForOrder(orderId: String): Result<SpinGrant> = runCatching {
        val uid = requireUserId()
        val settingsRef = db.collection("settings").document("rewards")
        val spinRef = db.collection("spinGrants").document(orderId)
        val txnId = "txn_spin_$orderId"
        val txnRef = db.collection("walletTransactions").document(txnId)
        val walletRef = db.collection("wallets").document(uid)

        try {
            db.runTransaction { tx ->
                val settingsSnap = tx.get(settingsRef)
                val spinSnap = tx.get(spinRef)
                val txnSnap = tx.get(txnRef)
                val walletSnap = tx.get(walletRef)

                val settings = if (settingsSnap.exists()) parseRewardSettings(settingsSnap) else RewardSettings()
                require(settings.spinEnabled) { "Spin & Win is currently paused by the store admin." }
                require(spinSnap.exists()) { "Spin ticket not found." }
                require(spinSnap.getString("userId") == uid) { "Unauthorized spin attempt." }
                require(spinSnap.getString("status") == "PENDING") { "This order's spin has already been used!" }
                require(!txnSnap.exists()) { "Reward already processed for this spin." }

                val chosen = RewardCalculations.selectWeightedSpinSegment(settings.spinSegments)
                    ?: throw IllegalStateException("No active spin wheel rewards configured.")
                val rewardAmt = chosen.rewardAmount.coerceIn(0.0, 100.0)
                val orderNumber = spinSnap.getString("orderNumber").orEmpty()
                val orderAmount = spinSnap.getDouble("orderAmount") ?: 0.0

                val prevBal = walletSnap.getDouble("balance") ?: 0.0
                val prevSpinTotal = walletSnap.getDouble("spinRewardsTotal") ?: 0.0
                val prevRefTotal = walletSnap.getDouble("referralRewardsTotal") ?: 0.0
                val prevCredited = walletSnap.getDouble("totalCredited") ?: 0.0
                val prevDebited = walletSnap.getDouble("totalDebited") ?: 0.0
                val newBal = prevBal + rewardAmt

                tx.update(
                    spinRef,
                    mapOf(
                        "status" to "SPUN",
                        "rewardAmount" to rewardAmt,
                        "rewardLabel" to chosen.labelEn,
                        "segmentId" to chosen.segmentId,
                        "transactionId" to txnId,
                        "spunAt" to FieldValue.serverTimestamp()
                    )
                )

                val descEn = if (rewardAmt > 0) "Spin & Win Reward (${chosen.labelEn}) • Order #$orderNumber"
                else "Spin & Win: Try Again Next Time • Order #$orderNumber"
                val descTe = if (rewardAmt > 0) "స్పిన్ & విన్ రివార్డ్ (${chosen.labelTe}) • ఆర్డర్ #$orderNumber"
                else "స్పిన్ & విన్: మళ్ళీ ప్రయత్నించండి • ఆర్డర్ #$orderNumber"

                tx.set(
                    txnRef,
                    mapOf(
                        "transactionId" to txnId,
                        "userId" to uid,
                        "type" to "SPIN_REWARD",
                        "direction" to "CREDIT",
                        "amount" to rewardAmt,
                        "balanceAfter" to newBal,
                        "referenceId" to orderId,
                        "descriptionEn" to descEn,
                        "descriptionTe" to descTe,
                        "performedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                if (walletSnap.exists()) {
                    tx.update(
                        walletRef,
                        mapOf(
                            "balance" to newBal,
                            "spinRewardsTotal" to (prevSpinTotal + rewardAmt),
                            "totalCredited" to (prevCredited + rewardAmt),
                            "lastTransactionId" to txnId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        walletRef,
                        mapOf(
                            "userId" to uid,
                            "balance" to newBal,
                            "spinRewardsTotal" to (prevSpinTotal + rewardAmt),
                            "referralRewardsTotal" to prevRefTotal,
                            "totalCredited" to (prevCredited + rewardAmt),
                            "totalDebited" to prevDebited,
                            "lastTransactionId" to txnId,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                SpinGrant(
                    id = orderId,
                    userId = uid,
                    orderId = orderId,
                    orderNumber = orderNumber,
                    orderAmount = orderAmount,
                    status = "SPUN",
                    rewardAmount = rewardAmt,
                    rewardLabel = chosen.labelEn,
                    segmentId = chosen.segmentId,
                    transactionId = txnId
                )
            }.await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, spinRef.path)
            throw e
        }
    }

    // --- Admin Actions ---

    suspend fun saveRewardSettings(settings: RewardSettings): Result<Unit> = runCatching {
        val adminUid = requireUserId()
        val ref = db.collection("settings").document("rewards")
        try {
            ref.set(settings.toMap()).await()
            db.collection("auditLogs").document("aud_${UUID.randomUUID().toString().take(12)}").set(
                mapOf(
                    "actorUid" to adminUid,
                    "actorEmail" to (auth.currentUser?.email.orEmpty()),
                    "action" to "UPDATE_REWARD_SETTINGS",
                    "targetCollection" to "settings",
                    "targetId" to "rewards",
                    "details" to "spin=${settings.spinEnabled}, referral=${settings.referralEnabled}, refBonus=${settings.referrerRewardAmount}/${settings.refereeRewardAmount}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            throw e
        }
    }

    suspend fun adminAdjustWallet(
        targetUserId: String,
        isCredit: Boolean,
        amount: Double,
        reason: String
    ): Result<Unit> = runCatching {
        val adminUid = requireUserId()
        require(targetUserId.isNotBlank()) { "Customer ID required" }
        require(amount > 0.0 && amount <= 50000.0) { "Amount must be between ₹1 and ₹50,000" }
        val cleanReason = reason.trim().ifBlank { if (isCredit) "Store Admin Credit" else "Store Admin Adjustment" }

        val txnId = "txn_admin_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val walletRef = db.collection("wallets").document(targetUserId)
        val txnRef = db.collection("walletTransactions").document(txnId)

        try {
            db.runTransaction { tx ->
                val walletSnap = tx.get(walletRef)
                val prevBal = walletSnap.getDouble("balance") ?: 0.0
                val prevSpin = walletSnap.getDouble("spinRewardsTotal") ?: 0.0
                val prevRef = walletSnap.getDouble("referralRewardsTotal") ?: 0.0
                val prevCred = walletSnap.getDouble("totalCredited") ?: 0.0
                val prevDeb = walletSnap.getDouble("totalDebited") ?: 0.0

                val newBal = if (isCredit) {
                    prevBal + amount
                } else {
                    require(prevBal >= amount) { "Cannot debit ₹${amount.toInt()} — current balance is only ₹${prevBal.toInt()}" }
                    prevBal - amount
                }

                tx.set(
                    txnRef,
                    mapOf(
                        "transactionId" to txnId,
                        "userId" to targetUserId,
                        "type" to if (isCredit) "ADMIN_CREDIT" else "ADMIN_DEBIT",
                        "direction" to if (isCredit) "CREDIT" else "DEBIT",
                        "amount" to amount,
                        "balanceAfter" to newBal,
                        "referenceId" to adminUid,
                        "descriptionEn" to cleanReason,
                        "descriptionTe" to cleanReason,
                        "performedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                if (walletSnap.exists()) {
                    tx.update(
                        walletRef,
                        mapOf(
                            "balance" to newBal,
                            "totalCredited" to if (isCredit) (prevCred + amount) else prevCred,
                            "totalDebited" to if (!isCredit) (prevDeb + amount) else prevDeb,
                            "lastTransactionId" to txnId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        walletRef,
                        mapOf(
                            "userId" to targetUserId,
                            "balance" to newBal,
                            "spinRewardsTotal" to prevSpin,
                            "referralRewardsTotal" to prevRef,
                            "totalCredited" to if (isCredit) amount else 0.0,
                            "totalDebited" to if (!isCredit) amount else 0.0,
                            "lastTransactionId" to txnId,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            db.collection("auditLogs").document("aud_${UUID.randomUUID().toString().take(12)}").set(
                mapOf(
                    "actorUid" to adminUid,
                    "actorEmail" to (auth.currentUser?.email.orEmpty()),
                    "action" to if (isCredit) "ADMIN_WALLET_CREDIT" else "ADMIN_WALLET_DEBIT",
                    "targetCollection" to "wallets",
                    "targetId" to targetUserId,
                    "details" to "₹${amount.toInt()} ($cleanReason)",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, walletRef.path)
            throw e
        }
    }

    private fun parseRewardSettings(snap: DocumentSnapshot): RewardSettings {
        val rawSegments = snap.get("spinSegments") as? List<*>
        val parsedSegments = rawSegments?.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            SpinSegmentConfig(
                segmentId = m["segmentId"]?.toString().orEmpty().ifBlank { "seg_${UUID.randomUUID().toString().take(4)}" },
                labelEn = m["labelEn"]?.toString().orEmpty(),
                labelTe = m["labelTe"]?.toString().orEmpty(),
                rewardAmount = (m["rewardAmount"] as? Number)?.toDouble() ?: 0.0,
                probabilityWeight = (m["probabilityWeight"] as? Number)?.toLong() ?: 10L,
                active = m["active"] as? Boolean ?: true,
                colorHex = m["colorHex"]?.toString().orEmpty().ifBlank { "#FF6D00" }
            )
        }?.takeIf { it.isNotEmpty() } ?: SpinSegmentConfig.defaults()

        return RewardSettings(
            id = snap.id,
            settingType = snap.getString("settingType") ?: "rewards",
            spinEnabled = snap.getBoolean("spinEnabled") ?: true,
            referralEnabled = snap.getBoolean("referralEnabled") ?: true,
            referrerRewardAmount = (snap.get("referrerRewardAmount") as? Number)?.toDouble() ?: 20.0,
            refereeRewardAmount = (snap.get("refereeRewardAmount") as? Number)?.toDouble() ?: 20.0,
            minOrderAmountForSpin = (snap.get("minOrderAmountForSpin") as? Number)?.toDouble() ?: 0.0,
            minOrderAmountForReferral = (snap.get("minOrderAmountForReferral") as? Number)?.toDouble() ?: 0.0,
            spinSegments = parsedSegments,
            updatedAt = snap.getTimestamp("updatedAt")
        )
    }
}
