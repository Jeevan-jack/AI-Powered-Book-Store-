package com.jeevan.aibookstore

data class OrderModel(
    val orderId: String = "",
    val userId: String = "",
    val storyId: String = "",
    val storyTitle: String = "",
    val totalAmount: Double = 0.0,
    val finishType: String = "",
    val quantity: Int = 1,
    val customerName: String = "",
    val address: String = "",
    val phone: String = "",
    val status: String = "Ordered",
    val imageUrl: String = "",
    val timestamp: Any? = null
)