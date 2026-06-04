package com.example.veloday

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.util.UUID

class AddRouteActivity : AppCompatActivity() {

    private var map: MapView? = null
    private var locationOverlay: MyLocationNewOverlay? = null
    private val routePoints = mutableListOf<GeoPoint>()
    private val markers = mutableListOf<Marker>()
    private var polyline = Polyline()
    private val dbUrl = "https://velo-day-8befa-default-rtdb.europe-west1.firebasedatabase.app"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedPrefs = getSharedPreferences("osmdroid", Context.MODE_PRIVATE)
        Configuration.getInstance().load(this, sharedPrefs)
        Configuration.getInstance().userAgentValue = packageName

        try {
            setContentView(R.layout.activity_add_route)

            map = findViewById(R.id.map_view)
            map?.setLayerType(View.LAYER_TYPE_SOFTWARE, null) 
            
            val currentMap = map ?: throw Exception("MapView not found")

            currentMap.setTileSource(TileSourceFactory.MAPNIK)
            currentMap.setMultiTouchControls(true)
            currentMap.controller.setZoom(15.0)

            val etName = findViewById<EditText>(R.id.et_route_name)
            val etDesc = findViewById<EditText>(R.id.et_route_desc)
            val etMeetingTime = findViewById<EditText>(R.id.et_meeting_time)
            val etDuration = findViewById<EditText>(R.id.et_duration)
            val tvDistance = findViewById<TextView>(R.id.tv_distance_calc)
            val btnSave = findViewById<MaterialButton>(R.id.btn_save_route)
            val btnClear = findViewById<MaterialButton>(R.id.btn_clear_points)
            val btnLoc = findViewById<ImageButton>(R.id.btn_my_location)

            currentMap.controller.setCenter(GeoPoint(55.7558, 37.6173))

            locationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(this), currentMap)
            locationOverlay?.enableMyLocation()
            currentMap.overlays.add(locationOverlay)

            btnLoc.setOnClickListener {
                locationOverlay?.myLocation?.let { currentMap.controller.animateTo(it) }
                    ?: Toast.makeText(this, "Ищем GPS...", Toast.LENGTH_SHORT).show()
            }

            val mReceive = object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean = false
                override fun longPressHelper(p: GeoPoint?): Boolean {
                    p?.let { addPoint(it, tvDistance) }
                    return true
                }
            }
            currentMap.overlays.add(MapEventsOverlay(mReceive))

            btnClear.setOnClickListener {
                clearMap()
                tvDistance.text = "Дистанция: 0.0 км"
            }

            btnSave.setOnClickListener {
                saveRoute(
                    etName.text.toString(), 
                    etDesc.text.toString(), 
                    tvDistance.text.toString(),
                    etMeetingTime.text.toString(),
                    etDuration.text.toString()
                )
            }

            checkPermissions()

        } catch (e: Exception) {
            Toast.makeText(this, "Ошибка: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun checkPermissions() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 1)
        }
    }

    private fun addPoint(point: GeoPoint, tvDist: TextView) {
        val currentMap = map ?: return
        routePoints.add(point)
        
        val marker = Marker(currentMap)
        marker.position = point
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        marker.title = if (routePoints.size == 1) "Старт" else "Точка ${routePoints.size}"
        
        markers.add(marker)
        currentMap.overlays.add(marker)
        
        if (routePoints.size > 1) {
            currentMap.overlays.remove(polyline)
            polyline = Polyline()
            polyline.setPoints(routePoints)
            polyline.outlinePaint.color = Color.parseColor("#CCFF00")
            polyline.outlinePaint.strokeWidth = 10f
            currentMap.overlays.add(polyline)
        }
        
        currentMap.invalidate()
        tvDist.text = "Дистанция: ${String.format("%.2f", calculateTotalDistance())} км"
    }

    private fun calculateTotalDistance(): Double {
        var total = 0.0
        for (i in 0 until routePoints.size - 1) {
            val results = FloatArray(1)
            android.location.Location.distanceBetween(
                routePoints[i].latitude, routePoints[i].longitude,
                routePoints[i+1].latitude, routePoints[i+1].longitude, results
            )
            total += results[0] / 1000.0
        }
        return total
    }

    private fun clearMap() {
        val currentMap = map ?: return
        routePoints.clear()
        markers.forEach { currentMap.overlays.remove(it) }
        markers.clear()
        currentMap.overlays.remove(polyline)
        currentMap.invalidate()
    }

    private fun saveRoute(name: String, desc: String, distText: String, meetingTime: String, duration: String) {
        if (name.isEmpty() || routePoints.size < 2) {
            Toast.makeText(this, "Нужно название и минимум 2 точки", Toast.LENGTH_SHORT).show()
            return
        }

        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val sharedPref = getSharedPreferences("VeloDayPrefs", Context.MODE_PRIVATE)
        val city = sharedPref.getString("user_city", "Москва") ?: "Москва"
        val nickname = sharedPref.getString("user_nickname", "Аноним") ?: "Аноним"
        val sanitizedCity = city.replace(Regex("[.#$\\[\\]]"), "")

        val pointsString = routePoints.joinToString(";") { "${it.latitude},${it.longitude}" }
        
        val routeId = UUID.randomUUID().toString()
        val route = Route(
            id = routeId,
            name = name,
            description = desc,
            distance = distText.replace("Дистанция: ", "").replace(" км", ""),
            region = city,
            type = "Веломаршрут",
            pointsData = pointsString,
            creatorId = uid,
            creatorName = nickname,
            timestamp = System.currentTimeMillis(),
            meetingTime = meetingTime,
            duration = duration,
            participantsCount = 1 // Автор — первый участник
        )

        FirebaseDatabase.getInstance(dbUrl).getReference("routes").child("cities")
            .child(sanitizedCity).child(routeId).setValue(route)
            .addOnSuccessListener {
                Toast.makeText(this, "Маршрут опубликован!", Toast.LENGTH_SHORT).show()
                finish()
            }
    }

    override fun onResume() { super.onResume(); map?.onResume() }
    override fun onPause() { super.onPause(); map?.onPause() }
}
