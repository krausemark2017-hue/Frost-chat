package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val email: String,
    val username: String,
    val bio: String = "Frosty vibes only ❄️",
    val avatarUri: String = "",
    val isOnline: Boolean = false,
    val lastSeen: Long = System.currentTimeMillis(),
    val passwordHash: String = ""
)

@Entity(tableName = "chats")
data class ChatEntity(
    @PrimaryKey val chatId: String,
    val chatName: String,
    val isGroup: Boolean = false,
    val avatarColorHex: String = "#74b9ff", // Default cool blue
    val typingUserId: String? = null,
    val isMuted: Boolean = false
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val messageId: String,
    val chatId: String,
    val senderEmail: String,
    val senderName: String,
    val content: String,
    val type: String = "TEXT", // TEXT, IMAGE, FILE, VOICE, STICKER
    val fileUri: String? = null,
    val fileName: String? = null,
    val fileSize: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val isSent: Boolean = true,
    val durationSec: Int = 0
)
