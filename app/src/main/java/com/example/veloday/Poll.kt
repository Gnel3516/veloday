package com.example.veloday

data class Poll(
    var id: String = "",
    var authorUid: String = "",
    var authorName: String = "",
    var question: String = "",
    var options: List<String> = listOf(),
    var votes: Map<String, Int> = mapOf(), // UID -> Index of selected option
    var timestamp: Long = 0,
    var isAnonymous: Boolean = false
) {
    constructor() : this("", "", "", "", listOf(), mapOf(), 0, false)
}