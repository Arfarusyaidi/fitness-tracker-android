package com.example.lab3_ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.lab3_ui.databinding.ItemCalendarDayBinding
import java.time.LocalDate

data class CalendarDayCell(
    val date: LocalDate?,
    val isToday: Boolean,
    val isSelected: Boolean,
    val sportColorResIds: List<Int>
)

class CalendarDayAdapter(
    private val onDaySelected: (LocalDate) -> Unit
) : RecyclerView.Adapter<CalendarDayAdapter.DayViewHolder>() {

    private var cells: List<CalendarDayCell> = emptyList()

    fun submitCells(newCells: List<CalendarDayCell>) {
        cells = newCells
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = cells.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayViewHolder {
        val binding = ItemCalendarDayBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DayViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DayViewHolder, position: Int) {
        val cell = cells[position]
        val ctx = holder.binding.root.context
        with(holder.binding) {
            if (cell.date == null) {
                tvDayNumber.text = ""
                tvDayNumber.background = null
                dotSport0.visibility = View.GONE
                dotSport1.visibility = View.GONE
                dotSport2.visibility = View.GONE
                root.setOnClickListener(null)
                root.isClickable = false
                return
            }

            tvDayNumber.text = cell.date.dayOfMonth.toString()
            root.isClickable = true

            when {
                cell.isSelected -> {
                    tvDayNumber.setBackgroundResource(R.drawable.bg_circle_dot)
                    tvDayNumber.backgroundTintList =
                        ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.garmin_blue))
                    tvDayNumber.setTextColor(Color.WHITE)
                }
                cell.isToday -> {
                    tvDayNumber.setBackgroundResource(R.drawable.bg_pill_badge)
                    tvDayNumber.backgroundTintList =
                        ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.card_elevated))
                    tvDayNumber.setTextColor(ContextCompat.getColor(ctx, R.color.garmin_blue))
                }
                else -> {
                    tvDayNumber.background = null
                    tvDayNumber.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                }
            }

            val dots = listOf(dotSport0, dotSport1, dotSport2)
            dots.forEachIndexed { idx, dotView ->
                val colorRes = cell.sportColorResIds.getOrNull(idx)
                if (colorRes != null) {
                    dotView.visibility = View.VISIBLE
                    dotView.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, colorRes))
                } else {
                    dotView.visibility = View.GONE
                }
            }

            root.setOnClickListener {
                onDaySelected(cell.date)
            }
        }
    }

    class DayViewHolder(val binding: ItemCalendarDayBinding) :
        RecyclerView.ViewHolder(binding.root)
}
