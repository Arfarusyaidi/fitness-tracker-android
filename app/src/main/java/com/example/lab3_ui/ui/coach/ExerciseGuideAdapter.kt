package com.example.lab3_ui.ui.coach

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.lab3_ui.data.remote.ExerciseGuide
import com.example.lab3_ui.databinding.ItemExerciseGuideBinding

class ExerciseGuideAdapter(
    private val onExerciseClick: (ExerciseGuide) -> Unit
) : ListAdapter<ExerciseGuide, ExerciseGuideAdapter.GuideViewHolder>(GuideDiffCallback) {

    class GuideViewHolder(val binding: ItemExerciseGuideBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GuideViewHolder {
        val binding = ItemExerciseGuideBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return GuideViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GuideViewHolder, position: Int) {
        val guide = getItem(position)
        with(holder.binding) {
            tvExerciseName.text = guide.name

            val equipText = guide.equipment.take(2).joinToString(", ")
            tvExerciseCategoryEquip.text = "${guide.categoryName} • $equipText"

            val muscleSummary = if (guide.primaryMuscles.isNotEmpty()) {
                "Target: ${guide.primaryMuscles.take(2).joinToString(", ")}"
            } else {
                guide.recommendedSets
            }
            tvExerciseMuscles.text = "$muscleSummary • ${guide.recommendedSets}"

            if (!guide.imageUrl.isNullOrBlank()) {
                ivExerciseThumb.visibility = View.VISIBLE
                flFallbackBadge.visibility = View.GONE
                ivExerciseThumb.load(guide.imageUrl) {
                    crossfade(true)
                    listener(
                        onError = { _, _ ->
                            ivExerciseThumb.visibility = View.GONE
                            flFallbackBadge.visibility = View.VISIBLE
                        }
                    )
                }
            } else {
                ivExerciseThumb.visibility = View.GONE
                flFallbackBadge.visibility = View.VISIBLE
            }

            root.setOnClickListener {
                onExerciseClick(guide)
            }
        }
    }

    object GuideDiffCallback : DiffUtil.ItemCallback<ExerciseGuide>() {
        override fun areItemsTheSame(oldItem: ExerciseGuide, newItem: ExerciseGuide): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: ExerciseGuide, newItem: ExerciseGuide): Boolean =
            oldItem == newItem
    }
}
