package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.*
import com.example.game.storage.GameStorage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelEditorScreen(
    onPlayCustomLevel: (Level) -> Unit,
    onBackToMenu: () -> Unit
) {
    val editorWidth = 120
    val editorHeight = 15
    var selectedTileType by remember { mutableStateOf(TileType.BRICK) }
    var selectedEnemyType by remember { mutableStateOf<EnemyType?>(null) }
    var scrollOffsetX by remember { mutableFloatStateOf(0f) }

    // Grid state
    val tilesState = remember {
        val loaded = GameStorage.loadCustomLevel()
        if (loaded != null && loaded.tiles.size == editorHeight && loaded.tiles[0].size == editorWidth) {
            mutableStateOf(loaded.tiles)
        } else {
            val initial = Array(editorHeight) { IntArray(editorWidth) { TileType.AIR.id } }
            // Base ground
            for (x in 0 until editorWidth) {
                initial[13][x] = TileType.GROUND_TOP.id
                initial[14][x] = TileType.GROUND_SUB.id
            }
            // Flagpole at end
            initial[12][editorWidth - 8] = TileType.FLAGPOLE_BASE.id
            for (fy in 3..11) initial[fy][editorWidth - 8] = TileType.FLAGPOLE_POLE.id
            initial[2][editorWidth - 8] = TileType.FLAGPOLE_TOP.id
            mutableStateOf(initial)
        }
    }

    var enemiesList by remember { mutableStateOf(listOf<EnemySpawn>()) }
    var showSavedSnackbar by remember { mutableStateOf(false) }

    val paletteTiles = listOf(
        Pair("Ground", TileType.GROUND_TOP),
        Pair("Brick", TileType.BRICK),
        Pair("? Coin", TileType.QUESTION_COIN),
        Pair("? Shroom", TileType.QUESTION_MUSHROOM),
        Pair("? Fire", TileType.QUESTION_FIRE_FLOWER),
        Pair("? Star", TileType.QUESTION_STAR),
        Pair("Hard Block", TileType.HARD_BLOCK),
        Pair("Bridge", TileType.BRIDGE),
        Pair("Lava", TileType.LAVA_SURFACE),
        Pair("Eraser", TileType.AIR)
    )

    val paletteEnemies = listOf(
        Pair("Goomba", EnemyType.GOOMBA),
        Pair("Koopa (Green)", EnemyType.KOOPA_GREEN),
        Pair("Koopa (Red)", EnemyType.KOOPA_RED),
        Pair("Bowser Boss", EnemyType.BOWSER)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Level Builder Studio", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        AssistChip(
                            onClick = {},
                            label = { Text("Sandbox", fontSize = 11.sp) }
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackToMenu, modifier = Modifier.testTag("btn_editor_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Save Button
                    FilledTonalButton(
                        onClick = {
                            GameStorage.saveCustomLevel(tilesState.value)
                            showSavedSnackbar = true
                        },
                        modifier = Modifier.padding(end = 8.dp).testTag("btn_save_level")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save")
                    }

                    // Play / Test Button
                    Button(
                        onClick = {
                            val customLevel = Level(
                                world = 9,
                                stage = 1,
                                name = "Custom Sandbox",
                                widthInTiles = editorWidth,
                                heightInTiles = editorHeight,
                                theme = LevelTheme.OVERWORLD,
                                timeLimit = 300,
                                tiles = tilesState.value,
                                spawnX = 40f,
                                spawnY = 192f,
                                flagpoleTileX = editorWidth - 8,
                                castleTileX = editorWidth - 5,
                                initialEnemies = enemiesList
                            )
                            onPlayCustomLevel(customLevel)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF27AE60)),
                        modifier = Modifier.padding(end = 8.dp).testTag("btn_test_level")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Play Test")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text(
                        "Palette: Tap tile to select, then draw on the grid canvas above",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(paletteTiles) { (name, tile) ->
                            val isSelected = selectedTileType == tile && selectedEnemyType == null
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedTileType = tile
                                    selectedEnemyType = null
                                },
                                label = { Text(name, fontSize = 12.sp) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .background(
                                                when (tile) {
                                                    TileType.BRICK -> Color(0xFFB84418)
                                                    TileType.QUESTION_COIN, TileType.QUESTION_MUSHROOM -> Color(0xFFFCBC38)
                                                    TileType.GROUND_TOP -> Color(0xFF00A800)
                                                    TileType.HARD_BLOCK -> Color(0xFFC0A080)
                                                    TileType.LAVA_SURFACE -> Color(0xFFFF5722)
                                                    TileType.BRIDGE -> Color(0xFF884400)
                                                    else -> Color.Gray
                                                }
                                            )
                                    )
                                }
                            )
                        }

                        items(paletteEnemies) { (name, enemy) ->
                            val isSelected = selectedEnemyType == enemy
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedEnemyType = enemy
                                },
                                label = { Text(name, fontSize = 12.sp) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        tint = if (enemy == EnemyType.BOWSER) Color.Red else Color(0xFF00A800),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color(0xFF1E272E))
        ) {
            val tileSize = 28f

            // Canvas Grid
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(selectedTileType, selectedEnemyType) {
                        detectTapGestures { offset ->
                            val gridX = ((offset.x + scrollOffsetX) / tileSize).toInt()
                            val gridY = (offset.y / tileSize).toInt()

                            if (gridX in 0 until editorWidth && gridY in 0 until editorHeight) {
                                if (selectedEnemyType != null) {
                                    enemiesList = enemiesList + EnemySpawn(selectedEnemyType!!, gridX, gridY)
                                } else {
                                    val updated = tilesState.value.map { it.clone() }.toTypedArray()
                                    updated[gridY][gridX] = selectedTileType.id
                                    tilesState.value = updated
                                }
                            }
                        }
                    }
                    .pointerInput(selectedTileType) {
                        detectDragGestures { change, _ ->
                            val gridX = ((change.position.x + scrollOffsetX) / tileSize).toInt()
                            val gridY = (change.position.y / tileSize).toInt()

                            if (gridX in 0 until editorWidth && gridY in 0 until editorHeight && selectedEnemyType == null) {
                                val updated = tilesState.value.map { it.clone() }.toTypedArray()
                                updated[gridY][gridX] = selectedTileType.id
                                tilesState.value = updated
                            }
                        }
                    }
            ) {
                // Background Sky
                drawRect(color = Color(0xFF5C94FC), size = size)

                // Grid lines & Tiles
                val maxVisibleCols = (size.width / tileSize).toInt() + 2
                val startCol = (scrollOffsetX / tileSize).toInt().coerceAtLeast(0)
                val endCol = (startCol + maxVisibleCols).coerceAtMost(editorWidth)

                for (y in 0 until editorHeight) {
                    for (x in startCol until endCol) {
                        val tileId = tilesState.value[y][x]
                        val tile = TileType.fromId(tileId)
                        val drawX = x * tileSize - scrollOffsetX
                        val drawY = y * tileSize

                        // Tile fill
                        if (tile != TileType.AIR) {
                            val color = when (tile) {
                                TileType.GROUND_TOP -> Color(0xFF00A800)
                                TileType.GROUND_SUB -> Color(0xFFE45C10)
                                TileType.BRICK -> Color(0xFFB84418)
                                TileType.QUESTION_COIN, TileType.QUESTION_MUSHROOM, TileType.QUESTION_FIRE_FLOWER, TileType.QUESTION_STAR -> Color(0xFFFCBC38)
                                TileType.QUESTION_EMPTY -> Color(0xFF885418)
                                TileType.HARD_BLOCK -> Color(0xFFC0A080)
                                TileType.PIPE_TOP_LEFT, TileType.PIPE_BODY_LEFT -> Color(0xFF00A800)
                                TileType.PIPE_TOP_RIGHT, TileType.PIPE_BODY_RIGHT -> Color(0xFF006800)
                                TileType.FLAGPOLE_POLE, TileType.FLAGPOLE_BASE -> Color(0xFF00A800)
                                TileType.FLAGPOLE_TOP -> Color(0xFFFCBC38)
                                TileType.LAVA_SURFACE, TileType.LAVA_DEEP -> Color(0xFFFF5722)
                                TileType.BRIDGE -> Color(0xFF884400)
                                else -> Color.DarkGray
                            }
                            drawRect(color = color, topLeft = Offset(drawX, drawY), size = Size(tileSize, tileSize))
                        }

                        // Grid border
                        drawRect(
                            color = Color.White.copy(alpha = 0.15f),
                            topLeft = Offset(drawX, drawY),
                            size = Size(tileSize, tileSize),
                            style = Stroke(0.8f)
                        )
                    }
                }

                // Draw Enemies placed
                for (enemy in enemiesList) {
                    val ex = enemy.tileX * tileSize - scrollOffsetX
                    val ey = enemy.tileY * tileSize
                    drawCircle(
                        color = if (enemy.type == EnemyType.BOWSER) Color.Red else Color(0xFFB84418),
                        radius = tileSize * 0.4f,
                        center = Offset(ex + tileSize / 2, ey + tileSize / 2)
                    )
                }
            }

            // Scroll Slider overlay at top
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(8.dp)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(onClick = { scrollOffsetX = (scrollOffsetX - 200f).coerceAtLeast(0f) }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Scroll Left", tint = Color.White)
                }
                Text(
                    text = "Area: ${(scrollOffsetX / tileSize).toInt()} / $editorWidth",
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                IconButton(onClick = { scrollOffsetX = (scrollOffsetX + 200f).coerceAtMost(editorWidth * tileSize - 400f) }) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Scroll Right", tint = Color.White)
                }
            }

            if (showSavedSnackbar) {
                Snackbar(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                    action = {
                        TextButton(onClick = { showSavedSnackbar = false }) {
                            Text("OK", color = Color.Yellow)
                        }
                    }
                ) {
                    Text("Level layout successfully saved to storage!")
                }
            }
        }
    }
}
