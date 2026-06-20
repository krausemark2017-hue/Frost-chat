package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.ui.ChatViewModel
import com.example.ui.ChatViewModelFactory
import com.example.ui.screens.*
import com.example.ui.theme.FrostChatTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            // Instantiate our ViewModel backed by the Room db and repository context
            val viewModel: ChatViewModel by viewModels {
                ChatViewModelFactory(applicationContext)
            }

            val currentUser by viewModel.currentUser.collectAsState()
            val themeOverride by viewModel.themeOverride.collectAsState()
            val onboardingCompleted by viewModel.onboardingCompleted.collectAsState()
            val inAppNotification by viewModel.inAppNotification.collectAsState()

            val darkTheme = when (themeOverride) {
                "LIGHT" -> false
                "DARK" -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            FrostChatTheme(darkTheme = darkTheme) {
                val navController = rememberNavController()

                // Decide start destination based on session state records
                val startDestination = remember(currentUser, onboardingCompleted) {
                    when {
                        currentUser != null -> "chat_list"
                        !onboardingCompleted -> "welcome"
                        else -> "auth"
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Central Navigation Controller
                    NavHost(
                        navController = navController,
                        startDestination = startDestination,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable("welcome") {
                            WelcomeScreen(
                                onStartClick = {
                                    viewModel.completeOnboarding()
                                    navController.navigate("auth") {
                                        popUpTo("welcome") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("auth") {
                            AuthScreen(
                                viewModel = viewModel,
                                onAuthSuccess = {
                                    navController.navigate("chat_list") {
                                        popUpTo("auth") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("chat_list") {
                            ChatListScreen(
                                viewModel = viewModel,
                                onChatSelect = { chatId ->
                                    navController.navigate("chat_room/$chatId")
                                },
                                onSettingsClick = {
                                    navController.navigate("settings")
                                }
                            )
                        }

                        composable(
                            route = "chat_room/{chatId}",
                            arguments = listOf(navArgument("chatId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val chatId = backStackEntry.arguments?.getString("chatId") ?: ""
                            ChatRoomScreen(
                                viewModel = viewModel,
                                chatId = chatId,
                                onBack = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable("settings") {
                            SettingsScreen(
                                viewModel = viewModel,
                                onBack = {
                                    navController.popBackStack()
                                },
                                onLogoutSuccess = {
                                    navController.navigate("auth") {
                                        popUpTo("chat_list") { inclusive = true }
                                    }
                                }
                            )
                        }
                    }

                    // Sliding Heads-Up Alert Notification Card for New Incoming messages in different chat rooms
                    AnimatedVisibility(
                        visible = inAppNotification != null,
                        enter = slideInVertically(initialOffsetY = { -200 }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { -200 }) + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 40.dp) // Offset status-bar notches
                            .fillMaxWidth(0.9f)
                    ) {
                        inAppNotification?.let { msg ->
                            // Auto dismiss notification banner after 3.5 seconds
                            LaunchedEffect(msg.messageId) {
                                delay(3500)
                                viewModel.clearNotification()
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        viewModel.clearNotification()
                                        navController.navigate("chat_room/${msg.chatId}")
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                                RoundedCornerShape(10.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = when {
                                                msg.senderName.contains("Elsa") -> "👑"
                                                msg.senderName.contains("Jack") -> "❄️"
                                                msg.senderName.contains("Olaf") -> "☃️"
                                                else -> "🧭"
                                            },
                                            fontSize = 20.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = msg.senderName,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        )
                                        Text(
                                            text = when (msg.type) {
                                                "IMAGE" -> "Sent you a photo 📷"
                                                "VOICE" -> "Sent a voice note 🎤"
                                                "FILE" -> "Sent you a file: ${msg.fileName}"
                                                else -> msg.content
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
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
    }
}
