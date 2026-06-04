package com.example.qall.CALLING.data.repo

import android.content.Context
import android.media.AudioManager
import android.util.Log
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import io.getstream.video.android.core.StreamVideo
import javax.inject.Inject


class CallRepository @Inject constructor(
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
        Log.d("CallRepo", "Initiating call: callId=$callId, callerId=$callerId, receiverId=$receiverId")
        firestore.collection("calls").document(callId).set(callData)
    }

    fun listenForIncomingCalls(currentUserId: String, onCallReceived: (String, String) -> Unit) {
        Log.d("CallRepoDebug", "Starting listener for currentUserId: $currentUserId") // VERIFY THIS LOG APPEARS ON RECEIVER STARTUP

        firestore.collection("calls")
            .whereEqualTo("receiverId", currentUserId)
            .addSnapshotListener { snaps, error ->
                if (error != null) {
                    Log.e("CallRepoDebug", "Firestore listener error: ", error)
                    return@addSnapshotListener
                }

                if (snaps == null) {
                    Log.w("CallRepoDebug", "Snapshot is null. This shouldn't happen often.")
                    return@addSnapshotListener
                }

                // Log every change type for debugging
                if (snaps.documentChanges.isEmpty()) {
                    Log.d("CallRepoDebug", "Snapshot received, but no document changes (no new calls or updates). Total documents: ${snaps.documents.size}")
                } else {
                    Log.d("CallRepoDebug", "Snapshot received with ${snaps.documentChanges.size} document changes.")
                }


                snaps.documentChanges.forEach { change ->
                    val doc = change.document
                    val callId = doc.id
                    val callerId = doc.getString("callerId")
                    val status = doc.getString("status")

                    Log.d("CallRepoDebug", "Document Change Type: ${change.type} for Call ID: $callId")
                    Log.d("CallRepoDebug", "  Caller: $callerId, Receiver: ${doc.getString("receiverId")}, Status: $status")

                    when (change.type) {
                        DocumentChange.Type.ADDED -> {
                            // This is the one we expect to trigger for new calls
                            Log.d("CallRepoDebug", "++++ INCOMING CALL DETECTED (ADDED) ++++ ID: $callId, Caller: $callerId")
                            if (callerId != null && status == "ringing") { // Optional: Check status explicitly
                                onCallReceived(callId, callerId)
                            } else if (callerId == null) {
                                Log.e("CallRepoDebug", "Caller ID is null for new incoming call: $callId")
                            } else {
                                Log.d("CallRepoDebug", "New call detected, but status is not 'ringing' ($status).")
                            }
                        }
                        DocumentChange.Type.MODIFIED -> {
                            // Not strictly needed for your current model, but useful to see
                            Log.d("CallRepoDebug", "---- CALL MODIFIED ---- ID: $callId")
                        }
                        DocumentChange.Type.REMOVED -> {
                            // Expected when call ends
                            Log.d("CallRepoDebug", "---- CALL REMOVED ---- ID: $callId")
                        }
                    }
                }
            }
    }



    suspend fun acceptCall(callId: String) {
        val call = streamVideo.call("voice", callId)
        call.microphone.setEnabled(true)
        call.join()
        // set audio to Earpiece
        setAudioOutputToEarpiece(context = streamVideo.context)
        firestore.collection("calls").document(callId).update("status", "accepted")
    }

    suspend fun startCall(callId: String, receiverId: String) {
        val call = streamVideo.call("voice", callId)
        call.microphone.setEnabled(true)
        call.create(listOf(receiverId))
        call.join()
        setAudioOutputToEarpiece(context = streamVideo.context)

    }

    fun endCall(callId: String) {
        firestore.collection("calls").document(callId).delete()
        streamVideo.call("voice", callId).leave()
    }

    fun setAudioOutputToEarpiece(context: Context) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        try {
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            // Ensure speakerphone is off
            audioManager.isSpeakerphoneOn = false

            Log.d("AudioRouting", "Audio output set to Earpiece (MODE_IN_COMMUNICATION, Speakerphone OFF)")
        } catch (e: Exception) {
            Log.e("AudioRouting", "Error setting audio output: ${e.message}")
        }
    }


    fun listenToCallStatus(callId: String, onStatusChange: (String) -> Unit) {
        firestore.collection("calls").document(callId)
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

    fun listenToCallEnded(callId: String, onCallEnded: () -> Unit) {
        firestore.collection("calls").document(callId)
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


}
