package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class AvatarOption(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val bgTop: Color,
    val bgBottom: Color,
    val borderColor: Color,
    val tint: Color,
)

object PassAvatarCatalog {
    const val DEFAULT_ID = "default"

    val all: List<AvatarOption> = listOf(
        AvatarOption(
            id = DEFAULT_ID,
            label = "Classic",
            icon = Icons.Filled.Person,
            bgTop = Color(0xFF3B9BF5),
            bgBottom = Color(0xFF1350A8),
            borderColor = Color(0xFFD9B24C),
            tint = Color(0xFFFDF6E3),
        ),
        AvatarOption(
            id = "royal_lion",
            label = "Lion",
            icon = Icons.Filled.EmojiEvents,
            bgTop = Color(0xFFD97706),
            bgBottom = Color(0xFF78350F),
            borderColor = Color(0xFFFDE047),
            tint = Color(0xFFFFFBEB),
        ),
        AvatarOption(
            id = "emerald_eagle",
            label = "Eagle",
            icon = Icons.Filled.Shield,
            bgTop = Color(0xFF10B981),
            bgBottom = Color(0xFF065F46),
            borderColor = Color(0xFF6EE7B7),
            tint = Color(0xFFECFDF5),
        ),
        AvatarOption(
            id = "crimson_phoenix",
            label = "Phoenix",
            icon = Icons.Filled.LocalFireDepartment,
            bgTop = Color(0xFFEF4444),
            bgBottom = Color(0xFF7F1D1D),
            borderColor = Color(0xFFFCA5A5),
            tint = Color(0xFFFEF2F2),
        ),
        AvatarOption(
            id = "shadow_tiger",
            label = "Tiger",
            icon = Icons.Filled.Bolt,
            bgTop = Color(0xFF475569),
            bgBottom = Color(0xFF0F172A),
            borderColor = Color(0xFF94A3B8),
            tint = Color(0xFFFDE047),
        ),
        AvatarOption(
            id = "maharaja_star",
            label = "Star",
            icon = Icons.Filled.AutoAwesome,
            bgTop = Color(0xFF7C3AED),
            bgBottom = Color(0xFF3B0764),
            borderColor = Color(0xFFC4B5FD),
            tint = Color(0xFFFDE047),
        ),
        AvatarOption(
            id = "golden_crown",
            label = "Crown",
            icon = Icons.Filled.WorkspacePremium,
            bgTop = Color(0xFFF59E0B),
            bgBottom = Color(0xFF92400E),
            borderColor = Color(0xFFFEF08A),
            tint = Color(0xFFFFFFFF),
        ),
    )

    fun byId(id: String?): AvatarOption = all.firstOrNull { it.id == id } ?: all.first()
}

data class PassReward(
    val title: String,
    val subtitle: String,
    val coins: Int = 0,
    val diamonds: Int = 0,
    val cosmeticId: String? = null,
    val unlockStrikerId: String? = null,
    val isVipBadge: Boolean = false,
    val avatarId: String? = null,
)

data class CarromPassTier(
    val tier: Int,
    val requiredXp: Int,
    val freeReward: PassReward,
    val premiumReward: PassReward,
)

data class CarromPassState(
    val passXp: Int = 0,
    val isPremiumUnlocked: Boolean = false,
    val claimedFreeTiers: Set<Int> = emptySet(),
    val claimedPremiumTiers: Set<Int> = emptySet(),
    val vipBadgeUnlocked: Boolean = false,
    val statusMessage: String? = null,
    val statusIsError: Boolean = false,
) {
    val currentTier: Int
        get() = CarromPassCatalog.tierForXp(passXp)

    val xpIntoCurrentTier: Int
        get() {
            val idx = (currentTier - 1).coerceIn(0, CarromPassCatalog.tiers.lastIndex)
            return (passXp - CarromPassCatalog.tiers[idx].requiredXp).coerceAtLeast(0)
        }

    val tierSpanXp: Int
        get() = CarromPassCatalog.XP_PER_TIER

    val isMaxTier: Boolean
        get() = currentTier >= CarromPassCatalog.tiers.size

    val unclaimedCount: Int
        get() = CarromPassCatalog.tiers.count { tier ->
            val unlocked = passXp >= tier.requiredXp
            val freeReady = unlocked && !claimedFreeTiers.contains(tier.tier)
            val premReady = unlocked && isPremiumUnlocked && !claimedPremiumTiers.contains(tier.tier)
            freeReady || premReady
        }
}

object CarromPassCatalog {
    const val XP_PER_TIER = 100
    const val PREMIUM_COST_DIAMONDS = 500
    const val NAME_CHANGE_COST_DIAMONDS = 100

    val tiers: List<CarromPassTier> = listOf(
        CarromPassTier(
            tier = 1,
            requiredXp = 0,
            freeReward = PassReward(title = "1,000 Coins", subtitle = "Starter Cash", coins = 1000),
            premiumReward = PassReward(title = "50 💎 + 5K", subtitle = "Royal + Lion Avatar", coins = 5000, diamonds = 50, avatarId = "royal_lion"),
        ),
        CarromPassTier(
            tier = 2,
            requiredXp = 100,
            freeReward = PassReward(title = "10 💎 + Avatar", subtitle = "Eagle Avatar", diamonds = 10, avatarId = "emerald_eagle"),
            premiumReward = PassReward(title = "75 💎 + Frame", subtitle = "Royal Frame", diamonds = 75, cosmeticId = "royal_frame"),
        ),
        CarromPassTier(
            tier = 3,
            requiredXp = 200,
            freeReward = PassReward(title = "1,500 Coins", subtitle = "Table Stack", coins = 1500),
            premiumReward = PassReward(title = "8K + Puck Pack", subtitle = "Royal Pucks", coins = 8000, cosmeticId = "royal_pucks"),
        ),
        CarromPassTier(
            tier = 4,
            requiredXp = 300,
            freeReward = PassReward(title = "15 💎", subtitle = "Shine Pack", diamonds = 15),
            premiumReward = PassReward(title = "100 💎 + Avatar", subtitle = "Phoenix Avatar", diamonds = 100, avatarId = "crimson_phoenix"),
        ),
        CarromPassTier(
            tier = 5,
            requiredXp = 400,
            freeReward = PassReward(title = "2,500 Coins", subtitle = "Mid-Tier Pot", coins = 2500),
            premiumReward = PassReward(
                title = "Gold Striker + 15K",
                subtitle = "Exclusive Skin",
                coins = 15000,
                unlockStrikerId = "gyannexa_gold",
            ),
        ),
        CarromPassTier(
            tier = 6,
            requiredXp = 500,
            freeReward = PassReward(title = "20 💎 + Avatar", subtitle = "Tiger Avatar", diamonds = 20, avatarId = "shadow_tiger"),
            premiumReward = PassReward(title = "120 💎", subtitle = "Emerald Vault", diamonds = 120),
        ),
        CarromPassTier(
            tier = 7,
            requiredXp = 600,
            freeReward = PassReward(title = "4,000 Coins", subtitle = "Pro Coins", coins = 4000),
            premiumReward = PassReward(title = "20K + Puck", subtitle = "Jade Accent", coins = 20000, cosmeticId = "emerald_puck"),
        ),
        CarromPassTier(
            tier = 8,
            requiredXp = 700,
            freeReward = PassReward(title = "25 💎", subtitle = "Sparkle Box", diamonds = 25),
            premiumReward = PassReward(title = "150 💎 + Avatar", subtitle = "Star Avatar", diamonds = 150, avatarId = "maharaja_star"),
        ),
        CarromPassTier(
            tier = 9,
            requiredXp = 800,
            freeReward = PassReward(title = "6,000 Coins", subtitle = "High Roller", coins = 6000),
            premiumReward = PassReward(title = "30K + Border", subtitle = "Flame Trim", coins = 30000, cosmeticId = "flame_border"),
        ),
        CarromPassTier(
            tier = 10,
            requiredXp = 900,
            freeReward = PassReward(title = "10K + 50 💎", subtitle = "Grand Finale", coins = 10000, diamonds = 50),
            premiumReward = PassReward(
                title = "VIP Crown + 250 💎",
                subtitle = "+50K + Crown Avatar",
                coins = 50000,
                diamonds = 250,
                isVipBadge = true,
                cosmeticId = "vip_crown",
                avatarId = "golden_crown",
            ),
        ),
    )

    fun tierForXp(xp: Int): Int {
        var reached = 1
        for (t in tiers) {
            if (xp >= t.requiredXp) reached = t.tier
        }
        return reached
    }
}
