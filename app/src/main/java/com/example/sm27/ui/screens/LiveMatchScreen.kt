package com.example.sm27.ui.screens

import android.graphics.Paint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.sm27.engine.LiveMatchState
import com.example.sm27.engine.MatchEventType
import com.example.sm27.model.Club
import com.example.sm27.model.FormationType
import com.example.sm27.model.Mentality
import com.example.sm27.model.PressingStyle
import com.example.sm27.model.TacticsConfig
import com.example.sm27.model.TeamTalkOption
import com.example.sm27.model.TouchlineShout
import com.example.sm27.ui.components.ClubCrestBadgeRaw
import com.example.sm27.ui.components.HalfTimeLockerDialog
import com.example.sm27.ui.components.PlayerFaceAvatar
import com.example.ui.theme.CardCrimson
import com.example.ui.theme.FloodlightGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PitchChalk
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchStripeDark
import com.example.ui.theme.PitchStripeLight
import com.example.ui.theme.StadiumNight
import com.example.ui.theme.TacticalSky
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveMatchScreen(
    match: LiveMatchState,
    userClub: Club,
    speed: Int,
    autoSkipGoalReplay: Boolean,
    autoSkipVarReplay: Boolean,
    onSetSpeed: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onSkipMatch: () -> Unit,
    onToggleGoalReplay: (Boolean) -> Unit,
    onToggleVarReplay: (Boolean) -> Unit,
    onResolveVarNow: () -> Unit,
    onDismissGoalReplay: () -> Unit,
    onTriggerShout: (TouchlineShout) -> Unit,
    onUpdateLiveTactics: (TacticsConfig) -> Unit,
    onMakeSub: (outId: String, inId: String) -> Boolean,
    onSelectHalfTimeTalk: (TeamTalkOption) -> Unit = {},
    onResumeSecondHalf: () -> Unit = {},
    onFinishMatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    var bottomTab by remember { mutableIntStateOf(0) }
    var showTacticsSheet by remember { mutableStateOf(false) }
    var showSubsSheet by remember { mutableStateOf(false) }

    val userIsHome = match.homeClubId == userClub.id
    val userSubsUsed = if (userIsHome) match.homeSubsUsed else match.awaySubsUsed
    val currentUserTactics = if (userIsHome) match.homeTactics else match.awayTactics
    val currentLineupIds = if (userIsHome) match.homeLineupIds else match.awayLineupIds

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StadiumNight)
    ) {
        // Broadcast Scoreboard HUD with Competition Tag
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = buildString {
                            append(match.competition.labelAr)
                            if (match.roundLabelAr.isNotBlank()) append(" • ${match.roundLabelAr}")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(match.competition.accentHex)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        ClubCrestBadgeRaw(match.homeClubName.take(2), Color(match.homePrimaryHex), Color(match.homeSecondaryHex), 32.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(match.homeClubName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0A1B22),
                            border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "${match.homeGoals} - ${match.awayGoals}",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = if (match.isFinished) stringResource(R.string.match_full_time) else "${match.minute}'",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                            color = if (match.isFinished) FloodlightGold else PitchEmerald
                        )
                    }

                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                        Text(match.awayClubName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        Spacer(modifier = Modifier.width(6.dp))
                        ClubCrestBadgeRaw(match.awayClubName.take(2), Color(match.awayPrimaryHex), Color(match.awaySecondaryHex), 32.dp)
                    }
                }
                match.penaltyNote?.let { pen ->
                    Text(
                        text = pen,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = FloodlightGold,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 2.dp)
                    )
                }
            }
        }

        // 2D Broadcast Stadium Pitch Canvas + Custom Arrows Overlay + Goal Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .aspectRatio(1.56f)
                .clip(RoundedCornerShape(18.dp))
                .border(1.5.dp, PitchEmerald.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
        ) {
            BroadcastPitchCanvas(match = match, userIsHome = userIsHome, modifier = Modifier.fillMaxSize())

            androidx.compose.animation.AnimatedVisibility(
                visible = match.activeVar != null,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 12.dp)
            ) {
                match.activeVar?.let { v ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xF2051218),
                        border = BorderStroke(2.dp, if (v.overturnsGoal) CardCrimson else FloodlightGold)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().height(118.dp)) {
                            Image(
                                painter = painterResource(id = R.drawable.img_sm27_var_room),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                alpha = 0.42f
                            )
                            Column(
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = FloodlightGold) {
                                        Text(
                                            "VAR ROOM • ${v.minute}'",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                                            color = StadiumNight,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        onClick = onResolveVarNow,
                                        shape = RoundedCornerShape(8.dp),
                                        color = PitchEmerald
                                    ) {
                                        Text(
                                            "استمرار مباشر",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = StadiumNight,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    v.incident.titleAr,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    "جارٍ فحص اللقطة لـ ${v.playerName}...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FloodlightGold
                                )
                            }
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = match.goalBanner != null && match.activeVar == null,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Surface(
                    onClick = onDismissGoalReplay,
                    shape = RoundedCornerShape(18.dp),
                    color = if (match.goalBannerIsHome) Color(0xEE071F14) else Color(0xEE2B0E11),
                    border = BorderStroke(2.dp, FloodlightGold)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.SportsSoccer, contentDescription = null, tint = FloodlightGold, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(match.goalBanner.orEmpty(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = FloodlightGold)
                        }
                        if (!autoSkipGoalReplay && !match.goalReplayText.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "${match.goalReplayText} • اضغط للإخفاء",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }
        }

        // Controls Bar + Live Touchline Shouts
        if (!match.isFinished) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onTogglePause,
                    shape = RoundedCornerShape(12.dp),
                    color = if (match.isPaused) PitchEmerald else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.6f))
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (match.isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                            contentDescription = null,
                            tint = if (match.isPaused) StadiumNight else PitchEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (match.isPaused) "استئناف" else "إيقاف", style = MaterialTheme.typography.labelLarge, color = if (match.isPaused) StadiumNight else PitchEmerald)
                    }
                }

                listOf(1, 2, 4, 6, 8).forEach { sp ->
                    FilterChip(selected = speed == sp, onClick = { onSetSpeed(sp) }, label = { Text("${sp}x", fontFamily = JetBrainsMonoFamily) })
                }

                Surface(
                    onClick = onSkipMatch,
                    shape = RoundedCornerShape(12.dp),
                    color = CardCrimson.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, CardCrimson.copy(alpha = 0.8f))
                ) {
                    Text(
                        text = "تخطي للنهاية",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFFFB4B4),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                Surface(onClick = { showTacticsSheet = true }, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, TacticalSky.copy(alpha = 0.55f))) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Tune, contentDescription = null, tint = TacticalSky, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("التكتيك", style = MaterialTheme.typography.labelLarge, color = TacticalSky)
                    }
                }

                Surface(onClick = { showSubsSheet = true }, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, FloodlightGold.copy(alpha = 0.55f))) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = FloodlightGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تبديل ($userSubsUsed/5)", style = MaterialTheme.typography.labelLarge, color = FloodlightGold)
                    }
                }

                FilterChip(
                    selected = !autoSkipGoalReplay,
                    onClick = { onToggleGoalReplay(!autoSkipGoalReplay) },
                    label = { Text(if (autoSkipGoalReplay) "إعادة الهدف: إيقاف" else "إعادة الهدف: تشغيل", fontSize = 11.sp) }
                )

                FilterChip(
                    selected = !autoSkipVarReplay,
                    onClick = { onToggleVarReplay(!autoSkipVarReplay) },
                    label = { Text(if (autoSkipVarReplay) "إعادة VAR: إيقاف" else "إعادة VAR: تشغيل", fontSize = 11.sp) }
                )
            }

            // Touchline Shouts Strip (Manager standing on the touchline!)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Campaign, contentDescription = null, tint = FloodlightGold, modifier = Modifier.size(18.dp))
                TouchlineShout.entries.forEach { shout ->
                    val isActive = match.activeShout == shout
                    Surface(
                        onClick = { onTriggerShout(shout) },
                        shape = RoundedCornerShape(20.dp),
                        color = if (isActive) FloodlightGold else Color(0xFF132630),
                        border = BorderStroke(1.dp, if (isActive) Color.White else FloodlightGold.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = shout.labelAr,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                            color = if (isActive) StadiumNight else FloodlightGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
            // Instant Pause Quick-Action Bar when manager pauses the live match
            AnimatedVisibility(visible = match.isPaused && !match.isHalfTime) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0E222B),
                    border = BorderStroke(1.5.dp, PitchEmerald)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("متوقفة:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PitchEmerald)
                        Surface(
                            onClick = { showSubsSheet = true },
                            shape = RoundedCornerShape(10.dp),
                            color = FloodlightGold.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, FloodlightGold)
                        ) {
                            Text("تبديل ($userSubsUsed/5)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = FloodlightGold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                        }
                        Surface(
                            onClick = { showTacticsSheet = true },
                            shape = RoundedCornerShape(10.dp),
                            color = TacticalSky.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, TacticalSky)
                        ) {
                            Text("تعديل الخطة", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TacticalSky, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Surface(
                            onClick = onTogglePause,
                            shape = RoundedCornerShape(10.dp),
                            color = PitchEmerald
                        ) {
                            Text("استئناف", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = StadiumNight, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                }
            }
        } else {
            Button(
                onClick = onFinishMatch,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(50.dp).testTag("finish_match_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald)
            ) {
                Text("إنهاء المباراة والمتابعة", color = StadiumNight, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
        }

        // Tabs: Commentary vs Stats
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
            SegmentedButton(selected = bottomTab == 0, onClick = { bottomTab = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2), label = { Text("التعليق المباشر") })
            SegmentedButton(selected = bottomTab == 1, onClick = { bottomTab = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2), label = { Text("إحصائيات") })
        }

        if (bottomTab == 0) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(match.events, key = { it.id }) { evt ->
                    val accent = when (evt.type) {
                        MatchEventType.GOAL, MatchEventType.PENALTY -> FloodlightGold
                        MatchEventType.GOAL_DISALLOWED -> CardCrimson
                        MatchEventType.VAR_CHECK -> Color(0xFF38BDF8)
                        MatchEventType.SHOUT -> PitchEmerald
                        MatchEventType.YELLOW_CARD -> Color(0xFFFACC15)
                        MatchEventType.SHOT_SAVED, MatchEventType.WOODWORK -> TacticalSky
                        MatchEventType.FULL_TIME -> PitchEmerald
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = when (evt.type) {
                            MatchEventType.GOAL, MatchEventType.PENALTY -> FloodlightGold.copy(alpha = 0.16f)
                            MatchEventType.GOAL_DISALLOWED -> CardCrimson.copy(alpha = 0.18f)
                            MatchEventType.VAR_CHECK -> TacticalSky.copy(alpha = 0.16f)
                            MatchEventType.SHOUT -> PitchEmerald.copy(alpha = 0.14f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        },
                        border = when (evt.type) {
                            MatchEventType.GOAL, MatchEventType.PENALTY -> BorderStroke(1.dp, FloodlightGold)
                            MatchEventType.GOAL_DISALLOWED -> BorderStroke(1.dp, CardCrimson)
                            MatchEventType.VAR_CHECK -> BorderStroke(1.dp, TacticalSky.copy(alpha = 0.75f))
                            MatchEventType.SHOUT -> BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.6f))
                            else -> null
                        }
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${evt.minute}'", style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold), color = accent, modifier = Modifier.width(34.dp))
                            Text(evt.textAr, style = MaterialTheme.typography.bodySmall, color = if (evt.type == MatchEventType.GOAL || evt.type == MatchEventType.PENALTY) FloodlightGold else if (evt.type == MatchEventType.GOAL_DISALLOWED) Color(0xFFFFB4B4) else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCompareBar("الاستحواذ", "${match.homePossessionPct}%", "${match.awayPossessionPct}%", match.homePossessionPct / 100f)
                val totShots = (match.homeShots + match.awayShots).coerceAtLeast(1)
                StatCompareBar("التسديدات", "${match.homeShots}", "${match.awayShots}", match.homeShots.toFloat() / totShots)
                val totOt = (match.homeOnTarget + match.awayOnTarget).coerceAtLeast(1)
                StatCompareBar("على المرمى", "${match.homeOnTarget}", "${match.awayOnTarget}", match.homeOnTarget.toFloat() / totOt)
                val totXg = (match.homeXg + match.awayXg).coerceAtLeast(0.01f)
                StatCompareBar("الأهداف المتوقعة xG", "${(match.homeXg * 100).roundToInt() / 100f}", "${(match.awayXg * 100).roundToInt() / 100f}", match.homeXg / totXg)
                val totP = (match.homePasses + match.awayPasses).coerceAtLeast(1)
                StatCompareBar("التمريرات", "${match.homePasses}", "${match.awayPasses}", match.homePasses.toFloat() / totP)
                val totC = (match.homeCorners + match.awayCorners).coerceAtLeast(1)
                StatCompareBar("الركنيات", "${match.homeCorners}", "${match.awayCorners}", match.homeCorners.toFloat() / totC)
                val totY = (match.homeYellow + match.awayYellow).coerceAtLeast(1)
                StatCompareBar("البطاقات الصفراء", "${match.homeYellow}", "${match.awayYellow}", match.homeYellow.toFloat() / totY)
            }
        }
    }

    if (showTacticsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTacticsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("تعديل التكتيك مباشرة", style = MaterialTheme.typography.titleLarge, color = PitchEmerald)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormationType.entries.forEach { f ->
                        FilterChip(selected = currentUserTactics.formation == f, onClick = { onUpdateLiveTactics(currentUserTactics.copy(formation = f)) }, label = { Text(f.labelAr) })
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Mentality.entries.forEach { m ->
                        FilterChip(selected = currentUserTactics.mentality == m, onClick = { onUpdateLiveTactics(currentUserTactics.copy(mentality = m)) }, label = { Text(m.labelAr) })
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PressingStyle.entries.forEach { p ->
                        FilterChip(selected = currentUserTactics.pressing == p, onClick = { onUpdateLiveTactics(currentUserTactics.copy(pressing = p)) }, label = { Text(p.labelAr) })
                    }
                }
            }
        }
    }

    if (showSubsSheet) {
        var selectedOut by remember { mutableStateOf<String?>(null) }
        val onPitch = currentLineupIds.mapNotNull { id -> userClub.squad.firstOrNull { it.id == id } }
        val bench = userClub.squad.filter { it.id !in currentLineupIds }

        ModalBottomSheet(
            onDismissRequest = { showSubsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(16.dp).padding(bottom = 24.dp)) {
                Text("التبديلات المباشرة ($userSubsUsed/5)", style = MaterialTheme.typography.titleLarge, color = FloodlightGold)
                Text(if (selectedOut == null) "اختر لاعباً للخروج من الملعب:" else "اختر البديل للدخول:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val list = if (selectedOut == null) onPitch else bench
                    items(list, key = { it.id }) { p ->
                        Surface(
                            onClick = {
                                val outId = selectedOut
                                if (outId == null) selectedOut = p.id
                                else { onMakeSub(outId, p.id); selectedOut = null; showSubsSheet = false }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                PlayerFaceAvatar(p.faceSeed, p.countryCode, userClub.primaryColor, userClub.secondaryColor, size = 36.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(p.position.code, fontFamily = JetBrainsMonoFamily, color = TacticalSky, modifier = Modifier.width(36.dp))
                                Text(p.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text("OVR ${p.overall}", fontFamily = JetBrainsMonoFamily, color = PitchEmerald)
                            }
                        }
                    }
                }
            }
        }
    }

    if (match.isHalfTime && !match.isFinished) {
        HalfTimeLockerDialog(
            match = match,
            activeUserClub = userClub,
            userIsHome = userIsHome,
            onSelectTalk = onSelectHalfTimeTalk,
            onUpdateTactics = onUpdateLiveTactics,
            onMakeSub = onMakeSub,
            onStartSecondHalf = onResumeSecondHalf
        )
    }
}

@Composable
private fun BroadcastPitchCanvas(match: LiveMatchState, userIsHome: Boolean, modifier: Modifier = Modifier) {
    val ballX by animateFloatAsState(match.ballX, tween(380), label = "ballX")
    val ballY by animateFloatAsState(match.ballY, tween(380), label = "ballY")
    val ballH by animateFloatAsState(match.ballHeight, tween(300), label = "ballH")

    val animHome = List(match.homeTokens.size) { idx ->
        val t = match.homeTokens[idx]
        val ax by animateFloatAsState(t.targetX, tween(420), label = "hx$idx")
        val ay by animateFloatAsState(t.targetY, tween(420), label = "hy$idx")
        ax to ay
    }
    val animAway = List(match.awayTokens.size) { idx ->
        val t = match.awayTokens[idx]
        val ax by animateFloatAsState(t.targetX, tween(420), label = "ax$idx")
        val ay by animateFloatAsState(t.targetY, tween(420), label = "ay$idx")
        ax to ay
    }

    val homePrimary = Color(match.homePrimaryHex)
    val homeSecondary = Color(match.homeSecondaryHex)
    val awayPrimary = Color(match.awayPrimaryHex)
    val awaySecondary = Color(match.awaySecondaryHex)
    val homeTextColor = if (homePrimary.luminance() > 0.58f) android.graphics.Color.BLACK else android.graphics.Color.WHITE
    val awayTextColor = if (awayPrimary.luminance() > 0.58f) android.graphics.Color.BLACK else android.graphics.Color.WHITE

    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; isFakeBoldText = true }
    }
    val userArrows = if (userIsHome) match.homeTactics.runArrows else match.awayTactics.runArrows

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 10.dp.toPx()
        val playW = w - pad * 2
        val playH = h - pad * 2

        val stripeCount = 12
        val stripeW = w / stripeCount
        for (i in 0 until stripeCount) {
            drawRect(if (i % 2 == 0) PitchStripeLight else PitchStripeDark, Offset(i * stripeW, 0f), Size(stripeW + 1f, h))
        }
        drawRect(
            Brush.radialGradient(listOf(Color(0x22FFFFFF), Color.Transparent, Color(0x6604100C)), Offset(w / 2f, h / 2f), w * 0.65f)
        )

        val line = PitchChalk.copy(alpha = 0.72f)
        val stroke = 1.6.dp.toPx()
        drawRect(line, Offset(pad, pad), Size(playW, playH), style = Stroke(stroke))
        drawLine(line, Offset(w / 2f, pad), Offset(w / 2f, h - pad), strokeWidth = stroke)
        drawCircle(line, playH * 0.17f, Offset(w / 2f, h / 2f), style = Stroke(stroke))
        drawCircle(line, 2.6.dp.toPx(), Offset(w / 2f, h / 2f))

        val boxW = playW * 0.16f; val boxH = playH * 0.50f
        drawRect(line, Offset(pad, (h - boxH) / 2f), Size(boxW, boxH), style = Stroke(stroke))
        drawRect(line, Offset(w - pad - boxW, (h - boxH) / 2f), Size(boxW, boxH), style = Stroke(stroke))

        val goalH = playH * 0.16f
        drawRect(Color(0x44FFFFFF), Offset(2.dp.toPx(), (h - goalH) / 2f), Size(pad - 2.dp.toPx(), goalH))
        drawRect(Color(0x44FFFFFF), Offset(w - pad, (h - goalH) / 2f), Size(pad - 2.dp.toPx(), goalH))

        // Overlay user's drawn tactical run arrows subtly in horizontal broadcast coords
        userArrows.forEach { a ->
            val sx = if (userIsHome) pad + (1f - a.fromY) * playW else pad + a.fromY * playW
            val sy = pad + a.fromX * playH
            val ex = if (userIsHome) pad + (1f - a.toY) * playW else pad + a.toY * playW
            val ey = pad + a.toX * playH
            val col = Color(a.kind.colorHex).copy(alpha = 0.42f)
            drawLine(col, Offset(sx, sy), Offset(ex, ey), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
            val ang = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
            val hl = 7.dp.toPx()
            val head = Path().apply {
                moveTo(ex, ey)
                lineTo(ex - (hl * cos(ang - 0.5)).toFloat(), ey - (hl * sin(ang - 0.5)).toFloat())
                lineTo(ex - (hl * cos(ang + 0.5)).toFloat(), ey - (hl * sin(ang + 0.5)).toFloat())
                close()
            }
            drawPath(head, col)
        }

        val tokenRadius = (h * 0.048f).coerceIn(8.dp.toPx(), 13.dp.toPx())
        textPaint.textSize = tokenRadius * 1.05f

        match.homeTokens.forEachIndexed { idx, t ->
            val (tx, ty) = animHome[idx]
            val px = pad + tx * playW; val py = pad + ty * playH
            drawCircle(Color(0x55000000), tokenRadius * 1.08f, Offset(px + 1.5f, py + 2.5f))
            drawCircle(if (t.isGk) Color(0xFF10E88A) else homePrimary, tokenRadius, Offset(px, py))
            drawCircle(homeSecondary, tokenRadius, Offset(px, py), style = Stroke(1.8.dp.toPx()))
            if (t.stamina < 72f) drawCircle(CardCrimson.copy(alpha = 0.7f), tokenRadius + 2.5.dp.toPx(), Offset(px, py), style = Stroke(1.2.dp.toPx()))
            textPaint.color = if (t.isGk) android.graphics.Color.BLACK else homeTextColor
            drawContext.canvas.nativeCanvas.drawText(t.shirtNumber.toString(), px, py + tokenRadius * 0.38f, textPaint)
        }

        match.awayTokens.forEachIndexed { idx, t ->
            val (tx, ty) = animAway[idx]
            val px = pad + tx * playW; val py = pad + ty * playH
            drawCircle(Color(0x55000000), tokenRadius * 1.08f, Offset(px + 1.5f, py + 2.5f))
            drawCircle(if (t.isGk) Color(0xFFF5C542) else awayPrimary, tokenRadius, Offset(px, py))
            drawCircle(awaySecondary, tokenRadius, Offset(px, py), style = Stroke(1.8.dp.toPx()))
            if (t.stamina < 72f) drawCircle(CardCrimson.copy(alpha = 0.7f), tokenRadius + 2.5.dp.toPx(), Offset(px, py), style = Stroke(1.2.dp.toPx()))
            textPaint.color = if (t.isGk) android.graphics.Color.BLACK else awayTextColor
            drawContext.canvas.nativeCanvas.drawText(t.shirtNumber.toString(), px, py + tokenRadius * 0.38f, textPaint)
        }

        val bx = pad + ballX * playW; val by = pad + ballY * playH
        val ballRadius = 5.2.dp.toPx() * (1f + ballH * 0.32f)
        drawCircle(Color(0x77000000), ballRadius * 0.9f, Offset(bx + 2f + ballH * 4f, by + 3f + ballH * 5f))
        drawCircle(Color.White, ballRadius, Offset(bx, by))
        drawCircle(Color(0xFF071015), ballRadius, Offset(bx, by), style = Stroke(1.1.dp.toPx()))

        // Broadcast VAR Calibration Offside Line Overlay
        match.activeVar?.let { v ->
            val vx = pad + v.offsideLineX.coerceIn(0.08f, 0.92f) * playW
            drawLine(CardCrimson.copy(alpha = 0.92f), Offset(vx, pad), Offset(vx, h - pad), strokeWidth = 2.6.dp.toPx())
            drawLine(TacticalSky.copy(alpha = 0.85f), Offset(vx + 4.dp.toPx(), pad), Offset(vx + 4.dp.toPx(), h - pad), strokeWidth = 1.6.dp.toPx())
        }
    }
}

@Composable
private fun StatCompareBar(label: String, homeVal: String, awayVal: String, homeRatio: Float) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(homeVal, style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold), color = PitchEmerald)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(awayVal, style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold), color = TacticalSky)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { homeRatio.coerceIn(0.05f, 0.95f) },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
            color = PitchEmerald,
            trackColor = TacticalSky.copy(alpha = 0.65f)
        )
    }
}
