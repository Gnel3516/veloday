package com.example.veloday

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

class RouteDetailsActivity : AppCompatActivity() {

    private lateinit var map: MapView
    private var routeId: String = ""
    private var city: String = ""
    private var startPoint: GeoPoint? = null
    private val dbUrl = "https://velo-day-8befa-default-rtdb.europe-west1.firebasedatabase.app"
    
    private lateinit var reviewsAdapter: ReviewsAdapter
    private val reviewsList = mutableListOf<Review>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
        Configuration.getInstance().userAgentValue = packageName

        setContentView(R.layout.activity_route_details)

        routeId = intent.getStringExtra("route_id") ?: ""
        city = intent.getStringExtra("city") ?: "Москва"
        val sanitizedCity = city.replace(Regex("[.#$\\[\\]]"), "")

        map = findViewById(R.id.map_detail)
        map.setTileSource(TileSourceFactory.MAPNIK)
        map.setMultiTouchControls(true)
        map.controller.setZoom(15.0)

        val tvName = findViewById<TextView>(R.id.tv_route_name_detail)
        val tvAuthor = findViewById<TextView>(R.id.tv_author_name)
        val tvDist = findViewById<TextView>(R.id.tv_dist_val)
        val tvTime = findViewById<TextView>(R.id.tv_time_val)
        val tvParticipants = findViewById<TextView>(R.id.tv_participants_val)
        val tvDesc = findViewById<TextView>(R.id.tv_desc_val)
        val btnJoin = findViewById<MaterialButton>(R.id.btn_join_route)
        val btnDelete = findViewById<ImageButton>(R.id.btn_delete_route)

        // Reviews UI
        val rvReviews = findViewById<RecyclerView>(R.id.rv_reviews)
        val etReview = findViewById<EditText>(R.id.et_review_input)
        val btnSendReview = findViewById<ImageButton>(R.id.btn_send_review)

        reviewsAdapter = ReviewsAdapter(reviewsList)
        rvReviews.layoutManager = LinearLayoutManager(this)
        rvReviews.adapter = reviewsAdapter

        findViewById<ImageButton>(R.id.btn_back).setOnClickListener { finish() }

        val currentUid = FirebaseAuth.getInstance().currentUser?.uid

        // Загружаем данные о маршруте
        FirebaseDatabase.getInstance(dbUrl).getReference("routes")
            .child("cities").child(sanitizedCity).child(routeId)
            .get().addOnSuccessListener { snapshot ->
                val route = snapshot.getValue(Route::class.java)
                if (route != null) {
                    tvName.text = route.name
                    tvAuthor.text = "Автор: ${route.creatorName}"
                    tvDist.text = "${route.distance} км"
                    tvTime.text = if (route.meetingTime.isEmpty()) "Не указано" else route.meetingTime
                    tvParticipants.text = "${route.participantsCount} чел."
                    tvDesc.text = route.description

                    if (route.creatorId == currentUid) {
                        btnDelete.visibility = View.VISIBLE
                    }

                    drawRouteOnMap(route.pointsData)
                }
            }

        // Загрузка отзывов
        loadReviews(sanitizedCity)

        btnSendReview.setOnClickListener {
            val text = etReview.text.toString().trim()
            if (text.isNotEmpty()) {
                sendReview(sanitizedCity, text)
                etReview.setText("")
            }
        }

        btnJoin.setOnClickListener {
            if (startPoint != null) {
                showJoinOrNavigateDialog(sanitizedCity)
            } else {
                joinRoute(sanitizedCity)
            }
        }

        btnDelete.setOnClickListener {
            showDeleteDialog(sanitizedCity)
        }
    }

    private fun loadReviews(sanitizedCity: String) {
        FirebaseDatabase.getInstance(dbUrl).getReference("reviews")
            .child(sanitizedCity).child(routeId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    reviewsList.clear()
                    for (child in snapshot.children) {
                        val review = child.getValue(Review::class.java)
                        if (review != null) reviewsList.add(review)
                    }
                    reviewsList.sortByDescending { it.timestamp }
                    reviewsAdapter.notifyDataSetChanged()
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun sendReview(sanitizedCity: String, text: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val sharedPref = getSharedPreferences("VeloDayPrefs", Context.MODE_PRIVATE)
        val nickname = sharedPref.getString("user_nickname", "Аноним") ?: "Аноним"
        val avatar = sharedPref.getInt("user_avatar", 0)

        val reviewId = FirebaseDatabase.getInstance(dbUrl).getReference("reviews")
            .child(sanitizedCity).child(routeId).push().key ?: return

        val review = Review(
            id = reviewId,
            userId = uid,
            userName = nickname,
            avatarIndex = avatar,
            text = text,
            timestamp = System.currentTimeMillis()
        )

        FirebaseDatabase.getInstance(dbUrl).getReference("reviews")
            .child(sanitizedCity).child(routeId).child(reviewId).setValue(review)
    }

    private fun drawRouteOnMap(pointsData: String) {
        if (pointsData.isEmpty()) return
        try {
            val points = pointsData.split(";").map {
                val latLon = it.split(",")
                GeoPoint(latLon[0].toDouble(), latLon[1].toDouble())
            }

            if (points.isEmpty()) return
            startPoint = points.first()

            val polyline = Polyline()
            polyline.setPoints(points)
            polyline.outlinePaint.color = Color.parseColor("#CCFF00")
            polyline.outlinePaint.strokeWidth = 10f
            map.overlays.add(polyline)

            val startMarker = Marker(map)
            startMarker.position = points.first()
            startMarker.title = "СТАРТ"
            map.overlays.add(startMarker)

            val endMarker = Marker(map)
            endMarker.position = points.last()
            endMarker.title = "ФИНИШ"
            map.overlays.add(endMarker)

            map.controller.setCenter(points.first())
            map.invalidate()
        } catch (e: Exception) {}
    }

    private fun showJoinOrNavigateDialog(sanitizedCity: String) {
        val options = arrayOf("Я еду!", "Путь к старту")
        AlertDialog.Builder(this)
            .setTitle("Маршрут")
            .setItems(options) { _, which ->
                if (which == 0) joinRoute(sanitizedCity) else navigateToStart()
            }.show()
    }

    private fun navigateToStart() {
        startPoint?.let {
            val uri = Uri.parse("google.navigation:q=${it.latitude},${it.longitude}&mode=b")
            val intent = Intent(Intent.ACTION_VIEW, uri).setPackage("com.google.android.apps.maps")
            if (intent.resolveActivity(packageManager) != null) startActivity(intent)
            else startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${it.latitude},${it.longitude}")))
        }
    }

    private fun joinRoute(sanitizedCity: String) {
        val routeRef = FirebaseDatabase.getInstance(dbUrl).getReference("routes")
            .child("cities").child(sanitizedCity).child(routeId).child("participantsCount")
        
        routeRef.runTransaction(object : com.google.firebase.database.Transaction.Handler {
            override fun doTransaction(mutableData: com.google.firebase.database.MutableData): com.google.firebase.database.Transaction.Result {
                val currentCount = mutableData.getValue(Int::class.java) ?: 1
                mutableData.value = currentCount + 1
                return com.google.firebase.database.Transaction.success(mutableData)
            }
            override fun onComplete(error: com.google.firebase.database.DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                if (committed) {
                    Toast.makeText(this@RouteDetailsActivity, "Вы в списке!", Toast.LENGTH_SHORT).show()
                    findViewById<TextView>(R.id.tv_participants_val).text = "${snapshot?.getValue(Int::class.java)} чел."
                }
            }
        })
    }

    private fun showDeleteDialog(sanitizedCity: String) {
        AlertDialog.Builder(this)
            .setTitle("Удалить?")
            .setPositiveButton("Да") { _, _ ->
                FirebaseDatabase.getInstance(dbUrl).getReference("routes")
                    .child("cities").child(sanitizedCity).child(routeId).removeValue()
                finish()
            }.setNegativeButton("Нет", null).show()
    }

    override fun onResume() { super.onResume(); map.onResume() }
    override fun onPause() { super.onPause(); map.onPause() }
}
