package com.coban.app.data.repository

import com.coban.app.data.local.RiskyPackageDao
import com.coban.app.data.local.RiskyPackageEntity
import com.coban.app.domain.repository.RiskyAppsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RiskyAppsRepositoryImpl @Inject constructor(
    private val dao: RiskyPackageDao
) : RiskyAppsRepository {

    override fun observeRiskyPackages(): Flow<Set<String>> =
        dao.observeAll().map { it.toSet() }

    override suspend fun setRisky(packageName: String, isRisky: Boolean) {
        if (isRisky) {
            dao.insert(RiskyPackageEntity(packageName))
        } else {
            dao.deleteByPackageName(packageName)
        }
    }
}
