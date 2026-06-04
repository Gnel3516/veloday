package com.example.veloday

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class CreateQuestionActivity : AppCompatActivity() {

    private val dbUrl = "https://velo-day-8befa-default-rtdb.europe-west1.firebasedatabase.app"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_question)

        val etQuestion = findViewById<TextInputEditText>(R.id.et_question_text)
        val btnPublish = findViewById<MaterialButton>(R.id.btn_publish_question)

        btnPublish.setOnClickListener {
            val text = etQuestion.text.toString().trim()

            if (text.isEmpty()) {
                Toast.makeText(this, "Введите ваш вопрос", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            publishQuestion(text)
        }
    }

    private fun publishQuestion(text: String) {
        val auth = FirebaseAuth.getInstance()
        val currentUser = auth.currentUser ?: return
        
        val sharedPref = getSharedPreferences("VeloDayPrefs", Context.MODE_PRIVATE)
        val role = sharedPref.getString("user_role", "cyclists") ?: "cyclists"
        val city = sharedPref.getString("user_city", "Москва") ?: "Москва"

        val sanitizedCity = city.replace(Regex("[.#$\\[\\]]"), "")
        val qPath = if (role == "truckers") "questions/global_truckers" else "questions/cities/$sanitizedCity/$role"

        val qRef = FirebaseDatabase.getInstance(dbUrl).getReference(qPath).push()
        
        // Используем упрощенную модель Poll (как в самой первой версии)
        val question = Poll(
            id = qRef.key ?: "",
            question = text,
            options = listOf(), // Пусто для вопросов
            votes = mapOf(),
            timestamp = System.currentTimeMillis()
        )

        qRef.setValue(question).addOnSuccessListener {
            Toast.makeText(this, "Вопрос опубликован!", Toast.LENGTH_SHORT).show()
            finish()
        }.addOnFailureListener {
            Toast.makeText(this, "Ошибка: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }
}