package com.coban.app.domain.repository

import kotlinx.coroutines.flow.Flow

interface RiskyAppsRepository {
    fun observeRiskyPackages(): Flow<Set<String>>
    suspend fun setRisky(packageName: String, isRisky: Boolean)
}
