package com.example.qall.CALLING.ui.mvvm

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qall.CALLING.data.repo.VideoCallRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import io.getstream.video.android.core.Call
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VideoCallViewModel @Inject constructor(
    private val repo: VideoCallRepo
) : ViewModel() {

    private val _callStatus = MutableLiveData("calling..")
    val callStatus: LiveData<String> get() = _callStatus

    private val _callEnded = MutableLiveData<Boolean>()
    val callEnded: LiveData<Boolean> get() = _callEnded

    val generatedCallId = MutableLiveData<String>()

    fun initiateCall(callerId: String, receiverId: String) = viewModelScope.launch {
        val callId = listOf(callerId, receiverId).sorted().joinToString("_")
        repo.initiateCall(callerId, receiverId, callId)
        repo.startCall(callId, receiverId)
        generatedCallId.postValue(callId)
    }


    fun acceptCall(callId: String) = viewModelScope.launch {
        repo.acceptCall(callId)
        _callStatus.postValue("accepted")
    }

    fun listenForIncomingCalls(currentUserId: String, onCallReceived: (String, String) -> Unit) {
        repo.listenForIncomingCalls(currentUserId, onCallReceived)
    }



    suspend fun endCall(callId: String) {
        repo.endCall(callId)
        _callStatus.postValue("ended")
    }

    fun listenToCallEnded(callId: String) {
        repo.listenToCallEnded(callId) {
            _callEnded.postValue(true)
        }
    }

    fun listenToCallStatus(callId: String) {
        repo.listenToCallStatus(callId) { status ->
            _callStatus.postValue(status)
        }
    }
}
