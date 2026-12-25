package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.AuthPreferences
import com.example.data.formatPkr
import com.example.data.onGoogleSignInClicked
import com.example.ui.theme.CardViolet
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeposit
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightPurple
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

val GoldBrush = Brush.linearGradient(
    colors = listOf(GoldBright, GoldPrimary, GoldDeep)
)

val CasinoBgBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFF1A0B3B), MidnightPurple, DeepObsidian)
)

@Composable
fun AsyncLocalArt(
    resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    val request = remember(context, resId) {
        ImageRequest.Builder(context)
            .data(resId)
            .crossfade(false)
            .precision(Precision.INEXACT)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        modifier = modifier,
        contentScale = contentScale
    )
}

/**
 * Top lobby header echoing the reference casino screenshot:
 * RCH emblem + Golden PKR Balance Pill + Green DEPOSIT button
 */
@Composable
fun RchTopBar(
    isSignedIn: Boolean,
    balance: Double,
    onDepositClick: () -> Unit,
    onSignInClick: () -> Unit,
    onLogoClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF230F4C), Color(0xFF15082E))
                )
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // RCH Monogram Icon
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.5.dp, GoldPrimary, RoundedCornerShape(12.dp))
                .clickable(onClick = onLogoClick)
                .testTag("header_logo_button"),
            contentAlignment = Alignment.Center
        ) {
            AsyncLocalArt(
                resId = R.drawable.img_rch_logo,
                contentDescription = "Real Casino Hub Logo",
                modifier = Modifier.fillMaxSize()
            )
        }

        // Balance pill (gold frame)
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("header_balance_pill"),
            shape = RoundedCornerShape(14.dp),
            color = DeepObsidian.copy(alpha = 0.85f),
            border = BorderStroke(1.5.dp, GoldBrush),
            onClick = { if (isSignedIn) onDepositClick() else onSignInClick() }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(
                    imageVector = Icons.Filled.AccountBalanceWallet,
                    contentDescription = "Wallet",
                    tint = GoldBright,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isSignedIn) formatPkr(balance) else "Guest • Sign In",
                    fontFamily = if (isSignedIn) JetBrainsMonoFontFamily else MaterialTheme.typography.labelLarge.fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isSignedIn) 13.sp else 12.sp,
                    color = GoldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Green DEPOSIT button (matches reference BUY button)
        Button(
            onClick = { if (isSignedIn) onDepositClick() else onSignInClick() },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldDeposit,
                contentColor = DeepObsidian
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            modifier = Modifier
                .height(48.dp)
                .border(1.dp, GoldBright.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                .testTag("header_deposit_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(2.dp))
            Text(
                text = if (isSignedIn) "DEPOSIT" else "JOIN",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun SubScreenHeader(
    title: String,
    balance: Double,
    isSignedIn: Boolean,
    onBack: () -> Unit,
    onWalletClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1A0B38))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("subscreen_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = GoldBright
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Surface(
            onClick = onWalletClick,
            shape = RoundedCornerShape(12.dp),
            color = DeepObsidian,
            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.7f)),
            modifier = Modifier
                .height(48.dp)
                .testTag("subscreen_balance_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isSignedIn) formatPkr(balance) else "Sign In",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldBright
                )
            }
        }
        Spacer(Modifier.width(4.dp))
    }
}

/**
 * Angled vertical ribbon banner matching the reference screenshot's left category tags.
 */
@Composable
fun CategoryRibbon(
    title: String,
    subtitle: String,
    topColor: Color,
    bottomColor: Color,
    modifier: Modifier = Modifier
) {
    val chevronShape = remember {
        GenericShape { size, _ ->
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height * 0.78f)
            lineTo(size.width / 2f, size.height)
            lineTo(0f, size.height * 0.78f)
            close()
        }
    }
    Box(
        modifier = modifier
            .width(82.dp)
            .height(142.dp)
            .clip(chevronShape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .border(1.5.dp, GoldPrimary.copy(alpha = 0.55f), chevronShape)
            .padding(horizontal = 6.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = GoldBright,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Clean player Sign-In dialog with Google Sign-In via Jetpack Credential Manager.
 * Deliberately contains ZERO mention of Admin Dashboard per user specification.
 */
@Composable
fun SignInPromptDialog(
    onDismiss: () -> Unit,
    onSignedIn: () -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var rememberMe by remember(context) { mutableStateOf(AuthPreferences.isRememberMeEnabled(context)) }
    var copiedNotice by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        containerColor = CardViolet,
        titleContentColor = GoldBright,
        textContentColor = TextSecondary,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.5.dp, GoldPrimary, RoundedCornerShape(12.dp))
            ) {
                AsyncLocalArt(
                    resId = R.drawable.img_rch_logo,
                    contentDescription = "RCH Logo",
                    modifier = Modifier.fillMaxSize()
                )
            }
        },
        title = {
            Text(
                text = "Sign In to Play",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 220.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Sign in with Google to access your wallet, EasyPaisa / JazzCash deposits, Ludo rooms, and complete your player profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = EmeraldDeposit,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Verified by Firebase Google Auth",
                        fontSize = 11.sp,
                        color = EmeraldDeposit,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            rememberMe = !rememberMe
                            AuthPreferences.setRememberMeEnabled(context, rememberMe)
                        }
                        .padding(vertical = 2.dp)
                        .testTag("signin_remember_me_row"),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Checkbox(
                        checked = rememberMe,
                        onCheckedChange = { checked ->
                            rememberMe = checked
                            AuthPreferences.setRememberMeEnabled(context, checked)
                        },
                        colors = CheckboxDefaults.colors(
                            checkedColor = GoldPrimary,
                            checkmarkColor = DeepObsidian,
                            uncheckedColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("signin_remember_me_checkbox")
                    )
                    Text(
                        text = "Remember me on this device",
                        fontSize = 12.sp,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
                errorMessage?.let { err ->
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF451420),
                        border = BorderStroke(1.dp, Color(0xFFFF4D6D)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = err,
                                color = Color(0xFFFFCCD5),
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                            TextButton(
                                onClick = {
                                    copyTextToClipboard(context, "Error Details", err)
                                    copiedNotice = true
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .height(48.dp)
                                    .testTag("copy_auth_error_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy error details",
                                    tint = GoldBright,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (copiedNotice) "Copied" else "Copy Details",
                                    fontSize = 11.sp,
                                    color = GoldBright,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    isLoading = true
                    errorMessage = null
                    copiedNotice = false
                    AuthPreferences.setRememberMeEnabled(context, rememberMe)
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            errorMessage = null
                            onSignedIn()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                            onError(msg)
                        },
                        scope = scope,
                        onAuthCancelled = { isLoading = false }
                    )
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldPrimary,
                    contentColor = DeepObsidian
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("google_signin_confirm_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = DeepObsidian,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Sign in with Google", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Continue Browsing", color = TextSecondary)
            }
        }
    )
}

@Composable
fun DepositRequiredDialog(
    minDeposit: Double,
    onDismiss: () -> Unit,
    onGoToDeposit: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardViolet,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = GoldBright,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = "Deposit Required",
                style = MaterialTheme.typography.titleLarge,
                color = GoldBright,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "Your wallet balance is insufficient to place this bet. Deposit at least ${formatPkr(minDeposit)} via EasyPaisa or JazzCash to start playing.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Button(
                onClick = onGoToDeposit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldDeposit,
                    contentColor = DeepObsidian
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("deposit_required_cta")
            ) {
                Text("Deposit Now", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, SurfaceBorder),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Later", color = TextSecondary)
            }
        }
    )
}

@Composable
fun BetAmountChips(
    currentAmount: Double,
    minBet: Double,
    maxBet: Double,
    onAmountSelected: (Double) -> Unit
) {
    val presets = listOf(10.0, 50.0, 100.0, 500.0, 1000.0)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        presets.forEach { preset ->
            val selected = currentAmount == preset
            val enabled = preset in minBet..maxBet
            Surface(
                onClick = { if (enabled) onAmountSelected(preset) },
                enabled = enabled,
                shape = RoundedCornerShape(10.dp),
                color = if (selected) GoldPrimary else RoyalPlum,
                border = BorderStroke(
                    1.dp,
                    if (selected) GoldBright else SurfaceBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (preset >= 1000) "1K" else preset.toInt().toString(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = if (selected) DeepObsidian else TextPrimary
                    )
                }
            }
        }
    }
}

fun copyTextToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}
