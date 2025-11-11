package com.runanywhere.startup_hackathon20

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.runanywhere.sdk.public.RunAnywhere
import com.runanywhere.sdk.public.extensions.listAvailableModels
import com.runanywhere.sdk.models.ModelInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import android.util.Log
import android.content.Context
import android.content.ContentValues
import android.provider.CalendarContract
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import java.text.ParseException
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException

// Enhanced Message Data Class with metadata
data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val sessionType: SessionType = SessionType.GENERAL
)

// Conversation data class for history
data class Conversation(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val messages: List<ChatMessage>,
    val timestamp: Long = System.currentTimeMillis(),
    val sessionType: SessionType = SessionType.GENERAL
)

// Chat history management
data class ChatHistory(
    val conversations: List<Conversation> = emptyList()
)

// Session types for different conversation contexts
enum class SessionType {
    GENERAL,
    MORNING_BRIEFING,
    MEETING_PREP,
    TASK_PLANNING,
    RESEARCH
}

// Intent detection results
data class UserIntent(
    val type: IntentType,
    val confidence: Float,
    val extractedEntity: String? = null
)

enum class IntentType {
    MORNING_BRIEFING,
    MEETING_PREP,
    TASK_PLANNING,
    GENERAL_CONVERSATION,
    CALENDAR_QUERY,
    CALENDAR_ACTION,  // For adding/modifying calendar events
    CONTACT_SEARCH,
    CONTACT_ACTION_CALL,  // New: Make phone calls
    CONTACT_ACTION_SMS,   // New: Send text messages
    CONTACT_ACTION_EMAIL  // New: Send emails
}

// Context data classes
data class CalendarContext(
    val todayEvents: List<String> = emptyList(),
    val upcomingEvents: List<String> = emptyList()
)

data class ContactContext(
    val name: String,
    val phone: String? = null,
    val email: String? = null
)

// Enhanced ViewModel with AI Pipeline
class ChatViewModel : ViewModel() {

    /** Save current conversation to history */
    fun saveCurrentConversationToHistory() {
        val messages = _messages.value
        if (messages.isNotEmpty()) {
            // Generate title from first user message
            val firstUserMessage = messages.firstOrNull { it.isUser }?.text ?: "New Conversation"
            val title = if (firstUserMessage.length > 50) {
                firstUserMessage.take(47) + "..."
            } else {
                firstUserMessage
            }

            val conversation = Conversation(
                title = title,
                messages = messages,
                sessionType = _currentSessionType.value
            )

            addConversation(conversation)
        }
    }

    /** Load a specific conversation */
    fun loadConversation(conversationId: String) {
        val conversation = _chatHistory.value.conversations.find { it.id == conversationId }
        conversation?.let {
            _messages.value = it.messages
            _currentSessionType.value = it.sessionType
        }
    }

    /** Start a new conversation (clears current messages and optionally saves to history) */
    fun startNewConversation() {
        // Save current conversation if it has messages
        if (_messages.value.isNotEmpty()) {
            saveCurrentConversationToHistory()
        }

        // Clear current messages
        _messages.value = emptyList()
        _currentSessionType.value = SessionType.GENERAL
    }

    // Used for calendar event creation
    private var appContext: Context? = null
    private var requestCalendarPermission: (() -> Unit)? = null
    private var pendingCalendarEvent: CalendarEventDetails? = null

    // Simple in-memory chat history system
    private val _chatHistory = MutableStateFlow(ChatHistory())
    val chatHistory: StateFlow<ChatHistory> = _chatHistory

    /** Adds a conversation to the chat history (in-memory only) */
    fun addConversation(conversation: Conversation) {
        _chatHistory.value = ChatHistory(
            conversations = _chatHistory.value.conversations + conversation
        )
    }

    /** Returns list of all conversations (in-memory only) */
    fun getConversations(): List<Conversation> {
        return _chatHistory.value.conversations
    }

    /** Clears chat history (in-memory only) */
    fun clearHistory() {
        _chatHistory.value = ChatHistory()
    }

    // Used for contact operations
    private var requestContactPermission: (() -> Unit)? = null
    private var pendingContactAction: ContactActionDetails? = null
    private var openContactFunction: ((String) -> Unit)? = null
    private var sendSmsFunction: ((String, String) -> Unit)? = null
    private var sendEmailFunction: ((String, String, String) -> Unit)? = null

    // Call this from your activity or fragment to supply Context before calling calendar functions
    fun setAppContext(context: Context) {
        appContext = context.applicationContext
    }

    // Set the permission request callback from the Activity
    fun setCalendarPermissionRequest(requestPermission: () -> Unit) {
        requestCalendarPermission = requestPermission
    }

    // Set the contact permission request callback from the Activity
    fun setContactPermissionRequest(requestPermission: () -> Unit) {
        requestContactPermission = requestPermission
    }

    // Set contact action functions from the Activity
    fun setOpenContactFunction(openContact: (String) -> Unit) {
        openContactFunction = openContact
    }

    fun setSendSmsFunction(sendSms: (String, String) -> Unit) {
        sendSmsFunction = sendSms
    }

    fun setSendEmailFunction(sendEmail: (String, String, String) -> Unit) {
        sendEmailFunction = sendEmail
    }

    // Called when calendar permission is granted
    fun onCalendarPermissionGranted() {
        // If we have a pending event, try to create it now
        pendingCalendarEvent?.let { event ->
            viewModelScope.launch {
                val result = tryCreateCalendarEvent(event)
                // Add system message with the result
                _messages.value += ChatMessage(
                    text = result,
                    isUser = false,
                    sessionType = SessionType.GENERAL
                )
            }
            pendingCalendarEvent = null
        }
    }

    // Called when calendar permission is denied
    fun onCalendarPermissionDenied() {
        pendingCalendarEvent = null
        // Add system message explaining the limitation
        _messages.value += ChatMessage(
            text = "I need calendar permissions to create events. You can enable this in your device settings under App Permissions > Calendar.",
            isUser = false,
            sessionType = SessionType.GENERAL
        )
    }

    // Called when contact permission is granted
    fun onContactPermissionGranted() {
        // If we have a pending contact action, execute it now
        pendingContactAction?.let { action ->
            viewModelScope.launch {
                executeContactAction(action)
            }
            pendingContactAction = null
        }
    }

    // Called when contact permission is denied
    fun onContactPermissionDenied() {
        pendingContactAction = null
        // Add system message explaining the limitation
        _messages.value += ChatMessage(
            text = "I need contact permissions to access your contacts for calling, texting, and emailing. You can enable this in your device settings under App Permissions > Contacts.",
            isUser = false,
            sessionType = SessionType.GENERAL
        )
    }

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _availableModels = MutableStateFlow<List<ModelInfo>>(emptyList())
    val availableModels: StateFlow<List<ModelInfo>> = _availableModels

    private val _downloadProgress = MutableStateFlow<Float?>(null)
    val downloadProgress: StateFlow<Float?> = _downloadProgress

    private val _currentModelId = MutableStateFlow<String?>(null)
    val currentModelId: StateFlow<String?> = _currentModelId

    private val _statusMessage = MutableStateFlow<String>("Initializing...")
    val statusMessage: StateFlow<String> = _statusMessage

    // AURA AI Pipeline State
    private val _currentSessionType = MutableStateFlow(SessionType.GENERAL)
    val currentSessionType: StateFlow<SessionType> = _currentSessionType

    private val _aiStatus = MutableStateFlow("Ready")
    val aiStatus: StateFlow<String> = _aiStatus

    init {
        loadAvailableModels()
    }

    private fun loadAvailableModels() {
        viewModelScope.launch {
            _statusMessage.value = "Loading available models..."
            Log.d("AURA_MODEL_LOADING", "Starting to load available models...")

            try {
                // Add timeout and retry logic
                val models = withTimeout(10000) { // 10 second timeout
                    listAvailableModels()
                }

                Log.d("AURA_MODEL_LOADING", "Successfully loaded ${models.size} models")
                _availableModels.value = models

                if (models.isEmpty()) {
                    Log.w("AURA_MODEL_LOADING", "SDK returned empty model list, creating fallbacks")
                    _statusMessage.value = "Using fallback models - Check internet connection"
                    _availableModels.value = createFallbackModels()
                } else {
                    _statusMessage.value = "Ready - Please download and load a model"
                }

            } catch (e: TimeoutCancellationException) {
                Log.e("AURA_MODEL_LOADING", "Timeout loading models", e)
                _statusMessage.value = "Connection timeout - Using fallback models"
                _availableModels.value = createFallbackModels()

            } catch (e: Exception) {
                Log.e("AURA_MODEL_LOADING", "Error loading models: ${e.message}", e)
                _statusMessage.value = "Using fallback models - SDK connection issue"
                _availableModels.value = createFallbackModels()
            }
        }
    }

    // Create fallback models when SDK fails
    private fun createFallbackModels(): List<ModelInfo> {
        return try {
            // Return empty list and require proper model loading
            Log.i("AURA_MODEL_LOADING", "No models available - user must retry loading")
            _statusMessage.value = "No models available - Check internet connection and retry"
            emptyList()
        } catch (e: Exception) {
            Log.e("AURA_MODEL_LOADING", "Cannot create fallback models", e)
            emptyList()
        }
    }

    fun downloadModel(modelId: String) {
        viewModelScope.launch {
            try {
                _statusMessage.value = "Downloading model..."
                RunAnywhere.downloadModel(modelId).collect { progress ->
                    _downloadProgress.value = progress
                    _statusMessage.value = "Downloading: ${(progress * 100).toInt()}%"
                }
                _downloadProgress.value = null
                _statusMessage.value = "Download complete! Please load the model."
            } catch (e: Exception) {
                _statusMessage.value = "Download failed: ${e.message}"
                _downloadProgress.value = null
            }
        }
    }

    fun loadModel(modelId: String) {
        viewModelScope.launch {
            try {
                _statusMessage.value = "Loading model..."
                val success = RunAnywhere.loadModel(modelId)
                if (success) {
                    _currentModelId.value = modelId
                    _statusMessage.value = "AURA is ready! I'm your privacy-first AI assistant."
                } else {
                    _statusMessage.value = "Failed to load model"
                }
            } catch (e: Exception) {
                _statusMessage.value = "Error loading model: ${e.message}"
            }
        }
    }

    // ENHANCED AI PIPELINE - Core Intelligence Function
    fun sendMessage(text: String) {
        // Require model to be loaded - no demo mode
        if (_currentModelId.value == null) {
            _statusMessage.value = "Please download and load a model first to start chatting"
            return
        }

        // Add user message
        val userMessage = ChatMessage(text, isUser = true, sessionType = _currentSessionType.value)
        _messages.value += userMessage

        viewModelScope.launch {
            _isLoading.value = true
            _aiStatus.value = "Analyzing your request..."

            try {
                // Normal AI pipeline with model
                // STEP 1: Intent Detection
                val intent = detectUserIntent(text)
                _aiStatus.value = "Understanding context..."

                // STEP 2: Context Assembly based on intent
                val context = gatherRelevantContext(intent, text)
                _aiStatus.value = "Generating response..."

                // STEP 3: Enhanced Prompt Assembly
                val enhancedPrompt = assembleAuraPrompt(
                    userQuery = text,
                    intent = intent,
                    context = context,
                    conversationHistory = _messages.value.takeLast(10)
                )

                // STEP 4: Generate Response with streaming
                var assistantResponse = ""
                var tokenCount = 0
                RunAnywhere.generateStream(enhancedPrompt).collect { token ->
                    assistantResponse += token
                    tokenCount++

                    // Update assistant message in real-time
                    val currentMessages = _messages.value.toMutableList()
                    if (currentMessages.lastOrNull()?.isUser == false) {
                        currentMessages[currentMessages.lastIndex] =
                            ChatMessage(
                                assistantResponse,
                                isUser = false,
                                sessionType = intent.type.toSessionType()
                            )
                    } else {
                        currentMessages.add(
                            ChatMessage(
                                assistantResponse,
                                isUser = false,
                                sessionType = intent.type.toSessionType()
                            )
                        )
                    }
                    _messages.value = currentMessages
                }

                // If no tokens were generated, try a simpler fallback prompt
                if (tokenCount == 0 || assistantResponse.trim().isEmpty()) {
                    Log.w("AURA_FALLBACK", "Empty response detected, trying fallback prompt")
                    val fallbackPrompt =
                        "You are AURA, a helpful personal assistant. Answer the user's question directly and honestly. Do not make up information you don't have.\n\nUser: ${text}\n\nAssistant:"
                    Log.d("AURA_FALLBACK_PROMPT", "Fallback Prompt:\n$fallbackPrompt")

                    assistantResponse = ""
                    RunAnywhere.generateStream(fallbackPrompt).collect { token ->
                        assistantResponse += token

                        // Update assistant message in real-time
                        val currentMessages = _messages.value.toMutableList()
                        if (currentMessages.lastOrNull()?.isUser == false) {
                            currentMessages[currentMessages.lastIndex] =
                                ChatMessage(
                                    assistantResponse,
                                    isUser = false,
                                    sessionType = intent.type.toSessionType()
                                )
                        } else {
                            currentMessages.add(
                                ChatMessage(
                                    assistantResponse,
                                    isUser = false,
                                    sessionType = intent.type.toSessionType()
                                )
                            )
                        }
                        _messages.value = currentMessages
                    }
                }

                Log.d(
                    "AURA_RESPONSE_DEBUG",
                    "Final response length: ${assistantResponse.length}"
                )

                // Update session type based on conversation
                _currentSessionType.value = intent.type.toSessionType()
                _aiStatus.value = "Ready"

                // Auto-save conversation to history if it has enough messages
                if (_messages.value.size >= 4) { // At least 2 exchanges
                    saveCurrentConversationToHistory()
                }

            } catch (e: Exception) {
                _messages.value += ChatMessage(
                    "I encountered an error: ${e.message}",
                    isUser = false
                )
                _aiStatus.value = "Ready"
            }

            _isLoading.value = false
        }
    }

    // STEP 1: Enhanced Intent Detection with better pattern matching
    private fun detectUserIntent(userText: String): UserIntent {
        val text = userText.lowercase().trim()
        val words = text.split("\\s+".toRegex())

        // Morning Briefing Intent - High Priority Patterns
        val morningBriefingPatterns = listOf(
            // Direct requests
            "morning briefing", "daily briefing", "today's briefing",
            "morning summary", "daily summary", "today's summary",
            "morning update", "daily update", "today's update",

            // Schedule queries
            "what's on my schedule", "today's schedule", "my schedule today",
            "what's on today", "today's agenda", "agenda for today",
            "what do i have today", "what's happening today", "today's events",

            // Time-based queries
            "what's my day like", "how's my day", "what's planned today",
            "start my day", "ready for today", "prepare for today"
        )

        // Meeting Preparation Intent - Context-aware patterns
        val meetingPrepPatterns = listOf(
            // Direct preparation requests
            "prepare for meeting", "prep for meeting", "meeting prep",
            "prepare for my meeting", "prep me for meeting", "get ready for meeting",

            // With person context
            "meeting with", "prep me for", "prepare me for",
            "help me prepare", "ready for meeting",

            // Contextual queries
            "who am i meeting", "what's this meeting about", "meeting details",
            "brief me about", "background on", "tell me about"
        )

        // Task Planning Intent
        val taskPlanningPatterns = listOf(
            "plan my day", "organize my day", "schedule my tasks",
            "what should i do", "prioritize my tasks", "time management",
            "productivity tips", "optimize my schedule", "organize tasks",
            "plan tasks", "task planning", "manage my time"
        )

        // Contact Lookup Intent  
        val contactLookupPatterns = listOf(
            "find contact", "contact info", "phone number", "email address",
            "contact details", "how to reach", "get in touch with",
            "call", "text", "email", "message", "reach out to"
        )

        // Calendar Query Intent
        val calendarQueryPatterns = listOf(
            "when is", "what time", "schedule for", "calendar",
            "appointment", "free time", "available", "busy",
            "next meeting", "upcoming", "tomorrow", "this week"
        )

        // Calendar Action Intent - NEW
        val calendarActionPatterns = listOf(
            "add event", "add meeting", "add appointment", "schedule meeting",
            "create event", "create meeting", "create appointment",
            "add to calendar", "put in calendar", "calendar add",
            "schedule", "book meeting", "set up meeting", "arrange meeting"
        )

        // Contact Action Intent
        val contactActionCallPatterns = listOf(
            "call", "ring", "dial"
        )
        val contactActionSmsPatterns = listOf(
            "text", "sms", "message"
        )
        val contactActionEmailPatterns = listOf(
            "email", "send email"
        )

        // Weather Intent
        val weatherPatterns = listOf(
            "weather", "temperature", "forecast", "rain", "sunny",
            "cloudy", "hot", "cold", "storm", "climate"
        )

        // Enhanced pattern matching with scoring
        fun calculatePatternScore(patterns: List<String>, text: String): Float {
            var maxScore = 0f
            for (pattern in patterns) {
                val patternWords = pattern.split(" ")
                val matchingWords = patternWords.count { word -> text.contains(word) }
                val score = matchingWords.toFloat() / patternWords.size
                if (score > maxScore) maxScore = score
            }
            return maxScore
        }

        // Calculate scores for each intent
        val morningScore = calculatePatternScore(morningBriefingPatterns, text)
        val meetingScore = calculatePatternScore(meetingPrepPatterns, text)
        val taskScore = calculatePatternScore(taskPlanningPatterns, text)
        val contactScore = calculatePatternScore(contactLookupPatterns, text)
        val calendarScore = calculatePatternScore(calendarQueryPatterns, text)
        val calendarActionScore = calculatePatternScore(calendarActionPatterns, text)
        val contactActionCallScore = calculatePatternScore(contactActionCallPatterns, text)
        val contactActionSmsScore = calculatePatternScore(contactActionSmsPatterns, text)
        val contactActionEmailScore = calculatePatternScore(contactActionEmailPatterns, text)
        val weatherScore = calculatePatternScore(weatherPatterns, text)

        // Additional context boosters
        val hasPersonName = extractPersonName(text) != null
        val hasTimeReference = words.any {
            it in listOf(
                "today",
                "tomorrow",
                "morning",
                "afternoon",
                "evening",
                "now",
                "later"
            )
        }
        val hasQuestionWord =
            words.any { it in listOf("what", "when", "where", "who", "how", "why") }

        // Determine best intent with confidence
        val scores = mapOf(
            IntentType.MORNING_BRIEFING to morningScore + (if (hasTimeReference) 0.2f else 0f),
            IntentType.MEETING_PREP to meetingScore + (if (hasPersonName) 0.3f else 0f),
            IntentType.TASK_PLANNING to taskScore,
            IntentType.CONTACT_SEARCH to contactScore + (if (hasPersonName) 0.3f else 0f),
            IntentType.CALENDAR_QUERY to calendarScore + (if (hasTimeReference) 0.2f else 0f),
            IntentType.CALENDAR_ACTION to calendarActionScore,
            IntentType.CONTACT_ACTION_CALL to contactActionCallScore,
            IntentType.CONTACT_ACTION_SMS to contactActionSmsScore,
            IntentType.CONTACT_ACTION_EMAIL to contactActionEmailScore,
            IntentType.GENERAL_CONVERSATION to 0.0f
        )

        val bestIntent = scores.maxByOrNull { it.value }
        val confidence = bestIntent?.value ?: 0f

        return when {
            confidence >= 0.7f -> {
                val extractedEntity = if (bestIntent?.key in listOf(
                        IntentType.MEETING_PREP,
                        IntentType.CONTACT_SEARCH
                    )
                ) {
                    extractPersonName(text)
                } else null
                UserIntent(bestIntent!!.key, confidence, extractedEntity)
            }
            confidence >= 0.4f -> {
                val extractedEntity = if (bestIntent?.key in listOf(
                        IntentType.MEETING_PREP,
                        IntentType.CONTACT_SEARCH
                    )
                ) {
                    extractPersonName(text)
                } else null
                UserIntent(bestIntent!!.key, confidence, extractedEntity)
            }
            else -> UserIntent(IntentType.GENERAL_CONVERSATION, 0.3f)
        }
    }

    // Enhanced person name extraction with better patterns
    private fun extractPersonName(text: String): String? {
        // More comprehensive name extraction patterns
        val namePatterns = listOf(
            // "with [Name]" patterns
            Regex("(?:with|meet(?:ing)?\\s+with|talk\\s+to|call|text|email)\\s+([A-Z][a-z]+(?:\\s+[A-Z][a-z]+)*)"),

            // "[Name] meeting" or "[Name] call" patterns  
            Regex("([A-Z][a-z]+(?:\\s+[A-Z][a-z]+)?)\\s+(?:meeting|call|lunch|appointment)"),

            // "prepare for [Name]" patterns
            Regex("(?:prepare|prep|ready)\\s+(?:for\\s+)?(?:meeting\\s+with\\s+)?([A-Z][a-z]+(?:\\s+[A-Z][a-z]+)?)"),

            // Direct name mentions
            Regex("(?:contact|find|reach)\\s+([A-Z][a-z]+(?:\\s+[A-Z][a-z]+)?)"),

            // Question patterns "who is [Name]"
            Regex("(?:who\\s+is|tell\\s+me\\s+about)\\s+([A-Z][a-z]+(?:\\s+[A-Z][a-z]+)?)")
        )

        for (pattern in namePatterns) {
            val match = pattern.find(text)
            if (match != null && match.groupValues.size > 1) {
                val name = match.groupValues[1].trim()
                // Validate it's a reasonable name (not common words)
                if (name.length >= 2 && name.lowercase() !in listOf(
                        "meeting",
                        "call",
                        "lunch",
                        "today",
                        "tomorrow",
                        "time"
                    )
                ) {
                    return name
                }
            }
        }
        return null
    }

    // STEP 2: Context Gathering (Real Android Data Providers)
    private suspend fun gatherRelevantContext(intent: UserIntent, userText: String): Map<String, Any> {
        val context = mutableMapOf<String, Any>()
        
        when (intent.type) {
            IntentType.MORNING_BRIEFING -> {
                getRealCalendarData()?.let { context["calendar"] = it }
                context["notifications"] = getRealNotifications()
                getWeatherContext()?.let { context["weather"] = it }
                context["time_context"] = getTimeContext()
            }

            IntentType.MEETING_PREP -> {
                getRealCalendarData()?.let { context["calendar"] = it }
                intent.extractedEntity?.let { name ->
                    getRealContactData(name)?.let { contact -> context["contact"] = contact }
                }
                context["meeting_analysis"] = analyzeMeetingContext(intent.extractedEntity, userText)
            }

            IntentType.CALENDAR_QUERY -> {
                getRealCalendarData()?.let { context["calendar"] = it }
                context["calendar_analysis"] = analyzeCalendarQuery(userText)
            }

            IntentType.CONTACT_SEARCH -> {
                intent.extractedEntity?.let { name ->
                    getRealContactData(name)?.let { contact -> context["contact"] = contact }
                    context["contact_analysis"] = analyzeContactQuery(userText, name)
                }
            }

            IntentType.TASK_PLANNING -> {
                getRealCalendarData()?.let { context["calendar"] = it }
                context["time_analysis"] = analyzeTimeAvailability()
                context["productivity_tips"] = getProductivityContext()
            }

            IntentType.CALENDAR_ACTION -> {
                getRealCalendarData()?.let { context["calendar"] = it }
                context["calendar_analysis"] = analyzeCalendarQuery(userText)
                // Try to perform creation using user's message
                val parseResult = parseCalendarEventFromText(userText)
                context["calendar_event_parse"] = parseResult.second // status string

                // Only try if we have a parsed event and context
                if (parseResult.first != null) {
                    // Request permission if we don't have it
                    val appCtx = appContext
                    if (appCtx != null) {
                        val hasPermission = ContextCompat.checkSelfPermission(
                            appCtx,
                            Manifest.permission.WRITE_CALENDAR
                        ) == PackageManager.PERMISSION_GRANTED &&
                                ContextCompat.checkSelfPermission(
                                    appCtx,
                                    Manifest.permission.READ_CALENDAR
                                ) == PackageManager.PERMISSION_GRANTED

                        if (!hasPermission) {
                            pendingCalendarEvent = parseResult.first
                            requestCalendarPermission?.invoke()
                            context["calendar_event_action_result"] =
                                "Requesting calendar permissions to create event..."
                        } else {
                            val resultMsg = tryCreateCalendarEvent(parseResult.first!!)
                            context["calendar_event_action_result"] = resultMsg
                        }
                    } else {
                        context["calendar_event_action_result"] =
                            "Cannot create calendar events: app context not set."
                    }
                } else {
                    context["calendar_event_action_result"] =
                        "Could not extract sufficient details to create an event."
                }
            }

            IntentType.CONTACT_ACTION_CALL -> {
                intent.extractedEntity?.let { name ->
                    // Check if we have contact permission
                    val appCtx = appContext
                    if (appCtx != null) {
                        val hasPermission = ContextCompat.checkSelfPermission(
                            appCtx,
                            Manifest.permission.READ_CONTACTS
                        ) == PackageManager.PERMISSION_GRANTED

                        if (!hasPermission) {
                            pendingContactAction = ContactActionDetails(
                                type = ContactActionType.OPEN,
                                contactName = name
                            )
                            requestContactPermission?.invoke()
                            context["contact_action_result"] = "Requesting contact permissions to find $name..."
                        } else {
                            getRealContactData(name)?.let { contact ->
                                contact.phone?.let { phone ->
                                    // Check if we have call permission
                                    val hasCallPermission = ContextCompat.checkSelfPermission(
                                        appCtx,
                                        Manifest.permission.CALL_PHONE
                                    ) == PackageManager.PERMISSION_GRANTED

                                    if (hasCallPermission) {
                                        // Execute call action immediately
                                        try {
                                            val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$phone"))
                                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                            appCtx.startActivity(intent)
                                            context["contact_action_result"] = "📞 Calling $name at $phone"
                                        } catch (e: Exception) {
                                            context["contact_action_result"] = "Unable to make call: ${e.message}"
                                        }
                                    } else {
                                        context["contact_action_result"] = "I need phone permission to make calls. You can grant this in settings."
                                    }
                                } ?: run {
                                    context["contact_action_result"] = "No phone number found for $name."
                                }
                            } ?: run {
                                context["contact_action_result"] = "No contact information found for $name."
                            }
                        }
                    } else {
                        context["contact_action_result"] = "Cannot access contacts: app context not set."
                    }
                } ?: run {
                    context["contact_action_result"] = "No contact specified for calling."
                }
            }

            IntentType.CONTACT_ACTION_SMS -> {
                intent.extractedEntity?.let { name ->
                    // Check if we have contact permission
                    val appCtx = appContext
                    if (appCtx != null) {
                        val hasPermission = ContextCompat.checkSelfPermission(
                            appCtx,
                            Manifest.permission.READ_CONTACTS
                        ) == PackageManager.PERMISSION_GRANTED

                        if (!hasPermission) {
                            pendingContactAction = ContactActionDetails(
                                type = ContactActionType.SEND_SMS,
                                contactName = name,
                                message = extractMessageFromText(userText)
                            )
                            requestContactPermission?.invoke()
                            context["contact_action_result"] = "Requesting contact permissions to find $name..."
                        } else {
                            getRealContactData(name)?.let { contact ->
                                contact.phone?.let { phone ->
                                    val messageText = extractMessageFromText(userText)
                                    try {
                                        val intent = Intent(Intent.ACTION_SENDTO)
                                        intent.data = Uri.parse("smsto:$phone")
                                        intent.putExtra("sms_body", messageText)
                                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                        appCtx.startActivity(intent)
                                        context["contact_action_result"] = "💬 Opening SMS to $name at $phone"
                                    } catch (e: Exception) {
                                        context["contact_action_result"] = "Unable to send SMS: ${e.message}"
                                    }
                                } ?: run {
                                    context["contact_action_result"] = "No phone number found for $name."
                                }
                            } ?: run {
                                context["contact_action_result"] = "No contact information found for $name."
                            }
                        }
                    } else {
                        context["contact_action_result"] = "Cannot access contacts: app context not set."
                    }
                } ?: run {
                    context["contact_action_result"] = "No contact specified for SMS."
                }
            }

            IntentType.CONTACT_ACTION_EMAIL -> {
                intent.extractedEntity?.let { name ->
                    // Check if we have contact permission
                    val appCtx = appContext
                    if (appCtx != null) {
                        val hasPermission = ContextCompat.checkSelfPermission(
                            appCtx,
                            Manifest.permission.READ_CONTACTS
                        ) == PackageManager.PERMISSION_GRANTED

                        if (!hasPermission) {
                            pendingContactAction = ContactActionDetails(
                                type = ContactActionType.SEND_EMAIL,
                                contactName = name,
                                message = extractMessageFromText(userText),
                                subject = "Message from AURA"
                            )
                            requestContactPermission?.invoke()
                            context["contact_action_result"] = "Requesting contact permissions to find $name..."
                        } else {
                            getRealContactData(name)?.let { contact ->
                                contact.email?.let { email ->
                                    val messageText = extractMessageFromText(userText)
                                    try {
                                        val intent = Intent(Intent.ACTION_SENDTO)
                                        intent.data = Uri.parse("mailto:$email")
                                        intent.putExtra(Intent.EXTRA_SUBJECT, "Message from AURA")
                                        intent.putExtra(Intent.EXTRA_TEXT, messageText)
                                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                        appCtx.startActivity(intent)
                                        context["contact_action_result"] = "📧 Opening email to $name at $email"
                                    } catch (e: Exception) {
                                        context["contact_action_result"] = "Unable to send email: ${e.message}"
                                    }
                                } ?: run {
                                    context["contact_action_result"] = "No email address found for $name."
                                }
                            } ?: run {
                                context["contact_action_result"] = "No contact information found for $name."
                            }
                        }
                    } else {
                        context["contact_action_result"] = "Cannot access contacts: app context not set."
                    }
                } ?: run {
                    context["contact_action_result"] = "No contact specified for email."
                }
            }

            else -> {
                // For general questions, provide minimal but useful context
                context["current_time"] = getCurrentTime()
                context["conversation_context"] = analyzeConversationContext(userText)
            }
        }
        
        return context
    }

    // Utility to extract a message for SMS/email from userText
    private fun extractMessageFromText(userText: String): String {
        // This is a stub implementation. In real usage you'd use NLP or a LLM function.
        // For now, just try to get what was said after "say", "text", "message", or after "to [name]"
        val patternList = listOf(
            Regex("(?:text|message|say|email|tell)\\s+(?:[A-Z][a-z]+\\s*)*[:,-]?\\s*['\"]?(.+?)[\\.!\"]?\$", RegexOption.IGNORE_CASE),
            Regex("to\\s+[A-Z][a-z]+(?:\\s+[A-Z][a-z]+)?[:,]?\\s*['\"]?(.+?)[\\.!\"]?\$", RegexOption.IGNORE_CASE)
        )
        for (pattern in patternList) {
            val match = pattern.find(userText)
            if (match != null && match.groupValues.size > 1 && match.groupValues[1].isNotBlank()) {
                return match.groupValues[1].trim()
            }
        }
        // If no pattern matched, just return the whole user text as fallback
        return userText
    }

    /**
     * Attempts to parse details required for a calendar event from user input.
     * Returns Pair<CalendarEventDetails?, parsingStatusString>
     */
    private fun parseCalendarEventFromText(userText: String): Pair<CalendarEventDetails?, String> {
        // Try to extract event title, date/time, location from the input
        // Very basic extraction just for example purposes
        val titleRegex = Regex(
            "((add|schedule|create|book|set up|arrange)\\s+(an?\\s+)?(event|meeting|appointment)\\s*(called|named)?\\s*(\".*?\"|'.*?'|[^\\d]+?)( at | on |$))",
            RegexOption.IGNORE_CASE
        )
        val dateRegex = Regex("on\\s+(\\w+\\s+\\d{1,2})", RegexOption.IGNORE_CASE)
        val timeRegex = Regex(
            "at\\s+((1[0-2]|0?[1-9]):?[0-5]?[0-9]?\\s*(am|pm)|([01]?[0-9]|2[0-3]):[0-5][0-9])",
            RegexOption.IGNORE_CASE
        )
        val locationRegex = Regex("at\\s+([A-Z][a-z\\s]+)", RegexOption.IGNORE_CASE)

        // Title (choose text after 'event', 'meeting', etc)
        val titleMatch = titleRegex.find(userText)
        val rawTitle = titleMatch?.groups?.get(6)?.value
        val title = rawTitle?.replace("\"", "")?.replace("'", "")?.trim()

        // Date
        val dateMatch = dateRegex.find(userText)
        val rawDateStr = dateMatch?.groups?.get(1)?.value?.trim()

        // Time
        val timeMatch = timeRegex.find(userText)
        val rawTimeStr = timeMatch?.groups?.get(1)?.value?.trim()

        // Location
        val locationMatch = locationRegex.find(userText)
        val location = locationMatch?.groups?.get(1)?.value?.trim()

        // Compose date/time as single string if both available, try basic parse
        var startMillis: Long? = null
        var parsingStatus = ""

        if (rawDateStr != null) {
            // Try to parse date, if time available use both
            val nowYear = Calendar.getInstance().get(Calendar.YEAR)
            val dtFormat = if (rawTimeStr != null)
                SimpleDateFormat("MMMM d h:mm a yyyy", Locale.getDefault())
            else
                SimpleDateFormat("MMMM d yyyy", Locale.getDefault())

            val dateTimeStr = if (rawTimeStr != null)
                "$rawDateStr $rawTimeStr $nowYear"
            else
                "$rawDateStr $nowYear"
            try {
                val dt = dtFormat.parse(dateTimeStr)
                startMillis = dt?.time
            } catch (e: ParseException) {
                parsingStatus += "Couldn't parse date/time.\n"
            }
        } else {
            parsingStatus += "Couldn't find date information.\n"
        }

        if (title.isNullOrBlank()) parsingStatus += "Couldn't extract event title.\n"
        if (startMillis == null) parsingStatus += "Couldn't find a valid time.\n"
        if (parsingStatus.isBlank()) parsingStatus = "Event details parsed."

        if (!title.isNullOrBlank() && startMillis != null) {
            return Pair(
                CalendarEventDetails(title, startMillis, location),
                "Parsed event for calendar creation."
            )
        }
        return Pair(null, parsingStatus)
    }

    data class CalendarEventDetails(
        val title: String,
        val startTimeMillis: Long,
        val location: String? = null
    )

    /**
     * Actually tries to create event in Android calendar.
     * Returns user-facing result string.
     */
    private fun tryCreateCalendarEvent(details: CalendarEventDetails): String {
        val context = appContext
        if (context == null)
            return "Cannot create calendar events: app context not set."

        // Permissions check
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_CALENDAR
                ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission)
            return "Cannot create event: missing calendar permissions."

        // Find the best calendar to use (primary Google Calendar or default)
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.ACCOUNT_TYPE,
            CalendarContract.Calendars.OWNER_ACCOUNT,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
            CalendarContract.Calendars.VISIBLE
        )
        val calendarsUri = CalendarContract.Calendars.CONTENT_URI
        val calendarId = try {
            val cursor = context.contentResolver.query(
                calendarsUri,
                projection,
                "${CalendarContract.Calendars.VISIBLE} = 1 AND ${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ${CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR}",
                null,
                "${CalendarContract.Calendars.IS_PRIMARY} DESC, ${CalendarContract.Calendars.ACCOUNT_NAME} ASC"
            )
            var calId: Long? = null
            cursor?.use {
                if (it.moveToFirst()) {
                    calId = it.getLong(it.getColumnIndexOrThrow(CalendarContract.Calendars._ID))
                    val calendarName =
                        it.getString(it.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME))
                    val accountName =
                        it.getString(it.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME))
                    Log.d("AURA_CALENDAR", "Using calendar: $calendarName (Account: $accountName)")
                }
            }
            calId ?: return "No writable calendar found on device."
        } catch (e: Exception) {
            return "Error accessing calendars: ${e.message}"
        }

        // Prepare event info with better defaults
        val values = ContentValues().apply {
            put(CalendarContract.Events.DTSTART, details.startTimeMillis)
            put(
                CalendarContract.Events.DTEND,
                details.startTimeMillis + (60 * 60 * 1000)
            ) // default 1 hour
            put(CalendarContract.Events.TITLE, details.title)
            put(CalendarContract.Events.DESCRIPTION, "Created by AURA AI Assistant")
            if (!details.location.isNullOrBlank())
                put(CalendarContract.Events.EVENT_LOCATION, details.location)
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
            put(CalendarContract.Events.HAS_ALARM, 0) // No alarm by default
            put(CalendarContract.Events.STATUS, CalendarContract.Events.STATUS_CONFIRMED)
            put(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_BUSY)
        }

        val eventsUri = CalendarContract.Events.CONTENT_URI
        // Try insert
        return try {
            val newEventUri = context.contentResolver.insert(eventsUri, values)
            if (newEventUri != null) {
                val eventId = newEventUri.lastPathSegment
                Log.d("AURA_CALENDAR", "Successfully created event with ID: $eventId")

                val eventDateStr = SimpleDateFormat("EEEE, MMMM d 'at' h:mm a", Locale.getDefault())
                    .format(Date(details.startTimeMillis))

                " Event created successfully!\n\n ${details.title}\n $eventDateStr${if (details.location != null) "\n ${details.location}" else ""}\n\nYou can view it in your calendar app."
            } else {
                "Unable to create event. Calendar provider returned no URI."
            }
        } catch (e: Exception) {
            Log.e("AURA_CALENDAR", "Error creating calendar event", e)
            "Error creating calendar event: ${e.message}"
        }
    }

    private suspend fun executeContactAction(action: ContactActionDetails) {
        when (action.type) {
            ContactActionType.OPEN -> {
                openContactFunction?.invoke(action.contactName)
            }

            ContactActionType.SEND_SMS -> {
                val phone = action.phoneNumber
                val message = action.message
                if (phone != null && message != null) {
                    sendSmsFunction?.invoke(phone, message)
                } else {
                    // Add error message to chat
                    _messages.value += ChatMessage(
                        text = "Unable to send SMS: missing phone number or message.",
                        isUser = false,
                        sessionType = SessionType.GENERAL
                    )
                }
            }

            ContactActionType.SEND_EMAIL -> {
                val email = action.emailAddress
                val message = action.message
                val subject = action.subject
                if (email != null && message != null && subject != null) {
                    sendEmailFunction?.invoke(email, subject, message)
                } else {
                    // Add error message to chat
                    _messages.value += ChatMessage(
                        text = "Unable to send email: missing email address, subject, or message.",
                        isUser = false,
                        sessionType = SessionType.GENERAL
                    )
                }
            }
        }
    }

    data class ContactActionDetails(
        val type: ContactActionType,
        val contactName: String,
        val phoneNumber: String? = null,
        val emailAddress: String? = null,
        val message: String? = null,
        val subject: String? = null
    )

    enum class ContactActionType {
        OPEN,
        SEND_SMS,
        SEND_EMAIL
    }

    // STEP 3: Enhanced Prompt Assembly with Intelligent Context
    private fun assembleAuraPrompt(
        userQuery: String,
        intent: UserIntent,
        context: Map<String, Any>,
        conversationHistory: List<ChatMessage>
    ): String {
        // Anti-hallucination system prompt
        val systemPrompt = when (intent.type) {
            IntentType.MORNING_BRIEFING -> {
                "You are AURA, a helpful personal assistant. Provide a morning briefing using ONLY the schedule and information provided below. Do not make up or assume any information not given to you. Be organized and helpful.\n\n"
            }

            IntentType.MEETING_PREP -> {
                "You are AURA, a helpful personal assistant. Help prepare for meetings using ONLY the contact information and schedule provided below. Do not make up details about the person or meeting. Only use the actual information given. Be professional.\n\n"
            }

            IntentType.TASK_PLANNING -> {
                "You are AURA, a helpful personal assistant. Suggest task planning using ONLY the schedule information provided below. Do not assume tasks or priorities not mentioned. Be practical.\n\n"
            }

            IntentType.CONTACT_SEARCH -> {
                "You are AURA, a helpful personal assistant. Provide ONLY the contact information shown below. Do not make up or assume additional details about the person. Be informative.\n\n"
            }

            IntentType.CALENDAR_QUERY -> {
                "You are AURA, a helpful personal assistant. Answer calendar questions using ONLY the schedule information provided below. Do not make up meetings or events. Be precise.\n\n"
            }

            IntentType.CALENDAR_ACTION -> {
                "You are AURA, a helpful personal assistant. Perform the requested calendar action using ONLY the information provided below. Do not make up or assume any information not given. Be helpful and accurate.\n\n"
            }

            IntentType.CONTACT_ACTION_CALL -> {
                "You are AURA, a helpful personal assistant. Assist with making phone calls using ONLY the contact information provided below. Provide clear feedback about the calling action. Be helpful and accurate.\n\n"
            }

            IntentType.CONTACT_ACTION_SMS -> {
                "You are AURA, a helpful personal assistant. Assist with sending text messages using ONLY the contact information provided below. Provide clear feedback about the SMS action. Be helpful and accurate.\n\n"
            }

            IntentType.CONTACT_ACTION_EMAIL -> {
                "You are AURA, a helpful personal assistant. Assist with sending emails using ONLY the contact information provided below. Provide clear feedback about the email action. Be helpful and accurate.\n\n"
            }

            else -> {
                "You are AURA, a helpful personal assistant running on your device. Answer questions clearly using only information you know to be true. Do not make up facts or details.\n\n"
            }
        }

        // Simplified context information with clear boundaries
        val contextInfo = buildString {
            var hasContext = false

            context.forEach { (key, value) ->
                when (key) {
                    "calendar" -> {
                        (value as? CalendarAnalysis)?.let { analysis ->
                            hasContext = true
                            append("=== YOUR ACTUAL SCHEDULE ===\n")
                            if (analysis.todayEvents.isNotEmpty()) {
                                analysis.todayEvents.forEach { event ->
                                    append("• ${event.time}: ${event.title}")
                                    event.location?.let { append(" at ${it}") }
                                    append("\n")
                                }
                            } else {
                                append("• No scheduled events found\n")
                            }

                            if (analysis.freeTime.isNotEmpty()) {
                                append("\nFree Time Available: ${analysis.freeTime.joinToString(", ")}\n")
                            }
                            append("\n")
                        } ?: run {
                            // No calendar access - be honest about it
                            append("=== CALENDAR ACCESS ===\n")
                            append("I don't currently have access to your calendar.\n")
                            append("To help with scheduling, you would need to grant calendar permissions.\n\n")
                        }
                    }
                    
                    "contact" -> {
                        (value as? ContactInfo)?.let { contact ->
                            hasContext = true
                            append("=== CONTACT INFORMATION ===\n")
                            append("Name: ${contact.name}\n")
                            contact.phone?.let { append("Phone: ${it}\n") }
                            contact.email?.let { append("Email: ${it}\n") }
                            contact.organization?.let { append("Organization: ${it}\n") }
                            contact.lastContact?.let { append("Last contacted: ${it}\n") }
                            append("\n")
                        } ?: run {
                            // No contact found - be honest about it
                            val contactName = intent.extractedEntity ?: "this person"
                            append("=== CONTACT ACCESS ===\n")
                            append("I don't have access to contact information for ${contactName}.\n")
                            append("To help with contacts, you would need to grant contacts permissions.\n\n")
                        }
                    }

                    "notifications" -> {
                        val notifications = value as? List<*>
                        if (!notifications.isNullOrEmpty()) {
                            hasContext = true
                            append("=== RECENT NOTIFICATIONS ===\n")
                            notifications.take(3).forEach { notification ->
                                append("• ${notification}\n")
                            }
                            append("\n")
                        } else {
                            append("=== NOTIFICATION ACCESS ===\n")
                            append("I don't currently have access to your notifications.\n")
                            append("To include notification summaries, you would need to grant notification access.\n\n")
                        }
                    }
                    
                    "weather" -> {
                        val weatherInfo = value as? String
                        if (!weatherInfo.isNullOrEmpty()) {
                            hasContext = true
                            append("=== WEATHER INFORMATION ===\n")
                            append("${weatherInfo}\n\n")
                        } else {
                            append("=== WEATHER ACCESS ===\n")
                            append("I don't currently have access to weather information.\n")
                            append("For weather updates, you would need location permissions and weather data access.\n\n")
                        }
                    }

                    "meeting_analysis" -> {
                        append("=== MEETING PREPARATION ===\n")
                        append("${value}\n\n")
                        hasContext = true
                    }

                    "time_analysis" -> {
                        append("=== TIME CONTEXT ===\n")
                        append("${value}\n\n")
                        hasContext = true
                    }

                    "productivity_tips" -> {
                        append("=== PRODUCTIVITY CONTEXT ===\n")
                        append("${value}\n\n")
                        hasContext = true
                    }

                    "calendar_analysis" -> {
                        append("=== CALENDAR LIMITATION ===\n")
                        append("${value}\n\n")
                        hasContext = true
                    }

                    "contact_analysis" -> {
                        append("=== CONTACT LIMITATION ===\n")
                        append("${value}\n\n")
                        hasContext = true
                    }

                    "calendar_event_parse" -> {
                        append("=== EVENT PARSING ===\n${value}\n\n")
                        hasContext = true
                    }

                    "calendar_event_action_result" -> {
                        append("=== CALENDAR ACTION RESULT ===\n${value}\n\n")
                        hasContext = true
                    }

                    "contact_action_result" -> {
                        append("=== CONTACT ACTION RESULT ===\n${value}\n\n")
                        hasContext = true
                    }
                }
            }

            // Clear instruction about what to do with limited context
            if (!hasContext) {
                append("=== NO SPECIFIC CONTEXT PROVIDED ===\n")
                append("Respond based only on the user's question. Do not make up information.\n\n")
            }
        }

        // Minimal conversation history to avoid confusion
        val recentHistory = if (conversationHistory.size > 1) {
            val lastExchange = conversationHistory.takeLast(2)
            if (lastExchange.size >= 2) {
                "Previous exchange:\nUser: ${lastExchange[0].text}\nAssistant: ${
                    lastExchange[1].text.take(
                        50
                    )
                }...\n\n"
            } else ""
        } else ""

        // Assemble final prompt with strict anti-hallucination instructions
        val finalPrompt = buildString {
            append(systemPrompt)
            append("IMPORTANT: Only use the information provided below. Do not make up details, events, or facts not explicitly given.\n\n")

            if (contextInfo.isNotBlank()) {
                append(contextInfo)
            }

            if (recentHistory.isNotBlank()) {
                append(recentHistory)
            }

            append("Current date: ${getCurrentDate()}\n")
            append("Current time: ${getCurrentTime()}\n\n")
            append("User question: ${userQuery}\n\n")
            append("Respond helpfully using ONLY the actual information provided above. Do not invent details.\n\n")
            append("Assistant:")
        }

        // Debug log the prompt for diagnostic purposes
        Log.d("AURA_PROMPT_DEBUG", "Anti-Hallucination Prompt:\n$finalPrompt")

        return finalPrompt
    }

    // Real Data Provider Functions - NO HARDCODED DATA
    private suspend fun getRealCalendarData(): CalendarAnalysis? {
        // TODO: Implement actual calendar access with proper permissions
        // For now, return null to indicate no calendar data available
        // This will make the AI respond honestly about not having calendar access
        return null
    }

    private suspend fun getRealContactData(name: String): ContactInfo? {
        // TODO: Implement actual contact provider access
        // For now, return null to indicate no contact data available
        // This prevents the AI from making up fake contact information
        return null
    }

    private suspend fun getRealNotifications(): List<String> {
        // TODO: Implement actual notification access
        // For now, return empty list to indicate no notification access
        return emptyList()
    }

    private fun getWeatherContext(): String? {
        // TODO: Implement actual weather API or Android location
        // For now, return null to indicate no weather data available
        return null
    }

    private fun getTimeContext(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Morning - Good time for focused work and important meetings"
            in 12..17 -> "Afternoon - Peak collaboration hours, good for meetings"
            in 18..22 -> "Evening - Wind-down time, good for planning tomorrow"
            else -> "Late night/Early morning - Consider rest for optimal performance"
        }
    }

    private fun analyzeMeetingContext(contactName: String?, userText: String): String {
        return buildString {
            append("Meeting preparation suggestions:\n")
            append("- Review recent communications with ${contactName ?: "the contact"}\n")
            append("- Prepare agenda items for discussion\n")
            append("- Check for any shared documents or projects\n")
            if (userText.contains("presentation", ignoreCase = true)) {
                append("- Ensure presentation materials are ready\n")
            }
            if (userText.contains("lunch", ignoreCase = true)) {
                append("- This appears to be a casual meeting - good for relationship building\n")
            }
        }
    }

    private fun analyzeCalendarQuery(userText: String): String {
        return when {
            userText.contains(
                "free",
                ignoreCase = true
            ) -> "I don't have access to your calendar to check free time slots."

            userText.contains(
                "busy",
                ignoreCase = true
            ) -> "I don't have access to your calendar to identify busy periods."

            userText.contains(
                "tomorrow",
                ignoreCase = true
            ) -> "I don't have access to your calendar to check tomorrow's schedule."

            else -> "I don't have access to your calendar information."
        }
    }

    private fun analyzeContactQuery(userText: String, name: String): String {
        return when {
            userText.contains(
                "call",
                ignoreCase = true
            ) -> "I don't have access to contact information for $name."

            userText.contains(
                "email",
                ignoreCase = true
            ) -> "I don't have access to email addresses for $name."

            userText.contains(
                "meeting",
                ignoreCase = true
            ) -> "I don't have access to contact details for scheduling with $name."

            else -> "I don't have access to contact information for $name."
        }
    }

    private fun analyzeTimeAvailability(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 8..10 -> "Based on the current time, this is typically morning focus time - ideal for important tasks"
            in 10..12 -> "Based on the current time, this is typically a high energy period - good for meetings and collaboration"
            in 13..15 -> "Based on the current time, this is typically post-lunch productivity time - good for moderate focus tasks"
            in 15..17 -> "Based on the current time, this is typically an afternoon period - good for lighter tasks or meetings"
            else -> "Based on the current time, consider work-life balance"
        }
    }

    private fun getProductivityContext(): String {
        val dayOfWeek = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        return when (dayOfWeek) {
            Calendar.MONDAY -> "It's Monday - typically good for setting clear priorities for the week"
            Calendar.TUESDAY, Calendar.WEDNESDAY -> "It's mid-week - typically peak productivity days for tackling challenging tasks"
            Calendar.THURSDAY -> "It's Thursday - typically good for wrapping up projects and planning ahead"
            Calendar.FRIDAY -> "It's Friday - typically good for completing weekly goals and lighter meetings"
            else -> "It's the weekend - focus on rest and personal activities"
        }
    }

    private fun analyzeConversationContext(userText: String): String {
        return when {
            userText.contains("?") -> "This appears to be a question requiring informational response"
            userText.contains("help", ignoreCase = true) -> "User is requesting assistance"
            userText.contains("explain", ignoreCase = true) -> "User needs explanation or clarification"
            userText.length > 100 -> "This is a complex query requiring detailed response"
            else -> "General conversation"
        }
    }

    // Utility Functions
    private fun getCurrentDate(): String {
        return SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date())
    }

    private fun getCurrentTime(): String {
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
    }

    private fun IntentType.toSessionType(): SessionType {
        return when (this) {
            IntentType.MORNING_BRIEFING -> SessionType.MORNING_BRIEFING
            IntentType.MEETING_PREP -> SessionType.MEETING_PREP
            IntentType.TASK_PLANNING -> SessionType.TASK_PLANNING
            else -> SessionType.GENERAL
        }
    }

    // Data Classes for Structured Context
    data class CalendarEvent(
        val time: String,
        val title: String,
        val location: String? = null
    )

    data class CalendarAnalysis(
        val todayEvents: List<CalendarEvent>,
        val conflicts: List<String>,
        val freeTime: List<String>
    )

    data class ContactInfo(
        val name: String,
        val phone: String? = null,
        val email: String? = null,
        val organization: String? = null,
        val lastContact: String? = null
    )

    // Quick Action Functions for Home Screen
    fun requestMorningBriefing() {
        sendMessage("Give me my morning briefing for today")
    }

    fun requestMeetingPrep(contactName: String) {
        sendMessage("Help me prepare for my meeting with $contactName")
    }

    fun refreshModels() {
        loadAvailableModels()
    }

    // Add explicit retry function
    fun retryLoadingModels() {
        loadAvailableModels()
    }

    // Check if there was an error loading models
    fun hasModelLoadingError(): Boolean {
        return _statusMessage.value.contains("Error") ||
                _statusMessage.value.contains("timeout") ||
                _statusMessage.value.contains("retry")
    }
}
