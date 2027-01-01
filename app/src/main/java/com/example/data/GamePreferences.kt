package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.BotDifficulty
import com.example.model.ChestSlotState
import com.example.model.ChestTier
import com.example.model.PlayerStats
import com.example.model.RuleStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.carromDataStore by preferencesDataStore(name = "gyannexa_carrom_prefs_v2")

class GamePreferences(private val context: Context) {
    private object Keys {
        val GUEST_NAME = stringPreferencesKey("guest_name")
        val GUEST_LOGGED_IN = booleanPreferencesKey("guest_logged_in")
        val COINS = intPreferencesKey("coins")
        val GEMS = intPreferencesKey("gems")
        val LEVEL = intPreferencesKey("level")
        val XP = intPreferencesKey("xp")
        val MATCHES_PLAYED = intPreferencesKey("matches_played")
        val MATCHES_WON = intPreferencesKey("matches_won")
        val TOTAL_POCKETED = intPreferencesKey("total_pocketed")
        val QUEENS_CAPTURED = intPreferencesKey("queens_captured")
        val BEST_STREAK = intPreferencesKey("best_streak")
        val FREE_REWARDS_COUNT = intPreferencesKey("free_rewards_count")
        val GIFT_AVAILABLE = booleanPreferencesKey("gift_available")
        val SPIN_AVAILABLE = booleanPreferencesKey("spin_available")
        val LUCKY_SHOT_AVAILABLE = booleanPreferencesKey("lucky_shot_available")
        val SELECTED_STRIKER = stringPreferencesKey("selected_striker")
        val UNLOCKED_STRIKERS = stringSetPreferencesKey("unlocked_strikers")
        val CHESTS_SERIALIZED = stringPreferencesKey("chests_serialized")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val AIM_GUIDE_ENABLED = booleanPreferencesKey("aim_guide_enabled")
        val LANGUAGE = stringPreferencesKey("language")
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val RULE_STYLE = stringPreferencesKey("rule_style")
        val SELECTED_ARENA = stringPreferencesKey("selected_arena")
    }

    val statsFlow: Flow<PlayerStats> = context.carromDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs ->
        val lang = prefs[Keys.LANGUAGE]?.let {
            runCatching { AppLanguage.valueOf(it) }.getOrNull()
        } ?: AppLanguage.ENGLISH
        val diff = prefs[Keys.DIFFICULTY]?.let {
            runCatching { BotDifficulty.valueOf(it) }.getOrNull()
        } ?: BotDifficulty.MEDIUM
        val rule = prefs[Keys.RULE_STYLE]?.let {
            runCatching { RuleStyle.valueOf(it) }.getOrNull()
        } ?: RuleStyle.DISC_POOL

        PlayerStats(
            guestName = prefs[Keys.GUEST_NAME] ?: "Guest_2048",
            guestLoggedIn = prefs[Keys.GUEST_LOGGED_IN] ?: false,
            coins = prefs[Keys.COINS] ?: 5000,
            gems = prefs[Keys.GEMS] ?: 20,
            level = prefs[Keys.LEVEL] ?: 1,
            xp = prefs[Keys.XP] ?: 0,
            matchesPlayed = prefs[Keys.MATCHES_PLAYED] ?: 0,
            matchesWon = prefs[Keys.MATCHES_WON] ?: 0,
            totalPocketed = prefs[Keys.TOTAL_POCKETED] ?: 0,
            queensCaptured = prefs[Keys.QUEENS_CAPTURED] ?: 0,
            bestStreak = prefs[Keys.BEST_STREAK] ?: 0,
            freeRewardsCount = prefs[Keys.FREE_REWARDS_COUNT] ?: 5,
            giftAvailable = prefs[Keys.GIFT_AVAILABLE] ?: true,
            spinAvailable = prefs[Keys.SPIN_AVAILABLE] ?: true,
            luckyShotAvailable = prefs[Keys.LUCKY_SHOT_AVAILABLE] ?: true,
            selectedStrikerId = prefs[Keys.SELECTED_STRIKER] ?: "ivory_classic",
            unlockedStrikerIds = prefs[Keys.UNLOCKED_STRIKERS] ?: setOf("ivory_classic"),
            chests = decodeChests(prefs[Keys.CHESTS_SERIALIZED]),
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            aimGuideEnabled = prefs[Keys.AIM_GUIDE_ENABLED] ?: true,
            language = lang,
            preferredDifficulty = diff,
            preferredRuleStyle = rule,
            selectedArenaId = prefs[Keys.SELECTED_ARENA] ?: "arena_400",
        )
    }

    suspend fun saveGuestLogin(name: String) {
        val clean = name.trim().take(18).ifBlank { "Guest_${(1000..9999).random()}" }
        context.carromDataStore.edit {
            it[Keys.GUEST_NAME] = clean
            it[Keys.GUEST_LOGGED_IN] = true
        }
    }

    suspend fun saveCustomNameWithDiamondCost(name: String, diamondCost: Int): Boolean {
        val clean = name.trim().take(15)
        if (clean.isBlank()) return false
        var success = false
        context.carromDataStore.edit { prefs ->
            val gems = prefs[Keys.GEMS] ?: 20
            if (gems >= diamondCost) {
                prefs[Keys.GEMS] = gems - diamondCost
                prefs[Keys.GUEST_NAME] = clean
                prefs[Keys.GUEST_LOGGED_IN] = true
                success = true
            }
        }
        return success
    }

    suspend fun spendDiamonds(amount: Int): Boolean {
        var success = false
        context.carromDataStore.edit { prefs ->
            val gems = prefs[Keys.GEMS] ?: 20
            if (gems >= amount) {
                prefs[Keys.GEMS] = gems - amount
                success = true
            }
        }
        return success
    }

    suspend fun unlockStrikerFree(id: String) {
        context.carromDataStore.edit { prefs ->
            val unlocked = (prefs[Keys.UNLOCKED_STRIKERS] ?: setOf("ivory_classic")).toMutableSet()
            unlocked.add(id)
            prefs[Keys.UNLOCKED_STRIKERS] = unlocked
        }
    }

    suspend fun setSound(enabled: Boolean) {
        context.carromDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHaptics(enabled: Boolean) {
        context.carromDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setAimGuide(enabled: Boolean) {
        context.carromDataStore.edit { it[Keys.AIM_GUIDE_ENABLED] = enabled }
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.carromDataStore.edit { it[Keys.LANGUAGE] = lang.name }
    }

    suspend fun setDifficulty(diff: BotDifficulty) {
        context.carromDataStore.edit { it[Keys.DIFFICULTY] = diff.name }
    }

    suspend fun setRuleStyle(rule: RuleStyle) {
        context.carromDataStore.edit { it[Keys.RULE_STYLE] = rule.name }
    }

    suspend fun setSelectedArena(arenaId: String) {
        context.carromDataStore.edit { it[Keys.SELECTED_ARENA] = arenaId }
    }

    suspend fun addCoinsAndGems(coinsDelta: Int, gemsDelta: Int = 0) {
        context.carromDataStore.edit { prefs ->
            prefs[Keys.COINS] = ((prefs[Keys.COINS] ?: 5000) + coinsDelta).coerceAtLeast(0)
            prefs[Keys.GEMS] = ((prefs[Keys.GEMS] ?: 20) + gemsDelta).coerceAtLeast(0)
        }
    }

    suspend fun spendCoins(amount: Int): Boolean {
        var ok = false
        context.carromDataStore.edit { prefs ->
            val current = prefs[Keys.COINS] ?: 5000
            if (current >= amount) {
                prefs[Keys.COINS] = current - amount
                ok = true
            }
        }
        return ok
    }

    suspend fun spendGemsForCoins(gemCost: Int, coinsGain: Int): Boolean {
        var ok = false
        context.carromDataStore.edit { prefs ->
            val currentGems = prefs[Keys.GEMS] ?: 20
            if (currentGems >= gemCost) {
                prefs[Keys.GEMS] = currentGems - gemCost
                prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 5000) + coinsGain
                ok = true
            }
        }
        return ok
    }

    suspend fun claimFreeReward(coinsGain: Int, gemsGain: Int): Boolean {
        var ok = false
        context.carromDataStore.edit { prefs ->
            val left = prefs[Keys.FREE_REWARDS_COUNT] ?: 5
            if (left > 0) {
                prefs[Keys.FREE_REWARDS_COUNT] = left - 1
                prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 5000) + coinsGain
                prefs[Keys.GEMS] = (prefs[Keys.GEMS] ?: 20) + gemsGain
                ok = true
            }
        }
        return ok
    }

    suspend fun claimGift(coinsGain: Int, gemsGain: Int) {
        context.carromDataStore.edit { prefs ->
            prefs[Keys.GIFT_AVAILABLE] = false
            prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 5000) + coinsGain
            prefs[Keys.GEMS] = (prefs[Keys.GEMS] ?: 20) + gemsGain
        }
    }

    suspend fun claimSpinReward(coinsGain: Int, gemsGain: Int) {
        context.carromDataStore.edit { prefs ->
            prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 5000) + coinsGain
            prefs[Keys.GEMS] = (prefs[Keys.GEMS] ?: 20) + gemsGain
        }
    }

    suspend fun awardChest(tier: ChestTier, arenaName: String, rewardCoins: Int, rewardGems: Int): Boolean {
        var placed = false
        context.carromDataStore.edit { prefs ->
            val slots = decodeChests(prefs[Keys.CHESTS_SERIALIZED]).toMutableList()
            val emptyIdx = slots.indexOfFirst { it.tier == null }
            if (emptyIdx >= 0) {
                slots[emptyIdx] = ChestSlotState(emptyIdx, tier, arenaName, rewardCoins, rewardGems)
                prefs[Keys.CHESTS_SERIALIZED] = encodeChests(slots)
                placed = true
            }
        }
        return placed
    }

    suspend fun openChest(index: Int): ChestSlotState? {
        var opened: ChestSlotState? = null
        context.carromDataStore.edit { prefs ->
            val slots = decodeChests(prefs[Keys.CHESTS_SERIALIZED]).toMutableList()
            val target = slots.getOrNull(index)
            if (target != null && target.tier != null) {
                opened = target
                prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 5000) + target.rewardCoins
                prefs[Keys.GEMS] = (prefs[Keys.GEMS] ?: 20) + target.rewardGems
                slots[index] = ChestSlotState(index)
                prefs[Keys.CHESTS_SERIALIZED] = encodeChests(slots)
            }
        }
        return opened
    }

    suspend fun unlockAndEquipStriker(id: String, price: Int): Boolean {
        var success = false
        context.carromDataStore.edit { prefs ->
            val currentCoins = prefs[Keys.COINS] ?: 5000
            val unlocked = (prefs[Keys.UNLOCKED_STRIKERS] ?: setOf("ivory_classic")).toMutableSet()
            if (unlocked.contains(id)) {
                prefs[Keys.SELECTED_STRIKER] = id
                success = true
            } else if (currentCoins >= price) {
                prefs[Keys.COINS] = currentCoins - price
                unlocked.add(id)
                prefs[Keys.UNLOCKED_STRIKERS] = unlocked
                prefs[Keys.SELECTED_STRIKER] = id
                success = true
            }
        }
        return success
    }

    suspend fun unlockAndEquipStrikerWithDiamonds(id: String, diamondCost: Int): Boolean {
        var success = false
        context.carromDataStore.edit { prefs ->
            val currentGems = prefs[Keys.GEMS] ?: 20
            val unlocked = (prefs[Keys.UNLOCKED_STRIKERS] ?: setOf("ivory_classic")).toMutableSet()
            if (unlocked.contains(id)) {
                prefs[Keys.SELECTED_STRIKER] = id
                success = true
            } else if (currentGems >= diamondCost) {
                prefs[Keys.GEMS] = currentGems - diamondCost
                unlocked.add(id)
                prefs[Keys.UNLOCKED_STRIKERS] = unlocked
                prefs[Keys.SELECTED_STRIKER] = id
                success = true
            }
        }
        return success
    }

    suspend fun recordPocket(count: Int, queenCaptured: Boolean, streak: Int) {
        context.carromDataStore.edit { prefs ->
            prefs[Keys.TOTAL_POCKETED] = (prefs[Keys.TOTAL_POCKETED] ?: 0) + count
            if (queenCaptured) {
                prefs[Keys.QUEENS_CAPTURED] = (prefs[Keys.QUEENS_CAPTURED] ?: 0) + 1
            }
            val best = prefs[Keys.BEST_STREAK] ?: 0
            if (streak > best) {
                prefs[Keys.BEST_STREAK] = streak
            }
        }
    }

    suspend fun recordMatchResult(won: Boolean, rewardCoins: Int, xpGain: Int = if (won) 60 else 20) {
        context.carromDataStore.edit { prefs ->
            prefs[Keys.MATCHES_PLAYED] = (prefs[Keys.MATCHES_PLAYED] ?: 0) + 1
            if (won) {
                prefs[Keys.MATCHES_WON] = (prefs[Keys.MATCHES_WON] ?: 0) + 1
            }
            prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 5000) + rewardCoins
            val newXp = (prefs[Keys.XP] ?: 0) + xpGain
            val newLevel = 1 + (newXp / 150)
            prefs[Keys.XP] = newXp
            prefs[Keys.LEVEL] = newLevel
        }
    }

    private fun encodeChests(slots: List<ChestSlotState>): String {
        return slots.joinToString("|") { slot ->
            if (slot.tier == null) "" else "${slot.tier.name}~${slot.arenaName.replace("~", " ").replace("|", " ")}~${slot.rewardCoins}~${slot.rewardGems}"
        }
    }

    private fun decodeChests(raw: String?): List<ChestSlotState> {
        if (raw.isNullOrBlank()) return (0..3).map { ChestSlotState(it) }
        val parts = raw.split("|")
        return (0..3).map { idx ->
            val token = parts.getOrNull(idx).orEmpty()
            if (token.isBlank()) {
                ChestSlotState(idx)
            } else {
                val fields = token.split("~")
                val tier = fields.getOrNull(0)?.let { runCatching { ChestTier.valueOf(it) }.getOrNull() }
                ChestSlotState(
                    index = idx,
                    tier = tier,
                    arenaName = fields.getOrNull(1).orEmpty(),
                    rewardCoins = fields.getOrNull(2)?.toIntOrNull() ?: 500,
                    rewardGems = fields.getOrNull(3)?.toIntOrNull() ?: 3,
                )
            }
        }
    }
}
