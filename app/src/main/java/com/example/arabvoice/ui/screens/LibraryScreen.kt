package com.example.arabvoice.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.arabvoice.data.AppSettings
import com.example.arabvoice.data.ArabDialect
import com.example.arabvoice.data.AudioStorageAndShare
import com.example.arabvoice.data.ToneStyle
import com.example.arabvoice.data.VoiceCategory
import com.example.arabvoice.data.VoiceClipRecord
import com.example.arabvoice.ui.PlaybackState
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioAmberSoft
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioDanger
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioEmeraldBright
import com.example.ui.theme.StudioEmeraldSoft
import com.example.ui.theme.StudioSurfaceCard
import com.example.ui.theme.StudioTeal
import com.example.ui.theme.StudioTelegram
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@Composable
fun LibraryScreen(
    settings: AppSettings,
    playback: PlaybackState,
    onPickFolder: () -> Unit,
    onTogglePlay: (VoiceClipRecord) -> Unit,
    onReloadInStudio: (VoiceClipRecord) -> Unit,
    onSendTelegram: (VoiceClipRecord) -> Unit,
    onSaveMp3: (VoiceClipRecord) -> Unit,
    onDelete: (VoiceClipRecord) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = StudioSurfaceCard),
                border = BorderStroke(1.2.dp, StudioAmber.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = StudioAmberSoft,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = "مجلد MP3", tint = StudioAmber)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مجلد حفظ ملفات MP3",
                                style = MaterialTheme.typography.titleSmall,
                                color = StudioTextPrimary
                            )
                            Text(
                                text = if (settings.outputFolderLabel.isNotBlank()) {
                                    settings.outputFolderLabel
                                } else {
                                    "لم يتم اختيار مجلد بعد — اختره مرة واحدة فقط"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (settings.outputFolderLabel.isNotBlank()) StudioAmber else StudioTextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = onPickFolder,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioBg),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("library_pick_folder_button")
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (settings.outputFolderLabel.isNotBlank()) "تغيير مجلد الحفظ" else "اختيار مجلد حفظ MP3")
                    }
                }
            }
        }

        if (settings.clips.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = StudioSurfaceCard),
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LibraryMusic,
                            contentDescription = null,
                            tint = StudioTextMuted,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "لا توجد مقاطع صوتية محفوظة بعد",
                            style = MaterialTheme.typography.titleSmall,
                            color = StudioTextPrimary
                        )
                        Text(
                            text = "اذهب إلى الاستوديو، اختر اللهجة والأسلوب وولّد أول مقطع MP3.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextSecondary
                        )
                    }
                }
            }
        } else {
            items(settings.clips, key = { it.id }) { clip ->
                val isPlaying = playback.activeClipId == clip.id && playback.isPlaying
                ClipHistoryCard(
                    clip = clip,
                    isPlaying = isPlaying,
                    onTogglePlay = { onTogglePlay(clip) },
                    onReload = { onReloadInStudio(clip) },
                    onSendTelegram = { onSendTelegram(clip) },
                    onSaveMp3 = { onSaveMp3(clip) },
                    onDelete = { onDelete(clip) }
                )
            }
        }
    }
}

@Composable
private fun ClipHistoryCard(
    clip: VoiceClipRecord,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onReload: () -> Unit,
    onSendTelegram: () -> Unit,
    onSaveMp3: () -> Unit,
    onDelete: () -> Unit
) {
    val dialect = ArabDialect.fromId(clip.dialectId)
    val category = VoiceCategory.fromId(clip.categoryId)
    val style = ToneStyle.fromId(clip.toneId)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = StudioSurfaceCard),
        border = BorderStroke(1.dp, if (isPlaying) StudioEmerald else StudioBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onTogglePlay,
                    shape = CircleShape,
                    color = if (isPlaying) StudioEmerald else StudioEmeraldSoft,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "إيقاف" else "تشغيل",
                            tint = if (isPlaying) StudioBg else StudioEmeraldBright
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = clip.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = StudioTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${dialect.flag} ${dialect.nameAr} • ${category.shortAr} • ${style.labelAr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val fmt = AudioStorageAndShare.extensionForMime(clip.mimeType, clip.filePath).uppercase()
                    Text(
                        text = "$fmt • ${AudioStorageAndShare.formatSize(clip.sizeBytes)} • ${AudioStorageAndShare.formatDuration(clip.durationMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioEmeraldBright
                    )
                }
                IconButton(onClick = onReload) {
                    Icon(Icons.Filled.Edit, contentDescription = "إعادة التعديل في الاستوديو", tint = StudioTeal)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف المقطع", tint = StudioDanger)
                }
            }

            if (!clip.savedFolderLabel.isNullOrBlank()) {
                Text(
                    text = "تم الحفظ في: ${clip.savedFolderLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSendTelegram,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioTelegram, contentColor = Color.White),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تليجرام")
                }

                OutlinedButton(
                    onClick = onSaveMp3,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StudioEmerald),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioEmeraldBright),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    val saveFmt = AudioStorageAndShare.extensionForMime(clip.mimeType, clip.filePath).uppercase()
                    Text("حفظ $saveFmt")
                }
            }
        }
    }
}
