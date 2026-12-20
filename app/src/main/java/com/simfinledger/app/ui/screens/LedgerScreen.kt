package com.simfinledger.app.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.simfinledger.app.data.local.AccountEntity
import com.simfinledger.app.data.local.MoneyUtils
import com.simfinledger.app.data.local.SyncWarningEntity
import com.simfinledger.app.data.local.TransactionEntity
import com.simfinledger.app.data.repository.DemoDataGenerator
import com.simfinledger.app.data.security.SyncSettings
import com.simfinledger.app.ui.CurrencyCashFlow
import com.simfinledger.app.ui.CurrencyTotal
import com.simfinledger.app.ui.FlowFilter
import com.simfinledger.app.ui.FormatUtils
import com.simfinledger.app.ui.InstitutionGroup
import com.simfinledger.app.ui.LedgerTab
import com.simfinledger.app.ui.LedgerUiState
import com.simfinledger.app.ui.PendingFilter
import com.simfinledger.app.ui.TransactionGroup
import com.simfinledger.app.ui.components.TransactionDetailSheet
import com.simfinledger.app.ui.theme.SimFinLedgerTheme
import com.simfinledger.app.ui.theme.SimFinTheme
import com.simfinledger.app.ui.theme.tabular
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerScreen(
    uiState: LedgerUiState,
    onRefresh: () -> Unit,
    onSelectTab: (LedgerTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectAccountFilter: (String?) -> Unit,
    onOpenAccountTransactions: (String) -> Unit,
    onSelectPendingFilter: (PendingFilter) -> Unit,
    onSelectFlowFilter: (FlowFilter) -> Unit,
    onClearFilters: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    onDismissTransactionDetail: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissSettings: () -> Unit,
    onUpdateSyncWindow: (Int) -> Unit,
    onUpdateIncludePending: (Boolean) -> Unit,
    onDisconnect: () -> Unit,
    onConsumeSnackbar: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onConsumeSnackbar()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "SimFin Ledger",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (uiState.syncSettings.isDemoMode) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "DEMO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                        Text(
                            text = FormatUtils.formatRelativeTime(uiState.syncSettings.lastSyncEpochMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onRefresh,
                        enabled = !uiState.isRefreshing
                    ) {
                        if (uiState.isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh transactions"
                            )
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings"
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                NavigationBarItem(
                    selected = uiState.selectedTab == LedgerTab.TRANSACTIONS,
                    onClick = { onSelectTab(LedgerTab.TRANSACTIONS) },
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null
                        )
                    },
                    label = { Text("Transactions") }
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == LedgerTab.ACCOUNTS,
                    onClick = { onSelectTab(LedgerTab.ACCOUNTS) },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null
                        )
                    },
                    label = { Text("Accounts") }
                )
            }
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiState.selectedTab) {
                LedgerTab.TRANSACTIONS -> TransactionsTabContent(
                    uiState = uiState,
                    onSearchChange = onSearchChange,
                    onSelectAccountFilter = onSelectAccountFilter,
                    onSelectPendingFilter = onSelectPendingFilter,
                    onSelectFlowFilter = onSelectFlowFilter,
                    onClearFilters = onClearFilters,
                    onTransactionClick = onTransactionClick,
                    onRefresh = onRefresh
                )

                LedgerTab.ACCOUNTS -> AccountsTabContent(
                    currencyTotals = uiState.currencyTotals,
                    institutionGroups = uiState.institutionGroups,
                    warnings = uiState.warnings,
                    syncSettings = uiState.syncSettings,
                    onAccountClick = onOpenAccountTransactions
                )
            }
        }
    }

    if (uiState.selectedTransaction != null) {
        TransactionDetailSheet(
            transaction = uiState.selectedTransaction,
            onDismiss = onDismissTransactionDetail
        )
    }

    if (uiState.showSettings) {
        SettingsSheet(
            settings = uiState.syncSettings,
            isRefreshing = uiState.isRefreshing,
            onUpdateSyncWindow = onUpdateSyncWindow,
            onUpdateIncludePending = onUpdateIncludePending,
            onRefreshNow = onRefresh,
            onDisconnect = onDisconnect,
            onDismiss = onDismissSettings
        )
    }
}

@Composable
private fun TransactionsTabContent(
    uiState: LedgerUiState,
    onSearchChange: (String) -> Unit,
    onSelectAccountFilter: (String?) -> Unit,
    onSelectPendingFilter: (PendingFilter) -> Unit,
    onSelectFlowFilter: (FlowFilter) -> Unit,
    onClearFilters: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    onRefresh: () -> Unit
) {
    val hasActiveFilters = uiState.searchQuery.isNotBlank() ||
        uiState.selectedAccountId != null ||
        uiState.pendingFilter != PendingFilter.ALL ||
        uiState.flowFilter != FlowFilter.ALL

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (uiState.warnings.isNotEmpty() || (!uiState.syncSettings.isDemoMode && uiState.syncSettings.dailyRefreshCount >= 20)) {
            item(key = "notices") {
                NoticesBlock(
                    warnings = uiState.warnings,
                    syncSettings = uiState.syncSettings
                )
            }
        }

        if (uiState.periodCashFlow.isNotEmpty()) {
            item(key = "cashflow_summary") {
                CashFlowSummaryCard(
                    cashFlows = uiState.periodCashFlow,
                    transactionCount = uiState.filteredTransactionCount,
                    windowDays = uiState.syncSettings.syncWindowDays
                )
            }
        }

        item(key = "search_bar") {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search merchant, memo, or account") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search"
                            )
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
        }

        item(key = "filter_chips") {
            FilterChipsRow(
                accounts = uiState.accounts,
                selectedAccountId = uiState.selectedAccountId,
                pendingFilter = uiState.pendingFilter,
                flowFilter = uiState.flowFilter,
                hasActiveFilters = hasActiveFilters,
                onSelectAccount = onSelectAccountFilter,
                onSelectPending = onSelectPendingFilter,
                onSelectFlow = onSelectFlowFilter,
                onClearFilters = onClearFilters
            )
        }

        if (uiState.transactionGroups.isEmpty()) {
            item(key = "empty_state") {
                EmptyTransactionsCard(
                    hasAnyTransactions = uiState.allTransactionCount > 0,
                    hasActiveFilters = hasActiveFilters,
                    onClearFilters = onClearFilters,
                    onRefresh = onRefresh
                )
            }
        } else {
            uiState.transactionGroups.forEach { group ->
                item(key = "header_${group.label}_${group.isPendingGroup}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = group.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (group.isPendingGroup) {
                                SimFinTheme.extendedColors.pendingText
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "${group.items.size} item${if (group.items.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(
                    items = group.items,
                    key = { "${it.accountId}::${it.id}" }
                ) { transaction ->
                    TransactionRowCard(
                        transaction = transaction,
                        onClick = { onTransactionClick(transaction) }
                    )
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CashFlowSummaryCard(
    cashFlows: List<CurrencyCashFlow>,
    transactionCount: Int,
    windowDays: Int
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Summary ($transactionCount txns)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Last $windowDays days",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            cashFlows.forEach { flow ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Inflow",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = MoneyUtils.formatCurrency(flow.inflow, flow.currency, showPlusForPositive = true),
                            style = MaterialTheme.typography.titleMedium.tabular(),
                            color = SimFinTheme.extendedColors.positiveAmount
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Spending",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = MoneyUtils.formatCurrency(flow.outflow.negate(), flow.currency),
                            style = MaterialTheme.typography.titleMedium.tabular(),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipsRow(
    accounts: List<AccountEntity>,
    selectedAccountId: String?,
    pendingFilter: PendingFilter,
    flowFilter: FlowFilter,
    hasActiveFilters: Boolean,
    onSelectAccount: (String?) -> Unit,
    onSelectPending: (PendingFilter) -> Unit,
    onSelectFlow: (FlowFilter) -> Unit,
    onClearFilters: () -> Unit
) {
    var accountMenuExpanded by remember { mutableStateOf(false) }
    val selectedAccountName = accounts.firstOrNull { it.id == selectedAccountId }?.name

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (accounts.isNotEmpty()) {
            Box {
                FilterChip(
                    selected = selectedAccountId != null,
                    onClick = { accountMenuExpanded = true },
                    label = {
                        Text(
                            text = selectedAccountName ?: "All accounts",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                DropdownMenu(
                    expanded = accountMenuExpanded,
                    onDismissRequest = { accountMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("All accounts") },
                        onClick = {
                            accountMenuExpanded = false
                            onSelectAccount(null)
                        }
                    )
                    accounts.forEach { account ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(account.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = account.orgName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            onClick = {
                                accountMenuExpanded = false
                                onSelectAccount(account.id)
                            }
                        )
                    }
                }
            }
        }

        FilterChip(
            selected = pendingFilter == PendingFilter.PENDING,
            onClick = {
                onSelectPending(
                    if (pendingFilter == PendingFilter.PENDING) PendingFilter.ALL else PendingFilter.PENDING
                )
            },
            label = { Text("Pending") }
        )
        FilterChip(
            selected = pendingFilter == PendingFilter.POSTED,
            onClick = {
                onSelectPending(
                    if (pendingFilter == PendingFilter.POSTED) PendingFilter.ALL else PendingFilter.POSTED
                )
            },
            label = { Text("Posted") }
        )
        FilterChip(
            selected = flowFilter == FlowFilter.EXPENSES,
            onClick = {
                onSelectFlow(
                    if (flowFilter == FlowFilter.EXPENSES) FlowFilter.ALL else FlowFilter.EXPENSES
                )
            },
            label = { Text("Spending") }
        )
        FilterChip(
            selected = flowFilter == FlowFilter.INCOME,
            onClick = {
                onSelectFlow(
                    if (flowFilter == FlowFilter.INCOME) FlowFilter.ALL else FlowFilter.INCOME
                )
            },
            label = { Text("Income") }
        )

        if (hasActiveFilters) {
            TextButton(onClick = onClearFilters) {
                Icon(
                    imageVector = Icons.Rounded.FilterListOff,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset")
            }
        }
    }
}

@Composable
private fun TransactionRowCard(
    transaction: TransactionEntity,
    onClick: () -> Unit
) {
    val isInflow = transaction.isInflow
    val iconContainer = if (isInflow) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val iconTint = if (isInflow) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val amountColor = if (isInflow) {
        SimFinTheme.extendedColors.positiveAmount
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isInflow) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = transaction.payee ?: transaction.description,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (transaction.isPending) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(SimFinTheme.extendedColors.pendingBg)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "Pending",
                                style = MaterialTheme.typography.labelSmall,
                                color = SimFinTheme.extendedColors.pendingText
                            )
                        }
                    }
                    Text(
                        text = transaction.accountName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = MoneyUtils.formatCurrency(
                    amount = transaction.amount,
                    currencyCode = transaction.currency,
                    showPlusForPositive = true
                ),
                style = MaterialTheme.typography.titleSmall.tabular(),
                fontWeight = FontWeight.SemiBold,
                color = amountColor
            )
        }
    }
}

@Composable
private fun AccountsTabContent(
    currencyTotals: List<CurrencyTotal>,
    institutionGroups: List<InstitutionGroup>,
    warnings: List<SyncWarningEntity>,
    syncSettings: SyncSettings,
    onAccountClick: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (warnings.isNotEmpty() || (!syncSettings.isDemoMode && syncSettings.dailyRefreshCount >= 20)) {
            item(key = "acct_notices") {
                NoticesBlock(warnings = warnings, syncSettings = syncSettings)
            }
        }

        if (currencyTotals.isNotEmpty()) {
            item(key = "net_balance_card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (currencyTotals.size == 1) "Total Balance" else "Total Balances",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                        currencyTotals.forEach { total ->
                            Text(
                                text = MoneyUtils.formatCurrency(total.total, total.currency),
                                style = MaterialTheme.typography.headlineLarge.tabular(),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Text(
                            text = "Tap any account below to filter its transactions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }

        if (institutionGroups.isEmpty()) {
            item(key = "no_accounts") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No accounts synced yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Pull down to refresh your SimpleFIN accounts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            institutionGroups.forEach { group ->
                item(key = "inst_${group.orgName}") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalance,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = group.orgName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            group.accounts.forEachIndexed { index, account ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    )
                                }
                                AccountRow(
                                    account = account,
                                    onClick = { onAccountClick(account.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "acct_bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AccountRow(
    account: AccountEntity,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = account.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Balance as of ${FormatUtils.formatShortDate(account.balanceDateEpochSeconds)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (account.availableBalance != null && account.availableBalance != account.balance) {
                Text(
                    text = "Available: ${MoneyUtils.formatCurrency(account.availableBalance, account.currency)}",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = MoneyUtils.formatCurrency(account.balance, account.currency),
            style = MaterialTheme.typography.titleSmall.tabular(),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun NoticesBlock(
    warnings: List<SyncWarningEntity>,
    syncSettings: SyncSettings
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!syncSettings.isDemoMode && syncSettings.dailyRefreshCount >= 20) {
            Surface(
                color = SimFinTheme.extendedColors.warningContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = SimFinTheme.extendedColors.onWarningContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "You've used ${syncSettings.dailyRefreshCount} of ${SyncSettings.MAX_RECOMMENDED_DAILY_REFRESHES} recommended daily SimpleFIN refreshes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SimFinTheme.extendedColors.onWarningContainer
                    )
                }
            }
        }

        warnings.forEach { warning ->
            val isInfo = warning.code == "demo.info"
            Surface(
                color = if (isInfo) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else {
                    SimFinTheme.extendedColors.warningContainer
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = if (isInfo) Icons.Rounded.Info else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (isInfo) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            SimFinTheme.extendedColors.onWarningContainer
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (!isInfo && !warning.code.isNullOrBlank()) {
                            Text(
                                text = "SimpleFIN notice (${warning.code})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = SimFinTheme.extendedColors.onWarningContainer
                            )
                        }
                        Text(
                            text = warning.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isInfo) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                SimFinTheme.extendedColors.onWarningContainer
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyTransactionsCard(
    hasAnyTransactions: Boolean,
    hasActiveFilters: Boolean,
    onClearFilters: () -> Unit,
    onRefresh: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = if (hasAnyTransactions && hasActiveFilters) {
                    "No matching transactions"
                } else {
                    "No transactions yet"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (hasAnyTransactions && hasActiveFilters) {
                    "Try adjusting your search or filter chips."
                } else {
                    "Pull down or tap refresh to load transactions from SimpleFIN."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (hasAnyTransactions && hasActiveFilters) {
                TextButton(onClick = onClearFilters) {
                    Text("Clear filters")
                }
            } else {
                TextButton(onClick = onRefresh) {
                    Text("Refresh now")
                }
            }
        }
    }
}

private fun buildPreviewUiState(selectedTab: LedgerTab): LedgerUiState {
    val fixedNowMillis = 1_797_724_800_000L
    val snapshot = DemoDataGenerator.generate(nowMillis = fixedNowMillis, includePending = true)
    val pending = snapshot.transactions.filter { it.isPending }
    val posted = snapshot.transactions.filterNot { it.isPending }.take(6)
    val groups = buildList {
        if (pending.isNotEmpty()) {
            add(TransactionGroup(label = "Pending", isPendingGroup = true, items = pending))
        }
        if (posted.isNotEmpty()) {
            add(TransactionGroup(label = "Recent", isPendingGroup = false, items = posted))
        }
    }
    val institutionGroups = snapshot.accounts
        .groupBy { it.orgName }
        .map { (orgName, list) -> InstitutionGroup(orgName = orgName, accounts = list) }
    val totalUsd = snapshot.accounts.fold(BigDecimal.ZERO) { acc, acct ->
        acc + MoneyUtils.parseBigDecimal(acct.balance)
    }

    return LedgerUiState(
        syncSettings = SyncSettings(
            isConnected = true,
            isDemoMode = true,
            lastSyncEpochMillis = fixedNowMillis - 120_000L,
            syncWindowDays = 30,
            includePending = true
        ),
        accounts = snapshot.accounts,
        institutionGroups = institutionGroups,
        currencyTotals = listOf(CurrencyTotal("USD", totalUsd)),
        allTransactionCount = snapshot.transactions.size,
        filteredTransactionCount = pending.size + posted.size,
        transactionGroups = groups,
        periodCashFlow = listOf(
            CurrencyCashFlow(
                currency = "USD",
                inflow = BigDecimal("7446.84"),
                outflow = BigDecimal("3588.11")
            )
        ),
        warnings = snapshot.warnings,
        selectedTab = selectedTab
    )
}

@Preview(name = "Transactions - Light", showSystemUi = true)
@Preview(name = "Transactions - Dark", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun LedgerTransactionsPreview() {
    SimFinLedgerTheme {
        LedgerScreen(
            uiState = buildPreviewUiState(LedgerTab.TRANSACTIONS),
            onRefresh = {},
            onSelectTab = {},
            onSearchChange = {},
            onSelectAccountFilter = {},
            onOpenAccountTransactions = {},
            onSelectPendingFilter = {},
            onSelectFlowFilter = {},
            onClearFilters = {},
            onTransactionClick = {},
            onDismissTransactionDetail = {},
            onOpenSettings = {},
            onDismissSettings = {},
            onUpdateSyncWindow = {},
            onUpdateIncludePending = {},
            onDisconnect = {},
            onConsumeSnackbar = {}
        )
    }
}

@Preview(name = "Accounts - Light", showSystemUi = true)
@Preview(name = "Accounts - Dark", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun LedgerAccountsPreview() {
    SimFinLedgerTheme {
        LedgerScreen(
            uiState = buildPreviewUiState(LedgerTab.ACCOUNTS),
            onRefresh = {},
            onSelectTab = {},
            onSearchChange = {},
            onSelectAccountFilter = {},
            onOpenAccountTransactions = {},
            onSelectPendingFilter = {},
            onSelectFlowFilter = {},
            onClearFilters = {},
            onTransactionClick = {},
            onDismissTransactionDetail = {},
            onOpenSettings = {},
            onDismissSettings = {},
            onUpdateSyncWindow = {},
            onUpdateIncludePending = {},
            onDisconnect = {},
            onConsumeSnackbar = {}
        )
    }
}
