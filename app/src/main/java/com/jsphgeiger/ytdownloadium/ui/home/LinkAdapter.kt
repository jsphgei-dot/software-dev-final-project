package com.jsphgeiger.ytdownloadium.ui.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.jsphgeiger.ytdownloadium.data.Link
import com.jsphgeiger.ytdownloadium.databinding.ItemLinkBinding

class LinkAdapter : ListAdapter<Link, LinkAdapter.LinkViewHolder>(DIFF) {

    class LinkViewHolder(val binding: ItemLinkBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LinkViewHolder {
        val binding = ItemLinkBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return LinkViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LinkViewHolder, position: Int) {
        holder.binding.urlText.text = getItem(position).url
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Link>() {
            override fun areItemsTheSame(old: Link, new: Link) = old.id == new.id
            override fun areContentsTheSame(old: Link, new: Link) = old == new
        }
    }
}
