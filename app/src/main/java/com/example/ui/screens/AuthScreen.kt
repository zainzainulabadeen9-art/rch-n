package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.AuthPreferences
import com.example.data.SUPPORTED_COUNTRY_CODES
import com.example.data.computePasswordStrength
import com.example.data.onGoogleSignInClicked
import com.example.ui.components.AsyncLocalArt
import com.example.ui.components.GoldBrush
import com.example.ui.theme.CardViolet
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.CrimsonCrash
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.EmeraldDeposit
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightPurple
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

data class PendingProfileDraft(
    val firstName: String,
    val lastName: String,
    val countryCode: String,
    val phoneNumber: String
)

/**
 * Full-screen luxury landscape Sign-In / Sign-Up hub.
 * Displays Google, Email, and Phone methods clearly.
 * Google Sign-In executes real Credential Manager -> Firebase Auth.
 * Email & Phone forms validate cleanly and honestly surface Firebase Console activation notices
 * (zero fake OTPs, zero simulated logins, zero hardcoded passwords).
 */
@Composable
fun AuthScreen(
    onSignedIn: (PendingProfileDraft?) -> Unit,
    onContinueGuest: () -> Unit,
    onError: (String) -> Unit
) {
    BackHandler(onBack = onContinueGuest)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var authMode by remember { mutableIntStateOf(0) } // 0 = Sign In, 1 = Sign Up
    var methodTab by remember { mutableIntStateOf(0) } // 0 = Google, 1 = Email, 2 = Phone
    var rememberMe by remember { mutableStateOf(true) }
    LaunchedEffect(context) {
        rememberMe = withContext(Dispatchers.IO) {
            AuthPreferences.isRememberMeEnabled(context)
        }
    }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoNotice by remember { mutableStateOf<String?>(null) }
    var copiedNotice by remember { mutableStateOf(false) }

    // Shared form state
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var countryCode by remember { mutableStateOf("+92") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var codeMenuOpen by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = GoldPrimary,
        unfocusedBorderColor = SurfaceBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedLabelColor = GoldBright,
        unfocusedLabelColor = TextSecondary,
        cursorColor = GoldPrimary
    )

    fun launchGoogle(draft: PendingProfileDraft? = null) {
        isLoading = true
        errorMessage = null
        infoNotice = null
        copiedNotice = false
        AuthPreferences.setRememberMeEnabled(context, rememberMe)
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onSignedIn(draft)
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
                onError(msg)
            },
            scope = scope,
            onAuthCancelled = { isLoading = false }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF1F0942), MidnightPurple, DeepObsidian)
                )
            )
    ) {
        // Ambient radial gold & amethyst glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GoldPrimary.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.35f),
                    radius = size.width * 0.36f
                ),
                radius = size.width * 0.36f,
                center = Offset(size.width * 0.22f, size.height * 0.35f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF7C3AED).copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.82f),
                    radius = size.width * 0.32f
                ),
                radius = size.width * 0.32f,
                center = Offset(size.width * 0.85f, size.height * 0.82f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // LEFT PANEL: Royal Brand Hero & Highlights
            Column(
                modifier = Modifier
                    .weight(0.85f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onContinueGuest,
                        modifier = Modifier.testTag("auth_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Lobby",
                            tint = GoldBright
                        )
                    }
                    Text(
                        text = "Browse as Guest",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(onClick = onContinueGuest)
                    )
                }

                Column(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(2.dp, GoldBrush, RoundedCornerShape(18.dp))
                    ) {
                        AsyncLocalArt(R.drawable.img_rch_logo, "Real Casino Hub", Modifier.fillMaxSize())
                    }
                    Text(
                        text = "REAL CASINO HUB",
                        fontFamily = CinzelFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GoldBright,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Pakistan's sleek horizontal arena for trending games, live match betting, and instant EasyPaisa / JazzCash wallets.",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 17.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    HeroFeatureRow(Icons.Filled.SportsCricket, "Live Cricket, Volleyball & Custom Matches", EmeraldDeposit)
                    HeroFeatureRow(Icons.Filled.LiveTv, "Watch Live HTTPS Match Streams & Bet", GoldBright)
                    HeroFeatureRow(Icons.Filled.Security, "Starts at Rs. 0 • Secure Firebase Sync", Color(0xFF7CC4FF))
                }

                Text(
                    text = "18+ Responsible Play • Real Casino Hub",
                    fontSize = 10.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            // RIGHT PANEL: Interactive Multi-Method Auth Card
            Surface(
                modifier = Modifier
                    .weight(1.25f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(22.dp),
                color = CardViolet.copy(alpha = 0.96f),
                border = BorderStroke(1.5.dp, GoldPrimary.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Sign In / Sign Up segmented switch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DeepObsidian)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ModePill(
                            label = "SIGN IN",
                            selected = authMode == 0,
                            modifier = Modifier.weight(1f).testTag("auth_mode_signin"),
                            onClick = { authMode = 0; errorMessage = null; infoNotice = null }
                        )
                        ModePill(
                            label = "SIGN UP",
                            selected = authMode == 1,
                            modifier = Modifier.weight(1f).testTag("auth_mode_signup"),
                            onClick = { authMode = 1; errorMessage = null; infoNotice = null }
                        )
                    }

                    // 3 Visible Method Selector Chips: Google / Email / Phone
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = methodTab == 0,
                            onClick = { methodTab = 0; errorMessage = null; infoNotice = null },
                            label = { Text("Google", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                            leadingIcon = { Icon(Icons.Filled.AccountCircle, null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldPrimary,
                                selectedLabelColor = DeepObsidian,
                                selectedLeadingIconColor = DeepObsidian
                            ),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("auth_tab_google")
                        )
                        FilterChip(
                            selected = methodTab == 1,
                            onClick = { methodTab = 1; errorMessage = null; infoNotice = null },
                            label = { Text("Email", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                            leadingIcon = { Icon(Icons.Filled.Email, null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldPrimary,
                                selectedLabelColor = DeepObsidian,
                                selectedLeadingIconColor = DeepObsidian
                            ),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("auth_tab_email")
                        )
                        FilterChip(
                            selected = methodTab == 2,
                            onClick = { methodTab = 2; errorMessage = null; infoNotice = null },
                            label = { Text("Phone", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                            leadingIcon = { Icon(Icons.Filled.PhoneAndroid, null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldPrimary,
                                selectedLabelColor = DeepObsidian,
                                selectedLeadingIconColor = DeepObsidian
                            ),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("auth_tab_phone")
                        )
                    }

                    when (methodTab) {
                        0 -> {
                            // GOOGLE SIGN-IN (100% Live)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = RoyalPlum,
                                border = BorderStroke(1.dp, SurfaceBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Filled.VerifiedUser, null, tint = EmeraldDeposit, modifier = Modifier.size(18.dp))
                                        Text("Instant Verified Login", color = EmeraldDeposit, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                    Text(
                                        text = if (authMode == 0)
                                            "Sign in securely with your Google account. New accounts start at Rs. 0.00."
                                        else
                                            "Create your Real Casino Hub account instantly with Google — then complete your phone & name in Profile.",
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = { launchGoogle() },
                                        enabled = !isLoading,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = GoldPrimary,
                                            contentColor = DeepObsidian
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("auth_google_submit_button")
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = DeepObsidian,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(Icons.Filled.AccountCircle, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                if (authMode == 0) "CONTINUE WITH GOOGLE" else "SIGN UP WITH GOOGLE",
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            // EMAIL + PASSWORD (Complete UI + Honest Firebase Console notice)
                            if (authMode == 1) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = firstName,
                                        onValueChange = { firstName = it; errorMessage = null },
                                        label = { Text("First Name", fontSize = 11.sp) },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier.weight(1f).testTag("auth_first_name_input")
                                    )
                                    OutlinedTextField(
                                        value = lastName,
                                        onValueChange = { lastName = it; errorMessage = null },
                                        label = { Text("Last Name", fontSize = 11.sp) },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier.weight(1f).testTag("auth_last_name_input")
                                    )
                                }
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box {
                                        OutlinedButton(
                                            onClick = { codeMenuOpen = true },
                                            border = BorderStroke(1.dp, SurfaceBorder),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(54.dp)
                                        ) {
                                            Text(countryCode, color = GoldBright, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                                        }
                                        DropdownMenu(expanded = codeMenuOpen, onDismissRequest = { codeMenuOpen = false }) {
                                            SUPPORTED_COUNTRY_CODES.forEach { code ->
                                                DropdownMenuItem(text = { Text(code) }, onClick = { countryCode = code; codeMenuOpen = false })
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = phone,
                                        onValueChange = { phone = it.filter { c -> c.isDigit() }.take(15); errorMessage = null },
                                        label = { Text("Phone Number", fontSize = 11.sp) },
                                        placeholder = { Text("3001234567", fontSize = 11.sp) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        colors = fieldColors,
                                        modifier = Modifier.weight(1f).testTag("auth_email_phone_input")
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it; errorMessage = null },
                                label = { Text("Email Address", fontSize = 11.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth().testTag("auth_email_input")
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it; errorMessage = null },
                                label = { Text(if (authMode == 1) "Strong Password" else "Password", fontSize = 11.sp) },
                                singleLine = true,
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = "Toggle password visibility",
                                            tint = TextSecondary
                                        )
                                    }
                                },
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
                            )
                            if (authMode == 1) {
                                val (strength, label) = computePasswordStrength(password)
                                if (password.isNotEmpty()) {
                                    val barColor = when {
                                        strength < 0.5f -> CrimsonCrash
                                        strength < 0.8f -> WarningAmber
                                        else -> EmeraldDeposit
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        LinearProgressIndicator(
                                            progress = { strength },
                                            color = barColor,
                                            trackColor = DeepObsidian,
                                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp))
                                        )
                                        Text("Password strength: $label", fontSize = 10.sp, color = barColor, fontWeight = FontWeight.Bold)
                                    }
                                }
                                OutlinedTextField(
                                    value = confirmPassword,
                                    onValueChange = { confirmPassword = it; errorMessage = null },
                                    label = { Text("Confirm Password", fontSize = 11.sp) },
                                    singleLine = true,
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth().testTag("auth_confirm_password_input")
                                )
                            }
                            Button(
                                onClick = {
                                    if (!email.contains("@") || !email.contains(".")) {
                                        errorMessage = "Enter a valid email address."
                                        return@Button
                                    }
                                    if (password.length < 8) {
                                        errorMessage = "Password must be at least 8 characters."
                                        return@Button
                                    }
                                    if (authMode == 1) {
                                        if (firstName.trim().length < 2 || lastName.trim().length < 2) {
                                            errorMessage = "Enter both your first name and last name."
                                            return@Button
                                        }
                                        if (password != confirmPassword) {
                                            errorMessage = "Passwords do not match."
                                            return@Button
                                        }
                                    }
                                    infoNotice = "Direct Email/Password sign-in requires enabling the Email/Password provider in Firebase Console (Authentication → Sign-in method). Tap below to sign in right now with Google and automatically save your entered name & phone!"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepObsidian),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("auth_email_submit_button")
                            ) {
                                Text(if (authMode == 0) "SIGN IN WITH EMAIL" else "CREATE ACCOUNT", fontWeight = FontWeight.ExtraBold)
                            }
                            OutlinedButton(
                                onClick = {
                                    val draft = if (firstName.trim().length >= 2 && lastName.trim().length >= 2) {
                                        PendingProfileDraft(firstName.trim(), lastName.trim(), countryCode, phone.filter { it.isDigit() })
                                    } else null
                                    launchGoogle(draft)
                                },
                                enabled = !isLoading,
                                border = BorderStroke(1.dp, EmeraldDeposit),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldDeposit),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("auth_email_google_bridge_button")
                            ) {
                                Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Continue with Google & Save Details", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        2 -> {
                            // PHONE NUMBER LOGIN / SIGNUP (Honest SMS Provider Notice — zero fake OTPs)
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box {
                                    OutlinedButton(
                                        onClick = { codeMenuOpen = true },
                                        border = BorderStroke(1.dp, SurfaceBorder),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(54.dp)
                                    ) {
                                        Text(countryCode, color = GoldBright, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                                    }
                                    DropdownMenu(expanded = codeMenuOpen, onDismissRequest = { codeMenuOpen = false }) {
                                        SUPPORTED_COUNTRY_CODES.forEach { code ->
                                            DropdownMenuItem(text = { Text(code) }, onClick = { countryCode = code; codeMenuOpen = false })
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = { phone = it.filter { c -> c.isDigit() }.take(15); errorMessage = null },
                                    label = { Text("Mobile Number", fontSize = 11.sp) },
                                    placeholder = { Text("3001234567", fontSize = 11.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f).testTag("auth_phone_input")
                                )
                            }
                            Button(
                                onClick = {
                                    if (phone.length < 7) {
                                        errorMessage = "Enter a valid mobile number (7–15 digits)."
                                        return@Button
                                    }
                                    infoNotice = "Real SMS OTP requires enabling Firebase Phone Auth, Blaze billing, and Pakistan (+92) SMS region policy in Firebase Console. Tap below to continue with verified Google Sign-In and link $countryCode$phone to your profile."
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DeepObsidian),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("auth_phone_submit_button")
                            ) {
                                Text("VERIFY PHONE & CONTINUE", fontWeight = FontWeight.ExtraBold)
                            }
                            OutlinedButton(
                                onClick = {
                                    val draft = if (phone.length >= 7) {
                                        PendingProfileDraft("", "", countryCode, phone.filter { it.isDigit() })
                                    } else null
                                    launchGoogle(draft)
                                },
                                enabled = !isLoading,
                                border = BorderStroke(1.dp, EmeraldDeposit),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldDeposit),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Continue with Google & Link Number", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Remember Me row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                rememberMe = !rememberMe
                                AuthPreferences.setRememberMeEnabled(context, rememberMe)
                            }
                    ) {
                        Checkbox(
                            checked = rememberMe,
                            onCheckedChange = {
                                rememberMe = it
                                AuthPreferences.setRememberMeEnabled(context, it)
                            },
                            colors = CheckboxDefaults.colors(checkedColor = GoldPrimary, checkmarkColor = DeepObsidian)
                        )
                        Text("Remember me on this device", fontSize = 12.sp, color = TextPrimary)
                    }

                    // Info Notice
                    infoNotice?.let { info ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1F2D4A),
                            border = BorderStroke(1.dp, Color(0xFF60A5FA)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Filled.Info, null, tint = Color(0xFF93C5FD), modifier = Modifier.size(16.dp))
                                Text(info, color = Color(0xFFDBEAFE), fontSize = 11.sp, lineHeight = 15.sp)
                            }
                        }
                    }

                    // Error Box with Copy Details
                    errorMessage?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF451420),
                            border = BorderStroke(1.dp, CrimsonCrash),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(err, color = Color(0xFFFFCCD5), fontSize = 11.sp, fontFamily = JetBrainsMonoFontFamily)
                                TextButton(
                                    onClick = {
                                        com.example.ui.components.copyTextToClipboard(context, "Auth Error", err)
                                        copiedNotice = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.align(Alignment.End).height(48.dp)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, null, tint = GoldBright, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (copiedNotice) "Copied" else "Copy Details", color = GoldBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
private fun HeroFeatureRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(15.dp))
        }
        Text(text, fontSize = 11.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ModePill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (selected) GoldPrimary else Color.Transparent,
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                color = if (selected) DeepObsidian else TextSecondary
            )
        }
    }
}
