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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Elevator
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConfig
import com.example.data.formatMultiplier
import com.example.data.formatPkr
import com.example.ui.ElevatorPhase
import com.example.ui.ElevatorUiState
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

@Composable
fun ElevatorCrashScreen(
    isSignedIn: Boolean,
    balance: Double,
    appConfig: AppConfig,
    elevatorState: ElevatorUiState,
    onPlaceBet: (Double, Double?) -> Unit,
    onCashOut: () -> Unit,
    onBack: () -> Unit,
    onWalletClick: () -> Unit
) {
    BackHandler(onBack = onBack)

    var betModeTab by remember { mutableIntStateOf(0) }
    var betText by remember { mutableStateOf("100") }
    var autoTargetText by remember { mutableStateOf("2.00") }

    val parsedBet = betText.toDoubleOrNull() ?: 100.0
    val parsedAuto = autoTargetText.toDoubleOrNull()?.coerceIn(1.10, 50.0) ?: 2.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CasinoBgBrush)
    ) {
        SubScreenHeader(
            title = "Elevator Crash • Floor #${elevatorState.currentFloor}",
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
            // LEFT: Vertical glass elevator shaft stage
            Column(
                modifier = Modifier
                    .weight(1.25f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (elevatorState.isManualMode) WarningAmber.copy(alpha = 0.2f) else EmeraldDeposit.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, if (elevatorState.isManualMode) WarningAmber else EmeraldDeposit)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Sensors, contentDescription = null, tint = if (elevatorState.isManualMode) WarningAmber else EmeraldDeposit, modifier = Modifier.size(12.dp))
                            Text(
                                text = if (elevatorState.isManualMode) "LIVE HOST" else "AUTO LIFT",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (elevatorState.isManualMode) WarningAmber else EmeraldDeposit
                            )
                        }
                    }
                    elevatorState.history.forEach { mult -> MultiplierChip(mult) }
                }

                ElevatorShaftCanvas(
                    state = elevatorState,
                    commission = appConfig.commissionPercent,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }

            // RIGHT: Bet controls panel
            Surface(
                modifier = Modifier
                    .weight(0.9f)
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
                        Tab(
                            selected = betModeTab == 0,
                            onClick = { betModeTab = 0 },
                            text = { Text("Manual", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        )
                        Tab(
                            selected = betModeTab == 1,
                            onClick = { betModeTab = 1 },
                            text = { Text("Auto Stop", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        )
                    }

                    OutlinedTextField(
                        value = betText,
                        onValueChange = { raw -> betText = raw.filter { it.isDigit() || it == '.' } },
                        label = { Text("Bet Amount (PKR)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = SurfaceBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("elevator_bet_input")
                    )

                    BetAmountChips(
                        currentAmount = parsedBet,
                        minBet = appConfig.minBet,
                        maxBet = appConfig.maxBet,
                        onAmountSelected = { betText = it.toInt().toString() }
                    )

                    if (betModeTab == 1) {
                        OutlinedTextField(
                            value = autoTargetText,
                            onValueChange = { raw -> autoTargetText = raw.filter { it.isDigit() || it == '.' } },
                            label = { Text("Auto Cash-Out Multiplier (e.g. 2.50)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SapphireBlue,
                                unfocusedBorderColor = SurfaceBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val isRisingWithBet = elevatorState.phase == ElevatorPhase.RISING && elevatorState.hasActiveBet
                    val potentialWin = elevatorState.placedBetAmount * elevatorState.currentMultiplier

                    Spacer(Modifier.weight(1f))

                    Button(
                        onClick = {
                            if (isRisingWithBet) onCashOut()
                            else onPlaceBet(parsedBet, if (betModeTab == 1) parsedAuto else null)
                        },
                        enabled = appConfig.elevatorEnabled && elevatorState.phase != ElevatorPhase.PAUSED,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                isRisingWithBet -> GoldPrimary
                                elevatorState.hasActiveBet -> Color(0xFF3E296B)
                                else -> EmeraldDeposit
                            },
                            contentColor = if (isRisingWithBet || !elevatorState.hasActiveBet) DeepObsidian else TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("elevator_action_button")
                    ) {
                        val label = when {
                            !appConfig.elevatorEnabled -> "PAUSED BY ADMIN"
                            isRisingWithBet -> "JUMP OUT • ${formatPkr(potentialWin)}"
                            elevatorState.hasActiveBet -> "LOCKED • ${formatPkr(elevatorState.placedBetAmount)}"
                            elevatorState.betQueuedForNextRound -> "QUEUED • ${formatPkr(elevatorState.queuedBetAmount)}"
                            elevatorState.phase == ElevatorPhase.MANUAL_HOLD -> "BOARD LIFT • ${formatPkr(parsedBet)}"
                            elevatorState.phase == ElevatorPhase.BOARDING -> "PLACE BET • ${formatPkr(parsedBet)}"
                            else -> "BET NEXT LIFT • ${formatPkr(parsedBet)}"
                        }
                        Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    }

                    if (elevatorState.roundCashedOutAt != null) {
                        Text(
                            text = "Exited @ ${formatMultiplier(elevatorState.roundCashedOutAt)} • Won ${formatPkr(elevatorState.roundPayout)}",
                            color = EmeraldDeposit,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    } else if (elevatorState.roundLost) {
                        Text(
                            text = "Cable snapped! Try jumping out sooner.",
                            color = CrimsonCrash,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ElevatorShaftCanvas(
    state: ElevatorUiState,
    commission: Double,
    modifier: Modifier = Modifier
) {
    val borderColor = when (state.phase) {
        ElevatorPhase.DROPPED -> CrimsonCrash
        ElevatorPhase.RISING -> GoldPrimary
        ElevatorPhase.MANUAL_HOLD -> WarningAmber
        else -> SurfaceBorder
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1D0D40), Color(0xFF0E051E), DeepObsidian)
                )
            )
            .border(1.5.dp, borderColor, RoundedCornerShape(18.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val shaftWidth = (w * 0.34f).coerceIn(80f, 180f)
            val shaftLeft = (w - shaftWidth) / 2f
            val shaftRight = shaftLeft + shaftWidth

            // Shaft rails
            drawRect(
                color = Color(0x281D74F5),
                topLeft = Offset(shaftLeft, 0f),
                size = Size(shaftWidth, h)
            )
            drawLine(GoldPrimary.copy(alpha = 0.45f), Offset(shaftLeft, 0f), Offset(shaftLeft, h), 3f)
            drawLine(GoldPrimary.copy(alpha = 0.45f), Offset(shaftRight, 0f), Offset(shaftRight, h), 3f)

            // Floor tick marks
            val floorsVisible = 10
            for (i in 0..floorsVisible) {
                val y = h - (h * (i.toFloat() / floorsVisible))
                drawLine(Color(0x33FFFFFF), Offset(shaftLeft, y), Offset(shaftRight, y), 1.5f)
            }

            // Cabin position
            val floorProgress = ((state.currentFloor - 1) / 49f).coerceIn(0f, 1f)
            val cabinH = 54f
            val cabinW = shaftWidth - 18f
            val cabinTop = (h - cabinH - 12f) - floorProgress * (h - cabinH - 28f)
            val cabinColor = when (state.phase) {
                ElevatorPhase.DROPPED -> CrimsonCrash
                ElevatorPhase.RISING -> GoldPrimary
                else -> SapphireBlue
            }

            // Hoist cable
            drawLine(
                color = if (state.phase == ElevatorPhase.DROPPED) CrimsonCrash.copy(alpha = 0.5f) else GoldBright,
                start = Offset(w / 2f, 0f),
                end = Offset(w / 2f, cabinTop),
                strokeWidth = 4f
            )

            // Glowing lift cabin
            drawRoundRect(
                color = cabinColor.copy(alpha = 0.28f),
                topLeft = Offset(shaftLeft + 9f, cabinTop),
                size = Size(cabinW, cabinH),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = cabinColor,
                topLeft = Offset(shaftLeft + 9f, cabinTop),
                size = Size(cabinW, cabinH),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(width = 3.5f)
            )
            // Illuminated cabin doors
            drawLine(
                color = Color.White.copy(alpha = 0.55f),
                start = Offset(w / 2f, cabinTop + 8f),
                end = Offset(w / 2f, cabinTop + cabinH - 8f),
                strokeWidth = 2f
            )
        }

        // Left side floor readout
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("FLOOR", fontSize = 10.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
            Text(
                text = "F${state.currentFloor}",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                color = GoldBright
            )
            Text(
                text = "Fee ${"%.1f".format(commission)}%",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = TextSecondary
            )
        }

        // Right side multiplier / phase readout
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            when (state.phase) {
                ElevatorPhase.BOARDING -> {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { state.countdownSeconds / 8f },
                            modifier = Modifier.size(64.dp),
                            color = GoldPrimary,
                            trackColor = SurfaceBorder,
                            strokeWidth = 5.dp
                        )
                        Text("${state.countdownSeconds}s", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = GoldBright)
                    }
                    Text("BOARDING", fontSize = 10.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                }
                ElevatorPhase.MANUAL_HOLD -> {
                    Icon(Icons.Filled.Elevator, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(34.dp))
                    Text("AWAITING HOST", fontSize = 11.sp, color = WarningAmber, fontWeight = FontWeight.ExtraBold)
                    Text("Place bet now", fontSize = 10.sp, color = TextSecondary)
                }
                ElevatorPhase.PAUSED -> {
                    Icon(Icons.Filled.Pause, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(36.dp))
                    Text("PAUSED", fontSize = 12.sp, color = GoldBright, fontWeight = FontWeight.Bold)
                }
                ElevatorPhase.RISING -> {
                    Text(
                        text = formatMultiplier(state.currentMultiplier),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        color = GoldBright
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(EmeraldDeposit))
                        Text("ASCENDING", fontSize = 10.sp, color = EmeraldDeposit, fontWeight = FontWeight.Bold)
                    }
                }
                ElevatorPhase.DROPPED -> {
                    Text("DROPPED!", fontSize = 12.sp, color = CrimsonCrash, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = formatMultiplier(state.currentMultiplier),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 34.sp,
                        color = CrimsonCrash
                    )
                }
            }
        }
    }
}
