package com.example.qall.CALLING.ui.activities

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.lifecycle.lifecycleScope
import com.example.qall.CALLING.ui.mvvm.VideoCallViewModel
import com.example.qall.databinding.ActivityVideoCallBinding
import com.example.qall.ui.mvvm.AuthViewModel
import com.example.qall.utils.PermissionsManager
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.AndroidEntryPoint
import io.getstream.video.android.compose.permission.LaunchCallPermissions
import io.getstream.video.android.compose.theme.VideoTheme
import io.getstream.video.android.compose.ui.components.call.activecall.CallContent
import io.getstream.video.android.compose.ui.components.call.controls.ControlActions
import io.getstream.video.android.core.StreamVideo
import kotlinx.coroutines.launch


@AndroidEntryPoint
class VideoCallActivity : AppCompatActivity() {


    private var callStartTime: Long = 0L
    private val callTimerHandler = Handler(Looper.getMainLooper())
    private val callTimerRunnable = object : Runnable {
        override fun run() {
            val elapsedSeconds = (System.currentTimeMillis() - callStartTime) / 1000
            val minutes = elapsedSeconds / 60
            val seconds = elapsedSeconds % 60
            val formattedTime = String.format("%02d:%02d", minutes, seconds)
            callTimerHandler.postDelayed(this, 1000)
        }
    }

    private val viewModel: VideoCallViewModel by viewModels()
    private val authViewModel: AuthViewModel by viewModels()
    private var currentCallId: String? = null
    private lateinit var binding: ActivityVideoCallBinding


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVideoCallBinding.inflate(layoutInflater)
        setContentView(binding.root)

        observeCallEnding()

        if (!PermissionsManager.arePermissionsGranted(this)) {
            PermissionsManager.requestPermissions(this)
            return // wait for user to grant
        }
        val callerId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val callIdFromIntent = intent.getStringExtra("callId")
        val receiverId = intent.getStringExtra("receiverId")
        val receiverName = intent.getStringExtra("receiverName")

        try {
            startVideoCall(callerId, callIdFromIntent, receiverId, receiverName)
            // Observe generated callId for caller side
            viewModel.generatedCallId.observe(this) { id ->
                if (id != null) currentCallId = id
            }

        }catch (e: Exception) {

            Log.d("errorCalling", "Error initializing video call: ${e.message}")
            finish() // Close the activity if initialization fails
            return
        }

    }

    private fun observeCallEnding() {
        viewModel.callEnded.observe(this) { ended ->
            if (ended) {
                finish() // Finish activity when the other side ends the call
            }
        }
    }



    private fun showVideoUI() {
        val callId = currentCallId ?: return
        var call = StreamVideo.instance().call("video", callId)

        binding.composeView.setContent {
            LaunchCallPermissions(call = call) {
                lifecycleScope.launch {
                    call.join(create = false).onError {
                        Toast.makeText(this@VideoCallActivity, "Join failed: ${it.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }

            VideoTheme {
                CallContent(
                    call = call
                )

            }

        }
    }


    private fun startVideoCall(callerId: String, callIdFromIntent: String?, receiverId: String?, receiverName: String?) {
        if (callIdFromIntent != null && receiverId == null) {
            // Receiver joining existing call
            val senderId = intent.getStringExtra("callerId") ?: "Unknown"
            authViewModel.fetchUserById(senderId)
            authViewModel.selectedUser.observe(this) { user ->
                binding.name.text = user?.displayName
            }
            currentCallId = callIdFromIntent
            viewModel.acceptCall(callIdFromIntent)

            viewModel.listenToCallStatus(callIdFromIntent)
            viewModel.listenToCallEnded(callIdFromIntent)

        } else if (receiverId != null) {
            // Caller initiating the call
            binding.name.text = receiverName ?: "Unknown"
            val callId = listOf(callerId, receiverId).sorted().joinToString("_")
            currentCallId = callId
            viewModel.initiateCall(callerId, receiverId)

            viewModel.listenToCallStatus(callId)
            viewModel.listenToCallEnded(callId)
        }

        // Show video call UI using Compose
        showVideoUI()

        binding.endCallButton.setOnClickListener {
            lifecycleScope.launch {
                endVideoCall()
            }
        }
    }



    private suspend fun endVideoCall() {
        val callId = currentCallId ?: run {
            Log.e("CallEnd", "Call ID is null during endCall")
            return
        }
        viewModel.endCall(callId)
        finish()
        currentCallId = null
    }


    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PermissionsManager.getRequestCode()) {
            if (PermissionsManager.arePermissionsGranted(this)) {
                recreate() // Now permissions granted, reload the activity
            } else {
                Toast.makeText(this, "Permissions required for video call", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }



    override fun onDestroy() {
        super.onDestroy()
    }

}