package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.AuthPreferences
import com.example.data.BetRecord
import com.example.data.SUPPORTED_COUNTRY_CODES
import com.example.data.UserProfile
import com.example.data.formatMultiplier
import com.example.data.formatPkr
import com.example.data.signOutUser
import com.example.data.staffRoleLabel
import com.example.data.validateProfileDetails
import com.example.ui.components.AsyncLocalArt
import com.example.ui.components.CasinoBgBrush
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

/**
 * Horizontal landscape player Profile & Account Registration screen.
 * Contains ZERO visible admin label or button for standard players.
 * Tapping the RCH emblem 5 times opens the console ONLY when Firebase confirms admin access
 * (custom claim `admin == true`, `/admins/{uid}`, or verified bootstrap owner email).
 */
@Composable
fun ProfileScreen(
    isSignedIn: Boolean,
    isAdmin: Boolean,
    staffRole: String? = null,
    isEmailVerified: Boolean,
    profile: UserProfile?,
    betHistory: List<BetRecord>,
    onSignInClick: () -> Unit,
    onSignedOut: () -> Unit,
    onHiddenAdminUnlock: () -> Unit,
    onSaveProfileDetails: (firstName: String, lastName: String, countryCode: String, phone: String, onDone: (Boolean) -> Unit) -> Unit = { _, _, _, _, cb -> cb(false) },
    onSendVerificationEmail: () -> Unit = {},
    onRefreshVerification: () -> Unit = {},
    onLinkReferralCode: (String, (Boolean) -> Unit) -> Unit = { _, cb -> cb(false) },
    onCopyToast: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var secretTapCount by remember { mutableIntStateOf(0) }
    var rememberMe by remember(context) { mutableStateOf(AuthPreferences.isRememberMeEnabled(context)) }

    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var countryCode by remember { mutableStateOf("+92") }
    var phoneNumber by remember { mutableStateOf("") }
    var codeMenuExpanded by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }
    var inviteInput by remember { mutableStateOf("") }
    var savingProfile by remember { mutableStateOf(false) }

    LaunchedEffect(profile?.userId, profile?.firstName, profile?.lastName, profile?.countryCode, profile?.phoneNumber, profile?.displayName) {
        if (profile != null) {
            val parts = profile.displayName.split(Regex("\\s+")).filter { it.isNotBlank() }
            firstName = profile.firstName.ifBlank { parts.firstOrNull().orEmpty() }
            lastName = profile.lastName.ifBlank { if (parts.size > 1) parts.drop(1).joinToString(" ") else "" }
            countryCode = profile.countryCode.ifBlank { "+92" }
            phoneNumber = profile.phoneNumber
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = GoldPrimary,
        unfocusedBorderColor = SurfaceBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedLabelColor = GoldBright,
        unfocusedLabelColor = TextSecondary,
        cursorColor = GoldPrimary
    )

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(CasinoBgBrush)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // LEFT: Profile card + stats + Remember Me + Sign Out
        Column(
            modifier = Modifier
                .weight(0.92f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CardViolet,
                border = BorderStroke(1.5.dp, GoldPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(2.dp, GoldPrimary, RoundedCornerShape(16.dp))
                            .clickable {
                                secretTapCount += 1
                                if (secretTapCount >= 5) {
                                    secretTapCount = 0
                                    if (isAdmin) onHiddenAdminUnlock()
                                }
                            }
                            .testTag("profile_rch_emblem")
                    ) {
                        AsyncLocalArt(R.drawable.img_rch_logo, "Real Casino Hub", Modifier.fillMaxSize())
                    }
                    if (isSignedIn && profile != null) {
                        Text(
                            profile.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldBright,
                            fontWeight = FontWeight.Bold
                        )
                        Text(profile.email, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusBadge(
                                label = profile.accountStatus.uppercase(),
                                color = if (profile.accountStatus == "active") EmeraldDeposit else CrimsonCrash
                            )
                            StatusBadge(
                                label = if (isEmailVerified) "EMAIL VERIFIED" else "UNVERIFIED EMAIL",
                                color = if (isEmailVerified) EmeraldDeposit else GoldBright
                            )
                        }
                        if (!isEmailVerified) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                TextButton(
                                    onClick = onSendVerificationEmail,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("send_email_verification_button")
                                ) {
                                    Icon(Icons.Filled.MarkEmailRead, null, tint = GoldBright, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Send Link", color = GoldBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                TextButton(
                                    onClick = onRefreshVerification,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("refresh_email_verification_button")
                                ) {
                                    Icon(Icons.Filled.Refresh, null, tint = EmeraldDeposit, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Check Status", color = EmeraldDeposit, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Text("Guest Player", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                        Text("Sign in with Google to sync wallet & account details.", fontSize = 11.sp, color = TextSecondary)
                        Button(
                            onClick = onSignInClick,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepObsidian),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_signin_button")
                        ) { Text("Sign in with Google", fontWeight = FontWeight.Bold) }
                    }
                }
            }

            if (isSignedIn && profile != null) {
                val hasConsoleAccess = isAdmin || !staffRole.isNullOrBlank()
                if (hasConsoleAccess) {
                    Button(
                        onClick = onHiddenAdminUnlock,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepObsidian),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_open_admin_button")
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isAdmin) "Open Admin Control Center"
                            else "Open ${staffRoleLabel(staffRole.orEmpty())} Console",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("DEPOSITED", formatPkr(profile.totalDeposited), EmeraldDeposit, Modifier.weight(1f))
                    StatCard("WITHDRAWN", formatPkr(profile.totalWithdrawn), GoldBright, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("WAGERED", formatPkr(profile.totalWagered), TextPrimary, Modifier.weight(1f))
                    StatCard("TOTAL WON", formatPkr(profile.totalWon), EmeraldDeposit, Modifier.weight(1f))
                }
                // Referral Invite Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoyalPlum,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val myCode = profile.referralCode.ifBlank { "RCH${profile.userId.take(6).uppercase()}" }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("YOUR REFERRAL CODE", fontSize = 9.sp, color = TextMuted, fontWeight = FontWeight.Bold)
                                Text(myCode, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = GoldBright)
                                Text("Invited: ${profile.referralCount} • Earned: ${formatPkr(profile.referralEarnings)}", fontSize = 10.sp, color = EmeraldDeposit)
                            }
                            TextButton(
                                onClick = {
                                    com.example.ui.components.copyTextToClipboard(context, "Referral Code", myCode)
                                    onCopyToast("Copied referral code: $myCode")
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, null, tint = GoldBright, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy", color = GoldBright, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        if (profile.referredByCode.isBlank()) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = inviteInput,
                                    onValueChange = { inviteInput = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(20) },
                                    label = { Text("Enter Friend's Code", fontSize = 10.sp) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GoldPrimary, unfocusedBorderColor = SurfaceBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { onLinkReferralCode(inviteInput) { ok -> if (ok) inviteInput = "" } },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeposit, contentColor = DeepObsidian),
                                    modifier = Modifier.height(48.dp)
                                ) { Text("Link", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                            }
                        } else {
                            Text("Invited by: ${profile.referredByCode}", fontSize = 10.sp, color = TextSecondary)
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoyalPlum,
                    border = BorderStroke(1.dp, SurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Remember Me", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("Keep Google session ready on this phone", color = TextMuted, fontSize = 10.sp)
                        }
                        Switch(
                            checked = rememberMe,
                            onCheckedChange = { enabled ->
                                rememberMe = enabled
                                AuthPreferences.setRememberMeEnabled(context, enabled)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DeepObsidian,
                                checkedTrackColor = GoldPrimary
                            ),
                            modifier = Modifier.testTag("profile_remember_me_switch")
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        signOutUser(
                            credentialManager = credentialManager,
                            scope = scope,
                            clearCredentialState = !rememberMe,
                            onSignOutComplete = onSignedOut
                        )
                    },
                    border = BorderStroke(1.dp, CrimsonCrash),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonCrash),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_signout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Sign Out", fontWeight = FontWeight.Bold)
                }
            }
        }

        // RIGHT: Account Registration Details + Recent Bets
        Surface(
            modifier = Modifier
                .weight(1.15f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(18.dp),
            color = RoyalPlum,
            border = BorderStroke(1.dp, SurfaceBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isSignedIn && profile != null) {
                    Text(
                        "Account Profile Details",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldBright,
                        fontWeight = FontWeight.Bold
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = firstName,
                            onValueChange = { firstName = it; formError = null },
                            label = { Text("First Name", fontSize = 11.sp) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_first_name_input")
                        )
                        OutlinedTextField(
                            value = lastName,
                            onValueChange = { lastName = it; formError = null },
                            label = { Text("Last Name", fontSize = 11.sp) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_last_name_input")
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            OutlinedButton(
                                onClick = { codeMenuExpanded = true },
                                border = BorderStroke(1.dp, SurfaceBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("profile_country_code_button")
                            ) {
                                Text(countryCode, color = GoldBright, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFontFamily)
                            }
                            DropdownMenu(
                                expanded = codeMenuExpanded,
                                onDismissRequest = { codeMenuExpanded = false }
                            ) {
                                SUPPORTED_COUNTRY_CODES.forEach { code ->
                                    DropdownMenuItem(
                                        text = { Text(code) },
                                        onClick = {
                                            countryCode = code
                                            codeMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = phoneNumber,
                            onValueChange = { input ->
                                phoneNumber = input.filter { it.isDigit() }.take(15)
                                formError = null
                            },
                            label = { Text("Phone Number", fontSize = 11.sp) },
                            placeholder = { Text("3001234567", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = fieldColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_phone_input")
                        )
                    }
                    val fullNamePreview = "$firstName $lastName".trim()
                    if (fullNamePreview.isNotBlank()) {
                        Text(
                            "Full Name: $fullNamePreview",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                    formError?.let { err ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Warning, null, tint = CrimsonCrash, modifier = Modifier.size(14.dp))
                            Text(err, color = CrimsonCrash, fontSize = 11.sp)
                        }
                    }
                    Button(
                        onClick = {
                            val err = validateProfileDetails(firstName, lastName, countryCode, phoneNumber)
                            if (err != null) {
                                formError = err
                                return@Button
                            }
                            savingProfile = true
                            onSaveProfileDetails(firstName, lastName, countryCode, phoneNumber) {
                                savingProfile = false
                            }
                        },
                        enabled = !savingProfile,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeposit, contentColor = DeepObsidian),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_save_details_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (savingProfile) "Saving..." else "Save Account Details", fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CardViolet,
                        border = BorderStroke(1.dp, SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Note: Email/Password sign-in, numeric Email OTP, and SMS Phone OTP require enabling those providers in Firebase Console and configuring a server-side OTP backend.",
                            fontSize = 10.sp,
                            color = TextMuted,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.History, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                    Text("Recent Bets", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                if (betHistory.isEmpty()) {
                    Text("No bets placed yet. Open any game in the lobby!", color = TextMuted, fontSize = 12.sp)
                } else {
                    betHistory.take(10).forEach { bet ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CardViolet,
                            border = BorderStroke(1.dp, SurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(bet.game.uppercase().replace("_", " "), fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 12.sp)
                                    Text("Stake ${formatPkr(bet.betAmount)} • Fee ${formatPkr(bet.commission)}", fontSize = 10.sp, color = TextSecondary)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        if (bet.outcome == "lost") "LOST" else formatMultiplier(bet.multiplier),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = if (bet.outcome == "lost") CrimsonCrash else EmeraldDeposit,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        if (bet.outcome == "lost") "-${formatPkr(bet.betAmount)}" else "+${formatPkr(bet.payout)}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = if (bet.outcome == "lost") CrimsonCrash else GoldBright,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                    Text("18+ Responsible Play • Real Casino Hub v1.0", fontSize = 10.sp, color = TextMuted)
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f))
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = RoyalPlum, border = BorderStroke(1.dp, SurfaceBorder)) {
        Column(Modifier.padding(10.dp)) {
            Text(label, fontSize = 9.sp, color = TextMuted, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(value, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = color)
        }
    }
}
