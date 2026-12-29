package io.github.siesta5787.pawdoku

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.siesta5787.pawdoku.ui.GameScreen
import io.github.siesta5787.pawdoku.ui.HomeScreen
import io.github.siesta5787.pawdoku.ui.LocalAnimalTheme
import io.github.siesta5787.pawdoku.ui.StatsScreen
import io.github.siesta5787.pawdoku.ui.theme.PawdokuTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is always light, so always use dark system-bar icons.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent { PawdokuTheme { App() } }
    }
}

enum class Screen { HOME, GAME, STATS }

@Composable
fun App(vm: GameViewModel = viewModel()) {
    val home by vm.home.collectAsStateWithLifecycle()
    val game by vm.game.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { vm.setPaused(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        vm.setPaused(false)
        vm.refreshHome() // the date may have changed
    }

    CompositionLocalProvider(LocalAnimalTheme provides home.theme) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.safeDrawingPadding()) {
            if (screen == Screen.GAME && game.mode != null) {
                // Swallow the system back gesture during a game: it's easy to trigger by
                // accident while dragging along a row. "‹ Home" is the way out.
                BackHandler {}
                GameScreen(
                    state = game,
                    onBack = { screen = Screen.HOME },
                    onTap = vm::tap,
                    onPlace = vm::place,
                    onDragStart = vm::dragStart,
                    onDragOver = vm::dragOver,
                    onUndo = vm::undo,
                    onHint = vm::hint,
                    onApplyHint = vm::applyHint,
                    onDismissHint = vm::dismissHint,
                    onRestart = vm::restart,
                    onNext = vm::next,
                )
            } else if (screen == Screen.STATS) {
                BackHandler { screen = Screen.HOME }
                StatsScreen(stats, onBack = { screen = Screen.HOME }, onReset = vm::resetStats)
            } else {
                HomeScreen(
                    state = home,
                    onPlayLevel = { vm.start(GameMode.Level(it)); screen = Screen.GAME },
                    onPlayDaily = { vm.start(GameMode.Daily(it)); screen = Screen.GAME },
                    onFreePlay = { vm.start(GameMode.Free(it, home.freeDifficulty)); screen = Screen.GAME },
                    onFreeDifficulty = vm::setFreeDifficulty,
                    onAutoCross = vm::setAutoCross,
                    onTheme = vm::setTheme,
                    onRulesSeen = vm::markRulesSeen,
                    onPlayerName = vm::setPlayerName,
                    onStats = { vm.refreshHome(); screen = Screen.STATS },
                )
            }
        }
    }
    }
}
