package com.coban.app.di

import android.content.Context
import androidx.room.Room
import com.coban.app.data.local.AppDatabase
import com.coban.app.data.local.AppUsageDao
import com.coban.app.data.local.CommitmentDao
import com.coban.app.data.local.FocusSessionDao
import com.coban.app.data.local.MindMapDao
import com.coban.app.data.local.RiskyPackageDao
import com.coban.app.data.local.ThoughtDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "coban.db")
            .fallbackToDestructiveMigration(true)
            .build()

    @Provides
    fun provideAppUsageDao(database: AppDatabase): AppUsageDao = database.appUsageDao()

    @Provides
    fun provideFocusSessionDao(database: AppDatabase): FocusSessionDao = database.focusSessionDao()

    @Provides
    fun provideRiskyPackageDao(database: AppDatabase): RiskyPackageDao = database.riskyPackageDao()

    @Provides
    fun provideCommitmentDao(database: AppDatabase): CommitmentDao = database.commitmentDao()

    @Provides
    fun provideThoughtDao(database: AppDatabase): ThoughtDao = database.thoughtDao()

    @Provides
    fun provideMindMapDao(database: AppDatabase): MindMapDao = database.mindMapDao()
}
