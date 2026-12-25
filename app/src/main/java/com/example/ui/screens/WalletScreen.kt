package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConfig
import com.example.data.generateQrBitmap
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.formatPkr
import com.example.data.validateWalletAccount
import com.example.ui.components.CasinoBgBrush
import com.example.ui.theme.CardViolet
import com.example.ui.theme.CrimsonCrash
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.EasyPaisaGreen
import com.example.ui.theme.EmeraldDeposit
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JazzCashRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PaykassmaBlue
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

@Composable
fun WalletScreen(
    isSignedIn: Boolean,
    profile: UserProfile?,
    appConfig: AppConfig,
    transactions: List<WalletTransaction>,
    onSignInClick: () -> Unit,
    onSubmitRequest: (
        type: String,
        method: String,
        amount: Double,
        accountNumber: String,
        accountTitle: String,
        referenceId: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onCopyToast: (String) -> Unit
) {
    val context = LocalContext.current
    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Deposit, 1 = Withdraw
    var method by remember { mutableStateOf("easypaisa") }
    var amountText by remember { mutableStateOf("") }
    var accountNumber by remember { mutableStateOf("") }
    var accountTitle by remember { mutableStateOf("") }
    var referenceId by remember { mutableStateOf("") }
    var inlineError by remember { mutableStateOf<String?>(null) }

    val isDeposit = tabIndex == 0
    val gatewayConfigured = appConfig.hasConfiguredGateway()
    val depositLockedByGateway = isDeposit && appConfig.requireConfiguredGateway && !gatewayConfigured
    val enabled = (if (isDeposit) appConfig.depositsEnabled else appConfig.withdrawalsEnabled) && !depositLockedByGateway
    val minAmount = if (isDeposit) appConfig.minDeposit else appConfig.minWithdraw

    // Generate real scannable QR code when qrPayload or receiver account is configured
    val qrContent = remember(appConfig.qrPayload, appConfig.easypaisaNumber, appConfig.jazzcashNumber, method) {
        when {
            appConfig.qrPayload.isNotBlank() -> appConfig.qrPayload.trim()
            method == "easypaisa" && appConfig.easypaisaNumber.isNotBlank() ->
                "easypaisa:${appConfig.easypaisaNumber.trim()}?title=${appConfig.easypaisaTitle.trim()}"
            method == "jazzcash" && appConfig.jazzcashNumber.isNotBlank() ->
                "jazzcash:${appConfig.jazzcashNumber.trim()}?title=${appConfig.jazzcashTitle.trim()}"
            else -> ""
        }
    }
    val qrBitmap = remember(qrContent) {
        if (qrContent.isNotBlank()) generateQrBitmap(qrContent, 420) else null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CasinoBgBrush)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Compact Landscape Balance Header
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = CardViolet,
            border = BorderStroke(1.5.dp, GoldPrimary)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = GoldBright, modifier = Modifier.size(24.dp))
                    Text("WALLET", fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (isSignedIn) formatPkr(profile?.walletBalance ?: 0.0) else "Sign in required",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = GoldBright
                    )
                }
                Text(
                    text = "Min Dep Rs.${appConfig.minDeposit.toInt()} • Min WD Rs.${appConfig.minWithdraw.toInt()}",
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
        }

        if (!isSignedIn) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Surface(shape = RoundedCornerShape(20.dp), color = CardViolet, border = BorderStroke(1.dp, SurfaceBorder)) {
                    Column(
                        Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Sign In to Manage Funds", style = MaterialTheme.typography.titleLarge, color = GoldBright)
                        Text("Access EasyPaisa, JazzCash, QR & Paykassma after signing in.", color = TextSecondary, fontSize = 12.sp)
                        Button(
                            onClick = onSignInClick,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeposit, contentColor = DeepObsidian),
                            modifier = Modifier.height(48.dp).testTag("wallet_signin_cta")
                        ) { Text("Sign in with Google", fontWeight = FontWeight.Bold) }
                    }
                }
            }
            return@Column
        }

        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // LEFT COLUMN: Deposit / Withdraw Form with Strict Validation
            Surface(
                modifier = Modifier.weight(1.1f).fillMaxHeight(),
                shape = RoundedCornerShape(16.dp),
                color = CardViolet,
                border = BorderStroke(1.dp, SurfaceBorder)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrimaryTabRow(
                        selectedTabIndex = tabIndex,
                        containerColor = DeepObsidian,
                        contentColor = GoldBright,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)),
                        indicator = {
                            TabRowDefaults.PrimaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabIndex, matchContentSize = false),
                                width = 64.dp,
                                height = 3.dp,
                                color = GoldPrimary
                            )
                        }
                    ) {
                        Tab(selected = tabIndex == 0, onClick = { tabIndex = 0; inlineError = null }, text = { Text("Deposit", fontWeight = FontWeight.Bold, fontSize = 12.sp) })
                        Tab(selected = tabIndex == 1, onClick = { tabIndex = 1; inlineError = null }, text = { Text("Withdraw", fontWeight = FontWeight.Bold, fontSize = 12.sp) })
                    }

                    if (depositLockedByGateway) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WarningAmber.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, WarningAmber),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                                Text(
                                    "Deposits are locked until Admin adds EasyPaisa, JazzCash, Paykassma, or a Payment QR code.",
                                    color = TextPrimary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = method == "easypaisa",
                            onClick = { method = "easypaisa"; inlineError = null },
                            label = { Text("EasyPaisa", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EasyPaisaGreen, selectedLabelColor = Color.White),
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                        FilterChip(
                            selected = method == "jazzcash",
                            onClick = { method = "jazzcash"; inlineError = null },
                            label = { Text("JazzCash", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = JazzCashRed, selectedLabelColor = Color.White),
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                        if (appConfig.paykassmaEnabled && isDeposit) {
                            FilterChip(
                                selected = method == "paykassma",
                                onClick = { method = "paykassma"; inlineError = null },
                                label = { Text("Paykassma", fontWeight = FontWeight.Bold, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PaykassmaBlue, selectedLabelColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' }; inlineError = null },
                        label = { Text("Amount (Min Rs. ${minAmount.toInt()})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GoldPrimary, unfocusedBorderColor = SurfaceBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                        modifier = Modifier.fillMaxWidth().testTag("wallet_amount_input")
                    )
                    OutlinedTextField(
                        value = accountNumber,
                        onValueChange = { accountNumber = it.take(40); inlineError = null },
                        label = { Text(if (method == "paykassma") "Paykassma Account / Ref" else "Pakistani Number (03XXXXXXXXX)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GoldPrimary, unfocusedBorderColor = SurfaceBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                        modifier = Modifier.fillMaxWidth().testTag("wallet_account_number_input")
                    )
                    OutlinedTextField(
                        value = accountTitle,
                        onValueChange = { accountTitle = it.take(80); inlineError = null },
                        label = { Text("Account Holder Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GoldPrimary, unfocusedBorderColor = SurfaceBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                        modifier = Modifier.fillMaxWidth().testTag("wallet_account_title_input")
                    )
                    if (isDeposit) {
                        OutlinedTextField(
                            value = referenceId,
                            onValueChange = { referenceId = it.take(80); inlineError = null },
                            label = { Text("TRX / Reference ID") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GoldPrimary, unfocusedBorderColor = SurfaceBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                            modifier = Modifier.fillMaxWidth().testTag("wallet_trx_input")
                        )
                    }

                    inlineError?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CrimsonCrash.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, CrimsonCrash),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = CrimsonCrash, modifier = Modifier.size(16.dp))
                                Text(err, color = Color(0xFFFFB4BE), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            val accErr = validateWalletAccount(method, accountNumber, accountTitle)
                            if (accErr != null) {
                                inlineError = accErr
                                return@Button
                            }
                            if (amt < minAmount) {
                                inlineError = "Minimum ${if (isDeposit) "deposit" else "withdrawal"} is ${formatPkr(minAmount)}."
                                return@Button
                            }
                            inlineError = null
                            onSubmitRequest(
                                if (isDeposit) "deposit" else "withdrawal",
                                method,
                                amt,
                                accountNumber,
                                accountTitle,
                                referenceId
                            ) {
                                amountText = ""
                                referenceId = ""
                            }
                        },
                        enabled = enabled,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDeposit) EmeraldDeposit else GoldPrimary,
                            contentColor = DeepObsidian
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("wallet_submit_button")
                    ) {
                        Text(
                            if (isDeposit) "SUBMIT DEPOSIT" else "REQUEST WITHDRAWAL",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // RIGHT COLUMN: Receiver Account + Real Scannable QR Code + History
            Column(
                modifier = Modifier.weight(0.95f).fillMaxHeight().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isDeposit && method != "paykassma") {
                    val receiverNum = if (method == "easypaisa") appConfig.easypaisaNumber else appConfig.jazzcashNumber
                    val receiverTitle = if (method == "easypaisa") appConfig.easypaisaTitle else appConfig.jazzcashTitle
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = RoyalPlum,
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (receiverNum.isNotBlank()) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Send to ${method.replaceFirstChar { it.uppercaseChar() }}", fontSize = 10.sp, color = GoldBright)
                                        Text(receiverNum, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                                        if (receiverTitle.isNotBlank()) {
                                            Text("Title: $receiverTitle", fontSize = 11.sp, color = TextSecondary)
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("Account Number", receiverNum))
                                            onCopyToast("Copied account number!")
                                        }
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", tint = GoldBright)
                                    }
                                }
                            } else {
                                Text("No ${method.replaceFirstChar { it.uppercaseChar() }} receiver added yet.", color = TextMuted, fontSize = 11.sp)
                            }

                            if (qrBitmap != null) {
                                Surface(shape = RoundedCornerShape(12.dp), color = Color.White, modifier = Modifier.padding(4.dp)) {
                                    Image(
                                        bitmap = qrBitmap.asImageBitmap(),
                                        contentDescription = "Scannable Payment QR Code",
                                        modifier = Modifier.size(136.dp).padding(6.dp)
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.QrCode2, contentDescription = null, tint = GoldBright, modifier = Modifier.size(14.dp))
                                    Text("Scan QR to Pay • Submit TRX ID after transfer", fontSize = 10.sp, color = GoldBright)
                                }
                            }
                        }
                    }
                } else if (isDeposit && method == "paykassma") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PaykassmaBlue.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, PaykassmaBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = PaykassmaBlue)
                            Text(
                                "Paykassma (${if (appConfig.paykassmaSandboxMode) "Sandbox" else "Live"} • Merchant: ${appConfig.paykassmaMerchantId.ifBlank { "Not set" }}). Auto-verification requires your server webhook backend.",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }

                Text("Recent Requests", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                if (transactions.isEmpty()) {
                    Surface(shape = RoundedCornerShape(12.dp), color = RoyalPlum, modifier = Modifier.fillMaxWidth()) {
                        Text("No deposit or withdrawal requests yet.", color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
                    }
                } else {
                    transactions.take(8).forEach { tx ->
                        val statusColor = when (tx.status) {
                            "completed" -> EmeraldDeposit
                            "rejected" -> CrimsonCrash
                            else -> WarningAmber
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RoyalPlum,
                            border = BorderStroke(1.dp, SurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text("${tx.type.uppercase()} • ${tx.method.uppercase()}", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 11.sp)
                                    Text("${tx.accountTitle} (${tx.accountNumber})", color = TextSecondary, fontSize = 10.sp)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(formatPkr(tx.amount), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = if (tx.type == "deposit") EmeraldDeposit else GoldBright, fontSize = 11.sp)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Icon(if (tx.status == "completed") Icons.Filled.CheckCircle else Icons.Filled.Schedule, contentDescription = null, tint = statusColor, modifier = Modifier.size(10.dp))
                                        Text(tx.status.uppercase(), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = statusColor)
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
