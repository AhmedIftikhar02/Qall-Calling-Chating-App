package com.example.qall.ui.adapters

import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.qall.R
import com.example.qall.data.model.Message
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MessageAdapter(private val currentUserId: String) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private var messages: List<Message> = listOf()

    fun submitList(newMessages: List<Message>) {
        messages = newMessages
        Log.d("MessageAdapter", "submitList: $messages")
        notifyDataSetChanged()
    }
    companion object {
        fun formatTimestamp(timestamp: String): String {
            return try {
                val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
                val date = Date(timestamp.toLong())
                sdf.format(date)
            } catch (e: Exception) {
                ""
            }
        }
    }
    override fun getItemViewType(position: Int): Int {
        val message = messages[position]
        return when {
            message.senderId == currentUserId && !message.audioUrl.isNullOrEmpty() -> 2 // Sent voice
            message.senderId != currentUserId && !message.audioUrl.isNullOrEmpty() -> 3 // Received voice
            message.senderId == currentUserId -> 1 // Sent text
            else -> 0 // Received text
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            1 -> SentTextViewHolder(inflater.inflate(R.layout.item_message_sent, parent, false))
            0 -> ReceivedTextViewHolder(inflater.inflate(R.layout.item_message_received, parent, false))
            2 -> SentVoiceViewHolder(inflater.inflate(R.layout.item_sender_voice, parent, false))
            3 -> ReceivedVoiceViewHolder(inflater.inflate(R.layout.item_reciever_voice, parent, false))
            else -> throw IllegalArgumentException("Invalid view type")
        }
    }

    override fun getItemCount(): Int = messages.size

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val message = messages[position]
        when (holder) {
            is SentTextViewHolder -> holder.bind(message)
            is ReceivedTextViewHolder -> holder.bind(message)
            is SentVoiceViewHolder -> holder.bind(message)
            is ReceivedVoiceViewHolder -> holder.bind(message)
        }
    }

    class SentTextViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        fun bind(message: Message) {
            itemView.findViewById<TextView>(R.id.textMessage).text = message.message
            itemView.findViewById<TextView>(R.id.textTime).text = formatTimestamp(message.timestamp.toString())
            val seenTick = itemView.findViewById<ImageView>(R.id.imageStatus)
            if (message.seen) {
                seenTick.setColorFilter(ContextCompat.getColor(itemView.context, R.color.blue_tick))
            } else {
                seenTick.setColorFilter(ContextCompat.getColor(itemView.context, R.color.text_secondary_dark))
            }
        }
    }

    class ReceivedTextViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        fun bind(message: Message) {
            itemView.findViewById<TextView>(R.id.textMessage).text = message.message
            itemView.findViewById<TextView>(R.id.textTime).text = formatTimestamp(message.timestamp.toString())
        }
    }


    // Base Voice ViewHolder with all playback logic
    abstract class VoiceViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private var mediaPlayer: MediaPlayer? = null
        private var isPlaying = false
        private val handler = Handler(Looper.getMainLooper())

        private val btnPlay: ImageView = itemView.findViewById(R.id.btnPlayVoice)
        private val seekBar: SeekBar = itemView.findViewById(R.id.seekBarVoice)
        private val tvDuration: TextView = itemView.findViewById(R.id.tvDuration)
        private val time: TextView = itemView.findViewById(R.id.timeVoice)
        private val seen_tick: ImageView = itemView.findViewById(R.id.voiceTick)

        fun bind(message: Message) {
            time.text = formatTimestamp(message.timestamp.toString())
            if (message.seen) {
                seen_tick.setColorFilter(ContextCompat.getColor(itemView.context, R.color.blue_tick))
            } else {
                seen_tick.setColorFilter(ContextCompat.getColor(itemView.context, R.color.text_secondary_dark))
            }
            // Reset UI
            btnPlay.setImageResource(R.drawable.play)
            tvDuration.text = "0:00"
            seekBar.progress = 0
            seekBar.max = 100

            btnPlay.setOnClickListener {
                if (isPlaying) {
                    pauseAudio()
                } else {
                    playAudio(message.audioUrl)
                }
            }
        }

        private fun playAudio(audioUrl: String?) {
            if (audioUrl.isNullOrEmpty()) return

            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(audioUrl)
                prepareAsync()
                setOnPreparedListener {
                    start()
                    this@VoiceViewHolder.isPlaying = true
                    btnPlay.setImageResource(R.drawable.pause)

                    seekBar.max = duration
                    updateSeekBar()

                    setOnCompletionListener {
                        btnPlay.setImageResource(R.drawable.play)
                        this@VoiceViewHolder.isPlaying = false
                        seekBar.progress = 0
                        tvDuration.text = formatTime(0)
                    }
                }
            }
        }

        private fun pauseAudio() {
            mediaPlayer?.pause()
            isPlaying = false
            btnPlay.setImageResource(R.drawable.play)
        }

        private fun updateSeekBar() {
            handler.post(object : Runnable {
                override fun run() {
                    mediaPlayer?.let {
                        seekBar.progress = it.currentPosition
                        tvDuration.text = formatTime(it.currentPosition)
                        if (isPlaying) handler.postDelayed(this, 500)
                    }
                }
            })
        }

        private fun formatTime(milliseconds: Int): String {
            val minutes = (milliseconds / 1000) / 60
            val seconds = (milliseconds / 1000) % 60
            return String.format("%d:%02d", minutes, seconds)
        }

        // Cleanup MediaPlayer to prevent leaks
        fun releasePlayer() {
            mediaPlayer?.release()
            mediaPlayer = null
            isPlaying = false
            handler.removeCallbacksAndMessages(null)
        }
    }

    // Sender Voice Holder extending the base class
    class SentVoiceViewHolder(itemView: View) : VoiceViewHolder(itemView)

    // Receiver Voice Holder extending the base class
    class ReceivedVoiceViewHolder(itemView: View) : VoiceViewHolder(itemView)


}