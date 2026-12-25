package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Elevator
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DynamicGameEntry
import com.example.data.GameType
import com.example.data.LiveMatch
import com.example.data.formatMultiplier
import com.example.data.gameEngineToType
import com.example.ui.CrashPhase
import com.example.ui.CrashUiState
import com.example.ui.components.AsyncLocalArt
import com.example.ui.components.CasinoBgBrush
import com.example.ui.components.GoldBrush
import com.example.ui.components.RchTopBar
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

/**
 * Clean landscape Lobby showcasing:
 * - Featured Live Matches Betting Arena + Sky Crash Live strip
 * - Dynamic Top 5 Pakistan-trending games (Sky Crash, Teen Patti, Dragon Tiger, Ludo Arena, Chicken Road)
 *   managed live from Admin Dashboard (/games collection).
 */
@Composable
fun LobbyScreen(
    isSignedIn: Boolean,
    balance: Double,
    gamesCatalog: List<DynamicGameEntry>,
    liveMatches: List<LiveMatch>,
    crashState: CrashUiState,
    onOpenGame: (GameType) -> Unit,
    onOpenLiveMatches: () -> Unit,
    onOpenWallet: () -> Unit,
    onSignInClick: () -> Unit,
    onLogoClick: () -> Unit
) {
    val activeGames = gamesCatalog.filter { it.enabled }.sortedBy { it.sortOrder }
    val liveMatchCount = liveMatches.count { it.status == "live" || it.status == "upcoming" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CasinoBgBrush)
    ) {
        RchTopBar(
            isSignedIn = isSignedIn,
            balance = balance,
            onDepositClick = onOpenWallet,
            onSignInClick = onSignInClick,
            onLogoClick = onLogoClick
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Featured Strip: Sky Crash + Live Matches Arena
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FeaturedLiveCard(
                    title = "SKY CRASH",
                    status = when (crashState.phase) {
                        CrashPhase.FLYING -> "FLYING ${formatMultiplier(crashState.currentMultiplier)}"
                        CrashPhase.BREAK -> "TAKEOFF ${crashState.countdownSeconds}s"
                        CrashPhase.PAUSED -> "PAUSED"
                        CrashPhase.CRASHED -> "FLEW ${formatMultiplier(crashState.currentMultiplier)}"
                    },
                    subtitle = "Tap to play • Instant Cashout",
                    imageRes = R.drawable.img_game_crash,
                    badgeColor = if (crashState.phase == CrashPhase.FLYING) EmeraldDeposit else GoldPrimary,
                    modifier = Modifier.weight(1f).testTag("featured_crash_banner"),
                    onClick = { onOpenGame(GameType.CRASH) }
                )

                FeaturedMatchesCard(
                    activeCount = liveMatchCount,
                    topMatch = liveMatches.firstOrNull { it.status == "live" } ?: liveMatches.firstOrNull(),
                    modifier = Modifier.weight(1f).testTag("featured_matches_banner"),
                    onClick = onOpenLiveMatches
                )
            }

            // Section Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.LocalFireDepartment, null, tint = GoldBright, modifier = Modifier.size(18.dp))
                    Text(
                        text = "TOP TRENDING GAMES (${activeGames.size})",
                        fontFamily = CinzelFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = GoldBright
                    )
                }
                Text(
                    text = "Managed live by Admin",
                    fontSize = 10.sp,
                    color = TextMuted
                )
            }

            if (activeGames.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RoyalPlum,
                    border = BorderStroke(1.dp, SurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No games are currently active. Admin can add or enable games from the Control Center.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            } else {
                // Big, bold horizontal cards for the Top 5 trending games (scrollable if Admin adds more)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    activeGames.forEach { entry ->
                        val gameType = gameEngineToType(entry.engineType)
                        DynamicLobbyCard(
                            entry = entry,
                            gameType = gameType,
                            onClick = { onOpenGame(gameType) }
                        )
                    }
                }
            }

            // Quick Cricket/Sports Match Ticker
            if (liveMatches.isNotEmpty()) {
                Surface(
                    onClick = onOpenLiveMatches,
                    shape = RoundedCornerShape(14.dp),
                    color = RoyalPlum.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, EmeraldDeposit.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("lobby_matches_ticker")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val m = liveMatches.first()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.SportsCricket, null, tint = EmeraldDeposit, modifier = Modifier.size(18.dp))
                            Column {
                                Text(
                                    "${m.sport.uppercase()} • ${m.title}",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${m.teamA} (${"%.2fx".format(m.oddsA)})  vs  ${m.teamB} (${"%.2fx".format(m.oddsB)})",
                                    color = GoldBright,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldDeposit
                        ) {
                            Text(
                                "BET NOW",
                                color = DeepObsidian,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedLiveCard(
    title: String,
    status: String,
    subtitle: String,
    imageRes: Int,
    badgeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .border(1.5.dp, GoldBrush, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        AsyncLocalArt(resId = imageRes, contentDescription = title, modifier = Modifier.fillMaxSize())
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(DeepObsidian.copy(alpha = 0.92f), DeepObsidian.copy(alpha = 0.38f))
                    )
                )
        )
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.Center) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(badgeColor))
                    Text(status, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = GoldBright)
                }
                Text(title, fontFamily = CinzelFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color.White)
                Text(subtitle, fontSize = 10.sp, color = TextSecondary)
            }
            Surface(shape = RoundedCornerShape(10.dp), color = badgeColor) {
                Icon(Icons.Filled.FlightTakeoff, contentDescription = null, tint = DeepObsidian, modifier = Modifier.padding(9.dp).size(20.dp))
            }
        }
    }
}

@Composable
private fun FeaturedMatchesCard(
    activeCount: Int,
    topMatch: LiveMatch?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val accent = if (activeCount > 0) EmeraldDeposit else WarningAmber
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0A3A2E), Color(0xFF19123B))
                )
            )
            .border(1.5.dp, accent, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.Center, modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
                    Text(
                        text = if (activeCount > 0) "$activeCount LIVE / UPCOMING" else "MATCHES ARENA",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                }
                Text("LIVE MATCHES", fontFamily = CinzelFontFamily, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = Color.White)
                Text(
                    text = topMatch?.title ?: "Cricket • Volleyball • Football",
                    fontSize = 10.sp,
                    color = GoldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(shape = RoundedCornerShape(10.dp), color = accent) {
                Icon(Icons.Filled.LiveTv, contentDescription = null, tint = DeepObsidian, modifier = Modifier.padding(9.dp).size(20.dp))
            }
        }
    }
}

@Composable
private fun DynamicLobbyCard(
    entry: DynamicGameEntry,
    gameType: GameType,
    onClick: () -> Unit
) {
    val imageRes: Int? = when (gameType) {
        GameType.CRASH -> R.drawable.img_game_crash
        GameType.CHICKEN -> R.drawable.img_game_chicken
        GameType.SLOTS -> R.drawable.img_game_slots
        else -> null
    }
    val (accentStart, accentEnd, icon) = gameStyleFor(gameType)

    Box(
        modifier = Modifier
            .width(164.dp)
            .height(142.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(accentStart.copy(alpha = 0.45f), accentEnd.copy(alpha = 0.95f))))
            .border(1.5.dp, if (entry.featured) GoldBright else accentStart.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("tile_${entry.id}")
    ) {
        if (imageRes != null) {
            AsyncLocalArt(resId = imageRes, contentDescription = entry.title, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, DeepObsidian.copy(alpha = 0.92f)), startY = 40f))
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = accentStart.copy(alpha = 0.22f),
                    radius = size.width * 0.48f,
                    center = Offset(size.width * 0.82f, size.height * 0.26f)
                )
            }
        }

        Surface(
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            shape = RoundedCornerShape(6.dp),
            color = if (entry.enabled) (if (entry.featured) GoldPrimary else accentStart) else Color.DarkGray
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    if (entry.enabled) Icons.Filled.LocalFireDepartment else Icons.Filled.Lock,
                    contentDescription = null,
                    tint = DeepObsidian,
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    if (entry.enabled) entry.category.uppercase() else "OFF",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = DeepObsidian
                )
            }
        }

        if (imageRes == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DeepObsidian.copy(alpha = 0.58f))
                    .border(1.dp, accentStart, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = entry.title, tint = GoldBright, modifier = Modifier.size(24.dp))
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        ) {
            Text(
                text = entry.title.uppercase(),
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entry.subtitle.ifBlank { gameType.subtitle },
                fontSize = 10.sp,
                color = GoldBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun gameStyleFor(gameType: GameType): Triple<Color, Color, ImageVector> = when (gameType) {
    GameType.CRASH -> Triple(CrimsonCrash, Color(0xFF4C0519), Icons.Filled.FlightTakeoff)
    GameType.ELEVATOR -> Triple(Color(0xFFFFB300), Color(0xFF581C87), Icons.Filled.Elevator)
    GameType.CHICKEN -> Triple(Color(0xFFFACC15), Color(0xFF78350F), Icons.Filled.LocalFireDepartment)
    GameType.LUDO -> Triple(Color(0xFFEF4444), Color(0xFF1E3A8A), Icons.Filled.Groups)
    GameType.SLOTS -> Triple(GoldPrimary, Color(0xFF4A044E), Icons.Filled.Casino)
    GameType.TEEN_PATTI -> Triple(Color(0xFF10B981), Color(0xFF064E3B), Icons.Filled.Style)
    GameType.DRAGON_TIGER -> Triple(Color(0xFFF97316), Color(0xFF7C2D12), Icons.Filled.Whatshot)
    GameType.DICE -> Triple(Color(0xFF38BDF8), Color(0xFF1E3A8A), Icons.Filled.Casino)
    GameType.PLINKO -> Triple(Color(0xFF38BDF8), Color(0xFF4C1D95), Icons.Filled.Grain)
    GameType.MINES -> Triple(Color(0xFF13E2A1), Color(0xFF0D7A62), Icons.Filled.Diamond)
    GameType.WHEEL -> Triple(Color(0xFFFFB300), Color(0xFF831843), Icons.Filled.DonutLarge)
    GameType.COIN_FLIP -> Triple(Color(0xFFFACC15), Color(0xFF713F12), Icons.Filled.MonetizationOn)
}

@Composable
fun MultiplierChip(multiplier: Double) {
    val bgColor = when {
        multiplier >= 10.0 -> GoldPrimary.copy(alpha = 0.24f)
        multiplier >= 2.0 -> SapphireBlue.copy(alpha = 0.24f)
        else -> CrimsonCrash.copy(alpha = 0.22f)
    }
    val textColor = when {
        multiplier >= 10.0 -> GoldBright
        multiplier >= 2.0 -> Color(0xFF7CC4FF)
        else -> Color(0xFFFF8AA0)
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(1.dp, textColor.copy(alpha = 0.5f))
    ) {
        Text(
            text = formatMultiplier(multiplier),
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
