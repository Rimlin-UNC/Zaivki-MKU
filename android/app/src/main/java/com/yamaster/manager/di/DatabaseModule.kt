package com.yamaster.manager.di

import android.content.Context
import androidx.room.Room
import com.yamaster.manager.data.local.AppDatabase
import com.yamaster.manager.data.local.dao.OrderDao
import com.yamaster.manager.data.local.dao.ProfileDao
import com.yamaster.manager.data.local.dao.ServiceDao
import com.yamaster.manager.data.local.dao.WorkItemDao
import com.yamaster.manager.data.local.dao.WorkPhotoDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Room-база и DAO. */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            // Миграции появятся вместе с версией 2; пока безопасный пересоздаём кэш при ошибке схемы
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideOrderDao(db: AppDatabase): OrderDao = db.orderDao()
    @Provides fun provideWorkItemDao(db: AppDatabase): WorkItemDao = db.workItemDao()
    @Provides fun provideWorkPhotoDao(db: AppDatabase): WorkPhotoDao = db.workPhotoDao()
    @Provides fun provideServiceDao(db: AppDatabase): ServiceDao = db.serviceDao()
    @Provides fun provideProfileDao(db: AppDatabase): ProfileDao = db.profileDao()
}
