package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.KeyboardType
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
import com.example.ui.theme.CrimsonCrash
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.EmeraldDeposit
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.pow
import kotlin.random.Random

private enum class ChickenDifficulty(val label: String, val survivalProb: Double, val stepMult: Double) {
    EASY("Easy", 0.86, 1.14),
    MEDIUM("Medium", 0.74, 1.32),
    HARD("Hard", 0.62, 1.58),
    DAREDEVIL("Extreme", 0.48, 2.05)
}

@Composable
fun ChickenRoadScreen(
    isSignedIn: Boolean,
    balance: Double,
    appConfig: AppConfig,
    onCheckCanBet: (Double) -> Boolean,
    onSettleRound: (bet: Double, mult: Double, outcome: String, onDone: (Double) -> Unit) -> Unit,
    onBack: () -> Unit,
    onWalletClick: () -> Unit
) {
    BackHandler(onBack = onBack)

    var difficulty by remember { mutableStateOf(ChickenDifficulty.EASY) }
    var betText by remember { mutableStateOf("100") }
    var activeRound by remember { mutableStateOf(false) }
    var currentStep by remember { mutableIntStateOf(0) }
    var hazardStep by remember { mutableIntStateOf(-1) }
    var activeStake by remember { mutableDoubleStateOf(0.0) }
    var statusText by remember { mutableStateOf("Pick difficulty and cross the highway!") }
    var lastWin by remember { mutableStateOf(false) }

    val parsedBet = betText.toDoubleOrNull() ?: 100.0
    val edgeFactor = (1.0 - (appConfig.houseEdgeChicken / 100.0)).coerceIn(0.65, 1.0)
    val multipliers = remember(difficulty) {
        (1..10).map { step -> (difficulty.stepMult.pow(step) * 100).toInt() / 100.0 }
    }
    val currentMult = if (currentStep > 0) multipliers[currentStep - 1] else 1.0

    Column(Modifier.fillMaxSize().background(CasinoBgBrush)) {
        SubScreenHeader("Chicken Road", balance, isSignedIn, onBack, onWalletClick)

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // LEFT: Hero Art + Scrollable Highway Lanes
            Column(
                modifier = Modifier.weight(1.3f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.95f)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, GoldPrimary, RoundedCornerShape(16.dp))
                ) {
                    AsyncLocalArt(R.drawable.img_game_chicken, "Chicken Road Artwork", Modifier.fillMaxSize())
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, DeepObsidian.copy(alpha = 0.88f))))
                    )
                    Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                        Text(
                            text = if (activeRound) "Current: ${formatMultiplier(currentMult)}" else "Cross up to 10 Lanes",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = GoldBright
                        )
                        Text(statusText, fontSize = 12.sp, color = if (lastWin) EmeraldDeposit else TextPrimary)
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF1A1628),
                    border = BorderStroke(1.5.dp, SurfaceBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        multipliers.forEachIndexed { idx, mult ->
                            val stepNum = idx + 1
                            val isPassed = stepNum <= currentStep && hazardStep != stepNum
                            val isHazard = stepNum == hazardStep
                            val isNext = activeRound && stepNum == currentStep + 1

                            Column(
                                modifier = Modifier
                                    .width(74.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        when {
                                            isHazard -> CrimsonCrash.copy(alpha = 0.35f)
                                            isPassed -> EmeraldDeposit.copy(alpha = 0.28f)
                                            isNext -> GoldPrimary.copy(alpha = 0.22f)
                                            else -> Color(0xFF28203D)
                                        }
                                    )
                                    .border(
                                        width = if (isNext || isHazard) 2.dp else 1.dp,
                                        color = when {
                                            isHazard -> CrimsonCrash
                                            isPassed -> EmeraldDeposit
                                            isNext -> GoldBright
                                            else -> SurfaceBorder
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("L$stepNum", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                Icon(
                                    imageVector = when {
                                        isHazard -> Icons.Filled.LocalFireDepartment
                                        isPassed -> Icons.Filled.Shield
                                        else -> Icons.AutoMirrored.Filled.DirectionsRun
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        isHazard -> CrimsonCrash
                                        isPassed -> EmeraldDeposit
                                        isNext -> GoldBright
                                        else -> TextSecondary
                                    },
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(formatMultiplier(mult), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (isPassed || isNext) GoldBright else TextPrimary)
                            }
                        }
                    }
                }
            }

            // RIGHT: Controls Panel
            Surface(
                modifier = Modifier.weight(0.9f).fillMaxHeight(),
                shape = RoundedCornerShape(18.dp),
                color = CardViolet,
                border = BorderStroke(1.dp, SurfaceBorder)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Difficulty", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ChickenDifficulty.entries.forEach { mode ->
                            FilterChip(
                                selected = difficulty == mode,
                                onClick = { if (!activeRound) difficulty = mode },
                                label = { Text(mode.label, fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldPrimary, selectedLabelColor = DeepObsidian, labelColor = TextSecondary),
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = betText,
                        onValueChange = { if (!activeRound) betText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Stake (PKR)") },
                        enabled = !activeRound,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GoldPrimary, unfocusedBorderColor = SurfaceBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                    BetAmountChips(parsedBet, appConfig.minBet, appConfig.maxBet) { if (!activeRound) betText = it.toInt().toString() }

                    Spacer(Modifier.weight(1f))

                    if (!activeRound) {
                        Button(
                            onClick = {
                                if (!onCheckCanBet(parsedBet)) return@Button
                                activeRound = true
                                activeStake = parsedBet
                                currentStep = 0
                                hazardStep = -1
                                lastWin = false
                                statusText = "Tap GO NEXT LANE to advance!"
                            },
                            enabled = appConfig.chickenEnabled,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeposit, contentColor = DeepObsidian),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("chicken_start_button")
                        ) {
                            Text(if (appConfig.chickenEnabled) "START • ${formatPkr(parsedBet)}" else "PAUSED", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val nextStep = currentStep + 1
                                    val safeChance = difficulty.survivalProb * edgeFactor
                                    if (Random.nextDouble() < safeChance) {
                                        currentStep = nextStep
                                        if (nextStep >= 10) {
                                            val finalMult = multipliers.last()
                                            activeRound = false
                                            lastWin = true
                                            onSettleRound(activeStake, finalMult, "won") { payout ->
                                                statusText = "Cleared 10 lanes! Won ${formatPkr(payout)}"
                                            }
                                        } else {
                                            statusText = "Safe! Now at ${formatMultiplier(multipliers[nextStep - 1])}"
                                        }
                                    } else {
                                        hazardStep = nextStep
                                        activeRound = false
                                        lastWin = false
                                        onSettleRound(activeStake, 0.0, "lost") {
                                            statusText = "Hit flame at Lane $nextStep! Lost."
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepObsidian),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(52.dp).testTag("chicken_go_button")
                            ) { Text("GO L${currentStep + 1}", fontWeight = FontWeight.ExtraBold) }
                            Button(
                                onClick = {
                                    if (currentStep > 0) {
                                        val mult = currentMult
                                        activeRound = false
                                        lastWin = true
                                        onSettleRound(activeStake, mult, "cashed_out") { payout ->
                                            statusText = "Cashed @ ${formatMultiplier(mult)} • ${formatPkr(payout)}"
                                        }
                                    }
                                },
                                enabled = currentStep > 0,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeposit, contentColor = DeepObsidian),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(52.dp).testTag("chicken_cashout_button")
                            ) { Text(if (currentStep > 0) "CASH ${formatPkr(activeStake * currentMult)}" else "CASH", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp) }
                        }
                    }
                }
            }
        }
    }
}
