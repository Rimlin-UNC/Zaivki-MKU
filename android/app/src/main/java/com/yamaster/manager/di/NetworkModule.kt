package com.yamaster.manager.di

import com.yamaster.manager.BuildConfig
import com.yamaster.manager.data.remote.ApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/**
 * Сетевой слой (Retrofit + OkHttp).
 * Базовый адрес берётся отсюда; при появлении бэкенда достаточно заменить константу.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    /**
     * Адрес API берётся из BuildConfig, то есть задаётся при сборке:
     * `-PapiBaseUrl=https://api.example.ru/v1/` (см. docs/02-build-local-and-ci.md).
     */
    private val BASE_URL: String get() = BuildConfig.API_BASE_URL
    private const val TIMEOUT_SEC = 30L

    @Provides
    @Singleton
    fun provideOkHttp(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SEC, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SEC, TimeUnit.SECONDS)
        .writeTimeout(TIMEOUT_SEC, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
            }
        )
        .build()

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    @Provides
    @Singleton
    fun provideApiService(retrofit: Retrofit): ApiService =
        retrofit.create(ApiService::class.java)
}
