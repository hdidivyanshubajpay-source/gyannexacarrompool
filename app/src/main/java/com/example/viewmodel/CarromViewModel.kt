package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundFeedback
import com.example.data.GamePreferences
import com.example.data.GameStrings
import com.example.engine.CarromBotAI
import com.example.engine.CarromGeometry
import com.example.engine.CarromPhysics
import com.example.model.AppLanguage
import com.example.model.AppTab
import com.example.model.ArenaCatalog
import com.example.model.ArenaTable
import com.example.model.BotDifficulty
import com.example.model.ChestSlotState
import com.example.model.ChestTier
import com.example.model.CoinType
import com.example.model.FloatingCallout
import com.example.model.GameMatchState
import com.example.model.GameMode
import com.example.model.GameRoute
import com.example.model.ImpactEffect
import com.example.model.LobbyOverlay
import com.example.model.PlayerStats
import com.example.model.RuleStyle
import com.example.model.StrikerCatalog
import com.example.model.TurnPhase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.hypot

class CarromViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = GamePreferences(application)
    val sound = SoundFeedback(application)

    private val _stats = MutableStateFlow(PlayerStats())
    val stats: StateFlow<PlayerStats> = _stats.asStateFlow()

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

    private var turnPocketedCoins = mutableListOf<CoinType>()
    private var effectIdCounter = 1L
    private var botJob: Job? = null

    private val _pendingRuleForArena = MutableStateFlow(RuleStyle.DISC_POOL)
    val pendingRuleForArena: StateFlow<RuleStyle> = _pendingRuleForArena.asStateFlow()

    private val _pendingArenaNeeded = MutableStateFlow<ArenaTable?>(null)
    val pendingArenaNeeded: StateFlow<ArenaTable?> = _pendingArenaNeeded.asStateFlow()

    private val _pendingConfirmArena = MutableStateFlow<Pair<ArenaTable, RuleStyle>?>(null)
    val pendingConfirmArena: StateFlow<Pair<ArenaTable, RuleStyle>?> = _pendingConfirmArena.asStateFlow()

    val recommendedAffordableArena: ArenaTable
        get() = ArenaCatalog.all.lastOrNull { _stats.value.coins >= it.entryFee } ?: ArenaCatalog.all.first()

    private var chatClearP1Job: Job? = null
    private var chatClearP2Job: Job? = null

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
        viewModelScope.launch {
            prefs.statsFlow.collect { s ->
                _stats.value = s
                sound.soundEnabled = s.soundEnabled
                sound.hapticsEnabled = s.hapticsEnabled
                if (!s.guestLoggedIn && _overlay.value == LobbyOverlay.NONE) {
                    _overlay.value = LobbyOverlay.GUEST_LOGIN
                }
            }
        }
    }

    fun saveGuestLogin(name: String) {
        viewModelScope.launch {
            prefs.saveGuestLogin(name)
            _overlay.value = LobbyOverlay.NONE
            sound.playQueen()
        }
    }

    fun toggleChat(open: Boolean) {
        _match.update { it.copy(chatOpen = open) }
    }

    fun sendChatMessage(rawText: String) {
        val text = rawText.trim().take(60)
        if (text.isBlank()) return
        _match.update {
            it.copy(
                p1ChatBubble = text,
                chatOpen = false,
                chatHistory = (it.chatHistory + (true to text)).takeLast(12),
            )
        }
        sound.playPocket()
        chatClearP1Job?.cancel()
        chatClearP1Job = viewModelScope.launch {
            delay(3600L)
            _match.update { if (it.p1ChatBubble == text) it.copy(p1ChatBubble = null) else it }
        }
        // Friendly opponent reply when playing vs Bot
        if (_match.value.mode == GameMode.VS_BOT) {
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
        _overlay.value = LobbyOverlay.NONE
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
        val skin = StrikerCatalog.byId(id)
        viewModelScope.launch {
            val ok = prefs.unlockAndEquipStriker(skin.id, skin.price)
            if (ok) sound.playQueen() else sound.playFoul()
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

    fun claimSpinPrize(coinsGain: Int, gemsGain: Int) {
        viewModelScope.launch {
            prefs.claimSpinReward(coinsGain, gemsGain)
            sound.playWin()
        }
    }

    fun claimLuckyShotPrize(coinsGain: Int, gemsGain: Int) {
        viewModelScope.launch {
            prefs.addCoinsAndGems(coinsGain, gemsGain)
            sound.playWin()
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
        enterArenaMatch(pending.first, pending.second)
    }

    fun claimEmergencyRefillAndPlay(arena: ArenaTable, ruleStyle: RuleStyle) {
        viewModelScope.launch {
            prefs.addCoinsAndGems(coinsDelta = 1000, gemsDelta = 0)
            _overlay.value = LobbyOverlay.NONE
            sound.playQueen()
            if (arena.entryFee <= 1000) {
                enterArenaMatch(arena, ruleStyle)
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
        turnPocketedCoins.clear()
        val includeQueen = ruleStyle != RuleStyle.DISC_POOL
        val rack = CarromPhysics.createInitialRack(includeQueen = includeQueen)
        val str = strings()
        val startX = 0.5f
        val fee = if (mode == GameMode.VS_BOT) arena.entryFee else 0
        val winReward = if (mode == GameMode.VS_BOT) arena.winReward else 250
        val (oppName, oppLvl) = opponentPool.random()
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
        )
        _route.value = GameRoute.PLAYING
    }

    fun restartMatch() {
        val current = _match.value
        val arena = ArenaCatalog.byId(current.arenaId)
        when (current.mode) {
            GameMode.VS_BOT -> enterArenaMatch(arena, current.ruleStyle)
            GameMode.PASS_AND_PLAY -> startPassAndPlay(current.ruleStyle)
            GameMode.PRACTICE -> startPractice(current.ruleStyle)
        }
    }

    fun exitToLobby() {
        botJob?.cancel()
        _match.update { it.copy(paused = false, showRulesDialog = false, isDraggingAim = false) }
        _route.value = GameRoute.LOBBY
    }

    fun togglePause(show: Boolean) {
        _match.update { it.copy(paused = show, isDraggingAim = false) }
    }

    fun toggleRulesDialog(show: Boolean) {
        _match.update { it.copy(showRulesDialog = show) }
    }

    fun setStrikerBaselineX(normalizedX: Float) {
        _match.update { state ->
            if (state.phase != TurnPhase.AIMING || state.paused) return@update state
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
            if (state.phase != TurnPhase.AIMING || state.paused || state.isStrikerBlocked) return@update state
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
        fireShot(pullDx, pullDy, power)
    }

    fun cancelAimDrag() {
        _match.update { it.copy(isDraggingAim = false) }
    }

    private fun fireShot(dirX: Float, dirY: Float, power: Float) {
        val state = _match.value
        val activeSkin = if (state.currentPlayer == 0) {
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
            powerBonus = activeSkin.powerBonus,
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
            resolveTurnEnd()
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

        // Queen & Cover rules (only active in Carrom & Freestyle)
        if (state.ruleStyle != RuleStyle.DISC_POOL) {
            if (queenPocketedThisTurn) {
                if (fouled) {
                    discs = CarromPhysics.returnCoinToCenter(discs, CoinType.QUEEN)
                    banner = str.queenReturned
                } else if (pocketedValidCoverCoin) {
                    if (player == 0) {
                        p1Queen = true
                        p1Score += 50
                        earnedQueenForStats = true
                    } else {
                        p2Queen = true
                        p2Score += 50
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
                        earnedQueenForStats = true
                    } else {
                        p2Queen = true
                        p2Score += 50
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
                newStreak = 0
            } else {
                p2Score = (p2Score - 10).coerceAtLeast(0)
                if (state.ruleStyle != RuleStyle.FREESTYLE && p2Black > 0) {
                    p2Black--
                    discs = CarromPhysics.returnCoinToCenter(discs, CoinType.BLACK)
                }
            }
            banner = str.foulLabel
        }

        if (player == 0 && nonStrikerCoins.isNotEmpty()) {
            newStreak += nonStrikerCoins.size
            viewModelScope.launch {
                prefs.recordPocket(
                    count = nonStrikerCoins.size + (if (earnedQueenForStats) 1 else 0),
                    queenCaptured = earnedQueenForStats,
                    streak = newStreak,
                )
            }
        } else if (player == 0 && !queenPocketedThisTurn) {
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
            val consolation = if (winner == 1 && state.mode == GameMode.VS_BOT) {
                (arena.entryFee * 0.25f).toInt().coerceAtLeast(100)
            } else 0
            val reward = when (state.mode) {
                GameMode.PRACTICE -> 250
                GameMode.VS_BOT -> when (winner) {
                    0 -> arena.winReward // DOUBLE coin reward (2x entry fee)!
                    -1 -> arena.entryFee // Full refund on draw
                    else -> consolation  // Smooth 25% comeback bonus on loss
                }
                GameMode.PASS_AND_PLAY -> 200
            }
            var chestEarned: ChestTier? = null
            if (winner == 0 && state.mode == GameMode.VS_BOT) {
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
            viewModelScope.launch {
                prefs.recordMatchResult(won = winner == 0, rewardCoins = reward)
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
            nextPlayer == 0 -> str.yourTurn
            else -> str.p2Turn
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
