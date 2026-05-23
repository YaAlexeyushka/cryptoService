package ru.samsung.itacademy.mdev.getusdrate

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class RateHistoryAdapter : RecyclerView.Adapter<RateHistoryAdapter.ViewHolder>() {

    private val items = mutableListOf<RateHistoryItem>()

    fun addItem(item: RateHistoryItem) {
        items.add(0, item)
        notifyItemInserted(0)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_rate_history, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.textDateTime.text = "${item.date} ${item.time}"
        holder.textRates.text = "USD: ${item.rateUsd}  JPY: ${item.rateJpy}  RUB: ${item.rateRub}"
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val textDateTime: TextView = view.findViewById(R.id.textDateTime)
        val textRates: TextView = view.findViewById(R.id.textRates)
    }
}
