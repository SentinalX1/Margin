package com.example.margin.ui.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.margin.AppContainer
import com.example.margin.data.repository.AppUpdateState
import com.example.margin.domain.model.TransactionItem
import com.example.margin.ui.components.InAppUpdateDialog
import com.example.margin.ui.components.MajorUpdateScreen
import kotlinx.coroutines.flow.first
import com.example.margin.ui.activity.ActivityScreen
import com.example.margin.ui.activity.ActivityViewModel
import com.example.margin.ui.activity.TransactionDetailSheet
import com.example.margin.ui.budgets.BudgetsScreen
import com.example.margin.ui.budgets.BudgetsViewModel
import com.example.margin.ui.calendar.CalendarScreen
import com.example.margin.ui.calendar.CalendarViewModel
import com.example.margin.ui.categories.CategoriesViewModel
import com.example.margin.ui.categories.ManageCategoriesScreen
import com.example.margin.ui.home.HomeScreen
import com.example.margin.ui.home.HomeViewModel
import com.example.margin.ui.recap.MarginRecapScreen
import com.example.margin.ui.recap.RecapViewModel
import com.example.margin.ui.reminders.RemindersScreen
import com.example.margin.ui.reminders.RemindersViewModel
import com.example.margin.ui.reports.ReportsScreen
import com.example.margin.ui.reports.ReportsViewModel
import com.example.margin.ui.settings.SettingsScreen
import com.example.margin.ui.settings.SettingsViewModel
import com.example.margin.ui.theme.LocalHazeState
import com.example.margin.ui.theme.MarginThemeTokens
import com.example.margin.ui.theme.marginGlass
import com.example.margin.ui.transaction.AddEditTransactionSheet
import com.example.margin.ui.transaction.TransactionSheetViewModel
import com.example.margin.ui.wallets.WalletDetailScreen
import com.example.margin.ui.wallets.WalletDetailViewModel
import com.example.margin.ui.wallets.WalletsScreen
import com.example.margin.ui.wallets.WalletsViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

private data class BottomNavItem(
    val label: String,
    val icon: ImageVector,
    val route: MarginRoute,
)

@Composable
fun MarginAppRoot(container: AppContainer) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val colors = MarginThemeTokens.colors
    val hazeState = remember { HazeState() }
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by container.preferencesRepository.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = com.example.margin.domain.model.UserPreferences(),
    )
    val updateState by container.appUpdateRepository.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        val currentPrefs = container.preferencesRepository.preferencesFlow.first()
        container.appUpdateRepository.checkForUpdate(
            silentIfOffline = true,
            preferences = currentPrefs,
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val topLevelItems = remember {
        listOf(
            BottomNavItem("Home", Icons.Rounded.Home, MarginRoute.Home),
            BottomNavItem("Activity", Icons.AutoMirrored.Rounded.ReceiptLong, MarginRoute.Activity),
            BottomNavItem("Calendar", Icons.Rounded.CalendarMonth, MarginRoute.Calendar),
            BottomNavItem("Budgets", Icons.Rounded.PieChart, MarginRoute.Budgets),
            BottomNavItem("Wallets", Icons.Rounded.AccountBalanceWallet, MarginRoute.Wallets),
        )
    }

    val isTopLevel = currentDestination?.let { dest ->
        dest.hasRoute<MarginRoute.Home>() ||
            dest.hasRoute<MarginRoute.Activity>() ||
            dest.hasRoute<MarginRoute.Calendar>() ||
            dest.hasRoute<MarginRoute.Budgets>() ||
            dest.hasRoute<MarginRoute.Wallets>()
    } ?: true

    val isFullScreenRecap = currentDestination?.hasRoute<MarginRoute.MarginRecap>() == true

    var showTransactionSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionItem?>(null) }
    var sheetInitialDate by remember { mutableStateOf(LocalDate.now()) }
    var detailTransaction by remember { mutableStateOf<TransactionItem?>(null) }

    val drawerExportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    container.csvExportRepository.writeCsvToUri(uri, preferences.currencyCode)
                }.onSuccess {
                    snackbarHostState.showSnackbar("CSV exported")
                }.onFailure {
                    snackbarHostState.showSnackbar("Export failed")
                }
            }
        }
    }

    fun navigateTopLevel(route: MarginRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openAddTransaction(date: LocalDate = LocalDate.now()) {
        editingTransaction = null
        sheetInitialDate = date
        showTransactionSheet = true
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isTopLevel && !isFullScreenRecap,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = colors.surface,
                drawerContentColor = colors.textPrimary,
                modifier = Modifier.width(296.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Margin",
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    Text(
                        text = "Personal finance tracker",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = colors.divider)
                    Spacer(Modifier.height(8.dp))

                    DrawerMenuItem("Reports", Icons.Rounded.BarChart) {
                        scope.launch { drawerState.close() }
                        navController.navigate(MarginRoute.Reports)
                    }
                    DrawerMenuItem("Reminders", Icons.Rounded.NotificationsNone) {
                        scope.launch { drawerState.close() }
                        navController.navigate(MarginRoute.Reminders)
                    }
                    DrawerMenuItem("Categories", Icons.Rounded.Category) {
                        scope.launch { drawerState.close() }
                        navController.navigate(MarginRoute.Categories)
                    }
                    DrawerMenuItem("Settings", Icons.Rounded.Settings) {
                        scope.launch { drawerState.close() }
                        navController.navigate(MarginRoute.Settings)
                    }
                    DrawerMenuItem("Export CSV", Icons.Rounded.FileDownload) {
                        scope.launch { drawerState.close() }
                        drawerExportCsvLauncher.launch("margin-transactions-${LocalDate.now()}.csv")
                    }
                }
            }
        },
    ) {
        CompositionLocalProvider(LocalHazeState provides hazeState) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background),
            ) {
                // Main navigation content blurred behind floating glass chrome
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .haze(state = hazeState),
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = MarginRoute.Home,
                        enterTransition = { EnterTransition.None },
                        exitTransition = { ExitTransition.None },
                    ) {
                        composable<MarginRoute.Home> {
                            val vm: HomeViewModel = viewModel(factory = HomeViewModel.Factory(container))
                            HomeScreen(
                                viewModel = vm,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onOpenWalletDetail = { id -> navController.navigate(MarginRoute.WalletDetail(id)) },
                                onOpenWalletsTab = { navigateTopLevel(MarginRoute.Wallets) },
                                onOpenRecap = { ym -> navController.navigate(MarginRoute.MarginRecap(ym.year, ym.monthValue)) },
                                onOpenReports = { navController.navigate(MarginRoute.Reports) },
                                onOpenReminders = { navController.navigate(MarginRoute.Reminders) },
                                onOpenActivityTab = { navigateTopLevel(MarginRoute.Activity) },
                                onOpenBudgetsTab = { navigateTopLevel(MarginRoute.Budgets) },
                                onSelectTransaction = { detailTransaction = it },
                                onOpenAddTransaction = { openAddTransaction() },
                            )
                        }

                        composable<MarginRoute.Activity> {
                            val vm: ActivityViewModel = viewModel(factory = ActivityViewModel.Factory(container))
                            ActivityScreen(
                                viewModel = vm,
                                onEditTransaction = { tx ->
                                    editingTransaction = tx
                                    showTransactionSheet = true
                                },
                                onOpenAddTransaction = { openAddTransaction() },
                            )
                        }

                        composable<MarginRoute.Calendar> {
                            val vm: CalendarViewModel = viewModel(factory = CalendarViewModel.Factory(container))
                            CalendarScreen(
                                viewModel = vm,
                                onSelectTransaction = { detailTransaction = it },
                                onAddTransactionForDate = { d -> openAddTransaction(d) },
                            )
                        }

                        composable<MarginRoute.Budgets> {
                            val vm: BudgetsViewModel = viewModel(factory = BudgetsViewModel.Factory(container))
                            BudgetsScreen(viewModel = vm)
                        }

                        composable<MarginRoute.Wallets> {
                            val vm: WalletsViewModel = viewModel(factory = WalletsViewModel.Factory(container))
                            WalletsScreen(
                                viewModel = vm,
                                onOpenWalletDetail = { id -> navController.navigate(MarginRoute.WalletDetail(id)) },
                            )
                        }

                        composable<MarginRoute.WalletDetail> { entry ->
                            val route = entry.toRoute<MarginRoute.WalletDetail>()
                            val vm: WalletDetailViewModel = viewModel(
                                key = "wallet_${route.walletId}",
                                factory = WalletDetailViewModel.Factory(route.walletId, container),
                            )
                            WalletDetailScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() },
                                onSelectTransaction = { detailTransaction = it },
                            )
                        }

                        composable<MarginRoute.Reports> {
                            val vm: ReportsViewModel = viewModel(factory = ReportsViewModel.Factory(container))
                            ReportsScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() },
                                onOpenRecap = { ym -> navController.navigate(MarginRoute.MarginRecap(ym.year, ym.monthValue)) },
                            )
                        }

                        composable<MarginRoute.Reminders> {
                            val vm: RemindersViewModel = viewModel(factory = RemindersViewModel.Factory(container))
                            RemindersScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable<MarginRoute.Categories> {
                            val vm: CategoriesViewModel = viewModel(factory = CategoriesViewModel.Factory(container))
                            ManageCategoriesScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable<MarginRoute.Settings> {
                            val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(container))
                            SettingsScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() },
                                onOpenCategories = { navController.navigate(MarginRoute.Categories) },
                                onOpenWallets = {
                                    navController.popBackStack(MarginRoute.Home, inclusive = false)
                                    navigateTopLevel(MarginRoute.Wallets)
                                },
                            )
                        }

                        composable<MarginRoute.MarginRecap> { entry ->
                            val route = entry.toRoute<MarginRoute.MarginRecap>()
                            val ym = YearMonth.of(route.year, route.month)
                            val vm: RecapViewModel = viewModel(
                                key = "recap_${route.year}_${route.month}",
                                factory = RecapViewModel.Factory(ym, container),
                            )
                            MarginRecapScreen(
                                viewModel = vm,
                                onClose = { navController.popBackStack() },
                            )
                        }
                    }
                }

                // Floating translucent bottom navigation + floating "+" button on top-level tabs
                if (isTopLevel) {
                    val navHaze = LocalHazeState.current
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val selectedIndex = topLevelItems.indexOfFirst { item ->
                            when (item.route) {
                                MarginRoute.Home -> currentDestination?.hasRoute<MarginRoute.Home>() == true
                                MarginRoute.Activity -> currentDestination?.hasRoute<MarginRoute.Activity>() == true
                                MarginRoute.Calendar -> currentDestination?.hasRoute<MarginRoute.Calendar>() == true
                                MarginRoute.Budgets -> currentDestination?.hasRoute<MarginRoute.Budgets>() == true
                                MarginRoute.Wallets -> currentDestination?.hasRoute<MarginRoute.Wallets>() == true
                                else -> false
                            }
                        }.coerceAtLeast(0)

                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .marginGlass(
                                    shape = RoundedCornerShape(24.dp),
                                    hazeState = navHaze,
                                )
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                        ) {
                            val slotWidth = maxWidth / topLevelItems.size
                            val indicatorOffset by animateDpAsState(
                                targetValue = slotWidth * selectedIndex,
                                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                                label = "navIndicatorSlide",
                            )

                            // Sliding rounded-square active tab indicator
                            Box(
                                modifier = Modifier
                                    .offset(x = indicatorOffset)
                                    .width(slotWidth)
                                    .fillMaxHeight()
                                    .padding(horizontal = 2.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.primary.copy(alpha = 0.16f))
                                    .border(
                                        width = 1.dp,
                                        color = colors.primary.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(14.dp),
                                    ),
                            )

                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                topLevelItems.forEachIndexed { index, item ->
                                    val selected = index == selectedIndex
                                    val contentTint by animateColorAsState(
                                        targetValue = if (selected) colors.primary else colors.textSecondary,
                                        animationSpec = tween(durationMillis = 220),
                                        label = "navItemTint",
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                            ) { navigateTopLevel(item.route) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Icon(
                                                imageVector = item.icon,
                                                contentDescription = item.label,
                                                tint = contentTint,
                                                modifier = Modifier.size(21.dp),
                                            )
                                            Text(
                                                text = item.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                ),
                                                color = contentTint,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Prominent floating "+" button
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .marginGlass(
                                    shape = CircleShape,
                                    hazeState = navHaze,
                                    tintColor = colors.primary.copy(alpha = 0.88f),
                                    borderColor = colors.glassBorder,
                                    highlightColor = Color.White.copy(alpha = 0.24f),
                                )
                                .clickable { openAddTransaction() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add transaction",
                                tint = colors.onPrimary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 92.dp),
                )
            }
        }
    }

    if (showTransactionSheet) {
        val sheetVm: TransactionSheetViewModel = viewModel(factory = TransactionSheetViewModel.Factory(container))
        AddEditTransactionSheet(
            viewModel = sheetVm,
            editingTransaction = editingTransaction,
            initialDate = sheetInitialDate,
            onDismiss = {
                showTransactionSheet = false
                editingTransaction = null
            },
            onCreateWalletRequested = {
                navigateTopLevel(MarginRoute.Wallets)
            },
        )
    }

    detailTransaction?.let { tx ->
        TransactionDetailSheet(
            transaction = tx,
            currencyCode = preferences.currencyCode,
            dateFormat = preferences.dateFormat,
            onDismiss = { detailTransaction = null },
            onEdit = {
                detailTransaction = null
                editingTransaction = tx
                showTransactionSheet = true
            },
            onDelete = {
                scope.launch {
                    container.transactionRepository.deleteTransaction(tx.id)
                    detailTransaction = null
                }
            },
        )
    }

    if (updateState != AppUpdateState.Idle && updateState != AppUpdateState.Checking) {
        val activeMajorRelease = when (val st = updateState) {
            is AppUpdateState.Available -> st.release.takeIf { it.isMajor }
            is AppUpdateState.Downloading -> st.release.takeIf { it.isMajor }
            is AppUpdateState.ReadyToInstall -> st.release.takeIf { it.isMajor }
            is AppUpdateState.Installing -> st.release.takeIf { it.isMajor }
            is AppUpdateState.Error -> st.failedRelease?.takeIf { it.isMajor }
            else -> null
        }

        if (activeMajorRelease != null) {
            MajorUpdateScreen(
                state = updateState,
                release = activeMajorRelease,
                updateRepository = container.appUpdateRepository,
                onDownload = { release ->
                    scope.launch { container.appUpdateRepository.downloadUpdate(release) }
                },
                onDismissForLater = { release ->
                    scope.launch {
                        container.preferencesRepository.dismissMajorUpdate(release.tagName)
                        container.appUpdateRepository.dismissDialogState()
                    }
                },
            )
        } else {
            InAppUpdateDialog(
                state = updateState,
                updateRepository = container.appUpdateRepository,
                onDownload = { release ->
                    scope.launch { container.appUpdateRepository.downloadUpdate(release) }
                },
                onDismiss = { container.appUpdateRepository.dismissDialogState() },
            )
        }
    }
}

@Composable
private fun DrawerMenuItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val colors = MarginThemeTokens.colors
    NavigationDrawerItem(
        label = { Text(label, style = MaterialTheme.typography.titleMedium) },
        icon = { Icon(icon, contentDescription = null) },
        selected = false,
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent,
            unselectedIconColor = colors.primary,
            unselectedTextColor = colors.textPrimary,
        ),
    )
}
