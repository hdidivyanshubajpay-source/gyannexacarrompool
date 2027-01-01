package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.OnlineLobbyPhase
import com.example.data.OnlineLobbyUiState
import com.example.model.ArenaCatalog
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassGold
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.FoulRed
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.PlusGreen
import com.example.ui.theme.WalnutCard
import com.example.ui.theme.WalnutCardElevated

private const val SHARED_APP_URL = "https://ais-pre-7dmgjxkqx7ydhmvdmaagvu-15101009109.asia-southeast1.run.app"

@Composable
fun OnlineWaitingDialog(
    state: OnlineLobbyUiState,
    onPlayVsBotInstead: () -> Unit,
    onSignInWithGoogle: (() -> Unit)? = null,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val arena = ArenaCatalog.byId(state.arenaId)
    val isError = state.phase == OnlineLobbyPhase.ERROR

    Dialog(onDismissRequest = onCancel) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = WalnutCard,
            border = BorderStroke(2.dp, if (isError) FoulRed else BrassBright),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = when {
                        isError -> "Connection Issue"
                        state.isPrivateRoom -> "Custom Room Ready"
                        else -> "Live Online Match"
                    },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = if (isError) FoulRed else BrassBright,
                )

                if (!isError) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            color = PlusGreen,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = "${state.onlineCount} / 500 Online",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PlusGreen,
                        )
                    }
                }

                Text(
                    text = if (isError) {
                        state.errorMessage ?: "Could not connect to server."
                    } else {
                        state.statusMessage.ifBlank { "Waiting for a real player to join..." }
                    },
                    fontSize = 13.sp,
                    color = IvoryCream,
                    textAlign = TextAlign.Center,
                )

                if (state.roomCode.isNotBlank() && !isError) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(WalnutCardElevated)
                            .border(1.5.dp, BrassGold, RoundedCornerShape(16.dp))
                            .padding(vertical = 14.dp, horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "ROOM CODE • ${state.ruleStyle.name.replace('_', ' ')}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = ParchmentMuted,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = state.roomCode,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 4.sp,
                                color = BrassBright,
                            )
                            Text(
                                text = if (state.isPrivateRoom) {
                                    "Both games start automatically when friend joins!"
                                } else {
                                    "${arena.name} • Entry ${arena.entryLabel} → Win ${ArenaCatalog.formatCompact(arena.winReward)}"
                                },
                                fontSize = 11.sp,
                                color = PlusGreen,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(state.roomCode)) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BrassGold),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = IvoryCream),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_room_code_button"),
                        ) {
                            Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        BrassPrimaryButton(
                            text = "Share Link",
                            icon = Icons.Filled.Share,
                            onClick = {
                                val inviteText = "Join my GyanNexa Carrom Pool match!\n" +
                                    "Mode: ${state.ruleStyle.name.replace('_', ' ')}\n" +
                                    "Room Code: ${state.roomCode}\n" +
                                    "Direct App Link: gyannexa://room/${state.roomCode}\n" +
                                    "Open App: $SHARED_APP_URL"
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, inviteText)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Invite Friend to Carrom"))
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("share_room_link_button"),
                        )
                    }
                }

                if (state.needsGoogleSignIn && onSignInWithGoogle != null) {
                    BrassPrimaryButton(
                        text = "Sign in with Google",
                        onClick = onSignInWithGoogle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("online_dialog_google_sign_in_button"),
                    )
                    OutlinedButton(
                        onClick = onPlayVsBotInstead,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BrassBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("switch_to_bot_button"),
                    ) {
                        Icon(Icons.Filled.SmartToy, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Play Offline vs Bot Now", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                } else if (!state.isPrivateRoom && !isError) {
                    OutlinedButton(
                        onClick = onPlayVsBotInstead,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BrassBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("switch_to_bot_button"),
                    ) {
                        Icon(Icons.Filled.SmartToy, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Play Offline vs Bot Now", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, FoulRed.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = IvoryCream),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cancel_online_wait_button"),
                ) {
                    Text(if (isError) "Close" else "Cancel", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
