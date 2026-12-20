package com.simfinledger.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {

    @Query("SELECT * FROM accounts ORDER BY orgName ASC, name ASC")
    fun observeAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM transactions ORDER BY isPending DESC, effectiveEpochSeconds DESC, id ASC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM sync_warnings ORDER BY id ASC")
    fun observeWarnings(): Flow<List<SyncWarningEntity>>

    @Query("DELETE FROM accounts")
    suspend fun deleteAllAccounts()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(accounts: List<AccountEntity>)

    @Query("DELETE FROM transactions WHERE isPending = 1")
    suspend fun deletePendingTransactions()

    @Query("DELETE FROM transactions WHERE accountId IN (:accountIds) AND effectiveEpochSeconds >= :sinceEpochSeconds")
    suspend fun deleteTransactionsSince(accountIds: List<String>, sinceEpochSeconds: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactions(transactions: List<TransactionEntity>)

    @Query("DELETE FROM sync_warnings")
    suspend fun deleteAllWarnings()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWarnings(warnings: List<SyncWarningEntity>)

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Transaction
    suspend fun applySyncResult(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        warnings: List<SyncWarningEntity>,
        syncStartEpochSeconds: Long
    ) {
        deleteAllAccounts()
        if (accounts.isNotEmpty()) {
            insertAccounts(accounts)
        }

        // Remove stale pending transactions so settled ones never linger as duplicates,
        // and replace the fetched date window while preserving older cached history.
        deletePendingTransactions()
        val accountIds = accounts.map { it.id }
        if (accountIds.isNotEmpty()) {
            deleteTransactionsSince(accountIds, syncStartEpochSeconds)
        }
        if (transactions.isNotEmpty()) {
            upsertTransactions(transactions)
        }

        deleteAllWarnings()
        if (warnings.isNotEmpty()) {
            insertWarnings(warnings)
        }
    }

    @Transaction
    suspend fun clearAll() {
        deleteAllTransactions()
        deleteAllAccounts()
        deleteAllWarnings()
    }
}
