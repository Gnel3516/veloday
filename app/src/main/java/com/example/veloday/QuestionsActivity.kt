package com.example.veloday

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class QuestionsActivity : AppCompatActivity() {

    private lateinit var database: DatabaseReference
    private lateinit var auth: FirebaseAuth
    private val questions = mutableListOf<Poll>()
    private lateinit var adapter: PollsAdapter
    private var qPath: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_polls)

        auth = FirebaseAuth.getInstance()
        
        val sharedPref = getSharedPreferences("VeloDayPrefs", Context.MODE_PRIVATE)
        val role = sharedPref.getString("user_role", "cyclists") ?: "cyclists"
        val city = sharedPref.getString("user_city", "Москва") ?: "Москва"

        val sanitizedCity = city.replace(Regex("[.#$\\[\\]]"), "")
        val dbUrl = "https://velo-day-8befa-default-rtdb.europe-west1.firebasedatabase.app"
        
        qPath = if (role == "truckers") "questions/global_truckers" else "questions/cities/$sanitizedCity/$role"
        database = FirebaseDatabase.getInstance(dbUrl).getReference(qPath)

        findViewById<TextView>(R.id.tv_polls_title).text = "ВОПРОСЫ"
        findViewById<ImageButton>(R.id.btn_back).setOnClickListener { finish() }
        findViewById<ImageButton>(R.id.btn_add_poll).setOnClickListener {
            startActivity(Intent(this, CreateQuestionActivity::class.java))
        }

        adapter = PollsAdapter(
            questions,
            { q, _ -> 
                val intent = Intent(this, PollDetailsActivity::class.java)
                intent.putExtra("poll_id", q.id)
                intent.putExtra("poll_path", qPath)
                startActivity(intent)
            },
            { /* Просмотр голосующих в вопросах не обязателен */ },
            { q -> showDeleteDialog(q) }
        )

        val rv = findViewById<RecyclerView>(R.id.rv_polls)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        listenForQuestions(findViewById(R.id.tv_no_polls))
    }

    private fun showDeleteDialog(poll: Poll) {
        AlertDialog.Builder(this)
            .setTitle("Удалить вопрос?")
            .setMessage("Вы уверены, что хотите удалить этот вопрос?")
            .setPositiveButton("Удалить") { _, _ ->
                database.child(poll.id).removeValue().addOnSuccessListener {
                    Toast.makeText(this, "Вопрос удален", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun listenForQuestions(tvEmpty: TextView) {
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                questions.clear()
                for (postSnapshot in snapshot.children) {
                    val q = postSnapshot.getValue(Poll::class.java)
                    if (q != null) questions.add(q)
                }
                questions.sortByDescending { it.timestamp }
                adapter.notifyDataSetChanged()
                tvEmpty.visibility = if (questions.isEmpty()) View.VISIBLE else View.GONE
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }
}