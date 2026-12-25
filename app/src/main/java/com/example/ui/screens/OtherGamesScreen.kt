package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppConfig
import com.example.data.formatMultiplier
import com.example.data.formatPkr
import com.example.ui.components.AsyncLocalArt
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
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.pow
import kotlin.random.Random

@Composable
fun RoyalSlotsScreen(
    isSignedIn: Boolean,
    balance: Double,
    appConfig: AppConfig,
    onCheckCanBet: (Double) -> Boolean,
    onSettleRound: (bet: Double, mult: Double, outcome: String, onDone: (Double) -> Unit) -> Unit,
    onBack: () -> Unit,
    onWalletClick: () -> Unit
) {
    BackHandler(onBack = onBack)
    val symbols = listOf("7", "DIA", "CROWN", "STAR", "CHERRY", "BAR")
    val scope = rememberCoroutineScope()
    var betText by remember { mutableStateOf("50") }
    var spinning by remember { mutableStateOf(false) }
    var reels by remember { mutableStateOf(listOf("7", "7", "7")) }
    var status by remember { mutableStateOf("Match 3 symbols for big royal multipliers!") }
    val parsedBet = betText.toDoubleOrNull() ?: 50.0

    Column(Modifier.fillMaxSize().background(CasinoBgBrush)) {
        SubScreenHeader("Royal 777 Slots", balance, isSignedIn, onBack, onWalletClick)
        Row(
            Modifier.weight(1f).fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // LEFT: Banner + Triple Reels
            Column(Modifier.weight(1.25f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(86.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.5.dp, GoldPrimary, RoundedCornerShape(14.dp))
                ) {
                    AsyncLocalArt(R.drawable.img_game_slots, "Royal 777 Banner", Modifier.fillMaxSize())
                }
                Surface(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = CardViolet,
                    border = BorderStroke(2.dp, GoldPrimary)
                ) {
                    Column(
                        Modifier.fillMaxSize().padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Text("TRIPLE REELS", fontFamily = CinzelFontFamily, color = GoldBright, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            reels.forEach { sym ->
                                val symColor = when (sym) {
                                    "7" -> GoldBright
                                    "DIA" -> Color(0xFF43F2C4)
                                    "CROWN" -> GoldPrimary
                                    "STAR" -> SapphireBlue
                                    "CHERRY" -> CrimsonCrash
                                    else -> TextPrimary
                                }
                                Surface(
                                    modifier = Modifier.weight(1f).height(88.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = DeepObsidian,
                                    border = BorderStroke(1.5.dp, symColor.copy(alpha = 0.7f))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = sym,
                                            fontFamily = CinzelFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (sym.length > 3) 16.sp else 26.sp,
                                            color = symColor
                                        )
                                    }
                                }
                            }
                        }
                        Text(status, color = TextSecondary, fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                }
            }
            // RIGHT: Spin Controls
            Surface(
                modifier = Modifier.weight(0.85f).fillMaxHeight(),
                shape = RoundedCornerShape(18.dp),
                color = CardViolet,
                border = BorderStroke(1.dp, SurfaceBorder)
            ) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = betText,
                        onValueChange = { betText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Spin Bet (PKR)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GoldPrimary, unfocusedBorderColor = SurfaceBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                    BetAmountChips(parsedBet, appConfig.minBet, appConfig.maxBet) { betText = it.toInt().toString() }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (spinning || !onCheckCanBet(parsedBet)) return@Button
                            spinning = true
                            status = "Spinning reels..."
                            scope.launch {
                                repeat(10) {
                                    reels = listOf(symbols.random(), symbols.random(), symbols.random())
                                    delay(80L)
                                }
                                val finalReels = listOf(symbols.random(), symbols.random(), symbols.random())
                                reels = finalReels
                                val mult = when {
                                    finalReels[0] == "7" && finalReels[1] == "7" && finalReels[2] == "7" -> 12.0
                                    finalReels.distinct().size == 1 -> 6.0
                                    finalReels.distinct().size == 2 -> 1.8
                                    else -> 0.0
                                }
                                spinning = false
                                onSettleRound(parsedBet, mult, if (mult > 0) "won" else "lost") { payout ->
                                    status = if (mult > 0) "JACKPOT ${formatMultiplier(mult)}! Won ${formatPkr(payout)}"
                                    else "No match this spin. Try again!"
                                }
                            }
                        },
                        enabled = !spinning && appConfig.slotsEnabled,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepObsidian),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("slots_spin_button")
                    ) {
                        Text(if (spinning) "SPINNING..." else "SPIN • ${formatPkr(parsedBet)}", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
fun LuckyDiceScreen(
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
    var target by remember { mutableFloatStateOf(50f) }
    var rollOver by remember { mutableStateOf(true) }
    var lastRoll by remember { mutableIntStateOf(50) }
    var status by remember { mutableStateOf("Set your threshold and roll 1–100!") }
    val parsedBet = betText.toDoubleOrNull() ?: 50.0
    val winChance = if (rollOver) (100f - target).coerceAtLeast(5f) else target.coerceAtLeast(5f)
    val edge = (1.0 - (appConfig.commissionPercent / 100.0)).coerceIn(0.65, 0.99)
    val multiplier = ((100.0 / winChance) * edge * 100).toInt() / 100.0

    Column(Modifier.fillMaxSize().background(CasinoBgBrush)) {
        SubScreenHeader("Lucky Dice", balance, isSignedIn, onBack, onWalletClick)
        Row(Modifier.weight(1f).fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                modifier = Modifier.weight(1.1f).fillMaxHeight(),
                shape = RoundedCornerShape(20.dp),
                color = CardViolet,
                border = BorderStroke(1.5.dp, SapphireBlue)
            ) {
                Column(
                    Modifier.fillMaxSize().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Icon(Icons.Filled.Casino, contentDescription = null, tint = GoldBright, modifier = Modifier.size(40.dp))
                    Text("$lastRoll", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 56.sp, color = GoldBright)
                    Text(status, color = TextSecondary, fontSize = 12.sp, textAlign = TextAlign.Center)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("WIN CHANCE", fontSize = 10.sp, color = TextSecondary)
                            Text("${winChance.toInt()}%", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = EmeraldDeposit)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("MULTIPLIER", fontSize = 10.sp, color = TextSecondary)
                            Text(formatMultiplier(multiplier), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = GoldBright)
                        }
                    }
                }
            }
            Surface(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                shape = RoundedCornerShape(18.dp),
                color = CardViolet,
                border = BorderStroke(1.dp, SurfaceBorder)
            ) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { rollOver = false },
                            colors = ButtonDefaults.buttonColors(containerColor = if (!rollOver) SapphireBlue else DeepObsidian, contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Under ${target.toInt()}", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        Button(
                            onClick = { rollOver = true },
                            colors = ButtonDefaults.buttonColors(containerColor = if (rollOver) SapphireBlue else DeepObsidian, contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Over ${target.toInt()}", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    }
                    Slider(
                        value = target,
                        onValueChange = { target = it },
                        valueRange = 10f..90f,
                        colors = SliderDefaults.colors(thumbColor = GoldBright, activeTrackColor = SapphireBlue)
                    )
                    BetAmountChips(parsedBet, appConfig.minBet, appConfig.maxBet) { betText = it.toInt().toString() }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (!onCheckCanBet(parsedBet)) return@Button
                            val roll = Random.nextInt(1, 101)
                            lastRoll = roll
                            val won = if (rollOver) roll > target.toInt() else roll < target.toInt()
                            onSettleRound(parsedBet, if (won) multiplier else 0.0, if (won) "won" else "lost") { payout ->
                                status = if (won) "Rolled $roll! Won ${formatPkr(payout)}" else "Rolled $roll — Missed!"
                            }
                        },
                        enabled = appConfig.diceEnabled,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeposit, contentColor = DeepObsidian),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("dice_roll_button")
                    ) { Text("ROLL DICE • ${formatPkr(parsedBet)}", fontWeight = FontWeight.ExtraBold) }
                }
            }
        }
    }
}

@Composable
fun RoyalMinesScreen(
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
    var minesCount by remember { mutableIntStateOf(5) }
    var active by remember { mutableStateOf(false) }
    var activeStake by remember { mutableDoubleStateOf(0.0) }
    var minePositions by remember { mutableStateOf(setOf<Int>()) }
    var revealed by remember { mutableStateOf(setOf<Int>()) }
    var status by remember { mutableStateOf("Pick gems carefully & cash out anytime!") }
    val parsedBet = betText.toDoubleOrNull() ?: 50.0
    val safeMult = if (revealed.isEmpty()) 1.0 else {
        val ratio = (25.0 / (25.0 - minesCount)).pow(revealed.size) * 0.94
        (ratio * 100).toInt() / 100.0
    }

    Column(Modifier.fillMaxSize().background(CasinoBgBrush)) {
        SubScreenHeader("Royal Mines", balance, isSignedIn, onBack, onWalletClick)
        Row(Modifier.weight(1f).fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // LEFT: 5x5 Gem Grid
            Box(Modifier.weight(1.05f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Column(
                    modifier = Modifier.fillMaxHeight().aspectRatio(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    for (r in 0 until 5) {
                        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            for (c in 0 until 5) {
                                val idx = r * 5 + c
                                val isRev = idx in revealed
                                val isMine = idx in minePositions
                                val showMine = isMine && (!active || isRev)
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable(enabled = active && !isRev) {
                                            revealed = revealed + idx
                                            if (idx in minePositions) {
                                                active = false
                                                onSettleRound(activeStake, 0.0, "lost") {
                                                    status = "BOOM! Hit a mine. Stake lost."
                                                }
                                            }
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        showMine -> CrimsonCrash.copy(alpha = 0.3f)
                                        isRev -> EmeraldDeposit.copy(alpha = 0.3f)
                                        else -> CardViolet
                                    },
                                    border = BorderStroke(1.dp, when { showMine -> CrimsonCrash; isRev -> EmeraldDeposit; else -> SurfaceBorder })
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = when {
                                                showMine -> Icons.Filled.LocalFireDepartment
                                                isRev -> Icons.Filled.Diamond
                                                else -> Icons.Filled.QuestionMark
                                            },
                                            contentDescription = null,
                                            tint = when {
                                                showMine -> CrimsonCrash
                                                isRev -> Color(0xFF4BFFBF)
                                                else -> TextSecondary.copy(alpha = 0.45f)
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // RIGHT: Controls
            Surface(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                shape = RoundedCornerShape(18.dp),
                color = CardViolet,
                border = BorderStroke(1.dp, SurfaceBorder)
            ) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (active) "Multiplier: ${formatMultiplier(safeMult)} • Gems: ${revealed.size}" else status,
                        color = GoldBright,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(3, 5, 8, 12).forEach { count ->
                            Surface(
                                onClick = { if (!active) minesCount = count },
                                shape = RoundedCornerShape(10.dp),
                                color = if (minesCount == count) CrimsonCrash else DeepObsidian,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("$count M", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                    BetAmountChips(parsedBet, appConfig.minBet, appConfig.maxBet) { if (!active) betText = it.toInt().toString() }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (!active) {
                                if (!onCheckCanBet(parsedBet)) return@Button
                                active = true
                                activeStake = parsedBet
                                revealed = emptySet()
                                minePositions = (0 until 25).shuffled().take(minesCount).toSet()
                                status = "Find gems!"
                            } else if (revealed.isNotEmpty()) {
                                val mult = safeMult
                                active = false
                                onSettleRound(activeStake, mult, "cashed_out") { payout ->
                                    status = "Cashed @ ${formatMultiplier(mult)} • ${formatPkr(payout)}"
                                }
                            }
                        },
                        enabled = appConfig.minesEnabled && (!active || revealed.isNotEmpty()),
                        colors = ButtonDefaults.buttonColors(containerColor = if (active) GoldPrimary else EmeraldDeposit, contentColor = DeepObsidian),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("mines_action_button")
                    ) {
                        Text(if (active) "CASH OUT • ${formatPkr(activeStake * safeMult)}" else "START MINES • ${formatPkr(parsedBet)}", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
fun FortuneWheelScreen(
    isSignedIn: Boolean,
    balance: Double,
    appConfig: AppConfig,
    onCheckCanBet: (Double) -> Boolean,
    onSettleRound: (bet: Double, mult: Double, outcome: String, onDone: (Double) -> Unit) -> Unit,
    onBack: () -> Unit,
    onWalletClick: () -> Unit
) {
    BackHandler(onBack = onBack)
    val segments = remember {
        listOf(
            0.0 to CrimsonCrash,
            1.5 to SapphireBlue,
            0.0 to Color(0xFF432371),
            2.0 to EmeraldDeposit,
            0.5 to Color(0xFF6B3AA6),
            5.0 to GoldPrimary,
            0.0 to CrimsonCrash,
            10.0 to GoldBright
        )
    }
    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var spinning by remember { mutableStateOf(false) }
    var betText by remember { mutableStateOf("50") }
    var status by remember { mutableStateOf("Spin the Royal Wheel for up to 10x!") }
    val parsedBet = betText.toDoubleOrNull() ?: 50.0

    Column(Modifier.fillMaxSize().background(CasinoBgBrush)) {
        SubScreenHeader("Fortune Wheel", balance, isSignedIn, onBack, onWalletClick)
        Row(Modifier.weight(1f).fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1.1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Box(Modifier.size(230.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize().rotate(rotation.value)) {
                        val sweep = 360f / segments.size
                        segments.forEachIndexed { idx, (_, color) ->
                            drawArc(color = color, startAngle = idx * sweep - 90f, sweepAngle = sweep, useCenter = true)
                        }
                        drawCircle(color = DeepObsidian, radius = size.minDimension * 0.16f)
                    }
                    Canvas(Modifier.align(Alignment.TopCenter).size(24.dp)) {
                        val p = Path().apply {
                            moveTo(size.width / 2f, size.height)
                            lineTo(0f, 0f)
                            lineTo(size.width, 0f)
                            close()
                        }
                        drawPath(p, color = GoldBright)
                    }
                    Text("RCH", fontFamily = CinzelFontFamily, color = GoldBright, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
            Surface(
                modifier = Modifier.weight(0.95f).fillMaxHeight(),
                shape = RoundedCornerShape(18.dp),
                color = CardViolet,
                border = BorderStroke(1.dp, SurfaceBorder)
            ) {
                Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(status, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    BetAmountChips(parsedBet, appConfig.minBet, appConfig.maxBet) { betText = it.toInt().toString() }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (spinning || !onCheckCanBet(parsedBet)) return@Button
                            spinning = true
                            val pickedIndex = Random.nextInt(segments.size)
                            val sweep = 360f / segments.size
                            val targetAngle = rotation.value + 1440f + (360f - (pickedIndex * sweep + sweep / 2f))
                            scope.launch {
                                rotation.animateTo(targetAngle, animationSpec = tween(2500, easing = FastOutSlowInEasing))
                                val mult = segments[pickedIndex].first
                                spinning = false
                                onSettleRound(parsedBet, mult, if (mult > 0) "won" else "lost") { payout ->
                                    status = if (mult > 0) "Landed on ${formatMultiplier(mult)} • Won ${formatPkr(payout)}!"
                                    else "Landed on 0x. Spin again!"
                                }
                            }
                        },
                        enabled = !spinning && appConfig.wheelEnabled,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepObsidian),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("wheel_spin_button")
                    ) {
                        Text(if (spinning) "SPINNING..." else "SPIN WHEEL • ${formatPkr(parsedBet)}", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
