package com.example.qall.ui.adapters

import android.content.Intent
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Filter
import android.widget.Filterable
import androidx.recyclerview.widget.RecyclerView
import com.example.qall.R
import com.example.qall.data.model.User
import com.example.qall.databinding.ItemUserBinding
import com.example.qall.ui.activities.MessageActivity
import java.util.*

class UserAdapter(private var userList: List<User>) :
    RecyclerView.Adapter<UserAdapter.UserViewHolder>(), Filterable {

    private var filteredList: List<User> = userList

    inner class UserViewHolder(val binding: ItemUserBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val binding = ItemUserBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return UserViewHolder(binding)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = filteredList[position]
        with(holder.binding) {
            textViewName.text = user.displayName ?: "Unknown"
            imageViewProfile.setImageResource(R.drawable.user_icon) // Use your dummy image
        }
        val context = holder.itemView.context
        holder.itemView.setOnClickListener {
            val intent = Intent(context, MessageActivity::class.java).apply {
                putExtra("receiverId", user.uid)
                putExtra("receiverName", user.displayName)
            }
            context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = filteredList.size

    fun updateList(newList: List<User>) {
        userList = newList
        filteredList = newList
        notifyDataSetChanged()
    }

    override fun getFilter(): Filter {
        return object : Filter() {
            override fun performFiltering(constraint: CharSequence?): FilterResults {
                val query = constraint?.toString()?.lowercase(Locale.getDefault()) ?: ""
                val result = if (query.isEmpty()) userList
                else userList.filter {
                    it.displayName?.lowercase(Locale.getDefault())?.contains(query) == true
                }

                return FilterResults().apply { values = result }
            }

            override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                filteredList = results?.values as List<User>
                notifyDataSetChanged()
            }
        }
    }
}
