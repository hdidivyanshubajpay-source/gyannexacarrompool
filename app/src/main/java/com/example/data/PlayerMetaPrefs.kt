package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.CarromPassState

/**
 * Crash-safe SharedPreferences persistence for universal custom player names (100 Diamonds),
 * currency mirrors (coins/diamonds), and GyanNexa Carrom Pass progress/claims/VIP unlock state.
 */
class PlayerMetaPrefs(context: Context) {
    private val prefs: SharedPreferences? = try {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    } catch (e: Throwable) {
        e.printStackTrace()
        null
    }

    fun getCustomName(): String? = try {
        val hasCustom = prefs?.getBoolean(KEY_HAS_CUSTOM_NAME, false) == true
        if (hasCustom) prefs?.getString(KEY_CUSTOM_NAME, null)?.trim()?.takeIf { it.isNotEmpty() } else null
    } catch (e: Throwable) {
        e.printStackTrace()
        null
    }

    fun saveCustomName(name: String) {
        try {
            prefs?.edit()
                ?.putBoolean(KEY_HAS_CUSTOM_NAME, true)
                ?.putString(KEY_CUSTOM_NAME, name.trim().take(15))
                ?.apply()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun mirrorCurrencies(coins: Int, diamonds: Int) {
        try {
            prefs?.edit()
                ?.putInt(KEY_COINS_SNAPSHOT, coins.coerceAtLeast(0))
                ?.putInt(KEY_DIAMONDS_SNAPSHOT, diamonds.coerceAtLeast(0))
                ?.apply()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun getMirroredDiamonds(): Int? = try {
        if (prefs?.contains(KEY_DIAMONDS_SNAPSHOT) == true) prefs.getInt(KEY_DIAMONDS_SNAPSHOT, 0) else null
    } catch (e: Throwable) {
        e.printStackTrace()
        null
    }

    fun loadPassState(): CarromPassState = try {
        val xp = prefs?.getInt(KEY_PASS_XP, 0) ?: 0
        val premium = prefs?.getBoolean(KEY_PREMIUM_UNLOCKED, false) ?: false
        val freeSet = prefs?.getStringSet(KEY_CLAIMED_FREE, emptySet())
            ?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()
        val premSet = prefs?.getStringSet(KEY_CLAIMED_PREMIUM, emptySet())
            ?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()
        val vipBadge = prefs?.getBoolean(KEY_VIP_BADGE, false) ?: premium
        CarromPassState(
            passXp = xp.coerceAtLeast(0),
            isPremiumUnlocked = premium,
            claimedFreeTiers = freeSet,
            claimedPremiumTiers = premSet,
            vipBadgeUnlocked = vipBadge,
        )
    } catch (e: Throwable) {
        e.printStackTrace()
        CarromPassState()
    }

    fun savePassState(state: CarromPassState) {
        try {
            prefs?.edit()
                ?.putInt(KEY_PASS_XP, state.passXp.coerceAtLeast(0))
                ?.putBoolean(KEY_PREMIUM_UNLOCKED, state.isPremiumUnlocked)
                ?.putStringSet(KEY_CLAIMED_FREE, state.claimedFreeTiers.map { it.toString() }.toSet())
                ?.putStringSet(KEY_CLAIMED_PREMIUM, state.claimedPremiumTiers.map { it.toString() }.toSet())
                ?.putBoolean(KEY_VIP_BADGE, state.vipBadgeUnlocked)
                ?.apply()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun addUnlockedCosmetic(cosmeticId: String) {
        try {
            val current = prefs?.getStringSet(KEY_COSMETICS, emptySet())?.toMutableSet() ?: mutableSetOf()
            current.add(cosmeticId)
            prefs?.edit()?.putStringSet(KEY_COSMETICS, current)?.apply()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun getEquippedStrikerId(): String? = try {
        prefs?.getString(KEY_EQUIPPED_STRIKER, null)?.takeIf { it.isNotBlank() }
    } catch (e: Throwable) {
        e.printStackTrace()
        null
    }

    fun saveEquippedStrikerId(id: String) {
        try {
            prefs?.edit()?.putString(KEY_EQUIPPED_STRIKER, id)?.apply()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun getUnlockedStrikerIds(): Set<String> = try {
        prefs?.getStringSet(KEY_UNLOCKED_STRIKERS, emptySet())?.toSet() ?: emptySet()
    } catch (e: Throwable) {
        e.printStackTrace()
        emptySet()
    }

    fun addUnlockedStrikerId(id: String) {
        try {
            val current = prefs?.getStringSet(KEY_UNLOCKED_STRIKERS, emptySet())?.toMutableSet() ?: mutableSetOf()
            current.add("ivory_classic")
            current.add(id)
            prefs?.edit()?.putStringSet(KEY_UNLOCKED_STRIKERS, current)?.apply()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun saveUnlockedStrikerIds(ids: Set<String>) {
        try {
            prefs?.edit()?.putStringSet(KEY_UNLOCKED_STRIKERS, ids + "ivory_classic")?.apply()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun getUnlockedAvatarIds(): Set<String> = try {
        (prefs?.getStringSet(KEY_UNLOCKED_AVATARS, emptySet())?.toSet() ?: emptySet()) + "default"
    } catch (e: Throwable) {
        e.printStackTrace()
        setOf("default")
    }

    fun addUnlockedAvatarId(id: String) {
        try {
            val current = prefs?.getStringSet(KEY_UNLOCKED_AVATARS, emptySet())?.toMutableSet() ?: mutableSetOf()
            current.add("default")
            current.add(id)
            prefs?.edit()?.putStringSet(KEY_UNLOCKED_AVATARS, current)?.apply()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun getSelectedAvatarId(): String = try {
        prefs?.getString(KEY_SELECTED_AVATAR, "default")?.takeIf { it.isNotBlank() } ?: "default"
    } catch (e: Throwable) {
        e.printStackTrace()
        "default"
    }

    fun saveSelectedAvatarId(id: String) {
        try {
            prefs?.edit()?.putString(KEY_SELECTED_AVATAR, id)?.apply()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun getLuckyShotLastPlayedMs(): Long = try {
        prefs?.getLong(KEY_LUCKY_SHOT_LAST_PLAYED, 0L) ?: 0L
    } catch (e: Throwable) {
        e.printStackTrace()
        0L
    }

    fun saveLuckyShotLastPlayedMs(timestampMs: Long) {
        try {
            prefs?.edit()?.putLong(KEY_LUCKY_SHOT_LAST_PLAYED, timestampMs)?.apply()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun getSpinWheelLastPlayedMs(): Long = try {
        prefs?.getLong(KEY_SPIN_WHEEL_LAST_PLAYED, 0L) ?: 0L
    } catch (e: Throwable) {
        e.printStackTrace()
        0L
    }

    fun saveSpinWheelLastPlayedMs(timestampMs: Long) {
        try {
            prefs?.edit()?.putLong(KEY_SPIN_WHEEL_LAST_PLAYED, timestampMs)?.apply()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    companion object {
        const val COOLDOWN_24H_MS = 24L * 60L * 60L * 1000L
        private const val PREFS_NAME = "gyannexa_player_meta_prefs"
        private const val KEY_HAS_CUSTOM_NAME = "has_custom_name"
        private const val KEY_CUSTOM_NAME = "custom_name"
        private const val KEY_COINS_SNAPSHOT = "coins_snapshot"
        private const val KEY_DIAMONDS_SNAPSHOT = "diamonds_snapshot"
        private const val KEY_PASS_XP = "pass_xp"
        private const val KEY_PREMIUM_UNLOCKED = "is_premium_pass_unlocked"
        private const val KEY_CLAIMED_FREE = "claimed_free_tiers"
        private const val KEY_CLAIMED_PREMIUM = "claimed_premium_tiers"
        private const val KEY_VIP_BADGE = "vip_badge_unlocked"
        private const val KEY_COSMETICS = "unlocked_cosmetics"
        private const val KEY_EQUIPPED_STRIKER = "equipped_striker_id"
        private const val KEY_UNLOCKED_STRIKERS = "unlocked_striker_ids"
        private const val KEY_UNLOCKED_AVATARS = "unlocked_avatar_ids"
        private const val KEY_SELECTED_AVATAR = "selected_avatar_id"
        private const val KEY_LUCKY_SHOT_LAST_PLAYED = "last_lucky_shot_timestamp"
        private const val KEY_SPIN_WHEEL_LAST_PLAYED = "last_spin_wheel_timestamp"
    }
}
