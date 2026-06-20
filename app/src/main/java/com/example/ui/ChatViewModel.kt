package com.example.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

class ChatViewModel(private val repository: ChatRepository, context: Context) : ViewModel() {

    private val prefs: SharedPreferences = context.getSharedPreferences("frost_chat_prefs", Context.MODE_PRIVATE)

    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    private val _themeOverride = MutableStateFlow(prefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM")
    val themeOverride: StateFlow<String> = _themeOverride.asStateFlow()

    private val _onboardingCompleted = MutableStateFlow(prefs.getBoolean("onboarding_done", false))
    val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    private val _activeChatId = MutableStateFlow<String?>(null)
    val activeChatId: StateFlow<String?> = _activeChatId.asStateFlow()

    // Holds in-app heads-up notification payload
    private val _inAppNotification = MutableStateFlow<MessageEntity?>(null)
    val inAppNotification: StateFlow<MessageEntity?> = _inAppNotification.asStateFlow()

    // Simulating active voice recording states
    private val _isRecordingVoice = MutableStateFlow(false)
    val isRecordingVoice: StateFlow<Boolean> = _isRecordingVoice.asStateFlow()

    private val _recordingDuration = MutableStateFlow(0)
    val recordingDuration: StateFlow<Int> = _recordingDuration.asStateFlow()

    private val _recordingWaveform = MutableStateFlow<List<Float>>(emptyList())
    val recordingWaveform: StateFlow<List<Float>> = _recordingWaveform.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val chats: StateFlow<List<ChatEntity>> = _currentUser.flatMapLatest { user ->
        if (user == null) flowOf(emptyList())
        else repository.allChats
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val messages: StateFlow<List<MessageEntity>> = _activeChatId.flatMapLatest { chatId ->
        if (chatId == null) flowOf(emptyList())
        else repository.getMessagesForChat(chatId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRegisteredUsers: StateFlow<List<UserEntity>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Auto sign-in of user if remembered
        val savedEmail = prefs.getString("active_email", null)
        val savedPassword = prefs.getString("active_password", null)
        if (savedEmail != null && savedPassword != null) {
            viewModelScope.launch {
                val user = repository.loginUser(savedEmail, savedPassword)
                if (user != null) {
                    _currentUser.value = user
                    repository.seedMockData(user.email)
                    observeIncomingMessagesForNotifications(user.email)
                }
            }
        }
    }

    private fun observeIncomingMessagesForNotifications(myEmail: String) {
        viewModelScope.launch {
            // Keep track of total message count to alert if a background message arrives
            var previousCount = -1
            repository.allChats.collectLatest { chatList ->
                for (chat in chatList) {
                    repository.getMessagesForChat(chat.chatId).collectLatest { msgs ->
                        if (previousCount == -1) {
                            previousCount = msgs.size
                            return@collectLatest
                        }
                        if (msgs.size > previousCount) {
                            val latest = msgs.lastOrNull()
                            if (latest != null && latest.senderEmail != myEmail && _activeChatId.value != latest.chatId) {
                                _inAppNotification.value = latest
                            }
                            previousCount = msgs.size
                        }
                    }
                }
            }
        }
    }

    fun completeOnboarding() {
        prefs.edit().putBoolean("onboarding_done", true).apply()
        _onboardingCompleted.value = true
    }

    fun setThemeMode(mode: String) {
        prefs.edit().putString("theme_mode", mode).apply()
        _themeOverride.value = mode
    }

    fun clearNotification() {
        _inAppNotification.value = null
    }

    fun selectChat(chatId: String?) {
        _activeChatId.value = chatId
        if (chatId != null && _currentUser.value != null) {
            viewModelScope.launch {
                repository.markMessagesAsRead(chatId, _currentUser.value!!.email)
            }
        }
    }

    fun register(email: String, username: String, passwordHash: String, onFinished: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val success = repository.registerUser(
                UserEntity(
                    email = email,
                    username = username,
                    passwordHash = passwordHash
                )
            )
            if (success) {
                val registeredUser = repository.loginUser(email, passwordHash)
                _currentUser.value = registeredUser
                prefs.edit().putString("active_email", email).putString("active_password", passwordHash).apply()
                repository.seedMockData(email)
                observeIncomingMessagesForNotifications(email)
                onFinished(true, null)
            } else {
                onFinished(false, "User with this email already exists.")
            }
        }
    }

    fun login(email: String, passwordHash: String, onFinished: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val user = repository.loginUser(email, passwordHash)
            if (user != null) {
                _currentUser.value = user
                prefs.edit().putString("active_email", email).putString("active_password", passwordHash).apply()
                repository.seedMockData(email)
                observeIncomingMessagesForNotifications(email)
                onFinished(true, null)
            } else {
                onFinished(false, "Invalid email or password.")
            }
        }
    }

    fun logout() {
        prefs.edit().remove("active_email").remove("active_password").apply()
        _currentUser.value = null
        _activeChatId.value = null
    }

    fun updateProfile(username: String, bio: String, avatarUri: String) {
        val current = _currentUser.value ?: return
        viewModelScope.launch {
            val updated = current.copy(username = username, bio = bio, avatarUri = avatarUri)
            repository.updateUserProfile(updated)
            _currentUser.value = updated
        }
    }

    fun startSimulatedVoiceRecording() {
        _isRecordingVoice.value = true
        _recordingDuration.value = 0
        _recordingWaveform.value = emptyList()

        viewModelScope.launch {
            while (_isRecordingVoice.value) {
                delay(1000)
                _recordingDuration.value += 1
                val newAmplitude = (0.2f + Math.random().toFloat() * 0.8f)
                _recordingWaveform.value = _recordingWaveform.value + newAmplitude
            }
        }
    }

    fun stopSimulatedVoiceRecording(send: Boolean) {
        _isRecordingVoice.value = false
        val duration = _recordingDuration.value
        _recordingDuration.value = 0
        _recordingWaveform.value = emptyList()

        if (send && duration > 0) {
            sendMessage(
                content = "Voice note (${duration}s)",
                type = "VOICE",
                fileName = "voice_recording_${System.currentTimeMillis()}.bin",
                fileSize = "${duration}s",
                durationSec = duration
            )
        }
    }

    fun sendMessage(
        content: String,
        type: String = "TEXT",
        fileUri: String? = null,
        fileName: String? = null,
        fileSize: String? = null,
        durationSec: Int = 0
    ) {
        val user = _currentUser.value ?: return
        val chatId = _activeChatId.value ?: return

        viewModelScope.launch {
            val newMsg = MessageEntity(
                messageId = UUID.randomUUID().toString(),
                chatId = chatId,
                senderEmail = user.email,
                senderName = user.username,
                content = content,
                type = type,
                fileUri = fileUri,
                fileName = fileName,
                fileSize = fileSize,
                timestamp = System.currentTimeMillis(),
                isRead = false, // starts off sent (one checkmark)
                isSent = true,
                durationSec = durationSec
            )

            repository.insertMessage(newMsg)
            repository.queueSimulatedReply(chatId, content, user.email, viewModelScope)
        }
    }

    fun createChatWithSearchedUser(partnerEmail: String, partnerName: String) {
        val currentMe = _currentUser.value ?: return
        viewModelScope.launch {
            val chatId = "chat_custom_" + UUID.randomUUID().toString().take(10)
            val newChat = ChatEntity(
                chatId = chatId,
                chatName = partnerName,
                isGroup = false,
                avatarColorHex = "#" + (100000 + (Math.random() * 899999).toInt()).toString()
            )
            repository.createNewChat(newChat)
            
            // Welcome message from them
            val initialMsg = MessageEntity(
                messageId = UUID.randomUUID().toString(),
                chatId = chatId,
                senderEmail = partnerEmail,
                senderName = partnerName,
                content = "Hey! Let's talk here in Frost Chat! ❄️❄️",
                timestamp = System.currentTimeMillis()
            )
            repository.insertMessage(initialMsg)
            selectChat(chatId)
        }
    }

    fun createGroupChat(groupName: String) {
        val currentMe = _currentUser.value ?: return
        viewModelScope.launch {
            val chatId = "chat_group_custom_" + UUID.randomUUID().toString().take(10)
            val newGroup = ChatEntity(
                chatId = chatId,
                chatName = groupName,
                isGroup = true,
                avatarColorHex = "#ff5e7e"
            )
            repository.createNewChat(newGroup)
            
            val initialMsg = MessageEntity(
                messageId = UUID.randomUUID().toString(),
                chatId = chatId,
                senderEmail = "elsa@frost.chat",
                senderName = "Elsa 👑",
                content = "I have created the group \"$groupName\". Welcome everyone! ⛄"
            )
            repository.insertMessage(initialMsg)
            selectChat(chatId)
        }
    }

    fun getMessagesForChat(chatId: String): Flow<List<MessageEntity>> {
        return repository.getMessagesForChat(chatId)
    }

    fun clearAll() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }
}

class ChatViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val database = AppDatabase.getDatabase(context)
        val repository = ChatRepository(database.chatDao())
        return ChatViewModel(repository, context) as T
    }
}
