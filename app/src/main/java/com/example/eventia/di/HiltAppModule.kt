package com.example.eventia.di

import android.content.Context
import androidx.room3.Room.databaseBuilder
import com.example.eventia.api.AuthInterceptor
import com.example.eventia.api.EventiaAPI
import com.example.eventia.db.AppDatabase
import com.example.eventia.repositories.AuthRepository
import com.example.eventia.repositories.AuthRepositoryImpl
import com.example.eventia.repositories.EventRepository
import com.example.eventia.repositories.EventRepositoryImpl
import com.example.eventia.repositories.FavoriteRepository
import com.example.eventia.repositories.FavoriteRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
class HiltAppModule {

    @Provides
    @Singleton
    fun provideApi(authInterceptor: AuthInterceptor): EventiaAPI {
        val client = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(EventiaAPI::class.java)
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return databaseBuilder<AppDatabase>(context, AppDatabase.DB_NAME).build()
    }

    // Cuando alguien pide la interfaz, Hilt le entrega la implementación
    @Provides
    @Singleton
    fun provideEventRepository(impl: EventRepositoryImpl): EventRepository = impl

    @Provides
    @Singleton
    fun provideFavoriteRepository(impl: FavoriteRepositoryImpl): FavoriteRepository = impl

    @Provides
    @Singleton
    fun provideAuthRepository(impl: AuthRepositoryImpl): AuthRepository = impl

    companion object {
        const val BASE_URL = "https://eventia.jmacboy.dev/api/"
    }
}
