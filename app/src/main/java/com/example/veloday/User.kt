package com.example.veloday

data class User(
    val uid: String = "",
    val shortId: String = "",
    val nickname: String = "",
    val avatarIndex: Int = 0,
    val description: String = "",
    val role: String = "",
    val city: String = ""
)