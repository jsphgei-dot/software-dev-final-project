package com.jsphgeiger.ytdownloadium.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.jsphgeiger.ytdownloadium.DownloadiumApp
import com.jsphgeiger.ytdownloadium.R
import com.jsphgeiger.ytdownloadium.databinding.FragmentHistoryBinding
import kotlinx.coroutines.launch
import java.io.File

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val dao = (requireActivity().application as DownloadiumApp).database.historyDao()
        val adapter = HistoryAdapter { item ->
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_title)
                .setMessage(R.string.delete_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.delete) { _, _ ->
                    val file = File(item.path)
                    if (file.exists() && !file.delete()) {
                        Toast.makeText(requireContext(), R.string.delete_failed, Toast.LENGTH_SHORT).show()
                    } else {
                        viewLifecycleOwner.lifecycleScope.launch { dao.delete(item) }
                    }
                }
                .show()
        }
        binding.historyList.adapter = adapter

        dao.getAll().observe(viewLifecycleOwner) { items ->
            adapter.submitList(items)
            binding.emptyText.isVisible = items.isEmpty()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
