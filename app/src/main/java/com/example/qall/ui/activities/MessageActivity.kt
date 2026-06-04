package com.example.qall.ui.activities

import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.qall.R
import com.example.qall.databinding.ActivityMessageBinding
import com.example.qall.data.api.FirebaseMessagesService
import com.example.qall.data.model.Message
import com.example.qall.data.repository.MessageRepo
import com.example.qall.ui.adapters.MessageAdapter
import com.example.qall.ui.mvvm.MessageViewModel
import com.example.qall.utils.GlobalFunctions.generateChatId
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.AndroidEntryPoint
import android.view.Menu
import android.view.MotionEvent
import android.view.View
import androidx.appcompat.app.AlertDialog
import com.example.qall.utils.GlobalFunctions.startButtonAnimation
import com.example.qall.utils.GlobalFunctions.stopButtonAnimation
import com.example.qall.utils.PermissionsManager
import com.example.qall.utils.PermissionsManager.arePermissionsGranted
import com.example.qall.utils.PermissionsManager.requestPermissions
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.ktx.storage
import java.io.File
import java.io.IOException
import java.util.UUID

@AndroidEntryPoint
class MessageActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMessageBinding
    private lateinit var viewModel: MessageViewModel
    private lateinit var adapter: MessageAdapter

    private lateinit var receiverId: String
    private lateinit var receiverName: String
    private lateinit var currentUserId: String
    private lateinit var chatId: String

    private var typingHandler = Handler(Looper.getMainLooper())
    private var typingStoppedRunnable: Runnable? = null

    private var mediaRecorder: MediaRecorder? = null
    private var audioFilePath: String = ""

    private var isRecordingStarted = false
    private var recordHandler: Handler? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMessageBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initData()
        setupToolbar()
        setupRecyclerView()
        setupViewModel()
        observeMessages()
        setupSendButton()
        observeTypingStatus()
        setupVoiceButton()
    }


    private fun setupVoiceButton() {
        recordHandler = Handler(Looper.getMainLooper())

        binding.sendVoice.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    if (PermissionsManager.arePermissionsGranted(this)) {
                        // Delay recording by 1 second
                        recordHandler?.postDelayed({
                            startRecording()
                            startButtonAnimation(view)
                            isRecordingStarted = true
                        }, 1000)
                    } else {
                        PermissionsManager.requestPermissions(this)
                        Toast.makeText(this, "Please grant audio & storage permissions", Toast.LENGTH_SHORT).show()
                    }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    // Cancel if not yet started
                    recordHandler?.removeCallbacksAndMessages(null)

                    if (isRecordingStarted) {
                        stopRecording()
                        stopButtonAnimation(view)
                        isRecordingStarted = false
                    }
                    true
                }

                else -> false
            }
        }
    }




    private fun startRecording() {
        val outputDir = cacheDir
        val outputFile = File.createTempFile("voice_", ".3gp", outputDir)
        audioFilePath = outputFile.absolutePath

        mediaRecorder = MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
            setOutputFile(audioFilePath)
            setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)

            try {
                prepare()
                start()
                Toast.makeText(this@MessageActivity, "Recording started...", Toast.LENGTH_SHORT).show()
            } catch (e: IOException) {
                Log.e("voiceError", "prepare() failed: ${e.message}")
            }
        }
    }

    private fun stopRecording() {
        mediaRecorder?.apply {
            stop()
            release()
        }
        mediaRecorder = null
        Toast.makeText(this, "Recording saved", Toast.LENGTH_SHORT).show()

        // Upload to Firebase Storage or send as message
        uploadAudioToFirebase(audioFilePath)
    }

    private fun uploadAudioToFirebase(audioFilePath: String) {
        val audioUri = Uri.fromFile(File(audioFilePath))

        // Get audio duration
        val mediaPlayer = MediaPlayer()
        mediaPlayer.setDataSource(audioFilePath)
        mediaPlayer.prepare()
        val duration = mediaPlayer.duration.toLong()
        mediaPlayer.release()

        val senderId = FirebaseAuth.getInstance().currentUser?.uid ?: return
          // Make sure this is defined somewhere

        val message = Message(
            senderId = senderId,
            receiverId = receiverId,
            audioDuration = duration,
            timestamp = System.currentTimeMillis(),
        )

        viewModel.sendVoiceMessage(audioUri, message) { success ->
            if (success) {
                Toast.makeText(this, "Voice message sent", Toast.LENGTH_SHORT).show()
                File(audioFilePath).delete() // Delete file after upload (optional)
            } else {
                Toast.makeText(this, "Failed to send voice message", Toast.LENGTH_SHORT).show()
            }
        }
    }




    private fun initData() {
        receiverId = intent.getStringExtra("receiverId") ?: ""
        receiverName = intent.getStringExtra("receiverName") ?: "Unknown"
        binding.toolbar.title = receiverName
        currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        chatId = generateChatId(currentUserId, receiverId)
    }
    private fun setupToolbar() {
        supportActionBar?.apply {
            binding.toolbar.title = receiverName

        }
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowTitleEnabled(true)
    }

    private fun setupRecyclerView() {
        adapter = MessageAdapter(currentUserId)
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@MessageActivity)
            adapter = this@MessageActivity.adapter
        }
    }

    private fun setupViewModel() {
        val repo = MessageRepo(FirebaseMessagesService())
        viewModel = ViewModelProvider(this, object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(MessageViewModel::class.java)) {
                    return MessageViewModel(repo) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        })[MessageViewModel::class.java]
    }

    private fun observeMessages() {
        viewModel.loadMessages(currentUserId, receiverId)
        viewModel.messages.observe(this) { messages ->
            adapter.submitList(messages)
            binding.recyclerView.scrollToPosition(messages.size - 1)
            Log.d("VoiceCheck", "Messages loaded: $messages")
            // Mark unseen messages as seen when messages load
            // Mark unseen messages as seen
            messages.filter { it.senderId == receiverId && !it.seen }
                .forEach { message ->
                    viewModel.markMessagesAsSeen(currentUserId, receiverId) { success ->
                        if (success) {
                            Log.d("MessageActivity", "Marked message as seen: ${message.messageId}")
                        } else {
                            Log.e("MessageActivity", "Failed to mark message as seen: ${message.messageId}")
                        }
                    }
                }
            Log.d("Load_Mess", if (messages.isNotEmpty()) "Fetched: $messages" else "No messages found.")
        }
    }


    private fun setupSendButton() {
        binding.sendButton.setOnClickListener {
            val text = binding.messageEditText.text.toString().trim()
            if (text.isEmpty()) {
                Toast.makeText(this, "Please enter a message", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val message = Message(
                messageId = "",
                senderId = currentUserId,
                receiverId = receiverId,
                message = text,
                timestamp = System.currentTimeMillis(),
                seen = false
            )

            viewModel.sendMessage(message)
            binding.messageEditText.setText("")
            updateTypingStatus("") // Stop typing when sent
        }



        binding.messageEditText.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {}

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateTypingStatus(currentUserId) // User is typing

                typingStoppedRunnable?.let { typingHandler.removeCallbacks(it) }
                typingStoppedRunnable = Runnable { updateTypingStatus("") }
                typingHandler.postDelayed(typingStoppedRunnable!!, 2000) // Reset after 2s

                // Toggle visibility based on EditText content
                if (s.isNullOrBlank()) {
                    binding.sendButton.visibility = View.GONE
                    binding.sendVoice.visibility = View.VISIBLE
                } else {
                    binding.sendButton.visibility = View.VISIBLE
                    binding.sendVoice.visibility = View.GONE
                }
            }
        })
    }

    private fun observeTypingStatus() {
        val db = FirebaseFirestore.getInstance()
        db.collection("messages")
            .document(chatId)
            .collection("meta")
            .document("typingStatus")
            .addSnapshotListener { snapshot, _ ->
                val typing = snapshot?.getString("typing")
                if (typing == receiverId) {
                    binding.toolbar.title = "typing..."
                } else {
                    binding.toolbar.title = receiverName
                }
            }
    }
    private fun updateTypingStatus(typingUserId: String) {
        val db = FirebaseFirestore.getInstance()
        db.collection("messages")
            .document(chatId)
            .collection("meta")
            .document("typingStatus")
            .set(mapOf("typing" to typingUserId))
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            R.id.action_call -> {
                Toast.makeText(this, "Call clicked", Toast.LENGTH_SHORT).show()
                true
            }
            R.id.action_video_call -> {
                Toast.makeText(this, "Video Call clicked", Toast.LENGTH_SHORT).show()
                true
            }
            R.id.action_clear_chat -> {
                clearChat()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun clearChat() {
        AlertDialog.Builder(this)
            .setTitle("Clear Chat")
            .setMessage("Are you sure you want to clear this chat?")
            .setPositiveButton("Yes") { _, _ ->
                viewModel.clearChat(currentUserId, receiverId) { success ->
                    if (success) {
                        Toast.makeText(this, "Chat cleared", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, "Failed to clear chat", Toast.LENGTH_SHORT).show()
                    }
                }

            }
            .setNegativeButton("No", null)
            .show()
    }


    override fun onPause() {
        super.onPause()
        updateTypingStatus("") // Ensure typing clears when user leaves
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.message_options_menu, menu)
        return true
    }


}
