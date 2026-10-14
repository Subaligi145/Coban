package com.coban.app.di

import com.coban.app.data.notification.NotificationAccountabilityNotifier
import com.coban.app.data.repository.AndroidLocationRepository
import com.coban.app.data.repository.CommitmentRepositoryImpl
import com.coban.app.data.repository.FirebaseAuthRepositoryImpl
import com.coban.app.data.repository.FirestoreLeaderboardRepository
import com.coban.app.data.repository.FirebaseStudentVerificationRepository
import com.coban.app.data.repository.FirestoreSofraRepository
import com.coban.app.data.repository.FocusSessionRepositoryImpl
import com.coban.app.data.repository.MindMapRepositoryImpl
import com.coban.app.data.repository.RiskyAppsRepositoryImpl
import com.coban.app.data.repository.ThoughtRepositoryImpl
import com.coban.app.data.repository.UsageStatsRepositoryImpl
import com.coban.app.domain.notification.AccountabilityNotifier
import com.coban.app.domain.repository.AuthRepository
import com.coban.app.domain.repository.CommitmentRepository
import com.coban.app.domain.repository.FocusSessionRepository
import com.coban.app.domain.repository.LeaderboardRepository
import com.coban.app.domain.repository.LocationRepository
import com.coban.app.domain.repository.MindMapRepository
import com.coban.app.domain.repository.RiskyAppsRepository
import com.coban.app.domain.repository.SofraRepository
import com.coban.app.domain.repository.StudentVerificationRepository
import com.coban.app.domain.repository.ThoughtRepository
import com.coban.app.domain.repository.UsageStatsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindUsageStatsRepository(impl: UsageStatsRepositoryImpl): UsageStatsRepository

    @Binds
    @Singleton
    abstract fun bindFocusSessionRepository(impl: FocusSessionRepositoryImpl): FocusSessionRepository

    @Binds
    @Singleton
    abstract fun bindRiskyAppsRepository(impl: RiskyAppsRepositoryImpl): RiskyAppsRepository

    @Binds
    @Singleton
    abstract fun bindCommitmentRepository(impl: CommitmentRepositoryImpl): CommitmentRepository

    @Binds
    @Singleton
    abstract fun bindAccountabilityNotifier(impl: NotificationAccountabilityNotifier): AccountabilityNotifier

    @Binds
    @Singleton
    abstract fun bindThoughtRepository(impl: ThoughtRepositoryImpl): ThoughtRepository

    @Binds
    @Singleton
    abstract fun bindLeaderboardRepository(impl: FirestoreLeaderboardRepository): LeaderboardRepository

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: FirebaseAuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindLocationRepository(impl: AndroidLocationRepository): LocationRepository

    @Binds
    @Singleton
    abstract fun bindMindMapRepository(impl: MindMapRepositoryImpl): MindMapRepository

    @Binds
    @Singleton
    abstract fun bindSofraRepository(impl: FirestoreSofraRepository): SofraRepository

    @Binds
    @Singleton
    abstract fun bindStudentVerificationRepository(impl: FirebaseStudentVerificationRepository): StudentVerificationRepository
}
