package com.yamaster.manager.di

import com.yamaster.manager.domain.repository.CatalogRepository
import com.yamaster.manager.domain.repository.MkuRepository
import com.yamaster.manager.domain.repository.OrderRepository
import com.yamaster.manager.domain.repository.ProfileRepository
import com.yamaster.manager.domain.repository.SettingsRepository
import com.yamaster.manager.data.repository.CatalogRepositoryImpl
import com.yamaster.manager.data.repository.MkuRepositoryImpl
import com.yamaster.manager.data.repository.OrderRepositoryImpl
import com.yamaster.manager.data.repository.ProfileRepositoryImpl
import com.yamaster.manager.data.repository.SettingsRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Связывание доменных интерфейсов с реализациями слоя данных. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindOrderRepository(impl: OrderRepositoryImpl): OrderRepository

    @Binds
    @Singleton
    abstract fun bindCatalogRepository(impl: CatalogRepositoryImpl): CatalogRepository

    @Binds
    @Singleton
    abstract fun bindProfileRepository(impl: ProfileRepositoryImpl): ProfileRepository

    @Binds
    @Singleton
    abstract fun bindMkuRepository(impl: MkuRepositoryImpl): MkuRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository
}
