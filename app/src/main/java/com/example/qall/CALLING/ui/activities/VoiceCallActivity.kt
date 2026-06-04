package com.example.qall.CALLING.ui.activities
import android.content.Context
import android.media.AudioManager
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.activity.viewModels
import com.example.qall.CALLING.ui.mvvm.CallViewModel
import com.example.qall.R
import com.example.qall.data.model.CallData
import com.example.qall.databinding.ActivityVoiceCallBinding
import com.example.qall.ui.mvvm.AuthViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.ktx.Firebase
import com.google.gson.Gson
import dagger.hilt.android.AndroidEntryPoint
import io.getstream.video.android.core.StreamVideo

@AndroidEntryPoint
class VoiceCallActivity : AppCompatActivity() {

    private var callStartTime: Long = 0L
    private val callTimerHandler = Handler(Looper.getMainLooper())
    private val callTimerRunnable = object : Runnable {
        override fun run() {
            val elapsedSeconds = (System.currentTimeMillis() - callStartTime) / 1000
            val minutes = elapsedSeconds / 60
            val seconds = elapsedSeconds % 60
            val formattedTime = String.format("%02d:%02d", minutes, seconds)
            binding.statusText.text = formattedTime
            callTimerHandler.postDelayed(this, 1000)
        }
    }

    private val viewModel: CallViewModel by viewModels()
    private val authViewModel: AuthViewModel by viewModels()
    private lateinit var binding: ActivityVoiceCallBinding

    private lateinit var audioManager: AudioManager
    private var isSpeakerOn = false
    private var isMicrophoneMuted = false
    private var currentCallId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVoiceCallBinding.inflate(layoutInflater)
        setContentView(binding.root)
        observeCallEnding()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        isSpeakerOn = false
        isMicrophoneMuted = false

        val callerId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val callIdFromIntent = intent.getStringExtra("callId")
        val receiverId = intent.getStringExtra("receiverId")
        val receiverName = intent.getStringExtra("receiverName")

        binding.nameText.text = receiverName ?: "Unknown"

        // Start call (receiver joins or caller initiates)
        startCall(callerId, callIdFromIntent, receiverId, receiverName)

        // Observe generated callId for caller side
        viewModel.generatedCallId.observe(this) { id ->
            if (id != null) currentCallId = id
        }

        binding.speakerButton.setOnClickListener { toggleSpeakerphone() }
        binding.muteButton.setOnClickListener { toggleMute() }
        binding.endCallButton.setOnClickListener { endCall() }

        observeCallStatus()
    }

    private fun observeCallEnding() {
        viewModel.callEnded.observe(this) { ended ->
            if (ended) {
                stopCallTimer()
                finish() // 🔁 Finish this activity if other side ends the call
                endCall()
            }
        }
    }

    private fun observeCallStatus() {
        viewModel.callStatus.observe(this) { status ->
            when (status) {
                "accepted" -> {
                    // add 5 seconds delay to start the timer
                    binding.statusText.text = "Accepted"
                    callTimerHandler.postDelayed({
                        binding.statusText.text = "Please wait..."
                    }, 1000) // Start timer after 5 seconds
                    callTimerHandler.postDelayed({
                        startCallTimer()
                    }, 3000) // Start timer after 5 seconds
                }
                "ended" -> {
                    stopCallTimer()
                    binding.statusText.text = "Call Ended"
                }
                else -> {
                    binding.statusText.text = status.capitalize()
                }
            }
        }
    }


    private fun startCall(
        callerId: String,
        callIdFromIntent: String?,
        receiverId: String?,
        receiverName: String?
    ) {
        if (callIdFromIntent != null && receiverId == null) {
            // Receiver joining existing call
            val senderId = intent.getStringExtra("callerId") ?: "Unknown"
            authViewModel.fetchUserById(senderId)
            authViewModel.selectedUser.observe(this) { user ->
                binding.nameText.text = user?.displayName ?: "Unknown"
            }
            currentCallId = callIdFromIntent
            viewModel.acceptCall(callIdFromIntent)

            // ✅ Start listening for call status
            viewModel.listenToCallStatus(callIdFromIntent)
            viewModel.listenToCallEnded(callIdFromIntent) // for receiver

        } else if (receiverId != null) {
            // Caller initiating the call
            binding.nameText.text = receiverName ?: "Unknown"
            val callId = listOf(callerId, receiverId).sorted().joinToString("_")
            currentCallId = callId
            viewModel.initiateCall(callerId, receiverId)

            // ✅ Start listening for call status
            viewModel.listenToCallStatus(callId)
            viewModel.listenToCallEnded(callId) // for caller
        }
    }

    private fun toggleSpeakerphone() {
        if (isSpeakerOn) {
            setAudioToEarpiece()
        } else {
            setAudioToSpeaker()
        }
    }

    private fun setAudioToEarpiece() {
        try {
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager.isSpeakerphoneOn = false
            isSpeakerOn = false
            binding.speakerButton.setImageResource(R.drawable.speaker_off)
            Log.d("AudioRouting", "Audio output set to Earpiece.")
        } catch (e: Exception) {
            Log.e("AudioRouting", "Error setting audio to earpiece: ${e.message}")
        }
    }

    private fun setAudioToSpeaker() {
        try {
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager.isSpeakerphoneOn = true
            isSpeakerOn = true
            binding.speakerButton.setImageResource(R.drawable.speaker_on)
            Log.d("AudioRouting", "Audio output set to Speaker.")
        } catch (e: Exception) {
            Log.e("AudioRouting", "Error setting audio to speaker: ${e.message}")
        }
    }

    private fun toggleMute() {
        val callId = currentCallId ?: run {
            Log.e("AudioControl", "Call ID is null for mute toggle")
            return
        }

        val call = StreamVideo.instance().call("voice", callId)
        isMicrophoneMuted = !isMicrophoneMuted
        call.microphone.setEnabled(!isMicrophoneMuted)

        if (isMicrophoneMuted) {
            binding.muteButton.setImageResource(R.drawable.mic_off)
            Log.d("AudioControl", "Microphone muted.")
        } else {
            binding.muteButton.setImageResource(R.drawable.mic_on)
            Log.d("AudioControl", "Microphone unmuted.")
        }
    }

    private fun endCall() {
        val callId = currentCallId ?: run {
            Log.e("CallEnd", "Call ID is null during endCall")
            return
        }

        viewModel.endCall(callId)
        finish()
    }

    private fun startCallTimer() {
        callStartTime = System.currentTimeMillis()
        callTimerHandler.post(callTimerRunnable)
    }

    private fun stopCallTimer() {
        callTimerHandler.removeCallbacks(callTimerRunnable)
    }


    override fun onDestroy() {
        super.onDestroy()
        stopCallTimer()
        if (::audioManager.isInitialized) {
            audioManager.isSpeakerphoneOn = false
            audioManager.mode = AudioManager.MODE_NORMAL
            Log.d("AudioRouting", "Audio mode reset to normal on destroy.")
        }
    }
}
