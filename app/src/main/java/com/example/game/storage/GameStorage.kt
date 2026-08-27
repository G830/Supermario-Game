package com.example.game.storage

import android.content.Context
import android.content.SharedPreferences
import com.example.game.model.Level
import com.example.game.model.LevelTheme

object GameStorage {
    private const val PREFS_NAME = "super_plumber_prefs"
    private const val KEY_HIGH_SCORE = "high_score"
    private const val KEY_COINS = "total_coins"
    private const val KEY_UNLOCKED_WORLD = "unlocked_world"
    private const val KEY_UNLOCKED_STAGE = "unlocked_stage"
    private const val KEY_SHOW_TOUCH_CONTROLS = "show_touch_controls"
    private const val KEY_TOUCH_OPACITY = "touch_opacity"
    private const val KEY_CUSTOM_LEVEL_DATA = "custom_level_tiles"

    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getHighScore(): Int = prefs?.getInt(KEY_HIGH_SCORE, 0) ?: 0

    fun saveScoreIfHigh(score: Int): Boolean {
        val current = getHighScore()
        if (score > current) {
            prefs?.edit()?.putInt(KEY_HIGH_SCORE, score)?.apply()
            return true
        }
        return false
    }

    fun getTotalCoins(): Int = prefs?.getInt(KEY_COINS, 0) ?: 0

    fun addCoins(amount: Int) {
        val current = getTotalCoins()
        prefs?.edit()?.putInt(KEY_COINS, current + amount)?.apply()
    }

    fun getUnlockedWorld(): Int = prefs?.getInt(KEY_UNLOCKED_WORLD, 1) ?: 1
    fun getUnlockedStage(): Int = prefs?.getInt(KEY_UNLOCKED_STAGE, 1) ?: 1

    fun unlockStage(world: Int, stage: Int) {
        val curW = getUnlockedWorld()
        val curS = getUnlockedStage()
        if (world > curW || (world == curW && stage > curS)) {
            prefs?.edit()
                ?.putInt(KEY_UNLOCKED_WORLD, world)
                ?.putInt(KEY_UNLOCKED_STAGE, stage)
                ?.apply()
        }
    }

    fun isShowTouchControls(): Boolean = prefs?.getBoolean(KEY_SHOW_TOUCH_CONTROLS, true) ?: true

    fun setShowTouchControls(show: Boolean) {
        prefs?.edit()?.putBoolean(KEY_SHOW_TOUCH_CONTROLS, show)?.apply()
    }

    fun getTouchOpacity(): Float = prefs?.getFloat(KEY_TOUCH_OPACITY, 0.75f) ?: 0.75f

    fun setTouchOpacity(opacity: Float) {
        prefs?.edit()?.putFloat(KEY_TOUCH_OPACITY, opacity)?.apply()
    }

    fun saveCustomLevel(tiles: Array<IntArray>) {
        val sb = StringBuilder()
        for (row in tiles) {
            sb.append(row.joinToString(","))
            sb.append(";")
        }
        prefs?.edit()?.putString(KEY_CUSTOM_LEVEL_DATA, sb.toString())?.apply()
    }

    fun loadCustomLevel(): Level? {
        val data = prefs?.getString(KEY_CUSTOM_LEVEL_DATA, null) ?: return null
        return try {
            val rows = data.split(";").filter { it.isNotEmpty() }
            val height = rows.size
            val width = rows[0].split(",").size
            val tiles = Array(height) { r ->
                val cols = rows[r].split(",")
                IntArray(width) { c -> cols[c].toInt() }
            }
            Level(
                world = 9,
                stage = 1,
                name = "Custom Sandbox",
                widthInTiles = width,
                heightInTiles = height,
                theme = LevelTheme.OVERWORLD,
                timeLimit = 300,
                tiles = tiles,
                flagpoleTileX = width - 8,
                castleTileX = width - 5
            )
        } catch (_: Exception) {
            null
        }
    }
}
