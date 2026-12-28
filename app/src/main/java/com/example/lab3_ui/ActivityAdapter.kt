package com.example.lab3_ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.lab3_ui.databinding.ItemActivityBinding

class ActivityAdapter(
    private val onItemClick: (ActivityItem) -> Unit
) : ListAdapter<ActivityItem, ActivityAdapter.ActivityViewHolder>(ActivityDiffCallback) {

    class ActivityViewHolder(val binding: ItemActivityBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ActivityViewHolder {
        val binding = ItemActivityBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ActivityViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ActivityViewHolder, position: Int) {
        val item = getItem(position)
        val ctx = holder.binding.root.context
        val workout = item.rawWorkout
        val sportStyle = WorkoutMetricsFormatter.sportStyleFor(item.activityType)
        val sportColor = ContextCompat.getColor(ctx, sportStyle.colorRes)

        with(holder.binding) {
            flSportBadge.backgroundTintList = ColorStateList.valueOf(sportColor)
            ivSportIcon.setImageResource(sportStyle.iconRes)

            tvActivityTitle.text = item.title
            tvActivityDate.text = "${item.activityType} • ${item.date}"

            if (workout != null) {
                tvActivityStat.text = WorkoutMetricsFormatter.formatCompactDistance(workout.distance, workout.distanceUnit)
                tvActivityDuration.text = workout.duration
                tvActivityPace.text = WorkoutMetricsFormatter.formatPaceOrSpeed(workout)
                val hrPart = if (workout.averageHeartRate != null && workout.averageHeartRate > 0) {
                    " • ${workout.averageHeartRate} bpm"
                } else {
                    ""
                }
                tvActivityMetrics.text = "${workout.caloriesBurned} kcal$hrPart"
            } else {
                tvActivityStat.text = item.mainStat
                tvActivityDuration.text = "--"
                tvActivityPace.text = "--"
                tvActivityMetrics.text = item.metrics
            }

            ivFavoriteBadge.visibility = if (item.isFavorite) View.VISIBLE else View.GONE

            root.setOnClickListener {
                onItemClick(item)
            }
        }
    }

    object ActivityDiffCallback : DiffUtil.ItemCallback<ActivityItem>() {
        override fun areItemsTheSame(oldItem: ActivityItem, newItem: ActivityItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: ActivityItem, newItem: ActivityItem): Boolean {
            return oldItem == newItem
        }
    }
}
