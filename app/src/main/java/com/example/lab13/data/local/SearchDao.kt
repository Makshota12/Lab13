package com.example.lab13.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SearchDao {
    @Query("SELECT * FROM search_items WHERE `query` LIKE '%' || :query || '%' OR title LIKE '%' || :query || '%'")
    fun searchLocal(query: String): Flow<List<SearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SearchEntity>)

    @Query("SELECT `query` FROM search_history WHERE `query` LIKE '%' || :query || '%' ORDER BY timestamp DESC LIMIT 5")
    fun getSimilarQueries(query: String): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuery(history: SearchHistoryEntity)
}
