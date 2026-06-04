package com.example.veloday

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.imageview.ShapeableImageView

class CommentsAdapter(private val comments: List<Comment>) : RecyclerView.Adapter<CommentsAdapter.ViewHolder>() {

    private val avatars = listOf(
        R.drawable.ic_velo_logo,
        android.R.drawable.ic_menu_compass,
        android.R.drawable.ic_menu_directions,
        android.R.drawable.btn_star_big_on
    )

    class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val avatar: ShapeableImageView = v.findViewById(R.id.iv_comment_avatar)
        val name: TextView = v.findViewById(R.id.tv_comment_name)
        val text: TextView = v.findViewById(R.id.tv_comment_text)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_comment, parent, false)
        return ViewHolder(v)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val comment = comments[position]
        holder.name.text = comment.senderName
        holder.text.text = comment.text
        if (comment.senderAvatarIndex in avatars.indices) {
            holder.avatar.setImageResource(avatars[comment.senderAvatarIndex])
        }
    }

    override fun getItemCount() = comments.size
}