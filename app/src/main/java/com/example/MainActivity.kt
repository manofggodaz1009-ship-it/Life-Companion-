package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cloud.GoogleAuthHelper
import com.example.cloud.authStateFlow
import com.example.localization.LocalStrings
import com.example.localization.stringsFor
import com.example.security.SecurityLockGateScreen
import com.example.tools.ToolRegistry
import com.example.ui.screens.*
import com.example.ui.theme.LifeCompanionTheme
import com.example.ui.theme.LocalAppColors
import com.example.ui.tools.*
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private sealed class AppSubRoute {
    data object None : AppSubRoute()
    data class Tool(val toolId: Int) : AppSubRoute()
    data object Voice : AppSubRoute()
    data object CloudSync : AppSubRoute()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainViewModel: MainViewModel = viewModel()
            val settings by mainViewModel.settings.collectAsState()
            val statusMessage by mainViewModel.statusMessage.collectAsState()
            val favoriteIds by mainViewModel.favoriteToolIds.collectAsState()

            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember { CredentialManager.create(context) }

            val firebaseUser by Firebase.auth.authStateFlow().collectAsState(initial = Firebase.auth.currentUser)

            var showSplash by remember { mutableStateOf(true) }
            var offlineModeChosen by remember { mutableStateOf(false) }
            var showAuthModal by remember { mutableStateOf(false) }

            // App Lock & Per-Module Lock states
            var appUnlocked by remember { mutableStateOf(false) }
            var unlockedModuleKeys by remember { mutableStateOf(setOf<String>()) }
            var backgroundedAtMillis by remember { mutableLongStateOf(0L) }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, settings.appLockEnabled, settings.inactivityTimeoutSeconds) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> {
                            backgroundedAtMillis = System.currentTimeMillis()
                        }
                        Lifecycle.Event.ON_START -> {
                            if (settings.appLockEnabled && backgroundedAtMillis > 0L) {
                                val elapsedSec = (System.currentTimeMillis() - backgroundedAtMillis) / 1000L
                                if (elapsedSec >= settings.inactivityTimeoutSeconds) {
                                    appUnlocked = false
                                    unlockedModuleKeys = emptySet()
                                }
                            }
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            // Attempt silent Google Auto Sign-In once at launch
            LaunchedEffect(Unit) {
                GoogleAuthHelper.attemptAutoSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {},
                    onUnauthenticated = {},
                    scope = scope
                )
            }

            // 4 Main Tabs: 0 = HOME, 1 = TOOLS, 2 = E-BOOKS, 3 = PROFILE
            var selectedTab by remember { mutableIntStateOf(0) }
            var subRoute by remember { mutableStateOf<AppSubRoute>(AppSubRoute.None) }

            val snackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(statusMessage) {
                statusMessage?.let { msg ->
                    snackbarHostState.showSnackbar(msg)
                    mainViewModel.clearStatusMessage()
                }
            }

            LifeCompanionTheme(
                themeMode = settings.themeMode,
                colorTheme = settings.colorTheme,
                textScale = settings.textScale
            ) {
                CompositionLocalProvider(LocalStrings provides stringsFor(settings.language)) {
                    val colors = LocalAppColors.current
                    val strings = LocalStrings.current

                    val requiresGlobalAppLock = settings.appLockEnabled &&
                        (settings.hasConfiguredPin || settings.hasConfiguredPassword) &&
                        !appUnlocked

                    when {
                        showSplash -> {
                            SplashScreen(onFinished = { showSplash = false })
                        }

                        requiresGlobalAppLock -> {
                            SecurityLockGateScreen(
                                title = "LIFE COMPANION",
                                subtitle = strings.securityAndAppLock,
                                settings = settings,
                                onVerifyPin = { mainViewModel.settingsStore.verifyPin(it) },
                                onVerifyPassword = { mainViewModel.settingsStore.verifyPassword(it) },
                                onVerifyRecovery = { mainViewModel.settingsStore.verifyRecovery(it) },
                                onUnlockSuccess = {
                                    scope.launch { mainViewModel.settingsStore.resetFailedAttempts() }
                                    appUnlocked = true
                                },
                                onFailedAttempt = { mainViewModel.settingsStore.recordFailedAttempt() }
                            )
                        }

                        (firebaseUser == null && !offlineModeChosen) || showAuthModal -> {
                            AuthScreen(
                                onSignedIn = {
                                    showAuthModal = false
                                    offlineModeChosen = false
                                },
                                onContinueOffline = {
                                    showAuthModal = false
                                    offlineModeChosen = true
                                }
                            )
                        }

                        else -> {
                            // Scope active UI with key(firebaseUser?.uid) so switching/signing out resets session listeners
                            key(firebaseUser?.uid) {
                                when (val route = subRoute) {
                                    is AppSubRoute.Voice -> {
                                        BackHandler { subRoute = AppSubRoute.None }
                                        VoiceCommandScreen(
                                            viewModel = mainViewModel,
                                            onOpenTool = { toolId -> subRoute = AppSubRoute.Tool(toolId) },
                                            onSwitchTab = { tabIdx ->
                                                selectedTab = tabIdx.coerceIn(0, 3)
                                                subRoute = AppSubRoute.None
                                            },
                                            onBack = { subRoute = AppSubRoute.None }
                                        )
                                    }

                                    is AppSubRoute.CloudSync -> {
                                        BackHandler { subRoute = AppSubRoute.None }
                                        CloudSyncScreen(
                                            userId = firebaseUser?.uid,
                                            userDisplayName = firebaseUser?.displayName,
                                            userEmail = firebaseUser?.email,
                                            viewModel = mainViewModel,
                                            onSignedOut = {
                                                subRoute = AppSubRoute.None
                                                offlineModeChosen = true
                                            },
                                            onSignInCompleted = {
                                                offlineModeChosen = false
                                            },
                                            onBack = { subRoute = AppSubRoute.None }
                                        )
                                    }

                                    is AppSubRoute.Tool -> {
                                        BackHandler { subRoute = AppSubRoute.None }
                                        val toolId = route.toolId
                                        val toolDef = ToolRegistry.byId(toolId)
                                        val modLockKey = toolDef?.moduleLockKey
                                        val isModuleBlocked = settings.appLockEnabled &&
                                            modLockKey != null &&
                                            settings.lockedModules.contains(modLockKey) &&
                                            (settings.hasConfiguredPin || settings.hasConfiguredPassword) &&
                                            !unlockedModuleKeys.contains(modLockKey) &&
                                            toolId !in 171..175 // Vaults handle their own per-vault gate

                                        if (isModuleBlocked && modLockKey != null) {
                                            SecurityLockGateScreen(
                                                title = toolDef.title,
                                                subtitle = strings.securityAndAppLock,
                                                settings = settings,
                                                onVerifyPin = { mainViewModel.settingsStore.verifyPin(it) },
                                                onVerifyPassword = { mainViewModel.settingsStore.verifyPassword(it) },
                                                onVerifyRecovery = { mainViewModel.settingsStore.verifyRecovery(it) },
                                                onUnlockSuccess = {
                                                    scope.launch { mainViewModel.settingsStore.resetFailedAttempts() }
                                                    unlockedModuleKeys = unlockedModuleKeys + modLockKey
                                                },
                                                onFailedAttempt = { mainViewModel.settingsStore.recordFailedAttempt() },
                                                onCancel = { subRoute = AppSubRoute.None }
                                            )
                                        } else {
                                            ToolRouteHost(
                                                toolId = toolId,
                                                viewModel = mainViewModel,
                                                isFavorite = favoriteIds.contains(toolId),
                                                onToggleFavorite = { id -> mainViewModel.toggleFavoriteTool(id) },
                                                onOpenTool = { id ->
                                                    when (id) {
                                                        176 -> subRoute = AppSubRoute.Voice
                                                        177 -> subRoute = AppSubRoute.CloudSync
                                                        178 -> {
                                                            selectedTab = 2
                                                            subRoute = AppSubRoute.None
                                                        }
                                                        else -> subRoute = AppSubRoute.Tool(id)
                                                    }
                                                },
                                                onBack = { subRoute = AppSubRoute.None }
                                            )
                                        }
                                    }

                                    AppSubRoute.None -> {
                                        Scaffold(
                                            containerColor = colors.background,
                                            snackbarHost = { SnackbarHost(snackbarHostState) },
                                            bottomBar = {
                                                // Bottom Navigation Tabs: HOME, TOOLS, E-BOOKS, PROFILE
                                                NavigationBar(
                                                    containerColor = colors.cardBackground,
                                                    tonalElevation = 0.dp
                                                ) {
                                                    NavigationBarItem(
                                                        selected = selectedTab == 0,
                                                        onClick = { selectedTab = 0 },
                                                        icon = { Icon(Icons.Filled.Home, contentDescription = strings.tabHome) },
                                                        label = { Text(strings.tabHome, fontWeight = FontWeight.Bold, maxLines = 1) },
                                                        modifier = Modifier.testTag("nav_tab_home"),
                                                        colors = NavigationBarItemDefaults.colors(
                                                            selectedIconColor = colors.background,
                                                            selectedTextColor = colors.accent,
                                                            indicatorColor = colors.accent,
                                                            unselectedIconColor = colors.secondaryText,
                                                            unselectedTextColor = colors.secondaryText
                                                        )
                                                    )
                                                    NavigationBarItem(
                                                        selected = selectedTab == 1,
                                                        onClick = { selectedTab = 1 },
                                                        icon = { Icon(Icons.Filled.Build, contentDescription = strings.tabTools) },
                                                        label = { Text(strings.tabTools, fontWeight = FontWeight.Bold, maxLines = 1) },
                                                        modifier = Modifier.testTag("nav_tab_tools"),
                                                        colors = NavigationBarItemDefaults.colors(
                                                            selectedIconColor = colors.background,
                                                            selectedTextColor = colors.accent,
                                                            indicatorColor = colors.accent,
                                                            unselectedIconColor = colors.secondaryText,
                                                            unselectedTextColor = colors.secondaryText
                                                        )
                                                    )
                                                    NavigationBarItem(
                                                        selected = selectedTab == 2,
                                                        onClick = { selectedTab = 2 },
                                                        icon = { Icon(Icons.Filled.MenuBook, contentDescription = strings.tabEBooks) },
                                                        label = { Text(strings.tabEBooks, fontWeight = FontWeight.Bold, maxLines = 1) },
                                                        modifier = Modifier.testTag("nav_tab_ebooks"),
                                                        colors = NavigationBarItemDefaults.colors(
                                                            selectedIconColor = colors.background,
                                                            selectedTextColor = colors.accent,
                                                            indicatorColor = colors.accent,
                                                            unselectedIconColor = colors.secondaryText,
                                                            unselectedTextColor = colors.secondaryText
                                                        )
                                                    )
                                                    NavigationBarItem(
                                                        selected = selectedTab == 3,
                                                        onClick = { selectedTab = 3 },
                                                        icon = { Icon(Icons.Filled.Person, contentDescription = strings.tabProfile) },
                                                        label = { Text(strings.tabProfile, fontWeight = FontWeight.Bold, maxLines = 1) },
                                                        modifier = Modifier.testTag("nav_tab_profile"),
                                                        colors = NavigationBarItemDefaults.colors(
                                                            selectedIconColor = colors.background,
                                                            selectedTextColor = colors.accent,
                                                            indicatorColor = colors.accent,
                                                            unselectedIconColor = colors.secondaryText,
                                                            unselectedTextColor = colors.secondaryText
                                                        )
                                                    )
                                                }
                                            }
                                        ) { innerPadding ->
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(innerPadding)
                                            ) {
                                                when (selectedTab) {
                                                    0 -> HomeScreen(
                                                        viewModel = mainViewModel,
                                                        onOpenTool = { id ->
                                                            when (id) {
                                                                176 -> subRoute = AppSubRoute.Voice
                                                                177 -> subRoute = AppSubRoute.CloudSync
                                                                178 -> selectedTab = 2
                                                                else -> subRoute = AppSubRoute.Tool(id)
                                                            }
                                                        },
                                                        onOpenVoice = { subRoute = AppSubRoute.Voice },
                                                        onOpenCloudSync = { subRoute = AppSubRoute.CloudSync }
                                                    )
                                                    1 -> ToolsScreen(
                                                        viewModel = mainViewModel,
                                                        onOpenTool = { id ->
                                                            when (id) {
                                                                176 -> subRoute = AppSubRoute.Voice
                                                                177 -> subRoute = AppSubRoute.CloudSync
                                                                178 -> selectedTab = 2
                                                                else -> subRoute = AppSubRoute.Tool(id)
                                                            }
                                                        },
                                                        onOpenVoice = { subRoute = AppSubRoute.Voice },
                                                        onOpenCloudSync = { subRoute = AppSubRoute.CloudSync }
                                                    )
                                                    2 -> EBooksScreen(
                                                        viewModel = mainViewModel,
                                                        userId = firebaseUser?.uid,
                                                        userDisplayName = firebaseUser?.displayName,
                                                        onOpenAuth = { showAuthModal = true }
                                                    )
                                                    else -> ProfileScreen(
                                                        viewModel = mainViewModel,
                                                        signedInUserEmail = firebaseUser?.email ?: firebaseUser?.displayName,
                                                        onOpenCloudSync = { subRoute = AppSubRoute.CloudSync },
                                                        onOpenAuth = { showAuthModal = true }
                                                    )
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
        }
    }
}

@Composable
private fun ToolRouteHost(
    toolId: Int,
    viewModel: MainViewModel,
    isFavorite: Boolean,
    onToggleFavorite: (Int) -> Unit,
    onOpenTool: (Int) -> Unit,
    onBack: () -> Unit
) {
    when (toolId) {
        0 -> AdvancedCalculatorScreen(
            viewModel = viewModel,
            isFavorite = isFavorite,
            onToggleFavorite = { onToggleFavorite(0) },
            onBack = onBack
        )
        in 1..25 -> FinancialCalculatorsScreen(
            initialToolId = toolId,
            isFavorite = isFavorite,
            onToggleFavorite = { onToggleFavorite(toolId) },
            onBack = onBack
        )
        in 26..40 -> UnitConvertersScreen(
            initialToolId = toolId,
            isFavorite = isFavorite,
            onToggleFavorite = { onToggleFavorite(toolId) },
            onBack = onBack
        )
        in 41..54 -> DateTimeToolsScreen(
            initialToolId = toolId,
            viewModel = viewModel,
            isFavorite = isFavorite,
            onToggleFavorite = { onToggleFavorite(toolId) },
            onBack = onBack
        )
        in 55..70 -> TextDocToolsScreen(
            initialToolId = toolId,
            viewModel = viewModel,
            isFavorite = isFavorite,
            onToggleFavorite = { onToggleFavorite(toolId) },
            onBack = onBack
        )
        in 71..85 -> ContactManagerScreen(
            viewModel = viewModel,
            isFavorite = isFavorite,
            onToggleFavorite = { onToggleFavorite(toolId) },
            onBack = onBack
        )
        in 86..105 -> FileManagerScreen(
            viewModel = viewModel,
            isFavorite = isFavorite,
            onToggleFavorite = { onToggleFavorite(toolId) },
            onBack = onBack
        )
        in 106..123 -> PersonalOrganizerScreen(
            initialToolId = toolId,
            viewModel = viewModel,
            isFavorite = isFavorite,
            onToggleFavorite = { onToggleFavorite(toolId) },
            onBack = onBack
        )
        in 124..140 -> PersonalFinanceScreen(
            initialToolId = toolId,
            viewModel = viewModel,
            isFavorite = isFavorite,
            onToggleFavorite = { onToggleFavorite(toolId) },
            onBack = onBack
        )
        in 141..149 -> EmergencySafetyScreen(
            initialToolId = toolId,
            viewModel = viewModel,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onOpenTool = onOpenTool,
            onBack = onBack
        )
        in 150..170 -> UtilityToolsScreen(
            initialToolId = toolId,
            viewModel = viewModel,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onBack = onBack
        )
        in 171..175 -> PersonalWalletScreen(
            initialToolId = toolId,
            viewModel = viewModel,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onBack = onBack
        )
        in 179..184 -> ExtraFeaturesRouteHost(
            toolId = toolId,
            viewModel = viewModel,
            isFavorite = isFavorite,
            onToggleFavorite = { onToggleFavorite(toolId) },
            onBack = onBack
        )
        else -> AdvancedCalculatorScreen(
            viewModel = viewModel,
            isFavorite = isFavorite,
            onToggleFavorite = { onToggleFavorite(0) },
            onBack = onBack
        )
    }
}
