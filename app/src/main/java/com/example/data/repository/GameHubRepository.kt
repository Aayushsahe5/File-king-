package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.GameCatalog
import com.example.data.model.GameRewardSummary
import com.example.data.model.GameScore
import com.example.data.model.MiniGameSpec
import com.example.data.model.PromoRedeemOutcome
import com.example.data.model.RedemptionRecord
import com.example.data.model.UnlockedItem
import com.example.data.model.UserProfile
import com.example.data.model.VaultItemSpec
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.max

class GameHubRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeGameScores(userId: String): Flow<List<GameScore>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/scores"
        emitAll(
            db.collection("users").document(userId).collection("scores")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(GameScore::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRedemptions(userId: String): Flow<List<RedemptionRecord>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/redemptions"
        emitAll(
            db.collection("users").document(userId).collection("redemptions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RedemptionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.redeemedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUnlockedItems(userId: String): Flow<List<UnlockedItem>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/unlocked_items"
        emitAll(
            db.collection("users").document(userId).collection("unlocked_items")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UnlockedItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val docPath = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Authenticated user mismatch" }
            val userRef = db.collection("users").document(uid)
            val safeName = (user.displayName?.trim().takeUnless { it.isNullOrBlank() } ?: "Fire Player").take(80)
            val safeEmail = (user.email ?: "").take(160)
            val safePhoto = user.photoUrl?.toString()?.take(500)

            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                if (!snap.exists()) {
                    val createPayload = mutableMapOf<String, Any>(
                        "userId" to uid,
                        "displayName" to safeName,
                        "email" to safeEmail,
                        "region" to "IN",
                        "coins" to 150L,
                        "totalXp" to 50L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    if (!safePhoto.isNullOrBlank()) {
                        createPayload["photoUrl"] = safePhoto
                    }
                    tx.set(userRef, createPayload)
                } else {
                    val updatePayload = mutableMapOf<String, Any>(
                        "displayName" to safeName,
                        "email" to safeEmail,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    if (!safePhoto.isNullOrBlank()) {
                        updatePayload["photoUrl"] = safePhoto
                    }
                    tx.update(userRef, updatePayload)
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRegion(region: String): Result<Unit> {
        val normalized = region.trim().uppercase()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            require(normalized == "IN" || normalized == "NP") { "Region must be IN or NP" }
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "region" to normalized,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun equipFrame(frameId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            require(frameId.isNotBlank() && frameId.length <= 64) { "Invalid frame ID" }
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "selectedFrameId" to frameId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordGameResult(game: MiniGameSpec, score: Long): Result<GameRewardSummary> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scores/${game.id}"
        return try {
            val clampedScore = score.coerceIn(0L, 100_000_000L)
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val scoreRef = userRef.collection("scores").document(game.id)
            docPath = scoreRef.path

            val coinsEarned = if (clampedScore > 0L) max(10L, clampedScore / 8L).coerceAtMost(500L) else 5L
            val xpEarned = if (clampedScore > 0L) max(15L, clampedScore / 4L).coerceAtMost(1000L) else 10L

            val isNewBest = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val scoreSnap = tx.get(scoreRef)

                val currentCoins = userSnap.getLong("coins") ?: 0L
                val currentXp = userSnap.getLong("totalXp") ?: 0L
                val nextCoins = (currentCoins + coinsEarned).coerceAtMost(10_000_000L)
                val nextXp = (currentXp + xpEarned).coerceAtMost(10_000_000L)

                if (userSnap.exists()) {
                    tx.update(
                        userRef,
                        mapOf(
                            "coins" to nextCoins,
                            "totalXp" to nextXp,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    tx.set(
                        userRef,
                        mapOf(
                            "userId" to uid,
                            "displayName" to (auth.currentUser?.displayName?.take(80) ?: "Fire Player"),
                            "region" to "IN",
                            "coins" to nextCoins,
                            "totalXp" to nextXp,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                val previousBest = if (scoreSnap.exists()) scoreSnap.getLong("bestScore") ?: 0L else 0L
                val previousGames = if (scoreSnap.exists()) scoreSnap.getLong("gamesPlayed") ?: 0L else 0L
                val previousCoins = if (scoreSnap.exists()) scoreSnap.getLong("coinsEarned") ?: 0L else 0L
                val beatBest = clampedScore > previousBest
                val nextBest = max(previousBest, clampedScore)

                if (!scoreSnap.exists()) {
                    tx.set(
                        scoreRef,
                        mapOf(
                            "userId" to uid,
                            "gameId" to game.id,
                            "gameTitle" to game.title.take(80),
                            "bestScore" to nextBest,
                            "gamesPlayed" to 1L,
                            "coinsEarned" to coinsEarned,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "lastPlayedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    tx.update(
                        scoreRef,
                        mapOf(
                            "gameTitle" to game.title.take(80),
                            "bestScore" to nextBest,
                            "gamesPlayed" to (previousGames + 1L).coerceAtMost(1_000_000L),
                            "coinsEarned" to (previousCoins + coinsEarned).coerceAtMost(10_000_000L),
                            "lastPlayedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                beatBest
            }.await()

            Result.success(
                GameRewardSummary(
                    gameTitle = game.title,
                    score = clampedScore,
                    isNewBest = isNewBest,
                    coinsEarned = coinsEarned,
                    xpEarned = xpEarned,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun redeemPromoCode(rawCode: String, activeRegion: String): Result<PromoRedeemOutcome> {
        val code = rawCode.trim().uppercase()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/redemptions/$code"
        return try {
            require(code.length in 3..32 && code.matches(Regex("^[A-Z0-9_\\-]+$"))) {
                "Enter a valid code (letters, numbers, or dashes)."
            }
            val promo = GameCatalog.findPromoCode(code)
                ?: return Result.failure(IllegalArgumentException("Promo code not recognized. Try an active India or Nepal code below."))

            if (promo.region != "ALL" && promo.region != activeRegion) {
                val needed = if (promo.region == "IN") "India (IN)" else "Nepal (NP)"
                return Result.failure(IllegalArgumentException("Switch your region to $needed to claim ${promo.code}."))
            }

            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val redemptionRef = userRef.collection("redemptions").document(promo.code)
            docPath = redemptionRef.path

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val existingRedemption = tx.get(redemptionRef)
                if (existingRedemption.exists()) {
                    throw IllegalStateException("Code ${promo.code} has already been claimed on your account.")
                }

                val currentCoins = userSnap.getLong("coins") ?: 0L
                val currentXp = userSnap.getLong("totalXp") ?: 0L
                val nextCoins = (currentCoins + promo.coinsAwarded).coerceAtMost(10_000_000L)
                val nextXp = (currentXp + 100L).coerceAtMost(10_000_000L)

                if (userSnap.exists()) {
                    tx.update(
                        userRef,
                        mapOf(
                            "coins" to nextCoins,
                            "totalXp" to nextXp,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    tx.set(
                        userRef,
                        mapOf(
                            "userId" to uid,
                            "displayName" to (auth.currentUser?.displayName?.take(80) ?: "Fire Player"),
                            "region" to activeRegion,
                            "coins" to nextCoins,
                            "totalXp" to nextXp,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                tx.set(
                    redemptionRef,
                    mapOf(
                        "userId" to uid,
                        "code" to promo.code,
                        "region" to promo.region,
                        "rewardTitle" to promo.rewardTitle.take(100),
                        "serviceTag" to promo.serviceTag.take(40),
                        "coinsAwarded" to promo.coinsAwarded,
                        "redeemedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()

            Result.success(
                PromoRedeemOutcome(
                    code = promo.code,
                    rewardTitle = promo.rewardTitle,
                    coinsAwarded = promo.coinsAwarded,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun unlockVaultItem(item: VaultItemSpec): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/unlocked_items/${item.itemId}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val itemRef = userRef.collection("unlocked_items").document(item.itemId)
            docPath = itemRef.path

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val existingItem = tx.get(itemRef)
                if (existingItem.exists()) {
                    throw IllegalStateException("${item.title} is already unlocked.")
                }
                val currentCoins = userSnap.getLong("coins") ?: 0L
                if (currentCoins < item.costCoins) {
                    throw IllegalStateException("Need ${item.costCoins - currentCoins} more Fire Coins to unlock ${item.title}.")
                }

                val updateMap = mutableMapOf<String, Any>(
                    "coins" to (currentCoins - item.costCoins),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (item.category == "FRAME") {
                    updateMap["selectedFrameId"] = item.itemId
                }
                tx.update(userRef, updateMap)

                tx.set(
                    itemRef,
                    mapOf(
                        "userId" to uid,
                        "itemId" to item.itemId,
                        "title" to item.title.take(80),
                        "category" to item.category,
                        "costCoins" to item.costCoins,
                        "unlockedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
