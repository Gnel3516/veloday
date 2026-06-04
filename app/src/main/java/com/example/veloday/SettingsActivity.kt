package com.example.veloday

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class SettingsActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private val dbUrl = "https://velo-day-8befa-default-rtdb.europe-west1.firebasedatabase.app"
    
    private val avatars = listOf(
        R.drawable.ic_velo_logo,
        android.R.drawable.ic_menu_compass,
        android.R.drawable.ic_menu_directions,
        android.R.drawable.btn_star_big_on
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        auth = FirebaseAuth.getInstance()
        val currentUid = auth.currentUser?.uid ?: "guest"
        
        val tvId = findViewById<TextView>(R.id.tv_settings_id)
        val tvNickname = findViewById<TextView>(R.id.tv_settings_nickname)
        val tvDesc = findViewById<TextView>(R.id.tv_settings_desc)
        val ivAvatar = findViewById<ImageView>(R.id.iv_settings_avatar)
        val btnEdit = findViewById<TextView>(R.id.btn_edit_profile)
        val btnCopy = findViewById<ImageButton>(R.id.btn_copy_id)

        // 1. Загружаем локальные данные для мгновенного отображения
        val sharedPref = getSharedPreferences("VeloDayPrefs", Context.MODE_PRIVATE)
        val localNickname = sharedPref.getString("user_nickname", "Пользователь")
        val localAvatarIndex = sharedPref.getInt("user_avatar", 0)
        var shortId = sharedPref.getString("user_short_id", "000000") ?: "000000"
        
        tvId.text = "#$shortId"
        tvNickname.text = localNickname
        if (localAvatarIndex in avatars.indices) {
            ivAvatar.setImageResource(avatars[localAvatarIndex])
        }

        // 2. Обновляем данные из Firebase (синхронизация)
        FirebaseDatabase.getInstance(dbUrl).getReference("users").child(currentUid)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val user = snapshot.getValue(User::class.java)
                    user?.let {
                        tvNickname.text = it.nickname
                        tvId.text = "#${it.shortId}"
                        shortId = it.shortId
                        
                        tvDesc.text = if (it.description.isEmpty()) "Нет описания" else it.description
                        if (it.avatarIndex in avatars.indices) {
                            ivAvatar.setImageResource(avatars[it.avatarIndex])
                        }
                        
                        with(sharedPref.edit()) {
                            putString("user_nickname", it.nickname)
                            putInt("user_avatar", it.avatarIndex)
                            putString("user_short_id", it.shortId)
                            apply()
                        }
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })

        btnCopy.setOnClickListener {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = android.content.ClipData.newPlainText("ShortID", shortId)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(this, "ID скопирован: #$shortId", Toast.LENGTH_SHORT).show()
        }

        btnEdit.setOnClickListener {
            val intent = Intent(this, ProfileSetupActivity::class.java)
            intent.putExtra("is_editing", true)
            startActivity(intent)
        }

        // КНОПКА ВЫХОДА УДАЛЕНА для предотвращения создания новых аккаунтов. 
        // Приложение "запоминает" устройство через Firebase Auth persistence.

        findViewById<ImageButton>(R.id.btn_back).setOnClickListener { finish() }
    }
}