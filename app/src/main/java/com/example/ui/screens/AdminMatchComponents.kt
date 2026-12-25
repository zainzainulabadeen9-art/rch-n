package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import com.example.data.CAMERA_SOURCE_TYPES
import com.example.data.DynamicGameEntry
import com.example.data.LiveMatch
import com.example.data.MatchBet
import com.example.data.SUPPORTED_SPORTS
import com.example.data.formatMultiplier
import com.example.data.formatPkr
import com.example.ui.theme.JetBrainsMonoFontFamily

private data class DetectedCameraOption(
    val cameraId: String,
    val label: String,
    val sourceType: String
)

private fun enumerateDeviceCameras(context: android.content.Context): List<DetectedCameraOption> {
    val cm = context.getSystemService(CameraManager::class.java) ?: return emptyList()
    return runCatching {
        cm.cameraIdList.mapNotNull { id ->
            val chars = cm.getCameraCharacteristics(id)
            val facing = chars.get(CameraCharacteristics.LENS_FACING) ?: return@mapNotNull null
            when (facing) {
                CameraCharacteristics.LENS_FACING_BACK ->
                    DetectedCameraOption(id, "Back Cam ($id)", "device_back")
                CameraCharacteristics.LENS_FACING_FRONT ->
                    DetectedCameraOption(id, "Front Cam ($id)", "device_front")
                CameraCharacteristics.LENS_FACING_EXTERNAL ->
                    DetectedCameraOption(id, "External USB ($id)", "external_usb")
                else ->
                    DetectedCameraOption(id, "Camera ($id)", "external_usb")
            }
        }
    }.getOrDefault(emptyList())
}

/**
 * Corporate White & Blue Admin Live Matches Tab:
 * - Post/Edit any sport match (Cricket, Volleyball, Football, Kabaddi, Esports, Other)
 * - Team odds, commission %, live score, HTTPS live stream URL
 * - Real CameraX live camera broadcast preview with runtime CAMERA permission + flip camera
 * - Lock betting & Declare Winner / Cancel & Refund with automatic payouts
 */
@Composable
fun AdminLiveMatchesTab(
    matches: List<LiveMatch>,
    allMatchBets: List<MatchBet>,
    isCameraOperatorOnly: Boolean = false,
    canSettleMatches: Boolean = true,
    onSaveMatch: (LiveMatch, (Boolean) -> Unit) -> Unit,
    onCameraUpdate: (String, String, String, String, (Boolean) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onDeleteMatch: (String) -> Unit,
    onSettleMatch: (LiveMatch, String) -> Unit
) {
    val context = LocalContext.current
    var cameraActive by remember { mutableStateOf(false) }
    val detectedCameras = remember(context) { enumerateDeviceCameras(context) }
    var selectedCameraIndex by remember { mutableStateOf(0) }
    var cameraSourceType by remember { mutableStateOf("device_back") }
    var cameraLabel by remember { mutableStateOf("") }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) cameraActive = true
    }

    var editingId by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var sport by remember { mutableStateOf("Cricket") }
    var teamA by remember { mutableStateOf("") }
    var teamB by remember { mutableStateOf("") }
    var oddsA by remember { mutableStateOf("1.85") }
    var oddsB by remember { mutableStateOf("1.95") }
    var scoreA by remember { mutableStateOf("0") }
    var scoreB by remember { mutableStateOf("0") }
    var commission by remember { mutableStateOf("5.0") }
    var streamUrl by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("live") }
    var formError by remember { mutableStateOf<String?>(null) }

    AdminSectionHeader(
        title = if (isCameraOperatorOnly) "Camera Operator Studio" else "Live Matches & Broadcast Studio",
        subtitle = if (isCameraOperatorOnly) {
            "Connect device/USB cameras or attach HTTPS live streams to active matches."
        } else {
            "Create sports matches, connect internal or external cameras, and settle winners."
        }
    )

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminCard(modifier = Modifier.weight(1.15f), borderColor = AdminColors.BluePrimary.copy(alpha = 0.45f)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    when {
                        isCameraOperatorOnly -> if (editingId.isBlank()) "Select a Match Below to Connect Camera" else "Connect Camera: $title"
                        editingId.isBlank() -> "Post New Live Match"
                        else -> "Edit Match"
                    },
                    fontSize = 13.sp,
                    color = AdminColors.TextDark,
                    fontWeight = FontWeight.ExtraBold
                )
                if (!isCameraOperatorOnly) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SUPPORTED_SPORTS.forEach { sp ->
                            FilterChip(
                                selected = sport == sp,
                                onClick = { sport = sp },
                                label = { Text(sp, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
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
                    AdminInputField("Match Title (e.g. Lahore vs Karachi)", title, { title = it; formError = null }, Modifier.fillMaxWidth().testTag("admin_match_title_input"))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AdminInputField("Team A", teamA, { teamA = it }, Modifier.weight(1f))
                        AdminInputField("Team B", teamB, { teamB = it }, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AdminInputField("Odds A", oddsA, { oddsA = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                        AdminInputField("Odds B", oddsB, { oddsB = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                        AdminInputField("Fee %", commission, { commission = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.weight(0.8f), keyboardType = KeyboardType.Decimal)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AdminInputField("Score A", scoreA, { scoreA = it }, Modifier.weight(1f))
                        AdminInputField("Score B", scoreB, { scoreB = it }, Modifier.weight(1f))
                    }
                }
                Text("Camera Source Type", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextDark)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CAMERA_SOURCE_TYPES.forEach { (key, label) ->
                        FilterChip(
                            selected = cameraSourceType == key,
                            onClick = { cameraSourceType = key },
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
                AdminInputField("Camera Label (e.g. USB Pitch Cam 1 / OBS)", cameraLabel, { cameraLabel = it }, Modifier.fillMaxWidth())
                AdminInputField("External Live Stream URL (https://... OBS / IP / YouTube)", streamUrl, { streamUrl = it; formError = null }, Modifier.fillMaxWidth().testTag("admin_stream_url_input"))
                if (!isCameraOperatorOnly) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("upcoming", "live", "locked").forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (st == "live") AdminColors.Success else AdminColors.BluePrimary,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.weight(1f).height(48.dp)
                            )
                        }
                    }
                }
                formError?.let {
                    Surface(shape = RoundedCornerShape(8.dp), color = AdminColors.DangerBg, modifier = Modifier.fillMaxWidth()) {
                        Text(it, color = AdminColors.Danger, fontSize = 11.sp, modifier = Modifier.padding(8.dp))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminPrimaryButton(
                        text = when {
                            isCameraOperatorOnly -> "UPDATE CAMERA & STREAM"
                            editingId.isBlank() -> "POST MATCH"
                            else -> "UPDATE MATCH"
                        },
                        icon = if (isCameraOperatorOnly) Icons.Filled.Videocam else Icons.Filled.Add,
                        containerColor = AdminColors.Success,
                        modifier = Modifier.weight(1f).testTag("admin_save_match_button"),
                        onClick = {
                            if (streamUrl.isNotBlank() && !streamUrl.trim().startsWith("https://", ignoreCase = true)) {
                                formError = "External stream URL must start with https://"
                                return@AdminPrimaryButton
                            }
                            if (isCameraOperatorOnly) {
                                if (editingId.isBlank()) {
                                    formError = "Tap the Edit icon on a match below first."
                                    return@AdminPrimaryButton
                                }
                                onCameraUpdate(editingId, streamUrl.trim(), cameraSourceType, cameraLabel.trim()) { ok ->
                                    if (ok) formError = null
                                }
                                return@AdminPrimaryButton
                            }
                            if (title.trim().length < 3 || teamA.isBlank() || teamB.isBlank()) {
                                formError = "Enter title and both team names."
                                return@AdminPrimaryButton
                            }
                            onSaveMatch(
                                LiveMatch(
                                    id = editingId,
                                    title = title.trim(),
                                    sport = sport,
                                    teamA = teamA.trim(),
                                    teamB = teamB.trim(),
                                    oddsA = oddsA.toDoubleOrNull()?.coerceIn(1.01, 100.0) ?: 1.90,
                                    oddsB = oddsB.toDoubleOrNull()?.coerceIn(1.01, 100.0) ?: 1.90,
                                    commissionPercent = commission.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: 5.0,
                                    streamUrl = streamUrl.trim(),
                                    cameraSourceType = cameraSourceType,
                                    cameraLabel = cameraLabel.trim(),
                                    status = status,
                                    scoreA = scoreA.trim().ifBlank { "0" },
                                    scoreB = scoreB.trim().ifBlank { "0" }
                                )
                            ) { ok ->
                                if (ok) {
                                    editingId = ""; title = ""; teamA = ""; teamB = ""
                                    scoreA = "0"; scoreB = "0"; streamUrl = ""; cameraLabel = ""
                                    cameraSourceType = "device_back"; status = "live"
                                }
                            }
                        }
                    )
                    if (editingId.isNotBlank()) {
                        OutlinedButton(
                            onClick = { editingId = ""; title = ""; teamA = ""; teamB = ""; streamUrl = ""; cameraLabel = "" },
                            modifier = Modifier.height(48.dp)
                        ) { Text("Clear", color = AdminColors.TextBody) }
                    }
                }
            }
        }

        AdminCard(modifier = Modifier.weight(0.95f), borderColor = if (cameraActive) AdminColors.Success else AdminColors.BorderLight) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Live Camera Studio", fontSize = 13.sp, color = AdminColors.TextDark, fontWeight = FontWeight.ExtraBold)
                    if (cameraActive) {
                        AdminStatusBadge("CAMERA LIVE", AdminColors.Success, AdminColors.SuccessBg, dot = true)
                    }
                }
                if (detectedCameras.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        detectedCameras.forEachIndexed { idx, cam ->
                            FilterChip(
                                selected = selectedCameraIndex == idx,
                                onClick = {
                                    selectedCameraIndex = idx
                                    cameraSourceType = cam.sourceType
                                    if (cameraLabel.isBlank()) cameraLabel = cam.label
                                },
                                label = { Text(cam.label, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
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
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFE2E8F0)),
                    contentAlignment = Alignment.Center
                ) {
                    if (cameraActive && hasCameraPermission) {
                        val activeCam = detectedCameras.getOrNull(selectedCameraIndex)
                        AdminCameraPreview(
                            selectedCameraId = activeCam?.cameraId,
                            useBackCamera = activeCam?.sourceType != "device_front",
                            modifier = Modifier.fillMaxWidth().height(175.dp)
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(Icons.Filled.VideocamOff, null, tint = AdminColors.TextMuted, modifier = Modifier.size(32.dp))
                            Text(
                                if (hasCameraPermission) "Select internal or USB camera and tap Start Camera"
                                else "Camera permission required to preview",
                                fontSize = 11.sp,
                                color = AdminColors.TextBody
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AdminPrimaryButton(
                        text = if (cameraActive) "STOP CAMERA" else "START CAMERA",
                        icon = if (cameraActive) Icons.Filled.VideocamOff else Icons.Filled.Videocam,
                        containerColor = if (cameraActive) AdminColors.Danger else AdminColors.BluePrimary,
                        modifier = Modifier.weight(1f).testTag("admin_camera_toggle_button"),
                        onClick = {
                            if (cameraActive) {
                                cameraActive = false
                            } else if (hasCameraPermission) {
                                cameraActive = true
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        }
                    )
                    OutlinedButton(
                        onClick = {
                            if (detectedCameras.isNotEmpty()) {
                                selectedCameraIndex = (selectedCameraIndex + 1) % detectedCameras.size
                                val cam = detectedCameras[selectedCameraIndex]
                                cameraSourceType = cam.sourceType
                            }
                        },
                        enabled = cameraActive && detectedCameras.size > 1,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Filled.Cameraswitch, "Switch Camera", tint = AdminColors.BluePrimary, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    "Detected cameras: ${detectedCameras.size} (includes Back, Front & attached USB/UVC cameras). To broadcast live video to remote players, connect your OBS / IP camera to YouTube Live or HLS and paste its https:// URL above.",
                    fontSize = 10.sp,
                    color = AdminColors.TextMuted
                )
            }
        }
    }

    Text("Posted Matches (${matches.size})", fontSize = 13.sp, color = AdminColors.TextDark, fontWeight = FontWeight.Bold)
    if (matches.isEmpty()) {
        AdminCard(modifier = Modifier.fillMaxWidth()) {
            Text("No matches posted yet.", color = AdminColors.TextMuted, fontSize = 12.sp, modifier = Modifier.padding(14.dp))
        }
    } else {
        matches.forEach { m ->
            val betCount = allMatchBets.count { it.matchId == m.id }
            val totalPool = allMatchBets.filter { it.matchId == m.id }.sumOf { it.betAmount }
            val isClosed = m.status == "settled" || m.status == "cancelled"
            AdminCard(modifier = Modifier.fillMaxWidth(), borderColor = if (m.status == "live") AdminColors.Success else AdminColors.BorderLight) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AdminStatusBadge(m.sport.uppercase(), AdminColors.BluePrimary, AdminColors.BlueSoft)
                                Text(m.title, color = AdminColors.TextDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                AdminStatusBadge(
                                    m.status.uppercase(),
                                    if (m.status == "live") AdminColors.Success else AdminColors.TextMuted,
                                    if (m.status == "live") AdminColors.SuccessBg else AdminColors.BgCanvas
                                )
                            }
                            Text(
                                "${m.teamA} ${formatMultiplier(m.oddsA)} (${m.scoreA}) vs ${m.teamB} ${formatMultiplier(m.oddsB)} (${m.scoreB}) • Fee ${"%.1f".format(m.commissionPercent)}% • $betCount bets (${formatPkr(totalPool)})",
                                fontSize = 10.sp,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = AdminColors.TextBody
                            )
                        }
                        Row {
                            IconButton(onClick = {
                                editingId = m.id; title = m.title; sport = m.sport; teamA = m.teamA; teamB = m.teamB
                                oddsA = m.oddsA.toString(); oddsB = m.oddsB.toString(); scoreA = m.scoreA; scoreB = m.scoreB
                                commission = m.commissionPercent.toString(); streamUrl = m.streamUrl
                                cameraSourceType = m.cameraSourceType; cameraLabel = m.cameraLabel; status = m.status
                            }) { Icon(Icons.Filled.Edit, "Edit match", tint = AdminColors.BluePrimary) }
                            if (!isCameraOperatorOnly && canSettleMatches) {
                                IconButton(onClick = { onDeleteMatch(m.id) }) {
                                    Icon(Icons.Filled.Delete, "Delete match", tint = AdminColors.Danger)
                                }
                            }
                        }
                    }
                    if (m.cameraLabel.isNotBlank() || m.streamUrl.isNotBlank()) {
                        Text(
                            "Camera: ${m.cameraLabel.ifBlank { m.cameraSourceType }}${if (m.streamUrl.isNotBlank()) " • Stream Connected" else ""}",
                            fontSize = 10.sp,
                            color = AdminColors.BluePrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (!isClosed && canSettleMatches && !isCameraOperatorOnly) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AdminPrimaryButton("${m.teamA} WON", { onSettleMatch(m, "team_a") }, Modifier.weight(1f), containerColor = AdminColors.Success)
                            AdminPrimaryButton("${m.teamB} WON", { onSettleMatch(m, "team_b") }, Modifier.weight(1f), containerColor = AdminColors.BluePrimary)
                            OutlinedButton(
                                onClick = { onSettleMatch(m, "cancelled") },
                                border = BorderStroke(1.dp, AdminColors.Warning),
                                modifier = Modifier.height(48.dp)
                            ) { Text("Refund", color = AdminColors.Warning, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCameraPreview(
    selectedCameraId: String?,
    useBackCamera: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    AndroidView(
        modifier = modifier,
        factory = { ctx -> PreviewView(ctx) },
        update = { previewView ->
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            cameraProviderFuture.addListener({
                runCatching {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val selector = if (!selectedCameraId.isNullOrBlank()) {
                        CameraSelector.Builder()
                            .addCameraFilter { infos ->
                                infos.filter { info ->
                                    runCatching {
                                        @Suppress("UnsafeOptInUsageError")
                                        androidx.camera.camera2.interop.Camera2CameraInfo.from(info).cameraId == selectedCameraId
                                    }.getOrDefault(false)
                                }.ifEmpty { infos }
                            }
                            .build()
                    } else if (useBackCamera) {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    } else {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    }
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview)
                }
            }, ContextCompat.getMainExecutor(context))
        }
    )
}

/**
 * Corporate White & Blue Dynamic Game Catalog Manager.
 */
@Composable
fun AdminGameCatalogTab(
    games: List<DynamicGameEntry>,
    onSaveGame: (DynamicGameEntry) -> Unit,
    onDeleteGame: (String) -> Unit,
    onSeedTop5: () -> Unit
) {
    val engineChoices = listOf(
        "crash", "teen_patti", "dragon_tiger", "ludo", "chicken",
        "elevator", "slots", "dice", "plinko", "mines", "wheel", "coin_flip"
    )
    var editingId by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("hot") }
    var engineType by remember { mutableStateOf("slots") }
    var commission by remember { mutableStateOf("4.0") }
    var sortOrder by remember { mutableStateOf("6") }
    var featured by remember { mutableStateOf(false) }

    AdminSectionHeader(
        title = "Lobby Games Manager (${games.size})",
        subtitle = "Add new games, edit titles/fees/order, toggle visibility, or restore Pakistan Top 5.",
        trailing = {
            OutlinedButton(
                onClick = onSeedTop5,
                border = BorderStroke(1.dp, AdminColors.BluePrimary),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Reset Top 5 PK", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AdminColors.BluePrimary)
            }
        }
    )

    AdminCard(borderColor = AdminColors.BluePrimary.copy(alpha = 0.45f)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (editingId.isBlank()) "Add New Game to Lobby" else "Edit Lobby Game",
                fontSize = 13.sp,
                color = AdminColors.TextDark,
                fontWeight = FontWeight.ExtraBold
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AdminInputField("Game Title", title, { title = it }, Modifier.weight(1f).testTag("admin_game_title_input"))
                AdminInputField("Subtitle", subtitle, { subtitle = it }, Modifier.weight(1f))
                AdminInputField("Fee %", commission, { commission = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.weight(0.55f), keyboardType = KeyboardType.Decimal)
                AdminInputField("Order", sortOrder, { sortOrder = it.filter { c -> c.isDigit() } }, Modifier.weight(0.5f), keyboardType = KeyboardType.Number)
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                engineChoices.forEach { eng ->
                    FilterChip(
                        selected = engineType == eng,
                        onClick = { engineType = eng },
                        label = { Text(eng.uppercase().replace("_", " "), fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.BluePrimary, selectedLabelColor = Color.White),
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf("hot", "classic", "arcade").forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.BlueSoft, selectedLabelColor = AdminColors.BluePrimary),
                        modifier = Modifier.height(48.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text("Featured", fontSize = 11.sp, color = AdminColors.TextDark, fontWeight = FontWeight.SemiBold)
                Switch(
                    checked = featured,
                    onCheckedChange = { featured = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AdminColors.BluePrimary)
                )
            }
            AdminPrimaryButton(
                text = if (editingId.isBlank()) "ADD GAME TO LOBBY" else "UPDATE GAME",
                containerColor = AdminColors.Success,
                modifier = Modifier.fillMaxWidth().testTag("admin_save_game_button"),
                onClick = {
                    if (title.trim().length < 2) return@AdminPrimaryButton
                    val safeId = editingId.ifBlank { title.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_") }
                    onSaveGame(
                        DynamicGameEntry(
                            id = safeId,
                            title = title.trim(),
                            subtitle = subtitle.trim(),
                            category = category,
                            engineType = engineType,
                            commissionPercent = commission.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: 4.0,
                            sortOrder = sortOrder.toLongOrNull() ?: 6L,
                            enabled = true,
                            featured = featured
                        )
                    )
                    editingId = ""; title = ""; subtitle = ""
                }
            )
        }
    }

    games.sortedBy { it.sortOrder }.forEach { g ->
        AdminCard(modifier = Modifier.fillMaxWidth(), borderColor = if (g.enabled) AdminColors.BluePrimary.copy(alpha = 0.4f) else AdminColors.BorderLight) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminStatusBadge("#${g.sortOrder}", AdminColors.BluePrimary, AdminColors.BlueSoft)
                Column(Modifier.weight(1f)) {
                    Text("${g.title} (${g.engineType})", color = AdminColors.TextDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("${g.subtitle} • ${g.category.uppercase()} • Fee ${"%.1f".format(g.commissionPercent)}%", color = AdminColors.TextMuted, fontSize = 10.sp)
                }
                Switch(
                    checked = g.enabled,
                    onCheckedChange = { onSaveGame(g.copy(enabled = it)) },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AdminColors.BluePrimary)
                )
                IconButton(onClick = {
                    editingId = g.id; title = g.title; subtitle = g.subtitle; category = g.category
                    engineType = g.engineType; commission = g.commissionPercent.toString()
                    sortOrder = g.sortOrder.toString(); featured = g.featured
                }) { Icon(Icons.Filled.Edit, "Edit game", tint = AdminColors.BluePrimary) }
                IconButton(onClick = { onDeleteGame(g.id) }) {
                    Icon(Icons.Filled.Delete, "Delete game", tint = AdminColors.Danger)
                }
            }
        }
    }
}
