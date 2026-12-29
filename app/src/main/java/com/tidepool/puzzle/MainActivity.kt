package com.tidepool.puzzle

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tidepool.puzzle.ui.GameScreen
import com.tidepool.puzzle.ui.HomeScreen
import com.tidepool.puzzle.ui.theme.TidepoolTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { TidepoolTheme { App() } }
    }
}

@Composable
fun App(vm: GameViewModel = viewModel()) {
    val home by vm.home.collectAsStateWithLifecycle()
    val game by vm.game.collectAsStateWithLifecycle()
    var inGame by rememberSaveable { mutableStateOf(false) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.safeDrawingPadding()) {
            if (inGame && game.mode != null) {
                BackHandler { inGame = false }
                GameScreen(
                    state = game,
                    onBack = { inGame = false },
                    onTap = vm::tap,
                    onPlace = vm::place,
                    onDragStart = vm::dragStart,
                    onDragOver = vm::dragOver,
                    onUndo = vm::undo,
                    onRestart = vm::restart,
                    onNext = vm::next,
                )
            } else {
                HomeScreen(
                    state = home,
                    onPlayLevel = { vm.start(GameMode.Level(it)); inGame = true },
                    onFreePlay = { vm.start(GameMode.Free(it)); inGame = true },
                    onAutoCross = vm::setAutoCross,
                )
            }
        }
    }
}
