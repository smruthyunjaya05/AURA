package com.runanywhere.startup_hackathon20.ui.screens

import android.Manifest
import android.content.Intent
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import android.os.Bundle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*

/**
 * AURA Voice Interaction Screen with dynamic voice-responsive orb
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceInteractionScreen(
    onClose: () -> Unit,
    onVoiceInput: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isListening by remember { mutableStateOf(false) }
    var transcribedText by remember { mutableStateOf("") }
    var hasPermission by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var audioLevel by remember { mutableStateOf(0f) } // For voice reactive animation
    
    // Speech recognizer
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    
    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasPermission = isGranted
        if (!isGranted) {
            showError = true
            errorMessage = "Microphone permission is required for voice input"
        }
    }
    
    // Check permission on launch
    LaunchedEffect(Unit) {
        hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    
    // Initialize speech recognizer
    LaunchedEffect(hasPermission) {
        if (hasPermission && SpeechRecognizer.isRecognitionAvailable(context)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
        }
    }
    
    // Cleanup
    DisposableEffect(Unit) {
        onDispose {
            speechRecognizer?.destroy()
        }
    }

    fun startListening() {
        if (!hasPermission || speechRecognizer == null) {
            showError = true
            errorMessage = "Microphone permission required"
            return
        }
        
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                showError = false
            }
            
            override fun onBeginningOfSpeech() {
                isListening = true
            }
            
            override fun onRmsChanged(rmsdB: Float) {
                // Convert rmsdB to audioLevel (0f to 1f)
                audioLevel = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            }
            
            override fun onBufferReceived(buffer: ByteArray?) {}
            
            override fun onEndOfSpeech() {
                isListening = false
                audioLevel = 0f
            }
            
            override fun onError(error: Int) {
                isListening = false
                audioLevel = 0f
                showError = true
                errorMessage = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                    SpeechRecognizer.ERROR_CLIENT -> "Client side error"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
                    SpeechRecognizer.ERROR_NETWORK -> "Network error"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech input detected"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognition service busy"
                    SpeechRecognizer.ERROR_SERVER -> "Server error"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input"
                    else -> "Speech recognition error"
                }
                transcribedText = ""
            }
            
            override fun onResults(results: Bundle?) {
                isListening = false
                audioLevel = 0f
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val result = matches[0]
                    transcribedText = result
                    // Send result and close after a brief delay
                    kotlinx.coroutines.GlobalScope.launch {
                        delay(1500)
                        onVoiceInput(result)
                    }
                }
            }
            
            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    transcribedText = matches[0]
                }
            }
            
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        
        speechRecognizer?.startListening(intent)
    }
    
    fun stopListening() {
        speechRecognizer?.stopListening()
        isListening = false
        audioLevel = 0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF2A2A2A), // Dark center
                        Color(0xFF1A1A1A), // Darker edges
                        Color(0xFF0F0F0F)  // Darkest corners
                    ),
                    radius = 800f
                )
            )
    ) {
        // Main content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top area with close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Center area with orb and status
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Spacer(modifier = Modifier.height(60.dp))

                // Dynamic Voice Orb with animated waves
                DynamicVoiceOrb(
                    isListening = isListening,
                    audioLevel = audioLevel,
                    modifier = Modifier.size(280.dp)
                )

                Spacer(modifier = Modifier.height(40.dp))

                // Status text
                Text(
                    text = when {
                        showError -> "Error"
                        isListening -> "AURA is listening"
                        transcribedText.isNotEmpty() && !transcribedText.contains("Listening") -> "Got it!"
                        !hasPermission -> "Permission required"
                        else -> "Tap to speak with AURA"
                    },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Transcribed text area
                if (transcribedText.isNotEmpty() && !showError && !transcribedText.contains("Listening")) {
                    Text(
                        text = transcribedText,
                        fontSize = 18.sp,
                        color = Color.White.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                        lineHeight = 24.sp,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                } else if (showError) {
                    Text(
                        text = errorMessage,
                        fontSize = 16.sp,
                        color = Color(0xFFFF6B6B),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                }
            }

            // Bottom control area
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left button (placeholder)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            Color.White.copy(alpha = 0.1f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Center microphone button
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(
                            brush = if (isListening) {
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFFFFD86B),
                                        Color(0xFFD4AF37)
                                    )
                                )
                            } else {
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFFFFD86B).copy(alpha = 0.3f),
                                        Color(0xFFD4AF37).copy(alpha = 0.2f)
                                    )
                                )
                            },
                            CircleShape
                        )
                        .clickable(enabled = hasPermission) {
                            if (isListening) {
                                stopListening()
                            } else {
                                startListening()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "MIC",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isListening) Color.Black else Color.White.copy(alpha = 0.7f)
                    )
                }

                // Right button (stop/close)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            if (isListening) Color(0xFFFF6B6B).copy(alpha = 0.8f) else Color.White.copy(
                                alpha = 0.1f
                            ),
                            CircleShape
                        )
                        .clickable {
                            if (isListening) {
                                stopListening()
                            } else {
                                onClose()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.PlayArrow else Icons.Default.Close,
                        contentDescription = if (isListening) "Stop" else "Close",
                        tint = if (isListening) Color.White else Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        // Permission request overlay
        if (!hasPermission && showError) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.8f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF2D2D2D)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Microphone Permission Required",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Text(
                            text = "AURA needs microphone access to listen to your voice commands",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center
                        )
                        
                        Spacer(modifier = Modifier.height(20.dp))
                        
                        Button(
                            onClick = {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFD86B)
                            ),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Text(
                                text = "Grant Permission",
                                color = Color.Black,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dynamic Voice Orb with animated waves that respond to voice input
 */
@Composable
fun DynamicVoiceOrb(
    isListening: Boolean,
    audioLevel: Float,
    modifier: Modifier = Modifier
) {
    // Animation states
    val infiniteTransition = rememberInfiniteTransition(label = "orb_animation")
    
    // Rotation animation
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )
    
    // Pulse animation based on listening state
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.1f else 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    
    Canvas(
        modifier = modifier
    ) {
        val center = Offset(size.width / 2, size.height / 2)
        val baseRadius = size.minDimension / 4
        
        // Draw multiple wave layers that respond to voice
        if (isListening) {
            // Voice-reactive waves
            val waveCount = 5
            for (i in 0 until waveCount) {
                val waveRadius = baseRadius + (baseRadius * 0.3f * i) + (audioLevel * 50f * (i + 1))
                val alpha = (0.3f - (i * 0.05f)) * (if (audioLevel > 0.1f) 1f else 0.5f)
                
                drawCircle(
                    color = Color(0xFFFFD86B).copy(alpha = alpha),
                    radius = waveRadius * pulseScale,
                    center = center
                )
            }
        }
        
        // Main orb with animated waves inside
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFD86B).copy(alpha = 0.9f),
                    Color(0xFFD4AF37).copy(alpha = 0.7f),
                    Color(0xFFB8860B).copy(alpha = 0.5f)
                ),
                radius = baseRadius * 1.5f
            ),
            radius = baseRadius * pulseScale,
            center = center
        )
        
        // Inner animated waves
        if (isListening) {
            drawWaveforms(
                center = center,
                radius = baseRadius * 0.8f,
                audioLevel = audioLevel,
                rotation = rotation
            )
        }
        
        // Core orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFD86B),
                    Color(0xFFD4AF37)
                ),
                radius = baseRadius * 0.6f
            ),
            radius = baseRadius * 0.6f * pulseScale,
            center = center
        )
    }
}

/**
 * Draw animated waveforms inside the orb
 */
private fun DrawScope.drawWaveforms(
    center: Offset,
    radius: Float,
    audioLevel: Float,
    rotation: Float
) {
    val waveCount = 3
    
    for (i in 0 until waveCount) {
        val path = Path()
        val waveRadius = radius * (0.3f + i * 0.2f)
        val amplitude = (audioLevel * 30f + 10f) * (1f - i * 0.2f)
        val frequency = 4f + i * 2f
        val phaseShift = rotation * (i + 1) * 0.01f
        
        // Create wave path
        for (angle in 0..360 step 2) {
            val radian = Math.toRadians(angle.toDouble()).toFloat()
            val wave = sin(radian * frequency + phaseShift) * amplitude
            val x = center.x + cos(radian) * (waveRadius + wave)
            val y = center.y + sin(radian) * (waveRadius + wave)
            
            if (angle == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }
        path.close()
        
        val alpha = 0.3f - (i * 0.1f)
        drawPath(
            path = path,
            color = Color.White.copy(alpha = alpha),
            style = Stroke(width = 2.dp.toPx())
        )
    }
}