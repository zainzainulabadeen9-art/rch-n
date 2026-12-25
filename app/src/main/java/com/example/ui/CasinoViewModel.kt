package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminAuditLog
import com.example.data.AppConfig
import com.example.data.BetRecord
import com.example.data.CasinoRepository
import com.example.data.CrashEngine
import com.example.data.CrashRound
import com.example.data.DEFAULT_TOP_5_GAMES
import com.example.data.DynamicGameEntry
import com.example.data.GameType
import com.example.data.INITIAL_ADMIN_EMAIL
import com.example.data.LiveFeedItem
import com.example.data.LiveMatch
import com.example.data.LudoRoom
import com.example.data.MatchBet
import com.example.data.PaymentGatewayConfig
import com.example.data.StaffMember
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.formatPkr
import com.example.data.validateWalletAccount
import com.google.firebase.auth.FirebaseAuth
import kotlin.random.Random
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.exp
import kotlin.math.roundToLong

enum class CrashPhase { BREAK, FLYING, CRASHED, PAUSED }

data class CrashUiState(
    val phase: CrashPhase = CrashPhase.BREAK,
    val roundNumber: Long = 1042L,
    val countdownSeconds: Int = 10,
    val currentMultiplier: Double = 1.0,
    val targetCrashPoint: Double = 2.40,
    val lastRoundMode: String = "auto",
    val history: List<Double> = CrashEngine.initialHistory(),
    val liveFeed: List<LiveFeedItem> = CrashEngine.generateLiveLobbyFeed(1042L),
    val placedBetAmount: Double = 0.0,
    val autoCashoutTarget: Double? = null,
    val hasActiveBet: Boolean = false,
    val betQueuedForNextRound: Boolean = false,
    val queuedBetAmount: Double = 0.0,
    val queuedAutoTarget: Double? = null,
    val roundCashedOutAt: Double? = null,
    val roundPayout: Double = 0.0,
    val roundLost: Boolean = false
)

enum class ElevatorPhase { BOARDING, RISING, DROPPED, PAUSED, MANUAL_HOLD }

data class ElevatorUiState(
    val phase: ElevatorPhase = ElevatorPhase.BOARDING,
    val roundNumber: Long = 310L,
    val countdownSeconds: Int = 8,
    val currentFloor: Int = 1,
    val currentMultiplier: Double = 1.0,
    val targetDropMultiplier: Double = 2.60,
    val isManualMode: Boolean = false,
    val history: List<Double> = listOf(1.42, 3.18, 2.05, 6.40, 1.15, 2.94, 4.10, 1.68),
    val placedBetAmount: Double = 0.0,
    val autoCashoutTarget: Double? = null,
    val hasActiveBet: Boolean = false,
    val betQueuedForNextRound: Boolean = false,
    val queuedBetAmount: Double = 0.0,
    val queuedAutoTarget: Double? = null,
    val roundCashedOutAt: Double? = null,
    val roundPayout: Double = 0.0,
    val roundLost: Boolean = false
)

class CasinoViewModel(
    private val repository: CasinoRepository,
    private val auth: FirebaseAuth
) : ViewModel() {

    private val _currentUid = MutableStateFlow(auth.currentUser?.uid)
    val currentUid: StateFlow<String?> = _currentUid.asStateFlow()

    private val _isAdmin = MutableStateFlow(checkIsAdmin())
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _currentStaff = MutableStateFlow<StaffMember?>(null)
    val currentStaff: StateFlow<StaffMember?> = _currentStaff.asStateFlow()

    private val _isEmailVerified = MutableStateFlow(auth.currentUser?.isEmailVerified == true)
    val isEmailVerified: StateFlow<Boolean> = _isEmailVerified.asStateFlow()

    private val _userProfile = MutableStateFlow<UserProfile?>(null)
    val userProfile: StateFlow<UserProfile?> = _userProfile.asStateFlow()

    private val _appConfig = MutableStateFlow(AppConfig())
    val appConfig: StateFlow<AppConfig> = _appConfig.asStateFlow()

    private val _myTransactions = MutableStateFlow<List<WalletTransaction>>(emptyList())
    val myTransactions: StateFlow<List<WalletTransaction>> = _myTransactions.asStateFlow()

    private val _myBetHistory = MutableStateFlow<List<BetRecord>>(emptyList())
    val myBetHistory: StateFlow<List<BetRecord>> = _myBetHistory.asStateFlow()

    // Admin data streams
    private val _allUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val allUsers: StateFlow<List<UserProfile>> = _allUsers.asStateFlow()

    private val _allTransactions = MutableStateFlow<List<WalletTransaction>>(emptyList())
    val allTransactions: StateFlow<List<WalletTransaction>> = _allTransactions.asStateFlow()

    private val _auditLogs = MutableStateFlow<List<AdminAuditLog>>(emptyList())
    val auditLogs: StateFlow<List<AdminAuditLog>> = _auditLogs.asStateFlow()

    private val _gamesCatalog = MutableStateFlow(DEFAULT_TOP_5_GAMES)
    val gamesCatalog: StateFlow<List<DynamicGameEntry>> = _gamesCatalog.asStateFlow()

    private val _liveMatches = MutableStateFlow<List<LiveMatch>>(emptyList())
    val liveMatches: StateFlow<List<LiveMatch>> = _liveMatches.asStateFlow()

    private val _myMatchBets = MutableStateFlow<List<MatchBet>>(emptyList())
    val myMatchBets: StateFlow<List<MatchBet>> = _myMatchBets.asStateFlow()

    private val _allMatchBets = MutableStateFlow<List<MatchBet>>(emptyList())
    val allMatchBets: StateFlow<List<MatchBet>> = _allMatchBets.asStateFlow()

    private val _paymentGateways = MutableStateFlow<List<PaymentGatewayConfig>>(emptyList())
    val paymentGateways: StateFlow<List<PaymentGatewayConfig>> = _paymentGateways.asStateFlow()

    private val _staffMembers = MutableStateFlow<List<StaffMember>>(emptyList())
    val staffMembers: StateFlow<List<StaffMember>> = _staffMembers.asStateFlow()

    private val _crashState = MutableStateFlow(CrashUiState())
    val crashState: StateFlow<CrashUiState> = _crashState.asStateFlow()

    private val _elevatorState = MutableStateFlow(ElevatorUiState())
    val elevatorState: StateFlow<ElevatorUiState> = _elevatorState.asStateFlow()

    private val _activeLudoRoom = MutableStateFlow<LudoRoom?>(null)
    val activeLudoRoom: StateFlow<LudoRoom?> = _activeLudoRoom.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _authPromptVisible = MutableStateFlow(false)
    val authPromptVisible: StateFlow<Boolean> = _authPromptVisible.asStateFlow()

    private val _depositPromptVisible = MutableStateFlow(false)
    val depositPromptVisible: StateFlow<Boolean> = _depositPromptVisible.asStateFlow()

    private var userListenerJobs: List<Job> = emptyList()
    private var adminListenerJobs: List<Job> = emptyList()
    private var staffListenerJob: Job? = null
    private var staffRoleListenerJobs: List<Job> = emptyList()
    private var ludoRoomListenerJob: Job? = null
    private var lastForceTriggerId: Long = 0L
    private var lastElevatorDropId: Long = 0L
    private var ludoSettledRoomCode: String = ""
    private var started: Boolean = false
    @Volatile private var loopsActive: Boolean = false

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        val uid = user?.uid
        _currentUid.value = uid
        _isEmailVerified.value = user?.isEmailVerified == true
        val bootstrapAdmin = checkIsAdmin()
        _isAdmin.value = bootstrapAdmin
        if (uid.isNullOrBlank()) {
            stopAllListeners()
            _userProfile.value = null
            _currentStaff.value = null
            _staffMembers.value = emptyList()
            _myTransactions.value = emptyList()
            _myBetHistory.value = emptyList()
            _myMatchBets.value = emptyList()
            _allMatchBets.value = emptyList()
            _allUsers.value = emptyList()
            _allTransactions.value = emptyList()
            _auditLogs.value = emptyList()
            _gamesCatalog.value = DEFAULT_TOP_5_GAMES
        } else {
            viewModelScope.launch {
                repository.ensureUserProfile()
                    .onSuccess { profile -> _userProfile.value = profile }
                    .onFailure { err ->
                        Log.w(TAG, "Profile sync warning: ${err.message}")
                    }
            }
            startUserListeners(uid)
            if (bootstrapAdmin) {
                startAdminListeners(uid)
            } else {
                // Verify server-issued custom claim `admin == true` or `/admins/{uid}` registry
                viewModelScope.launch {
                    val claimAdmin = repository.checkIsAdminAsync()
                    if (claimAdmin && _currentUid.value == uid) {
                        _isAdmin.value = true
                        startAdminListeners(uid)
                    } else if (user.isEmailVerified && !user.email.isNullOrBlank()) {
                        startOwnStaffListener(uid, user.email!!)
                    }
                }
            }
        }
    }

    fun startIfNeeded() {
        if (started) return
        started = true
        auth.addAuthStateListener(authListener)
        startCrashLoop()
        startElevatorLoop()
    }

    fun setLoopsActive(active: Boolean) {
        loopsActive = active
    }

    private fun checkIsAdmin(): Boolean {
        val u = auth.currentUser ?: return false
        return u.isEmailVerified && u.email == INITIAL_ADMIN_EMAIL
    }

    private fun startUserListeners(uid: String) {
        userListenerJobs.forEach { it.cancel() }
        userListenerJobs = listOf(
            viewModelScope.launch {
                repository.observeUserProfile(uid)
                    .catch { handleStreamError("profile", it) }
                    .collect { profile -> _userProfile.value = profile }
            },
            viewModelScope.launch {
                repository.observeAppConfig(uid)
                    .catch { handleStreamError("config", it) }
                    .collect { cfg ->
                        if (cfg.crashForceTriggerId > lastForceTriggerId && lastForceTriggerId >= 0L) {
                            val wasInitialized = lastForceTriggerId > 0L
                            lastForceTriggerId = cfg.crashForceTriggerId
                            if (wasInitialized && _crashState.value.phase == CrashPhase.FLYING) {
                                _crashState.value = _crashState.value.copy(
                                    targetCrashPoint = _crashState.value.currentMultiplier,
                                    lastRoundMode = "manual"
                                )
                            }
                        } else if (lastForceTriggerId == 0L) {
                            lastForceTriggerId = cfg.crashForceTriggerId
                        }
                        if (cfg.elevatorForceDropId > lastElevatorDropId && lastElevatorDropId >= 0L) {
                            val wasInit = lastElevatorDropId > 0L
                            lastElevatorDropId = cfg.elevatorForceDropId
                            if (wasInit && _elevatorState.value.phase == ElevatorPhase.RISING) {
                                _elevatorState.value = _elevatorState.value.copy(
                                    targetDropMultiplier = _elevatorState.value.currentMultiplier
                                )
                            }
                        } else if (lastElevatorDropId == 0L) {
                            lastElevatorDropId = cfg.elevatorForceDropId
                        }
                        _elevatorState.value = _elevatorState.value.copy(
                            isManualMode = cfg.elevatorManualMode
                        )
                        _appConfig.value = cfg
                    }
            },
            viewModelScope.launch {
                repository.observeUserTransactions(uid)
                    .catch { handleStreamError("transactions", it) }
                    .collect { list -> _myTransactions.value = list }
            },
            viewModelScope.launch {
                repository.observeUserBetHistory(uid)
                    .catch { handleStreamError("bets", it) }
                    .collect { list -> _myBetHistory.value = list }
            },
            viewModelScope.launch {
                repository.observeCrashRounds(uid)
                    .catch { handleStreamError("crash_rounds", it) }
                    .collect { rounds: List<CrashRound> ->
                        if (rounds.isNotEmpty()) {
                            _crashState.value = _crashState.value.copy(
                                history = rounds.map { it.crashPoint }.take(16)
                            )
                        }
                    }
            },
            viewModelScope.launch {
                repository.observeGames(uid)
                    .catch { handleStreamError("games", it) }
                    .collect { _gamesCatalog.value = it }
            },
            viewModelScope.launch {
                repository.observeLiveMatches(uid)
                    .catch { handleStreamError("live_matches", it) }
                    .collect { _liveMatches.value = it }
            },
            viewModelScope.launch {
                repository.observeMyMatchBets(uid)
                    .catch { handleStreamError("my_match_bets", it) }
                    .collect { _myMatchBets.value = it }
            },
            viewModelScope.launch {
                repository.observePaymentGateways(uid)
                    .catch { handleStreamError("payment_gateways", it) }
                    .collect { _paymentGateways.value = it }
            }
        )
    }

    private fun startAdminListeners(adminUid: String) {
        staffListenerJob?.cancel()
        staffListenerJob = null
        staffRoleListenerJobs.forEach { it.cancel() }
        staffRoleListenerJobs = emptyList()
        adminListenerJobs.forEach { it.cancel() }
        adminListenerJobs = listOf(
            viewModelScope.launch {
                repository.observeAllUsers(adminUid)
                    .catch { handleStreamError("admin_users", it) }
                    .collect { _allUsers.value = it }
            },
            viewModelScope.launch {
                repository.observeAllTransactions(adminUid)
                    .catch { handleStreamError("admin_tx", it) }
                    .collect { _allTransactions.value = it }
            },
            viewModelScope.launch {
                repository.observeAuditLogs(adminUid)
                    .catch { handleStreamError("admin_logs", it) }
                    .collect { _auditLogs.value = it }
            },
            viewModelScope.launch {
                repository.observeAllMatchBets(adminUid)
                    .catch { handleStreamError("admin_match_bets", it) }
                    .collect { _allMatchBets.value = it }
            },
            viewModelScope.launch {
                repository.observeAllStaff(adminUid)
                    .catch { handleStreamError("admin_staff", it) }
                    .collect { _staffMembers.value = it }
            }
        )
    }

    private fun startOwnStaffListener(uid: String, email: String) {
        staffListenerJob?.cancel()
        staffListenerJob = viewModelScope.launch {
            repository.observeOwnStaffRecord(email)
                .catch { handleStreamError("own_staff", it) }
                .collect { staff ->
                    if (_currentUid.value != uid) return@collect
                    _currentStaff.value = staff
                    startStaffRoleListeners(uid, staff)
                }
        }
    }

    private fun startStaffRoleListeners(uid: String, staff: StaffMember?) {
        staffRoleListenerJobs.forEach { it.cancel() }
        staffRoleListenerJobs = emptyList()
        if (staff == null || !staff.active) {
            if (!_isAdmin.value) {
                _allTransactions.value = emptyList()
                _allMatchBets.value = emptyList()
            }
            return
        }
        staffRoleListenerJobs = when (staff.role) {
            "finance_viewer" -> listOf(
                viewModelScope.launch {
                    repository.observeAllTransactions(uid)
                        .catch { handleStreamError("staff_tx", it) }
                        .collect { _allTransactions.value = it }
                }
            )
            "match_operator" -> listOf(
                viewModelScope.launch {
                    repository.observeAllMatchBets(uid)
                        .catch { handleStreamError("staff_match_bets", it) }
                        .collect { _allMatchBets.value = it }
                }
            )
            else -> emptyList()
        }
    }

    private fun handleStreamError(label: String, error: Throwable) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        Log.w(TAG, "Stream [$label] error: ${(fsError ?: error).message}")
    }

    fun stopAllListeners() {
        userListenerJobs.forEach { it.cancel() }
        userListenerJobs = emptyList()
        adminListenerJobs.forEach { it.cancel() }
        adminListenerJobs = emptyList()
        staffListenerJob?.cancel()
        staffListenerJob = null
        staffRoleListenerJobs.forEach { it.cancel() }
        staffRoleListenerJobs = emptyList()
        ludoRoomListenerJob?.cancel()
        ludoRoomListenerJob = null
    }

    fun showAuthPrompt() {
        _authPromptVisible.value = true
    }

    fun dismissAuthPrompt() {
        _authPromptVisible.value = false
    }

    fun showDepositPrompt() {
        _depositPromptVisible.value = true
    }

    fun dismissDepositPrompt() {
        _depositPromptVisible.value = false
    }

    fun emitMessage(msg: String) {
        _toastMessage.tryEmit(msg)
    }

    // --- Live Crash Game Loop (10s break -> Flying -> Crash -> 10s break) ---
    private fun startCrashLoop() {
        viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                if (!loopsActive) {
                    delay(250L)
                    continue
                }
                val cfg = _appConfig.value
                if (cfg.crashPaused) {
                    _crashState.value = _crashState.value.copy(phase = CrashPhase.PAUSED)
                    delay(500L)
                    continue
                }

                // Manual Host Hold: wait until Admin clicks LAUNCH ROUND
                if (cfg.crashManualMode && !cfg.crashManualRunning) {
                    val queuedBet = _crashState.value.betQueuedForNextRound
                    val queuedAmt = _crashState.value.queuedBetAmount
                    val queuedAuto = _crashState.value.queuedAutoTarget
                    _crashState.value = _crashState.value.copy(
                        phase = CrashPhase.BREAK,
                        countdownSeconds = 0,
                        currentMultiplier = 1.0,
                        lastRoundMode = "manual",
                        hasActiveBet = queuedBet || _crashState.value.hasActiveBet,
                        placedBetAmount = if (queuedBet) queuedAmt else _crashState.value.placedBetAmount,
                        autoCashoutTarget = if (queuedBet) queuedAuto else _crashState.value.autoCashoutTarget,
                        betQueuedForNextRound = false,
                        queuedBetAmount = 0.0,
                        queuedAutoTarget = null,
                        roundCashedOutAt = null,
                        roundPayout = 0.0,
                        roundLost = false
                    )
                    delay(250L)
                    continue
                }

                // 1. 10-second break phase before takeoff (auto mode only)
                val nextRound = _crashState.value.roundNumber + 1L
                val initialFeed = CrashEngine.generateLiveLobbyFeed(nextRound, count = 10)
                val queuedBet = _crashState.value.betQueuedForNextRound
                val queuedAmt = _crashState.value.queuedBetAmount
                val queuedAuto = _crashState.value.queuedAutoTarget
                val isManualRun = cfg.crashManualMode

                if (!isManualRun) {
                    _crashState.value = _crashState.value.copy(
                        phase = CrashPhase.BREAK,
                        roundNumber = nextRound,
                        countdownSeconds = 10,
                        currentMultiplier = 1.0,
                        liveFeed = initialFeed,
                        hasActiveBet = queuedBet,
                        placedBetAmount = if (queuedBet) queuedAmt else 0.0,
                        autoCashoutTarget = if (queuedBet) queuedAuto else null,
                        betQueuedForNextRound = false,
                        queuedBetAmount = 0.0,
                        queuedAutoTarget = null,
                        roundCashedOutAt = null,
                        roundPayout = 0.0,
                        roundLost = false
                    )

                    for (sec in 10 downTo 1) {
                        if (_appConfig.value.crashPaused || _appConfig.value.crashManualMode) break
                        _crashState.value = _crashState.value.copy(countdownSeconds = sec)
                        delay(1000L)
                    }
                    if (_appConfig.value.crashPaused) continue
                    if (_appConfig.value.crashManualMode && !_appConfig.value.crashManualRunning) continue
                } else {
                    _crashState.value = _crashState.value.copy(
                        roundNumber = nextRound,
                        currentMultiplier = 1.0,
                        liveFeed = initialFeed,
                        lastRoundMode = "manual",
                        roundCashedOutAt = null,
                        roundPayout = 0.0,
                        roundLost = false
                    )
                }

                // 2. Determine crash point using 24-hour rotating pattern or admin override
                val activeCfg = _appConfig.value
                val (autoCrashPoint, autoMode) = CrashEngine.nextCrashPoint(
                    roundNumber = nextRound,
                    patternMode = activeCfg.crashPatternMode,
                    commissionPercent = activeCfg.commissionPercent,
                    manualTarget = activeCfg.crashManualTarget
                )
                val crashPoint = if (activeCfg.crashManualMode && activeCfg.crashManualTarget < 1.05) 99.0 else autoCrashPoint
                val mode = if (activeCfg.crashManualMode) "manual" else autoMode

                _crashState.value = _crashState.value.copy(
                    phase = CrashPhase.FLYING,
                    currentMultiplier = 1.0,
                    targetCrashPoint = crashPoint,
                    lastRoundMode = mode
                )

                val startMs = System.currentTimeMillis()
                var elapsedSec = 0.0
                var currentMult = 1.0

                while (isActive && !_appConfig.value.crashPaused) {
                    elapsedSec = (System.currentTimeMillis() - startMs) / 1000.0
                    currentMult = exp(elapsedSec * 0.14).coerceAtLeast(1.0)
                    val roundedMult = (currentMult * 100.0).roundToLong() / 100.0

                    // Check admin instant-crash override
                    val latestTarget = _crashState.value.targetCrashPoint
                    if (roundedMult >= latestTarget) {
                        currentMult = latestTarget
                        break
                    }

                    // Update simulated anonymized lobby cashouts dynamically
                    val updatedFeed = _crashState.value.liveFeed.mapIndexed { idx, item ->
                        if (item.cashoutMultiplier == null) {
                            val playerTarget = 1.25 + ((item.id.hashCode().let { if (it < 0) -it else it } % 480) / 100.0)
                            if (roundedMult >= playerTarget) {
                                val won = item.betAmount * playerTarget
                                item.copy(
                                    cashoutMultiplier = playerTarget,
                                    wonAmount = won
                                )
                            } else item
                        } else item
                    }

                    _crashState.value = _crashState.value.copy(
                        currentMultiplier = roundedMult,
                        liveFeed = updatedFeed
                    )

                    // Auto cashout for fixed bet mode
                    val activeBet = _crashState.value.hasActiveBet
                    val autoTarget = _crashState.value.autoCashoutTarget
                    if (activeBet && autoTarget != null && roundedMult >= autoTarget) {
                        cashOutCrash(autoTarget)
                    }

                    delay(60L)
                }

                // 3. Crashed!
                val crashedAt = ((currentMult * 100.0).roundToLong() / 100.0).coerceAtLeast(1.0)
                val hadUnclaimedBet = _crashState.value.hasActiveBet && _crashState.value.roundCashedOutAt == null
                val lostStake = _crashState.value.placedBetAmount

                val updatedFeedEnd = _crashState.value.liveFeed.map { item ->
                    if (item.cashoutMultiplier == null) item.copy(crashed = true) else item
                }
                val newHistory = (listOf(crashedAt) + _crashState.value.history).take(16)

                _crashState.value = _crashState.value.copy(
                    phase = CrashPhase.CRASHED,
                    currentMultiplier = crashedAt,
                    history = newHistory,
                    liveFeed = updatedFeedEnd,
                    hasActiveBet = false,
                    roundLost = hadUnclaimedBet
                )

                if (hadUnclaimedBet && lostStake > 0.0) {
                    settleGameplayRound(
                        game = GameType.CRASH,
                        betAmount = lostStake,
                        multiplier = 0.0,
                        outcome = "lost"
                    )
                }

                // Record round outcome if admin session active
                if (checkIsAdmin()) {
                    viewModelScope.launch {
                        repository.recordCrashRound(
                            roundNumber = nextRound,
                            crashPoint = crashedAt,
                            patternSlot = CrashEngine.current24HourSlot().toLong(),
                            mode = mode
                        )
                    }
                    // Reset one-shot manual target after applying it
                    if (_appConfig.value.crashManualTarget >= 1.01) {
                        viewModelScope.launch {
                            repository.saveAppConfig(_appConfig.value.copy(crashManualTarget = 0.0))
                        }
                    }
                }

                delay(3200L)
            }
        }
    }

    fun placeCrashBet(amount: Double, autoTarget: Double?) {
        if (!requireCanBet(amount)) return
        val phase = _crashState.value.phase
        if (phase == CrashPhase.BREAK) {
            if (_crashState.value.hasActiveBet) {
                emitMessage("Bet already placed for this round.")
                return
            }
            _crashState.value = _crashState.value.copy(
                hasActiveBet = true,
                placedBetAmount = amount,
                autoCashoutTarget = autoTarget,
                roundCashedOutAt = null,
                roundLost = false
            )
            emitMessage(
                if (autoTarget != null) "Auto bet ${formatPkr(amount)} @ ${"%.2fx".format(autoTarget)}"
                else "Manual bet ${formatPkr(amount)} locked!"
            )
        } else {
            _crashState.value = _crashState.value.copy(
                betQueuedForNextRound = true,
                queuedBetAmount = amount,
                queuedAutoTarget = autoTarget
            )
            emitMessage("Queued ${formatPkr(amount)} for next round.")
        }
    }

    fun cashOutCrash(overrideMult: Double? = null) {
        val state = _crashState.value
        if (!state.hasActiveBet || state.roundCashedOutAt != null || state.phase != CrashPhase.FLYING) {
            return
        }
        val mult = overrideMult ?: state.currentMultiplier
        val stake = state.placedBetAmount
        _crashState.value = state.copy(
            hasActiveBet = false,
            roundCashedOutAt = mult
        )
        viewModelScope.launch {
            val profile = _userProfile.value ?: return@launch
            repository.settleBet(
                game = GameType.CRASH,
                betAmount = stake,
                multiplier = mult,
                commissionPercent = _appConfig.value.commissionPercent,
                outcome = "cashed_out",
                displayName = profile.displayName
            ).onSuccess { (payout, _) ->
                _crashState.value = _crashState.value.copy(roundPayout = payout)
                emitMessage("Cashed out @ ${"%.2fx".format(mult)} • Won ${formatPkr(payout)}!")
            }.onFailure { err ->
                emitMessage(err.message ?: "Unable to settle cashout")
            }
        }
    }

    // --- Elevator Crash Loop (Auto mode OR Admin Manual Host Operate mode) ---
    private fun startElevatorLoop() {
        viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                if (!loopsActive) {
                    delay(250L)
                    continue
                }
                val cfg = _appConfig.value
                if (!cfg.elevatorEnabled) {
                    _elevatorState.value = _elevatorState.value.copy(phase = ElevatorPhase.PAUSED)
                    delay(500L)
                    continue
                }

                if (cfg.elevatorManualMode && !cfg.elevatorManualRunning) {
                    val queuedBet = _elevatorState.value.betQueuedForNextRound
                    val queuedAmt = _elevatorState.value.queuedBetAmount
                    val queuedAuto = _elevatorState.value.queuedAutoTarget
                    _elevatorState.value = _elevatorState.value.copy(
                        phase = ElevatorPhase.MANUAL_HOLD,
                        isManualMode = true,
                        currentFloor = 1,
                        currentMultiplier = 1.0,
                        hasActiveBet = queuedBet || _elevatorState.value.hasActiveBet,
                        placedBetAmount = if (queuedBet) queuedAmt else _elevatorState.value.placedBetAmount,
                        autoCashoutTarget = if (queuedBet) queuedAuto else _elevatorState.value.autoCashoutTarget,
                        betQueuedForNextRound = false,
                        queuedBetAmount = 0.0,
                        queuedAutoTarget = null,
                        roundCashedOutAt = null,
                        roundPayout = 0.0,
                        roundLost = false
                    )
                    delay(250L)
                    continue
                }

                val nextRound = _elevatorState.value.roundNumber + 1L
                val queuedBet = _elevatorState.value.betQueuedForNextRound
                val queuedAmt = _elevatorState.value.queuedBetAmount
                val queuedAuto = _elevatorState.value.queuedAutoTarget
                val manualRun = _appConfig.value.elevatorManualMode

                if (!manualRun) {
                    _elevatorState.value = _elevatorState.value.copy(
                        phase = ElevatorPhase.BOARDING,
                        roundNumber = nextRound,
                        countdownSeconds = 8,
                        currentFloor = 1,
                        currentMultiplier = 1.0,
                        isManualMode = false,
                        hasActiveBet = queuedBet,
                        placedBetAmount = if (queuedBet) queuedAmt else 0.0,
                        autoCashoutTarget = if (queuedBet) queuedAuto else null,
                        betQueuedForNextRound = false,
                        queuedBetAmount = 0.0,
                        queuedAutoTarget = null,
                        roundCashedOutAt = null,
                        roundPayout = 0.0,
                        roundLost = false
                    )
                    for (sec in 8 downTo 1) {
                        if (!_appConfig.value.elevatorEnabled || _appConfig.value.elevatorManualMode) break
                        _elevatorState.value = _elevatorState.value.copy(countdownSeconds = sec)
                        delay(1000L)
                    }
                    if (!_appConfig.value.elevatorEnabled) continue
                    if (_appConfig.value.elevatorManualMode && !_appConfig.value.elevatorManualRunning) continue
                } else {
                    _elevatorState.value = _elevatorState.value.copy(
                        roundNumber = nextRound,
                        currentFloor = 1,
                        currentMultiplier = 1.0,
                        isManualMode = true,
                        roundCashedOutAt = null,
                        roundPayout = 0.0,
                        roundLost = false
                    )
                }

                val liveCfg = _appConfig.value
                val (dropMult, _) = CrashEngine.nextCrashPoint(
                    roundNumber = nextRound + 500L,
                    patternMode = liveCfg.crashPatternMode,
                    commissionPercent = liveCfg.commissionPercent,
                    manualTarget = if (liveCfg.elevatorManualTarget >= 1.05) liveCfg.elevatorManualTarget else 0.0
                )
                val targetDrop = if (liveCfg.elevatorManualMode && liveCfg.elevatorManualTarget < 1.05) {
                    99.0
                } else {
                    dropMult.coerceAtMost(60.0)
                }

                _elevatorState.value = _elevatorState.value.copy(
                    phase = ElevatorPhase.RISING,
                    currentFloor = 1,
                    currentMultiplier = 1.0,
                    targetDropMultiplier = targetDrop
                )

                val startMs = System.currentTimeMillis()
                var currentMult = 1.0
                while (isActive && _appConfig.value.elevatorEnabled) {
                    val elapsedSec = (System.currentTimeMillis() - startMs) / 1000.0
                    currentMult = exp(elapsedSec * 0.125).coerceAtLeast(1.0)
                    val rounded = (currentMult * 100.0).roundToLong() / 100.0
                    val floor = (1 + ((rounded - 1.0) * 6.5).toInt()).coerceIn(1, 50)

                    val latestTarget = _elevatorState.value.targetDropMultiplier
                    if (rounded >= latestTarget || (_appConfig.value.elevatorManualMode && !_appConfig.value.elevatorManualRunning)) {
                        currentMult = rounded.coerceAtMost(latestTarget)
                        break
                    }

                    _elevatorState.value = _elevatorState.value.copy(
                        currentMultiplier = rounded,
                        currentFloor = floor
                    )

                    val activeBet = _elevatorState.value.hasActiveBet
                    val autoTarget = _elevatorState.value.autoCashoutTarget
                    if (activeBet && autoTarget != null && rounded >= autoTarget) {
                        cashOutElevator(autoTarget)
                    }
                    delay(65L)
                }

                val droppedAt = ((currentMult * 100.0).roundToLong() / 100.0).coerceAtLeast(1.0)
                val lostBet = _elevatorState.value.hasActiveBet && _elevatorState.value.roundCashedOutAt == null
                val lostStake = _elevatorState.value.placedBetAmount
                val newHist = (listOf(droppedAt) + _elevatorState.value.history).take(14)

                _elevatorState.value = _elevatorState.value.copy(
                    phase = ElevatorPhase.DROPPED,
                    currentMultiplier = droppedAt,
                    history = newHist,
                    hasActiveBet = false,
                    roundLost = lostBet
                )

                if (lostBet && lostStake > 0.0) {
                    settleGameplayRound(
                        game = GameType.ELEVATOR,
                        betAmount = lostStake,
                        multiplier = 0.0,
                        outcome = "lost"
                    )
                }

                if (checkIsAdmin() && _appConfig.value.elevatorManualMode && _appConfig.value.elevatorManualRunning) {
                    viewModelScope.launch {
                        repository.saveAppConfig(
                            _appConfig.value.copy(elevatorManualRunning = false)
                        )
                    }
                }
                delay(2800L)
            }
        }
    }

    fun placeElevatorBet(amount: Double, autoTarget: Double?) {
        if (!requireCanBet(amount)) return
        val phase = _elevatorState.value.phase
        if (phase == ElevatorPhase.BOARDING || phase == ElevatorPhase.MANUAL_HOLD) {
            if (_elevatorState.value.hasActiveBet) {
                emitMessage("Elevator bet already placed for this lift.")
                return
            }
            _elevatorState.value = _elevatorState.value.copy(
                hasActiveBet = true,
                placedBetAmount = amount,
                autoCashoutTarget = autoTarget,
                roundCashedOutAt = null,
                roundLost = false
            )
            emitMessage("Elevator bet ${formatPkr(amount)} locked!")
        } else {
            _elevatorState.value = _elevatorState.value.copy(
                betQueuedForNextRound = true,
                queuedBetAmount = amount,
                queuedAutoTarget = autoTarget
            )
            emitMessage("Queued ${formatPkr(amount)} for next lift.")
        }
    }

    fun cashOutElevator(overrideMult: Double? = null) {
        val state = _elevatorState.value
        if (!state.hasActiveBet || state.roundCashedOutAt != null || state.phase != ElevatorPhase.RISING) return
        val mult = overrideMult ?: state.currentMultiplier
        val stake = state.placedBetAmount
        _elevatorState.value = state.copy(hasActiveBet = false, roundCashedOutAt = mult)
        viewModelScope.launch {
            val profile = _userProfile.value ?: return@launch
            repository.settleBet(
                game = GameType.ELEVATOR,
                betAmount = stake,
                multiplier = mult,
                commissionPercent = _appConfig.value.commissionPercent,
                outcome = "cashed_out",
                displayName = profile.displayName
            ).onSuccess { (payout, _) ->
                _elevatorState.value = _elevatorState.value.copy(roundPayout = payout)
                emitMessage("Elevator cashout @ ${"%.2fx".format(mult)} • Won ${formatPkr(payout)}!")
            }.onFailure { err ->
                emitMessage(err.message ?: "Elevator cashout failed")
            }
        }
    }

    // --- Ludo Private Rooms (Firestore multiplayer) ---
    fun createLudoRoom(stake: Double) {
        if (stake > 0.0 && !requireCanBet(stake)) return
        if (_currentUid.value.isNullOrBlank()) {
            showAuthPrompt()
            return
        }
        val profile = _userProfile.value ?: return
        viewModelScope.launch {
            repository.createLudoRoom(stake, profile.displayName)
                .onSuccess { room ->
                    ludoSettledRoomCode = ""
                    _activeLudoRoom.value = room
                    subscribeToLudoRoom(room.roomCode)
                    emitMessage("Room ${room.roomCode} created! Share code with friend.")
                }
                .onFailure { emitMessage(it.message ?: "Could not create room") }
        }
    }

    fun joinLudoRoom(code: String) {
        if (_currentUid.value.isNullOrBlank()) {
            showAuthPrompt()
            return
        }
        val profile = _userProfile.value ?: return
        viewModelScope.launch {
            repository.joinLudoRoom(code, profile.displayName)
                .onSuccess { room ->
                    if (room.stake > 0.0 && !requireCanBet(room.stake)) return@onSuccess
                    ludoSettledRoomCode = ""
                    _activeLudoRoom.value = room
                    subscribeToLudoRoom(room.roomCode)
                    emitMessage("Joined Ludo room ${room.roomCode}!")
                }
                .onFailure { emitMessage(it.message ?: "Could not join room") }
        }
    }

    private fun subscribeToLudoRoom(roomCode: String) {
        val uid = _currentUid.value ?: return
        ludoRoomListenerJob?.cancel()
        ludoRoomListenerJob = viewModelScope.launch {
            repository.observeLudoRoom(roomCode, uid)
                .catch { handleStreamError("ludo_room", it) }
                .collect { room ->
                    _activeLudoRoom.value = room
                    if (room != null && room.status == "finished" && room.stake > 0.0 && ludoSettledRoomCode != room.roomCode) {
                        ludoSettledRoomCode = room.roomCode
                        if (room.winnerUid == uid) {
                            settleGameplayRound(GameType.LUDO, room.stake, 1.95, "won") { payout ->
                                emitMessage("You won Ludo Room! +${formatPkr(payout)}")
                            }
                        } else {
                            settleGameplayRound(GameType.LUDO, room.stake, 0.0, "lost")
                        }
                    }
                }
        }
    }

    fun rollLudoRoomMove() {
        val room = _activeLudoRoom.value ?: return
        val uid = _currentUid.value ?: return
        if (room.status != "active" || room.turnUid != uid) {
            emitMessage("Wait for your turn.")
            return
        }
        val dice = Random.nextInt(1, 7).toLong()
        val isHost = room.hostUid == uid
        val oldPos = if (isHost) room.hostPos else room.guestPos
        val nextPos = if (oldPos + dice <= 56L) oldPos + dice else oldPos
        val newHostPos = if (isHost) nextPos else room.hostPos
        val newGuestPos = if (isHost) room.guestPos else nextPos
        val finished = nextPos == 56L
        val winnerUid = if (finished) uid else ""
        val nextTurn = when {
            finished -> uid
            dice == 6L -> uid
            isHost -> room.guestUid
            else -> room.hostUid
        }
        viewModelScope.launch {
            repository.updateLudoRoomMove(
                roomCode = room.roomCode,
                newHostPos = newHostPos,
                newGuestPos = newGuestPos,
                lastDice = dice,
                nextTurnUid = nextTurn,
                finished = finished,
                winnerUid = winnerUid
            ).onFailure { emitMessage(it.message ?: "Move sync failed") }
        }
    }

    fun leaveLudoRoom() {
        val room = _activeLudoRoom.value
        val uid = _currentUid.value
        ludoRoomListenerJob?.cancel()
        ludoRoomListenerJob = null
        _activeLudoRoom.value = null
        if (room != null && uid == room.hostUid && room.status == "waiting") {
            viewModelScope.launch { repository.deleteLudoRoom(room.roomCode) }
        }
    }

    fun requireCanBet(amount: Double): Boolean {
        if (_currentUid.value.isNullOrBlank()) {
            showAuthPrompt()
            return false
        }
        val profile = _userProfile.value
        if (profile == null || profile.accountStatus != "active") {
            emitMessage("Account unavailable for wagering.")
            return false
        }
        val cfg = _appConfig.value
        if (amount < cfg.minBet) {
            emitMessage("Minimum bet is ${formatPkr(cfg.minBet)}")
            return false
        }
        if (amount > cfg.maxBet) {
            emitMessage("Maximum bet is ${formatPkr(cfg.maxBet)}")
            return false
        }
        if (profile.walletBalance < amount) {
            showDepositPrompt()
            return false
        }
        return true
    }

    fun settleGameplayRound(
        game: GameType,
        betAmount: Double,
        multiplier: Double,
        outcome: String,
        onSettled: ((Double) -> Unit)? = null
    ) {
        val profile = _userProfile.value ?: return
        viewModelScope.launch {
            repository.settleBet(
                game = game,
                betAmount = betAmount,
                multiplier = multiplier,
                commissionPercent = _appConfig.value.commissionPercent,
                outcome = outcome,
                displayName = profile.displayName
            ).onSuccess { (payout, _) ->
                onSettled?.invoke(payout)
            }.onFailure { err ->
                emitMessage(err.message ?: "Bet settlement failed")
            }
        }
    }

    // --- Wallet Actions ---
    fun submitWalletRequest(
        type: String,
        method: String,
        amount: Double,
        accountNumber: String,
        accountTitle: String,
        referenceId: String,
        onSuccess: () -> Unit
    ) {
        if (_currentUid.value.isNullOrBlank()) {
            showAuthPrompt()
            return
        }
        val profile = _userProfile.value ?: run {
            emitMessage("Loading your wallet profile...")
            return
        }
        val cfg = _appConfig.value
        if (type == "deposit" && !cfg.depositsEnabled) {
            emitMessage("Deposits are temporarily paused by admin.")
            return
        }
        if (type == "withdrawal" && !cfg.withdrawalsEnabled) {
            emitMessage("Withdrawals are temporarily paused by admin.")
            return
        }
        if (type == "deposit" && cfg.requireConfiguredGateway && !cfg.hasConfiguredGateway()) {
            emitMessage("Deposits are locked until Admin configures EasyPaisa, JazzCash, Paykassma, or QR code.")
            return
        }
        val validationError = validateWalletAccount(method, accountNumber, accountTitle)
        if (validationError != null) {
            emitMessage(validationError)
            return
        }
        if (type == "deposit" && amount < cfg.minDeposit) {
            emitMessage("Minimum deposit is ${formatPkr(cfg.minDeposit)}")
            return
        }
        if (type == "withdrawal" && amount < cfg.minWithdraw) {
            emitMessage("Minimum withdrawal is ${formatPkr(cfg.minWithdraw)}")
            return
        }
        if (type == "withdrawal" && amount > profile.walletBalance) {
            emitMessage("Insufficient balance for this withdrawal.")
            return
        }
        viewModelScope.launch {
            repository.submitWalletRequest(
                type = type,
                method = method,
                amount = amount,
                accountNumber = accountNumber,
                accountTitle = accountTitle,
                referenceId = referenceId,
                profile = profile
            ).onSuccess {
                emitMessage(
                    if (type == "deposit") "Deposit request submitted for verification!"
                    else "Withdrawal request submitted. Awaiting approval."
                )
                onSuccess()
            }.onFailure { err ->
                emitMessage(err.message ?: "Could not submit request")
            }
        }
    }

    // --- Admin & Staff Actions ---
    private fun canOperateGames(): Boolean =
        _isAdmin.value || (_currentStaff.value?.active == true && _currentStaff.value?.role == "game_host")

    fun adminSaveConfig(newConfig: AppConfig, message: String = "Settings saved") {
        if (!canOperateGames()) {
            emitMessage("You do not have permission to update game settings.")
            return
        }
        viewModelScope.launch {
            repository.saveAppConfig(newConfig)
                .onSuccess { emitMessage(message) }
                .onFailure { emitMessage(it.message ?: "Failed to save settings") }
        }
    }

    fun adminForceCrashNow() {
        val nextTrigger = _appConfig.value.crashForceTriggerId + 1L
        adminSaveConfig(
            _appConfig.value.copy(
                crashForceTriggerId = nextTrigger,
                crashManualRunning = false
            ),
            "Manual crash / brake signal sent!"
        )
        if (_crashState.value.phase == CrashPhase.FLYING) {
            _crashState.value = _crashState.value.copy(
                targetCrashPoint = _crashState.value.currentMultiplier,
                lastRoundMode = "manual"
            )
        }
    }

    fun adminSetCrashMode(manualMode: Boolean) {
        adminSaveConfig(
            _appConfig.value.copy(
                crashManualMode = manualMode,
                crashManualRunning = false
            ),
            if (manualMode) "Sky Crash switched to Manual Host mode" else "Sky Crash switched to Auto mode"
        )
    }

    fun adminStartManualCrash(targetMultiplier: Double = 0.0) {
        adminSaveConfig(
            _appConfig.value.copy(
                crashManualMode = true,
                crashManualRunning = true,
                crashManualTarget = targetMultiplier.coerceIn(0.0, 1000.0)
            ),
            if (targetMultiplier >= 1.05) "Manual Sky Crash launched (Stop @ ${"%.2fx".format(targetMultiplier)})"
            else "Manual Sky Crash launched! Press Brake to stop."
        )
    }

    fun adminSetElevatorMode(manualMode: Boolean) {
        adminSaveConfig(
            _appConfig.value.copy(
                elevatorManualMode = manualMode,
                elevatorManualRunning = false
            ),
            if (manualMode) "Elevator switched to Manual Host mode" else "Elevator switched to Auto mode"
        )
    }

    fun adminStartManualElevator(targetMultiplier: Double = 0.0) {
        adminSaveConfig(
            _appConfig.value.copy(
                elevatorManualMode = true,
                elevatorManualRunning = true,
                elevatorManualTarget = targetMultiplier.coerceIn(0.0, 500.0)
            ),
            "Manual Elevator lift started!"
        )
    }

    fun adminDropElevatorNow() {
        val nextDrop = _appConfig.value.elevatorForceDropId + 1L
        adminSaveConfig(
            _appConfig.value.copy(
                elevatorForceDropId = nextDrop,
                elevatorManualRunning = false
            ),
            "Manual Elevator DROP signal sent!"
        )
        if (_elevatorState.value.phase == ElevatorPhase.RISING) {
            _elevatorState.value = _elevatorState.value.copy(
                targetDropMultiplier = _elevatorState.value.currentMultiplier
            )
        }
    }

    fun adminReviewRequest(tx: WalletTransaction, approve: Boolean, note: String) {
        viewModelScope.launch {
            repository.reviewWalletTransaction(tx, approve, note)
                .onSuccess {
                    emitMessage(if (approve) "Request approved & balance updated!" else "Request rejected.")
                }
                .onFailure { emitMessage(it.message ?: "Action failed") }
        }
    }

    fun adminAdjustBalance(user: UserProfile, delta: Double, reason: String) {
        viewModelScope.launch {
            repository.adminAdjustUserBalance(user, delta, reason)
                .onSuccess {
                    emitMessage("Updated ${user.displayName}'s balance (${if (delta >= 0) "+" else ""}${formatPkr(delta)})")
                }
                .onFailure { emitMessage(it.message ?: "Failed to adjust balance") }
        }
    }

    fun adminToggleStatus(user: UserProfile) {
        viewModelScope.launch {
            repository.adminToggleUserStatus(user)
                .onSuccess { emitMessage("Updated account status for ${user.displayName}") }
                .onFailure { emitMessage(it.message ?: "Status update failed") }
        }
    }

    fun updateProfileDetails(
        firstName: String,
        lastName: String,
        countryCode: String,
        phoneNumber: String,
        onDone: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.updateUserProfileDetails(firstName, lastName, countryCode, phoneNumber)
                .onSuccess {
                    emitMessage("Account profile updated!")
                    onDone(true)
                }
                .onFailure { err ->
                    emitMessage(err.message ?: "Failed to update profile")
                    onDone(false)
                }
        }
    }

    fun sendEmailVerification() {
        viewModelScope.launch {
            repository.sendEmailVerificationLink()
                .onSuccess {
                    val alreadyVerified = auth.currentUser?.isEmailVerified == true
                    _isEmailVerified.value = alreadyVerified
                    emitMessage(
                        if (alreadyVerified) "Email is already verified."
                        else "Verification link sent to ${auth.currentUser?.email.orEmpty()}."
                    )
                }
                .onFailure { err ->
                    emitMessage(err.message ?: "Could not send verification email.")
                }
        }
    }

    fun refreshEmailVerification() {
        viewModelScope.launch {
            repository.refreshEmailVerification()
                .onSuccess { verified ->
                    _isEmailVerified.value = verified
                    if (verified) {
                        val claimAdmin = repository.checkIsAdminAsync()
                        _isAdmin.value = claimAdmin
                        val uid = _currentUid.value
                        val email = auth.currentUser?.email
                        if (claimAdmin && !uid.isNullOrBlank()) {
                            startAdminListeners(uid)
                        } else if (!uid.isNullOrBlank() && !email.isNullOrBlank()) {
                            startOwnStaffListener(uid, email)
                        }
                        emitMessage("Email verified!")
                    } else {
                        emitMessage("Email not verified yet. Open the link in your inbox.")
                    }
                }
                .onFailure { err ->
                    emitMessage(err.message ?: "Could not refresh verification status.")
                }
        }
    }

    fun adminSetExactBalance(user: UserProfile, exactAmount: Double, reason: String) {
        viewModelScope.launch {
            repository.adminSetExactUserBalance(user, exactAmount, reason)
                .onSuccess {
                    emitMessage("Set ${user.displayName}'s balance to ${formatPkr(exactAmount)}")
                }
                .onFailure { emitMessage(it.message ?: "Failed to set balance") }
        }
    }

    fun adminSaveGame(game: DynamicGameEntry) {
        viewModelScope.launch {
            repository.adminSaveGame(game)
                .onSuccess { emitMessage("Game '${game.title}' saved to Lobby!") }
                .onFailure { emitMessage(it.message ?: "Failed to save game") }
        }
    }

    fun adminDeleteGame(gameId: String) {
        viewModelScope.launch {
            repository.adminDeleteGame(gameId)
                .onSuccess { emitMessage("Game removed from Lobby.") }
                .onFailure { emitMessage(it.message ?: "Failed to remove game") }
        }
    }

    fun adminSeedTop5Games() {
        viewModelScope.launch {
            repository.adminSeedTop5Games()
                .onSuccess { emitMessage("Top 5 Pakistan-trending games restored!") }
                .onFailure { emitMessage(it.message ?: "Could not seed games") }
        }
    }

    fun adminSaveLiveMatch(match: LiveMatch, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.adminSaveLiveMatch(match)
                .onSuccess {
                    emitMessage("Match '${match.title}' updated!")
                    onDone(true)
                }
                .onFailure {
                    emitMessage(it.message ?: "Failed to save match")
                    onDone(false)
                }
        }
    }

    fun adminDeleteLiveMatch(matchId: String) {
        viewModelScope.launch {
            repository.adminDeleteLiveMatch(matchId)
                .onSuccess { emitMessage("Match deleted.") }
                .onFailure { emitMessage(it.message ?: "Delete failed") }
        }
    }

    fun adminSettleMatch(match: LiveMatch, winner: String) {
        viewModelScope.launch {
            repository.adminSettleMatch(match, winner)
                .onSuccess { count ->
                    val label = if (winner == "cancelled") "refunded" else "settled ($winner)"
                    emitMessage("${match.title} $label • $count bets processed!")
                }
                .onFailure { emitMessage(it.message ?: "Settlement failed") }
        }
    }

    fun placeMatchBet(match: LiveMatch, selectedTeam: String, betAmount: Double, onDone: (Boolean) -> Unit = {}) {
        if (!requireCanBet(betAmount)) {
            onDone(false)
            return
        }
        val profile = _userProfile.value ?: return
        viewModelScope.launch {
            repository.placeMatchBet(match, selectedTeam, betAmount, profile)
                .onSuccess {
                    val teamName = if (selectedTeam == "team_a") match.teamA else match.teamB
                    emitMessage("Bet placed: ${formatPkr(betAmount)} on $teamName!")
                    onDone(true)
                }
                .onFailure {
                    emitMessage(it.message ?: "Failed to place match bet")
                    onDone(false)
                }
        }
    }

    fun adminSavePaymentGateway(gateway: PaymentGatewayConfig, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.adminSavePaymentGateway(gateway)
                .onSuccess {
                    emitMessage("Gateway '${gateway.name}' saved!")
                    onDone(true)
                }
                .onFailure {
                    emitMessage(it.message ?: "Failed to save gateway")
                    onDone(false)
                }
        }
    }

    fun adminDeletePaymentGateway(gatewayId: String) {
        viewModelScope.launch {
            repository.adminDeletePaymentGateway(gatewayId)
                .onSuccess { emitMessage("Payment gateway removed.") }
                .onFailure { emitMessage(it.message ?: "Delete failed") }
        }
    }

    fun linkReferralCode(code: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.linkReferralCode(code)
                .onSuccess {
                    emitMessage("Referral code linked!")
                    onDone(true)
                }
                .onFailure {
                    emitMessage(it.message ?: "Invalid referral code")
                    onDone(false)
                }
        }
    }

    fun adminCreditReferralOrBonus(user: UserProfile, amount: Double, isReferral: Boolean, reason: String) {
        viewModelScope.launch {
            repository.adminCreditReferralOrBonus(user, amount, isReferral, reason)
                .onSuccess {
                    emitMessage(
                        if (isReferral) "Credited ${formatPkr(amount)} referral reward to ${user.displayName}"
                        else "Credited ${formatPkr(amount)} welcome bonus to ${user.displayName}"
                    )
                }
                .onFailure { emitMessage(it.message ?: "Credit failed") }
        }
    }

    fun adminSaveStaffMember(member: StaffMember, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.adminSaveStaffMember(member)
                .onSuccess {
                    emitMessage("Staff access updated for ${member.email}")
                    onDone(true)
                }
                .onFailure {
                    emitMessage(it.message ?: "Failed to save staff member")
                    onDone(false)
                }
        }
    }

    fun adminDeleteStaffMember(staffEmail: String) {
        viewModelScope.launch {
            repository.adminDeleteStaffMember(staffEmail)
                .onSuccess { emitMessage("Staff access removed for $staffEmail") }
                .onFailure { emitMessage(it.message ?: "Failed to remove staff member") }
        }
    }

    fun staffUpdateMatchCamera(
        matchId: String,
        streamUrl: String,
        cameraSourceType: String,
        cameraLabel: String,
        onDone: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.staffUpdateMatchCamera(matchId, streamUrl, cameraSourceType, cameraLabel)
                .onSuccess {
                    emitMessage("Camera feed updated!")
                    onDone(true)
                }
                .onFailure {
                    emitMessage(it.message ?: "Failed to update camera feed")
                    onDone(false)
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authListener)
        stopAllListeners()
    }

    private companion object {
        const val TAG = "CasinoViewModel"
    }
}
