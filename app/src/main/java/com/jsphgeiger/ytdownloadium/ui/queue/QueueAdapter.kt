package com.jsphgeiger.ytdownloadium.ui.queue

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.work.WorkInfo
import com.jsphgeiger.ytdownloadium.DownloadWorker
import com.jsphgeiger.ytdownloadium.R
import com.jsphgeiger.ytdownloadium.databinding.ItemQueueBinding

class QueueAdapter(private val onCancel: (WorkInfo) -> Unit) : ListAdapter<WorkInfo, QueueAdapter.QueueViewHolder>(DIFF) {

    class QueueViewHolder(val binding: ItemQueueBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): QueueViewHolder {
        val binding = ItemQueueBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return QueueViewHolder(binding)
    }

    override fun onBindViewHolder(holder: QueueViewHolder, position: Int) {
        val work = getItem(position)
        val percent = work.progress.getInt("progress", 0)
        val running = work.state == WorkInfo.State.RUNNING
        holder.binding.urlText.text = work.tags.firstOrNull { it.startsWith(DownloadWorker.URL_TAG) }?.removePrefix(DownloadWorker.URL_TAG)
        holder.binding.statusText.text = if (running) "$percent%" else holder.itemView.context.getString(R.string.queue_waiting)
        // Spins until yt-dlp reports its first percent
        holder.binding.progressBar.isIndeterminate = percent == 0
        holder.binding.progressBar.progress = percent
        holder.binding.cancelButton.setOnClickListener { onCancel(work) }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<WorkInfo>() {
            override fun areItemsTheSame(old: WorkInfo, new: WorkInfo) = old.id == new.id
            override fun areContentsTheSame(old: WorkInfo, new: WorkInfo) = old == new
        }
    }
}
