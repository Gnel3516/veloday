package com.example.veloday

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.*

class ChatAdapter(
    private val messages: List<Message>,
    private val onMessageClick: (Message) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val TYPE_SENT = 1
    private val TYPE_RECEIVED = 2
    
    private val avatars = listOf(
        R.drawable.ic_velo_logo,
        android.R.drawable.ic_menu_compass,
        android.R.drawable.ic_menu_directions,
        android.R.drawable.btn_star_big_on
    )

    override fun getItemViewType(position: Int): Int {
        val currentUserId = FirebaseAuth.getInstance().currentUser?.uid
        return if (messages[position].senderId == currentUserId) TYPE_SENT else TYPE_RECEIVED
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_SENT) {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_message_sent, parent, false)
            SentViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_message_received, parent, false)
            ReceivedViewHolder(view)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val msg = messages[position]
        holder.itemView.setOnClickListener { onMessageClick(msg) }
        
        if (holder is SentViewHolder) holder.bind(msg)
        else if (holder is ReceivedViewHolder) holder.bind(msg)
    }

    override fun getItemCount() = messages.size

    private fun formatTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    inner class SentViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val txt = v.findViewById<TextView>(R.id.tv_message_text)
        val time = v.findViewById<TextView>(R.id.tv_message_time)
        fun bind(m: Message) { 
            txt.text = m.text 
            time.text = formatTime(m.timestamp)
        }
    }

    inner class ReceivedViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val txt = v.findViewById<TextView>(R.id.tv_message_text)
        val name = v.findViewById<TextView>(R.id.tv_sender_name)
        val time = v.findViewById<TextView>(R.id.tv_message_time)
        val avatar = v.findViewById<ImageView>(R.id.iv_sender_avatar)
        
        fun bind(m: Message) {
            txt.text = m.text
            name.text = m.senderName
            time.text = formatTime(m.timestamp)
            
            if (m.senderAvatarIndex in avatars.indices) {
                avatar?.setImageResource(avatars[m.senderAvatarIndex])
            }
        }
    }
}