package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConfig
import com.example.data.formatMultiplier
import com.example.data.formatPkr
import com.example.ui.CrashPhase
import com.example.ui.CrashUiState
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
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.min

@Composable
fun CrashGameScreen(
    isSignedIn: Boolean,
    balance: Double,
    appConfig: AppConfig,
    crashState: CrashUiState,
    onPlaceBet: (amount: Double, autoTarget: Double?) -> Unit,
    onCashOut: () -> Unit,
    onBack: () -> Unit,
    onWalletClick: () -> Unit
) {
    BackHandler(onBack = onBack)

    var betModeTab by remember { mutableIntStateOf(0) }
    var betText by remember { mutableStateOf("100") }
    var autoTargetText by remember { mutableStateOf("2.00") }

    val parsedBet = betText.toDoubleOrNull() ?: 100.0
    val parsedAuto = autoTargetText.toDoubleOrNull()?.coerceIn(1.10, 100.0) ?: 2.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CasinoBgBrush)
    ) {
        SubScreenHeader(
            title = "Sky Crash • #${crashState.roundNumber}",
            balance = balance,
            isSignedIn = isSignedIn,
            onBack = onBack,
            onWalletClick = onWalletClick
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // LEFT: History + Aviator Canvas Stage
            Column(
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    crashState.history.forEach { mult -> MultiplierChip(mult) }
                }
                CrashStageCanvas(
                    crashState = crashState,
                    commission = appConfig.commissionPercent,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            }

            // RIGHT: Bet Controls + Compact Live Feed
            Surface(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(18.dp),
                color = CardViolet,
                border = BorderStroke(1.dp, SurfaceBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrimaryTabRow(
                        selectedTabIndex = betModeTab,
                        containerColor = DeepObsidian,
                        contentColor = GoldBright,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)),
                        indicator = {
                            TabRowDefaults.PrimaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(betModeTab, matchContentSize = false),
                                width = 64.dp,
                                height = 3.dp,
                                color = GoldPrimary
                            )
                        }
                    ) {
                        Tab(selected = betModeTab == 0, onClick = { betModeTab = 0 }, text = { Text("Manual", fontWeight = FontWeight.Bold, fontSize = 12.sp) })
                        Tab(selected = betModeTab == 1, onClick = { betModeTab = 1 }, text = { Text("Fixed Auto", fontWeight = FontWeight.Bold, fontSize = 12.sp) })
                    }

                    OutlinedTextField(
                        value = betText,
                        onValueChange = { raw -> betText = raw.filter { it.isDigit() || it == '.' } },
                        label = { Text("Bet (PKR)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = SurfaceBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("crash_bet_input")
                    )

                    BetAmountChips(parsedBet, appConfig.minBet, appConfig.maxBet) { betText = it.toInt().toString() }

                    if (betModeTab == 1) {
                        OutlinedTextField(
                            value = autoTargetText,
                            onValueChange = { raw -> autoTargetText = raw.filter { it.isDigit() || it == '.' } },
                            label = { Text("Auto Cash-Out (e.g. 2.00x)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SapphireBlue, unfocusedBorderColor = SurfaceBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val isFlyingWithBet = crashState.phase == CrashPhase.FLYING && crashState.hasActiveBet
                    val potentialWin = crashState.placedBetAmount * crashState.currentMultiplier

                    Button(
                        onClick = {
                            if (isFlyingWithBet) onCashOut()
                            else onPlaceBet(parsedBet, if (betModeTab == 1) parsedAuto else null)
                        },
                        enabled = appConfig.crashEnabled && crashState.phase != CrashPhase.PAUSED,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                isFlyingWithBet -> GoldPrimary
                                crashState.hasActiveBet -> Color(0xFF3E296B)
                                else -> EmeraldDeposit
                            },
                            contentColor = if (isFlyingWithBet || !crashState.hasActiveBet) DeepObsidian else TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("crash_action_button")
                    ) {
                        val label = when {
                            !appConfig.crashEnabled -> "PAUSED BY ADMIN"
                            crashState.phase == CrashPhase.PAUSED -> "PAUSED"
                            isFlyingWithBet -> "CASH OUT • ${formatPkr(potentialWin)}"
                            crashState.hasActiveBet && crashState.phase == CrashPhase.BREAK -> "LOCKED • ${formatPkr(crashState.placedBetAmount)}"
                            crashState.betQueuedForNextRound -> "QUEUED • ${formatPkr(crashState.queuedBetAmount)}"
                            crashState.phase == CrashPhase.BREAK -> "PLACE BET • ${formatPkr(parsedBet)}"
                            else -> "BET NEXT • ${formatPkr(parsedBet)}"
                        }
                        Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    }

                    if (crashState.roundCashedOutAt != null) {
                        Text("Won ${formatPkr(crashState.roundPayout)} @ ${formatMultiplier(crashState.roundCashedOutAt)}", color = EmeraldDeposit, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    } else if (crashState.roundLost) {
                        Text("Flew away! Stake lost.", color = CrimsonCrash, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }

                    HorizontalDivider(color = SurfaceBorder)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Group, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(14.dp))
                        Text("Live Feed (Masked)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                    }
                    crashState.liveFeed.take(5).forEach { item ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(item.maskedName, fontSize = 10.sp, color = TextSecondary, modifier = Modifier.weight(1.2f))
                            Text("Rs.${item.betAmount.toInt()}", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = TextPrimary, modifier = Modifier.weight(1f))
                            Text(
                                text = when {
                                    item.cashoutMultiplier != null -> formatMultiplier(item.cashoutMultiplier)
                                    item.crashed -> "BUST"
                                    else -> "..."
                                },
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    item.cashoutMultiplier != null -> EmeraldDeposit
                                    item.crashed -> CrimsonCrash
                                    else -> GoldPrimary
                                },
                                modifier = Modifier.weight(0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CrashStageCanvas(
    crashState: CrashUiState,
    commission: Double,
    modifier: Modifier = Modifier
) {
    val borderColor = when (crashState.phase) {
        CrashPhase.CRASHED -> CrimsonCrash
        CrashPhase.FLYING -> GoldPrimary
        else -> SurfaceBorder
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.radialGradient(listOf(Color(0xFF281054), Color(0xFF100622), DeepObsidian), radius = 900f))
            .border(1.5.dp, borderColor, RoundedCornerShape(18.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val stepX = w / 6f
            val stepY = h / 5f
            for (i in 1..5) drawLine(Color(0x229C6BFF), Offset(stepX * i, 0f), Offset(stepX * i, h), 1f)
            for (i in 1..4) drawLine(Color(0x229C6BFF), Offset(0f, stepY * i), Offset(w, stepY * i), 1f)

            if (crashState.phase == CrashPhase.FLYING || crashState.phase == CrashPhase.CRASHED) {
                val progress = min(1f, ((crashState.currentMultiplier - 1.0) / 8.0).toFloat()).coerceAtLeast(0.05f)
                val start = Offset(28f, h - 24f)
                val endX = start.x + (w - 86f) * progress
                val endY = start.y - (h - 68f) * (progress * progress * 0.65f + progress * 0.35f)
                val ctrl = Offset(start.x + (endX - start.x) * 0.55f, start.y - (start.y - endY) * 0.18f)

                val curve = Path().apply {
                    moveTo(start.x, start.y)
                    quadraticTo(ctrl.x, ctrl.y, endX, endY)
                }
                val area = Path().apply {
                    addPath(curve)
                    lineTo(endX, start.y)
                    lineTo(start.x, start.y)
                    close()
                }
                val lineColor = if (crashState.phase == CrashPhase.CRASHED) CrimsonCrash else GoldPrimary
                drawPath(area, brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.34f), Color.Transparent)))
                drawPath(curve, color = lineColor, style = Stroke(width = 7f, cap = StrokeCap.Round))

                if (crashState.phase == CrashPhase.FLYING) {
                    drawCircle(CrimsonCrash.copy(alpha = 0.35f), radius = 28f, center = Offset(endX, endY))
                    rotate(degrees = -26f, pivot = Offset(endX, endY)) {
                        val jet = Path().apply {
                            moveTo(endX + 24f, endY)
                            lineTo(endX - 16f, endY - 11f)
                            lineTo(endX - 9f, endY)
                            lineTo(endX - 16f, endY + 11f)
                            close()
                        }
                        drawPath(jet, color = CrimsonCrash)
                        drawPath(jet, color = GoldBright, style = Stroke(width = 2.5f))
                    }
                } else {
                    drawCircle(CrimsonCrash.copy(alpha = 0.45f), radius = 36f, center = Offset(endX, endY), style = Stroke(width = 4f))
                }
            }
        }

        Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            when (crashState.phase) {
                CrashPhase.BREAK -> {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { crashState.countdownSeconds / 10f },
                            modifier = Modifier.size(86.dp),
                            color = GoldPrimary,
                            trackColor = SurfaceBorder,
                            strokeWidth = 6.dp
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${crashState.countdownSeconds}s", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = GoldBright)
                            Text("BREAK", fontSize = 10.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Filled.FlightTakeoff, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                        Text("Place bets before takeoff!", fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
                CrashPhase.PAUSED -> {
                    Icon(Icons.Filled.Pause, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(40.dp))
                    Text("Game Paused by Admin", fontWeight = FontWeight.Bold, color = GoldBright)
                }
                CrashPhase.FLYING -> {
                    Text(formatMultiplier(crashState.currentMultiplier), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 44.sp, color = GoldBright)
                    Text("CASH OUT ANYTIME", fontSize = 11.sp, color = EmeraldDeposit, fontWeight = FontWeight.Bold)
                }
                CrashPhase.CRASHED -> {
                    Text("FLEW AWAY!", fontSize = 13.sp, color = CrimsonCrash, fontWeight = FontWeight.ExtraBold)
                    Text(formatMultiplier(crashState.currentMultiplier), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 42.sp, color = CrimsonCrash)
                }
            }
        }

        Surface(
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            shape = RoundedCornerShape(8.dp),
            color = DeepObsidian.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, SurfaceBorder)
        ) {
            Text("Fee ${"%.1f".format(commission)}%", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = TextSecondary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
        }
    }
}
