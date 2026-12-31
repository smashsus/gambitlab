package com.smashsus.gambitlab.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.smashsus.gambitlab.data.AppGraph
import com.smashsus.gambitlab.data.AppState
import com.smashsus.gambitlab.work.AnalysisScheduler

private data class Tab(val key: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("home", "Home", Icons.Default.Home),
    Tab("library", "Library", Icons.Default.CollectionsBookmark),
    Tab("play", "Play", Icons.Default.SportsEsports),
    Tab("train", "Train", Icons.Default.School),
    Tab("stats", "Stats", Icons.Default.Insights)
)

@Composable
fun GambitLabRoot(state: AppState) {
    val context = LocalContext.current
    val store = AppGraph.store

    var tab by remember { mutableStateOf("home") }
    var openGameId by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var importSignal by remember { mutableIntStateOf(0) }
    var playMode by remember { mutableStateOf("standard") }
    var playModeKey by remember { mutableIntStateOf(0) }

    // Ask for notification permission once so the background analysis "done" ping can show.
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            try { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) } catch (_: Exception) { }
        }
    }

    // If a queue exists after an app restart, make sure the worker is scheduled again.
    LaunchedEffect(Unit) {
        if (store.state.value.queue.isNotEmpty()) AnalysisScheduler.enqueue(context)
    }

    val enqueue: (List<String>) -> Unit = { ids ->
        if (ids.isNotEmpty()) {
            store.enqueueGames(ids)
            AnalysisScheduler.enqueue(context)
        }
    }

    val openGame: (String) -> Unit = { id ->
        openGameId = id
    }

    val openSettings: () -> Unit = {
        showSettings = true
    }

    val goTo: (String) -> Unit = { target ->
        when (target) {
            "library" -> { tab = "library" }
            "library_import" -> {
                tab = "library"
                importSignal += 1
            }
            "play" -> {
                tab = "play"
                playMode = "standard"
                playModeKey += 1
            }
            "play4p" -> {
                tab = "play"
                playMode = "4p"
                playModeKey += 1
            }
            "train" -> { tab = "train" }
            "stats" -> { tab = "stats" }
            "home" -> { tab = "home" }
        }
    }

    val currentGame = openGameId
    if (currentGame != null) {
        BackHandler { openGameId = null }
        Box(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            GameReportScreen(
                state = state,
                gameId = currentGame,
                onBack = { openGameId = null },
                onEnqueue = enqueue,
                onDelete = { id -> store.deleteGame(id) }
            )
        }
        return
    }

    if (showSettings) {
        BackHandler { showSettings = false }
        Box(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            SettingsScreen(state = state, onBack = { showSettings = false })
        }
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 0.dp
            ) {
                TABS.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t.key,
                        onClick = { tab = t.key },
                        icon = { Icon(t.icon, contentDescription = t.label) },
                        label = { Text(t.label, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AnimatedContent(
                targetState = tab,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    val forward = TABS.indexOfFirst { it.key == targetState } >= TABS.indexOfFirst { it.key == initialState }
                    val dir = if (forward) 1 else -1
                    (fadeIn(androidx.compose.animation.core.tween(180)) +
                        slideInHorizontally(androidx.compose.animation.core.tween(220)) { w -> dir * w / 10 })
                        .togetherWith(
                            fadeOut(androidx.compose.animation.core.tween(120)) +
                                slideOutHorizontally(androidx.compose.animation.core.tween(180)) { w -> -dir * w / 12 }
                        )
                },
                label = "tab"
            ) { currentTab ->
                when (currentTab) {
                    "home" -> HomeScreen(
                        state = state,
                        onOpenSettings = openSettings,
                        onGoTo = goTo,
                        onOpenGame = openGame,
                        onEnqueue = enqueue,
                        onCancelQueue = {
                            AnalysisScheduler.cancel(context)
                            store.clearQueue()
                        }
                    )
                    "library" -> LibraryScreen(
                        state = state,
                        openImportSignal = importSignal,
                        onOpenGame = openGame,
                        onEnqueue = enqueue,
                        onImportSignalHandled = { importSignal = 0 }
                    )
                    "play" -> PlayScreen(
                        state = state,
                        startMode = playMode,
                        startModeKey = playModeKey
                    )
                    "train" -> TrainScreen(state = state)
                    "stats" -> StatsScreen(
                        state = state,
                        onOpenGame = openGame,
                        onOpenSettings = openSettings
                    )
                }
            }
        }
    }
}
