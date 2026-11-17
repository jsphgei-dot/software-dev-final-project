package com.jsphgeiger.ytdownloadium

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.jsphgeiger.ytdownloadium.databinding.SheetDownloadBinding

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

        val presets = resources.getStringArray(R.array.folder_presets)
        val binding = SheetDownloadBinding.inflate(layoutInflater)
        binding.urlText.text = url
        binding.separatorInput.setText(" - ")
        binding.folderInput.setText(presets[0], false)
        binding.typeGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                binding.tagSection.isVisible = checkedId == R.id.audioButton
            }
        }

        val sheet = BottomSheetDialog(this)
        sheet.setContentView(binding.root)
        sheet.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        sheet.setOnCancelListener { finish() }

        binding.downloadButton.setOnClickListener {
            val audio = binding.typeGroup.checkedButtonId == R.id.audioButton
            sheet.dismiss()
            download(workDataOf(
                "url" to url,
                "type" to if (audio) "audio" else "video",
                "separator" to binding.separatorInput.text.toString(),
                "artistFirst" to !binding.titleFirstSwitch.isChecked,
                "album" to binding.albumInput.text.toString().trim(),
                "folder" to presets.indexOf(binding.folderInput.text.toString())
            ))
        }
        sheet.show()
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
