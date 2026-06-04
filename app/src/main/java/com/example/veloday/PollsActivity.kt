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

class PollsActivity : AppCompatActivity() {

    private lateinit var database: DatabaseReference
    private lateinit var auth: FirebaseAuth
    private val polls = mutableListOf<Poll>()
    private lateinit var adapter: PollsAdapter
    private val dbUrl = "https://velo-day-8befa-default-rtdb.europe-west1.firebasedatabase.app"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_polls)

        auth = FirebaseAuth.getInstance()
        val currentUid = auth.currentUser?.uid ?: return

        val sharedPref = getSharedPreferences("VeloDayPrefs", Context.MODE_PRIVATE)
        val role = sharedPref.getString("user_role", "cyclists") ?: "cyclists"
        val city = sharedPref.getString("user_city", "Москва") ?: "Москва"

        val sanitizedCity = city.replace(Regex("[.#$\\[\\]]"), "")
        
        val pollPath = if (role == "truckers") "polls/global_truckers" else "polls/cities/$sanitizedCity/$role"
        database = FirebaseDatabase.getInstance(dbUrl).getReference(pollPath)

        findViewById<TextView>(R.id.tv_polls_title)?.text = "ГОЛОСОВАНИЯ"
        findViewById<ImageButton>(R.id.btn_back)?.setOnClickListener { finish() }
        findViewById<ImageButton>(R.id.btn_add_poll)?.setOnClickListener {
            startActivity(Intent(this, CreatePollActivity::class.java))
        }

        adapter = PollsAdapter(
            polls,
            onVote = { poll, optionIndex -> vote(poll, optionIndex) },
            onViewVoters = { poll -> showVotersDialog(poll) },
            onDelete = { poll -> showDeleteDialog(poll) }
        )

        val rvPolls = findViewById<RecyclerView>(R.id.rv_polls)
        rvPolls?.layoutManager = LinearLayoutManager(this)
        rvPolls?.adapter = adapter

        val tvNoPolls = findViewById<TextView>(R.id.tv_no_polls)
        if (tvNoPolls != null) {
            listenForPolls(tvNoPolls)
        }
    }

    private fun showDeleteDialog(poll: Poll) {
        AlertDialog.Builder(this)
            .setTitle("Удалить голосование?")
            .setMessage("Вы уверены, что хотите безвозвратно удалить этот опрос?")
            .setPositiveButton("Удалить") { _, _ ->
                database.child(poll.id).removeValue().addOnSuccessListener {
                    Toast.makeText(this, "Голосование удалено", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun listenForPolls(tvNoPolls: TextView) {
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                polls.clear()
                for (postSnapshot in snapshot.children) {
                    val poll = postSnapshot.getValue(Poll::class.java)
                    if (poll != null) { 
                        polls.add(poll)
                    }
                }
                polls.sortByDescending { it.timestamp }
                adapter.notifyDataSetChanged()
                tvNoPolls.visibility = if (polls.isEmpty()) View.VISIBLE else View.GONE
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun vote(poll: Poll, optionIndex: Int) {
        val currentUid = auth.currentUser?.uid ?: return
        database.child(poll.id).child("votes").child(currentUid).setValue(optionIndex)
    }

    private fun showVotersDialog(poll: Poll) {
        if (poll.votes.isEmpty()) return

        val usersRef = FirebaseDatabase.getInstance(dbUrl).getReference("users")
        val votersInfo = mutableListOf<String>()
        var processedCount = 0

        val progressDialog = AlertDialog.Builder(this)
            .setMessage("Загрузка списка проголосовавших...")
            .setCancelable(false)
            .create()
        progressDialog.show()

        poll.votes.forEach { (uid, optionIndex) ->
            usersRef.child(uid).addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val nickname = snapshot.child("nickname").getValue(String::class.java) ?: "Аноним"
                    val optionText = if (optionIndex < poll.options.size) poll.options[optionIndex] else "?"
                    votersInfo.add("• $nickname — [$optionText]")
                    
                    processedCount++
                    if (processedCount == poll.votes.size) {
                        progressDialog.dismiss()
                        displayVoters(votersInfo)
                    }
                }
                override fun onCancelled(error: DatabaseError) {
                    processedCount++
                    if (processedCount == poll.votes.size) progressDialog.dismiss()
                }
            })
        }
    }

    private fun displayVoters(voters: List<String>) {
        val message = voters.joinToString("\n")
        AlertDialog.Builder(this)
            .setTitle("Кто проголосовал:")
            .setMessage(message)
            .setPositiveButton("ОК", null)
            .show()
    }
}