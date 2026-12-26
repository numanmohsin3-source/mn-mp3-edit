package com.mn.mp3edit.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.mn.mp3edit.ui.theme.MnBg
import com.mn.mp3edit.ui.theme.MnCyan
import com.mn.mp3edit.ui.theme.MnPink
import com.mn.mp3edit.ui.theme.MnSurface
import com.mn.mp3edit.ui.theme.MnSurfaceAlt
import com.mn.mp3edit.ui.theme.MnThemeOption
import com.mn.mp3edit.ui.theme.MnThemeState

/**
 * Branded top bar matching MN Music Player's header & theme switcher.
 */
@Composable
fun MnTopBar(
    title: String,
    canNavigateBack: Boolean,
    onBack: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(MnSurface, MnBg)))
            .statusBarsPadding()
            .padding(start = if (canNavigateBack) 6.dp else 18.dp, end = 8.dp, top = 10.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (canNavigateBack) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.linearGradient(listOf(MnCyan, MnPink))),
                contentAlignment = Alignment.Center
            ) {
                Text("✂", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(10.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${MnThemeState.current.emoji} ${MnThemeState.current.displayName}",
                color = MnCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            onClick = onOpenThemes,
            shape = RoundedCornerShape(50),
            color = MnSurfaceAlt,
            border = BorderStroke(1.dp, MnCyan.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = "Theme",
                    tint = MnCyan,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Theme", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        IconButton(onClick = onOpenSettings) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Settings",
                tint = Color(0xFFCBD5E1)
            )
        }
    }
}

/**
 * Interactive Theme Picker matching MN Music Player's 7 dark themes.
 */
@Composable
fun ThemePickerDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MnSurface,
            border = BorderStroke(1.dp, MnCyan.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Choose Theme", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                Text("Whole app changes instantly", color = Color(0xFF94A3B8), fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MnThemeOption.entries.forEach { option ->
                        val selected = MnThemeState.current == option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Brush.horizontalGradient(listOf(option.glowTop, option.bg)))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) option.primary else Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable { MnThemeState.set(option) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(option.emoji, fontSize = 24.sp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = option.displayName,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Box(Modifier.size(16.dp).clip(CircleShape).background(option.primary))
                            Spacer(Modifier.width(6.dp))
                            Box(Modifier.size(16.dp).clip(CircleShape).background(option.secondary))
                            if (selected) {
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = option.primary)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(MnCyan, MnPink)))
                        .clickable { onDismiss() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Done", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

/**
 * Compact privacy & battery banner shown on the start screen.
 */
@Composable
fun OfflineSecurityBanner() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MnSurfaceAlt,
        border = BorderStroke(1.dp, MnCyan.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = null,
                tint = MnCyan,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "100% Offline • Ad-Free • Zero Permissions",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "On-device MP3 editing • 0% background battery",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp
                )
            }
        }
    }
}
