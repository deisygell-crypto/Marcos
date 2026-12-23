package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.isFirebaseReady
import com.example.data.settings.AiProvider
import com.example.data.settings.DEFAULT_PERSONA_PRESETS
import com.example.data.settings.ImageEngine
import com.example.data.settings.ModelDepth
import com.example.ui.theme.ThemeMode
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val freeTextModels by viewModel.freeTextModels.collectAsStateWithLifecycle()
    val freeImageModels by viewModel.freeImageModels.collectAsStateWithLifecycle()
    val isRefreshingModels by viewModel.isRefreshingModels.collectAsStateWithLifecycle()
    val clearedMessage = stringResource(R.string.settings_cleared_toast)

    var draftInstruction by remember { mutableStateOf(settings.systemInstruction) }
    var draftModelId by remember(settings.provider) { mutableStateOf(settings.modelIdFor(settings.provider)) }
    var draftApiKey by remember(settings.provider) { mutableStateOf(settings.apiKeyFor(settings.provider)) }
    var draftBaseUrl by remember { mutableStateOf(settings.customBaseUrl) }
    var showApiKey by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    LaunchedEffect(settings.systemInstruction) {
        if (draftInstruction != settings.systemInstruction) {
            draftInstruction = settings.systemInstruction
        }
    }
    LaunchedEffect(settings.provider, settings.openRouterModel, settings.groqModel, settings.pollinationsModel, settings.customModel) {
        val current = settings.modelIdFor(settings.provider)
        if (draftModelId != current) draftModelId = current
    }
    LaunchedEffect(settings.provider, settings.openRouterKey, settings.groqKey, settings.customApiKey) {
        val currentKey = settings.apiKeyFor(settings.provider)
        if (draftApiKey != currentKey) draftApiKey = currentKey
    }
    LaunchedEffect(settings.customBaseUrl) {
        if (draftBaseUrl != settings.customBaseUrl) draftBaseUrl = settings.customBaseUrl
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "اختر أي نموذج مفتوح المصدر أو Gemini مباشر",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 840.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // AI Provider & Open-Source Models Card
            SettingsSectionCard(
                icon = Icons.Outlined.Hub,
                title = "مزوّد الذكاء والنماذج مفتوحة المصدر"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AiProvider.entries.forEach { provider ->
                        val available = provider != AiProvider.GEMINI_FIREBASE || isFirebaseReady
                        FilterChip(
                            selected = settings.provider == provider,
                            enabled = available,
                            onClick = { viewModel.selectProvider(provider) },
                            label = {
                                Text(
                                    if (!available) "${provider.shortBadge} (غير مُعدّ)"
                                    else provider.shortBadge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("provider_chip_${provider.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${settings.provider.labelAr} — ${settings.provider.keyHintAr}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )

                // Preset open-source models
                if (settings.provider != AiProvider.GEMINI_FIREBASE) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (settings.provider == AiProvider.POLLINATIONS) {
                                "النماذج المجانية المتاحة الآن:"
                            } else {
                                "نماذج جاهزة للاختيار:"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (settings.provider == AiProvider.POLLINATIONS) {
                            IconButton(
                                onClick = { viewModel.refreshAllFreeModels(forceRefresh = true) },
                                enabled = !isRefreshingModels,
                                modifier = Modifier.testTag("settings_refresh_models_button")
                            ) {
                                if (isRefreshingModels) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = stringResource(R.string.image_refresh_models),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val presetList = if (settings.provider == AiProvider.POLLINATIONS) {
                        freeTextModels
                    } else {
                        settings.provider.presetModels
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presetList.forEach { modelId ->
                            FilterChip(
                                selected = draftModelId == modelId,
                                onClick = {
                                    draftModelId = modelId
                                    viewModel.updateModelId(settings.provider, modelId)
                                },
                                label = { Text(modelId.substringAfterLast('/')) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draftModelId,
                        onValueChange = {
                            draftModelId = it
                            viewModel.updateModelId(settings.provider, it)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_model_id_input"),
                        singleLine = true,
                        label = { Text("معرّف النموذج (Model ID)") },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )
                }

                // Custom Base URL (Ollama / LM Studio / vLLM)
                if (settings.provider == AiProvider.CUSTOM) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draftBaseUrl,
                        onValueChange = {
                            draftBaseUrl = it
                            viewModel.updateCustomBaseUrl(it)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_base_url_input"),
                        singleLine = true,
                        label = { Text("عنوان الخادم (Base URL)") },
                        placeholder = { Text("http://10.0.2.2:11434/v1") },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )
                }

                // Optional / Required API Key input (stored locally on device)
                if (settings.provider == AiProvider.OPENROUTER ||
                    settings.provider == AiProvider.GROQ ||
                    settings.provider == AiProvider.CUSTOM
                ) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draftApiKey,
                        onValueChange = {
                            draftApiKey = it
                            viewModel.updateApiKey(settings.provider, it)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_api_key_input"),
                        singleLine = true,
                        label = {
                            Text(
                                if (settings.provider.requiresKey) "مفتاح API (مطلوب لهذا المزوّد)"
                                else "مفتاح API (اختياري)"
                            )
                        },
                        leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showApiKey = !showApiKey }) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Outlined.VisibilityOff
                                    else Icons.Outlined.Visibility,
                                    contentDescription = "إظهار أو إخفاء المفتاح"
                                )
                            }
                        },
                        visualTransformation = if (showApiKey) VisualTransformation.None
                        else PasswordVisualTransformation(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "محرك توليد الصور الافتراضي:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ImageEngine.entries.forEach { engine ->
                        val available = engine == ImageEngine.POLLINATIONS || isFirebaseReady
                        FilterChip(
                            selected = settings.imageEngine == engine,
                            enabled = available,
                            onClick = { viewModel.selectImageEngine(engine) },
                            label = {
                                Text(if (!available) "${engine.labelAr} (غير مُعدّ)" else engine.labelAr)
                            }
                        )
                    }
                }
                if (settings.imageEngine == ImageEngine.POLLINATIONS) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        freeImageModels.forEach { modelId ->
                            FilterChip(
                                selected = settings.pollinationsImageModel == modelId,
                                onClick = { viewModel.updatePollinationsImageModel(modelId) },
                                label = { Text(modelId.substringAfterLast('/')) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                        FilterChip(
                            selected = settings.enhanceImagePrompt,
                            onClick = { viewModel.updateEnhanceImagePrompt(!settings.enhanceImagePrompt) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(stringResource(R.string.image_enhance_label)) }
                        )
                    }
                }
            }

            // Persona / System Prompt Card
            SettingsSectionCard(
                icon = Icons.Outlined.Psychology,
                title = stringResource(R.string.settings_persona_title)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DEFAULT_PERSONA_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = settings.selectedPresetId == preset.id,
                            onClick = { viewModel.selectPreset(preset) },
                            label = { Text(preset.titleAr) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = draftInstruction,
                    onValueChange = {
                        draftInstruction = it
                        viewModel.updateCustomInstruction(it)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_persona_input"),
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    placeholder = { Text(stringResource(R.string.settings_persona_hint)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
            }

            // Model Depth Card
            SettingsSectionCard(
                icon = Icons.Outlined.Speed,
                title = stringResource(R.string.settings_model_title)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ModelDepth.entries.forEachIndexed { index, depth ->
                        SegmentedButton(
                            selected = settings.modelDepth == depth,
                            onClick = { viewModel.updateModelDepth(depth) },
                            shape = SegmentedButtonDefaults.itemShape(index, ModelDepth.entries.size),
                            label = { Text(depth.labelAr) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = settings.modelDepth.descAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Temperature / Creativity Slider Card
            SettingsSectionCard(
                icon = Icons.Outlined.AutoAwesome,
                title = stringResource(R.string.settings_temp_title)
            ) {
                val formattedTemp = ((settings.temperature * 10f).roundToInt() / 10f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            formattedTemp < 0.4f -> "دقيق ومنضبط"
                            formattedTemp < 1.1f -> "متوازن وعملي"
                            else -> "إبداعي ومفتوح"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = formattedTemp.toString(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Slider(
                    value = settings.temperature,
                    onValueChange = viewModel::updateTemperature,
                    valueRange = 0f..2f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            // Theme Mode Card
            SettingsSectionCard(
                icon = Icons.Outlined.Palette,
                title = stringResource(R.string.settings_theme_title)
            ) {
                val themeLabels = mapOf(
                    ThemeMode.DARK to "داكن",
                    ThemeMode.LIGHT to "فاتح",
                    ThemeMode.SYSTEM to "تلقائي"
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { viewModel.updateThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                            label = { Text(themeLabels[mode].orEmpty()) }
                        )
                    }
                }
            }

            // Honest Status Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "حالة الاتصال الحقيقي بالمحركات",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = buildString {
                            append("• Open Free (Pollinations): متاح فوراً للنصوص والكود والصور بدون مفتاح API.\n")
                            append("• OpenRouter / Groq / Ollama: اتصالات حقيقية ببث مباشر SSE (تُحفظ المفاتيح محلياً على جهازك فقط).\n")
                            append(
                                if (isFirebaseReady) "• Firebase Gemini: جاهز ومتصل (gemini-4-hydrogen / gemini-nano-banana-2.1)."
                                else "• Firebase Gemini: غير مُعدّ في هذه النسخة (لا يؤثر على عمل النماذج المفتوحة)."
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Clear Data Button
            OutlinedButton(
                onClick = { showClearDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("settings_clear_history_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.settings_clear_history))
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.settings_clear_confirm_title)) },
            text = { Text(stringResource(R.string.settings_clear_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        viewModel.clearAllLocalData {
                            onShowMessage(clearedMessage)
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.settings_confirm_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.settings_cancel))
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}
