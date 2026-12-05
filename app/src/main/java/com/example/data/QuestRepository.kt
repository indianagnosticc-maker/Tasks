package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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
import java.security.SecureRandom

class QuestRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val random = SecureRandom()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun sanitizeName(raw: String?, fallback: String, maxLen: Int): String {
        val trimmed = raw?.trim().orEmpty()
        return if (trimmed.isEmpty()) fallback else trimmed.take(maxLen)
    }

    private fun generateRoomCode(): String {
        val sb = StringBuilder(ROOM_CODE_LENGTH)
        repeat(ROOM_CODE_LENGTH) {
            sb.append(ROOM_CODE_ALPHABET[random.nextInt(ROOM_CODE_ALPHABET.length)])
        }
        return sb.toString()
    }

    fun isValidRoomCode(code: String): Boolean =
        ROOM_CODE_REGEX.matches(code)

    /**
     * Ensures the signed-in user has a profile document and an active quest room.
     * If none exists, creates the user's own room + 6 default tasks atomically in a WriteBatch.
     */
    suspend fun ensureInitialized(defaultDisplayName: String?): Result<String> {
        var activePath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userRef = db.collection(COL_USERS).document(uid)
            activePath = userRef.path
            val userSnap = userRef.get().await()

            if (userSnap.exists()) {
                val existingRoomId = userSnap.getString("activeRoomId").orEmpty()
                if (isValidRoomCode(existingRoomId)) {
                    val roomSnap = try {
                        db.collection(COL_ROOMS).document(existingRoomId).get().await()
                    } catch (_: Exception) {
                        null
                    }
                    if (roomSnap != null && roomSnap.exists()) {
                        return Result.success(existingRoomId)
                    }
                }
            }

            val cleanName = sanitizeName(defaultDisplayName?.substringBefore(" "), "You", 30)
            val newRoomId = createFreshRoomInternal(uid, cleanName, userSnap.exists())
            Result.success(newRoomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, activePath)
            Result.failure(e)
        }
    }

    private suspend fun createFreshRoomInternal(
        uid: String,
        hostName: String,
        profileExists: Boolean,
    ): String {
        var roomId = generateRoomCode()
        repeat(4) {
            val probe = runCatching { db.collection(COL_ROOMS).document(roomId).get().await() }.getOrNull()
            if (probe == null || !probe.exists()) return@repeat
            roomId = generateRoomCode()
        }

        val batch = db.batch()
        val roomRef = db.collection(COL_ROOMS).document(roomId)
        val userRef = db.collection(COL_USERS).document(uid)

        val roomPayload = mapOf(
            "hostUid" to uid,
            "memberUids" to listOf(uid),
            "taskIds" to DefaultQuestTasks.defaultTaskIds,
            "hostName" to sanitizeName(hostName, "You", 30),
            "guestName" to "Friend",
            "hostCompletedCount" to 0L,
            "guestCompletedCount" to 0L,
            "totalTaskGoal" to QuestRoom.DEFAULT_GOAL,
            "rewardStars" to QuestRoom.DEFAULT_REWARD_STARS,
            "rewardClaimed" to false,
            "collectedCoins" to emptyList<String>(),
            "hostPosX" to QuestRoom.DEFAULT_P1_X,
            "hostPosY" to QuestRoom.DEFAULT_P1_Y,
            "guestPosX" to QuestRoom.DEFAULT_P2_X,
            "guestPosY" to QuestRoom.DEFAULT_P2_Y,
            "status" to RoomStatus.WAITING.raw,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        batch.set(roomRef, roomPayload)

        for (tpl in DefaultQuestTasks.templates) {
            val taskRef = roomRef.collection(COL_TASKS).document(tpl.docId)
            val taskPayload = mapOf(
                "roomId" to roomId,
                "hostUid" to uid,
                "memberUids" to listOf(uid),
                "title" to tpl.title,
                "starReward" to tpl.starReward,
                "sortOrder" to tpl.sortOrder,
                "bonusLocked" to tpl.bonusLocked,
                "completedByHost" to false,
                "completedByGuest" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            batch.set(taskRef, taskPayload)
        }

        if (profileExists) {
            batch.update(
                userRef,
                mapOf(
                    "activeRoomId" to roomId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        } else {
            val profilePayload = mapOf(
                "userId" to uid,
                "displayName" to sanitizeName(hostName, "You", 40),
                "activeRoomId" to roomId,
                "totalStars" to 0L,
                "questsCompleted" to 0L,
                "soundEnabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            batch.set(userRef, profilePayload)
        }

        batch.commit().await()
        return roomId
    }

    suspend fun createNewOwnRoom(hostName: String): Result<String> {
        return try {
            val uid = requireUserId()
            val userSnap = db.collection(COL_USERS).document(uid).get().await()
            val roomId = createFreshRoomInternal(uid, hostName, userSnap.exists())
            Result.success(roomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, COL_ROOMS)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile observation." }
        val path = "$COL_USERS/$uid"
        emitAll(
            db.collection(COL_USERS).document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeRoom(roomId: String): Flow<QuestRoom?> = flow {
        val uid = requireUserId()
        require(isValidRoomCode(roomId)) { "Invalid room code: $roomId" }
        val path = "$COL_ROOMS/$roomId"
        emitAll(
            db.collection(COL_ROOMS).document(roomId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(QuestRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    /**
     * Scoped list query strictly aligned with `allow list: if isSignedIn() && request.auth.uid in existing().memberUids`.
     */
    fun observeTasks(roomId: String): Flow<List<QuestTask>> = flow {
        val uid = requireUserId()
        require(isValidRoomCode(roomId)) { "Invalid room code: $roomId" }
        val path = "$COL_ROOMS/$roomId/$COL_TASKS"
        emitAll(
            db.collection(COL_ROOMS).document(roomId).collection(COL_TASKS)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(QuestTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    /**
     * Atomically joins an existing 6-char waiting room and appends the guest UID
     * to every denormalized task document's `memberUids` in the same WriteBatch.
     */
    suspend fun joinRoomByCode(rawCode: String, guestDisplayName: String): Result<String> {
        val code = rawCode.trim().uppercase()
        var activePath = "$COL_ROOMS/$code"
        return try {
            val uid = requireUserId()
            require(isValidRoomCode(code)) { "Room code must be 6 uppercase letters or digits." }
            val roomRef = db.collection(COL_ROOMS).document(code)
            val snap = roomRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Room not found."))
            }
            val room = snap.toObject(QuestRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Invalid room data."))

            if (uid in room.memberUids) {
                db.collection(COL_USERS).document(uid).update(
                    mapOf("activeRoomId" to code, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                return Result.success(code)
            }

            if (room.roomStatus != RoomStatus.WAITING || room.memberUids.size >= 2) {
                return Result.failure(IllegalStateException("Room is already full."))
            }

            val updatedMembers = listOf(room.hostUid, uid)
            val batch = db.batch()
            batch.update(
                roomRef,
                mapOf(
                    "guestUid" to uid,
                    "guestName" to sanitizeName(guestDisplayName, "Friend", 30),
                    "memberUids" to updatedMembers,
                    "status" to RoomStatus.ACTIVE.raw,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            for (tid in room.taskIds) {
                if (tid.isNotBlank()) {
                    val tRef = roomRef.collection(COL_TASKS).document(tid)
                    batch.update(
                        tRef,
                        mapOf(
                            "memberUids" to updatedMembers,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }
            batch.update(
                db.collection(COL_USERS).document(uid),
                mapOf(
                    "activeRoomId" to code,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, activePath)
            Result.failure(e)
        }
    }

    suspend fun toggleTask(
        room: QuestRoom,
        task: QuestTask,
        targetSlot: PlayerSlot,
        newCompleted: Boolean,
        newSlotCompletedCount: Long,
        starDeltaForCurrentUser: Long,
    ): Result<Unit> {
        val taskPath = "$COL_ROOMS/${room.id}/$COL_TASKS/${task.id}"
        return try {
            val uid = requireUserId()
            require(isValidRoomCode(room.id) && task.id.isNotBlank()) { "Invalid room/task ID" }
            if (room.roomStatus == RoomStatus.COMPLETED) {
                return Result.failure(IllegalStateException("Quest is already completed. Tap refresh for a new day!"))
            }

            val batch = db.batch()
            val taskRef = db.collection(COL_ROOMS).document(room.id).collection(COL_TASKS).document(task.id)
            val roomRef = db.collection(COL_ROOMS).document(room.id)

            val taskField = if (targetSlot == PlayerSlot.P1_HOST) "completedByHost" else "completedByGuest"
            val countField = if (targetSlot == PlayerSlot.P1_HOST) "hostCompletedCount" else "guestCompletedCount"
            val clampedCount = newSlotCompletedCount.coerceIn(0L, 20L)

            batch.update(
                taskRef,
                mapOf(
                    taskField to newCompleted,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                roomRef,
                mapOf(
                    countField to clampedCount,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (starDeltaForCurrentUser != 0L) {
                val userRef = db.collection(COL_USERS).document(uid)
                val currentStars = (userRef.get().await().getLong("totalStars") ?: 0L)
                val updatedStars = (currentStars + starDeltaForCurrentUser).coerceIn(0L, 1_000_000L)
                batch.update(
                    userRef,
                    mapOf(
                        "totalStars" to updatedStars,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, taskPath)
            Result.failure(e)
        }
    }

    suspend fun addCustomTask(
        room: QuestRoom,
        rawTitle: String,
        starReward: Long,
        nextSortOrder: Long,
    ): Result<Unit> {
        val roomPath = "$COL_ROOMS/${room.id}"
        return try {
            val uid = requireUserId()
            check(uid == room.hostUid) { "Only the room host can add tasks." }
            val title = rawTitle.trim()
            require(title.length in 1..60) { "Task title must be 1 to 60 characters." }
            require(room.taskIds.size < MAX_TASKS_PER_ROOM) { "Maximum $MAX_TASKS_PER_ROOM tasks reached." }
            val clampedReward = starReward.coerceIn(1L, 100L)

            val roomRef = db.collection(COL_ROOMS).document(room.id)
            val newTaskId = "custom_${System.currentTimeMillis()}_${random.nextInt(1000)}"
            val taskRef = roomRef.collection(COL_TASKS).document(newTaskId)

            val batch = db.batch()
            batch.set(
                taskRef,
                mapOf(
                    "roomId" to room.id,
                    "hostUid" to room.hostUid,
                    "memberUids" to room.memberUids,
                    "title" to title,
                    "starReward" to clampedReward,
                    "sortOrder" to nextSortOrder.coerceIn(0L, 50L),
                    "bonusLocked" to false,
                    "completedByHost" to false,
                    "completedByGuest" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                roomRef,
                mapOf(
                    "taskIds" to (room.taskIds + newTaskId),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "$roomPath/$COL_TASKS")
            Result.failure(e)
        }
    }

    suspend fun deleteCustomTask(room: QuestRoom, taskId: String): Result<Unit> {
        val taskPath = "$COL_ROOMS/${room.id}/$COL_TASKS/$taskId"
        return try {
            val uid = requireUserId()
            check(uid == room.hostUid) { "Only the room host can delete tasks." }
            require(taskId.isNotBlank()) { "Invalid task ID" }
            val roomRef = db.collection(COL_ROOMS).document(room.id)
            val batch = db.batch()
            batch.delete(roomRef.collection(COL_TASKS).document(taskId))
            batch.update(
                roomRef,
                mapOf(
                    "taskIds" to room.taskIds.filterNot { it == taskId },
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, taskPath)
            Result.failure(e)
        }
    }

    suspend fun collectCoin(room: QuestRoom, coinId: String): Result<Unit> {
        val roomPath = "$COL_ROOMS/${room.id}"
        return try {
            val uid = requireUserId()
            if (room.roomStatus == RoomStatus.COMPLETED) return Result.success(Unit)
            if (coinId in room.collectedCoins || room.collectedCoins.size >= 10) return Result.success(Unit)
            val updatedCoins = (room.collectedCoins + coinId).distinct().take(10)
            val batch = db.batch()
            batch.update(
                db.collection(COL_ROOMS).document(room.id),
                mapOf(
                    "collectedCoins" to updatedCoins,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            val userRef = db.collection(COL_USERS).document(uid)
            val currentStars = userRef.get().await().getLong("totalStars") ?: 0L
            batch.update(
                userRef,
                mapOf(
                    "totalStars" to (currentStars + COIN_BONUS_STARS).coerceIn(0L, 1_000_000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomPath)
            Result.failure(e)
        }
    }

    suspend fun updatePlayerPosition(
        room: QuestRoom,
        slot: PlayerSlot,
        normX: Double,
        normY: Double,
    ): Result<Unit> {
        val roomPath = "$COL_ROOMS/${room.id}"
        return try {
            requireUserId()
            if (room.roomStatus == RoomStatus.COMPLETED) return Result.success(Unit)
            val cx = normX.coerceIn(0.0, 1.0)
            val cy = normY.coerceIn(0.0, 1.0)
            val payload = if (slot == PlayerSlot.P1_HOST) {
                mapOf(
                    "hostPosX" to cx,
                    "hostPosY" to cy,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            } else {
                mapOf(
                    "guestPosX" to cx,
                    "guestPosY" to cy,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            }
            db.collection(COL_ROOMS).document(room.id).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomPath)
            Result.failure(e)
        }
    }

    suspend fun claimQuestReward(room: QuestRoom): Result<Unit> {
        val roomPath = "$COL_ROOMS/${room.id}"
        return try {
            val uid = requireUserId()
            if (room.rewardClaimed || room.roomStatus == RoomStatus.COMPLETED) {
                return Result.success(Unit)
            }
            val userRef = db.collection(COL_USERS).document(uid)
            val userSnap = userRef.get().await()
            val currentStars = userSnap.getLong("totalStars") ?: 0L
            val currentDone = userSnap.getLong("questsCompleted") ?: 0L

            val batch = db.batch()
            batch.update(
                db.collection(COL_ROOMS).document(room.id),
                mapOf(
                    "rewardClaimed" to true,
                    "status" to RoomStatus.COMPLETED.raw,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "totalStars" to (currentStars + room.rewardStars).coerceIn(0L, 1_000_000L),
                    "questsCompleted" to (currentDone + 1L).coerceIn(0L, 100_000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomPath)
            Result.failure(e)
        }
    }

    suspend fun resetDailyQuest(room: QuestRoom, tasks: List<QuestTask>): Result<Unit> {
        val roomPath = "$COL_ROOMS/${room.id}"
        return try {
            val uid = requireUserId()
            check(uid == room.hostUid) { "Only the room host can reset the daily quest." }
            val nextStatus = if (room.hasJoinedFriend) RoomStatus.ACTIVE.raw else RoomStatus.WAITING.raw
            val roomRef = db.collection(COL_ROOMS).document(room.id)
            val batch = db.batch()

            batch.update(
                roomRef,
                mapOf(
                    "hostCompletedCount" to 0L,
                    "guestCompletedCount" to 0L,
                    "collectedCoins" to emptyList<String>(),
                    "hostPosX" to QuestRoom.DEFAULT_P1_X,
                    "hostPosY" to QuestRoom.DEFAULT_P1_Y,
                    "guestPosX" to QuestRoom.DEFAULT_P2_X,
                    "guestPosY" to QuestRoom.DEFAULT_P2_Y,
                    "rewardClaimed" to false,
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            for (task in tasks) {
                if (task.id.isNotBlank() && (task.completedByHost || task.completedByGuest)) {
                    batch.update(
                        roomRef.collection(COL_TASKS).document(task.id),
                        mapOf(
                            "completedByHost" to false,
                            "completedByGuest" to false,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomPath)
            Result.failure(e)
        }
    }

    suspend fun updateSoundPreference(enabled: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "$COL_USERS/$uid"
        return try {
            db.collection(COL_USERS).document(uid).update(
                mapOf(
                    "soundEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    companion object {
        const val COL_USERS = "users"
        const val COL_ROOMS = "rooms"
        const val COL_TASKS = "tasks"
        const val MAX_TASKS_PER_ROOM = 12
        const val COIN_BONUS_STARS = 5L
        private const val ROOM_CODE_LENGTH = 6
        private const val ROOM_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private val ROOM_CODE_REGEX = Regex("^[A-Z0-9]{6}$")
    }
}
