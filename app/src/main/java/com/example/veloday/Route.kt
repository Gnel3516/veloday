package com.example.veloday

data class Route(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val distance: String = "",
    val region: String = "",
    val type: String = "",
    val pointsData: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val timestamp: Long = 0,
    val meetingTime: String = "",
    val duration: String = "",
    val participantsCount: Int = 0
)