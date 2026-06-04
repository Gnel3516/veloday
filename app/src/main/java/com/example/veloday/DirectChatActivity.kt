package com.example.veloday

import android.content.Context
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class DirectChatActivity : AppCompatActivity() {

    private lateinit var database: DatabaseReference
    private lateinit var auth: FirebaseAuth
    private val messages = mutableListOf<Message>()
    private lateinit var adapter: ChatAdapter
    private var otherUid: String = ""
    private var otherName: String = ""
    private var userAvatar: Int = 0
    private var currentUserName: String = "Я"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_direct_chat)

        otherUid = intent.getStringExtra("other_uid") ?: ""
        otherName = intent.getStringExtra("other_name") ?: "Аноним"

        auth = FirebaseAuth.getInstance()
        val currentUid = auth.currentUser?.uid ?: ""

        val sharedPref = getSharedPreferences("VeloDayPrefs", Context.MODE_PRIVATE)
        userAvatar = sharedPref.getInt("user_avatar", 0)
        currentUserName = sharedPref.getString("user_nickname", "Я") ?: "Я"

        val roomId = if (currentUid < otherUid) "${currentUid}_${otherUid}" else "${otherUid}_${currentUid}"

        val dbUrl = "https://velo-day-8befa-default-rtdb.europe-west1.firebasedatabase.app"
        database = FirebaseDatabase.getInstance(dbUrl).getReference("direct_messages").child(roomId)

        findViewById<TextView>(R.id.tv_direct_name).text = otherName
        findViewById<ImageButton>(R.id.btn_back).setOnClickListener { finish() }

        val rvChat = findViewById<RecyclerView>(R.id.rv_direct_chat)
        val etMessage = findViewById<EditText>(R.id.et_direct_message)
        val btnSend = findViewById<ImageButton>(R.id.btn_direct_send)

        adapter = ChatAdapter(messages) {}
        rvChat.layoutManager = LinearLayoutManager(this).apply { stackFromEnd = true }
        rvChat.adapter = adapter

        btnSend.setOnClickListener {
            val text = etMessage.text.toString().trim()
            if (text.isNotEmpty()) {
                sendMessage(text)
                etMessage.text.clear()
            }
        }

        listenForMessages()
        markAsRead(currentUid)
    }

    private fun sendMessage(text: String) {
        val currentUid = auth.currentUser?.uid ?: return
        val timestamp = System.currentTimeMillis()

        val message = Message(
            senderId = currentUid,
            senderName = currentUserName,
            avatarIndex = userAvatar,
            text = text,
            timestamp = timestamp
        )
        
        // 1. Сохраняем сообщение
        database.push().setValue(message)

        // 2. Обновляем сводку чата для ОБОИХ пользователей
        val dbRoot = FirebaseDatabase.getInstance("https://velo-day-8befa-default-rtdb.europe-west1.firebasedatabase.app").reference
        
        // Для меня
        val mySummary = ChatSummary(otherUid, otherName, text, timestamp, 0)
        dbRoot.child("user_chats").child(currentUid).child(otherUid).setValue(mySummary)

        // Для собеседника (увеличиваем счетчик непрочитанных)
        dbRoot.child("user_chats").child(otherUid).child(currentUid).runTransaction(object : Transaction.Handler {
            override fun doTransaction(mutableData: MutableData): Transaction.Result {
                var summary = mutableData.getValue(ChatSummary::class.java)
                if (summary == null) {
                    summary = ChatSummary(currentUid, currentUserName, text, timestamp, 1)
                } else {
                    val newCount = summary.unreadCount + 1
                    summary = ChatSummary(currentUid, currentUserName, text, timestamp, newCount)
                }
                mutableData.value = summary
                return Transaction.success(mutableData)
            }
            override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {}
        })
    }

    private fun markAsRead(currentUid: String) {
        val chatRef = FirebaseDatabase.getInstance("https://velo-day-8befa-default-rtdb.europe-west1.firebasedatabase.app")
            .getReference("user_chats").child(currentUid).child(otherUid)
        
        chatRef.child("unreadCount").setValue(0)
    }

    private fun listenForMessages() {
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                messages.clear()
                for (postSnapshot in snapshot.children) {
                    val message = postSnapshot.getValue(Message::class.java)
                    if (message != null) messages.add(message)
                }
                adapter.notifyDataSetChanged()
                if (messages.isNotEmpty()) {
                    findViewById<RecyclerView>(R.id.rv_direct_chat).scrollToPosition(messages.size - 1)
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }
}