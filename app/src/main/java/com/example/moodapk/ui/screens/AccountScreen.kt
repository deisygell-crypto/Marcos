package com.example.moodapk.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.OpenInBrowser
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moodapk.data.BuilderSettings
import com.example.moodapk.model.ProjectLanguage
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.ForgeBg
import com.example.ui.theme.ForgeBorder
import com.example.ui.theme.ForgeCyan
import com.example.ui.theme.ForgeDanger
import com.example.ui.theme.ForgeEmerald
import com.example.ui.theme.ForgeEmeraldSoft
import com.example.ui.theme.ForgeMonoFamily
import com.example.ui.theme.ForgeSurface
import com.example.ui.theme.ForgeTextSecondary

@Composable
fun AccountScreen(
    settings: BuilderSettings,
    tokenInput: String,
    isVerifying: Boolean,
    onTokenChange: (String) -> Unit,
    onVerifyAndSave: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    var showToken by rememberSaveable { mutableStateOf(false) }
    val connected = settings.githubToken.isNotBlank() && settings.githubUsername.isNotBlank()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // GitHub Token card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ForgeSurface,
                border = BorderStroke(1.dp, if (connected) ForgeEmerald.copy(alpha = 0.55f) else ForgeBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Key, contentDescription = null, tint = ForgeEmerald)
                        Text("ربط حساب GitHub المجاني (Token)", style = MaterialTheme.typography.titleMedium)
                    }

                    if (connected) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ForgeEmeraldSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = ForgeEmerald)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("الحساب متصل وجاهز للبناء", style = MaterialTheme.typography.titleSmall, color = ForgeEmerald)
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = "@${settings.githubUsername}  •  ${settings.githubScopes.joinToString(", ").ifBlank { "classic" }}",
                                            fontFamily = ForgeMonoFamily,
                                            fontSize = 11.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = tokenInput,
                            onValueChange = onTokenChange,
                            label = { Text("GitHub Personal Access Token") },
                            placeholder = { Text("ghp_xxxxxxxxxxxx", fontFamily = ForgeMonoFamily, fontSize = 12.sp) },
                            singleLine = true,
                            visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showToken = !showToken }) {
                                    Icon(
                                        imageVector = if (showToken) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = if (showToken) "إخفاء التوكن" else "إظهار التوكن",
                                        tint = ForgeTextSecondary
                                    )
                                }
                            },
                            colors = forgeFieldColors(ForgeEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("github_token_input")
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onVerifyAndSave,
                            enabled = !isVerifying,
                            colors = ButtonDefaults.buttonColors(containerColor = ForgeEmerald, contentColor = ForgeBg),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("verify_github_token_button")
                        ) {
                            if (isVerifying) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ForgeBg)
                                Spacer(Modifier.width(6.dp))
                            }
                            Text("تحقق وحفظ", fontWeight = FontWeight.Bold)
                        }

                        if (connected) {
                            OutlinedButton(
                                onClick = onDisconnect,
                                border = BorderStroke(1.dp, ForgeDanger.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(0.7f)
                                    .height(48.dp)
                            ) {
                                Text("فصل", color = ForgeDanger, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Text(
                        text = "التوكن يُحفظ محلياً داخل هاتفك فقط ولا يُرسل لأي جهة سوى api.github.com (تم تعطيل النسخ الاحتياطي السحابي لحمايته).",
                        style = MaterialTheme.typography.labelSmall,
                        color = ForgeTextSecondary
                    )
                }
            }
        }

        // How to create a free GitHub token in 30 seconds
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ForgeSurface,
                border = BorderStroke(1.dp, ForgeCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.HelpOutline, contentDescription = null, tint = ForgeCyan)
                        Text("كيف تحصل على GitHub Token مجاناً في 30 ثانية؟", style = MaterialTheme.typography.titleSmall, color = ForgeCyan)
                    }
                    GuideLine("1", "افتح صفحة Tokens (classic) في GitHub بالزر بالأسفل.")
                    GuideLine("2", "اضغط Generate new token (classic) واكتب أي اسم.")
                    GuideLine("3", "ضع علامة صح على صلاحيتي: repo و workflow فقط.")
                    GuideLine("4", "انسخ التوكن (يبدأ بـ ghp_) والصقه بالأعلى.")
                    OutlinedButton(
                        onClick = { onOpenUrl("https://github.com/settings/tokens/new?scopes=repo,workflow&description=MoodAPK") },
                        border = BorderStroke(1.dp, ForgeCyan.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("فتح صفحة إنشاء التوكن في GitHub", color = ForgeCyan, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Supported languages overview (honest matrix)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ForgeSurface,
                border = BorderStroke(1.dp, ForgeAmber.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اللغات المدعومة ومدة البناء المتوقعة", style = MaterialTheme.typography.titleSmall, color = ForgeAmber)
                    ProjectLanguage.entries.forEach { lang ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${lang.badge} • ${lang.labelAr}", style = MaterialTheme.typography.bodySmall, color = Color.White, modifier = Modifier.weight(1f))
                            Text(lang.estTimeAr, style = MaterialTheme.typography.labelSmall, color = ForgeCyan)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideLine(num: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = ForgeEmeraldSoft,
            modifier = Modifier.size(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(num, fontFamily = ForgeMonoFamily, fontSize = 11.sp, color = ForgeEmerald)
                }
            }
        }
        Text(text, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
    }
}
