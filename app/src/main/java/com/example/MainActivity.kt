package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.runtime.rememberCoroutineScope
import androidx.credentials.CredentialManager
import com.example.analytics.AnalyticsHelper
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutGoogle
import com.example.data.FirebaseInitHelper
import com.example.data.GameStrings
import com.example.data.OnlineMultiplayerRepository
import kotlinx.coroutines.launch
import com.example.model.AppTab
import com.example.model.GameRoute
import com.example.model.LobbyOverlay
import com.example.ui.components.CarromPassDialog
import com.example.ui.components.ChestOpenDialog
import com.example.ui.components.FreeRewardsDialog
import com.example.ui.components.GiftRewardDialog
import com.example.ui.components.GuestLoginDialog
import com.example.ui.components.InboxDialog
import com.example.ui.components.InsufficientCoinsDialog
import com.example.ui.components.LeaderboardDialog
import com.example.ui.components.LuckyShotDialog
import com.example.ui.components.OnlineWaitingDialog
import com.example.ui.components.ProfileDialog
import com.example.ui.components.SettingsModalDialog
import com.example.ui.components.SmoothEntryConfirmDialog
import com.example.ui.components.SpinWheelDialog
import com.example.ui.components.TopWoodHeaderBar
import com.example.ui.components.WoodenBottomNavBar
import com.example.ui.screens.ArenaSelectScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.GamePlayScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.StrikersScreen
import com.example.ui.theme.GyanNexaCarromTheme
import com.example.ui.theme.LobbyCrimsonEdge
import com.example.ui.theme.TopWoodDark
import com.example.viewmodel.CarromViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private val pendingRoomCodeState = mutableStateOf<String?>(null)
    private var pendingCrashText: String? = null
    private var onCrashTextUpdated: ((String) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        try {
            FirebaseInitHelper.ensureInitialized(applicationContext ?: this)
        } catch (e: Throwable) {
            e.printStackTrace()
        }
        try {
            Thread.setDefaultUncaughtExceptionHandler { _, throwable ->
                try {
                    throwable.printStackTrace()
                    val trace = try {
                        throwable.stackTraceToString()
                    } catch (e: Throwable) {
                        throwable.toString()
                    }
                    pendingCrashText = trace
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        try {
                            onCrashTextUpdated?.invoke(trace)
                        } catch (e: Throwable) {
                            e.printStackTrace()
                        }
                        try {
                            android.widget.Toast.makeText(
                                applicationContext,
                                "Crash Prevented / Error: ${throwable.localizedMessage ?: throwable.message ?: "Unknown"}",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        } catch (e: Throwable) {
                            e.printStackTrace()
                        }
                    }
                } catch (e: Throwable) {
                    e.printStackTrace()
                }
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
        super.onCreate(savedInstanceState)
        try {
            extractRoomCode(intent)
        } catch (e: Throwable) {
            e.printStackTrace()
        }
        try {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(TopWoodDark.toArgb()),
                navigationBarStyle = SystemBarStyle.dark(LobbyCrimsonEdge.toArgb()),
            )
        } catch (e: Throwable) {
            e.printStackTrace()
        }
        try {
            AnalyticsHelper.logAppOpen(this)
        } catch (e: Throwable) {
            e.printStackTrace()
        }
        setContent {
            GyanNexaCarromTheme {
                var startupCrashText by remember { mutableStateOf<String?>(pendingCrashText) }
                DisposableEffect(Unit) {
                    onCrashTextUpdated = { trace ->
                        startupCrashText = trace
                    }
                    onDispose {
                        onCrashTextUpdated = null
                    }
                }
                if (startupCrashText != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF991B1B))
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                    ) {
                        Text(
                            text = "Startup Error:\n\n${startupCrashText.orEmpty()}",
                            color = Color.White,
                            fontSize = 13.sp,
                        )
                    }
                } else {
                    AppContent(
                        pendingDeepLinkRoomCode = pendingRoomCodeState.value,
                        onDeepLinkConsumed = { pendingRoomCodeState.value = null },
                        onStartupCrash = { trace ->
                            startupCrashText = trace
                        },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractRoomCode(intent)
    }

    private fun extractRoomCode(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme == "gyannexa" && uri.host == "room") {
            val code = uri.lastPathSegment?.trim()?.uppercase()
            if (!code.isNullOrBlank() && code.matches(Regex("^[A-Z0-9]{6}$"))) {
                pendingRoomCodeState.value = code
            }
        }
    }
}

private const val SESSION_PREFS = "gyannexa_session_prefs"
private const val KEY_SESSION_ACTIVE = "session_active"
private const val KEY_SESSION_PROVIDER = "session_provider"

@Composable
private fun AppContent(
    pendingDeepLinkRoomCode: String?,
    onDeepLinkConsumed: () -> Unit,
    onStartupCrash: (String) -> Unit,
) {
    val context = LocalContext.current
    val sessionPrefs = remember(context) {
        try {
            context.getSharedPreferences(SESSION_PREFS, Context.MODE_PRIVATE)
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }

    var currentUser by remember {
        mutableStateOf(
            try {
                Firebase.auth.currentUser
            } catch (e: Throwable) {
                e.printStackTrace()
                null
            },
        )
    }

    val guestPlayerId = remember(sessionPrefs) {
        try {
            val existing = sessionPrefs?.getString("guest_player_id", null)
            if (!existing.isNullOrBlank()) {
                existing
            } else {
                val generated = "guest_" + java.util.UUID.randomUUID().toString()
                sessionPrefs?.edit()
                    ?.putString("guest_player_id", generated)
                    ?.putBoolean(KEY_SESSION_ACTIVE, true)
                    ?.putString(KEY_SESSION_PROVIDER, "guest")
                    ?.apply()
                generated
            }
        } catch (e: Throwable) {
            e.printStackTrace()
            "local_guest"
        }
    }

    var hasActiveSession by remember {
        mutableStateOf(
            try {
                Firebase.auth.currentUser != null
            } catch (e: Throwable) {
                e.printStackTrace()
                false
            },
        )
    }

    fun persistSession(provider: String) {
        try {
            sessionPrefs?.edit()
                ?.putBoolean(KEY_SESSION_ACTIVE, true)
                ?.putString(KEY_SESSION_PROVIDER, provider)
                ?.apply()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
        hasActiveSession = true
    }

    DisposableEffect(Unit) {
        val auth = try {
            Firebase.auth
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
        val listener = try {
            FirebaseAuth.AuthStateListener { firebaseAuth ->
                val authedUser = try {
                    firebaseAuth.currentUser
                } catch (e: Throwable) {
                    e.printStackTrace()
                    null
                }
                currentUser = authedUser
                if (authedUser != null) {
                    persistSession("google")
                }
            }
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
        try {
            if (auth != null && listener != null) {
                auth.addAuthStateListener(listener)
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
        onDispose {
            try {
                if (auth != null && listener != null) {
                    auth.removeAuthStateListener(listener)
                }
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    val user = currentUser
    if (!hasActiveSession) {
        AuthScreen(
            onAuthSuccess = {
                try {
                    currentUser = Firebase.auth.currentUser
                    if (currentUser != null) {
                        persistSession("google")
                    }
                } catch (e: Throwable) {
                    e.printStackTrace()
                }
            },
            onContinueAsGuest = {
                persistSession("guest")
            },
        )
        return
    }
    val uid = user?.uid ?: guestPlayerId
    val googleName = user?.displayName?.trim().orEmpty()

    key(uid) {
        val owner = LocalViewModelStoreOwner.current
        val vmResult = remember(uid, owner) {
            try {
                val app = context.applicationContext as Application
                val factory = viewModelFactory {
                    initializer {
                        var repoError: String? = null
                        val repo = try {
                            val db = FirebaseInitHelper.ensureInitialized(app)
                            OnlineMultiplayerRepository(db, currentUserId = uid)
                        } catch (e: Throwable) {
                            e.printStackTrace()
                            repoError = e.localizedMessage ?: e.message ?: e.toString()
                            null
                        }
                        CarromViewModel(
                            application = app,
                            onlineRepo = repo,
                            currentUserId = uid,
                            initialGoogleName = googleName,
                            initialRepoError = repoError,
                        )
                    }
                }
                val vm = if (owner != null) {
                    ViewModelProvider(owner, factory)[uid, CarromViewModel::class.java]
                } else {
                    factory.create(CarromViewModel::class.java)
                }
                vm to null
            } catch (e: Throwable) {
                e.printStackTrace()
                null to try { e.stackTraceToString() } catch (_: Throwable) { e.toString() }
            }
        }
        val viewModel = vmResult.first
        val vmCrash = vmResult.second
        LaunchedEffect(vmCrash) {
            if (vmCrash != null) {
                onStartupCrash(vmCrash)
            }
        }
        if (viewModel == null) {
            return
        }
        LaunchedEffect(pendingDeepLinkRoomCode) {
            if (!pendingDeepLinkRoomCode.isNullOrBlank()) {
                viewModel.joinCustomRoom(pendingDeepLinkRoomCode)
                onDeepLinkConsumed()
            }
        }
        val scope = rememberCoroutineScope()
        val cm = remember(context) {
            try {
                CredentialManager.create(context)
            } catch (e: Throwable) {
                e.printStackTrace()
                null
            }
        }
        GyanNexaCarromApp(
            viewModel = viewModel,
            isGoogleSignedIn = user != null,
            onGoogleSignIn = {
                val manager = cm
                if (manager == null) {
                    try {
                        android.widget.Toast.makeText(
                            context,
                            "Google Sign-In failed: CredentialManager unavailable",
                            android.widget.Toast.LENGTH_LONG,
                        ).show()
                    } catch (e: Throwable) {
                        e.printStackTrace()
                    }
                    return@GyanNexaCarromApp
                }
                try {
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = manager,
                        onAuthSuccess = {
                            currentUser = try {
                                Firebase.auth.currentUser
                            } catch (e: Throwable) {
                                e.printStackTrace()
                                null
                            }
                            if (currentUser != null) {
                                persistSession("google")
                                AnalyticsHelper.logLogin(context, "google")
                                viewModel.closeOverlay()
                            } else {
                                try {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Google Sign-In failed: Firebase user is null after auth",
                                        android.widget.Toast.LENGTH_LONG,
                                    ).show()
                                } catch (e: Throwable) {
                                    e.printStackTrace()
                                }
                            }
                        },
                        onAuthError = { msg ->
                            try {
                                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                            } catch (e: Throwable) {
                                e.printStackTrace()
                            }
                        },
                        scope = scope,
                    )
                } catch (e: Throwable) {
                    e.printStackTrace()
                    try {
                        android.widget.Toast.makeText(
                            context,
                            "Google Sign-In failed [${e::class.java.simpleName}]: ${e.message}",
                            android.widget.Toast.LENGTH_LONG,
                        ).show()
                    } catch (t: Throwable) {
                        t.printStackTrace()
                    }
                }
            },
            onSignOut = {
                val manager = cm
                if (manager != null) {
                    signOutGoogle(
                        credentialManager = manager,
                        scope = scope,
                        onBeforeSignOut = { viewModel.cleanupBeforeSignOut() },
                        onSignOutComplete = {
                            try {
                                sessionPrefs?.edit()?.putBoolean(KEY_SESSION_ACTIVE, false)?.apply()
                            } catch (e: Throwable) {
                                e.printStackTrace()
                            }
                            currentUser = null
                            hasActiveSession = false
                        },
                    )
                } else {
                    scope.launch {
                        try {
                            viewModel.cleanupBeforeSignOut()
                            Firebase.auth.signOut()
                        } catch (e: Throwable) {
                            e.printStackTrace()
                        }
                        try {
                            sessionPrefs?.edit()?.putBoolean(KEY_SESSION_ACTIVE, false)?.apply()
                        } catch (e: Throwable) {
                            e.printStackTrace()
                        }
                        currentUser = null
                        hasActiveSession = false
                    }
                }
            },
        )
    }
}

@Composable
fun GyanNexaCarromApp(
    viewModel: CarromViewModel,
    isGoogleSignedIn: Boolean = false,
    onGoogleSignIn: () -> Unit = {},
    onSignOut: () -> Unit = {},
) {
    val context = LocalContext.current
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val passState by viewModel.passState.collectAsStateWithLifecycle()
    val route by viewModel.route.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()

    LaunchedEffect(route) {
        AnalyticsHelper.logScreenView(context, route.name.lowercase())
    }
    val overlay by viewModel.overlay.collectAsStateWithLifecycle()
    val matchState by viewModel.match.collectAsStateWithLifecycle()
    val onlineLobby by viewModel.onlineLobby.collectAsStateWithLifecycle()
    val cloudLeaderboard by viewModel.cloudLeaderboard.collectAsStateWithLifecycle()
    val preferOnlineMode by viewModel.preferOnlineMode.collectAsStateWithLifecycle()
    val pendingRule by viewModel.pendingRuleForArena.collectAsStateWithLifecycle()
    val pendingArenaNeeded by viewModel.pendingArenaNeeded.collectAsStateWithLifecycle()
    val pendingConfirmArena by viewModel.pendingConfirmArena.collectAsStateWithLifecycle()
    val lastOpenedChest by viewModel.lastOpenedChest.collectAsStateWithLifecycle()
    val unlockedAvatarIds by viewModel.unlockedAvatarIds.collectAsStateWithLifecycle()
    val selectedAvatarId by viewModel.selectedAvatarId.collectAsStateWithLifecycle()
    val luckyShotLastPlayedMs by viewModel.luckyShotLastPlayedMs.collectAsStateWithLifecycle()
    val spinWheelLastPlayedMs by viewModel.spinWheelLastPlayedMs.collectAsStateWithLifecycle()
    val strings = remember(stats.language) { GameStrings(stats.language) }

    BackHandler(enabled = route == GameRoute.LOBBY && activeTab != AppTab.HOME && overlay == LobbyOverlay.NONE) {
        viewModel.selectTab(AppTab.HOME)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = LobbyCrimsonEdge,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (route != GameRoute.PLAYING) {
                TopWoodHeaderBar(
                    level = stats.level,
                    gems = stats.gems,
                    coins = stats.coins,
                    onAvatarClick = { viewModel.openOverlay(LobbyOverlay.PROFILE) },
                    onSettingsClick = { viewModel.openOverlay(LobbyOverlay.SETTINGS) },
                    onInboxClick = { viewModel.openOverlay(LobbyOverlay.INBOX) },
                    onAddGemsClick = {
                        viewModel.selectTab(AppTab.SHOP)
                        viewModel.backFromArenaSelector()
                    },
                    onAddCoinsClick = {
                        viewModel.selectTab(AppTab.SHOP)
                        viewModel.backFromArenaSelector()
                    },
                    selectedAvatarId = selectedAvatarId,
                )
            }
        },
        bottomBar = {
            if (route == GameRoute.LOBBY) {
                WoodenBottomNavBar(
                    activeTab = activeTab,
                    onSelectTab = viewModel::selectTab,
                    eventsBadge = 4,
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Crossfade(targetState = route, label = "route_fade") { currentRoute ->
                when (currentRoute) {
                    GameRoute.LOBBY -> {
                        Crossfade(targetState = activeTab, label = "tab_fade") { tab ->
                            when (tab) {
                                AppTab.HOME -> LobbyScreen(
                                    stats = stats,
                                    strings = strings,
                                    onlineCount = onlineLobby.onlineCount,
                                    passState = passState,
                                    onOpenCustomRooms = { viewModel.selectTab(AppTab.FRIENDS) },
                                    onSelectModeForArena = viewModel::openArenaSelector,
                                    onOpenOverlay = viewModel::openOverlay,
                                    onOpenChest = viewModel::openChestSlot,
                                )
                                AppTab.FRIENDS -> FriendsScreen(
                                    onlineCount = onlineLobby.onlineCount,
                                    onCreateCustomRoom = { rule -> viewModel.createCustomRoom(rule) },
                                    onJoinCustomRoom = viewModel::joinCustomRoom,
                                    onStartPassAndPlay = viewModel::startPassAndPlay,
                                    onStartPractice = viewModel::startPractice,
                                )
                                AppTab.EQUIPMENT -> StrikersScreen(
                                    stats = stats,
                                    strings = strings,
                                    onUnlockOrEquip = viewModel::unlockOrEquipStriker,
                                )
                                AppTab.EVENTS -> EventsScreen(
                                    stats = stats,
                                    onOpenOverlay = viewModel::openOverlay,
                                    luckyShotLastPlayedMs = luckyShotLastPlayedMs,
                                    spinWheelLastPlayedMs = spinWheelLastPlayedMs,
                                )
                                AppTab.SHOP -> ShopScreen(
                                    stats = stats,
                                    onExchangeGems = viewModel::exchangeGemsForCoins,
                                    onOpenOverlay = viewModel::openOverlay,
                                )
                            }
                        }
                    }

                    GameRoute.ARENA_SELECT -> ArenaSelectScreen(
                        ruleStyle = pendingRule,
                        stats = stats,
                        strings = strings,
                        preferOnlineMode = preferOnlineMode,
                        onlineCount = onlineLobby.onlineCount,
                        onToggleOnlineMode = viewModel::setPreferOnlineMode,
                        onSelectArena = { arena -> viewModel.requestArenaEntry(arena, pendingRule) },
                        onBack = viewModel::backFromArenaSelector,
                    )

                    GameRoute.PLAYING -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                    ) {
                        GamePlayScreen(
                            state = matchState,
                            stats = stats,
                            strings = strings,
                            onTickFrame = viewModel::tickFrame,
                            onSetStrikerX = viewModel::setStrikerBaselineX,
                            onBeginDrag = viewModel::beginAimDrag,
                            onUpdateDrag = viewModel::updateAimDrag,
                            onReleaseDrag = viewModel::releaseAimDrag,
                            onCancelDrag = viewModel::cancelAimDrag,
                            onTogglePause = viewModel::togglePause,
                            onToggleRules = viewModel::toggleRulesDialog,
                            onToggleChat = viewModel::toggleChat,
                            onSendChat = viewModel::sendChatMessage,
                            onRestart = viewModel::restartMatch,
                            onExitToLobby = viewModel::exitToLobby,
                        )
                    }
                }
            }
        }
    }

    when (overlay) {
        LobbyOverlay.NONE -> Unit
        LobbyOverlay.GUEST_LOGIN -> GuestLoginDialog(
            initialName = stats.guestName,
            onContinueAsGuest = viewModel::saveGuestLogin,
        )
        LobbyOverlay.ONLINE_WAIT -> OnlineWaitingDialog(
            state = onlineLobby,
            onPlayVsBotInstead = viewModel::switchWaitingToBotMatch,
            onSignInWithGoogle = if (!isGoogleSignedIn) onGoogleSignIn else null,
            onCancel = viewModel::cancelOnlineWaitOrLeave,
        )
        LobbyOverlay.LEADERBOARD -> LeaderboardDialog(
            stats = stats,
            cloudEntries = cloudLeaderboard,
            onDismiss = viewModel::closeOverlay,
        )
        LobbyOverlay.SPIN_WHEEL -> SpinWheelDialog(
            lastPlayedMs = spinWheelLastPlayedMs,
            onWinPrize = viewModel::claimSpinPrize,
            onDismiss = viewModel::closeOverlay,
        )
        LobbyOverlay.LUCKY_SHOT -> LuckyShotDialog(
            lastPlayedMs = luckyShotLastPlayedMs,
            onWinPrize = viewModel::claimLuckyShotPrize,
            onDismiss = viewModel::closeOverlay,
        )
        LobbyOverlay.FREE_REWARDS -> FreeRewardsDialog(
            stats = stats,
            onClaim = viewModel::claimFreeReward,
            onDismiss = viewModel::closeOverlay,
        )
        LobbyOverlay.GIFT_REWARD -> GiftRewardDialog(
            giftAvailable = stats.giftAvailable,
            onClaim = viewModel::claimGiftBox,
            onDismiss = viewModel::closeOverlay,
        )
        LobbyOverlay.CHEST_OPEN -> {
            val chest = lastOpenedChest
            if (chest != null) {
                ChestOpenDialog(chest = chest, onDismiss = viewModel::closeOverlay)
            }
        }
        LobbyOverlay.INSUFFICIENT_COINS -> {
            val arena = pendingArenaNeeded
            if (arena != null) {
                val recommended = viewModel.recommendedAffordableArena
                InsufficientCoinsDialog(
                    arena = arena,
                    currentCoins = stats.coins,
                    recommendedArena = recommended,
                    freeRewardsLeft = stats.freeRewardsCount,
                    onPlayRecommended = {
                        viewModel.closeOverlay()
                        viewModel.requestArenaEntry(recommended, pendingRule)
                    },
                    onClaimEmergencyRefill = {
                        viewModel.claimEmergencyRefillAndPlay(recommended, pendingRule)
                    },
                    onOpenFreeRewards = { viewModel.openOverlay(LobbyOverlay.FREE_REWARDS) },
                    onGoShop = {
                        viewModel.closeOverlay()
                        viewModel.backFromArenaSelector()
                        viewModel.selectTab(AppTab.SHOP)
                    },
                    onDismiss = viewModel::closeOverlay,
                )
            }
        }
        LobbyOverlay.INBOX -> InboxDialog(onDismiss = viewModel::closeOverlay)
        LobbyOverlay.CARROM_PASS -> CarromPassDialog(
            stats = stats,
            passState = passState,
            onUnlockPremium = viewModel::unlockPremiumPass,
            onClaimFree = viewModel::claimFreePassTier,
            onClaimPremium = viewModel::claimPremiumPassTier,
            onAddTestXp = { viewModel.addPassXp(100) },
            onDismiss = viewModel::closeOverlay,
        )
        LobbyOverlay.PROFILE -> ProfileDialog(
            stats = stats,
            isPremiumPassUnlocked = passState.isPremiumUnlocked,
            isGoogleSignedIn = isGoogleSignedIn,
            selectedAvatarId = selectedAvatarId,
            unlockedAvatarIds = unlockedAvatarIds,
            onSelectAvatar = viewModel::selectAvatar,
            onChangeName = viewModel::changePlayerNameWithDiamonds,
            onGoogleSignIn = onGoogleSignIn,
            onSignOut = onSignOut,
            onDismiss = viewModel::closeOverlay,
        )
        LobbyOverlay.SETTINGS -> SettingsModalDialog(
            stats = stats,
            strings = strings,
            onToggleSound = viewModel::setSoundEnabled,
            onToggleHaptics = viewModel::setHapticsEnabled,
            onToggleAimGuide = viewModel::setAimGuideEnabled,
            onSetLanguage = viewModel::setLanguage,
            onDismiss = viewModel::closeOverlay,
        )
    }

    val confirmPair = pendingConfirmArena
    if (confirmPair != null) {
        SmoothEntryConfirmDialog(
            arena = confirmPair.first,
            currentCoins = stats.coins,
            onConfirm = viewModel::confirmArenaEntry,
            onCancel = viewModel::cancelArenaEntry,
        )
    }
}
