package com.example.moodvoice.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moodvoice.model.CustomAudioClip
import com.example.moodvoice.model.CustomServerConfig
import com.example.moodvoice.model.CustomVoicePack
import com.example.moodvoice.model.VoiceSample
import com.example.ui.theme.VoiceBorder
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoiceCyanSoft
import com.example.ui.theme.VoiceDanger
import com.example.ui.theme.VoiceEmerald
import com.example.ui.theme.VoiceGold
import com.example.ui.theme.VoiceMonoFamily
import com.example.ui.theme.VoiceRose
import com.example.ui.theme.VoiceRoseSoft
import com.example.ui.theme.VoiceStudioBg
import com.example.ui.theme.VoiceSurface
import com.example.ui.theme.VoiceTextSecondary

@Composable
fun CustomPacksScreen(
    packs: List<CustomVoicePack>,
    voiceSamples: List<VoiceSample>,
    customServer: CustomServerConfig,
    elevenConnected: Boolean,
    isImporting: Boolean,
    cloningSampleId: String?,
    playingClipId: String?,
    onCreatePack: (name: String, description: String) -> Unit,
    onDeletePack: (packId: String) -> Unit,
    onImportClips: (packId: String, uris: List<Uri>) -> Unit,
    onRenameClip: (packId: String, clipId: String, newTitle: String) -> Unit,
    onDeleteClip: (packId: String, clipId: String) -> Unit,
    onTogglePlayClip: (CustomAudioClip) -> Unit,
    onShareClip: (CustomAudioClip) -> Unit,
    onImportVoiceSample: (uri: Uri, name: String) -> Unit,
    onCloneVoiceSample: (sampleId: String, target: String, consentGiven: Boolean) -> Unit,
    onUseClonedVoice: (VoiceSample) -> Unit,
    onTogglePlaySample: (VoiceSample) -> Unit,
    onDeleteSample: (sampleId: String) -> Unit,
    onSaveCustomServer: (CustomServerConfig) -> Unit
) {
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var newPackName by rememberSaveable { mutableStateOf("") }
    var newPackDesc by rememberSaveable { mutableStateOf("") }

    var newSampleName by rememberSaveable { mutableStateOf("") }
    var cloneConsentChecked by rememberSaveable { mutableStateOf(false) }

    var activeImportPackId by rememberSaveable { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<Pair<String, CustomAudioClip>?>(null) }
    var renameInput by rememberSaveable { mutableStateOf("") }
    var deletePackTarget by remember { mutableStateOf<CustomVoicePack?>(null) }

    // Custom TTS server draft state
    var srvEnabled by rememberSaveable { mutableStateOf(customServer.enabled) }
    var srvUrl by rememberSaveable { mutableStateOf(customServer.baseUrl) }
    var srvKey by rememberSaveable { mutableStateOf(customServer.apiKey) }
    var srvModel by rememberSaveable { mutableStateOf(customServer.modelName.ifBlank { "tts-1" }) }
    var srvVoices by rememberSaveable { mutableStateOf(customServer.voiceNamesCsv) }

    LaunchedEffect(customServer) {
        srvEnabled = customServer.enabled
        srvUrl = customServer.baseUrl
        srvKey = customServer.apiKey
        srvModel = customServer.modelName.ifBlank { "tts-1" }
        srvVoices = customServer.voiceNamesCsv
    }

    val multiAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val packId = activeImportPackId
        if (packId != null && uris.isNotEmpty()) {
            onImportClips(packId, uris)
        }
        activeImportPackId = null
    }

    val sampleAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportVoiceSample(uri, newSampleName)
            newSampleName = ""
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Section 0: Instant Voice Cloning from Telegram / Phone
        item {
            val serverReady = customServer.enabled && customServer.baseUrl.isNotBlank()
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = VoiceSurface,
                border = BorderStroke(1.dp, VoiceRose.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Mic, contentDescription = null, tint = VoiceRose)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("استنساخ نبرة الصوت (${voiceSamples.size})", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                text = "أرسل بصمة 10–30ث لبوت تليجرام أو اخترها من هاتفك، ثم استنسخها عبر ElevenLabs أو خادمك.",
                                style = MaterialTheme.typography.labelSmall,
                                color = VoiceTextSecondary
                            )
                        }
                    }

                    OutlinedTextField(
                        value = newSampleName,
                        onValueChange = { newSampleName = it },
                        label = { Text("اسم الصوت المستنسخ (مثال: صوتي الشخصي)") },
                        singleLine = true,
                        colors = studioTextFieldColors(VoiceRose),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clone_sample_name_input")
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = cloneConsentChecked,
                            onCheckedChange = { cloneConsentChecked = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = VoiceEmerald,
                                checkmarkColor = VoiceStudioBg
                            ),
                            modifier = Modifier.testTag("clone_consent_checkbox")
                        )
                        Text(
                            text = "أقرّ أن العيّنة الصوتية لي أو لديّ موافقة صريحة من صاحبها.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }

                    Button(
                        onClick = { sampleAudioPicker.launch(arrayOf("audio/*")) },
                        enabled = !isImporting,
                        colors = ButtonDefaults.buttonColors(containerColor = VoiceRose, contentColor = VoiceStudioBg),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pick_voice_sample_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("إضافة عيّنة صوتية من الهاتف", fontWeight = FontWeight.Bold)
                    }

                    if (!elevenConnected && !serverReady) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VoiceCyanSoft,
                            border = BorderStroke(0.8.dp, VoiceCyan.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "ملاحظة صادقة: الهاتف وحده لا يشغّل نماذج الاستنساخ الثقيلة محلياً. سيتم حفظ عيّنتك الحقيقية الآن، ولتحويل أي نص بنفس النبرة اربط مفتاح ElevenLabs في تبويب «الأصوات» أو خادمك (XTTS-v2 / Fish Speech) بالأسفل.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (voiceSamples.isNotEmpty()) {
                        HorizontalDivider(color = VoiceBorder)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            voiceSamples.forEach { sample ->
                                val isPlaying = playingClipId == "sample:${sample.id}"
                                val isCloning = cloningSampleId == sample.id
                                val isCloned = sample.clonedVoiceId.isNotBlank()
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = VoiceStudioBg.copy(alpha = 0.6f),
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (isCloned) VoiceEmerald.copy(alpha = 0.5f) else VoiceBorder
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onTogglePlaySample(sample) },
                                                modifier = Modifier.testTag("play_sample_${sample.id}")
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isPlaying) VoiceRose else VoiceCyan.copy(alpha = 0.2f),
                                                    modifier = Modifier.size(34.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                                            contentDescription = if (isPlaying) "إيقاف" else "تشغيل ${sample.name}",
                                                            tint = if (isPlaying) VoiceStudioBg else VoiceCyan,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(sample.name, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1)
                                                val meta = buildString {
                                                    append(if (sample.source == "telegram") "من تليجرام" else "من الهاتف")
                                                    if (sample.durationSec > 0) append(" • ${sample.durationSec}ث")
                                                    append(if (isCloned) " • مستنسخ جاهز" else " • محفوظة محلياً")
                                                }
                                                Text(
                                                    text = meta,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isCloned) VoiceEmerald else VoiceTextSecondary
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteSample(sample.id) },
                                                modifier = Modifier.testTag("delete_sample_${sample.id}")
                                            ) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف ${sample.name}", tint = VoiceDanger, modifier = Modifier.size(19.dp))
                                            }
                                        }

                                        if (isCloned) {
                                            OutlinedButton(
                                                onClick = { onUseClonedVoice(sample) },
                                                border = BorderStroke(1.dp, VoiceEmerald.copy(alpha = 0.7f)),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = VoiceEmerald, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("تفعيل هذا الصوت المستنسخ الآن", color = VoiceEmerald, fontWeight = FontWeight.Bold)
                                            }
                                        } else {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (elevenConnected) {
                                                    Button(
                                                        onClick = { onCloneVoiceSample(sample.id, "elevenlabs", cloneConsentChecked) },
                                                        enabled = !isCloning && cloningSampleId == null,
                                                        colors = ButtonDefaults.buttonColors(containerColor = VoiceGold, contentColor = VoiceStudioBg),
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("clone_11_${sample.id}")
                                                    ) {
                                                        if (isCloning) {
                                                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = VoiceStudioBg)
                                                        } else {
                                                            Text("استنساخ ElevenLabs", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                        }
                                                    }
                                                }
                                                if (serverReady) {
                                                    Button(
                                                        onClick = { onCloneVoiceSample(sample.id, "custom_server", cloneConsentChecked) },
                                                        enabled = !isCloning && cloningSampleId == null,
                                                        colors = ButtonDefaults.buttonColors(containerColor = VoiceCyan, contentColor = VoiceStudioBg),
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("clone_srv_${sample.id}")
                                                    ) {
                                                        if (isCloning) {
                                                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = VoiceStudioBg)
                                                        } else {
                                                            Text("استنساخ الخادم", fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
                }
            }
        }

        // Intro banner for local packs
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = VoiceCyanSoft,
                border = BorderStroke(0.8.dp, VoiceCyan.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = VoiceCyan, modifier = Modifier.size(18.dp))
                    Text(
                        text = "أضف حزمك الصوتية الجاهزة (MP3 / OGG / WAV / M4A) مباشرة من هاتفك بدون صلاحيات تخزين! سيرسلها بوت تليجرام تلقائياً عند أمر /packs أو عند كتابة اسم أي مقطع.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }
        }

        // Section 1 header + create button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = VoiceRose)
                    Text(
                        text = "حزم الأصوات المحلية (${packs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
                Button(
                    onClick = {
                        newPackName = ""
                        newPackDesc = ""
                        showCreateDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VoiceRose, contentColor = VoiceStudioBg),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("create_pack_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("حزمة جديدة", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (isImporting) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VoiceSurface,
                    border = BorderStroke(0.8.dp, VoiceCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = VoiceCyan)
                        Text("جاري استيراد المقاطع الصوتية بأمان...", style = MaterialTheme.typography.bodySmall, color = VoiceCyan)
                    }
                }
            }
        }

        if (packs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = VoiceSurface,
                    border = BorderStroke(1.dp, VoiceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AudioFile,
                            contentDescription = null,
                            tint = VoiceRose.copy(alpha = 0.85f),
                            modifier = Modifier.size(38.dp)
                        )
                        Text("لا توجد حزم محلية بعد", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            text = "اضغط «حزمة جديدة» لإنشاء حزمة (مثلاً: ردود مصرية أو تحيات بنات)، ثم أضف إليها مقاطعك الصوتية الجاهزة لاستخدامها هنا وفي بوت تليجرام.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VoiceTextSecondary
                        )
                    }
                }
            }
        } else {
            items(packs, key = { it.id }) { pack ->
                PackCard(
                    pack = pack,
                    playingClipId = playingClipId,
                    isImporting = isImporting,
                    onAddClips = {
                        activeImportPackId = pack.id
                        multiAudioPicker.launch(arrayOf("audio/*"))
                    },
                    onDeletePack = { deletePackTarget = pack },
                    onTogglePlayClip = onTogglePlayClip,
                    onRenameClip = { clip ->
                        renameTarget = pack.id to clip
                        renameInput = clip.title
                    },
                    onShareClip = onShareClip,
                    onDeleteClip = { clip -> onDeleteClip(pack.id, clip.id) }
                )
            }
        }

        // Section 2: Custom OpenAI-compatible TTS Server
        item {
            Spacer(Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = VoiceSurface,
                border = BorderStroke(1.dp, VoiceGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.CloudSync, contentDescription = null, tint = VoiceGold)
                            Column {
                                Text("خادم صوتي مخصّص (TTS API)", style = MaterialTheme.typography.titleSmall, color = VoiceGold)
                                Text(
                                    text = "يدعم XTTS-v2 وFish Speech وKokoro المتوافقة مع OpenAI",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VoiceTextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = srvEnabled,
                            onCheckedChange = { srvEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = VoiceStudioBg,
                                checkedTrackColor = VoiceGold
                            ),
                            modifier = Modifier.testTag("custom_server_toggle")
                        )
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = srvUrl,
                            onValueChange = { srvUrl = it },
                            label = { Text("Base URL") },
                            placeholder = { Text("https://your-tts-server.example.com", fontFamily = VoiceMonoFamily, fontSize = 12.sp) },
                            singleLine = true,
                            colors = studioTextFieldColors(VoiceGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_server_url_input")
                        )

                        OutlinedTextField(
                            value = srvKey,
                            onValueChange = { srvKey = it },
                            label = { Text("API Key (optional)") },
                            placeholder = { Text("sk-...", fontFamily = VoiceMonoFamily, fontSize = 12.sp) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            colors = studioTextFieldColors(VoiceGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_server_key_input")
                        )

                        OutlinedTextField(
                            value = srvModel,
                            onValueChange = { srvModel = it },
                            label = { Text("Model") },
                            placeholder = { Text("tts-1", fontFamily = VoiceMonoFamily, fontSize = 12.sp) },
                            singleLine = true,
                            colors = studioTextFieldColors(VoiceGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_server_model_input")
                        )

                        OutlinedTextField(
                            value = srvVoices,
                            onValueChange = { srvVoices = it },
                            label = { Text("Voice IDs (comma separated)") },
                            placeholder = { Text("alloy, nova, layla_ar", fontFamily = VoiceMonoFamily, fontSize = 12.sp) },
                            minLines = 2,
                            maxLines = 4,
                            colors = studioTextFieldColors(VoiceGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_server_voices_input")
                        )
                    }

                    Button(
                        onClick = {
                            onSaveCustomServer(
                                CustomServerConfig(
                                    enabled = srvEnabled,
                                    baseUrl = srvUrl,
                                    apiKey = srvKey,
                                    modelName = srvModel,
                                    voiceNamesCsv = srvVoices
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VoiceGold, contentColor = VoiceStudioBg),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("custom_server_save_button")
                    ) {
                        Text("حفظ وتفعيل إعدادات الخادم", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Create pack dialog
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = VoiceSurface,
            title = { Text("إنشاء حزمة صوتية جديدة", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPackName,
                        onValueChange = { newPackName = it },
                        label = { Text("اسم الحزمة") },
                        placeholder = { Text("مثال: ردود مصرية جاهزة") },
                        singleLine = true,
                        colors = studioTextFieldColors(VoiceRose),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_pack_name_input")
                    )
                    OutlinedTextField(
                        value = newPackDesc,
                        onValueChange = { newPackDesc = it },
                        label = { Text("وصف مختصر (اختياري)") },
                        singleLine = true,
                        colors = studioTextFieldColors(VoiceRose),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreatePack(newPackName, newPackDesc)
                        showCreateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VoiceRose, contentColor = VoiceStudioBg),
                    modifier = Modifier.testTag("confirm_create_pack_button")
                ) {
                    Text("إنشاء", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("إلغاء", color = VoiceTextSecondary)
                }
            }
        )
    }

    // Rename clip dialog
    renameTarget?.let { (packId, clip) ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = VoiceSurface,
            title = { Text("تعديل اسم المقطع", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "يمكن لأي عضو في تليجرام كتابة هذا الاسم لإرسال المقطع فوراً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VoiceTextSecondary
                    )
                    OutlinedTextField(
                        value = renameInput,
                        onValueChange = { renameInput = it },
                        label = { Text("الاسم الجديد") },
                        singleLine = true,
                        colors = studioTextFieldColors(VoiceCyan),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rename_clip_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameClip(packId, clip.id, renameInput)
                        renameTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VoiceCyan, contentColor = VoiceStudioBg),
                    modifier = Modifier.testTag("confirm_rename_clip_button")
                ) {
                    Text("حفظ", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("إلغاء", color = VoiceTextSecondary)
                }
            }
        )
    }

    // Confirm delete pack dialog
    deletePackTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deletePackTarget = null },
            containerColor = VoiceSurface,
            title = { Text("حذف حزمة «${target.name}»؟", color = Color.White) },
            text = {
                Text(
                    text = "سيتم حذف الحزمة وجميع مقاطعها المستوردة (${target.clips.size}) من داخل التطبيق نهائياً.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VoiceTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePack(target.id)
                        deletePackTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VoiceDanger, contentColor = Color.White)
                ) {
                    Text("حذف", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletePackTarget = null }) {
                    Text("تراجع", color = VoiceTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun PackCard(
    pack: CustomVoicePack,
    playingClipId: String?,
    isImporting: Boolean,
    onAddClips: () -> Unit,
    onDeletePack: () -> Unit,
    onTogglePlayClip: (CustomAudioClip) -> Unit,
    onRenameClip: (CustomAudioClip) -> Unit,
    onShareClip: (CustomAudioClip) -> Unit,
    onDeleteClip: (CustomAudioClip) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = VoiceSurface,
        border = BorderStroke(1.dp, VoiceBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pack_card_${pack.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(pack.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    val subtitle = buildString {
                        append("${pack.clips.size} مقطع")
                        if (pack.description.isNotBlank()) append(" • ${pack.description}")
                    }
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = VoiceTextSecondary)
                }
                IconButton(
                    onClick = onDeletePack,
                    modifier = Modifier.testTag("delete_pack_${pack.id}")
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف حزمة ${pack.name}", tint = VoiceDanger)
                }
            }

            OutlinedButton(
                onClick = onAddClips,
                enabled = !isImporting,
                border = BorderStroke(1.dp, VoiceCyan.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_clips_${pack.id}")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = VoiceCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("إضافة مقاطع صوتية (MP3 / OGG / WAV / M4A)", color = VoiceCyan, fontWeight = FontWeight.Bold)
            }

            if (pack.clips.isNotEmpty()) {
                HorizontalDivider(color = VoiceBorder)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    pack.clips.forEach { clip ->
                        val isPlaying = playingClipId == clip.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isPlaying) VoiceRoseSoft else VoiceStudioBg.copy(alpha = 0.55f),
                            border = BorderStroke(0.8.dp, if (isPlaying) VoiceRose else VoiceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onTogglePlayClip(clip) },
                                    modifier = Modifier.testTag("play_clip_${clip.id}")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isPlaying) VoiceRose else VoiceCyan.copy(alpha = 0.2f),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                                contentDescription = if (isPlaying) "إيقاف" else "تشغيل ${clip.title}",
                                                tint = if (isPlaying) VoiceStudioBg else VoiceCyan,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = clip.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = clip.extension.uppercase(),
                                            fontFamily = VoiceMonoFamily,
                                            fontSize = 10.sp,
                                            color = VoiceEmerald
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { onRenameClip(clip) },
                                    modifier = Modifier.testTag("rename_clip_${clip.id}")
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "تعديل اسم ${clip.title}", tint = VoiceTextSecondary, modifier = Modifier.size(19.dp))
                                }
                                IconButton(
                                    onClick = { onShareClip(clip) },
                                    modifier = Modifier.testTag("share_clip_${clip.id}")
                                ) {
                                    Icon(Icons.Outlined.Share, contentDescription = "مشاركة ${clip.title}", tint = VoiceEmerald, modifier = Modifier.size(19.dp))
                                }
                                IconButton(
                                    onClick = { onDeleteClip(clip) },
                                    modifier = Modifier.testTag("delete_clip_${clip.id}")
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف ${clip.title}", tint = VoiceDanger, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun studioTextFieldColors(accent: Color) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = accent,
    unfocusedBorderColor = VoiceBorder,
    focusedLabelColor = accent,
    unfocusedLabelColor = VoiceTextSecondary,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    cursorColor = accent
)
