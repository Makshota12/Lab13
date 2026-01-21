package com.example.lab13.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [SearchEntity::class, SearchHistoryEntity::class], version = 1, exportSchema = false)
abstract class SearchDatabase : RoomDatabase() {
    abstract fun searchDao(): SearchDao
}
