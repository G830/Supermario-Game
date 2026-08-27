package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.audio.SoundEngine
import com.example.game.engine.GamePhysics
import com.example.game.model.*
import com.example.game.renderer.RetroPixelRenderer
import com.example.game.storage.GameStorage
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.min

@Composable
fun GameScreen(
    initialLevel: Level,
    onBackToMenu: () -> Unit,
    onNextStage: (Int, Int) -> Unit
) {
    val physics = remember { GamePhysics(initialLevel) }
    val controllerState = remember { ControllerState() }
    val focusRequester = remember { FocusRequester() }

    var cameraX by remember { mutableFloatStateOf(0f) }
    var cameraY by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var showPauseMenu by remember { mutableStateOf(false) }
    var showVictoryDialog by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(SoundEngine.isMuted()) }

    val showTouchControls = remember { GameStorage.isShowTouchControls() }
    val touchOpacity = remember { GameStorage.getTouchOpacity() }

    // Start Stage BGM
    LaunchedEffect(initialLevel) {
        physics.resetLevel(initialLevel)
        val themeStr = when (initialLevel.theme) {
            LevelTheme.UNDERGROUND -> "underground"
            LevelTheme.CASTLE -> "castle"
            else -> "overworld"
        }
        SoundEngine.startBgm(themeStr)
    }

    DisposableEffect(Unit) {
        onDispose {
            SoundEngine.stopBgm()
        }
    }

    // Request Focus for physical keyboard input (Desktop / Chromebook / Gamepad)
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    // Main 60 FPS Game Loop
    LaunchedEffect(showPauseMenu) {
        var lastTime = System.nanoTime()
        while (true) {
            withFrameNanos { now ->
                val dt = ((now - lastTime) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastTime = now

                if (!showPauseMenu) {
                    physics.update(controllerState, dt)

                    // Reset one-shot jump trigger
                    if (controllerState.jump) {
                        controllerState.jump = false
                    }

                    // Check stage clear finish
                    if (physics.gameMode == GameMode.STAGE_CLEAR && physics.stageClearTimer > 4.5f && !showVictoryDialog) {
                        showVictoryDialog = true
                        GameStorage.saveScoreIfHigh(physics.score)
                        GameStorage.unlockStage(physics.level.world, physics.level.stage + 1)
                    }

                    // Check game over
                    if (physics.gameMode == GameMode.GAME_OVER) {
                        GameStorage.saveScoreIfHigh(physics.score)
                    }

                    // Smooth Camera Following Mario
                    val targetCameraX = (physics.player.x - 120f).coerceAtLeast(0f)
                        .coerceAtMost((physics.level.widthInTiles * LevelData.TILE_SIZE - 260f).coerceAtLeast(0f))
                    cameraX += (targetCameraX - cameraX) * 0.12f

                    frameTick++
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { keyEvent ->
                handleKeyEvent(
                    keyEvent = keyEvent,
                    controllerState = controllerState,
                    onFireball = { physics.triggerFireball() },
                    onPauseToggle = { showPauseMenu = !showPauseMenu },
                    onRestart = {
                        physics.resetLevel(physics.level)
                        showPauseMenu = false
                    }
                )
            }
    ) {
        // Game Canvas Viewport
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val viewportWidth = constraints.maxWidth.toFloat()
            val viewportHeight = constraints.maxHeight.toFloat()
            val baseGameHeight = LevelData.LEVEL_HEIGHT * LevelData.TILE_SIZE // 240px
            val scale = (viewportHeight / baseGameHeight).coerceAtLeast(1.5f)

            Canvas(modifier = Modifier.fillMaxSize()) {
                // Trigger recomposition each frame
                val currentFrame = frameTick

                RetroPixelRenderer.renderGame(
                    drawScope = this,
                    physics = physics,
                    cameraX = cameraX,
                    cameraY = cameraY,
                    scale = scale,
                    viewportWidth = viewportWidth,
                    viewportHeight = viewportHeight
                )
            }
        }

        // Top Retro HUD (Score, Coins, World, Time, Lives)
        RetroHudOverlay(
            physics = physics,
            onPauseClick = { showPauseMenu = true },
            onMuteClick = { isMuted = SoundEngine.toggleMute() },
            isMuted = isMuted,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        // Cross-Platform Controls Overlay (Virtual Touch controls for mobile)
        ControlsOverlay(
            controllerState = controllerState,
            onFireballClick = { physics.triggerFireball() },
            showTouchControls = showTouchControls,
            touchOpacity = touchOpacity,
            modifier = Modifier.fillMaxSize()
        )

        // Desktop Keyboard Shortcut Hint bar (Subtle at top center)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.Black.copy(alpha = 0.5f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 42.dp)
        ) {
            Text(
                text = "⌨ PC: WASD / Arrows = Move | Space/Z = Jump | Shift/X = Sprint | P = Pause",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.75f),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }

        // Pause Menu Dialog
        if (showPauseMenu) {
            PauseMenuDialog(
                onResume = { showPauseMenu = false },
                onRestart = {
                    physics.resetLevel(physics.level)
                    showPauseMenu = false
                },
                onExitToMenu = onBackToMenu,
                isMuted = isMuted,
                onToggleMute = { isMuted = SoundEngine.toggleMute() }
            )
        }

        // Stage Clear Victory Modal
        if (showVictoryDialog) {
            StageClearDialog(
                world = physics.level.world,
                stage = physics.level.stage,
                score = physics.score,
                coins = physics.coins,
                onNext = {
                    showVictoryDialog = false
                    onNextStage(physics.level.world, physics.level.stage + 1)
                },
                onMenu = onBackToMenu
            )
        }

        // Game Over Modal
        if (physics.gameMode == GameMode.GAME_OVER) {
            GameOverDialog(
                score = physics.score,
                highScore = GameStorage.getHighScore(),
                onRetry = {
                    physics.lives = 3
                    physics.score = 0
                    physics.resetLevel(physics.level)
                },
                onMenu = onBackToMenu
            )
        }
    }
}

@Composable
private fun RetroHudOverlay(
    physics: GamePhysics,
    onPauseClick: () -> Unit,
    onMuteClick: () -> Unit,
    isMuted: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // MARIO & SCORE
        Column {
            Text("MARIO", fontSize = 11.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace, color = Color.White)
            Text(
                text = String.format("%06d", physics.score),
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = Color.White
            )
        }

        // COINS
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = Color(0xFFF1C40F), modifier = Modifier.size(12.dp)) {}
            Spacer(Modifier.width(4.dp))
            Text(
                text = "×" + String.format("%02d", physics.coins),
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFFF1C40F)
            )
        }

        // WORLD
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("WORLD", fontSize = 11.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace, color = Color.White)
            Text(
                text = "${physics.level.world}-${physics.level.stage}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = Color.White
            )
        }

        // TIME
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("TIME", fontSize = 11.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace, color = Color.White)
            Text(
                text = String.format("%03d", physics.timeLeft.toInt()),
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = if (physics.timeLeft < 50) Color.Red else Color.White
            )
        }

        // LIVES & Quick buttons
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "♥ ×${physics.lives}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFFE74C3C)
            )

            IconButton(
                onClick = onMuteClick,
                modifier = Modifier.size(32.dp).testTag("btn_hud_mute")
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Mute",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onPauseClick,
                modifier = Modifier.size(32.dp).testTag("btn_hud_pause")
            ) {
                Icon(
                    imageVector = Icons.Default.Pause,
                    contentDescription = "Pause",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun PauseMenuDialog(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit,
    isMuted: Boolean,
    onToggleMute: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onResume,
        title = {
            Text(
                text = "GAME PAUSED",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF27AE60)),
                    modifier = Modifier.fillMaxWidth().testTag("btn_resume")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("RESUME")
                }

                FilledTonalButton(
                    onClick = onRestart,
                    modifier = Modifier.fillMaxWidth().testTag("btn_restart")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("RESTART STAGE")
                }

                OutlinedButton(
                    onClick = onToggleMute,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isMuted) "UNMUTE AUDIO" else "MUTE AUDIO")
                }

                OutlinedButton(
                    onClick = onExitToMenu,
                    modifier = Modifier.fillMaxWidth().testTag("btn_exit_menu")
                ) {
                    Icon(Icons.Default.Home, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("STAGE SELECT")
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun StageClearDialog(
    world: Int,
    stage: Int,
    score: Int,
    coins: Int,
    onNext: () -> Unit,
    onMenu: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Surface(shape = CircleShape, color = Color(0xFFF1C40F), modifier = Modifier.size(54.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color.Black, modifier = Modifier.size(32.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "STAGE CLEAR!",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                    color = Color(0xFF27AE60)
                )
                Text(
                    text = "World $world-$stage Completed",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Score:", fontWeight = FontWeight.Bold)
                        Text(String.format("%06d", score), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, color = Color(0xFFE67E22))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Coins Gathered:", fontWeight = FontWeight.Bold)
                        Text("×$coins", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, color = Color(0xFFF1C40F))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onNext,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF27AE60)),
                modifier = Modifier.testTag("btn_next_stage")
            ) {
                Text("NEXT STAGE ►")
            }
        },
        dismissButton = {
            TextButton(onClick = onMenu) {
                Text("STAGE SELECT")
            }
        }
    )
}

@Composable
private fun GameOverDialog(
    score: Int,
    highScore: Int,
    onRetry: () -> Unit,
    onMenu: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "GAME OVER",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 24.sp,
                    color = Color(0xFFE74C3C)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("FINAL SCORE: $score", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("BEST: $highScore", fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE74C3C)),
                modifier = Modifier.testTag("btn_retry")
            ) {
                Text("RETRY")
            }
        },
        dismissButton = {
            TextButton(onClick = onMenu) {
                Text("MENU")
            }
        }
    )
}
