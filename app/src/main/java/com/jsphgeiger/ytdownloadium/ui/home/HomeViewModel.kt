package com.jsphgeiger.ytdownloadium.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.jsphgeiger.ytdownloadium.DownloadiumApp
import com.jsphgeiger.ytdownloadium.data.Link
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as DownloadiumApp).linkRepository

    val links: LiveData<List<Link>> = repository.links

    fun add(url: String) {
        viewModelScope.launch {
            repository.add(url)
        }
    }
}