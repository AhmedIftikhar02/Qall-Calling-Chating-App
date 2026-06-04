package com.example.qall.data.model

//data class CallModel(
//    val callerName: String,
//    val callId: String = "",      // Unique ID for the call
//    val callerId: String = "",    // UID of the caller
//    val calleeId: String = "",    // UID of the callee
//    val callType: String = "voice", // "voice" or "video" (optional)
//    val status: String = "initiated", // "initiated", "accepted", "ended", etc.
//    val timestamp: Long = System.currentTimeMillis(),
//    val iceCandidates: List<IceCandidateModel>? = null,
//    val sdp: String? = null,
//)

data class CallData(
    val callerName: String,
    val callerId: String = "",
    val receiverId: String  = "",
    val callId: String  = "", // Unique ID for the call
    val isIncoming: Boolean = false, // true if the call is incoming, false if outgoing
    val receiverName: String? = null
)
