package com.example.moodvoice.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moodvoice.model.ArabDialect
import com.example.moodvoice.model.ArabicVoiceCatalog
import com.example.moodvoice.model.VoiceEngineSource
import com.example.moodvoice.model.VoicePersona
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
fun VoicesCatalogScreen(
    elevenVoices: List<VoicePersona>,
    customServerVoices: List<VoicePersona>,
    syncedNutqVoices: List<VoicePersona>,
    isSyncingNutq: Boolean,
    elevenKeyInput: String,
    isFetchingEleven: Boolean,
    elevenConnected: Boolean,
    selectedDialect: ArabDialect?,
    searchQuery: String,
    defaultVoiceId: String,
    previewingVoiceId: String?,
    loadingVoiceId: String?,
    lastPreviewEngine: String,
    nutqQuotaText: String,
    onSyncNutqVoices: () -> Unit,
    onElevenKeyChange: (String) -> Unit,
    onConnectEleven: () -> Unit,
    onDisconnectEleven: () -> Unit,
    onSelectDialect: (ArabDialect?) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectDefault: (VoicePersona) -> Unit,
    onPreviewVoice: (VoicePersona) -> Unit
) {
    val nutqList = remember(syncedNutqVoices) {
        syncedNutqVoices.ifEmpty { ArabicVoiceCatalog.realEdgeVoices }
    }
    val allCombined = remember(customServerVoices, elevenVoices, nutqList) {
        customServerVoices + elevenVoices + nutqList
    }

    val filteredVoices = remember(allCombined, selectedDialect, searchQuery) {
        val q = searchQuery.trim()
        allCombined.filter { v ->
            val dialectOk = selectedDialect == null || v.dialect == selectedDialect
            val searchOk = q.isEmpty() ||
                v.nameAr.contains(q, ignoreCase = true) ||
                v.subtitleAr.contains(q, ignoreCase = true) ||
                v.engineVoiceId.contains(q, ignoreCase = true) ||
                v.dialect?.labelAr?.contains(q, ignoreCase = true) == true
            dialectOk && searchOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("ابحث بالاسم أو اللهجة أو معرّف الصوت الحقيقي...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = VoiceRose) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = VoiceRose,
                unfocusedBorderColor = VoiceBorder,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = VoiceRose
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("voices_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedDialect == null,
                onClick = { onSelectDialect(null) },
                label = { Text("الكل (${allCombined.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = VoiceRoseSoft,
                    selectedLabelColor = VoiceRose
                ),
                modifier = Modifier.testTag("dialect_chip_all")
            )
            ArabDialect.entries.forEach { d ->
                FilterChip(
                    selected = selectedDialect == d,
                    onClick = { onSelectDialect(d) },
                    label = { Text("${d.flag} ${d.labelAr}") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VoiceRoseSoft,
                        selectedLabelColor = VoiceRose
                    ),
                    modifier = Modifier.testTag("dialect_chip_${d.code}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Honest transparent banner + live Nutq sync
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VoiceCyanSoft,
                    border = BorderStroke(0.8.dp, VoiceCyan.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = VoiceCyan, modifier = Modifier.size(18.dp))
                            Text(
                                text = "${nutqList.size} صوت عربي عصبي أصلي ومختلف فعلياً عبر خادم Nutq المجاني (بدون مفتاح وبدون خطأ Edge 403)." +
                                    (if (nutqQuotaText.isNotBlank()) "\n$nutqQuotaText" else "") +
                                    "\nلإضافة أصواتك أو حزمك المحلية اذهب لتبويب «الحزم»، أو اربط مفتاح ElevenLabs بالأسفل.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                        OutlinedButton(
                            onClick = onSyncNutqVoices,
                            enabled = !isSyncingNutq,
                            border = BorderStroke(1.dp, VoiceCyan.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sync_nutq_voices_button")
                        ) {
                            if (isSyncingNutq) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = VoiceCyan)
                                Spacer(Modifier.width(6.dp))
                                Text("جاري التحديث من Nutq...", color = VoiceCyan, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, tint = VoiceCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تحديث القائمة من Nutq", color = VoiceCyan, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (lastPreviewEngine.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = VoiceSurface,
                        border = BorderStroke(0.8.dp, VoiceEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "Last real engine: $lastPreviewEngine",
                                fontFamily = VoiceMonoFamily,
                                fontSize = 11.sp,
                                color = VoiceEmerald,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Optional real ElevenLabs integration card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VoiceSurface,
                    border = BorderStroke(1.dp, VoiceGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = VoiceGold)
                            Text("حزمة ElevenLabs الحقيقية (اختياري)", style = MaterialTheme.typography.titleSmall, color = VoiceGold)
                        }
                        if (!elevenConnected) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = elevenKeyInput,
                                    onValueChange = onElevenKeyChange,
                                    placeholder = { Text("xi-api-key (sk_...)", fontFamily = VoiceMonoFamily, fontSize = 12.sp) },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null, tint = VoiceGold) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = VoiceGold,
                                        unfocusedBorderColor = VoiceBorder,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("eleven_api_input")
                                )
                            }
                            Button(
                                onClick = onConnectEleven,
                                enabled = !isFetchingEleven,
                                colors = ButtonDefaults.buttonColors(containerColor = VoiceGold, contentColor = VoiceStudioBg),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("eleven_connect_button")
                            ) {
                                if (isFetchingEleven) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = VoiceStudioBg)
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text("جلب الأصوات الحقيقية من ElevenLabs", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "متصل • ${elevenVoices.size} صوت حقيقي محمّل",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VoiceEmerald
                                )
                                OutlinedButton(
                                    onClick = onDisconnectEleven,
                                    border = BorderStroke(1.dp, VoiceDanger.copy(alpha = 0.6f))
                                ) {
                                    Text("فصل", color = VoiceDanger)
                                }
                            }
                        }
                    }
                }
            }

            items(filteredVoices, key = { it.id }) { voice ->
                val isSelected = voice.id == defaultVoiceId
                val isPlaying = voice.id == previewingVoiceId
                val isLoading = voice.id == loadingVoiceId
                val isEleven = voice.engineSource == VoiceEngineSource.ELEVENLABS

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) VoiceRoseSoft else VoiceSurface,
                    border = BorderStroke(1.dp, if (isSelected) VoiceRose else if (isEleven) VoiceGold.copy(alpha = 0.45f) else VoiceBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectDefault(voice) }
                        .testTag("voice_card_${voice.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(voice.dialect?.flag ?: "✨", fontSize = 26.sp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(voice.nameAr, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                if (isSelected) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = "الصوت المحدد", tint = VoiceEmerald, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(
                                text = voice.subtitleAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isEleven) VoiceGold else VoiceTextSecondary
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = voice.engineVoiceId,
                                    fontFamily = VoiceMonoFamily,
                                    fontSize = 10.5.sp,
                                    color = VoiceCyan.copy(alpha = 0.85f)
                                )
                            }
                        }

                        IconButton(
                            onClick = { onPreviewVoice(voice) },
                            modifier = Modifier.testTag("preview_voice_${voice.id}")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isPlaying) VoiceRose else VoiceCyan.copy(alpha = 0.2f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    when {
                                        isLoading -> CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = VoiceCyan
                                        )
                                        isPlaying -> Icon(Icons.Filled.Stop, contentDescription = "إيقاف", tint = VoiceStudioBg, modifier = Modifier.size(20.dp))
                                        else -> Icon(Icons.Filled.PlayArrow, contentDescription = "معاينة ${voice.nameAr}", tint = VoiceCyan, modifier = Modifier.size(20.dp))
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
