package com.simfinledger.app.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.simfinledger.app.data.local.MoneyUtils
import com.simfinledger.app.data.local.TransactionEntity
import com.simfinledger.app.ui.FormatUtils
import com.simfinledger.app.ui.theme.SimFinLedgerTheme
import com.simfinledger.app.ui.theme.SimFinTheme
import com.simfinledger.app.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailSheet(
    transaction: TransactionEntity,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val amountColor = if (transaction.isInflow) {
        SimFinTheme.extendedColors.positiveAmount
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        TransactionDetailContent(transaction = transaction)
    }
}

@Composable
fun TransactionDetailContent(
    transaction: TransactionEntity,
    modifier: Modifier = Modifier
) {
    val amountColor = if (transaction.isInflow) {
        SimFinTheme.extendedColors.positiveAmount
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (transaction.isPending) {
                            SimFinTheme.extendedColors.pendingBg
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    )
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (transaction.isPending) "Pending" else "Posted",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (transaction.isPending) {
                        SimFinTheme.extendedColors.pendingText
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Text(
                text = MoneyUtils.formatCurrency(
                    amount = transaction.amount,
                    currencyCode = transaction.currency,
                    showPlusForPositive = true
                ),
                style = MaterialTheme.typography.headlineLarge.tabular(),
                color = amountColor
            )

            Text(
                text = transaction.payee ?: transaction.description,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        DetailRow(label = "Account", value = transaction.accountName)
        DetailRow(label = "Institution", value = transaction.orgName)
        DetailRow(label = "Description", value = transaction.description)
        if (!transaction.memo.isNullOrBlank()) {
            DetailRow(label = "Memo", value = transaction.memo)
        }
        if (transaction.transactedAtEpochSeconds != null) {
            DetailRow(
                label = "Transacted",
                value = FormatUtils.formatDetailTimestamp(transaction.transactedAtEpochSeconds)
            )
        }
        DetailRow(
            label = "Posted",
            value = if (transaction.isPending && transaction.postedEpochSeconds <= 0L) {
                "Pending settlement"
            } else {
                FormatUtils.formatDetailTimestamp(transaction.postedEpochSeconds)
            }
        )
        DetailRow(label = "Currency", value = transaction.currency)
        DetailRow(label = "Transaction ID", value = transaction.id)

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TransactionDetailContentPreview() {
    SimFinLedgerTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            TransactionDetailContent(
                transaction = TransactionEntity(
                    id = "tx-preview-102",
                    accountId = "demo-cc-003",
                    accountName = "Sapphire Rewards Card ••3309",
                    orgName = "Pacific Crest Credit",
                    currency = "USD",
                    amount = "-128.40",
                    amountCents = -12840L,
                    description = "WHOLE FOODS MARKET #102",
                    payee = "Whole Foods Market",
                    memo = "Weekly groceries",
                    postedEpochSeconds = 1797552000L,
                    transactedAtEpochSeconds = 1797465600L,
                    effectiveEpochSeconds = 1797552000L,
                    isPending = false,
                    isInflow = false
                )
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 16.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}
