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
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.theme.FreestyleAmberLight
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.LobbyCrimsonCenter
import com.example.ui.theme.LobbyCrimsonEdge
import com.example.ui.theme.LobbyCrimsonMid
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.RubyQueen
import com.example.ui.theme.WalnutCard

@Composable
fun FriendsScreen(
    onStartPassAndPlay: (RuleStyle) -> Unit,
    onStartPractice: (RuleStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(LobbyCrimsonCenter, LobbyCrimsonMid, LobbyCrimsonEdge), radius = 1280f)),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 560.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text("Play with Friends", fontSize = 24.sp, fontWeight = FontWeight.Black, color = BrassBright)
                Text("Pass & Play offline on the same phone — zero entry fee!", fontSize = 13.sp, color = ParchmentMuted)
            }
            item {
                FriendModeCard(
                    title = "Disc Pool • 2 Players",
                    subtitle = "No Queen — race to clear all 9 of your own discs!",
                    accent = DiscBlueLight,
                    onClick = { onStartPassAndPlay(RuleStyle.DISC_POOL) },
                    tag = "friends_disc_pool",
                )
            }
            item {
                FriendModeCard(
                    title = "Carrom • 2 Players",
                    subtitle = "Classic Indian Carrom with Queen cover rules.",
                    accent = CarromGreenLight,
                    onClick = { onStartPassAndPlay(RuleStyle.CARROM) },
                    tag = "friends_carrom",
                )
            }
            item {
                FriendModeCard(
                    title = "Freestyle • 2 Players",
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
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(RubyQueen.copy(alpha = 0.2f)),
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
                            modifier = Modifier.fillMaxWidth().testTag("friends_practice_button"),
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
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = WalnutCard,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag(tag),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(46.dp).clip(CircleShape).background(accent.copy(alpha = 0.22f)),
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
