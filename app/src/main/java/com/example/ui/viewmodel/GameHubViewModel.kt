package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.GameCatalog
import com.example.data.model.GameCategory
import com.example.data.model.GameRewardSummary
import com.example.data.model.GameScore
import com.example.data.model.MiniGameSpec
import com.example.data.model.RedemptionRecord
import com.example.data.model.UnlockedItem
import com.example.data.model.UserProfile
import com.example.data.model.VaultItemSpec
import com.example.data.repository.GameHubRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameHubViewModel(
    private val repository: GameHubRepository,
    private val currentUserId: String,
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .asUiState("Failed to load player profile")

    val scoresState: StateFlow<UiState<List<GameScore>>> = repository.observeGameScores(currentUserId)
        .asUiState("Failed to load game scores")

    val redemptionsState: StateFlow<UiState<List<RedemptionRecord>>> = repository.observeRedemptions(currentUserId)
        .asUiState("Failed to load redemption history")

    val unlockedItemsState: StateFlow<UiState<List<UnlockedItem>>> = repository.observeUnlockedItems(currentUserId)
        .asUiState("Failed to load unlocked rewards")

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow(GameCategory.ALL)
    val selectedCategory: StateFlow<GameCategory> = _selectedCategory.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _redeemError = MutableStateFlow<String?>(null)
    val redeemError: StateFlow<String?> = _redeemError.asStateFlow()

    private var failedAttempts = 0
    private var cooldownUntilMs = 0L

    init {
        Firebase.auth.currentUser?.let { user ->
            if (user.uid == currentUserId) {
                ensureProfile(user)
            }
        }
    }

    fun ensureProfile(user: FirebaseUser) {
        viewModelScope.launch {
            repository.ensureUserProfile(user).onFailure { err ->
                Log.w(TAG, "Profile initialization warning: ${err.message}")
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: GameCategory) {
        _selectedCategory.value = category
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun clearRedeemError() {
        _redeemError.value = null
    }

    fun switchRegion(region: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateRegion(region)
                .onSuccess {
                    val label = if (region == "IN") "India (IN)" else "Nepal (NP)"
                    _feedbackMessage.value = "Region updated to $label"
                    _redeemError.value = null
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Unable to update region"
                }
            _isBusy.value = false
        }
    }

    fun equipFrame(frameId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.equipFrame(frameId)
                .onSuccess {
                    _feedbackMessage.value = "Profile frame equipped!"
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Failed to equip frame"
                }
            _isBusy.value = false
        }
    }

    suspend fun submitGameScore(game: MiniGameSpec, score: Long): Result<GameRewardSummary> {
        val result = repository.recordGameResult(game, score)
        result.onFailure { err ->
            _feedbackMessage.value = err.localizedMessage ?: "Failed to sync score to cloud"
        }
        return result
    }

    fun submitRedeemCode(rawCode: String, currentRegion: String) {
        val now = System.currentTimeMillis()
        if (now < cooldownUntilMs) {
            val waitSec = ((cooldownUntilMs - now) / 1000L).coerceAtLeast(1L)
            _redeemError.value = "Too many invalid attempts. Please wait ${waitSec}s before trying again."
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            _redeemError.value = null
            val result = repository.redeemPromoCode(rawCode, currentRegion)
            result
                .onSuccess { outcome ->
                    failedAttempts = 0
                    cooldownUntilMs = 0L
                    _feedbackMessage.value = "Claimed ${outcome.code}: +${outcome.coinsAwarded} Fire Coins!"
                }
                .onFailure { err ->
                    val isInvalidCode = GameCatalog.findPromoCode(rawCode) == null
                    if (isInvalidCode) {
                        failedAttempts++
                        if (failedAttempts >= 3) {
                            cooldownUntilMs = System.currentTimeMillis() + 20_000L
                            failedAttempts = 0
                        }
                    }
                    _redeemError.value = err.localizedMessage ?: "Redeem failed. Please check the code."
                }
            _isBusy.value = false
        }
    }

    fun unlockVaultItem(item: VaultItemSpec) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.unlockVaultItem(item)
                .onSuccess {
                    _feedbackMessage.value = "Unlocked ${item.title}!"
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Unable to unlock item"
                }
            _isBusy.value = false
        }
    }

    private fun <T> Flow<T>.asUiState(fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackError, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private companion object {
        const val TAG = "GameHubVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
