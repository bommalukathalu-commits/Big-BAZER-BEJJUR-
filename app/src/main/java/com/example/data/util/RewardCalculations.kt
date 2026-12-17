package com.example.data.util

import com.example.data.model.SpinSegmentConfig
import java.security.SecureRandom
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.round

data class WalletCheckoutCalculation(
    val orderBeforeWallet: Double,
    val walletUsedAmount: Double,
    val finalPayableAmount: Double
)

object RewardCalculations {

    private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val secureRandom = SecureRandom()

    fun generateReferralCodeForUid(uid: String, salt: Int = 0): String {
        val seedInput = "$uid#$salt#BIGBAZER"
        var hash = 1125899906842597L
        seedInput.forEach { ch ->
            hash = (hash * 31L) + ch.code.toLong()
        }
        val chars = CharArray(5)
        var current = abs(hash)
        for (i in 0 until 5) {
            val idx = (current % CODE_ALPHABET.length).toInt()
            chars[i] = CODE_ALPHABET[idx]
            current /= CODE_ALPHABET.length
            if (current == 0L) {
                current = abs(hash xor ((i + 1).toLong() * 2654435761L))
            }
        }
        return "BBB${String(chars)}"
    }

    fun normalizeReferralCode(raw: String): String =
        raw.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")

    fun isOrderEligibleForRewards(
        orderStatus: String,
        paymentStatus: String,
        orderSubtotalPlusShipping: Double,
        minOrderAmount: Double = 0.0
    ): Boolean {
        if (!orderStatus.equals("DELIVERED", ignoreCase = true)) return false
        val pay = paymentStatus.uppercase()
        if (pay == "FAILED" || pay == "REFUNDED") return false
        return orderSubtotalPlusShipping >= minOrderAmount.coerceAtLeast(0.0)
    }

    fun selectWeightedSpinSegment(
        segments: List<SpinSegmentConfig>,
        randomFraction: Double = secureRandom.nextDouble()
    ): SpinSegmentConfig? {
        val active = segments.filter { it.active }
        if (active.isEmpty()) return null
        val positive = active.filter { it.probabilityWeight > 0L }
        val pool = if (positive.isNotEmpty()) positive else active
        val totalWeight = pool.sumOf { it.probabilityWeight.coerceAtLeast(1L) }
        if (totalWeight <= 0L) return pool.firstOrNull()

        val clampedFraction = randomFraction.coerceIn(0.0, 0.9999999)
        val target = clampedFraction * totalWeight.toDouble()
        var cumulative = 0.0
        for (seg in pool) {
            cumulative += seg.probabilityWeight.coerceAtLeast(1L).toDouble()
            if (target < cumulative) return seg
        }
        return pool.lastOrNull()
    }

    fun computeWalletCheckoutTotals(
        subtotal: Double,
        discountAmount: Double,
        deliveryCharge: Double,
        availableWalletBalance: Double,
        useWallet: Boolean
    ): WalletCheckoutCalculation {
        val baseTotal = ((subtotal - discountAmount).coerceAtLeast(0.0) + deliveryCharge.coerceAtLeast(0.0))
        val roundedBase = round(baseTotal * 100.0) / 100.0
        if (!useWallet || availableWalletBalance <= 0.0 || roundedBase <= 0.0) {
            return WalletCheckoutCalculation(
                orderBeforeWallet = roundedBase,
                walletUsedAmount = 0.0,
                finalPayableAmount = roundedBase
            )
        }
        val maxUsable = min(availableWalletBalance.coerceAtLeast(0.0), roundedBase)
        val walletUsed = round(maxUsable * 100.0) / 100.0
        val finalPay = ((roundedBase - walletUsed).coerceAtLeast(0.0))
        val roundedFinal = round(finalPay * 100.0) / 100.0
        return WalletCheckoutCalculation(
            orderBeforeWallet = roundedBase,
            walletUsedAmount = walletUsed,
            finalPayableAmount = roundedFinal
        )
    }

    fun canApplyReferral(
        currentUserId: String,
        targetReferrerUid: String,
        existingReferralExists: Boolean,
        hasDeliveredOrdersAlready: Boolean
    ): Result<Unit> {
        if (currentUserId.isBlank() || targetReferrerUid.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid referral code"))
        }
        if (currentUserId == targetReferrerUid) {
            return Result.failure(IllegalArgumentException("You cannot use your own referral code"))
        }
        if (existingReferralExists) {
            return Result.failure(IllegalStateException("Referral code already applied on this account"))
        }
        if (hasDeliveredOrdersAlready) {
            return Result.failure(IllegalStateException("Referral codes can only be applied before your first completed order"))
        }
        return Result.success(Unit)
    }
}
