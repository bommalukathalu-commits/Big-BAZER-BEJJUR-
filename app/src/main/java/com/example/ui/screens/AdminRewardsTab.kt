package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomerWallet
import com.example.data.model.ReferralRecord
import com.example.data.model.RewardSettings
import com.example.data.model.SpinGrant
import com.example.data.model.SpinSegmentConfig
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@Composable
fun AdminRewardsTab(
    rewardSettings: RewardSettings,
    allSpinGrants: List<SpinGrant>,
    allReferrals: List<ReferralRecord>,
    allWallets: List<CustomerWallet>,
    allWalletTransactions: List<WalletTransaction>,
    customers: List<UserProfile>,
    isBusy: Boolean,
    onSaveRewardSettings: (RewardSettings) -> Unit,
    onAdjustWallet: (String, Boolean, Double, String, () -> Unit) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) }
    var adjustTargetUser by remember { mutableStateOf<Pair<String, String>?>(null) }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Spin & Win", "Refer & Earn", "Wallets").forEachIndexed { idx, label ->
                FilterChip(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    label = { Text(label) },
                    modifier = Modifier.testTag("admin_rewards_subtab_$idx")
                )
            }
        }

        when (subTab) {
            0 -> AdminSpinManagementSection(
                rewardSettings = rewardSettings,
                allSpinGrants = allSpinGrants,
                isBusy = isBusy,
                onSaveRewardSettings = onSaveRewardSettings
            )
            1 -> AdminReferralManagementSection(
                rewardSettings = rewardSettings,
                allReferrals = allReferrals,
                isBusy = isBusy,
                onSaveRewardSettings = onSaveRewardSettings
            )
            else -> AdminWalletManagementSection(
                allWallets = allWallets,
                allWalletTransactions = allWalletTransactions,
                customers = customers,
                onOpenAdjustDialog = { uid, label -> adjustTargetUser = uid to label }
            )
        }
    }

    val target = adjustTargetUser
    if (target != null) {
        var isCredit by remember { mutableStateOf(true) }
        var amountText by remember { mutableStateOf("20") }
        var reasonText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { adjustTargetUser = null },
            title = { Text("Adjust Wallet • ${target.second}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isCredit,
                            onClick = { isCredit = true },
                            label = { Text("Credit (+)") }
                        )
                        FilterChip(
                            selected = !isCredit,
                            onClick = { isCredit = false },
                            label = { Text("Debit (-)") }
                        )
                    }
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reasonText,
                        onValueChange = { reasonText = it },
                        label = { Text("Reason / Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                Button(
                    onClick = {
                        onAdjustWallet(target.first, isCredit, amt, reasonText) {
                            adjustTargetUser = null
                        }
                    },
                    enabled = amt > 0.0 && !isBusy,
                    modifier = Modifier.testTag("admin_wallet_adjust_confirm_btn")
                ) {
                    Text(if (isCredit) "Credit ₹${amt.toInt()}" else "Debit ₹${amt.toInt()}")
                }
            },
            dismissButton = {
                TextButton(onClick = { adjustTargetUser = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminSpinManagementSection(
    rewardSettings: RewardSettings,
    allSpinGrants: List<SpinGrant>,
    isBusy: Boolean,
    onSaveRewardSettings: (RewardSettings) -> Unit
) {
    var spinEnabled by remember(rewardSettings) { mutableStateOf(rewardSettings.spinEnabled) }
    var minOrderSpin by remember(rewardSettings) { mutableStateOf(rewardSettings.minOrderAmountForSpin.toInt().toString()) }
    val segmentsState = remember { mutableStateListOf<SpinSegmentConfig>() }

    LaunchedEffect(rewardSettings.spinSegments) {
        segmentsState.clear()
        segmentsState.addAll(
            rewardSettings.spinSegments.ifEmpty { SpinSegmentConfig.defaults() }
        )
    }

    val totalSpins = allSpinGrants.count { it.status == "SPUN" }
    val pendingSpins = allSpinGrants.count { it.status == "PENDING" }
    val totalWon = allSpinGrants.filter { it.status == "SPUN" }.sumOf { it.rewardAmount }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetricCard("Total Spins", "$totalSpins", Modifier.weight(1f))
                AdminMetricCard("Won Total", "₹${totalWon.toInt()}", Modifier.weight(1f))
                AdminMetricCard("Pending", "$pendingSpins", Modifier.weight(1f))
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Spin & Win", fontWeight = FontWeight.Bold)
                            Text("Grant 1 free spin per completed delivered order", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = spinEnabled, onCheckedChange = { spinEnabled = it })
                    }
                    OutlinedTextField(
                        value = minOrderSpin,
                        onValueChange = { minOrderSpin = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Min Order Amount for Spin (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider()
                    Text("Wheel Slices, Values & Probability Weights", fontWeight = FontWeight.Bold)

                    segmentsState.forEachIndexed { idx, seg ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(seg.labelEn.ifBlank { "Slice ${idx + 1}" }, fontWeight = FontWeight.SemiBold)
                                    Switch(
                                        checked = seg.active,
                                        onCheckedChange = { active ->
                                            segmentsState[idx] = seg.copy(active = active)
                                        }
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = seg.rewardAmount.toInt().toString(),
                                        onValueChange = { txt ->
                                            val amt = txt.filter { it.isDigit() }.toDoubleOrNull() ?: 0.0
                                            val newLabel = if (amt > 0) "₹${amt.toInt()} Reward" else "Try Again Next Time"
                                            val newLabelTe = if (amt > 0) "₹${amt.toInt()} రివార్డ్" else "మళ్ళీ ప్రయత్నించండి"
                                            segmentsState[idx] = seg.copy(
                                                rewardAmount = amt.coerceIn(0.0, 500.0),
                                                labelEn = newLabel,
                                                labelTe = newLabelTe
                                            )
                                        },
                                        label = { Text("Reward ₹") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = seg.probabilityWeight.toString(),
                                        onValueChange = { txt ->
                                            val w = txt.filter { it.isDigit() }.toLongOrNull() ?: 0L
                                            segmentsState[idx] = seg.copy(probabilityWeight = w.coerceIn(0L, 1000L))
                                        },
                                        label = { Text("Weight") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onSaveRewardSettings(
                                rewardSettings.copy(
                                    spinEnabled = spinEnabled,
                                    minOrderAmountForSpin = minOrderSpin.toDoubleOrNull() ?: 0.0,
                                    spinSegments = segmentsState.toList()
                                )
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_save_spin_settings_btn")
                    ) {
                        Text("Save Spin Settings")
                    }
                }
            }
        }

        item {
            Text("Spin History (${allSpinGrants.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(allSpinGrants.take(40), key = { it.id }) { grant ->
            Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Order #${grant.orderNumber} • User ${grant.userId.take(8)}...", fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (grant.status == "SPUN") "${grant.rewardLabel} • ${formatTimestampShort(grant.spunAt?.seconds)}"
                            else "Pending spin ticket",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (grant.status == "SPUN") SuccessGreen.copy(alpha = 0.14f) else WarningAmber.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (grant.status == "SPUN") "₹${grant.rewardAmount.toInt()}" else "PENDING",
                            color = if (grant.status == "SPUN") SuccessGreen else WarningAmber,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminReferralManagementSection(
    rewardSettings: RewardSettings,
    allReferrals: List<ReferralRecord>,
    isBusy: Boolean,
    onSaveRewardSettings: (RewardSettings) -> Unit
) {
    var referralEnabled by remember(rewardSettings) { mutableStateOf(rewardSettings.referralEnabled) }
    var referrerBonus by remember(rewardSettings) { mutableStateOf(rewardSettings.referrerRewardAmount.toInt().toString()) }
    var refereeBonus by remember(rewardSettings) { mutableStateOf(rewardSettings.refereeRewardAmount.toInt().toString()) }
    var minOrderRef by remember(rewardSettings) { mutableStateOf(rewardSettings.minOrderAmountForReferral.toInt().toString()) }

    val completedCount = allReferrals.count { it.status == "COMPLETED" }
    val pendingCount = allReferrals.count { it.status == "PENDING" }
    val totalGiven = allReferrals.filter { it.rewardCredited }.sumOf { it.referrerRewardAmount + it.refereeRewardAmount }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminMetricCard("Referrals", "${allReferrals.size}", Modifier.weight(1f))
                AdminMetricCard("Success", "$completedCount", Modifier.weight(1f))
                AdminMetricCard("Pending", "$pendingCount", Modifier.weight(1f))
                AdminMetricCard("Paid", "₹${totalGiven.toInt()}", Modifier.weight(1f))
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Refer & Earn", fontWeight = FontWeight.Bold)
                            Text("Reward both referrer & friend after 1st delivered order", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = referralEnabled, onCheckedChange = { referralEnabled = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = referrerBonus,
                            onValueChange = { referrerBonus = it.filter { c -> c.isDigit() } },
                            label = { Text("Referrer ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = refereeBonus,
                            onValueChange = { refereeBonus = it.filter { c -> c.isDigit() } },
                            label = { Text("New User ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = minOrderRef,
                        onValueChange = { minOrderRef = it.filter { c -> c.isDigit() } },
                        label = { Text("Min Order Amount for Referral Payout (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveRewardSettings(
                                rewardSettings.copy(
                                    referralEnabled = referralEnabled,
                                    referrerRewardAmount = (referrerBonus.toDoubleOrNull() ?: 20.0).coerceIn(0.0, 500.0),
                                    refereeRewardAmount = (refereeBonus.toDoubleOrNull() ?: 20.0).coerceIn(0.0, 500.0),
                                    minOrderAmountForReferral = minOrderRef.toDoubleOrNull() ?: 0.0
                                )
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_save_referral_settings_btn")
                    ) {
                        Text("Save Referral Settings")
                    }
                }
            }
        }

        item {
            Text("Referral Records (${allReferrals.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(allReferrals.take(50), key = { it.id }) { ref ->
            Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${ref.referrerName} (${ref.referrerCode}) → ${ref.refereeName}", fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (ref.status == "COMPLETED") "₹${(ref.referrerRewardAmount + ref.refereeRewardAmount).toInt()}" else "PENDING",
                            color = if (ref.status == "COMPLETED") SuccessGreen else WarningAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (ref.qualifyingOrderNumber.isNotBlank()) "Order #${ref.qualifyingOrderNumber} • ${ref.refereeEmail}"
                        else "Waiting for 1st delivered order • ${ref.refereeEmail}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminWalletManagementSection(
    allWallets: List<CustomerWallet>,
    allWalletTransactions: List<WalletTransaction>,
    customers: List<UserProfile>,
    onOpenAdjustDialog: (String, String) -> Unit
) {
    val customerById = remember(customers) { customers.associateBy { it.userId.ifBlank { it.id } } }
    val totalBalance = allWallets.sumOf { it.balance }
    val totalCredited = allWallets.sumOf { it.totalCredited }
    val totalDebited = allWallets.sumOf { it.totalDebited }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetricCard("Wallet Pool", "₹${totalBalance.toInt()}", Modifier.weight(1f))
                AdminMetricCard("Credited", "₹${totalCredited.toInt()}", Modifier.weight(1f))
                AdminMetricCard("Spent", "₹${totalDebited.toInt()}", Modifier.weight(1f))
            }
        }

        item {
            Text("Customer Wallets (${allWallets.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(allWallets.take(50), key = { it.userId.ifBlank { it.id } }) { w ->
            val uid = w.userId.ifBlank { w.id }
            val profile = customerById[uid]
            val name = profile?.displayName?.ifBlank { uid.take(8) } ?: "Customer (${uid.take(8)})"
            Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, fontWeight = FontWeight.Bold)
                        if (!profile?.email.isNullOrBlank()) {
                            Text(profile?.email.orEmpty(), style = MaterialTheme.typography.labelSmall)
                        }
                        Text(
                            "Spin ₹${w.spinRewardsTotal.toInt()} • Refer ₹${w.referralRewardsTotal.toInt()} • Spent ₹${w.totalDebited.toInt()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "₹${w.balance.toInt()}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = { onOpenAdjustDialog(uid, name) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_adjust_wallet_${uid.take(8)}")
                        ) {
                            Text("Adjust", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text("Recent Wallet Transactions (${allWalletTransactions.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(allWalletTransactions.take(40), key = { it.transactionId.ifBlank { it.id } }) { txn ->
            val isCredit = txn.direction == "CREDIT"
            Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(txn.descriptionEn, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${txn.type} • User ${txn.userId.take(8)} • ${formatTimestampShort(txn.createdAt?.seconds)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${if (isCredit) "+" else "-"}₹${txn.amount.toInt()}",
                        fontWeight = FontWeight.Bold,
                        color = if (isCredit) SuccessGreen else ErrorRed
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminMetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
        }
    }
}
