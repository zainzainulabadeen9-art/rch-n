package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Elevator
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Games
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdminAuditLog
import com.example.data.AppConfig
import com.example.data.DynamicGameEntry
import com.example.data.LiveMatch
import com.example.data.MatchBet
import com.example.data.PaymentGatewayConfig
import com.example.data.StaffMember
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.allowedConsoleTabs
import com.example.data.formatPkr
import com.example.data.staffRoleLabel
import com.example.ui.CrashPhase
import com.example.ui.CrashUiState
import com.example.ui.ElevatorPhase
import com.example.ui.ElevatorUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import androidx.compose.material.icons.filled.Badge

private data class AdminNavItem(val label: String, val icon: ImageVector)

@Composable
fun AdminDashboardScreen(
    appConfig: AppConfig,
    crashState: CrashUiState,
    elevatorState: ElevatorUiState,
    users: List<UserProfile>,
    transactions: List<WalletTransaction>,
    auditLogs: List<AdminAuditLog>,
    gamesCatalog: List<DynamicGameEntry>,
    liveMatches: List<LiveMatch>,
    allMatchBets: List<MatchBet>,
    paymentGateways: List<PaymentGatewayConfig>,
    staffMembers: List<StaffMember> = emptyList(),
    isFullAdmin: Boolean = true,
    activeStaffRole: String? = null,
    onSaveConfig: (AppConfig, String) -> Unit,
    onSetCrashMode: (Boolean) -> Unit,
    onStartManualCrash: (Double) -> Unit,
    onForceCrashNow: () -> Unit,
    onSetElevatorMode: (Boolean) -> Unit,
    onStartManualElevator: (Double) -> Unit,
    onDropElevatorNow: () -> Unit,
    onReviewTx: (WalletTransaction, Boolean, String) -> Unit,
    onAdjustBalance: (UserProfile, Double, String) -> Unit,
    onSetExactBalance: (UserProfile, Double, String) -> Unit,
    onToggleUserStatus: (UserProfile) -> Unit,
    onCreditReferralOrBonus: (UserProfile, Double, Boolean, String) -> Unit,
    onSaveGame: (DynamicGameEntry) -> Unit,
    onDeleteGame: (String) -> Unit,
    onSeedTop5Games: () -> Unit,
    onSaveLiveMatch: (LiveMatch, (Boolean) -> Unit) -> Unit,
    onCameraUpdate: (String, String, String, String, (Boolean) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onDeleteLiveMatch: (String) -> Unit,
    onSettleMatch: (LiveMatch, String) -> Unit,
    onSavePaymentGateway: (PaymentGatewayConfig, (Boolean) -> Unit) -> Unit,
    onDeletePaymentGateway: (String) -> Unit,
    onSaveStaffMember: (StaffMember, (Boolean) -> Unit) -> Unit = { _, _ -> },
    onDeleteStaffMember: (String) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val allowedTabs = remember(isFullAdmin, activeStaffRole) {
        allowedConsoleTabs(isFullAdmin, activeStaffRole)
    }
    var selectedTab by remember(allowedTabs) { mutableIntStateOf(allowedTabs.firstOrNull() ?: 0) }
    val navItems = listOf(
        AdminNavItem("Overview", Icons.Filled.Dashboard),
        AdminNavItem("Game Controls", Icons.Filled.Tune),
        AdminNavItem("Live Matches", Icons.Filled.LiveTv),
        AdminNavItem("Users & Balances", Icons.Filled.People),
        AdminNavItem("Requests", Icons.AutoMirrored.Filled.ReceiptLong),
        AdminNavItem("Payment Gateways", Icons.Filled.Payment),
        AdminNavItem("Referrals & Bonus", Icons.Filled.CardGiftcard),
        AdminNavItem("Games Manager", Icons.Filled.Games),
        AdminNavItem("Staff Manager", Icons.Filled.Badge),
        AdminNavItem("Audit Logs", Icons.Filled.History)
    )
    val pendingDeposits = transactions.count { it.type == "deposit" && it.status == "pending" }
    val pendingWithdrawals = transactions.count { it.type == "withdrawal" && it.status == "pending" }
    val totalPending = pendingDeposits + pendingWithdrawals

    Row(modifier = Modifier.fillMaxSize().background(AdminColors.BgCanvas)) {
        // CRISP WHITE EXECUTIVE SIDEBAR
        Surface(
            modifier = Modifier.width(172.dp).fillMaxHeight(),
            color = AdminColors.SurfaceWhite,
            border = BorderStroke(1.dp, AdminColors.BorderLight),
            shadowElevation = 2.dp
        ) {
            Column(Modifier.fillMaxSize()) {
                // Brand Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(AdminColors.BluePrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text(if (isFullAdmin) "RCH Admin" else "RCH Staff", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = AdminColors.BlueDeep)
                        Text(
                            if (isFullAdmin) "Enterprise Portal" else staffRoleLabel(activeStaffRole.orEmpty()),
                            fontSize = 9.sp,
                            color = AdminColors.TextMuted,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                HorizontalDivider(color = AdminColors.BorderLight)

                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    navItems.forEachIndexed { idx, item ->
                        if (idx !in allowedTabs) return@forEachIndexed
                        val active = selectedTab == idx
                        val badgeCount = if (idx == 4) totalPending else 0
                        Surface(
                            onClick = { selectedTab = idx },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) AdminColors.BluePrimary else Color.Transparent,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_nav_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    item.icon,
                                    contentDescription = item.label,
                                    tint = if (active) Color.White else AdminColors.TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    item.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (active) Color.White else AdminColors.TextBody,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (badgeCount > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (active) Color.White else AdminColors.Danger
                                    ) {
                                        Text(
                                            "$badgeCount",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (active) AdminColors.BluePrimary else Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = AdminColors.BorderLight)
                Surface(
                    onClick = onBack,
                    color = AdminColors.BgCanvas,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_back_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to App", tint = AdminColors.BluePrimary, modifier = Modifier.size(18.dp))
                        Text("Exit to Casino", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AdminColors.BluePrimary)
                    }
                }
            }
        }

        // MAIN WHITE & BLUE WORKSPACE
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // Top Executive Header Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = AdminColors.SurfaceWhite,
                border = BorderStroke(1.dp, AdminColors.BorderLight)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(navItems[selectedTab].label, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = AdminColors.TextDark)
                        Text("Real Casino Hub • Live Operations Console", fontSize = 10.sp, color = AdminColors.TextMuted)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        AdminStatusBadge("LIVE SYNC", AdminColors.Success, AdminColors.SuccessBg, dot = true)
                        AdminStatusBadge(
                            "CRASH: ${if (appConfig.crashManualMode) "MANUAL" else "AUTO"}",
                            if (appConfig.crashManualMode) AdminColors.Warning else AdminColors.BluePrimary,
                            if (appConfig.crashManualMode) AdminColors.WarningBg else AdminColors.BlueSoft
                        )
                        AdminStatusBadge(
                            "USERS: ${users.size}",
                            AdminColors.BlueDeep,
                            AdminColors.SurfaceTint
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (if (selectedTab in allowedTabs) selectedTab else allowedTabs.firstOrNull() ?: -1) {
                    0 -> AdminOverviewTab(
                        config = appConfig,
                        users = users,
                        transactions = transactions,
                        gamesCatalog = gamesCatalog,
                        liveMatches = liveMatches,
                        paymentGateways = paymentGateways,
                        crashState = crashState,
                        elevatorState = elevatorState,
                        auditLogs = auditLogs,
                        onSaveConfig = onSaveConfig,
                        onJumpToTab = { if (it in allowedTabs) selectedTab = it }
                    )
                    1 -> AdminControlDeckTab(
                        config = appConfig,
                        crashState = crashState,
                        elevatorState = elevatorState,
                        canEditGlobalLimits = isFullAdmin,
                        onSaveConfig = onSaveConfig,
                        onSetCrashMode = onSetCrashMode,
                        onStartManualCrash = onStartManualCrash,
                        onForceCrashNow = onForceCrashNow,
                        onSetElevatorMode = onSetElevatorMode,
                        onStartManualElevator = onStartManualElevator,
                        onDropElevatorNow = onDropElevatorNow
                    )
                    2 -> AdminLiveMatchesTab(
                        matches = liveMatches,
                        allMatchBets = allMatchBets,
                        isCameraOperatorOnly = !isFullAdmin && activeStaffRole == "camera_operator",
                        canSettleMatches = isFullAdmin,
                        onSaveMatch = onSaveLiveMatch,
                        onCameraUpdate = onCameraUpdate,
                        onDeleteMatch = onDeleteLiveMatch,
                        onSettleMatch = onSettleMatch
                    )
                    3 -> AdminUsersTab(users, onAdjustBalance, onSetExactBalance, onToggleUserStatus)
                    4 -> AdminRequestsTab(transactions, onReviewTx)
                    5 -> AdminGatewaysTab(
                        config = appConfig,
                        gateways = paymentGateways,
                        onSaveConfig = onSaveConfig,
                        onSaveGateway = onSavePaymentGateway,
                        onDeleteGateway = onDeletePaymentGateway
                    )
                    6 -> AdminReferralsBonusTab(
                        config = appConfig,
                        users = users,
                        onSaveConfig = onSaveConfig,
                        onCreditReward = onCreditReferralOrBonus
                    )
                    7 -> AdminGameCatalogTab(
                        games = gamesCatalog,
                        onSaveGame = onSaveGame,
                        onDeleteGame = onDeleteGame,
                        onSeedTop5 = onSeedTop5Games
                    )
                    8 -> AdminStaffTab(
                        staffMembers = staffMembers,
                        onSaveStaff = onSaveStaffMember,
                        onDeleteStaff = onDeleteStaffMember
                    )
                    9 -> AdminAuditLogsTab(auditLogs)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AdminOverviewTab(
    config: AppConfig,
    users: List<UserProfile>,
    transactions: List<WalletTransaction>,
    gamesCatalog: List<DynamicGameEntry>,
    liveMatches: List<LiveMatch>,
    paymentGateways: List<PaymentGatewayConfig>,
    crashState: CrashUiState,
    elevatorState: ElevatorUiState,
    auditLogs: List<AdminAuditLog>,
    onSaveConfig: (AppConfig, String) -> Unit,
    onJumpToTab: (Int) -> Unit
) {
    val totalBalance = users.sumOf { it.walletBalance }
    val pendingDep = transactions.count { it.type == "deposit" && it.status == "pending" }
    val pendingWd = transactions.count { it.type == "withdrawal" && it.status == "pending" }
    val totalApprovedDep = transactions.filter { it.type == "deposit" && it.status == "completed" }.sumOf { it.amount }
    val activeGames = gamesCatalog.count { it.enabled }
    val openMatches = liveMatches.count { it.status == "live" || it.status == "upcoming" }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminKpiCard("Total Users", "${users.size}", "${users.count { it.accountStatus == "active" }} active", Icons.Filled.People, Modifier.weight(1f), AdminColors.BluePrimary, AdminColors.BlueSoft)
        AdminKpiCard("Total Balances", formatPkr(totalBalance), "All player wallets", Icons.Filled.AccountBalanceWallet, Modifier.weight(1.25f), AdminColors.Success, AdminColors.SuccessBg)
        AdminKpiCard("Pending Requests", "${pendingDep + pendingWd}", "$pendingDep dep • $pendingWd wd", Icons.AutoMirrored.Filled.ReceiptLong, Modifier.weight(1f), AdminColors.Warning, AdminColors.WarningBg)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminKpiCard("Approved Deposits", formatPkr(totalApprovedDep), "${paymentGateways.count { it.enabled }} API gateways", Icons.Filled.Payment, Modifier.weight(1.25f), AdminColors.BluePrimary, AdminColors.BlueSoft)
        AdminKpiCard("Live Matches", "$openMatches", "${liveMatches.size} total posted", Icons.Filled.LiveTv, Modifier.weight(1f), AdminColors.Danger, AdminColors.DangerBg)
        AdminKpiCard("Lobby Games", "$activeGames active", "Commission ${"%.1f".format(config.commissionPercent)}%", Icons.Filled.Games, Modifier.weight(1f), AdminColors.BlueDeep, AdminColors.SurfaceTint)
    }

    // Quick Action Shortcuts
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AdminPrimaryButton("Operate Crash & Elevator", { onJumpToTab(1) }, Modifier.weight(1f), icon = Icons.Filled.FlightTakeoff)
        AdminPrimaryButton("Manage Gateways", { onJumpToTab(5) }, Modifier.weight(1f), containerColor = AdminColors.BlueDeep, icon = Icons.Filled.Payment)
        AdminPrimaryButton("Users & Balances", { onJumpToTab(3) }, Modifier.weight(1f), containerColor = AdminColors.Success, icon = Icons.Filled.People)
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminCard(modifier = Modifier.weight(1f)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Platform Master Switches", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AdminColors.TextDark)
                AdminSwitchRow("Accept Player Deposits", "Allow EasyPaisa / JazzCash / API requests", config.depositsEnabled) {
                    onSaveConfig(config.copy(depositsEnabled = it), "Deposits ${if (it) "enabled" else "paused"}")
                }
                AdminSwitchRow("Accept Withdrawals", "Allow players to submit payout requests", config.withdrawalsEnabled) {
                    onSaveConfig(config.copy(withdrawalsEnabled = it), "Withdrawals ${if (it) "enabled" else "paused"}")
                }
                AdminSwitchRow("Require Gateway Setup", "Block deposits until a payment channel is set", config.requireConfiguredGateway) {
                    onSaveConfig(config.copy(requireConfiguredGateway = it), "Gateway requirement updated")
                }
                AdminSwitchRow("Welcome Bonus", "${formatPkr(config.welcomeBonusAmount)} target per new user", config.welcomeBonusEnabled) {
                    onSaveConfig(config.copy(welcomeBonusEnabled = it), "Welcome bonus ${if (it) "enabled" else "disabled"}")
                }
                AdminSwitchRow("Referral Program", "${"%.1f".format(config.referralCommissionPercent)}% commission", config.referralEnabled) {
                    onSaveConfig(config.copy(referralEnabled = it), "Referral program ${if (it) "enabled" else "disabled"}")
                }
            }
        }

        AdminCard(modifier = Modifier.weight(1f)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Live Engine Telemetry", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AdminColors.TextDark)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Sky Crash", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AdminColors.TextBody)
                    AdminStatusBadge(
                        "${if (config.crashManualMode) "MANUAL" else "AUTO"} • ${crashState.phase.name} • ${"%.2fx".format(crashState.currentMultiplier)}",
                        if (crashState.phase == CrashPhase.FLYING) AdminColors.Success else AdminColors.BluePrimary,
                        if (crashState.phase == CrashPhase.FLYING) AdminColors.SuccessBg else AdminColors.BlueSoft
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Elevator Crash", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AdminColors.TextBody)
                    AdminStatusBadge(
                        "${if (config.elevatorManualMode) "MANUAL" else "AUTO"} • F${elevatorState.currentFloor} • ${"%.2fx".format(elevatorState.currentMultiplier)}",
                        if (elevatorState.phase == ElevatorPhase.RISING) AdminColors.Success else AdminColors.Warning,
                        if (elevatorState.phase == ElevatorPhase.RISING) AdminColors.SuccessBg else AdminColors.WarningBg
                    )
                }
                HorizontalDivider(color = AdminColors.BorderLight)
                Text("Latest Admin Activity", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = AdminColors.TextMuted)
                if (auditLogs.isEmpty()) {
                    Text("No activity logged yet.", fontSize = 11.sp, color = AdminColors.TextMuted)
                } else {
                    auditLogs.take(4).forEach { log ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${log.action.uppercase()} • ${log.details}", fontSize = 10.sp, color = AdminColors.TextBody, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            if (log.amountDelta != 0.0) {
                                Text(
                                    "${if (log.amountDelta > 0) "+" else ""}${formatPkr(log.amountDelta)}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (log.amountDelta > 0) AdminColors.Success else AdminColors.Danger
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dedicated Live Auto/Manual Control Deck for Sky Crash (Plane) AND Elevator Crash:
 * - Instant AUTO vs MANUAL HOST switch
 * - Fixed Stop Multiplier presets (1.50x, 2.00x, 2.50x, 3.00x, 5.00x, 10.00x) + custom target
 * - LAUNCH ROUND / INSTANT BRAKE & CRASH NOW
 * - Pause/Resume loops + Global commission sliders + 12 game ON/OFF switches
 */
@Composable
private fun AdminControlDeckTab(
    config: AppConfig,
    crashState: CrashUiState,
    elevatorState: ElevatorUiState,
    canEditGlobalLimits: Boolean,
    onSaveConfig: (AppConfig, String) -> Unit,
    onSetCrashMode: (Boolean) -> Unit,
    onStartManualCrash: (Double) -> Unit,
    onForceCrashNow: () -> Unit,
    onSetElevatorMode: (Boolean) -> Unit,
    onStartManualElevator: (Double) -> Unit,
    onDropElevatorNow: () -> Unit
) {
    var crashTargetText by remember(config.crashManualTarget) {
        mutableStateOf(if (config.crashManualTarget >= 1.05) "%.2f".format(config.crashManualTarget) else "")
    }
    var elevatorTargetText by remember(config.elevatorManualTarget) {
        mutableStateOf(if (config.elevatorManualTarget >= 1.05) "%.2f".format(config.elevatorManualTarget) else "")
    }
    val presets = listOf("1.50", "2.00", "2.50", "3.00", "5.00", "10.00")

    AdminSectionHeader(
        title = "Live Game Control Deck (Auto & Manual)",
        subtitle = "Switch Sky Crash (Plane) and Elevator between AUTO mode and full MANUAL HOST operation."
    )

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        // SKY CRASH (PLANE) FULL AUTO / MANUAL CARD
        AdminCard(modifier = Modifier.weight(1f), borderColor = AdminColors.BluePrimary) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.FlightTakeoff, null, tint = AdminColors.BluePrimary, modifier = Modifier.size(20.dp))
                        Text("Sky Crash (Plane)", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = AdminColors.TextDark)
                    }
                    AdminStatusBadge(
                        "${crashState.phase.name} • ${"%.2fx".format(crashState.currentMultiplier)}",
                        if (crashState.phase == CrashPhase.FLYING) AdminColors.Success else AdminColors.BluePrimary,
                        if (crashState.phase == CrashPhase.FLYING) AdminColors.SuccessBg else AdminColors.BlueSoft,
                        dot = true
                    )
                }

                // AUTO vs MANUAL switch
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !config.crashManualMode,
                        onClick = { onSetCrashMode(false) },
                        label = { Text("AUTO MODE", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.BluePrimary, selectedLabelColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                    FilterChip(
                        selected = config.crashManualMode,
                        onClick = { onSetCrashMode(true) },
                        label = { Text("MANUAL HOST", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.Warning, selectedLabelColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                }

                // Fixed stop multiplier presets
                Text("Fixed Stop Multiplier (optional — leave blank to brake manually)", fontSize = 10.sp, color = AdminColors.TextMuted)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { p ->
                        FilterChip(
                            selected = crashTargetText == p,
                            onClick = { crashTargetText = p },
                            label = { Text("${p}x", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.BlueSoft, selectedLabelColor = AdminColors.BluePrimary),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    AdminInputField("Custom Stop (e.g. 2.50)", crashTargetText, { crashTargetText = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                    AdminPrimaryButton(
                        text = "FIX",
                        containerColor = AdminColors.BlueDeep,
                        onClick = {
                            val t = crashTargetText.toDoubleOrNull()?.coerceIn(0.0, 1000.0) ?: 0.0
                            onSaveConfig(config.copy(crashManualTarget = t), if (t >= 1.05) "Plane stop fixed @ ${"%.2fx".format(t)}" else "Manual free-flight enabled")
                        }
                    )
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminPrimaryButton(
                        text = "LAUNCH PLANE",
                        icon = Icons.Filled.FlightTakeoff,
                        containerColor = AdminColors.Success,
                        modifier = Modifier.weight(1f).testTag("admin_crash_launch_button"),
                        onClick = { onStartManualCrash(crashTargetText.toDoubleOrNull() ?: 0.0) }
                    )
                    AdminPrimaryButton(
                        text = "BRAKE / CRASH",
                        icon = Icons.Filled.StopCircle,
                        containerColor = AdminColors.Danger,
                        modifier = Modifier.weight(1f).testTag("admin_crash_now_button"),
                        onClick = onForceCrashNow
                    )
                }

                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("low_risk" to "Low Risk", "balanced" to "Balanced", "high_volatility" to "High Risk").forEach { (key, label) ->
                        FilterChip(
                            selected = config.crashPatternMode == key,
                            onClick = { onSaveConfig(config.copy(crashPatternMode = key), "Crash pattern: $label") },
                            label = { Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.BluePrimary, selectedLabelColor = Color.White),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                AdminSwitchRow("Pause Sky Crash Game", "Hold all rounds temporarily", config.crashPaused) {
                    onSaveConfig(config.copy(crashPaused = it), "Sky Crash ${if (it) "paused" else "resumed"}")
                }
            }
        }

        // ELEVATOR CRASH FULL AUTO / MANUAL CARD
        AdminCard(modifier = Modifier.weight(1f), borderColor = AdminColors.Warning) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Elevator, null, tint = AdminColors.Warning, modifier = Modifier.size(20.dp))
                        Text("Elevator Crash", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = AdminColors.TextDark)
                    }
                    AdminStatusBadge(
                        "F${elevatorState.currentFloor} • ${"%.2fx".format(elevatorState.currentMultiplier)}",
                        if (elevatorState.phase == ElevatorPhase.RISING) AdminColors.Success else AdminColors.Warning,
                        if (elevatorState.phase == ElevatorPhase.RISING) AdminColors.SuccessBg else AdminColors.WarningBg,
                        dot = true
                    )
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !config.elevatorManualMode,
                        onClick = { onSetElevatorMode(false) },
                        label = { Text("AUTO MODE", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.BluePrimary, selectedLabelColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                    FilterChip(
                        selected = config.elevatorManualMode,
                        onClick = { onSetElevatorMode(true) },
                        label = { Text("MANUAL HOST", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.Warning, selectedLabelColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                }

                Text("Fixed Drop Multiplier (optional — leave blank to drop manually)", fontSize = 10.sp, color = AdminColors.TextMuted)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { p ->
                        FilterChip(
                            selected = elevatorTargetText == p,
                            onClick = { elevatorTargetText = p },
                            label = { Text("${p}x", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.WarningBg, selectedLabelColor = AdminColors.Warning),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                AdminInputField("Custom Drop Target", elevatorTargetText, { elevatorTargetText = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.fillMaxWidth(), "e.g. 2.50", KeyboardType.Decimal)

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminPrimaryButton(
                        text = "START LIFT",
                        icon = Icons.Filled.Elevator,
                        containerColor = AdminColors.Success,
                        modifier = Modifier.weight(1f).testTag("admin_elevator_start_button"),
                        onClick = { onStartManualElevator(elevatorTargetText.toDoubleOrNull() ?: 0.0) }
                    )
                    AdminPrimaryButton(
                        text = "DROP NOW",
                        icon = Icons.Filled.StopCircle,
                        containerColor = AdminColors.Danger,
                        modifier = Modifier.weight(1f).testTag("admin_elevator_drop_button"),
                        onClick = onDropElevatorNow
                    )
                }
                AdminSwitchRow("Enable Elevator Game", "Show/hide live elevator rounds", config.elevatorEnabled) {
                    onSaveConfig(config.copy(elevatorEnabled = it), "Elevator ${if (it) "enabled" else "paused"}")
                }
            }
        }
    }

    AdminAllGamesManualDeck(
        config = config,
        canEditGlobalLimits = canEditGlobalLimits,
        onSaveConfig = onSaveConfig
    )
}

@Composable
private fun AdminUsersTab(
    users: List<UserProfile>,
    onAdjustBalance: (UserProfile, Double, String) -> Unit,
    onSetExactBalance: (UserProfile, Double, String) -> Unit,
    onToggleUserStatus: (UserProfile) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedUser by remember { mutableStateOf<UserProfile?>(null) }
    var setExactMode by remember { mutableStateOf(true) }
    var deltaText by remember { mutableStateOf("") }
    var reasonText by remember { mutableStateOf("") }

    val filtered = users.filter {
        search.isBlank() ||
            it.displayName.contains(search, ignoreCase = true) ||
            it.email.contains(search, ignoreCase = true) ||
            it.phoneNumber.contains(search) ||
            it.referralCode.contains(search, ignoreCase = true)
    }

    AdminSectionHeader(
        title = "Users & Wallet Balances (${users.size})",
        subtitle = "Combined Balance: ${formatPkr(users.sumOf { it.walletBalance })} • Search, inspect, set exact PKR, or suspend accounts."
    )
    AdminCard {
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Search, null, tint = AdminColors.BluePrimary)
            AdminInputField("Search by name, email, phone, or referral code", search, { search = it }, Modifier.weight(1f))
        }
    }

    if (filtered.isEmpty()) {
        AdminCard(modifier = Modifier.fillMaxWidth()) {
            Text("No matching users found.", color = AdminColors.TextMuted, modifier = Modifier.padding(16.dp))
        }
    } else {
        filtered.forEach { user ->
            AdminCard(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(user.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AdminColors.TextDark)
                            AdminStatusBadge(
                                user.accountStatus.uppercase(),
                                if (user.accountStatus == "active") AdminColors.Success else AdminColors.Danger,
                                if (user.accountStatus == "active") AdminColors.SuccessBg else AdminColors.DangerBg
                            )
                        }
                        Text(
                            "${user.email}${if (user.phoneNumber.isNotBlank()) " • ${user.countryCode}${user.phoneNumber}" else ""} • Code: ${user.referralCode.ifBlank { "—" }}",
                            fontSize = 10.sp,
                            color = AdminColors.TextMuted
                        )
                        Text(
                            "Deposited: ${formatPkr(user.totalDeposited)} • Won: ${formatPkr(user.totalWon)} • Wagered: ${formatPkr(user.totalWagered)}",
                            fontSize = 10.sp,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = AdminColors.TextBody
                        )
                    }
                    Text(formatPkr(user.walletBalance), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = AdminColors.BluePrimary)
                    AdminPrimaryButton(
                        text = "Set / Add",
                        onClick = { selectedUser = user; setExactMode = true; deltaText = ""; reasonText = "" }
                    )
                    OutlinedButton(
                        onClick = { onToggleUserStatus(user) },
                        border = BorderStroke(1.dp, if (user.accountStatus == "active") AdminColors.Danger else AdminColors.Success),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            if (user.accountStatus == "active") "Suspend" else "Activate",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (user.accountStatus == "active") AdminColors.Danger else AdminColors.Success
                        )
                    }
                }
            }
        }
    }

    selectedUser?.let { target ->
        AlertDialog(
            onDismissRequest = { selectedUser = null },
            containerColor = AdminColors.SurfaceWhite,
            title = { Text("Manage ${target.displayName}'s Balance", color = AdminColors.TextDark, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Current Wallet: ${formatPkr(target.walletBalance)}", color = AdminColors.TextBody, fontSize = 12.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = setExactMode,
                            onClick = { setExactMode = true },
                            label = { Text("Set Exact Balance", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.BluePrimary, selectedLabelColor = Color.White),
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                        FilterChip(
                            selected = !setExactMode,
                            onClick = { setExactMode = false },
                            label = { Text("Add / Deduct", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.BluePrimary, selectedLabelColor = Color.White),
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                    }
                    AdminInputField(
                        if (setExactMode) "Exact Amount to Show (e.g. 5000)" else "Amount (+500 or -200)",
                        deltaText,
                        { deltaText = it.filter { c -> c.isDigit() || c == '.' || (!setExactMode && c == '-') } },
                        Modifier.fillMaxWidth(),
                        keyboardType = KeyboardType.Number
                    )
                    AdminInputField("Reason / Audit Note", reasonText, { reasonText = it.take(120) }, Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                AdminPrimaryButton(
                    text = "APPLY",
                    containerColor = AdminColors.Success,
                    onClick = {
                        val value = deltaText.toDoubleOrNull()
                        if (value != null) {
                            if (setExactMode) onSetExactBalance(target, value, reasonText)
                            else if (value != 0.0) onAdjustBalance(target, value, reasonText)
                        }
                        selectedUser = null
                    }
                )
            },
            dismissButton = { TextButton(onClick = { selectedUser = null }) { Text("Cancel", color = AdminColors.TextMuted) } }
        )
    }
}

@Composable
private fun AdminRequestsTab(
    transactions: List<WalletTransaction>,
    onReviewTx: (WalletTransaction, Boolean, String) -> Unit
) {
    var statusFilter by remember { mutableStateOf("all") }
    val filtered = transactions.filter { statusFilter == "all" || it.status == statusFilter }

    AdminSectionHeader(title = "Deposit & Withdrawal Queue", subtitle = "Verify TRX IDs and approve or reject player payouts.")
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("all", "pending", "completed", "rejected").forEach { st ->
            FilterChip(
                selected = statusFilter == st,
                onClick = { statusFilter = st },
                label = { Text(st.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.BluePrimary, selectedLabelColor = Color.White),
                modifier = Modifier.height(48.dp)
            )
        }
    }

    if (filtered.isEmpty()) {
        AdminCard(modifier = Modifier.fillMaxWidth()) {
            Text("No transactions in this filter.", color = AdminColors.TextMuted, modifier = Modifier.padding(16.dp))
        }
        return
    }
    filtered.forEach { tx ->
        val isPending = tx.status == "pending"
        AdminCard(modifier = Modifier.fillMaxWidth(), borderColor = if (isPending) AdminColors.Warning else AdminColors.BorderLight) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1.3f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AdminStatusBadge(
                            tx.type.uppercase(),
                            if (tx.type == "deposit") AdminColors.Success else AdminColors.BluePrimary,
                            if (tx.type == "deposit") AdminColors.SuccessBg else AdminColors.BlueSoft
                        )
                        Text("${tx.method.uppercase()} • ${formatPkr(tx.amount)}", fontWeight = FontWeight.ExtraBold, color = AdminColors.TextDark, fontSize = 13.sp)
                    }
                    Text("${tx.userName} (${tx.userEmail})", fontSize = 11.sp, color = AdminColors.TextBody)
                    Text("Account: ${tx.accountTitle} • ${tx.accountNumber}", fontSize = 11.sp, color = AdminColors.TextDark)
                    if (tx.referenceId.isNotBlank()) {
                        Text("TRX ID: ${tx.referenceId}", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = AdminColors.BluePrimary, fontWeight = FontWeight.Bold)
                    }
                }
                if (isPending) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AdminPrimaryButton(
                            text = if (tx.type == "deposit") "Approve" else "Mark Paid",
                            containerColor = AdminColors.Success,
                            icon = Icons.Filled.Check,
                            onClick = { onReviewTx(tx, true, "Approved by Admin") }
                        )
                        OutlinedButton(
                            onClick = { onReviewTx(tx, false, "Rejected by Admin") },
                            border = BorderStroke(1.dp, AdminColors.Danger),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Filled.Close, null, tint = AdminColors.Danger, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reject", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AdminColors.Danger)
                        }
                    }
                } else {
                    AdminStatusBadge(
                        tx.status.uppercase(),
                        if (tx.status == "completed") AdminColors.Success else AdminColors.Danger,
                        if (tx.status == "completed") AdminColors.SuccessBg else AdminColors.DangerBg
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminAuditLogsTab(auditLogs: List<AdminAuditLog>) {
    AdminSectionHeader(title = "Enterprise Audit Trail (${auditLogs.size})", subtitle = "Immutable log of all admin actions, balance updates, and game controls.")
    if (auditLogs.isEmpty()) {
        AdminCard(modifier = Modifier.fillMaxWidth()) {
            Text("No audit entries yet.", color = AdminColors.TextMuted, modifier = Modifier.padding(16.dp))
        }
        return
    }
    auditLogs.forEach { log ->
        AdminCard(modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminStatusBadge(log.action.uppercase(), AdminColors.BlueDeep, AdminColors.SurfaceTint)
                Text(log.details, fontSize = 11.sp, color = AdminColors.TextBody, modifier = Modifier.weight(1f))
                if (log.amountDelta != 0.0) {
                    Text(
                        "${if (log.amountDelta > 0) "+" else ""}${formatPkr(log.amountDelta)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (log.amountDelta > 0) AdminColors.Success else AdminColors.Danger
                    )
                }
            }
        }
    }
}
