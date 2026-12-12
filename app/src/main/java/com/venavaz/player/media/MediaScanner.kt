package com.venavaz.player.media

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

enum class TimeFilter(val days: Long) {
    ALL(0L),
    DAYS_365(365L),
    DAYS_60(60L),
    DAYS_30(30L),
    DAYS_15(15L)
}

data class MediaItem(
    val id: Long,
    val title: String,
    val uri: Uri,
    val durationMs: Long,
    val dateAddedMs: Long,
    val mimeType: String?,
    val isVideo: Boolean
)

/**
 * MediaScanner — scans device storage via MediaStore.
 * Audio + Video, sorted by DATE_ADDED DESC, with a time filter.
 */
object MediaScanner {

    private val AUDIO_PROJECTION = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.DATE_ADDED,
        MediaStore.Audio.Media.MIME_TYPE
    )

    private val VIDEO_PROJECTION = arrayOf(
        MediaStore.Video.Media._ID,
        MediaStore.Video.Media.TITLE,
        MediaStore.Video.Media.DURATION,
        MediaStore.Video.Media.DATE_ADDED,
        MediaStore.Video.Media.MIME_TYPE
    )

    suspend fun scanAll(context: Context, filter: TimeFilter = TimeFilter.ALL): List<MediaItem> =
        withContext(Dispatchers.IO) {
            val cutoff = when {
                filter.days <= 0L -> 0L
                else -> System.currentTimeMillis() - TimeUnit.DAYS.toMillis(filter.days)
            }
            val audio = scanAudio(context, cutoff)
            val video = scanVideo(context, cutoff)
            (audio + video).sortedByDescending { it.dateAddedMs }
        }

    suspend fun scanAudio(context: Context, filter: TimeFilter = TimeFilter.ALL): List<MediaItem> =
        withContext(Dispatchers.IO) {
            val cutoff = if (filter.days <= 0L) 0L
            else System.currentTimeMillis() - TimeUnit.DAYS.toMillis(filter.days)
            scanAudio(context, cutoff)
        }

    suspend fun scanVideo(context: Context, filter: TimeFilter = TimeFilter.ALL): List<MediaItem> =
        withContext(Dispatchers.IO) {
            val cutoff = if (filter.days <= 0L) 0L
            else System.currentTimeMillis() - TimeUnit.DAYS.toMillis(filter.days)
            scanVideo(context, cutoff)
        }

    private fun scanAudio(context: Context, cutoffMs: Long): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val resolver = context.contentResolver
        resolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            AUDIO_PROJECTION,
            null,
            null,
            MediaStore.Audio.Media.DATE_ADDED + " DESC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            while (cursor.moveToNext()) {
                val dateAdded = cursor.getLong(dateCol) * 1000L
                if (cutoffMs > 0L && dateAdded < cutoffMs) {
                    // cursor is sorted DESC by date, so we can break early
                    break
                }
                val id = cursor.getLong(idCol)
                items += MediaItem(
                    id = id,
                    title = cursor.getString(titleCol) ?: "Unknown",
                    uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id),
                    durationMs = cursor.getLong(durCol),
                    dateAddedMs = dateAdded,
                    mimeType = cursor.getString(mimeCol),
                    isVideo = false
                )
            }
        }
        return items
    }

    private fun scanVideo(context: Context, cutoffMs: Long): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val resolver = context.contentResolver
        resolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            VIDEO_PROJECTION,
            null,
            null,
            MediaStore.Video.Media.DATE_ADDED + " DESC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
            while (cursor.moveToNext()) {
                val dateAdded = cursor.getLong(dateCol) * 1000L
                if (cutoffMs > 0L && dateAdded < cutoffMs) break
                val id = cursor.getLong(idCol)
                items += MediaItem(
                    id = id,
                    title = cursor.getString(titleCol) ?: "Unknown",
                    uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id),
                    durationMs = cursor.getLong(durCol),
                    dateAddedMs = dateAdded,
                    mimeType = cursor.getString(mimeCol),
                    isVideo = true
                )
            }
        }
        return items
    }
}
