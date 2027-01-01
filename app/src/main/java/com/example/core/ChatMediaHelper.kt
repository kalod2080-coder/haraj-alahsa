package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.data.ChatMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class RecordedVoiceNote(
    val base64Data: String,
    val durationSec: Int,
    val localUri: Uri
)

data class ChatVideoPayload(
    val mediaData: String,
    val mediaMime: String,
    val durationSec: Int,
    val localUri: Uri
)

object ChatMediaHelper {
    private const val MEDIA_DIR = "chat_media"
    private const val MAX_BASE64_CHARS = 480_000
    private const val MAX_RAW_VIDEO_BYTES = 320_000

    fun createTempImageUri(context: Context): Uri {
        val dir = File(context.cacheDir, MEDIA_DIR).apply { mkdirs() }
        val file = File(dir, "chat_img_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun isVideoUri(context: Context, uri: Uri): Boolean {
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
        if (mime.startsWith("video/", ignoreCase = true)) return true
        val path = uri.toString().lowercase(Locale.US)
        return path.endsWith(".mp4") || path.endsWith(".mov") || path.endsWith(".mkv") || path.endsWith(".3gp")
    }

    fun compressImageToBase64(
        context: Context,
        uri: Uri,
        maxBase64Chars: Int = MAX_BASE64_CHARS,
        maxDimension: Int = 720
    ): String? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var sampleSize = 1
            val w = bounds.outWidth
            val h = bounds.outHeight
            if (w > maxDimension || h > maxDimension) {
                while ((w / sampleSize) > maxDimension * 2 || (h / sampleSize) > maxDimension * 2) {
                    sampleSize *= 2
                }
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val scaled = scaleBitmapToMax(decoded, maxDimension)
            val targetRawBytes = (maxBase64Chars * 3 / 4).coerceAtMost(300_000)
            val baos = ByteArrayOutputStream()
            var quality = 72
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            while (baos.size() > targetRawBytes && quality > 25) {
                baos.reset()
                quality -= 12
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            }
            if (scaled !== decoded) decoded.recycle()
            val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            if (encoded.length <= maxBase64Chars) encoded else null
        }.getOrNull()
    }

    fun prepareVideoPayload(context: Context, uri: Uri): ChatVideoPayload {
        val retriever = MediaMetadataRetriever()
        var durationSec = 0
        var frame: Bitmap? = null
        try {
            retriever.setDataSource(context, uri)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            durationSec = (durMs / 1000L).toInt().coerceIn(0, 300)
            frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } catch (_: Exception) {
        } finally {
            runCatching { retriever.release() }
        }

        // Check if video is compact enough to sync across devices in Firestore (< 320 KB)
        val rawBytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(16_384)
                var total = 0
                while (true) {
                    val read = input.read(chunk)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_RAW_VIDEO_BYTES) {
                        return@use null
                    }
                    buffer.write(chunk, 0, read)
                }
                buffer.toByteArray()
            }
        }.getOrNull()

        if (rawBytes != null && rawBytes.isNotEmpty()) {
            val encoded = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
            if (encoded.length <= MAX_BASE64_CHARS) {
                frame?.recycle()
                return ChatVideoPayload(
                    mediaData = encoded,
                    mediaMime = "video/mp4",
                    durationSec = durationSec,
                    localUri = uri
                )
            }
        }

        // Otherwise send a crisp JPEG video thumbnail cross-device + keep local video Uri
        val thumbBase64 = frame?.let { bmp ->
            val scaled = scaleBitmapToMax(bmp, 480)
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 65, out)
            if (scaled !== bmp) bmp.recycle()
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP).takeIf { it.length <= MAX_BASE64_CHARS }
        }.orEmpty()

        return ChatVideoPayload(
            mediaData = thumbBase64,
            mediaMime = if (thumbBase64.isNotEmpty()) "image/jpeg" else "video/mp4",
            durationSec = durationSec,
            localUri = uri
        )
    }

    fun decodeBase64Bitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    fun materializeMediaFile(context: Context, message: ChatMessage, extension: String): File? {
        if (message.mediaData.isBlank()) return null
        return runCatching {
            val dir = File(context.cacheDir, MEDIA_DIR).apply { mkdirs() }
            val safeId = message.id.ifBlank { "${message.senderId}_${message.createdAt?.seconds ?: 0L}" }
                .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val file = File(dir, "media_${safeId}.$extension")
            if (!file.exists() || file.length() == 0L) {
                val bytes = Base64.decode(message.mediaData, Base64.DEFAULT)
                file.writeBytes(bytes)
            }
            file
        }.getOrNull()
    }

    fun formatDurationSec(seconds: Int): String {
        val safe = max(0, seconds)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    private fun scaleBitmapToMax(bmp: Bitmap, maxDim: Int): Bitmap {
        val w = bmp.width
        val h = bmp.height
        if (w <= maxDim && h <= maxDim) return bmp
        val ratio = maxDim.toFloat() / max(w, h).toFloat()
        val newW = max(1, (w * ratio).roundToInt())
        val newH = max(1, (h * ratio).roundToInt())
        return Bitmap.createScaledBitmap(bmp, newW, newH, true)
    }
}

class ChatVoiceRecorder {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L

    fun startRecording(context: Context): Boolean {
        cancelRecording()
        return runCatching {
            val dir = File(context.cacheDir, "chat_media").apply { mkdirs() }
            val file = File(dir, "voice_${System.currentTimeMillis()}.m4a")
            @Suppress("DEPRECATION")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(16_000)
                setAudioEncodingBitRate(24_000)
                setMaxDuration(60_000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            outputFile = file
            startedAtMs = System.currentTimeMillis()
            true
        }.getOrElse {
            cancelRecording()
            false
        }
    }

    fun stopRecording(): RecordedVoiceNote? {
        val mr = recorder ?: return null
        val file = outputFile
        val elapsedMs = System.currentTimeMillis() - startedAtMs
        recorder = null
        outputFile = null

        val stoppedCleanly = runCatching {
            mr.stop()
            true
        }.getOrDefault(false)
        runCatching { mr.reset() }
        runCatching { mr.release() }

        if (!stoppedCleanly || file == null || !file.exists() || elapsedMs < 450L) {
            runCatching { file?.delete() }
            return null
        }

        val bytes = runCatching { file.readBytes() }.getOrNull()
        if (bytes == null || bytes.isEmpty()) {
            runCatching { file.delete() }
            return null
        }
        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val durationSec = max(1, (elapsedMs / 1000L).toInt()).coerceAtMost(300)
        return RecordedVoiceNote(
            base64Data = encoded,
            durationSec = durationSec,
            localUri = Uri.fromFile(file)
        )
    }

    fun cancelRecording() {
        val mr = recorder
        val file = outputFile
        recorder = null
        outputFile = null
        if (mr != null) {
            runCatching { mr.stop() }
            runCatching { mr.reset() }
            runCatching { mr.release() }
        }
        if (file != null) {
            runCatching { file.delete() }
        }
    }
}

class ChatVoicePlayer {
    private var mediaPlayer: MediaPlayer? = null
    private val _playingMessageId = MutableStateFlow<String?>(null)
    val playingMessageId: StateFlow<String?> = _playingMessageId.asStateFlow()

    fun togglePlay(context: Context, message: ChatMessage, onError: (String) -> Unit = {}) {
        if (_playingMessageId.value == message.id) {
            stop()
            return
        }
        stop()

        val fileFromBase64 = if (message.mediaData.isNotBlank()) {
            ChatMediaHelper.materializeMediaFile(context, message, "m4a")
        } else {
            null
        }
        val fallbackUri = message.localMediaUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }

        val prepared = runCatching {
            val mp = MediaPlayer()
            when {
                fileFromBase64 != null && fileFromBase64.exists() -> mp.setDataSource(fileFromBase64.absolutePath)
                fallbackUri != null -> mp.setDataSource(context, fallbackUri)
                else -> throw IllegalStateException("المقطع الصوتي غير متوفر.")
            }
            mp.setOnCompletionListener {
                _playingMessageId.value = null
                runCatching { mp.release() }
                if (mediaPlayer === mp) mediaPlayer = null
            }
            mp.setOnErrorListener { _, _, _ ->
                _playingMessageId.value = null
                true
            }
            mp.prepare()
            mp.start()
            mediaPlayer = mp
            _playingMessageId.value = message.id
            true
        }.getOrElse {
            stop()
            onError("تعذر تشغيل المقطع الصوتي.")
            false
        }
        if (!prepared) {
            _playingMessageId.value = null
        }
    }

    fun stop() {
        _playingMessageId.value = null
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.release() }
        }
    }
}
