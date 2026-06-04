package com.example.veloday

import android.content.Context
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class PollDetailsActivity : AppCompatActivity() {

    private lateinit var database: DatabaseReference
    private lateinit var auth: FirebaseAuth
    private val comments = mutableListOf<Comment>()
    private lateinit var adapter: CommentsAdapter
    private var pollId: String = ""
    private var pollPath: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_poll_details)

        pollId = intent.getStringExtra("poll_id") ?: ""
        pollPath = intent.getStringExtra("poll_path") ?: ""

        if (pollId.isEmpty() || pollPath.isEmpty()) {
            finish()
            return
        }

        auth = FirebaseAuth.getInstance()
        val dbUrl = "https://velo-day-8befa-default-rtdb.europe-west1.firebasedatabase.app"
        database = FirebaseDatabase.getInstance(dbUrl).getReference(pollPath).child(pollId).child("comments")

        val rvComments = findViewById<RecyclerView>(R.id.rv_comments)
        val etComment = findViewById<EditText>(R.id.et_comment)
        val btnSend = findViewById<ImageButton>(R.id.btn_send_comment)
        findViewById<ImageButton>(R.id.btn_back).setOnClickListener { finish() }

        adapter = CommentsAdapter(comments)
        rvComments.layoutManager = LinearLayoutManager(this)
        rvComments.adapter = adapter

        btnSend.setOnClickListener {
            val text = etComment.text.toString().trim()
            if (text.isNotEmpty()) {
                sendComment(text)
                etComment.setText("")
            }
        }

        listenForComments()
    }

    private fun sendComment(text: String) {
        val currentUser = auth.currentUser ?: return
        val sharedPref = getSharedPreferences("VeloDayPrefs", Context.MODE_PRIVATE)
        val nickname = sharedPref.getString("user_nickname", "Аноним") ?: "Аноним"
        val avatar = sharedPref.getInt("user_avatar", 0)

        val comment = Comment(
            id = database.push().key ?: "",
            senderId = currentUser.uid,
            senderName = nickname,
            senderAvatarIndex = avatar,
            text = text,
            timestamp = System.currentTimeMillis()
        )

        database.child(comment.id).setValue(comment)
    }

    private fun listenForComments() {
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                comments.clear()
                for (postSnapshot in snapshot.children) {
                    val comment = postSnapshot.getValue(Comment::class.java)
                    if (comment != null) comments.add(comment)
                }
                comments.sortBy { it.timestamp }
                adapter.notifyDataSetChanged()
                findViewById<RecyclerView>(R.id.rv_comments).scrollToPosition(comments.size - 1)
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }
}