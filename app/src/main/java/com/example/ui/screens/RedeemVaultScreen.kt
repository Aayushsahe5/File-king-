package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GameCatalog
import com.example.data.model.RedemptionRecord
import com.example.data.model.UnlockedItem
import com.example.data.model.UserProfile
import com.example.data.model.VaultItemSpec
import com.example.ui.theme.BorderCrimson
import com.example.ui.theme.BorderGold
import com.example.ui.theme.BrightAmber
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmberCharcoal
import com.example.ui.theme.ForgedSlate
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TournamentGold
import com.example.ui.viewmodel.UiState

@Composable
fun RedeemVaultScreen(
    profileState: UiState<UserProfile?>,
    redemptionsState: UiState<List<RedemptionRecord>>,
    unlockedItemsState: UiState<List<UnlockedItem>>,
    isBusy: Boolean,
    redeemError: String?,
    onSwitchRegion: (String) -> Unit,
    onSubmitRedeemCode: (String, String) -> Unit,
    onClearRedeemError: () -> Unit,
    onUnlockItem: (VaultItemSpec) -> Unit,
    onEquipFrame: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = (profileState as? UiState.Success)?.data
    val activeRegion = profile?.region ?: "IN"
    val userCoins = profile?.coins ?: 0L
    val selectedFrameId = profile?.selectedFrameId

    val claimedCodes = remember(redemptionsState) {
        when (redemptionsState) {
            is UiState.Success -> redemptionsState.data.map { it.code }.toSet()
            else -> emptySet()
        }
    }
    val unlockedIds = remember(unlockedItemsState) {
        when (unlockedItemsState) {
            is UiState.Success -> unlockedItemsState.data.map { it.itemId }.toSet()
            else -> emptySet()
        }
    }

    var codeInput by rememberSaveable { mutableStateOf("") }

    val regionalPromos = remember(activeRegion) {
        GameCatalog.promoCodes.filter { it.region == activeRegion || it.region == "ALL" }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize(),
    ) {
        // Region Selector + Redeem Mode Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = EmberCharcoal),
                border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(CrimsonPrimary, TournamentGold))),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = null,
                            tint = TournamentGold,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "INDIA & NEPAL REDEEM VAULT",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Redeem codes only — no real-money UPI or eSewa payments required. Switch region to unlock India (IN) or Nepal (NP) promo drops.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        RegionButton(
                            label = "🇮🇳  India (IN)",
                            selected = activeRegion == "IN",
                            enabled = !isBusy,
                            onClick = { onSwitchRegion("IN") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("region_in_button"),
                        )
                        RegionButton(
                            label = "🇳🇵  Nepal (NP)",
                            selected = activeRegion == "NP",
                            enabled = !isBusy,
                            onClick = { onSwitchRegion("NP") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("region_np_button"),
                        )
                    }
                }
            }
        }

        // Enter Redeem Code Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = EmberCharcoal),
                border = BorderStroke(1.dp, BorderGold.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "CLAIM PROMO CODE",
                        style = MaterialTheme.typography.titleMedium,
                        color = TournamentGold,
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = {
                            codeInput = it.uppercase()
                            if (redeemError != null) onClearRedeemError()
                        },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.redeem_code_hint)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.ConfirmationNumber,
                                contentDescription = null,
                                tint = TournamentGold,
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TournamentGold,
                            unfocusedBorderColor = BorderCrimson,
                            focusedContainerColor = ObsidianBg,
                            unfocusedContainerColor = ObsidianBg,
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("redeem_code_input"),
                    )

                    if (redeemError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = redeemError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { onSubmitRedeemCode(codeInput, activeRegion) },
                        enabled = !isBusy && codeInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("redeem_submit_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = TournamentGold,
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text("Claim Fire Coins", style = MaterialTheme.typography.labelLarge)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "ACTIVE ${if (activeRegion == "IN") "INDIA" else "NEPAL"} & GLOBAL CODES (TAP TO FILL)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        regionalPromos.forEach { promo ->
                            val isClaimed = promo.code in claimedCodes
                            Surface(
                                color = if (isClaimed) ForgedSlate.copy(alpha = 0.55f) else ForgedSlate,
                                border = BorderStroke(
                                    1.dp,
                                    if (isClaimed) SuccessEmerald.copy(alpha = 0.5f) else BorderCrimson,
                                ),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isClaimed) {
                                        codeInput = promo.code
                                        onClearRedeemError()
                                    },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = promo.code,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isClaimed) SuccessEmerald else BrightAmber,
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                color = ObsidianBg,
                                                shape = RoundedCornerShape(4.dp),
                                            ) {
                                                Text(
                                                    text = promo.region,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${promo.rewardTitle} • +${promo.coinsAwarded} Coins",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (isClaimed) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Claimed",
                                            tint = SuccessEmerald,
                                        )
                                    } else {
                                        Text(
                                            text = "USE",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CrimsonPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fire Coin Rewards Store
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp),
            ) {
                Text(
                    text = "REWARDS VAULT STORE",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.MonetizationOn,
                        contentDescription = null,
                        tint = TournamentGold,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$userCoins Coins",
                        style = MaterialTheme.typography.labelLarge,
                        color = BrightAmber,
                    )
                }
            }
        }

        items(GameCatalog.vaultItems, key = { it.itemId }) { item ->
            val owned = item.itemId in unlockedIds
            val isEquipped = selectedFrameId == item.itemId
            val canAfford = userCoins >= item.costCoins

            Card(
                colors = CardDefaults.cardColors(containerColor = EmberCharcoal),
                border = BorderStroke(1.dp, if (owned) TournamentGold.copy(alpha = 0.65f) else BorderCrimson),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = if (owned) TournamentGold else CrimsonPrimary,
                            modifier = Modifier.size(34.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                            )
                            Text(
                                text = "${item.category} • ${item.description}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    when {
                        owned && item.category == "FRAME" && !isEquipped -> {
                            OutlinedButton(
                                onClick = { onEquipFrame(item.itemId) },
                                enabled = !isBusy,
                                modifier = Modifier.height(44.dp),
                            ) {
                                Text("Equip", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        owned -> {
                            Surface(
                                color = SuccessEmerald.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, SuccessEmerald),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = if (isEquipped) "Equipped" else "Owned",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SuccessEmerald,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                        else -> {
                            Button(
                                onClick = { onUnlockItem(item) },
                                enabled = !isBusy && canAfford,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (canAfford) TournamentGold else ForgedSlate,
                                    contentColor = if (canAfford) ObsidianBg else MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("unlock_item_${item.itemId}"),
                            ) {
                                if (!canAfford) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = "${item.costCoins}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Claimed Redemption History
        item {
            Text(
                text = "CLAIMED REDEEM HISTORY",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp),
            )
        }

        when (redemptionsState) {
            is UiState.Loading -> {
                item {
                    CircularProgressIndicator(color = TournamentGold)
                }
            }
            is UiState.Error -> {
                item {
                    Text(
                        text = redemptionsState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            is UiState.Success -> {
                val list = redemptionsState.data
                if (list.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = EmberCharcoal),
                            border = BorderStroke(1.dp, BorderCrimson),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 840.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(16.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CardGiftcard,
                                    contentDescription = null,
                                    tint = TournamentGold,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "No codes claimed yet. Tap any India or Nepal promo code above to get started!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(list, key = { it.code }) { rec ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = EmberCharcoal),
                            border = BorderStroke(1.dp, BorderCrimson),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 840.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                            ) {
                                Column {
                                    Text(
                                        text = "${rec.code} • ${rec.region}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = BrightAmber,
                                    )
                                    Text(
                                        text = "${rec.rewardTitle} (${rec.serviceTag})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "+${rec.coinsAwarded} Coins",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SuccessEmerald,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RegionButton(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) TournamentGold else ForgedSlate,
            contentColor = if (selected) ObsidianBg else Color.White,
        ),
        border = BorderStroke(1.dp, if (selected) BrightAmber else BorderCrimson),
        shape = MaterialTheme.shapes.small,
        modifier = modifier.height(48.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}
