package com.example.veloday

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class ChatActivity : AppCompatActivity() {

    private lateinit var database: DatabaseReference
    private lateinit var auth: FirebaseAuth
    private val messages = mutableListOf<Message>()
    private lateinit var adapter: ChatAdapter
    private var userRole: String = "cyclists"
    private var userCity: String = "Москва"
    private var userNickname: String = "Аноним"
    private var userAvatar: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        try {
            setContentView(R.layout.activity_chat)

            val sharedPref = getSharedPreferences("VeloDayPrefs", Context.MODE_PRIVATE)
            userRole = sharedPref.getString("user_role", "cyclists") ?: "cyclists"
            userCity = sharedPref.getString("user_city", "Москва") ?: "Москва"
            userNickname = sharedPref.getString("user_nickname", "Аноним") ?: "Аноним"
            userAvatar = sharedPref.getInt("user_avatar", 0)

            auth = FirebaseAuth.getInstance()
            val currentUser = auth.currentUser
            
            if (currentUser == null) {
                Toast.makeText(this, "Ошибка: Вы не авторизованы!", Toast.LENGTH_LONG).show()
                finish()
                return
            }

            val dbUrl = "https://velo-day-8befa-default-rtdb.europe-west1.firebasedatabase.app"
            val baseRef = FirebaseDatabase.getInstance(dbUrl).getReference("chat")
            
            val sanitizedCity = userCity.replace(Regex("[.#$\\[\\]]"), "")
            
            val chatRef = if (userRole == "truckers") {
                baseRef.child("global_truckers")
            } else {
                baseRef.child("cities").child(sanitizedCity).child(userRole)
            }

            findViewById<TextView>(R.id.tv_chat_title)?.text = when(userRole) {
                "truckers" -> "ДАЛЬНОБОЙ: РФ"
                "bikers" -> "МОТО: $userCity"
                "cyclists" -> "ВЕЛО: $userCity"
                else -> "ЧАТ"
            }

            val rvChat = findViewById<RecyclerView>(R.id.rv_chat)
            val etMessage = findViewById<EditText>(R.id.et_message)
            val btnSend = findViewById<ImageButton>(R.id.btn_send)
            val btnBack = findViewById<ImageButton>(R.id.btn_back)

            // Важно: в адаптер теперь передаем пустую лямбду для клика (пока не реализовали личку полностью)
            adapter = ChatAdapter(messages) { msg ->
                if (msg.senderId != currentUser.uid) {
                    val intent = Intent(this, DirectChatActivity::class.java)
                    intent.putExtra("other_uid", msg.senderId)
                    intent.putExtra("other_name", msg.senderName)
                    startActivity(intent)
                }
            }
            
            rvChat?.layoutManager = LinearLayoutManager(this).apply { stackFromEnd = true }
            rvChat?.adapter = adapter

            btnBack?.setOnClickListener { finish() }
            
            btnSend?.setOnClickListener {
                val text = etMessage?.text?.toString()?.trim() ?: ""
                if (text.isNotEmpty()) {
                    // Используем НОВЫЙ конструктор с 5 параметрами (включая аватарку)
                    val message = Message(
                        currentUser.uid,
                        userNickname,
                        userAvatar,
                        text,
                        System.currentTimeMillis()
                    )
                    
                    chatRef.push().setValue(message)
                        .addOnSuccessListener {
                            etMessage?.setText("")
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Ошибка: ${it.message}", Toast.LENGTH_LONG).show()
                        }
                }
            }

            chatRef.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    messages.clear()
                    for (postSnapshot in snapshot.children) {
                        val m = postSnapshot.getValue(Message::class.java)
                        if (m != null) messages.add(m)
                    }
                    adapter.notifyDataSetChanged()
                    if (messages.isNotEmpty()) rvChat?.scrollToPosition(messages.size - 1)
                }
                override fun onCancelled(error: DatabaseError) {}
            })

        } catch (e: Exception) {
            Toast.makeText(this, "Критическая ошибка: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        }
    }
}