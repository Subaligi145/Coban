package com.coban.app.domain.repository

import com.coban.app.domain.model.LocationInfo

interface LocationRepository {
    suspend fun getCurrentLocationInfo(): LocationInfo?
}
