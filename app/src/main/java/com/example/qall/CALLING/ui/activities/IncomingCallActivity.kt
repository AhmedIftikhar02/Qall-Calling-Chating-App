package com.example.qall.CALLING.ui.activities

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import androidx.activity.viewModels
import com.example.qall.CALLING.ui.mvvm.CallViewModel
import com.example.qall.databinding.ActivityIncomingCallBinding
import com.example.qall.ui.mvvm.AuthViewModel
import dagger.hilt.android.AndroidEntryPoint
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.lifecycle.lifecycleScope
import com.example.qall.CALLING.ui.mvvm.VideoCallViewModel
import kotlinx.coroutines.launch

@AndroidEntryPoint
class IncomingCallActivity : AppCompatActivity() {

    private val viewModel: CallViewModel by viewModels()
    private lateinit var binding: ActivityIncomingCallBinding
    private val authViewModel: AuthViewModel by viewModels()
    private val videoViewModel: VideoCallViewModel by viewModels()

    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null


    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityIncomingCallBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val callerId = intent.getStringExtra("callerId") ?: "Unknown"
        val callId = intent.getStringExtra("callId") ?: return
        val calltype = intent.getStringExtra("callType") ?: return
        authViewModel.fetchUserById(callerId)
        authViewModel.selectedUser.observe(this) { user ->
            binding.callerName.text = user?.displayName ?: "Unknown"
        }
        when (calltype) {
            "video_call" -> {
                binding.name.text = "Incoming video call.."
            }
            "voice_call" -> {
                binding.name.text = "Incoming voice call.."
            }
        }

        // 👇 Add call end listeners here
        observeCallEnded(calltype, callId)

        binding.acceptButton.setOnClickListener {
            stopRingingAndVibrating()
            when (calltype) {
                "video_call" -> {

                    val intent = Intent(this, VideoCallActivity::class.java).apply {
                        putExtra("callId", callId)
                        putExtra("callerId", callerId)
                    }
                    startActivity(intent)
                    finish()
                }

                "voice_call" -> {
                    binding.name.text = "Incoming voice call.."
                    val intent = Intent(this, VoiceCallActivity::class.java).apply {
                        putExtra("callId", callId)
                        putExtra("callerId", callerId)
                    }
                    startActivity(intent)
                    finish()
                }
            }

        }

        binding.rejectButton.setOnClickListener {
            stopRingingAndVibrating()
            when (calltype) {
                "video_call" -> {
                    lifecycleScope.launch {
                        videoViewModel.endCall(callId)
                    }
                }

                "voice_call" -> {
                    viewModel.endCall(callId)
                }
            }
            finish()
        }

        startRingingAndVibrating()

    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun startRingingAndVibrating() {
        try {
            val uri: Uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ringtone = RingtoneManager.getRingtone(applicationContext, uri)
            ringtone?.audioAttributes = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            ringtone?.play()

            vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator
            val pattern = longArrayOf(0, 1000, 1000) // delay, vibrate, sleep
            vibrator?.vibrate(
                VibrationEffect.createWaveform(pattern, 0) // 0 = repeat
            )

        } catch (e: Exception) {
            Log.e("IncomingCall", "Error playing ringtone: ${e.message}")
        }


    }

    private fun observeCallEnded(callType: String, callId: String) {
        when (callType) {
            "video_call" -> {
                videoViewModel.listenToCallEnded(callId)
                videoViewModel.callEnded.observe(this) { ended ->
                    if (ended == true) {
                        stopRingingAndVibrating()
                        finish()
                    }
                }
            }

            "voice_call" -> {
                viewModel.listenToCallEnded(callId)
                viewModel.callEnded.observe(this) { ended ->
                    if (ended == true) {
                        stopRingingAndVibrating()
                        finish()
                    }
                }
            }
        }
    }


    private fun stopRingingAndVibrating() {
        try {
            ringtone?.stop()
            vibrator?.cancel()
        } catch (e: Exception) {
            Log.e("IncomingCall", "Error stopping ringtone/vibration: ${e.message}")
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopRingingAndVibrating()
    }

}