package com.example.veloday

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlin.random.Random

class ProfileSetupActivity : AppCompatActivity() {

    private var selectedAvatarIndex = 0
    private val avatars = listOf(
        R.drawable.ic_velo_logo,
        android.R.drawable.ic_menu_compass,
        android.R.drawable.ic_menu_directions,
        android.R.drawable.btn_star_big_on
    )
    private val dbUrl = "https://velo-day-8befa-default-rtdb.europe-west1.firebasedatabase.app"
    private var isEditing = false
    private lateinit var btnSave: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile_setup)

        isEditing = intent.getBooleanExtra("is_editing", false)

        val etNickname = findViewById<TextInputEditText>(R.id.et_nickname)
        val etDescription = findViewById<TextInputEditText>(R.id.et_description)
        val ivSelectedAvatar = findViewById<ImageView>(R.id.iv_selected_avatar)
        btnSave = findViewById(R.id.btn_save_profile)

        val currentUid = FirebaseAuth.getInstance().currentUser?.uid
        if (currentUid != null) {
            FirebaseDatabase.getInstance(dbUrl).getReference("users").child(currentUid)
                .addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val user = snapshot.getValue(User::class.java)
                        user?.let {
                            etNickname.setText(it.nickname)
                            etDescription.setText(it.description)
                            selectedAvatarIndex = it.avatarIndex
                            if (it.avatarIndex in avatars.indices) {
                                ivSelectedAvatar.setImageResource(avatars[it.avatarIndex])
                            }
                        }
                    }
                    override fun onCancelled(error: DatabaseError) {
                        Log.e("ProfileSetup", "Load error: ${error.message}")
                    }
                })
        }

        val choiceViews = listOf<ImageView>(
            findViewById(R.id.avatar1),
            findViewById(R.id.avatar2),
            findViewById(R.id.avatar3),
            findViewById(R.id.avatar4)
        )

        choiceViews.forEachIndexed { index, imageView ->
            imageView.setOnClickListener {
                selectedAvatarIndex = index
                ivSelectedAvatar.setImageResource(avatars[index])
            }
        }

        btnSave.setOnClickListener {
            val nickname = etNickname.text.toString().trim()
            val description = etDescription.text.toString().trim()
            if (nickname.isEmpty()) {
                Toast.makeText(this, "Введите никнейм", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            btnSave.isEnabled = false
            saveProfile(nickname, description)
        }
    }

    private fun saveProfile(nickname: String, description: String) {
        val auth = FirebaseAuth.getInstance()
        val currentUser = auth.currentUser
        val uid = currentUser?.uid ?: return
        
        val sharedPref = getSharedPreferences("VeloDayPrefs", Context.MODE_PRIVATE)
        val role = sharedPref.getString("user_role", "cyclists") ?: "cyclists"
        val city = sharedPref.getString("user_city", "Москва") ?: "Москва"

        FirebaseDatabase.getInstance(dbUrl).getReference("users").child(uid)
            .get().addOnSuccessListener { snapshot ->
                val existingUser = snapshot.getValue(User::class.java)
                
                val shortId = if (existingUser != null && existingUser.shortId.length == 6) {
                    existingUser.shortId
                } else {
                    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
                    (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
                }

                val user = User(
                    uid = uid,
                    shortId = shortId,
                    nickname = nickname,
                    avatarIndex = selectedAvatarIndex,
                    description = description,
                    role = role,
                    city = city
                )

                FirebaseDatabase.getInstance(dbUrl).getReference("users").child(uid).setValue(user)
                    .addOnCompleteListener {
                        with(sharedPref.edit()) {
                            putString("user_nickname", nickname)
                            putInt("user_avatar", selectedAvatarIndex)
                            putString("user_short_id", shortId)
                            putString("user_city", city)
                            putString("user_role", role)
                            putBoolean("is_registered", true) // Флаг для SplashActivity
                            apply()
                        }
                        if (isEditing) {
                            finish()
                        } else {
                            goToMain()
                        }
                    }
            }.addOnFailureListener {
                btnSave.isEnabled = true
                Toast.makeText(this, "Ошибка сохранения: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun goToMain() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    // Запрещаем выходить назад на экран входа, если это первая настройка
    override fun onBackPressed() {
        if (isEditing) {
            super.onBackPressed()
        } else {
            // Ничего не делаем или просто сворачиваем приложение
            moveTaskToBack(true)
        }
    }
}
