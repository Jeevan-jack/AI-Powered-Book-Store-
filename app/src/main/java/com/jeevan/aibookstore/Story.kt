package com.jeevan.aibookstore

data class Story(
    var id: String = "",
    var userId: String = "",
    var title: String = "",
    var author: String = "",
    var genre: String = "",
    var content: String = "",
    var price: Double = 0.0,
    var imageUrl: String = "",
    var avgRating: Float = 0f
)