package com.example.lab13.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.lab13.data.model.SearchItem

@Entity(tableName = "search_items")
data class SearchEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val description: String,
    val imageUrl: String? = null,
    val query: String // To link results to a query for caching
) {
    fun toSearchItem(): SearchItem {
        return SearchItem(
            id = id,
            title = title,
            description = description,
            imageUrl = imageUrl
        )
    }
}

fun SearchItem.toLocalEntity(query: String): SearchEntity {
    return SearchEntity(
        id = id,
        title = title,
        description = description,
        imageUrl = imageUrl,
        query = query
    )
}
