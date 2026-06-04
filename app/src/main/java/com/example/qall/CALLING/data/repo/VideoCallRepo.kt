package com.example.qall.CALLING.data.repo

import android.content.Context
import android.media.AudioManager
import android.util.Log
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import io.getstream.video.android.compose.ui.components.video.VideoRendererView
import io.getstream.video.android.core.Call
import io.getstream.video.android.core.StreamVideo

import javax.inject.Inject

class VideoCallRepo @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val streamVideo: StreamVideo
) {
    fun initiateCall(callerId: String, receiverId: String, callId: String) {
        val callData = mapOf(
            "callerId" to callerId,
            "receiverId" to receiverId,
            "status" to "ringing",
            "timestamp" to FieldValue.serverTimestamp()
        )
        firestore.collection("video_calls").document(callId).set(callData)
    }

    fun listenForIncomingCalls(currentUserId: String, onCallReceived: (String, String) -> Unit) {
        firestore.collection("video_calls")
            .whereEqualTo("receiverId", currentUserId)
            .addSnapshotListener { snaps, error ->
                if (error != null || snaps == null) return@addSnapshotListener

                for (change in snaps.documentChanges) {
                    val doc = change.document
                    val callId = doc.id
                    val callerId = doc.getString("callerId")
                    val status = doc.getString("status")

                    if (change.type == DocumentChange.Type.ADDED && status == "ringing") {
                        if (!callerId.isNullOrEmpty()) {
                            onCallReceived(callId, callerId)
                        }
                    }
                }
            }
    }


    suspend fun startCall(callId: String, receiverId: String) {
        val call = streamVideo.call("video", callId)
        call.camera.setEnabled(true)
        call.microphone.setEnabled(true)
        call.create(listOf(receiverId))
        call.join()
    }

    suspend fun acceptCall(callId: String) {
        val call = streamVideo.call("video", callId)
        call.camera.setEnabled(true)
        call.microphone.setEnabled(true)
        call.join()
        firestore.collection("video_calls").document(callId).update("status", "accepted")
    }

    suspend fun endCall(callId: String) {
        streamVideo.call("video", callId).cleanup()
        streamVideo.call("video", callId).leave()
        streamVideo.call("video", callId).end()
        firestore.collection("video_calls").document(callId).delete()
    }


    fun listenToCallEnded(callId: String, onCallEnded: () -> Unit) {
        firestore.collection("video_calls").document(callId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("CallRepo", "Error listening to call end: ${error.message}")
                    return@addSnapshotListener
                }

                if (snapshot == null || !snapshot.exists()) {
                    Log.d("CallRepo", "Call document deleted. Call ended.")
                    onCallEnded()
                }
            }
    }

    private fun setAudioOutputToEarpiece(context: Context) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        audioManager.isSpeakerphoneOn = false
    }


    fun listenToCallStatus(callId: String, onStatusChange: (String) -> Unit) {
        firestore.collection("video_calls").document(callId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("CallRepo", "Error listening to call status: ${error.message}")
                    return@addSnapshotListener
                }

                if (snapshot != null && snapshot.exists()) {
                    val status = snapshot.getString("status") ?: return@addSnapshotListener
                    Log.d("CallRepo", "Call status changed to: $status")
                    onStatusChange(status)
                }
            }
    }





}
