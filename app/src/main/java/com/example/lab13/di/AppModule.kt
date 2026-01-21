package com.example.lab13.di

import android.content.Context
import androidx.room.Room
import com.example.lab13.data.local.SearchDao
import com.example.lab13.data.local.SearchDatabase
import com.example.lab13.data.remote.SearchApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideSearchDatabase(@ApplicationContext context: Context): SearchDatabase {
        return Room.databaseBuilder(
            context,
            SearchDatabase::class.java,
            "search_database"
        ).build()
    }

    @Provides
    @Singleton
    fun provideSearchDao(database: SearchDatabase): SearchDao {
        return database.searchDao()
    }

    @Provides
    @Singleton
    fun provideSearchApi(): SearchApi {
        return Retrofit.Builder()
            .baseUrl("https://api.example.com/") // Placeholder
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SearchApi::class.java)
    }
}
