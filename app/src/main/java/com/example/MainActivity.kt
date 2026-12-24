package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sm27.data.CareerRepository
import com.example.sm27.data.Sm27Database
import com.example.sm27.ui.Sm27ViewModel
import com.example.sm27.ui.screens.CareerScreen
import com.example.sm27.ui.screens.ClubSelectionScreen
import com.example.sm27.ui.screens.HubScreen
import com.example.sm27.ui.screens.LeagueScreen
import com.example.sm27.ui.screens.LiveMatchScreen
import com.example.sm27.ui.screens.MarketScreen
import com.example.sm27.ui.screens.TacticsScreen
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.Sm27Theme
import kotlinx.coroutines.launch

enum class Sm27Tab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HUB(R.string.nav_hub, Icons.Filled.Home, Icons.Outlined.Home, "nav_hub"),
    TACTICS(R.string.nav_tactics, Icons.Filled.GridView, Icons.Outlined.GridView, "nav_tactics"),
    MARKET(R.string.nav_market, Icons.Filled.Storefront, Icons.Outlined.Storefront, "nav_market"),
    LEAGUE(R.string.nav_league, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_league"),
    CAREER(R.string.nav_career, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_career")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = Sm27Database.getInstance(applicationContext)
        val careerRepo = CareerRepository(db.dao(), applicationContext)
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(Sm27ViewModel::class.java)) {
                    return Sm27ViewModel(careerRepo) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }

        setContent {
            val vm: Sm27ViewModel = viewModel(factory = factory)
            Sm27Theme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Sm27AppShell(viewModel = vm)
                }
            }
        }
    }
}

@Composable
private fun Sm27AppShell(viewModel: Sm27ViewModel) {
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val career by viewModel.career.collectAsStateWithLifecycle()
    val liveMatch by viewModel.liveMatch.collectAsStateWithLifecycle()
    val matchSpeed by viewModel.matchSpeed.collectAsStateWithLifecycle()
    val clubs by viewModel.availableClubs.collectAsStateWithLifecycle()
    val saveSlots by viewModel.saveSlots.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(Sm27Tab.HUB) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = PitchEmerald)
        }
        return
    }

    val activeCareer = career
    if (activeCareer == null) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            ClubSelectionScreen(
                clubs = clubs,
                onStartCareer = { name, clubId ->
                    viewModel.startNewCareer(name, clubId)
                },
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    // Immersive Full-Screen Live Match
    val activeMatch = liveMatch
    if (activeMatch != null) {
        BackHandler { viewModel.toggleMatchPause() }
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            LiveMatchScreen(
                match = activeMatch,
                userClub = viewModel.activeUserClubForLiveMatch(activeCareer.userClub),
                speed = matchSpeed,
                autoSkipGoalReplay = activeCareer.autoSkipGoalReplay,
                autoSkipVarReplay = activeCareer.autoSkipVarReplay,
                onSetSpeed = viewModel::setMatchSpeed,
                onTogglePause = viewModel::toggleMatchPause,
                onSkipMatch = viewModel::skipCurrentLiveMatch,
                onToggleGoalReplay = viewModel::setAutoSkipGoalReplay,
                onToggleVarReplay = viewModel::setAutoSkipVarReplay,
                onResolveVarNow = viewModel::resolveActiveVarNow,
                onDismissGoalReplay = viewModel::dismissGoalReplay,
                onTriggerShout = viewModel::triggerShout,
                onUpdateLiveTactics = viewModel::updateLiveTactics,
                onMakeSub = viewModel::makeLiveSubstitution,
                onSelectHalfTimeTalk = viewModel::applyHalfTimeTalk,
                onResumeSecondHalf = viewModel::resumeSecondHalf,
                onFinishMatch = viewModel::finishLiveMatchAndAdvance,
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    BackHandler(enabled = currentTab != Sm27Tab.HUB) {
        currentTab = Sm27Tab.HUB
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        Sm27Tab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets(0))
                    ) {
                        Sm27Tab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        Sm27Tab.HUB -> HubScreen(
                            career = activeCareer,
                            onPlayNextMatch = { viewModel.startNextMatch() },
                            onQuickSkipNextMatch = { viewModel.quickSkipNextMatch() },
                            onRunTraining = { focus -> showMessage(viewModel.runDailyTraining(focus)) },
                            onStartNextSeason = { viewModel.startNextSeason() },
                            onNavigateTactics = { currentTab = Sm27Tab.TACTICS },
                            onNavigateMarket = { currentTab = Sm27Tab.MARKET },
                            onNavigateLeague = { currentTab = Sm27Tab.LEAGUE },
                            onNavigateCareer = { currentTab = Sm27Tab.CAREER },
                            onQuickSave = { viewModel.saveToSlot(1, showMessage) },
                            onRespondUnion = { accept -> showMessage(viewModel.respondToUnionDemand(accept)) }
                        )
                        Sm27Tab.TACTICS -> TacticsScreen(
                            club = activeCareer.userClub,
                            lastTrainingNote = activeCareer.lastTrainingNote,
                            onUpdateTactics = viewModel::updateUserTactics,
                            onApplyPreset = { preset ->
                                viewModel.applyManagerPreset(preset)
                                showMessage("تم تطبيق تكتيك ${preset.coachNameAr} (${preset.styleTitleAr})!")
                            },
                            onRunTraining = { focus -> showMessage(viewModel.runDailyTraining(focus)) },
                            onSwapPlayers = viewModel::swapPlayers,
                            onMoveSlot = viewModel::updateCustomSlotPosition,
                            onAddArrow = viewModel::addRunArrow,
                            onUndoArrow = viewModel::undoRunArrow,
                            onClearDrawings = viewModel::clearTacticalDrawings,
                            onAssignRole = viewModel::setPlayerTacticalRole,
                            onAssignInstruction = viewModel::setPlayerInstruction,
                            savedTactics = activeCareer.savedTactics,
                            onSaveCustomTactic = viewModel::saveCustomTactic,
                            onLoadCustomTactic = viewModel::loadCustomTactic,
                            onDeleteCustomTactic = { id ->
                                viewModel.deleteCustomTactic(id)
                                showMessage("تم حذف الخطة المحفوظة")
                            },
                            onRenewContract = viewModel::renewPlayerContract,
                            onPromoteYouth = viewModel::promoteAcademyPlayer,
                            onShowMessage = showMessage
                        )
                        Sm27Tab.MARKET -> MarketScreen(
                            career = activeCareer,
                            onBuyPlayer = viewModel::buyPlayer,
                            onPayReleaseClause = viewModel::payReleaseClause,
                            onLoanInPlayer = viewModel::loanInPlayer,
                            onApproachPreContract = viewModel::approachPreContract,
                            onRenewContract = viewModel::renewPlayerContract,
                            onAssignRole = viewModel::setPlayerTacticalRole,
                            onAssignInstruction = viewModel::setPlayerInstruction,
                            onRespondOffer = viewModel::respondToIncomingOffer,
                            onSignFreeAgent = viewModel::signFreeAgent,
                            onSellPlayer = viewModel::sellPlayer,
                            onPromoteYouth = viewModel::promoteAcademyPlayer,
                            onScoutProspect = viewModel::scoutNewProspect,
                            onUpgradeFacility = viewModel::upgradeFacility,
                            onShowMessage = showMessage
                        )
                        Sm27Tab.LEAGUE -> LeagueScreen(
                            career = activeCareer,
                            onPlayCupMatch = viewModel::startCupMatch,
                            onPlayInternational = viewModel::startInternationalMatch
                        )
                        Sm27Tab.CAREER -> CareerScreen(
                            career = activeCareer,
                            saveSlots = saveSlots,
                            matchSpeed = matchSpeed,
                            onSetMatchSpeed = viewModel::setMatchSpeed,
                            onToggleGoalReplay = viewModel::setAutoSkipGoalReplay,
                            onToggleVarReplay = viewModel::setAutoSkipVarReplay,
                            onSaveSlot = { slot -> viewModel.saveToSlot(slot, showMessage) },
                            onLoadSlot = { slot -> viewModel.loadFromSlot(slot, showMessage) },
                            onDeleteSlot = { slot -> viewModel.deleteSaveSlot(slot, showMessage) },
                            onAcceptJobOffer = viewModel::acceptJobOffer,
                            onRejectJobOffer = viewModel::rejectJobOffer,
                            onRequestJobOffer = { showMessage(viewModel.requestJobOffers()) },
                            onShowMessage = showMessage,
                            onResetCareer = {
                                currentTab = Sm27Tab.HUB
                                viewModel.resetCareer()
                            }
                        )
                    }
                }
            }
        }
    }
}
