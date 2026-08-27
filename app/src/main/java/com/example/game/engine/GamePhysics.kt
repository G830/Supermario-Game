package com.example.game.engine

import com.example.game.audio.SoundEngine
import com.example.game.model.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class GamePhysics(var level: Level) {

    var player = Player(x = level.spawnX, y = level.spawnY)
    val enemies = mutableListOf<Enemy>()
    val items = mutableListOf<ItemEntity>()
    val projectiles = mutableListOf<Projectile>()
    val bumpedBlocks = mutableListOf<BumpedBlock>()
    val particles = mutableListOf<Particle>()
    val movingPlatforms = mutableListOf<MovingPlatform>()

    var score = 0
    var coins = 0
    var lives = 3
    var timeLeft = level.timeLimit.toFloat()
    var gameMode = GameMode.PLAYING
    var stageClearTimer = 0f
    var castleWalkTargetX = 0f
    var nextEntityId = 1L
    var jumpHoldTimer = 0

    init {
        resetLevel(level)
    }

    fun resetLevel(newLevel: Level) {
        this.level = newLevel
        player = Player(x = newLevel.spawnX, y = newLevel.spawnY)
        enemies.clear()
        items.clear()
        projectiles.clear()
        bumpedBlocks.clear()
        particles.clear()
        movingPlatforms.clear()
        timeLeft = newLevel.timeLimit.toFloat()
        gameMode = GameMode.PLAYING
        stageClearTimer = 0f

        // Initialize enemy spawns
        for (spawn in newLevel.initialEnemies) {
            val ex = spawn.tileX * LevelData.TILE_SIZE
            val ey = (spawn.tileY + 1) * LevelData.TILE_SIZE
            val hp = if (spawn.type == EnemyType.BOWSER) 5 else 1
            enemies.add(
                Enemy(
                    id = nextEntityId++,
                    type = spawn.type,
                    x = ex,
                    y = ey,
                    vx = if (spawn.type == EnemyType.BOWSER) -0.3f else -0.7f,
                    hp = hp
                )
            )
        }

        // Initialize moving platforms if any
        movingPlatforms.addAll(newLevel.movingPlatforms)
    }

    /**
     * Main update tick called each frame (~60 FPS).
     */
    fun update(input: ControllerState, dt: Float = 0.016f) {
        if (gameMode == GameMode.PAUSED) return

        if (gameMode == GameMode.STAGE_CLEAR) {
            updateStageClearSequence(dt)
            return
        }

        if (player.state == PlayerState.DEAD) {
            updatePlayerDeath(dt)
            return
        }

        // Decrement game time limit
        timeLeft = max(0f, timeLeft - dt)
        if (timeLeft <= 0f && player.state != PlayerState.DEAD) {
            killPlayer()
            return
        }

        // Update Timers
        if (player.invulnerableTimer > 0f) {
            player.invulnerableTimer = max(0f, player.invulnerableTimer - dt)
        }
        if (player.starTimer > 0f) {
            player.starTimer = max(0f, player.starTimer - dt)
        }

        // Player input & horizontal physics
        val accel = if (player.onGround) 0.35f else 0.22f
        val friction = if (player.onGround) 0.86f else 0.94f
        val maxSpeed = if (input.action) 3.5f else 2.2f // Dash / sprint

        player.isDucking = input.down && player.onGround && player.form != PlayerForm.SMALL

        if (!player.isDucking) {
            if (input.left) {
                player.vx -= accel
                player.facingRight = false
            }
            if (input.right) {
                player.vx += accel
                player.facingRight = true
            }
        }

        // Action button (Shoot Fireball)
        if (input.action && player.form == PlayerForm.FIRE) {
            val activeFireballs = projectiles.count { it.active && it.isPlayerFireball }
            if (activeFireballs < 2 && Math.random() < 0.15) { // Throttle throw
                spawnPlayerFireball()
            }
        }

        // Friction & Speed clamp
        player.vx *= friction
        player.vx = player.vx.coerceIn(-maxSpeed, maxSpeed)
        if (abs(player.vx) < 0.05f) player.vx = 0f

        // Jump physics
        if (input.jump && player.onGround && !player.isDucking) {
            player.vy = -5.8f
            player.onGround = false
            jumpHoldTimer = 12
            SoundEngine.playJump(player.form != PlayerForm.SMALL)
        } else if (input.jumpHeld && jumpHoldTimer > 0) {
            // Variable jump height: holding jump maintains upward thrust
            player.vy -= 0.32f
            jumpHoldTimer--
        } else {
            jumpHoldTimer = 0
        }

        // Apply Gravity
        val gravity = 0.38f
        val maxFall = 6.5f
        player.vy = min(maxFall, player.vy + gravity)

        // Move player & perform tile collisions
        movePlayerX(player.vx)
        movePlayerY(player.vy)

        // Player state & animation
        updatePlayerState()

        // Check if player fell into pit
        if (player.y > (level.heightInTiles + 2) * LevelData.TILE_SIZE) {
            killPlayer()
            return
        }

        // Update Bumped Blocks & Particles
        updateBumpedBlocks()
        updateParticles(dt)
        updateItems()
        updateProjectiles()
        updateMovingPlatforms()
        updateEnemies(dt)
    }

    fun triggerFireball() {
        if (player.form == PlayerForm.FIRE && player.state != PlayerState.DEAD) {
            val activeFireballs = projectiles.count { it.active && it.isPlayerFireball }
            if (activeFireballs < 2) {
                spawnPlayerFireball()
            }
        }
    }

    private fun spawnPlayerFireball() {
        val dir = if (player.facingRight) 1f else -1f
        val fx = if (player.facingRight) player.x + player.width + 2f else player.x - 8f
        val fy = player.y - player.height / 2
        projectiles.add(
            Projectile(
                id = nextEntityId++,
                x = fx,
                y = fy,
                vx = dir * 4.2f,
                vy = 1.0f,
                isPlayerFireball = true
            )
        )
        SoundEngine.playFireball()
    }

    private fun updatePlayerState() {
        player.state = when {
            !player.onGround && player.vy < 0 -> PlayerState.JUMPING
            !player.onGround && player.vy >= 0 -> PlayerState.FALLING
            player.isDucking -> PlayerState.CROUCHING
            abs(player.vx) > 0.1f -> {
                player.walkAnimTimer += abs(player.vx) * 0.15f
                if ((player.vx > 0 && !player.facingRight) || (player.vx < 0 && player.facingRight)) {
                    PlayerState.SKIDDING
                } else {
                    PlayerState.RUNNING
                }
            }
            else -> {
                player.walkAnimTimer = 0f
                PlayerState.IDLE
            }
        }
    }

    private fun movePlayerX(dx: Float) {
        player.x += dx
        if (player.x < 0) player.x = 0f

        val bounds = player.getBounds()
        val minTileX = (bounds.left / LevelData.TILE_SIZE).toInt()
        val maxTileX = (bounds.right / LevelData.TILE_SIZE).toInt()
        val minTileY = (bounds.top / LevelData.TILE_SIZE).toInt().coerceAtLeast(0)
        val maxTileY = ((bounds.bottom - 0.1f) / LevelData.TILE_SIZE).toInt().coerceAtMost(level.heightInTiles - 1)

        for (ty in minTileY..maxTileY) {
            for (tx in minTileX..maxTileX) {
                if (tx !in 0 until level.widthInTiles) continue
                val tile = TileType.fromId(level.tiles[ty][tx])

                // Check Flagpole trigger
                if (tile == TileType.FLAGPOLE_POLE || tile == TileType.FLAGPOLE_TOP) {
                    triggerFlagpoleClear(tx)
                    return
                }

                // Check Axe trigger (Bowser Castle clear)
                if (tile == TileType.AXE) {
                    triggerAxeClear(tx, ty)
                    return
                }

                if (tile.solid) {
                    if (dx > 0) { // Moving right
                        player.x = tx * LevelData.TILE_SIZE - player.width - 0.01f
                        player.vx = 0f
                    } else if (dx < 0) { // Moving left
                        player.x = (tx + 1) * LevelData.TILE_SIZE + 0.01f
                        player.vx = 0f
                    }
                }
            }
        }
    }

    private fun movePlayerY(dy: Float) {
        player.y += dy
        player.onGround = false

        val bounds = player.getBounds()
        val minTileX = (bounds.left / LevelData.TILE_SIZE).toInt()
        val maxTileX = (bounds.right / LevelData.TILE_SIZE).toInt()
        val minTileY = (bounds.top / LevelData.TILE_SIZE).toInt().coerceAtLeast(0)
        val maxTileY = ((bounds.bottom - 0.1f) / LevelData.TILE_SIZE).toInt().coerceAtMost(level.heightInTiles - 1)

        for (tx in minTileX..maxTileX) {
            if (tx !in 0 until level.widthInTiles) continue
            for (ty in minTileY..maxTileY) {
                val tile = TileType.fromId(level.tiles[ty][tx])

                // Flagpole trigger
                if (tile == TileType.FLAGPOLE_POLE || tile == TileType.FLAGPOLE_TOP) {
                    triggerFlagpoleClear(tx)
                    return
                }

                // Axe trigger
                if (tile == TileType.AXE) {
                    triggerAxeClear(tx, ty)
                    return
                }

                if (tile.solid) {
                    if (dy > 0) { // Landing on ground
                        player.y = ty * LevelData.TILE_SIZE
                        player.vy = 0f
                        player.onGround = true
                    } else if (dy < 0) { // Bumping head on block
                        player.y = (ty + 1) * LevelData.TILE_SIZE + player.height + 0.01f
                        player.vy = 0f
                        hitBlockFromBelow(tx, ty)
                    }
                }
            }
        }

        // Check landing on moving platforms
        for (plat in movingPlatforms) {
            val pb = plat.getBounds()
            if (player.x + player.width > pb.left && player.x < pb.right) {
                if (player.y >= pb.top && player.y - dy <= pb.top + 4f && player.vy >= 0) {
                    player.y = pb.top
                    player.vy = 0f
                    player.onGround = true
                    player.x += plat.vx
                }
            }
        }
    }

    private fun hitBlockFromBelow(tx: Int, ty: Int) {
        val tile = TileType.fromId(level.tiles[ty][tx])

        when (tile) {
            TileType.QUESTION_COIN -> {
                level.tiles[ty][tx] = TileType.QUESTION_EMPTY.id
                bumpedBlocks.add(BumpedBlock(tx, ty))
                addScore(200, tx * LevelData.TILE_SIZE + 8f, ty * LevelData.TILE_SIZE - 8f)
                addCoin()
                SoundEngine.playCoin()
                spawnCoinParticle(tx * LevelData.TILE_SIZE + 4f, ty * LevelData.TILE_SIZE - 4f)
            }
            TileType.QUESTION_MUSHROOM -> {
                level.tiles[ty][tx] = TileType.QUESTION_EMPTY.id
                bumpedBlocks.add(BumpedBlock(tx, ty))
                SoundEngine.playPowerUp()
                val itemType = if (player.form == PlayerForm.SMALL) ItemType.MUSHROOM_SUPER else ItemType.FIRE_FLOWER
                spawnItem(itemType, tx * LevelData.TILE_SIZE, ty * LevelData.TILE_SIZE)
            }
            TileType.QUESTION_FIRE_FLOWER -> {
                level.tiles[ty][tx] = TileType.QUESTION_EMPTY.id
                bumpedBlocks.add(BumpedBlock(tx, ty))
                SoundEngine.playPowerUp()
                spawnItem(ItemType.FIRE_FLOWER, tx * LevelData.TILE_SIZE, ty * LevelData.TILE_SIZE)
            }
            TileType.QUESTION_STAR -> {
                level.tiles[ty][tx] = TileType.QUESTION_EMPTY.id
                bumpedBlocks.add(BumpedBlock(tx, ty))
                SoundEngine.playPowerUp()
                spawnItem(ItemType.STAR, tx * LevelData.TILE_SIZE, ty * LevelData.TILE_SIZE)
            }
            TileType.BRICK -> {
                if (player.form == PlayerForm.SMALL) {
                    // Small Mario: Bump block and sound
                    bumpedBlocks.add(BumpedBlock(tx, ty))
                    SoundEngine.playBump()
                } else {
                    // Super/Fire Mario: Shatter block into 4 debris fragments!
                    level.tiles[ty][tx] = TileType.AIR.id
                    SoundEngine.playBreakBlock()
                    addScore(50, tx * LevelData.TILE_SIZE + 8f, ty * LevelData.TILE_SIZE)
                    spawnBrickDebris(tx * LevelData.TILE_SIZE, ty * LevelData.TILE_SIZE)
                }
            }
            else -> {
                SoundEngine.playBump()
            }
        }
    }

    private fun spawnItem(type: ItemType, x: Float, y: Float) {
        items.add(
            ItemEntity(
                id = nextEntityId++,
                type = type,
                x = x,
                y = y,
                emergeTargetY = y - LevelData.TILE_SIZE
            )
        )
    }

    private fun spawnCoinParticle(x: Float, y: Float) {
        particles.add(
            Particle(
                x = x,
                y = y,
                vx = 0f,
                vy = -4.5f,
                life = 0.5f,
                maxLife = 0.5f,
                color = 0xFFFFD700,
                size = 12f
            )
        )
    }

    private fun spawnBrickDebris(x: Float, y: Float) {
        val colors = listOf(0xFFB84418, 0xFFE06838)
        val velocities = listOf(
            Pair(-2.2f, -4.5f),
            Pair(2.2f, -4.5f),
            Pair(-1.5f, -2.5f),
            Pair(1.5f, -2.5f)
        )
        for (v in velocities) {
            particles.add(
                Particle(
                    x = x + 4f,
                    y = y + 4f,
                    vx = v.first,
                    vy = v.second,
                    life = 1.0f,
                    maxLife = 1.0f,
                    color = colors.random(),
                    size = 6f
                )
            )
        }
    }

    private fun updateBumpedBlocks() {
        val iterator = bumpedBlocks.iterator()
        while (iterator.hasNext()) {
            val bb = iterator.next()
            bb.bumpOffset += bb.bumpVelocity
            bb.bumpVelocity += 0.5f
            if (bb.bumpOffset >= 0f) {
                bb.bumpOffset = 0f
                iterator.remove()
            }
        }
    }

    private fun updateItems() {
        val iterator = items.iterator()
        while (iterator.hasNext()) {
            val item = iterator.next()
            if (!item.active) {
                iterator.remove()
                continue
            }

            if (item.emerging) {
                item.y -= 0.8f
                if (item.y <= item.emergeTargetY) {
                    item.emerging = false
                }
            } else {
                // Item physics (slide, gravity, bounce for star)
                item.vy = min(5f, item.vy + 0.35f)
                item.x += item.vx
                item.y += item.vy

                // Collide with ground
                val bounds = item.getBounds()
                val bTileX = (item.x / LevelData.TILE_SIZE).toInt()
                val bTileY = (item.y / LevelData.TILE_SIZE).toInt().coerceIn(0, level.heightInTiles - 1)
                if (bTileX in 0 until level.widthInTiles && TileType.fromId(level.tiles[bTileY][bTileX]).solid) {
                    item.y = bTileY * LevelData.TILE_SIZE
                    if (item.type == ItemType.STAR) {
                        item.vy = -3.8f // Star bounce!
                    } else {
                        item.vy = 0f
                    }
                }

                // Reverse at wall
                val sideTileX = ((item.x + if (item.vx > 0) item.width else 0f) / LevelData.TILE_SIZE).toInt()
                val sideTileY = ((item.y - 4f) / LevelData.TILE_SIZE).toInt().coerceIn(0, level.heightInTiles - 1)
                if (sideTileX in 0 until level.widthInTiles && TileType.fromId(level.tiles[sideTileY][sideTileX]).solid) {
                    item.vx = -item.vx
                }
            }

            // Check collision with player
            if (player.getBounds().overlaps(item.getBounds())) {
                item.active = false
                when (item.type) {
                    ItemType.MUSHROOM_SUPER -> {
                        if (player.form == PlayerForm.SMALL) {
                            player.form = PlayerForm.SUPER
                            player.y -= 14f // Adjust height
                        }
                        addScore(1000, item.x, item.y)
                        SoundEngine.playPowerUp()
                    }
                    ItemType.FIRE_FLOWER -> {
                        player.form = PlayerForm.FIRE
                        addScore(1000, item.x, item.y)
                        SoundEngine.playPowerUp()
                    }
                    ItemType.STAR -> {
                        player.starTimer = 10f
                        addScore(1000, item.x, item.y)
                        SoundEngine.playPowerUp()
                    }
                    ItemType.MUSHROOM_1UP -> {
                        lives++
                        addScore(0, item.x, item.y, "1UP")
                        SoundEngine.playPowerUp()
                    }
                    ItemType.COIN -> {
                        addCoin()
                        addScore(200, item.x, item.y)
                        SoundEngine.playCoin()
                    }
                }
            }
        }
    }

    private fun updateProjectiles() {
        val iterator = projectiles.iterator()
        while (iterator.hasNext()) {
            val proj = iterator.next()
            if (!proj.active) {
                iterator.remove()
                continue
            }

            proj.vy = min(5f, proj.vy + 0.35f)
            proj.x += proj.vx
            proj.y += proj.vy
            proj.animTimer += 0.2f

            // Collide with tiles
            val tx = (proj.x / LevelData.TILE_SIZE).toInt()
            val ty = (proj.y / LevelData.TILE_SIZE).toInt().coerceIn(0, level.heightInTiles - 1)

            if (tx !in 0 until level.widthInTiles || proj.y > (level.heightInTiles + 1) * LevelData.TILE_SIZE) {
                proj.active = false
                continue
            }

            if (TileType.fromId(level.tiles[ty][tx]).solid) {
                proj.y = ty * LevelData.TILE_SIZE
                proj.vy = -3.2f // Bounce up!
                proj.bounceCount++
                if (proj.bounceCount > 4) {
                    proj.active = false
                }
            }

            // Check hit enemies
            if (proj.isPlayerFireball) {
                for (enemy in enemies) {
                    if (enemy.isAlive && !enemy.isSquished && proj.getBounds().overlaps(enemy.getBounds())) {
                        proj.active = false
                        enemy.hp--
                        if (enemy.hp <= 0) {
                            defeatEnemy(enemy, kickVx = proj.vx * 0.5f)
                        } else {
                            SoundEngine.playStomp()
                            enemy.vx = -enemy.vx
                        }
                        break
                    }
                }
            }
        }
    }

    private fun updateEnemies(dt: Float) {
        val iterator = enemies.iterator()
        while (iterator.hasNext()) {
            val enemy = iterator.next()
            if (!enemy.isAlive) {
                iterator.remove()
                continue
            }

            // Squished Goomba timer
            if (enemy.isSquished) {
                enemy.squishTimer += dt
                if (enemy.squishTimer > 0.45f) {
                    enemy.isAlive = false
                }
                continue
            }

            // Piranha Plant behavior
            if (enemy.type == EnemyType.PIRANHA_PLANT) {
                enemy.plantTimer += dt
                val cycle = (sin(enemy.plantTimer * 2.0) * 16f).toFloat()
                enemy.plantOffset = cycle.coerceAtLeast(0f)
                continue
            }

            // Bowser Boss AI
            if (enemy.type == EnemyType.BOWSER) {
                enemy.bowserJumpTimer += dt
                enemy.bowserFireTimer += dt

                // Periodic jump
                if (enemy.bowserJumpTimer > 2.5f) {
                    enemy.bowserJumpTimer = 0f
                    enemy.vy = -4.2f
                }
                // Periodic fire breath
                if (enemy.bowserFireTimer > 3.0f) {
                    enemy.bowserFireTimer = 0f
                    projectiles.add(
                        Projectile(
                            id = nextEntityId++,
                            x = enemy.x - 10f,
                            y = enemy.y - 18f,
                            vx = -2.8f,
                            vy = 0f,
                            isPlayerFireball = false
                        )
                    )
                    SoundEngine.playFireball()
                }
            }

            // Apply gravity and movement
            enemy.vy = min(5f, enemy.vy + 0.35f)
            enemy.x += enemy.vx
            enemy.y += enemy.vy
            enemy.walkAnimTimer += abs(enemy.vx) * 0.12f

            // Enemy tile collisions
            val botTileX = (enemy.x / LevelData.TILE_SIZE).toInt()
            val botTileY = (enemy.y / LevelData.TILE_SIZE).toInt().coerceIn(0, level.heightInTiles - 1)
            if (botTileX in 0 until level.widthInTiles && TileType.fromId(level.tiles[botTileY][botTileX]).solid) {
                enemy.y = botTileY * LevelData.TILE_SIZE
                enemy.vy = 0f
            }

            // Wall check & turn
            val sideTileX = ((enemy.x + if (enemy.vx > 0) enemy.width else 0f) / LevelData.TILE_SIZE).toInt()
            val sideTileY = ((enemy.y - 4f) / LevelData.TILE_SIZE).toInt().coerceIn(0, level.heightInTiles - 1)
            if (sideTileX in 0 until level.widthInTiles && TileType.fromId(level.tiles[sideTileY][sideTileX]).solid) {
                enemy.vx = -enemy.vx
                enemy.facingRight = enemy.vx > 0
            }

            // Check interaction with Player
            if (player.state != PlayerState.DEAD && player.getBounds().overlaps(enemy.getBounds())) {
                handlePlayerEnemyCollision(enemy)
            }

            // Moving shell clears other enemies
            if (enemy.type == EnemyType.KOOPA_SHELL && enemy.shellMoving) {
                for (other in enemies) {
                    if (other.id != enemy.id && other.isAlive && !other.isSquished && enemy.getBounds().overlaps(other.getBounds())) {
                        defeatEnemy(other, kickVx = enemy.vx * 0.8f)
                    }
                }
            }
        }
    }

    private fun handlePlayerEnemyCollision(enemy: Enemy) {
        // Player has Star Invincibility: instantly defeat enemy!
        if (player.starTimer > 0f) {
            defeatEnemy(enemy)
            return
        }

        // Stomping on top of enemy (falling down)
        val playerBottom = player.y
        val enemyTop = enemy.y - enemy.height + 6f
        val isStomp = player.vy > 0f && playerBottom <= enemyTop + 8f

        if (isStomp && enemy.type != EnemyType.BOWSER) {
            player.vy = -4.8f // Bounce player up!
            when (enemy.type) {
                EnemyType.GOOMBA -> {
                    enemy.isSquished = true
                    SoundEngine.playStomp()
                    addScore(100, enemy.x, enemy.y - 10f)
                }
                EnemyType.KOOPA_GREEN, EnemyType.KOOPA_RED -> {
                    enemy.type = EnemyType.KOOPA_SHELL
                    enemy.vx = 0f
                    enemy.shellMoving = false
                    SoundEngine.playStomp()
                    addScore(100, enemy.x, enemy.y - 10f)
                }
                EnemyType.KOOPA_SHELL -> {
                    if (!enemy.shellMoving) {
                        // Kick shell!
                        enemy.shellMoving = true
                        enemy.vx = if (player.x < enemy.x) 4.5f else -4.5f
                        SoundEngine.playKick()
                        addScore(400, enemy.x, enemy.y - 10f)
                    } else {
                        // Stop moving shell
                        enemy.shellMoving = false
                        enemy.vx = 0f
                        SoundEngine.playStomp()
                    }
                }
                else -> {}
            }
        } else {
            // Touching moving enemy / shell / bowser / boss
            if (enemy.type == EnemyType.KOOPA_SHELL && !enemy.shellMoving) {
                // Stationary shell kick
                enemy.shellMoving = true
                enemy.vx = if (player.x < enemy.x) 4.5f else -4.5f
                SoundEngine.playKick()
                addScore(400, enemy.x, enemy.y - 10f)
            } else {
                damagePlayer()
            }
        }
    }

    private fun defeatEnemy(enemy: Enemy, kickVx: Float = 2.0f) {
        enemy.isAlive = false
        SoundEngine.playKick()
        addScore(200, enemy.x, enemy.y - 10f)
        // Spawn defeat flip particle
        particles.add(
            Particle(
                x = enemy.x,
                y = enemy.y,
                vx = kickVx,
                vy = -4.0f,
                life = 1.0f,
                maxLife = 1.0f,
                color = 0xFFFF4500,
                size = enemy.width
            )
        )
    }

    private fun damagePlayer() {
        if (player.invulnerableTimer > 0f || player.state == PlayerState.DEAD) return

        if (player.form == PlayerForm.FIRE) {
            player.form = PlayerForm.SUPER
            player.invulnerableTimer = 2.0f
            SoundEngine.playPowerDown()
        } else if (player.form == PlayerForm.SUPER) {
            player.form = PlayerForm.SMALL
            player.invulnerableTimer = 2.0f
            SoundEngine.playPowerDown()
        } else {
            // Small Mario dies
            killPlayer()
        }
    }

    fun killPlayer() {
        if (player.state == PlayerState.DEAD) return
        player.state = PlayerState.DEAD
        player.vy = -6.5f
        player.vx = 0f
        player.deathTimer = 0f
        SoundEngine.playPlayerDeath()
    }

    private fun updatePlayerDeath(dt: Float) {
        player.deathTimer += dt
        if (player.deathTimer > 0.3f) {
            player.vy += 0.35f
            player.y += player.vy
        }
        if (player.deathTimer > 2.8f) {
            lives--
            if (lives > 0) {
                resetLevel(level)
            } else {
                gameMode = GameMode.GAME_OVER
            }
        }
    }

    private fun triggerFlagpoleClear(poleX: Int) {
        if (gameMode == GameMode.STAGE_CLEAR) return
        gameMode = GameMode.STAGE_CLEAR
        stageClearTimer = 0f
        player.x = poleX * LevelData.TILE_SIZE - 4f
        player.vx = 0f
        player.vy = 1.8f
        player.state = PlayerState.FLAG_SLIDE
        castleWalkTargetX = (level.castleTileX + 2) * LevelData.TILE_SIZE
        SoundEngine.playStageClear()
        addScore(1000, player.x, player.y)
    }

    private fun triggerAxeClear(axeX: Int, axeY: Int) {
        if (gameMode == GameMode.STAGE_CLEAR) return
        // Cut bridge
        for (x in 100..118) {
            if (x < level.widthInTiles) {
                level.tiles[10][x] = TileType.AIR.id
            }
        }
        // Bowser falls into lava
        for (enemy in enemies) {
            if (enemy.type == EnemyType.BOWSER) {
                enemy.vy = 4.0f
                defeatEnemy(enemy)
            }
        }
        triggerFlagpoleClear(axeX + 2)
    }

    private fun updateStageClearSequence(dt: Float) {
        stageClearTimer += dt
        when (player.state) {
            PlayerState.FLAG_SLIDE -> {
                player.y += 1.8f
                if (player.y >= 12 * LevelData.TILE_SIZE) {
                    player.y = 12 * LevelData.TILE_SIZE
                    player.x += 16f
                    player.state = PlayerState.WALKING_TO_CASTLE
                    player.facingRight = true
                }
            }
            PlayerState.WALKING_TO_CASTLE -> {
                player.x += 1.5f
                player.walkAnimTimer += 0.15f
                if (player.x >= castleWalkTargetX) {
                    player.state = PlayerState.IDLE
                    // Convert remaining time to score
                    if (timeLeft > 0) {
                        val convert = min(50f, timeLeft)
                        timeLeft -= convert
                        score += (convert * 50).toInt()
                        SoundEngine.playCoin()
                    }
                }
            }
            else -> {}
        }
    }

    private fun updateMovingPlatforms() {
        for (plat in movingPlatforms) {
            plat.x += plat.vx
            plat.y += plat.vy
            if (plat.x < plat.minX || plat.x > plat.maxX) plat.vx = -plat.vx
            if (plat.y < plat.minY || plat.y > plat.maxY) plat.vy = -plat.vy
        }
    }

    private fun updateParticles(dt: Float) {
        val iterator = particles.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            p.life -= dt
            p.x += p.vx
            p.y += p.vy
            if (p.text == null) p.vy += 0.2f // Particle gravity
            if (p.life <= 0f) {
                iterator.remove()
            }
        }
    }

    fun addScore(points: Int, x: Float, y: Float, customText: String? = null) {
        score += points
        val text = customText ?: "+$points"
        particles.add(
            Particle(
                x = x,
                y = y - 10f,
                vx = 0f,
                vy = -0.8f,
                life = 0.7f,
                maxLife = 0.7f,
                color = 0xFFFFFFFF,
                size = 14f,
                text = text
            )
        )
    }

    fun addCoin() {
        coins++
        if (coins >= 100) {
            coins = 0
            lives++
            SoundEngine.playPowerUp()
        }
    }
}
private fun sin(x: Double): Double = kotlin.math.sin(x)
