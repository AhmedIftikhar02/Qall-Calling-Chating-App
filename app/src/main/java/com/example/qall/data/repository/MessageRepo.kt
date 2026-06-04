package com.example.qall.data.repository


import android.net.Uri
import android.util.Log
import com.example.qall.data.api.FirebaseMessagesService
import com.example.qall.data.model.Message
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import javax.inject.Inject

class MessageRepo @Inject constructor(
    private val messageService: FirebaseMessagesService
) {

    fun sendMessage(message: Message, onResult: (Boolean) -> Unit) {
        messageService.sendMessage(message, onResult)
    }

    fun loadMessages(currentUserId: String, otherUserId: String, onMessagesLoaded: (List<Message>) -> Unit) {
        messageService.loadMessages(currentUserId, otherUserId, onMessagesLoaded)
    }

    fun clearChat(currentUserId: String, otherUserId: String, onResult: (Boolean) -> Unit) {
        messageService.clearChat(currentUserId, otherUserId, onResult)
    }


    fun markMessagesAsSeen(currentUserId: String, otherUserId: String, onResult: (Boolean) -> Unit) {
        messageService.markMessagesAsSeen(currentUserId, otherUserId, onResult)
    }

    fun sendVoiceMessage(audioUri: Uri, message: Message, onResult: (Boolean) -> Unit) {
        messageService.sendVoiceMessage(audioUri, message, onResult)
    }

}
