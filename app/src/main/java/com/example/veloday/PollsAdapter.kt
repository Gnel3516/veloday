package com.example.veloday

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth

class PollsAdapter(
    private val polls: List<Poll>,
    private val onVote: (Poll, Int) -> Unit,
    private val onViewVoters: (Poll) -> Unit,
    private val onDelete: (Poll) -> Unit
) : RecyclerView.Adapter<PollsAdapter.ViewHolder>() {

    class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val authorName: TextView = v.findViewById(R.id.tv_poll_author)
        val question: TextView = v.findViewById(R.id.tv_poll_question)
        val optionsContainer: LinearLayout = v.findViewById(R.id.options_container)
        val authorActions: View = v.findViewById(R.id.layout_author_actions)
        val btnVoters: TextView = v.findViewById(R.id.btn_view_voters)
        val btnDelete: ImageButton = v.findViewById(R.id.btn_delete_poll)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_poll, parent, false)
        return ViewHolder(v)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val poll = polls[position]
        val currentUid = FirebaseAuth.getInstance().currentUser?.uid

        holder.authorName.text = if (poll.isAnonymous) "Анонимный опрос" else "Автор: ${poll.authorName}"
        holder.question.text = poll.question
        holder.optionsContainer.removeAllViews()

        // Управление кнопками автора
        if (poll.authorUid == currentUid) {
            holder.btnDelete.visibility = View.VISIBLE
            holder.btnDelete.setOnClickListener { onDelete(poll) }
            
            if (poll.votes.isNotEmpty()) {
                holder.authorActions.visibility = View.VISIBLE
                holder.btnVoters.setOnClickListener { onViewVoters(poll) }
            } else {
                holder.authorActions.visibility = View.GONE
            }
        } else {
            holder.btnDelete.visibility = View.GONE
            holder.authorActions.visibility = View.GONE
        }

        val totalVotes = poll.votes.size.toFloat()
        val userVote = poll.votes[currentUid]

        poll.options.forEachIndexed { index, optionText ->
            val optionView = LayoutInflater.from(holder.itemView.context)
                .inflate(R.layout.item_poll_option, holder.optionsContainer, false)
            
            val radioButton: RadioButton = optionView.findViewById(R.id.rb_option)
            val progress: ProgressBar = optionView.findViewById(R.id.pb_vote_progress)
            val voteCount: TextView = optionView.findViewById(R.id.tv_vote_count)

            radioButton.text = optionText
            radioButton.isChecked = userVote == index
            radioButton.isClickable = false

            val votesForThisOption = poll.votes.values.count { it == index }
            val percentage = if (totalVotes > 0) (votesForThisOption / totalVotes * 100).toInt() else 0
            
            progress.progress = percentage
            voteCount.text = "$percentage% ($votesForThisOption)"

            if (userVote == null) {
                optionView.setOnClickListener { onVote(poll, index) }
            } else {
                optionView.setOnClickListener(null)
            }
            
            holder.optionsContainer.addView(optionView)
        }
    }

    override fun getItemCount() = polls.size
}