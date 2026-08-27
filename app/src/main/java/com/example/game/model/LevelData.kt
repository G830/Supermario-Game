package com.example.game.model

/**
 * Level builder providing authentic classic stage layouts:
 * - World 1-1: Classic Overworld grassland with pipes, mystery blocks, Goombas, Koopas, flagpole & castle.
 * - World 1-2: Underground Cave with breakable ceiling, piranha plants, bonus coin rooms, pipe warp.
 * - World 1-3: Athletic Mushroom Peaks with moving lifts and high jumps.
 * - World 1-4: Bowser's Castle with fire bars, lava pits, bridge, axe, and Bowser boss battle!
 */
object LevelData {
    const val TILE_SIZE = 16f
    const val LEVEL_HEIGHT = 15 // 15 tiles = 240px

    fun getLevel(world: Int, stage: Int): Level {
        return when ("$world-$stage") {
            "1-1" -> createWorld1_1()
            "1-2" -> createWorld1_2()
            "1-3" -> createWorld1_3()
            "1-4" -> createWorld1_4()
            else -> createWorld1_1()
        }
    }

    fun getAllStages(): List<Pair<Int, Int>> = listOf(
        Pair(1, 1),
        Pair(1, 2),
        Pair(1, 3),
        Pair(1, 4)
    )

    private fun createWorld1_1(): Level {
        val width = 215
        val height = LEVEL_HEIGHT
        val tiles = Array(height) { IntArray(width) { TileType.AIR.id } }
        val enemies = mutableListOf<EnemySpawn>()

        // Floor ground
        for (x in 0 until width) {
            // Pits at x=69..71 and x=86..88 and x=153..154
            if ((x in 69..71) || (x in 86..88) || (x in 153..155)) continue

            tiles[13][x] = TileType.GROUND_TOP.id
            tiles[14][x] = TileType.GROUND_SUB.id
        }

        // First ? block at x=16
        tiles[9][16] = TileType.QUESTION_COIN.id

        // Row of blocks at x=20..24 (? MUSHROOM, BRICK, ?, BRICK, ?)
        tiles[9][20] = TileType.BRICK.id
        tiles[9][21] = TileType.QUESTION_MUSHROOM.id
        tiles[9][22] = TileType.BRICK.id
        tiles[9][23] = TileType.QUESTION_COIN.id
        tiles[9][24] = TileType.BRICK.id

        // High ? block at x=22
        tiles[5][22] = TileType.QUESTION_COIN.id

        // Goombas
        enemies.add(EnemySpawn(EnemyType.GOOMBA, 22, 12))
        enemies.add(EnemySpawn(EnemyType.GOOMBA, 40, 12))
        enemies.add(EnemySpawn(EnemyType.GOOMBA, 51, 12))
        enemies.add(EnemySpawn(EnemyType.GOOMBA, 53, 12))
        enemies.add(EnemySpawn(EnemyType.KOOPA_GREEN, 78, 12))
        enemies.add(EnemySpawn(EnemyType.GOOMBA, 96, 12))
        enemies.add(EnemySpawn(EnemyType.GOOMBA, 98, 12))
        enemies.add(EnemySpawn(EnemyType.KOOPA_RED, 125, 12))
        enemies.add(EnemySpawn(EnemyType.GOOMBA, 160, 12))

        // Pipe 1 (height 2) at x=28
        placePipe(tiles, 28, 13, 2)
        // Pipe 2 (height 3) at x=38
        placePipe(tiles, 38, 13, 3)
        // Pipe 3 (height 4) at x=46
        placePipe(tiles, 46, 13, 4)
        // Pipe 4 (height 4) at x=57
        placePipe(tiles, 57, 13, 4)

        // Block formation 2 (x=77..84)
        tiles[9][77] = TileType.BRICK.id
        tiles[9][78] = TileType.QUESTION_FIRE_FLOWER.id
        tiles[9][79] = TileType.BRICK.id
        for (bx in 80..87) {
            tiles[5][bx] = TileType.BRICK.id
        }
        tiles[5][88] = TileType.QUESTION_STAR.id

        // Brick platform at x=91..94
        for (bx in 91..94) {
            tiles[5][bx] = TileType.BRICK.id
        }
        tiles[9][94] = TileType.BRICK.id
        tiles[9][95] = TileType.BRICK.id

        // ? blocks with 10 coins / 1-up
        tiles[9][100] = TileType.QUESTION_COIN.id
        tiles[9][106] = TileType.QUESTION_COIN.id
        tiles[9][109] = TileType.QUESTION_COIN.id
        tiles[9][112] = TileType.QUESTION_MUSHROOM.id
        tiles[5][118] = TileType.QUESTION_COIN.id

        // Staircase 1 (x=134..137)
        for (step in 1..4) {
            val sx = 133 + step
            for (sy in (13 - step)..12) {
                tiles[sy][sx] = TileType.HARD_BLOCK.id
            }
        }

        // Down staircase (x=140..143)
        for (step in 1..4) {
            val sx = 139 + step
            for (sy in (9 + step)..12) {
                tiles[sy][sx] = TileType.HARD_BLOCK.id
            }
        }

        // Staircase 2 before pit (x=148..152)
        for (step in 1..4) {
            val sx = 148 + step
            for (sy in (13 - step)..12) {
                tiles[sy][sx] = TileType.HARD_BLOCK.id
            }
        }

        // Final giant staircase to flagpole (x=181..188)
        for (step in 1..8) {
            val sx = 180 + step
            for (sy in (13 - step)..12) {
                tiles[sy][sx] = TileType.HARD_BLOCK.id
            }
        }

        // Flagpole at x=198
        tiles[12][198] = TileType.FLAGPOLE_BASE.id
        for (fy in 3..11) {
            tiles[fy][198] = TileType.FLAGPOLE_POLE.id
        }
        tiles[2][198] = TileType.FLAGPOLE_TOP.id

        // Castle at x=202..208
        placeCastle(tiles, 202, 13)

        return Level(
            world = 1,
            stage = 1,
            name = "World 1-1",
            widthInTiles = width,
            heightInTiles = height,
            theme = LevelTheme.OVERWORLD,
            timeLimit = 300,
            tiles = tiles,
            spawnX = 40f,
            spawnY = 192f,
            flagpoleTileX = 198,
            castleTileX = 202,
            initialEnemies = enemies
        )
    }

    private fun createWorld1_2(): Level {
        val width = 180
        val height = LEVEL_HEIGHT
        val tiles = Array(height) { IntArray(width) { TileType.AIR.id } }
        val enemies = mutableListOf<EnemySpawn>()

        // Floor ground & solid ceiling
        for (x in 0 until width) {
            tiles[0][x] = TileType.BRICK.id
            tiles[1][x] = TileType.BRICK.id
            if (x in 45..47 || x in 82..85) continue // Underground lava/pits
            tiles[13][x] = TileType.GROUND_TOP.id
            tiles[14][x] = TileType.GROUND_SUB.id
        }

        // Entry pipe
        placePipe(tiles, 8, 13, 3)

        // Cavern brick formations and piranhas
        for (x in 15..28) {
            tiles[8][x] = TileType.BRICK.id
            if (x % 3 == 0) tiles[8][x] = TileType.QUESTION_COIN.id
        }
        tiles[8][20] = TileType.QUESTION_MUSHROOM.id

        enemies.add(EnemySpawn(EnemyType.GOOMBA, 22, 12))
        enemies.add(EnemySpawn(EnemyType.KOOPA_GREEN, 32, 12))

        // Pipes with piranhas
        placePipe(tiles, 38, 13, 3)
        enemies.add(EnemySpawn(EnemyType.PIRANHA_PLANT, 38, 10))

        placePipe(tiles, 55, 13, 4)
        enemies.add(EnemySpawn(EnemyType.PIRANHA_PLANT, 55, 9))

        placePipe(tiles, 70, 13, 2)

        // Brick stairs & coins
        for (bx in 88..98) {
            tiles[9][bx] = TileType.BRICK.id
            tiles[5][bx] = TileType.QUESTION_COIN.id
        }
        tiles[9][93] = TileType.QUESTION_FIRE_FLOWER.id

        enemies.add(EnemySpawn(EnemyType.GOOMBA, 90, 8))
        enemies.add(EnemySpawn(EnemyType.KOOPA_RED, 110, 12))
        enemies.add(EnemySpawn(EnemyType.GOOMBA, 120, 12))

        // Exit staircase & pipe
        for (step in 1..5) {
            val sx = 145 + step
            for (sy in (13 - step)..12) {
                tiles[sy][sx] = TileType.HARD_BLOCK.id
            }
        }

        // Flagpole at x=165
        tiles[12][165] = TileType.FLAGPOLE_BASE.id
        for (fy in 3..11) {
            tiles[fy][165] = TileType.FLAGPOLE_POLE.id
        }
        tiles[2][165] = TileType.FLAGPOLE_TOP.id
        placeCastle(tiles, 169, 13)

        return Level(
            world = 1,
            stage = 2,
            name = "World 1-2",
            widthInTiles = width,
            heightInTiles = height,
            theme = LevelTheme.UNDERGROUND,
            timeLimit = 300,
            tiles = tiles,
            spawnX = 40f,
            spawnY = 192f,
            flagpoleTileX = 165,
            castleTileX = 169,
            initialEnemies = enemies
        )
    }

    private fun createWorld1_3(): Level {
        val width = 175
        val height = LEVEL_HEIGHT
        val tiles = Array(height) { IntArray(width) { TileType.AIR.id } }
        val enemies = mutableListOf<EnemySpawn>()

        // Starting island
        for (x in 0..18) {
            tiles[13][x] = TileType.GROUND_TOP.id
            tiles[14][x] = TileType.GROUND_SUB.id
        }

        // High mushroom platforms
        placeMushroomPlatform(tiles, 24, 9, 6)
        placeMushroomPlatform(tiles, 35, 6, 8)
        placeMushroomPlatform(tiles, 49, 10, 5)
        placeMushroomPlatform(tiles, 60, 5, 7)
        placeMushroomPlatform(tiles, 74, 8, 6)
        placeMushroomPlatform(tiles, 86, 6, 9)
        placeMushroomPlatform(tiles, 102, 9, 7)
        placeMushroomPlatform(tiles, 116, 5, 8)
        placeMushroomPlatform(tiles, 130, 8, 6)

        // Question blocks on platforms
        tiles[5][26] = TileType.QUESTION_MUSHROOM.id
        tiles[2][38] = TileType.QUESTION_COIN.id
        tiles[2][39] = TileType.QUESTION_COIN.id
        tiles[4][76] = TileType.QUESTION_FIRE_FLOWER.id
        tiles[2][89] = TileType.QUESTION_STAR.id

        // Enemies on mushrooms
        enemies.add(EnemySpawn(EnemyType.KOOPA_RED, 27, 8))
        enemies.add(EnemySpawn(EnemyType.KOOPA_GREEN, 38, 5))
        enemies.add(EnemySpawn(EnemyType.GOOMBA, 63, 4))
        enemies.add(EnemySpawn(EnemyType.KOOPA_RED, 76, 7))
        enemies.add(EnemySpawn(EnemyType.KOOPA_GREEN, 105, 8))

        // Landing island & Flagpole
        for (x in 140..174) {
            tiles[13][x] = TileType.GROUND_TOP.id
            tiles[14][x] = TileType.GROUND_SUB.id
        }

        for (step in 1..6) {
            val sx = 145 + step
            for (sy in (13 - step)..12) {
                tiles[sy][sx] = TileType.HARD_BLOCK.id
            }
        }

        tiles[12][160] = TileType.FLAGPOLE_BASE.id
        for (fy in 3..11) {
            tiles[fy][160] = TileType.FLAGPOLE_POLE.id
        }
        tiles[2][160] = TileType.FLAGPOLE_TOP.id
        placeCastle(tiles, 164, 13)

        return Level(
            world = 1,
            stage = 3,
            name = "World 1-3",
            widthInTiles = width,
            heightInTiles = height,
            theme = LevelTheme.ATHLETIC,
            timeLimit = 300,
            tiles = tiles,
            spawnX = 40f,
            spawnY = 192f,
            flagpoleTileX = 160,
            castleTileX = 164,
            initialEnemies = enemies
        )
    }

    private fun createWorld1_4(): Level {
        val width = 160
        val height = LEVEL_HEIGHT
        val tiles = Array(height) { IntArray(width) { TileType.AIR.id } }
        val enemies = mutableListOf<EnemySpawn>()

        // Castle roof / walls
        for (x in 0 until width) {
            tiles[0][x] = TileType.BRICK.id
            tiles[1][x] = TileType.BRICK.id
            // Lava pits
            if (x in 25..35 || x in 60..70 || x in 100..120) {
                tiles[13][x] = TileType.LAVA_SURFACE.id
                tiles[14][x] = TileType.LAVA_DEEP.id
            } else {
                tiles[13][x] = TileType.HARD_BLOCK.id
                tiles[14][x] = TileType.HARD_BLOCK.id
            }
        }

        // Castle brick corridors
        for (x in 10..22) {
            tiles[8][x] = TileType.BRICK.id
        }
        tiles[8][15] = TileType.QUESTION_MUSHROOM.id

        // Stepping stones over first lava
        tiles[9][28] = TileType.HARD_BLOCK.id
        tiles[9][32] = TileType.HARD_BLOCK.id

        // Mid section
        for (x in 40..55) {
            tiles[8][x] = TileType.BRICK.id
            tiles[4][x] = TileType.BRICK.id
        }
        tiles[8][48] = TileType.QUESTION_FIRE_FLOWER.id

        // Stepping stones over second lava
        tiles[8][63] = TileType.HARD_BLOCK.id
        tiles[8][67] = TileType.HARD_BLOCK.id

        // Bridge over boss lava pit (x=100..118)
        for (x in 100..118) {
            tiles[10][x] = TileType.BRIDGE.id
        }

        // Axe to drop the bridge at x=122
        tiles[9][122] = TileType.AXE.id

        // Boss room walls
        for (y in 2..12) {
            tiles[y][125] = TileType.HARD_BLOCK.id
        }
        tiles[10][125] = TileType.CASTLE_DOOR.id
        tiles[11][125] = TileType.CASTLE_DOOR.id
        tiles[12][125] = TileType.CASTLE_DOOR.id

        // Toad / Princess holding chamber at x=135..155
        for (x in 126..155) {
            tiles[13][x] = TileType.HARD_BLOCK.id
            tiles[14][x] = TileType.HARD_BLOCK.id
        }

        // Bowser boss spawn on bridge
        enemies.add(EnemySpawn(EnemyType.BOWSER, 110, 9))

        return Level(
            world = 1,
            stage = 4,
            name = "World 1-4 (Castle)",
            widthInTiles = width,
            heightInTiles = height,
            theme = LevelTheme.CASTLE,
            timeLimit = 300,
            tiles = tiles,
            spawnX = 40f,
            spawnY = 192f,
            flagpoleTileX = 122,
            castleTileX = 135,
            hasBoss = true,
            initialEnemies = enemies
        )
    }

    private fun placePipe(tiles: Array<IntArray>, startX: Int, groundY: Int, height: Int) {
        val topY = groundY - height
        tiles[topY][startX] = TileType.PIPE_TOP_LEFT.id
        tiles[topY][startX + 1] = TileType.PIPE_TOP_RIGHT.id
        for (y in (topY + 1) until groundY) {
            tiles[y][startX] = TileType.PIPE_BODY_LEFT.id
            tiles[y][startX + 1] = TileType.PIPE_BODY_RIGHT.id
        }
    }

    private fun placeMushroomPlatform(tiles: Array<IntArray>, startX: Int, topY: Int, width: Int) {
        tiles[topY][startX] = TileType.MUSHROOM_PLATFORM_LEFT.id
        for (x in (startX + 1) until (startX + width - 1)) {
            tiles[topY][x] = TileType.MUSHROOM_PLATFORM_MID.id
        }
        tiles[topY][startX + width - 1] = TileType.MUSHROOM_PLATFORM_RIGHT.id
        val midX = startX + width / 2
        for (y in (topY + 1)..14) {
            tiles[y][midX] = TileType.MUSHROOM_STEM.id
        }
    }

    private fun placeCastle(tiles: Array<IntArray>, startX: Int, groundY: Int) {
        val castleHeight = 5
        val castleWidth = 5
        val topY = groundY - castleHeight

        for (y in topY until groundY) {
            for (x in startX until (startX + castleWidth)) {
                tiles[y][x] = TileType.CASTLE_BRICK.id
            }
        }
        // Roof battlements
        tiles[topY][startX] = TileType.CASTLE_ROOF.id
        tiles[topY][startX + 2] = TileType.CASTLE_ROOF.id
        tiles[topY][startX + 4] = TileType.CASTLE_ROOF.id

        // Door
        tiles[groundY - 1][startX + 2] = TileType.CASTLE_DOOR.id
        tiles[groundY - 2][startX + 2] = TileType.CASTLE_DOOR.id
    }
}
