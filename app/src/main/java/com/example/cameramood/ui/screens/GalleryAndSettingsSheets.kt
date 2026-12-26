package com.example.cameramood.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.cameramood.data.CameraSettings
import com.example.cameramood.model.CapturedPhoto
import com.example.cameramood.model.GridMode
import com.example.cameramood.model.HardwareCapabilities
import com.example.ui.theme.MonoOpticsFamily
import com.example.ui.theme.MoodCharcoal
import com.example.ui.theme.MoodEmerald
import com.example.ui.theme.MoodGold
import com.example.ui.theme.MoodZeissBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GallerySheet(
    photos: List<CapturedPhoto>,
    onDismiss: () -> Unit,
    onOpenPhoto: (CapturedPhoto) -> Unit,
    onDeletePhoto: (CapturedPhoto) -> Unit,
    onImportFromPicker: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MoodCharcoal
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(520.dp)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("معرض كاميرة مود (${photos.size})", style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = onImportFromPicker,
                    colors = ButtonDefaults.buttonColors(containerColor = MoodZeissBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("gallery_import_picker_button")
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("استيراد للتعديل")
                }
            }
            Spacer(Modifier.height(12.dp))
            if (photos.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("لا توجد لقطات بعد — صوّر أول صورة أو استورد من معرضك", color = Color.White.copy(alpha = 0.65f))
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(photos, key = { it.id }) { photo ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(0.8f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF171C28))
                                .clickable { onOpenPhoto(photo) }
                        ) {
                            Image(
                                painter = rememberAsyncImagePainter(model = photo.uri),
                                contentDescription = photo.exif.focalLengthMm,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            IconButton(
                                onClick = { onDeletePhoto(photo) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(bottomStart = 10.dp))
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "${photo.exif.focalLengthMm} • ${photo.exif.aperture}",
                                    color = Color.White,
                                    fontFamily = MonoOpticsFamily,
                                    fontSize = 9.5.sp,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(alpha = 0.55f))
                                        .padding(horizontal = 4.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: CameraSettings,
    capabilities: HardwareCapabilities,
    onDismiss: () -> Unit,
    onSetGridMode: (GridMode) -> Unit,
    onSetShowLevel: (Boolean) -> Unit,
    onSetMirrorFront: (Boolean) -> Unit,
    onSetExifFrameDefault: (Boolean) -> Unit,
    onSetWatermarkTitle: (String) -> Unit,
    onSetPreferHwExt: (Boolean) -> Unit
) {
    var titleDraft by remember(settings.watermarkTitle) { mutableStateOf(settings.watermarkTitle) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MoodCharcoal
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("إعدادات كاميرة مود", style = MaterialTheme.typography.titleLarge) }
            item {
                Text("شبكة التكوين", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GridMode.entries.forEach { g ->
                        FilterChip(
                            selected = settings.gridMode == g,
                            onClick = { onSetGridMode(g) },
                            label = { Text(g.labelAr) }
                        )
                    }
                }
            }
            item {
                ToggleRow("الميزان الأفقي الحي", "إظهار خط الأفق لضبط استقامة الصور", settings.showLevel, onSetShowLevel)
                ToggleRow("عكس صور الكاميرا الأمامية", "حفظ السيلفي كما يظهر في المعاينة", settings.mirrorFrontCamera, onSetMirrorFront)
                ToggleRow("تفضيل امتدادات العتاد (BOKEH / HDR / NIGHT)", "تفعيل دعم الشركة المصنعة عندما يتوفر في الهاتف", settings.preferHardwareExtensions, onSetPreferHwExt)
                ToggleRow("إضافة إطار EXIF تلقائياً عند التصوير", "شريط سفلي يعرض العدسة والفتحة وISO والتاريخ", settings.exifFrameByDefault, onSetExifFrameDefault)
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it.take(36) },
                        label = { Text("عنوان إطار EXIF") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onSetWatermarkTitle(titleDraft) },
                        colors = ButtonDefaults.buttonColors(containerColor = MoodGold)
                    ) { Text("حفظ", fontWeight = FontWeight.Bold) }
                }
            }
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF151924),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = MoodZeissBlue, modifier = Modifier.size(18.dp))
                            Text("قدرات كاميرا هاتفك الفعلية", style = MaterialTheme.typography.titleSmall, color = MoodZeissBlue)
                        }
                        CapRow("عدسة عريضة جداً (Ultra-Wide)", capabilities.hasUltraWide)
                        CapRow("التثبيت البصري للعدسة (OIS)", capabilities.supportsOis)
                        CapRow("التثبيت الإلكتروني (EIS)", capabilities.supportsEis)
                        CapRow("امتداد العزل من العتاد (BOKEH)", capabilities.supportsHardwareBokeh)
                        CapRow("امتداد HDR من العتاد", capabilities.supportsHardwareHdr)
                        CapRow("امتداد التصوير الليلي من العتاد", capabilities.supportsHardwareNight)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "Zoom: ${"%.1f".format(capabilities.minZoom)}× – ${"%.1f".format(capabilities.maxZoom)}× • ISO: ${capabilities.isoMin} – ${capabilities.isoMax}",
                                fontFamily = MonoOpticsFamily,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                        }
                        Text(
                            text = "ملاحظة: عند عدم توفر امتداد BOKEH أو NIGHT من الشركة المصنّعة، يعمل تطبيق كاميرة مود تلقائياً بعزل ML Kit الذكي ودمج 3 لقطات ليلية حقيقية.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun CapRow(label: String, supported: Boolean) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
        Text(
            text = if (supported) "مدعوم" else "معالجة ذكية",
            style = MaterialTheme.typography.labelSmall,
            color = if (supported) MoodEmerald else MoodGold,
            fontWeight = FontWeight.Bold
        )
    }
}
