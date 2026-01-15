package com.example.bookapptest.model.network

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitInstance {

    // Base URL for the Google Books API
    private const val BASE_URL = "https://www.googleapis.com/books/v1/"

    // Lazy initialization of Retrofit and ApiService
    val api: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create()) // Convert JSON to Kotlin objects
            .build()
            .create(ApiService::class.java)
    }
}
