package com.example.moodvoice.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moodvoice.model.ArabDialect
import com.example.moodvoice.model.ArabicVoiceCatalog
import com.example.moodvoice.model.VoicePersona
import com.example.ui.theme.VoiceBorder
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoiceEmerald
import com.example.ui.theme.VoiceGold
import com.example.ui.theme.VoiceRose
import com.example.ui.theme.VoiceRoseSoft
import com.example.ui.theme.VoiceStudioBg
import com.example.ui.theme.VoiceSurface
import com.example.ui.theme.VoiceTextSecondary

@Composable
fun StudioTestScreen(
    activeVoice: VoicePersona,
    elevenVoices: List<VoicePersona>,
    customServerVoices: List<VoicePersona>,
    syncedNutqVoices: List<VoicePersona>,
    studioText: String,
    isGenerating: Boolean,
    hasGeneratedFile: Boolean,
    lastEngineLabel: String,
    isPlaying: Boolean,
    speedPercent: Int,
    pitchHz: Int,
    onSpeedChange: (Int) -> Unit,
    onPitchChange: (Int) -> Unit,
    onTextChange: (String) -> Unit,
    onSelectVoice: (VoicePersona) -> Unit,
    onGenerateClick: () -> Unit,
    onTogglePlay: () -> Unit,
    onShareAudio: () -> Unit
) {
    val quickSamples = listOf(
        "هلا والله نورتنا اليوم!",
        "ازيك عامل إيه؟ وحشتني جداً!",
        "سلام عليكم، كيفكم؟ إن شاء الله بخير.",
        "شلونك عيني، كل الهلا بيك!"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = VoiceRose)
                Text("استوديو تجربة ومشاركة البصمة", style = MaterialTheme.typography.titleLarge)
            }
        }

        // Real distinct Arabic regional voices switcher
        item {
            val allVoices = customServerVoices + elevenVoices + syncedNutqVoices.ifEmpty { ArabicVoiceCatalog.realEdgeVoices }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("1) اختر الصوت العربي الحقيقي (${allVoices.size} صوت مستقل):", style = MaterialTheme.typography.titleSmall, color = VoiceGold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allVoices.forEach { v ->
                        FilterChip(
                            selected = v.id == activeVoice.id,
                            onClick = { onSelectVoice(v) },
                            label = { Text("${v.dialect?.flag ?: "✨"} ${v.dialect?.labelAr ?: v.engineSource.labelAr} • ${v.nameAr}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VoiceRoseSoft,
                                selectedLabelColor = VoiceRose
                            ),
                            modifier = Modifier.testTag("studio_voice_${v.id}")
                        )
                    }
                }
                Text(
                    text = "المعرّف الحقيقي: ${activeVoice.engineVoiceId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = VoiceCyan
                )
            }
        }

        // Real speed & pitch fine tuning sent directly to Nutq Neural API
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = VoiceSurface,
                border = BorderStroke(1.dp, VoiceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("السرعة", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        Text(if (speedPercent >= 0) "+${speedPercent}%" else "${speedPercent}%", style = MaterialTheme.typography.labelLarge, color = VoiceCyan)
                    }
                    Slider(
                        value = speedPercent.toFloat(),
                        onValueChange = { onSpeedChange(it.toInt()) },
                        valueRange = -35f..35f,
                        colors = SliderDefaults.colors(thumbColor = VoiceCyan, activeTrackColor = VoiceCyan),
                        modifier = Modifier.testTag("studio_speed_slider")
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("النبرة (Pitch)", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        Text(if (pitchHz >= 0) "+${pitchHz} Hz" else "${pitchHz} Hz", style = MaterialTheme.typography.labelLarge, color = VoiceRose)
                    }
                    Slider(
                        value = pitchHz.toFloat(),
                        onValueChange = { onPitchChange(it.toInt()) },
                        valueRange = -25f..25f,
                        colors = SliderDefaults.colors(thumbColor = VoiceRose, activeTrackColor = VoiceRose),
                        modifier = Modifier.testTag("studio_pitch_slider")
                    )
                }
            }
        }

        // Text input
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = VoiceSurface,
                border = BorderStroke(1.dp, VoiceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("3) اكتب النص العربي:", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    OutlinedTextField(
                        value = studioText,
                        onValueChange = onTextChange,
                        minLines = 4,
                        maxLines = 7,
                        placeholder = { Text("اكتب هنا ما تريد تحويله إلى بصمة صوتية...") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VoiceRose,
                            unfocusedBorderColor = VoiceBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = VoiceRose
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_text_input")
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickSamples.forEach { sample ->
                            SuggestionChip(
                                onClick = { onTextChange(sample) },
                                label = { Text(sample, maxLines = 1) }
                            )
                        }
                    }

                    Button(
                        onClick = onGenerateClick,
                        enabled = !isGenerating,
                        colors = ButtonDefaults.buttonColors(containerColor = VoiceRose, contentColor = VoiceStudioBg),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("studio_generate_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = VoiceStudioBg)
                            Spacer(Modifier.width(8.dp))
                            Text("جاري توليد البصمة الصوتية...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("تحويل إلى بصمة صوتية الآن", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Result playback & share card
        if (hasGeneratedFile) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = VoiceSurface,
                    border = BorderStroke(1.dp, VoiceEmerald.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(activeVoice.dialect?.flag ?: "✨", fontSize = 22.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("البصمة جاهزة!", style = MaterialTheme.typography.titleMedium, color = VoiceEmerald)
                                if (lastEngineLabel.isNotBlank()) {
                                    Text(lastEngineLabel, style = MaterialTheme.typography.bodySmall, color = VoiceTextSecondary)
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onTogglePlay,
                                colors = ButtonDefaults.buttonColors(containerColor = VoiceCyan, contentColor = VoiceStudioBg),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("studio_play_button")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (isPlaying) "إيقاف" else "تشغيل", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onShareAudio,
                                border = BorderStroke(1.dp, VoiceEmerald),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("studio_share_button")
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, tint = VoiceEmerald, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("مشاركة", color = VoiceEmerald, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
