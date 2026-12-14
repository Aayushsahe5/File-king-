package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val region: String = "IN",
    val coins: Long = 0L,
    val totalXp: Long = 0L,
    val selectedFrameId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GameScore(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val gameId: String = "",
    val gameTitle: String = "",
    val bestScore: Long = 0L,
    val gamesPlayed: Long = 0L,
    val coinsEarned: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val lastPlayedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RedemptionRecord(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val code: String = "",
    val region: String = "IN",
    val rewardTitle: String = "",
    val serviceTag: String = "",
    val coinsAwarded: Long = 0L,
    @ServerTimestamp val redeemedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UnlockedItem(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val itemId: String = "",
    val title: String = "",
    val category: String = "FRAME",
    val costCoins: Long = 0L,
    @ServerTimestamp val unlockedAt: Timestamp? = null,
)

enum class GameCategory(val label: String) {
    ALL("All"),
    ACTION("Action"),
    RACING("Racing"),
    ARCADE("Arcade"),
    PUZZLE("Puzzle"),
}

data class MiniGameSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: GameCategory,
    val rating: String,
    val badge: String,
    @DrawableRes val coverRes: Int,
)

data class PromoCodeSpec(
    val code: String,
    val region: String, // "IN", "NP", or "ALL"
    val rewardTitle: String,
    val serviceTag: String,
    val coinsAwarded: Long,
    val description: String,
)

data class VaultItemSpec(
    val itemId: String,
    val title: String,
    val category: String, // "FRAME", "VIP", "BADGE"
    val costCoins: Long,
    val description: String,
)

data class GameRewardSummary(
    val gameTitle: String,
    val score: Long,
    val isNewBest: Boolean,
    val coinsEarned: Long,
    val xpEarned: Long,
)

data class PromoRedeemOutcome(
    val code: String,
    val rewardTitle: String,
    val coinsAwarded: Long,
)
