package com.example.data

import com.example.engine.CarromPhysics
import com.example.model.ArenaTable
import com.example.model.Disc
import com.example.model.RuleStyle
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class OnlineMultiplayerRepository(
    private val db: FirebaseFirestore,
    private val currentUserId: String = "",
) {
    private val auth
        get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            .orEmpty()
            .ifBlank { currentUserId.ifBlank { "guest_" + System.currentTimeMillis() } }

    private fun sanitizeName(raw: String): String =
        raw.trim().ifBlank { "Player" }.take(32)

    private fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { alphabet[Random.nextInt(alphabet.length)] }.joinToString("")
    }

    // --- 1. LIVE ONLINE PRESENCE (X / 500 Online) ---
    suspend fun updatePresence(name: String, level: Int, status: String): Result<Unit> {
        var docPath = "presence/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            val safeStatus = if (status in listOf("LOBBY", "MATCHMAKING", "PLAYING")) status else "LOBBY"
            val docRef = db.collection("presence").document(uid)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to sanitizeName(name),
                    "level" to level.coerceIn(1, 999).toLong(),
                    "status" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removePresence(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val docPath = "presence/$uid"
        return try {
            db.collection("presence").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeOnlineCount(): Flow<Int> = flow {
        try {
            val uid = requireUserId()
            emitAll(
                db.collection("presence")
                    .whereIn("status", listOf("LOBBY", "MATCHMAKING", "PLAYING"))
                    .snapshots()
                    .map { snapshot ->
                        try {
                            val nowSec = Timestamp.now().seconds
                            val active = snapshot.toObjects(
                                OnlinePresence::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                            ).count { p ->
                                val ts = p.updatedAt?.seconds ?: nowSec
                                nowSec - ts <= 180L
                            }
                            active.coerceIn(1, 500)
                        } catch (e: Throwable) {
                            e.printStackTrace()
                            1
                        }
                    }
                    .catch { error ->
                        try {
                            val fsError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (fsError == null && error is CancellationException) throw error
                            if (auth.currentUser?.uid == uid) {
                                handleFirestoreError(fsError ?: error, OperationType.LIST, "presence")
                            }
                        } catch (e: Throwable) {
                            e.printStackTrace()
                        }
                        emit(1)
                    }
            )
        } catch (e: Throwable) {
            e.printStackTrace()
            emit(1)
        }
    }

    // --- 2B. USERS PROFILE AUTO-CREATION & MERGE ---
    suspend fun upsertUserProfile(
        userId: String,
        name: String,
        loginType: String,
        coins: Int,
        diamonds: Int,
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val docRef = db.collection("users").document(userId)
            val payload = mapOf(
                "userId" to userId,
                "name" to sanitizeName(name),
                "loginType" to loginType,
                "coins" to coins.coerceAtLeast(0).toLong(),
                "diamonds" to diamonds.coerceAtLeast(0).toLong(),
                "lastSeen" to FieldValue.serverTimestamp(),
                "isOnline" to true,
                "createdAt" to FieldValue.serverTimestamp(), // ignored on merge if exists
            )
            // Use SetOptions.merge() so createdAt is only set once, preserving existing stats/strikers/pass
            docRef.set(payload, com.google.firebase.firestore.SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncEventCooldown(userId: String, field: String, timestampMs: Long) {
        try {
            db.collection("users").document(userId)
                .set(mapOf(field to timestampMs), com.google.firebase.firestore.SetOptions.merge())
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    suspend fun fetchEventCooldowns(userId: String): Pair<Long, Long> {
        return try {
            val snap = db.collection("users").document(userId).get().await()
            val luckyShot = snap.getLong("lastLuckyShotMs") ?: 0L
            val spinWheel = snap.getLong("lastSpinWheelMs") ?: 0L
            luckyShot to spinWheel
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            e.printStackTrace()
            0L to 0L
        }
    }

    // --- 2. CLOUD LEADERBOARD ---
    suspend fun syncLeaderboard(name: String, level: Int, coins: Int, wins: Int): Result<Unit> {
        var docPath = "leaderboard/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("leaderboard").document(uid)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to sanitizeName(name),
                    "level" to level.coerceIn(1, 999).toLong(),
                    "coins" to coins.coerceIn(0, 1_000_000_000).toLong(),
                    "wins" to wins.coerceIn(0, 1_000_000).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeLeaderboard(): Flow<List<CloudLeaderboardEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("leaderboard")
                .whereGreaterThanOrEqualTo("coins", 0L)
                .orderBy("coins", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudLeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, "leaderboard")
                    }
                    emit(emptyList())
                }
        )
    }

    // --- 3. ONLINE CUSTOM ROOMS & MATCHMAKING ---
    suspend fun createRoom(
        hostName: String,
        hostLevel: Int,
        ruleStyle: RuleStyle,
        arena: ArenaTable,
        isPrivate: Boolean,
        customCode: String? = null,
    ): Result<OnlineRoom> {
        var docPath = "rooms"
        return try {
            val uid = requireUserId()
            val code = (customCode ?: generateRoomCode()).uppercase()
            val docRef = db.collection("rooms").document(code)
            docPath = docRef.path

            val includeQueen = ruleStyle != RuleStyle.DISC_POOL
            val initialRack = CarromPhysics.createInitialRack(includeQueen = includeQueen)
            val entryFee = if (isPrivate) 0L else arena.entryFee.toLong()
            val winReward = if (isPrivate) 500L else arena.winReward.toLong()

            val payload = mapOf(
                "hostId" to uid,
                "hostName" to sanitizeName(hostName),
                "hostLevel" to hostLevel.coerceIn(1, 999).toLong(),
                "guestId" to "",
                "guestName" to "",
                "guestLevel" to 0L,
                "status" to "WAITING",
                "isPrivate" to isPrivate,
                "ruleStyle" to ruleStyle.name,
                "arenaId" to arena.id.take(32),
                "entryFee" to entryFee,
                "winReward" to winReward,
                "currentTurn" to 0L,
                "shotSeq" to 0L,
                "lastShooter" to -1L,
                "lastStrikerX" to 0.5,
                "lastDirX" to 0.0,
                "lastDirY" to 0.0,
                "lastPower" to 0.0,
                "p1Score" to 0L,
                "p2Score" to 0L,
                "p1WhiteCount" to 0L,
                "p1BlackCount" to 0L,
                "p2WhiteCount" to 0L,
                "p2BlackCount" to 0L,
                "p1HasQueen" to false,
                "p2HasQueen" to false,
                "pendingQueenPlayer" to -1L,
                "winner" to -2L,
                "discs" to initialRack.map { it.toRoomMap() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            val created = docRef.get().await()
                .toObject(OnlineRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: OnlineRoom(
                    roomCode = code,
                    hostId = uid,
                    hostName = sanitizeName(hostName),
                    hostLevel = hostLevel.toLong(),
                    status = "WAITING",
                    isPrivate = isPrivate,
                    ruleStyle = ruleStyle.name,
                    arenaId = arena.id,
                    entryFee = entryFee,
                    winReward = winReward,
                    discs = initialRack.map { it.toRoomMap() },
                )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinRoomByCode(
        rawCode: String,
        guestName: String,
        guestLevel: Int,
    ): Result<OnlineRoom> {
        val code = rawCode.trim().uppercase()
        if (!code.matches(Regex("^[A-Z0-9]{6}$"))) {
            return Result.failure(IllegalArgumentException("Room code must be 6 letters/numbers."))
        }
        val docPath = "rooms/$code"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("rooms").document(code)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Room $code not found. Check the code."))
            }
            val room = snap.toObject(OnlineRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Could not read room $code."))
            if (room.hostId == uid) {
                return Result.success(room)
            }
            if (room.status != "WAITING" || room.guestId.isNotBlank()) {
                return Result.failure(IllegalStateException("Room $code is already full or finished."))
            }
            docRef.update(
                mapOf(
                    "guestId" to uid,
                    "guestName" to sanitizeName(guestName),
                    "guestLevel" to guestLevel.coerceIn(1, 999).toLong(),
                    "status" to "PLAYING",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            val joined = docRef.get().await()
                .toObject(OnlineRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: room.copy(
                    guestId = uid,
                    guestName = sanitizeName(guestName),
                    guestLevel = guestLevel.toLong(),
                    status = "PLAYING",
                )
            Result.success(joined)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Quick Matchmaking: joins an open public WAITING room matching ruleStyle & arenaId,
     * otherwise creates a fresh public room and waits for another real player.
     */
    suspend fun findOrCreateMatchmakingRoom(
        playerName: String,
        playerLevel: Int,
        ruleStyle: RuleStyle,
        arena: ArenaTable,
    ): Result<Pair<OnlineRoom, Boolean>> { // Boolean = true if joined existing room immediately
        return try {
            val uid = requireUserId()
            val querySnap = db.collection("rooms")
                .whereEqualTo("status", "WAITING")
                .limit(25)
                .get()
                .await()

            val candidate = querySnap.toObjects(
                OnlineRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ).firstOrNull { r ->
                !r.isPrivate &&
                    r.guestId.isBlank() &&
                    r.hostId != uid &&
                    r.ruleStyle == ruleStyle.name &&
                    r.arenaId == arena.id
            }

            if (candidate != null) {
                val joinRes = joinRoomByCode(candidate.roomCode, playerName, playerLevel)
                if (joinRes.isSuccess) {
                    return Result.success(joinRes.getOrThrow() to true)
                }
            }

            val createRes = createRoom(
                hostName = playerName,
                hostLevel = playerLevel,
                ruleStyle = ruleStyle,
                arena = arena,
                isPrivate = false,
            )
            createRes.map { it to false }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "rooms")
            Result.failure(e)
        }
    }

    fun observeRoom(roomCode: String): Flow<OnlineRoom?> = flow {
        val uid = requireUserId()
        val path = "rooms/$roomCode"
        emitAll(
            db.collection("rooms").document(roomCode)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(OnlineRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun publishShotAndState(
        roomCode: String,
        shotSeq: Int,
        lastShooter: Int,
        lastStrikerX: Float,
        lastDirX: Float,
        lastDirY: Float,
        lastPower: Float,
        currentTurn: Int,
        p1Score: Int,
        p2Score: Int,
        p1WhiteCount: Int,
        p1BlackCount: Int,
        p2WhiteCount: Int,
        p2BlackCount: Int,
        p1HasQueen: Boolean,
        p2HasQueen: Boolean,
        pendingQueenPlayer: Int?,
        winner: Int?,
        status: String,
        discs: List<Disc>,
    ): Result<Unit> {
        val docPath = "rooms/$roomCode"
        return try {
            requireUserId()
            val payload = mapOf(
                "currentTurn" to currentTurn.coerceIn(0, 1).toLong(),
                "shotSeq" to shotSeq.coerceIn(0, 10000).toLong(),
                "lastShooter" to lastShooter.coerceIn(-1, 1).toLong(),
                "lastStrikerX" to lastStrikerX.coerceIn(0f, 1f).toDouble(),
                "lastDirX" to lastDirX.coerceIn(-10f, 10f).toDouble(),
                "lastDirY" to lastDirY.coerceIn(-10f, 10f).toDouble(),
                "lastPower" to lastPower.coerceIn(0f, 1f).toDouble(),
                "p1Score" to p1Score.coerceIn(0, 10000).toLong(),
                "p2Score" to p2Score.coerceIn(0, 10000).toLong(),
                "p1WhiteCount" to p1WhiteCount.coerceIn(0, 20).toLong(),
                "p1BlackCount" to p1BlackCount.coerceIn(0, 20).toLong(),
                "p2WhiteCount" to p2WhiteCount.coerceIn(0, 20).toLong(),
                "p2BlackCount" to p2BlackCount.coerceIn(0, 20).toLong(),
                "p1HasQueen" to p1HasQueen,
                "p2HasQueen" to p2HasQueen,
                "pendingQueenPlayer" to (pendingQueenPlayer ?: -1).coerceIn(-1, 1).toLong(),
                "winner" to (winner ?: -2).coerceIn(-2, 1).toLong(),
                "status" to if (status == "FINISHED") "FINISHED" else "PLAYING",
                "discs" to discs.take(25).map { it.toRoomMap() },
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("rooms").document(roomCode).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun abandonRoom(roomCode: String, winner: Int): Result<Unit> {
        val docPath = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "status" to "ABANDONED",
                    "winner" to winner.coerceIn(-2, 1).toLong(),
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

    suspend fun deleteWaitingRoom(roomCode: String): Result<Unit> {
        val docPath = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 4. REAL-TIME ROOM CHAT ---
    fun observeChatMessages(roomCode: String): Flow<List<OnlineChatMessage>> = flow {
        val uid = requireUserId()
        val path = "rooms/$roomCode/messages"
        emitAll(
            db.collection("rooms").document(roomCode).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        OnlineChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun sendChatMessage(
        roomCode: String,
        hostUid: String,
        guestUid: String,
        senderName: String,
        text: String,
    ): Result<Unit> {
        val path = "rooms/$roomCode/messages"
        return try {
            val uid = requireUserId()
            val cleaned = text.trim().take(60)
            if (cleaned.isBlank() || hostUid.isBlank() || guestUid.isBlank()) {
                return Result.failure(IllegalArgumentException("Cannot send empty chat message."))
            }
            val msgRef = db.collection("rooms").document(roomCode).collection("messages").document()
            msgRef.set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to sanitizeName(senderName),
                    "text" to cleaned,
                    "memberUids" to listOf(hostUid, guestUid),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
