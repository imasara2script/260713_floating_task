package com.example.floatingtask

import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.io.File
import org.json.JSONArray

class WebMediaHandler(
    private val context: Context,
    private val listener: MediaActionListener
) {

    interface MediaActionListener {
        fun onPickRingtone(intent: Intent)
        fun onBackupData(fileName: String, jsonData: String, type: String)
        fun onRestoreData()
        fun onTakePhoto(uri: android.net.Uri, file: File)
        fun onRecordVideo(uri: android.net.Uri, file: File)
        fun onExportMedia()
    }

    private val prefs = context.getSharedPreferences("auto_backup_prefs", Context.MODE_PRIVATE)

    fun saveAutoBackup(jsonData: String) {
        try {
            val timestamp = System.currentTimeMillis()
            val fileName = "auto_backup_$timestamp.json"
            context.openFileOutput(fileName, Context.MODE_PRIVATE).use {
                it.write(jsonData.toByteArray())
            }
            prefs.edit().putLong("last_backup_time", timestamp).apply()
            AppLogger.log(context, "Auto backup saved: $fileName")
            
            cleanOldBackups()
        } catch (e: Exception) {
            AppLogger.log(context, "Failed to save auto backup: ${e.message}")
        }
    }

    private fun cleanOldBackups() {
        val maxCount = getAutoBackupCount()
        val files = context.fileList()
            .filter { it.startsWith("auto_backup_") && it.endsWith(".json") }
            .sortedDescending()
        
        if (files.size > maxCount) {
            for (i in maxCount until files.size) {
                context.deleteFile(files[i])
                AppLogger.log(context, "Deleted old auto backup: ${files[i]}")
            }
        }
    }

    fun getAutoBackupList(): String {
        val files = context.fileList()
            .filter { it.startsWith("auto_backup_") && it.endsWith(".json") }
            .map { it.removePrefix("auto_backup_").removeSuffix(".json") }
            .sortedDescending()
        return JSONArray(files).toString()
    }

    fun loadAutoBackup(timestamp: String? = null): String? {
        return try {
            val fileName = if (timestamp != null) {
                "auto_backup_$timestamp.json"
            } else {
                val files = context.fileList()
                    .filter { it.startsWith("auto_backup_") && it.endsWith(".json") }
                    .sortedDescending()
                if (files.isEmpty()) return null
                files[0]
            }
            context.openFileInput(fileName).use {
                it.bufferedReader().readText()
            }
        } catch (e: Exception) {
            null
        }
    }

    fun getLastAutoBackupTime(): Long {
        return prefs.getLong("last_backup_time", 0)
    }

    fun isAutoBackupEnabled(): Boolean {
        return prefs.getBoolean("enabled", true)
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("enabled", enabled).apply()
    }

    fun getAutoBackupCount(): Int {
        return prefs.getInt("max_backup_count", 1)
    }

    fun setAutoBackupCount(count: Int) {
        val safeCount = count.coerceIn(1, 5)
        prefs.edit().putInt("max_backup_count", safeCount).apply()
        cleanOldBackups() // 保持数が減った場合に即座に削除を実行
    }

    fun pickRingtone() {
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALL)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, context.getString(R.string.pick_melody))
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
        }
        listener.onPickRingtone(intent)
    }

    fun backupData(jsonData: String, type: String) {
        val sdf = SimpleDateFormat("yyyyMMdd HHmmss", Locale.getDefault())
        val timestamp = sdf.format(Date())
        val fileName = "floating task $type $timestamp.json"
        listener.onBackupData(fileName, jsonData, type)
    }

    fun restoreData() {
        listener.onRestoreData()
    }

    fun exportMedia() {
        listener.onExportMedia()
    }

    fun playMelody(melody: String, looping: Boolean = false, audioAttribute: String = "alarm") {
        MelodyPlayer.play(context, melody, looping, audioAttribute = audioAttribute)
    }

    fun playMelody(melody: String, looping: Boolean = false, audioAttribute: String = "alarm", melodyMode: String = "count", melodyCount: Int = 1, melodyDurationSec: Int = 300) {
        MelodyPlayer.play(context, melody, melodyMode, melodyCount, melodyDurationSec, audioAttribute = audioAttribute)
    }

    fun stopMelody() {
        MelodyPlayer.stop()
    }

    fun takePhoto() {
        val mediaDir = File(context.filesDir, "task_media")
        if (!mediaDir.exists()) mediaDir.mkdirs()
        val file = File(mediaDir, "photo_${System.currentTimeMillis()}.jpg")
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        listener.onTakePhoto(uri, file)
    }

    fun recordVideo() {
        val mediaDir = File(context.filesDir, "task_media")
        if (!mediaDir.exists()) mediaDir.mkdirs()
        val file = File(mediaDir, "video_${System.currentTimeMillis()}.mp4")
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        listener.onRecordVideo(uri, file)
    }

    fun getMediaStorageSize(): Long {
        try {
            val mediaDir = File(context.filesDir, "task_media")
            if (!mediaDir.exists() || !mediaDir.isDirectory) return 0L
            var totalSize = 0L
            mediaDir.walkTopDown().forEach { file ->
                if (file.isFile) {
                    totalSize += file.length()
                }
            }
            return totalSize
        } catch (e: Exception) {
            AppLogger.log(context, "Error getting media storage size: ${e.message}")
            return 0L
        }
    }

    fun getMediaFileInfo(url: String): String {
        val json = org.json.JSONObject()
        try {
            var filePath = url
            if (filePath.startsWith("file://")) {
                filePath = filePath.substring(7)
            }
            val file = File(filePath)
            if (!file.exists()) {
                json.put("exists", false)
                return json.toString()
            }

            json.put("exists", true)
            json.put("size", file.length())
            json.put("lastModified", file.lastModified())

            val lowerPath = filePath.lowercase(Locale.getDefault())
            val isVideo = lowerPath.endsWith(".mp4") || lowerPath.endsWith(".mkv") || lowerPath.endsWith(".webm") || lowerPath.endsWith(".3gp")
            json.put("isVideo", isVideo)

            if (isVideo) {
                val retriever = android.media.MediaMetadataRetriever()
                try {
                    retriever.setDataSource(filePath)
                    val widthStr = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    val heightStr = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    val durationStr = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                    val rotationStr = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)

                    var w = widthStr?.toIntOrNull() ?: 0
                    var h = heightStr?.toIntOrNull() ?: 0
                    val rot = rotationStr?.toIntOrNull() ?: 0
                    if (rot == 90 || rot == 270) {
                        val temp = w
                        w = h
                        h = temp
                    }
                    json.put("width", w)
                    json.put("height", h)
                    json.put("durationMs", durationStr?.toLongOrNull() ?: 0L)
                } catch (e: Exception) {
                    AppLogger.log(context, "Error reading video metadata: ${e.message}")
                } finally {
                    try { retriever.release() } catch (_: Exception) {}
                }
            } else {
                val options = android.graphics.BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                android.graphics.BitmapFactory.decodeFile(filePath, options)
                json.put("width", options.outWidth)
                json.put("height", options.outHeight)
            }
        } catch (e: Exception) {
            AppLogger.log(context, "Error getting media file info: ${e.message}")
            json.put("error", e.message ?: "Unknown error")
        }
        return json.toString()
    }

    fun shareMedia(url: String) {
        try {
            var filePath = url
            if (filePath.startsWith("file://")) {
                filePath = filePath.substring(7)
            }
            val file = File(filePath)
            if (!file.exists()) return

            val contentUri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val lowerPath = filePath.lowercase(Locale.getDefault())
            val mimeType = if (lowerPath.endsWith(".mp4") || lowerPath.endsWith(".mkv") || lowerPath.endsWith(".webm") || lowerPath.endsWith(".3gp")) {
                "video/*"
            } else {
                "image/*"
            }

            android.os.Handler(android.os.Looper.getMainLooper()).post {
                try {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = mimeType
                        putExtra(Intent.EXTRA_STREAM, contentUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(intent, "Share Media")
                    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(chooser)
                } catch (e: Exception) {
                    AppLogger.log(context, "Error sharing media: ${e.message}")
                }
            }
        } catch (e: Exception) {
            AppLogger.log(context, "Failed to share media: ${e.message}")
        }
    }

    fun deleteMediaFile(url: String): Boolean {
        try {
            var filePath = url
            if (filePath.startsWith("file://")) {
                filePath = filePath.substring(7)
            }
            val file = File(filePath)
            val taskMediaDir = File(context.filesDir, "task_media")
            if (file.exists() && file.canonicalPath.startsWith(taskMediaDir.canonicalPath)) {
                val deleted = file.delete()
                AppLogger.log(context, "Deleted media file: $filePath, success: $deleted")
                return deleted
            }
        } catch (e: Exception) {
            AppLogger.log(context, "Failed to delete media file: ${e.message}")
        }
        return false
    }

    fun deleteAllMediaFiles(): Int {
        try {
            val mediaDir = File(context.filesDir, "task_media")
            if (!mediaDir.exists() || !mediaDir.isDirectory) return 0
            var count = 0
            mediaDir.walkTopDown().forEach { file ->
                if (file.isFile) {
                    if (file.delete()) {
                        count++
                    }
                }
            }
            AppLogger.log(context, "Deleted all media files, count: $count")
            return count
        } catch (e: Exception) {
            AppLogger.log(context, "Failed to delete all media files: ${e.message}")
            return 0
        }
    }

    fun exportMediaToDirectory(treeUri: android.net.Uri): Int {
        try {
            val mediaDir = File(context.filesDir, "task_media")
            if (!mediaDir.exists() || !mediaDir.isDirectory) return 0
            val targetDoc = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, treeUri) ?: return 0
            var count = 0
            mediaDir.walkTopDown().forEach { file ->
                if (file.isFile) {
                    val mimeType = if (file.name.lowercase(Locale.getDefault()).endsWith(".mp4")) "video/mp4" else "image/jpeg"
                    val newFile = targetDoc.createFile(mimeType, file.name)
                    if (newFile != null) {
                        context.contentResolver.openOutputStream(newFile.uri)?.use { outputStream ->
                            file.inputStream().use { inputStream ->
                                inputStream.copyTo(outputStream)
                            }
                        }
                        count++
                    }
                }
            }
            AppLogger.log(context, "Exported media files to directory, count: $count")
            return count
        } catch (e: Exception) {
            AppLogger.log(context, "Failed to export media files: ${e.message}")
            return -1
        }
    }
}
