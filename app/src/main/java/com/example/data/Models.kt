package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class GameCategory { HOT, CLASSIC, ARCADE }

enum class GameType(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: GameCategory
) {
    CRASH("crash", "Sky Crash", "Jet Multiplier", GameCategory.HOT),
    ELEVATOR("elevator", "Elevator Crash", "Auto / Live Lift", GameCategory.HOT),
    CHICKEN("chicken", "Chicken Road", "Step & Cash Out", GameCategory.HOT),
    LUDO("ludo", "Ludo Arena", "Bot & Private Room", GameCategory.HOT),
    SLOTS("slots", "Royal 777", "Classic 3-Reel", GameCategory.CLASSIC),
    TEEN_PATTI("teen_patti", "Teen Patti", "3-Card Showdown", GameCategory.CLASSIC),
    DRAGON_TIGER("dragon_tiger", "Dragon Tiger", "High Card Duel", GameCategory.CLASSIC),
    DICE("dice", "Lucky Dice", "Over / Under Roll", GameCategory.CLASSIC),
    PLINKO("plinko", "Plinko Drop", "Pegboard Bounce", GameCategory.ARCADE),
    MINES("mines", "Royal Mines", "5x5 Gem Grid", GameCategory.ARCADE),
    WHEEL("wheel", "Fortune Wheel", "Spin up to 10x", GameCategory.ARCADE),
    COIN_FLIP("coin_flip", "Coin Flip", "Streak Double", GameCategory.ARCADE)
}

enum class AppScreen {
    SPLASH,
    AUTH,
    LOBBY,
    LIVE_MATCHES,
    CRASH,
    ELEVATOR,
    CHICKEN,
    LUDO,
    SLOTS,
    TEEN_PATTI,
    DRAGON_TIGER,
    DICE,
    PLINKO,
    MINES,
    WHEEL,
    COIN_FLIP,
    WALLET,
    PROFILE,
    ADMIN
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val phoneNumber: String = "",
    val countryCode: String = "+92",
    val email: String = "",
    val emailVerified: Boolean = false,
    val phoneVerified: Boolean = false,
    val role: String = "player",
    val walletBalance: Double = 0.0,
    val totalDeposited: Double = 0.0,
    val totalWithdrawn: Double = 0.0,
    val totalWagered: Double = 0.0,
    val totalWon: Double = 0.0,
    val accountStatus: String = "active",
    val referralCode: String = "",
    val referredByCode: String = "",
    val referralCount: Long = 0L,
    val referralEarnings: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    val commissionPercent: Double = 4.0,
    val minBet: Double = 10.0,
    val maxBet: Double = 50000.0,
    val minDeposit: Double = 200.0,
    val minWithdraw: Double = 500.0,
    val depositsEnabled: Boolean = true,
    val withdrawalsEnabled: Boolean = true,
    val crashEnabled: Boolean = true,
    val elevatorEnabled: Boolean = true,
    val chickenEnabled: Boolean = true,
    val ludoEnabled: Boolean = true,
    val slotsEnabled: Boolean = true,
    val teenPattiEnabled: Boolean = true,
    val dragonTigerEnabled: Boolean = true,
    val plinkoEnabled: Boolean = true,
    val minesEnabled: Boolean = true,
    val diceEnabled: Boolean = true,
    val wheelEnabled: Boolean = true,
    val coinFlipEnabled: Boolean = true,
    val crashPatternMode: String = "balanced",
    val crashPaused: Boolean = false,
    val crashManualMode: Boolean = false,
    val crashManualRunning: Boolean = false,
    val crashManualTarget: Double = 0.0,
    val crashForceTriggerId: Long = 0L,
    val elevatorManualMode: Boolean = false,
    val elevatorManualRunning: Boolean = false,
    val elevatorManualTarget: Double = 0.0,
    val elevatorForceDropId: Long = 0L,
    val houseEdgeChicken: Double = 5.0,
    val welcomeBonusEnabled: Boolean = false,
    val welcomeBonusAmount: Double = 0.0,
    val referralEnabled: Boolean = false,
    val referralCommissionPercent: Double = 5.0,
    val referralFixedBonus: Double = 0.0,
    val referralMinDeposit: Double = 500.0,
    val easypaisaNumber: String = "",
    val easypaisaTitle: String = "",
    val jazzcashNumber: String = "",
    val jazzcashTitle: String = "",
    val paykassmaMerchantId: String = "",
    val paykassmaApiBaseUrl: String = "https://api.paykassma.com",
    val paykassmaWebhookUrl: String = "",
    val paykassmaSandboxMode: Boolean = true,
    val paykassmaEnabled: Boolean = false,
    val qrPayload: String = "",
    val requireConfiguredGateway: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasConfiguredGateway(): Boolean {
        val hasEp = easypaisaNumber.trim().length >= 10
        val hasJc = jazzcashNumber.trim().length >= 10
        val hasPk = paykassmaEnabled && paykassmaMerchantId.trim().isNotBlank()
        val hasQr = qrPayload.trim().isNotBlank()
        return hasEp || hasJc || hasPk || hasQr
    }
}

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val type: String = "deposit",
    val method: String = "easypaisa",
    val amount: Double = 0.0,
    val accountNumber: String = "",
    val accountTitle: String = "",
    val referenceId: String = "",
    val status: String = "pending",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BetRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val maskedPlayer: String = "",
    val game: String = "crash",
    val betAmount: Double = 0.0,
    val multiplier: Double = 0.0,
    val payout: Double = 0.0,
    val commission: Double = 0.0,
    val outcome: String = "lost",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CrashRound(
    @DocumentId val id: String = "",
    val roundNumber: Long = 0L,
    val crashPoint: Double = 1.0,
    val patternSlot: Long = 0L,
    val mode: String = "auto",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LudoRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val guestUid: String = "",
    val guestName: String = "",
    val stake: Double = 0.0,
    val hostPos: Long = 0L,
    val guestPos: Long = 0L,
    val turnUid: String = "",
    val lastDice: Long = 0L,
    val status: String = "waiting",
    val winnerUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val action: String = "",
    val targetUserId: String = "",
    val details: String = "",
    val amountDelta: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class LiveFeedItem(
    val id: String,
    val maskedName: String,
    val betAmount: Double,
    val cashoutMultiplier: Double? = null,
    val wonAmount: Double? = null,
    val crashed: Boolean = false
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun maskPlayerName(name: String, seed: String): String {
    val clean = name.trim().ifBlank { "Player" }
    val prefix = clean.take(3).replaceFirstChar { it.uppercaseChar() }
    val digits = (seed.hashCode().let { if (it < 0) -it else it } % 90) + 10
    return "$prefix***$digits"
}

fun formatPkr(amount: Double): String {
    return "Rs. %, .2f".format(amount).replace(" ,", ",").replace(", ", ",")
}

fun formatMultiplier(m: Double): String = "%.2fx".format(m)

/**
 * Validates Pakistani EasyPaisa / JazzCash account numbers (11 digits starting with 03).
 * Returns null if valid, or a clear user-facing error message.
 */
fun validateWalletAccount(method: String, rawNumber: String, rawTitle: String): String? {
    val cleanTitle = rawTitle.trim()
    if (cleanTitle.length < 3 || !cleanTitle.any { it.isLetter() }) {
        return "Enter a valid account holder name (minimum 3 letters)."
    }
    if (method == "paykassma") {
        if (rawNumber.trim().length < 5) return "Enter a valid Paykassma reference/account."
        return null
    }
    val digitsOnly = rawNumber.filter { it.isDigit() }
    if (digitsOnly.length != 11 || !digitsOnly.startsWith("03")) {
        val label = if (method == "easypaisa") "EasyPaisa" else "JazzCash"
        return "Invalid $label number. Enter an 11-digit Pakistani number starting with 03 (e.g. 03001234567)."
    }
    return null
}

val SUPPORTED_COUNTRY_CODES = listOf("+92", "+971", "+966", "+44", "+1", "+91")

/**
 * Validates first name, last name, country code, and phone number.
 * Returns null if valid, or a clear user-facing error message.
 */
fun validateProfileDetails(
    firstName: String,
    lastName: String,
    countryCode: String,
    phoneNumber: String
): String? {
    val cleanFirst = firstName.trim()
    val cleanLast = lastName.trim()
    if (cleanFirst.length < 2 || cleanFirst.length > 30) {
        return "First name must be between 2 and 30 characters."
    }
    if (cleanLast.length < 2 || cleanLast.length > 30) {
        return "Last name must be between 2 and 30 characters."
    }
    val cleanCode = countryCode.trim()
    if (!Regex("^\\+[1-9][0-9]{0,3}$").matches(cleanCode)) {
        return "Select a valid country code (e.g. +92)."
    }
    val digits = phoneNumber.filter { it.isDigit() }
    if (digits.isNotEmpty() && (digits.length < 7 || digits.length > 15)) {
        return "Enter a valid phone number (7–15 digits without country code)."
    }
    return null
}

@Keep
@IgnoreExtraProperties
data class DynamicGameEntry(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val category: String = "hot",
    val engineType: String = "crash",
    val commissionPercent: Double = 4.0,
    val minBet: Double = 10.0,
    val maxBet: Double = 50000.0,
    val enabled: Boolean = true,
    val featured: Boolean = false,
    val sortOrder: Long = 10L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveMatch(
    @DocumentId val id: String = "",
    val title: String = "",
    val sport: String = "Cricket",
    val teamA: String = "",
    val teamB: String = "",
    val oddsA: Double = 1.90,
    val oddsB: Double = 1.90,
    val commissionPercent: Double = 5.0,
    val streamUrl: String = "",
    val cameraSourceType: String = "device_back",
    val cameraLabel: String = "",
    val status: String = "live",
    val winner: String = "",
    val scoreA: String = "0",
    val scoreB: String = "0",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchBet(
    @DocumentId val id: String = "",
    val matchId: String = "",
    val matchTitle: String = "",
    val userId: String = "",
    val userName: String = "",
    val selectedTeam: String = "team_a",
    val teamName: String = "",
    val betAmount: Double = 0.0,
    val odds: Double = 1.90,
    val commissionPercent: Double = 5.0,
    val potentialPayout: Double = 0.0,
    val actualPayout: Double = 0.0,
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

val DEFAULT_TOP_5_GAMES: List<DynamicGameEntry> = listOf(
    DynamicGameEntry(
        id = "crash",
        title = "Sky Crash",
        subtitle = "Jet Multiplier",
        category = "hot",
        engineType = "crash",
        commissionPercent = 4.0,
        minBet = 10.0,
        maxBet = 50000.0,
        enabled = true,
        featured = true,
        sortOrder = 1L
    ),
    DynamicGameEntry(
        id = "teen_patti",
        title = "Teen Patti",
        subtitle = "3-Card Showdown",
        category = "classic",
        engineType = "teen_patti",
        commissionPercent = 4.0,
        minBet = 10.0,
        maxBet = 50000.0,
        enabled = true,
        featured = false,
        sortOrder = 2L
    ),
    DynamicGameEntry(
        id = "dragon_tiger",
        title = "Dragon Tiger",
        subtitle = "High Card Duel",
        category = "classic",
        engineType = "dragon_tiger",
        commissionPercent = 4.0,
        minBet = 10.0,
        maxBet = 50000.0,
        enabled = true,
        featured = false,
        sortOrder = 3L
    ),
    DynamicGameEntry(
        id = "ludo",
        title = "Ludo Arena",
        subtitle = "Bot & Private Room",
        category = "hot",
        engineType = "ludo",
        commissionPercent = 4.0,
        minBet = 10.0,
        maxBet = 50000.0,
        enabled = true,
        featured = false,
        sortOrder = 4L
    ),
    DynamicGameEntry(
        id = "chicken",
        title = "Chicken Road",
        subtitle = "Step & Cash Out",
        category = "hot",
        engineType = "chicken",
        commissionPercent = 5.0,
        minBet = 10.0,
        maxBet = 50000.0,
        enabled = true,
        featured = false,
        sortOrder = 5L
    )
)

fun gameEngineToType(engineType: String): GameType = when (engineType.lowercase().trim()) {
    "crash" -> GameType.CRASH
    "elevator" -> GameType.ELEVATOR
    "chicken" -> GameType.CHICKEN
    "ludo" -> GameType.LUDO
    "slots" -> GameType.SLOTS
    "teen_patti" -> GameType.TEEN_PATTI
    "dragon_tiger" -> GameType.DRAGON_TIGER
    "dice" -> GameType.DICE
    "plinko" -> GameType.PLINKO
    "mines" -> GameType.MINES
    "wheel" -> GameType.WHEEL
    "coin_flip" -> GameType.COIN_FLIP
    else -> GameType.CRASH
}

fun isValidHttpsUrl(raw: String): Boolean {
    val clean = raw.trim()
    if (clean.isEmpty()) return true
    return clean.startsWith("https://", ignoreCase = true) && !clean.contains(" ") && clean.length <= 500
}

fun computePasswordStrength(password: String): Pair<Float, String> {
    if (password.isEmpty()) return 0f to ""
    var score = 0
    if (password.length >= 8) score++
    if (password.any { it.isUpperCase() }) score++
    if (password.any { it.isLowerCase() }) score++
    if (password.any { it.isDigit() }) score++
    if (password.any { !it.isLetterOrDigit() }) score++
    return when {
        score <= 2 -> 0.30f to "Weak"
        score == 3 -> 0.60f to "Medium"
        score == 4 -> 0.82f to "Strong"
        else -> 1.0f to "Very Strong"
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentGatewayConfig(
    @DocumentId val id: String = "",
    val name: String = "",
    val provider: String = "paykassma",
    val mode: String = "sandbox",
    val enabled: Boolean = false,
    val apiEndpointUrl: String = "",
    val webhookUrl: String = "",
    val merchantId: String = "",
    val publicKey: String = "",
    val secretEnvKeyName: String = "",
    val accountNumber: String = "",
    val accountTitle: String = "",
    val minAmount: Double = 200.0,
    val maxAmount: Double = 500000.0,
    val instructions: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

val GATEWAY_PROVIDERS = listOf(
    "paykassma" to "Paykassma",
    "easypaisa" to "EasyPaisa",
    "jazzcash" to "JazzCash",
    "safepay" to "Safepay",
    "bank_transfer" to "Bank / Raast",
    "stripe" to "Stripe",
    "custom_api" to "Custom API"
)

fun generateReferralCode(uid: String): String {
    val clean = uid.filter { it.isLetterOrDigit() }.uppercase().take(6).padEnd(6, 'X')
    return "RCH$clean"
}

val SUPPORTED_SPORTS = listOf("Cricket", "Volleyball", "Football", "Kabaddi", "Esports", "Other")

val CAMERA_SOURCE_TYPES = listOf(
    "device_back" to "Back Camera",
    "device_front" to "Front Camera",
    "external_usb" to "External USB Camera",
    "external_https" to "External Stream (OBS / IP / YouTube)"
)

@Keep
@IgnoreExtraProperties
data class StaffMember(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "camera_operator",
    val active: Boolean = true,
    val assignedArea: String = "",
    val notes: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

val STAFF_ROLES = listOf(
    "camera_operator" to "Camera Operator",
    "match_operator" to "Match Operator",
    "game_host" to "Game Host",
    "finance_viewer" to "Finance Viewer"
)

fun staffRoleLabel(role: String): String =
    STAFF_ROLES.firstOrNull { it.first == role }?.second ?: "Staff"

fun staffRoleSummary(role: String): String = when (role) {
    "camera_operator" -> "Live Matches camera feed & HTTPS stream URL only"
    "match_operator" -> "Post/edit matches, update scores & camera stream only"
    "game_host" -> "Crash, Elevator & game toggles / manual controls only"
    "finance_viewer" -> "View deposit/withdrawal requests (read-only)"
    else -> "Restricted role"
}

/**
 * Maps each role to the exact Admin/Staff tab indices it is permitted to see and open.
 * Tab indices match AdminDashboardScreen:
 * 0=Overview, 1=Game Controls, 2=Live Matches, 3=Users & Balances, 4=Requests,
 * 5=Payment Gateways, 6=Referrals & Bonus, 7=Games Manager, 8=Staff Manager, 9=Audit Logs.
 */
fun allowedConsoleTabs(isAdmin: Boolean, staffRole: String?): List<Int> {
    if (isAdmin) return listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9)
    return when (staffRole) {
        "camera_operator" -> listOf(2)
        "match_operator" -> listOf(2)
        "game_host" -> listOf(1)
        "finance_viewer" -> listOf(4)
        else -> emptyList()
    }
}

const val INITIAL_ADMIN_EMAIL = "zainalizain2399@gmail.com"
