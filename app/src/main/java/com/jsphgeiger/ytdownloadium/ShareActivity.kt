package com.jsphgeiger.ytdownloadium

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.preference.PreferenceManager
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.jsphgeiger.ytdownloadium.databinding.ItemPartBinding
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

        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val layout = prefs.getString("title_layout", "full")!!
        val presets = resources.getStringArray(R.array.folder_presets)
        val binding = SheetDownloadBinding.inflate(layoutInflater)
        binding.urlText.text = url
        binding.removeBracketsSwitch.isChecked = prefs.getBoolean("remove_brackets", true)
        binding.removeInput.setText(prefs.getString("remove_text", ""))
        binding.separatorInput.doAfterTextChanged { binding.partSection.isVisible = !it.isNullOrEmpty() }
        binding.separatorInput.setText(if (layout == "full") "" else prefs.getString("separator", " - "))
        binding.folderInput.setText(presets[prefs.getString("folder", "0")!!.toInt()], false)
        val partNames = resources.getStringArray(R.array.part_names)
        val parts = mutableListOf<ItemPartBinding>()
        fun addPart(nameIndex: Int) {
            val part = ItemPartBinding.inflate(layoutInflater, binding.partList, false)
            part.root.hint = getString(R.string.part_hint, parts.size + 1)
            part.partInput.setText(partNames[nameIndex], false)
            binding.partList.addView(part.root)
            parts.add(part)
            binding.removePartButton.isVisible = parts.size > 2
        }
        val startParts = if (layout == "full") listOf("0", "1") else layout.split(",")
        startParts.forEach { addPart(it.toInt()) }
        binding.addPartButton.setOnClickListener { addPart(partNames.lastIndex) }
        binding.removePartButton.setOnClickListener {
            binding.partList.removeView(parts.removeAt(parts.lastIndex).root)
            binding.removePartButton.isVisible = parts.size > 2
        }

        binding.typeGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                binding.tagSection.isVisible = checkedId == R.id.audioButton
            }
        }
        if (prefs.getString("type", "audio") == "video") {
            binding.typeGroup.check(R.id.videoButton)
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
                "parts" to parts.map { partNames.indexOf(it.partInput.text.toString()) }.toIntArray(),
                "removeBrackets" to binding.removeBracketsSwitch.isChecked,
                "removeText" to binding.removeInput.text.toString(),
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
            .addTag(DownloadWorker.TAG)
            .addTag(DownloadWorker.URL_TAG + data.getString("url"))
            .build()
        WorkManager.getInstance(this).enqueue(request)
        finish()
    }
}
