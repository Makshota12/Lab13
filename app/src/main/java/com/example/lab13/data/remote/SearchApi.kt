package com.example.lab13.data.remote

import com.example.lab13.data.model.SearchItem
import retrofit2.http.GET
import retrofit2.http.Query

interface SearchApi {
    @GET("search")
    suspend fun search(@Query("q") query: String): List<SearchItem>
}
