package com.example.model

data class PassReward(
    val title: String,
    val subtitle: String,
    val coins: Int = 0,
    val diamonds: Int = 0,
    val cosmeticId: String? = null,
    val unlockStrikerId: String? = null,
    val isVipBadge: Boolean = false,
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
            premiumReward = PassReward(title = "50 💎 + 5K", subtitle = "Royal Bonus", coins = 5000, diamonds = 50),
        ),
        CarromPassTier(
            tier = 2,
            requiredXp = 100,
            freeReward = PassReward(title = "10 💎", subtitle = "Bonus Gems", diamonds = 10),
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
            premiumReward = PassReward(title = "100 💎", subtitle = "Diamond Cache", diamonds = 100),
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
            freeReward = PassReward(title = "20 💎", subtitle = "Gem Pouch", diamonds = 20),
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
            premiumReward = PassReward(title = "150 💎", subtitle = "Crown Chest", diamonds = 150),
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
                subtitle = "+50K Coins",
                coins = 50000,
                diamonds = 250,
                isVipBadge = true,
                cosmeticId = "vip_crown",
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
