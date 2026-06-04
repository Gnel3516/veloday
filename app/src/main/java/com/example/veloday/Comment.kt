package com.example.veloday

data class Comment(
    var id: String = "",
    var senderId: String = "",
    var senderName: String = "",
    var senderAvatarIndex: Int = 0,
    var text: String = "",
    var timestamp: Long = 0
) {
    constructor() : this("", "", "", 0, "", 0)
}