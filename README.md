# AURA - Advanced AI Assistant

[![Android](https://img.shields.io/badge/Android-API%2024+-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.22-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-1.6.8-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License](https://img.shields.io/badge/License-MIT-gold?style=flat-square)](LICENSE)

## Overview

**AURA (Advanced User Response Assistant)** is a privacy-first AI assistant for Android that runs entirely on-device. It provides intelligent conversational assistance, calendar management, contact operations, and voice interaction—all while keeping your data local and private.

### Core Concept

Unlike cloud-based AI assistants that send your data to remote servers, AURA processes everything locally using on-device AI models. This approach ensures complete privacy while delivering natural language understanding, voice recognition, and intelligent task automation.

### Key Capabilities

- **On-Device AI Processing**: Local model execution via RunAnywhere SDK—no cloud dependency
- **Voice-First Interface**: Real-time speech-to-text with live transcription and audio visualization
- **Calendar Integration**: Natural language event creation and schedule management
- **Contact Management**: Intelligent contact search and communication shortcuts
- **Conversational Memory**: Context-aware responses with conversation history
- **System Integration**: Direct Android API access for calendar, contacts, and phone functions

## Screenshots

<p align="center">
  <img src="assets/screenshots/home.jpg" width="300" alt="Home Screen" />
  <br/>
  <em>Home Screen - Model management and greeting</em>
</p>

<p align="center">
  <img src="assets/screenshots/chat.jpg" width="300" alt="Chat Interface" />
  <br/>
  <em>Chat Interface - Conversational AI</em>
</p>

<p align="center">
  <img src="assets/screenshots/voice.jpg" width="300" alt="Voice Interface" />
  <br/>
  <em>Voice Interface - Real-time interaction</em>
</p>

## Getting Started

## Getting Started

### Prerequisites

- Android Studio (Hedgehog or newer)
- Android SDK (API Level 24+)
- Android device or emulator (API 24+)
- RunAnywhere SDK (included in `app/libs/`)

### Build Instructions

1. **Clone the repository**
   ```bash
   git clone https://github.com/RunanywhereAI/Hackss.git
   cd Hackss
   ```

2. **Open in Android Studio**
   - Launch Android Studio
   - Select "Open" and navigate to the cloned directory
   - Wait for Gradle sync to complete

3. **Build the project**
   ```bash
   ./gradlew assembleDebug
   ```

4. **Run on device/emulator**
   - Connect your Android device via USB (with USB debugging enabled)
   - Or launch an Android emulator
   - Click Run in Android Studio or use:
   ```bash
   ./gradlew installDebug
   ```

### First Run Setup

1. **Download AI Model**: On first launch, use the home screen to download a local AI model
2. **Grant Permissions**: Allow microphone access for voice features (optional: calendar, contacts)
3. **Start Chatting**: Use text or voice input to interact with AURA

## Architecture

AURA follows the **Model-View-ViewModel (MVVM)** pattern with modern Android development practices.

### Tech Stack

| Component | Technology |
|-----------|------------|
| **UI Framework** | Jetpack Compose with Material Design 3 |
| **Architecture Pattern** | MVVM with StateFlow for reactive state management |
| **AI Engine** | RunAnywhere SDK (local model execution) |
| **Speech Recognition** | Android SpeechRecognizer API |
| **Language** | Kotlin 1.9.22 |
| **Build System** | Gradle with Kotlin DSL |
| **Minimum SDK** | API 24 (Android 7.0) |

### Project Structure

```
app/
├── src/main/java/com/runanywhere/startup_hackathon20/
│   ├── MainActivity.kt              # Main activity and navigation
│   ├── ChatViewModel.kt             # AI pipeline and state management
│   ├── MyApplication.kt             # Application class, SDK initialization
│   └── ui/
│       ├── screens/
│       │   ├── VoiceInteractionScreen.kt  # Voice UI and speech recognition
│       │   └── HistoryScreen.kt           # Conversation history
│       └── theme/
│           ├── Color.kt             # App color definitions
│           ├── Theme.kt             # Material 3 theme configuration
│           └── Typography.kt        # Typography system
├── libs/
│   ├── runanywhere-llm-llamacpp-release.aar    # AI model runtime
│   └── RunAnywhereKotlinSDK-release.aar        # RunAnywhere SDK
└── src/main/
    ├── AndroidManifest.xml          # App permissions and components
    └── res/                         # Resources (layouts, strings, etc.)
```

### Core Components

#### 1. ChatViewModel
The central orchestrator managing the AI pipeline and application state.

**Responsibilities:**
- Intent detection from user queries (calendar, contacts, general conversation)
- Context gathering from Android APIs (calendar events, contact list)
- Prompt assembly with relevant context for AI model
- Streaming AI response generation with error handling
- System action execution (create events, initiate calls)
- Conversation history persistence

**Key Methods:**
```kotlin
class ChatViewModel : ViewModel() {
    fun sendMessage(message: String)           // Process user input
    fun detectIntent(query: String): Intent    // Classify user intention
    fun executeAction(intent: Intent)          // Perform system actions
    fun streamAIResponse(prompt: String)       // Generate AI response
}
```

#### 2. VoiceInteractionScreen
Compose UI for voice-based interaction with real-time feedback.

**Features:**
- Speech recognition lifecycle management
- Real-time audio level visualization
- Live transcription display (partial and final results)
- Dynamic voice orb animation responding to audio input
- Error handling and user feedback

**Implementation:**
```kotlin
@Composable
fun VoiceInteractionScreen() {
    // SpeechRecognizer integration
    // Audio visualization with DynamicVoiceOrb
    // State management for listening/processing/idle
}
```

#### 3. DynamicVoiceOrb
Custom Canvas-based visualization component.

**Technical Details:**
- Mathematical sine wave generation for audio feedback
- Multi-layer concentric animations (5 expanding circles)
- Real-time amplitude-based scaling
- Optimized Canvas drawing for smooth 60 FPS performance

#### 4. AI Integration Layer
RunAnywhere SDK integration for local inference.

**Capabilities:**
- Model download and management from home screen
- Streaming token generation for real-time responses
- Model switching support (different sizes/capabilities)
- Fallback handling when models unavailable
- Memory-efficient model loading/unloading

## How AURA Works

### AI Pipeline Flow

```
User Input (Voice/Text)
    ↓
Intent Detection
    ├─→ Calendar Intent → Fetch calendar data → Build calendar prompt
    ├─→ Contact Intent → Search contacts → Build contact prompt
    ├─→ General Intent → Build conversational prompt
    └─→ Task Intent → Analyze current tasks → Build task prompt
    ↓
Context Assembly (merge user query + relevant data)
    ↓
AI Model Inference (RunAnywhere SDK, streaming)
    ↓
Response Processing
    ├─→ Extract actions (create event, call contact, etc.)
    └─→ Display conversational response
    ↓
Action Execution (if needed)
    ├─→ Calendar API (create/update events)
    ├─→ Contacts API (retrieve info)
    └─→ Phone API (initiate calls)
```

### Intent Detection System

AURA uses pattern matching and keyword analysis to classify user requests:

| Intent Type | Example Queries | System Access |
|-------------|----------------|---------------|
| **Calendar** | "Schedule a meeting", "What's on my calendar" | READ/WRITE_CALENDAR |
| **Contact** | "Call John", "Text Sarah", "Find Mike's email" | READ_CONTACTS, CALL_PHONE |
| **Briefing** | "What's my day like", "Morning summary" | READ_CALENDAR |
| **Task** | "Organize my tasks", "What should I do today" | Calendar analysis |
| **General** | Conversational queries | None |

### Anti-Hallucination Safeguards

To ensure accurate, trustworthy responses:

1. **Context Binding**: AI only accesses explicitly provided data (calendar, contacts)
2. **Explicit Limitations**: System prompts include clear boundaries on available information
3. **Verification Layer**: Responses are checked against actual system data
4. **Fallback Messages**: Clear communication when data is unavailable
5. **No Fabrication**: Prompts instruct the model to admit when it lacks information

## Permissions

AURA uses runtime permissions and only requests access when features are used:

| Permission | Purpose | When Requested | Required |
|------------|---------|----------------|----------|
| `RECORD_AUDIO` | Voice recognition and transcription | On voice screen access | For voice features |
| `READ_CALENDAR` | Retrieve calendar events for briefings | When calendar intent detected | Optional |
| `WRITE_CALENDAR` | Create/modify calendar events | When creating events | Optional |
| `READ_CONTACTS` | Search and retrieve contact information | When contact intent detected | Optional |
| `CALL_PHONE` | Initiate phone calls via AI | When call action requested | Optional |

**Privacy Note**: All permissions are optional except `RECORD_AUDIO` (only required for voice features). The app functions without any permissions granted, but capabilities will be limited.

## Performance & Optimization

### Resource Management

- **Lazy Loading**: Conversation history loaded on-demand
- **StateFlow**: Efficient reactive state updates, only recomposing changed UI
- **Model Lifecycle**: AI models loaded/unloaded based on usage
- **Canvas Optimization**: Voice orb uses efficient drawing with minimal recomposition
- **Battery Awareness**: Voice recognition stops automatically on inactivity

### Expected Performance

| Metric | Target | Notes |
|--------|--------|-------|
| Cold Start | < 2 seconds | App launch to interactive |
| Voice Recognition | < 500ms | Speech-to-text latency |
| AI Response (first token) | 1-3 seconds | Depends on model size |
| AI Response (streaming) | Real-time | Token-by-token generation |
| Memory Usage | ~200MB + model | Base app + loaded model |
| UI Frame Rate | 60 FPS | Smooth animations and scrolling |

## Privacy & Security

### Privacy-First Architecture

AURA is designed with privacy as a core principle:

1. **Local Processing**: All AI inference runs on-device using RunAnywhere SDK
2. **No Cloud Communication**: Zero network calls for AI functionality
3. **Data Locality**: Conversations stored locally, never transmitted
4. **Permission Control**: Granular runtime permissions with clear explanations
5. **Minimal Data Collection**: Only accesses data explicitly needed for requested tasks

### Security Considerations

- **Runtime Permissions**: Android's permission system prevents unauthorized access
- **Storage**: Local conversation history (consider encryption for sensitive data)
- **Input Validation**: User inputs sanitized before processing
- **Error Isolation**: Component failures don't expose data or crash the app
- **Model Integrity**: AI models bundled as AAR libraries, verified by Android package manager

### Data Flow

```
User Input → [Device Only]
    ↓
Intent Detection (Local) → Context Gathering (Local APIs)
    ↓
AI Model Inference (On-Device, No Network)
    ↓
Response + Actions (Local)
```

**No data leaves the device during normal operation.**

## Development Guide

### Building from Source

```bash
# Clone repository
git clone https://github.com/RunanywhereAI/Hackss.git
cd Hackss

# Build debug APK
./gradlew assembleDebug

# Build release APK (requires signing configuration)
./gradlew assembleRelease

# Install on connected device
./gradlew installDebug

# Run tests
./gradlew test
```

### Project Dependencies

Key dependencies are defined in `gradle/libs.versions.toml`:

- Jetpack Compose (UI toolkit)
- Material 3 (design system)
- ViewModel & StateFlow (state management)
- RunAnywhere SDK (AI runtime, located in `app/libs/`)

### Extending AURA

#### Adding New Intents

1. Define intent patterns in `ChatViewModel.detectIntent()`
2. Implement context gathering for the new intent
3. Create specialized prompt templates
4. Handle system actions if needed

Example:
```kotlin
fun detectIntent(query: String): Intent {
    return when {
        query.contains("email", ignoreCase = true) -> Intent.EMAIL
        // Add your intent here
        else -> Intent.GENERAL
    }
}
```

#### Adding New UI Screens

1. Create a new Composable in `ui/screens/`
2. Add navigation route in `MainActivity`
3. Integrate with `ChatViewModel` for state

#### Customizing AI Behavior

- Modify system prompts in `ChatViewModel` to adjust AI personality
- Update anti-hallucination instructions in prompt templates
- Adjust streaming parameters for response generation

## Contributing

Contributions are welcome! Here's how to get involved:

### Reporting Issues

When reporting bugs, include:
- Device model and Android version
- Steps to reproduce the issue
- Expected vs. actual behavior
- Relevant logs (use `adb logcat`)
- Screenshots if applicable

### Suggesting Features

For feature requests, provide:
- Clear description of the feature
- Use case and expected behavior
- Privacy implications (if any)
- Suggested implementation approach

### Pull Request Process

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/your-feature`)
3. Make your changes following the existing code style
4. Test thoroughly on multiple Android versions/devices
5. Commit with clear messages (`git commit -m "Add feature: description"`)
6. Push to your fork (`git push origin feature/your-feature`)
7. Open a Pull Request with detailed description

### Code Style Guidelines

- Follow Kotlin coding conventions
- Use meaningful variable/function names
- Add comments for complex logic
- Keep functions focused and small
- Use Compose best practices for UI code

## Known Limitations

- **Model Size**: AI models can be large (500MB - 2GB), requiring significant storage
- **Performance**: Inference speed depends on device hardware (newer devices perform better)
- **Language Support**: Speech recognition quality varies by language
- **Android Version**: Some features may not work on older Android versions
- **Battery Usage**: Continuous voice recognition can drain battery

## Troubleshooting

### Common Issues

**App crashes on launch**
- Check minimum SDK version (API 24+)
- Verify RunAnywhere SDK libraries are present in `app/libs/`
- Clear app data and cache

**Voice recognition not working**
- Ensure `RECORD_AUDIO` permission is granted
- Check device microphone functionality
- Verify Google Speech Services is installed (required by SpeechRecognizer)

**AI model fails to download**
- Check device storage space
- Verify network connectivity
- Retry download from home screen

**Slow AI responses**
- Model size may be too large for device
- Try a smaller model variant
- Close background apps to free memory

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## Acknowledgments

- **RunAnywhere SDK** - Local AI model execution framework
- **Android Jetpack** - Modern Android development components
- **Material Design** - UI design system
- **Kotlin Community** - Language and ecosystem support

---

**Project Status**: Active Development (v1.3-beta)

For questions or support, open an issue on GitHub.
