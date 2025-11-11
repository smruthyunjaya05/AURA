package com.runanywhere.startup_hackathon20

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.runanywhere.startup_hackathon20.ui.theme.Startup_hackathon20Theme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import android.widget.Toast
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.runanywhere.startup_hackathon20.ui.components.GoldenOrb

import com.runanywhere.startup_hackathon20.ui.components.GoldenOrb
import com.runanywhere.startup_hackathon20.ui.screens.HistoryScreen
import com.runanywhere.startup_hackathon20.ui.screens.VoiceInteractionScreen
import com.runanywhere.startup_hackathon20.ui.screens.ConversationSession
import com.runanywhere.startup_hackathon20.ui.screens.ConversationSessionWithDetails
import com.runanywhere.startup_hackathon20.ui.screens.FilterMode

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: ChatViewModel

    // Request permission launcher for calendar access
    private val requestCalendarPermissionLauncher = 
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                viewModel.onCalendarPermissionGranted()
            } else {
                Toast.makeText(this, "Calendar permission denied. Unable to create events.", Toast.LENGTH_SHORT).show()
                viewModel.onCalendarPermissionDenied()
            }
        }

    // Request permission launcher for contacts access
    private val requestContactPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                viewModel.onContactPermissionGranted()
            } else {
                Toast.makeText(this, "Contact permission denied. Unable to access contacts.", Toast.LENGTH_SHORT).show()
                viewModel.onContactPermissionDenied()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize ViewModel with app context for calendar/contact access
        viewModel = ChatViewModel()
        viewModel.setAppContext(this)

        // Pass permission request function to ViewModel for calendar operations
        viewModel.setCalendarPermissionRequest {
            checkAndRequestCalendarPermission()
        }

        // Pass permission request function to ViewModel for contact operations
        viewModel.setContactPermissionRequest {
            checkAndRequestContactPermission()
        }

        // Pass contact open/communication functions to ViewModel
        viewModel.setOpenContactFunction { contactNameOrUri ->
            openContact(contactNameOrUri)
        }
        viewModel.setSendSmsFunction { phoneNumber, message ->
            sendSms(phoneNumber, message)
        }
        viewModel.setSendEmailFunction { email, subject, body ->
            sendEmail(email, subject, body)
        }

        setContent {
            Startup_hackathon20Theme {
                AuraApp(viewModel = viewModel)
            }
        }
    }

    private fun checkAndRequestCalendarPermission() {
        val permission = Manifest.permission.WRITE_CALENDAR
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            viewModel.onCalendarPermissionGranted()
        } else {
            requestCalendarPermissionLauncher.launch(permission)
        }
    }

    private fun checkAndRequestContactPermission() {
        val permission = Manifest.permission.READ_CONTACTS
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            viewModel.onContactPermissionGranted()
        } else {
            requestContactPermissionLauncher.launch(permission)
        }
    }

    // Open a contact in Contacts app by lookup URI or search by name
    private fun openContact(contactNameOrUri: String) {
        try {
            val uri: Uri? = if (contactNameOrUri.startsWith("content://")) {
                Uri.parse(contactNameOrUri)
            } else {
                // Search contact by display name
                val lookupUri = Uri.withAppendedPath(
                    android.provider.ContactsContract.Contacts.CONTENT_FILTER_URI,
                    Uri.encode(contactNameOrUri)
                )
                lookupUri
            }
            val intent = Intent(Intent.ACTION_VIEW)
            intent.data = uri
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to open contact.", Toast.LENGTH_SHORT).show()
        }
    }

    // Send an SMS via intent
    private fun sendSms(phoneNumber: String, message: String) {
        try {
            val intent = Intent(Intent.ACTION_SENDTO)
            intent.data = Uri.parse("smsto:$phoneNumber")
            intent.putExtra("sms_body", message)
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to send SMS.", Toast.LENGTH_SHORT).show()
        }
    }

    // Send Email via intent
    private fun sendEmail(email: String, subject: String, body: String) {
        try {
            val intent = Intent(Intent.ACTION_SENDTO)
            intent.data = Uri.parse("mailto:$email")
            intent.putExtra(Intent.EXTRA_SUBJECT, subject)
            intent.putExtra(Intent.EXTRA_TEXT, body)
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to send Email.", Toast.LENGTH_SHORT).show()
        }
    }
}

/**
 * Main AURA App with Navigation
 */
@Composable
fun AuraApp(viewModel: ChatViewModel) {
    var currentScreen by remember { mutableStateOf("home") }

    when (currentScreen) {
        "home" -> {
            ChatScreen(
                viewModel = viewModel,
                onNavigateToHistory = { currentScreen = "history" },
                onNavigateToVoice = { currentScreen = "voice" }
            )
        }

        "history" -> {
            HistoryScreen(
                sessions = emptyList(), // Simplified for now - will show basic history
                onBackClick = { currentScreen = "home" },
                onSessionClick = { sessionId ->
                    // Load specific conversation using the new method
                    viewModel.loadConversation(sessionId)
                    currentScreen = "home"
                }
            )
        }

        "voice" -> {
            VoiceInteractionScreen(
                onClose = { currentScreen = "home" },
                onVoiceInput = { transcribedText ->
                    viewModel.sendMessage(transcribedText)
                    currentScreen = "home"
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel = viewModel(),
    onNavigateToHistory: () -> Unit = {},
    onNavigateToVoice: () -> Unit = {}
) {
    val messages by viewModel.messages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val availableModels by viewModel.availableModels.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()
    val currentModelId by viewModel.currentModelId.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    
    // AURA AI Pipeline States
    val currentSessionType by viewModel.currentSessionType.collectAsState()
    val aiStatus by viewModel.aiStatus.collectAsState()

    var inputText by remember { mutableStateOf("") }
    var showModelSelector by remember { mutableStateOf(false) }
    var showQuickActions by remember { mutableStateOf(true) }

    // AURA Home Screen Layout - PRD Section 16.1
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFD86B), // AURA Golden at top
                        Color(0xFFD4AF37), // Deep Golden middle
                        Color(0xFFB8860B), // Burnished Golden
                        Color(0xFF1A1A1A)  // Dark at bottom
                    ),
                    startY = 0f,
                    endY = Float.POSITIVE_INFINITY
                )
            )
    ) {
        // AURA Top Header
        AuraTopHeader(
            onHistoryClick = onNavigateToHistory,
            onSettingsClick = { showModelSelector = !showModelSelector }
        )

        // Main Content Area - Full screen gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Greeting Section - Hide when chat messages exist
                if (messages.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(60.dp))

                        Text(
                            text = "Hello Mruthyunjaya S",
                            style = MaterialTheme.typography.displayLarge,
                            color = Color(0xFF1A1A1A),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Your personal AI assistant is ready to help",
                            fontSize = 16.sp,
                            color = Color(0xFF1A1A1A).copy(alpha = 0.8f),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Text(
                            text = statusMessage,
                            fontSize = 14.sp,
                            color = Color(0xFF1A1A1A).copy(alpha = 0.7f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Model Management Section - Hide when chat messages exist  
                        if (currentModelId == null) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color.Black.copy(alpha = 0.3f)
                                ),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "AI Model Required",
                                        fontSize = 18.sp,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Download and load an AI model to start chatting",
                                        fontSize = 14.sp,
                                        color = Color.White.copy(alpha = 0.8f),
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))

                                    // Available Models List or Retry Button
                                    if (availableModels.isEmpty() && statusMessage.contains("No models available")) {
                                        Button(
                                            onClick = { viewModel.retryLoadingModels() },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFFFFD86B)
                                            ),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = "Retry",
                                                tint = Color.Black,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Retry Loading Models",
                                                color = Color.Black,
                                                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
                                            )
                                        }
                                    } else if (availableModels.isNotEmpty()) {
                                        LazyColumn(
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(availableModels) { model ->
                                                ModelItem(
                                                    model = model,
                                                    downloadProgress = if (downloadProgress != null) downloadProgress else null,
                                                    isCurrentModel = currentModelId == model.id,
                                                    onDownload = { viewModel.downloadModel(model.id) },
                                                    onLoad = { viewModel.loadModel(model.id) }
                                                )
                                            }
                                        }
                                    } else if (statusMessage.contains("Loading")) {
                                        CircularProgressIndicator(
                                            color = Color(0xFFFFD86B),
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Loading available models...",
                                            color = Color.White.copy(alpha = 0.7f),
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        } else {
                            // Only show AURA ready card when model is loaded but no messages yet
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color.Black.copy(alpha = 0.3f)
                                ),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "AURA is ready!",
                                        fontSize = 18.sp,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Start typing in the chat box below",
                                        fontSize = 14.sp,
                                        color = Color.White.copy(alpha = 0.8f),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                // Chat Messages Display - Takes full space when messages exist
                if (messages.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(top = if (messages.isEmpty()) 16.dp else 8.dp),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        items(messages) { message ->
                            MessageBubble(message = message)
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                } else {
                    // Spacer to push chat input to bottom when no messages
                    Spacer(modifier = Modifier.weight(1f))
                }

                // Bottom Chat Input - Always at bottom
                GradientChatInput(
                    message = inputText,
                    onMessageChange = { inputText = it },
                    onSendMessage = {
                        if (inputText.isNotBlank() && currentModelId != null) {
                            viewModel.sendMessage(inputText)
                            inputText = ""
                        }
                    },
                    onVoiceClick = { onNavigateToVoice() },
                    isEnabled = !isLoading && currentModelId != null
                )
            }
        }

    }
}

/**
 * AURA Top Header - Updated for golden gradient background
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuraTopHeader(
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    TopAppBar(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Aura 1.3",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    ),
                    color = Color(0xFF1A1A1A) // Dark text for golden background
                )
                Spacer(modifier = Modifier.width(8.dp))
                // BETA Badge
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF1A1A1A).copy(alpha = 0.2f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "BETA",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF1A1A1A),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = onHistoryClick) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Menu",
                    tint = Color(0xFF1A1A1A) // Dark icons for golden background
                )
            }
        },
        actions = {
            // Edit/New Chat Icon
            IconButton(onClick = { /* TODO: New chat */ }) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "New Chat",
                    tint = Color(0xFF1A1A1A) // Dark icons for golden background
                )
            }
            // More Options Menu
            IconButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More Options",
                    tint = Color(0xFF1A1A1A) // Dark icons for golden background
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent // Transparent to show gradient
        )
    )
}

/**
 * Model Selection Card - Shown when no model is loaded, offers download/load controls.
 */
@Composable
fun ModelSelectionCard(
    models: List<com.runanywhere.sdk.models.ModelInfo>,
    onDownload: (String) -> Unit,
    onLoad: (String) -> Unit,
    downloadProgress: Float?
) {
    // If no model loaded and there are available models...
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface // Charcoal
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary), // Golden border
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "No AI Model Loaded",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary, // Golden
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Download and load an AI model to start chatting!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // List available models and allow actions
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(models) { model ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = model.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "ID: ${model.id}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            if (!model.isDownloaded) {
                                Button(
                                    onClick = { onDownload(model.id) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text(text = "Download")
                                }
                                if (downloadProgress != null && downloadProgress > 0f && downloadProgress < 1f) {
                                    LinearProgressIndicator(
                                        progress = downloadProgress,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .padding(vertical = 2.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            } else {
                                Button(
                                    onClick = { onLoad(model.id) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text(text = "Load Model")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Recent Conversations Horizontal Row - matches image layout
 */
@Composable
fun RecentConversationsRow() {
    // Sample conversations data - TODO: Connect to real data
    val sampleConversations = listOf(
        ConversationPreview("hello", "2 hours ago"),
        ConversationPreview("what is 2 + 2", "1 day ago"),
        ConversationPreview("morning briefing", "3 days ago")
    )

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 4.dp)
    ) {
        items(sampleConversations) { conversation ->
            ConversationCard(
                title = conversation.title,
                timestamp = conversation.timestamp,
                onClick = { /* TODO: Open conversation */ }
            )
        }
    }
}

/**
 * Data class for Conversation Preview
 */
data class ConversationPreview(
    val title: String,
    val timestamp: String
)

/**
 * Individual Conversation Card - matches image style
 */
@Composable
fun ConversationCard(
    title: String,
    timestamp: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .width(200.dp) // Fixed width like image
            .height(80.dp)  // Fixed height like image
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface // Dark card
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Conversation title
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface, // White text
                maxLines = 2,
                modifier = Modifier.weight(1f)
            )
            
            // Arrow indicator like in image
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = "Open conversation",
                tint = MaterialTheme.colorScheme.onSurfaceVariant, // Gray
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * AURA Quick Actions - PRD Section 16.1
 */
@Composable
fun AuraQuickActions(
    onAction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "QUICK ACTIONS",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary, // Golden
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Bento Grid Layout - PRD Section 17.3
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Morning Briefing Tile
            QuickActionTile(
                title = "Morning Briefing",
                icon = "",
                onClick = { onAction("morning_briefing") },
                modifier = Modifier.weight(1f)
            )

            // Meeting Prep Tile
            QuickActionTile(
                title = "Meeting Prep",
                icon = "",
                onClick = { onAction("meeting_prep") },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Quick Action Tile - Glass Card Design from PRD Section 17.4
 */
@Composable
fun QuickActionTile(
    title: String,
    icon: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .aspectRatio(1f) // Square tile
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant // Charcoal Glass
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), // Glass border
        shape = RoundedCornerShape(18.dp) // PRD Section 17.4 corner radius
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp), // PRD Section 17.3 internal padding
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = icon,
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Simple Golden Gradient Chat Input - Fixed typing and button issues
 */
@Composable
fun GradientChatInput(
    message: String,
    onMessageChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onVoiceClick: () -> Unit,
    isEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        ),
        shape = RoundedCornerShape(28.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF1A1A1A), // Dark start
                            Color(0xFF2D2D2D), // Dark middle
                            Color(0xFF1A1A1A)  // Dark end
                        )
                    ),
                    shape = RoundedCornerShape(28.dp)
                )
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        )
                    ),
                    shape = RoundedCornerShape(28.dp)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Text Input Field - Fixed for proper typing
                Box(
                    modifier = Modifier.weight(1f)
                ) {
                    BasicTextField(
                        value = message,
                        onValueChange = onMessageChange,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isEnabled,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = Color.White,
                            fontSize = 16.sp
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary), // Golden cursor
                        decorationBox = { innerTextField ->
                            if (message.isEmpty() && !isEnabled) {
                                Text(
                                    text = if (isEnabled) "Ask me anything..." else "Load a model to start...",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 16.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.5f)
                                )
                            } else if (message.isEmpty()) {
                                Text(
                                    text = "Ask me anything...",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 16.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                            }
                            innerTextField()
                        }
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Button Row - Always show both send and mic
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Send Button - Show when there's text
                    if (message.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                        )
                                    ),
                                    shape = CircleShape
                                )
                                .clickable(enabled = isEnabled) {
                                    if (isEnabled) onSendMessage()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Send",
                                tint = Color.Black,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Voice Button - Always show
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                color = Color.White.copy(alpha = 0.1f),
                                shape = CircleShape
                            )
                            .clickable(enabled = isEnabled) {
                                if (isEnabled) onVoiceClick()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "MIC",
                            fontSize = 10.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            color = if (isEnabled) Color.White else Color.White.copy(alpha = 0.5f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/**
 * Chat Messages View
 */
@Composable
fun ChatMessagesView(
    messages: List<ChatMessage>,
    isLoading: Boolean,
    aiStatus: String,
    currentSessionType: SessionType
) {
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(messages) { message ->
            MessageBubble(message)
        }

        // AI Status indicator when processing
        if (isLoading) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "AURA: $aiStatus",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }
    }

    // Auto-scroll to bottom when new messages arrive
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }
}

/**
 * Message Bubble
 */
@Composable
fun MessageBubble(message: ChatMessage) {
    val isUser = message.isUser

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        // AI Avatar (only for AI messages)
        // Avatar removed, no emoji

        // Message Content
        Column(
            modifier = Modifier.widthIn(max = 280.dp),
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
        ) {
            // Message Bubble
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isUser) {
                        Color(0xFF1A1A1A) // Black bubble for user 
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                shape = RoundedCornerShape(
                    topStart = if (isUser) 18.dp else 4.dp,
                    topEnd = if (isUser) 4.dp else 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 18.dp
                )
            ) {
                Column(
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )

                    // Special action cards for AI responses
                    if (!isUser && message.text.contains("training", ignoreCase = true)) {
                        Spacer(modifier = Modifier.height(8.dp))
                        ActionPillCard(
                            text = "Training",
                            timestamp = "6d ago",
                            onClick = { /* TODO: Handle action */ }
                        )
                    }
                }
            }

            // Timestamp
            Text(
                text = SimpleDateFormat(
                    "HH:mm",
                    Locale.getDefault()
                ).format(Date(message.timestamp)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    top = 4.dp,
                    start = if (isUser) 0.dp else 8.dp,
                    end = if (isUser) 8.dp else 0.dp
                )
            )
        }
    }
}

/**
 * Action Pill Card - Like "Training" pill in the image
 */
@Composable
fun ActionPillCard(
    text: String,
    timestamp: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = timestamp,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = "Open",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Model Selector
 */
@Composable
fun ModelSelector(
    models: List<com.runanywhere.sdk.models.ModelInfo>,
    currentModelId: String?,
    downloadProgress: Float?,
    onDownload: (String) -> Unit,
    onLoad: (String) -> Unit,
    onRefresh: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Available Models",
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(onClick = onRefresh) {
                    Text("Refresh")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (models.isEmpty()) {
                Text(
                    text = "No models available. Initializing...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(models) { model ->
                        ModelItem(
                            model = model,
                            downloadProgress = downloadProgress,
                            isCurrentModel = model.id == currentModelId,
                            onDownload = { onDownload(model.id) },
                            onLoad = { onLoad(model.id) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Model Item - Enhanced to show clear selection status
 */
@Composable
fun ModelItem(
    model: com.runanywhere.sdk.models.ModelInfo,
    downloadProgress: Float? = null,
    isCurrentModel: Boolean = false,
    onDownload: () -> Unit,
    onLoad: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrentModel)
                Color(0xFFFFD86B).copy(alpha = 0.15f)
            else
                Color.White.copy(alpha = 0.08f)
        ),
        border = if (isCurrentModel) {
            BorderStroke(2.dp, Color(0xFFFFD86B))
        } else null,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = model.name,
                        fontSize = 15.sp,
                        color = if (isCurrentModel) Color(0xFFD4AF37) else Color.White,
                        fontWeight = if (isCurrentModel) androidx.compose.ui.text.font.FontWeight.SemiBold else null
                    )
                    Text(
                        text = "ID: ${model.id}",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                if (isCurrentModel) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFFFD86B)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Active",
                            color = Color.Black,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            when {
                isCurrentModel -> {
                    Text(
                        text = "This model is currently loaded and ready to use.",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
                model.isDownloaded -> {
                    Text(
                        text = "Downloaded",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Button(
                        onClick = onLoad,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD4AF37)
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            "Load Model",
                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                        )
                    }
                }
                else -> {
                    Text(
                        text = "Not downloaded",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                    Button(
                        onClick = onDownload,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFD86B)
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            "Download",
                            color = Color.Black,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
                        )
                    }
                    if (downloadProgress != null && downloadProgress > 0f && downloadProgress < 1f) {
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = downloadProgress,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp),
                            color = Color(0xFFFFD86B)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Helper function to format model size
 */
private fun formatModelSize(sizeBytes: Long): String {
    return when {
        sizeBytes < 1024 -> "$sizeBytes B"
        sizeBytes < 1024 * 1024 -> "${sizeBytes / 1024} KB"
        sizeBytes < 1024 * 1024 * 1024 -> "${sizeBytes / (1024 * 1024)} MB"
        else -> "${sizeBytes / (1024 * 1024 * 1024)} GB"
    }
}

/**
 * Golden Orb
 */
@Composable
fun GoldenOrb(
    size: Dp,
    isAnimated: Boolean,
    modifier: Modifier = Modifier
) {
    // TO DO: Implement Golden Orb
}
