package com.example.game.ui

import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.ControllerState

/**
 * Handles cross-platform controls:
 * 1. Physical Keyboard support (WASD / Arrows / Space / Shift / Z / X / P / Esc / R)
 * 2. Mobile Touch Screen overlay with tactile D-Pad and Action buttons (A & B)
 */
@Composable
fun ControlsOverlay(
    controllerState: ControllerState,
    onFireballClick: () -> Unit,
    showTouchControls: Boolean,
    touchOpacity: Float,
    modifier: Modifier = Modifier
) {
    if (!showTouchControls) return

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Left Side: Ergonomic Virtual D-Pad
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 12.dp, start = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left Button
            TouchButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                text = "◄",
                isPressed = controllerState.left,
                onStateChange = { controllerState.left = it },
                size = 62.dp,
                color = Color(0xFF2C3E50),
                opacity = touchOpacity,
                testTag = "btn_left"
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Down / Crouch Button
                TouchButton(
                    icon = Icons.Default.ArrowDownward,
                    text = "▼",
                    isPressed = controllerState.down,
                    onStateChange = { controllerState.down = it },
                    size = 56.dp,
                    color = Color(0xFF2C3E50),
                    opacity = touchOpacity,
                    testTag = "btn_down"
                )
            }

            // Right Button
            TouchButton(
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                text = "►",
                isPressed = controllerState.right,
                onStateChange = { controllerState.right = it },
                size = 62.dp,
                color = Color(0xFF2C3E50),
                opacity = touchOpacity,
                testTag = "btn_right"
            )
        }

        // Right Side: Retro Dual Action Buttons (B & A)
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 14.dp, end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // B Button (Run / Dash / Fireball)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.offset(y = 12.dp)
            ) {
                TouchActionButton(
                    label = "B",
                    subLabel = "RUN/FIRE",
                    isPressed = controllerState.action,
                    onStateChange = { pressed ->
                        controllerState.action = pressed
                        if (pressed) onFireballClick()
                    },
                    size = 64.dp,
                    primaryColor = Color(0xFFE74C3C),
                    opacity = touchOpacity,
                    testTag = "btn_b"
                )
            }

            // A Button (Jump)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.offset(y = (-8).dp)
            ) {
                TouchActionButton(
                    label = "A",
                    subLabel = "JUMP",
                    isPressed = controllerState.jumpHeld,
                    onStateChange = { pressed ->
                        controllerState.jumpHeld = pressed
                        if (pressed) {
                            controllerState.jump = true
                        }
                    },
                    size = 72.dp,
                    primaryColor = Color(0xFF27AE60),
                    opacity = touchOpacity,
                    testTag = "btn_a"
                )
            }
        }
    }
}

@Composable
private fun TouchButton(
    icon: ImageVector,
    text: String,
    isPressed: Boolean,
    onStateChange: (Boolean) -> Unit,
    size: androidx.compose.ui.unit.Dp,
    color: Color,
    opacity: Float,
    testTag: String
) {
    val activeColor = if (isPressed) Color(0xFF3498DB) else color
    val elevation = if (isPressed) 1.dp else 4.dp

    Box(
        modifier = Modifier
            .size(size)
            .shadow(elevation, CircleShape)
            .clip(CircleShape)
            .background(activeColor.copy(alpha = opacity))
            .border(2.dp, Color.White.copy(alpha = 0.5f * opacity), CircleShape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onStateChange(true)
                        tryAwaitRelease()
                        onStateChange(false)
                    }
                )
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = Color.White,
            modifier = Modifier.size(size * 0.55f)
        )
    }
}

@Composable
private fun TouchActionButton(
    label: String,
    subLabel: String,
    isPressed: Boolean,
    onStateChange: (Boolean) -> Unit,
    size: androidx.compose.ui.unit.Dp,
    primaryColor: Color,
    opacity: Float,
    testTag: String
) {
    val activeColor = if (isPressed) Color.White else primaryColor
    val textColor = if (isPressed) primaryColor else Color.White
    val elevation = if (isPressed) 1.dp else 6.dp

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(size)
                .shadow(elevation, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            activeColor.copy(alpha = opacity),
                            activeColor.copy(alpha = opacity * 0.85f)
                        )
                    )
                )
                .border(2.5.dp, Color.White.copy(alpha = 0.7f * opacity), CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            onStateChange(true)
                            tryAwaitRelease()
                            onStateChange(false)
                        }
                    )
                }
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = (size.value * 0.4f).sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = textColor
            )
        }
        Text(
            text = subLabel,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.8f * opacity),
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

/**
 * Intercepts keyboard events for seamless Desktop / Chromebook / Gamepad playing.
 */
fun handleKeyEvent(
    keyEvent: androidx.compose.ui.input.key.KeyEvent,
    controllerState: ControllerState,
    onFireball: () -> Unit,
    onPauseToggle: () -> Unit,
    onRestart: () -> Unit
): Boolean {
    val isDown = keyEvent.type == KeyEventType.KeyDown
    val isUp = keyEvent.type == KeyEventType.KeyUp

    when (keyEvent.key) {
        Key.DirectionLeft, Key.A -> {
            if (isDown) controllerState.left = true
            if (isUp) controllerState.left = false
            return true
        }
        Key.DirectionRight, Key.D -> {
            if (isDown) controllerState.right = true
            if (isUp) controllerState.right = false
            return true
        }
        Key.DirectionDown, Key.S -> {
            if (isDown) controllerState.down = true
            if (isUp) controllerState.down = false
            return true
        }
        Key.DirectionUp, Key.W, Key.Spacebar, Key.Z, Key.K -> {
            if (isDown) {
                if (!controllerState.jumpHeld) {
                    controllerState.jump = true
                }
                controllerState.jumpHeld = true
            }
            if (isUp) {
                controllerState.jumpHeld = false
            }
            return true
        }
        Key.ShiftLeft, Key.ShiftRight, Key.X, Key.J -> {
            if (isDown) {
                if (!controllerState.action) {
                    onFireball()
                }
                controllerState.action = true
            }
            if (isUp) {
                controllerState.action = false
            }
            return true
        }
        Key.P, Key.Escape -> {
            if (isDown) {
                onPauseToggle()
            }
            return true
        }
        Key.R -> {
            if (isDown) {
                onRestart()
            }
            return true
        }
    }
    return false
}
