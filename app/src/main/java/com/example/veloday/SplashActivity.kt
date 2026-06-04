package com.example.veloday

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class SplashActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private val dbUrl = "https://velo-day-8befa-default-rtdb.europe-west1.firebasedatabase.app"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        auth = FirebaseAuth.getInstance()
        val btnEnter = findViewById<MaterialButton>(R.id.btn_enter)
        val loader = findViewById<ProgressBar>(R.id.progress_loader)
        val ivLogo = findViewById<ImageView>(R.id.iv_logo)

        ivLogo.startAnimation(AnimationUtils.loadAnimation(this, android.R.anim.fade_in).apply {
            duration = 1000
            repeatCount = -1
            repeatMode = android.view.animation.Animation.REVERSE
        })

        val sharedPref = getSharedPreferences("VeloDayPrefs", Context.MODE_PRIVATE)
        val isFirstTime = !sharedPref.contains("is_registered")

        // Если пользователь уже авторизован в Firebase
        val currentUser = auth.currentUser
        if (currentUser != null) {
            proceedWithUser(currentUser.uid, btnEnter, loader)
        } else {
            // Если не авторизован, но это не первый раз — пробуем войти тихо
            if (!isFirstTime) {
                autoSignIn(btnEnter, loader)
            } else {
                showEnterButton(btnEnter, loader)
            }
        }
    }

    private fun autoSignIn(btnEnter: MaterialButton, loader: ProgressBar) {
        btnEnter.visibility = View.GONE
        loader.visibility = View.VISIBLE
        auth.signInAnonymously().addOnSuccessListener { 
            proceedWithUser(it.user?.uid ?: "", btnEnter, loader)
        }.addOnFailureListener {
            showEnterButton(btnEnter, loader)
        }
    }

    private fun proceedWithUser(uid: String, btnEnter: MaterialButton, loader: ProgressBar) {
        btnEnter.visibility = View.GONE
        loader.visibility = View.VISIBLE

        FirebaseDatabase.getInstance(dbUrl).getReference("users").child(uid)
            .get().addOnSuccessListener { snapshot ->
                if (snapshot.exists()) {
                    val user = snapshot.getValue(User::class.java)
                    if (user != null) {
                        saveToPrefs(user)
                        startActivity(Intent(this, MainActivity::class.java))
                        finish()
                    } else {
                        startActivity(Intent(this, RoleSelectionActivity::class.java))
                        finish()
                    }
                } else {
                    // Юзер в Auth есть, а в БД нет — отправляем на регистрацию
                    startActivity(Intent(this, RoleSelectionActivity::class.java))
                    finish()
                }
            }.addOnFailureListener {
                // При ошибке сети проверяем локальные данные
                val sharedPref = getSharedPreferences("VeloDayPrefs", Context.MODE_PRIVATE)
                if (sharedPref.getString("user_nickname", null) != null) {
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                } else {
                    showEnterButton(btnEnter, loader)
                }
            }
    }

    private fun saveToPrefs(user: User) {
        val sharedPref = getSharedPreferences("VeloDayPrefs", Context.MODE_PRIVATE)
        with(sharedPref.edit()) {
            putString("user_nickname", user.nickname)
            putString("user_city", user.city)
            putString("user_role", user.role)
            putInt("user_avatar", user.avatarIndex)
            putString("user_short_id", user.shortId)
            putBoolean("is_registered", true)
            apply()
        }
    }

    private fun showEnterButton(btnEnter: MaterialButton, loader: ProgressBar) {
        btnEnter.visibility = View.VISIBLE
        loader.visibility = View.GONE
        
        btnEnter.setOnClickListener {
            btnEnter.isEnabled = false
            loader.visibility = View.VISIBLE
            
            auth.signInAnonymously()
                .addOnSuccessListener {
                    // Помечаем, что вход был совершен
                    val sharedPref = getSharedPreferences("VeloDayPrefs", Context.MODE_PRIVATE)
                    sharedPref.edit().putBoolean("is_registered", false).apply()
                    
                    startActivity(Intent(this, RoleSelectionActivity::class.java))
                    finish()
                }
                .addOnFailureListener { e ->
                    btnEnter.isEnabled = true
                    loader.visibility = View.GONE
                    Toast.makeText(this, "Ошибка сети: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
        }
    }
}
