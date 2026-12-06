package com.jsphgeiger.ytdownloadium

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Environment
import android.os.storage.StorageManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.navigation.NavDeepLinkBuilder
import androidx.preference.PreferenceManager
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.jsphgeiger.ytdownloadium.data.HistoryItem
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CancellationException
import java.io.File

class DownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val notificationId = id.hashCode()
    private val queueIntent by lazy { openScreen(R.id.navigation_queue) }

    override suspend fun doWork(): Result {
        val url = inputData.getString("url") ?: return Result.failure()
        val type = inputData.getString("type") ?: "audio"

        setForeground(ForegroundInfo(notificationId, notification("Starting download", 0), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC))

        val prefs = PreferenceManager.getDefaultSharedPreferences(applicationContext)
        val tempDir = File(applicationContext.cacheDir, "download-$id")
        return try {
            YoutubeDL.getInstance().init(applicationContext)
            FFmpeg.getInstance().init(applicationContext)
            // Bundled yt-dlp goes stale fast so check for a newer release before each download
            if (prefs.getBoolean("update_ytdlp", true)) {
                runCatching { YoutubeDL.getInstance().updateYoutubeDL(applicationContext) }
            }

            val request = YoutubeDLRequest(url)
            // Keeps partial and thumbnail files in the app cache until the final file is moved out
            request.addOption("-P", "temp:" + tempDir.absolutePath)
            val baseFolder = if (type == "audio") Environment.DIRECTORY_MUSIC else Environment.DIRECTORY_DOWNLOADS
            val sdCard = if (prefs.getString("location", "phone") == "sd") {
                applicationContext.getSystemService(StorageManager::class.java).storageVolumes
                    .firstOrNull { it.isRemovable && it.state == Environment.MEDIA_MOUNTED }
            } else {
                null
            }
            // Falls back to phone storage when no SD card is mounted
            val root = sdCard?.directory ?: Environment.getExternalStorageDirectory()
            request.addOption("-P", File(File(root, baseFolder), "Downloadium").absolutePath)
            if (type == "audio") {
                request.addOption("-o", FOLDER_PRESETS[inputData.getInt("folder", 0)])
                request.addOption("-x")
                request.addOption("--audio-format", prefs.getString("audio_format", "mp3")!!)
                request.addOption("--embed-thumbnail")
                request.addOption("--embed-metadata")
                addTagOptions(request)
            } else {
                request.addOption("-o", "%(title)s.%(ext)s")
                request.addOption("-f", "bestvideo[ext=mp4]+bestaudio[ext=m4a]/best")
                request.addOption("--embed-metadata")
            }

            // Dry run prints each track's tags and path to logcat without downloading
            val dryRun = inputData.getBoolean("dryRun", false)
            if (dryRun) {
                request.addOption("--simulate")
                request.addOption("--print", "%(track_number)s | %(artist)s | %(track)s | %(album)s")
                request.addOption("--print", "filename")
            }
            // Writes one title and path line per finished file for the history list
            val historyFile = File(applicationContext.cacheDir, "history-$id.txt")
            val printWhen = if (dryRun) "video" else "after_move"
            request.addCommands(listOf("--print-to-file", "$printWhen:%(title)s\t%(webpage_url)s\t%(filepath,_filename)s", historyFile.absolutePath))

            val host = Uri.parse(url).host ?: ""
            if (prefs.getBoolean("po_token", true) && (host == "youtu.be" || host.endsWith("youtube.com"))) {
                try {
                    val tokens = PoToken.generate(applicationContext)
                    request.addOption("--extractor-args", "youtube:po_token=web.gvs+${tokens.streamingToken};visitor_data=${tokens.visitorData};player_skip=webpage")
                } catch (e: Exception) {
                    if (isStopped) throw e
                    Log.w("DownloadWorker", "PO token generation failed so the download runs without one", e)
                }
            }

            if (isStopped) return Result.failure()
            var lastPercent = -1
            // The queue screen stops the yt-dlp process by this work id
            val response = YoutubeDL.getInstance().execute(request, id.toString()) { progress, _, _ ->
                if (progress.toInt() != lastPercent) {
                    lastPercent = progress.toInt()
                    notificationManager.notify(notificationId, notification("Downloading $type", lastPercent))
                    setProgressAsync(workDataOf("progress" to lastPercent))
                }
            }

            if (dryRun) {
                Log.i("DownloadWorker", "Dry run album=[${inputData.getString("album")}]\n${response.out}\n${response.err}")
            }

            val historyDao = (applicationContext as DownloadiumApp).database.historyDao()
            if (historyFile.exists()) {
                historyDao.insertAll(historyFile.readLines().map { line ->
                    val (title, link, path) = line.split("\t", limit = 3)
                    HistoryItem(title = title, type = type, path = path, dryRun = dryRun, url = link)
                })
                historyFile.delete()
            }

            notificationManager.notify(notificationId + 1, finishedNotification("Download finished"))
            Result.success()
        } catch (e: YoutubeDL.CanceledException) {
            Result.failure()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isStopped) return Result.failure()
            notificationManager.notify(notificationId + 1, finishedNotification("Download failed: ${e.message}"))
            Result.failure()
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun addTagOptions(request: YoutubeDLRequest) {
        val separators = (inputData.getString("separator") ?: "").split(",").filter { it.isNotEmpty() }
        val removeTexts = (inputData.getString("removeText") ?: "").split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val album = inputData.getString("album") ?: ""

        if (inputData.getBoolean("removeBrackets", true)) {
            removeFromTitle(request, """\s*(?:\([^)]*\)|\[[^\]]*\]|【[^】]*】)""")
        }
        for (text in removeTexts) {
            removeFromTitle(request, escapeRegex(text))
        }
        // Trims the ends and squeezes the double spaces left behind by removals
        removeFromTitle(request, """^\s+|\s+$|(?<=\s)\s+""")

        if (separators.isNotEmpty()) {
            val parts = inputData.getIntArray("parts") ?: intArrayOf(0, 1)
            val anySeparator = separators.joinToString("|") { escapeRegex(it) }
            val groups = parts.map { part ->
                val field = PART_FIELDS[part]
                if (field == "skip") "(?:.+?)" else "(?P<$field>.+?)"
            }
            request.addOption("--parse-metadata", "title:^" + groups.joinToString("(?:$anySeparator)") + "$")
        }
        // Uses the channel name as artist and drops the Topic suffix from YouTube Music channels
        request.addOption("--parse-metadata", "%(artist,uploader|)s:%(artist)s")
        request.addOption("--parse-metadata", "%(artist|)s:(?P<artist>.+?)(?: - Topic)?$")
        if (album.isNotEmpty()) {
            // Brackets stop yt-dlp from reading a one word album as a field name
            val escaped = album.replace("%", "%%").replace(":", "\\:")
            request.addOption("--parse-metadata", "[$escaped]:\\[(?P<album>.+)\\]")
        }
        request.addOption("--parse-metadata", "%(artist|)s:%(album_artist)s")
        request.addOption("--parse-metadata", "%(track_number,playlist_index|)s:%(track_number)s")
    }

    private fun removeFromTitle(request: YoutubeDLRequest, regex: String) {
        request.addCommands(listOf("--replace-in-metadata", "title", regex, ""))
    }

    // Backslashes every symbol so yt-dlp matches the text literally
    private fun escapeRegex(text: String): String {
        return text.map { if (it.isLetterOrDigit()) "$it" else "\\$it" }.joinToString("")
    }

    private fun notification(text: String, progress: Int): Notification {
        return NotificationCompat.Builder(applicationContext, DownloadiumApp.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Downloadium")
            .setContentText(text)
            .setProgress(100, progress, progress == 0)
            .setOngoing(true)
            .setContentIntent(queueIntent)
            .build()
    }

    private fun finishedNotification(text: String): Notification {
        return NotificationCompat.Builder(applicationContext, DownloadiumApp.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Downloadium")
            .setContentText(text)
            .setContentIntent(openScreen(R.id.navigation_history))
            .setAutoCancel(true)
            .build()
    }

    private fun openScreen(destination: Int): PendingIntent {
        return NavDeepLinkBuilder(applicationContext)
            .setGraph(R.navigation.mobile_navigation)
            .setDestination(destination)
            .createPendingIntent()
    }

    companion object {
        const val TAG = "download"
        const val URL_TAG = "url:"

        // yt-dlp field for each part_names choice in strings.xml
        val PART_FIELDS = listOf("artist", "track", "album", "track_number", "skip")

        // Output templates for each folder_presets choice in strings.xml
        val FOLDER_PRESETS = listOf(
            "%(track,title)s.%(ext)s",
            "%(artist,uploader|Unknown Artist)s/%(track,title)s.%(ext)s",
            "%(album_artist,artist,uploader|Unknown Artist)s/%(album|Singles)s/%(playlist_index&{:02d} |)s%(track,title)s.%(ext)s"
        )
    }
}
