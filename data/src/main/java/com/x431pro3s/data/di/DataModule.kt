package com.x431pro3s.data.di

import android.content.Context
import androidx.room.Room
import com.x431pro3s.core.database.AppDatabase
import com.x431pro3s.core.database.DiagnosticReportDao
import com.x431pro3s.data.*
import com.x431pro3s.domain.repository.*
import com.x431pro3s.hardware.BluetoothConnectionManager
import com.x431pro3s.hardware.IHardwareCommunicationChannel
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
    @Singleton
    abstract fun bindVehicleRepository(impl: VehicleRepositoryImpl): IVehicleRepository

    @Binds
    @Singleton
    abstract fun bindDiagnosticRepository(impl: DiagnosticRepositoryImpl): IDiagnosticRepository

    @Binds
    @Singleton
    abstract fun bindHardwareAdapterRepository(impl: HardwareAdapterRepositoryImpl): IHardwareAdapterRepository

    @Binds
    @Singleton
    abstract fun bindHardwareChannel(impl: BluetoothConnectionManager): IHardwareCommunicationChannel

    @Binds
    @Singleton
    abstract fun bindDiagnosticReportRepository(impl: DiagnosticReportRepositoryImpl): IDiagnosticReportRepository
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "x431pro3s_app.db"
        ).build()
    }

    @Provides
    fun provideDiagnosticReportDao(database: AppDatabase): DiagnosticReportDao {
        return database.diagnosticReportDao()
    }
}
