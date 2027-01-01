package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.RuleStyle
import com.example.ui.components.BrassPrimaryButton
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CarromGreenLight
import com.example.ui.theme.DiscBlueLight
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.FreestyleAmberLight
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.LobbyCrimsonCenter
import com.example.ui.theme.LobbyCrimsonEdge
import com.example.ui.theme.LobbyCrimsonMid
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.PlusGreen
import com.example.ui.theme.RubyQueen
import com.example.ui.theme.WalnutCard
import com.example.ui.theme.WalnutCardElevated

@Composable
fun FriendsScreen(
    onlineCount: Int,
    onCreateCustomRoom: (RuleStyle) -> Unit,
    onJoinCustomRoom: (String) -> Unit,
    onStartPassAndPlay: (RuleStyle) -> Unit,
    onStartPractice: (RuleStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedRule by remember { mutableStateOf(RuleStyle.CARROM) }
    var roomCodeInput by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(LobbyCrimsonCenter, LobbyCrimsonMid, LobbyCrimsonEdge), radius = 1280f)),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Play with Friends", fontSize = 24.sp, fontWeight = FontWeight.Black, color = BrassBright)
                        Text("Real Online Custom Room or Offline Pass & Play", fontSize = 12.sp, color = ParchmentMuted)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = PlusGreen.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, PlusGreen),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Public, null, tint = PlusGreen, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "$onlineCount/500",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = PlusGreen,
                            )
                        }
                    }
                }
            }

            // ONLINE CUSTOM ROOM CARD (Real multiplayer across two devices!)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = WalnutCard,
                    border = BorderStroke(2.dp, PlusGreen.copy(alpha = 0.8f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(PlusGreen.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.MeetingRoom, null, tint = PlusGreen, modifier = Modifier.size(26.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Online Custom Room (Live)",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Black,
                                    color = IvoryCream,
                                )
                                Text(
                                    text = "Share code/link with your friend — starts BOTH phones together!",
                                    fontSize = 11.sp,
                                    color = ParchmentMuted,
                                )
                            }
                        }

                        // Rule selector chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                RuleStyle.DISC_POOL to "Disc Pool",
                                RuleStyle.CARROM to "Carrom",
                                RuleStyle.FREESTYLE to "Freestyle",
                            ).forEach { (rule, label) ->
                                val active = selectedRule == rule
                                FilterChip(
                                    selected = active,
                                    onClick = { selectedRule = rule },
                                    label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BrassBright,
                                        selectedLabelColor = EspressoBg,
                                        containerColor = WalnutCardElevated,
                                        labelColor = IvoryCream,
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        BrassPrimaryButton(
                            text = "Create Online Room",
                            icon = Icons.Filled.AddCircle,
                            onClick = { onCreateCustomRoom(selectedRule) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_custom_room_button"),
                        )

                        // Join by 6-char room code
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = roomCodeInput,
                                onValueChange = { raw ->
                                    val filtered = raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
                                    roomCodeInput = filtered
                                },
                                placeholder = { Text("Enter 6-char Code", color = ParchmentMuted, fontSize = 13.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = BrassBright,
                                    unfocusedTextColor = IvoryCream,
                                    focusedBorderColor = PlusGreen,
                                    unfocusedBorderColor = BrassGold.copy(alpha = 0.55f),
                                    cursorColor = BrassBright,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("join_room_code_input"),
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (roomCodeInput.length == 6) PlusGreen else WalnutCardElevated,
                                border = BorderStroke(1.dp, if (roomCodeInput.length == 6) IvoryCream else BrassGold.copy(alpha = 0.35f)),
                                onClick = {
                                    if (roomCodeInput.length == 6) onJoinCustomRoom(roomCodeInput)
                                },
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("join_custom_room_button"),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "JOIN",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (roomCodeInput.length == 6) EspressoBg else ParchmentMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Offline Local Modes",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrassGold,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            item {
                FriendModeCard(
                    title = "Disc Pool • Pass & Play",
                    subtitle = "No Queen — race to clear all 9 of your own discs!",
                    accent = DiscBlueLight,
                    onClick = { onStartPassAndPlay(RuleStyle.DISC_POOL) },
                    tag = "friends_disc_pool",
                )
            }
            item {
                FriendModeCard(
                    title = "Carrom • Pass & Play",
                    subtitle = "Classic Indian Carrom with Queen cover rules.",
                    accent = CarromGreenLight,
                    onClick = { onStartPassAndPlay(RuleStyle.CARROM) },
                    tag = "friends_carrom",
                )
            }
            item {
                FriendModeCard(
                    title = "Freestyle • Pass & Play",
                    subtitle = "White 20 • Black 10 • Queen 50 — highest score wins!",
                    accent = FreestyleAmberLight,
                    onClick = { onStartPassAndPlay(RuleStyle.FREESTYLE) },
                    tag = "friends_freestyle",
                )
            }
            item {
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = WalnutCard,
                    border = BorderStroke(1.5.dp, RubyQueen.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(RubyQueen.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.CenterFocusStrong, null, tint = RubyQueen, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Solo Practice Mode", fontWeight = FontWeight.Bold, color = IvoryCream, fontSize = 16.sp)
                                Text("Sharpen bank shots & breaks without losing coins.", fontSize = 12.sp, color = ParchmentMuted)
                            }
                        }
                        BrassPrimaryButton(
                            text = "Start Practice",
                            icon = Icons.Filled.PlayArrow,
                            onClick = { onStartPractice(RuleStyle.CARROM) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("friends_practice_button"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FriendModeCard(
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = WalnutCard,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Groups, null, tint = accent, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.ExtraBold, color = IvoryCream, fontSize = 16.sp)
                Text(subtitle, fontSize = 12.sp, color = ParchmentMuted)
            }
            Icon(Icons.Filled.PlayArrow, null, tint = BrassBright, modifier = Modifier.size(28.dp))
        }
    }
}
