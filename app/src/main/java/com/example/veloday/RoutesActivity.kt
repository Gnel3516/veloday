package com.example.veloday

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.database.*

class RoutesActivity : AppCompatActivity() {

    private lateinit var database: DatabaseReference
    private val routeList = mutableListOf<Route>()
    private lateinit var adapter: RoutesAdapter
    private val dbUrl = "https://velo-day-8befa-default-rtdb.europe-west1.firebasedatabase.app"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_routes)

        val sharedPref = getSharedPreferences("VeloDayPrefs", Context.MODE_PRIVATE)
        val city = sharedPref.getString("user_city", "Москва") ?: "Москва"
        val sanitizedCity = city.replace(Regex("[.#$\\[\\]]"), "")

        findViewById<TextView>(R.id.tv_routes_title).text = "МАРШРУТЫ: ${city.uppercase()}"
        findViewById<ImageButton>(R.id.btn_back).setOnClickListener { finish() }

        findViewById<ImageButton>(R.id.btn_add_route).setOnClickListener {
            startActivity(Intent(this, AddRouteActivity::class.java))
        }

        database = FirebaseDatabase.getInstance(dbUrl).getReference("routes").child("cities").child(sanitizedCity)

        val rvRoutes = findViewById<RecyclerView>(R.id.rv_routes)
        val tvEmpty = findViewById<TextView>(R.id.tv_no_routes)

        adapter = RoutesAdapter(routeList) { route ->
            // ТЕПЕРЬ ОТКРЫВАЕМ ДЕТАЛИ МАРШРУТА
            val intent = Intent(this, RouteDetailsActivity::class.java).apply {
                putExtra("route_id", route.id)
                putExtra("city", city)
            }
            startActivity(intent)
        }

        rvRoutes.layoutManager = LinearLayoutManager(this)
        rvRoutes.adapter = adapter

        listenForRoutes(tvEmpty)
    }

    private fun listenForRoutes(tvEmpty: TextView) {
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                routeList.clear()
                if (snapshot.exists()) {
                    for (postSnapshot in snapshot.children) {
                        val route = postSnapshot.getValue(Route::class.java)
                        if (route != null) routeList.add(route)
                    }
                }
                adapter.notifyDataSetChanged()
                tvEmpty.visibility = if (routeList.isEmpty()) View.VISIBLE else View.GONE
            }
            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@RoutesActivity, "Ошибка загрузки: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}