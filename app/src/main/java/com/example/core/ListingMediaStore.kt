package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class ListingAttachedMedia(
    val photoUris: List<Uri> = emptyList(),
    val videoUri: Uri? = null
)

object ListingMediaStore {
    const val MAX_PHOTOS = 8
    private const val PREFS_NAME = "haraj_listing_media"
    private const val KEY_MEDIA_MAP = "listing_media_map_json"
    private const val MEDIA_DIR = "listing_media"

    private val memoryCache = mutableMapOf<String, ListingAttachedMedia>()

    fun saveMedia(context: Context, listingId: String, photoUris: List<Uri>, videoUri: Uri?) {
        if (listingId.isBlank() || (photoUris.isEmpty() && videoUri == null)) return
        val normalizedPhotos = photoUris.distinct().take(MAX_PHOTOS)
        val entry = ListingAttachedMedia(photoUris = normalizedPhotos, videoUri = videoUri)
        synchronized(memoryCache) {
            memoryCache[listingId] = entry
        }
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val root = runCatching {
                JSONObject(prefs.getString(KEY_MEDIA_MAP, null) ?: "{}")
            }.getOrElse { JSONObject() }
            val obj = JSONObject().apply {
                put("photos", JSONArray().apply {
                    normalizedPhotos.forEach { put(it.toString()) }
                })
                if (videoUri != null) put("video", videoUri.toString())
            }
            root.put(listingId, obj)
            prefs.edit().putString(KEY_MEDIA_MAP, root.toString()).apply()
        }
    }

    fun deleteMedia(context: Context, listingId: String) {
        if (listingId.isBlank()) return
        synchronized(memoryCache) {
            memoryCache.remove(listingId)
        }
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val root = runCatching {
                JSONObject(prefs.getString(KEY_MEDIA_MAP, null) ?: "{}")
            }.getOrElse { JSONObject() }
            if (root.has(listingId)) {
                root.remove(listingId)
                prefs.edit().putString(KEY_MEDIA_MAP, root.toString()).apply()
            }
        }
    }

    fun getMedia(context: Context, listingId: String): ListingAttachedMedia {
        if (listingId.isBlank()) return ListingAttachedMedia()
        synchronized(memoryCache) {
            memoryCache[listingId]?.let { return it }
        }
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val root = JSONObject(prefs.getString(KEY_MEDIA_MAP, null) ?: "{}")
            val obj = root.optJSONObject(listingId) ?: return ListingAttachedMedia()
            val photosArr = obj.optJSONArray("photos")
            val photos = buildList {
                if (photosArr != null) {
                    for (i in 0 until photosArr.length()) {
                        val raw = photosArr.optString(i).trim()
                        if (raw.isNotEmpty()) add(Uri.parse(raw))
                    }
                }
            }.take(MAX_PHOTOS)
            val videoRaw = obj.optString("video").trim()
            val media = ListingAttachedMedia(
                photoUris = photos,
                videoUri = videoRaw.takeIf { it.isNotEmpty() }?.let { Uri.parse(it) }
            )
            synchronized(memoryCache) { memoryCache[listingId] = media }
            media
        }.getOrDefault(ListingAttachedMedia())
    }

    fun createTempImageUri(context: Context): Uri {
        val dir = File(context.cacheDir, MEDIA_DIR).apply { mkdirs() }
        val file = File(dir, "img_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun createTempVideoUri(context: Context): Uri {
        val dir = File(context.cacheDir, MEDIA_DIR).apply { mkdirs() }
        val file = File(dir, "vid_${System.currentTimeMillis()}.mp4")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun tryTakePersistableRead(context: Context, uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    fun loadVideoPreview(context: Context, uri: Uri): Pair<Bitmap?, String> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            frame to formatDuration(durationMs)
        } catch (_: Exception) {
            null to "فيديو قصير"
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "فيديو قصير"
        val totalSeconds = durationMs / 1000L
        val mins = totalSeconds / 60L
        val secs = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
