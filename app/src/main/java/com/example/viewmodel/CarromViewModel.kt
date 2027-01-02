package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundFeedback
import com.example.data.FirebaseInitHelper
import com.example.data.GamePreferences
import com.example.data.GameStrings
import com.example.data.OnlineLobbyPhase
import com.example.data.OnlineLobbyUiState
import com.example.data.OnlineMultiplayerRepository
import com.example.data.OnlineRoom
import com.example.data.PlayerMetaPrefs
import com.example.data.mapToDisc
import com.example.engine.CarromBotAI
import com.example.engine.CarromGeometry
import com.example.engine.CarromPhysics
import com.example.model.AppLanguage
import com.example.model.AppTab
import com.example.model.ArenaCatalog
import com.example.model.ArenaTable
import com.example.model.BotDifficulty
import com.example.model.CarromPassCatalog
import com.example.model.CarromPassState
import com.example.model.ChestSlotState
import com.example.model.ChestTier
import com.example.model.CoinType
import com.example.model.FloatingCallout
import com.example.model.GameMatchState
import com.example.model.GameMode
import com.example.model.GameRoute
import com.example.model.ImpactEffect
import com.example.model.LeaderboardEntry
import com.example.model.LobbyOverlay
import com.example.model.PlayerStats
import com.example.model.RuleStyle
import com.example.model.StrikerCatalog
import com.example.model.TurnPhase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.hypot

private data class PendingShotMeta(
    val strikerX: Float,
    val dirX: Float,
    val dirY: Float,
    val power: Float,
    val shooter: Int,
)

class CarromViewModel(
    application: Application,
    private val onlineRepo: OnlineMultiplayerRepository? = null,
    val currentUserId: String = "local_guest",
    private val initialGoogleName: String = "",
    initialRepoError: String? = null,
) : ViewModel() {
    private val appContext = application.applicationContext
    private var repoInitError: String? = initialRepoError

    private val repo: OnlineMultiplayerRepository? by lazy {
        onlineRepo ?: try {
            val db = FirebaseInitHelper.ensureInitialized(appContext)
            OnlineMultiplayerRepository(db, currentUserId = currentUserId)
        } catch (e: Throwable) {
            e.printStackTrace()
            repoInitError = e.localizedMessage ?: e.message ?: e.toString()
            null
        }
    }
    private val prefs = GamePreferences(application)
    private val metaPrefs = PlayerMetaPrefs(application)
    val sound = SoundFeedback(application)

    private val _stats = MutableStateFlow(PlayerStats())
    val stats: StateFlow<PlayerStats> = _stats.asStateFlow()

    private val _passState = MutableStateFlow(
        try {
            metaPrefs.loadPassState()
        } catch (e: Throwable) {
            e.printStackTrace()
            CarromPassState()
        },
    )
    val passState: StateFlow<CarromPassState> = _passState.asStateFlow()

    private val _unlockedAvatarIds = MutableStateFlow(
        try {
            metaPrefs.getUnlockedAvatarIds()
        } catch (e: Throwable) {
            e.printStackTrace()
            setOf("default")
        },
    )
    val unlockedAvatarIds: StateFlow<Set<String>> = _unlockedAvatarIds.asStateFlow()

    private val _selectedAvatarId = MutableStateFlow(
        try {
            metaPrefs.getSelectedAvatarId()
        } catch (e: Throwable) {
            e.printStackTrace()
            "default"
        },
    )
    val selectedAvatarId: StateFlow<String> = _selectedAvatarId.asStateFlow()

    private val _luckyShotLastPlayedMs = MutableStateFlow(
        try {
            metaPrefs.getLuckyShotLastPlayedMs()
        } catch (e: Throwable) {
            e.printStackTrace()
            0L
        },
    )
    val luckyShotLastPlayedMs: StateFlow<Long> = _luckyShotLastPlayedMs.asStateFlow()

    private val _spinWheelLastPlayedMs = MutableStateFlow(
        try {
            metaPrefs.getSpinWheelLastPlayedMs()
        } catch (e: Throwable) {
            e.printStackTrace()
            0L
        },
    )
    val spinWheelLastPlayedMs: StateFlow<Long> = _spinWheelLastPlayedMs.asStateFlow()

    private val _route = MutableStateFlow(GameRoute.LOBBY)
    val route: StateFlow<GameRoute> = _route.asStateFlow()

    private val _activeTab = MutableStateFlow(AppTab.HOME)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _overlay = MutableStateFlow(LobbyOverlay.NONE)
    val overlay: StateFlow<LobbyOverlay> = _overlay.asStateFlow()

    private val _lastOpenedChest = MutableStateFlow<ChestSlotState?>(null)
    val lastOpenedChest: StateFlow<ChestSlotState?> = _lastOpenedChest.asStateFlow()

    private val _match = MutableStateFlow(GameMatchState())
    val match: StateFlow<GameMatchState> = _match.asStateFlow()

    private val _onlineLobby = MutableStateFlow(OnlineLobbyUiState())
    val onlineLobby: StateFlow<OnlineLobbyUiState> = _onlineLobby.asStateFlow()

    private val _cloudLeaderboard = MutableStateFlow<List<LeaderboardEntry>>(emptyList())
    val cloudLeaderboard: StateFlow<List<LeaderboardEntry>> = _cloudLeaderboard.asStateFlow()

    private val _preferOnlineMode = MutableStateFlow(true)
    val preferOnlineMode: StateFlow<Boolean> = _preferOnlineMode.asStateFlow()

    private var turnPocketedCoins = mutableListOf<CoinType>()
    private var effectIdCounter = 1L
    private var botJob: Job? = null
    private var roomObserverJob: Job? = null
    private var chatObserverJob: Job? = null
    private var presenceJob: Job? = null
    private var chatClearP1Job: Job? = null
    private var chatClearP2Job: Job? = null

    private var lastSyncedShotSeq = 0
    private var lastChatSeenId: String? = null
    private var pendingLocalOnlineShot: PendingShotMeta? = null
    private var pendingAuthoritativeRoom: OnlineRoom? = null
    private var onlineMatchStartedForRoom: String? = null
    private var lastSyncedCoins = -1
    private var lastSyncedWins = -1
    private var currentPresenceStatus = "LOBBY"

    private val _pendingRuleForArena = MutableStateFlow(RuleStyle.DISC_POOL)
    val pendingRuleForArena: StateFlow<RuleStyle> = _pendingRuleForArena.asStateFlow()

    private val _pendingArenaNeeded = MutableStateFlow<ArenaTable?>(null)
    val pendingArenaNeeded: StateFlow<ArenaTable?> = _pendingArenaNeeded.asStateFlow()

    private val _pendingConfirmArena = MutableStateFlow<Pair<ArenaTable, RuleStyle>?>(null)
    val pendingConfirmArena: StateFlow<Pair<ArenaTable, RuleStyle>?> = _pendingConfirmArena.asStateFlow()

    val recommendedAffordableArena: ArenaTable
        get() = ArenaCatalog.all.lastOrNull { _stats.value.coins >= it.entryFee } ?: ArenaCatalog.all.first()

    private val opponentPool = listOf(
        "Jack" to 23,
        "Kirsten" to 26,
        "Vikram" to 19,
        "Ananya" to 31,
        "Rohan" to 14,
        "Priya" to 27,
        "Aarav" to 17,
        "Neha" to 22,
    )

    init {
        try {
            viewModelScope.launch {
                try {
                    prefs.statsFlow.collect { s ->
                        try {
                            val savedUnlocked = try {
                                metaPrefs.getUnlockedStrikerIds()
                            } catch (e: Throwable) {
                                e.printStackTrace()
                                emptySet()
                            }
                            val mergedUnlocked = (s.unlockedStrikerIds + savedUnlocked + "ivory_classic")
                            val savedEquipped = try {
                                metaPrefs.getEquippedStrikerId()
                            } catch (e: Throwable) {
                                e.printStackTrace()
                                null
                            }
                            val effectiveEquipped = if (savedEquipped != null && mergedUnlocked.contains(savedEquipped)) {
                                savedEquipped
                            } else {
                                s.selectedStrikerId
                            }
                            val customName = try {
                                metaPrefs.getCustomName()
                            } catch (e: Throwable) {
                                e.printStackTrace()
                                null
                            }
                            val effective = when {
                                customName != null -> s.copy(
                                    guestName = customName,
                                    guestLoggedIn = true,
                                    selectedStrikerId = effectiveEquipped,
                                    unlockedStrikerIds = mergedUnlocked,
                                )
                                !s.guestLoggedIn && initialGoogleName.isNotBlank() -> {
                                    val cleaned = initialGoogleName.take(15)
                                    try {
                                        prefs.saveGuestLogin(cleaned)
                                    } catch (e: Throwable) {
                                        e.printStackTrace()
                                    }
                                    s.copy(
                                        guestName = cleaned,
                                        guestLoggedIn = true,
                                        selectedStrikerId = effectiveEquipped,
                                        unlockedStrikerIds = mergedUnlocked,
                                    )
                                }
                                else -> s.copy(
                                    selectedStrikerId = effectiveEquipped,
                                    unlockedStrikerIds = mergedUnlocked,
                                )
                            }
                            _stats.value = effective
                            try {
                                metaPrefs.mirrorCurrencies(effective.coins, effective.gems)
                                metaPrefs.saveUnlockedStrikerIds(effective.unlockedStrikerIds)
                                metaPrefs.saveEquippedStrikerId(effective.selectedStrikerId)
                            } catch (e: Throwable) {
                                e.printStackTrace()
                            }
                            sound.soundEnabled = effective.soundEnabled
                            sound.hapticsEnabled = effective.hapticsEnabled
                            if (effective.coins != lastSyncedCoins || effective.matchesWon != lastSyncedWins) {
                                lastSyncedCoins = effective.coins
                                lastSyncedWins = effective.matchesWon
                                try {
                                    repo?.syncLeaderboard(
                                        name = effective.guestName,
                                        level = effective.level,
                                        coins = effective.coins,
                                        wins = effective.matchesWon,
                                    )
                                } catch (e: Throwable) {
                                    if (e is CancellationException) throw e
                                    e.printStackTrace()
                                }
                                try {
                                    repo?.upsertUserProfile(
                                        userId = currentUserId,
                                        name = effective.guestName,
                                        loginType = if (initialGoogleName.isNotBlank() || currentUserId != "local_guest") "google" else "guest",
                                        coins = effective.coins,
                                        diamonds = effective.gems,
                                    )
                                } catch (e: Throwable) {
                                    if (e is CancellationException) throw e
                                    e.printStackTrace()
                                }
                                try {
                                    repo?.updatePresence(
                                        name = effective.guestName,
                                        level = effective.level,
                                        status = currentPresenceStatus,
                                    )
                                } catch (e: Throwable) {
                                    if (e is CancellationException) throw e
                                    e.printStackTrace()
                                }
                            }
                        } catch (e: Throwable) {
                            if (e is CancellationException) throw e
                            e.printStackTrace()
                        }
                    }
                } catch (e: Throwable) {
                    if (e is CancellationException) throw e
                    e.printStackTrace()
                }
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
        try {
            startPresenceAndLeaderboardObservers()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
        viewModelScope.launch {
            try {
                val (remoteLuckyShot, remoteSpinWheel) = repo?.fetchEventCooldowns(currentUserId) ?: return@launch
                if (remoteLuckyShot > _luckyShotLastPlayedMs.value) {
                    _luckyShotLastPlayedMs.value = remoteLuckyShot
                    metaPrefs.saveLuckyShotLastPlayedMs(remoteLuckyShot)
                }
                if (remoteSpinWheel > _spinWheelLastPlayedMs.value) {
                    _spinWheelLastPlayedMs.value = remoteSpinWheel
                    metaPrefs.saveSpinWheelLastPlayedMs(remoteSpinWheel)
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                e.printStackTrace()
            }
        }
    }

    private fun startPresenceAndLeaderboardObservers() {
        val repo = try {
            this.repo
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        } ?: return
        presenceJob?.cancel()
        presenceJob = viewModelScope.launch {
            while (true) {
                try {
                    val s = _stats.value
                    repo.updatePresence(s.guestName, s.level, currentPresenceStatus)
                } catch (e: Throwable) {
                    if (e is CancellationException) throw e
                    e.printStackTrace()
                }
                delay(45_000L)
            }
        }
        viewModelScope.launch {
            try {
                repo.observeOnlineCount().collect { count ->
                    _onlineLobby.update { it.copy(onlineCount = count) }
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                e.printStackTrace()
            }
        }
        viewModelScope.launch {
            try {
                repo.observeLeaderboard().collect { list ->
                    val entries = list.mapIndexed { idx, row ->
                        LeaderboardEntry(
                            rank = idx + 1,
                            name = row.name,
                            level = row.level.toInt(),
                            coins = row.coins,
                            wins = row.wins.toInt(),
                            isYou = row.userId == currentUserId,
                        )
                    }
                    _cloudLeaderboard.value = entries
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                e.printStackTrace()
            }
        }
    }

    suspend fun cleanupBeforeSignOut() {
        try {
            cancelOnlineWaitOrLeave()
            repo?.removePresence()
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            e.printStackTrace()
        }
    }

    private fun updatePresenceStatus(status: String) {
        currentPresenceStatus = status
        val repo = try {
            this.repo
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        } ?: return
        viewModelScope.launch {
            try {
                val s = _stats.value
                repo.updatePresence(s.guestName, s.level, status)
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                e.printStackTrace()
            }
        }
    }

    fun setPreferOnlineMode(online: Boolean) {
        _preferOnlineMode.value = online
    }

    fun saveGuestLogin(name: String) {
        viewModelScope.launch {
            try {
                prefs.saveGuestLogin(name)
                _overlay.value = LobbyOverlay.NONE
                sound.playQueen()
                val s = _stats.value
                repo?.updatePresence(name, s.level, currentPresenceStatus)
                repo?.syncLeaderboard(name, s.level, s.coins, s.matchesWon)
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                e.printStackTrace()
            }
        }
    }

    // --- UNIVERSAL NAME CUSTOMIZATION (100 DIAMONDS) ---
    fun changePlayerNameWithDiamonds(newName: String, onResult: (Boolean, String) -> Unit) {
        try {
            val clean = newName.trim().take(15)
            if (clean.isEmpty()) {
                onResult(false, "Please enter a valid name.")
                return
            }
            val currentGems = _stats.value.gems
            val cost = CarromPassCatalog.NAME_CHANGE_COST_DIAMONDS
            if (currentGems < cost) {
                onResult(false, "You need 100 Diamonds to change your name. Play matches or check the Pass!")
                return
            }
            viewModelScope.launch {
                try {
                    val ok = prefs.saveCustomNameWithDiamondCost(clean, cost)
                    if (ok) {
                        metaPrefs.saveCustomName(clean)
                        val updatedGems = (_stats.value.gems - cost).coerceAtLeast(0)
                        metaPrefs.mirrorCurrencies(_stats.value.coins, updatedGems)
                        _stats.update { it.copy(guestName = clean, guestLoggedIn = true, gems = updatedGems) }
                        repo?.updatePresence(clean, _stats.value.level, currentPresenceStatus)
                        repo?.syncLeaderboard(clean, _stats.value.level, _stats.value.coins, _stats.value.matchesWon)
                        sound.playQueen()
                        onResult(true, "Name updated to $clean!")
                    } else {
                        onResult(false, "You need 100 Diamonds to change your name. Play matches or check the Pass!")
                    }
                } catch (e: Throwable) {
                    e.printStackTrace()
                    onResult(false, "Could not update name right now.")
                }
            }
        } catch (e: Throwable) {
            e.printStackTrace()
            onResult(false, "Could not update name right now.")
        }
    }

    // --- GYANNEXA CARROM PASS (FREE + 500 DIAMOND PREMIUM) ---
    fun addPassXp(amount: Int) {
        try {
            val updated = _passState.value.copy(
                passXp = (_passState.value.passXp + amount.coerceAtLeast(0)).coerceAtMost(9999),
                statusMessage = null,
            )
            _passState.value = updated
            metaPrefs.savePassState(updated)
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun unlockPremiumPass() {
        try {
            val state = _passState.value
            if (state.isPremiumUnlocked) return
            val cost = CarromPassCatalog.PREMIUM_COST_DIAMONDS
            if (_stats.value.gems < cost) {
                _passState.update {
                    it.copy(
                        statusMessage = "You need 500 Diamonds to unlock the Premium Pass!",
                        statusIsError = true,
                    )
                }
                return
            }
            viewModelScope.launch {
                try {
                    val ok = prefs.spendDiamonds(cost)
                    if (ok) {
                        val updatedPass = _passState.value.copy(
                            isPremiumUnlocked = true,
                            vipBadgeUnlocked = true,
                            statusMessage = "GyanNexa Carrom Pass Unlocked!",
                            statusIsError = false,
                        )
                        _passState.value = updatedPass
                        metaPrefs.savePassState(updatedPass)
                        val newGems = (_stats.value.gems - cost).coerceAtLeast(0)
                        metaPrefs.mirrorCurrencies(_stats.value.coins, newGems)
                        sound.playWin()
                    } else {
                        _passState.update {
                            it.copy(
                                statusMessage = "You need 500 Diamonds to unlock the Premium Pass!",
                                statusIsError = true,
                            )
                        }
                    }
                } catch (e: Throwable) {
                    e.printStackTrace()
                }
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun claimFreePassTier(tierNumber: Int) {
        try {
            val tier = CarromPassCatalog.tiers.firstOrNull { it.tier == tierNumber } ?: return
            val state = _passState.value
            if (state.passXp < tier.requiredXp || state.claimedFreeTiers.contains(tierNumber)) return
            val reward = tier.freeReward
            viewModelScope.launch {
                try {
                    if (reward.coins > 0 || reward.diamonds > 0) {
                        prefs.addCoinsAndGems(reward.coins, reward.diamonds)
                    }
                    if (!reward.avatarId.isNullOrBlank()) {
                        metaPrefs.addUnlockedAvatarId(reward.avatarId)
                        _unlockedAvatarIds.update { it + reward.avatarId }
                    }
                    val updated = _passState.value.copy(
                        claimedFreeTiers = _passState.value.claimedFreeTiers + tierNumber,
                        statusMessage = "Claimed Tier $tierNumber Free: ${reward.title}!",
                        statusIsError = false,
                    )
                    _passState.value = updated
                    metaPrefs.savePassState(updated)
                    sound.playQueen()
                } catch (e: Throwable) {
                    e.printStackTrace()
                }
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun claimPremiumPassTier(tierNumber: Int) {
        try {
            val tier = CarromPassCatalog.tiers.firstOrNull { it.tier == tierNumber } ?: return
            val state = _passState.value
            if (!state.isPremiumUnlocked) {
                _passState.update {
                    it.copy(
                        statusMessage = "Unlock Premium Pass (500 💎) to claim this reward!",
                        statusIsError = true,
                    )
                }
                return
            }
            if (state.passXp < tier.requiredXp || state.claimedPremiumTiers.contains(tierNumber)) return
            val reward = tier.premiumReward
            viewModelScope.launch {
                try {
                    if (reward.coins > 0 || reward.diamonds > 0) {
                        prefs.addCoinsAndGems(reward.coins, reward.diamonds)
                    }
                    if (!reward.unlockStrikerId.isNullOrBlank()) {
                        prefs.unlockStrikerFree(reward.unlockStrikerId)
                        metaPrefs.addUnlockedStrikerId(reward.unlockStrikerId)
                    }
                    if (!reward.cosmeticId.isNullOrBlank()) {
                        metaPrefs.addUnlockedCosmetic(reward.cosmeticId)
                    }
                    if (!reward.avatarId.isNullOrBlank()) {
                        metaPrefs.addUnlockedAvatarId(reward.avatarId)
                        _unlockedAvatarIds.update { it + reward.avatarId }
                    }
                    val updated = _passState.value.copy(
                        claimedPremiumTiers = _passState.value.claimedPremiumTiers + tierNumber,
                        vipBadgeUnlocked = _passState.value.vipBadgeUnlocked || reward.isVipBadge,
                        statusMessage = "Claimed Tier $tierNumber Premium: ${reward.title}!",
                        statusIsError = false,
                    )
                    _passState.value = updated
                    metaPrefs.savePassState(updated)
                    sound.playWin()
                } catch (e: Throwable) {
                    e.printStackTrace()
                }
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    // --- ONLINE CUSTOM ROOMS & MATCHMAKING ---
    fun createCustomRoom(ruleStyle: RuleStyle, arena: ArenaTable = ArenaCatalog.byId(_stats.value.selectedArenaId)) {
        if (_onlineLobby.value.isBusy) return
        _onlineLobby.update {
            it.copy(
                phase = OnlineLobbyPhase.WAITING_CUSTOM_ROOM,
                isPrivateRoom = true,
                ruleStyle = ruleStyle,
                arenaId = arena.id,
                errorMessage = null,
                statusMessage = "Creating room...",
                isBusy = true,
                needsGoogleSignIn = false,
            )
        }
        _overlay.value = LobbyOverlay.ONLINE_WAIT
        val repo = this.repo
        if (repo == null) {
            val reason = repoInitError ?: if (onlineRepo == null) "onlineRepo == null" else "repo == null"
            _onlineLobby.update {
                it.copy(
                    phase = OnlineLobbyPhase.ERROR,
                    errorMessage = "Online service unavailable right now ($reason). Please try again!",
                    isBusy = false,
                )
            }
            return
        }
        viewModelScope.launch {
            try {
                val s = _stats.value
                val result = repo.createRoom(
                    hostName = s.guestName,
                    hostLevel = s.level,
                    ruleStyle = ruleStyle,
                    arena = arena,
                    isPrivate = true,
                )
                result.onSuccess { room ->
                    updatePresenceStatus("MATCHMAKING")
                    _onlineLobby.update {
                        it.copy(
                            phase = OnlineLobbyPhase.WAITING_CUSTOM_ROOM,
                            roomCode = room.roomCode,
                            isPrivateRoom = true,
                            ruleStyle = ruleStyle,
                            arenaId = arena.id,
                            statusMessage = "Share code ${room.roomCode} with your friend!",
                            isBusy = false,
                        )
                    }
                    startObservingRoom(room.roomCode, isPrivate = true, ruleStyle = ruleStyle, arena = arena)
                }.onFailure { err ->
                    _onlineLobby.update {
                        it.copy(
                            phase = OnlineLobbyPhase.ERROR,
                            errorMessage = err.localizedMessage ?: "Failed to create room.",
                            isBusy = false,
                        )
                    }
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                e.printStackTrace()
                _onlineLobby.update {
                    it.copy(
                        phase = OnlineLobbyPhase.ERROR,
                        errorMessage = e.localizedMessage ?: "Failed to create room.",
                        isBusy = false,
                    )
                }
            }
        }
    }

    fun joinCustomRoom(code: String) {
        val clean = code.trim().uppercase()
        if (clean.length != 6) {
            _onlineLobby.update {
                it.copy(
                    phase = OnlineLobbyPhase.ERROR,
                    errorMessage = "Please enter a valid 6-character room code.",
                )
            }
            _overlay.value = LobbyOverlay.ONLINE_WAIT
            return
        }
        _onlineLobby.update {
            it.copy(
                phase = OnlineLobbyPhase.SEARCHING_MATCH,
                roomCode = clean,
                errorMessage = null,
                statusMessage = "Joining room $clean...",
                isBusy = true,
                needsGoogleSignIn = false,
            )
        }
        _overlay.value = LobbyOverlay.ONLINE_WAIT
        val repo = this.repo
        if (repo == null) {
            val reason = repoInitError ?: if (onlineRepo == null) "onlineRepo == null" else "repo == null"
            _onlineLobby.update {
                it.copy(
                    phase = OnlineLobbyPhase.ERROR,
                    errorMessage = "Online service unavailable right now ($reason). Please try again!",
                    isBusy = false,
                )
            }
            return
        }
        viewModelScope.launch {
            try {
                val s = _stats.value
                val result = repo.joinRoomByCode(clean, s.guestName, s.level)
                result.onSuccess { room ->
                    val arena = ArenaCatalog.byId(room.arenaId)
                    val rule = room.parsedRuleStyle()
                    _onlineLobby.update { it.copy(isBusy = false, roomCode = room.roomCode) }
                    if (room.status == "PLAYING") {
                        startOnlineMatchFromRoom(room)
                    } else {
                        startObservingRoom(room.roomCode, isPrivate = room.isPrivate, ruleStyle = rule, arena = arena)
                    }
                }.onFailure { err ->
                    _onlineLobby.update {
                        it.copy(
                            phase = OnlineLobbyPhase.ERROR,
                            errorMessage = err.localizedMessage ?: "Could not join room.",
                            isBusy = false,
                        )
                    }
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                e.printStackTrace()
                _onlineLobby.update {
                    it.copy(
                        phase = OnlineLobbyPhase.ERROR,
                        errorMessage = e.localizedMessage ?: "Could not join room.",
                        isBusy = false,
                    )
                }
            }
        }
    }

    fun startOnlineMatchmaking(arena: ArenaTable, ruleStyle: RuleStyle) {
        if (_stats.value.coins < arena.entryFee) {
            _pendingArenaNeeded.value = arena
            _overlay.value = LobbyOverlay.INSUFFICIENT_COINS
            return
        }
        _onlineLobby.update {
            it.copy(
                phase = OnlineLobbyPhase.SEARCHING_MATCH,
                roomCode = "",
                isPrivateRoom = false,
                ruleStyle = ruleStyle,
                arenaId = arena.id,
                errorMessage = null,
                statusMessage = "Finding real player for ${arena.name}...",
                isBusy = true,
                needsGoogleSignIn = false,
            )
        }
        _overlay.value = LobbyOverlay.ONLINE_WAIT
        updatePresenceStatus("MATCHMAKING")
        val repo = this.repo
        if (repo == null) {
            val reason = repoInitError ?: if (onlineRepo == null) "onlineRepo == null" else "repo == null"
            _onlineLobby.update {
                it.copy(
                    phase = OnlineLobbyPhase.ERROR,
                    errorMessage = "Online service unavailable right now ($reason). Please try again!",
                    isBusy = false,
                )
            }
            return
        }
        viewModelScope.launch {
            try {
                val s = _stats.value
                val result = repo.findOrCreateMatchmakingRoom(
                    playerName = s.guestName,
                    playerLevel = s.level,
                    ruleStyle = ruleStyle,
                    arena = arena,
                )
                result.onSuccess { (room, joinedImmediately) ->
                    _onlineLobby.update {
                        it.copy(
                            roomCode = room.roomCode,
                            isBusy = false,
                            statusMessage = if (joinedImmediately) {
                                "Opponent found! Starting match..."
                            } else {
                                "Waiting for real player on ${arena.name}..."
                            },
                        )
                    }
                    if (joinedImmediately && room.status == "PLAYING") {
                        startOnlineMatchFromRoom(room)
                    } else {
                        startObservingRoom(room.roomCode, isPrivate = false, ruleStyle = ruleStyle, arena = arena)
                    }
                }.onFailure { err ->
                    _onlineLobby.update {
                        it.copy(
                            phase = OnlineLobbyPhase.ERROR,
                            errorMessage = err.localizedMessage ?: "Matchmaking failed.",
                            isBusy = false,
                        )
                    }
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                e.printStackTrace()
                _onlineLobby.update {
                    it.copy(
                        phase = OnlineLobbyPhase.ERROR,
                        errorMessage = e.localizedMessage ?: "Matchmaking failed.",
                        isBusy = false,
                    )
                }
            }
        }
    }

    fun switchWaitingToBotMatch() {
        val state = _onlineLobby.value
        val arena = ArenaCatalog.byId(state.arenaId)
        val rule = state.ruleStyle
        cancelOnlineWaitOrLeave()
        enterArenaMatch(arena, rule)
    }

    fun cancelOnlineWaitOrLeave() {
        val waitingCode = _onlineLobby.value.roomCode
        val wasWaiting = _onlineLobby.value.phase == OnlineLobbyPhase.WAITING_CUSTOM_ROOM ||
            _onlineLobby.value.phase == OnlineLobbyPhase.SEARCHING_MATCH
        roomObserverJob?.cancel()
        chatObserverJob?.cancel()
        if (wasWaiting && waitingCode.isNotBlank() && _route.value != GameRoute.PLAYING) {
            viewModelScope.launch {
                try {
                    repo?.deleteWaitingRoom(waitingCode)
                } catch (e: Throwable) {
                    if (e is CancellationException) throw e
                    e.printStackTrace()
                }
            }
        }
        _onlineLobby.update {
            it.copy(
                phase = OnlineLobbyPhase.IDLE,
                roomCode = "",
                errorMessage = null,
                statusMessage = "",
                isBusy = false,
                needsGoogleSignIn = false,
            )
        }
        if (_overlay.value == LobbyOverlay.ONLINE_WAIT) {
            _overlay.value = LobbyOverlay.NONE
        }
        updatePresenceStatus("LOBBY")
    }

    private fun startObservingRoom(
        roomCode: String,
        isPrivate: Boolean,
        ruleStyle: RuleStyle,
        arena: ArenaTable,
    ) {
        roomObserverJob?.cancel()
        onlineMatchStartedForRoom = null
        val repo = this.repo ?: return
        roomObserverJob = viewModelScope.launch {
            try {
                repo.observeRoom(roomCode).collect { room ->
                    if (room == null) {
                        if (_route.value == GameRoute.PLAYING && _match.value.onlineRoomCode == roomCode) {
                            _match.update { it.copy(opponentLeft = true, phase = TurnPhase.MATCH_OVER, winner = it.myPlayerIndex) }
                        } else if (_overlay.value == LobbyOverlay.ONLINE_WAIT) {
                            _onlineLobby.update { it.copy(phase = OnlineLobbyPhase.IDLE, roomCode = "") }
                            _overlay.value = LobbyOverlay.NONE
                        }
                        return@collect
                    }

                    if (room.status == "PLAYING" && onlineMatchStartedForRoom != room.roomCode) {
                        startOnlineMatchFromRoom(room)
                        return@collect
                    }

                    if (room.status == "ABANDONED" && _route.value == GameRoute.PLAYING && _match.value.onlineRoomCode == room.roomCode) {
                        val me = _match.value.myPlayerIndex
                        _match.update {
                            it.copy(
                                opponentLeft = true,
                                phase = TurnPhase.MATCH_OVER,
                                winner = me,
                                lastRewardCoins = if (it.entryFee > 0) it.winReward else 250,
                            )
                        }
                        return@collect
                    }

                    if (_route.value == GameRoute.PLAYING && _match.value.onlineRoomCode == room.roomCode) {
                        handleIncomingOnlineRoomUpdate(room)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _onlineLobby.update {
                    it.copy(
                        phase = OnlineLobbyPhase.ERROR,
                        errorMessage = e.localizedMessage ?: "Lost connection to room.",
                        isBusy = false,
                    )
                }
            }
        }
    }

    private fun startOnlineMatchFromRoom(room: OnlineRoom) {
        onlineMatchStartedForRoom = room.roomCode
        botJob?.cancel()
        turnPocketedCoins.clear()
        pendingLocalOnlineShot = null
        pendingAuthoritativeRoom = null
        lastSyncedShotSeq = room.shotSeq.toInt()
        lastChatSeenId = null

        val myIdx = if (room.hostId == currentUserId) 0 else 1
        val ruleStyle = room.parsedRuleStyle()
        val arena = ArenaCatalog.byId(room.arenaId)
        val entryFee = room.entryFee.toInt()
        val winReward = room.winReward.toInt()
        val discs = room.discs.mapNotNull { mapToDisc(it) }
            .ifEmpty { CarromPhysics.createInitialRack(includeQueen = ruleStyle != RuleStyle.DISC_POOL) }

        if (entryFee > 0 && !room.isPrivate) {
            viewModelScope.launch { prefs.spendCoins(entryFee) }
        }
        viewModelScope.launch {
            prefs.setSelectedArena(arena.id)
            prefs.setRuleStyle(ruleStyle)
        }
        updatePresenceStatus("PLAYING")

        val oppName = if (myIdx == 0) room.guestName.ifBlank { "Opponent" } else room.hostName.ifBlank { "Host" }
        val oppLevel = if (myIdx == 0) room.guestLevel.toInt().coerceAtLeast(1) else room.hostLevel.toInt().coerceAtLeast(1)
        val currentTurn = room.currentTurn.toInt().coerceIn(0, 1)
        val curY = CarromGeometry.baselineYForPlayer(currentTurn)
        val safeDiscs = CarromPhysics.placeStriker(discs, currentTurn, 0.5f)

        _overlay.value = LobbyOverlay.NONE
        _onlineLobby.update { it.copy(phase = OnlineLobbyPhase.IDLE, errorMessage = null, isBusy = false) }
        _match.value = GameMatchState(
            mode = GameMode.ONLINE_MULTIPLAYER,
            ruleStyle = ruleStyle,
            arenaId = arena.id,
            difficulty = arena.difficulty,
            entryFee = entryFee,
            winReward = winReward,
            discs = safeDiscs,
            currentPlayer = currentTurn,
            phase = TurnPhase.AIMING,
            strikerX = 0.5f,
            isStrikerBlocked = !CarromGeometry.isStrikerPositionClear(safeDiscs, 0.5f, curY),
            opponentName = oppName,
            opponentLevel = oppLevel,
            statusBanner = if (currentTurn == myIdx) strings().yourTurn else "$oppName's Turn",
            onlineRoomCode = room.roomCode,
            myPlayerIndex = myIdx,
            onlineHostUid = room.hostId,
            onlineGuestUid = room.guestId,
        )
        _route.value = GameRoute.PLAYING
        sound.playQueen()

        // Ensure room listener stays attached (needed for Guest joining immediately)
        if (roomObserverJob?.isActive != true) {
            startObservingRoom(room.roomCode, room.isPrivate, ruleStyle, arena)
        }
        startObservingChat(room.roomCode)
    }

    private fun startObservingChat(roomCode: String) {
        chatObserverJob?.cancel()
        val repo = this.repo ?: return
        chatObserverJob = viewModelScope.launch {
            repo.observeChatMessages(roomCode).collect { messages ->
                val historyPairs = messages.takeLast(12).map { msg ->
                    (msg.senderId == currentUserId) to msg.text
                }
                _match.update { it.copy(chatHistory = historyPairs) }

                val latest = messages.lastOrNull()
                if (latest != null && latest.id != lastChatSeenId) {
                    val isInitialLoad = lastChatSeenId == null
                    lastChatSeenId = latest.id
                    if (!isInitialLoad) {
                        val isMe = latest.senderId == currentUserId
                        if (isMe) {
                            showP1Bubble(latest.text)
                        } else {
                            sound.playPocket()
                            showP2Bubble(latest.text)
                        }
                    }
                }
            }
        }
    }

    private fun showP1Bubble(text: String) {
        _match.update { it.copy(p1ChatBubble = text) }
        chatClearP1Job?.cancel()
        chatClearP1Job = viewModelScope.launch {
            delay(3600L)
            _match.update { if (it.p1ChatBubble == text) it.copy(p1ChatBubble = null) else it }
        }
    }

    private fun showP2Bubble(text: String) {
        _match.update { it.copy(p2ChatBubble = text) }
        chatClearP2Job?.cancel()
        chatClearP2Job = viewModelScope.launch {
            delay(3600L)
            _match.update { if (it.p2ChatBubble == text) it.copy(p2ChatBubble = null) else it }
        }
    }

    private fun handleIncomingOnlineRoomUpdate(room: OnlineRoom) {
        val state = _match.value
        val incomingSeq = room.shotSeq.toInt()
        if (incomingSeq <= lastSyncedShotSeq) return
        val myIdx = state.myPlayerIndex
        if (room.lastShooter.toInt() == myIdx) {
            lastSyncedShotSeq = incomingSeq
            return
        }

        lastSyncedShotSeq = incomingSeq
        pendingAuthoritativeRoom = room

        // If the shot jumped ahead or game already ended, apply immediately
        if (state.phase == TurnPhase.MOVING || room.status == "FINISHED" || room.lastPower <= 0.01) {
            applyAuthoritativeRoomState(room)
            return
        }

        // Smoothly replay opponent's live shot!
        val shooter = room.lastShooter.toInt().coerceIn(0, 1)
        val positioned = CarromPhysics.placeStriker(state.discs, shooter, room.lastStrikerX.toFloat())
        val launched = CarromPhysics.launchStriker(
            discs = positioned,
            dirX = room.lastDirX.toFloat(),
            dirY = room.lastDirY.toFloat(),
            powerFraction = room.lastPower.toFloat(),
            powerBonus = 0.20f,
        )
        turnPocketedCoins.clear()
        sound.playLaunch(room.lastPower.toFloat())
        _match.update {
            it.copy(
                discs = launched,
                currentPlayer = shooter,
                phase = TurnPhase.MOVING,
                isDraggingAim = false,
                shotCount = it.shotCount + 1,
                statusBanner = null,
            )
        }
    }

    private fun applyAuthoritativeRoomState(room: OnlineRoom) {
        pendingAuthoritativeRoom = null
        val state = _match.value
        val myIdx = state.myPlayerIndex
        val nextTurn = room.currentTurn.toInt().coerceIn(0, 1)
        val nextY = CarromGeometry.baselineYForPlayer(nextTurn)
        val discsRaw = room.discs.mapNotNull { mapToDisc(it) }
        val baseDiscs = if (discsRaw.isNotEmpty()) discsRaw else state.discs
        val nextDiscs = CarromPhysics.placeStriker(baseDiscs, nextTurn, 0.5f)
        val isFinished = room.status == "FINISHED"
        val winnerVal = if (room.winner.toInt() in -1..1) room.winner.toInt() else null

        if (isFinished && winnerVal != null) {
            val won = winnerVal == myIdx
            val reward = when {
                won -> room.winReward.toInt()
                winnerVal == -1 -> room.entryFee.toInt()
                else -> 0
            }
            sound.playWin()
            viewModelScope.launch {
                prefs.recordMatchResult(won = won, rewardCoins = reward)
            }
        }

        _match.update {
            it.copy(
                discs = nextDiscs,
                currentPlayer = nextTurn,
                phase = if (isFinished) TurnPhase.MATCH_OVER else TurnPhase.AIMING,
                p1Score = room.p1Score.toInt(),
                p2Score = room.p2Score.toInt(),
                p1WhiteCount = room.p1WhiteCount.toInt(),
                p1BlackCount = room.p1BlackCount.toInt(),
                p2WhiteCount = room.p2WhiteCount.toInt(),
                p2BlackCount = room.p2BlackCount.toInt(),
                p1HasQueen = room.p1HasQueen,
                p2HasQueen = room.p2HasQueen,
                pendingQueenPlayer = if (room.pendingQueenPlayer.toInt() in 0..1) room.pendingQueenPlayer.toInt() else null,
                strikerX = 0.5f,
                isStrikerBlocked = !CarromGeometry.isStrikerPositionClear(nextDiscs, 0.5f, nextY),
                winner = winnerVal,
                lastRewardCoins = if (isFinished) {
                    if (winnerVal == myIdx) room.winReward.toInt()
                    else if (winnerVal == -1) room.entryFee.toInt()
                    else 0
                } else it.lastRewardCoins,
                statusBanner = when {
                    isFinished -> null
                    nextTurn == myIdx -> strings().yourTurn
                    else -> "${it.opponentName}'s Turn"
                },
            )
        }
    }

    // --- CHAT ---
    fun toggleChat(open: Boolean) {
        _match.update { it.copy(chatOpen = open) }
    }

    fun sendChatMessage(rawText: String) {
        val text = rawText.trim().take(60)
        if (text.isBlank()) return
        val state = _match.value

        if (state.mode == GameMode.ONLINE_MULTIPLAYER && state.onlineRoomCode != null) {
            _match.update { it.copy(chatOpen = false) }
            showP1Bubble(text)
            sound.playPocket()
            viewModelScope.launch {
                repo?.sendChatMessage(
                    roomCode = state.onlineRoomCode,
                    hostUid = state.onlineHostUid,
                    guestUid = state.onlineGuestUid,
                    senderName = _stats.value.guestName,
                    text = text,
                )
            }
            return
        }

        // Offline / Bot chat
        _match.update {
            it.copy(
                p1ChatBubble = text,
                chatOpen = false,
                chatHistory = (it.chatHistory + (true to text)).takeLast(12),
            )
        }
        sound.playPocket()
        showP1Bubble(text)
        if (state.mode == GameMode.VS_BOT) {
            val lower = text.lowercase()
            val reply = when {
                lower.contains("hi") || lower.contains("hello") -> "Hey! Good luck!"
                lower.contains("nice") || lower.contains("wow") -> "Thanks! You too!"
                lower.contains("luck") -> "All the best!"
                lower.contains("oops") || lower.contains("sorry") -> "No worries!"
                lower.contains("hurry") -> "Aiming carefully!"
                lower.contains("rematch") -> "Bring it on!"
                else -> listOf("Nice shot!", "Let's play!", "Haha good one!", "Watch this!").random()
            }
            chatClearP2Job?.cancel()
            chatClearP2Job = viewModelScope.launch {
                delay(1100L)
                _match.update {
                    it.copy(
                        p2ChatBubble = reply,
                        chatHistory = (it.chatHistory + (false to reply)).takeLast(12),
                    )
                }
                delay(3400L)
                _match.update { if (it.p2ChatBubble == reply) it.copy(p2ChatBubble = null) else it }
            }
        }
    }

    private fun strings(): GameStrings = GameStrings(_stats.value.language)

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun openOverlay(overlay: LobbyOverlay) {
        _overlay.value = overlay
    }

    fun closeOverlay() {
        if (_overlay.value == LobbyOverlay.ONLINE_WAIT) {
            cancelOnlineWaitOrLeave()
        } else {
            _overlay.value = LobbyOverlay.NONE
        }
    }

    fun openArenaSelector(ruleStyle: RuleStyle) {
        _pendingRuleForArena.value = ruleStyle
        viewModelScope.launch { prefs.setRuleStyle(ruleStyle) }
        _route.value = GameRoute.ARENA_SELECT
    }

    fun backFromArenaSelector() {
        _route.value = GameRoute.LOBBY
    }

    fun setDifficulty(diff: BotDifficulty) {
        viewModelScope.launch { prefs.setDifficulty(diff) }
    }

    fun setRuleStyle(rule: RuleStyle) {
        viewModelScope.launch { prefs.setRuleStyle(rule) }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { prefs.setLanguage(lang) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setSound(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setHaptics(enabled) }
    }

    fun setAimGuideEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setAimGuide(enabled) }
    }

    fun unlockOrEquipStriker(id: String) {
        try {
            val skin = StrikerCatalog.byId(id)
            val alreadyUnlocked = _stats.value.unlockedStrikerIds.contains(skin.id)
            viewModelScope.launch {
                try {
                    val ok = when {
                        alreadyUnlocked -> {
                            metaPrefs.saveEquippedStrikerId(skin.id)
                            prefs.unlockAndEquipStriker(skin.id, 0)
                            true
                        }
                        skin.diamondPrice > 0 -> {
                            val unlocked = prefs.unlockAndEquipStrikerWithDiamonds(skin.id, skin.diamondPrice)
                            if (unlocked) {
                                metaPrefs.addUnlockedStrikerId(skin.id)
                                metaPrefs.saveEquippedStrikerId(skin.id)
                            }
                            unlocked
                        }
                        else -> {
                            val unlocked = prefs.unlockAndEquipStriker(skin.id, skin.price)
                            if (unlocked) {
                                metaPrefs.addUnlockedStrikerId(skin.id)
                                metaPrefs.saveEquippedStrikerId(skin.id)
                            }
                            unlocked
                        }
                    }
                    if (ok) {
                        _stats.update { cur ->
                            cur.copy(
                                selectedStrikerId = skin.id,
                                unlockedStrikerIds = cur.unlockedStrikerIds + skin.id,
                            )
                        }
                        sound.playQueen()
                    } else {
                        sound.playFoul()
                    }
                } catch (e: Throwable) {
                    e.printStackTrace()
                }
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun claimFreeReward() {
        viewModelScope.launch {
            val ok = prefs.claimFreeReward(coinsGain = 500, gemsGain = 2)
            if (ok) sound.playQueen()
        }
    }

    fun claimGiftBox() {
        viewModelScope.launch {
            prefs.claimGift(coinsGain = 1500, gemsGain = 5)
            sound.playWin()
        }
    }

    fun selectAvatar(avatarId: String) {
        try {
            if (_unlockedAvatarIds.value.contains(avatarId) || avatarId == "default") {
                _selectedAvatarId.value = avatarId
                metaPrefs.saveSelectedAvatarId(avatarId)
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun claimSpinPrize(coinsGain: Int, gemsGain: Int) {
        val now = System.currentTimeMillis()
        if (now - _spinWheelLastPlayedMs.value < PlayerMetaPrefs.COOLDOWN_24H_MS) return
        _spinWheelLastPlayedMs.value = now
        metaPrefs.saveSpinWheelLastPlayedMs(now)
        viewModelScope.launch {
            try {
                prefs.claimSpinReward(coinsGain, gemsGain)
                sound.playWin()
                repo?.syncEventCooldown(currentUserId, "lastSpinWheelMs", now)
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    fun claimLuckyShotPrize(coinsGain: Int, gemsGain: Int) {
        val now = System.currentTimeMillis()
        if (now - _luckyShotLastPlayedMs.value < PlayerMetaPrefs.COOLDOWN_24H_MS) return
        _luckyShotLastPlayedMs.value = now
        metaPrefs.saveLuckyShotLastPlayedMs(now)
        viewModelScope.launch {
            try {
                prefs.addCoinsAndGems(coinsGain, gemsGain)
                sound.playWin()
                repo?.syncEventCooldown(currentUserId, "lastLuckyShotMs", now)
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    fun exchangeGemsForCoins(gemCost: Int, coinsGain: Int) {
        viewModelScope.launch {
            val ok = prefs.spendGemsForCoins(gemCost, coinsGain)
            if (ok) sound.playQueen() else sound.playFoul()
        }
    }

    fun openChestSlot(index: Int) {
        viewModelScope.launch {
            val opened = prefs.openChest(index)
            if (opened != null) {
                _lastOpenedChest.value = opened
                _overlay.value = LobbyOverlay.CHEST_OPEN
                sound.playWin()
            }
        }
    }

    fun requestArenaEntry(arena: ArenaTable, ruleStyle: RuleStyle) {
        if (_stats.value.coins < arena.entryFee) {
            _pendingArenaNeeded.value = arena
            _overlay.value = LobbyOverlay.INSUFFICIENT_COINS
            return
        }
        _pendingConfirmArena.value = arena to ruleStyle
    }

    fun cancelArenaEntry() {
        _pendingConfirmArena.value = null
    }

    fun confirmArenaEntry() {
        val pending = _pendingConfirmArena.value ?: return
        _pendingConfirmArena.value = null
        if (_preferOnlineMode.value) {
            startOnlineMatchmaking(pending.first, pending.second)
        } else {
            enterArenaMatch(pending.first, pending.second)
        }
    }

    fun claimEmergencyRefillAndPlay(arena: ArenaTable, ruleStyle: RuleStyle) {
        viewModelScope.launch {
            prefs.addCoinsAndGems(coinsDelta = 1000, gemsDelta = 0)
            _overlay.value = LobbyOverlay.NONE
            sound.playQueen()
            if (arena.entryFee <= 1000) {
                if (_preferOnlineMode.value) startOnlineMatchmaking(arena, ruleStyle)
                else enterArenaMatch(arena, ruleStyle)
            }
        }
    }

    fun enterArenaMatch(arena: ArenaTable, ruleStyle: RuleStyle) {
        viewModelScope.launch {
            val currentCoins = _stats.value.coins
            if (currentCoins < arena.entryFee) {
                _pendingArenaNeeded.value = arena
                _overlay.value = LobbyOverlay.INSUFFICIENT_COINS
                return@launch
            }
            val deducted = prefs.spendCoins(arena.entryFee)
            if (!deducted) {
                _pendingArenaNeeded.value = arena
                _overlay.value = LobbyOverlay.INSUFFICIENT_COINS
                return@launch
            }
            prefs.setSelectedArena(arena.id)
            prefs.setRuleStyle(ruleStyle)
            launchMatchInternal(
                mode = GameMode.VS_BOT,
                ruleStyle = ruleStyle,
                arena = arena,
            )
        }
    }

    fun startPassAndPlay(ruleStyle: RuleStyle) {
        val arena = ArenaCatalog.byId(_stats.value.selectedArenaId)
        launchMatchInternal(
            mode = GameMode.PASS_AND_PLAY,
            ruleStyle = ruleStyle,
            arena = arena,
        )
    }

    fun startPractice(ruleStyle: RuleStyle) {
        val arena = ArenaCatalog.byId(_stats.value.selectedArenaId)
        launchMatchInternal(
            mode = GameMode.PRACTICE,
            ruleStyle = ruleStyle,
            arena = arena,
        )
    }

    private fun launchMatchInternal(mode: GameMode, ruleStyle: RuleStyle, arena: ArenaTable) {
        botJob?.cancel()
        roomObserverJob?.cancel()
        chatObserverJob?.cancel()
        pendingLocalOnlineShot = null
        pendingAuthoritativeRoom = null
        turnPocketedCoins.clear()
        val includeQueen = ruleStyle != RuleStyle.DISC_POOL
        val rack = CarromPhysics.createInitialRack(includeQueen = includeQueen)
        val str = strings()
        val startX = 0.5f
        val fee = if (mode == GameMode.VS_BOT) arena.entryFee else 0
        val winReward = if (mode == GameMode.VS_BOT) arena.winReward else 250
        val (oppName, oppLvl) = opponentPool.random()
        updatePresenceStatus("PLAYING")
        _match.value = GameMatchState(
            mode = mode,
            ruleStyle = ruleStyle,
            arenaId = arena.id,
            difficulty = arena.difficulty,
            entryFee = fee,
            winReward = winReward,
            discs = rack,
            currentPlayer = 0,
            phase = TurnPhase.AIMING,
            strikerX = startX,
            isStrikerBlocked = !CarromGeometry.isStrikerPositionClear(
                rack,
                startX,
                CarromGeometry.baselineYForPlayer(0),
            ),
            practiceRemaining = if (includeQueen) 19 else 18,
            statusBanner = if (mode == GameMode.PRACTICE) str.slideStrikerHint else null,
            opponentName = if (mode == GameMode.PASS_AND_PLAY) "Player 2" else oppName,
            opponentLevel = if (mode == GameMode.PASS_AND_PLAY) 1 else oppLvl,
            myPlayerIndex = 0,
        )
        _route.value = GameRoute.PLAYING
    }

    fun restartMatch() {
        val current = _match.value
        val arena = ArenaCatalog.byId(current.arenaId)
        when (current.mode) {
            GameMode.ONLINE_MULTIPLAYER -> {
                exitToLobby()
                startOnlineMatchmaking(arena, current.ruleStyle)
            }
            GameMode.VS_BOT -> enterArenaMatch(arena, current.ruleStyle)
            GameMode.PASS_AND_PLAY -> startPassAndPlay(current.ruleStyle)
            GameMode.PRACTICE -> startPractice(current.ruleStyle)
        }
    }

    fun exitToLobby() {
        botJob?.cancel()
        val current = _match.value
        if (current.mode == GameMode.ONLINE_MULTIPLAYER &&
            current.onlineRoomCode != null &&
            current.phase != TurnPhase.MATCH_OVER
        ) {
            val winnerIfLeft = 1 - current.myPlayerIndex
            viewModelScope.launch {
                repo?.abandonRoom(current.onlineRoomCode, winnerIfLeft)
            }
        }
        roomObserverJob?.cancel()
        chatObserverJob?.cancel()
        pendingLocalOnlineShot = null
        pendingAuthoritativeRoom = null
        onlineMatchStartedForRoom = null
        _match.update { it.copy(paused = false, showRulesDialog = false, isDraggingAim = false, onlineRoomCode = null) }
        _route.value = GameRoute.LOBBY
        updatePresenceStatus("LOBBY")
    }

    fun togglePause(show: Boolean) {
        _match.update { it.copy(paused = show, isDraggingAim = false) }
    }

    fun toggleRulesDialog(show: Boolean) {
        _match.update { it.copy(showRulesDialog = show) }
    }

    private fun isLocalPlayerTurn(state: GameMatchState): Boolean =
        when (state.mode) {
            GameMode.ONLINE_MULTIPLAYER -> state.currentPlayer == state.myPlayerIndex
            GameMode.VS_BOT -> state.currentPlayer == 0
            GameMode.PASS_AND_PLAY, GameMode.PRACTICE -> true
        }

    fun setStrikerBaselineX(normalizedX: Float) {
        _match.update { state ->
            if (state.phase != TurnPhase.AIMING || state.paused || !isLocalPlayerTurn(state)) return@update state
            val clamped = normalizedX.coerceIn(CarromGeometry.STRIKER_MIN_X, CarromGeometry.STRIKER_MAX_X)
            val y = CarromGeometry.baselineYForPlayer(state.currentPlayer)
            val blocked = !CarromGeometry.isStrikerPositionClear(state.discs, clamped, y)
            state.copy(
                strikerX = clamped,
                isStrikerBlocked = blocked,
                discs = CarromPhysics.placeStriker(state.discs, state.currentPlayer, clamped),
            )
        }
    }

    fun beginAimDrag(boardX: Float, boardY: Float) {
        _match.update { state ->
            if (state.phase != TurnPhase.AIMING || state.paused || state.isStrikerBlocked || !isLocalPlayerTurn(state)) {
                return@update state
            }
            val striker = state.discs.firstOrNull { it.type == CoinType.STRIKER } ?: return@update state
            if (hypot(boardX - striker.x, boardY - striker.y) > 0.14f) return@update state
            state.copy(
                isDraggingAim = true,
                aimStartX = striker.x,
                aimStartY = striker.y,
                aimPullX = striker.x,
                aimPullY = striker.y,
            )
        }
    }

    fun updateAimDrag(boardX: Float, boardY: Float) {
        _match.update { state ->
            if (!state.isDraggingAim) return@update state
            val dx = boardX - state.aimStartX
            val dy = boardY - state.aimStartY
            val dist = hypot(dx, dy)
            val clampedX: Float
            val clampedY: Float
            if (dist > CarromGeometry.MAX_PULL_DISTANCE) {
                val scale = CarromGeometry.MAX_PULL_DISTANCE / dist
                clampedX = state.aimStartX + dx * scale
                clampedY = state.aimStartY + dy * scale
            } else {
                clampedX = boardX
                clampedY = boardY
            }
            state.copy(aimPullX = clampedX, aimPullY = clampedY)
        }
    }

    fun releaseAimDrag() {
        val state = _match.value
        if (!state.isDraggingAim) return
        val pullDx = state.aimStartX - state.aimPullX
        val pullDy = state.aimStartY - state.aimPullY
        val pullDist = hypot(pullDx, pullDy)
        if (pullDist < CarromGeometry.CANCEL_PULL_DISTANCE) {
            _match.update { it.copy(isDraggingAim = false) }
            return
        }
        val power = ((pullDist - CarromGeometry.CANCEL_PULL_DISTANCE) /
            (CarromGeometry.MAX_PULL_DISTANCE - CarromGeometry.CANCEL_PULL_DISTANCE))
            .coerceIn(0.08f, 1f)
        if (state.mode == GameMode.ONLINE_MULTIPLAYER) {
            pendingLocalOnlineShot = PendingShotMeta(
                strikerX = state.aimStartX,
                dirX = pullDx,
                dirY = pullDy,
                power = power,
                shooter = state.myPlayerIndex,
            )
        }
        fireShot(pullDx, pullDy, power)
    }

    fun cancelAimDrag() {
        _match.update { it.copy(isDraggingAim = false) }
    }

    private fun fireShot(dirX: Float, dirY: Float, power: Float) {
        val state = _match.value
        val activeSkin = if (state.currentPlayer == state.myPlayerIndex) {
            StrikerCatalog.byId(_stats.value.selectedStrikerId)
        } else {
            StrikerCatalog.byId("royal_compass")
        }
        turnPocketedCoins.clear()
        val launchedDiscs = CarromPhysics.launchStriker(
            discs = state.discs,
            dirX = dirX,
            dirY = dirY,
            powerFraction = power,
            powerBonus = if (state.mode == GameMode.ONLINE_MULTIPLAYER) 0.20f else activeSkin.powerBonus,
        )
        sound.playLaunch(power)
        _match.update {
            it.copy(
                discs = launchedDiscs,
                isDraggingAim = false,
                phase = TurnPhase.MOVING,
                shotCount = it.shotCount + 1,
                statusBanner = null,
            )
        }
    }

    fun tickFrame(dtSeconds: Float) {
        val state = _match.value
        if (state.paused) return

        val hasEffects = state.effects.isNotEmpty() || state.callouts.isNotEmpty()
        if (state.phase != TurnPhase.MOVING && !hasEffects) return

        val updatedEffects = state.effects
            .map { it.copy(age = it.age + dtSeconds) }
            .filter { it.age < it.maxAge }
        val updatedCallouts = state.callouts
            .map { it.copy(age = it.age + dtSeconds, y = it.y - dtSeconds * 0.05f) }
            .filter { it.age < it.maxAge }

        if (state.phase != TurnPhase.MOVING) {
            _match.update { it.copy(effects = updatedEffects, callouts = updatedCallouts) }
            return
        }

        val step = CarromPhysics.step(state.discs, dtSeconds)
        val newEffects = updatedEffects.toMutableList()
        val newCallouts = updatedCallouts.toMutableList()
        val str = strings()

        step.collisionEvents.forEach { (cx, cy, intensity) ->
            sound.playClack(intensity)
            if (intensity > 0.34f) {
                newEffects.add(
                    ImpactEffect(
                        id = effectIdCounter++,
                        x = cx,
                        y = cy,
                        isPocket = false,
                        tintHex = 0xFFFDE68A,
                    )
                )
            }
        }

        step.newlyPocketed.forEachIndexed { idx, coin ->
            turnPocketedCoins.add(coin)
            val (px, py) = step.pocketEvents.getOrElse(idx) { 0.5f to 0.5f }
            val tint = when (coin) {
                CoinType.QUEEN -> 0xFFFF5C6C
                CoinType.STRIKER -> 0xFFEF4444
                CoinType.WHITE -> 0xFFFFF4DC
                CoinType.BLACK -> 0xFFE6B655
            }
            newEffects.add(
                ImpactEffect(
                    id = effectIdCounter++,
                    x = px,
                    y = py,
                    maxAge = 0.48f,
                    isPocket = true,
                    tintHex = tint,
                )
            )
            when (coin) {
                CoinType.QUEEN -> {
                    sound.playQueen()
                    newCallouts.add(
                        FloatingCallout(
                            id = effectIdCounter++,
                            x = px.coerceIn(0.18f, 0.82f),
                            y = py.coerceIn(0.16f, 0.84f),
                            text = str.queenCaptured,
                            isPositive = true,
                        )
                    )
                }
                CoinType.STRIKER -> {
                    sound.playFoul()
                    newCallouts.add(
                        FloatingCallout(
                            id = effectIdCounter++,
                            x = px.coerceIn(0.18f, 0.82f),
                            y = py.coerceIn(0.16f, 0.84f),
                            text = str.foulLabel,
                            isPositive = false,
                        )
                    )
                }
                CoinType.WHITE -> {
                    sound.playPocket()
                    val pts = if (state.ruleStyle == RuleStyle.FREESTYLE) "+20" else "+1"
                    newCallouts.add(
                        FloatingCallout(
                            id = effectIdCounter++,
                            x = px.coerceIn(0.18f, 0.82f),
                            y = py.coerceIn(0.16f, 0.84f),
                            text = pts,
                            isPositive = true,
                        )
                    )
                }
                CoinType.BLACK -> {
                    sound.playPocket()
                    val pts = if (state.ruleStyle == RuleStyle.FREESTYLE) "+10" else "+1"
                    newCallouts.add(
                        FloatingCallout(
                            id = effectIdCounter++,
                            x = px.coerceIn(0.18f, 0.82f),
                            y = py.coerceIn(0.16f, 0.84f),
                            text = pts,
                            isPositive = true,
                        )
                    )
                }
            }
        }

        _match.update {
            it.copy(
                discs = step.discs,
                effects = newEffects,
                callouts = newCallouts,
            )
        }

        if (!step.anyMoving) {
            val authRoom = pendingAuthoritativeRoom
            if (state.mode == GameMode.ONLINE_MULTIPLAYER && authRoom != null) {
                turnPocketedCoins.clear()
                applyAuthoritativeRoomState(authRoom)
            } else {
                resolveTurnEnd()
            }
        }
    }

    private fun resolveTurnEnd() {
        val state = _match.value
        val str = strings()
        val pocketed = turnPocketedCoins.toList()
        turnPocketedCoins.clear()

        val player = state.currentPlayer
        val fouled = pocketed.contains(CoinType.STRIKER)
        val queenPocketedThisTurn = pocketed.contains(CoinType.QUEEN)
        val nonStrikerCoins = pocketed.filter { it != CoinType.STRIKER && it != CoinType.QUEEN }

        var discs = state.discs.filterNot { it.pocketed && it.type != CoinType.STRIKER }
        var p1Score = state.p1Score
        var p2Score = state.p2Score
        var p1White = state.p1WhiteCount
        var p1Black = state.p1BlackCount
        var p2White = state.p2WhiteCount
        var p2Black = state.p2BlackCount
        var p1Queen = state.p1HasQueen
        var p2Queen = state.p2HasQueen
        var pendingQueen = state.pendingQueenPlayer
        var newStreak = state.currentStreak
        var banner: String? = null
        var earnedQueenForStats = false

        val whites = nonStrikerCoins.count { it == CoinType.WHITE }
        val blacks = nonStrikerCoins.count { it == CoinType.BLACK }
        if (player == 0) {
            p1White += whites
            p1Black += blacks
        } else {
            p2White += whites
            p2Black += blacks
        }

        val ownColor = if (player == 0) CoinType.WHITE else CoinType.BLACK
        val pocketedValidCoverCoin = when (state.ruleStyle) {
            RuleStyle.FREESTYLE -> nonStrikerCoins.isNotEmpty()
            RuleStyle.CARROM, RuleStyle.DISC_POOL -> nonStrikerCoins.contains(ownColor)
        }

        if (state.ruleStyle == RuleStyle.FREESTYLE) {
            val delta = whites * 20 + blacks * 10
            if (player == 0) p1Score += delta else p2Score += delta
        } else {
            if (player == 0) p1Score += whites * 10 else p2Score += blacks * 10
        }

        if (state.ruleStyle != RuleStyle.DISC_POOL) {
            if (queenPocketedThisTurn) {
                if (fouled) {
                    discs = CarromPhysics.returnCoinToCenter(discs, CoinType.QUEEN)
                    banner = str.queenReturned
                } else if (pocketedValidCoverCoin) {
                    if (player == 0) {
                        p1Queen = true
                        p1Score += 50
                        if (state.myPlayerIndex == 0) earnedQueenForStats = true
                    } else {
                        p2Queen = true
                        p2Score += 50
                        if (state.myPlayerIndex == 1) earnedQueenForStats = true
                    }
                    pendingQueen = null
                    banner = str.queenCovered
                } else {
                    pendingQueen = player
                    banner = str.coverQueenHint
                }
            } else if (pendingQueen == player) {
                if (!fouled && pocketedValidCoverCoin) {
                    if (player == 0) {
                        p1Queen = true
                        p1Score += 50
                        if (state.myPlayerIndex == 0) earnedQueenForStats = true
                    } else {
                        p2Queen = true
                        p2Score += 50
                        if (state.myPlayerIndex == 1) earnedQueenForStats = true
                    }
                    pendingQueen = null
                    banner = str.queenCovered
                } else {
                    discs = CarromPhysics.returnCoinToCenter(discs, CoinType.QUEEN)
                    pendingQueen = null
                    banner = str.queenReturned
                }
            }
        }

        if (fouled) {
            if (player == 0) {
                p1Score = (p1Score - 10).coerceAtLeast(0)
                if (state.ruleStyle != RuleStyle.FREESTYLE && p1White > 0) {
                    p1White--
                    discs = CarromPhysics.returnCoinToCenter(discs, CoinType.WHITE)
                }
                if (state.myPlayerIndex == 0) newStreak = 0
            } else {
                p2Score = (p2Score - 10).coerceAtLeast(0)
                if (state.ruleStyle != RuleStyle.FREESTYLE && p2Black > 0) {
                    p2Black--
                    discs = CarromPhysics.returnCoinToCenter(discs, CoinType.BLACK)
                }
                if (state.myPlayerIndex == 1) newStreak = 0
            }
            banner = str.foulLabel
        }

        if (player == state.myPlayerIndex && nonStrikerCoins.isNotEmpty()) {
            newStreak += nonStrikerCoins.size
            viewModelScope.launch {
                prefs.recordPocket(
                    count = nonStrikerCoins.size + (if (earnedQueenForStats) 1 else 0),
                    queenCaptured = earnedQueenForStats,
                    streak = newStreak,
                )
            }
        } else if (player == state.myPlayerIndex && !queenPocketedThisTurn) {
            newStreak = 0
        }

        val aliveCoins = discs.filter { !it.pocketed && it.type != CoinType.STRIKER }
        val whiteLeft = aliveCoins.count { it.type == CoinType.WHITE }
        val blackLeft = aliveCoins.count { it.type == CoinType.BLACK }
        val isMatchOver = when (state.mode) {
            GameMode.PRACTICE -> aliveCoins.isEmpty()
            else -> when (state.ruleStyle) {
                RuleStyle.FREESTYLE -> aliveCoins.isEmpty() || p1Score >= 160 || p2Score >= 160
                RuleStyle.CARROM, RuleStyle.DISC_POOL -> whiteLeft == 0 || blackLeft == 0
            }
        }

        val shotMeta = pendingLocalOnlineShot
        pendingLocalOnlineShot = null

        if (isMatchOver) {
            val winner = when (state.mode) {
                GameMode.PRACTICE -> 0
                else -> when {
                    state.ruleStyle != RuleStyle.FREESTYLE && whiteLeft == 0 -> 0
                    state.ruleStyle != RuleStyle.FREESTYLE && blackLeft == 0 -> 1
                    p1Score > p2Score -> 0
                    p2Score > p1Score -> 1
                    else -> -1
                }
            }
            val arena = ArenaCatalog.byId(state.arenaId)
            val iWon = winner == state.myPlayerIndex
            val consolation = if (winner != state.myPlayerIndex && winner != -1 && state.mode == GameMode.VS_BOT) {
                (arena.entryFee * 0.25f).toInt().coerceAtLeast(100)
            } else 0
            val reward = when (state.mode) {
                GameMode.PRACTICE -> 250
                GameMode.ONLINE_MULTIPLAYER -> when {
                    iWon -> state.winReward
                    winner == -1 -> state.entryFee
                    else -> 0
                }
                GameMode.VS_BOT -> when (winner) {
                    0 -> arena.winReward
                    -1 -> arena.entryFee
                    else -> consolation
                }
                GameMode.PASS_AND_PLAY -> 200
            }

            if (state.mode == GameMode.ONLINE_MULTIPLAYER && state.onlineRoomCode != null && shotMeta != null) {
                val nextSeq = lastSyncedShotSeq + 1
                lastSyncedShotSeq = nextSeq
                viewModelScope.launch {
                    repo?.publishShotAndState(
                        roomCode = state.onlineRoomCode,
                        shotSeq = nextSeq,
                        lastShooter = shotMeta.shooter,
                        lastStrikerX = shotMeta.strikerX,
                        lastDirX = shotMeta.dirX,
                        lastDirY = shotMeta.dirY,
                        lastPower = shotMeta.power,
                        currentTurn = player,
                        p1Score = p1Score,
                        p2Score = p2Score,
                        p1WhiteCount = p1White,
                        p1BlackCount = p1Black,
                        p2WhiteCount = p2White,
                        p2BlackCount = p2Black,
                        p1HasQueen = p1Queen,
                        p2HasQueen = p2Queen,
                        pendingQueenPlayer = pendingQueen,
                        winner = winner,
                        status = "FINISHED",
                        discs = discs,
                    )
                }
            }

            var chestEarned: ChestTier? = null
            if (iWon && (state.mode == GameMode.VS_BOT || state.mode == GameMode.ONLINE_MULTIPLAYER)) {
                chestEarned = when {
                    arena.entryFee >= 100_000 -> ChestTier.GOLD
                    arena.entryFee >= 5_000 -> ChestTier.SILVER
                    else -> ChestTier.WOODEN
                }
                val chestCoins = (arena.entryFee * 0.65f).toInt().coerceAtLeast(350)
                val chestGems = when (chestEarned) {
                    ChestTier.GOLD -> 12
                    ChestTier.SILVER -> 6
                    ChestTier.WOODEN -> 3
                }
                viewModelScope.launch {
                    prefs.awardChest(chestEarned, arena.name, chestCoins, chestGems)
                }
            }
            sound.playWin()
            addPassXp(if (iWon) 60 else 25)
            viewModelScope.launch {
                prefs.recordMatchResult(won = iWon, rewardCoins = reward)
            }
            _match.update {
                it.copy(
                    discs = discs,
                    phase = TurnPhase.MATCH_OVER,
                    p1Score = p1Score,
                    p2Score = p2Score,
                    p1WhiteCount = p1White,
                    p1BlackCount = p1Black,
                    p2WhiteCount = p2White,
                    p2BlackCount = p2Black,
                    p1HasQueen = p1Queen,
                    p2HasQueen = p2Queen,
                    pendingQueenPlayer = null,
                    currentStreak = newStreak,
                    practiceRemaining = aliveCoins.size,
                    winner = winner,
                    lastRewardCoins = reward,
                    lastChestEarned = chestEarned,
                    statusBanner = null,
                )
            }
            return
        }

        val earnedBonusTurn = state.mode == GameMode.PRACTICE || (
            !fouled && (queenPocketedThisTurn || pocketedValidCoverCoin)
        )
        val nextPlayer = if (earnedBonusTurn) player else 1 - player
        val nextY = CarromGeometry.baselineYForPlayer(nextPlayer)
        val safeStrikerX = CarromGeometry.findNearestClearStrikerX(discs, 0.5f, nextY)
        val nextDiscs = CarromPhysics.placeStriker(discs, nextPlayer, safeStrikerX)
        val nextPhase = if (state.mode == GameMode.VS_BOT && nextPlayer == 1) {
            TurnPhase.BOT_THINKING
        } else {
            TurnPhase.AIMING
        }
        val nextBanner = banner ?: when {
            earnedBonusTurn && state.mode != GameMode.PRACTICE -> str.bonusTurn
            nextPhase == TurnPhase.BOT_THINKING -> str.botThinking
            state.mode == GameMode.PRACTICE -> null
            state.mode == GameMode.ONLINE_MULTIPLAYER -> if (nextPlayer == state.myPlayerIndex) str.yourTurn else "${state.opponentName}'s Turn"
            nextPlayer == 0 -> str.yourTurn
            else -> str.p2Turn
        }

        if (state.mode == GameMode.ONLINE_MULTIPLAYER && state.onlineRoomCode != null && shotMeta != null) {
            val nextSeq = lastSyncedShotSeq + 1
            lastSyncedShotSeq = nextSeq
            viewModelScope.launch {
                repo?.publishShotAndState(
                    roomCode = state.onlineRoomCode,
                    shotSeq = nextSeq,
                    lastShooter = shotMeta.shooter,
                    lastStrikerX = shotMeta.strikerX,
                    lastDirX = shotMeta.dirX,
                    lastDirY = shotMeta.dirY,
                    lastPower = shotMeta.power,
                    currentTurn = nextPlayer,
                    p1Score = p1Score,
                    p2Score = p2Score,
                    p1WhiteCount = p1White,
                    p1BlackCount = p1Black,
                    p2WhiteCount = p2White,
                    p2BlackCount = p2Black,
                    p1HasQueen = p1Queen,
                    p2HasQueen = p2Queen,
                    pendingQueenPlayer = pendingQueen,
                    winner = null,
                    status = "PLAYING",
                    discs = nextDiscs,
                )
            }
        }

        _match.update {
            it.copy(
                discs = nextDiscs,
                currentPlayer = nextPlayer,
                phase = nextPhase,
                p1Score = p1Score,
                p2Score = p2Score,
                p1WhiteCount = p1White,
                p1BlackCount = p1Black,
                p2WhiteCount = p2White,
                p2BlackCount = p2Black,
                p1HasQueen = p1Queen,
                p2HasQueen = p2Queen,
                pendingQueenPlayer = pendingQueen,
                strikerX = safeStrikerX,
                isStrikerBlocked = !CarromGeometry.isStrikerPositionClear(nextDiscs, safeStrikerX, nextY),
                currentStreak = newStreak,
                practiceRemaining = aliveCoins.size,
                statusBanner = nextBanner,
            )
        }

        if (nextPhase == TurnPhase.BOT_THINKING) {
            scheduleBotTurn()
        }
    }

    private fun scheduleBotTurn() {
        botJob?.cancel()
        botJob = viewModelScope.launch {
            delay(520L)
            val s = _match.value
            if (s.phase != TurnPhase.BOT_THINKING || s.paused) return@launch
            val shot = CarromBotAI.chooseShot(
                discs = s.discs,
                ruleStyle = s.ruleStyle,
                difficulty = s.difficulty,
                botHasPendingQueen = s.pendingQueenPlayer == 1,
            )
            val steps = 10
            val startX = s.strikerX
            for (i in 1..steps) {
                if (_match.value.phase != TurnPhase.BOT_THINKING) return@launch
                while (_match.value.paused) delay(120L)
                val t = i.toFloat() / steps
                val interpX = startX + (shot.strikerX - startX) * t
                _match.update { st ->
                    st.copy(
                        strikerX = interpX,
                        discs = CarromPhysics.placeStriker(st.discs, 1, interpX),
                    )
                }
                delay(32L)
            }
            val botY = CarromGeometry.baselineYForPlayer(1)
            val pullDist = CarromGeometry.CANCEL_PULL_DISTANCE +
                shot.power * (CarromGeometry.MAX_PULL_DISTANCE - CarromGeometry.CANCEL_PULL_DISTANCE)
            _match.update {
                it.copy(
                    isDraggingAim = true,
                    aimStartX = shot.strikerX,
                    aimStartY = botY,
                    aimPullX = shot.strikerX - shot.dirX * pullDist,
                    aimPullY = botY - shot.dirY * pullDist,
                )
            }
            delay(460L)
            if (_match.value.phase != TurnPhase.BOT_THINKING || _match.value.paused) return@launch
            fireShot(shot.dirX, shot.dirY, shot.power)
        }
    }
}
