package com.finsnap.app.core.di

import android.content.Context
import androidx.room.Room
import com.finsnap.app.data.local.ExchangeRateDao
import com.finsnap.app.data.local.FinSnapDatabase
import com.finsnap.app.data.local.TransactionDao
import com.finsnap.app.data.remote.ExchangeRateApi
import com.finsnap.app.data.remote.FinSnapApi
import com.finsnap.app.data.repository.CloudSyncRepositoryImpl
import com.finsnap.app.data.repository.ExchangeRateRepositoryImpl
import com.finsnap.app.data.repository.SettingsRepositoryImpl
import com.finsnap.app.data.repository.TransactionRepositoryImpl
import com.finsnap.app.domain.repository.CloudSyncRepository
import com.finsnap.app.domain.repository.ExchangeRateRepository
import com.finsnap.app.domain.repository.SettingsRepository
import com.finsnap.app.domain.repository.TransactionRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FinSnapDatabase =
        Room.databaseBuilder(
            context,
            FinSnapDatabase::class.java,
            "finsnap.db"
        ).fallbackToDestructiveMigration().build()

    @Provides
    fun provideTransactionDao(db: FinSnapDatabase): TransactionDao = db.transactionDao()

    @Provides
    fun provideExchangeRateDao(db: FinSnapDatabase): ExchangeRateDao = db.exchangeRateDao()
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                }
            )
            .build()

    @Provides
    @Singleton
    fun provideExchangeRateApi(client: OkHttpClient): ExchangeRateApi =
        Retrofit.Builder()
            .baseUrl(ExchangeRateApi.BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ExchangeRateApi::class.java)

    @Provides
    @Singleton
    fun provideFinSnapApi(client: OkHttpClient): FinSnapApi =
        Retrofit.Builder()
            .baseUrl(FinSnapApi.DEFAULT_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(FinSnapApi::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindTransactionRepository(impl: TransactionRepositoryImpl): TransactionRepository

    @Binds
    @Singleton
    abstract fun bindExchangeRateRepository(impl: ExchangeRateRepositoryImpl): ExchangeRateRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindCloudSyncRepository(impl: CloudSyncRepositoryImpl): CloudSyncRepository
}
