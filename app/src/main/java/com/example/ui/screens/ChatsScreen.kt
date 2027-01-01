package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.ChatMediaHelper
import com.example.core.ChatVoicePlayer
import com.example.core.ChatVoiceRecorder
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.HarajConstants
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark
import com.example.ui.theme.HarajBlueSoft
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajPriceGreenSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ChatsScreen(
    conversations: List<Conversation>,
    currentUserId: String,
    hasNotificationPermission: Boolean = true,
    onRequestNotificationPermission: () -> Unit = {},
    onConversationClick: (Conversation) -> Unit,
    onOpenDrawer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onOpenDrawer, modifier = Modifier.testTag("chats_menu_button")) {
                Icon(Icons.Filled.Menu, contentDescription = "القائمة الجانبية", tint = Color.White)
            }
            Text(
                text = "الرسائل",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }

        if (!hasNotificationPermission) {
            Surface(
                color = HarajBlueSoft,
                border = BorderStroke(0.8.dp, HarajBlue.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .clickable(onClick = onRequestNotificationPermission)
                    .testTag("chats_enable_notifications_banner")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = HarajBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "فعّل إشعارات الرسائل الصوتية",
                            style = MaterialTheme.typography.titleSmall,
                            color = HarajBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "اضغط هنا لاستلام تنبيه صوتي فوري عند وصول رسالة أو مقطع صوتي.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (conversations.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Forum,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(58.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "لا توجد محادثات بعد",
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "افتح أي إعلان واضغط زر «محادثة» للتواصل المباشر مع البائع بالرسائل النصية والصوتية والصور.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 116.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(conversations, key = { it.id }) { conv ->
                    val otherName = (if (conv.buyerId == currentUserId) conv.sellerName else conv.buyerName)
                        .ifBlank { "عضو حراج الأحساء" }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorScheme.surface,
                        border = BorderStroke(0.7.dp, colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onConversationClick(conv) }
                            .testTag("conversation_row_${conv.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(HarajBlueSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Person, null, tint = HarajBlue, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = otherName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colorScheme.onSurface
                                    )
                                    Text(
                                        text = HarajConstants.formatRelativeTimeArabic(conv.updatedAt ?: conv.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = conv.listingTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HarajBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = conv.lastMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatRoomScreen(
    conversation: Conversation,
    messages: List<ChatMessage>,
    currentUserId: String,
    onBack: () -> Unit,
    onSendMessage: (String, () -> Unit) -> Unit,
    onSendMediaMessage: (
        text: String,
        messageType: String,
        mediaData: String,
        mediaMime: String,
        localMediaUri: String,
        audioDurationSec: Int,
        onSent: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _ -> }
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var isSendingMedia by remember { mutableStateOf(false) }
    var showMediaChooser by remember { mutableStateOf(false) }

    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewUri by remember { mutableStateOf<Uri?>(null) }
    var previewVideoUri by remember { mutableStateOf<Uri?>(null) }

    val voiceRecorder = remember { ChatVoiceRecorder() }
    val voicePlayer = remember { ChatVoicePlayer() }
    val playingMessageId by voicePlayer.playingMessageId.collectAsStateWithLifecycle()

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.cancelRecording()
            voicePlayer.stop()
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            while (isRecording) {
                delay(1000L)
                recordingSeconds += 1
            }
        } else {
            recordingSeconds = 0
        }
    }

    val imeBottomPx = WindowInsets.ime.getBottom(LocalDensity.current)

    LaunchedEffect(messages.size, imeBottomPx) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val recordPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            Toast.makeText(
                context,
                "تم تفعيل الميكروفون! اضغط مطولاً على أيقونة الميكروفون للتسجيل.",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            Toast.makeText(
                context,
                "يتطلب تسجيل المقاطع الصوتية إذن الوصول للميكروفون.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            scope.launch {
                isSendingMedia = true
                val base64 = withContext(Dispatchers.IO) {
                    ChatMediaHelper.compressImageToBase64(context, uri)
                }
                if (base64 != null) {
                    onSendMediaMessage(
                        "📷 صورة",
                        "image",
                        base64,
                        "image/jpeg",
                        uri.toString(),
                        0
                    ) {}
                } else {
                    Toast.makeText(context, "تعذر معالجة الصورة الملتقطة.", Toast.LENGTH_SHORT).show()
                }
                isSendingMedia = false
            }
        }
    }

    val galleryMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isSendingMedia = true
                val isVideo = withContext(Dispatchers.IO) { ChatMediaHelper.isVideoUri(context, uri) }
                if (isVideo) {
                    val payload = withContext(Dispatchers.IO) {
                        ChatMediaHelper.prepareVideoPayload(context, uri)
                    }
                    val durationLabel = if (payload.durationSec > 0) {
                        " (${ChatMediaHelper.formatDurationSec(payload.durationSec)})"
                    } else ""
                    onSendMediaMessage(
                        "🎥 مقطع فيديو$durationLabel",
                        "video",
                        payload.mediaData,
                        payload.mediaMime,
                        payload.localUri.toString(),
                        payload.durationSec
                    ) {}
                } else {
                    val base64 = withContext(Dispatchers.IO) {
                        ChatMediaHelper.compressImageToBase64(context, uri)
                    }
                    if (base64 != null) {
                        onSendMediaMessage(
                            "📷 صورة",
                            "image",
                            base64,
                            "image/jpeg",
                            uri.toString(),
                            0
                        ) {}
                    } else {
                        Toast.makeText(context, "حجم الصورة كبير أو غير مدعوم.", Toast.LENGTH_SHORT).show()
                    }
                }
                isSendingMedia = false
            }
        }
    }

    val otherName = (if (conversation.buyerId == currentUserId) conversation.sellerName else conversation.buyerName)
        .ifBlank { "محادثة حراج الأحساء" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(otherName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(
                    text = conversation.listingTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == currentUserId
                val isPlayingAudio = playingMessageId == msg.id
                ChatMessageBubble(
                    message = msg,
                    isMine = isMine,
                    isPlayingAudio = isPlayingAudio,
                    onToggleAudio = {
                        voicePlayer.togglePlay(context, msg) { err ->
                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onOpenImage = { bmp, uri ->
                        previewBitmap = bmp
                        previewUri = uri
                    },
                    onOpenVideo = {
                        scope.launch {
                            val playableUri = withContext(Dispatchers.IO) {
                                if (msg.mediaMime.startsWith("video/", ignoreCase = true) && msg.mediaData.isNotBlank()) {
                                    ChatMediaHelper.materializeMediaFile(context, msg, "mp4")?.let { Uri.fromFile(it) }
                                } else {
                                    msg.localMediaUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                                }
                            }
                            if (playableUri != null) {
                                previewVideoUri = playableUri
                            } else {
                                Toast.makeText(
                                    context,
                                    "معاينة الفيديو متاحة على جهاز المرسل أو عند إرسال مقطع قصير.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                )
            }
        }

        if (isRecording) {
            Surface(
                color = Color(0xFFFFEBEE),
                border = BorderStroke(1.dp, Color(0xFFEF5350)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFD32F2F))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "جاري التسجيل الصوتي... ${ChatMediaHelper.formatDurationSec(recordingSeconds)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color(0xFFB71C1C),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "ارفع إصبعك للإرسال",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFC62828)
                    )
                }
            }
        }

        if (isSendingMedia) {
            Surface(
                color = HarajBlueSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = HarajBlue)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "جاري تجهيز وإرسال الوسائط...",
                        style = MaterialTheme.typography.labelMedium,
                        color = HarajBlue
                    )
                }
            }
        }

        Surface(
            color = colorScheme.surface,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { showMediaChooser = true },
                    enabled = !isSendingMedia && !isRecording,
                    modifier = Modifier.testTag("chat_attach_media_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AttachFile,
                        contentDescription = "إرفاق صورة أو فيديو",
                        tint = HarajBlue
                    )
                }

                IconButton(
                    onClick = {
                        val uri = ChatMediaHelper.createTempImageUri(context)
                        pendingCameraUri = uri
                        cameraLauncher.launch(uri)
                    },
                    enabled = !isSendingMedia && !isRecording,
                    modifier = Modifier.testTag("chat_camera_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = "التقاط صورة بالكاميرا",
                        tint = HarajBlue
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("اكتب رسالتك أو اضغط مطولاً على المايك...") },
                    singleLine = false,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HarajBlue,
                        unfocusedBorderColor = colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )

                Spacer(Modifier.width(8.dp))

                if (inputText.isNotBlank()) {
                    IconButton(
                        onClick = {
                            val txt = inputText.trim()
                            if (txt.isNotEmpty()) {
                                onSendMessage(txt) { inputText = "" }
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(HarajBlue)
                            .testTag("chat_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال", tint = Color.White)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (isRecording) Color(0xFFD32F2F) else HarajBlue)
                            .pointerInput(isSendingMedia) {
                                detectTapGestures(
                                    onPress = {
                                        if (isSendingMedia) return@detectTapGestures
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (!granted) {
                                            recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            return@detectTapGestures
                                        }
                                        if (voiceRecorder.startRecording(context)) {
                                            isRecording = true
                                            val released = tryAwaitRelease()
                                            isRecording = false
                                            if (released) {
                                                val note = voiceRecorder.stopRecording()
                                                if (note != null) {
                                                    onSendMediaMessage(
                                                        "🎤 رسالة صوتية (${note.durationSec} ث)",
                                                        "audio",
                                                        note.base64Data,
                                                        "audio/mp4",
                                                        note.localUri.toString(),
                                                        note.durationSec
                                                    ) {}
                                                } else {
                                                    Toast.makeText(
                                                        context,
                                                        "اضغط مطولاً على الميكروفون للتسجيل الصوتي",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            } else {
                                                voiceRecorder.cancelRecording()
                                            }
                                        } else {
                                            Toast.makeText(context, "تعذر بدء التسجيل الصوتي.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            }
                            .testTag("chat_mic_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "تسجيل رسالة صوتية بالضغط المطول",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }

    if (showMediaChooser) {
        AlertDialog(
            onDismissRequest = { showMediaChooser = false },
            title = { Text("إرسال وسائط في المحادثة", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            showMediaChooser = false
                            val uri = ChatMediaHelper.createTempImageUri(context)
                            pendingCameraUri = uri
                            cameraLauncher.launch(uri)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = HarajBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("chat_chooser_camera")
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("التقاط صورة فورية بالكاميرا")
                    }

                    OutlinedButton(
                        onClick = {
                            showMediaChooser = false
                            galleryMediaLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("chat_chooser_gallery")
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = HarajBlue)
                        Spacer(Modifier.width(8.dp))
                        Text("اختيار صورة أو فيديو من الاستوديو", color = HarajBlue)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMediaChooser = false }) {
                    Text("إغلاق")
                }
            }
        )
    }

    if (previewBitmap != null || previewUri != null) {
        Dialog(onDismissRequest = { previewBitmap = null; previewUri = null }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Black,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    val bmp = previewBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "معاينة الصورة",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 240.dp, max = 520.dp)
                        )
                    } else if (previewUri != null) {
                        AsyncImage(
                            model = previewUri,
                            contentDescription = "معاينة الصورة",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 240.dp, max = 520.dp)
                        )
                    }
                    IconButton(
                        onClick = { previewBitmap = null; previewUri = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = Color.White)
                    }
                }
            }
        }
    }

    if (previewVideoUri != null) {
        val targetVideo = previewVideoUri!!
        Dialog(onDismissRequest = { previewVideoUri = null }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Black,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("تشغيل مقطع الفيديو", color = Color.White, style = MaterialTheme.typography.titleSmall)
                        IconButton(onClick = { previewVideoUri = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = Color.White)
                        }
                    }
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                val controller = MediaController(ctx)
                                controller.setAnchorView(this)
                                setMediaController(controller)
                                setVideoURI(targetVideo)
                                setOnPreparedListener { mp ->
                                    mp.isLooping = false
                                    start()
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    isMine: Boolean,
    isPlayingAudio: Boolean,
    onToggleAudio: () -> Unit,
    onOpenImage: (Bitmap?, Uri?) -> Unit,
    onOpenVideo: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val bubbleBg = if (isMine) HarajBlue else colorScheme.surface
    val contentColor = if (isMine) Color.White else colorScheme.onSurface
    val timeColor = if (isMine) Color.White.copy(alpha = 0.78f) else colorScheme.onSurfaceVariant

    val decodedBitmap = remember(message.id, message.mediaData, message.messageType, message.mediaMime) {
        val canDecodeBitmap = message.mediaData.isNotBlank() &&
            (message.messageType == "image" || (message.messageType == "video" && message.mediaMime.startsWith("image/")))
        if (canDecodeBitmap) ChatMediaHelper.decodeBase64Bitmap(message.mediaData) else null
    }
    val localUri = remember(message.localMediaUri) {
        message.localMediaUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isMine) Alignment.CenterStart else Alignment.CenterEnd
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomEnd = if (isMine) 14.dp else 4.dp,
                bottomStart = if (isMine) 4.dp else 14.dp
            ),
            color = bubbleBg,
            border = if (isMine) null else BorderStroke(0.7.dp, colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                when (message.messageType) {
                    "image" -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 140.dp, max = 220.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.08f))
                                .clickable { onOpenImage(decodedBitmap, localUri) }
                                .testTag("chat_image_bubble_${message.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (decodedBitmap != null) {
                                Image(
                                    bitmap = decodedBitmap.asImageBitmap(),
                                    contentDescription = "صورة مرسلة",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(190.dp)
                                )
                            } else if (localUri != null) {
                                AsyncImage(
                                    model = localUri,
                                    contentDescription = "صورة مرسلة",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(190.dp)
                                )
                            } else {
                                Text("📷 صورة", color = contentColor, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }

                    "audio" -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isMine) Color.White.copy(alpha = 0.18f) else HarajPriceGreenSoft,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onToggleAudio)
                                .testTag("chat_audio_bubble_${message.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = onToggleAudio,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(if (isMine) Color.White else HarajPriceGreen)
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingAudio) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (isPlayingAudio) "إيقاف" else "تشغيل المقطع الصوتي",
                                        tint = if (isMine) HarajBlue else Color.White
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.GraphicEq,
                                            contentDescription = null,
                                            tint = if (isMine) Color.White else HarajPriceGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (isPlayingAudio) "جاري التشغيل..." else "مقطع صوتي",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = contentColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = ChatMediaHelper.formatDurationSec(message.audioDurationSec),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = timeColor
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }

                    "video" -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF1A222C))
                                .clickable(onClick = onOpenVideo)
                                .testTag("chat_video_bubble_${message.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (decodedBitmap != null) {
                                Image(
                                    bitmap = decodedBitmap.asImageBitmap(),
                                    contentDescription = "معاينة الفيديو",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Videocam,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayCircle,
                                    contentDescription = "تشغيل الفيديو",
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                            if (message.audioDurationSec > 0) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = ChatMediaHelper.formatDurationSec(message.audioDurationSec),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }

                    else -> {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = contentColor
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                Text(
                    text = HarajConstants.formatRelativeTimeArabic(message.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = timeColor
                )
            }
        }
    }
}
