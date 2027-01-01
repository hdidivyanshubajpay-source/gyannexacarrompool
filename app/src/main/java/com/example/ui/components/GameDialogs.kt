package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.GameStrings
import com.example.model.GameMatchState
import com.example.model.GameMode
import com.example.model.RuleStyle
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.RubyQueen
import com.example.ui.theme.WalnutCard
import com.example.ui.theme.WalnutCardElevated

@Composable
fun PauseGameDialog(
    strings: GameStrings,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onRules: () -> Unit,
    onExit: () -> Unit,
) {
    Dialog(onDismissRequest = onResume) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = WalnutCard,
            border = BorderStroke(1.5.dp, BrassGold.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = strings.pauseTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryCream,
                )
                Spacer(Modifier.height(4.dp))
                BrassPrimaryButton(
                    text = strings.resume,
                    icon = Icons.Filled.PlayArrow,
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = IvoryCream),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.restart, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onRules,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ParchmentMuted),
                ) {
                    Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.rules, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onExit,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RubyQueen.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = IvoryCream),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.exitToLobby, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun MatchResultDialog(
    state: GameMatchState,
    strings: GameStrings,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit,
) {
    val isWinner = state.winner == state.myPlayerIndex
    val headline = when (state.mode) {
        GameMode.PRACTICE -> strings.practiceDoneTitle
        GameMode.PASS_AND_PLAY -> when (state.winner) {
            0 -> strings.p1WinsTitle
            1 -> strings.p2WinsTitle
            else -> strings.drawTitle
        }
        GameMode.ONLINE_MULTIPLAYER -> when {
            state.opponentLeft -> "Opponent Left • You Win!"
            isWinner -> strings.victoryTitle
            state.winner == -1 -> strings.drawTitle
            else -> strings.defeatTitle
        }
        GameMode.VS_BOT -> when (state.winner) {
            0 -> strings.victoryTitle
            1 -> strings.defeatTitle
            else -> strings.drawTitle
        }
    }
    val accentColor = when {
        state.mode == GameMode.PRACTICE || isWinner -> BrassBright
        state.winner == -1 -> EmeraldBright
        else -> RubyQueen
    }

    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = WalnutCard,
            border = BorderStroke(2.dp, accentColor.copy(alpha = 0.72f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(38.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryCream,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))

                // Score summary pill
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = WalnutCardElevated,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (state.mode == GameMode.PRACTICE) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            ResultStatColumn(strings.shotsLabel, state.shotCount.toString())
                            ResultStatColumn(strings.coinsPocketed, (state.p1WhiteCount + state.p1BlackCount).toString())
                        }
                    } else {
                        val isFlipped = state.mode == GameMode.ONLINE_MULTIPLAYER && state.myPlayerIndex == 1
                        val p1Name = when (state.mode) {
                            GameMode.VS_BOT, GameMode.ONLINE_MULTIPLAYER -> strings.playerYou
                            else -> strings.playerOne
                        }
                        val p2Name = when (state.mode) {
                            GameMode.ONLINE_MULTIPLAYER -> state.opponentName
                            GameMode.VS_BOT -> strings.playerBot
                            else -> strings.playerTwo
                        }
                        val leftVal = if (isFlipped) state.p2Score else state.p1Score
                        val rightVal = if (isFlipped) state.p1Score else state.p2Score
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ResultStatColumn(p1Name, leftVal.toString())
                            Text(
                                text = "VS",
                                style = MaterialTheme.typography.labelMedium,
                                color = ParchmentMuted,
                            )
                            ResultStatColumn(p2Name, rightVal.toString())
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(BrassGold.copy(alpha = 0.16f))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MonetizationOn,
                        contentDescription = null,
                        tint = BrassBright,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${strings.rewardEarned}: +${com.example.model.ArenaCatalog.formatSpaced(state.lastRewardCoins)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = BrassBright,
                    )
                }
                if (state.lastChestEarned != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "+ ${state.lastChestEarned.name} Chest added to Lobby!",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldBright,
                    )
                }

                Spacer(Modifier.height(20.dp))
                BrassPrimaryButton(
                    text = strings.playAgain,
                    icon = Icons.Filled.Refresh,
                    onClick = onPlayAgain,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onExit,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.4f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ParchmentMuted),
                ) {
                    Text(strings.exitToLobby, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun ResultStatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = BrassBright,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = ParchmentMuted,
        )
    }
}

@Composable
fun RulesDialog(
    strings: GameStrings,
    ruleStyle: RuleStyle,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = WalnutCard,
            border = BorderStroke(1.5.dp, BrassGold.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = strings.rulesTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = BrassBright,
                )
                Text(
                    text = when (ruleStyle) {
                        RuleStyle.DISC_POOL -> strings.rulesBodyDiscPool
                        RuleStyle.CARROM -> strings.rulesBodyClassic
                        RuleStyle.FREESTYLE -> strings.rulesBodyFreestyle
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = IvoryCream,
                )
                Spacer(Modifier.height(4.dp))
                BrassPrimaryButton(
                    text = strings.gotIt,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
