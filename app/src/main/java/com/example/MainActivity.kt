package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.ThemeMode
import com.example.ui.ExportFormat
import com.example.ui.MainViewModel
import com.example.ui.screens.ExplorerScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.theme.DataForgeTheme

const val ROUTE_OVERVIEW = "overview"
const val ROUTE_STATS = "stats"
const val ROUTE_EXPLORER = "explorer"
const val ROUTE_REPORT = "report"

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val destinations = listOf(
    NavDestination(ROUTE_OVERVIEW, R.string.nav_overview, Icons.Rounded.Analytics, Icons.Outlined.Analytics, "nav_overview"),
    NavDestination(ROUTE_STATS, R.string.nav_stats, Icons.Rounded.QueryStats, Icons.Outlined.QueryStats, "nav_stats"),
    NavDestination(ROUTE_EXPLORER, R.string.nav_explorer, Icons.Rounded.TableChart, Icons.Outlined.TableChart, "nav_explorer"),
    NavDestination(ROUTE_REPORT, R.string.nav_report, Icons.Rounded.Description, Icons.Outlined.Description, "nav_report")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            DataForgeTheme(themeMode = themeMode) {
                DataForgeApp(viewModel = viewModel, themeMode = themeMode)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataForgeApp(
    viewModel: MainViewModel,
    themeMode: ThemeMode
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedRow by viewModel.selectedRowForSheet.collectAsStateWithLifecycle()
    val sqlQuery by viewModel.sqlQuery.collectAsStateWithLifecycle()
    val sqlResult by viewModel.sqlResult.collectAsStateWithLifecycle()
    val sqlError by viewModel.sqlError.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_OVERVIEW
    val snackbarHostState = remember { SnackbarHostState() }

    val systemDark = isSystemInDarkTheme()
    val isDarkActive = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    var pendingExportFormat by remember { mutableStateOf<ExportFormat?>(null) }
    var pendingExportContent by remember { mutableStateOf<String?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importFromUri(uri)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val format = pendingExportFormat
        val content = pendingExportContent
        pendingExportFormat = null
        pendingExportContent = null
        if (uri != null && format != null && content != null) {
            viewModel.writeExportToUri(uri, content, format)
        }
    }

    val launchImport = {
        importLauncher.launch(
            arrayOf(
                "text/csv",
                "text/comma-separated-values",
                "text/plain",
                "application/json",
                "*/*"
            )
        )
    }

    val launchExport: (ExportFormat) -> Unit = { format ->
        pendingExportFormat = format
        pendingExportContent = viewModel.buildExportContent(format, isDarkActive)
        exportLauncher.launch(viewModel.suggestedExportFileName(format))
    }

    LaunchedEffect(uiState.statusMessage, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    destinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTo(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes)
                                )
                            },
                            label = { Text(stringResource(dest.labelRes)) },
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.app_name),
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        actions = {
                            IconButton(
                                onClick = launchImport,
                                modifier = Modifier.testTag("topbar_import_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FileOpen,
                                    contentDescription = stringResource(R.string.action_import)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.toggleTheme(isDarkActive) },
                                modifier = Modifier.testTag("topbar_theme_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isDarkActive) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = stringResource(R.string.action_toggle_theme)
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (uiState.isLoading) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_OVERVIEW
                    ) {
                        composable(ROUTE_OVERVIEW) {
                            OverviewScreen(
                                state = uiState,
                                onSelectGroup = viewModel::selectGroupColumn,
                                onSelectMetric = viewModel::selectMetricColumn,
                                onImportClick = launchImport,
                                onResetSample = viewModel::resetToSampleDataset
                            )
                        }
                        composable(ROUTE_STATS) {
                            StatisticsScreen(state = uiState)
                        }
                        composable(ROUTE_EXPLORER) {
                            ExplorerScreen(
                                state = uiState,
                                selectedRow = selectedRow,
                                sqlQuery = sqlQuery,
                                sqlResult = sqlResult,
                                sqlError = sqlError,
                                onSearchChange = viewModel::updateSearch,
                                onSortColumn = viewModel::toggleSort,
                                onPrevPage = viewModel::prevPage,
                                onNextPage = viewModel::nextPage,
                                onRowClick = viewModel::openRowSheet,
                                onDismissRowSheet = viewModel::closeRowSheet,
                                onSqlQueryChange = viewModel::updateSqlQuery,
                                onRunSql = viewModel::runSqlQuery
                            )
                        }
                        composable(ROUTE_REPORT) {
                            ReportScreen(
                                state = uiState,
                                isDarkTheme = isDarkActive,
                                onExport = launchExport
                            )
                        }
                    }
                }
            }
        }
    }
}
