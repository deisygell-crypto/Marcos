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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Stadium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.sm27.data.WorldCatalog
import com.example.sm27.model.Club
import com.example.sm27.model.LeagueRegion
import com.example.sm27.ui.components.ClubCrestBadge
import com.example.sm27.ui.components.OvrBadge
import com.example.ui.theme.FloodlightGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumNight

@Composable
fun ClubSelectionScreen(
    clubs: List<Club>,
    onStartCareer: (managerName: String, clubId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedRegion by remember { mutableStateOf(LeagueRegion.ALL) }
    var selectedLeagueId by remember { mutableStateOf<String?>(null) }
    var clubSearch by remember { mutableStateOf("") }
    val filteredLeagues = remember(selectedRegion) {
        if (selectedRegion == LeagueRegion.ALL) WorldCatalog.leagues
        else WorldCatalog.leagues.filter { it.region == selectedRegion }
    }
    val filteredClubs = remember(clubs, selectedRegion, selectedLeagueId, clubSearch) {
        val lgIds = filteredLeagues.map { it.id }.toSet()
        val q = clubSearch.trim()
        clubs.filter { c ->
            val inLeague = (selectedLeagueId == null && c.leagueId in lgIds) || c.leagueId == selectedLeagueId
            val matchesQuery = q.isEmpty() || c.nameAr.contains(q, true) || c.leagueName.contains(q, true) || c.shortCode.contains(q, true)
            inLeague && matchesQuery
        }
    }
    var selectedClubId by remember { mutableStateOf(clubs.firstOrNull()?.id.orEmpty()) }
    val defaultManager = stringResource(R.string.manager_name_default)
    var managerName by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Cinematic Stadium Hero
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_sm27_stadium_hero),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0x33071015), Color(0x99071015), StadiumNight)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_sm27_launcher_src),
                        contentDescription = null,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "SM27 WORLD",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = PitchEmerald
                        )
                        Text(
                            text = "${WorldCatalog.leagues.size} دورياً حقيقياً • ${clubs.size} نادياً • 16 منتخباً • أكاديميات U19/U21",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD5E3E8)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = managerName,
                onValueChange = { managerName = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manager_name_input"),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                label = { Text(stringResource(R.string.manager_name_label)) },
                placeholder = { Text("مثال: أحمد / Pep / عدنان درجال") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PitchEmerald,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )

            OutlinedTextField(
                value = clubSearch,
                onValueChange = { clubSearch = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("club_search_input"),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                placeholder = { Text("ابحث عن نادٍ أو دوري...") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PitchEmerald,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )

            // Region Filter
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LeagueRegion.entries.forEach { reg ->
                    FilterChip(
                        selected = selectedRegion == reg,
                        onClick = {
                            selectedRegion = reg
                            selectedLeagueId = null
                        },
                        label = { Text(reg.labelAr) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = PitchEmerald
                        )
                    )
                }
            }

            // Specific League Filter
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedLeagueId == null,
                    onClick = { selectedLeagueId = null },
                    label = { Text("كل الدوريات (${filteredLeagues.size})") }
                )
                filteredLeagues.forEach { lg ->
                    FilterChip(
                        selected = selectedLeagueId == lg.id,
                        onClick = { selectedLeagueId = lg.id },
                        label = { Text(lg.nameAr) }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filteredClubs, key = { it.id }) { club ->
                val selected = club.id == selectedClubId
                Surface(
                    onClick = { selectedClubId = club.id },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("select_club_${club.id}"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) PitchEmerald else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClubCrestBadge(club = club, size = 44.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(club.nameAr, style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.width(8.dp))
                                OvrBadge(ovr = club.averageOvr)
                            }
                            Text(
                                text = club.leagueName,
                                style = MaterialTheme.typography.labelSmall,
                                color = PitchEmerald
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Stadium, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(club.stadiumName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "€${club.budgetM.toInt()}M",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                                color = FloodlightGold
                            )
                            if (selected) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = PitchEmerald, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Button(
                onClick = {
                    val chosen = filteredClubs.firstOrNull { it.id == selectedClubId }?.id
                        ?: filteredClubs.firstOrNull()?.id ?: selectedClubId
                    onStartCareer(managerName.trim().ifBlank { defaultManager }, chosen)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .height(52.dp)
                    .testTag("start_career_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald)
            ) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = StadiumNight)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.start_career_cta),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = StadiumNight
                )
            }
        }
    }
}
