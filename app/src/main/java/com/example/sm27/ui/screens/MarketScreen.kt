package com.example.sm27.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Stadium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.sm27.model.CareerState
import com.example.sm27.model.Club
import com.example.sm27.model.FacilityKind
import com.example.sm27.model.IncomingOffer
import com.example.sm27.model.OfferType
import com.example.sm27.model.Player
import com.example.sm27.model.PlayerInstruction
import com.example.sm27.model.PlayerRole
import com.example.sm27.model.PositionGroup
import com.example.sm27.model.SquadTier
import com.example.sm27.ui.components.OwnPlayerContractDialog
import com.example.sm27.ui.components.OvrBadge
import com.example.sm27.ui.components.PlayerDetailDialog
import com.example.sm27.ui.components.PlayerFaceAvatar
import com.example.sm27.ui.components.RivalNegotiationDialog
import com.example.ui.theme.CardCrimson
import com.example.ui.theme.FloodlightGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumNight
import com.example.ui.theme.TacticalSky
import kotlin.math.roundToInt

@Composable
fun MarketScreen(
    career: CareerState,
    onBuyPlayer: (Player, Float?) -> Result<String>,
    onPayReleaseClause: (Player) -> Result<String>,
    onLoanInPlayer: (Player) -> Result<String>,
    onApproachPreContract: (Player) -> Result<String>,
    onRenewContract: (playerId: String, wageK: Int, years: Int, clauseM: Float, bonusM: Float) -> Result<String>,
    onAssignRole: (playerId: String, role: PlayerRole) -> Unit,
    onAssignInstruction: ((playerId: String, instruction: PlayerInstruction) -> Unit)? = null,
    onRespondOffer: (IncomingOffer, Boolean) -> Result<String>,
    onSignFreeAgent: (Player) -> Result<String>,
    onSellPlayer: (Player) -> Result<String>,
    onPromoteYouth: (playerId: String, tier: SquadTier) -> Result<String>,
    onScoutProspect: (tier: SquadTier) -> Result<String>,
    onUpgradeFacility: (FacilityKind) -> Result<String>,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var tabIndex by remember { mutableIntStateOf(0) } // 0=Buy, 1=FreeAgents, 2=Offers, 3=MySquad, 4=Campus
    var searchQuery by remember { mutableStateOf("") }
    var positionFilter by remember { mutableStateOf<PositionGroup?>(null) }
    var inspected by remember { mutableStateOf<Triple<Player, Int, Club?>?>(null) } // mode: 0=buy, 1=free, 2=sell, 3=youth
    var academyTier by remember { mutableStateOf(SquadTier.U21) }

    val userClub = career.userClub
    val window = career.transferWindow
    val discount = (1.05f - (userClub.scoutingLevel - 1) * 0.04f).coerceAtLeast(0.85f)

    val marketPlayers = remember(career.clubs, career.userClubId, searchQuery, positionFilter) {
        career.clubs
            .filter { it.id != career.userClubId }
            .flatMap { c -> c.squad.map { it to c } }
            .filter { (p, club) ->
                val matchesPos = positionFilter == null || p.position.group == positionFilter
                val q = searchQuery.trim()
                val matchesQ = q.isEmpty() || p.name.contains(q, true) || club.nameAr.contains(q, true) || p.nationality.contains(q, true)
                matchesPos && matchesQ
            }
            .sortedByDescending { it.first.overall }
            .take(55)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header + Transfer Window Status + Budget
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("السوق ومنطقة النادي", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = window.labelAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (window.isOpen) PitchEmerald else FloodlightGold
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, FloodlightGold.copy(alpha = 0.55f))
            ) {
                Text(
                    text = "€${userClub.budgetM}M",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                    color = FloodlightGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        val offerCount = career.incomingOffers.size
        val tabs = listOf("شراء", "أحرار", if (offerCount > 0) "عروض($offerCount)" else "عروض", "عقودي", "النادي")
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
        ) {
            tabs.forEachIndexed { i, title ->
                SegmentedButton(
                    selected = tabIndex == i,
                    onClick = { tabIndex = i },
                    shape = SegmentedButtonDefaults.itemShape(i, tabs.size),
                    label = { Text(title, maxLines = 1, fontSize = 10.sp) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when (tabIndex) {
            0 -> {
                if (!window.isOpen) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = CardCrimson.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, CardCrimson.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "نافذة الانتقالات الصيفية/الشتوية مغلقة حالياً. تعاقد مع اللاعبين الأحرار أو انتظر الجولة 10.",
                            style = MaterialTheme.typography.labelSmall,
                            color = FloodlightGold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    placeholder = { Text("ابحث بالاسم، النادي، أو الجنسية...") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PitchEmerald,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = positionFilter == null, onClick = { positionFilter = null }, label = { Text("الكل") })
                    PositionGroup.entries.forEach { group ->
                        FilterChip(selected = positionFilter == group, onClick = { positionFilter = group }, label = { Text(group.labelAr) })
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(marketPlayers, key = { it.first.id }) { (player, club) ->
                        val asking = ((player.valueM * discount * 10f).roundToInt() / 10f).coerceAtLeast(0.5f)
                        PlayerMarketRow(
                            player = player,
                            kitPrimary = club.primaryColor,
                            kitSecondary = club.secondaryColor,
                            subtitle = "${club.nameAr} • ${player.position.code} • عقد ${player.contractYears}س${if (player.contractYears <= 1) " (قابل للمجاني)" else ""}",
                            priceLabel = "€${asking}M",
                            priceColor = if (player.contractYears <= 1) PitchEmerald else FloodlightGold,
                            onClick = { inspected = Triple(player, 0, club) }
                        )
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text(
                            text = "لاعبون أحرار جاهزون للتوقيع المجاني في أي وقت (${career.freeAgents.size})",
                            style = MaterialTheme.typography.bodySmall,
                            color = PitchEmerald
                        )
                    }
                    items(career.freeAgents, key = { it.id }) { player ->
                        PlayerMarketRow(
                            player = player,
                            kitPrimary = PitchEmerald,
                            kitSecondary = StadiumNight,
                            subtitle = "${player.position.labelAr} • ${player.nationality} • ${player.age} سنة",
                            priceLabel = "مجاني",
                            priceColor = PitchEmerald,
                            onClick = { inspected = Triple(player, 1, null) }
                        )
                    }
                }
            }

            2 -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (career.incomingOffers.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    "لا توجد عروض حالية للاعبيك. ستصلك عروض انتقال، كسر شروط جزائية، إعارات، ومحاولات تفاوض سري بعد الجولات.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        items(career.incomingOffers, key = { it.id }) { offer ->
                            val accent = when (offer.type) {
                                OfferType.RELEASE_CLAUSE, OfferType.TAP_UP_WARNING -> CardCrimson
                                OfferType.LOAN_BID -> TacticalSky
                                OfferType.TRANSFER_BID -> PitchEmerald
                            }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.7f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(offer.type.labelAr, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = accent)
                                        Text(if (offer.feeM > 0f) "€${offer.feeM}M" else "مجاني", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = FloodlightGold)
                                    }
                                    Text("${offer.fromClubName} يتواصل من أجل ${offer.playerName}", style = MaterialTheme.typography.titleSmall)
                                    Text("ينتهي في الجولة ${offer.expiresMatchday} • راتب معروض €${offer.wageOfferK}K", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onRespondOffer(offer, true).onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) } },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald)
                                        ) {
                                            Text(if (offer.type == OfferType.TAP_UP_WARNING) "فهمت" else "قبول العرض", color = StadiumNight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                        TextButton(
                                            onClick = { onRespondOffer(offer, false).onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) } },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("رفض", color = CardCrimson, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(userClub.squad.sortedByDescending { it.overall }, key = { it.id }) { player ->
                        val contractTag = when {
                            player.isOnLoan -> "معار"
                            player.contractMood < 0 -> "يماطل!"
                            else -> "عقد ${player.contractYears}س"
                        }
                        PlayerMarketRow(
                            player = player,
                            kitPrimary = userClub.primaryColor,
                            kitSecondary = userClub.secondaryColor,
                            subtitle = "${player.position.code} • ${player.tacticalRole.labelAr} • شرط €${player.effectiveReleaseClauseM}M",
                            priceLabel = contractTag,
                            priceColor = if (player.contractYears <= 1 || player.contractMood < 0) CardCrimson else PitchEmerald,
                            onClick = { inspected = Triple(player, 2, userClub) }
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Campus Hero Banner
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(128.dp).clip(RoundedCornerShape(18.dp))
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_sm27_campus),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier.fillMaxSize().background(
                                    Brush.verticalGradient(listOf(Color(0x22071015), Color(0xCC071015)))
                                )
                            )
                            Column(modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                                Text("منطقة نادي ${userClub.nameAr}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                Text("6 منشآت احترافية + أكاديمية الفرق السنية U21 و U19", style = MaterialTheme.typography.labelSmall, color = PitchEmerald)
                            }
                        }
                    }

                    // All 6 Club Facilities
                    item { FacilityCard(Icons.Outlined.Stadium, FacilityKind.STADIUM, userClub.stadiumLevel) { onUpgradeFacility(FacilityKind.STADIUM).onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) } } }
                    item { FacilityCard(Icons.Outlined.FitnessCenter, FacilityKind.TRAINING, userClub.trainingLevel) { onUpgradeFacility(FacilityKind.TRAINING).onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) } } }
                    item { FacilityCard(Icons.Outlined.School, FacilityKind.ACADEMY, userClub.academyLevel) { onUpgradeFacility(FacilityKind.ACADEMY).onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) } } }
                    item { FacilityCard(Icons.Outlined.LocalHospital, FacilityKind.MEDICAL, userClub.medicalLevel) { onUpgradeFacility(FacilityKind.MEDICAL).onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) } } }
                    item { FacilityCard(Icons.Outlined.PersonSearch, FacilityKind.SCOUTING, userClub.scoutingLevel) { onUpgradeFacility(FacilityKind.SCOUTING).onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) } } }
                    item { FacilityCard(Icons.Outlined.BusinessCenter, FacilityKind.SPONSOR, userClub.sponsorLevel) { onUpgradeFacility(FacilityKind.SPONSOR).onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) } } }

                    // Youth Academy Panel
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("الأكاديمية والفرق السنية", style = MaterialTheme.typography.titleMedium, color = FloodlightGold)
                            Button(
                                onClick = {
                                    onScoutProspect(academyTier)
                                        .onSuccess(onShowMessage)
                                        .onFailure { onShowMessage(it.message.orEmpty()) }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TacticalSky)
                            ) {
                                Text("كشف موهبة جديدة", color = StadiumNight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = academyTier == SquadTier.U21,
                                onClick = { academyTier = SquadTier.U21 },
                                label = { Text("فريق تحت 21 (${userClub.academyU21.size})") }
                            )
                            FilterChip(
                                selected = academyTier == SquadTier.U19,
                                onClick = { academyTier = SquadTier.U19 },
                                label = { Text("فريق تحت 19 (${userClub.academyU19.size})") }
                            )
                        }
                    }

                    val youthList = if (academyTier == SquadTier.U21) userClub.academyU21 else userClub.academyU19
                    items(youthList, key = { it.id }) { p ->
                        Surface(
                            onClick = { inspected = Triple(p, 3, userClub) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                PlayerFaceAvatar(p.faceSeed, p.countryCode, userClub.primaryColor, userClub.secondaryColor, size = 40.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${p.position.code} • ${p.age}س • موهبة ${p.potential}", style = MaterialTheme.typography.labelSmall, color = TacticalSky)
                                }
                                TextButton(
                                    onClick = {
                                        onPromoteYouth(p.id, academyTier)
                                            .onSuccess(onShowMessage)
                                            .onFailure { onShowMessage(it.message.orEmpty()) }
                                    },
                                    colors = ButtonDefaults.textButtonColors(contentColor = PitchEmerald)
                                ) {
                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("تصعيد", fontWeight = FontWeight.Bold)
                                }
                                OvrBadge(ovr = p.overall)
                            }
                        }
                    }
                }
            }
        }
    }

    inspected?.let { (player, mode, club) ->
        when (mode) {
            0 -> {
                val asking = ((player.valueM * discount * 10f).roundToInt() / 10f).coerceAtLeast(0.5f)
                RivalNegotiationDialog(
                    player = player,
                    club = club,
                    askingPriceM = asking,
                    isWindowOpen = window.isOpen,
                    onBuy = { customBid -> onBuyPlayer(player, customBid).onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) } },
                    onPayReleaseClause = { onPayReleaseClause(player).onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) } },
                    onLoan = { onLoanInPlayer(player).onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) } },
                    onApproachPreContract = { onApproachPreContract(player).onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) } },
                    onDismiss = { inspected = null }
                )
            }
            2 -> {
                val livePlayer = userClub.squad.firstOrNull { it.id == player.id } ?: player
                OwnPlayerContractDialog(
                    player = livePlayer,
                    club = userClub,
                    onRenew = { w, y, c, b -> onRenewContract(livePlayer.id, w, y, c, b).onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) } },
                    onAssignRole = { role -> onAssignRole(livePlayer.id, role); onShowMessage("تم تعيين دور ${role.labelAr} لـ ${livePlayer.name}") },
                    onAssignInstruction = onAssignInstruction?.let { cb ->
                        { instr -> cb(livePlayer.id, instr); onShowMessage("تم تعيين تعليمة: ${instr.labelAr}") }
                    },
                    onSell = { onSellPlayer(livePlayer).onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) } },
                    onDismiss = { inspected = null }
                )
            }
            else -> {
                val actionLabel = if (mode == 1) "توقيع مجاني (لاعب حر)" else "تصعيد للفريق الأول"
                PlayerDetailDialog(
                    player = player,
                    clubName = club?.nameAr ?: "لاعب حر",
                    kitPrimary = club?.primaryColor ?: PitchEmerald,
                    kitSecondary = club?.secondaryColor ?: Color.White,
                    primaryActionLabel = actionLabel,
                    onPrimaryAction = {
                        val res = if (mode == 1) onSignFreeAgent(player) else onPromoteYouth(player.id, player.squadTier)
                        res.onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) }
                    },
                    onDismiss = { inspected = null }
                )
            }
        }
    }
}

@Composable
private fun PlayerMarketRow(
    player: Player,
    kitPrimary: Color,
    kitSecondary: Color,
    subtitle: String,
    priceLabel: String,
    priceColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerFaceAvatar(
                faceSeed = player.faceSeed,
                countryCode = player.countryCode,
                kitPrimary = kitPrimary,
                kitSecondary = kitSecondary,
                size = 42.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(player.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Column(horizontalAlignment = Alignment.End) {
                OvrBadge(ovr = player.overall)
                Spacer(modifier = Modifier.height(2.dp))
                Text(priceLabel, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold), color = priceColor)
            }
        }
    }
}

@Composable
private fun FacilityCard(
    icon: ImageVector,
    kind: FacilityKind,
    level: Int,
    onUpgrade: () -> Unit
) {
    val cost = kind.costForLevel(level)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = PitchEmerald, modifier = Modifier.size(26.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(kind.titleAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text(kind.descAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = "Lv.$level/5",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                    color = FloodlightGold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (level / 5f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = PitchEmerald,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (level < 5) {
                    Button(onClick = onUpgrade, colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald)) {
                        Text("تطوير €${cost.toInt()}M", color = StadiumNight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                } else {
                    Text("الحد الأقصى ✓", style = MaterialTheme.typography.labelMedium, color = FloodlightGold)
                }
            }
        }
    }
}
