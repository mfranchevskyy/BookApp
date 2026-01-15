package com.example.bookapptest.model.network

import com.example.bookapptest.model.BookResponse
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Query

interface ApiService {

    // Search for books by query
    @GET("volumes")
    fun searchBooks(
        @Query("q") query: String,                  // The search query
        @Query("maxResults") maxResults: Int = 10           // Limit the number of results
    ): Call<BookResponse>
}
