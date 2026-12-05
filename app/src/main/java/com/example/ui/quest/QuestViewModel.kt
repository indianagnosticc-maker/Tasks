package com.example.ui.quest

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.RetroSoundEngine
import com.example.data.PlayerSlot
import com.example.data.QuestRepository
import com.example.data.QuestRoom
import com.example.data.QuestTask
import com.example.data.RoomStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QuestSessionData(
    val profile: UserProfile,
    val room: QuestRoom,
    val tasks: List<QuestTask>,
) {
    val mainTasks: List<QuestTask> get() = tasks.filter { !it.bonusLocked }
    val bonusTasks: List<QuestTask> get() = tasks.filter { it.bonusLocked }

    /**
     * Unique tasks completed by either You or Friend combined toward the shared daily goal.
     */
    val combinedMainCompleted: Int
        get() = mainTasks.count { it.completedByHost || it.completedByGuest }

    val hostMainCompleted: Int
        get() = mainTasks.count { it.completedByHost }

    val guestMainCompleted: Int
        get() = mainTasks.count { it.completedByGuest }

    val goalCount: Int
        get() = room.totalTaskGoal.toInt().coerceAtLeast(1)

    val bonusUnlocked: Boolean
        get() = combinedMainCompleted >= goalCount

    val unlockedTaskCount: Int
        get() = if (bonusUnlocked) tasks.size else mainTasks.size

    val rewardReadyToClaim: Boolean
        get() = bonusUnlocked && !room.rewardClaimed && room.roomStatus != RoomStatus.COMPLETED
}

sealed interface QuestEffect {
    data class ToastMessage(val text: String) : QuestEffect
    data class TaskCelebrated(val isP1: Boolean, val rewardText: String) : QuestEffect
    data object ShowVictoryDialog : QuestEffect
    data object ResetWorldPositions : QuestEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
class QuestViewModel(
    private val repository: QuestRepository,
    private val currentUserId: String,
    private val initialDisplayName: String?,
    val soundEngine: RetroSoundEngine = RetroSoundEngine(),
) : ViewModel() {

    private val _initError = MutableStateFlow<String?>(null)
    private val _activeRoomId = MutableStateFlow<String?>(null)
    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // For solo Pass & Play when waiting for a friend to join the room
    private val _soloControlSlot = MutableStateFlow(PlayerSlot.P1_HOST)
    val soloControlSlot: StateFlow<PlayerSlot> = _soloControlSlot.asStateFlow()

    private val _effects = MutableSharedFlow<QuestEffect>(extraBufferCapacity = 16)
    val effects: SharedFlow<QuestEffect> = _effects.asSharedFlow()

    private var hasNotifiedBonusUnlock = false

    val sessionState: StateFlow<UiState<QuestSessionData>> = combine(
        _initError,
        _activeRoomId,
    ) { err, roomId -> err to roomId }
        .flatMapLatest { (err, roomId) ->
            if (err != null) {
                flowOf<UiState<QuestSessionData>>(UiState.Error(err))
            } else if (roomId.isNullOrBlank()) {
                flowOf<UiState<QuestSessionData>>(UiState.Loading)
            } else {
                combine(
                    repository.observeUserProfile(currentUserId),
                    repository.observeRoom(roomId),
                    repository.observeTasks(roomId),
                ) { profile, room, tasks ->
                    if (profile != null && room != null) {
                        soundEngine.enabled = profile.soundEnabled
                        UiState.Success(QuestSessionData(profile, room, tasks))
                    } else {
                        UiState.Loading
                    }
                }.catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing quest session", rootError)
                    emit(UiState.Error(rootError.localizedMessage ?: "Failed to sync quest data."))
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    init {
        initializeSession()
    }

    fun initializeSession() {
        viewModelScope.launch {
            _initError.value = null
            repository.ensureInitialized(initialDisplayName)
                .onSuccess { roomId ->
                    _activeRoomId.value = roomId
                }
                .onFailure { e ->
                    _initError.value = e.localizedMessage ?: "Unable to connect to Daily Quest."
                }
        }
    }

    fun activeSlotFor(room: QuestRoom): PlayerSlot {
        return when {
            room.hasJoinedFriend && room.guestUid == currentUserId -> PlayerSlot.P2_GUEST
            room.hasJoinedFriend -> PlayerSlot.P1_HOST
            else -> _soloControlSlot.value
        }
    }

    fun setSoloControlSlot(slot: PlayerSlot) {
        _soloControlSlot.value = slot
    }

    fun isHost(room: QuestRoom): Boolean = room.hostUid == currentUserId

    fun onToggleTask(session: QuestSessionData, task: QuestTask, lockedWarning: String) {
        val room = session.room
        if (task.bonusLocked && !session.bonusUnlocked) {
            _effects.tryEmit(QuestEffect.ToastMessage(lockedWarning))
            return
        }
        if (room.roomStatus == RoomStatus.COMPLETED) {
            _effects.tryEmit(QuestEffect.ToastMessage("Quest complete! Tap refresh to start a new day."))
            return
        }

        val slot = activeSlotFor(room)
        val currentlyChecked = if (slot == PlayerSlot.P1_HOST) task.completedByHost else task.completedByGuest
        val nextChecked = !currentlyChecked

        val nextSlotCount = session.mainTasks.count { t ->
            if (t.id == task.id) nextChecked
            else if (slot == PlayerSlot.P1_HOST) t.completedByHost else t.completedByGuest
        }.toLong()

        val nextCombinedCount = session.mainTasks.count { t ->
            if (t.id == task.id) {
                val h = if (slot == PlayerSlot.P1_HOST) nextChecked else t.completedByHost
                val g = if (slot == PlayerSlot.P2_GUEST) nextChecked else t.completedByGuest
                h || g
            } else {
                t.completedByHost || t.completedByGuest
            }
        }

        val justUnlockedBonus = !session.bonusUnlocked && nextCombinedCount >= session.goalCount
        val starDelta = if (nextChecked) task.starReward else -task.starReward

        if (nextChecked) {
            if (justUnlockedBonus && !hasNotifiedBonusUnlock) {
                hasNotifiedBonusUnlock = true
                soundEngine.playBonusUnlock()
            } else {
                soundEngine.playTaskComplete()
            }
            _effects.tryEmit(
                QuestEffect.TaskCelebrated(
                    isP1 = slot == PlayerSlot.P1_HOST,
                    rewardText = "+${task.starReward} ★",
                )
            )
        } else {
            soundEngine.playTaskUncheck()
        }

        viewModelScope.launch {
            repository.toggleTask(
                room = room,
                task = task,
                targetSlot = slot,
                newCompleted = nextChecked,
                newSlotCompletedCount = nextSlotCount,
                starDeltaForCurrentUser = starDelta,
            ).onFailure { e ->
                _effects.tryEmit(QuestEffect.ToastMessage(e.localizedMessage ?: "Could not update task."))
            }
        }
    }

    fun onCoinCollected(room: QuestRoom, coinId: String) {
        if (coinId in room.collectedCoins) return
        soundEngine.playCoin()
        viewModelScope.launch {
            repository.collectCoin(room, coinId)
        }
    }

    fun onSyncPlayerPosition(room: QuestRoom, normX: Float, normY: Float) {
        val slot = activeSlotFor(room)
        viewModelScope.launch {
            repository.updatePlayerPosition(room, slot, normX.toDouble(), normY.toDouble())
        }
    }

    fun onCastlePortalReached(session: QuestSessionData) {
        if (session.bonusUnlocked) {
            soundEngine.playVictory()
            _effects.tryEmit(QuestEffect.ShowVictoryDialog)
        } else {
            val remaining = (session.goalCount - session.combinedMainCompleted).coerceAtLeast(1)
            _effects.tryEmit(
                QuestEffect.ToastMessage("You made it! Complete $remaining more task${if (remaining > 1) "s" else ""} to unlock +${session.room.rewardStars}★!")
            )
        }
    }

    fun onClaimReward(room: QuestRoom) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.claimQuestReward(room)
                .onSuccess {
                    soundEngine.playVictory()
                    _effects.tryEmit(QuestEffect.ToastMessage("Claimed +${room.rewardStars} ★ (Both)!"))
                }
                .onFailure { e ->
                    _effects.tryEmit(QuestEffect.ToastMessage(e.localizedMessage ?: "Failed to claim reward."))
                }
            _isBusy.value = false
        }
    }

    fun onResetQuest(session: QuestSessionData) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.resetDailyQuest(session.room, session.tasks)
                .onSuccess {
                    hasNotifiedBonusUnlock = false
                    _effects.tryEmit(QuestEffect.ResetWorldPositions)
                    _effects.tryEmit(QuestEffect.ToastMessage("Fresh Daily Quest started!"))
                }
                .onFailure { e ->
                    _effects.tryEmit(QuestEffect.ToastMessage(e.localizedMessage ?: "Only the host can reset."))
                }
            _isBusy.value = false
        }
    }

    fun onAddCustomTask(session: QuestSessionData, title: String, reward: Long, onAdded: () -> Unit) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            val nextOrder = (session.tasks.maxOfOrNull { it.sortOrder } ?: 5L) + 1L
            repository.addCustomTask(session.room, clean, reward, nextOrder)
                .onSuccess {
                    soundEngine.playTaskComplete()
                    _effects.tryEmit(QuestEffect.ToastMessage("Added \"$clean\"!"))
                    onAdded()
                }
                .onFailure { e ->
                    _effects.tryEmit(QuestEffect.ToastMessage(e.localizedMessage ?: "Could not add task."))
                }
            _isBusy.value = false
        }
    }

    fun onDeleteCustomTask(room: QuestRoom, taskId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteCustomTask(room, taskId)
                .onSuccess {
                    _effects.tryEmit(QuestEffect.ToastMessage("Task removed."))
                }
                .onFailure { e ->
                    _effects.tryEmit(QuestEffect.ToastMessage(e.localizedMessage ?: "Could not delete task."))
                }
            _isBusy.value = false
        }
    }

    fun onJoinRoom(rawCode: String, displayName: String, onJoined: () -> Unit) {
        val code = rawCode.trim().uppercase()
        if (!repository.isValidRoomCode(code)) {
            _effects.tryEmit(QuestEffect.ToastMessage("Enter a valid 6-letter room code."))
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.joinRoomByCode(code, displayName)
                .onSuccess { joinedId ->
                    _activeRoomId.value = joinedId
                    soundEngine.playBonusUnlock()
                    _effects.tryEmit(QuestEffect.ToastMessage("Joined room $joinedId!"))
                    onJoined()
                }
                .onFailure { e ->
                    _effects.tryEmit(QuestEffect.ToastMessage(e.localizedMessage ?: "Room not found or full."))
                }
            _isBusy.value = false
        }
    }

    fun onStartOwnRoom(displayName: String, onCreated: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createNewOwnRoom(displayName)
                .onSuccess { newId ->
                    _activeRoomId.value = newId
                    _soloControlSlot.value = PlayerSlot.P1_HOST
                    hasNotifiedBonusUnlock = false
                    _effects.tryEmit(QuestEffect.ResetWorldPositions)
                    _effects.tryEmit(QuestEffect.ToastMessage("Created room $newId!"))
                    onCreated()
                }
                .onFailure { e ->
                    _effects.tryEmit(QuestEffect.ToastMessage(e.localizedMessage ?: "Could not create room."))
                }
            _isBusy.value = false
        }
    }

    fun onToggleSound(currentEnabled: Boolean) {
        val next = !currentEnabled
        soundEngine.enabled = next
        if (next) soundEngine.playCoin()
        viewModelScope.launch {
            repository.updateSoundPreference(next)
        }
    }

    private companion object {
        const val TAG = "QuestVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
