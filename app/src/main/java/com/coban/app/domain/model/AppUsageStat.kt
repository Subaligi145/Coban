package com.coban.app.domain.model

data class AppUsageStat(
    val packageName: String,
    val appName: String,
    val totalMillis: Long
)
