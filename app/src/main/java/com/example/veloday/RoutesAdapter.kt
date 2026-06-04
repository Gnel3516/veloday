package com.example.veloday

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class RoutesAdapter(
    private val routes: List<Route>,
    private val onRouteClick: (Route) -> Unit
) : RecyclerView.Adapter<RoutesAdapter.ViewHolder>() {

    class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val type: TextView = v.findViewById(R.id.tv_route_type)
        val name: TextView = v.findViewById(R.id.tv_route_name)
        val desc: TextView = v.findViewById(R.id.tv_route_desc)
        val distance: TextView = v.findViewById(R.id.tv_route_distance)
        val region: TextView = v.findViewById(R.id.tv_route_region)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_route, parent, false)
        return ViewHolder(v)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val route = routes[position]
        holder.type.text = route.type
        holder.name.text = route.name
        holder.desc.text = route.description
        holder.distance.text = "Дистанция: ${route.distance} км"
        holder.region.text = "Регион: ${route.region}"
        
        holder.itemView.setOnClickListener { onRouteClick(route) }
    }

    override fun getItemCount() = routes.size
}