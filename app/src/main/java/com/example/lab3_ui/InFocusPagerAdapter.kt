package com.example.lab3_ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.lab3_ui.databinding.ItemInFocusStepsBinding
import com.example.lab3_ui.databinding.ItemInFocusTrainingBinding
import java.util.Locale

class InFocusPagerAdapter(
    private val onCardClick: (Int) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var stepCount: Int = 14242
    private var summary: TrainingSummary = TrainingSummary(0, 0, 0.0, 0, emptySet())

    fun updateData(steps: Int, trainingSummary: TrainingSummary) {
        stepCount = steps
        summary = trainingSummary
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = 2

    override fun getItemViewType(position: Int): Int = position

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == 0) {
            StepsFocusHolder(ItemInFocusStepsBinding.inflate(inflater, parent, false))
        } else {
            TrainingFocusHolder(ItemInFocusTrainingBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is StepsFocusHolder) {
            bindSteps(holder.binding)
            holder.binding.root.setOnClickListener { onCardClick(0) }
        } else if (holder is TrainingFocusHolder) {
            bindTraining(holder.binding)
            holder.binding.root.setOnClickListener { onCardClick(1) }
        }
    }

    private fun bindSteps(binding: ItemInFocusStepsBinding) {
        val ctx = binding.root.context
        val goal = WorkoutMetricsFormatter.DAILY_STEP_GOAL
        val fraction = (stepCount.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
        val pct = ((stepCount.toFloat() / goal.toFloat()) * 100f).toInt()
        val stepsFormatted = String.format(Locale.getDefault(), "%,d", stepCount)
        val goalFormatted = String.format(Locale.getDefault(), "%,d", goal)

        val ringColor = if (stepCount >= goal) {
            ContextCompat.getColor(ctx, R.color.accent_green)
        } else {
            ContextCompat.getColor(ctx, R.color.garmin_blue)
        }

        binding.gaugeDailySteps.setStrokeWidthDp(9f)
        binding.gaugeDailySteps.setAccentColor(ringColor)
        binding.gaugeDailySteps.setCenterText("${pct.coerceAtMost(999)}%", "of goal")
        binding.gaugeDailySteps.setProgress(fraction, animate = true)

        if (stepCount >= goal) {
            val extra = String.format(Locale.getDefault(), "%,d", stepCount - goal)
            binding.tvFocusStepsHeadline.text = "Goal Achieved!"
            binding.tvFocusStepsDetail.text = "$stepsFormatted of $goalFormatted steps"
            binding.tvFocusStepsBadge.text = "+$extra over goal"
            binding.tvFocusStepsBadge.setTextColor(ContextCompat.getColor(ctx, R.color.accent_green))
        } else {
            val remaining = String.format(Locale.getDefault(), "%,d", goal - stepCount)
            binding.tvFocusStepsHeadline.text = "$remaining to go"
            binding.tvFocusStepsDetail.text = "$stepsFormatted of $goalFormatted steps"
            binding.tvFocusStepsBadge.text = "$pct% complete"
            binding.tvFocusStepsBadge.setTextColor(ContextCompat.getColor(ctx, R.color.garmin_blue))
        }
    }

    private fun bindTraining(binding: ItemInFocusTrainingBinding) {
        val ctx = binding.root.context
        val label = if (summary.workoutCount == 1) "1 Activity" else "${summary.workoutCount} Activities"
        binding.tvFocusWorkoutCount.text = label
        binding.tvFocusTotalDistance.text = String.format(Locale.US, "%.1f mi", summary.totalDistanceMiles)
        binding.tvFocusTotalCalories.text = "${String.format(Locale.getDefault(), "%,d", summary.totalCalories)} kcal"

        val dayViews = listOf(
            binding.dayDot0,
            binding.dayDot1,
            binding.dayDot2,
            binding.dayDot3,
            binding.dayDot4,
            binding.dayDot5,
            binding.dayDot6
        )

        val activeBg = ContextCompat.getColor(ctx, R.color.garmin_blue)
        val inactiveBg = ContextCompat.getColor(ctx, R.color.card_elevated)
        val activeText = ContextCompat.getColor(ctx, R.color.white)
        val inactiveText = ContextCompat.getColor(ctx, R.color.text_subtle)

        dayViews.forEachIndexed { index, tv ->
            val active = index in summary.activeDaysOfWeek
            tv.backgroundTintList = ColorStateList.valueOf(if (active) activeBg else inactiveBg)
            tv.setTextColor(if (active) activeText else inactiveText)
        }
    }

    class StepsFocusHolder(val binding: ItemInFocusStepsBinding) :
        RecyclerView.ViewHolder(binding.root)

    class TrainingFocusHolder(val binding: ItemInFocusTrainingBinding) :
        RecyclerView.ViewHolder(binding.root)
}
