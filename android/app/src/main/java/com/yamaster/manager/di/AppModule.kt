package com.yamaster.manager.di

import android.content.Context
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.yamaster.manager.data.local.PhotoStorage
import com.yamaster.manager.data.local.prefs.SettingsDataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Базовые singletons приложения. */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideContext(@ApplicationContext context: Context): Context = context

    @Provides
    @Singleton
    fun provideGson(): Gson = GsonBuilder().create()

    @Provides
    @Singleton
    fun provideSettingsDataStore(@ApplicationContext context: Context): SettingsDataStore =
        SettingsDataStore(context)

    @Provides
    @Singleton
    fun providePhotoStorage(@ApplicationContext context: Context): PhotoStorage =
        PhotoStorage(context)
}
