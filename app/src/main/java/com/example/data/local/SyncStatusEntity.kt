package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sync_status")
data class SyncStatusEntity(
    @PrimaryKey val sourceKey: String,
    val sourceLabel: String,
    val lastSyncMillis: Long,
    val latestObservationDate: String,
    val isSuccess: Boolean,
    val message: String
)
