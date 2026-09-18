package com.coban.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        AppUsageEntity::class,
        FocusSessionEntity::class,
        RiskyPackageEntity::class,
        CommitmentEntity::class,
        ThoughtEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appUsageDao(): AppUsageDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun riskyPackageDao(): RiskyPackageDao
    abstract fun commitmentDao(): CommitmentDao
    abstract fun thoughtDao(): ThoughtDao
}
