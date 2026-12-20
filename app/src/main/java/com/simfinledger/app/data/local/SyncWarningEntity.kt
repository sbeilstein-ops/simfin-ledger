package com.simfinledger.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sync_warnings")
data class SyncWarningEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String?,
    val message: String,
    val accountId: String?
)
