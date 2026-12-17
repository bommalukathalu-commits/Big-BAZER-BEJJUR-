package com.example.data.util

import com.example.data.model.SpinSegmentConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardCalculationsTest {

    @Test
    fun `referral code generation is deterministic and uses BBB prefix`() {
        val codeA1 = RewardCalculations.generateReferralCodeForUid("user_alpha_123")
        val codeA2 = RewardCalculations.generateReferralCodeForUid("user_alpha_123")
        val codeB = RewardCalculations.generateReferralCodeForUid("user_beta_456")
        val codeSalt = RewardCalculations.generateReferralCodeForUid("user_alpha_123", salt = 1)

        assertEquals(codeA1, codeA2)
        assertTrue(codeA1.startsWith("BBB"))
        assertEquals(8, codeA1.length)
        assertNotEquals(codeA1, codeB)
        assertNotEquals(codeA1, codeSalt)
    }

    @Test
    fun `normalizeReferralCode trims and strips symbols`() {
        assertEquals("BBB9X2KP", RewardCalculations.normalizeReferralCode("  bbb-9x2kp! "))
    }

    @Test
    fun `order eligibility grants rewards only for non-failed delivered orders meeting minimum`() {
        assertTrue(
            RewardCalculations.isOrderEligibleForRewards(
                orderStatus = "DELIVERED",
                paymentStatus = "PAID",
                orderSubtotalPlusShipping = 250.0,
                minOrderAmount = 100.0
            )
        )
        assertTrue(
            RewardCalculations.isOrderEligibleForRewards(
                orderStatus = "delivered",
                paymentStatus = "PENDING",
                orderSubtotalPlusShipping = 100.0,
                minOrderAmount = 100.0
            )
        )
        assertFalse(
            RewardCalculations.isOrderEligibleForRewards(
                orderStatus = "CANCELLED",
                paymentStatus = "PAID",
                orderSubtotalPlusShipping = 500.0
            )
        )
        assertFalse(
            RewardCalculations.isOrderEligibleForRewards(
                orderStatus = "NEW",
                paymentStatus = "PAID",
                orderSubtotalPlusShipping = 500.0
            )
        )
        assertFalse(
            RewardCalculations.isOrderEligibleForRewards(
                orderStatus = "DELIVERED",
                paymentStatus = "FAILED",
                orderSubtotalPlusShipping = 500.0
            )
        )
        assertFalse(
            RewardCalculations.isOrderEligibleForRewards(
                orderStatus = "DELIVERED",
                paymentStatus = "REFUNDED",
                orderSubtotalPlusShipping = 500.0
            )
        )
        assertFalse(
            RewardCalculations.isOrderEligibleForRewards(
                orderStatus = "DELIVERED",
                paymentStatus = "PAID",
                orderSubtotalPlusShipping = 99.0,
                minOrderAmount = 100.0
            )
        )
    }

    @Test
    fun `weighted spin selection respects active slices and probability buckets`() {
        val segments = listOf(
            SpinSegmentConfig(segmentId = "s5", rewardAmount = 5.0, probabilityWeight = 30, active = true),
            SpinSegmentConfig(segmentId = "s10", rewardAmount = 10.0, probabilityWeight = 20, active = false),
            SpinSegmentConfig(segmentId = "s50", rewardAmount = 50.0, probabilityWeight = 10, active = true),
            SpinSegmentConfig(segmentId = "try", rewardAmount = 0.0, probabilityWeight = 60, active = true)
        )

        // Active total weight = 30 + 10 + 60 = 100
        assertEquals("s5", RewardCalculations.selectWeightedSpinSegment(segments, 0.0)?.segmentId)
        assertEquals("s5", RewardCalculations.selectWeightedSpinSegment(segments, 0.29)?.segmentId)
        assertEquals("s50", RewardCalculations.selectWeightedSpinSegment(segments, 0.35)?.segmentId)
        assertEquals("try", RewardCalculations.selectWeightedSpinSegment(segments, 0.45)?.segmentId)
        assertEquals("try", RewardCalculations.selectWeightedSpinSegment(segments, 0.99)?.segmentId)

        // All inactive returns null
        assertNull(
            RewardCalculations.selectWeightedSpinSegment(segments.map { it.copy(active = false) }, 0.5)
        )
    }

    @Test
    fun `wallet checkout deduction caps at total payable and handles toggle off`() {
        // Wallet exceeds order total -> payable drops to 0
        val fullyCovered = RewardCalculations.computeWalletCheckoutTotals(
            subtotal = 150.0,
            discountAmount = 20.0,
            deliveryCharge = 20.0,
            availableWalletBalance = 200.0,
            useWallet = true
        )
        assertEquals(150.0, fullyCovered.orderBeforeWallet, 0.001)
        assertEquals(150.0, fullyCovered.walletUsedAmount, 0.001)
        assertEquals(0.0, fullyCovered.finalPayableAmount, 0.001)

        // Wallet partially covers total
        val partial = RewardCalculations.computeWalletCheckoutTotals(
            subtotal = 200.0,
            discountAmount = 0.0,
            deliveryCharge = 20.0,
            availableWalletBalance = 50.0,
            useWallet = true
        )
        assertEquals(220.0, partial.orderBeforeWallet, 0.001)
        assertEquals(50.0, partial.walletUsedAmount, 0.001)
        assertEquals(170.0, partial.finalPayableAmount, 0.001)

        // Toggle disabled -> 0 deducted
        val disabled = RewardCalculations.computeWalletCheckoutTotals(
            subtotal = 200.0,
            discountAmount = 0.0,
            deliveryCharge = 20.0,
            availableWalletBalance = 50.0,
            useWallet = false
        )
        assertEquals(0.0, disabled.walletUsedAmount, 0.001)
        assertEquals(220.0, disabled.finalPayableAmount, 0.001)
    }

    @Test
    fun `referral eligibility rejects self, duplicate, and post-delivery accounts`() {
        assertTrue(
            RewardCalculations.canApplyReferral(
                currentUserId = "u2",
                targetReferrerUid = "u1",
                existingReferralExists = false,
                hasDeliveredOrdersAlready = false
            ).isSuccess
        )

        assertTrue(
            RewardCalculations.canApplyReferral(
                currentUserId = "u1",
                targetReferrerUid = "u1",
                existingReferralExists = false,
                hasDeliveredOrdersAlready = false
            ).isFailure
        )

        assertTrue(
            RewardCalculations.canApplyReferral(
                currentUserId = "u2",
                targetReferrerUid = "u1",
                existingReferralExists = true,
                hasDeliveredOrdersAlready = false
            ).isFailure
        )

        assertTrue(
            RewardCalculations.canApplyReferral(
                currentUserId = "u2",
                targetReferrerUid = "u1",
                existingReferralExists = false,
                hasDeliveredOrdersAlready = true
            ).isFailure
        )
    }
}
