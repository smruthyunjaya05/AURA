package com.runanywhere.startup_hackathon20.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.runanywhere.startup_hackathon20.ui.theme.*
import kotlin.math.*

/**
 * AURA Golden Orb - PRD Section 16.1
 * Floating gradient sphere with golden theme colors and soft glow effect
 */
@Composable
fun GoldenOrb(
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 200.dp,
    isAnimated: Boolean = true
) {
    val density = LocalDensity.current

    // Breathing animation - gentle scale pulsing
    val breathingAnimation by animateFloatAsState(
        targetValue = if (isAnimated) 1.05f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathing"
    )

    // Slow rotation animation
    val rotation by animateFloatAsState(
        targetValue = if (isAnimated) 360f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    Box(modifier = modifier.size(size * 1.4f)) { // Extra space for glow
        Canvas(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = breathingAnimation
                    scaleY = breathingAnimation
                    rotationZ = rotation
                }
        ) {
            drawGoldenOrb(this.size.minDimension / 2f)
        }
    }
}

/**
 * Draws the golden orb with gradient and glow effects
 */
private fun DrawScope.drawGoldenOrb(radius: Float) {
    val center = Offset(size.width / 2, size.height / 2)

    // Outer glow (halo effect) - PRD Section 17.4 glass card spec
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to GlowOverlay.copy(alpha = 0.4f),  // Light gold glow
            0.7f to GlowOverlay.copy(alpha = 0.2f),
            1.0f to Color.Transparent,
            center = center,
            radius = radius * 1.6f
        ),
        radius = radius * 1.6f,
        center = center,
        blendMode = BlendMode.Screen  // Additive blending for glow
    )

    // Main orb gradient - PRD Section 17.5 golden gradient
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to Color(0xFFFFE082),      // Pale Gold core (lighter center)
            0.2f to GoldAuraLight,          // #FFD86B - Primary Golden
            0.5f to Color(0xFFFFC947),      // Deep Gold
            0.7f to DeepGold,               // #D4AF37 - Deep Gold
            0.85f to BurnishedGold,         // #B8860B - Burnished Gold edge
            1.0f to DarkGold.copy(alpha = 0.8f), // #8B6914 - Dark Gold shadow
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )

    // Inner highlight for depth
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to Color.White.copy(alpha = 0.3f),
            0.3f to Color.White.copy(alpha = 0.1f),
            1.0f to Color.Transparent,
            center = Offset(center.x - radius * 0.2f, center.y - radius * 0.2f),
            radius = radius * 0.4f
        ),
        radius = radius * 0.4f,
        center = Offset(center.x - radius * 0.2f, center.y - radius * 0.2f),
        blendMode = BlendMode.Overlay
    )

    // Subtle surface texture (optional - can be removed if too complex)
    for (i in 0..2) {
        val ringRadius = radius * (0.3f + i * 0.2f)
        drawCircle(
            color = Color.White.copy(alpha = 0.05f),
            radius = ringRadius,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

/**
 * AURA Orb States for different interaction modes
 */
enum class OrbState {
    IDLE,         // Gentle breathing
    LISTENING,    // Active pulsing
    PROCESSING,   // Faster rotation
    SPEAKING,     // Rhythmic pulsing
    ERROR         // Red-shifted colors
}

/**
 * Dynamic Golden Orb with different states - for voice interaction (PRD 16.1.1)
 */
@Composable
fun DynamicGoldenOrb(
    state: OrbState = OrbState.IDLE,
    audioLevel: Float = 0f, // 0.0 to 1.0 for audio reactivity
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 280.dp
) {
    val density = LocalDensity.current

    // State-based animations
    val scale by animateFloatAsState(
        targetValue = when (state) {
            OrbState.IDLE -> 1.0f + sin(System.currentTimeMillis() / 1500.0).toFloat() * 0.03f
            OrbState.LISTENING -> 0.95f + (audioLevel * 0.3f)  // React to audio
            OrbState.PROCESSING -> 1.1f
            OrbState.SPEAKING -> 1.0f + (audioLevel * 0.15f)
            OrbState.ERROR -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    val rotationSpeed = when (state) {
        OrbState.IDLE -> 20000L        // 20 seconds per rotation
        OrbState.LISTENING -> 10000L   // 10 seconds per rotation
        OrbState.PROCESSING -> 2000L   // 2 seconds per rotation
        OrbState.SPEAKING -> 8000L     // 8 seconds per rotation
        OrbState.ERROR -> 0L           // No rotation
    }

    val rotation by animateFloatAsState(
        targetValue = if (rotationSpeed > 0) 360f else 0f,
        animationSpec = if (rotationSpeed > 0) infiniteRepeatable(
            animation = tween(rotationSpeed.toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ) else tween(0),
        label = "rotation"
    )

    Box(modifier = modifier.size(size * 1.4f)) { // Extra space for glow
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationZ = rotation
                }
        ) {
            val orbRadius = (size.toPx() / 2f) * 0.7f // 70% of available space
            drawDynamicGoldenOrb(orbRadius, state, audioLevel)
        }
    }
}

/**
 * Draws the dynamic golden orb with state-based effects
 */
private fun DrawScope.drawDynamicGoldenOrb(radius: Float, state: OrbState, audioLevel: Float) {
    val center = Offset(size.width / 2, size.height / 2)

    // State-based color adjustments
    val coreColor = when (state) {
        OrbState.ERROR -> Color(0xFFFF6B47) // Red-shifted for errors
        else -> Color(0xFFFFE082) // Standard pale gold
    }

    val primaryColor = when (state) {
        OrbState.ERROR -> Color(0xFFD44A37) // Red-shifted
        else -> GoldAuraLight
    }

    // Enhanced glow for active states
    val glowIntensity = when (state) {
        OrbState.LISTENING -> 0.6f + (audioLevel * 0.4f)
        OrbState.PROCESSING -> 0.8f
        OrbState.SPEAKING -> 0.5f + (audioLevel * 0.3f)
        else -> 0.4f
    }

    // Outer glow with dynamic intensity
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to GlowOverlay.copy(alpha = glowIntensity),
            0.7f to GlowOverlay.copy(alpha = glowIntensity * 0.5f),
            1.0f to Color.Transparent,
            center = center,
            radius = radius * 1.8f
        ),
        radius = radius * 1.8f,
        center = center,
        blendMode = BlendMode.Screen
    )

    // Main orb with state colors
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to coreColor,
            0.2f to primaryColor,
            0.5f to Color(0xFFFFC947),
            0.7f to DeepGold,
            0.85f to BurnishedGold,
            1.0f to DarkGold.copy(alpha = 0.8f),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )

    // Audio-reactive ripples for listening state
    if (state == OrbState.LISTENING && audioLevel > 0.1f) {
        val rippleCount = (audioLevel * 3).toInt() + 1
        repeat(rippleCount) { i ->
            val ripplePhase = (System.currentTimeMillis() / 300.0 + i * 0.3) % 1.0
            val rippleRadius = radius * (0.5f + ripplePhase.toFloat() * 0.5f)
            val rippleAlpha = (1f - ripplePhase.toFloat()) * 0.3f

            drawCircle(
                color = GoldAuraLight.copy(alpha = rippleAlpha),
                radius = rippleRadius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }

    // Inner highlight
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to Color.White.copy(alpha = 0.4f),
            0.3f to Color.White.copy(alpha = 0.15f),
            1.0f to Color.Transparent,
            center = Offset(center.x - radius * 0.2f, center.y - radius * 0.2f),
            radius = radius * 0.4f
        ),
        radius = radius * 0.4f,
        center = Offset(center.x - radius * 0.2f, center.y - radius * 0.2f),
        blendMode = BlendMode.Overlay
    )
}