package com.jsphgeiger.ytdownloadium.data

import androidx.lifecycle.LiveData

class LinkRepository(private val dao: LinkDao) {
    val links: LiveData<List<Link>> = dao.getAll()

    suspend fun add(url: String) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) {
            return
        }
        dao.insert(Link(url = trimmed))
    }
}