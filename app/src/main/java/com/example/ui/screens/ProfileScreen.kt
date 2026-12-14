package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.GameCatalog
import com.example.data.model.GameScore
import com.example.data.model.UnlockedItem
import com.example.data.model.UserProfile
import com.example.ui.theme.BorderCrimson
import com.example.ui.theme.BrightAmber
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmberCharcoal
import com.example.ui.theme.ForgedSlate
import com.example.ui.theme.TournamentGold
import com.example.ui.viewmodel.UiState

@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    scoresState: UiState<List<GameScore>>,
    unlockedItemsState: UiState<List<UnlockedItem>>,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = (profileState as? UiState.Success)?.data
    val scores = (scoresState as? UiState.Success)?.data ?: emptyList()
    val unlockedItems = (unlockedItemsState as? UiState.Success)?.data ?: emptyList()

    val scoresByGameId = remember(scores) { scores.associateBy { it.gameId } }
    val totalMatches = remember(scores) { scores.sumOf { it.gamesPlayed } }
    val hasVipPass = remember(unlockedItems) { unlockedItems.any { it.itemId == "vip_fire_pass" } }

    val frameBrush = when (profile?.selectedFrameId) {
        "frame_gold_phoenix" -> Brush.linearGradient(listOf(BrightAmber, TournamentGold, Color.White))
        "frame_crimson_crown" -> Brush.linearGradient(listOf(CrimsonPrimary, TournamentGold, CrimsonPrimary))
        else -> Brush.linearGradient(listOf(BorderCrimson, CrimsonPrimary))
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize(),
    ) {
        // Player Profile Header Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = EmberCharcoal),
                border = BorderStroke(1.dp, BorderCrimson),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(frameBrush)
                            .padding(4.dp),
                    ) {
                        if (!profile?.photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = profile.photoUrl,
                                contentDescription = profile.displayName.ifBlank { "Player avatar" },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.ic_hub_emblem),
                                contentDescription = "Player avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = profile?.displayName?.ifBlank { "Fire Player" } ?: "Fire Player",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                        )
                        if (hasVipPass) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "VIP Pass",
                                tint = TournamentGold,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    if (!profile?.email.isNullOrBlank()) {
                        Text(
                            text = profile.email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = CrimsonPrimary.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, CrimsonPrimary),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = "RANK: ${GameCatalog.rankForXp(profile?.totalXp ?: 0L).uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrightAmber,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                        Surface(
                            color = ForgedSlate,
                            border = BorderStroke(1.dp, TournamentGold.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = if ((profile?.region ?: "IN") == "IN") "🇮🇳 INDIA" else "🇳🇵 NEPAL",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }

        // Stats Summary Row
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp),
            ) {
                StatPillCard(
                    icon = Icons.Default.MonetizationOn,
                    value = "${profile?.coins ?: 0L}",
                    label = "Fire Coins",
                    modifier = Modifier.weight(1f),
                )
                StatPillCard(
                    icon = Icons.Default.Bolt,
                    value = "${profile?.totalXp ?: 0L}",
                    label = "Esports XP",
                    modifier = Modifier.weight(1f),
                )
                StatPillCard(
                    icon = Icons.Default.SportsEsports,
                    value = "$totalMatches",
                    label = "Matches",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Mini-Game Leaderboard / Personal Bests
        item {
            Text(
                text = "PERSONAL BEST SCORES",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp),
            )
        }

        items(GameCatalog.miniGames, key = { it.id }) { game ->
            val record = scoresByGameId[game.id]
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = TournamentGold,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = game.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                            )
                            Text(
                                text = "${record?.gamesPlayed ?: 0L} matches • ${record?.coinsEarned ?: 0L} coins earned",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = "${record?.bestScore ?: 0L}",
                        style = MaterialTheme.typography.titleLarge,
                        color = BrightAmber,
                    )
                }
            }
        }

        // Sign Out Action
        item {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonPrimary),
                border = BorderStroke(1.dp, CrimsonPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)
                    .height(52.dp)
                    .testTag("sign_out_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.sign_out),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun StatPillCard(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = EmberCharcoal),
        border = BorderStroke(1.dp, BorderCrimson),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TournamentGold,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
