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
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.data.ai.OfuqAiRepository
import com.example.data.local.OfuqDatabase
import com.example.data.local.OfuqLocalRepository
import com.example.data.settings.UserSettingsRepository
import com.example.ui.chat.ChatScreen
import com.example.ui.chat.ChatViewModel
import com.example.ui.code.CodeStudioScreen
import com.example.ui.code.CodeStudioViewModel
import com.example.ui.images.ImageStudioScreen
import com.example.ui.images.ImageStudioViewModel
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsViewModel
import com.example.ui.theme.OfuqTheme
import kotlinx.coroutines.launch

enum class OfuqTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    CHAT(R.string.nav_chat, Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chat"),
    CODE(R.string.nav_code, Icons.Filled.Code, Icons.Outlined.Code, "nav_code"),
    IMAGES(R.string.nav_images, Icons.Filled.Brush, Icons.Outlined.Brush, "nav_images"),
    SETTINGS(R.string.nav_settings, Icons.Filled.Tune, Icons.Outlined.Tune, "nav_settings")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val db = OfuqDatabase.getInstance(applicationContext)
        val localRepo = OfuqLocalRepository(db.ofuqDao())
        val settingsRepo = UserSettingsRepository(applicationContext)
        val aiRepo = OfuqAiRepository()

        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return when {
                    modelClass.isAssignableFrom(ChatViewModel::class.java) ->
                        ChatViewModel(application, localRepo, settingsRepo, aiRepo) as T
                    modelClass.isAssignableFrom(CodeStudioViewModel::class.java) ->
                        CodeStudioViewModel(aiRepo, localRepo, settingsRepo) as T
                    modelClass.isAssignableFrom(ImageStudioViewModel::class.java) ->
                        ImageStudioViewModel(application, aiRepo, localRepo, settingsRepo) as T
                    modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                        SettingsViewModel(application, settingsRepo, localRepo, aiRepo) as T
                    else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
        }

        setContent {
            val settingsViewModel: SettingsViewModel = viewModel(factory = factory)
            val chatViewModel: ChatViewModel = viewModel(factory = factory)
            val codeViewModel: CodeStudioViewModel = viewModel(factory = factory)
            val imageViewModel: ImageStudioViewModel = viewModel(factory = factory)

            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()

            OfuqTheme(themeMode = settings.themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    OfuqAppShell(
                        chatViewModel = chatViewModel,
                        codeViewModel = codeViewModel,
                        imageViewModel = imageViewModel,
                        settingsViewModel = settingsViewModel
                    )
                }
            }
        }
    }
}

@Composable
private fun OfuqAppShell(
    chatViewModel: ChatViewModel,
    codeViewModel: CodeStudioViewModel,
    imageViewModel: ImageStudioViewModel,
    settingsViewModel: SettingsViewModel
) {
    var currentTab by rememberSaveable { mutableStateOf(OfuqTab.CHAT) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val showToast: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back from secondary tabs returns to Chat
    BackHandler(enabled = currentTab != OfuqTab.CHAT) {
        currentTab = OfuqTab.CHAT
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        OfuqTab.entries.forEach { tab ->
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
                                label = { Text(stringResource(tab.labelRes)) }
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
                        OfuqTab.entries.forEach { tab ->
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
                        OfuqTab.CHAT -> ChatScreen(
                            viewModel = chatViewModel,
                            onShowMessage = showToast,
                            onNavigateToCode = { currentTab = OfuqTab.CODE },
                            onNavigateToImages = { currentTab = OfuqTab.IMAGES }
                        )
                        OfuqTab.CODE -> CodeStudioScreen(
                            viewModel = codeViewModel,
                            onShowMessage = showToast
                        )
                        OfuqTab.IMAGES -> ImageStudioScreen(
                            viewModel = imageViewModel,
                            onShowMessage = showToast
                        )
                        OfuqTab.SETTINGS -> SettingsScreen(
                            viewModel = settingsViewModel,
                            onShowMessage = showToast
                        )
                    }
                }
            }
        }
    }
}
