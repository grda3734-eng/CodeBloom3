package com.example.strikezone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.strikezone.engine.GameEngine
import com.example.strikezone.model.GamePhase
import com.example.strikezone.ui.components.GlViewportSurface
import com.example.strikezone.ui.screens.GameOverModal
import com.example.strikezone.ui.screens.HudLayoutEditor
import com.example.strikezone.ui.screens.HudScreen
import com.example.strikezone.ui.screens.LoadingScreen
import com.example.strikezone.ui.screens.LoadoutScreen
import com.example.strikezone.ui.screens.LobbyScreen
import com.example.strikezone.ui.screens.MapSelectModal
import com.example.strikezone.ui.screens.ModeSelectModal
import com.example.strikezone.ui.screens.PauseModal
import com.example.strikezone.ui.screens.ScoreboardModal
import com.example.strikezone.ui.screens.SettingsModal

@Composable
fun StrikeZoneApp(modifier: Modifier = Modifier) {
    val phase by GameEngine.phaseFlow.collectAsStateWithLifecycle()
    val lobbyState by GameEngine.lobbyFlow.collectAsStateWithLifecycle()
    val hudSnapshot by GameEngine.hudFlow.collectAsStateWithLifecycle()
    val settings by GameEngine.settingsFlow.collectAsStateWithLifecycle()
    val hudLayout by GameEngine.hudLayoutFlow.collectAsStateWithLifecycle()
    val muted by GameEngine.mutedFlow.collectAsStateWithLifecycle()
    val scoreboardVisible by GameEngine.scoreboardFlow.collectAsStateWithLifecycle()
    val hitmarkerEvent by GameEngine.hitmarkerFlow.collectAsStateWithLifecycle()
    val bannerEvent by GameEngine.bannerFlow.collectAsStateWithLifecycle()
    val damageFlashCount by GameEngine.damageFlashFlow.collectAsStateWithLifecycle()
    val victoryState by GameEngine.victoryFlow.collectAsStateWithLifecycle()

    var loadingComplete by remember { mutableStateOf(false) }
    var showMapModal by remember { mutableStateOf(false) }
    var showModeModal by remember { mutableStateOf(false) }
    var showSettingsModal by remember { mutableStateOf(false) }
    var showHudEditor by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF05080D))
    ) {
        // Always-live OpenGL ES 3.0 3D Viewport
        GlViewportSurface(modifier = Modifier.fillMaxSize())

        if (phase == GamePhase.LOBBY) {
            if (lobbyState.lobbyViewMode == "loadout") {
                LoadoutScreen(
                    lobbyState = lobbyState,
                    onBack = { GameEngine.setLobbyViewMode("main") },
                    onDeploy = { GameEngine.deployMatch() },
                    onSelectSlot = { GameEngine.setLobbySlot(it) },
                    onSelectWeapon = { GameEngine.setLoadoutWeapon(it) },
                    onSelectMelee = { GameEngine.setMelee(it) },
                    onSelectSkin = { GameEngine.setSkin(it) },
                    onRotateStage = { GameEngine.addLobbyDragYaw(it) }
                )
            } else {
                LobbyScreen(
                    lobbyState = lobbyState,
                    settings = settings,
                    muted = muted,
                    onRotateStage = { GameEngine.addLobbyDragYaw(it) },
                    onOpenLoadout = { GameEngine.setLobbyViewMode("loadout") },
                    onOpenMapModal = { showMapModal = true },
                    onOpenModeModal = { showModeModal = true },
                    onOpenSettings = { showSettingsModal = true },
                    onToggleMute = { GameEngine.toggleMute() },
                    onDeploy = { GameEngine.deployMatch() }
                )
            }

            if (showMapModal) {
                MapSelectModal(
                    selectedMap = lobbyState.selectedMap,
                    onSelectMap = { GameEngine.setMap(it) },
                    onClose = { showMapModal = false }
                )
            }

            if (showModeModal) {
                ModeSelectModal(
                    selectedMode = lobbyState.selectedMode,
                    selectedDifficulty = settings.botDifficulty,
                    onSelectMode = { GameEngine.setMode(it) },
                    onSelectDifficulty = { GameEngine.updateSettings(botDifficulty = it) },
                    onClose = { showModeModal = false }
                )
            }
        }

        if (phase == GamePhase.PLAYING || phase == GamePhase.PAUSED) {
            if (showHudEditor) {
                HudLayoutEditor(
                    initialLayout = hudLayout,
                    onSave = { layout ->
                        GameEngine.setHudLayout(layout)
                        showHudEditor = false
                    },
                    onReset = { GameEngine.resetHudLayout() },
                    onCancel = { showHudEditor = false }
                )
            } else {
                HudScreen(
                    snapshot = hudSnapshot,
                    hudLayout = hudLayout,
                    muted = muted,
                    hitmarkerEvent = hitmarkerEvent,
                    bannerEvent = bannerEvent,
                    damageFlashCount = damageFlashCount,
                    onMoveStick = { x, y -> GameEngine.setTouchMove(x, y) },
                    onLookDrag = { dx, dy -> GameEngine.addTouchLook(dx, dy) },
                    onFireChanged = { active -> GameEngine.setTouchFire(active) },
                    onSetAds = { active -> GameEngine.setTouchAds(active) },
                    onToggleAds = { GameEngine.toggleTouchAds() },
                    onJump = { GameEngine.triggerJump() },
                    onCrouchSlide = { GameEngine.triggerCrouchOrSlide() },
                    onReload = { GameEngine.triggerReload() },
                    onHeal = { GameEngine.triggerHeal() },
                    onInteract = { GameEngine.triggerInteract() },
                    onSelectSlot = { slot -> GameEngine.switchToSlot(slot) },
                    onToggleMute = { GameEngine.toggleMute() },
                    onToggleScoreboard = { GameEngine.toggleScoreboard() },
                    onPause = { GameEngine.pauseGame() }
                )
            }

            if (scoreboardVisible && !showHudEditor) {
                ScoreboardModal(
                    snapshot = hudSnapshot,
                    onClose = { GameEngine.toggleScoreboard(false) }
                )
            }
        }

        if (phase == GamePhase.PAUSED && !showSettingsModal && !showHudEditor) {
            PauseModal(
                onResume = { GameEngine.resumeGame() },
                onOpenSettings = { showSettingsModal = true },
                onOpenHudEditor = { showHudEditor = true },
                onReturnToLobby = {
                    showHudEditor = false
                    showSettingsModal = false
                    GameEngine.returnToLobby()
                }
            )
        }

        val currentVictory = victoryState
        if (phase == GamePhase.GAMEOVER && currentVictory != null) {
            GameOverModal(
                victoryState = currentVictory,
                onRedeploy = { GameEngine.deployMatch() },
                onReturnToLobby = { GameEngine.returnToLobby() }
            )
        }

        if (showSettingsModal) {
            SettingsModal(
                settings = settings,
                canCustomizeHud = phase != GamePhase.LOBBY,
                onUpdateSettings = { gfx, fps, sens, diff, autoAds ->
                    GameEngine.updateSettings(
                        graphicsQuality = gfx,
                        targetFps = fps,
                        sensitivity = sens,
                        botDifficulty = diff,
                        autoAdsOnFire = autoAds
                    )
                },
                onOpenHudEditor = {
                    showSettingsModal = false
                    showHudEditor = true
                },
                onClose = { showSettingsModal = false }
            )
        }

        if (!loadingComplete) {
            LoadingScreen(onFinished = { loadingComplete = true })
        }
    }
}
