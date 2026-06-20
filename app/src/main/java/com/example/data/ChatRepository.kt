package com.example.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.util.UUID

class ChatRepository(private val chatDao: ChatDao) {

    val allChats: Flow<List<ChatEntity>> = chatDao.getAllChats()
    val allUsers: Flow<List<UserEntity>> = chatDao.getAllUsers()

    fun getMessagesForChat(chatId: String): Flow<List<MessageEntity>> {
        return chatDao.getMessagesForChat(chatId)
    }

    suspend fun getChatById(chatId: String): ChatEntity? {
        return chatDao.getChatById(chatId)
    }

    suspend fun registerUser(user: UserEntity): Boolean {
        val existing = chatDao.getUserByEmail(user.email)
        if (existing != null) return false
        chatDao.insertUser(user)
        return true
    }

    suspend fun loginUser(email: String, passwordHash: String): UserEntity? {
        val user = chatDao.getUserByEmail(email)
        if (user != null && user.passwordHash == passwordHash) {
            chatDao.updateUserOnlineStatus(email, true, System.currentTimeMillis())
            return user
        }
        return null
    }

    suspend fun updateUserProfile(user: UserEntity) {
        chatDao.insertUser(user)
    }

    suspend fun insertMessage(message: MessageEntity) {
        chatDao.insertMessage(message)
    }

    suspend fun markMessagesAsRead(chatId: String, currentUserEmail: String) {
        chatDao.markMessagesAsRead(chatId, currentUserEmail)
    }

    suspend fun createNewChat(chat: ChatEntity) {
        chatDao.insertChat(chat)
    }

    // Interactive reply simulation matching Frost Messenger requirements
    fun queueSimulatedReply(
        chatId: String,
        userMsgContent: String,
        currentUserEmail: String,
        scope: CoroutineScope
    ) {
        scope.launch(Dispatchers.IO) {
            val chat = chatDao.getChatById(chatId) ?: return@launch
            delay(1000) // Small pause before typing starts

            val replySenderEmail: String
            val replySenderName: String
            val replies = mutableListOf<String>()

            if (chat.isGroup) {
                // Pick a random sender from our cute frost characters
                val speakers = listOf(
                    Pair("elsa@frost.chat", "Elsa 👑"),
                    Pair("jack@frost.chat", "Jack Frost ❄️"),
                    Pair("olaf@frost.chat", "Olaf ☃️")
                )
                val speaker = speakers.random()
                replySenderEmail = speaker.first
                replySenderName = speaker.second

                replies.addAll(getCharacterReplies(speaker.second, userMsgContent))
            } else {
                // Private chat - reply from the partner
                if (chat.chatName.contains("Elsa")) {
                    replySenderEmail = "elsa@frost.chat"
                    replySenderName = "Elsa 👑"
                } else if (chat.chatName.contains("Jack")) {
                    replySenderEmail = "jack@frost.chat"
                    replySenderName = "Jack Frost ❄️"
                } else if (chat.chatName.contains("Olaf")) {
                    replySenderEmail = "olaf@frost.chat"
                    replySenderName = "Olaf ☃️"
                } else {
                    // Custom search-generated partner
                    replySenderEmail = "companion@frost.chat"
                    replySenderName = chat.chatName
                }
                replies.addAll(getCharacterReplies(replySenderName, userMsgContent))
            }

            // Set typing indicator
            chatDao.updateChatTypingStatus(chatId, replySenderEmail)
            
            // Simulating realistic typing reading time
            val typingDuration = (replies.firstOrNull()?.length ?: 10) * 80L + 500L
            delay(typingDuration.coerceIn(1500L, 4000L))

            // Choose message type response
            var replyType = "TEXT"
            var mediaUri: String? = null
            var fileName: String? = null
            var fileSize: String? = null
            var duration = 0

            val text = replies.random()
            
            // Occasionally send simulation media if requested
            if (userMsgContent.contains("фото", ignoreCase = true) || userMsgContent.contains("photo", ignoreCase = true) || userMsgContent.contains("картинка", ignoreCase = true)) {
                replyType = "IMAGE"
                mediaUri = "android.resource://com.example/drawable/ic_launcher_background" // fallback/dynamic
                fileName = "frosty_magic.jpg"
                fileSize = "2.4 MB"
            } else if (userMsgContent.contains("видео", ignoreCase = true) || userMsgContent.contains("video", ignoreCase = true)) {
                replyType = "VIDEO"
                mediaUri = "simulated_video_uri"
                fileName = "winter_wonderland.mp4"
                fileSize = "14.2 MB"
            } else if (userMsgContent.contains("файл", ignoreCase = true) || userMsgContent.contains("file", ignoreCase = true)) {
                replyType = "FILE"
                mediaUri = "simulated_file_uri"
                fileName = "arctic_manifesto.pdf"
                fileSize = "450 KB"
            } else if (userMsgContent.contains("голос", ignoreCase = true) || userMsgContent.contains("voice", ignoreCase = true)) {
                replyType = "VOICE"
                duration = (3..18).random()
                fileName = "voice_recording.bin"
            }

            val replyMsg = MessageEntity(
                messageId = UUID.randomUUID().toString(),
                chatId = chatId,
                senderEmail = replySenderEmail,
                senderName = replySenderName,
                content = if (replyType == "TEXT") text else "Sent you an attachment: $fileName",
                type = replyType,
                fileUri = mediaUri,
                fileName = fileName,
                fileSize = fileSize,
                timestamp = System.currentTimeMillis(),
                isRead = false,
                isSent = true,
                durationSec = duration
            )

            chatDao.insertMessage(replyMsg)
            chatDao.updateChatTypingStatus(chatId, null)

            // Auto read after a delay to simulate them looking at our messages
            delay(1500)
            chatDao.markMessagesAsRead(chatId, companionEmailOnly(chatId, currentUserEmail))
        }
    }

    private fun companionEmailOnly(chatId: String, myEmail: String): String {
        return when {
            chatId.contains("elsa") -> "elsa@frost.chat"
            chatId.contains("jack") -> "jack@frost.chat"
            chatId.contains("olaf") -> "olaf@frost.chat"
            else -> myEmail
        }
    }

    private fun getCharacterReplies(name: String, msg: String): List<String> {
        val lower = msg.lowercase()
        return when {
            name.contains("Elsa") -> {
                when {
                    lower.contains("привет") || lower.contains("hi") || lower.contains("hello") -> listOf(
                        "Greetings! Welcome to our frozen kingdom. How are you holding up in the cold? ❄️",
                        "Hello there! May your day be as sparkling as fresh glaciers! 🌟"
                    )
                    lower.contains("дела") || lower.contains("how are you") -> listOf(
                        "My ice magic is perfectly in sync! Arendelle is safe, and the winter weather is lovely today.",
                        "Splendid! Designing some beautiful crystal sculptures in the ice palace."
                    )
                    lower.contains("холодно") || lower.contains("cold") -> listOf(
                        "Remember: The cold never bothered me anyway! 😉",
                        "Wrap yourself in a warm blanket, or ask Olaf for a nice warm hug!"
                    )
                    lower.contains("стикер") || lower.contains("emoji") || lower.contains("sticker") -> listOf(
                        "❄️💎 Frost magic stickers are legendary!",
                        "Let me share a beautiful custom crystal sticker!"
                    )
                    else -> listOf(
                        "Intriguing! The frost crystals whisper that beauty lies in the details. ❄️",
                        "Tell me more! Magic is all around if you know where to look.",
                        "Indeed. Let's create an unforgettable snow season!"
                    )
                }
            }
            name.contains("Jack") -> {
                when {
                    lower.contains("привет") || lower.contains("hi") || lower.contains("hello") -> listOf(
                        "Yo! Jack Frost here. Is it snowing outside? Let's have a snowball fight! ⛄",
                        "Hey buddy! Frosty windows are my canvas."
                    )
                    lower.contains("дела") || lower.contains("how are you") -> listOf(
                        "Unstoppable! Just finished painting the town in white flakes.",
                        "Chilling out, literally! Best time of the year."
                    )
                    lower.contains("скучно") || lower.contains("bored") -> listOf(
                        "Let's slide down a frozen creek or create some cool wind drafts! 💨",
                        "Boring is not in my vocabulary. Let's make some winter chaos!"
                    )
                    else -> listOf(
                        "Keep it cool, my friend! Things are about to get frosty. 🥶",
                        "Winter is a state of mind! Paint your own magic.",
                        "Haha, outstanding! Let the freezing fun begin."
                    )
                }
            }
            name.contains("Olaf") -> {
                when {
                    lower.contains("привет") || lower.contains("hi") || lower.contains("hello") -> listOf(
                        "Hi! I'm Olaf, and I like warm hugs! 🌻 Let's be friends forever!",
                        "Oh, hello! Is it summer yet? Just kidding, winter is great too!"
                    )
                    lower.contains("дела") || lower.contains("how are you") -> listOf(
                        "Fantastic! Elsa gave me my own personal flurry, so I can go anywhere without melting!",
                        "Super happy! Spotting lovely clouds that look like big carrots."
                    )
                    lower.contains("растая") || lower.contains("melt") -> listOf(
                        "Some people are worth melting for... but maybe not right now! 🌞",
                        "Don't worry! My personal snow cloud keeps me frosty."
                    )
                    else -> listOf(
                        "Yay! ☃️ This conversation is as exciting as dandelion fields!",
                        "I love everything about this! Do you like carrots too?",
                        "Oh look, a cute little snowflake! Lets count them!"
                    )
                }
            }
            else -> {
                listOf(
                    "That's wonderful! Frost Chat is incredibly fast, don't you think? ❄️",
                    "I received your attachment! Our frosty secure chat layers are completely encrypted.",
                    "Awesome! Lets stay connected in the cold winter."
                )
            }
        }
    }

    suspend fun seedMockData(myEmail: String) {
        val existingChats = chatDao.getChatById("chat_elsa")
        if (existingChats != null) return // Already seeded

        // Seed Users
        val elsaUser = UserEntity("elsa@frost.chat", "Elsa 👑", "The Cold Never Bothered Me Anyway. Queen of Arendelle.", "elsa_avatar", true, System.currentTimeMillis(), "password")
        val jackUser = UserEntity("jack@frost.chat", "Jack Frost ❄️", "Chilling out, flying with the winter wind. Fun times!", "jack_avatar", true, System.currentTimeMillis(), "password")
        val olafUser = UserEntity("olaf@frost.chat", "Olaf ☃️", "Hi, I'm Olaf, and I like warm hugs. Passionate about summer!", "olaf_avatar", true, System.currentTimeMillis(), "password")

        chatDao.insertUser(elsaUser)
        chatDao.insertUser(jackUser)
        chatDao.insertUser(olafUser)

        // Seed Chats
        val elsaChat = ChatEntity("chat_elsa", "Elsa 👑", isGroup = false, avatarColorHex = "#a5d6a7")
        val jackChat = ChatEntity("chat_jack", "Jack Frost ❄️", isGroup = false, avatarColorHex = "#90caf9")
        val olafChat = ChatEntity("chat_olaf", "Olaf ☃️", isGroup = false, avatarColorHex = "#ffcc80")
        val explorersChat = ChatEntity("chat_group_explorers", "Arctic Explorers 🧭", isGroup = true, avatarColorHex = "#b0bec5")

        chatDao.insertChats(listOf(elsaChat, jackChat, olafChat, explorersChat))

        // Seed Welcome Messages
        chatDao.insertMessage(MessageEntity("m1", "chat_elsa", "elsa@frost.chat", "Elsa 👑", "Welcome to Frost Chat! Hope your day is filled with sparkling joy. ❄️", timestamp = System.currentTimeMillis() - 3600000, isRead = true))
        chatDao.insertMessage(MessageEntity("m2", "chat_jack", "jack@frost.chat", "Jack Frost ❄️", "Yo! Slide into the coldest chats. Have fun writing on frozen screens!", timestamp = System.currentTimeMillis() - 3000000, isRead = true))
        chatDao.insertMessage(MessageEntity("m3", "chat_olaf", "olaf@frost.chat", "Olaf ☃️", "I love warm hugs! Welcome to the friendliest chat ever! 🌻", timestamp = System.currentTimeMillis() - 2400000, isRead = true))

        chatDao.insertMessage(MessageEntity("m4", "chat_group_explorers", "elsa@frost.chat", "Elsa 👑", "Welcome to the Arctic Explorers central channel!", timestamp = System.currentTimeMillis() - 1000000, isRead = true))
        chatDao.insertMessage(MessageEntity("m5", "chat_group_explorers", "olaf@frost.chat", "Olaf ☃️", "Is anyone bringing cookies? 🍪", timestamp = System.currentTimeMillis() - 950000, isRead = true))
    }
    
    suspend fun clearAll() {
        chatDao.clearMessages()
    }
}
