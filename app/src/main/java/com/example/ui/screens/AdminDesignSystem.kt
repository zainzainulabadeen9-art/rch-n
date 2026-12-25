package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily

/**
 * Corporate White & Royal Blue Design Tokens exclusively for the Enterprise Admin Console.
 * Provides crisp executive contrast separate from the dark royal player-facing casino theme.
 */
object AdminColors {
    val BgCanvas = Color(0xFFF3F6FB)
    val SurfaceWhite = Color(0xFFFFFFFF)
    val SurfaceTint = Color(0xFFEFF4FC)
    val BorderLight = Color(0xFFD8E2F0)
    val BorderStrong = Color(0xFFB7C9E4)

    val BluePrimary = Color(0xFF1D4ED8)
    val BlueBright = Color(0xFF2563EB)
    val BlueSoft = Color(0xFFDBEAFE)
    val BlueDeep = Color(0xFF0F2D6B)

    val TextDark = Color(0xFF0F172A)
    val TextBody = Color(0xFF334155)
    val TextMuted = Color(0xFF64748B)

    val Success = Color(0xFF15803D)
    val SuccessBg = Color(0xFFDCFCE7)
    val Warning = Color(0xFFB45309)
    val WarningBg = Color(0xFFFEF3C7)
    val Danger = Color(0xFFB91C1C)
    val DangerBg = Color(0xFFFEE2E2)
}

@Composable
fun AdminCard(
    modifier: Modifier = Modifier,
    borderColor: Color = AdminColors.BorderLight,
    backgroundColor: Color = AdminColors.SurfaceWhite,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 1.dp,
        content = content
    )
}

@Composable
fun AdminKpiCard(
    label: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accent: Color = AdminColors.BluePrimary,
    accentBg: Color = AdminColors.BlueSoft
) {
    AdminCard(modifier = modifier) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    label.uppercase(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = AdminColors.TextMuted,
                    letterSpacing = 0.5.sp,
                    maxLines = 1
                )
                Text(
                    value,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = AdminColors.TextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        fontSize = 10.sp,
                        color = accent,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun AdminSectionHeader(
    title: String,
    subtitle: String = "",
    trailing: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = AdminColors.TextDark)
            if (subtitle.isNotBlank()) {
                Text(subtitle, fontSize = 11.sp, color = AdminColors.TextMuted)
            }
        }
        trailing()
    }
}

@Composable
fun AdminStatusBadge(
    text: String,
    textColor: Color = AdminColors.BluePrimary,
    bgColor: Color = AdminColors.BlueSoft,
    dot: Boolean = false
) {
    Surface(shape = RoundedCornerShape(999.dp), color = bgColor) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (dot) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(textColor))
            }
            Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = textColor)
        }
    }
}

@Composable
fun AdminInputField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        enabled = enabled,
        label = { Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        placeholder = if (placeholder.isNotBlank()) {
            { Text(placeholder, fontSize = 11.sp, color = AdminColors.TextMuted) }
        } else null,
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AdminColors.BluePrimary,
            unfocusedBorderColor = AdminColors.BorderLight,
            focusedContainerColor = AdminColors.SurfaceWhite,
            unfocusedContainerColor = AdminColors.BgCanvas.copy(alpha = 0.6f),
            focusedTextColor = AdminColors.TextDark,
            unfocusedTextColor = AdminColors.TextDark,
            focusedLabelColor = AdminColors.BluePrimary,
            unfocusedLabelColor = AdminColors.TextMuted,
            cursorColor = AdminColors.BluePrimary
        ),
        modifier = modifier
    )
}

@Composable
fun AdminSwitchRow(
    label: String,
    subtitle: String = "",
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AdminColors.TextDark)
            if (subtitle.isNotBlank()) {
                Text(subtitle, fontSize = 10.sp, color = AdminColors.TextMuted)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AdminColors.BluePrimary,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = AdminColors.BorderStrong
            )
        )
    }
}

@Composable
fun AdminPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = AdminColors.BluePrimary,
    contentColor: Color = Color.White,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        modifier = modifier.height(48.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
