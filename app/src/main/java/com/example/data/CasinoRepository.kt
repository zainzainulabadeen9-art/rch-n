package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.memoryCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CasinoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        createOnlineOnlyFirestore(context)
    )

    companion object {
        private fun createOnlineOnlyFirestore(context: Context): FirebaseFirestore {
            val db = FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
            // Enforce online-only operation by disabling persistent on-disk offline cache.
            runCatching {
                db.firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(memoryCacheSettings {})
                }
            }
            return db
        }
    }

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        require(!uid.isNullOrBlank()) { "Please sign in with Google first." }
        return uid
    }

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email == INITIAL_ADMIN_EMAIL
    }

    /**
     * Checks all three authoritative admin signals:
     * 1) Firebase Auth custom claim `admin == true`
     * 2) `/admins/{uid}` registry document existence
     * 3) Verified bootstrap owner email
     */
    suspend fun checkIsAdminAsync(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.isEmailVerified && user.email == INITIAL_ADMIN_EMAIL) return true
        return try {
            val tokenResult = user.getIdToken(false).await()
            val hasAdminClaim = tokenResult.claims["admin"] as? Boolean == true
            if (hasAdminClaim) return true
            val adminSnap = db.collection("admins").document(user.uid).get().await()
            adminSnap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun ensureUserProfile(): Result<UserProfile> {
        var docPath = "users/unknown"
        return try {
            val user = auth.currentUser ?: error("User must be signed in")
            val uid = user.uid
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val profile = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: error("Failed to parse profile")
                Result.success(profile)
            } else {
                val displayName = (user.displayName ?: user.email?.substringBefore("@") ?: "Player")
                    .trim().take(60).ifBlank { "Player" }
                val parts = displayName.split(Regex("\\s+")).filter { it.isNotBlank() }
                val firstName = parts.firstOrNull().orEmpty().take(40)
                val lastName = if (parts.size > 1) parts.drop(1).joinToString(" ").take(40) else ""
                val email = (user.email ?: "player@unknown.local").trim().take(120)
                val isVerified = user.isEmailVerified
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "firstName" to firstName,
                    "lastName" to lastName,
                    "phoneNumber" to "",
                    "countryCode" to "+92",
                    "email" to email,
                    "emailVerified" to isVerified,
                    "phoneVerified" to false,
                    "role" to "player",
                    "walletBalance" to 0.0,
                    "totalDeposited" to 0.0,
                    "totalWithdrawn" to 0.0,
                    "totalWagered" to 0.0,
                    "totalWon" to 0.0,
                    "accountStatus" to "active",
                    "referralCode" to generateReferralCode(uid),
                    "referredByCode" to "",
                    "referralCount" to 0L,
                    "referralEarnings" to 0.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(
                    UserProfile(
                        id = uid,
                        userId = uid,
                        displayName = displayName,
                        firstName = firstName,
                        lastName = lastName,
                        phoneNumber = "",
                        countryCode = "+92",
                        email = email,
                        emailVerified = isVerified,
                        phoneVerified = false,
                        role = "player",
                        walletBalance = 0.0,
                        accountStatus = "active",
                        referralCode = generateReferralCode(uid)
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfileDetails(
        firstName: String,
        lastName: String,
        countryCode: String,
        phoneNumber: String
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val error = validateProfileDetails(firstName, lastName, countryCode, phoneNumber)
            require(error == null) { error ?: "Invalid profile details" }
            val cleanFirst = firstName.trim().take(40)
            val cleanLast = lastName.trim().take(40)
            val cleanFull = "$cleanFirst $cleanLast".trim().take(60)
            val cleanCode = countryCode.trim().take(6)
            val cleanPhone = phoneNumber.filter { it.isDigit() }.take(15)
            db.collection("users").document(uid).update(
                mapOf(
                    "firstName" to cleanFirst,
                    "lastName" to cleanLast,
                    "displayName" to cleanFull,
                    "countryCode" to cleanCode,
                    "phoneNumber" to cleanPhone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendEmailVerificationLink(): Result<Unit> {
        return try {
            val user = auth.currentUser ?: error("Please sign in first.")
            if (user.isEmailVerified) {
                return Result.success(Unit)
            }
            user.sendEmailVerification().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun refreshEmailVerification(): Result<Boolean> {
        return try {
            val user = auth.currentUser ?: error("Please sign in first.")
            user.reload().await()
            val refreshed = auth.currentUser?.isEmailVerified == true
            if (refreshed) {
                // Force token refresh so Firestore rules see email_verified == true
                auth.currentUser?.getIdToken(true)?.await()
                db.collection("users").document(user.uid).update(
                    mapOf(
                        "emailVerified" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.GET, "users/$userId", userId)
                throw error
            }

    fun observeAppConfig(userId: String): Flow<AppConfig> =
        db.collection("app_config").document("main")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(
                        AppConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: AppConfig()
                } else {
                    AppConfig()
                }
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.GET, "app_config/main", userId)
                throw error
            }

    fun observeUserTransactions(userId: String): Flow<List<WalletTransaction>> =
        db.collection("wallet_transactions")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    WalletTransaction::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logIfActiveFirestoreError(
                    error,
                    OperationType.LIST,
                    "wallet_transactions",
                    userId
                )
                throw error
            }

    fun observeUserBetHistory(userId: String): Flow<List<BetRecord>> =
        db.collection("bet_history")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    BetRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }.take(50)
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.LIST, "bet_history", userId)
                throw error
            }

    fun observeCrashRounds(userId: String): Flow<List<CrashRound>> =
        db.collection("crash_rounds")
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    CrashRound::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }.take(25)
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.LIST, "crash_rounds", userId)
                throw error
            }

    // --- Admin Streams ---
    fun observeAllUsers(adminUid: String): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.walletBalance }
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.LIST, "users", adminUid)
                throw error
            }

    fun observeAllTransactions(adminUid: String): Flow<List<WalletTransaction>> =
        db.collection("wallet_transactions")
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    WalletTransaction::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedWith(
                    compareBy<WalletTransaction> {
                        when (it.status) {
                            "pending" -> 0
                            "completed" -> 1
                            else -> 2
                        }
                    }.thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                )
            }
            .catch { error ->
                logIfActiveFirestoreError(
                    error,
                    OperationType.LIST,
                    "wallet_transactions",
                    adminUid
                )
                throw error
            }

    fun observeAuditLogs(adminUid: String): Flow<List<AdminAuditLog>> =
        db.collection("admin_audit_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    AdminAuditLog::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }.take(40)
            }
            .catch { error ->
                logIfActiveFirestoreError(
                    error,
                    OperationType.LIST,
                    "admin_audit_logs",
                    adminUid
                )
                throw error
            }

    // --- Player Mutations ---
    suspend fun submitWalletRequest(
        type: String,
        method: String,
        amount: Double,
        accountNumber: String,
        accountTitle: String,
        referenceId: String,
        profile: UserProfile
    ): Result<Unit> {
        val docRef = db.collection("wallet_transactions").document()
        return try {
            val uid = requireUserId()
            require(type in listOf("deposit", "withdrawal")) { "Invalid request type" }
            require(method in listOf("easypaisa", "jazzcash", "paykassma")) { "Invalid method" }
            require(amount > 0.0 && amount <= 5_000_000.0) { "Amount out of range" }
            val cleanNumber = accountNumber.trim().take(40)
            val cleanTitle = accountTitle.trim().take(80)
            val validationError = validateWalletAccount(method, cleanNumber, cleanTitle)
            require(validationError == null) { validationError ?: "Invalid account details" }
            if (type == "withdrawal") {
                require(amount <= profile.walletBalance) { "Insufficient wallet balance" }
            }
            val payload = mapOf(
                "userId" to uid,
                "userEmail" to profile.email.ifBlank { auth.currentUser?.email ?: "player@unknown" }
                    .take(120),
                "userName" to profile.displayName.ifBlank { "Player" }.take(60),
                "type" to type,
                "method" to method,
                "amount" to amount,
                "accountNumber" to cleanNumber,
                "accountTitle" to cleanTitle,
                "referenceId" to referenceId.trim().take(80),
                "status" to "pending",
                "adminNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun settleBet(
        game: GameType,
        betAmount: Double,
        multiplier: Double,
        commissionPercent: Double,
        outcome: String,
        displayName: String
    ): Result<Pair<Double, Double>> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            require(betAmount > 0.0) { "Bet amount must be positive" }
            val safeCommissionPct = commissionPercent.coerceIn(0.0, 50.0)
            val grossWin = if (outcome == "lost") 0.0 else betAmount * multiplier
            val commission = if (outcome == "lost") {
                betAmount * (safeCommissionPct / 100.0)
            } else {
                (grossWin - betAmount).coerceAtLeast(0.0) * (safeCommissionPct / 100.0)
            }
            val netPayout = (grossWin - commission).coerceAtLeast(0.0)
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val betRef = db.collection("bet_history").document()

            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val currentBalance = snap.getDouble("walletBalance") ?: 0.0
                val status = snap.getString("accountStatus") ?: "active"
                check(status == "active") { "Account is suspended." }
                check(currentBalance + 0.001 >= betAmount) { "Insufficient balance. Please deposit first." }
                val newBalance = (currentBalance - betAmount + netPayout).coerceAtLeast(0.0)
                val newWagered = (snap.getDouble("totalWagered") ?: 0.0) + betAmount
                val newWon = (snap.getDouble("totalWon") ?: 0.0) + netPayout
                tx.update(
                    userRef,
                    mapOf(
                        "walletBalance" to newBalance,
                        "totalWagered" to newWagered,
                        "totalWon" to newWon,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    betRef,
                    mapOf(
                        "userId" to uid,
                        "maskedPlayer" to maskPlayerName(displayName, uid).take(30),
                        "game" to game.id,
                        "betAmount" to betAmount,
                        "multiplier" to multiplier.coerceIn(0.0, 10000.0),
                        "payout" to netPayout,
                        "commission" to commission.coerceAtLeast(0.0),
                        "outcome" to outcome,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(netPayout to commission)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Admin Mutations ---
    suspend fun saveAppConfig(config: AppConfig): Result<Unit> {
        val docRef = db.collection("app_config").document("main")
        return try {
            val adminUid = requireUserId()
            val safePattern = config.crashPatternMode.takeIf {
                it in listOf("balanced", "high_volatility", "low_risk")
            } ?: "balanced"
            val payload = mapOf<String, Any>(
                "commissionPercent" to config.commissionPercent.coerceIn(0.0, 50.0),
                "minBet" to config.minBet.coerceIn(1.0, 100_000.0),
                "maxBet" to config.maxBet.coerceAtLeast(config.minBet).coerceAtMost(10_000_000.0),
                "minDeposit" to config.minDeposit.coerceIn(10.0, 1_000_000.0),
                "minWithdraw" to config.minWithdraw.coerceIn(10.0, 1_000_000.0),
                "depositsEnabled" to config.depositsEnabled,
                "withdrawalsEnabled" to config.withdrawalsEnabled,
                "crashEnabled" to config.crashEnabled,
                "elevatorEnabled" to config.elevatorEnabled,
                "chickenEnabled" to config.chickenEnabled,
                "ludoEnabled" to config.ludoEnabled,
                "slotsEnabled" to config.slotsEnabled,
                "teenPattiEnabled" to config.teenPattiEnabled,
                "dragonTigerEnabled" to config.dragonTigerEnabled,
                "plinkoEnabled" to config.plinkoEnabled,
                "minesEnabled" to config.minesEnabled,
                "diceEnabled" to config.diceEnabled,
                "wheelEnabled" to config.wheelEnabled,
                "coinFlipEnabled" to config.coinFlipEnabled,
                "crashPatternMode" to safePattern,
                "crashPaused" to config.crashPaused,
                "crashManualMode" to config.crashManualMode,
                "crashManualRunning" to config.crashManualRunning,
                "crashManualTarget" to config.crashManualTarget.coerceIn(0.0, 1000.0),
                "crashForceTriggerId" to config.crashForceTriggerId.coerceAtLeast(0L),
                "elevatorManualMode" to config.elevatorManualMode,
                "elevatorManualRunning" to config.elevatorManualRunning,
                "elevatorManualTarget" to config.elevatorManualTarget.coerceIn(0.0, 500.0),
                "elevatorForceDropId" to config.elevatorForceDropId.coerceAtLeast(0L),
                "houseEdgeChicken" to config.houseEdgeChicken.coerceIn(0.0, 50.0),
                "welcomeBonusEnabled" to config.welcomeBonusEnabled,
                "welcomeBonusAmount" to config.welcomeBonusAmount.coerceIn(0.0, 100_000.0),
                "referralEnabled" to config.referralEnabled,
                "referralCommissionPercent" to config.referralCommissionPercent.coerceIn(0.0, 50.0),
                "referralFixedBonus" to config.referralFixedBonus.coerceIn(0.0, 100_000.0),
                "referralMinDeposit" to config.referralMinDeposit.coerceIn(0.0, 1_000_000.0),
                "easypaisaNumber" to config.easypaisaNumber.trim().take(30),
                "easypaisaTitle" to config.easypaisaTitle.trim().take(80),
                "jazzcashNumber" to config.jazzcashNumber.trim().take(30),
                "jazzcashTitle" to config.jazzcashTitle.trim().take(80),
                "paykassmaMerchantId" to config.paykassmaMerchantId.trim().take(120),
                "paykassmaApiBaseUrl" to config.paykassmaApiBaseUrl.trim().take(250),
                "paykassmaWebhookUrl" to config.paykassmaWebhookUrl.trim().take(250),
                "paykassmaSandboxMode" to config.paykassmaSandboxMode,
                "paykassmaEnabled" to config.paykassmaEnabled,
                "qrPayload" to config.qrPayload.trim().take(500),
                "requireConfiguredGateway" to config.requireConfiguredGateway,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            writeAuditLog(adminUid, "update_config", "", "Updated platform settings", 0.0)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun reviewWalletTransaction(
        txItem: WalletTransaction,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val txRef = db.collection("wallet_transactions").document(txItem.id)
        return try {
            val adminUid = requireUserId()
            require(txItem.id.isNotBlank()) { "Transaction ID missing" }
            val userRef = db.collection("users").document(txItem.userId)
            val newStatus = if (approve) "completed" else "rejected"
            val noteClean = adminNote.trim().take(250)
            var delta = 0.0

            db.runTransaction { tr ->
                val txSnap = tr.get(txRef)
                val currentStatus = txSnap.getString("status") ?: ""
                check(currentStatus == "pending") { "Request already processed." }
                val userSnap = tr.get(userRef)
                val currentBal = userSnap.getDouble("walletBalance") ?: 0.0
                val totalDep = userSnap.getDouble("totalDeposited") ?: 0.0
                val totalWd = userSnap.getDouble("totalWithdrawn") ?: 0.0

                if (approve) {
                    if (txItem.type == "deposit") {
                        delta = txItem.amount
                        tr.update(
                            userRef,
                            mapOf(
                                "walletBalance" to currentBal + txItem.amount,
                                "totalDeposited" to totalDep + txItem.amount,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        check(currentBal + 0.001 >= txItem.amount) {
                            "User wallet balance is lower than withdrawal amount."
                        }
                        delta = -txItem.amount
                        tr.update(
                            userRef,
                            mapOf(
                                "walletBalance" to (currentBal - txItem.amount).coerceAtLeast(0.0),
                                "totalWithdrawn" to totalWd + txItem.amount,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                tr.update(
                    txRef,
                    mapOf(
                        "status" to newStatus,
                        "adminNote" to noteClean,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            writeAuditLog(
                adminUid,
                "${if (approve) "approve" else "reject"}_${txItem.type}",
                txItem.userId,
                "${txItem.method} ${formatPkr(txItem.amount)} • $noteClean",
                delta
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, txRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminAdjustUserBalance(
        targetUser: UserProfile,
        deltaAmount: Double,
        reason: String
    ): Result<Unit> {
        val userRef = db.collection("users").document(targetUser.userId)
        return try {
            val adminUid = requireUserId()
            require(targetUser.userId.isNotBlank()) { "Invalid target user" }
            db.runTransaction { tr ->
                val snap = tr.get(userRef)
                val current = snap.getDouble("walletBalance") ?: 0.0
                val updated = (current + deltaAmount).coerceAtLeast(0.0)
                val deposited = snap.getDouble("totalDeposited") ?: 0.0
                tr.update(
                    userRef,
                    mapOf(
                        "walletBalance" to updated,
                        "totalDeposited" to if (deltaAmount > 0) deposited + deltaAmount else deposited,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            writeAuditLog(
                adminUid,
                "adjust_balance",
                targetUser.userId,
                reason.trim().ifBlank { "Manual admin adjustment" }.take(300),
                deltaAmount
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleUserStatus(targetUser: UserProfile): Result<Unit> {
        val userRef = db.collection("users").document(targetUser.userId)
        return try {
            val adminUid = requireUserId()
            val newStatus = if (targetUser.accountStatus == "active") "suspended" else "active"
            userRef.update(
                mapOf(
                    "accountStatus" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                adminUid,
                "set_status_$newStatus",
                targetUser.userId,
                "Changed account status to $newStatus",
                0.0
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordCrashRound(
        roundNumber: Long,
        crashPoint: Double,
        patternSlot: Long,
        mode: String
    ): Result<Unit> {
        val roundRef = db.collection("crash_rounds").document()
        return try {
            if (!isCurrentUserAdmin()) return Result.success(Unit)
            roundRef.set(
                mapOf(
                    "roundNumber" to roundNumber.coerceAtLeast(1L),
                    "crashPoint" to crashPoint.coerceIn(1.0, 1000.0),
                    "patternSlot" to patternSlot.coerceIn(0L, 95L),
                    "mode" to if (mode == "manual") "manual" else "auto",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, roundRef.path)
            Result.failure(e)
        }
    }

    private suspend fun writeAuditLog(
        adminUid: String,
        action: String,
        targetUserId: String,
        details: String,
        amountDelta: Double
    ) {
        try {
            db.collection("admin_audit_logs").document().set(
                mapOf(
                    "adminUid" to adminUid,
                    "action" to action.take(80),
                    "targetUserId" to targetUserId.take(128),
                    "details" to details.take(300),
                    "amountDelta" to amountDelta,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Non-blocking audit log write
        }
    }

    // --- Ludo Private Rooms ---
    suspend fun createLudoRoom(stake: Double, hostName: String): Result<LudoRoom> {
        val codeChars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val roomCode = (1..6).map { codeChars.random() }.joinToString("")
        val roomRef = db.collection("ludo_rooms").document(roomCode)
        return try {
            val uid = requireUserId()
            val safeName = hostName.trim().ifBlank { "Host" }.take(60)
            val safeStake = stake.coerceIn(0.0, 1_000_000.0)
            val payload = mapOf(
                "roomCode" to roomCode,
                "hostUid" to uid,
                "hostName" to safeName,
                "guestUid" to "",
                "guestName" to "",
                "stake" to safeStake,
                "hostPos" to 0L,
                "guestPos" to 0L,
                "turnUid" to uid,
                "lastDice" to 0L,
                "status" to "waiting",
                "winnerUid" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomRef.set(payload).await()
            Result.success(
                LudoRoom(
                    id = roomCode,
                    roomCode = roomCode,
                    hostUid = uid,
                    hostName = safeName,
                    stake = safeStake,
                    turnUid = uid,
                    status = "waiting"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun joinLudoRoom(rawCode: String, guestName: String): Result<LudoRoom> {
        val code = rawCode.trim().uppercase().filter { it.isLetterOrDigit() }.take(12)
        val roomRef = db.collection("ludo_rooms").document(code)
        return try {
            val uid = requireUserId()
            require(code.length >= 4) { "Enter a valid room code." }
            val safeGuestName = guestName.trim().ifBlank { "Guest" }.take(60)
            val joined = db.runTransaction { tr ->
                val snap = tr.get(roomRef)
                check(snap.exists()) { "Room $code not found." }
                val status = snap.getString("status") ?: ""
                val hostUid = snap.getString("hostUid") ?: ""
                val currentGuest = snap.getString("guestUid") ?: ""
                if (hostUid == uid || currentGuest == uid) {
                    return@runTransaction snap.toObject(
                        LudoRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: error("Unable to read room.")
                }
                check(status == "waiting" && currentGuest.isBlank()) {
                    "This room is already full or finished."
                }
                tr.update(
                    roomRef,
                    mapOf(
                        "guestUid" to uid,
                        "guestName" to safeGuestName,
                        "status" to "active",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                LudoRoom(
                    id = code,
                    roomCode = code,
                    hostUid = hostUid,
                    hostName = snap.getString("hostName") ?: "Host",
                    guestUid = uid,
                    guestName = safeGuestName,
                    stake = snap.getDouble("stake") ?: 0.0,
                    hostPos = snap.getLong("hostPos") ?: 0L,
                    guestPos = snap.getLong("guestPos") ?: 0L,
                    turnUid = snap.getString("turnUid") ?: hostUid,
                    lastDice = snap.getLong("lastDice") ?: 0L,
                    status = "active"
                )
            }.await()
            Result.success(joined)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    fun observeLudoRoom(roomCode: String, expectedUid: String): Flow<LudoRoom?> =
        db.collection("ludo_rooms").document(roomCode)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(
                        LudoRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else null
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.GET, "ludo_rooms/$roomCode", expectedUid)
                throw error
            }

    suspend fun updateLudoRoomMove(
        roomCode: String,
        newHostPos: Long,
        newGuestPos: Long,
        lastDice: Long,
        nextTurnUid: String,
        finished: Boolean,
        winnerUid: String
    ): Result<Unit> {
        val roomRef = db.collection("ludo_rooms").document(roomCode)
        return try {
            requireUserId()
            roomRef.update(
                mapOf(
                    "hostPos" to newHostPos.coerceIn(0L, 56L),
                    "guestPos" to newGuestPos.coerceIn(0L, 56L),
                    "turnUid" to nextTurnUid,
                    "lastDice" to lastDice.coerceIn(1L, 6L),
                    "status" to if (finished) "finished" else "active",
                    "winnerUid" to winnerUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteLudoRoom(roomCode: String): Result<Unit> {
        val roomRef = db.collection("ludo_rooms").document(roomCode)
        return try {
            requireUserId()
            roomRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, roomRef.path)
            Result.failure(e)
        }
    }

    // --- Exact User Balance Setter (Admin) ---
    suspend fun adminSetExactUserBalance(
        targetUser: UserProfile,
        exactAmount: Double,
        reason: String
    ): Result<Unit> {
        val userRef = db.collection("users").document(targetUser.userId)
        return try {
            val adminUid = requireUserId()
            val safeTarget = exactAmount.coerceIn(0.0, 100_000_000.0)
            var delta = 0.0
            db.runTransaction { tr ->
                val snap = tr.get(userRef)
                val current = snap.getDouble("walletBalance") ?: 0.0
                delta = safeTarget - current
                val deposited = snap.getDouble("totalDeposited") ?: 0.0
                tr.update(
                    userRef,
                    mapOf(
                        "walletBalance" to safeTarget,
                        "totalDeposited" to if (delta > 0) deposited + delta else deposited,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            writeAuditLog(
                adminUid,
                "set_exact_balance",
                targetUser.userId,
                reason.trim().ifBlank { "Admin set exact balance to ${formatPkr(safeTarget)}" }.take(300),
                delta
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    // --- Dynamic Game Catalog (Top 5 PK defaults + Admin CRUD) ---
    fun observeGames(userId: String): Flow<List<DynamicGameEntry>> =
        db.collection("games")
            .snapshots()
            .map { snap ->
                val remote = snap.toObjects(
                    DynamicGameEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (remote.isEmpty()) DEFAULT_TOP_5_GAMES else remote.sortedBy { it.sortOrder }
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.LIST, "games", userId)
                throw error
            }

    suspend fun adminSaveGame(entry: DynamicGameEntry): Result<Unit> {
        val safeId = entry.id.trim().lowercase().replace(Regex("[^a-z0-9_\\-]"), "_")
            .take(40).ifBlank { "game_${System.currentTimeMillis()}" }
        val docRef = db.collection("games").document(safeId)
        return try {
            val adminUid = requireUserId()
            val safeTitle = entry.title.trim().take(40)
            require(safeTitle.length >= 2) { "Game title must be at least 2 characters." }
            val safeCat = entry.category.takeIf { it in listOf("hot", "classic", "arcade") } ?: "hot"
            val validEngines = listOf(
                "crash", "elevator", "chicken", "ludo", "slots", "teen_patti",
                "dragon_tiger", "dice", "plinko", "mines", "wheel", "coin_flip"
            )
            val safeEngine = entry.engineType.takeIf { it in validEngines } ?: "crash"
            val safeMinBet = entry.minBet.coerceIn(1.0, 100_000.0)
            val safeMaxBet = entry.maxBet.coerceAtLeast(safeMinBet).coerceAtMost(10_000_000.0)
            val snap = docRef.get().await()
            val createdAtVal: Any = if (snap.exists()) {
                snap.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
            } else {
                FieldValue.serverTimestamp()
            }
            val payload = mapOf(
                "title" to safeTitle,
                "subtitle" to entry.subtitle.trim().take(60),
                "category" to safeCat,
                "engineType" to safeEngine,
                "commissionPercent" to entry.commissionPercent.coerceIn(0.0, 50.0),
                "minBet" to safeMinBet,
                "maxBet" to safeMaxBet,
                "enabled" to entry.enabled,
                "featured" to entry.featured,
                "sortOrder" to entry.sortOrder.coerceIn(0L, 1000L),
                "createdAt" to createdAtVal,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            writeAuditLog(adminUid, "save_game", "", "Saved game: $safeTitle ($safeEngine)", 0.0)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteGame(gameId: String): Result<Unit> {
        val docRef = db.collection("games").document(gameId)
        return try {
            val adminUid = requireUserId()
            docRef.delete().await()
            writeAuditLog(adminUid, "delete_game", "", "Removed game $gameId", 0.0)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminSeedTop5Games(): Result<Unit> {
        return try {
            DEFAULT_TOP_5_GAMES.forEach { game ->
                adminSaveGame(game).getOrThrow()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Live Matches Sports Betting ---
    fun observeLiveMatches(userId: String): Flow<List<LiveMatch>> =
        db.collection("live_matches")
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    LiveMatch::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedWith(
                    compareBy<LiveMatch> {
                        when (it.status) {
                            "live" -> 0
                            "upcoming" -> 1
                            "locked" -> 2
                            "settled" -> 3
                            else -> 4
                        }
                    }.thenByDescending { it.updatedAt ?: Timestamp(0, 0) }
                )
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.LIST, "live_matches", userId)
                throw error
            }

    fun observeMyMatchBets(userId: String): Flow<List<MatchBet>> =
        db.collection("match_bets")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    MatchBet::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.LIST, "match_bets", userId)
                throw error
            }

    fun observeAllMatchBets(adminUid: String): Flow<List<MatchBet>> =
        db.collection("match_bets")
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    MatchBet::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.LIST, "match_bets", adminUid)
                throw error
            }

    suspend fun adminSaveLiveMatch(match: LiveMatch): Result<Unit> {
        val docRef = if (match.id.isNotBlank()) {
            db.collection("live_matches").document(match.id)
        } else {
            db.collection("live_matches").document()
        }
        return try {
            val adminUid = requireUserId()
            val cleanTitle = match.title.trim().take(100)
            val cleanTeamA = match.teamA.trim().take(50)
            val cleanTeamB = match.teamB.trim().take(50)
            val cleanUrl = match.streamUrl.trim().take(500)
            require(cleanTitle.length >= 3) { "Match title must be at least 3 characters." }
            require(cleanTeamA.isNotBlank() && cleanTeamB.isNotBlank()) { "Enter both team names." }
            require(isValidHttpsUrl(cleanUrl)) { "Live stream URL must start with https://" }
            val safeStatus = match.status.takeIf {
                it in listOf("upcoming", "live", "locked", "settled", "cancelled")
            } ?: "live"
            val safeWinner = match.winner.takeIf {
                it in listOf("", "team_a", "team_b", "draw")
            } ?: ""
            val snap = docRef.get().await()
            val createdAtVal: Any = if (snap.exists()) {
                snap.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
            } else {
                FieldValue.serverTimestamp()
            }
            val safeCameraSource = match.cameraSourceType.takeIf { s ->
                CAMERA_SOURCE_TYPES.any { it.first == s }
            } ?: "device_back"
            val payload = mapOf(
                "title" to cleanTitle,
                "sport" to match.sport.trim().ifBlank { "Cricket" }.take(40),
                "teamA" to cleanTeamA,
                "teamB" to cleanTeamB,
                "oddsA" to match.oddsA.coerceIn(1.01, 100.0),
                "oddsB" to match.oddsB.coerceIn(1.01, 100.0),
                "commissionPercent" to match.commissionPercent.coerceIn(0.0, 50.0),
                "streamUrl" to cleanUrl,
                "cameraSourceType" to safeCameraSource,
                "cameraLabel" to match.cameraLabel.trim().take(80),
                "status" to safeStatus,
                "winner" to safeWinner,
                "scoreA" to match.scoreA.trim().take(30),
                "scoreB" to match.scoreB.trim().take(30),
                "createdAt" to createdAtVal,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            writeAuditLog(adminUid, "save_match", "", "$cleanTitle ($safeStatus)", 0.0)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteLiveMatch(matchId: String): Result<Unit> {
        val docRef = db.collection("live_matches").document(matchId)
        return try {
            val adminUid = requireUserId()
            docRef.delete().await()
            writeAuditLog(adminUid, "delete_match", "", "Deleted match $matchId", 0.0)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun placeMatchBet(
        match: LiveMatch,
        selectedTeam: String,
        betAmount: Double,
        profile: UserProfile
    ): Result<Unit> {
        val betRef = db.collection("match_bets").document()
        return try {
            val uid = requireUserId()
            require(match.status == "live" || match.status == "upcoming") { "Betting is closed for this match." }
            require(selectedTeam == "team_a" || selectedTeam == "team_b") { "Select a valid team." }
            require(betAmount > 0.0) { "Enter a valid bet amount." }
            val odds = if (selectedTeam == "team_a") match.oddsA else match.oddsB
            val teamName = if (selectedTeam == "team_a") match.teamA else match.teamB
            val grossReturn = betAmount * odds
            val fee = (grossReturn - betAmount).coerceAtLeast(0.0) * (match.commissionPercent.coerceIn(0.0, 50.0) / 100.0)
            val potentialPayout = (grossReturn - fee).coerceAtLeast(0.0)
            val userRef = db.collection("users").document(uid)

            db.runTransaction { tr ->
                val snap = tr.get(userRef)
                val bal = snap.getDouble("walletBalance") ?: 0.0
                val status = snap.getString("accountStatus") ?: "active"
                check(status == "active") { "Account is suspended." }
                check(bal + 0.001 >= betAmount) { "Insufficient balance. Please deposit first." }
                val newBal = (bal - betAmount).coerceAtLeast(0.0)
                val newWagered = (snap.getDouble("totalWagered") ?: 0.0) + betAmount
                tr.update(
                    userRef,
                    mapOf(
                        "walletBalance" to newBal,
                        "totalWagered" to newWagered,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tr.set(
                    betRef,
                    mapOf(
                        "matchId" to match.id,
                        "matchTitle" to match.title.take(100),
                        "userId" to uid,
                        "userName" to profile.displayName.ifBlank { "Player" }.take(60),
                        "selectedTeam" to selectedTeam,
                        "teamName" to teamName.take(50),
                        "betAmount" to betAmount,
                        "odds" to odds.coerceIn(1.01, 100.0),
                        "commissionPercent" to match.commissionPercent.coerceIn(0.0, 50.0),
                        "potentialPayout" to potentialPayout,
                        "actualPayout" to 0.0,
                        "status" to "pending",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, betRef.path)
            Result.failure(e)
        }
    }

    /**
     * Settles all pending bets for a match atomically per bet inside transactions.
     * winner = "team_a", "team_b", or "cancelled" (full refund).
     */
    suspend fun adminSettleMatch(match: LiveMatch, winner: String): Result<Int> {
        val matchRef = db.collection("live_matches").document(match.id)
        return try {
            val adminUid = requireUserId()
            require(winner in listOf("team_a", "team_b", "cancelled")) { "Invalid settlement outcome." }
            val newMatchStatus = if (winner == "cancelled") "cancelled" else "settled"
            val newMatchWinner = if (winner == "cancelled") "" else winner

            matchRef.update(
                mapOf(
                    "status" to newMatchStatus,
                    "winner" to newMatchWinner,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val pendingSnap = db.collection("match_bets")
                .whereEqualTo("matchId", match.id)
                .whereEqualTo("status", "pending")
                .get()
                .await()

            var settledCount = 0
            for (betDoc in pendingSnap.documents) {
                val betUid = betDoc.getString("userId") ?: continue
                val betAmt = betDoc.getDouble("betAmount") ?: 0.0
                val selectedTeam = betDoc.getString("selectedTeam") ?: ""
                val potPayout = betDoc.getDouble("potentialPayout") ?: 0.0
                val userRef = db.collection("users").document(betUid)

                val outcomeStatus: String
                val payout: Double
                when {
                    winner == "cancelled" -> {
                        outcomeStatus = "refunded"
                        payout = betAmt
                    }
                    selectedTeam == winner -> {
                        outcomeStatus = "won"
                        payout = potPayout
                    }
                    else -> {
                        outcomeStatus = "lost"
                        payout = 0.0
                    }
                }

                db.runTransaction { tr ->
                    val bSnap = tr.get(betDoc.reference)
                    if (bSnap.getString("status") != "pending") return@runTransaction
                    if (payout > 0.0) {
                        val uSnap = tr.get(userRef)
                        val curBal = uSnap.getDouble("walletBalance") ?: 0.0
                        val curWon = uSnap.getDouble("totalWon") ?: 0.0
                        tr.update(
                            userRef,
                            mapOf(
                                "walletBalance" to curBal + payout,
                                "totalWon" to if (outcomeStatus == "won") curWon + payout else curWon,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    tr.update(
                        betDoc.reference,
                        mapOf(
                            "status" to outcomeStatus,
                            "actualPayout" to payout,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
                settledCount += 1
            }

            writeAuditLog(
                adminUid,
                "settle_match",
                "",
                "${match.title} -> $winner ($settledCount bets settled)",
                0.0
            )
            Result.success(settledCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, matchRef.path)
            Result.failure(e)
        }
    }

    // --- Dynamic Payment Gateways (Non-secret metadata only; raw secrets stay server-side) ---
    fun observePaymentGateways(userId: String): Flow<List<PaymentGatewayConfig>> =
        db.collection("payment_gateways")
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    PaymentGatewayConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.name.lowercase() }
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.LIST, "payment_gateways", userId)
                throw error
            }

    suspend fun adminSavePaymentGateway(gateway: PaymentGatewayConfig): Result<Unit> {
        val safeId = gateway.id.trim().ifBlank {
            "${gateway.provider}_${System.currentTimeMillis() % 100000}"
        }.lowercase().replace(Regex("[^a-z0-9_\\-]"), "_").take(64)
        val docRef = db.collection("payment_gateways").document(safeId)
        return try {
            val adminUid = requireUserId()
            require(gateway.name.trim().length >= 2) { "Enter a gateway name." }
            val apiUrl = gateway.apiEndpointUrl.trim()
            val hookUrl = gateway.webhookUrl.trim()
            require(isValidHttpsUrl(apiUrl)) { "API Endpoint URL must start with https://" }
            require(isValidHttpsUrl(hookUrl)) { "Webhook URL must start with https://" }
            val safeProvider = gateway.provider.takeIf { p -> GATEWAY_PROVIDERS.any { it.first == p } } ?: "custom_api"
            val minAmt = gateway.minAmount.coerceIn(0.0, 10_000_000.0)
            val maxAmt = gateway.maxAmount.coerceAtLeast(minAmt).coerceAtMost(100_000_000.0)
            val existingSnap = docRef.get().await()
            val payload = mapOf<String, Any>(
                "name" to gateway.name.trim().take(60),
                "provider" to safeProvider,
                "mode" to if (gateway.mode == "live") "live" else "sandbox",
                "enabled" to gateway.enabled,
                "apiEndpointUrl" to apiUrl.take(300),
                "webhookUrl" to hookUrl.take(300),
                "merchantId" to gateway.merchantId.trim().take(120),
                "publicKey" to gateway.publicKey.trim().take(200),
                "secretEnvKeyName" to gateway.secretEnvKeyName.trim().uppercase().replace(Regex("[^A-Z0-9_]"), "_").take(80),
                "accountNumber" to gateway.accountNumber.trim().take(40),
                "accountTitle" to gateway.accountTitle.trim().take(80),
                "minAmount" to minAmt,
                "maxAmount" to maxAmt,
                "instructions" to gateway.instructions.trim().take(400),
                "createdAt" to (existingSnap.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            writeAuditLog(adminUid, "save_gateway", "", "${gateway.name} (${gateway.provider}/${gateway.mode})", 0.0)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminDeletePaymentGateway(gatewayId: String): Result<Unit> {
        val docRef = db.collection("payment_gateways").document(gatewayId)
        return try {
            val adminUid = requireUserId()
            docRef.delete().await()
            writeAuditLog(adminUid, "delete_gateway", "", "Removed gateway $gatewayId", 0.0)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Referral Linking & Admin Bonus / Commission Credits ---
    suspend fun linkReferralCode(rawCode: String): Result<Unit> {
        val cleanCode = rawCode.trim().uppercase().filter { it.isLetterOrDigit() }.take(20)
        return try {
            val uid = requireUserId()
            require(cleanCode.length >= 4) { "Enter a valid referral code." }
            val ownCode = generateReferralCode(uid)
            require(cleanCode != ownCode) { "You cannot use your own referral code." }
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val existingRef = snap.getString("referredByCode").orEmpty()
            require(existingRef.isBlank()) { "A referral code is already linked to your account." }
            userRef.update(
                mapOf(
                    "referralCode" to (snap.getString("referralCode").orEmpty().ifBlank { ownCode }),
                    "referredByCode" to cleanCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun adminCreditReferralOrBonus(
        targetUser: UserProfile,
        amount: Double,
        isReferral: Boolean,
        reason: String
    ): Result<Unit> {
        val userRef = db.collection("users").document(targetUser.userId)
        return try {
            val adminUid = requireUserId()
            require(amount > 0.0 && amount <= 1_000_000.0) { "Enter a valid bonus amount." }
            db.runTransaction { tr ->
                val snap = tr.get(userRef)
                val bal = snap.getDouble("walletBalance") ?: 0.0
                val earnings = snap.getDouble("referralEarnings") ?: 0.0
                val count = snap.getLong("referralCount") ?: 0L
                val updates = mutableMapOf<String, Any>(
                    "walletBalance" to bal + amount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (isReferral) {
                    updates["referralEarnings"] = earnings + amount
                    updates["referralCount"] = count + 1L
                }
                tr.update(userRef, updates)
            }.await()
            writeAuditLog(
                adminUid,
                if (isReferral) "credit_referral" else "credit_welcome_bonus",
                targetUser.userId,
                reason.trim().ifBlank { if (isReferral) "Referral commission" else "Welcome bonus" }.take(300),
                amount
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    // --- Staff Management (Role-Based Access Control via verified Google/Email accounts) ---
    private fun staffDocId(email: String): String =
        email.trim().lowercase()

    fun observeOwnStaffRecord(email: String): Flow<StaffMember?> {
        val docId = staffDocId(email)
        return db.collection("staff")
            .document(docId)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(StaffMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    emit(null)
                } else {
                    throw error
                }
            }
    }

    fun observeAllStaff(adminUid: String): Flow<List<StaffMember>> =
        db.collection("staff")
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    StaffMember::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.displayName.lowercase() }
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.LIST, "staff", adminUid)
                throw error
            }

    suspend fun adminSaveStaffMember(member: StaffMember): Result<Unit> {
        val cleanEmail = member.email.trim().lowercase()
        return try {
            val adminUid = requireUserId()
            require(cleanEmail.contains("@") && cleanEmail.contains(".") && cleanEmail.length <= 120) {
                "Enter a valid staff email address."
            }
            require(cleanEmail != INITIAL_ADMIN_EMAIL) {
                "Owner admin email already has full access."
            }
            require(member.displayName.trim().length >= 2) {
                "Enter the staff member's full name."
            }
            val safeRole = member.role.takeIf { r -> STAFF_ROLES.any { it.first == r } }
                ?: "camera_operator"
            val docRef = db.collection("staff").document(cleanEmail)
            val existingSnap = docRef.get().await()
            val payload = mapOf<String, Any>(
                "email" to cleanEmail,
                "displayName" to member.displayName.trim().take(60),
                "role" to safeRole,
                "active" to member.active,
                "assignedArea" to member.assignedArea.trim().take(80),
                "notes" to member.notes.trim().take(200),
                "createdByUid" to (existingSnap.getString("createdByUid") ?: adminUid),
                "createdAt" to (existingSnap.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            writeAuditLog(
                adminUid,
                "save_staff",
                "",
                "${member.displayName.trim()} ($cleanEmail) -> $safeRole [${if (member.active) "active" else "disabled"}]",
                0.0
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "staff/$cleanEmail")
            Result.failure(e)
        }
    }

    suspend fun adminDeleteStaffMember(staffEmail: String): Result<Unit> {
        val cleanEmail = staffEmail.trim().lowercase()
        val docRef = db.collection("staff").document(cleanEmail)
        return try {
            val adminUid = requireUserId()
            docRef.delete().await()
            writeAuditLog(adminUid, "delete_staff", "", "Removed staff access for $cleanEmail", 0.0)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    /**
     * Least-privilege camera update for Camera Operator staff role.
     * Matches Firestore rules restricting camera_operator to streamUrl/cameraSourceType/cameraLabel/updatedAt only.
     */
    suspend fun staffUpdateMatchCamera(
        matchId: String,
        streamUrl: String,
        cameraSourceType: String,
        cameraLabel: String
    ): Result<Unit> {
        val docRef = db.collection("live_matches").document(matchId)
        return try {
            requireUserId()
            val cleanUrl = streamUrl.trim().take(500)
            require(isValidHttpsUrl(cleanUrl)) { "Live stream URL must start with https://" }
            val safeSource = cameraSourceType.takeIf { s ->
                CAMERA_SOURCE_TYPES.any { it.first == s }
            } ?: "device_back"
            docRef.update(
                mapOf(
                    "streamUrl" to cleanUrl,
                    "cameraSourceType" to safeSource,
                    "cameraLabel" to cameraLabel.trim().take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    private fun logIfActiveFirestoreError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(firestoreError ?: error, operationType, path)
        }
    }
}
