package com.example.moodvoice.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moodvoice.bot.BotRuntimeSnapshot
import com.example.moodvoice.data.StoredVoiceSettings
import com.example.moodvoice.model.ArabicVoiceCatalog
import com.example.moodvoice.model.BotRunState
import com.example.ui.theme.VoiceBorder
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoiceDanger
import com.example.ui.theme.VoiceEmerald
import com.example.ui.theme.VoiceEmeraldSoft
import com.example.ui.theme.VoiceGold
import com.example.ui.theme.VoiceMonoFamily
import com.example.ui.theme.VoiceRose
import com.example.ui.theme.VoiceRoseSoft
import com.example.ui.theme.VoiceStudioBg
import com.example.ui.theme.VoiceSurface
import com.example.ui.theme.VoiceTextSecondary

@Composable
fun BotControlScreen(
    settings: StoredVoiceSettings,
    runtime: BotRuntimeSnapshot,
    tokenInput: String,
    isVerifying: Boolean,
    notifPermissionGranted: Boolean,
    onTokenChange: (String) -> Unit,
    onVerifyToken: () -> Unit,
    onStartBot: () -> Unit,
    onStopBot: () -> Unit,
    onRequestNotifPermission: () -> Unit,
    onOpenVoices: () -> Unit,
    onOpenPacks: () -> Unit
) {
    var showToken by rememberSaveable { mutableStateOf(false) }
    val isRunning = runtime.runState == BotRunState.RUNNING
    val isStarting = runtime.runState == BotRunState.STARTING
    val customServerVoices = settings.customServer.parsedVoices()
    val nutqVoices = settings.syncedNutqVoices.ifEmpty { ArabicVoiceCatalog.realEdgeVoices }
    val totalRealVoices = nutqVoices.size + settings.elevenVoices.size + customServerVoices.size
    val activeVoice = ArabicVoiceCatalog.findVoice(
        id = settings.defaultVoiceId,
        elevenVoices = settings.elevenVoices,
        customServerVoices = customServerVoices,
        syncedNutqVoices = settings.syncedNutqVoices
    )

    val pulse = rememberInfiniteTransition(label = "bot_pulse")
    val ringScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (isRunning) 1.18f else 1.03f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "ring_scale"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero live status card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = VoiceSurface,
                border = BorderStroke(1.dp, if (isRunning) VoiceEmerald.copy(alpha = 0.55f) else VoiceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    if (isRunning) VoiceEmeraldSoft else VoiceRoseSoft,
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .scale(ringScale)
                                    .clip(CircleShape)
                                    .background(if (isRunning) VoiceEmerald.copy(alpha = 0.16f) else VoiceRose.copy(alpha = 0.14f))
                            )
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(if (isRunning) VoiceEmerald else VoiceRose),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = "حالة بوت الصوت",
                                    tint = VoiceStudioBg,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }

                        Text(
                            text = when (runtime.runState) {
                                BotRunState.RUNNING -> "البوت يعمل الآن في الخلفية"
                                BotRunState.STARTING -> "جاري الاتصال بتليجرام..."
                                BotRunState.ERROR -> "توقف بسبب خطأ"
                                BotRunState.STOPPED -> "البوت متوقف حالياً"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = when (runtime.runState) {
                                BotRunState.RUNNING -> VoiceEmerald
                                BotRunState.ERROR -> VoiceDanger
                                else -> Color.White
                            }
                        )

                        val username = runtime.botUsername.ifBlank { settings.botUsername }
                        if (username.isNotBlank()) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "@$username",
                                    fontFamily = VoiceMonoFamily,
                                    fontSize = 13.sp,
                                    color = VoiceCyan
                                )
                            }
                        }

                        if (runtime.runState == BotRunState.ERROR && runtime.lastError.isNotBlank()) {
                            Text(
                                text = runtime.lastError,
                                style = MaterialTheme.typography.bodySmall,
                                color = VoiceDanger
                            )
                        }
                    }
                }
            }
        }

        // Stats strip
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMiniCard("البصمات المرسلة", "${settings.totalVoicesSent}", VoiceRose, Modifier.weight(1f))
                StatMiniCard("أصوات حقيقية", "$totalRealVoices", VoiceCyan, Modifier.weight(1f))
                StatMiniCard("الحزم المحلية", "${settings.customPacks.size}", VoiceEmerald, Modifier.weight(1f))
            }
        }

        // Bot Token Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = VoiceSurface,
                border = BorderStroke(1.dp, VoiceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Key, contentDescription = null, tint = VoiceGold)
                        Text("توكن بوت تليجرام (@BotFather)", style = MaterialTheme.typography.titleMedium)
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = tokenInput,
                            onValueChange = onTokenChange,
                            placeholder = { Text("123456789:AAH...", fontFamily = VoiceMonoFamily, fontSize = 12.sp) },
                            singleLine = true,
                            visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(
                                    onClick = { showToken = !showToken },
                                    modifier = Modifier.testTag("toggle_token_visibility")
                                ) {
                                    Icon(
                                        imageVector = if (showToken) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = if (showToken) "إخفاء التوكن" else "إظهار التوكن",
                                        tint = VoiceTextSecondary
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VoiceRose,
                                unfocusedBorderColor = VoiceBorder,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = VoiceRose
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bot_token_input")
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onVerifyToken,
                            enabled = !isVerifying && !isStarting,
                            border = BorderStroke(1.dp, VoiceCyan.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("verify_token_button")
                        ) {
                            if (isVerifying) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = VoiceCyan)
                            } else {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = VoiceCyan, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("تحقق", color = VoiceCyan, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { if (isRunning || isStarting) onStopBot() else onStartBot() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRunning || isStarting) VoiceDanger else VoiceRose,
                                contentColor = VoiceStudioBg
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(50.dp)
                                .testTag("start_stop_bot_button")
                        ) {
                            Icon(
                                imageVector = if (isRunning || isStarting) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isRunning || isStarting) "إيقاف البوت" else "تشغيل في الخلفية",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Notification permission banner on Android 13+
        if (!notifPermissionGranted) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VoiceSurface,
                    border = BorderStroke(1.dp, VoiceGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = VoiceGold)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تفعيل إشعار الخدمة", style = MaterialTheme.typography.titleSmall, color = VoiceGold)
                            Text("يساعد Android على إبقاء البوت ظاهراً ومستقراً في الخلفية.", style = MaterialTheme.typography.bodySmall, color = VoiceTextSecondary)
                        }
                        Button(
                            onClick = onRequestNotifPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = VoiceGold, contentColor = VoiceStudioBg),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("grant_notif_button")
                        ) {
                            Text("سماح", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Active default voice shortcut
        item {
            Surface(
                onClick = onOpenVoices,
                shape = RoundedCornerShape(18.dp),
                color = VoiceSurface,
                border = BorderStroke(1.dp, VoiceBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("default_voice_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(activeVoice.dialect?.flag ?: "✨", fontSize = 26.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("الصوت الافتراضي للاستوديو", style = MaterialTheme.typography.labelMedium, color = VoiceTextSecondary)
                        Text(
                            text = "${activeVoice.nameAr} • ${activeVoice.subtitleAr} (${activeVoice.engineVoiceId})",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                    }
                    Text("تغيير", style = MaterialTheme.typography.labelLarge, color = VoiceRose)
                }
            }
        }

        // Custom voice packs shortcut
        item {
            Surface(
                onClick = onOpenPacks,
                shape = RoundedCornerShape(18.dp),
                color = VoiceSurface,
                border = BorderStroke(1.dp, VoiceCyan.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_packs_shortcut_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = VoiceCyan, modifier = Modifier.size(26.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("حزم الأصوات المخصّصة (/packs)", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        val clipCount = settings.customPacks.sumOf { it.clips.size }
                        Text(
                            text = if (settings.customPacks.isEmpty()) "أضف مقاطع MP3/OGG/WAV أو خادماً صوتياً خاصاً بك"
                            else "${settings.customPacks.size} حزمة • $clipCount مقطع جاهز للبوت",
                            style = MaterialTheme.typography.bodySmall,
                            color = VoiceTextSecondary
                        )
                    }
                    Text("إدارة", style = MaterialTheme.typography.labelLarge, color = VoiceCyan)
                }
            }
        }

        // Honest tip for background reliability
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF101627),
                border = BorderStroke(1.dp, VoiceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.BatteryAlert, contentDescription = null, tint = VoiceCyan, modifier = Modifier.size(20.dp))
                    Text(
                        text = "لتشغيل البوت بدون انقطاع على هواتف شاومي/أوبو/سامسونج: اضبط بطارية التطبيق على «غير مقيّد». وفي تليجرام يطلب البوت تلقائياً من كل عضو اختيار اللهجة ثم صوت الفتاة قبل تحويل نصه إلى بصمة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VoiceTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = VoiceSurface,
        border = BorderStroke(1.dp, VoiceBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(value, fontFamily = VoiceMonoFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = color)
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = VoiceTextSecondary, maxLines = 1)
        }
    }
}
