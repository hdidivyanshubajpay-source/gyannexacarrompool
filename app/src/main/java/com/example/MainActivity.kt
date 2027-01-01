package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.GameStrings
import com.example.model.AppTab
import com.example.model.GameRoute
import com.example.model.LobbyOverlay
import com.example.ui.components.ChestOpenDialog
import com.example.ui.components.FreeRewardsDialog
import com.example.ui.components.GiftRewardDialog
import com.example.ui.components.GuestLoginDialog
import com.example.ui.components.InboxDialog
import com.example.ui.components.InsufficientCoinsDialog
import com.example.ui.components.LeaderboardDialog
import com.example.ui.components.LuckyShotDialog
import com.example.ui.components.ProfileDialog
import com.example.ui.components.SettingsModalDialog
import com.example.ui.components.SmoothEntryConfirmDialog
import com.example.ui.components.SpinWheelDialog
import com.example.ui.components.TopWoodHeaderBar
import com.example.ui.components.WoodenBottomNavBar
import com.example.ui.screens.ArenaSelectScreen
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(TopWoodDark.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(LobbyCrimsonEdge.toArgb()),
        )
        setContent {
            GyanNexaCarromTheme {
                GyanNexaCarromApp()
            }
        }
    }
}

@Composable
fun GyanNexaCarromApp(viewModel: CarromViewModel = viewModel()) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val route by viewModel.route.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val overlay by viewModel.overlay.collectAsStateWithLifecycle()
    val matchState by viewModel.match.collectAsStateWithLifecycle()
    val pendingRule by viewModel.pendingRuleForArena.collectAsStateWithLifecycle()
    val pendingArenaNeeded by viewModel.pendingArenaNeeded.collectAsStateWithLifecycle()
    val pendingConfirmArena by viewModel.pendingConfirmArena.collectAsStateWithLifecycle()
    val lastOpenedChest by viewModel.lastOpenedChest.collectAsStateWithLifecycle()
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
                                    onSelectModeForArena = viewModel::openArenaSelector,
                                    onOpenOverlay = viewModel::openOverlay,
                                    onOpenChest = viewModel::openChestSlot,
                                )
                                AppTab.FRIENDS -> FriendsScreen(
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

    // Interactive Lobby Overlays (Leaderboards, Spin, Lucky Shot, Rewards, Chests, Settings, etc.)
    when (overlay) {
        LobbyOverlay.NONE -> Unit
        LobbyOverlay.GUEST_LOGIN -> GuestLoginDialog(
            initialName = stats.guestName,
            onContinueAsGuest = viewModel::saveGuestLogin,
        )
        LobbyOverlay.LEADERBOARD -> LeaderboardDialog(
            stats = stats,
            onDismiss = viewModel::closeOverlay,
        )
        LobbyOverlay.SPIN_WHEEL -> SpinWheelDialog(
            onWinPrize = viewModel::claimSpinPrize,
            onDismiss = viewModel::closeOverlay,
        )
        LobbyOverlay.LUCKY_SHOT -> LuckyShotDialog(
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
        LobbyOverlay.PROFILE -> ProfileDialog(stats = stats, onDismiss = viewModel::closeOverlay)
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
