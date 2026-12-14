package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.signOut
import com.example.core.AppLang
import com.example.core.LocalAppLang
import com.example.core.LocalAppStrings
import com.example.model.ErpTab
import com.example.model.UserRole
import com.example.ui.components.EntityIsolationBar
import com.example.ui.screens.DashboardCimScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.HrScreen
import com.example.ui.screens.PurchasingMarketplacesScreen
import com.example.ui.screens.WarehouseScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainErpShell(
    viewModel: ErpViewModel,
    onSignedOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLang.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val workspaceState by viewModel.workspaceState.collectAsStateWithLifecycle()
    val activeRole by viewModel.activeRole.collectAsStateWithLifecycle()
    val selectedWarehouse by viewModel.selectedWarehouse.collectAsStateWithLifecycle()
    val selectedAccount by viewModel.selectedAccount.collectAsStateWithLifecycle()
    val consolidatedMode by viewModel.consolidatedAdminMode.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(ErpTab.DASHBOARD) }
    var showRoleDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val visibleTabs = remember(activeRole) {
        ErpTab.entries.filter { activeRole.canViewTab(it) }
    }
    LaunchedEffect(visibleTabs) {
        if (currentTab !in visibleTabs) {
            currentTab = visibleTabs.firstOrNull() ?: ErpTab.DASHBOARD
        }
    }

    if (currentTab != ErpTab.DASHBOARD) {
        BackHandler {
            currentTab = ErpTab.DASHBOARD
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = strings.appTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (lang == AppLang.AR) activeRole.nameAr else activeRole.nameEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        actions = {
                            FilledTonalButton(
                                onClick = {
                                    viewModel.setLanguage(if (lang == AppLang.AR) AppLang.EN else AppLang.AR)
                                },
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .testTag("language_toggle_button")
                            ) {
                                Icon(Icons.Default.Language, contentDescription = strings.switchLanguage, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(strings.switchLanguage, style = MaterialTheme.typography.labelMedium)
                            }
                            IconButton(
                                onClick = { showRoleDialog = true },
                                modifier = Modifier.testTag("role_switcher_button")
                            ) {
                                Icon(Icons.Default.AdminPanelSettings, contentDescription = strings.selectRole)
                            }
                            IconButton(
                                onClick = {
                                    signOut(credentialManager, scope, onSignOutComplete = onSignedOut)
                                },
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.signOut)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                    EntityIsolationBar(
                        selectedAccount = selectedAccount,
                        consolidatedMode = consolidatedMode,
                        activeRole = activeRole,
                        onSelectAccount = { viewModel.selectAccount(it) },
                        onToggleConsolidated = { viewModel.toggleConsolidatedAdminMode(it) }
                    )
                    HorizontalDivider()
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        visibleTabs.forEach { tab ->
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = { Icon(tabIcon(tab), contentDescription = tabLabel(tab, strings)) },
                                label = {
                                    Text(
                                        text = tabLabel(tab, strings),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        visibleTabs.forEach { tab ->
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = { Icon(tabIcon(tab), contentDescription = tabLabel(tab, strings)) },
                                label = { Text(tabLabel(tab, strings), maxLines = 1) },
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxSize()
                    ) {
                        when (val state = workspaceState) {
                            is UiState.Loading -> {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CircularProgressIndicator()
                                    Spacer(Modifier.size(12.dp))
                                    Text(strings.loadingText)
                                }
                            }

                            is UiState.Error -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = state.message,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }

                            is UiState.Success -> {
                                val data = state.data
                                when (currentTab) {
                                    ErpTab.DASHBOARD -> DashboardCimScreen(
                                        data = data,
                                        selectedAccount = selectedAccount,
                                        consolidatedMode = consolidatedMode,
                                        isBusy = isBusy,
                                        onSeedBaseline = { viewModel.seedBaseline(strings.seedingDone) },
                                        onAddCrm = { cat, title, channel, prio, valEgp, act ->
                                            viewModel.addCrmRecord(cat, title, channel, selectedAccount, prio, valEgp, act, strings.save)
                                        },
                                        onAdvanceCrmStatus = { id, next ->
                                            viewModel.advanceCrmStatus(id, next, strings.save)
                                        }
                                    )

                                    ErpTab.WAREHOUSE -> WarehouseScreen(
                                        data = data,
                                        selectedAccount = selectedAccount,
                                        consolidatedMode = consolidatedMode,
                                        onAddSku = { sku, ar, en, fam, qty, minT, cost, amz, noon, jum, asin ->
                                            viewModel.addSku(
                                                sku, ar, en, fam, selectedAccount, qty, minT,
                                                cost, amz, noon, jum, asin, strings.save
                                            )
                                        },
                                        onReconcileCount = { item, newQty, align ->
                                            viewModel.reconcilePhysicalCount(item, newQty, align, strings.save)
                                        },
                                        onRecordMovement = { item, type, qty, retClass, ref, platform, who ->
                                            viewModel.recordMovement(
                                                item, type, qty, retClass, ref, platform, who, strings.save
                                            )
                                        }
                                    )

                                    ErpTab.FINANCE -> FinanceScreen(
                                        data = data,
                                        selectedAccount = selectedAccount,
                                        consolidatedMode = consolidatedMode,
                                        onAddCustodyEntry = { type, cat, title, amt, outbound, applyFee, ref, note, date ->
                                            viewModel.recordCustody(
                                                selectedAccount, type, cat, title, amt, outbound,
                                                applyFee, ref, note, date, strings.save
                                            )
                                        }
                                    )

                                    ErpTab.PURCHASING -> PurchasingMarketplacesScreen(
                                        data = data,
                                        selectedAccount = selectedAccount,
                                        consolidatedMode = consolidatedMode,
                                        onAddSupplier = { ar, en, req, paid, terms, phone ->
                                            viewModel.addSupplier(ar, en, selectedAccount, req, paid, terms, phone, strings.save)
                                        },
                                        onCreatePo = { sup, poNo, tot, paid, method, ref, inc ->
                                            viewModel.createPurchaseOrder(sup, poNo, tot, paid, method, ref, inc, strings.save)
                                        },
                                        onSyncLiveOrder = { plat, item, ref, sku, title, amt, qty, ret ->
                                            viewModel.syncMarketplaceOrder(
                                                plat, selectedAccount, item, ref, sku, title, amt, qty, ret, strings.save
                                            )
                                        }
                                    )

                                    ErpTab.HR -> HrScreen(
                                        data = data,
                                        selectedWarehouse = selectedWarehouse,
                                        consolidatedMode = consolidatedMode,
                                        onAddEmployee = { ar, en, lvl, jAr, jEn, wh, base, kpi ->
                                            viewModel.addEmployee(ar, en, lvl, jAr, jEn, wh, base, kpi, strings.save)
                                        },
                                        onLogAttendance = { emp, date, inT, outT, st ->
                                            viewModel.logAttendance(emp, date, inT, outT, st, strings.save)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRoleDialog) {
        AlertDialog(
            onDismissRequest = { showRoleDialog = false },
            title = { Text(strings.selectRole) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    UserRole.entries.forEach { role ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = activeRole == role,
                                onClick = {
                                    viewModel.setRole(role)
                                    showRoleDialog = false
                                }
                            )
                            Text(
                                text = "${role.code} — ${if (lang == AppLang.AR) role.nameAr else role.nameEn}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRoleDialog = false }) { Text(strings.close) }
            }
        )
    }
}

private fun tabIcon(tab: ErpTab) = when (tab) {
    ErpTab.DASHBOARD -> Icons.Default.Dashboard
    ErpTab.WAREHOUSE -> Icons.Default.Inventory2
    ErpTab.FINANCE -> Icons.Default.AccountBalanceWallet
    ErpTab.PURCHASING -> Icons.Default.Storefront
    ErpTab.HR -> Icons.Default.Groups
}

private fun tabLabel(tab: ErpTab, strings: com.example.core.ErpStrings) = when (tab) {
    ErpTab.DASHBOARD -> strings.tabDashboard
    ErpTab.WAREHOUSE -> strings.tabWarehouse
    ErpTab.FINANCE -> strings.tabFinance
    ErpTab.PURCHASING -> strings.tabPurchasing
    ErpTab.HR -> strings.tabHr
}
