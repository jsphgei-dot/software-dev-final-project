package com.jsphgeiger.ytdownloadium.ui.queue

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkQuery
import com.jsphgeiger.ytdownloadium.DownloadWorker
import com.jsphgeiger.ytdownloadium.databinding.FragmentQueueBinding
import com.yausername.youtubedl_android.YoutubeDL

class QueueFragment : Fragment() {

    private var _binding: FragmentQueueBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentQueueBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val workManager = WorkManager.getInstance(requireContext())
        val adapter = QueueAdapter { work ->
            YoutubeDL.getInstance().destroyProcessById(work.id.toString())
            workManager.cancelWorkById(work.id)
        }
        binding.queueList.adapter = adapter

        val query = WorkQuery.Builder.fromTags(listOf(DownloadWorker.TAG))
            .addStates(listOf(WorkInfo.State.ENQUEUED, WorkInfo.State.RUNNING))
            .build()
        workManager.getWorkInfosLiveData(query).observe(viewLifecycleOwner) { works ->
            adapter.submitList(works)
            binding.emptyText.isVisible = works.isEmpty()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
