package com.jsphgeiger.ytdownloadium.ui.history

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.jsphgeiger.ytdownloadium.R
import com.jsphgeiger.ytdownloadium.data.HistoryItem
import com.jsphgeiger.ytdownloadium.databinding.ItemHistoryBinding

class HistoryAdapter : ListAdapter<HistoryItem, HistoryAdapter.HistoryViewHolder>(DIFF) {

    class HistoryViewHolder(val binding: ItemHistoryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val binding = ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return HistoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        val item = getItem(position)
        val context = holder.itemView.context
        val type = context.getString(if (item.type == "video") R.string.video else R.string.audio)
        val date = DateUtils.formatDateTime(context, item.finishedAt, DateUtils.FORMAT_SHOW_DATE)
        holder.binding.titleText.text = item.title
        holder.binding.typeText.text = context.getString(if (item.dryRun) R.string.dry_run_detail else R.string.history_detail, type, date)
        holder.binding.pathText.text = item.path
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<HistoryItem>() {
            override fun areItemsTheSame(old: HistoryItem, new: HistoryItem) = old.id == new.id
            override fun areContentsTheSame(old: HistoryItem, new: HistoryItem) = old == new
        }
    }
}
