package com.example.veloday

data class ChatSummary(
    val otherUid: String = "",
    val otherName: String = "",
    val lastMessage: String = "",
    val timestamp: Long = 0,
    val unreadCount: Int = 0
)