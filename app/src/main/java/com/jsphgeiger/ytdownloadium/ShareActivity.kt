package com.jsphgeiger.ytdownloadium

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.jsphgeiger.ytdownloadium.databinding.DialogTagsBinding

class ShareActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: ""
        val url = Regex("https?://\\S+").find(text)?.value
        if (url == null) {
            finish()
            return
        }

        // Morphe quick download sends TYPE so skip the dialog
        val type = intent.getStringExtra("TYPE")
        if (type == "audio" || type == "video") {
            download(workDataOf("url" to url, "type" to type))
            return
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Download")
            .setMessage(url)
            .setPositiveButton("Audio") { _, _ -> showTags(url) }
            .setNegativeButton("Video") { _, _ -> download(workDataOf("url" to url, "type" to "video")) }
            .setOnCancelListener { finish() }
            .show()
    }

    private fun showTags(url: String) {
        val binding = DialogTagsBinding.inflate(layoutInflater)
        binding.separatorInput.setText(" - ")

        MaterialAlertDialogBuilder(this)
            .setTitle("Album tags")
            .setView(binding.root)
            .setPositiveButton("Download") { _, _ ->
                download(workDataOf(
                    "url" to url,
                    "type" to "audio",
                    "separator" to binding.separatorInput.text.toString(),
                    "artistFirst" to binding.artistFirst.isChecked,
                    "album" to binding.albumInput.text.toString().trim(),
                    "folder" to binding.folderSpinner.selectedItemPosition
                ))
            }
            .setOnCancelListener { finish() }
            .show()
    }

    private fun download(data: Data) {
        val input = Data.Builder()
            .putAll(data)
            .putBoolean("dryRun", intent.getBooleanExtra("DRY_RUN", false))
            .build()
        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setInputData(input)
            .build()
        WorkManager.getInstance(this).enqueue(request)
        finish()
    }
}
