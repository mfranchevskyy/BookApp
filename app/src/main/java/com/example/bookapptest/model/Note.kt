package com.example.bookapptest.model

data class Note(
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
