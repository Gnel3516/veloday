package com.example.veloday

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.auth.FirebaseAuth
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val API_KEY = "66ead453ac681bee16c1d688efb50220"

    private val locationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false)) {
            getCurrentLocation()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        if (auth.currentUser != null) {
            locationPermissionRequest.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION))
        }

        setupMenuButtons()
    }

    private fun setupMenuButtons() {
        // Кнопка МЕССЕНДЖЕР
        findViewById<com.google.android.material.card.MaterialCardView>(R.id.btn_chat).setOnClickListener {
            startActivity(Intent(this, DirectChatsListActivity::class.java))
        }

        // Кнопка МАРШРУТЫ
        findViewById<com.google.android.material.card.MaterialCardView>(R.id.btn_map).setOnClickListener {
            startActivity(Intent(this, RoutesActivity::class.java))
        }

        // Кнопка ГОЛОСОВАНИЯ
        findViewById<com.google.android.material.card.MaterialCardView>(R.id.btn_vote).setOnClickListener {
            startActivity(Intent(this, PollsActivity::class.java))
        }

        // Кнопка НАСТРОЕК
        findViewById<com.google.android.material.card.MaterialCardView>(R.id.btn_settings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        
        // НИЖНЯЯ ПАНЕЛЬ
        findViewById<ImageButton>(R.id.btn_direct_messages)?.setOnClickListener {
            startActivity(Intent(this, DirectChatsListActivity::class.java))
        }

        findViewById<ImageButton>(R.id.btn_routes_bottom)?.setOnClickListener {
            startActivity(Intent(this, RoutesActivity::class.java))
        }

        findViewById<ImageButton>(R.id.btn_search_bottom)?.setOnClickListener {
            // Можно открыть поиск или просто уведомление
            Toast.makeText(this, "Поиск в разработке", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        fetchWeather(location.latitude, location.longitude)
                    }
                }
        }
    }

    private fun fetchWeather(lat: Double, lon: Double) {
        val retrofit = Retrofit.Builder()
            .baseUrl("https://api.openweathermap.org/data/2.5/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val service = retrofit.create(WeatherService::class.java)
        service.getWeather(lat, lon, API_KEY).enqueue(object : Callback<WeatherResponse> {
            override fun onResponse(call: Call<WeatherResponse>, response: Response<WeatherResponse>) {
                if (response.isSuccessful) {
                    val weather = response.body()
                    findViewById<TextView>(R.id.tv_temperature).text = "${weather?.main?.temp?.toInt()}°C"
                    findViewById<TextView>(R.id.tv_weather_desc).text = "${weather?.weather?.get(0)?.description}, ${weather?.name}"
                }
            }
            override fun onFailure(call: Call<WeatherResponse>, t: Throwable) {}
        })
    }
}