package com.jsphgeiger.ytdownloadium

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Environment
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File

class DownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val notificationId = id.hashCode()

    override suspend fun doWork(): Result {
        val url = inputData.getString("url") ?: return Result.failure()
        val type = inputData.getString("type") ?: "audio"

        setForeground(ForegroundInfo(notificationId, notification("Starting download", 0), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC))

        return try {
            YoutubeDL.getInstance().init(applicationContext)
            FFmpeg.getInstance().init(applicationContext)
            // Bundled yt-dlp goes stale fast so check for a newer release before each download
            runCatching { YoutubeDL.getInstance().updateYoutubeDL(applicationContext) }

            val request = YoutubeDLRequest(url)
            // Keeps partial and thumbnail files in the app cache until the final file is moved out
            request.addOption("-P", "temp:" + applicationContext.cacheDir.absolutePath)
            val baseFolder = if (type == "audio") Environment.DIRECTORY_MUSIC else Environment.DIRECTORY_DOWNLOADS
            request.addOption("-P", File(Environment.getExternalStoragePublicDirectory(baseFolder), "Downloadium").absolutePath)
            if (type == "audio") {
                request.addOption("-o", FOLDER_PRESETS[inputData.getInt("folder", 0)])
                request.addOption("-x")
                request.addOption("--audio-format", "mp3")
                request.addOption("--embed-thumbnail")
                request.addOption("--embed-metadata")
                addTagOptions(request)
            } else {
                request.addOption("-o", "%(title)s.%(ext)s")
                request.addOption("-f", "bestvideo[ext=mp4]+bestaudio[ext=m4a]/best")
            }

            // Dry run prints each track's tags and path to logcat without downloading
            val dryRun = inputData.getBoolean("dryRun", false)
            if (dryRun) {
                request.addOption("--simulate")
                request.addOption("--print", "%(track_number)s | %(artist)s | %(track)s | %(album)s")
                request.addOption("--print", "filename")
            }

            var lastPercent = -1
            val response = YoutubeDL.getInstance().execute(request) { progress, _, _ ->
                if (progress.toInt() != lastPercent) {
                    lastPercent = progress.toInt()
                    notificationManager.notify(notificationId, notification("Downloading $type", lastPercent))
                }
            }

            if (dryRun) {
                Log.i("DownloadWorker", "Dry run album=[${inputData.getString("album")}]\n${response.out}\n${response.err}")
            }

            notificationManager.notify(notificationId + 1, finishedNotification("Download finished"))
            Result.success()
        } catch (e: Exception) {
            notificationManager.notify(notificationId + 1, finishedNotification("Download failed: ${e.message}"))
            Result.failure()
        }
    }

    private fun addTagOptions(request: YoutubeDLRequest) {
        val separator = inputData.getString("separator") ?: ""
        val album = inputData.getString("album") ?: ""

        if (separator.isNotEmpty()) {
            val pattern = if (inputData.getBoolean("artistFirst", true)) "%(artist)s$separator%(track)s" else "%(track)s$separator%(artist)s"
            request.addOption("--parse-metadata", "title:$pattern")
        }
        if (album.isNotEmpty()) {
            // Brackets stop yt-dlp from reading a one word album as a field name
            val escaped = album.replace("%", "%%").replace(":", "\\:")
            request.addOption("--parse-metadata", "[$escaped]:\\[(?P<album>.+)\\]")
        }
        request.addOption("--parse-metadata", "%(artist|)s:%(album_artist)s")
        request.addOption("--parse-metadata", "%(playlist_index|)s:%(track_number)s")
    }

    private fun notification(text: String, progress: Int): Notification {
        return NotificationCompat.Builder(applicationContext, DownloadiumApp.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Downloadium")
            .setContentText(text)
            .setProgress(100, progress, progress == 0)
            .setOngoing(true)
            .build()
    }

    private fun finishedNotification(text: String): Notification {
        return NotificationCompat.Builder(applicationContext, DownloadiumApp.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Downloadium")
            .setContentText(text)
            .build()
    }

    companion object {
        // Output templates for each folder_presets choice in strings.xml
        val FOLDER_PRESETS = listOf(
            "%(track,title)s.%(ext)s",
            "%(artist,uploader|Unknown Artist)s/%(track,title)s.%(ext)s",
            "%(album_artist,artist,uploader|Unknown Artist)s/%(album|Singles)s/%(playlist_index&{:02d} |)s%(track,title)s.%(ext)s"
        )
    }
}
