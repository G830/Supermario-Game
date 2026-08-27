package com.example.game.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.audio.SoundEngine
import com.example.game.model.Level
import com.example.game.model.LevelData
import com.example.game.model.LevelTheme
import com.example.game.storage.GameStorage

data class StageInfo(
    val world: Int,
    val stage: Int,
    val title: String,
    val subtitle: String,
    val theme: LevelTheme,
    val icon: ImageVector,
    val primaryColor: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StageSelectScreen(
    onSelectStage: (Int, Int) -> Unit,
    onOpenEditor: () -> Unit,
    onPlayCustom: (Level) -> Unit
) {
    var showControlsDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(SoundEngine.isMuted()) }

    val stages = listOf(
        StageInfo(
            world = 1,
            stage = 1,
            title = "World 1-1",
            subtitle = "Grassland Plains & Mystery Pipes",
            theme = LevelTheme.OVERWORLD,
            icon = Icons.Default.Landscape,
            primaryColor = Color(0xFF27AE60)
        ),
        StageInfo(
            world = 1,
            stage = 2,
            title = "World 1-2",
            subtitle = "Subterranean Cavern & Piranhas",
            theme = LevelTheme.UNDERGROUND,
            icon = Icons.Default.Terrain,
            primaryColor = Color(0xFF2980B9)
        ),
        StageInfo(
            world = 1,
            stage = 3,
            title = "World 1-3",
            subtitle = "Athletic Mushroom Peaks",
            theme = LevelTheme.ATHLETIC,
            icon = Icons.Default.Cloud,
            primaryColor = Color(0xFF8E44AD)
        ),
        StageInfo(
            world = 1,
            stage = 4,
            title = "World 1-4",
            subtitle = "Bowser's Molten Keep (Boss Battle)",
            theme = LevelTheme.CASTLE,
            icon = Icons.Default.LocalFireDepartment,
            primaryColor = Color(0xFFC0392B)
        )
    )

    val highScore = remember { GameStorage.getHighScore() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFE74C3C),
                            modifier = Modifier.size(36.dp),
                            shadowElevation = 2.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("M", color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("SUPER PLUMBER", fontWeight = FontWeight.Black, fontSize = 17.sp, fontFamily = FontFamily.Monospace)
                            Text("Retro Cross-Platform Game", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                actions = {
                    // Audio toggle
                    IconButton(
                        onClick = {
                            isMuted = SoundEngine.toggleMute()
                        },
                        modifier = Modifier.testTag("btn_audio_toggle")
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Audio Mute Toggle"
                        )
                    }

                    // Controls Guide
                    IconButton(
                        onClick = { showControlsDialog = true },
                        modifier = Modifier.testTag("btn_controls_guide")
                    ) {
                        Icon(Icons.Default.SportsEsports, contentDescription = "Controls Guide")
                    }

                    // Settings
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier.testTag("btn_settings")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1E272E),
                            Color(0xFF0F1419)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // Top Stats Banner
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF2C3E50),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color(0xFFF1C40F), modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("HIGH SCORE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.7f))
                                Text(
                                    text = String.format("%06d", highScore),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFFF1C40F)
                                )
                            }
                        }

                        // Desktop / Mobile Ready badge
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF34495E)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Devices, contentDescription = null, tint = Color(0xFF2ECC71), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Mobile & PC", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }

                // Stage Selection Grid
                Text(
                    text = "SELECT STAGE",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(stages) { stage ->
                        StageCard(
                            stage = stage,
                            onClick = {
                                onSelectStage(stage.world, stage.stage)
                            }
                        )
                    }

                    // Level Builder Studio Card
                    item {
                        Card(
                            onClick = onOpenEditor,
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF34495E)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .testTag("card_level_builder")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFFE67E22),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Build, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    AssistChip(
                                        onClick = onOpenEditor,
                                        label = { Text("CREATE", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                    )
                                }
                                Column {
                                    Text("Level Builder", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                                    Text("Create & Test custom stages", fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f))
                                }
                            }
                        }
                    }
                }

                // Quick Play Button
                Button(
                    onClick = { onSelectStage(1, 1) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE74C3C)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(top = 4.dp)
                        .testTag("btn_play_start")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("START GAME (WORLD 1-1)", fontWeight = FontWeight.Black, fontSize = 15.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }

        // Controls Guide Dialog (Desktop & Mobile)
        if (showControlsDialog) {
            AlertDialog(
                onDismissRequest = { showControlsDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SportsEsports, contentDescription = null, tint = Color(0xFF3498DB))
                        Spacer(Modifier.width(8.dp))
                        Text("Controls Guide", fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Desktop controls section
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("💻 Desktop / Keyboard / Gamepad", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                                ControlRow("Move Left / Right", "A / D  or  ◄ / ►")
                                ControlRow("Crouch / Down Pipe", "S  or  ▼")
                                ControlRow("Jump (Hold for High Jump)", "SPACE / W / Z / K")
                                ControlRow("Sprint / Shoot Fireball", "SHIFT / X / J")
                                ControlRow("Pause Game", "P / ESC")
                                ControlRow("Restart Stage", "R")
                            }
                        }

                        // Mobile controls section
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("📱 Mobile Touch Screen", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                                ControlRow("Virtual D-Pad (Left)", "Thumb pad for Left/Right/Down")
                                ControlRow("A Button (Right)", "Tap to jump, hold for high leap")
                                ControlRow("B Button (Right)", "Hold to sprint, tap to throw fireball")
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { showControlsDialog = false }) {
                        Text("Got It!")
                    }
                }
            )
        }

        // Settings Dialog
        if (showSettingsDialog) {
            var showTouch by remember { mutableStateOf(GameStorage.isShowTouchControls()) }
            var opacity by remember { mutableFloatStateOf(GameStorage.getTouchOpacity()) }

            AlertDialog(
                onDismissRequest = { showSettingsDialog = false },
                title = { Text("Game Settings", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("On-Screen Touch Controls", fontWeight = FontWeight.Medium)
                                Text("Turn off if playing with PC keyboard", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = showTouch,
                                onCheckedChange = {
                                    showTouch = it
                                    GameStorage.setShowTouchControls(it)
                                }
                            )
                        }

                        if (showTouch) {
                            Column {
                                Text("Touch Controls Opacity: ${(opacity * 100).toInt()}%", fontWeight = FontWeight.Medium)
                                Slider(
                                    value = opacity,
                                    onValueChange = {
                                        opacity = it
                                        GameStorage.setTouchOpacity(it)
                                    },
                                    valueRange = 0.2f..1.0f
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { showSettingsDialog = false }) {
                        Text("Done")
                    }
                }
            )
        }
    }
}

@Composable
private fun StageCard(
    stage: StageInfo,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2C3E50)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .testTag("stage_card_${stage.world}_${stage.stage}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = stage.primaryColor,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(stage.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.3f)
                ) {
                    Text(
                        text = "PLAY",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2ECC71),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column {
                Text(
                    text = stage.title,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    fontFamily = FontFamily.Monospace,
                    color = Color.White
                )
                Text(
                    text = stage.subtitle,
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.7f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ControlRow(action: String, keys: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(action, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
        Text(keys, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
    }
}
