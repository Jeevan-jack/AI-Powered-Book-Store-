package com.jeevan.aibookstore

data class ReviewModel(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Float = 0f,
    val comment: String = "",
    val timestamp: Long = 0
)