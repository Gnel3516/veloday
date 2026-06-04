package com.example.veloday

data class Review(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val avatarIndex: Int = 0,
    val text: String = "",
    val timestamp: Long = 0
)
