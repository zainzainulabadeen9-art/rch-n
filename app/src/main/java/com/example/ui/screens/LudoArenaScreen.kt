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
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConfig
import com.example.data.LudoRoom
import com.example.data.formatPkr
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun LudoArenaScreen(
    isSignedIn: Boolean,
    currentUid: String?,
    balance: Double,
    appConfig: AppConfig,
    activeRoom: LudoRoom?,
    onCheckCanBet: (Double) -> Boolean,
    onSettleRound: (bet: Double, mult: Double, outcome: String, onDone: (Double) -> Unit) -> Unit,
    onCreateRoom: (Double) -> Unit,
    onJoinRoom: (String) -> Unit,
    onRollRoomMove: () -> Unit,
    onLeaveRoom: () -> Unit,
    onBack: () -> Unit,
    onWalletClick: () -> Unit
) {
    BackHandler {
        if (activeRoom != null) onLeaveRoom()
        onBack()
    }

    val scope = rememberCoroutineScope()
    var modeTab by remember { mutableIntStateOf(0) } // 0 = vs Smart Bot, 1 = Private Room
    var stakeText by remember { mutableStateOf("50") }
    var joinCodeText by remember { mutableStateOf("") }

    // Bot match local state
    var botActive by remember { mutableStateOf(false) }
    var botStake by remember { mutableDoubleStateOf(50.0) }
    var playerPos by remember { mutableIntStateOf(0) }
    var botPos by remember { mutableIntStateOf(0) }
    var isPlayerTurn by remember { mutableStateOf(true) }
    var lastDice by remember { mutableIntStateOf(1) }
    var rolling by remember { mutableStateOf(false) }
    var botStatus by remember { mutableStateOf("Roll 1–56 first to reach Home! Roll a 6 for bonus turn.") }

    val parsedStake = stakeText.toDoubleOrNull() ?: 50.0

    val displayRedPos = if (modeTab == 1 && activeRoom != null) activeRoom.hostPos.toInt() else playerPos
    val displayBluePos = if (modeTab == 1 && activeRoom != null) activeRoom.guestPos.toInt() else botPos
    val displayDice = if (modeTab == 1 && activeRoom != null) activeRoom.lastDice.toInt().coerceIn(0, 6) else lastDice

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CasinoBgBrush)
    ) {
        SubScreenHeader(
            title = if (modeTab == 1 && activeRoom != null) "Ludo Room • ${activeRoom.roomCode}" else "Ludo Arena",
            balance = balance,
            isSignedIn = isSignedIn,
            onBack = {
                if (activeRoom != null) onLeaveRoom()
                onBack()
            },
            onWalletClick = onWalletClick
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // LEFT: Classic colorful Ludo board canvas
            Box(
                modifier = Modifier
                    .weight(1.08f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF170B30))
                    .border(2.dp, GoldPrimary, RoundedCornerShape(18.dp))
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                LudoBoardCanvas(
                    redPos = displayRedPos,
                    bluePos = displayBluePos,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f)
                )
            }

            // RIGHT: Mode Switcher + Bot / Private Room controls
            Surface(
                modifier = Modifier
                    .weight(1f)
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
                        selectedTabIndex = modeTab,
                        containerColor = DeepObsidian,
                        contentColor = GoldBright,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)),
                        indicator = {
                            TabRowDefaults.PrimaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(modeTab, matchContentSize = false),
                                width = 64.dp,
                                height = 3.dp,
                                color = GoldPrimary
                            )
                        }
                    ) {
                        Tab(
                            selected = modeTab == 0,
                            onClick = { modeTab = 0 },
                            icon = { Icon(Icons.Filled.SmartToy, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            text = { Text("vs Smart Bot", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        )
                        Tab(
                            selected = modeTab == 1,
                            onClick = { modeTab = 1 },
                            icon = { Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            text = { Text("Private Room", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        )
                    }

                    // Progress readout & Dice visual
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RoyalPlum)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("RED • ${if (modeTab == 1 && activeRoom != null) activeRoom.hostName else "YOU"}", fontSize = 10.sp, color = CrimsonCrash, fontWeight = FontWeight.Bold)
                            Text("$displayRedPos / 56", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DeepObsidian,
                            border = BorderStroke(1.5.dp, GoldBright),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (displayDice > 0) "$displayDice" else "—",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = GoldBright
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("BLUE • ${if (modeTab == 1 && activeRoom != null) activeRoom.guestName.ifBlank { "Waiting" } else "BOT"}", fontSize = 10.sp, color = SapphireBlue, fontWeight = FontWeight.Bold)
                            Text("$displayBluePos / 56", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                        }
                    }

                    if (modeTab == 0) {
                        // VS SMART BOT CONTROLS
                        Text(botStatus, fontSize = 12.sp, color = GoldBright)
                        if (!botActive) {
                            OutlinedTextField(
                                value = stakeText,
                                onValueChange = { stakeText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Match Stake (PKR)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GoldPrimary, unfocusedBorderColor = SurfaceBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                                modifier = Modifier.fillMaxWidth()
                            )
                            BetAmountChips(parsedStake, appConfig.minBet, appConfig.maxBet) { stakeText = it.toInt().toString() }
                            Button(
                                onClick = {
                                    if (!onCheckCanBet(parsedStake)) return@Button
                                    botStake = parsedStake
                                    playerPos = 0
                                    botPos = 0
                                    isPlayerTurn = true
                                    botActive = true
                                    botStatus = "Your turn! Tap ROLL DICE."
                                },
                                enabled = appConfig.ludoEnabled,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeposit, contentColor = DeepObsidian),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("ludo_start_bot_button")
                            ) {
                                Text("PLAY VS BOT • ${formatPkr(parsedStake)}", fontWeight = FontWeight.ExtraBold)
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (rolling || !isPlayerTurn) return@Button
                                    rolling = true
                                    scope.launch {
                                        repeat(5) {
                                            lastDice = Random.nextInt(1, 7)
                                            delay(65L)
                                        }
                                        val roll = Random.nextInt(1, 7)
                                        lastDice = roll
                                        val nextPos = if (playerPos + roll <= 56) playerPos + roll else playerPos
                                        playerPos = nextPos
                                        if (playerPos == 56) {
                                            botActive = false
                                            rolling = false
                                            onSettleRound(botStake, 1.92, "won") { payout ->
                                                botStatus = "YOU WON! Reached Home • +${formatPkr(payout)}"
                                            }
                                            return@launch
                                        }
                                        if (roll == 6) {
                                            botStatus = "Rolled 6! Bonus turn for you!"
                                            rolling = false
                                            return@launch
                                        }
                                        isPlayerTurn = false
                                        botStatus = "Smart Bot rolling..."
                                        delay(650L)
                                        // Bot turn loop (bonus on 6)
                                        var botKeepsRolling = true
                                        while (botKeepsRolling && botActive) {
                                            val bRoll = Random.nextInt(1, 7)
                                            lastDice = bRoll
                                            val nextBot = if (botPos + bRoll <= 56) botPos + bRoll else botPos
                                            botPos = nextBot
                                            if (botPos == 56) {
                                                botActive = false
                                                rolling = false
                                                onSettleRound(botStake, 0.0, "lost") {
                                                    botStatus = "Smart Bot reached Home first! Better luck next round."
                                                }
                                                return@launch
                                            }
                                            botKeepsRolling = (bRoll == 6)
                                            if (botKeepsRolling) {
                                                botStatus = "Bot rolled 6! Rolling again..."
                                                delay(550L)
                                            } else {
                                                botStatus = "Bot rolled $bRoll. Your turn!"
                                            }
                                        }
                                        isPlayerTurn = true
                                        rolling = false
                                    }
                                },
                                enabled = isPlayerTurn && !rolling,
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepObsidian),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("ludo_roll_dice_button")
                            ) {
                                Icon(Icons.Filled.Casino, contentDescription = null)
                                Spacer(Modifier.size(6.dp))
                                Text(if (rolling) "ROLLING..." else "ROLL DICE", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    } else {
                        // PRIVATE ROOM CONTROLS
                        if (activeRoom == null) {
                            OutlinedTextField(
                                value = stakeText,
                                onValueChange = { stakeText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Room Stake (0 = Friendly)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GoldPrimary, unfocusedBorderColor = SurfaceBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onCreateRoom(parsedStake.coerceAtLeast(0.0)) },
                                enabled = appConfig.ludoEnabled,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeposit, contentColor = DeepObsidian),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ludo_create_room_button")
                            ) {
                                Text("CREATE PRIVATE ROOM", fontWeight = FontWeight.Bold)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = joinCodeText,
                                    onValueChange = { joinCodeText = it.uppercase().take(8) },
                                    label = { Text("Room Code") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SapphireBlue, unfocusedBorderColor = SurfaceBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { onJoinRoom(joinCodeText) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SapphireBlue, contentColor = Color.White),
                                    modifier = Modifier.height(52.dp).testTag("ludo_join_room_button")
                                ) {
                                    Text("JOIN", fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            val myTurn = activeRoom.turnUid == currentUid && activeRoom.status == "active"
                            Text(
                                text = when (activeRoom.status) {
                                    "waiting" -> "Share code ${activeRoom.roomCode} with your friend to join!"
                                    "active" -> if (myTurn) "It's YOUR turn! Roll the dice." else "Waiting for opponent's move..."
                                    else -> if (activeRoom.winnerUid == currentUid) "YOU WON THE ROOM!" else "Opponent won the room."
                                },
                                color = if (myTurn) EmeraldDeposit else GoldBright,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = onRollRoomMove,
                                enabled = myTurn,
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepObsidian),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Icon(Icons.Filled.Casino, contentDescription = null)
                                Spacer(Modifier.size(6.dp))
                                Text("ROLL & SYNC MOVE", fontWeight = FontWeight.ExtraBold)
                            }
                            OutlinedButton(
                                onClick = onLeaveRoom,
                                border = BorderStroke(1.dp, CrimsonCrash),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Leave Room", color = CrimsonCrash, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LudoBoardCanvas(redPos: Int, bluePos: Int, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val side = size.minDimension
        val cell = side / 15f

        // Outer white/ivory board frame
        drawRoundRect(Color(0xFFFAF3E0), size = Size(side, side), cornerRadius = CornerRadius(14f, 14f))

        // 4 Classic Home Quadrants
        drawRect(Color(0xFFD62839), Offset(0f, 0f), Size(cell * 6, cell * 6)) // Red
        drawRect(Color(0xFF1D9A6C), Offset(cell * 9, 0f), Size(cell * 6, cell * 6)) // Green
        drawRect(Color(0xFFFFC107), Offset(0f, cell * 9), Size(cell * 6, cell * 6)) // Yellow
        drawRect(Color(0xFF1D74F5), Offset(cell * 9, cell * 9), Size(cell * 6, cell * 6)) // Blue

        // Inner yards
        listOf(
            Offset(cell, cell),
            Offset(cell * 10, cell),
            Offset(cell, cell * 10),
            Offset(cell * 10, cell * 10)
        ).forEach { topLeft ->
            drawRoundRect(Color.White, topLeft, Size(cell * 4, cell * 4), CornerRadius(10f, 10f))
        }

        // Grid cells for cross tracks
        for (i in 0..14) {
            for (j in 0..14) {
                val inCenterTrack = (i in 6..8) || (j in 6..8)
                if (inCenterTrack) {
                    val tileColor = when {
                        j == 7 && i in 1..5 -> Color(0xFFD62839).copy(alpha = 0.85f)
                        i == 7 && j in 1..5 -> Color(0xFF1D9A6C).copy(alpha = 0.85f)
                        j == 7 && i in 9..13 -> Color(0xFF1D74F5).copy(alpha = 0.85f)
                        i == 7 && j in 9..13 -> Color(0xFFFFC107).copy(alpha = 0.85f)
                        else -> Color(0xFFF1E8D0)
                    }
                    drawRect(tileColor, Offset(i * cell, j * cell), Size(cell, cell))
                    drawRect(Color(0x553A2618), Offset(i * cell, j * cell), Size(cell, cell), style = Stroke(1f))
                }
            }
        }

        // Center golden home triangle star
        drawRect(GoldPrimary, Offset(cell * 6, cell * 6), Size(cell * 3, cell * 3))
        drawCircle(DeepObsidian, radius = cell * 0.9f, center = Offset(side / 2f, side / 2f))
        drawCircle(GoldBright, radius = cell * 0.5f, center = Offset(side / 2f, side / 2f))

        // Map linear 0..56 progress onto board perimeter path for Red & Blue tokens
        fun tokenOffset(pos: Int, isRed: Boolean): Offset {
            if (pos <= 0) {
                return if (isRed) Offset(cell * 3, cell * 3) else Offset(cell * 12, cell * 12)
            }
            if (pos >= 56) {
                return if (isRed) Offset(cell * 7.2f, cell * 7.5f) else Offset(cell * 7.8f, cell * 7.5f)
            }
            val p = (pos / 56f).coerceIn(0f, 1f)
            val angle = (if (isRed) 0f else Math.PI.toFloat()) + p * (2f * Math.PI.toFloat())
            val radius = side * 0.34f * (1f - (p * 0.65f))
            return Offset(
                side / 2f + kotlin.math.cos(angle) * radius,
                side / 2f + kotlin.math.sin(angle) * radius
            )
        }

        val rPt = tokenOffset(redPos, true)
        drawCircle(Color.Black.copy(alpha = 0.35f), radius = cell * 0.62f, center = Offset(rPt.x + 2f, rPt.y + 3f))
        drawCircle(Color(0xFFD62839), radius = cell * 0.58f, center = rPt)
        drawCircle(Color.White, radius = cell * 0.58f, center = rPt, style = Stroke(3f))
        drawCircle(GoldBright, radius = cell * 0.22f, center = rPt)

        val bPt = tokenOffset(bluePos, false)
        drawCircle(Color.Black.copy(alpha = 0.35f), radius = cell * 0.62f, center = Offset(bPt.x + 2f, bPt.y + 3f))
        drawCircle(Color(0xFF1D74F5), radius = cell * 0.58f, center = bPt)
        drawCircle(Color.White, radius = cell * 0.58f, center = bPt, style = Stroke(3f))
        drawCircle(Color.White, radius = cell * 0.22f, center = bPt)
    }
}
