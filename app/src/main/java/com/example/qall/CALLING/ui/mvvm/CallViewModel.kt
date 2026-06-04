package com.example.qall.CALLING.ui.mvvm

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qall.CALLING.data.repo.CallRepository
import com.google.firebase.firestore.ListenerRegistration
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CallViewModel @Inject constructor(private val repo: CallRepository) : ViewModel() {
    val callStatus = MutableLiveData("calling..")

    private val _generatedCallId = MutableLiveData<String>()
    val generatedCallId: LiveData<String> get() = _generatedCallId

    private val _callEnded = MutableLiveData<Boolean>()
    val callEnded: LiveData<Boolean> get() = _callEnded


    fun initiateCall(callerId: String, receiverId: String) = viewModelScope.launch {
        val callId = listOf(callerId, receiverId).sorted().joinToString("_")
        _generatedCallId.postValue(callId) // ✅ Expose callId
        repo.initiateCall(callerId, receiverId, callId)
        repo.startCall(callId, receiverId)
    }


    fun listenForCalls(currentUserId: String, onIncoming: (String, String) -> Unit) {
        repo.listenForIncomingCalls(currentUserId, onIncoming)
    }

    fun acceptCall(callId: String) = viewModelScope.launch {
        repo.acceptCall(callId)
//        callStatus.postValue("accepted")
    }

    fun endCall(callId: String) {
        repo.endCall(callId)
//        callStatus.postValue("ended")
    }

    fun listenToCallStatus(callId: String) {
        repo.listenToCallStatus(callId) { status ->
            callStatus.postValue(status)
        }
    }

    fun listenToCallEnded(callId: String) {
        repo.listenToCallEnded(callId) {
            _callEnded.postValue(true)
        }
    }

}
