package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.*
import com.example.R
import com.example.data.ChatEntity
import com.example.data.MessageEntity
import com.example.ui.ChatViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomScreen(
    viewModel: ChatViewModel,
    chatId: String,
    onBack: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val currentChatList by viewModel.chats.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    val isRecordingVoice by viewModel.isRecordingVoice.collectAsState()
    val recordingDuration by viewModel.recordingDuration.collectAsState()
    val recordingWaveform by viewModel.recordingWaveform.collectAsState()

    val activeChat = remember(chatId, currentChatList) {
        currentChatList.find { it.chatId == chatId }
    }

    var textInput by remember { mutableStateOf("") }
    var showAttachmentMenu by remember { mutableStateOf(false) }
    var showEmojiPane by remember { mutableStateOf(false) }

    // Scroll to bottom when new messages arrive
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // Set active chat session state on creation, unset on dispose
    DisposableEffect(chatId) {
        viewModel.selectChat(chatId)
        onDispose {
            viewModel.selectChat(null)
        }
    }

    Scaffold(
        topBar = {
            activeChat?.let { chat ->
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go Back")
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Avatar
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Color(
                                            android.graphics.Color.parseColor(chat.avatarColorHex)
                                        ).copy(alpha = 0.2f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when {
                                        chat.chatName.contains("Elsa") -> "👑"
                                        chat.chatName.contains("Jack") -> "❄️"
                                        chat.chatName.contains("Olaf") -> "☃️"
                                        else -> chat.chatName.take(1).uppercase()
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = Color(android.graphics.Color.parseColor(chat.avatarColorHex))
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            // Name & Presence Status
                            Column {
                                Text(
                                    text = chat.chatName,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (chat.typingUserId != null) {
                                    Text(
                                        text = "typing...",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF2ecc71))
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "online status",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
                                        )
                                    }
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            viewModel.sendMessage(
                                "Hey Elsa, Jack! Share some frost crystals ❄️",
                                type = "TEXT"
                            )
                        }) {
                            Icon(Icons.Default.AcUnit, contentDescription = "Frost Burst", tint = MaterialTheme.colorScheme.primary)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Messages Column Canvas
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 12.dp)
            ) {
                itemsIndexed(messages) { index, msg ->
                    val isOwnMessage = msg.senderEmail == currentUser?.email
                    MessageSpeechBubble(
                        message = msg,
                        isOwnMessage = isOwnMessage,
                        showSenderName = activeChat?.isGroup == true && !isOwnMessage
                    )
                }
            }

            // Attachment selection menu overlay (animated expandable container)
            AnimatedVisibility(
                visible = showAttachmentMenu,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AttachmentOption(
                        icon = Icons.Default.PhotoCamera,
                        label = "Photo",
                        color = Color(0xFF2ecc71),
                        onClick = {
                            viewModel.sendMessage(
                                content = "Photo attachment",
                                type = "IMAGE",
                                fileUri = "android.resource://com.example/drawable/ic_launcher_background",
                                fileName = "snap_${System.currentTimeMillis()}.jpg"
                            )
                            showAttachmentMenu = false
                        }
                    )
                    AttachmentOption(
                        icon = Icons.Default.PlayCircle,
                        label = "Video",
                        color = Color(0xFFe74c3c),
                        onClick = {
                            viewModel.sendMessage(
                                content = "Video attachment",
                                type = "VIDEO",
                                fileUri = "simulated_video",
                                fileName = "glacier_run.mp4"
                            )
                            showAttachmentMenu = false
                        }
                    )
                    AttachmentOption(
                        icon = Icons.Default.InsertDriveFile,
                        label = "File",
                        color = Color(0xFF9b59b6),
                        onClick = {
                            viewModel.sendMessage(
                                content = "Document file",
                                type = "FILE",
                                fileUri = "simulated_doc",
                                fileName = "arctic_cooperation_treaties.pdf",
                                fileSize = "1.8 MB"
                            )
                            showAttachmentMenu = false
                        }
                    )
                    AttachmentOption(
                        icon = Icons.Default.Audiotrack,
                        label = "Song",
                        color = Color(0xFFf1c40f),
                        onClick = {
                            viewModel.sendMessage(
                                content = "Simulated Audio Track",
                                type = "FILE",
                                fileUri = "simulated_song",
                                fileName = "royal_winter_theme.mp3",
                                fileSize = "5.3 MB"
                            )
                            showAttachmentMenu = false
                        }
                    )
                }
            }

            // Emoji & Custom Frosty Sticker selection tray
            AnimatedVisibility(
                visible = showEmojiPane,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    TabRow(selectedTabIndex = 0) {
                        Tab(selected = true, onClick = {}, text = { Text("❄️ stickers") })
                    }
                    // Sticky items grid
                    val stickers = listOf(
                        "❄️", "☃️", "🥶", "🐧", "⛷️", "🏠", "🌲", "🍪", "💎", "🎠", "🪄", "🔮", "✨", "🍿"
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    ) {
                        item {
                            Text(
                                "Premium Frost Stickers",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                stickers.forEach { sticker ->
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                viewModel.sendMessage(
                                                    content = sticker,
                                                    type = "STICKER"
                                                )
                                                showEmojiPane = false
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(sticker, fontSize = 28.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Input Panel (contains normal keyboard inputs or real-time voice recording visuals)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isRecordingVoice) {
                    // Audio waveform recording active bar
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                RoundedCornerShape(26.dp)
                            )
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Mic,
                            contentDescription = "Active mic",
                            tint = Color.Red,
                            modifier = Modifier
                                .size(24.dp)
                                .animateMicHeartbeat()
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = String.format("0:%02d", recordingDuration),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        // Waveform visualization generator
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.fillMaxHeight(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                recordingWaveform.takeLast(25).forEach { amplitude ->
                                    val barHeight = (30 * amplitude).coerceIn(4f, 30f).dp
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height(barHeight)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }
                        TextButton(
                            onClick = { viewModel.stopSimulatedVoiceRecording(send = false) }
                        ) {
                            Text("Cancel", color = Color.Red)
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    FloatingActionButton(
                        onClick = { viewModel.stopSimulatedVoiceRecording(send = true) },
                        shape = CircleShape,
                        containerColor = Color.Red,
                        contentColor = Color.White,
                        modifier = Modifier.size(50.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Send recording")
                    }
                } else {
                    // Normal Input Row
                    IconButton(onClick = {
                        showAttachmentMenu = !showAttachmentMenu
                        showEmojiPane = false
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "Attachments Menu", tint = MaterialTheme.colorScheme.primary)
                    }

                    IconButton(onClick = {
                        showEmojiPane = !showEmojiPane
                        showAttachmentMenu = false
                    }) {
                        Icon(Icons.Default.SentimentSatisfiedAlt, contentDescription = "Stickers Tray", tint = MaterialTheme.colorScheme.primary)
                    }

                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        placeholder = { Text("Write message...", color = Color.LightGray) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(max = 120.dp)
                            .testTag("chat_input_field"),
                        maxLines = 4,
                        shape = RoundedCornerShape(24.dp),
                        colors = TextFieldDefaults.colors(
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background
                        )
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    if (textInput.isBlank()) {
                        // Hold down to record or simply single click to simulate voice clip starts
                        IconButton(
                            onClick = { viewModel.startSimulatedVoiceRecording() },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "Simulate voice notes", tint = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        FloatingActionButton(
                            onClick = {
                                if (textInput.isNotBlank()) {
                                    viewModel.sendMessage(textInput)
                                    textInput = ""
                                    showEmojiPane = false
                                    showAttachmentMenu = false
                                }
                            },
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("send_msg_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AttachmentOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(color),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MessageSpeechBubble(
    message: MessageEntity,
    isOwnMessage: Boolean,
    showSenderName: Boolean
) {
    val coroutineScope = rememberCoroutineScope()

    // Simulate media states
    var voicePlaying by remember { mutableStateOf(false) }
    var voicePlaybackProgress by remember { mutableStateOf(0f) }

    LaunchedEffect(voicePlaying) {
        if (voicePlaying) {
            while (voicePlaybackProgress < 1.0f) {
                delay(100)
                voicePlaybackProgress += 0.05f
            }
            voicePlaying = false
            voicePlaybackProgress = 0f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        contentAlignment = if (isOwnMessage) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Column(
            horizontalAlignment = if (isOwnMessage) Alignment.End else Alignment.Start
        ) {
            if (showSenderName) {
                Text(
                    text = message.senderName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
                )
            }

            if (message.type == "STICKER") {
                // Sticker without speech bubble canvas background
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(message.content, fontSize = 64.sp)
                        Text(
                            text = getFormattedTime(message.timestamp),
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            } else {
                Card(
                    modifier = Modifier
                        .widthIn(max = 280.dp),
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isOwnMessage) 16.dp else 2.dp,
                        bottomEnd = if (isOwnMessage) 2.dp else 16.dp
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isOwnMessage) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        // Render based on rich media type
                        when (message.type) {
                            "IMAGE" -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.LightGray)
                                ) {
                                    // Use AsyncImage loaded from direct generated resources or fallback
                                    AsyncImage(
                                        model = R.drawable.img_welcome_hero_1781886769211,
                                        contentDescription = "Shared custom media image",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .background(Color.Black.copy(alpha = 0.6f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = message.fileName ?: "magic.jpg",
                                            color = Color.White,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = message.content,
                                    color = if (isOwnMessage) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            "VIDEO" -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.Black)
                                ) {
                                    AsyncImage(
                                        model = R.drawable.img_welcome_hero_1781886769211,
                                        contentDescription = "Shared custom media video",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop,
                                        alpha = 0.70f
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.5f))
                                            .align(Alignment.Center)
                                            .clickable { /* play video simulation */ },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = "Play Video",
                                            tint = Color.White,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .background(Color.Black.copy(alpha = 0.6f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = (message.fileName ?: "video.mp4") + " • " + (message.fileSize ?: "4.2 MB"),
                                            color = Color.White,
                                            fontSize = 9.sp
                                        )
                                    }
                                }
                            }
                            "FILE" -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isOwnMessage) Color.White.copy(alpha = 0.15f)
                                            else MaterialTheme.colorScheme.background
                                        )
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.InsertDriveFile,
                                        contentDescription = "Document icon",
                                        tint = if (isOwnMessage) Color.White else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = message.fileName ?: "document.pdf",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isOwnMessage) Color.White else MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = message.fileSize ?: "Unknown size",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isOwnMessage) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                        )
                                    }
                                }
                            }
                            "VOICE" -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { voicePlaying = !voicePlaying },
                                        colors = IconButtonDefaults.iconButtonColors(
                                            containerColor = if (isOwnMessage) Color.White else MaterialTheme.colorScheme.primary,
                                            contentColor = if (isOwnMessage) MaterialTheme.colorScheme.primary else Color.White
                                        ),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (voicePlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = "Play voice clip"
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    // Simulated custom mini interactive waveform bars
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(28.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val barsCount = 18
                                            val space = size.width / barsCount
                                            for (i in 0 until barsCount) {
                                                // Seed responsive waveform bar height
                                                val waveHeight = (size.height * (0.3f + Math.sin(i.toDouble() * 0.8).toFloat() * 0.5f)).coerceIn(4f, size.height)
                                                val xPos = i * space + space / 2
                                                
                                                val progressLimit = (barsCount * voicePlaybackProgress).toInt()
                                                val barColor = if (isOwnMessage) {
                                                    if (i < progressLimit) Color.White else Color.White.copy(alpha = 0.40f)
                                                } else {
                                                    if (i < progressLimit) FrostPrimaryLight else Color.LightGray
                                                }
                                                
                                                drawLine(
                                                    color = barColor,
                                                    start = Offset(xPos, size.height / 2 - waveHeight / 2),
                                                    end = Offset(xPos, size.height / 2 + waveHeight / 2),
                                                    strokeWidth = 3.dp.toPx()
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (voicePlaying) {
                                            String.format("0:%02d", (message.durationSec * (1f - voicePlaybackProgress)).toInt())
                                        } else {
                                            String.format("0:%02d", message.durationSec)
                                        },
                                        fontSize = 10.sp,
                                        color = if (isOwnMessage) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            else -> {
                                Text(
                                    text = message.content,
                                    color = if (isOwnMessage) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Bottom row for delivery status / time checks
                        Row(
                            modifier = Modifier.align(Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = getFormattedTime(message.timestamp),
                                fontSize = 9.sp,
                                color = if (isOwnMessage) Color.White.copy(alpha = 0.70f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f)
                            )
                            if (isOwnMessage) {
                                Spacer(modifier = Modifier.width(4.dp))
                                if (message.isRead) {
                                    Text(
                                        text = "✓✓",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                } else {
                                    Text(
                                        text = "✓",
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun getFormattedTime(timestamp: Long): String {
    val calendar = java.util.Calendar.getInstance()
    calendar.timeInMillis = timestamp
    val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
    val min = calendar.get(java.util.Calendar.MINUTE)
    return String.format("%02d:%02d", hour, min)
}

@Composable
fun Modifier.animateMicHeartbeat(): Modifier {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_anim"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
