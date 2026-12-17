package com.example.data.local

import androidx.room.Entity

@Entity(
    tableName = "time_series_points",
    primaryKeys = ["seriesId", "dateIso"]
)
data class TimeSeriesPointEntity(
    val seriesId: String,
    val dateIso: String,
    val value: Double,
    val source: String
)
