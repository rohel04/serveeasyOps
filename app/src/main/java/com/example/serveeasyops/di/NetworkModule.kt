package com.example.serveeasyops.di

import com.example.serveeasyops.BuildConfig
import com.example.serveeasyops.data.remote.ApiService
import com.example.serveeasyops.data.remote.AuthInterceptor
import com.example.serveeasyops.data.remote.MockLiveUpdates
import com.example.serveeasyops.data.remote.MockServer
import com.example.serveeasyops.data.remote.OkHttpLiveUpdates
import com.example.serveeasyops.domain.repository.LiveUpdateSource
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json { ignoreUnknownKeys = true }

    @Provides
    @Singleton
    fun provideOkHttpClient(auth: AuthInterceptor, mock: MockServer): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .pingInterval(30, TimeUnit.SECONDS)
            .addInterceptor(auth)
        if (BuildConfig.USE_MOCK) builder.addInterceptor(mock)
        return builder.build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json; charset=UTF-8".toMediaType()))
            .build()

    @Provides
    @Singleton
    fun provideApiService(retrofit: Retrofit): ApiService = retrofit.create(ApiService::class.java)

    @Provides
    @Singleton
    fun provideLiveSource(
        mock: Provider<MockLiveUpdates>,
        real: Provider<OkHttpLiveUpdates>
    ): LiveUpdateSource = if (BuildConfig.USE_MOCK) mock.get() else real.get()
}
