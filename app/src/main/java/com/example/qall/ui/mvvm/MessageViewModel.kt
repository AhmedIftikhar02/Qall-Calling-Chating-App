package com.example.qall.ui.mvvm

import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.qall.data.model.Message
import com.example.qall.data.repository.MessageRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
@HiltViewModel
class MessageViewModel @Inject constructor(
    private val repository: MessageRepo
) : ViewModel() {

    private val _messages = MutableLiveData<List<Message>>()
    val messages: LiveData<List<Message>> get() = _messages

    fun loadMessages(currentUserId: String, otherUserId: String) {
        repository.loadMessages(currentUserId, otherUserId) { loadedMessages ->
            _messages.postValue(loadedMessages)
        }
    }

    fun sendMessage(message: Message, onResult: (Boolean) -> Unit = {}) {
        repository.sendMessage(message, onResult)
    }

    fun clearChat(currentUserId: String, otherUserId: String, onResult: (Boolean) -> Unit) {
        repository.clearChat(currentUserId, otherUserId, onResult)
    }

    fun markMessagesAsSeen(currentUserId: String, otherUserId: String, onResult: (Boolean) -> Unit = {}) {
        repository.markMessagesAsSeen(currentUserId, otherUserId, onResult)
    }

    fun sendVoiceMessage(audioUri: Uri, message: Message, onResult: (Boolean) -> Unit = {}) {
        repository.sendVoiceMessage(audioUri, message, onResult)
    }

}
