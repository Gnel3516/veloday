package com.example.veloday

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputLayout

class RoleSelectionActivity : AppCompatActivity() {

    private var selectedCity: String? = null
    private val regions = arrayOf(
        "Вся Россия", "Москва", "Санкт-Петербург", "Севастополь",
        "Адыгея", "Алтай", "Алтайский край", "Амурская обл.", "Архангельская обл.",
        "Астраханская обл.", "Башкортостан", "Белгородская обл.", "Брянская обл.",
        "Бурятия", "Владимирская обл.", "Волгоградская обл.", "Вологодская обл.",
        "Воронежская обл.", "Дагестан", "Еврейская АО", "Забайкальский край",
        "Ивановская обл.", "Ингушетия", "Иркутская обл.", "Кабардино-Балкария",
        "Калининградская обл.", "Калмыкия", "Калужская обл.", "Камчатский край",
        "Карачаево-Черкесия", "Карелия", "Кемеровская обл.", "Кировская обл.",
        "Коми", "Костромская обл.", "Краснодарский край", "Красноярский край",
        "Крым", "Курганская обл.", "Курская обл.", "Ленинградская обл.",
        "Липецкая обл.", "Магаданская обл.", "Марий Эл", "Мордовия",
        "Московская обл.", "Мурманская обл.", "Ненецкий АО", "Нижегородская обл.",
        "Новгородская обл.", "Новосибирская обл.", "Омская обл.", "Оренбургская обл.",
        "Орловская обл.", "Пензенская обл.", "Пермский край", "Приморский край",
        "Псковская обл.", "Ростовская обл.", "Рязанская обл.", "Самарская обл.",
        "Саратовская обл.", "Сахалинская обл.", "Свердловская обл.", "Северная Осетия",
        "Смоленская обл.", "Ставропольский край", "Тамбовская обл.", "Татарстан",
        "Тверская обл.", "Томская обл.", "Тульская обл.", "Тыва", "Тюменская обл.",
        "Удмуртия", "Ульяновская обл.", "Хабаровский край", "Хакасия",
        "Ханты-Мансийский АО", "Челябинская обл.", "Чечня", "Чувашия",
        "Чукотский АО", "Якутия", "Ямало-Ненецкий АО", "Ярославская обл."
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_role_selection)

        val cityLayout = findViewById<TextInputLayout>(R.id.city_layout)
        val autoCity = findViewById<AutoCompleteTextView>(R.id.auto_city)
        
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, regions)
        autoCity.setAdapter(adapter)

        autoCity.setOnItemClickListener { parent, _, position, _ ->
            selectedCity = parent.getItemAtPosition(position).toString()
            cityLayout.error = null
        }

        findViewById<MaterialCardView>(R.id.card_cyclist).setOnClickListener { onRoleSelected("cyclists") }
        findViewById<MaterialCardView>(R.id.card_biker).setOnClickListener { onRoleSelected("bikers") }
    }

    private fun onRoleSelected(role: String) {
        val cityLayout = findViewById<TextInputLayout>(R.id.city_layout)
        
        if (selectedCity == null) {
            cityLayout.error = "Сначала выберите регион!"
            return
        }

        val sharedPref = getSharedPreferences("VeloDayPrefs", Context.MODE_PRIVATE)
        with(sharedPref.edit()) {
            putString("user_role", role)
            putString("user_city", selectedCity)
            apply()
        }

        startActivity(Intent(this, ProfileSetupActivity::class.java))
        finish()
    }

    override fun onBackPressed() {
        // Чтобы нельзя было выйти назад на Splash и нажать "Войти" заново
        moveTaskToBack(true)
    }
}
