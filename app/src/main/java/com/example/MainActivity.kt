package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.i18n.AppStringsProvider
import com.example.core.i18n.LocalAppStrings
import com.example.data.ai.configureAppCheck
import com.example.ui.components.LocalHeroImageUrls
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val HEROES = "heroes"
    const val HERO_DETAIL = "hero_detail/{heroId}"
    const val OPTIMIZER = "optimizer"
    const val EQUIPMENT = "equipment"
    const val BUILDS = "builds"
    const val ARTIFACTS = "artifacts"
    const val META = "meta"
    const val SIMULATOR = "simulator"
    const val ACCOUNT_MANAGER = "account_manager"
    const val SETTINGS = "settings"

    fun heroDetail(heroId: String) = "hero_detail/$heroId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val heroImageMap by viewModel.heroImageMap.collectAsStateWithLifecycle()
            val strings = remember(prefs.language) { AppStringsProvider.get(prefs.language) }

            CompositionLocalProvider(
                LocalAppStrings provides strings,
                LocalHeroImageUrls provides heroImageMap
            ) {
                EpicSevenOptimizerTheme(accentTheme = prefs.accentTheme) {
                    EpicSevenOptimizerApp(viewModel = viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpicSevenOptimizerApp(viewModel: MainViewModel) {
    val strings = LocalAppStrings.current
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val gear by viewModel.gearList.collectAsStateWithLifecycle()
    val heroes by viewModel.accountHeroes.collectAsStateWithLifecycle()
    val catalogHeroes by viewModel.catalogHeroes.collectAsStateWithLifecycle()
    val isSyncingHeroes by viewModel.isSyncingHeroes.collectAsStateWithLifecycle()
    val builds by viewModel.savedBuilds.collectAsStateWithLifecycle()
    val history by viewModel.optimizationHistory.collectAsStateWithLifecycle()
    val insights by viewModel.smartInsights.collectAsStateWithLifecycle()
    val analyses by viewModel.gearAnalyses.collectAsStateWithLifecycle()
    val optConfig by viewModel.optimizerConfig.collectAsStateWithLifecycle()
    val optProgress by viewModel.optimizerProgress.collectAsStateWithLifecycle()
    val batchStatus by viewModel.batchOptimizeStatus.collectAsStateWithLifecycle()
    val buildAiState by viewModel.buildAiState.collectAsStateWithLifecycle()
    val gearScanState by viewModel.gearScanState.collectAsStateWithLifecycle()
    val simulatorState by viewModel.simulatorState.collectAsStateWithLifecycle()
    val comparisonPair by viewModel.comparisonPair.collectAsStateWithLifecycle()
    val importResult by viewModel.importResult.collectAsStateWithLifecycle()

    var optimizerStartInAi by remember { mutableStateOf(false) }
    var buildsStartInCompare by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val activeProfile = profiles.find { it.id == prefs.activeProfileId }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val topLevelRoutes = setOf(Routes.HOME, Routes.HEROES, Routes.OPTIMIZER, Routes.EQUIPMENT, Routes.BUILDS)
    val showChrome = currentRoute in topLevelRoutes

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = E7BgSecondary,
                drawerContentColor = E7TextPrimary
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("EPIC SEVEN", style = MaterialTheme.typography.headlineSmall, color = E7Gold)
                    Text("Ultimate Optimizer", style = MaterialTheme.typography.bodySmall, color = E7TechBlue)
                }
                HorizontalDivider(color = E7BorderSubtle)
                Spacer(Modifier.height(8.dp))
                val secondaryItems = listOf(
                    Triple(Routes.ARTIFACTS, strings.artifactsTitle, Icons.Filled.AutoFixHigh),
                    Triple(Routes.META, strings.metaTitle, Icons.Filled.Leaderboard),
                    Triple(Routes.SIMULATOR, strings.simulatorTitle, Icons.Filled.Science),
                    Triple(Routes.ACCOUNT_MANAGER, strings.accountManagerTitle, Icons.Filled.ManageAccounts),
                    Triple(Routes.SETTINGS, strings.settingsTitle, Icons.Filled.Settings)
                )
                secondaryItems.forEach { (route, label, icon) ->
                    NavigationDrawerItem(
                        label = { Text(label) },
                        selected = currentRoute == route,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(route) { launchSingleTop = true }
                        },
                        icon = { Icon(icon, null) },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding).testTag("drawer_$route")
                    )
                }
            }
        }
    ) {
        Scaffold(
            containerColor = E7BgPrimary,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (showChrome) {
                    TopAppBar(
                        title = {
                            Text(
                                text = when (currentRoute) {
                                    Routes.HOME -> "E7 Ultimate Optimizer"
                                    Routes.HEROES -> strings.tabHeroes
                                    Routes.OPTIMIZER -> strings.tabOptimizer
                                    Routes.EQUIPMENT -> strings.tabEquipment
                                    Routes.BUILDS -> strings.tabBuilds
                                    else -> "E7 Optimizer"
                                },
                                style = MaterialTheme.typography.headlineSmall,
                                color = E7Gold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("open_secondary_menu")
                            ) {
                                Icon(Icons.Filled.Menu, contentDescription = "Menu", tint = E7TextPrimary)
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showGlobalSearch = true },
                                modifier = Modifier.testTag("global_search_button")
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = "Global Search", tint = E7TechBlue)
                            }
                            IconButton(
                                onClick = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } }
                            ) {
                                Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = E7TextSecondary)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = E7BgSecondary)
                    )
                }
            },
            bottomBar = {
                if (showChrome) {
                    NavigationBar(
                        containerColor = E7BgSecondary,
                        contentColor = E7TextPrimary
                    ) {
                        val tabs = listOf(
                            Triple(Routes.HOME, strings.tabHome, Icons.Filled.Home),
                            Triple(Routes.HEROES, strings.tabHeroes, Icons.Filled.Groups),
                            Triple(Routes.OPTIMIZER, strings.tabOptimizer, Icons.Filled.Tune),
                            Triple(Routes.EQUIPMENT, strings.tabEquipment, Icons.Filled.Shield),
                            Triple(Routes.BUILDS, strings.tabBuilds, Icons.Filled.Bookmarks)
                        )
                        tabs.forEach { (route, label, icon) ->
                            val selected = currentRoute == route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (route == Routes.OPTIMIZER) optimizerStartInAi = false
                                    if (route == Routes.BUILDS) buildsStartInCompare = false
                                    navController.navigate(route) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("nav_$route"),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = E7TechBlue,
                                    selectedTextColor = E7TechBlue,
                                    indicatorColor = E7TechBlue.copy(alpha = 0.16f),
                                    unselectedIconColor = E7TextSecondary,
                                    unselectedTextColor = E7TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
            ) {
                composable(Routes.HOME) {
                    DashboardScreen(
                        activeProfile = activeProfile,
                        heroes = heroes,
                        gear = gear,
                        builds = builds,
                        history = history,
                        insights = insights,
                        batchStatus = batchStatus,
                        onDismissBatchStatus = viewModel::clearBatchStatus,
                        onQuickOptimizeHero = { heroId ->
                            if (heroId != null) viewModel.selectHeroForOptimizer(heroId)
                            optimizerStartInAi = false
                            navController.navigate(Routes.OPTIMIZER) { launchSingleTop = true }
                        },
                        onQuickOptimizeAll = { viewModel.optimizeAllAccountHeroes() },
                        onQuickAnalyzeGear = {
                            navController.navigate(Routes.EQUIPMENT) { launchSingleTop = true }
                        },
                        onQuickCompareBuilds = {
                            buildsStartInCompare = true
                            navController.navigate(Routes.BUILDS) { launchSingleTop = true }
                        },
                        onQuickHeroDatabase = {
                            navController.navigate(Routes.HEROES) { launchSingleTop = true }
                        },
                        onQuickSimulateGear = {
                            navController.navigate(Routes.SIMULATOR) { launchSingleTop = true }
                        },
                        onOpenAccountManager = {
                            navController.navigate(Routes.ACCOUNT_MANAGER) { launchSingleTop = true }
                        }
                    )
                }

                composable(Routes.HEROES) {
                    HeroesScreen(
                        catalogHeroes = catalogHeroes,
                        accountHeroes = heroes,
                        allGear = gear,
                        isSyncingHeroes = isSyncingHeroes,
                        onRefreshCatalog = viewModel::refreshHeroCatalog,
                        onSelectHero = { heroId ->
                            navController.navigate(Routes.heroDetail(heroId))
                        },
                        onToggleFavorite = viewModel::toggleHeroFavorite,
                        onRegisterHero = viewModel::registerHero
                    )
                }

                composable(
                    route = Routes.HERO_DETAIL,
                    arguments = listOf(navArgument("heroId") { type = NavType.StringType })
                ) { backStack ->
                    val heroId = backStack.arguments?.getString("heroId") ?: return@composable
                    val accountHero = heroes.find { it.heroCatalogId == heroId }
                    val equippedGear = gear.filter { it.equippedHeroId == heroId }
                    HeroDetailScreen(
                        heroId = heroId,
                        accountHero = accountHero,
                        equippedGear = equippedGear,
                        onBack = { navController.popBackStack() },
                        onOptimizeHero = { id ->
                            viewModel.selectHeroForOptimizer(id)
                            optimizerStartInAi = false
                            navController.navigate(Routes.OPTIMIZER) { launchSingleTop = true }
                        },
                        onBuildAiHero = { id ->
                            viewModel.selectHeroForOptimizer(id)
                            optimizerStartInAi = true
                            navController.navigate(Routes.OPTIMIZER) { launchSingleTop = true }
                        },
                        onSimulateHero = { id ->
                            viewModel.loadSimulatorForHero(id)
                            navController.navigate(Routes.SIMULATOR) { launchSingleTop = true }
                        },
                        onRegisterHero = viewModel::registerHero,
                        onUpdateArtifact = viewModel::updateHeroArtifact
                    )
                }

                composable(Routes.OPTIMIZER) {
                    OptimizerScreen(
                        catalogHeroes = catalogHeroes,
                        config = optConfig,
                        progress = optProgress,
                        buildAiState = buildAiState,
                        allGear = gear,
                        initialAiMode = optimizerStartInAi,
                        onUpdateConfig = viewModel::updateOptimizerConfig,
                        onSelectHero = viewModel::selectHeroForOptimizer,
                        onStartOptimization = viewModel::startOptimization,
                        onCancelOptimization = viewModel::cancelOptimization,
                        onSaveResult = { name, res ->
                            viewModel.saveOptimizationResultAsBuild(
                                name = name,
                                heroCatalogId = optConfig.heroCatalogId,
                                result = res,
                                objective = optConfig.objective,
                                artifactId = optConfig.artifactId,
                                artifactLevel = optConfig.artifactLevel
                            )
                        },
                        onEquipResult = { map ->
                            viewModel.equipOptimizationResult(optConfig.heroCatalogId, map)
                        },
                        onCompareResult = { res ->
                            viewModel.compareOptimizationWithCurrent(optConfig.heroCatalogId, res)
                            buildsStartInCompare = true
                            navController.navigate(Routes.BUILDS) { launchSingleTop = true }
                        },
                        onRunBuildAi = viewModel::runBuildAi,
                        onEquipAiBuild = viewModel::equipOptimizationResult
                    )
                }

                composable(Routes.EQUIPMENT) {
                    EquipmentScreen(
                        catalogHeroes = catalogHeroes,
                        analyses = analyses,
                        gearScanState = gearScanState,
                        onScanGearFromUri = viewModel::scanGearFromUri,
                        onResetGearScan = viewModel::resetGearScan,
                        onToggleLock = viewModel::toggleGearLock,
                        onSaveGearPiece = viewModel::saveGearPiece,
                        onDeleteGearPieces = viewModel::deleteGearPieces
                    )
                }

                composable(Routes.BUILDS) {
                    BuildsScreen(
                        builds = builds,
                        comparisonPair = comparisonPair,
                        initialCompareTab = buildsStartInCompare,
                        onDuplicateBuild = viewModel::duplicateBuild,
                        onUpdateBuild = viewModel::saveOrUpdateBuild,
                        onDeleteBuild = viewModel::deleteBuild,
                        onSetComparisonPair = viewModel::setComparisonBuilds
                    )
                }

                composable(Routes.ARTIFACTS) {
                    ArtifactsScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.META) {
                    MetaAnalyzerScreen(
                        onBack = { navController.popBackStack() },
                        onSelectHero = { heroId -> navController.navigate(Routes.heroDetail(heroId)) }
                    )
                }

                composable(Routes.SIMULATOR) {
                    SimulatorScreen(
                        catalogHeroes = catalogHeroes,
                        simState = simulatorState,
                        allGear = gear,
                        onBack = { navController.popBackStack() },
                        onSelectHero = viewModel::loadSimulatorForHero,
                        onUpdatePiece = viewModel::updateSimulatorPiece,
                        onUpdateArtifact = viewModel::updateSimulatorArtifact,
                        onReset = viewModel::resetSimulator
                    )
                }

                composable(Routes.ACCOUNT_MANAGER) {
                    AccountManagerScreen(
                        profiles = profiles,
                        activeProfileId = prefs.activeProfileId,
                        importResult = importResult,
                        onBack = { navController.popBackStack() },
                        onSelectProfile = viewModel::setActiveProfile,
                        onCreateProfile = viewModel::createProfile,
                        onDeleteProfile = viewModel::deleteProfile,
                        onImportJson = viewModel::importJson,
                        onExportJson = viewModel::exportActiveProfileJson,
                        onClearImportResult = viewModel::clearImportResult,
                        onOpenGearScanner = {
                            navController.navigate(Routes.EQUIPMENT) { launchSingleTop = true }
                        }
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        prefs = prefs,
                        onBack = { navController.popBackStack() },
                        onSelectLanguage = viewModel::setLanguage,
                        onSelectTheme = viewModel::setAccentTheme,
                        onToggleNotifications = viewModel::setNotificationsEnabled,
                        onReplayTutorial = {
                            viewModel.setOnboardingCompleted(false)
                        }
                    )
                }
            }
        }
    }

    if (showGlobalSearch) {
        GlobalSearchDialog(
            catalogHeroes = catalogHeroes,
            gear = gear,
            builds = builds,
            onDismiss = { showGlobalSearch = false },
            onSelectHero = { heroId ->
                navController.navigate(Routes.heroDetail(heroId))
            }
        )
    }

    if (!prefs.onboardingCompleted) {
        OnboardingTutorialDialog(
            onFinish = { viewModel.setOnboardingCompleted(true) }
        )
    }
}
