package com.simfinledger.app.data.repository

import com.simfinledger.app.data.local.AccountEntity
import com.simfinledger.app.data.local.LedgerDao
import com.simfinledger.app.data.local.MoneyUtils
import com.simfinledger.app.data.local.SyncWarningEntity
import com.simfinledger.app.data.local.TransactionEntity
import com.simfinledger.app.data.remote.AuthenticationFailedException
import com.simfinledger.app.data.remote.InvalidTokenException
import com.simfinledger.app.data.remote.SimpleFinAccountSetDto
import com.simfinledger.app.data.remote.SimpleFinApiClient
import com.simfinledger.app.data.remote.SimpleFinUrlParser
import com.simfinledger.app.data.security.SecureCredentialStore
import com.simfinledger.app.data.security.SyncSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.time.Instant
import java.time.temporal.ChronoUnit

class LedgerRepository(
    private val apiClient: SimpleFinApiClient,
    private val ledgerDao: LedgerDao,
    private val credentialStore: SecureCredentialStore
) {

    val syncSettings: StateFlow<SyncSettings> = credentialStore.settings

    private var demoRefreshCount = 0

    fun observeAccounts(): Flow<List<AccountEntity>> = ledgerDao.observeAccounts()

    fun observeTransactions(): Flow<List<TransactionEntity>> = ledgerDao.observeTransactions()

    fun observeWarnings(): Flow<List<SyncWarningEntity>> = ledgerDao.observeWarnings()

    suspend fun connectWithSetupToken(rawToken: String): Result<String?> {
        val claimedAccessUrl = apiClient.claimSetupToken(rawToken)
            .getOrElse { return Result.failure(it) }

        // Save immediately: SimpleFIN setup tokens are single-use, so never lose the
        // claimed Access URL if the very first /accounts request times out.
        credentialStore.saveAccessUrl(claimedAccessUrl)

        val initialSync = refresh()
        return if (initialSync.isSuccess) {
            Result.success(null)
        } else {
            Result.success(
                "Connected, but the first sync had an issue: ${initialSync.exceptionOrNull()?.message ?: "Unknown error"}. Tap Refresh to try again."
            )
        }
    }

    suspend fun connectWithAccessUrl(rawAccessUrl: String): Result<String?> {
        val trimmed = rawAccessUrl.trim()
        SimpleFinUrlParser.parseAccessUrl(trimmed)
            .getOrElse { return Result.failure(it) }

        credentialStore.saveAccessUrl(trimmed)

        val initialSync = refresh()
        return initialSync.fold(
            onSuccess = { Result.success(null) },
            onFailure = { error ->
                if (error is AuthenticationFailedException || error is InvalidTokenException) {
                    credentialStore.clearAccessUrlOnly()
                    Result.failure(error)
                } else {
                    Result.success(
                        "Saved access URL, but the first sync had an issue: ${error.message ?: "Unknown error"}. Tap Refresh to try again."
                    )
                }
            }
        )
    }

    suspend fun startDemoMode() {
        demoRefreshCount = 0
        credentialStore.setDemoMode(true)
        val settings = syncSettings.value
        val nowMillis = System.currentTimeMillis()
        val snapshot = DemoDataGenerator.generate(
            nowMillis = nowMillis,
            includePending = settings.includePending,
            refreshIteration = demoRefreshCount
        )
        ledgerDao.applySyncResult(
            accounts = snapshot.accounts,
            transactions = snapshot.transactions,
            warnings = snapshot.warnings,
            syncStartEpochSeconds = 0L
        )
        credentialStore.recordRefreshNow(nowEpochMillis = nowMillis, countAgainstQuota = false)
    }

    suspend fun refresh(): Result<Int> {
        val settings = syncSettings.value
        if (settings.isDemoMode) {
            delay(350)
            demoRefreshCount++
            val nowMillis = System.currentTimeMillis()
            val snapshot = DemoDataGenerator.generate(
                nowMillis = nowMillis,
                includePending = settings.includePending,
                refreshIteration = demoRefreshCount
            )
            ledgerDao.applySyncResult(
                accounts = snapshot.accounts,
                transactions = snapshot.transactions,
                warnings = snapshot.warnings,
                syncStartEpochSeconds = 0L
            )
            credentialStore.recordRefreshNow(nowEpochMillis = nowMillis, countAgainstQuota = false)
            return Result.success(snapshot.transactions.size)
        }

        val accessUrl = credentialStore.getAccessUrl()
            ?: return Result.failure(
                AuthenticationFailedException("No SimpleFIN connection found. Please connect with a setup token.")
            )

        val nowMillis = System.currentTimeMillis()
        val syncStartEpochSeconds = Instant.ofEpochMilli(nowMillis)
            .minus(settings.syncWindowDays.toLong(), ChronoUnit.DAYS)
            .epochSecond

        val accountSet = apiClient.fetchAccountSet(
            accessUrl = accessUrl,
            startDateEpochSeconds = syncStartEpochSeconds,
            includePending = settings.includePending
        ).getOrElse { return Result.failure(it) }

        val mapped = mapAccountSet(
            accountSet = accountSet,
            nowMillis = nowMillis
        )

        ledgerDao.applySyncResult(
            accounts = mapped.accounts,
            transactions = mapped.transactions,
            warnings = mapped.warnings,
            syncStartEpochSeconds = syncStartEpochSeconds
        )
        credentialStore.recordRefreshNow(nowEpochMillis = nowMillis, countAgainstQuota = true)

        return Result.success(mapped.transactions.size)
    }

    fun updateSyncWindowDays(days: Int) {
        credentialStore.setSyncWindowDays(days)
    }

    fun updateIncludePending(include: Boolean) {
        credentialStore.setIncludePending(include)
    }

    suspend fun disconnect() {
        ledgerDao.clearAll()
        credentialStore.clearAll()
    }

    private data class MappedSyncData(
        val accounts: List<AccountEntity>,
        val transactions: List<TransactionEntity>,
        val warnings: List<SyncWarningEntity>
    )

    private fun mapAccountSet(
        accountSet: SimpleFinAccountSetDto,
        nowMillis: Long
    ): MappedSyncData {
        val nowSeconds = nowMillis / 1000L
        val connectionsById = accountSet.connections.associateBy { it.connId }

        val accounts = mutableListOf<AccountEntity>()
        val transactions = mutableListOf<TransactionEntity>()

        for (dto in accountSet.accounts) {
            val connection = dto.connId?.let { connectionsById[it] }
            val orgName = dto.org?.name?.takeIf { it.isNotBlank() }
                ?: dto.org?.domain?.takeIf { it.isNotBlank() }
                ?: connection?.orgName?.takeIf { it.isNotBlank() }
                ?: connection?.name?.takeIf { it.isNotBlank() }
                ?: connection?.domain?.takeIf { it.isNotBlank() }
                ?: "Financial Institution"
            val orgDomain = dto.org?.domain?.takeIf { it.isNotBlank() }
                ?: connection?.domain?.takeIf { it.isNotBlank() }
            val balanceDate = dto.balanceDate.takeIf { it > 0L }
                ?: dto.balanceAsOf?.takeIf { it > 0L }
                ?: nowSeconds
            val currency = dto.currency.trim().uppercase().ifEmpty { "USD" }

            accounts.add(
                AccountEntity(
                    id = dto.id,
                    name = dto.name.ifBlank { "Account" },
                    orgName = orgName,
                    orgDomain = orgDomain,
                    currency = currency,
                    balance = dto.balance.ifBlank { "0.00" },
                    availableBalance = dto.availableBalance?.takeIf { it.isNotBlank() },
                    balanceDateEpochSeconds = balanceDate,
                    lastSyncedEpochMillis = nowMillis
                )
            )

            for (txDto in dto.transactions) {
                val amountCents = MoneyUtils.parseAmountToCents(txDto.amount)
                val isPending = txDto.pending || txDto.posted <= 0L
                val effectiveTimestamp = when {
                    txDto.posted > 0L -> txDto.posted
                    (txDto.transactedAt ?: 0L) > 0L -> txDto.transactedAt!!
                    else -> nowSeconds
                }

                transactions.add(
                    TransactionEntity(
                        id = txDto.id.ifBlank { "${dto.id}_${effectiveTimestamp}_${amountCents}_${txDto.description.hashCode()}" },
                        accountId = dto.id,
                        accountName = dto.name.ifBlank { "Account" },
                        orgName = orgName,
                        currency = currency,
                        amount = txDto.amount.ifBlank { "0.00" },
                        amountCents = amountCents,
                        description = txDto.description.ifBlank { txDto.payee ?: "Transaction" },
                        payee = txDto.payee?.takeIf { it.isNotBlank() },
                        memo = txDto.memo?.takeIf { it.isNotBlank() },
                        postedEpochSeconds = txDto.posted,
                        transactedAtEpochSeconds = txDto.transactedAt?.takeIf { it > 0L },
                        effectiveEpochSeconds = effectiveTimestamp,
                        isPending = isPending,
                        isInflow = amountCents > 0L
                    )
                )
            }
        }

        val warnings = buildList {
            for (err in accountSet.errors) {
                val msg = err.trim()
                if (msg.isNotEmpty()) {
                    add(SyncWarningEntity(code = null, message = msg, accountId = null))
                }
            }
            for (item in accountSet.errlist) {
                val msg = item.msg?.trim().orEmpty().ifEmpty { item.code.orEmpty() }
                if (msg.isNotEmpty()) {
                    add(
                        SyncWarningEntity(
                            code = item.code?.takeIf { it.isNotBlank() },
                            message = msg,
                            accountId = item.accountId?.takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }

        return MappedSyncData(
            accounts = accounts,
            transactions = transactions,
            warnings = warnings
        )
    }
}
