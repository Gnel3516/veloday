package com.example.veloday

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class DirectChatsListActivity : AppCompatActivity() {

    private lateinit var database: DatabaseReference
    private lateinit var auth: FirebaseAuth
    private val chatList = mutableListOf<ChatSummary>()
    private lateinit var adapter: DirectChatsAdapter
    private val dbUrl = "https://velo-day-8befa-default-rtdb.europe-west1.firebasedatabase.app"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_direct_chats_list)

        auth = FirebaseAuth.getInstance()
        val currentUid = auth.currentUser?.uid ?: return
        
        database = FirebaseDatabase.getInstance(dbUrl).getReference("user_chats").child(currentUid)

        val rvList = findViewById<RecyclerView>(R.id.rv_direct_list)
        val tvEmpty = findViewById<TextView>(R.id.tv_empty)
        val tvMyId = findViewById<TextView>(R.id.tv_my_id)
        val tvMyName = findViewById<TextView>(R.id.tv_my_name)
        val btnCopyId = findViewById<ImageButton>(R.id.btn_copy_id)
        val etSearch = findViewById<EditText>(R.id.et_search_user)
        val btnSearch = findViewById<ImageButton>(R.id.btn_search_user)
        
        val sharedPref = getSharedPreferences("VeloDayPrefs", Context.MODE_PRIVATE)
        val nickname = sharedPref.getString("user_nickname", "Мой Профиль")
        var shortId = sharedPref.getString("user_short_id", "ЗАГРУЗКА...") ?: "ЗАГРУЗКА..."
        
        tvMyName.text = nickname
        tvMyId.text = "ID: #$shortId"

        FirebaseDatabase.getInstance(dbUrl).getReference("users").child(currentUid)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val user = snapshot.getValue(User::class.java)
                    user?.let {
                        tvMyName.text = it.nickname
                        tvMyId.text = "ID: #${it.shortId}"
                        shortId = it.shortId
                        
                        with(sharedPref.edit()) {
                            putString("user_nickname", it.nickname)
                            putString("user_short_id", it.shortId)
                            apply()
                        }
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })

        btnCopyId.setOnClickListener {
            if (shortId == "ЗАГРУЗКА...") {
                Toast.makeText(this, "ID еще загружается", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = android.content.ClipData.newPlainText("ShortID", shortId)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(this, "ID скопирован: #$shortId", Toast.LENGTH_SHORT).show()
        }

        findViewById<ImageButton>(R.id.btn_back).setOnClickListener { finish() }

        findViewById<MaterialCardView>(R.id.card_general_chat).setOnClickListener {
            startActivity(Intent(this, ChatActivity::class.java))
        }

        btnSearch.setOnClickListener {
            performSearch(etSearch.text.toString())
        }

        etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                performSearch(etSearch.text.toString())
                true
            } else false
        }

        adapter = DirectChatsAdapter(chatList) { chat ->
            val intent = Intent(this, DirectChatActivity::class.java).apply {
                putExtra("other_uid", chat.otherUid)
                putExtra("other_name", chat.otherName)
            }
            startActivity(intent)
        }

        rvList.layoutManager = LinearLayoutManager(this)
        rvList.adapter = adapter

        listenForChats(tvEmpty)
    }

    private fun performSearch(query: String) {
        val input = query.trim().removePrefix("#").uppercase()
        if (input.length == 6) {
            searchUserByShortId(input)
        } else {
            Toast.makeText(this, "Введите 6 символов ID", Toast.LENGTH_SHORT).show()
        }
    }

    private fun searchUserByShortId(targetShortId: String) {
        val usersRef = FirebaseDatabase.getInstance(dbUrl).getReference("users")
        
        usersRef.orderByChild("shortId").equalTo(targetShortId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        val userSnapshot = snapshot.children.firstOrNull()
                        val user = userSnapshot?.getValue(User::class.java)
                        
                        if (user != null) {
                            if (user.uid == auth.currentUser?.uid) {
                                Toast.makeText(this@DirectChatsListActivity, "Это ваш ID", Toast.LENGTH_SHORT).show()
                                return
                            }
                            
                            val intent = Intent(this@DirectChatsListActivity, DirectChatActivity::class.java).apply {
                                putExtra("other_uid", user.uid)
                                putExtra("other_name", user.nickname)
                            }
                            startActivity(intent)
                        }
                    } else {
                        Toast.makeText(this@DirectChatsListActivity, "Пользователь #$targetShortId не найден", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@DirectChatsListActivity, "Ошибка сети", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun listenForChats(tvEmpty: TextView) {
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                chatList.clear()
                for (postSnapshot in snapshot.children) {
                    val chat = postSnapshot.getValue(ChatSummary::class.java)
                    if (chat != null) chatList.add(chat)
                }
                chatList.sortByDescending { it.timestamp }
                adapter.notifyDataSetChanged()
                tvEmpty.visibility = if (chatList.isEmpty()) View.VISIBLE else View.GONE
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }
}