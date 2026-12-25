package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppScreen
import com.example.data.CasinoRepository
import com.example.data.GameType
import com.example.data.attemptAutoSignIn
import com.example.ui.CasinoViewModel
import com.example.ui.components.DepositRequiredDialog
import com.example.ui.components.OfflineBlockingOverlay
import com.example.ui.components.rememberOnlineState
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChickenRoadScreen
import com.example.ui.screens.CoinFlipScreen
import com.example.ui.screens.CrashGameScreen
import com.example.ui.screens.DragonTigerScreen
import com.example.ui.screens.ElevatorCrashScreen
import com.example.ui.screens.FortuneWheelScreen
import com.example.ui.screens.LiveMatchesScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.LuckyDiceScreen
import com.example.ui.screens.LudoArenaScreen
import com.example.ui.screens.PlinkoDropScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RoyalMinesScreen
import com.example.ui.screens.RoyalSlotsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TeenPattiScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.RealCasinoHubTheme
import com.example.ui.theme.TextMuted
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RealCasinoHubTheme {
                RealCasinoHubApp()
            }
        }
    }
}

@Composable
private fun RealCasinoHubApp() {
    val vm: CasinoViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                CasinoViewModel(
                    repository = CasinoRepository(app),
                    auth = Firebase.auth
                )
            }
        }
    )

    val currentUid by vm.currentUid.collectAsStateWithLifecycle()
    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val currentStaff by vm.currentStaff.collectAsStateWithLifecycle()
    val isEmailVerified by vm.isEmailVerified.collectAsStateWithLifecycle()
    val profile by vm.userProfile.collectAsStateWithLifecycle()
    val appConfig by vm.appConfig.collectAsStateWithLifecycle()
    val crashState by vm.crashState.collectAsStateWithLifecycle()
    val elevatorState by vm.elevatorState.collectAsStateWithLifecycle()
    val activeLudoRoom by vm.activeLudoRoom.collectAsStateWithLifecycle()
    val gamesCatalog by vm.gamesCatalog.collectAsStateWithLifecycle()
    val liveMatches by vm.liveMatches.collectAsStateWithLifecycle()
    val myMatchBets by vm.myMatchBets.collectAsStateWithLifecycle()
    val allMatchBets by vm.allMatchBets.collectAsStateWithLifecycle()
    val paymentGateways by vm.paymentGateways.collectAsStateWithLifecycle()
    val staffMembers by vm.staffMembers.collectAsStateWithLifecycle()
    val myTransactions by vm.myTransactions.collectAsStateWithLifecycle()
    val myBets by vm.myBetHistory.collectAsStateWithLifecycle()
    val allUsers by vm.allUsers.collectAsStateWithLifecycle()
    val allTransactions by vm.allTransactions.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val authPromptVisible by vm.authPromptVisible.collectAsStateWithLifecycle()
    val depositPromptVisible by vm.depositPromptVisible.collectAsStateWithLifecycle()

    var currentScreen by remember { mutableStateOf(AppScreen.SPLASH) }
    var splashCompleted by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val (isOnline, retryNetwork) = rememberOnlineState()
    val activeStaffRole = currentStaff?.takeIf { it.active }?.role
    val hasConsoleAccess = isAdmin || !activeStaffRole.isNullOrBlank()

    // Defer Firebase Auth listener, Firestore streams, and simulation loops until after frame 1
    // so VRI[MainActivity] finishes its SurfaceSyncGroup transaction well within 1000ms.
    LaunchedEffect(Unit) {
        withFrameNanos { }
        vm.startIfNeeded()
    }

    // Keep rapid crash/elevator loops active only when online and a screen displaying them is visible.
    LaunchedEffect(currentScreen, isOnline) {
        vm.setLoopsActive(
            isOnline && (
                currentScreen == AppScreen.LOBBY ||
                    currentScreen == AppScreen.CRASH ||
                    currentScreen == AppScreen.ELEVATOR ||
                    currentScreen == AppScreen.ADMIN
                )
        )
    }

    // Run silent Credential Manager auto sign-in only after Splash completes so its binder IPC
    // never races with the initial sensorLandscape window sync.
    LaunchedEffect(splashCompleted) {
        if (splashCompleted && Firebase.auth.currentUser == null) {
            withFrameNanos { }
            val credentialManager = CredentialManager.create(context)
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    if (currentScreen == AppScreen.AUTH) {
                        currentScreen = AppScreen.LOBBY
                    }
                },
                onUnauthenticated = {},
                scope = this
            )
        }
    }

    LaunchedEffect(authPromptVisible) {
        if (authPromptVisible) {
            vm.dismissAuthPrompt()
            currentScreen = AppScreen.AUTH
        }
    }

    LaunchedEffect(Unit) {
        vm.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val isSignedIn = !currentUid.isNullOrBlank()
    val balance = profile?.walletBalance ?: 0.0

    val showNavRail = currentScreen in listOf(
        AppScreen.LOBBY,
        AppScreen.WALLET,
        AppScreen.PROFILE
    )

    Scaffold(
        containerColor = DeepObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showNavRail) {
                NavigationRail(
                    containerColor = Color(0xFF140729),
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(Color(0xFF140729))
                ) {
                    val railColors = NavigationRailItemDefaults.colors(
                        selectedIconColor = DeepObsidian,
                        selectedTextColor = GoldBright,
                        indicatorColor = GoldPrimary,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted
                    )
                    NavigationRailItem(
                        selected = currentScreen == AppScreen.LOBBY,
                        onClick = { currentScreen = AppScreen.LOBBY },
                        icon = { Icon(if (currentScreen == AppScreen.LOBBY) Icons.Filled.Home else Icons.Outlined.Home, contentDescription = "Lobby") },
                        label = { Text("Lobby", fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_lobby")
                    )
                    NavigationRailItem(
                        selected = currentScreen == AppScreen.LIVE_MATCHES,
                        onClick = { currentScreen = AppScreen.LIVE_MATCHES },
                        icon = { Icon(Icons.Filled.LiveTv, contentDescription = "Matches") },
                        label = { Text("Matches", fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_matches")
                    )
                    NavigationRailItem(
                        selected = currentScreen == AppScreen.WALLET,
                        onClick = { currentScreen = AppScreen.WALLET },
                        icon = { Icon(if (currentScreen == AppScreen.WALLET) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet, contentDescription = "Wallet") },
                        label = { Text("Wallet", fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_wallet")
                    )
                    NavigationRailItem(
                        selected = currentScreen == AppScreen.PROFILE,
                        onClick = { currentScreen = AppScreen.PROFILE },
                        icon = { Icon(if (currentScreen == AppScreen.PROFILE) Icons.Filled.Person else Icons.Outlined.Person, contentDescription = "Profile") },
                        label = { Text("Profile", fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_profile")
                    )
                    if (isSignedIn && hasConsoleAccess) {
                        NavigationRailItem(
                            selected = currentScreen == AppScreen.ADMIN,
                            onClick = { currentScreen = AppScreen.ADMIN },
                            icon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = if (isAdmin) "Admin" else "Staff") },
                            label = { Text(if (isAdmin) "Admin" else "Staff", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                            colors = railColors,
                            modifier = Modifier.testTag("nav_admin")
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                when (currentScreen) {
                    AppScreen.SPLASH -> SplashScreen(
                        onFinish = {
                            splashCompleted = true
                            currentScreen = if (Firebase.auth.currentUser != null) AppScreen.LOBBY else AppScreen.AUTH
                        }
                    )

                    AppScreen.AUTH -> AuthScreen(
                        onSignedIn = { draft ->
                            if (draft != null && draft.firstName.isNotBlank() && draft.lastName.isNotBlank()) {
                                vm.updateProfileDetails(draft.firstName, draft.lastName, draft.countryCode, draft.phoneNumber)
                            }
                            vm.emitMessage("Welcome to Real Casino Hub!")
                            currentScreen = AppScreen.LOBBY
                        },
                        onContinueGuest = { currentScreen = AppScreen.LOBBY },
                        onError = { msg -> vm.emitMessage(msg) }
                    )

                    AppScreen.LOBBY -> LobbyScreen(
                        isSignedIn = isSignedIn,
                        balance = balance,
                        gamesCatalog = gamesCatalog,
                        liveMatches = liveMatches,
                        crashState = crashState,
                        onOpenGame = { game ->
                            currentScreen = when (game) {
                                GameType.CRASH -> AppScreen.CRASH
                                GameType.ELEVATOR -> AppScreen.ELEVATOR
                                GameType.CHICKEN -> AppScreen.CHICKEN
                                GameType.LUDO -> AppScreen.LUDO
                                GameType.SLOTS -> AppScreen.SLOTS
                                GameType.TEEN_PATTI -> AppScreen.TEEN_PATTI
                                GameType.DRAGON_TIGER -> AppScreen.DRAGON_TIGER
                                GameType.DICE -> AppScreen.DICE
                                GameType.PLINKO -> AppScreen.PLINKO
                                GameType.MINES -> AppScreen.MINES
                                GameType.WHEEL -> AppScreen.WHEEL
                                GameType.COIN_FLIP -> AppScreen.COIN_FLIP
                            }
                        },
                        onOpenLiveMatches = { currentScreen = AppScreen.LIVE_MATCHES },
                        onOpenWallet = { currentScreen = AppScreen.WALLET },
                        onSignInClick = { currentScreen = AppScreen.AUTH },
                        onLogoClick = {
                            if (isSignedIn && hasConsoleAccess) {
                                currentScreen = AppScreen.ADMIN
                            }
                        }
                    )

                    AppScreen.LIVE_MATCHES -> LiveMatchesScreen(
                        isSignedIn = isSignedIn,
                        balance = balance,
                        appConfig = appConfig,
                        matches = liveMatches,
                        myMatchBets = myMatchBets,
                        onPlaceBet = { match, team, stake, onDone ->
                            vm.placeMatchBet(match, team, stake, onDone)
                        },
                        onBack = { currentScreen = AppScreen.LOBBY },
                        onWalletClick = { currentScreen = AppScreen.WALLET }
                    )

                    AppScreen.CRASH -> CrashGameScreen(
                        isSignedIn = isSignedIn,
                        balance = balance,
                        appConfig = appConfig,
                        crashState = crashState,
                        onPlaceBet = { amt, auto -> vm.placeCrashBet(amt, auto) },
                        onCashOut = { vm.cashOutCrash() },
                        onBack = { currentScreen = AppScreen.LOBBY },
                        onWalletClick = { currentScreen = AppScreen.WALLET }
                    )

                    AppScreen.ELEVATOR -> ElevatorCrashScreen(
                        isSignedIn = isSignedIn,
                        balance = balance,
                        appConfig = appConfig,
                        elevatorState = elevatorState,
                        onPlaceBet = { amt, auto -> vm.placeElevatorBet(amt, auto) },
                        onCashOut = { vm.cashOutElevator() },
                        onBack = { currentScreen = AppScreen.LOBBY },
                        onWalletClick = { currentScreen = AppScreen.WALLET }
                    )

                    AppScreen.CHICKEN -> ChickenRoadScreen(
                        isSignedIn = isSignedIn,
                        balance = balance,
                        appConfig = appConfig,
                        onCheckCanBet = { vm.requireCanBet(it) },
                        onSettleRound = { bet, mult, outcome, onDone ->
                            vm.settleGameplayRound(GameType.CHICKEN, bet, mult, outcome, onDone)
                        },
                        onBack = { currentScreen = AppScreen.LOBBY },
                        onWalletClick = { currentScreen = AppScreen.WALLET }
                    )

                    AppScreen.LUDO -> LudoArenaScreen(
                        isSignedIn = isSignedIn,
                        currentUid = currentUid,
                        balance = balance,
                        appConfig = appConfig,
                        activeRoom = activeLudoRoom,
                        onCheckCanBet = { vm.requireCanBet(it) },
                        onSettleRound = { bet, mult, outcome, onDone ->
                            vm.settleGameplayRound(GameType.LUDO, bet, mult, outcome, onDone)
                        },
                        onCreateRoom = { vm.createLudoRoom(it) },
                        onJoinRoom = { vm.joinLudoRoom(it) },
                        onRollRoomMove = { vm.rollLudoRoomMove() },
                        onLeaveRoom = { vm.leaveLudoRoom() },
                        onBack = { currentScreen = AppScreen.LOBBY },
                        onWalletClick = { currentScreen = AppScreen.WALLET }
                    )

                    AppScreen.SLOTS -> RoyalSlotsScreen(
                        isSignedIn = isSignedIn,
                        balance = balance,
                        appConfig = appConfig,
                        onCheckCanBet = { vm.requireCanBet(it) },
                        onSettleRound = { bet, mult, outcome, onDone ->
                            vm.settleGameplayRound(GameType.SLOTS, bet, mult, outcome, onDone)
                        },
                        onBack = { currentScreen = AppScreen.LOBBY },
                        onWalletClick = { currentScreen = AppScreen.WALLET }
                    )

                    AppScreen.TEEN_PATTI -> TeenPattiScreen(
                        isSignedIn = isSignedIn,
                        balance = balance,
                        appConfig = appConfig,
                        onCheckCanBet = { vm.requireCanBet(it) },
                        onSettleRound = { bet, mult, outcome, onDone ->
                            vm.settleGameplayRound(GameType.TEEN_PATTI, bet, mult, outcome, onDone)
                        },
                        onBack = { currentScreen = AppScreen.LOBBY },
                        onWalletClick = { currentScreen = AppScreen.WALLET }
                    )

                    AppScreen.DRAGON_TIGER -> DragonTigerScreen(
                        isSignedIn = isSignedIn,
                        balance = balance,
                        appConfig = appConfig,
                        onCheckCanBet = { vm.requireCanBet(it) },
                        onSettleRound = { bet, mult, outcome, onDone ->
                            vm.settleGameplayRound(GameType.DRAGON_TIGER, bet, mult, outcome, onDone)
                        },
                        onBack = { currentScreen = AppScreen.LOBBY },
                        onWalletClick = { currentScreen = AppScreen.WALLET }
                    )

                    AppScreen.DICE -> LuckyDiceScreen(
                        isSignedIn = isSignedIn,
                        balance = balance,
                        appConfig = appConfig,
                        onCheckCanBet = { vm.requireCanBet(it) },
                        onSettleRound = { bet, mult, outcome, onDone ->
                            vm.settleGameplayRound(GameType.DICE, bet, mult, outcome, onDone)
                        },
                        onBack = { currentScreen = AppScreen.LOBBY },
                        onWalletClick = { currentScreen = AppScreen.WALLET }
                    )

                    AppScreen.PLINKO -> PlinkoDropScreen(
                        isSignedIn = isSignedIn,
                        balance = balance,
                        appConfig = appConfig,
                        onCheckCanBet = { vm.requireCanBet(it) },
                        onSettleRound = { bet, mult, outcome, onDone ->
                            vm.settleGameplayRound(GameType.PLINKO, bet, mult, outcome, onDone)
                        },
                        onBack = { currentScreen = AppScreen.LOBBY },
                        onWalletClick = { currentScreen = AppScreen.WALLET }
                    )

                    AppScreen.MINES -> RoyalMinesScreen(
                        isSignedIn = isSignedIn,
                        balance = balance,
                        appConfig = appConfig,
                        onCheckCanBet = { vm.requireCanBet(it) },
                        onSettleRound = { bet, mult, outcome, onDone ->
                            vm.settleGameplayRound(GameType.MINES, bet, mult, outcome, onDone)
                        },
                        onBack = { currentScreen = AppScreen.LOBBY },
                        onWalletClick = { currentScreen = AppScreen.WALLET }
                    )

                    AppScreen.WHEEL -> FortuneWheelScreen(
                        isSignedIn = isSignedIn,
                        balance = balance,
                        appConfig = appConfig,
                        onCheckCanBet = { vm.requireCanBet(it) },
                        onSettleRound = { bet, mult, outcome, onDone ->
                            vm.settleGameplayRound(GameType.WHEEL, bet, mult, outcome, onDone)
                        },
                        onBack = { currentScreen = AppScreen.LOBBY },
                        onWalletClick = { currentScreen = AppScreen.WALLET }
                    )

                    AppScreen.COIN_FLIP -> CoinFlipScreen(
                        isSignedIn = isSignedIn,
                        balance = balance,
                        appConfig = appConfig,
                        onCheckCanBet = { vm.requireCanBet(it) },
                        onSettleRound = { bet, mult, outcome, onDone ->
                            vm.settleGameplayRound(GameType.COIN_FLIP, bet, mult, outcome, onDone)
                        },
                        onBack = { currentScreen = AppScreen.LOBBY },
                        onWalletClick = { currentScreen = AppScreen.WALLET }
                    )

                    AppScreen.WALLET -> WalletScreen(
                        isSignedIn = isSignedIn,
                        profile = profile,
                        appConfig = appConfig,
                        transactions = myTransactions,
                        onSignInClick = { currentScreen = AppScreen.AUTH },
                        onSubmitRequest = { type, method, amt, accNum, accTitle, refId, onDone ->
                            vm.submitWalletRequest(type, method, amt, accNum, accTitle, refId, onDone)
                        },
                        onCopyToast = { vm.emitMessage(it) }
                    )

                    AppScreen.PROFILE -> ProfileScreen(
                        isSignedIn = isSignedIn,
                        isAdmin = isAdmin,
                        staffRole = activeStaffRole,
                        isEmailVerified = isEmailVerified,
                        profile = profile,
                        betHistory = myBets,
                        onSignInClick = { currentScreen = AppScreen.AUTH },
                        onSignedOut = {
                            vm.emitMessage("Signed out safely.")
                            currentScreen = AppScreen.AUTH
                        },
                        onHiddenAdminUnlock = {
                            if (hasConsoleAccess) currentScreen = AppScreen.ADMIN
                        },
                        onSaveProfileDetails = { first, last, code, phone, onDone ->
                            vm.updateProfileDetails(first, last, code, phone, onDone)
                        },
                        onSendVerificationEmail = { vm.sendEmailVerification() },
                        onRefreshVerification = { vm.refreshEmailVerification() },
                        onLinkReferralCode = { code, cb -> vm.linkReferralCode(code, cb) },
                        onCopyToast = { vm.emitMessage(it) }
                    )

                    AppScreen.ADMIN -> {
                        if (hasConsoleAccess) {
                            AdminDashboardScreen(
                                appConfig = appConfig,
                                crashState = crashState,
                                elevatorState = elevatorState,
                                users = allUsers,
                                transactions = allTransactions,
                                auditLogs = auditLogs,
                                gamesCatalog = gamesCatalog,
                                liveMatches = liveMatches,
                                allMatchBets = allMatchBets,
                                paymentGateways = paymentGateways,
                                staffMembers = staffMembers,
                                isFullAdmin = isAdmin,
                                activeStaffRole = activeStaffRole,
                                onSaveConfig = { cfg, msg -> vm.adminSaveConfig(cfg, msg) },
                                onSetCrashMode = { vm.adminSetCrashMode(it) },
                                onStartManualCrash = { vm.adminStartManualCrash(it) },
                                onForceCrashNow = { vm.adminForceCrashNow() },
                                onSetElevatorMode = { vm.adminSetElevatorMode(it) },
                                onStartManualElevator = { vm.adminStartManualElevator(it) },
                                onDropElevatorNow = { vm.adminDropElevatorNow() },
                                onReviewTx = { tx, approve, note -> vm.adminReviewRequest(tx, approve, note) },
                                onAdjustBalance = { u, delta, reason -> vm.adminAdjustBalance(u, delta, reason) },
                                onSetExactBalance = { u, exact, reason -> vm.adminSetExactBalance(u, exact, reason) },
                                onToggleUserStatus = { u -> vm.adminToggleStatus(u) },
                                onCreditReferralOrBonus = { u, amt, isRef, reason -> vm.adminCreditReferralOrBonus(u, amt, isRef, reason) },
                                onSaveGame = { g -> vm.adminSaveGame(g) },
                                onDeleteGame = { id -> vm.adminDeleteGame(id) },
                                onSeedTop5Games = { vm.adminSeedTop5Games() },
                                onSaveLiveMatch = { m, cb -> vm.adminSaveLiveMatch(m, cb) },
                                onCameraUpdate = { matchId, url, source, label, cb ->
                                    vm.staffUpdateMatchCamera(matchId, url, source, label, cb)
                                },
                                onDeleteLiveMatch = { id -> vm.adminDeleteLiveMatch(id) },
                                onSettleMatch = { m, w -> vm.adminSettleMatch(m, w) },
                                onSavePaymentGateway = { gw, cb -> vm.adminSavePaymentGateway(gw, cb) },
                                onDeletePaymentGateway = { id -> vm.adminDeletePaymentGateway(id) },
                                onSaveStaffMember = { staff, cb -> vm.adminSaveStaffMember(staff, cb) },
                                onDeleteStaffMember = { email -> vm.adminDeleteStaffMember(email) },
                                onBack = { currentScreen = AppScreen.PROFILE }
                            )
                        } else {
                            currentScreen = AppScreen.LOBBY
                        }
                    }
                }
            }
        }
    }

    if (depositPromptVisible) {
        DepositRequiredDialog(
            minDeposit = appConfig.minDeposit,
            onDismiss = { vm.dismissDepositPrompt() },
            onGoToDeposit = {
                vm.dismissDepositPrompt()
                currentScreen = AppScreen.WALLET
            }
        )
    }

    if (!isOnline) {
        OfflineBlockingOverlay(onRetry = retryNetwork)
    }
}
