package com.coban.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class RiskyPackageEntity(
    @PrimaryKey val packageName: String
)
