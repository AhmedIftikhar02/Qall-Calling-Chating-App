package com.example.qall

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.qall.CALLING.ui.activities.IncomingCallActivity
import com.example.qall.CALLING.ui.mvvm.CallViewModel
import com.example.qall.CALLING.ui.mvvm.VideoCallViewModel
import com.example.qall.databinding.ActivityMainBinding
import com.example.qall.ui.Fragments.CallsFragment
import com.example.qall.ui.Fragments.MessagesFragment
import com.example.qall.ui.mvvm.AuthViewModel
import com.example.qall.utils.GlobalFunctions.replaceFragmentWithAnimation
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val messagesFragment = MessagesFragment()
    private val callsFragment = CallsFragment()
    private val viewModel: CallViewModel by viewModels()
    private val videoCallViewModel: VideoCallViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        listnerForCalls()
        listnerForVideoCalls()

        setupBottomNavigation()
        // Load default fragment
        supportFragmentManager.beginTransaction()
            .replace(binding.fragmentContainer.id, messagesFragment)
            .commit()
    }

    private fun listnerForVideoCalls() {
        // Start listening for incoming video calls
        val currentUserId = FirebaseAuth.getInstance().currentUser?.uid

        currentUserId?.let {
            videoCallViewModel.listenForIncomingCalls(it) { callId, callerId ->
                Log.d("currentUserId", "Current User ID: $currentUserId")
                // Open IncomingCallActivity
                Log.d("Incoming_call", "Incoming video call from $callerId with call ID $callId")
                val intent = Intent(this, IncomingCallActivity::class.java).apply {
                    putExtra("callId", callId)
                    putExtra("callerId", callerId)
                    putExtra("callType", "video_call")
                }
                startActivity(intent)
            }
        }
    }

    private fun listnerForCalls() {
        // Start listening for incoming calls
        val currentUserId = FirebaseAuth.getInstance().currentUser?.uid

        currentUserId?.let {
            viewModel.listenForCalls(it) { callId, callerId ->
                Log.d("currentUserId", "Current User ID: $currentUserId")
                // Open IncomingCallActivity
                Log.d("Incoming_call", "Incoming call from $callerId with call ID $callId")
                val intent = Intent(this, IncomingCallActivity::class.java).apply {
                    putExtra("callId", callId)
                    putExtra("callerId", callerId)
                    putExtra("callType", "voice_call")
                }
                startActivity(intent)
            }
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { menuItem ->
            when(menuItem.itemId) {
                R.id.navigation_messages -> {
                    switchFragment(messagesFragment)
                    true
                }
                R.id.navigation_calls -> {
                    switchFragment(callsFragment)
                    true
                }
                else -> false
            }
        }
    }

    private fun switchFragment(fragment: Fragment) {
        supportFragmentManager.replaceFragmentWithAnimation(
            containerId = binding.fragmentContainer.id,
            fragment = fragment
        )
    }


}





//        authViewModel.user.observe(this) { user ->
//            binding.tvWelcome.text = if (user != null) {
//                "Welcome, ${user.displayName ?: "No Name"}!"
//            } else {
//                "User not logged in"
//            }
//        }

//authViewModel.setCurrentUserIfLoggedIn()