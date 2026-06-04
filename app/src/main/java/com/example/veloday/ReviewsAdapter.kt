package com.example.veloday

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class ReviewsAdapter(private val reviews: List<Review>) : RecyclerView.Adapter<ReviewsAdapter.ReviewViewHolder>() {

    private val avatars = listOf(
        R.drawable.ic_velo_logo,
        android.R.drawable.ic_menu_compass,
        android.R.drawable.ic_menu_directions,
        android.R.drawable.btn_star_big_on
    )

    class ReviewViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivAvatar: ImageView = view.findViewById(R.id.iv_review_avatar)
        val tvUser: TextView = view.findViewById(R.id.tv_review_user)
        val tvText: TextView = view.findViewById(R.id.tv_review_text)
        val tvDate: TextView = view.findViewById(R.id.tv_review_date)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReviewViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_review, parent, false)
        return ReviewViewHolder(view)
    }

    override fun onBindViewHolder(holder: ReviewViewHolder, position: Int) {
        val review = reviews[position]
        holder.tvUser.text = review.userName
        holder.tvText.text = review.text
        
        val date = Date(review.timestamp)
        val format = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
        holder.tvDate.text = format.format(date)

        if (review.avatarIndex in avatars.indices) {
            holder.ivAvatar.setImageResource(avatars[review.avatarIndex])
        }
    }

    override fun getItemCount() = reviews.size
}
