package com.simfinledger.app.data.local

import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "transactions",
    primaryKeys = ["id", "accountId"],
    indices = [
        Index(value = ["accountId"]),
        Index(value = ["effectiveEpochSeconds"])
    ]
)
data class TransactionEntity(
    val id: String,
    val accountId: String,
    val accountName: String,
    val orgName: String,
    val currency: String,
    val amount: String,
    val amountCents: Long,
    val description: String,
    val payee: String?,
    val memo: String?,
    val postedEpochSeconds: Long,
    val transactedAtEpochSeconds: Long?,
    val effectiveEpochSeconds: Long,
    val isPending: Boolean,
    val isInflow: Boolean
)
