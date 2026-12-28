package com.example.arabvoice.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.arabvoice.data.AppSettings
import com.example.arabvoice.data.ArabDialect
import com.example.arabvoice.data.VoiceCategory
import com.example.arabvoice.data.VoiceEngine
import com.example.arabvoice.data.VoiceSpeaker
import com.example.ui.theme.MonoFont
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioAmberSoft
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioEmeraldBright
import com.example.ui.theme.StudioEmeraldSoft
import com.example.ui.theme.StudioSurfaceCard
import com.example.ui.theme.StudioTeal
import com.example.ui.theme.StudioTealSoft
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@Composable
fun VoicesScreen(
    settings: AppSettings,
    speakers: List<VoiceSpeaker>,
    activeSpeakerId: String,
    isSyncing: Boolean,
    previewingSpeakerId: String?,
    onSyncNutq: () -> Unit,
    onSelectSpeaker: (VoiceSpeaker) -> Unit,
    onPreviewSpeaker: (VoiceSpeaker) -> Unit,
    onSaveElevenLabs: (String) -> Unit,
    onSaveCustomServer: (String, String) -> Unit
) {
    var filterDialect by rememberSaveable { mutableStateOf<String>("ALL") }
    var filterCategory by rememberSaveable { mutableStateOf<String>("ALL") }
    var filterEngine by rememberSaveable { mutableStateOf<String>(VoiceEngine.GEMINI_STUDIO.id) }
    var showAdvancedEngines by rememberSaveable { mutableStateOf(false) }

    var elKeyInput by remember(settings.elevenLabsApiKey) { mutableStateOf(settings.elevenLabsApiKey) }
    var serverUrlInput by remember(settings.customServerUrl) { mutableStateOf(settings.customServerUrl) }
    var serverKeyInput by remember(settings.customServerKey) { mutableStateOf(settings.customServerKey) }

    val filtered = speakers.filter { sp ->
        (filterEngine == "ALL" || sp.engine.id == filterEngine) &&
            (filterDialect == "ALL" || sp.dialect.id == filterDialect) &&
            (filterCategory == "ALL" || sp.category.id == filterCategory)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "الأصوات الحقيقية (${filtered.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = StudioTextPrimary
                    )
                    Text(
                        text = "مصر • العراق • السعودية • الجزائر • المغرب • الكويت • سوريا",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                }
                OutlinedButton(
                    onClick = onSyncNutq,
                    enabled = !isSyncing,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("sync_nutq_voices_button")
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = StudioEmerald)
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تحديث")
                }
            }
        }

        // Engine filter row (Studio HD front and center!)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = filterEngine == VoiceEngine.GEMINI_STUDIO.id,
                    onClick = { filterEngine = VoiceEngine.GEMINI_STUDIO.id },
                    label = { Text("ستوديو بشري HD") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioEmeraldSoft,
                        selectedLabelColor = StudioEmeraldBright
                    )
                )
                FilterChip(
                    selected = filterEngine == VoiceEngine.NUTQ.id,
                    onClick = { filterEngine = VoiceEngine.NUTQ.id },
                    label = { Text("MP3 مباشر") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioTealSoft,
                        selectedLabelColor = StudioTeal
                    )
                )
                FilterChip(
                    selected = filterEngine == "ALL",
                    onClick = { filterEngine = "ALL" },
                    label = { Text("الكل") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioAmberSoft,
                        selectedLabelColor = StudioAmber
                    )
                )
            }
        }

        // Dialect filter row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = filterDialect == "ALL",
                    onClick = { filterDialect = "ALL" },
                    label = { Text("كل الدول") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioEmeraldSoft,
                        selectedLabelColor = StudioEmeraldBright
                    )
                )
                ArabDialect.entries.forEach { d ->
                    FilterChip(
                        selected = filterDialect == d.id,
                        onClick = { filterDialect = d.id },
                        label = { Text("${d.flag} ${d.nameAr}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StudioEmeraldSoft,
                            selectedLabelColor = StudioEmeraldBright
                        )
                    )
                }
            }
        }

        // Category filter row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = filterCategory == "ALL",
                    onClick = { filterCategory = "ALL" },
                    label = { Text("كل الفئات") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioTealSoft,
                        selectedLabelColor = StudioTeal
                    )
                )
                VoiceCategory.entries.forEach { c ->
                    FilterChip(
                        selected = filterCategory == c.id,
                        onClick = { filterCategory = c.id },
                        label = { Text(c.shortAr) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StudioTealSoft,
                            selectedLabelColor = StudioTeal
                        )
                    )
                }
            }
        }

        // Optional ElevenLabs / Custom Server panel for real dedicated child/cloned voices
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = StudioSurfaceCard),
                border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Surface(
                        onClick = { showAdvancedEngines = !showAdvancedEngines },
                        color = StudioSurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_pro_engines")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Key, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(20.dp))
                                Column {
                                    Text(
                                        text = "إضافة أصوات أطفال/مستنسخة حقيقية (اختياري)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = StudioTextPrimary
                                    )
                                    Text(
                                        text = "ربط ElevenLabs أو خادم TTS خاص بك",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioTextSecondary
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (showAdvancedEngines) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = StudioTextSecondary
                            )
                        }
                    }

                    AnimatedVisibility(visible = showAdvancedEngines) {
                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = elKeyInput,
                                onValueChange = { elKeyInput = it },
                                label = { Text("مفتاح ElevenLabs API (اختياري)") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onSaveElevenLabs(elKeyInput) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioBg),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("حفظ وجلب أصوات ElevenLabs")
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            OutlinedTextField(
                                value = serverUrlInput,
                                onValueChange = { serverUrlInput = it },
                                label = { Text("رابط خادم خاص (https://...)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = serverKeyInput,
                                onValueChange = { serverKeyInput = it },
                                label = { Text("رمز Bearer (اختياري)") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(
                                onClick = { onSaveCustomServer(serverUrlInput, serverKeyInput) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("حفظ الخادم الخاص")
                            }
                        }
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { speaker ->
            SpeakerCard(
                speaker = speaker,
                isSelected = speaker.id == activeSpeakerId,
                isPreviewing = previewingSpeakerId == speaker.id,
                onSelect = { onSelectSpeaker(speaker) },
                onPreview = { onPreviewSpeaker(speaker) }
            )
        }
    }
}

@Composable
private fun SpeakerCard(
    speaker: VoiceSpeaker,
    isSelected: Boolean,
    isPreviewing: Boolean,
    onSelect: () -> Unit,
    onPreview: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = StudioSurfaceCard),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) StudioEmerald else StudioBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = speaker.dialect.flag, style = MaterialTheme.typography.titleLarge)
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = speaker.displayNameAr,
                            style = MaterialTheme.typography.titleSmall,
                            color = StudioTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (speaker.isNativeCategory) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "صوت أصلي مستقل",
                                tint = StudioEmeraldBright,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = "${speaker.engine.labelAr} • ${speaker.category.shortAr} • ${speaker.backendVoiceId}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFont),
                        color = StudioTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = speaker.noteAr,
                style = MaterialTheme.typography.bodySmall,
                color = if (speaker.isNativeCategory) StudioTextSecondary else StudioAmber
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPreview,
                    enabled = !isPreviewing,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isPreviewing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = StudioTeal)
                    } else {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("جرّب")
                }

                Button(
                    onClick = onSelect,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) StudioEmeraldSoft else StudioEmerald,
                        contentColor = if (isSelected) StudioEmeraldBright else StudioBg
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isSelected) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مختار")
                    } else {
                        Text("اختيار الصوت")
                    }
                }
            }
        }
    }
}
