package com.example.lockphone.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.VaultAmber
import com.example.ui.theme.VaultAmberSoft
import com.example.ui.theme.VaultBg
import com.example.ui.theme.VaultBorder
import com.example.ui.theme.VaultCard
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultDanger
import com.example.ui.theme.VaultDangerSoft
import com.example.ui.theme.VaultElevated
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.VaultEmeraldBright
import com.example.ui.theme.VaultEmeraldSoft
import com.example.ui.theme.VaultTextMuted
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary
import kotlinx.coroutines.delay

@Composable
fun AuthLockScreen(
    isSetupMode: Boolean,
    isBusy: Boolean,
    errorMessage: String?,
    lockoutUntilMs: Long,
    onSetupPassword: (String, String) -> Unit,
    onUnlock: (String) -> Unit,
    onClearError: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var remainingLockSecs by remember(lockoutUntilMs) {
        mutableLongStateOf(((lockoutUntilMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L))
    }

    LaunchedEffect(lockoutUntilMs) {
        while (true) {
            val left = ((lockoutUntilMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
            remainingLockSecs = left
            if (left <= 0L) break
            delay(500L)
        }
    }

    val isLockedOut = !isSetupMode && remainingLockSecs > 0L
    val strength = remember(password) { computePasswordStrength(password) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(VaultBg, VaultCard.copy(alpha = 0.6f), VaultBg)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_lock_phone_fg),
                contentDescription = "شعار خاص تشفير",
                modifier = Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(28.dp))
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isSetupMode) "تعيين كلمة سر خاص تشفير" else "خاص تشفير مقفل",
                    style = MaterialTheme.typography.headlineSmall,
                    color = VaultTextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isSetupMode) {
                        "اختر كلمة سر ثابتة لحماية التطبيق ومفتاح تشفير AES-256-GCM. تعمل بدون إنترنت بالكامل."
                    } else {
                        "أدخل كلمة السر لفتح التحكم في تشفير وفك تشفير ملفاتك."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = VaultTextSecondary,
                    textAlign = TextAlign.Center
                )
            }

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = VaultCard),
                border = BorderStroke(1.dp, VaultBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            if (errorMessage != null) onClearError()
                        },
                        label = { Text(if (isSetupMode) "كلمة السر الجديدة" else "كلمة السر") },
                        singleLine = true,
                        enabled = !isBusy && !isLockedOut,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = if (isSetupMode) ImeAction.Next else ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (!isSetupMode && !isBusy && !isLockedOut) onUnlock(password)
                            }
                        ),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showPassword) "إخفاء كلمة السر" else "إظهار كلمة السر",
                                    tint = VaultTextSecondary
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VaultEmerald,
                            unfocusedBorderColor = VaultBorder,
                            focusedTextColor = VaultTextPrimary,
                            unfocusedTextColor = VaultTextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_password_input")
                    )

                    if (isSetupMode) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("قوة كلمة السر", style = MaterialTheme.typography.labelSmall, color = VaultTextMuted)
                                Text(strength.labelAr, style = MaterialTheme.typography.labelSmall, color = strength.color)
                            }
                            LinearProgressIndicator(
                                progress = { strength.fraction },
                                color = strength.color,
                                trackColor = VaultElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                        }

                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it
                                if (errorMessage != null) onClearError()
                            },
                            label = { Text("تأكيد كلمة السر") },
                            singleLine = true,
                            enabled = !isBusy,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (!isBusy) onSetupPassword(password, confirmPassword)
                                }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VaultEmerald,
                                unfocusedBorderColor = VaultBorder,
                                focusedTextColor = VaultTextPrimary,
                                unfocusedTextColor = VaultTextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_confirm_password_input")
                        )
                    }

                    AnimatedVisibility(visible = !errorMessage.isNullOrBlank() || isLockedOut) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VaultDangerSoft,
                            border = BorderStroke(1.dp, VaultDanger.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isLockedOut) {
                                    "تم القفل مؤقتاً للحماية من التخمين. انتظر $remainingLockSecs ثانية."
                                } else {
                                    errorMessage.orEmpty()
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = VaultTextPrimary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (isSetupMode) onSetupPassword(password, confirmPassword) else onUnlock(password)
                        },
                        enabled = !isBusy && !isLockedOut,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VaultEmerald, contentColor = VaultBg),
                        contentPadding = PaddingValues(vertical = 15.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(if (isSetupMode) "auth_setup_button" else "auth_unlock_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp, color = VaultBg)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("جاري التحقق وتوليد المفتاح...")
                        } else {
                            Icon(
                                imageVector = if (isSetupMode) Icons.Filled.Shield else Icons.Filled.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isSetupMode) "تثبيت كلمة السر وبدء الحماية" else "فتح التطبيق",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (isSetupMode) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VaultAmberSoft,
                    border = BorderStroke(1.dp, VaultAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "تنبيه مهم",
                            tint = VaultAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "احفظ كلمة سرك في مكان آمن! التشفير حقيقي (AES-256-GCM) بدون إنترنت ولا يوجد باب خلفي لاستعادة الملفات إذا نسيتها.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VaultTextPrimary
                        )
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = VaultEmeraldBright, modifier = Modifier.size(16.dp))
                    Text(
                        text = "محمي بتشفير AES-256-GCM • PBKDF2-SHA256 • 100% محلي",
                        style = MaterialTheme.typography.labelSmall,
                        color = VaultTextMuted
                    )
                }
            }
        }
    }
}

private data class StrengthInfo(val fraction: Float, val labelAr: String, val color: androidx.compose.ui.graphics.Color)

private fun computePasswordStrength(pwd: String): StrengthInfo {
    if (pwd.isEmpty()) return StrengthInfo(0f, "—", VaultTextMuted)
    var score = 0
    if (pwd.length >= 4) score++
    if (pwd.length >= 8) score++
    if (pwd.any { it.isDigit() } && pwd.any { it.isLetter() }) score++
    if (pwd.any { !it.isLetterOrDigit() } || pwd.length >= 12) score++
    return when (score) {
        0, 1 -> StrengthInfo(0.25f, "ضعيفة", VaultDanger)
        2 -> StrengthInfo(0.55f, "متوسطة", VaultAmber)
        3 -> StrengthInfo(0.8f, "قوية", VaultCyan)
        else -> StrengthInfo(1f, "قوية جداً", VaultEmeraldBright)
    }
}
