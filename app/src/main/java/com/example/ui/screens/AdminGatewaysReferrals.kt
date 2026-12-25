package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConfig
import com.example.data.GATEWAY_PROVIDERS
import com.example.data.PaymentGatewayConfig
import com.example.data.UserProfile
import com.example.data.formatPkr
import com.example.data.generateQrBitmap
import com.example.data.isValidHttpsUrl
import com.example.ui.theme.JetBrainsMonoFontFamily

/**
 * Corporate White & Blue Payment Gateways Hub:
 * - Add / Edit / Toggle / Delete dynamic payment gateways (Paykassma, EasyPaisa, JazzCash, Safepay, Bank/Raast, Stripe, Custom API)
 * - HTTPS API endpoint, Webhook URL, Merchant ID, Public Key, Secret Env Key Reference (zero raw secrets stored in Firestore!)
 * - Clear Step-by-Step API Attachment Guide
 * - Legacy EasyPaisa / JazzCash / Scannable QR deposit setup & limits
 */
@Composable
fun AdminGatewaysTab(
    config: AppConfig,
    gateways: List<PaymentGatewayConfig>,
    onSaveConfig: (AppConfig, String) -> Unit,
    onSaveGateway: (PaymentGatewayConfig, (Boolean) -> Unit) -> Unit,
    onDeleteGateway: (String) -> Unit
) {
    var editingId by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var provider by remember { mutableStateOf("paykassma") }
    var mode by remember { mutableStateOf("sandbox") }
    var apiEndpointUrl by remember { mutableStateOf("") }
    var webhookUrl by remember { mutableStateOf("") }
    var merchantId by remember { mutableStateOf("") }
    var publicKey by remember { mutableStateOf("") }
    var secretEnvKeyName by remember { mutableStateOf("PAYKASSMA_SECRET_KEY") }
    var accountNumber by remember { mutableStateOf("") }
    var accountTitle by remember { mutableStateOf("") }
    var minAmt by remember { mutableStateOf("200") }
    var maxAmt by remember { mutableStateOf("500000") }
    var instructions by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    // Legacy quick deposit & QR settings
    var epNum by remember(config.easypaisaNumber) { mutableStateOf(config.easypaisaNumber) }
    var epTitle by remember(config.easypaisaTitle) { mutableStateOf(config.easypaisaTitle) }
    var jcNum by remember(config.jazzcashNumber) { mutableStateOf(config.jazzcashNumber) }
    var jcTitle by remember(config.jazzcashTitle) { mutableStateOf(config.jazzcashTitle) }
    var qrPayload by remember(config.qrPayload) { mutableStateOf(config.qrPayload) }
    var minDep by remember(config.minDeposit) { mutableStateOf(config.minDeposit.toInt().toString()) }
    var minWd by remember(config.minWithdraw) { mutableStateOf(config.minWithdraw.toInt().toString()) }
    var requireGateway by remember(config.requireConfiguredGateway) { mutableStateOf(config.requireConfiguredGateway) }
    val qrPreview = remember(qrPayload) {
        if (qrPayload.isNotBlank()) generateQrBitmap(qrPayload.trim(), 240) else null
    }

    AdminSectionHeader(
        title = "Payment Gateways & API Hub",
        subtitle = "Attach Paykassma, EasyPaisa, JazzCash, Safepay, Bank/Raast, Stripe, or any Custom HTTPS API."
    )

    // API Attachment Security Guide
    AdminCard(backgroundColor = AdminColors.SurfaceTint, borderColor = AdminColors.BluePrimary.copy(alpha = 0.35f)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Security, null, tint = AdminColors.BluePrimary, modifier = Modifier.size(18.dp))
                Text("How to Attach a Real Payment Gateway API Safely", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AdminColors.BlueDeep)
            }
            Text(
                "1) Enter your Merchant ID, Public Key, HTTPS API Endpoint, and Webhook URL below.\n" +
                    "2) NEVER paste private/secret API keys inside the app or Firestore. Enter only the secret variable name (e.g. PAYKASSMA_SECRET_KEY) and store the actual secret inside your backend server / Cloud Functions Secrets panel.\n" +
                    "3) Point your gateway's webhook callback to your HTTPS server to verify payments and update user wallets automatically.",
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = AdminColors.TextBody
            )
        }
    }

    // Add / Edit Dynamic Gateway Form
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminCard(modifier = Modifier.weight(1.3f), borderColor = AdminColors.BluePrimary.copy(alpha = 0.45f)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (editingId.isBlank()) "Add New Payment Gateway" else "Edit Gateway Configuration",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = AdminColors.TextDark
                    )
                    AdminStatusBadge(
                        text = mode.uppercase(),
                        textColor = if (mode == "live") AdminColors.Success else AdminColors.Warning,
                        bgColor = if (mode == "live") AdminColors.SuccessBg else AdminColors.WarningBg,
                        dot = true
                    )
                }

                // Provider selector
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GATEWAY_PROVIDERS.forEach { (key, label) ->
                        FilterChip(
                            selected = provider == key,
                            onClick = {
                                provider = key
                                if (secretEnvKeyName.isBlank() || editingId.isBlank()) {
                                    secretEnvKeyName = "${key.uppercase()}_SECRET_KEY"
                                }
                            },
                            label = { Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AdminColors.BluePrimary,
                                selectedLabelColor = Color.White,
                                containerColor = AdminColors.BgCanvas,
                                labelColor = AdminColors.TextBody
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminInputField("Gateway Display Name", name, { name = it; formError = null }, Modifier.weight(1.2f), "e.g. Paykassma PK Live")
                    FilterChip(
                        selected = mode == "sandbox",
                        onClick = { mode = "sandbox" },
                        label = { Text("SANDBOX", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.WarningBg, selectedLabelColor = AdminColors.Warning),
                        modifier = Modifier.height(48.dp)
                    )
                    FilterChip(
                        selected = mode == "live",
                        onClick = { mode = "live" },
                        label = { Text("LIVE", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.SuccessBg, selectedLabelColor = AdminColors.Success),
                        modifier = Modifier.height(48.dp)
                    )
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminInputField("Merchant / Store ID", merchantId, { merchantId = it }, Modifier.weight(1f), "MCH-10023")
                    AdminInputField("Public API Key (non-secret)", publicKey, { publicKey = it }, Modifier.weight(1f), "pk_live_...")
                }

                AdminInputField("HTTPS API Endpoint URL", apiEndpointUrl, { apiEndpointUrl = it; formError = null }, Modifier.fillMaxWidth(), "https://api.paykassma.com/v1")
                AdminInputField("HTTPS Webhook Callback URL", webhookUrl, { webhookUrl = it; formError = null }, Modifier.fillMaxWidth(), "https://your-server.com/webhooks/payment")

                AdminInputField(
                    label = "Server Secret Env Key Name (NOT the secret itself!)",
                    value = secretEnvKeyName,
                    onChange = { secretEnvKeyName = it.uppercase().replace(Regex("[^A-Z0-9_]"), "_") },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "PAYKASSMA_SECRET_KEY"
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminInputField("Account / Wallet No.", accountNumber, { accountNumber = it }, Modifier.weight(1f), "03XX...", KeyboardType.Phone)
                    AdminInputField("Account Title", accountTitle, { accountTitle = it }, Modifier.weight(1f), "Company Name")
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminInputField("Min PKR", minAmt, { minAmt = it.filter { c -> c.isDigit() } }, Modifier.weight(1f), keyboardType = KeyboardType.Number)
                    AdminInputField("Max PKR", maxAmt, { maxAmt = it.filter { c -> c.isDigit() } }, Modifier.weight(1f), keyboardType = KeyboardType.Number)
                }

                AdminInputField("Player Instructions", instructions, { instructions = it }, Modifier.fillMaxWidth(), "Send amount and enter TRX ID")

                formError?.let {
                    Surface(shape = RoundedCornerShape(8.dp), color = AdminColors.DangerBg, modifier = Modifier.fillMaxWidth()) {
                        Text(it, color = AdminColors.Danger, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(8.dp))
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminPrimaryButton(
                        text = if (editingId.isBlank()) "ATTACH GATEWAY" else "UPDATE GATEWAY",
                        icon = Icons.Filled.Add,
                        modifier = Modifier.weight(1f).testTag("admin_add_gateway_button"),
                        onClick = {
                            if (name.trim().length < 2) {
                                formError = "Enter a gateway name."
                                return@AdminPrimaryButton
                            }
                            if (!isValidHttpsUrl(apiEndpointUrl) || !isValidHttpsUrl(webhookUrl)) {
                                formError = "API Endpoint and Webhook URLs must start with https://"
                                return@AdminPrimaryButton
                            }
                            onSaveGateway(
                                PaymentGatewayConfig(
                                    id = editingId,
                                    name = name.trim(),
                                    provider = provider,
                                    mode = mode,
                                    enabled = true,
                                    apiEndpointUrl = apiEndpointUrl.trim(),
                                    webhookUrl = webhookUrl.trim(),
                                    merchantId = merchantId.trim(),
                                    publicKey = publicKey.trim(),
                                    secretEnvKeyName = secretEnvKeyName.trim(),
                                    accountNumber = accountNumber.trim(),
                                    accountTitle = accountTitle.trim(),
                                    minAmount = minAmt.toDoubleOrNull() ?: 200.0,
                                    maxAmount = maxAmt.toDoubleOrNull() ?: 500000.0,
                                    instructions = instructions.trim()
                                )
                            ) { ok ->
                                if (ok) {
                                    editingId = ""; name = ""; apiEndpointUrl = ""; webhookUrl = ""
                                    merchantId = ""; publicKey = ""; accountNumber = ""; accountTitle = ""; instructions = ""
                                }
                            }
                        }
                    )
                    if (editingId.isNotBlank()) {
                        OutlinedButton(onClick = { editingId = ""; name = "" }, modifier = Modifier.height(48.dp)) {
                            Text("Cancel", color = AdminColors.TextBody)
                        }
                    }
                }
            }
        }

        // Right Column: Quick Manual EasyPaisa / JazzCash / QR / Limits
        Column(Modifier.weight(0.95f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminCard {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.AccountBalance, null, tint = AdminColors.BluePrimary, modifier = Modifier.size(18.dp))
                        Text("Quick EasyPaisa / JazzCash & Limits", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AdminColors.TextDark)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AdminInputField("Min Deposit", minDep, { minDep = it.filter { c -> c.isDigit() } }, Modifier.weight(1f), keyboardType = KeyboardType.Number)
                        AdminInputField("Min Withdraw", minWd, { minWd = it.filter { c -> c.isDigit() } }, Modifier.weight(1f), keyboardType = KeyboardType.Number)
                    }
                    AdminInputField("EasyPaisa Number", epNum, { epNum = it }, Modifier.fillMaxWidth(), "03XXXXXXXXX", KeyboardType.Phone)
                    AdminInputField("EasyPaisa Title", epTitle, { epTitle = it }, Modifier.fillMaxWidth())
                    AdminInputField("JazzCash Number", jcNum, { jcNum = it }, Modifier.fillMaxWidth(), "03XXXXXXXXX", KeyboardType.Phone)
                    AdminInputField("JazzCash Title", jcTitle, { jcTitle = it }, Modifier.fillMaxWidth())
                }
            }
            AdminCard {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.QrCode2, null, tint = AdminColors.BluePrimary, modifier = Modifier.size(18.dp))
                        Text("Deposit QR Code", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AdminColors.TextDark)
                    }
                    AdminSwitchRow("Lock Deposits Until Gateway Set", "", requireGateway) { requireGateway = it }
                    AdminInputField("QR Payload / Raast / IBAN", qrPayload, { qrPayload = it }, Modifier.fillMaxWidth())
                    if (qrPreview != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, AdminColors.BorderLight),
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Image(qrPreview.asImageBitmap(), "QR Preview", modifier = Modifier.size(96.dp).padding(4.dp))
                        }
                    }
                    AdminPrimaryButton(
                        text = "SAVE QUICK CHANNELS & QR",
                        modifier = Modifier.fillMaxWidth().testTag("admin_save_gateway_button"),
                        onClick = {
                            onSaveConfig(
                                config.copy(
                                    minDeposit = (minDep.toDoubleOrNull() ?: config.minDeposit).coerceAtLeast(10.0),
                                    minWithdraw = (minWd.toDoubleOrNull() ?: config.minWithdraw).coerceAtLeast(10.0),
                                    easypaisaNumber = epNum,
                                    easypaisaTitle = epTitle,
                                    jazzcashNumber = jcNum,
                                    jazzcashTitle = jcTitle,
                                    qrPayload = qrPayload,
                                    requireConfiguredGateway = requireGateway
                                ),
                                "Quick payment channels & QR saved!"
                            )
                        }
                    )
                }
            }
        }
    }

    // Connected Gateways List
    AdminSectionHeader(
        title = "Attached Payment Gateways (${gateways.size})",
        subtitle = "Toggle live availability, edit endpoints, or remove any gateway."
    )
    if (gateways.isEmpty()) {
        AdminCard(modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Info, null, tint = AdminColors.BluePrimary)
                Text("No API gateways attached yet. Use the form above to add Paykassma, EasyPaisa, JazzCash, Safepay, or any Custom API.", fontSize = 12.sp, color = AdminColors.TextMuted)
            }
        }
    } else {
        gateways.forEach { gw ->
            AdminCard(modifier = Modifier.fillMaxWidth(), borderColor = if (gw.enabled) AdminColors.BluePrimary.copy(alpha = 0.45f) else AdminColors.BorderLight) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Key, null, tint = if (gw.enabled) AdminColors.BluePrimary else AdminColors.TextMuted, modifier = Modifier.size(22.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(gw.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AdminColors.TextDark)
                            AdminStatusBadge(gw.provider.uppercase(), AdminColors.BluePrimary, AdminColors.BlueSoft)
                            AdminStatusBadge(
                                gw.mode.uppercase(),
                                if (gw.mode == "live") AdminColors.Success else AdminColors.Warning,
                                if (gw.mode == "live") AdminColors.SuccessBg else AdminColors.WarningBg
                            )
                        }
                        Text(
                            "Merchant: ${gw.merchantId.ifBlank { "—" }} • Secret Ref: ${gw.secretEnvKeyName.ifBlank { "Not set" }} • Limits: ${formatPkr(gw.minAmount)}–${formatPkr(gw.maxAmount)}",
                            fontSize = 10.sp,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = AdminColors.TextBody
                        )
                        if (gw.apiEndpointUrl.isNotBlank()) {
                            Text("API: ${gw.apiEndpointUrl}", fontSize = 10.sp, color = AdminColors.BlueBright)
                        }
                    }
                    Switch(
                        checked = gw.enabled,
                        onCheckedChange = { onSaveGateway(gw.copy(enabled = it)) {} },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AdminColors.BluePrimary)
                    )
                    IconButton(onClick = {
                        editingId = gw.id; name = gw.name; provider = gw.provider; mode = gw.mode
                        apiEndpointUrl = gw.apiEndpointUrl; webhookUrl = gw.webhookUrl
                        merchantId = gw.merchantId; publicKey = gw.publicKey
                        secretEnvKeyName = gw.secretEnvKeyName; accountNumber = gw.accountNumber
                        accountTitle = gw.accountTitle; minAmt = gw.minAmount.toInt().toString()
                        maxAmt = gw.maxAmount.toInt().toString(); instructions = gw.instructions
                    }) { Icon(Icons.Filled.Edit, "Edit gateway", tint = AdminColors.BluePrimary) }
                    IconButton(onClick = { onDeleteGateway(gw.id) }) {
                        Icon(Icons.Filled.Delete, "Delete gateway", tint = AdminColors.Danger)
                    }
                }
            }
        }
    }
}

/**
 * Corporate White & Blue Referrals & Welcome Bonus Tab:
 * - Configure Welcome Bonus for new users (enable/disable + PKR amount)
 * - Configure Referral Commission % + Fixed Reward PKR + Min Deposit to unlock
 * - View every user's referral code, who referred them, referral count, and earnings
 * - 1-click Credit Welcome Bonus or Referral Reward directly to any user
 */
@Composable
fun AdminReferralsBonusTab(
    config: AppConfig,
    users: List<UserProfile>,
    onSaveConfig: (AppConfig, String) -> Unit,
    onCreditReward: (UserProfile, Double, Boolean, String) -> Unit
) {
    var welcomeEnabled by remember(config.welcomeBonusEnabled) { mutableStateOf(config.welcomeBonusEnabled) }
    var welcomeAmt by remember(config.welcomeBonusAmount) { mutableStateOf(config.welcomeBonusAmount.toInt().toString()) }
    var refEnabled by remember(config.referralEnabled) { mutableStateOf(config.referralEnabled) }
    var refPercent by remember(config.referralCommissionPercent) { mutableStateOf("%.1f".format(config.referralCommissionPercent)) }
    var refFixed by remember(config.referralFixedBonus) { mutableStateOf(config.referralFixedBonus.toInt().toString()) }
    var refMinDep by remember(config.referralMinDeposit) { mutableStateOf(config.referralMinDeposit.toInt().toString()) }

    var dialogUser by remember { mutableStateOf<UserProfile?>(null) }
    var isReferralCredit by remember { mutableStateOf(true) }
    var creditAmt by remember { mutableStateOf("") }
    var creditReason by remember { mutableStateOf("") }

    AdminSectionHeader(
        title = "Referrals & New User Bonuses",
        subtitle = "Control welcome bonuses for new sign-ups and referral commission payouts."
    )

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminCard(modifier = Modifier.weight(1f), borderColor = AdminColors.BluePrimary.copy(alpha = 0.4f)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.CardGiftcard, null, tint = AdminColors.BluePrimary, modifier = Modifier.size(18.dp))
                    Text("New User Welcome Bonus", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AdminColors.TextDark)
                }
                AdminSwitchRow(
                    "Enable Welcome Bonus",
                    "New accounts start at Rs. 0.00 until credited for security.",
                    welcomeEnabled
                ) { welcomeEnabled = it }
                AdminInputField(
                    "Welcome Bonus Amount (PKR)",
                    welcomeAmt,
                    { welcomeAmt = it.filter { c -> c.isDigit() || c == '.' } },
                    Modifier.fillMaxWidth(),
                    "e.g. 100",
                    KeyboardType.Decimal
                )
            }
        }

        AdminCard(modifier = Modifier.weight(1f), borderColor = AdminColors.Success.copy(alpha = 0.4f)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.GroupAdd, null, tint = AdminColors.Success, modifier = Modifier.size(18.dp))
                    Text("Referral Commission Rules", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AdminColors.TextDark)
                }
                AdminSwitchRow("Enable Referral Program", "Track invite codes & pay commissions.", refEnabled) { refEnabled = it }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AdminInputField("Commission %", refPercent, { refPercent = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                    AdminInputField("Fixed PKR", refFixed, { refFixed = it.filter { c -> c.isDigit() } }, Modifier.weight(1f), keyboardType = KeyboardType.Number)
                    AdminInputField("Min Deposit", refMinDep, { refMinDep = it.filter { c -> c.isDigit() } }, Modifier.weight(1f), keyboardType = KeyboardType.Number)
                }
            }
        }
    }

    AdminPrimaryButton(
        text = "SAVE BONUS & REFERRAL SETTINGS",
        modifier = Modifier.fillMaxWidth().testTag("admin_save_referral_config_button"),
        onClick = {
            onSaveConfig(
                config.copy(
                    welcomeBonusEnabled = welcomeEnabled,
                    welcomeBonusAmount = (welcomeAmt.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100_000.0),
                    referralEnabled = refEnabled,
                    referralCommissionPercent = (refPercent.toDoubleOrNull() ?: 5.0).coerceIn(0.0, 50.0),
                    referralFixedBonus = (refFixed.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100_000.0),
                    referralMinDeposit = (refMinDep.toDoubleOrNull() ?: 500.0).coerceIn(0.0, 1_000_000.0)
                ),
                "Welcome bonus & referral settings saved!"
            )
        }
    )

    val totalReferralPaid = users.sumOf { it.referralEarnings }
    val totalReferredUsers = users.count { it.referredByCode.isNotBlank() }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AdminKpiCard("Referred Sign-ups", "$totalReferredUsers", "Linked invite codes", Icons.Filled.GroupAdd, Modifier.weight(1f), AdminColors.BluePrimary, AdminColors.BlueSoft)
        AdminKpiCard("Total Referral Paid", formatPkr(totalReferralPaid), "${"%.1f".format(config.referralCommissionPercent)}% rate", Icons.Filled.CardGiftcard, Modifier.weight(1f), AdminColors.Success, AdminColors.SuccessBg)
    }

    AdminSectionHeader(title = "Players Referral Ledger (${users.size})", subtitle = "Credit referral commission or welcome bonus to any player.")
    users.forEach { u ->
        AdminCard(modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(u.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AdminColors.TextDark)
                    Text(
                        "Code: ${u.referralCode.ifBlank { "—" }} • Invited By: ${u.referredByCode.ifBlank { "Direct" }} • Refs: ${u.referralCount} • Earned: ${formatPkr(u.referralEarnings)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = AdminColors.TextBody
                    )
                }
                OutlinedButton(
                    onClick = {
                        dialogUser = u
                        isReferralCredit = false
                        creditAmt = (config.welcomeBonusAmount.takeIf { it > 0 } ?: 100.0).toInt().toString()
                        creditReason = "Welcome bonus"
                    },
                    border = BorderStroke(1.dp, AdminColors.BluePrimary),
                    modifier = Modifier.height(48.dp)
                ) { Text("Bonus", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AdminColors.BluePrimary) }
                AdminPrimaryButton(
                    text = "Pay Ref",
                    containerColor = AdminColors.Success,
                    onClick = {
                        dialogUser = u
                        isReferralCredit = true
                        creditAmt = (config.referralFixedBonus.takeIf { it > 0 } ?: 50.0).toInt().toString()
                        creditReason = "Referral commission"
                    }
                )
            }
        }
    }

    dialogUser?.let { target ->
        AlertDialog(
            onDismissRequest = { dialogUser = null },
            containerColor = AdminColors.SurfaceWhite,
            title = {
                Text(
                    if (isReferralCredit) "Pay Referral Reward • ${target.displayName}" else "Credit Welcome Bonus • ${target.displayName}",
                    color = AdminColors.TextDark,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Current Wallet: ${formatPkr(target.walletBalance)}", fontSize = 12.sp, color = AdminColors.TextBody)
                    AdminInputField("Amount (PKR)", creditAmt, { creditAmt = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.fillMaxWidth(), keyboardType = KeyboardType.Decimal)
                    AdminInputField("Reason", creditReason, { creditReason = it.take(120) }, Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                AdminPrimaryButton(
                    text = "CREDIT NOW",
                    containerColor = AdminColors.Success,
                    onClick = {
                        val amt = creditAmt.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) {
                            onCreditReward(target, amt, isReferralCredit, creditReason)
                        }
                        dialogUser = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { dialogUser = null }) { Text("Cancel", color = AdminColors.TextMuted) }
            }
        )
    }
}
