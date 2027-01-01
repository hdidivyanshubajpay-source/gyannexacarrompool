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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ArenaCatalog
import com.example.model.LobbyOverlay
import com.example.model.PlayerStats
import com.example.ui.components.BrassPrimaryButton
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassGold
import com.example.ui.theme.GemBlue
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.LobbyCrimsonCenter
import com.example.ui.theme.LobbyCrimsonEdge
import com.example.ui.theme.LobbyCrimsonMid
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WalnutCard

@Composable
fun ShopScreen(
    stats: PlayerStats,
    onExchangeGems: (gemCost: Int, coinsGain: Int) -> Unit,
    onOpenOverlay: (LobbyOverlay) -> Unit,
    modifier: Modifier = Modifier,
) {
    val coinPacks = listOf(
        Triple("Starter Stack", 5, 2_500),
        Triple("Royal Bag", 15, 10_000),
        Triple("Palace Vault", 40, 35_000),
        Triple("Maharaja Chest", 100, 120_000),
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(LobbyCrimsonCenter, LobbyCrimsonMid, LobbyCrimsonEdge), radius = 1280f)),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 560.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("GyanNexa Shop", fontSize = 24.sp, fontWeight = FontWeight.Black, color = BrassBright)
                Text("Exchange Gems for Coins or claim Free Rewards!", fontSize = 13.sp, color = ParchmentMuted)
            }
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = WalnutCard,
                    border = BorderStroke(1.5.dp, BrassBright),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.CardGiftcard, null, tint = BrassBright, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Free Coin Pack", fontWeight = FontWeight.Black, color = IvoryCream, fontSize = 16.sp)
                                Text("${stats.freeRewardsCount} claims left (+500 coins, +2 gems)", fontSize = 12.sp, color = ParchmentMuted)
                            }
                        }
                        BrassPrimaryButton(
                            text = "CLAIM",
                            onClick = { onOpenOverlay(LobbyOverlay.FREE_REWARDS) },
                            modifier = Modifier.testTag("shop_free_claim"),
                        )
                    }
                }
            }
            coinPacks.forEach { (title, gemCost, coinsGain) ->
                item {
                    val affordable = stats.gems >= gemCost
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = WalnutCard,
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.MonetizationOn, null, tint = BrassBright, modifier = Modifier.size(34.dp))
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(title, fontWeight = FontWeight.Bold, color = IvoryCream, fontSize = 16.sp)
                                    Text("+${ArenaCatalog.formatSpaced(coinsGain)} Coins", fontWeight = FontWeight.Black, color = BrassBright, fontSize = 14.sp)
                                }
                            }
                            BrassPrimaryButton(
                                text = "$gemCost",
                                icon = Icons.Filled.Diamond,
                                enabled = affordable,
                                onClick = { onExchangeGems(gemCost, coinsGain) },
                                modifier = Modifier.testTag("buy_pack_$gemCost"),
                            )
                        }
                    }
                }
            }
        }
    }
}
