package com.simfinledger.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.simfinledger.app.data.local.AccountEntity
import com.simfinledger.app.data.local.MoneyUtils
import com.simfinledger.app.data.local.SyncWarningEntity
import com.simfinledger.app.data.local.TransactionEntity
import com.simfinledger.app.data.remote.SimpleFinUrlParser
import com.simfinledger.app.data.repository.LedgerRepository
import com.simfinledger.app.data.security.SyncSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class LedgerTab {
    TRANSACTIONS,
    ACCOUNTS
}

enum class PendingFilter(val label: String) {
    ALL("All"),
    POSTED("Posted"),
    PENDING("Pending")
}

enum class FlowFilter(val label: String) {
    ALL("All"),
    EXPENSES("Spending"),
    INCOME("Income")
}

data class CurrencyTotal(
    val currency: String,
    val total: BigDecimal
)

data class CurrencyCashFlow(
    val currency: String,
    val inflow: BigDecimal,
    val outflow: BigDecimal
)

data class TransactionGroup(
    val label: String,
    val isPendingGroup: Boolean,
    val items: List<TransactionEntity>
)

data class InstitutionGroup(
    val orgName: String,
    val accounts: List<AccountEntity>
)

data class LedgerUiState(
    val syncSettings: SyncSettings = SyncSettings(),
    val accounts: List<AccountEntity> = emptyList(),
    val institutionGroups: List<InstitutionGroup> = emptyList(),
    val currencyTotals: List<CurrencyTotal> = emptyList(),
    val allTransactionCount: Int = 0,
    val filteredTransactionCount: Int = 0,
    val transactionGroups: List<TransactionGroup> = emptyList(),
    val periodCashFlow: List<CurrencyCashFlow> = emptyList(),
    val warnings: List<SyncWarningEntity> = emptyList(),
    val selectedTab: LedgerTab = LedgerTab.TRANSACTIONS,
    val searchQuery: String = "",
    val selectedAccountId: String? = null,
    val pendingFilter: PendingFilter = PendingFilter.ALL,
    val flowFilter: FlowFilter = FlowFilter.ALL,
    val isRefreshing: Boolean = false,
    val isConnecting: Boolean = false,
    val setupError: String? = null,
    val snackbarMessage: String? = null,
    val selectedTransaction: TransactionEntity? = null,
    val showSettings: Boolean = false
)

private data class FilterState(
    val selectedTab: LedgerTab = LedgerTab.TRANSACTIONS,
    val searchQuery: String = "",
    val selectedAccountId: String? = null,
    val pendingFilter: PendingFilter = PendingFilter.ALL,
    val flowFilter: FlowFilter = FlowFilter.ALL
)

private data class TransientState(
    val isRefreshing: Boolean = false,
    val isConnecting: Boolean = false,
    val setupError: String? = null,
    val snackbarMessage: String? = null,
    val selectedTransaction: TransactionEntity? = null,
    val showSettings: Boolean = false
)

class LedgerViewModel(
    private val repository: LedgerRepository
) : ViewModel() {

    private val filterState = MutableStateFlow(FilterState())
    private val transientState = MutableStateFlow(TransientState())

    val uiState: StateFlow<LedgerUiState> = combine(
        repository.syncSettings,
        repository.observeAccounts(),
        repository.observeTransactions(),
        repository.observeWarnings(),
        combine(filterState, transientState) { filter, transient -> filter to transient }
    ) { settings, accounts, transactions, warnings, (filter, transient) ->
        val validSelectedAccountId = filter.selectedAccountId?.takeIf { id ->
            accounts.any { it.id == id }
        }

        val query = filter.searchQuery.trim()
        val filtered = transactions.filter { tx ->
            val matchesAccount = validSelectedAccountId == null || tx.accountId == validSelectedAccountId
            val matchesPending = when (filter.pendingFilter) {
                PendingFilter.ALL -> true
                PendingFilter.POSTED -> !tx.isPending
                PendingFilter.PENDING -> tx.isPending
            }
            val matchesFlow = when (filter.flowFilter) {
                FlowFilter.ALL -> true
                FlowFilter.EXPENSES -> tx.amountCents < 0L
                FlowFilter.INCOME -> tx.amountCents > 0L
            }
            val matchesQuery = query.isEmpty() ||
                tx.description.contains(query, ignoreCase = true) ||
                (tx.payee?.contains(query, ignoreCase = true) == true) ||
                (tx.memo?.contains(query, ignoreCase = true) == true) ||
                tx.accountName.contains(query, ignoreCase = true) ||
                tx.orgName.contains(query, ignoreCase = true)

            matchesAccount && matchesPending && matchesFlow && matchesQuery
        }

        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val pendingItems = filtered.filter { it.isPending }
        val postedGroups = filtered
            .filterNot { it.isPending }
            .groupBy { tx ->
                Instant.ofEpochSecond(tx.effectiveEpochSeconds)
                    .atZone(zone)
                    .toLocalDate()
            }
            .toSortedMap(compareByDescending { it })
            .map { (date, items) ->
                TransactionGroup(
                    label = FormatUtils.formatSectionDate(date, today),
                    isPendingGroup = false,
                    items = items
                )
            }

        val groups = buildList {
            if (pendingItems.isNotEmpty()) {
                add(
                    TransactionGroup(
                        label = "Pending",
                        isPendingGroup = true,
                        items = pendingItems
                    )
                )
            }
            addAll(postedGroups)
        }

        val currencyTotals = accounts
            .groupBy { it.currency }
            .map { (currency, list) ->
                val sum = list.fold(BigDecimal.ZERO) { acc, acct ->
                    acc + MoneyUtils.parseBigDecimal(acct.balance)
                }
                CurrencyTotal(currency = currency, total = sum)
            }
            .sortedBy { it.currency }

        val periodCashFlow = filtered
            .groupBy { it.currency }
            .map { (currency, list) ->
                var inflow = BigDecimal.ZERO
                var outflow = BigDecimal.ZERO
                for (tx in list) {
                    val value = MoneyUtils.parseBigDecimal(tx.amount)
                    if (value.signum() > 0) inflow += value
                    else if (value.signum() < 0) outflow += value.abs()
                }
                CurrencyCashFlow(currency = currency, inflow = inflow, outflow = outflow)
            }
            .sortedBy { it.currency }

        val institutionGroups = accounts
            .groupBy { it.orgName }
            .toSortedMap()
            .map { (orgName, list) ->
                InstitutionGroup(orgName = orgName, accounts = list)
            }

        LedgerUiState(
            syncSettings = settings,
            accounts = accounts,
            institutionGroups = institutionGroups,
            currencyTotals = currencyTotals,
            allTransactionCount = transactions.size,
            filteredTransactionCount = filtered.size,
            transactionGroups = groups,
            periodCashFlow = periodCashFlow,
            warnings = warnings,
            selectedTab = filter.selectedTab,
            searchQuery = filter.searchQuery,
            selectedAccountId = validSelectedAccountId,
            pendingFilter = filter.pendingFilter,
            flowFilter = filter.flowFilter,
            isRefreshing = transient.isRefreshing,
            isConnecting = transient.isConnecting,
            setupError = transient.setupError,
            snackbarMessage = transient.snackbarMessage,
            selectedTransaction = transient.selectedTransaction,
            showSettings = transient.showSettings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LedgerUiState(syncSettings = repository.syncSettings.value)
    )

    fun connectWithInput(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            transientState.update { it.copy(setupError = "Paste a SimpleFIN setup token or access URL to continue.") }
            return
        }

        viewModelScope.launch {
            transientState.update { it.copy(isConnecting = true, setupError = null) }
            val result = if (SimpleFinUrlParser.looksLikeAccessUrl(trimmed)) {
                repository.connectWithAccessUrl(trimmed)
            } else {
                repository.connectWithSetupToken(trimmed)
            }
            result.fold(
                onSuccess = { warning ->
                    transientState.update {
                        it.copy(
                            isConnecting = false,
                            setupError = null,
                            snackbarMessage = warning ?: "Connected to SimpleFIN"
                        )
                    }
                },
                onFailure = { error ->
                    transientState.update {
                        it.copy(
                            isConnecting = false,
                            setupError = error.message ?: "Unable to connect to SimpleFIN."
                        )
                    }
                }
            )
        }
    }

    fun startDemoMode() {
        viewModelScope.launch {
            transientState.update { it.copy(isConnecting = true, setupError = null) }
            repository.startDemoMode()
            transientState.update {
                it.copy(
                    isConnecting = false,
                    setupError = null,
                    snackbarMessage = "Loaded sample transactions in Demo Mode"
                )
            }
        }
    }

    fun refresh() {
        if (transientState.value.isRefreshing) return
        viewModelScope.launch {
            transientState.update { it.copy(isRefreshing = true) }
            val result = repository.refresh()
            result.fold(
                onSuccess = { count ->
                    transientState.update {
                        it.copy(
                            isRefreshing = false,
                            snackbarMessage = "Synced $count transaction${if (count == 1) "" else "s"}"
                        )
                    }
                },
                onFailure = { error ->
                    transientState.update {
                        it.copy(
                            isRefreshing = false,
                            snackbarMessage = error.message ?: "Refresh failed"
                        )
                    }
                }
            )
        }
    }

    fun clearSetupError() {
        transientState.update { it.copy(setupError = null) }
    }

    fun consumeSnackbar() {
        transientState.update { it.copy(snackbarMessage = null) }
    }

    fun selectTab(tab: LedgerTab) {
        filterState.update { it.copy(selectedTab = tab) }
    }

    fun updateSearchQuery(query: String) {
        filterState.update { it.copy(searchQuery = query) }
    }

    fun selectAccountFilter(accountId: String?) {
        filterState.update { it.copy(selectedAccountId = accountId) }
    }

    fun openAccountTransactions(accountId: String) {
        filterState.update {
            it.copy(
                selectedAccountId = accountId,
                selectedTab = LedgerTab.TRANSACTIONS
            )
        }
    }

    fun selectPendingFilter(filter: PendingFilter) {
        filterState.update { it.copy(pendingFilter = filter) }
    }

    fun selectFlowFilter(filter: FlowFilter) {
        filterState.update { it.copy(flowFilter = filter) }
    }

    fun clearFilters() {
        filterState.update {
            it.copy(
                searchQuery = "",
                selectedAccountId = null,
                pendingFilter = PendingFilter.ALL,
                flowFilter = FlowFilter.ALL
            )
        }
    }

    fun openTransactionDetail(transaction: TransactionEntity) {
        transientState.update { it.copy(selectedTransaction = transaction) }
    }

    fun closeTransactionDetail() {
        transientState.update { it.copy(selectedTransaction = null) }
    }

    fun openSettings() {
        transientState.update { it.copy(showSettings = true) }
    }

    fun closeSettings() {
        transientState.update { it.copy(showSettings = false) }
    }

    fun updateSyncWindowDays(days: Int) {
        repository.updateSyncWindowDays(days)
        transientState.update { it.copy(snackbarMessage = "Sync window set to $days days") }
    }

    fun updateIncludePending(include: Boolean) {
        repository.updateIncludePending(include)
    }

    fun disconnect() {
        viewModelScope.launch {
            repository.disconnect()
            filterState.value = FilterState()
            transientState.value = TransientState(snackbarMessage = "Disconnected and cleared local data")
        }
    }

    class Factory(private val repository: LedgerRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(LedgerViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return LedgerViewModel(repository) as T
        }
    }
}
