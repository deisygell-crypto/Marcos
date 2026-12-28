package com.example.arabvoice.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Face3
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Man
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Woman
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.arabvoice.data.AiRewriteState
import com.example.arabvoice.data.AppSettings
import com.example.arabvoice.data.ArabDialect
import com.example.arabvoice.data.AudioStorageAndShare
import com.example.arabvoice.data.GenerationStage
import com.example.arabvoice.data.ToneStyle
import com.example.arabvoice.data.VoiceCategory
import com.example.arabvoice.data.VoiceClipRecord
import com.example.arabvoice.data.VoiceSpeaker
import com.example.arabvoice.ui.PlaybackState
import com.example.ui.theme.MonoFont
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioAmberSoft
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioDanger
import com.example.ui.theme.StudioDangerSoft
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioEmeraldBright
import com.example.ui.theme.StudioEmeraldSoft
import com.example.ui.theme.StudioSurfaceCard
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTeal
import com.example.ui.theme.StudioTealSoft
import com.example.ui.theme.StudioTelegram
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@Composable
fun StudioScreen(
    settings: AppSettings,
    activeSpeaker: VoiceSpeaker,
    availableSpeakers: List<VoiceSpeaker>,
    textInput: String,
    lastOriginalText: String?,
    aiState: AiRewriteState,
    generationStage: GenerationStage,
    generationError: String?,
    latestClip: VoiceClipRecord?,
    playback: PlaybackState,
    onSelectDialect: (ArabDialect) -> Unit,
    onSelectCategory: (VoiceCategory) -> Unit,
    onSelectSpeaker: (VoiceSpeaker) -> Unit,
    onSelectTone: (ToneStyle) -> Unit,
    onToggleStudioEngine: (Boolean) -> Unit,
    onToggleAutoRewrite: (Boolean) -> Unit,
    onTextChange: (String) -> Unit,
    onFillMsaSample: () -> Unit,
    onFillSample: () -> Unit,
    onClearText: () -> Unit,
    onRevertOriginal: () -> Unit,
    onRewriteAi: () -> Unit,
    onApplyAi: () -> Unit,
    onDismissAi: () -> Unit,
    onGenerateMp3: (skipAutoRewrite: Boolean) -> Unit,
    onDismissGenerationError: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPitchChange: (Int) -> Unit,
    onTogglePlay: (VoiceClipRecord) -> Unit,
    onSeek: (Int) -> Unit,
    onSendTelegram: (VoiceClipRecord) -> Unit,
    onSaveMp3: (VoiceClipRecord) -> Unit,
    onPickFolder: () -> Unit,
    onOpenVoicesTab: () -> Unit
) {
    var showTuning by rememberSaveable { mutableStateOf(false) }
    val isBusy = generationStage != GenerationStage.IDLE
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ActiveStudioBanner(
            dialect = settings.selectedDialect,
            tone = settings.selectedTone,
            speaker = activeSpeaker,
            folderLabel = settings.outputFolderLabel,
            onPickFolder = onPickFolder,
            onOpenVoicesTab = onOpenVoicesTab
        )

        // 1. Dialect & Country Selector
        SectionCard(title = "١. اختر اللهجة والدولة") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ArabDialect.entries.forEach { dialect ->
                    val selected = dialect == settings.selectedDialect
                    Surface(
                        onClick = { onSelectDialect(dialect) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) StudioEmeraldSoft else StudioSurfaceElevated,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) StudioEmerald else StudioBorder
                        ),
                        modifier = Modifier.testTag("dialect_${dialect.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = dialect.flag, fontSize = 18.sp)
                            Text(
                                text = dialect.nameAr,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) StudioEmeraldBright else StudioTextPrimary
                            )
                        }
                    }
                }
            }
        }

        // 2. Engine Quality + Voice Category Selector (بنت / رجل / طفل / طفلة)
        SectionCard(title = "٢. محرك الصوت ونوع المتحدث") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { onToggleStudioEngine(true) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (settings.preferStudioAiVoice) StudioEmeraldSoft else StudioSurfaceElevated,
                    border = BorderStroke(
                        if (settings.preferStudioAiVoice) 1.5.dp else 1.dp,
                        if (settings.preferStudioAiVoice) StudioEmerald else StudioBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("engine_gemini_studio")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "ستوديو بشري HD",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (settings.preferStudioAiVoice) StudioEmeraldBright else StudioTextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "الأكثر واقعية (WAV)",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextSecondary,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    onClick = { onToggleStudioEngine(false) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (!settings.preferStudioAiVoice) StudioTealSoft else StudioSurfaceElevated,
                    border = BorderStroke(
                        if (!settings.preferStudioAiVoice) 1.5.dp else 1.dp,
                        if (!settings.preferStudioAiVoice) StudioTeal else StudioBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("engine_nutq_mp3")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "MP3 مباشر",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!settings.preferStudioAiVoice) StudioTeal else StudioTextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "سريع وخفيف (نطق)",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoiceCategory.entries.forEach { category ->
                    val selected = category == settings.selectedCategory
                    Surface(
                        onClick = { onSelectCategory(category) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) StudioTealSoft else StudioSurfaceElevated,
                        border = BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) StudioTeal else StudioBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("category_${category.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon(category),
                                contentDescription = category.labelAr,
                                tint = if (selected) StudioTeal else StudioTextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = category.shortAr,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) StudioTeal else StudioTextPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (availableSpeakers.size > 1) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableSpeakers.forEach { sp ->
                        val selected = sp.id == activeSpeaker.id
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectSpeaker(sp) },
                            label = { Text(sp.displayNameAr, maxLines = 1) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioEmeraldSoft,
                                selectedLabelColor = StudioEmeraldBright,
                                selectedLeadingIconColor = StudioEmeraldBright
                            )
                        )
                    }
                }
            }

            if (!activeSpeaker.isNativeCategory) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StudioAmberSoft,
                    border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "معلومة الصوت",
                            tint = StudioAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = activeSpeaker.noteAr,
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. Dedicated Style Selector (عادي / ودود / حماسي / هادئ / رسمي)
        SectionCard(title = "٣. اختر الأسلوب") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToneStyle.entries.forEach { style ->
                    val selected = style == settings.selectedTone
                    Surface(
                        onClick = { onSelectTone(style) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) StudioAmberSoft else StudioSurfaceElevated,
                        border = BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) StudioAmber else StudioBorder
                        ),
                        modifier = Modifier.testTag("style_${style.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = styleIcon(style),
                                contentDescription = style.labelAr,
                                tint = if (selected) StudioAmber else StudioTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = style.labelAr,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) StudioAmber else StudioTextPrimary
                            )
                        }
                    }
                }
            }
            Text(
                text = "الأسلوب المختار (${settings.selectedTone.labelAr}): ${settings.selectedTone.descAr}",
                style = MaterialTheme.typography.bodySmall,
                color = StudioTextSecondary
            )
        }

        // 4. Text Input + Automatic Dialect & Style Conversion
        SectionCard(title = "٤. النص (اكتب بالفصحى أو أي لهجة)") {
            OutlinedTextField(
                value = textInput,
                onValueChange = onTextChange,
                placeholder = {
                    Text(
                        text = "اكتب بأي أسلوب أو بالفصحى... وسيقوم التطبيق بترتيبه للهجة ${settings.selectedDialect.nameAr} تلقائياً",
                        color = StudioTextMuted
                    )
                },
                minLines = 3,
                maxLines = 7,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StudioEmerald,
                    unfocusedBorderColor = StudioBorder,
                    focusedContainerColor = StudioBg.copy(alpha = 0.55f),
                    unfocusedContainerColor = StudioBg.copy(alpha = 0.4f),
                    focusedTextColor = StudioTextPrimary,
                    unfocusedTextColor = StudioTextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_text_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    TextButton(onClick = onFillMsaSample) {
                        Text("مثال فصحى", color = StudioAmber)
                    }
                    TextButton(onClick = onFillSample) {
                        Text("مثال ${settings.selectedDialect.nameAr}", color = StudioTeal)
                    }
                    if (lastOriginalText != null) {
                        TextButton(onClick = onRevertOriginal) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(15.dp), tint = StudioEmeraldBright)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("الأصلي", color = StudioEmeraldBright)
                        }
                    }
                    if (textInput.isNotBlank()) {
                        TextButton(onClick = onClearText) {
                            Text("مسح", color = StudioTextMuted)
                        }
                    }
                }
                Text(
                    text = "${textInput.length}/1500",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextMuted
                )
            }

            // Auto-rewrite toggle before generation
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StudioBg.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, if (settings.autoDialectRewrite) StudioEmerald.copy(alpha = 0.4f) else StudioBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ترتيب تلقائي للهجة ${settings.selectedDialect.nameAr} (${settings.selectedTone.labelAr})",
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioTextPrimary
                        )
                        Text(
                            text = "يحوّل الفصحى أو أي لهجة تلقائياً قبل توليد MP3",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextSecondary
                        )
                    }
                    Switch(
                        checked = settings.autoDialectRewrite,
                        onCheckedChange = onToggleAutoRewrite,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StudioBg,
                            checkedTrackColor = StudioEmerald
                        ),
                        modifier = Modifier.testTag("auto_rewrite_switch")
                    )
                }
            }

            // Manual preview rewrite button
            FilledTonalButton(
                onClick = onRewriteAi,
                enabled = !isBusy && aiState !is AiRewriteState.Loading && aiState !is AiRewriteState.Streaming,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = StudioAmberSoft,
                    contentColor = StudioAmber
                ),
                border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_rewrite_button")
            ) {
                if (aiState is AiRewriteState.Loading || aiState is AiRewriteState.Streaming) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = StudioAmber
                    )
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (aiState is AiRewriteState.Loading || aiState is AiRewriteState.Streaming) {
                        "جاري ترتيب الكلام باللهجة والأسلوب..."
                    } else {
                        "معاينة النص المرتّب باللهجة الآن (AI)"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }

            AnimatedVisibility(visible = aiState !is AiRewriteState.Idle && generationStage != GenerationStage.REWRITING_DIALECT) {
                AiRewritePreviewBox(
                    aiState = aiState,
                    dialectName = settings.selectedDialect.nameAr,
                    styleName = settings.selectedTone.labelAr,
                    onCopy = { clipboard.setText(AnnotatedString(it)) },
                    onApply = onApplyAi,
                    onDismiss = onDismissAi
                )
            }

            // Fine-tuning sliders (shown for MP3 engines; Gemini Studio handles natural breath & pitch automatically)
            if (activeSpeaker.engine != com.example.arabvoice.data.VoiceEngine.GEMINI_STUDIO) {
                TextButton(
                    onClick = { showTuning = !showTuning },
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp), tint = StudioTextSecondary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ضبط السرعة والنبرة (${String.format("%.2fx", settings.speed)} • ${if (settings.pitch >= 0) "+${settings.pitch}" else settings.pitch}%)",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                    Icon(
                        imageVector = if (showTuning) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = StudioTextSecondary
                    )
                }

                AnimatedVisibility(visible = showTuning) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "سرعة الكلام: ${String.format("%.2fx", settings.speed)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextPrimary
                        )
                        Slider(
                            value = settings.speed,
                            onValueChange = onSpeedChange,
                            valueRange = 0.80f..1.25f,
                            colors = SliderDefaults.colors(thumbColor = StudioEmerald, activeTrackColor = StudioEmerald)
                        )
                        Text(
                            text = "طبقة النبرة: ${if (settings.pitch >= 0) "+${settings.pitch}" else settings.pitch}% (0% هو الأكثر طبيعية)",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextPrimary
                        )
                        Slider(
                            value = settings.pitch.toFloat(),
                            onValueChange = { onPitchChange(it.toInt()) },
                            valueRange = -20f..20f,
                            colors = SliderDefaults.colors(thumbColor = StudioTeal, activeTrackColor = StudioTeal)
                        )
                    }
                }
            }
        }

        // Transparent generation error banner with retry & direct fallback
        AnimatedVisibility(visible = !generationError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StudioDangerSoft,
                border = BorderStroke(1.dp, StudioDanger.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = generationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissGenerationError) {
                            Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = StudioTextSecondary)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onGenerateMp3(false) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("إعادة المحاولة")
                        }
                        Button(
                            onClick = { onGenerateMp3(true) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = StudioBg),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("توليد بالنص كما هو")
                        }
                    }
                }
            }
        }

        // Primary Generate MP3 CTA showing live stage
        Button(
            onClick = { onGenerateMp3(false) },
            enabled = !isBusy,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = StudioEmerald,
                contentColor = StudioBg
            ),
            contentPadding = PaddingValues(vertical = 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("generate_mp3_button")
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = StudioBg
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = when (generationStage) {
                        GenerationStage.REWRITING_DIALECT -> "١/٢ جاري ترتيب الكلام بلهجة ${settings.selectedDialect.nameAr}..."
                        GenerationStage.SYNTHESIZING_MP3 -> if (settings.preferStudioAiVoice) "٢/٢ جاري تسجيل صوت ستوديو بشري..." else "٢/٢ جاري توليد الصوت MP3..."
                        GenerationStage.IDLE -> ""
                    },
                    style = MaterialTheme.typography.titleSmall
                )
            } else {
                Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (settings.preferStudioAiVoice) {
                        "توليد صوت ستوديو بشري (${settings.selectedDialect.nameAr})"
                    } else if (settings.autoDialectRewrite) {
                        "حوّل للهجة ${settings.selectedDialect.nameAr} وولّد MP3"
                    } else {
                        "توليد الصوت MP3 مباشرة"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        if (latestClip != null) {
            GeneratedClipResultCard(
                clip = latestClip,
                playback = playback,
                folderLabel = settings.outputFolderLabel,
                onTogglePlay = { onTogglePlay(latestClip) },
                onSeek = onSeek,
                onSendTelegram = { onSendTelegram(latestClip) },
                onSaveMp3 = { onSaveMp3(latestClip) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ActiveStudioBanner(
    dialect: ArabDialect,
    tone: ToneStyle,
    speaker: VoiceSpeaker,
    folderLabel: String,
    onPickFolder: () -> Unit,
    onOpenVoicesTab: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, StudioEmerald.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF10332C), Color(0xFF111E39), Color(0xFF182442))
                    )
                )
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_arab_voice_fg),
                        contentDescription = "شعار مغير صوت",
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(StudioBg)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${dialect.flag} ${speaker.displayNameAr}",
                            style = MaterialTheme.typography.titleMedium,
                            color = StudioTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${tone.labelAr} • ${speaker.engine.labelAr} • ${speaker.backendVoiceId}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFont),
                            color = StudioEmeraldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onOpenVoicesTab,
                        modifier = Modifier.testTag("open_voices_quick")
                    ) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = "تبديل الصوت", tint = StudioTeal)
                    }
                }

                Surface(
                    onClick = onPickFolder,
                    shape = RoundedCornerShape(12.dp),
                    color = StudioBg.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_pick_folder_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = "مجلد حفظ MP3", tint = StudioAmber, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (folderLabel.isNotBlank()) "مجلد الحفظ: $folderLabel" else "اختر مجلد حفظ ملفات MP3",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (folderLabel.isNotBlank()) "تغيير" else "اختيار",
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioAmber
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiRewritePreviewBox(
    aiState: AiRewriteState,
    dialectName: String,
    styleName: String,
    onCopy: (String) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit
) {
    val isError = aiState is AiRewriteState.Error
    val borderColor = if (isError) StudioDanger.copy(alpha = 0.5f) else StudioAmber.copy(alpha = 0.45f)
    val bgColor = if (isError) StudioDangerSoft else StudioBg.copy(alpha = 0.72f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (aiState) {
                        is AiRewriteState.Loading -> "جاري تحضير الصياغة..."
                        is AiRewriteState.Streaming -> "صياغة فورية • $dialectName ($styleName)"
                        is AiRewriteState.Success -> "جاهز بلهجة ${aiState.dialectName} • أسلوب ${aiState.styleName}"
                        is AiRewriteState.Error -> "تعذّرت الصياغة بالذكاء الاصطناعي"
                        AiRewriteState.Idle -> ""
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isError) StudioDanger else StudioAmber
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = StudioTextSecondary)
                }
            }

            when (aiState) {
                is AiRewriteState.Streaming -> Text(aiState.text, style = MaterialTheme.typography.bodyLarge, color = StudioTextPrimary)
                is AiRewriteState.Success -> {
                    Text(aiState.text, style = MaterialTheme.typography.bodyLarge, color = StudioTextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onCopy(aiState.text) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("نسخ")
                        }
                        Button(
                            onClick = onApply,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = StudioBg),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("apply_ai_rewrite_button")
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("اعتماد هذا النص")
                        }
                    }
                }
                is AiRewriteState.Error -> Text(aiState.message, style = MaterialTheme.typography.bodyMedium, color = StudioTextPrimary)
                else -> Unit
            }
        }
    }
}

@Composable
private fun GeneratedClipResultCard(
    clip: VoiceClipRecord,
    playback: PlaybackState,
    folderLabel: String,
    onTogglePlay: () -> Unit,
    onSeek: (Int) -> Unit,
    onSendTelegram: () -> Unit,
    onSaveMp3: () -> Unit
) {
    val isThisClip = playback.activeClipId == clip.id
    val isPlaying = isThisClip && playback.isPlaying
    val duration = (if (isThisClip) playback.durationMs else clip.durationMs).coerceAtLeast(1)
    val pos = if (isThisClip) playback.positionMs.coerceIn(0, duration) else 0
    val dialect = ArabDialect.fromId(clip.dialectId)
    val style = ToneStyle.fromId(clip.toneId)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = StudioSurfaceCard),
        border = BorderStroke(1.2.dp, StudioEmerald.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = onTogglePlay,
                    shape = CircleShape,
                    color = StudioEmerald,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("latest_clip_play_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                            tint = StudioBg,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${dialect.flag} ${clip.speakerName} • ${style.labelAr}",
                        style = MaterialTheme.typography.titleSmall,
                        color = StudioTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val fmt = AudioStorageAndShare.extensionForMime(clip.mimeType, clip.filePath).uppercase()
                    Text(
                        text = "$fmt • ${AudioStorageAndShare.formatSize(clip.sizeBytes)} • ${AudioStorageAndShare.formatDuration(duration)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioEmeraldBright
                    )
                }
            }

            if (clip.originalText.isNotBlank() && clip.originalText != clip.text) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StudioBg.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "النص المنطوق بلهجة ${dialect.nameAr} (${style.labelAr}):",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioAmber
                        )
                        Text(
                            text = clip.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextPrimary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Slider(
                value = pos.toFloat(),
                onValueChange = { onSeek(it.toInt()) },
                valueRange = 0f..duration.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = StudioEmeraldBright,
                    activeTrackColor = StudioEmerald,
                    inactiveTrackColor = StudioBorder
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(AudioStorageAndShare.formatDuration(pos), style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                Text(AudioStorageAndShare.formatDuration(duration), style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSendTelegram,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioTelegram,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("send_telegram_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إرسال لتليجرام", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onSaveMp3,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, StudioEmerald),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = StudioEmeraldSoft,
                        contentColor = StudioEmeraldBright
                    ),
                    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_mp3_folder_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    val saveFmt = AudioStorageAndShare.extensionForMime(clip.mimeType, clip.filePath).uppercase()
                    Text(
                        text = if (folderLabel.isNotBlank()) "حفظ $saveFmt" else "حفظ في مجلد",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = StudioSurfaceCard),
        border = BorderStroke(1.dp, StudioBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = StudioTextPrimary,
                fontWeight = FontWeight.Bold
            )
            content()
        }
    }
}

private fun categoryIcon(category: VoiceCategory): ImageVector = when (category) {
    VoiceCategory.WOMAN -> Icons.Filled.Woman
    VoiceCategory.MAN -> Icons.Filled.Man
    VoiceCategory.BOY -> Icons.Filled.Face
    VoiceCategory.GIRL -> Icons.Filled.Face3
}

private fun styleIcon(style: ToneStyle): ImageVector = when (style) {
    ToneStyle.NORMAL -> Icons.Filled.RecordVoiceOver
    ToneStyle.FRIENDLY -> Icons.Filled.SentimentSatisfiedAlt
    ToneStyle.EXCITED -> Icons.Filled.Bolt
    ToneStyle.CALM -> Icons.Filled.Spa
    ToneStyle.FORMAL -> Icons.Filled.BusinessCenter
}
