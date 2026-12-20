package com.simfinledger.app.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.simfinledger.app.R
import com.simfinledger.app.data.security.SyncSettings
import com.simfinledger.app.ui.FormatUtils
import com.simfinledger.app.ui.theme.SimFinLedgerTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: SyncSettings,
    isRefreshing: Boolean,
    onUpdateSyncWindow: (Int) -> Unit,
    onUpdateIncludePending: (Boolean) -> Unit,
    onRefreshNow: () -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDisconnectDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        SettingsContent(
            settings = settings,
            isRefreshing = isRefreshing,
            onUpdateSyncWindow = onUpdateSyncWindow,
            onUpdateIncludePending = onUpdateIncludePending,
            onRefreshNow = {
                onRefreshNow()
                onDismiss()
            },
            onDisconnectClick = { showDisconnectDialog = true },
            onShowInAppPrivacy = { showPrivacyDialog = true }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Policy — SimFin Ledger") },
            text = {
                Text(
                    "Developed by Beilstein Brewing Company.\n\n" +
                        "• Read-only: Never asks for or stores your bank password.\n" +
                        "• Encrypted locally: Your SimpleFIN Access URL is encrypted with Android Keystore (AES-256-GCM) and kept only on this device.\n" +
                        "• Zero tracking: No developer servers, ads, or analytics.\n" +
                        "• Full control: Tap Disconnect & Wipe Data anytime to erase all stored credentials and cached transactions."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showDisconnectDialog) {
        AlertDialog(
            onDismissRequest = { showDisconnectDialog = false },
            title = {
                Text(if (settings.isDemoMode) "Exit Demo Mode?" else "Disconnect SimpleFIN?")
            },
            text = {
                Text(
                    if (settings.isDemoMode) {
                        "This removes the sample accounts and transactions so you can connect your real SimpleFIN Bridge token."
                    } else {
                        "This removes your encrypted Access URL and wipes all cached accounts and transactions from this device."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDisconnectDialog = false
                        onDismiss()
                        onDisconnect()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(if (settings.isDemoMode) "Exit Demo" else "Disconnect")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisconnectDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsContent(
    settings: SyncSettings,
    isRefreshing: Boolean,
    onUpdateSyncWindow: (Int) -> Unit,
    onUpdateIncludePending: (Boolean) -> Unit,
    onRefreshNow: () -> Unit,
    onDisconnectClick: () -> Unit,
    onShowInAppPrivacy: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val windowOptions = listOf(14, 30, 60, 90)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            text = "Sync & Connection Settings",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() }
        )

        // Connection summary
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (settings.isDemoMode) {
                        "Demo Mode (Sample Data)"
                    } else {
                        "Connected to ${settings.connectedHost ?: "SimpleFIN Bridge"}"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = FormatUtils.formatRelativeTime(settings.lastSyncEpochMillis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Sync window
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Transaction history window",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "SimpleFIN supports up to 90 days per request. Older cached transactions remain stored locally.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                windowOptions.forEach { days ->
                    val selected = settings.syncWindowDays == days
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdateSyncWindow(days) },
                        label = { Text("$days days") },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else {
                            null
                        }
                    )
                }
            }
        }

        // Include pending
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Include pending transactions",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Requests pending=1 from SimpleFIN on the next refresh.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = settings.includePending,
                onCheckedChange = onUpdateIncludePending
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Daily rate-limit tracker
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Today's SimpleFIN refreshes",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (settings.isDemoMode) {
                        "Unlimited (demo)"
                    } else {
                        "${settings.dailyRefreshCount} / ${SyncSettings.MAX_RECOMMENDED_DAILY_REFRESHES}"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (!settings.isDemoMode && settings.dailyRefreshCount >= 20) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }
            if (!settings.isDemoMode) {
                LinearProgressIndicator(
                    progress = {
                        (settings.dailyRefreshCount.toFloat() / SyncSettings.MAX_RECOMMENDED_DAILY_REFRESHES)
                            .coerceIn(0f, 1f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = if (settings.dailyRefreshCount >= 20) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
                Text(
                    text = "SimpleFIN recommends at most 24 refreshes per day to keep your access token active.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Privacy & Data Safety summary
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PrivacyTip,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Privacy & Data Safety",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() }
                )
            }
            Text(
                text = "SimFin Ledger is a read-only personal finance viewer. Your SimpleFIN credentials are encrypted with Android Keystore and stored only on this device. No analytics, ads, or third-party servers are used.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val privacyPolicyUrl = stringResource(R.string.privacy_policy_url)
            val uriHandler = LocalUriHandler.current
            Row(
                modifier = Modifier
                    .clickable {
                        val isPlaceholder = privacyPolicyUrl.isBlank() ||
                            privacyPolicyUrl.contains("example.com", ignoreCase = true)
                        if (isPlaceholder) {
                            onShowInAppPrivacy()
                        } else {
                            runCatching { uriHandler.openUri(privacyPolicyUrl) }
                                .onFailure { onShowInAppPrivacy() }
                        }
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Privacy Policy",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        OutlinedButton(
            onClick = onRefreshNow,
            enabled = !isRefreshing,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Refresh Now")
        }

        OutlinedButton(
            onClick = onDisconnectClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.LinkOff,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (settings.isDemoMode) "Exit Demo Mode" else "Disconnect & Wipe Data")
        }
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsContentPreview() {
    SimFinLedgerTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            SettingsContent(
                settings = SyncSettings(
                    isConnected = true,
                    isDemoMode = false,
                    connectedHost = "beta-bridge.simplefin.org",
                    lastSyncEpochMillis = System.currentTimeMillis() - 180_000L,
                    syncWindowDays = 30,
                    includePending = true,
                    dailyRefreshCount = 6
                ),
                isRefreshing = false,
                onUpdateSyncWindow = {},
                onUpdateIncludePending = {},
                onRefreshNow = {},
                onDisconnectClick = {}
            )
        }
    }
}
