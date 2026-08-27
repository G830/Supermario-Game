package com.example.game.model

import androidx.compose.ui.geometry.Rect

enum class TileType(val id: Int, val solid: Boolean) {
    AIR(0, false),
    GROUND_TOP(1, true),
    GROUND_SUB(2, true),
    BRICK(3, true),
    QUESTION_COIN(4, true),
    QUESTION_MUSHROOM(5, true),
    QUESTION_FIRE_FLOWER(6, true),
    QUESTION_STAR(7, true),
    QUESTION_EMPTY(8, true),
    HARD_BLOCK(9, true),
    PIPE_TOP_LEFT(10, true),
    PIPE_TOP_RIGHT(11, true),
    PIPE_BODY_LEFT(12, true),
    PIPE_BODY_RIGHT(13, true),
    FLAGPOLE_TOP(14, false),
    FLAGPOLE_POLE(15, false),
    FLAGPOLE_BASE(16, true),
    CASTLE_BRICK(17, false),
    CASTLE_DOOR(18, false),
    CASTLE_ROOF(19, false),
    LAVA_SURFACE(20, false),
    LAVA_DEEP(21, false),
    BRIDGE(22, true),
    AXE(23, false),
    MUSHROOM_PLATFORM_LEFT(24, true),
    MUSHROOM_PLATFORM_MID(25, true),
    MUSHROOM_PLATFORM_RIGHT(26, true),
    MUSHROOM_STEM(27, false);

    companion object {
        fun fromId(id: Int): TileType = entries.find { it.id == id } ?: AIR
    }
}

enum class PlayerForm {
    SMALL,
    SUPER,
    FIRE
}

enum class PlayerState {
    IDLE,
    RUNNING,
    SKIDDING,
    JUMPING,
    FALLING,
    CROUCHING,
    FLAG_SLIDE,
    WALKING_TO_CASTLE,
    PIPE_ENTER,
    PIPE_EXIT,
    DEAD
}

data class Player(
    var x: Float = 40f,
    var y: Float = 300f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var form: PlayerForm = PlayerForm.SMALL,
    var state: PlayerState = PlayerState.IDLE,
    var facingRight: Boolean = true,
    var onGround: Boolean = false,
    var isDucking: Boolean = false,
    var walkAnimTimer: Float = 0f,
    var invulnerableTimer: Float = 0f,
    var starTimer: Float = 0f,
    var deathTimer: Float = 0f,
    var pipeTimer: Float = 0f,
    var pipeTargetX: Float = 0f,
    var pipeTargetY: Float = 0f,
    var isUnderground: Boolean = false
) {
    val width: Float get() = 14f
    val height: Float get() = if (form == PlayerForm.SMALL || isDucking) 15f else 28f

    fun getBounds(): Rect = Rect(x, y - height, x + width, y)
}

enum class EnemyType {
    GOOMBA,
    KOOPA_GREEN,
    KOOPA_RED,
    KOOPA_SHELL,
    PIRANHA_PLANT,
    BOWSER
}

data class Enemy(
    val id: Long,
    var type: EnemyType,
    var x: Float,
    var y: Float,
    var vx: Float = -0.7f,
    var vy: Float = 0f,
    var isAlive: Boolean = true,
    var isSquished: Boolean = false,
    var squishTimer: Float = 0f,
    var shellMoving: Boolean = false,
    var facingRight: Boolean = false,
    var walkAnimTimer: Float = 0f,
    var hp: Int = 1,
    var plantOffset: Float = 0f,
    var plantTimer: Float = 0f,
    var bowserJumpTimer: Float = 0f,
    var bowserFireTimer: Float = 0f
) {
    val width: Float
        get() = when (type) {
            EnemyType.GOOMBA -> 16f
            EnemyType.KOOPA_GREEN, EnemyType.KOOPA_RED -> 16f
            EnemyType.KOOPA_SHELL -> 16f
            EnemyType.PIRANHA_PLANT -> 16f
            EnemyType.BOWSER -> 32f
        }

    val height: Float
        get() = when (type) {
            EnemyType.GOOMBA -> if (isSquished) 8f else 16f
            EnemyType.KOOPA_GREEN, EnemyType.KOOPA_RED -> 24f
            EnemyType.KOOPA_SHELL -> 14f
            EnemyType.PIRANHA_PLANT -> 24f
            EnemyType.BOWSER -> 32f
        }

    fun getBounds(): Rect = Rect(x, y - height, x + width, y)
}

enum class ItemType {
    MUSHROOM_SUPER,
    MUSHROOM_1UP,
    FIRE_FLOWER,
    STAR,
    COIN
}

data class ItemEntity(
    val id: Long,
    val type: ItemType,
    var x: Float,
    var y: Float,
    var vx: Float = 1.0f,
    var vy: Float = 0f,
    var emerging: Boolean = true,
    var emergeTargetY: Float = 0f,
    var active: Boolean = true,
    var animTimer: Float = 0f
) {
    val width: Float get() = 14f
    val height: Float get() = 14f
    fun getBounds(): Rect = Rect(x, y - height, x + width, y)
}

data class Projectile(
    val id: Long,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val isPlayerFireball: Boolean = true,
    var active: Boolean = true,
    var bounceCount: Int = 0,
    var animTimer: Float = 0f
) {
    val width: Float get() = 8f
    val height: Float get() = 8f
    fun getBounds(): Rect = Rect(x, y - height, x + width, y)
}

data class BumpedBlock(
    val tileX: Int,
    val tileY: Int,
    var bumpOffset: Float = 0f,
    var bumpVelocity: Float = -2.5f,
    var isDone: Boolean = false
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val color: Long,
    val size: Float,
    val text: String? = null
)

data class MovingPlatform(
    val id: Long,
    var x: Float,
    var y: Float,
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
    var vx: Float,
    var vy: Float,
    val width: Float = 48f,
    val height: Float = 8f
) {
    fun getBounds(): Rect = Rect(x, y - height, x + width, y)
}

data class ControllerState(
    var left: Boolean = false,
    var right: Boolean = false,
    var down: Boolean = false,
    var jump: Boolean = false,
    var jumpHeld: Boolean = false,
    var action: Boolean = false, // Dash / Shoot
    var pause: Boolean = false
)

enum class GameMode {
    MENU,
    STAGE_SELECT,
    PLAYING,
    PAUSED,
    STAGE_CLEAR,
    GAME_OVER,
    EDITOR
}

data class Level(
    val world: Int,
    val stage: Int,
    val name: String,
    val widthInTiles: Int,
    val heightInTiles: Int,
    val theme: LevelTheme,
    val timeLimit: Int = 300,
    val tiles: Array<IntArray>,
    val spawnX: Float = 40f,
    val spawnY: Float = 208f,
    val flagpoleTileX: Int = 190,
    val castleTileX: Int = 202,
    val hasBoss: Boolean = false,
    val initialEnemies: List<EnemySpawn> = emptyList(),
    val movingPlatforms: List<MovingPlatform> = emptyList(),
    val pipeWarps: List<PipeWarp> = emptyList()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Level) return false
        return world == other.world && stage == other.stage && name == other.name
    }

    override fun hashCode(): Int {
        var result = world
        result = 31 * result + stage
        result = 31 * result + name.hashCode()
        return result
    }
}

enum class LevelTheme {
    OVERWORLD,
    UNDERGROUND,
    ATHLETIC,
    CASTLE
}

data class EnemySpawn(
    val type: EnemyType,
    val tileX: Int,
    val tileY: Int
)

data class PipeWarp(
    val entryTileX: Int,
    val entryTileY: Int,
    val targetLevelType: LevelTheme,
    val targetSpawnX: Float,
    val targetSpawnY: Float,
    val isExit: Boolean = false
)
