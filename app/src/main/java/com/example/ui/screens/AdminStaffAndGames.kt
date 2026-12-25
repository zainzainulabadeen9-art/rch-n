package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConfig
import com.example.data.INITIAL_ADMIN_EMAIL
import com.example.data.STAFF_ROLES
import com.example.data.StaffMember
import com.example.data.staffRoleLabel
import com.example.data.staffRoleSummary
import com.example.ui.theme.JetBrainsMonoFontFamily

/**
 * Corporate White & Royal Blue Staff Management tab (RBAC).
 * Owner creates role-locked staff profiles tied to verified Google/Email logins (zero hardcoded passwords).
 */
@Composable
fun AdminStaffTab(
    staffMembers: List<StaffMember>,
    onSaveStaff: (StaffMember, (Boolean) -> Unit) -> Unit,
    onDeleteStaff: (String) -> Unit
) {
    var editingEmail by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("camera_operator") }
    var assignedArea by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var active by remember { mutableStateOf(true) }
    var formError by remember { mutableStateOf<String?>(null) }

    AdminSectionHeader(
        title = "Staff Management & Role Access (${staffMembers.size})",
        subtitle = "Assign role-locked logins to staff members. Each role sees only its own permitted section."
    )

    // Security note banner
    AdminCard(borderColor = AdminColors.BluePrimary.copy(alpha = 0.35f), backgroundColor = AdminColors.BlueSoft.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Filled.Security, contentDescription = null, tint = AdminColors.BluePrimary, modifier = Modifier.size(20.dp))
            Text(
                "Zero-Trust Login: Staff members sign in using their own verified Google or Email account matching the email saved below. No shared or hardcoded passwords are stored.",
                fontSize = 11.sp,
                color = AdminColors.TextBody,
                lineHeight = 15.sp
            )
        }
    }

    // Create / Edit Staff Card
    AdminCard(borderColor = AdminColors.BluePrimary.copy(alpha = 0.45f)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.PersonAdd, null, tint = AdminColors.BluePrimary, modifier = Modifier.size(18.dp))
                Text(
                    if (editingEmail.isBlank()) "Add New Staff Member" else "Edit Staff Access",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AdminColors.TextDark
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminInputField(
                    label = "Full Name (e.g. Ali Camera)",
                    value = displayName,
                    onChange = { displayName = it; formError = null },
                    modifier = Modifier.weight(1f).testTag("staff_name_input")
                )
                AdminInputField(
                    label = "Staff Google / Email Address",
                    value = email,
                    onChange = { email = it.lowercase(); formError = null },
                    modifier = Modifier.weight(1.25f).testTag("staff_email_input"),
                    keyboardType = KeyboardType.Email,
                    enabled = editingEmail.isBlank()
                )
            }

            Text("Select Role (Strict Permission Lock)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextDark)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                STAFF_ROLES.forEach { (roleId, label) ->
                    FilterChip(
                        selected = role == roleId,
                        onClick = { role = roleId },
                        label = { Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AdminColors.BluePrimary,
                            selectedLabelColor = Color.White,
                            containerColor = AdminColors.BgCanvas,
                            labelColor = AdminColors.TextBody
                        ),
                        modifier = Modifier.height(48.dp).testTag("staff_role_$roleId")
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = AdminColors.BlueSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Allowed Access: ${staffRoleSummary(role)}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AdminColors.BlueDeep,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminInputField(
                    label = "Assigned Desk / Camera (Optional)",
                    value = assignedArea,
                    onChange = { assignedArea = it },
                    modifier = Modifier.weight(1f)
                )
                AdminInputField(
                    label = "Notes (Optional)",
                    value = notes,
                    onChange = { notes = it },
                    modifier = Modifier.weight(1f)
                )
            }

            AdminSwitchRow(
                label = "Staff Account Active",
                subtitle = "Disable anytime to revoke panel access immediately",
                checked = active,
                onToggle = { active = it }
            )

            formError?.let {
                Surface(shape = RoundedCornerShape(8.dp), color = AdminColors.DangerBg, modifier = Modifier.fillMaxWidth()) {
                    Text(it, color = AdminColors.Danger, fontSize = 11.sp, modifier = Modifier.padding(8.dp))
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminPrimaryButton(
                    text = if (editingEmail.isBlank()) "SAVE STAFF ACCESS" else "UPDATE STAFF ACCESS",
                    icon = Icons.Filled.Shield,
                    containerColor = AdminColors.BluePrimary,
                    modifier = Modifier.weight(1f).testTag("save_staff_button"),
                    onClick = {
                        val cleanEmail = email.trim().lowercase()
                        if (displayName.trim().length < 2) {
                            formError = "Enter staff full name (minimum 2 characters)."
                            return@AdminPrimaryButton
                        }
                        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
                            formError = "Enter a valid Google / Email address."
                            return@AdminPrimaryButton
                        }
                        if (cleanEmail == INITIAL_ADMIN_EMAIL) {
                            formError = "Owner email already has full Admin access."
                            return@AdminPrimaryButton
                        }
                        onSaveStaff(
                            StaffMember(
                                id = cleanEmail,
                                email = cleanEmail,
                                displayName = displayName.trim(),
                                role = role,
                                active = active,
                                assignedArea = assignedArea.trim(),
                                notes = notes.trim()
                            )
                        ) { ok ->
                            if (ok) {
                                editingEmail = ""
                                displayName = ""
                                email = ""
                                assignedArea = ""
                                notes = ""
                                active = true
                            }
                        }
                    }
                )
                if (editingEmail.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            editingEmail = ""
                            displayName = ""
                            email = ""
                            assignedArea = ""
                            notes = ""
                            active = true
                            formError = null
                        },
                        modifier = Modifier.height(48.dp)
                    ) { Text("Clear", color = AdminColors.TextBody) }
                }
            }
        }
    }

    // Active Staff List
    Text("Assigned Staff (${staffMembers.size})", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextDark)
    if (staffMembers.isEmpty()) {
        AdminCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                "No staff members added yet. Add a Camera Operator, Match Operator, Game Host, or Finance Viewer above.",
                color = AdminColors.TextMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(14.dp)
            )
        }
    } else {
        staffMembers.forEach { member ->
            AdminCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (member.active) AdminColors.BluePrimary.copy(alpha = 0.4f) else AdminColors.BorderLight
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Filled.Badge,
                        contentDescription = null,
                        tint = if (member.active) AdminColors.BluePrimary else AdminColors.TextMuted,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(member.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AdminColors.TextDark)
                            AdminStatusBadge(
                                staffRoleLabel(member.role).uppercase(),
                                if (member.active) AdminColors.BluePrimary else AdminColors.TextMuted,
                                if (member.active) AdminColors.BlueSoft else AdminColors.BgCanvas
                            )
                            AdminStatusBadge(
                                if (member.active) "ACTIVE" else "DISABLED",
                                if (member.active) AdminColors.Success else AdminColors.Danger,
                                if (member.active) AdminColors.SuccessBg else AdminColors.DangerBg
                            )
                        }
                        Text(member.email, fontSize = 10.sp, fontFamily = JetBrainsMonoFontFamily, color = AdminColors.TextBody)
                        Text(
                            buildString {
                                append(staffRoleSummary(member.role))
                                if (member.assignedArea.isNotBlank()) append(" • Area: ${member.assignedArea}")
                            },
                            fontSize = 10.sp,
                            color = AdminColors.TextMuted
                        )
                    }
                    Switch(
                        checked = member.active,
                        onCheckedChange = { onSaveStaff(member.copy(active = it)) {} },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AdminColors.BluePrimary)
                    )
                    IconButton(
                        onClick = {
                            editingEmail = member.email
                            displayName = member.displayName
                            email = member.email
                            role = member.role
                            assignedArea = member.assignedArea
                            notes = member.notes
                            active = member.active
                            formError = null
                        }
                    ) { Icon(Icons.Filled.Edit, "Edit staff", tint = AdminColors.BluePrimary) }
                    IconButton(onClick = { onDeleteStaff(member.email) }) {
                        Icon(Icons.Filled.Delete, "Remove staff", tint = AdminColors.Danger)
                    }
                }
            }
        }
    }
}

/**
 * Expanded manual controls deck covering all 12 games, house edge, commission, bet limits, and emergency kill-switch.
 */
@Composable
fun AdminAllGamesManualDeck(
    config: AppConfig,
    canEditGlobalLimits: Boolean,
    onSaveConfig: (AppConfig, String) -> Unit
) {
    var commissionPct by remember(config.commissionPercent) { mutableDoubleStateOf(config.commissionPercent) }
    var chickenEdge by remember(config.houseEdgeChicken) { mutableDoubleStateOf(config.houseEdgeChicken) }
    var minBetText by remember(config.minBet) { mutableStateOf(config.minBet.toInt().toString()) }
    var maxBetText by remember(config.maxBet) { mutableStateOf(config.maxBet.toInt().toString()) }

    val gameToggles = listOf(
        Triple("Sky Crash", config.crashEnabled) { v: Boolean -> config.copy(crashEnabled = v) },
        Triple("Elevator Crash", config.elevatorEnabled) { v: Boolean -> config.copy(elevatorEnabled = v) },
        Triple("Chicken Road", config.chickenEnabled) { v: Boolean -> config.copy(chickenEnabled = v) },
        Triple("Ludo Arena", config.ludoEnabled) { v: Boolean -> config.copy(ludoEnabled = v) },
        Triple("Royal 777 Slots", config.slotsEnabled) { v: Boolean -> config.copy(slotsEnabled = v) },
        Triple("Teen Patti", config.teenPattiEnabled) { v: Boolean -> config.copy(teenPattiEnabled = v) },
        Triple("Dragon Tiger", config.dragonTigerEnabled) { v: Boolean -> config.copy(dragonTigerEnabled = v) },
        Triple("Lucky Dice", config.diceEnabled) { v: Boolean -> config.copy(diceEnabled = v) },
        Triple("Plinko Drop", config.plinkoEnabled) { v: Boolean -> config.copy(plinkoEnabled = v) },
        Triple("Royal Mines", config.minesEnabled) { v: Boolean -> config.copy(minesEnabled = v) },
        Triple("Fortune Wheel", config.wheelEnabled) { v: Boolean -> config.copy(wheelEnabled = v) },
        Triple("Coin Flip", config.coinFlipEnabled) { v: Boolean -> config.copy(coinFlipEnabled = v) }
    )

    AdminCard(borderColor = AdminColors.BluePrimary.copy(alpha = 0.4f)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("All Games Live / Pause Controls", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = AdminColors.TextDark)
                    Text("Pause or resume any game engine instantly across all online players.", fontSize = 10.sp, color = AdminColors.TextMuted)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AdminPrimaryButton(
                        text = "RESUME ALL",
                        icon = Icons.Filled.PlayCircle,
                        containerColor = AdminColors.Success,
                        modifier = Modifier.testTag("resume_all_games_button"),
                        onClick = {
                            onSaveConfig(
                                config.copy(
                                    crashEnabled = true, elevatorEnabled = true, chickenEnabled = true,
                                    ludoEnabled = true, slotsEnabled = true, teenPattiEnabled = true,
                                    dragonTigerEnabled = true, diceEnabled = true, plinkoEnabled = true,
                                    minesEnabled = true, wheelEnabled = true, coinFlipEnabled = true,
                                    crashPaused = false
                                ),
                                "All 12 games resumed!"
                            )
                        }
                    )
                    AdminPrimaryButton(
                        text = "PAUSE ALL",
                        icon = Icons.Filled.PauseCircle,
                        containerColor = AdminColors.Danger,
                        modifier = Modifier.testTag("pause_all_games_button"),
                        onClick = {
                            onSaveConfig(
                                config.copy(
                                    crashEnabled = false, elevatorEnabled = false, chickenEnabled = false,
                                    ludoEnabled = false, slotsEnabled = false, teenPattiEnabled = false,
                                    dragonTigerEnabled = false, diceEnabled = false, plinkoEnabled = false,
                                    minesEnabled = false, wheelEnabled = false, coinFlipEnabled = false,
                                    crashPaused = true
                                ),
                                "All 12 games paused!"
                            )
                        }
                    )
                }
            }

            // 2-column grid of switches for all 12 game engines
            gameToggles.chunked(3).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { (label, enabled, updater) ->
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = if (enabled) AdminColors.SuccessBg.copy(alpha = 0.55f) else AdminColors.BgCanvas,
                            border = BorderStroke(1.dp, if (enabled) AdminColors.Success.copy(alpha = 0.4f) else AdminColors.BorderLight)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextDark, maxLines = 1)
                                    Text(
                                        if (enabled) "LIVE" else "PAUSED",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (enabled) AdminColors.Success else AdminColors.Danger
                                    )
                                }
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { onSaveConfig(updater(it), "$label ${if (it) "enabled" else "paused"}") },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AdminColors.Success)
                                )
                            }
                        }
                    }
                }
            }

            if (canEditGlobalLimits) {
                HorizontalDivider(color = AdminColors.BorderLight)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Global Commission Fee: ${"%.1f".format(commissionPct)}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AdminColors.TextDark
                        )
                        Slider(
                            value = commissionPct.toFloat(),
                            onValueChange = { commissionPct = it.toDouble() },
                            valueRange = 0f..25f,
                            colors = SliderDefaults.colors(thumbColor = AdminColors.BluePrimary, activeTrackColor = AdminColors.BluePrimary)
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Chicken Road House Edge: ${"%.1f".format(chickenEdge)}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AdminColors.TextDark
                        )
                        Slider(
                            value = chickenEdge.toFloat(),
                            onValueChange = { chickenEdge = it.toDouble() },
                            valueRange = 0f..25f,
                            colors = SliderDefaults.colors(thumbColor = AdminColors.Warning, activeTrackColor = AdminColors.Warning)
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    AdminInputField(
                        label = "Min Bet (PKR)",
                        value = minBetText,
                        onChange = { minBetText = it.filter { c -> c.isDigit() } },
                        modifier = Modifier.weight(1f),
                        keyboardType = KeyboardType.Number
                    )
                    AdminInputField(
                        label = "Max Bet (PKR)",
                        value = maxBetText,
                        onChange = { maxBetText = it.filter { c -> c.isDigit() } },
                        modifier = Modifier.weight(1f),
                        keyboardType = KeyboardType.Number
                    )
                    Spacer(Modifier.width(4.dp))
                    AdminPrimaryButton(
                        text = "SAVE LIMITS & FEES",
                        containerColor = AdminColors.BluePrimary,
                        modifier = Modifier.testTag("save_global_game_limits_button"),
                        onClick = {
                            val minB = (minBetText.toDoubleOrNull() ?: config.minBet).coerceIn(1.0, 100_000.0)
                            val maxB = (maxBetText.toDoubleOrNull() ?: config.maxBet).coerceAtLeast(minB).coerceAtMost(10_000_000.0)
                            onSaveConfig(
                                config.copy(
                                    commissionPercent = (commissionPct * 10).toInt() / 10.0,
                                    houseEdgeChicken = (chickenEdge * 10).toInt() / 10.0,
                                    minBet = minB,
                                    maxBet = maxB
                                ),
                                "Updated game fees & bet limits!"
                            )
                        }
                    )
                }
            } else {
                Text(
                    "Note: Game Host role can control live/manual rounds and pause/resume games. Global commission & bet limits are locked to Full Admin.",
                    fontSize = 10.sp,
                    color = AdminColors.TextMuted
                )
            }
        }
    }
}
