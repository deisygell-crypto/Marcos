package com.example.cameramood.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.CropPortrait
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cameramood.model.BokehStyle
import com.example.cameramood.model.EditParams
import com.example.cameramood.model.MoodProfile
import com.example.cameramood.ui.EditorUiState
import com.example.cameramood.ui.components.RgbHistogramView
import com.example.ui.theme.MonoOpticsFamily
import com.example.ui.theme.MoodCharcoal
import com.example.ui.theme.MoodGold
import com.example.ui.theme.MoodObsidian
import com.example.ui.theme.MoodZeissBlue
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DarkroomEditorScreen(
    state: EditorUiState,
    onBack: () -> Unit,
    onUpdateParams: ((EditParams) -> EditParams) -> Unit,
    onShowBeforeChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(0) }
    val activeBitmap = if (state.showBefore) state.baseBitmap else state.previewBitmap

    Scaffold(
        containerColor = MoodObsidian,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MoodCharcoal),
                title = { Text("غرفة التحميض", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = { onUpdateParams { EditParams(sharpness = 0.1f) } }) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = "إعادة ضبط")
                    }
                    IconButton(onClick = onShare, modifier = Modifier.testTag("editor_share_button")) {
                        Icon(Icons.Outlined.Share, contentDescription = "مشاركة", tint = MoodZeissBlue)
                    }
                    Button(
                        onClick = onSave,
                        enabled = !state.isSaving && state.previewBitmap != null,
                        colors = ButtonDefaults.buttonColors(containerColor = MoodGold),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("editor_save_button")
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MoodObsidian)
                        } else {
                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(4.dp))
                        Text("حفظ", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Photo Preview Area with Before/After hold and live Histogram
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color.Black)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                onShowBeforeChange(true)
                                tryAwaitRelease()
                                onShowBeforeChange(false)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                if (activeBitmap != null) {
                    Image(
                        bitmap = activeBitmap.asImageBitmap(),
                        contentDescription = "معاينة الصورة",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (state.isProcessing) {
                    CircularProgressIndicator(color = MoodGold)
                }

                // Live RGB Histogram
                state.histogram?.let { hist ->
                    RgbHistogramView(
                        histogram = hist,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(width = 104.dp, height = 48.dp)
                    )
                }

                // Before / After indicator pill
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(10.dp),
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Outlined.Compare, contentDescription = null, tint = MoodGold, modifier = Modifier.size(14.dp))
                        Text(
                            text = if (state.showBefore) "الأصل (قبل التعديل)" else "اضغط مطوّلاً للمقارنة قبل/بعد",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            // Editor Controls Panel
            PrimaryTabRow(
                selectedTabIndex = tab,
                containerColor = MoodCharcoal
            ) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("الأنماط") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("العزل") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("التجميل") })
                Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("التعديلات") })
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(228.dp)
                    .background(MoodCharcoal)
            ) {
                when (tab) {
                    0 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("اختر أسلوب التصوير (iPhone + Vivo)", style = MaterialTheme.typography.titleSmall, color = Color.White.copy(alpha = 0.85f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MoodProfile.entries.forEach { profile ->
                                    val selected = state.params.mood == profile
                                    Surface(
                                        modifier = Modifier
                                            .width(106.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onUpdateParams { it.copy(mood = profile) } },
                                        color = if (selected) MoodGold.copy(alpha = 0.2f) else Color(0xFF171B26),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            1.2.dp,
                                            if (selected) MoodGold else Color.White.copy(alpha = 0.14f)
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(profile.previewColor)
                                            )
                                            Text(
                                                profile.labelAr,
                                                color = if (selected) MoodGold else Color.White,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                            Text(
                                                profile.brandTag,
                                                color = Color.White.copy(alpha = 0.55f),
                                                fontFamily = MonoOpticsFamily,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("عزل البورتريه والعناصر بعد التصوير", style = MaterialTheme.typography.titleSmall)
                                        Text("يعزل العنصر أو الشخص كاملاً مع حماية الحواف", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = state.params.bokehEnabled,
                                        onCheckedChange = { on -> onUpdateParams { it.copy(bokehEnabled = on) } }
                                    )
                                }
                            }
                            if (state.params.bokehEnabled) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("فتحة العدسة", style = MaterialTheme.typography.labelMedium)
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                "f/${"%.1f".format(Locale.US, state.params.apertureF)}",
                                                color = MoodGold,
                                                fontFamily = MonoOpticsFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text("f/1.2", color = MoodGold, fontFamily = MonoOpticsFamily, fontSize = 10.sp)
                                            Slider(
                                                value = state.params.apertureF,
                                                onValueChange = { f -> onUpdateParams { it.copy(apertureF = f) } },
                                                valueRange = 1.2f..16f,
                                                colors = SliderDefaults.colors(thumbColor = MoodGold, activeTrackColor = MoodGold),
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text("f/16", color = Color.White.copy(alpha = 0.6f), fontFamily = MonoOpticsFamily, fontSize = 10.sp)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilterChip(
                                            selected = state.params.studioLight,
                                            onClick = { onUpdateParams { it.copy(studioLight = !it.studioLight) } },
                                            label = { Text("إضاءة استوديو") }
                                        )
                                        FilterChip(
                                            selected = state.params.focusBackground,
                                            onClick = { onUpdateParams { it.copy(focusBackground = !it.focusBackground) } },
                                            label = { Text(if (state.params.focusBackground) "تركيز: خلفية" else "تركيز: عنصر") }
                                        )
                                        BokehStyle.entries.forEach { st ->
                                            FilterChip(
                                                selected = state.params.bokehStyle == st,
                                                onClick = { onUpdateParams { it.copy(bokehStyle = st) } },
                                                label = { Text(st.labelAr) },
                                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MoodZeissBlue.copy(alpha = 0.25f))
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Outlined.CropPortrait, contentDescription = null, tint = MoodZeissBlue)
                                        Column {
                                            Text("إطار EXIF الاحترافي", style = MaterialTheme.typography.titleSmall)
                                            Text("شريط سفلي بأسلوب Vivo Ultra / Leica", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Switch(
                                        checked = state.params.exifFrameEnabled,
                                        onCheckedChange = { on -> onUpdateParams { it.copy(exifFrameEnabled = on) } }
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            item { AdjustSlider("تنعيم البشرة الطبيعي (YCbCr)", state.params.beautySmooth, 0f..1f) { v -> onUpdateParams { it.copy(beautySmooth = v) } } }
                            item { AdjustSlider("إشراقة الوجه (Radiance)", state.params.beautyRadiance, 0f..1f) { v -> onUpdateParams { it.copy(beautyRadiance = v) } } }
                            item { AdjustSlider("توحيد اللون الصحي (Even Tone)", state.params.beautyEvenTone, 0f..1f) { v -> onUpdateParams { it.copy(beautyEvenTone = v) } } }
                            item { AdjustSlider("وضوح العيون والشعر (Clarity)", state.params.beautyClarity, 0f..1f) { v -> onUpdateParams { it.copy(beautyClarity = v) } } }
                        }
                    }

                    3 -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("ضبط الألوان التلقائي (Auto Color)", style = MaterialTheme.typography.titleSmall, color = MoodGold)
                                        Text("تصحيح تلقائي للبياض والتباين والتفاصيل", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = state.params.autoTune,
                                        onCheckedChange = { on -> onUpdateParams { it.copy(autoTune = on) } }
                                    )
                                }
                            }
                            item { AdjustSlider("التعريض (Exposure)", state.params.exposure, -1.2f..1.2f) { v -> onUpdateParams { it.copy(exposure = v) } } }
                            item { AdjustSlider("البريق (Brilliance)", state.params.brilliance, -1f..1f) { v -> onUpdateParams { it.copy(brilliance = v) } } }
                            item { AdjustSlider("الإبرازات (Highlights)", state.params.highlights, -1f..1f) { v -> onUpdateParams { it.copy(highlights = v) } } }
                            item { AdjustSlider("الظلال (Shadows)", state.params.shadows, -1f..1f) { v -> onUpdateParams { it.copy(shadows = v) } } }
                            item { AdjustSlider("التباين (Contrast)", state.params.contrast, -1f..1f) { v -> onUpdateParams { it.copy(contrast = v) } } }
                            item { AdjustSlider("التشبع (Saturation)", state.params.saturation, -1f..1f) { v -> onUpdateParams { it.copy(saturation = v) } } }
                            item { AdjustSlider("الدفء (Warmth)", state.params.warmth, -1f..1f) { v -> onUpdateParams { it.copy(warmth = v) } } }
                            item { AdjustSlider("الحدّة (Sharpness)", state.params.sharpness, 0f..1f) { v -> onUpdateParams { it.copy(sharpness = v) } } }
                            item { AdjustSlider("التظليل الطرفي (Vignette)", state.params.vignette, 0f..1f) { v -> onUpdateParams { it.copy(vignette = v) } } }
                            item { AdjustSlider("تحبيب الفيلم (Grain)", state.params.grain, 0f..1f) { v -> onUpdateParams { it.copy(grain = v) } } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdjustSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = "%.2f".format(Locale.US, value),
                    fontFamily = MonoOpticsFamily,
                    fontSize = 11.sp,
                    color = if (kotlin.math.abs(value) > 0.02f) MoodGold else Color.White.copy(alpha = 0.5f)
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = MoodGold, activeTrackColor = MoodGold),
            modifier = Modifier.height(30.dp)
        )
    }
}
