package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.screens.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArturPosApp(viewModel: ArturPosViewModel) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(ui.toastMessage) {
        val msg = ui.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        viewModel.clearToast()
    }

    ArturPosTheme(darkTheme = ui.state.config.darkMode) {
        if (ui.isLoading) {
            Box(modifier = Modifier.fillMaxSize().background(Navy950), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Cyan500)
            }
            return@ArturPosTheme
        }

        if (viewModel.isLicenseLocked()) {
            LicenseLockScreen(license = ui.state.license, onUnlock = { viewModel.activateLicense(it) })
            return@ArturPosTheme
        }

        if (ui.currentUser == null) {
            Box {
                LoginScreen(
                    license = ui.state.license,
                    users = ui.state.users,
                    onLogin = { u, p -> viewModel.login(u, p) }
                )
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp)
                )
            }
            return@ArturPosTheme
        }

        val drawerState = rememberDrawerState(DrawerValue.Closed)
        val scope = rememberCoroutineScope()
        val allowedDestinations = remember(ui.currentUser, ui.state.permissions) {
            AppNavDestination.entries.filter { viewModel.hasPerm(it.permKey) }
        }
        val activeShift = ui.state.shifts.firstOrNull { it.status == "OPEN" }

        BackHandler(enabled = drawerState.isOpen || ui.showAiSheet || ui.currentRoute != AppNavDestination.POS) {
            when {
                drawerState.isOpen -> scope.launch { drawerState.close() }
                ui.showAiSheet -> viewModel.toggleAiSheet(false)
                ui.currentRoute != AppNavDestination.POS -> viewModel.navigate(AppNavDestination.POS)
            }
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = Navy900,
                    drawerContentColor = Color.White,
                    modifier = Modifier.width(280.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                        // Drawer brand header
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0D1430))
                                    .border(1.dp, Cyan500.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.artur_pos_icon),
                                    contentDescription = stringResource(R.string.cd_app_logo),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Artur POS", fontWeight = FontWeight.Black, color = Color.White)
                                Text(
                                    ui.state.config.storeName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate300,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        HorizontalDivider(color = Slate800)

                        LazyColumn(
                            modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(allowedDestinations) { dest ->
                                val active = ui.currentRoute == dest
                                val badgeCount = when (dest) {
                                    AppNavDestination.KDS -> ui.state.kdsOrders.count { it.status != "SELESAI" }
                                    AppNavDestination.TABLES -> ui.state.tables.count { it.status != "KOSONG" }
                                    AppNavDestination.TRANSACTIONS -> ui.state.heldBills.size
                                    else -> 0
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) Cyan500 else Color.Transparent)
                                        .clickable {
                                            viewModel.navigate(dest)
                                            scope.launch { drawerState.close() }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = navIcon(dest),
                                        contentDescription = null,
                                        tint = if (active) Navy950 else Slate300,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        dest.label,
                                        color = if (active) Navy950 else Slate200,
                                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (badgeCount > 0) {
                                        Surface(
                                            color = if (active) Navy950 else Cyan500,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                "$badgeCount",
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (active) Cyan400 else Navy950
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = Slate800)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ui.currentUser?.name ?: "", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(ui.currentUser?.role ?: "", color = Cyan400, style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = { viewModel.logout() }) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = stringResource(R.string.cd_logout), tint = Rose500)
                            }
                        }
                    }
                }
            }
        ) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        navigationIcon = {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("nav_drawer_button")
                            ) {
                                Icon(Icons.Filled.Menu, contentDescription = stringResource(R.string.cd_menu))
                            }
                        },
                        title = {
                            Column {
                                Text(ui.currentRoute.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${ui.state.config.businessMode} • ${if (activeShift != null) "Shift #${activeShift.shiftNumber}" else "Shift Tutup"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (activeShift != null) Emerald600 else Amber600
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = { viewModel.toggleDarkMode() }) {
                                Icon(
                                    imageVector = if (ui.state.config.darkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                    contentDescription = stringResource(R.string.cd_toggle_theme)
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    // Quick primary bottom bar for core cashier workflows
                    val primaryTabs = listOf(
                        AppNavDestination.POS,
                        AppNavDestination.TABLES,
                        AppNavDestination.KDS,
                        AppNavDestination.TRANSACTIONS,
                        AppNavDestination.REPORTS
                    ).filter { viewModel.hasPerm(it.permKey) }

                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        primaryTabs.forEach { dest ->
                            val selected = ui.currentRoute == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigate(dest) },
                                icon = { Icon(navIcon(dest), contentDescription = dest.label) },
                                label = {
                                    Text(
                                        when (dest) {
                                            AppNavDestination.POS -> "Kasir"
                                            AppNavDestination.TABLES -> "Meja"
                                            AppNavDestination.KDS -> "KDS"
                                            AppNavDestination.TRANSACTIONS -> "Riwayat"
                                            else -> "Laporan"
                                        },
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                },
                floatingActionButton = {
                    ExtendedFloatingActionButton(
                        onClick = { viewModel.toggleAiSheet(true) },
                        containerColor = Navy900,
                        contentColor = Cyan400,
                        icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                        text = { Text("Bantuan AI", fontWeight = FontWeight.ExtraBold) },
                        modifier = Modifier.testTag("ai_assistant_fab")
                    )
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    when (ui.currentRoute) {
                        AppNavDestination.POS -> PosScreen(ui, viewModel)
                        AppNavDestination.TABLES -> TablesScreen(ui, viewModel)
                        AppNavDestination.KDS -> KdsScreen(ui, viewModel)
                        AppNavDestination.TRANSACTIONS -> TransactionsScreen(ui, viewModel)
                        AppNavDestination.PRODUCTS -> ProductsBomScreen(ui, viewModel)
                        AppNavDestination.INVENTORY -> InventoryScreen(ui, viewModel)
                        AppNavDestination.CRM -> CrmScreen(ui, viewModel)
                        AppNavDestination.SHIFT -> ShiftScreen(ui, viewModel)
                        AppNavDestination.ACCOUNTING -> AccountingScreen(ui, viewModel)
                        AppNavDestination.REPORTS -> ReportsScreen(ui, viewModel)
                        AppNavDestination.ATTENDANCE -> AttendanceScreen(ui, viewModel)
                        AppNavDestination.USERS -> UsersRbacScreen(ui, viewModel)
                        AppNavDestination.SETTINGS -> SettingsScreen(ui, viewModel)
                    }
                }
            }
        }

        if (ui.showReceiptDialog && ui.lastCompletedReceipt != null) {
            ThermalReceiptDialog(
                transaction = ui.lastCompletedReceipt!!,
                config = ui.state.config,
                autoPrintOnOpen = ui.shouldAutoPrintReceipt,
                onAutoPrintConsumed = { viewModel.consumeAutoPrintReceipt() },
                onToast = { viewModel.showToast(it) },
                onDismiss = { viewModel.dismissReceiptDialog() }
            )
        }

        if (ui.showAiSheet) {
            AiAssistantSheet(ui, viewModel)
        }
    }
}

private fun navIcon(dest: AppNavDestination): ImageVector = when (dest) {
    AppNavDestination.POS -> Icons.Filled.PointOfSale
    AppNavDestination.TABLES -> Icons.Filled.TableRestaurant
    AppNavDestination.KDS -> Icons.Filled.Kitchen
    AppNavDestination.TRANSACTIONS -> Icons.Filled.ReceiptLong
    AppNavDestination.PRODUCTS -> Icons.Filled.Inventory2
    AppNavDestination.INVENTORY -> Icons.Filled.Warehouse
    AppNavDestination.CRM -> Icons.Filled.CardGiftcard
    AppNavDestination.SHIFT -> Icons.Filled.Schedule
    AppNavDestination.ACCOUNTING -> Icons.Filled.AccountBalance
    AppNavDestination.REPORTS -> Icons.Filled.BarChart
    AppNavDestination.ATTENDANCE -> Icons.Filled.Badge
    AppNavDestination.USERS -> Icons.Filled.AdminPanelSettings
    AppNavDestination.SETTINGS -> Icons.Filled.Settings
}
