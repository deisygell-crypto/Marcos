package com.example.moodapk.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moodapk.model.AndroidPermOption
import com.example.moodapk.model.ProjectInspectionResult
import com.example.moodapk.model.ProjectLanguage
import com.example.moodapk.model.StarterTemplate
import com.example.moodapk.ui.MoodApkViewModel
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.ForgeAmberSoft
import com.example.ui.theme.ForgeBg
import com.example.ui.theme.ForgeBorder
import com.example.ui.theme.ForgeCyan
import com.example.ui.theme.ForgeCyanSoft
import com.example.ui.theme.ForgeEmerald
import com.example.ui.theme.ForgeEmeraldSoft
import com.example.ui.theme.ForgeMonoFamily
import com.example.ui.theme.ForgeSurface
import com.example.ui.theme.ForgeTextSecondary
import com.example.ui.theme.ForgeViolet

@Composable
fun BuildScreen(
    githubConnected: Boolean,
    githubUsername: String,
    inspection: ProjectInspectionResult?,
    isInspecting: Boolean,
    selectedLanguage: ProjectLanguage,
    appName: String,
    packageName: String,
    versionName: String,
    repoName: String,
    isPrivateRepo: Boolean,
    minSdk: Int,
    universalAbis: Boolean,
    selectedPermissions: Set<AndroidPermOption>,
    customIconBytes: ByteArray?,
    customIconLabel: String,
    isStartingBuild: Boolean,
    onZipPicked: (android.net.Uri) -> Unit,
    onPickStarter: (StarterTemplate) -> Unit,
    onClearProject: () -> Unit,
    onLanguageChange: (ProjectLanguage) -> Unit,
    onAppNameChange: (String) -> Unit,
    onPackageNameChange: (String) -> Unit,
    onVersionNameChange: (String) -> Unit,
    onRepoNameChange: (String) -> Unit,
    onPrivateToggle: (Boolean) -> Unit,
    onMinSdkChange: (Int) -> Unit,
    onUniversalAbisToggle: (Boolean) -> Unit,
    onTogglePermission: (AndroidPermOption) -> Unit,
    onIconPicked: (android.net.Uri) -> Unit,
    onClearIcon: () -> Unit,
    onStartBuild: () -> Unit,
    onOpenAccount: () -> Unit
) {
    val zipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onZipPicked(uri) }

    val iconPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onIconPicked(uri) }

    val iconBitmap = remember(customIconBytes) {
        customIconBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // GitHub link status banner
        if (!githubConnected) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ForgeAmberSoft,
                    border = BorderStroke(1.dp, ForgeAmber.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = ForgeAmber)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("اربط حساب GitHub المجاني أولاً", style = MaterialTheme.typography.titleSmall, color = ForgeAmber)
                            Text("لبناء ملفات APK تلقائياً وإنشاء مستودع جديد لكل مشروع.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                        }
                        Button(
                            onClick = onOpenAccount,
                            colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber, contentColor = ForgeBg),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("go_connect_github_button")
                        ) {
                            Text("ربط", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ForgeEmeraldSoft,
                    border = BorderStroke(0.8.dp, ForgeEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("متصل بـ GitHub Actions مجاناً", style = MaterialTheme.typography.bodySmall, color = ForgeEmerald)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text("@$githubUsername", fontFamily = ForgeMonoFamily, fontSize = 12.sp, color = Color.White)
                        }
                    }
                }
            }
        }

        // Step 1: Select ZIP project or Starter template
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ForgeSurface,
                border = BorderStroke(1.dp, ForgeBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.FolderZip, contentDescription = null, tint = ForgeCyan)
                        Text("1) اختر ملفات مشروعك (ZIP) أو قالباً جاهزاً", style = MaterialTheme.typography.titleMedium)
                    }

                    Button(
                        onClick = { zipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) },
                        enabled = !isInspecting,
                        colors = ButtonDefaults.buttonColors(containerColor = ForgeCyan, contentColor = ForgeBg),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("pick_project_zip_button")
                    ) {
                        if (isInspecting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ForgeBg)
                            Spacer(Modifier.width(8.dp))
                            Text("جاري فحص ملفات المشروع...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Filled.FolderZip, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("استيراد مشروع ZIP من الهاتف", fontWeight = FontWeight.Bold)
                        }
                    }

                    Text("أو جرّب فوراً بقالب حقيقي جاهز:", style = MaterialTheme.typography.labelMedium, color = ForgeTextSecondary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StarterTemplate.entries.forEach { tpl ->
                            OutlinedButton(
                                onClick = { onPickStarter(tpl) },
                                border = BorderStroke(1.dp, ForgeBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("starter_${tpl.id}")
                            ) {
                                Text(
                                    text = if (tpl == StarterTemplate.WEB_APP) "قالب Web" else "قالب Python",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    if (inspection != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ForgeBg.copy(alpha = 0.7f),
                            border = BorderStroke(0.8.dp, ForgeEmerald.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(inspection.sourceLabel, style = MaterialTheme.typography.titleSmall, color = ForgeEmerald)
                                        Text(
                                            text = "${inspection.files.size} ملف • ${MoodApkViewModel.formatMb(inspection.totalBytes)} • كشف تلقائي: ${inspection.detectedLanguage.badge}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ForgeTextSecondary
                                        )
                                    }
                                    IconButton(onClick = onClearProject) {
                                        Icon(Icons.Outlined.Close, contentDescription = "إزالة المشروع", tint = ForgeTextSecondary)
                                    }
                                }

                                inspection.warningsAr.forEach { w ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Outlined.Info, contentDescription = null, tint = ForgeAmber, modifier = Modifier.size(15.dp))
                                        Text(w, style = MaterialTheme.typography.labelSmall, color = ForgeAmber)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Step 2: Language selection
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ForgeSurface,
                border = BorderStroke(1.dp, ForgeBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Code, contentDescription = null, tint = ForgeViolet)
                        Text("2) لغة المشروع ومحرّك البناء", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProjectLanguage.entries.forEach { lang ->
                            val selected = lang == selectedLanguage
                            FilterChip(
                                selected = selected,
                                onClick = { onLanguageChange(lang) },
                                label = { Text("${lang.badge} • ${lang.labelAr.substringBefore(" (")}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ForgeEmeraldSoft,
                                    selectedLabelColor = ForgeEmerald
                                ),
                                modifier = Modifier.testTag("lang_chip_${lang.code}")
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ForgeCyanSoft,
                        border = BorderStroke(0.8.dp, ForgeCyan.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${selectedLanguage.labelAr} (${selectedLanguage.estTimeAr})\n${selectedLanguage.hintAr}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        // Step 3: Customize App Name, Package ID, Version, Icon, Repo
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ForgeSurface,
                border = BorderStroke(1.dp, ForgeBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Build, contentDescription = null, tint = ForgeEmerald)
                        Text("3) تخصيص التطبيق والمستودع", style = MaterialTheme.typography.titleMedium)
                    }

                    OutlinedTextField(
                        value = appName,
                        onValueChange = onAppNameChange,
                        label = { Text("اسم التطبيق (App Name)") },
                        placeholder = { Text("مثال: تطبيقي الأول") },
                        singleLine = true,
                        colors = forgeFieldColors(ForgeEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("build_app_name_input")
                    )

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = packageName,
                            onValueChange = onPackageNameChange,
                            label = { Text("Package Name (applicationId)") },
                            placeholder = { Text("com.mood.myapp", fontFamily = ForgeMonoFamily) },
                            singleLine = true,
                            colors = forgeFieldColors(ForgeCyan),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("build_package_name_input")
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = versionName,
                                onValueChange = onVersionNameChange,
                                label = { Text("Version") },
                                placeholder = { Text("1.0.0", fontFamily = ForgeMonoFamily) },
                                singleLine = true,
                                colors = forgeFieldColors(ForgeCyan),
                                modifier = Modifier.weight(0.9f)
                            )
                            OutlinedTextField(
                                value = repoName,
                                onValueChange = onRepoNameChange,
                                label = { Text("New GitHub Repo") },
                                placeholder = { Text("my-mood-app", fontFamily = ForgeMonoFamily) },
                                singleLine = true,
                                colors = forgeFieldColors(ForgeEmerald),
                                modifier = Modifier
                                    .weight(1.5f)
                                    .testTag("build_repo_name_input")
                            )
                        }
                    }

                    // Icon picker (zero-permission Photo Picker)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (iconBitmap != null) {
                            Image(
                                bitmap = iconBitmap,
                                contentDescription = "أيقونة التطبيق المختارة",
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        OutlinedButton(
                            onClick = { iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            border = BorderStroke(1.dp, ForgeBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_app_icon_button")
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = customIconLabel.ifBlank { "اختيار أيقونة التطبيق (اختياري)" },
                                color = Color.White,
                                fontSize = 12.sp
                            )
                        }
                        if (iconBitmap != null) {
                            IconButton(onClick = onClearIcon) {
                                Icon(Icons.Outlined.Close, contentDescription = "إزالة الأيقونة", tint = ForgeTextSecondary)
                            }
                        }
                    }

                    // Toggles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("مستودع خاص (Private)", style = MaterialTheme.typography.titleSmall)
                            Text("يبقى الكود سرياً في حسابك (2000 دقيقة بناء مجانية شهرياً).", style = MaterialTheme.typography.labelSmall, color = ForgeTextSecondary)
                        }
                        Switch(
                            checked = isPrivateRepo,
                            onCheckedChange = onPrivateToggle,
                            colors = SwitchDefaults.colors(checkedThumbColor = ForgeBg, checkedTrackColor = ForgeEmerald)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("دعم جميع الهواتف (arm64 + armv7)", style = MaterialTheme.typography.titleSmall)
                            Text("يعمل على هواتف أندرويد الحديثة والقديمة بدون مشاكل.", style = MaterialTheme.typography.labelSmall, color = ForgeTextSecondary)
                        }
                        Switch(
                            checked = universalAbis,
                            onCheckedChange = onUniversalAbisToggle,
                            colors = SwitchDefaults.colors(checkedThumbColor = ForgeBg, checkedTrackColor = ForgeCyan)
                        )
                    }

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("أقل إصدار Android مدعوم (minSdk)", style = MaterialTheme.typography.labelLarge)
                            Text("API $minSdk (${apiToAndroidVersion(minSdk)})", style = MaterialTheme.typography.labelLarge, color = ForgeCyan)
                        }
                        Slider(
                            value = minSdk.toFloat(),
                            onValueChange = { onMinSdkChange(it.toInt()) },
                            valueRange = 21f..30f,
                            steps = 8,
                            colors = SliderDefaults.colors(thumbColor = ForgeCyan, activeTrackColor = ForgeCyan)
                        )
                    }

                    // Permissions chips
                    Text("صلاحيات التطبيق الناتج:", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AndroidPermOption.entries.forEach { perm ->
                            val checked = perm in selectedPermissions
                            FilterChip(
                                selected = checked,
                                onClick = { onTogglePermission(perm) },
                                label = { Text(perm.labelAr) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ForgeCyanSoft,
                                    selectedLabelColor = ForgeCyan
                                )
                            )
                        }
                    }
                }
            }
        }

        // Launch build button
        item {
            Button(
                onClick = onStartBuild,
                enabled = !isStartingBuild,
                colors = ButtonDefaults.buttonColors(containerColor = ForgeEmerald, contentColor = ForgeBg),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("start_build_apk_button")
            ) {
                if (isStartingBuild) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = ForgeBg)
                    Spacer(Modifier.width(8.dp))
                    Text("جاري إنشاء المستودع ورفع المشروع...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Outlined.RocketLaunch, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("إنشاء مستودع وبناء APK الآن", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

private fun apiToAndroidVersion(api: Int): String = when (api) {
    21 -> "Android 5.0"
    22 -> "Android 5.1"
    23 -> "Android 6.0"
    24 -> "Android 7.0"
    25 -> "Android 7.1"
    26 -> "Android 8.0"
    27 -> "Android 8.1"
    28 -> "Android 9.0"
    29 -> "Android 10"
    else -> "Android 11"
}

@Composable
internal fun forgeFieldColors(accent: Color) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = accent,
    unfocusedBorderColor = ForgeBorder,
    focusedLabelColor = accent,
    unfocusedLabelColor = ForgeTextSecondary,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    cursorColor = accent
)
