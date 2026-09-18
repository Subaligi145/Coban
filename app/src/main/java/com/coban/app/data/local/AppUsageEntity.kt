package com.coban.app.data.local

import androidx.room.Entity

@Entity(primaryKeys = ["packageName", "date"])
data class AppUsageEntity(
    val packageName: String,
    val appName: String,
    val date: String,
    val dailyMillis: Long
)
