package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConfig
import com.example.data.formatMultiplier
import com.example.data.formatPkr
import com.example.ui.components.BetAmountChips
import com.example.ui.components.CasinoBgBrush
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.CardViolet
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.CrimsonCrash
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.EmeraldDeposit
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private data class PlayingCard(val rank: Int, val label: String, val suit: String, val isRed: Boolean)

private fun randomDeckCard(): PlayingCard {
    val ranks = listOf(2 to "2", 3 to "3", 4 to "4", 5 to "5", 6 to "6", 7 to "7", 8 to "8", 9 to "9", 10 to "10", 11 to "J", 12 to "Q", 13 to "K", 14 to "A")
    val suits = listOf("♠" to false, "♥" to true, "♦" to true, "♣" to false)
    val (r, l) = ranks.random()
    val (s, red) = suits.random()
    return PlayingCard(r, l, s, red)
}

private fun evaluateTeenPattiHand(cards: List<PlayingCard>): Pair<Int, String> {
    val sorted = cards.map { it.rank }.sortedDescending()
    val sameSuit = cards.map { it.suit }.distinct().size == 1
    val isSeq = (sorted[0] - sorted[1] == 1 && sorted[1] - sorted[2] == 1) || sorted == listOf(14, 3, 2)
    return when {
        sorted.distinct().size == 1 -> (600 + sorted[0]) to "TRAIL (3 of a Kind)"
        sameSuit && isSeq -> (500 + sorted[0]) to "PURE SEQUENCE"
        isSeq -> (400 + sorted[0]) to "SEQUENCE"
        sameSuit -> (300 + sorted[0]) to "COLOR"
        sorted.distinct().size == 2 -> (200 + sorted[1]) to "PAIR"
        else -> (100 + sorted[0]) to "HIGH CARD (${sorted[0]})"
    }
}

@Composable
private fun PlayingCardView(card: PlayingCard?, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .width(68.dp)
            .height(98.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (card != null) Color(0xFFFFFBF2) else Color(0xFF281252),
        border = BorderStroke(1.5.dp, if (card != null) GoldPrimary else SurfaceBorder)
    ) {
        if (card == null) {
            Box(contentAlignment = Alignment.Center) {
                Text("RCH", fontFamily = CinzelFontFamily, color = GoldPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            val ink = if (card.isRed) Color(0xFFC62828) else Color(0xFF1A1A2E)
            Column(
                modifier = Modifier.fillMaxSize().padding(6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(card.label, color = ink, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, modifier = Modifier.align(Alignment.Start))
                Text(card.suit, color = ink, fontSize = 28.sp)
                Text(card.label, color = ink, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, modifier = Modifier.align(Alignment.End))
            }
        }
    }
}

@Composable
fun TeenPattiScreen(
    isSignedIn: Boolean,
    balance: Double,
    appConfig: AppConfig,
    onCheckCanBet: (Double) -> Boolean,
    onSettleRound: (bet: Double, mult: Double, outcome: String, onDone: (Double) -> Unit) -> Unit,
    onBack: () -> Unit,
    onWalletClick: () -> Unit
) {
    BackHandler(onBack = onBack)
    var betText by remember { mutableStateOf("100") }
    var playerCards by remember { mutableStateOf<List<PlayingCard?>>(listOf(null, null, null)) }
    var dealerCards by remember { mutableStateOf<List<PlayingCard?>>(listOf(null, null, null)) }
    var status by remember { mutableStateOf("Deal 3 cards to beat the Royal Dealer!") }
    val parsedBet = betText.toDoubleOrNull() ?: 100.0

    Column(Modifier.fillMaxSize().background(CasinoBgBrush)) {
        SubScreenHeader("Teen Patti • 3-Card", balance, isSignedIn, onBack, onWalletClick)
        Row(
            Modifier.weight(1f).fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Table side
            Surface(
                modifier = Modifier.weight(1.25f).fillMaxHeight(),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF0E3B2E),
                border = BorderStroke(2.dp, GoldPrimary)
            ) {
                Column(
                    Modifier.fillMaxSize().padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text("DEALER HAND", fontSize = 11.sp, color = GoldBright, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        dealerCards.forEach { PlayingCardView(it) }
                    }
                    Text(status, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        playerCards.forEach { PlayingCardView(it) }
                    }
                    Text("YOUR HAND", fontSize = 11.sp, color = EmeraldDeposit, fontWeight = FontWeight.Bold)
                }
            }
            // Controls side
            Surface(
                modifier = Modifier.weight(0.85f).fillMaxHeight(),
                shape = RoundedCornerShape(18.dp),
                color = CardViolet,
                border = BorderStroke(1.dp, SurfaceBorder)
            ) {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Payouts", color = GoldBright, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Win Hand: 1.95x • Trail/Pure Win: 4.00x", color = TextSecondary, fontSize = 11.sp)
                    BetAmountChips(parsedBet, appConfig.minBet, appConfig.maxBet) { betText = it.toInt().toString() }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (!onCheckCanBet(parsedBet)) return@Button
                            val p = List(3) { randomDeckCard() }
                            val d = List(3) { randomDeckCard() }
                            playerCards = p
                            dealerCards = d
                            val (pScore, pLabel) = evaluateTeenPattiHand(p)
                            val (dScore, dLabel) = evaluateTeenPattiHand(d)
                            when {
                                pScore > dScore -> {
                                    val mult = if (pScore >= 500) 4.0 else 1.95
                                    onSettleRound(parsedBet, mult, "won") { payout ->
                                        status = "WIN ($pLabel vs $dLabel) • +${formatPkr(payout)}"
                                    }
                                }
                                pScore == dScore -> {
                                    onSettleRound(parsedBet, 1.0, "cashed_out") {
                                        status = "TIE ($pLabel)! Stake returned."
                                    }
                                }
                                else -> {
                                    onSettleRound(parsedBet, 0.0, "lost") {
                                        status = "LOST ($pLabel vs $dLabel)"
                                    }
                                }
                            }
                        },
                        enabled = appConfig.teenPattiEnabled,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepObsidian),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("teen_patti_deal_button")
                    ) {
                        Text("DEAL & SHOW • ${formatPkr(parsedBet)}", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
fun DragonTigerScreen(
    isSignedIn: Boolean,
    balance: Double,
    appConfig: AppConfig,
    onCheckCanBet: (Double) -> Boolean,
    onSettleRound: (bet: Double, mult: Double, outcome: String, onDone: (Double) -> Unit) -> Unit,
    onBack: () -> Unit,
    onWalletClick: () -> Unit
) {
    BackHandler(onBack = onBack)
    var betText by remember { mutableStateOf("100") }
    var pick by remember { mutableStateOf("dragon") } // dragon, tiger, tie
    var dragonCard by remember { mutableStateOf<PlayingCard?>(null) }
    var tigerCard by remember { mutableStateOf<PlayingCard?>(null) }
    var status by remember { mutableStateOf("Pick Dragon (2x), Tiger (2x), or Tie (8x)!") }
    val parsedBet = betText.toDoubleOrNull() ?: 100.0

    Column(Modifier.fillMaxSize().background(CasinoBgBrush)) {
        SubScreenHeader("Dragon Tiger", balance, isSignedIn, onBack, onWalletClick)
        Row(
            Modifier.weight(1f).fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1.2f).fillMaxHeight(),
                shape = RoundedCornerShape(18.dp),
                color = RoyalPlum,
                border = BorderStroke(2.dp, GoldPrimary)
            ) {
                Column(
                    Modifier.fillMaxSize().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("DRAGON", color = CrimsonCrash, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            PlayingCardView(dragonCard)
                        }
                        Text("VS", fontFamily = CinzelFontFamily, color = GoldBright, fontWeight = FontWeight.Bold, fontSize = 24.sp)
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("TIGER", color = WarningAmber, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            PlayingCardView(tigerCard)
                        }
                    }
                    Text(status, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center)
                }
            }
            Surface(
                modifier = Modifier.weight(0.9f).fillMaxHeight(),
                shape = RoundedCornerShape(18.dp),
                color = CardViolet,
                border = BorderStroke(1.dp, SurfaceBorder)
            ) {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("dragon" to "Dragon 2x", "tie" to "Tie 8x", "tiger" to "Tiger 2x").forEach { (id, label) ->
                            val selected = pick == id
                            val color = when (id) {
                                "dragon" -> CrimsonCrash
                                "tiger" -> WarningAmber
                                else -> EmeraldDeposit
                            }
                            Surface(
                                onClick = { pick = id },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) color else DeepObsidian,
                                border = BorderStroke(1.dp, if (selected) Color.White else SurfaceBorder),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (selected) DeepObsidian else TextPrimary)
                                }
                            }
                        }
                    }
                    BetAmountChips(parsedBet, appConfig.minBet, appConfig.maxBet) { betText = it.toInt().toString() }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (!onCheckCanBet(parsedBet)) return@Button
                            val d = randomDeckCard()
                            val t = randomDeckCard()
                            dragonCard = d
                            tigerCard = t
                            val winner = when {
                                d.rank > t.rank -> "dragon"
                                t.rank > d.rank -> "tiger"
                                else -> "tie"
                            }
                            val mult = when {
                                pick == winner && winner == "tie" -> 8.0
                                pick == winner -> 1.96
                                else -> 0.0
                            }
                            onSettleRound(parsedBet, mult, if (mult > 0) "won" else "lost") { payout ->
                                status = if (mult > 0) "${winner.uppercase()} WINS! +${formatPkr(payout)}"
                                else "${winner.uppercase()} won. Try next draw!"
                            }
                        },
                        enabled = appConfig.dragonTigerEnabled,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepObsidian),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("dragon_tiger_deal_button")
                    ) {
                        Text("DRAW • ${formatPkr(parsedBet)}", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
fun PlinkoDropScreen(
    isSignedIn: Boolean,
    balance: Double,
    appConfig: AppConfig,
    onCheckCanBet: (Double) -> Boolean,
    onSettleRound: (bet: Double, mult: Double, outcome: String, onDone: (Double) -> Unit) -> Unit,
    onBack: () -> Unit,
    onWalletClick: () -> Unit
) {
    BackHandler(onBack = onBack)
    val slotMults = listOf(10.0, 4.0, 1.5, 0.5, 0.2, 0.5, 1.5, 4.0, 10.0)
    val scope = rememberCoroutineScope()
    var betText by remember { mutableStateOf("50") }
    var ballX by remember { mutableFloatStateOf(0.5f) }
    var ballY by remember { mutableFloatStateOf(0.06f) }
    var dropping by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Drop the golden ball for up to 10x!") }
    val parsedBet = betText.toDoubleOrNull() ?: 50.0

    Column(Modifier.fillMaxSize().background(CasinoBgBrush)) {
        SubScreenHeader("Plinko Drop", balance, isSignedIn, onBack, onWalletClick)
        Row(
            Modifier.weight(1f).fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                Modifier.weight(1.3f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF1F0C42), DeepObsidian)))
                        .border(1.5.dp, GoldPrimary, RoundedCornerShape(18.dp))
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val rows = 7
                        for (r in 0 until rows) {
                            val cols = r + 3
                            val y = size.height * (0.14f + r * 0.11f)
                            val span = size.width * 0.14f + r * (size.width * 0.08f)
                            for (c in 0 until cols) {
                                val x = size.width / 2f - span + (if (cols > 1) c * (span * 2f / (cols - 1)) else 0f)
                                drawCircle(GoldBright.copy(alpha = 0.85f), radius = 6f, center = Offset(x, y))
                            }
                        }
                        drawCircle(Color(0xFF43F2C4), radius = 14f, center = Offset(size.width * ballX, size.height * ballY))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    slotMults.forEach { m ->
                        Surface(
                            modifier = Modifier.weight(1f).height(34.dp),
                            shape = RoundedCornerShape(6.dp),
                            color = when {
                                m >= 10.0 -> CrimsonCrash
                                m >= 4.0 -> GoldPrimary
                                m >= 1.5 -> EmeraldDeposit
                                else -> RoyalPlum
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("${if (m % 1.0 == 0.0) m.toInt() else m}x", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = if (m >= 1.5) DeepObsidian else TextPrimary)
                            }
                        }
                    }
                }
            }
            Surface(
                modifier = Modifier.weight(0.8f).fillMaxHeight(),
                shape = RoundedCornerShape(18.dp),
                color = CardViolet,
                border = BorderStroke(1.dp, SurfaceBorder)
            ) {
                Column(
                    Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(status, color = GoldBright, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    BetAmountChips(parsedBet, appConfig.minBet, appConfig.maxBet) { betText = it.toInt().toString() }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (dropping || !onCheckCanBet(parsedBet)) return@Button
                            dropping = true
                            scope.launch {
                                var rights = 0
                                ballX = 0.5f
                                ballY = 0.06f
                                for (step in 1..8) {
                                    delay(120L)
                                    val goRight = Random.nextBoolean()
                                    if (goRight) rights++
                                    ballX = (ballX + if (goRight) 0.055f else -0.055f).coerceIn(0.08f, 0.92f)
                                    ballY = 0.06f + step * 0.11f
                                }
                                val slotIdx = rights.coerceIn(0, slotMults.lastIndex)
                                val mult = slotMults[slotIdx]
                                dropping = false
                                onSettleRound(parsedBet, mult, if (mult >= 1.0) "won" else "lost") { payout ->
                                    status = "Landed on ${formatMultiplier(mult)} • Return ${formatPkr(payout)}"
                                }
                            }
                        },
                        enabled = !dropping && appConfig.plinkoEnabled,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeposit, contentColor = DeepObsidian),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("plinko_drop_button")
                    ) {
                        Text(if (dropping) "DROPPING..." else "DROP BALL • ${formatPkr(parsedBet)}", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
fun CoinFlipScreen(
    isSignedIn: Boolean,
    balance: Double,
    appConfig: AppConfig,
    onCheckCanBet: (Double) -> Boolean,
    onSettleRound: (bet: Double, mult: Double, outcome: String, onDone: (Double) -> Unit) -> Unit,
    onBack: () -> Unit,
    onWalletClick: () -> Unit
) {
    BackHandler(onBack = onBack)
    var betText by remember { mutableStateOf("50") }
    var active by remember { mutableStateOf(false) }
    var activeStake by remember { mutableDoubleStateOf(0.0) }
    var streak by remember { mutableIntStateOf(0) }
    var lastFace by remember { mutableStateOf("H") }
    var status by remember { mutableStateOf("Guess Heads or Tails to double your streak!") }
    val parsedBet = betText.toDoubleOrNull() ?: 50.0
    val currentMult = if (streak == 0) 1.0 else Math.pow(1.92, streak.toDouble()).let { (it * 100).toInt() / 100.0 }

    Column(Modifier.fillMaxSize().background(CasinoBgBrush)) {
        SubScreenHeader("Coin Flip Streak", balance, isSignedIn, onBack, onWalletClick)
        Row(
            Modifier.weight(1f).fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1.1f).fillMaxHeight(),
                shape = RoundedCornerShape(18.dp),
                color = RoyalPlum,
                border = BorderStroke(2.dp, GoldPrimary)
            ) {
                Column(
                    Modifier.fillMaxSize().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Box(
                        Modifier
                            .size(116.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(GoldBright, GoldPrimary, Color(0xFF9C6B00))))
                            .border(4.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (lastFace == "H") "HEADS" else "TAILS",
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = DeepObsidian
                        )
                    }
                    Text(
                        text = "Streak: $streak • ${formatMultiplier(currentMult)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = GoldBright
                    )
                    Text(status, color = TextSecondary, fontSize = 12.sp, textAlign = TextAlign.Center)
                }
            }
            Surface(
                modifier = Modifier.weight(0.9f).fillMaxHeight(),
                shape = RoundedCornerShape(18.dp),
                color = CardViolet,
                border = BorderStroke(1.dp, SurfaceBorder)
            ) {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BetAmountChips(parsedBet, appConfig.minBet, appConfig.maxBet) { if (!active) betText = it.toInt().toString() }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("H" to "HEADS", "T" to "TAILS").forEach { (face, label) ->
                            Button(
                                onClick = {
                                    if (!active) {
                                        if (!onCheckCanBet(parsedBet)) return@Button
                                        active = true
                                        activeStake = parsedBet
                                        streak = 0
                                    }
                                    val result = if (Random.nextBoolean()) "H" else "T"
                                    lastFace = result
                                    if (result == face) {
                                        streak++
                                        status = "Correct ($label)! Streak x$streak!"
                                    } else {
                                        active = false
                                        val lost = activeStake
                                        streak = 0
                                        onSettleRound(lost, 0.0, "lost") {
                                            status = "Flipped ${if (result == "H") "HEADS" else "TAILS"} — Streak lost."
                                        }
                                    }
                                },
                                enabled = appConfig.coinFlipEnabled,
                                colors = ButtonDefaults.buttonColors(containerColor = SapphireBlue, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(52.dp)
                            ) { Text(label, fontWeight = FontWeight.ExtraBold) }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (active && streak > 0) {
                                val mult = currentMult
                                val stake = activeStake
                                active = false
                                streak = 0
                                onSettleRound(stake, mult, "cashed_out") { payout ->
                                    status = "Cashed out @ ${formatMultiplier(mult)} • Won ${formatPkr(payout)}!"
                                }
                            }
                        },
                        enabled = active && streak > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeposit, contentColor = DeepObsidian),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("coinflip_cashout_button")
                    ) {
                        Text(if (active && streak > 0) "CASH OUT • ${formatPkr(activeStake * currentMult)}" else "PICK HEADS OR TAILS", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
