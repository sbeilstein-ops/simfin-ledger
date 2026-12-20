package com.simfinledger.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simfinledger.app.ui.LedgerViewModel
import com.simfinledger.app.ui.screens.LedgerScreen
import com.simfinledger.app.ui.screens.SetupScreen
import com.simfinledger.app.ui.theme.SimFinLedgerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: LedgerViewModel by viewModels {
        val app = application as SimFinLedgerApplication
        LedgerViewModel.Factory(app.container.ledgerRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            SimFinLedgerTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                if (!uiState.syncSettings.isConnected) {
                    SetupScreen(
                        isConnecting = uiState.isConnecting,
                        errorMessage = uiState.setupError,
                        onConnect = viewModel::connectWithInput,
                        onTryDemo = viewModel::startDemoMode,
                        onClearError = viewModel::clearSetupError
                    )
                } else {
                    LedgerScreen(
                        uiState = uiState,
                        onRefresh = viewModel::refresh,
                        onSelectTab = viewModel::selectTab,
                        onSearchChange = viewModel::updateSearchQuery,
                        onSelectAccountFilter = viewModel::selectAccountFilter,
                        onOpenAccountTransactions = viewModel::openAccountTransactions,
                        onSelectPendingFilter = viewModel::selectPendingFilter,
                        onSelectFlowFilter = viewModel::selectFlowFilter,
                        onClearFilters = viewModel::clearFilters,
                        onTransactionClick = viewModel::openTransactionDetail,
                        onDismissTransactionDetail = viewModel::closeTransactionDetail,
                        onOpenSettings = viewModel::openSettings,
                        onDismissSettings = viewModel::closeSettings,
                        onUpdateSyncWindow = viewModel::updateSyncWindowDays,
                        onUpdateIncludePending = viewModel::updateIncludePending,
                        onDisconnect = viewModel::disconnect,
                        onConsumeSnackbar = viewModel::consumeSnackbar
                    )
                }
            }
        }
    }
}
