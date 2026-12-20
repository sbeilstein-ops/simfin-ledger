package com.simfinledger.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val orgName: String,
    val orgDomain: String?,
    val currency: String,
    val balance: String,
    val availableBalance: String?,
    val balanceDateEpochSeconds: Long,
    val lastSyncedEpochMillis: Long
)
