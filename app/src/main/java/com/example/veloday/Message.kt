package com.example.veloday

class Message {
    var senderId: String = ""
    var senderName: String = ""
    var senderAvatarIndex: Int = 0
    var text: String = ""
    var timestamp: Long = 0

    constructor() // Обязательно для Firebase

    constructor(senderId: String, senderName: String, avatarIndex: Int, text: String, timestamp: Long) {
        this.senderId = senderId
        this.senderName = senderName
        this.senderAvatarIndex = avatarIndex
        this.text = text
        this.timestamp = timestamp
    }
}