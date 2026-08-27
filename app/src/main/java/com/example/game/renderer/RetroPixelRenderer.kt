package com.example.game.renderer

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.engine.GamePhysics
import com.example.game.model.*
import kotlin.math.sin

object RetroPixelRenderer {

    // Palette
    val SkyBlue = Color(0xFF5C94FC)
    val CaveDark = Color(0xFF000000)
    val AthleticSky = Color(0xFF6B8CFF)
    val CastleDark = Color(0xFF000000)

    val GroundTopGreen = Color(0xFF00A800)
    val GroundBrown = Color(0xFFE45C10)
    val BrickRed = Color(0xFFB84418)
    val BrickBorder = Color(0xFF000000)
    val BrickHighlight = Color(0xFFFC9838)

    val QuestionGold = Color(0xFFFCBC38)
    val QuestionDark = Color(0xFFB84418)
    val QuestionEmpty = Color(0xFF885418)

    val PipeGreen = Color(0xFF00A800)
    val PipeLightGreen = Color(0xFF80D010)
    val PipeDarkGreen = Color(0xFF005800)

    val MarioRed = Color(0xFFE40058)
    val MarioBlue = Color(0xFF0044D8)
    val MarioSkin = Color(0xFFFCBC38)
    val MarioBrown = Color(0xFF884400)
    val FireWhite = Color(0xFFFFFFFF)

    val GoombaBrown = Color(0xFFB84418)
    val GoombaSkin = Color(0xFFFCBC38)
    val KoopaGreen = Color(0xFF00A800)
    val KoopaRed = Color(0xFFE40058)
    val KoopaYellow = Color(0xFFFCBC38)

    val LavaOrange = Color(0xFFFF5722)
    val LavaRed = Color(0xFFD50000)
    val LavaYellow = Color(0xFFFFEB3B)

    /**
     * Main Game Canvas Render Routine.
     */
    fun renderGame(
        drawScope: DrawScope,
        physics: GamePhysics,
        cameraX: Float,
        cameraY: Float,
        scale: Float,
        viewportWidth: Float,
        viewportHeight: Float
    ) {
        val theme = physics.level.theme

        // 1. Draw Background
        renderBackground(drawScope, theme, cameraX, viewportWidth, viewportHeight)

        // Draw Game World with Camera Translation & Scaling
        val tileSize = LevelData.TILE_SIZE * scale

        // 2. Draw World Tiles
        val startTileX = (cameraX / LevelData.TILE_SIZE).toInt().coerceAtLeast(0)
        val endTileX = ((cameraX + viewportWidth / scale) / LevelData.TILE_SIZE + 2).toInt()
            .coerceAtMost(physics.level.widthInTiles)

        for (ty in 0 until physics.level.heightInTiles) {
            for (tx in startTileX until endTileX) {
                val tile = TileType.fromId(physics.level.tiles[ty][tx])
                if (tile == TileType.AIR) continue

                val screenX = (tx * LevelData.TILE_SIZE - cameraX) * scale
                val screenY = (ty * LevelData.TILE_SIZE - cameraY) * scale

                // Check for bumped block offset
                val bump = physics.bumpedBlocks.find { it.tileX == tx && it.tileY == ty }
                val bumpY = (bump?.bumpOffset ?: 0f) * scale

                renderTile(drawScope, tile, screenX, screenY + bumpY, tileSize)
            }
        }

        // 3. Draw Moving Platforms
        for (plat in physics.movingPlatforms) {
            val px = (plat.x - cameraX) * scale
            val py = (plat.y - plat.height - cameraY) * scale
            val pw = plat.width * scale
            val ph = plat.height * scale
            renderMovingPlatform(drawScope, px, py, pw, ph)
        }

        // 4. Draw Items
        for (item in physics.items) {
            if (!item.active) continue
            val ix = (item.x - cameraX) * scale
            val iy = (item.y - item.height - cameraY) * scale
            renderItem(drawScope, item, ix, iy, 14f * scale)
        }

        // 5. Draw Projectiles (Fireballs)
        for (proj in physics.projectiles) {
            if (!proj.active) continue
            val px = (proj.x - cameraX) * scale
            val py = (proj.y - proj.height - cameraY) * scale
            renderFireball(drawScope, proj, px, py, 8f * scale)
        }

        // 6. Draw Enemies
        for (enemy in physics.enemies) {
            if (!enemy.isAlive && !enemy.isSquished) continue
            val ex = (enemy.x - cameraX) * scale
            val ey = (enemy.y - enemy.height - cameraY) * scale
            renderEnemy(drawScope, enemy, ex, ey, scale)
        }

        // 7. Draw Player (Mario)
        if (physics.player.invulnerableTimer <= 0f || (physics.player.invulnerableTimer * 10).toInt() % 2 == 0) {
            val px = (physics.player.x - cameraX) * scale
            val py = (physics.player.y - physics.player.height - cameraY) * scale
            renderPlayer(drawScope, physics.player, px, py, scale)
        }

        // 8. Draw Particles & Floating Scores
        for (p in physics.particles) {
            val px = (p.x - cameraX) * scale
            val py = (p.y - cameraY) * scale
            if (p.text != null) {
                renderFloatingText(drawScope, p.text, px, py, scale)
            } else {
                drawScope.drawRect(
                    color = Color(p.color),
                    topLeft = Offset(px, py),
                    size = Size(p.size * scale, p.size * scale)
                )
            }
        }
    }

    private fun renderBackground(
        drawScope: DrawScope,
        theme: LevelTheme,
        cameraX: Float,
        viewportWidth: Float,
        viewportHeight: Float
    ) {
        val bgColor = when (theme) {
            LevelTheme.OVERWORLD -> SkyBlue
            LevelTheme.UNDERGROUND -> CaveDark
            LevelTheme.ATHLETIC -> AthleticSky
            LevelTheme.CASTLE -> CastleDark
        }
        drawScope.drawRect(color = bgColor, size = Size(viewportWidth, viewportHeight))

        if (theme == LevelTheme.OVERWORLD || theme == LevelTheme.ATHLETIC) {
            // Parallax Clouds
            val cloudOffset = (cameraX * 0.2f) % (viewportWidth + 200f)
            for (i in 0..4) {
                val cx = (i * 240f - cloudOffset) % (viewportWidth + 200f)
                val cy = 40f + (i % 3) * 35f
                renderCloud(drawScope, cx, cy, 60f, 25f)
            }

            // Distant Green Hills
            val hillOffset = (cameraX * 0.4f) % 400f
            for (i in 0..3) {
                val hx = i * 360f - hillOffset
                renderHill(drawScope, hx, viewportHeight - 120f, 160f, 90f)
            }
        }
    }

    private fun renderCloud(drawScope: DrawScope, x: Float, y: Float, w: Float, h: Float) {
        val cloudColor = Color.White.copy(alpha = 0.9f)
        drawScope.drawRoundRect(
            color = cloudColor,
            topLeft = Offset(x, y + h * 0.3f),
            size = Size(w, h * 0.7f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
        )
        drawScope.drawCircle(
            color = cloudColor,
            radius = h * 0.45f,
            center = Offset(x + w * 0.35f, y + h * 0.45f)
        )
        drawScope.drawCircle(
            color = cloudColor,
            radius = h * 0.55f,
            center = Offset(x + w * 0.65f, y + h * 0.35f)
        )
    }

    private fun renderHill(drawScope: DrawScope, x: Float, y: Float, w: Float, h: Float) {
        val path = Path().apply {
            moveTo(x, y + h)
            cubicTo(x + w * 0.25f, y, x + w * 0.75f, y, x + w, y + h)
            close()
        }
        drawScope.drawPath(path, color = Color(0xFF00A800))
        drawScope.drawPath(path, color = Color(0xFF005800), style = Stroke(width = 3f))
    }

    private fun renderTile(
        drawScope: DrawScope,
        tile: TileType,
        x: Float,
        y: Float,
        size: Float
    ) {
        when (tile) {
            TileType.GROUND_TOP -> {
                drawScope.drawRect(color = GroundBrown, topLeft = Offset(x, y), size = Size(size, size))
                drawScope.drawRect(color = GroundTopGreen, topLeft = Offset(x, y), size = Size(size, size * 0.28f))
                drawScope.drawRect(color = Color.Black.copy(alpha = 0.3f), topLeft = Offset(x, y + size * 0.28f), size = Size(size, 2f))
            }
            TileType.GROUND_SUB -> {
                drawScope.drawRect(color = GroundBrown, topLeft = Offset(x, y), size = Size(size, size))
                drawScope.drawRect(color = Color.Black.copy(alpha = 0.25f), topLeft = Offset(x + 2f, y + 2f), size = Size(size - 4f, size - 4f), style = Stroke(2f))
            }
            TileType.BRICK -> {
                drawScope.drawRect(color = BrickRed, topLeft = Offset(x, y), size = Size(size, size))
                drawScope.drawRect(color = BrickHighlight, topLeft = Offset(x, y), size = Size(size, 2f))
                drawScope.drawRect(color = BrickBorder, topLeft = Offset(x, y), size = Size(size, size), style = Stroke(1.5f))
                // Mortar lines
                drawScope.drawLine(BrickBorder, Offset(x, y + size / 2), Offset(x + size, y + size / 2), strokeWidth = 1.5f)
                drawScope.drawLine(BrickBorder, Offset(x + size / 2, y), Offset(x + size / 2, y + size / 2), strokeWidth = 1.5f)
                drawScope.drawLine(BrickBorder, Offset(x + size * 0.25f, y + size / 2), Offset(x + size * 0.25f, y + size), strokeWidth = 1.5f)
                drawScope.drawLine(BrickBorder, Offset(x + size * 0.75f, y + size / 2), Offset(x + size * 0.75f, y + size), strokeWidth = 1.5f)
            }
            TileType.QUESTION_COIN, TileType.QUESTION_MUSHROOM, TileType.QUESTION_FIRE_FLOWER, TileType.QUESTION_STAR -> {
                drawScope.drawRect(color = QuestionGold, topLeft = Offset(x, y), size = Size(size, size))
                drawScope.drawRect(color = Color(0xFFFFA500), topLeft = Offset(x + 2f, y + 2f), size = Size(size - 4f, size - 4f))
                drawScope.drawRect(color = BrickBorder, topLeft = Offset(x, y), size = Size(size, size), style = Stroke(1.5f))

                // Four corner rivets
                val rivetSize = size * 0.12f
                val darkRivet = Color(0xFF884400)
                drawScope.drawRect(darkRivet, Offset(x + 2f, y + 2f), Size(rivetSize, rivetSize))
                drawScope.drawRect(darkRivet, Offset(x + size - 2f - rivetSize, y + 2f), Size(rivetSize, rivetSize))
                drawScope.drawRect(darkRivet, Offset(x + 2f, y + size - 2f - rivetSize), Size(rivetSize, rivetSize))
                drawScope.drawRect(darkRivet, Offset(x + size - 2f - rivetSize, y + size - 2f - rivetSize), Size(rivetSize, rivetSize))

                // Question mark center
                drawQuestionMark(drawScope, x + size * 0.32f, y + size * 0.2f, size * 0.4f)
            }
            TileType.QUESTION_EMPTY -> {
                drawScope.drawRect(color = QuestionEmpty, topLeft = Offset(x, y), size = Size(size, size))
                drawScope.drawRect(color = BrickBorder, topLeft = Offset(x, y), size = Size(size, size), style = Stroke(1.5f))
                val rivetSize = size * 0.12f
                drawScope.drawRect(BrickBorder, Offset(x + 2f, y + 2f), Size(rivetSize, rivetSize))
                drawScope.drawRect(BrickBorder, Offset(x + size - 2f - rivetSize, y + 2f), Size(rivetSize, rivetSize))
                drawScope.drawRect(BrickBorder, Offset(x + 2f, y + size - 2f - rivetSize), Size(rivetSize, rivetSize))
                drawScope.drawRect(BrickBorder, Offset(x + size - 2f - rivetSize, y + size - 2f - rivetSize), Size(rivetSize, rivetSize))
            }
            TileType.HARD_BLOCK -> {
                drawScope.drawRect(color = Color(0xFFC0A080), topLeft = Offset(x, y), size = Size(size, size))
                drawScope.drawRect(color = Color(0xFFDFD0C0), topLeft = Offset(x, y), size = Size(size, 2f))
                drawScope.drawRect(color = Color(0xFFDFD0C0), topLeft = Offset(x, y), size = Size(2f, size))
                drawScope.drawRect(color = BrickBorder, topLeft = Offset(x, y), size = Size(size, size), style = Stroke(1.5f))
            }
            TileType.PIPE_TOP_LEFT -> {
                drawScope.drawRect(color = PipeGreen, topLeft = Offset(x, y), size = Size(size, size))
                drawScope.drawRect(color = PipeLightGreen, topLeft = Offset(x + 2f, y), size = Size(size * 0.35f, size))
                drawScope.drawRect(color = BrickBorder, topLeft = Offset(x, y), size = Size(size, size), style = Stroke(2f))
            }
            TileType.PIPE_TOP_RIGHT -> {
                drawScope.drawRect(color = PipeGreen, topLeft = Offset(x, y), size = Size(size, size))
                drawScope.drawRect(color = PipeDarkGreen, topLeft = Offset(x + size * 0.6f, y), size = Size(size * 0.4f, size))
                drawScope.drawRect(color = BrickBorder, topLeft = Offset(x, y), size = Size(size, size), style = Stroke(2f))
            }
            TileType.PIPE_BODY_LEFT -> {
                drawScope.drawRect(color = PipeGreen, topLeft = Offset(x + 2f, y), size = Size(size - 2f, size))
                drawScope.drawRect(color = PipeLightGreen, topLeft = Offset(x + 4f, y), size = Size(size * 0.3f, size))
                drawScope.drawLine(BrickBorder, Offset(x + 2f, y), Offset(x + 2f, y + size), strokeWidth = 2f)
            }
            TileType.PIPE_BODY_RIGHT -> {
                drawScope.drawRect(color = PipeGreen, topLeft = Offset(x, y), size = Size(size - 2f, size))
                drawScope.drawRect(color = PipeDarkGreen, topLeft = Offset(x + size * 0.5f, y), size = Size(size * 0.45f, size))
                drawScope.drawLine(BrickBorder, Offset(x + size - 2f, y), Offset(x + size - 2f, y + size), strokeWidth = 2f)
            }
            TileType.FLAGPOLE_TOP -> {
                drawScope.drawCircle(color = QuestionGold, radius = size * 0.4f, center = Offset(x + size / 2, y + size / 2))
                drawScope.drawCircle(color = Color.White, radius = size * 0.15f, center = Offset(x + size / 2 - 2f, y + size / 2 - 2f))
            }
            TileType.FLAGPOLE_POLE -> {
                drawScope.drawRect(color = Color(0xFF00A800), topLeft = Offset(x + size * 0.4f, y), size = Size(size * 0.2f, size))
                drawScope.drawRect(color = Color.White, topLeft = Offset(x + size * 0.45f, y), size = Size(size * 0.1f, size))
                // Flag waving
                val flagPath = Path().apply {
                    moveTo(x + size * 0.4f, y + 2f)
                    lineTo(x - size * 0.8f, y + size * 0.4f)
                    lineTo(x + size * 0.4f, y + size * 0.8f)
                    close()
                }
                drawScope.drawPath(flagPath, color = Color.White)
                drawScope.drawPath(flagPath, color = Color.Red, style = Stroke(1.5f))
            }
            TileType.FLAGPOLE_BASE -> {
                drawScope.drawRect(color = Color(0xFF00A800), topLeft = Offset(x, y), size = Size(size, size))
                drawScope.drawRect(color = BrickBorder, topLeft = Offset(x, y), size = Size(size, size), style = Stroke(2f))
            }
            TileType.CASTLE_BRICK -> {
                drawScope.drawRect(color = Color(0xFF787878), topLeft = Offset(x, y), size = Size(size, size))
                drawScope.drawRect(color = BrickBorder, topLeft = Offset(x, y), size = Size(size, size), style = Stroke(1f))
            }
            TileType.CASTLE_DOOR -> {
                drawScope.drawRect(color = Color.Black, topLeft = Offset(x, y), size = Size(size, size))
            }
            TileType.CASTLE_ROOF -> {
                drawScope.drawRect(color = Color(0xFF787878), topLeft = Offset(x + 2f, y), size = Size(size - 4f, size * 0.6f))
                drawScope.drawRect(color = BrickBorder, topLeft = Offset(x + 2f, y), size = Size(size - 4f, size * 0.6f), style = Stroke(1f))
            }
            TileType.LAVA_SURFACE -> {
                drawScope.drawRect(color = LavaRed, topLeft = Offset(x, y), size = Size(size, size))
                drawScope.drawRect(color = LavaYellow, topLeft = Offset(x, y), size = Size(size, size * 0.35f))
                drawScope.drawRect(color = LavaOrange, topLeft = Offset(x, y + size * 0.35f), size = Size(size, size * 0.4f))
            }
            TileType.LAVA_DEEP -> {
                drawScope.drawRect(color = LavaRed, topLeft = Offset(x, y), size = Size(size, size))
            }
            TileType.BRIDGE -> {
                drawScope.drawRect(color = Color(0xFF884400), topLeft = Offset(x, y + size * 0.3f), size = Size(size, size * 0.4f))
                drawScope.drawRect(color = Color(0xFFD2691E), topLeft = Offset(x + 1f, y + size * 0.35f), size = Size(size - 2f, size * 0.3f))
                drawScope.drawRect(color = Color.Black, topLeft = Offset(x, y + size * 0.3f), size = Size(size, size * 0.4f), style = Stroke(1f))
            }
            TileType.AXE -> {
                drawScope.drawCircle(color = QuestionGold, radius = size * 0.4f, center = Offset(x + size / 2, y + size / 2))
                drawScope.drawLine(Color(0xFF884400), Offset(x + size / 2, y + size), Offset(x + size / 2, y), strokeWidth = 3f)
                drawScope.drawArc(Color.White, 30f, 120f, true, Offset(x + size * 0.2f, y + size * 0.1f), Size(size * 0.6f, size * 0.6f))
            }
            TileType.MUSHROOM_PLATFORM_LEFT, TileType.MUSHROOM_PLATFORM_MID, TileType.MUSHROOM_PLATFORM_RIGHT -> {
                drawScope.drawRect(color = Color(0xFFFF5722), topLeft = Offset(x, y), size = Size(size, size * 0.6f))
                drawScope.drawCircle(color = Color.White, radius = size * 0.22f, center = Offset(x + size / 2, y + size * 0.3f))
                drawScope.drawRect(color = Color.Black, topLeft = Offset(x, y), size = Size(size, size * 0.6f), style = Stroke(1.5f))
            }
            TileType.MUSHROOM_STEM -> {
                drawScope.drawRect(color = Color(0xFFFFF0D0), topLeft = Offset(x + size * 0.35f, y), size = Size(size * 0.3f, size))
                drawScope.drawLine(Color.Black, Offset(x + size * 0.35f, y), Offset(x + size * 0.35f, y + size), strokeWidth = 1f)
                drawScope.drawLine(Color.Black, Offset(x + size * 0.65f, y), Offset(x + size * 0.65f, y + size), strokeWidth = 1f)
            }
            else -> {}
        }
    }

    private fun drawQuestionMark(drawScope: DrawScope, x: Float, y: Float, size: Float) {
        val color = Color(0xFF884400)
        drawScope.drawArc(color, 180f, 180f, false, Offset(x, y), Size(size, size * 0.6f), style = Stroke(size * 0.28f))
        drawScope.drawLine(color, Offset(x + size / 2, y + size * 0.4f), Offset(x + size / 2, y + size * 0.7f), strokeWidth = size * 0.28f)
        drawScope.drawCircle(color, radius = size * 0.14f, center = Offset(x + size / 2, y + size * 0.95f))
    }

    private fun renderPlayer(drawScope: DrawScope, player: Player, x: Float, y: Float, scale: Float) {
        val isSuper = player.form != PlayerForm.SMALL
        val pw = player.width * scale
        val ph = player.height * scale

        // Star rainbow cycle
        val primaryColor = when {
            player.starTimer > 0f -> {
                val cycle = (player.starTimer * 15).toInt() % 4
                when (cycle) {
                    0 -> Color.Yellow
                    1 -> Color.Cyan
                    2 -> Color.Green
                    else -> Color.Magenta
                }
            }
            player.form == PlayerForm.FIRE -> FireWhite
            else -> MarioRed
        }

        val secondaryColor = if (player.form == PlayerForm.FIRE) MarioRed else MarioBlue

        // Cap / Head
        val headH = if (isSuper) ph * 0.32f else ph * 0.48f
        val bodyH = ph - headH

        // Red Cap
        drawScope.drawRect(
            color = primaryColor,
            topLeft = Offset(if (player.facingRight) x + pw * 0.1f else x, y),
            size = Size(pw * 0.9f, headH * 0.4f)
        )
        // Cap visor
        val visorX = if (player.facingRight) x + pw * 0.5f else x - pw * 0.1f
        drawScope.drawRect(color = primaryColor, topLeft = Offset(visorX, y + headH * 0.2f), size = Size(pw * 0.55f, headH * 0.2f))

        // Face & Nose
        drawScope.drawRect(
            color = MarioSkin,
            topLeft = Offset(if (player.facingRight) x + pw * 0.2f else x + pw * 0.1f, y + headH * 0.35f),
            size = Size(pw * 0.75f, headH * 0.5f)
        )
        // Eye & Mustache
        val eyeX = if (player.facingRight) x + pw * 0.65f else x + pw * 0.25f
        drawScope.drawRect(color = Color.Black, topLeft = Offset(eyeX, y + headH * 0.4f), size = Size(pw * 0.18f, headH * 0.25f))

        val stacheX = if (player.facingRight) x + pw * 0.45f else x + pw * 0.15f
        drawScope.drawRect(color = MarioBrown, topLeft = Offset(stacheX, y + headH * 0.65f), size = Size(pw * 0.45f, headH * 0.2f))

        // Body & Overalls
        val bodyY = y + headH
        drawScope.drawRect(color = primaryColor, topLeft = Offset(x + pw * 0.15f, bodyY), size = Size(pw * 0.7f, bodyH * 0.5f))
        drawScope.drawRect(color = secondaryColor, topLeft = Offset(x + pw * 0.1f, bodyY + bodyH * 0.3f), size = Size(pw * 0.8f, bodyH * 0.7f))

        // Yellow buttons on overalls
        drawScope.drawCircle(color = QuestionGold, radius = pw * 0.08f, center = Offset(x + pw * 0.35f, bodyY + bodyH * 0.45f))
        drawScope.drawCircle(color = QuestionGold, radius = pw * 0.08f, center = Offset(x + pw * 0.65f, bodyY + bodyH * 0.45f))

        // Shoes (Brown)
        val legOffset = if (player.state == PlayerState.RUNNING) (sin(player.walkAnimTimer.toDouble()) * pw * 0.2f).toFloat() else 0f
        drawScope.drawRect(color = MarioBrown, topLeft = Offset(x + legOffset, y + ph - ph * 0.15f), size = Size(pw * 0.45f, ph * 0.15f))
        drawScope.drawRect(color = MarioBrown, topLeft = Offset(x + pw * 0.55f - legOffset, y + ph - ph * 0.15f), size = Size(pw * 0.45f, ph * 0.15f))
    }

    private fun renderEnemy(drawScope: DrawScope, enemy: Enemy, x: Float, y: Float, scale: Float) {
        val ew = enemy.width * scale
        val eh = enemy.height * scale

        when (enemy.type) {
            EnemyType.GOOMBA -> {
                if (enemy.isSquished) {
                    // Squished flat Goomba
                    drawScope.drawOval(color = GoombaBrown, topLeft = Offset(x, y + eh * 0.4f), size = Size(ew, eh * 0.6f))
                    drawScope.drawRect(color = Color.Black, topLeft = Offset(x + ew * 0.2f, y + eh * 0.5f), size = Size(ew * 0.2f, 2f * scale))
                    drawScope.drawRect(color = Color.Black, topLeft = Offset(x + ew * 0.6f, y + eh * 0.5f), size = Size(ew * 0.2f, 2f * scale))
                } else {
                    // Mushroom head
                    drawScope.drawArc(
                        color = GoombaBrown,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(x, y),
                        size = Size(ew, eh * 0.75f)
                    )
                    // Face & Body
                    drawScope.drawRect(color = GoombaSkin, topLeft = Offset(x + ew * 0.2f, y + eh * 0.45f), size = Size(ew * 0.6f, eh * 0.35f))
                    // Angry Eyes
                    drawScope.drawRect(color = Color.White, topLeft = Offset(x + ew * 0.25f, y + eh * 0.35f), size = Size(ew * 0.2f, eh * 0.3f))
                    drawScope.drawRect(color = Color.Black, topLeft = Offset(x + ew * 0.35f, y + eh * 0.4f), size = Size(ew * 0.1f, eh * 0.25f))

                    drawScope.drawRect(color = Color.White, topLeft = Offset(x + ew * 0.55f, y + eh * 0.35f), size = Size(ew * 0.2f, eh * 0.3f))
                    drawScope.drawRect(color = Color.Black, topLeft = Offset(x + ew * 0.55f, y + eh * 0.4f), size = Size(ew * 0.1f, eh * 0.25f))

                    // Waddling feet
                    val footStep = (sin(enemy.walkAnimTimer.toDouble()) * ew * 0.15f).toFloat()
                    drawScope.drawOval(color = Color.Black, topLeft = Offset(x + footStep, y + eh * 0.8f), size = Size(ew * 0.45f, eh * 0.2f))
                    drawScope.drawOval(color = Color.Black, topLeft = Offset(x + ew * 0.55f - footStep, y + eh * 0.8f), size = Size(ew * 0.45f, eh * 0.2f))
                }
            }
            EnemyType.KOOPA_GREEN, EnemyType.KOOPA_RED -> {
                val shellColor = if (enemy.type == EnemyType.KOOPA_GREEN) KoopaGreen else KoopaRed
                // Beak & Head
                drawScope.drawOval(color = KoopaYellow, topLeft = Offset(if (enemy.facingRight) x + ew * 0.3f else x, y), size = Size(ew * 0.7f, eh * 0.35f))
                drawScope.drawCircle(color = Color.Black, radius = ew * 0.08f, center = Offset(if (enemy.facingRight) x + ew * 0.75f else x + ew * 0.25f, y + eh * 0.18f))

                // Shell
                drawScope.drawOval(color = shellColor, topLeft = Offset(x + ew * 0.1f, y + eh * 0.28f), size = Size(ew * 0.8f, eh * 0.55f))
                drawScope.drawOval(color = Color.White, topLeft = Offset(x + ew * 0.15f, y + eh * 0.32f), size = Size(ew * 0.7f, eh * 0.45f), style = Stroke(2f * scale))

                // Legs
                drawScope.drawOval(color = KoopaYellow, topLeft = Offset(x + ew * 0.1f, y + eh * 0.8f), size = Size(ew * 0.4f, eh * 0.2f))
                drawScope.drawOval(color = KoopaYellow, topLeft = Offset(x + ew * 0.5f, y + eh * 0.8f), size = Size(ew * 0.4f, eh * 0.2f))
            }
            EnemyType.KOOPA_SHELL -> {
                val shellColor = KoopaGreen
                drawScope.drawOval(color = shellColor, topLeft = Offset(x, y), size = Size(ew, eh))
                drawScope.drawOval(color = Color.White, topLeft = Offset(x + ew * 0.1f, y + eh * 0.1f), size = Size(ew * 0.8f, eh * 0.8f), style = Stroke(2f * scale))
                if (enemy.shellMoving) {
                    drawScope.drawLine(Color.White, Offset(x + ew * 0.3f, y + eh * 0.5f), Offset(x + ew * 0.7f, y + eh * 0.5f), strokeWidth = 2f * scale)
                }
            }
            EnemyType.PIRANHA_PLANT -> {
                val plantY = y + (24f * scale - enemy.plantOffset * scale)
                drawScope.drawRect(color = PipeGreen, topLeft = Offset(x + ew * 0.35f, plantY + eh * 0.5f), size = Size(ew * 0.3f, eh * 0.5f))
                drawScope.drawOval(color = Color(0xFFE40058), topLeft = Offset(x, plantY), size = Size(ew, eh * 0.55f))
                // White spots
                drawScope.drawCircle(color = Color.White, radius = ew * 0.12f, center = Offset(x + ew * 0.3f, plantY + eh * 0.2f))
                drawScope.drawCircle(color = Color.White, radius = ew * 0.1f, center = Offset(x + ew * 0.7f, plantY + eh * 0.25f))
                // Sharp teeth
                drawScope.drawRect(color = Color.White, topLeft = Offset(x + ew * 0.2f, plantY + eh * 0.45f), size = Size(ew * 0.6f, 3f * scale))
            }
            EnemyType.BOWSER -> {
                // Giant Boss Bowser
                drawScope.drawOval(color = Color(0xFF00A800), topLeft = Offset(x + ew * 0.2f, y + eh * 0.15f), size = Size(ew * 0.75f, eh * 0.7f)) // Shell
                // Spikes on shell
                drawScope.drawCircle(color = Color.White, radius = ew * 0.08f, center = Offset(x + ew * 0.45f, y + eh * 0.35f))
                drawScope.drawCircle(color = Color.White, radius = ew * 0.08f, center = Offset(x + ew * 0.7f, y + eh * 0.45f))
                drawScope.drawCircle(color = Color.White, radius = ew * 0.08f, center = Offset(x + ew * 0.55f, y + eh * 0.65f))

                // Head & Horns
                drawScope.drawOval(color = Color(0xFF00A800), topLeft = Offset(x, y + eh * 0.1f), size = Size(ew * 0.5f, eh * 0.45f))
                drawScope.drawRect(color = Color(0xFFE40058), topLeft = Offset(x + ew * 0.05f, y), size = Size(ew * 0.25f, eh * 0.2f)) // Red hair
                drawScope.drawCircle(color = Color(0xFFFFA500), radius = ew * 0.08f, center = Offset(x + ew * 0.18f, y + eh * 0.25f)) // Glowing red eye

                // Snout & Fangs
                drawScope.drawOval(color = KoopaYellow, topLeft = Offset(x - ew * 0.1f, y + eh * 0.3f), size = Size(ew * 0.45f, eh * 0.3f))
                drawScope.drawRect(color = Color.White, topLeft = Offset(x - ew * 0.05f, y + eh * 0.45f), size = Size(ew * 0.15f, eh * 0.1f))

                // Feet & Claws
                drawScope.drawOval(color = KoopaYellow, topLeft = Offset(x + ew * 0.1f, y + eh * 0.8f), size = Size(ew * 0.4f, eh * 0.2f))
                drawScope.drawOval(color = KoopaYellow, topLeft = Offset(x + ew * 0.55f, y + eh * 0.8f), size = Size(ew * 0.4f, eh * 0.2f))
            }
        }
    }

    private fun renderItem(drawScope: DrawScope, item: ItemEntity, x: Float, y: Float, size: Float) {
        when (item.type) {
            ItemType.MUSHROOM_SUPER -> {
                drawScope.drawArc(MarioRed, 180f, 180f, true, Offset(x, y), Size(size, size * 0.7f))
                drawScope.drawCircle(Color.White, radius = size * 0.18f, center = Offset(x + size / 2, y + size * 0.28f))
                drawScope.drawCircle(Color.White, radius = size * 0.14f, center = Offset(x + size * 0.15f, y + size * 0.45f))
                drawScope.drawCircle(Color.White, radius = size * 0.14f, center = Offset(x + size * 0.85f, y + size * 0.45f))
                drawScope.drawRect(MarioSkin, topLeft = Offset(x + size * 0.25f, y + size * 0.45f), size = Size(size * 0.5f, size * 0.55f))
                drawScope.drawRect(Color.Black, topLeft = Offset(x + size * 0.35f, y + size * 0.6f), size = Size(size * 0.08f, size * 0.2f))
                drawScope.drawRect(Color.Black, topLeft = Offset(x + size * 0.57f, y + size * 0.6f), size = Size(size * 0.08f, size * 0.2f))
            }
            ItemType.MUSHROOM_1UP -> {
                drawScope.drawArc(Color(0xFF00A800), 180f, 180f, true, Offset(x, y), Size(size, size * 0.7f))
                drawScope.drawCircle(Color.White, radius = size * 0.18f, center = Offset(x + size / 2, y + size * 0.28f))
                drawScope.drawRect(MarioSkin, topLeft = Offset(x + size * 0.25f, y + size * 0.45f), size = Size(size * 0.5f, size * 0.55f))
            }
            ItemType.FIRE_FLOWER -> {
                drawScope.drawOval(Color(0xFFFF5722), topLeft = Offset(x, y), size = Size(size, size * 0.6f))
                drawScope.drawOval(QuestionGold, topLeft = Offset(x + size * 0.15f, y + size * 0.1f), size = Size(size * 0.7f, size * 0.4f))
                drawScope.drawOval(Color.White, topLeft = Offset(x + size * 0.3f, y + size * 0.18f), size = Size(size * 0.4f, size * 0.25f))
                drawScope.drawRect(Color(0xFF00A800), topLeft = Offset(x + size * 0.4f, y + size * 0.55f), size = Size(size * 0.2f, size * 0.45f))
            }
            ItemType.STAR -> {
                val starPath = Path().apply {
                    moveTo(x + size / 2, y)
                    lineTo(x + size * 0.65f, y + size * 0.35f)
                    lineTo(x + size, y + size * 0.4f)
                    lineTo(x + size * 0.75f, y + size * 0.65f)
                    lineTo(x + size * 0.85f, y + size)
                    lineTo(x + size / 2, y + size * 0.8f)
                    lineTo(x + size * 0.15f, y + size)
                    lineTo(x + size * 0.25f, y + size * 0.65f)
                    lineTo(x, y + size * 0.4f)
                    lineTo(x + size * 0.35f, y + size * 0.35f)
                    close()
                }
                drawScope.drawPath(starPath, color = QuestionGold)
                drawScope.drawCircle(Color.Black, radius = size * 0.08f, center = Offset(x + size * 0.42f, y + size * 0.5f))
                drawScope.drawCircle(Color.Black, radius = size * 0.08f, center = Offset(x + size * 0.58f, y + size * 0.5f))
            }
            ItemType.COIN -> {
                drawScope.drawOval(QuestionGold, topLeft = Offset(x + size * 0.2f, y), size = Size(size * 0.6f, size))
                drawScope.drawOval(Color.White, topLeft = Offset(x + size * 0.35f, y + size * 0.2f), size = Size(size * 0.3f, size * 0.6f))
            }
        }
    }

    private fun renderFireball(drawScope: DrawScope, proj: Projectile, x: Float, y: Float, size: Float) {
        val outerColor = if (proj.isPlayerFireball) LavaOrange else Color(0xFFD50000)
        drawScope.drawCircle(outerColor, radius = size / 2, center = Offset(x + size / 2, y + size / 2))
        drawScope.drawCircle(QuestionGold, radius = size * 0.35f, center = Offset(x + size / 2, y + size / 2))
        drawScope.drawCircle(Color.White, radius = size * 0.18f, center = Offset(x + size / 2, y + size / 2))
    }

    private fun renderMovingPlatform(drawScope: DrawScope, x: Float, y: Float, w: Float, h: Float) {
        drawScope.drawRoundRect(
            color = Color(0xFFD2691E),
            topLeft = Offset(x, y),
            size = Size(w, h),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
        )
        drawScope.drawRoundRect(
            color = Color(0xFFFFA500),
            topLeft = Offset(x + 2f, y + 1f),
            size = Size(w - 4f, 2f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f)
        )
        drawScope.drawRoundRect(
            color = Color.Black,
            topLeft = Offset(x, y),
            size = Size(w, h),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f),
            style = Stroke(1.5f)
        )
    }

    private fun renderFloatingText(drawScope: DrawScope, text: String, x: Float, y: Float, scale: Float) {
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 12f * scale
            isFakeBoldText = true
            setShadowLayer(3f, 1f, 1f, android.graphics.Color.BLACK)
        }
        drawScope.drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
    }
}
