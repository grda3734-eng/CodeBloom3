package com.example.strikezone.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.strikezone.engine.VictoryUiState
import com.example.strikezone.model.BotDifficulty
import com.example.strikezone.model.GameConstants
import com.example.strikezone.model.GameMode
import com.example.strikezone.model.GameSettings
import com.example.strikezone.model.GraphicsQuality
import com.example.strikezone.model.HudSnapshot
import com.example.strikezone.model.MapId
import com.example.strikezone.model.ScoreboardEntry
import com.example.strikezone.model.Team
import com.example.strikezone.ui.theme.OrbitronFont
import com.example.strikezone.ui.theme.RajdhaniFont
import com.example.strikezone.ui.theme.StrikeZonePalette
import kotlin.math.roundToInt

@Composable
private fun ModalBackdrop(
    title: String,
    subtitle: String? = null,
    testTag: String,
    maxWidthDp: Int = 620,
    onClose: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (onClose != null) {
        BackHandler { onClose() }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB805080E))
            .clickable(enabled = onClose != null, onClick = { onClose?.invoke() })
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 320.dp, max = maxWidthDp.dp)
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xF20D1420))
                .border(1.dp, StrikeZonePalette.GoldBorder, RoundedCornerShape(14.dp))
                .clickable(enabled = true, onClick = {})
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontFamily = OrbitronFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        letterSpacing = 1.2.sp,
                        color = StrikeZonePalette.PrimaryGold
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = StrikeZonePalette.TextMuted
                        )
                    }
                }
                if (onClose != null) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF172233))
                            .clickable(role = Role.Button, onClick = onClose)
                            .testTag("${testTag}_close"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close modal",
                            tint = StrikeZonePalette.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
fun MapSelectModal(
    selectedMap: MapId,
    onSelectMap: (MapId) -> Unit,
    onClose: () -> Unit
) {
    ModalBackdrop(
        title = "SELECT COMBAT ARENA",
        subtitle = "3D arenas with multi-story cover, catwalks, and supply drop zones",
        testTag = "map_select_modal",
        maxWidthDp = 660,
        onClose = onClose
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GameConstants.MAP_ORDER.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { mapId ->
                        val cfg = GameConstants.MAPS.getValue(mapId)
                        val selected = mapId == selectedMap
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(cfg.skyTop or (0x88 shl 24)),
                                            Color(0xFF0E1624)
                                        )
                                    )
                                )
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) StrikeZonePalette.PrimaryGold else StrikeZonePalette.BorderSubtle,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable(role = Role.Button) {
                                    onSelectMap(mapId)
                                    onClose()
                                }
                                .padding(12.dp)
                                .testTag("map_card_${mapId.id}"),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = cfg.nameEn,
                                    fontFamily = OrbitronFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = StrikeZonePalette.TextPrimary
                                )
                                Text(
                                    text = if (selected) "ACTIVE" else cfg.nameFa,
                                    fontFamily = OrbitronFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    color = if (selected) StrikeZonePalette.PrimaryGold else StrikeZonePalette.CyberCyan
                                )
                            }
                            Text(
                                text = cfg.subtitleFa,
                                fontFamily = RajdhaniFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = StrikeZonePalette.TextMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ModeSelectModal(
    selectedMode: GameMode,
    selectedDifficulty: BotDifficulty,
    onSelectMode: (GameMode) -> Unit,
    onSelectDifficulty: (BotDifficulty) -> Unit,
    onClose: () -> Unit
) {
    ModalBackdrop(
        title = "MATCH MODE & BOT AI",
        subtitle = "Configure combat ruleset and AI squad intelligence",
        testTag = "mode_select_modal",
        maxWidthDp = 640,
        onClose = onClose
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameConstants.GAME_MODE_ORDER.forEach { mode ->
                    val cfg = GameConstants.GAME_MODES.getValue(mode)
                    val selected = mode == selectedMode
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0xFF1A283E) else Color(0xFF0A101B))
                            .border(
                                if (selected) 2.dp else 1.dp,
                                if (selected) StrikeZonePalette.PrimaryGold else StrikeZonePalette.BorderSubtle,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable(role = Role.Button) { onSelectMode(mode) }
                            .padding(10.dp)
                            .testTag("mode_card_${mode.id}"),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = cfg.nameEn,
                            fontFamily = OrbitronFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (selected) StrikeZonePalette.PrimaryGold else StrikeZonePalette.TextPrimary
                        )
                        Text(
                            text = cfg.nameFa,
                            fontFamily = OrbitronFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = StrikeZonePalette.CyberCyan
                        )
                        Text(
                            text = cfg.descFa,
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = StrikeZonePalette.TextMuted,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Text(
                text = "AI BOT DIFFICULTY",
                fontFamily = OrbitronFont,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = StrikeZonePalette.CyberCyan
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameConstants.BOT_DIFFICULTY_ORDER.forEach { diff ->
                    val cfg = GameConstants.BOT_DIFFICULTY_CONFIGS.getValue(diff)
                    val selected = diff == selectedDifficulty
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) Color(0xFF1D2C44) else Color(0xFF0A101B))
                            .border(
                                if (selected) 2.dp else 1.dp,
                                if (selected) StrikeZonePalette.CyberCyan else StrikeZonePalette.BorderSubtle,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable(role = Role.Button) { onSelectDifficulty(diff) }
                            .padding(9.dp)
                            .testTag("difficulty_chip_${diff.id}"),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = cfg.nameFa,
                            fontFamily = OrbitronFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (selected) StrikeZonePalette.CyberCyan else StrikeZonePalette.TextPrimary
                        )
                        Text(
                            text = cfg.descFa,
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            color = StrikeZonePalette.TextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsModal(
    settings: GameSettings,
    canCustomizeHud: Boolean,
    onUpdateSettings: (
        graphicsQuality: GraphicsQuality?,
        targetFps: Int?,
        sensitivity: Float?,
        botDifficulty: BotDifficulty?,
        autoAdsOnFire: Boolean?
    ) -> Unit,
    onOpenHudEditor: () -> Unit,
    onClose: () -> Unit
) {
    var activeTab by remember { mutableStateOf("settings") }

    ModalBackdrop(
        title = "SETTINGS & SYSTEM",
        testTag = "settings_modal",
        maxWidthDp = 620,
        onClose = onClose
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModalTabPill(
                label = "SETTINGS",
                selected = activeTab == "settings",
                testTag = "settings_tab_controls",
                onClick = { activeTab = "settings" }
            )
            ModalTabPill(
                label = "ABOUT",
                selected = activeTab == "about",
                testTag = "settings_tab_about",
                onClick = { activeTab = "about" }
            )
        }

        if (activeTab == "settings") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Graphics Quality
                Text(
                    text = "GRAPHICS QUALITY",
                    fontFamily = OrbitronFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = StrikeZonePalette.TextMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GameConstants.GRAPHICS_PRESETS.forEach { preset ->
                        val selected = settings.graphicsQuality == preset.quality
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) Color(0xFF1F2D45) else Color(0xFF0A101B))
                                .border(
                                    1.dp,
                                    if (selected) StrikeZonePalette.PrimaryGold else StrikeZonePalette.BorderSubtle,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable(role = Role.Button) {
                                    onUpdateSettings(preset.quality, null, null, null, null)
                                }
                                .testTag("settings_gfx_${preset.quality.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset.label,
                                fontFamily = OrbitronFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (selected) StrikeZonePalette.PrimaryGold else StrikeZonePalette.TextPrimary
                            )
                        }
                    }
                }

                // Target FPS
                Text(
                    text = "TARGET FRAME RATE",
                    fontFamily = OrbitronFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = StrikeZonePalette.TextMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GameConstants.FPS_OPTIONS.forEach { fps ->
                        val selected = settings.targetFps == fps
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) Color(0xFF1A2D42) else Color(0xFF0A101B))
                                .border(
                                    1.dp,
                                    if (selected) StrikeZonePalette.CyberCyan else StrikeZonePalette.BorderSubtle,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable(role = Role.Button) {
                                    onUpdateSettings(null, fps, null, null, null)
                                }
                                .testTag("settings_fps_$fps"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$fps FPS",
                                fontFamily = OrbitronFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (selected) StrikeZonePalette.CyberCyan else StrikeZonePalette.TextPrimary
                            )
                        }
                    }
                }

                // Sensitivity Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "AIM SENSITIVITY (${String.format("%.1f", settings.sensitivity)})",
                        fontFamily = OrbitronFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = StrikeZonePalette.TextPrimary
                    )
                    Slider(
                        value = settings.sensitivity,
                        onValueChange = { onUpdateSettings(null, null, it, null, null) },
                        valueRange = 1f..10f,
                        colors = SliderDefaults.colors(
                            thumbColor = StrikeZonePalette.PrimaryGold,
                            activeTrackColor = StrikeZonePalette.PrimaryGold
                        ),
                        modifier = Modifier
                            .widthIn(min = 180.dp, max = 260.dp)
                            .testTag("settings_sensitivity_slider")
                    )
                }

                // Auto ADS Toggle + HUD Editor Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Switch(
                            checked = settings.autoAdsOnFire,
                            onCheckedChange = { onUpdateSettings(null, null, null, null, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = StrikeZonePalette.DarkOnGold,
                                checkedTrackColor = StrikeZonePalette.PrimaryGold
                            ),
                            modifier = Modifier.testTag("settings_auto_ads_switch")
                        )
                        Column {
                            Text(
                                text = "1-TAP ADS + FIRE",
                                fontFamily = OrbitronFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = StrikeZonePalette.TextPrimary
                            )
                            Text(
                                text = "Auto-aim while firing (Sniper release-to-fire)",
                                fontFamily = RajdhaniFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = StrikeZonePalette.TextMuted
                            )
                        }
                    }

                    if (canCustomizeHud) {
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF19283D))
                                .border(1.dp, StrikeZonePalette.CyberCyan, RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button, onClick = onOpenHudEditor)
                                .padding(horizontal = 14.dp)
                                .testTag("settings_hud_editor_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "CUSTOMIZE HUD",
                                fontFamily = OrbitronFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = StrikeZonePalette.CyberCyan
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "STRIKEZONE OPS — NATIVE ANDROID EDITION",
                    fontFamily = OrbitronFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = StrikeZonePalette.TextPrimary
                )
                Text(
                    text = "Created by Reza Zendedel. Built with Jetpack Compose Material 3, Kotlin Coroutines, AudioTrack procedural synthesis, and custom OpenGL ES 3.0 PBR shaders with real-time shadows.",
                    fontFamily = RajdhaniFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = StrikeZonePalette.TextMuted
                )
                Text(
                    text = "Features 8 procedural firearms (including AK-47 Radiance Mythic), 3 melee weapons, 4 camo finishes, 4 multi-story combat arenas, tactical AI bots, and falling supply drops.",
                    fontFamily = RajdhaniFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = StrikeZonePalette.CyberCyan
                )
            }
        }
    }
}

@Composable
fun PauseModal(
    onResume: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHudEditor: () -> Unit,
    onReturnToLobby: () -> Unit
) {
    ModalBackdrop(
        title = "MATCH PAUSED",
        subtitle = "Simulation suspended — select an action",
        testTag = "pause_modal",
        maxWidthDp = 420,
        onClose = onResume
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ModalPrimaryButton(
                text = "RESUME COMBAT",
                isPrimary = true,
                testTag = "pause_resume_button",
                onClick = onResume
            )
            ModalPrimaryButton(
                text = "SETTINGS & SENSITIVITY",
                isPrimary = false,
                testTag = "pause_settings_button",
                onClick = onOpenSettings
            )
            ModalPrimaryButton(
                text = "CUSTOMIZE HUD LAYOUT",
                isPrimary = false,
                testTag = "pause_hud_editor_button",
                onClick = onOpenHudEditor
            )
            ModalPrimaryButton(
                text = "EXIT TO LOBBY",
                isPrimary = false,
                accent = StrikeZonePalette.AlertRed,
                testTag = "pause_exit_button",
                onClick = onReturnToLobby
            )
        }
    }
}

@Composable
fun ScoreboardModal(
    snapshot: HudSnapshot,
    onClose: () -> Unit
) {
    ModalBackdrop(
        title = "LIVE SCOREBOARD",
        subtitle = "${GameConstants.GAME_MODES.getValue(snapshot.gameMode).nameEn} • BLUE ${snapshot.blueScore} - ${snapshot.redScore} RED",
        testTag = "scoreboard_modal",
        maxWidthDp = 560,
        onClose = onClose
    ) {
        ScoreboardTable(entries = snapshot.scoreboard)
    }
}

@Composable
fun GameOverModal(
    victoryState: VictoryUiState,
    onRedeploy: () -> Unit,
    onReturnToLobby: () -> Unit
) {
    val snap = victoryState.snapshot
    ModalBackdrop(
        title = if (victoryState.victory) "VICTORY ACHIEVED" else "MISSION DEFEAT",
        subtitle = "FINAL SCORE: ${snap.blueScore} - ${snap.redScore} • YOUR K/D: ${snap.playerKills}/${snap.playerDeaths}",
        testTag = "game_over_modal",
        maxWidthDp = 580,
        onClose = null
    ) {
        ScoreboardTable(
            entries = snap.scoreboard,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                ModalPrimaryButton(
                    text = "MAIN LOBBY",
                    isPrimary = false,
                    testTag = "gameover_lobby_button",
                    onClick = onReturnToLobby
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                ModalPrimaryButton(
                    text = "REDEPLOY",
                    isPrimary = true,
                    testTag = "gameover_redeploy_button",
                    onClick = onRedeploy
                )
            }
        }
    }
}

@Composable
private fun ScoreboardTable(
    entries: List<ScoreboardEntry>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        entries.forEach { entry ->
            val teamColor = when (entry.team) {
                Team.BLUE -> StrikeZonePalette.CyberCyan
                Team.RED -> StrikeZonePalette.AlertRed
                Team.FFA -> StrikeZonePalette.PrimaryGold
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (entry.isPlayer) Color(0x38F5B82E) else Color(0xFF0A101B))
                    .border(
                        1.dp,
                        if (entry.isPlayer) StrikeZonePalette.PrimaryGold else Color(0x1FFFFFFF),
                        RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(teamColor)
                    )
                    Text(
                        text = entry.name,
                        fontFamily = OrbitronFont,
                        fontWeight = if (entry.isPlayer) FontWeight.ExtraBold else FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (entry.isPlayer) StrikeZonePalette.PrimaryGold else StrikeZonePalette.TextPrimary
                    )
                }
                Text(
                    text = "${entry.kills} K  /  ${entry.deaths} D",
                    fontFamily = OrbitronFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = StrikeZonePalette.TextMuted
                )
            }
        }
    }
}

@Composable
private fun ModalTabPill(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Color(0xFF1F2D45) else Color(0xFF0A101B))
            .border(
                1.dp,
                if (selected) StrikeZonePalette.PrimaryGold else StrikeZonePalette.BorderSubtle,
                RoundedCornerShape(8.dp)
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = OrbitronFont,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = if (selected) StrikeZonePalette.PrimaryGold else StrikeZonePalette.TextMuted
        )
    }
}

@Composable
private fun ModalPrimaryButton(
    text: String,
    isPrimary: Boolean,
    accent: Color = StrikeZonePalette.TextPrimary,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(
                if (isPrimary) {
                    Brush.horizontalGradient(
                        listOf(StrikeZonePalette.PrimaryGold, StrikeZonePalette.PrimaryOrange)
                    )
                } else {
                    Brush.horizontalGradient(listOf(Color(0xFF131D2E), Color(0xFF131D2E)))
                }
            )
            .border(
                1.dp,
                if (isPrimary) Color(0xFFFFE58F) else accent.copy(alpha = 0.45f),
                RoundedCornerShape(9.dp)
            )
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = OrbitronFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            letterSpacing = 1.sp,
            color = if (isPrimary) StrikeZonePalette.DarkOnGold else accent
        )
    }
}
