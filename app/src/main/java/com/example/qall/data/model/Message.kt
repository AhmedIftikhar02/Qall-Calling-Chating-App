package com.example.qall.data.model

data class Message(
    val messageId: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val message: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val seen: Boolean = false,
    val audioUrl: String? = null, // url for voice message
    val audioDuration: Long? = null, // audio duration in ms
)
