package com.example.data

import androidx.annotation.Keep
import com.example.model.CoinType
import com.example.model.Disc
import com.example.model.RuleStyle
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class OnlinePresence(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val level: Long = 1L,
    val status: String = "LOBBY",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudLeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val level: Long = 1L,
    val coins: Long = 0L,
    val wins: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OnlineChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OnlineRoom(
    @DocumentId val roomCode: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val hostLevel: Long = 1L,
    val guestId: String = "",
    val guestName: String = "",
    val guestLevel: Long = 0L,
    val status: String = "WAITING",
    @get:PropertyName("isPrivate") @PropertyName("isPrivate")
    val isPrivate: Boolean = false,
    val ruleStyle: String = RuleStyle.DISC_POOL.name,
    val arenaId: String = "arena_400",
    val entryFee: Long = 400L,
    val winReward: Long = 800L,
    val currentTurn: Long = 0L,
    val shotSeq: Long = 0L,
    val lastShooter: Long = -1L,
    val lastStrikerX: Double = 0.5,
    val lastDirX: Double = 0.0,
    val lastDirY: Double = 0.0,
    val lastPower: Double = 0.0,
    val p1Score: Long = 0L,
    val p2Score: Long = 0L,
    val p1WhiteCount: Long = 0L,
    val p1BlackCount: Long = 0L,
    val p2WhiteCount: Long = 0L,
    val p2BlackCount: Long = 0L,
    val p1HasQueen: Boolean = false,
    val p2HasQueen: Boolean = false,
    val pendingQueenPlayer: Long = -1L,
    val winner: Long = -2L,
    val discs: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedRuleStyle(): RuleStyle =
        enumValues<RuleStyle>().firstOrNull { it.name == ruleStyle } ?: RuleStyle.DISC_POOL
}

fun Disc.toRoomMap(): Map<String, Any> = mapOf(
    "id" to id.toLong(),
    "t" to type.name,
    "x" to x.toDouble(),
    "y" to y.toDouble(),
    "p" to pocketed,
    "r" to radius.toDouble(),
    "m" to mass.toDouble(),
)

fun mapToDisc(map: Map<String, Any>): Disc? {
    val typeName = map["t"] as? String ?: return null
    val coinType = enumValues<CoinType>().firstOrNull { it.name == typeName } ?: return null
    val id = (map["id"] as? Number)?.toInt() ?: return null
    val x = (map["x"] as? Number)?.toFloat() ?: return null
    val y = (map["y"] as? Number)?.toFloat() ?: return null
    val pocketed = (map["p"] as? Boolean) ?: false
    val radius = (map["r"] as? Number)?.toFloat() ?: if (coinType == CoinType.STRIKER) 0.036f else 0.0285f
    val mass = (map["m"] as? Number)?.toFloat() ?: if (coinType == CoinType.STRIKER) 2.2f else 1.0f
    return Disc(
        id = id,
        type = coinType,
        x = x,
        y = y,
        vx = 0f,
        vy = 0f,
        radius = radius,
        mass = mass,
        pocketed = pocketed,
    )
}

enum class OnlineLobbyPhase {
    IDLE,
    SEARCHING_MATCH,
    WAITING_CUSTOM_ROOM,
    ERROR,
}

data class OnlineLobbyUiState(
    val phase: OnlineLobbyPhase = OnlineLobbyPhase.IDLE,
    val roomCode: String = "",
    val isPrivateRoom: Boolean = false,
    val ruleStyle: RuleStyle = RuleStyle.DISC_POOL,
    val arenaId: String = "arena_400",
    val onlineCount: Int = 1,
    val statusMessage: String = "",
    val errorMessage: String? = null,
    val isBusy: Boolean = false,
    val needsGoogleSignIn: Boolean = false,
)
