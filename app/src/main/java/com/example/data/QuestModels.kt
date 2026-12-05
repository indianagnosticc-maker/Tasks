package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PlayerSlot {
    P1_HOST,
    P2_GUEST,
}

enum class RoomStatus(val raw: String) {
    WAITING("waiting"),
    ACTIVE("active"),
    COMPLETED("completed");

    companion object {
        fun fromRaw(raw: String?): RoomStatus =
            entries.firstOrNull { it.raw == raw } ?: WAITING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "You",
    val activeRoomId: String = "",
    val totalStars: Long = 0L,
    val questsCompleted: Long = 0L,
    val soundEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class QuestRoom(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val guestUid: String? = null,
    val memberUids: List<String> = emptyList(),
    val taskIds: List<String> = emptyList(),
    val hostName: String = "You",
    val guestName: String = "Friend",
    val hostCompletedCount: Long = 0L,
    val guestCompletedCount: Long = 0L,
    val totalTaskGoal: Long = 5L,
    val rewardStars: Long = 50L,
    val rewardClaimed: Boolean = false,
    val collectedCoins: List<String> = emptyList(),
    val hostPosX: Double = DEFAULT_P1_X,
    val hostPosY: Double = DEFAULT_P1_Y,
    val guestPosX: Double = DEFAULT_P2_X,
    val guestPosY: Double = DEFAULT_P2_Y,
    val status: String = RoomStatus.WAITING.raw,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roomStatus: RoomStatus
        get() = RoomStatus.fromRaw(status)

    val hasJoinedFriend: Boolean
        get() = memberUids.size >= 2 && !guestUid.isNullOrBlank()

    companion object {
        const val DEFAULT_P1_X = 0.285
        const val DEFAULT_P1_Y = 0.775
        const val DEFAULT_P2_X = 0.360
        const val DEFAULT_P2_Y = 0.775
        const val DEFAULT_GOAL = 5L
        const val DEFAULT_REWARD_STARS = 50L
    }
}

@Keep
@IgnoreExtraProperties
data class QuestTask(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val hostUid: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val starReward: Long = 10L,
    val sortOrder: Long = 0L,
    val bonusLocked: Boolean = false,
    val completedByHost: Boolean = false,
    val completedByGuest: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class DefaultTaskTemplate(
    val docId: String,
    val title: String,
    val starReward: Long,
    val sortOrder: Long,
    val bonusLocked: Boolean = false,
)

object DefaultQuestTasks {
    val templates: List<DefaultTaskTemplate> = listOf(
        DefaultTaskTemplate("task_1", "Study for 30 mins", 10L, 0L, false),
        DefaultTaskTemplate("task_2", "Drink water", 10L, 1L, false),
        DefaultTaskTemplate("task_3", "Go outside", 10L, 2L, false),
        DefaultTaskTemplate("task_4", "Read a book", 10L, 3L, false),
        DefaultTaskTemplate("task_5", "Exercise", 10L, 4L, false),
        DefaultTaskTemplate("task_6", "Be productive!", 15L, 5L, true),
    )

    val defaultTaskIds: List<String> = templates.map { it.docId }
}
