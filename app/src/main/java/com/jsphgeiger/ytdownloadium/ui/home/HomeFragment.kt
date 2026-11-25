package com.jsphgeiger.ytdownloadium.ui.home

import android.content.Intent
import android.os.Bundle
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.ui.onNavDestinationSelected
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import com.jsphgeiger.ytdownloadium.R
import com.jsphgeiger.ytdownloadium.ShareActivity
import com.jsphgeiger.ytdownloadium.databinding.FragmentHomeBinding

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.home_menu, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return menuItem.onNavDestinationSelected(findNavController())
            }
        }, viewLifecycleOwner)

        binding.downloadButton.setOnClickListener {
            val url = binding.urlInput.text.toString().trim()
            if (!Regex("https?://\\S+").matches(url)) {
                binding.urlLayout.error = getString(R.string.url_error)
                return@setOnClickListener
            }
            binding.urlLayout.error = null

            // Opens the same download sheet that a share from YouTube opens
            val intent = Intent(requireContext(), ShareActivity::class.java)
                .setAction(Intent.ACTION_SEND)
                .putExtra(Intent.EXTRA_TEXT, url)
            startActivity(intent)
        }

        binding.urlInput.setOnEditorActionListener { _, _, _ ->
            binding.downloadButton.performClick()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
