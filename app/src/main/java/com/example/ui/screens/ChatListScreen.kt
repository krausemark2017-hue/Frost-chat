package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatEntity
import com.example.data.MessageEntity
import com.example.ui.ChatViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    viewModel: ChatViewModel,
    onChatSelect: (String) -> Unit,
    onSettingsClick: () -> Unit
) {
    val chats by viewModel.chats.collectAsState()
    val allUsers by viewModel.allRegisteredUsers.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }

    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var newGroupName by remember { mutableStateOf("") }

    // Resolve filtered contacts base on searchQuery
    val filteredUsers = remember(searchQuery, allUsers) {
        if (searchQuery.isBlank()) emptyList()
        else {
            allUsers.filter {
                it.username.contains(searchQuery, ignoreCase = true) &&
                        it.email != currentUser?.email
            }
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        if (isSearching) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search users (e.g. Jack, Elsa, Olaf)...", color = Color.LightGray) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 12.dp)
                                    .testTag("chat_search_bar"),
                                singleLine = true,
                                shape = RoundedCornerShape(20.dp),
                                colors = TextFieldDefaults.colors(
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    disabledIndicatorColor = Color.Transparent
                                )
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Frost Chat",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.sp
                                    )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "❄️",
                                    fontSize = 20.sp
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            isSearching = !isSearching
                            if (!isSearching) searchQuery = ""
                        }) {
                            Icon(
                                imageVector = if (isSearching) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "Search Users"
                            )
                        }
                        IconButton(onClick = onSettingsClick) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
                Divider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateGroupDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("create_group_button")
            ) {
                Icon(Icons.Default.GroupAdd, contentDescription = "New Group")
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isSearching && searchQuery.isNotBlank()) {
                // Search Contacts View
                if (filteredUsers.isEmpty()) {
                    // Try suggesting creating a new custom contact
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "No exact contact matched \"$searchQuery\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                viewModel.createChatWithSearchedUser(
                                    partnerEmail = "${searchQuery.lowercase().replace(" ", "")}@frost.chat",
                                    partnerName = searchQuery
                                )
                                isSearching = false
                                searchQuery = ""
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.AddComment, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Invite \"$searchQuery\" to Frost Chat ❄️")
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        item {
                            Text(
                                text = "Registered Contacts",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(filteredUsers) { user ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.createChatWithSearchedUser(user.email, user.username)
                                        isSearching = false
                                        searchQuery = ""
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = user.username.take(1).uppercase(),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(
                                        text = user.username,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = user.bio,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                    )
                                }
                            }
                            Divider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f))
                        }
                    }
                }
            } else {
                // Chats History View
                if (chats.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "☃️",
                            fontSize = 64.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No Chats Yet",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Search users above, create a group chat, or start a freezing conversation with our cool bots!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(chats) { chat ->
                            ChatListItem(
                                chat = chat,
                                viewModel = viewModel,
                                onClick = { onChatSelect(chat.chatId) }
                            )
                        }
                    }
                }
            }
        }
    }

    // New Group Dialog
    if (showCreateGroupDialog) {
        AlertDialog(
            onDismissRequest = { showCreateGroupDialog = false },
            title = { Text("Assemble Arctic Explorers 🧭") },
            text = {
                Column {
                    Text(
                        "Create a brand new group session where Elsa, Jack, and olaf can exchange snowy updates with you.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    OutlinedTextField(
                        value = newGroupName,
                        onValueChange = { newGroupName = it },
                        label = { Text("Group Name") },
                        singleLine = true,
                        placeholder = { Text("e.g. Olaf Cookie Club 🍪") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("group_name_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newGroupName.isNotBlank()) {
                            viewModel.createGroupChat(newGroupName)
                            newGroupName = ""
                            showCreateGroupDialog = false
                        }
                    }
                ) {
                    Text("Freeze Chat Room ❄️")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateGroupDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun ChatListItem(
    chat: ChatEntity,
    viewModel: ChatViewModel,
    onClick: () -> Unit
) {
    // Collect reactive stream of all messages in this chat to extract the last message details
    val messagesFlow = remember(chat.chatId) { viewModel.getMessagesForChat(chat.chatId) }
    val messagesList by messagesFlow.collectAsState(initial = emptyList())
    val lastMessage = messagesList.lastOrNull()
    val activeUser by viewModel.currentUser.collectAsState()

    val avatarColor = remember(chat.avatarColorHex) {
        try {
            Color(android.graphics.Color.parseColor(chat.avatarColorHex))
        } catch (_: Exception) {
            Color(0xFF74b9ff)
        }
    }

    val isSelfLastSender = lastMessage?.senderEmail == activeUser?.email

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Icon / Profile Badge
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(avatarColor.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            if (chat.isGroup) {
                Text(
                    text = "🧭",
                    fontSize = 24.sp
                )
            } else {
                Text(
                    text = when {
                        chat.chatName.contains("Elsa") -> "👑"
                        chat.chatName.contains("Jack") -> "❄️"
                        chat.chatName.contains("Olaf") -> "☃️"
                        else -> chat.chatName.take(1).uppercase()
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = avatarColor
                    )
                )
            }
            
            // Online indicator dot
            val isOnline = when {
                chat.chatName.contains("Elsa") || chat.chatName.contains("Jack") || chat.chatName.contains("Olaf") -> true
                else -> false
            }
            if (isOnline) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2ecc71))
                        .align(Alignment.BottomEnd)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Name & Message Summary
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = chat.chatName,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            
            Spacer(modifier = Modifier.height(3.dp))

            if (chat.typingUserId != null) {
                // Pulse styling
                Text(
                    text = when {
                        chat.typingUserId.contains("elsa") -> "Elsa is freezing typing..."
                        chat.typingUserId.contains("jack") -> "Jack is carving message..."
                        chat.typingUserId.contains("olaf") -> "Olaf is writing flakes..."
                        else -> "typing..."
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = when {
                        lastMessage == null -> "No messages yet"
                        lastMessage.type == "IMAGE" -> "📷 Sent you a photo"
                        lastMessage.type == "VOICE" -> "🎤 Sent a voice note (${lastMessage.fileSize})"
                        lastMessage.type == "FILE" -> "📁 Sent you an attachment: ${lastMessage.fileName}"
                        lastMessage.type == "VIDEO" -> "🎥 Sent you a dynamic video"
                        lastMessage.type == "STICKER" -> "🌟 Sent a polar sticker"
                        else -> lastMessage.content
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Time + Checkmarks
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.Center
        ) {
            // Text Time
            val timeString = lastMessage?.let {
                val calendar = java.util.Calendar.getInstance()
                calendar.timeInMillis = it.timestamp
                val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
                val min = calendar.get(java.util.Calendar.MINUTE)
                String.format("%02d:%02d", hour, min)
            } ?: ""
            Text(
                text = timeString,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Checkmarks
            if (isSelfLastSender && lastMessage != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (lastMessage.isRead) {
                        Text(
                            text = "✓✓",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                    } else {
                        Text(
                            text = "✓",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                    }
                }
            } else if (lastMessage != null && !lastMessage.isRead && !isSelfLastSender) {
                // Blue dot for unread inbox messages
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
    Divider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f))
}
