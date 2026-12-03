package com.example.serveeasyops.di

import android.content.Context
import androidx.room.Room
import com.example.serveeasyops.core.analytics.Analytics
import com.example.serveeasyops.core.analytics.FirebaseReporter
import com.example.serveeasyops.data.local.AppDatabase
import com.example.serveeasyops.data.local.BookingDao
import com.example.serveeasyops.data.local.DataStoreSyncPrefs
import com.example.serveeasyops.data.local.PendingChangeDao
import com.example.serveeasyops.data.local.SyncPrefs
import com.example.serveeasyops.data.repository.AuthRepositoryImpl
import com.example.serveeasyops.data.repository.BookingRepositoryImpl
import com.example.serveeasyops.data.work.WorkSyncScheduler
import com.example.serveeasyops.domain.repository.AuthRepository
import com.example.serveeasyops.domain.repository.BookingRepository
import com.example.serveeasyops.domain.repository.SyncScheduler
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindBookingRepository(impl: BookingRepositoryImpl): BookingRepository

    @Binds
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    abstract fun bindSyncScheduler(impl: WorkSyncScheduler): SyncScheduler

    @Binds
    abstract fun bindAnalytics(impl: FirebaseReporter): Analytics

    @Binds
    abstract fun bindSyncPrefs(impl: DataStoreSyncPrefs): SyncPrefs

    companion object {
        @Provides
        @Singleton
        fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "serveeasy.db").build()

        @Provides
        fun provideBookingDao(db: AppDatabase): BookingDao = db.bookingDao()

        @Provides
        fun providePendingChangeDao(db: AppDatabase): PendingChangeDao = db.pendingChangeDao()
    }
}
