package com.example.qall.data.api

import android.net.Uri
import android.util.Log
import com.example.qall.data.model.Message
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import javax.inject.Inject


class FirebaseMessagesService @Inject constructor() {
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    // text message
    fun sendMessage(message: Message, onResult: (Boolean) -> Unit) {
        val senderRef = db.collection("messages").document(message.senderId)
            .collection(message.receiverId).document()
        val receiverRef = db.collection("messages").document(message.receiverId)
            .collection(message.senderId).document()

        val newMessage = message.copy(messageId = senderRef.id)

        val batch = db.batch()
        batch.set(senderRef, newMessage)
        batch.set(receiverRef, newMessage)

        batch.commit()
            .addOnSuccessListener { onResult(true) }
            .addOnFailureListener { onResult(false) }
    }

    fun loadMessages(currentUserId: String, otherUserId: String, onMessagesLoaded: (List<Message>) -> Unit) {
        db.collection("messages").document(currentUserId)
            .collection(otherUserId)
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onMessagesLoaded(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.toObjects(Message::class.java) ?: emptyList()
                onMessagesLoaded(list)
            }
    }

    fun clearChat(currentUserId: String, otherUserId: String, onResult: (Boolean) -> Unit) {
        val chatRef = db.collection("messages").document(currentUserId).collection(otherUserId)
        chatRef.get().addOnSuccessListener { snapshot ->
            val batch = db.batch()
            snapshot?.documents?.forEach { doc -> batch.delete(doc.reference) }
            batch.commit()
                .addOnSuccessListener { onResult(true) }
                .addOnFailureListener { onResult(false) }
        }.addOnFailureListener { onResult(false) }
    }

    fun markMessagesAsSeen(currentUserId: String, otherUserId: String, onResult: (Boolean) -> Unit) {
        val senderMessagesRef = db.collection("messages").document(otherUserId).collection(currentUserId)
        val receiverMessagesRef = db.collection("messages").document(currentUserId).collection(otherUserId)

        // Query all messages sent by otherUserId to currentUserId which are not seen yet
        senderMessagesRef.whereEqualTo("seen", false)
            .get()
            .addOnSuccessListener { senderSnapshot ->

                val batch = db.batch()

                // Update seen = true in sender's copy
                senderSnapshot.documents.forEach { doc ->
                    batch.update(doc.reference, "seen", true)
                }

                // Similarly update receiver's copy
                receiverMessagesRef.whereEqualTo("seen", false)
                    .get()
                    .addOnSuccessListener { receiverSnapshot ->
                        receiverSnapshot.documents.forEach { doc ->
                            batch.update(doc.reference, "seen", true)
                        }
                        batch.commit()
                            .addOnSuccessListener { onResult(true) }
                            .addOnFailureListener { onResult(false) }
                    }
                    .addOnFailureListener { onResult(false) }
            }
            .addOnFailureListener { onResult(false) }
    }

    // voice message
    fun sendVoiceMessage(
        audioUri: Uri,
        message: Message,
        onResult: (Boolean) -> Unit
    ) {
        val storageRef: StorageReference = storage.reference
            .child("voiceMessages")
            .child(message.senderId)
            .child("${System.currentTimeMillis()}.m4a")

        val uploadTask = storageRef.putFile(audioUri)

        uploadTask.addOnSuccessListener {
            storageRef.downloadUrl.addOnSuccessListener { downloadUrl ->

                val senderRef = db.collection("messages").document(message.senderId)
                    .collection(message.receiverId).document()
                val receiverRef = db.collection("messages").document(message.receiverId)
                    .collection(message.senderId).document()

                val newMessage = message.copy(
                    messageId = senderRef.id,
                    audioUrl = downloadUrl.toString(),
                    message = null,
                )

                val batch = db.batch()
                batch.set(senderRef, newMessage)
                batch.set(receiverRef, newMessage)

                batch.commit()
                    .addOnSuccessListener { onResult(true) }
                    .addOnFailureListener { e ->
                        Log.e("VoiceMessage", "Firestore commit failed: ${e.message}", e)
                        onResult(false)
                    }
            }.addOnFailureListener { e ->
                Log.e("VoiceMessage", "Download URL fetch failed: ${e.message}", e)
                onResult(false)
            }
        }.addOnFailureListener { e ->
            Log.e("VoiceMessage", "Audio upload failed: ${e.message}", e)
            onResult(false)
        }
    }


}

