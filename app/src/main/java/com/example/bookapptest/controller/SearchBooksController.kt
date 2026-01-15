package com.example.bookapptest.controller

import com.example.bookapptest.model.BookItem
import com.example.bookapptest.model.BookResponse
import com.example.bookapptest.model.network.RetrofitInstance
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class SearchBooksController {

    // Callback interface to communicate with the View
    interface SearchCallback {
        fun onSuccess(bookResponse: List<BookItem>)
        fun onError(message: String)
    }

    // Search for books based on a query
    fun searchBooks(query: String, callback: SearchCallback) {
        val apiService = RetrofitInstance.api

        // Query with `intitle` and additional flexibility
        val Query = "intitle:$query OR $query"

        apiService.searchBooks(Query).enqueue(object : Callback<BookResponse> {
            override fun onResponse(call: Call<BookResponse>, response: Response<BookResponse>) {
                if (response.isSuccessful && response.body() != null) {
                    val bookItems = response.body()!!.items

                    // Post-filter books to exclude Russian language results
                    val filteredBooks = bookItems?.filter {
                        (it.volumeInfo.language ?: "").lowercase() != "ru" && // Exclude russian books
                                ((it.volumeInfo.pageCount ?: 0) > 0) // Ensure valid page count
                    }

                    // If no books pass the filter, show all fetched items
                    if (filteredBooks.isNullOrEmpty()) {
                        callback.onSuccess(bookItems ?: emptyList())
                    } else {
                        callback.onSuccess(filteredBooks)
                    }
                } else {
                    callback.onError("Failed to fetch data. Error code: ${response.code()}")
                }
            }

            override fun onFailure(call: Call<BookResponse>, t: Throwable) {
                callback.onError("Failed to fetch data: ${t.message}")
            }
        })
    }
}

