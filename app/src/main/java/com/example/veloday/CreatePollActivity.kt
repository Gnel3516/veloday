package com.example.veloday

import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class CreatePollActivity : AppCompatActivity() {

    private val dbUrl = "https://velo-day-8befa-default-rtdb.europe-west1.firebasedatabase.app"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_poll)

        val etQuestion = findViewById<TextInputEditText>(R.id.et_poll_question)
        val btnPublish = findViewById<MaterialButton>(R.id.btn_publish_poll)
        val btnBack = findViewById<ImageButton>(R.id.btn_back)
        val switchAnon = findViewById<SwitchMaterial>(R.id.switch_anonymous)
        
        val optionFields = listOf<Int>(
            R.id.et_option1, R.id.et_option2, R.id.et_option3, R.id.et_option4
        )

        btnBack.setOnClickListener { finish() }

        btnPublish.setOnClickListener {
            val question = etQuestion?.text?.toString()?.trim() ?: ""
            val validOptions = mutableListOf<String>()
            
            optionFields.forEach { id ->
                val text = findViewById<EditText>(id)?.text?.toString()?.trim() ?: ""
                if (text.isNotEmpty()) validOptions.add(text)
            }

            if (question.isEmpty() || validOptions.size < 2) {
                Toast.makeText(this, "Введите вопрос и минимум 2 варианта", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            publishPoll(question, validOptions, switchAnon.isChecked)
        }
    }

    private fun publishPoll(question: String, optionList: List<String>, isAnonymous: Boolean) {
        val auth = FirebaseAuth.getInstance()
        val currentUser = auth.currentUser ?: return
        
        val sharedPref = getSharedPreferences("VeloDayPrefs", Context.MODE_PRIVATE)
        val nickname = sharedPref.getString("user_nickname", "Автор") ?: "Автор"
        val role = sharedPref.getString("user_role", "cyclists") ?: "cyclists"
        val city = sharedPref.getString("user_city", "Москва") ?: "Москва"

        val sanitizedCity = city.replace(Regex("[.#$\\[\\]]"), "")
        val pollPath = if (role == "truckers") "polls/global_truckers" else "polls/cities/$sanitizedCity/$role"

        val pollRef = FirebaseDatabase.getInstance(dbUrl).getReference(pollPath).push()
        
        val poll = Poll(
            id = pollRef.key ?: "",
            authorUid = currentUser.uid,
            authorName = nickname,
            question = question,
            options = optionList,
            votes = mapOf(),
            timestamp = System.currentTimeMillis(),
            isAnonymous = isAnonymous
        )

        pollRef.setValue(poll).addOnSuccessListener {
            Toast.makeText(this, "Опрос опубликован!", Toast.LENGTH_SHORT).show()
            finish()
        }.addOnFailureListener {
            Toast.makeText(this, "Ошибка базы: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }
}