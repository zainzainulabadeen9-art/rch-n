package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import androidx.core.net.toUri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.SportsVolleyball
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.AppConfig
import com.example.data.LiveMatch
import com.example.data.MatchBet
import com.example.data.formatMultiplier
import com.example.data.formatPkr
import com.example.data.isValidHttpsUrl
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
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

/**
 * Horizontal landscape Live Matches sports betting arena.
 * Supports Cricket, Volleyball, Football, Kabaddi, Esports, and custom matches posted by Admin.
 * Displays safe HTTPS live stream embed when Admin sets a stream URL.
 */
@Composable
fun LiveMatchesScreen(
    isSignedIn: Boolean,
    balance: Double,
    appConfig: AppConfig,
    matches: List<LiveMatch>,
    myMatchBets: List<MatchBet>,
    onPlaceBet: (LiveMatch, String, Double, (Boolean) -> Unit) -> Unit,
    onBack: () -> Unit,
    onWalletClick: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedMatchId by remember(matches) {
        mutableStateOf(matches.firstOrNull()?.id.orEmpty())
    }
    val selectedMatch = matches.firstOrNull { it.id == selectedMatchId } ?: matches.firstOrNull()

    var selectedTeam by remember(selectedMatch?.id) { mutableStateOf("team_a") }
    var stakeText by remember { mutableStateOf("100") }
    var showStreamEmbed by remember(selectedMatch?.id) { mutableStateOf(false) }
    var placing by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CasinoBgBrush)
    ) {
        SubScreenHeader(
            title = "Live Matches Arena",
            balance = balance,
            isSignedIn = isSignedIn,
            onBack = onBack,
            onWalletClick = onWalletClick
        )

        if (matches.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CardViolet,
                    border = BorderStroke(1.dp, SurfaceBorder),
                    modifier = Modifier.fillMaxWidth(0.7f)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.SportsCricket, null, tint = GoldBright, modifier = Modifier.size(44.dp))
                        Text("No Live Matches Posted Yet", style = MaterialTheme.typography.titleMedium, color = GoldBright, fontWeight = FontWeight.Bold)
                        Text(
                            "Admin can post Cricket, Volleyball, Football, or custom matches with odds and a live stream from the Admin Control Center.",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // LEFT: Matches list
                Column(
                    modifier = Modifier
                        .weight(0.85f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Matches (${matches.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = GoldBright,
                        fontWeight = FontWeight.Bold
                    )
                    matches.forEach { m ->
                        val isSelected = m.id == selectedMatch?.id
                        val statusColor = when (m.status) {
                            "live" -> EmeraldDeposit
                            "upcoming" -> GoldPrimary
                            "locked" -> WarningAmber
                            "settled" -> Color(0xFF7CC4FF)
                            else -> CrimsonCrash
                        }
                        Surface(
                            onClick = { selectedMatchId = m.id },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) CardViolet else RoyalPlum,
                            border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) GoldBright else SurfaceBorder),
                            modifier = Modifier.fillMaxWidth().testTag("match_card_${m.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Icon(sportIcon(m.sport), null, tint = GoldBright, modifier = Modifier.size(14.dp))
                                        Text(m.sport.uppercase(), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = GoldBright)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(Modifier.size(6.dp).clip(CircleShape).background(statusColor))
                                        Text(m.status.uppercase(), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = statusColor)
                                    }
                                }
                                Text(
                                    m.title,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${m.teamA}: ${m.scoreA}", fontSize = 10.sp, color = TextSecondary, fontFamily = JetBrainsMonoFontFamily)
                                    Text("${m.teamB}: ${m.scoreB}", fontSize = 10.sp, color = TextSecondary, fontFamily = JetBrainsMonoFontFamily)
                                }
                            }
                        }
                    }
                }

                // RIGHT: Selected Match Live Stream + Odds Bet Slip + My Bets
                val m = selectedMatch!!
                val context = LocalContext.current
                val stake = stakeText.toDoubleOrNull() ?: 0.0
                val chosenOdds = if (selectedTeam == "team_a") m.oddsA else m.oddsB
                val chosenTeamName = if (selectedTeam == "team_a") m.teamA else m.teamB
                val grossReturn = stake * chosenOdds
                val fee = (grossReturn - stake).coerceAtLeast(0.0) * (m.commissionPercent / 100.0)
                val netPotential = (grossReturn - fee).coerceAtLeast(0.0)
                val bettingOpen = m.status == "live" || m.status == "upcoming"
                val hasValidStream = m.streamUrl.isNotBlank() && isValidHttpsUrl(m.streamUrl)

                Column(
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Match Live Video Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = DeepObsidian,
                        border = BorderStroke(1.5.dp, if (hasValidStream) EmeraldDeposit else SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (hasValidStream && showStreamEmbed) {
                            Column {
                                SafeHttpsStreamView(
                                    url = m.streamUrl,
                                    modifier = Modifier.fillMaxWidth().height(180.dp)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("LIVE STREAM", fontSize = 10.sp, color = EmeraldDeposit, fontWeight = FontWeight.Bold)
                                    OutlinedButton(
                                        onClick = { showStreamEmbed = false },
                                        modifier = Modifier.height(48.dp)
                                    ) { Text("Hide Video", fontSize = 11.sp) }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        if (hasValidStream) Icons.Filled.LiveTv else Icons.Filled.VideocamOff,
                                        contentDescription = null,
                                        tint = if (hasValidStream) EmeraldDeposit else TextMuted,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Column {
                                        Text(m.title, color = GoldBright, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(
                                            text = if (hasValidStream) "Live HTTPS stream ready • Fee ${"%.1f".format(m.commissionPercent)}%"
                                            else "No live stream URL attached yet • Scoreboard live",
                                            color = TextSecondary,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                if (hasValidStream) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(
                                            onClick = { showStreamEmbed = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeposit, contentColor = DeepObsidian),
                                            modifier = Modifier.height(48.dp).testTag("watch_live_stream_button")
                                        ) { Text("Watch", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, m.streamUrl.toUri()))
                                                }
                                            },
                                            modifier = Modifier.height(48.dp)
                                        ) { Icon(Icons.AutoMirrored.Filled.OpenInNew, null, modifier = Modifier.size(16.dp)) }
                                    }
                                }
                            }
                        }
                    }

                    // Team Selection Odds Cards
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TeamOddCard(
                            name = m.teamA,
                            score = m.scoreA,
                            odds = m.oddsA,
                            selected = selectedTeam == "team_a",
                            isWinner = m.winner == "team_a",
                            modifier = Modifier.weight(1f).testTag("select_team_a_button"),
                            onClick = { selectedTeam = "team_a" }
                        )
                        TeamOddCard(
                            name = m.teamB,
                            score = m.scoreB,
                            odds = m.oddsB,
                            selected = selectedTeam == "team_b",
                            isWinner = m.winner == "team_b",
                            modifier = Modifier.weight(1f).testTag("select_team_b_button"),
                            onClick = { selectedTeam = "team_b" }
                        )
                    }

                    // Bet Slip
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardViolet,
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (bettingOpen) "Bet on $chosenTeamName (${formatMultiplier(chosenOdds)})"
                                else "Match Status: ${m.status.uppercase()}${if (m.winner.isNotBlank()) " • Winner: ${if (m.winner == "team_a") m.teamA else m.teamB}" else ""}",
                                fontWeight = FontWeight.Bold,
                                color = if (bettingOpen) GoldBright else TextSecondary,
                                fontSize = 13.sp
                            )
                            if (bettingOpen) {
                                BetAmountChips(
                                    currentAmount = stake,
                                    minBet = appConfig.minBet,
                                    maxBet = appConfig.maxBet,
                                    onAmountSelected = { stakeText = it.toInt().toString() }
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = stakeText,
                                        onValueChange = { stakeText = it.filter { c -> c.isDigit() || c == '.' }.take(9) },
                                        label = { Text("Stake (PKR)", fontSize = 11.sp) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = GoldPrimary,
                                            unfocusedBorderColor = SurfaceBorder,
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary
                                        ),
                                        modifier = Modifier.weight(1f).testTag("match_bet_amount_input")
                                    )
                                    Button(
                                        onClick = {
                                            if (stake <= 0.0) return@Button
                                            placing = true
                                            onPlaceBet(m, selectedTeam, stake) { placing = false }
                                        },
                                        enabled = !placing && stake > 0.0,
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeposit, contentColor = DeepObsidian),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(54.dp).testTag("place_match_bet_button")
                                    ) {
                                        Text(if (placing) "PLACING..." else "PLACE BET", fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                Text(
                                    "Potential Payout (after ${"%.1f".format(m.commissionPercent)}% fee): ${formatPkr(netPotential)}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = EmeraldDeposit,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // My Bets on this match
                    val matchBets = myMatchBets.filter { it.matchId == m.id }
                    if (matchBets.isNotEmpty()) {
                        Text("My Bets on This Match", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        matchBets.forEach { b ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = RoyalPlum,
                                border = BorderStroke(1.dp, SurfaceBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("${b.teamName} • ${formatMultiplier(b.odds)}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text("Stake: ${formatPkr(b.betAmount)}", color = TextSecondary, fontSize = 10.sp)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        val stColor = when (b.status) {
                                            "won" -> EmeraldDeposit
                                            "lost" -> CrimsonCrash
                                            "refunded" -> Color(0xFF7CC4FF)
                                            else -> GoldBright
                                        }
                                        Text(b.status.uppercase(), color = stColor, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                                        Text(
                                            if (b.status == "pending") "Est. ${formatPkr(b.potentialPayout)}" else formatPkr(b.actualPayout),
                                            color = stColor,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamOddCard(
    name: String,
    score: String,
    odds: Double,
    selected: Boolean,
    isWinner: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val borderColor = when {
        isWinner -> EmeraldDeposit
        selected -> GoldBright
        else -> SurfaceBorder
    }
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) Color(0xFF3B1A6B) else RoyalPlum,
        border = BorderStroke(if (selected || isWinner) 2.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (isWinner) {
                Text("WINNER", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = EmeraldDeposit)
            }
            Text(name, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Score: $score", color = TextSecondary, fontSize = 10.sp, fontFamily = JetBrainsMonoFontFamily)
            Text(formatMultiplier(odds), color = GoldBright, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, fontFamily = JetBrainsMonoFontFamily)
        }
    }
}

private fun sportIcon(sport: String) = when (sport.lowercase()) {
    "volleyball" -> Icons.Filled.SportsVolleyball
    "football" -> Icons.Filled.SportsSoccer
    else -> Icons.Filled.SportsCricket
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SafeHttpsStreamView(url: String, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.mediaPlaybackRequiresUserGesture = false
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val target = request?.url?.toString().orEmpty()
                        return !target.startsWith("https://", ignoreCase = true)
                    }
                }
                if (isValidHttpsUrl(url)) loadUrl(url)
            }
        },
        update = { webView ->
            if (isValidHttpsUrl(url) && webView.url != url) {
                webView.loadUrl(url)
            }
        }
    )
}
