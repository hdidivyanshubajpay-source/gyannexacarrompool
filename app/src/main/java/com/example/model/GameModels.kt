package com.example.model

enum class CoinType {
    WHITE,
    BLACK,
    QUEEN,
    STRIKER,
}

enum class GameMode {
    VS_BOT,
    PASS_AND_PLAY,
    PRACTICE,
    ONLINE_MULTIPLAYER,
}

enum class RuleStyle {
    DISC_POOL,
    CARROM,
    FREESTYLE,
}

enum class BotDifficulty {
    EASY,
    MEDIUM,
    HARD,
}

enum class AppLanguage {
    ENGLISH,
    HINDI,
}

enum class AppTab {
    HOME,
    FRIENDS,
    EQUIPMENT,
    EVENTS,
    SHOP,
}

enum class GameRoute {
    LOBBY,
    ARENA_SELECT,
    PLAYING,
}

enum class TurnPhase {
    AIMING,
    BOT_THINKING,
    MOVING,
    MATCH_OVER,
}

data class BoardTheme(
    val surfaceLightHex: Long,
    val surfaceMidHex: Long,
    val surfaceGrainHex: Long,
    val frameHighlightHex: Long,
    val frameMidHex: Long,
    val frameDarkHex: Long,
    val inkHex: Long,
    val accentHex: Long,
    val pocketCollarHex: Long,
)

data class ArenaTable(
    val id: String,
    val name: String,
    val subtitle: String,
    val entryLabel: String,
    val entryFee: Int,
    val winReward: Int, // Double coin reward (2x entryFee)
    val badgeColorHex: Long,
    val difficulty: BotDifficulty,
    val theme: BoardTheme,
)

enum class ChestTier {
    WOODEN,
    SILVER,
    GOLD,
}

data class ChestSlotState(
    val index: Int,
    val tier: ChestTier? = null,
    val arenaName: String = "",
    val rewardCoins: Int = 0,
    val rewardGems: Int = 0,
)

data class LeaderboardEntry(
    val rank: Int,
    val name: String,
    val level: Int,
    val coins: Long,
    val wins: Int,
    val isYou: Boolean = false,
)

data class Disc(
    val id: Int,
    val type: CoinType,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val radius: Float,
    val mass: Float,
    val pocketed: Boolean = false,
    val pocketProgress: Float = 0f,
    val targetPocketX: Float = 0f,
    val targetPocketY: Float = 0f,
)

data class ImpactEffect(
    val id: Long,
    val x: Float,
    val y: Float,
    val age: Float = 0f,
    val maxAge: Float = 0.28f,
    val isPocket: Boolean = false,
    val tintHex: Long = 0xFFFDE68A,
)

data class FloatingCallout(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val age: Float = 0f,
    val maxAge: Float = 1.05f,
    val isPositive: Boolean = true,
)

enum class StrikerTier(val label: String, val badgeHex: Long, val borderHex: Long) {
    LEGENDARY("ULTIMATE", 0xFFFF3D00, 0xFFFF6D00),
    EPIC("EPIC", 0xFFA855F7, 0xFFC084FC),
    PRO("PRO", 0xFF3B82F6, 0xFF60A5FA),
    MASTER("MASTER", 0xFF10B981, 0xFF34D399),
    RARE("RARE", 0xFFF59E0B, 0xFFFBBF24),
    CLASSIC("CLASSIC", 0xFF9CA3AF, 0xFFD4AF37),
}

data class StrikerSkin(
    val id: String,
    val nameHi: String,
    val nameEn: String,
    val price: Int,
    val powerBonus: Float,
    val aimBonus: Float,
    val coreHex: Long,
    val rimHex: Long,
    val accentHex: Long,
    val pattern: StrikerPattern,
    val tier: StrikerTier = StrikerTier.CLASSIC,
    val forceRating: Int = 5,
    val aimRating: Int = 5,
    val timeRating: Int = 5,
    val diamondPrice: Int = 0,
    val unlockPassTier: Int? = null,
) {
    val timeBonusSeconds: Int
        get() = ((timeRating - 5).coerceAtLeast(0)) * 2
}

enum class StrikerPattern {
    CLASSIC_RINGS,
    LOTUS_BRASS,
    EMERALD_CROWN,
    RUBY_STAR,
    ROYAL_COMPASS,
    SUNBURST_GOLD,
    INFERNO_FLAME,
    DRAGON_BLAZE,
    THUNDER_BOLT,
    ROYAL_PHOENIX,
    SHADOW_VIPER,
    CYBER_PULSE,
    GOLDEN_COBRA,
    ICE_GLACIER,
    CRIMSON_FURY,
    EMERALD_KING,
    NEON_COMET,
    OBSIDIAN_STAR,
    SILVER_FALCON,
    PLASMA_CORE,
    SOLAR_FLARE,
    ARCTIC_WOLF,
    TITANIUM_EDGE,
    JADE_DRAGON,
    AMBER_STRIKE,
    COBALT_HAWK,
    BRONZE_KNIGHT,
}

data class PlayerStats(
    val guestName: String = "Guest_2048",
    val guestLoggedIn: Boolean = false,
    val coins: Int = 5000,
    val gems: Int = 20,
    val level: Int = 1,
    val xp: Int = 0,
    val matchesPlayed: Int = 0,
    val matchesWon: Int = 0,
    val totalPocketed: Int = 0,
    val queensCaptured: Int = 0,
    val bestStreak: Int = 0,
    val freeRewardsCount: Int = 5,
    val giftAvailable: Boolean = true,
    val spinAvailable: Boolean = true,
    val luckyShotAvailable: Boolean = true,
    val selectedStrikerId: String = "ivory_classic",
    val unlockedStrikerIds: Set<String> = setOf("ivory_classic"),
    val chests: List<ChestSlotState> = listOf(
        ChestSlotState(0),
        ChestSlotState(1),
        ChestSlotState(2),
        ChestSlotState(3),
    ),
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val aimGuideEnabled: Boolean = true,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val preferredDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    val preferredRuleStyle: RuleStyle = RuleStyle.DISC_POOL,
    val selectedArenaId: String = "arena_400",
)

data class GameMatchState(
    val mode: GameMode = GameMode.VS_BOT,
    val ruleStyle: RuleStyle = RuleStyle.DISC_POOL,
    val arenaId: String = "arena_400",
    val difficulty: BotDifficulty = BotDifficulty.MEDIUM,
    val entryFee: Int = 400,
    val winReward: Int = 800,
    val discs: List<Disc> = emptyList(),
    val currentPlayer: Int = 0,
    val phase: TurnPhase = TurnPhase.AIMING,
    val p1Score: Int = 0,
    val p2Score: Int = 0,
    val p1WhiteCount: Int = 0,
    val p1BlackCount: Int = 0,
    val p2WhiteCount: Int = 0,
    val p2BlackCount: Int = 0,
    val p1HasQueen: Boolean = false,
    val p2HasQueen: Boolean = false,
    val pendingQueenPlayer: Int? = null,
    val strikerX: Float = 0.5f,
    val isStrikerBlocked: Boolean = false,
    val aimStartX: Float = 0f,
    val aimStartY: Float = 0f,
    val aimPullX: Float = 0f,
    val aimPullY: Float = 0f,
    val isDraggingAim: Boolean = false,
    val shotCount: Int = 0,
    val currentStreak: Int = 0,
    val practiceRemaining: Int = 19,
    val statusBanner: String? = null,
    val winner: Int? = null,
    val lastRewardCoins: Int = 0,
    val lastChestEarned: ChestTier? = null,
    val effects: List<ImpactEffect> = emptyList(),
    val callouts: List<FloatingCallout> = emptyList(),
    val paused: Boolean = false,
    val showRulesDialog: Boolean = false,
    val opponentName: String = "Jack",
    val opponentLevel: Int = 23,
    val p1ChatBubble: String? = null,
    val p2ChatBubble: String? = null,
    val chatOpen: Boolean = false,
    val chatHistory: List<Pair<Boolean, String>> = emptyList(), // (isMe, text)
    // Online multiplayer sync metadata
    val onlineRoomCode: String? = null,
    val myPlayerIndex: Int = 0, // 0 = Host (White/bottom), 1 = Guest (Black/flipped bottom)
    val opponentLeft: Boolean = false,
    val onlineHostUid: String = "",
    val onlineGuestUid: String = "",
)

enum class LobbyOverlay {
    NONE,
    GUEST_LOGIN,
    SETTINGS,
    INBOX,
    LEADERBOARD,
    SPIN_WHEEL,
    LUCKY_SHOT,
    GIFT_REWARD,
    FREE_REWARDS,
    CHEST_OPEN,
    PROFILE,
    INSUFFICIENT_COINS,
    ONLINE_WAIT,
    CARROM_PASS,
}
