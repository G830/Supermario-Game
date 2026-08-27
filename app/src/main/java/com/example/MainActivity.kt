package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.game.model.GameMode
import com.example.game.model.Level
import com.example.game.model.LevelData
import com.example.game.storage.GameStorage
import com.example.game.ui.GameScreen
import com.example.game.ui.LevelEditorScreen
import com.example.game.ui.StageSelectScreen
import com.example.ui.theme.MyApplicationTheme

enum class ScreenState {
    STAGE_SELECT,
    PLAYING,
    LEVEL_EDITOR
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        GameStorage.init(applicationContext)

        setContent {
            MyApplicationTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MainAppNav()
                }
            }
        }
    }
}

@Composable
fun MainAppNav() {
    var screenState by remember { mutableStateOf(ScreenState.STAGE_SELECT) }
    var currentLevel by remember { mutableStateOf(LevelData.getLevel(1, 1)) }

    when (screenState) {
        ScreenState.STAGE_SELECT -> {
            StageSelectScreen(
                onSelectStage = { world, stage ->
                    currentLevel = LevelData.getLevel(world, stage)
                    screenState = ScreenState.PLAYING
                },
                onOpenEditor = {
                    screenState = ScreenState.LEVEL_EDITOR
                },
                onPlayCustom = { level ->
                    currentLevel = level
                    screenState = ScreenState.PLAYING
                }
            )
        }
        ScreenState.PLAYING -> {
            GameScreen(
                initialLevel = currentLevel,
                onBackToMenu = {
                    screenState = ScreenState.STAGE_SELECT
                },
                onNextStage = { nextWorld, nextStage ->
                    val stages = LevelData.getAllStages()
                    val nextExists = stages.any { it.first == nextWorld && it.second == nextStage }
                    if (nextExists) {
                        currentLevel = LevelData.getLevel(nextWorld, nextStage)
                    } else {
                        // All stages beaten, back to menu or start world 1-1
                        screenState = ScreenState.STAGE_SELECT
                    }
                }
            )
        }
        ScreenState.LEVEL_EDITOR -> {
            LevelEditorScreen(
                onPlayCustomLevel = { customLevel ->
                    currentLevel = customLevel
                    screenState = ScreenState.PLAYING
                },
                onBackToMenu = {
                    screenState = ScreenState.STAGE_SELECT
                }
            )
        }
    }
}
