package com.example.qall.ui.adapters

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Filter
import android.widget.Filterable
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.example.qall.CALLING.ui.activities.VideoCallActivity
import com.example.qall.R
import com.example.qall.data.model.CallData
import com.example.qall.CALLING.ui.activities.VoiceCallActivity
import com.example.qall.data.model.User
import com.example.qall.utils.PermissionsManager
import com.google.gson.Gson

class CallsAdapter(private var callList: List<User>) :
    RecyclerView.Adapter<CallsAdapter.CallViewHolder>(), Filterable {

    private var filteredList = callList.toMutableList()

    inner class CallViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val name: TextView = itemView.findViewById(R.id.callerName)
        val call: ImageView = itemView.findViewById(R.id.call)
        val video_call: ImageView = itemView.findViewById(R.id.video_call)
        // add more views as needed
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CallViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.calll_item, parent, false)
        return CallViewHolder(view)
    }

    override fun onBindViewHolder(holder: CallViewHolder, position: Int) {
        val item = filteredList[position]
        holder.name.text = item.displayName ?: "Unknown"
        holder.call.setOnClickListener {
            val context = holder.itemView.context
            val intent = Intent(context, VoiceCallActivity::class.java).apply {
                putExtra("receiverId", item.uid) // make sure uid is available
                putExtra("receiverName", item.displayName)
            }
            context.startActivity(intent)
        }

        holder.video_call.setOnClickListener {
            val context = holder.itemView.context
            val intent = Intent(context, VideoCallActivity::class.java).apply {
                putExtra("receiverId", item.uid)
                putExtra("receiverName", item.displayName)
            }
            context.startActivity(intent)
        }

        // bind other views
    }

    override fun getItemCount(): Int = filteredList.size

    override fun getFilter(): Filter {
        return object : Filter() {
            override fun performFiltering(constraint: CharSequence?): FilterResults {
                val query = constraint?.toString()?.lowercase()?.trim()
                val result = if (query.isNullOrEmpty()) {
                    callList
                } else {
                    callList.filter { it.displayName?.lowercase()?.contains(query) ?: false }
                }
                return FilterResults().apply { values = result }
            }

            override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                filteredList = (results?.values as? List<User>)?.toMutableList() ?: mutableListOf()
                notifyDataSetChanged()
            }
        }
    }

    fun updateList(newList: List<User>) {
        callList = newList
        filteredList = newList.toMutableList()
        notifyDataSetChanged()
    }
}
