package com.example.strikezone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.strikezone.model.GameConstants
import com.example.strikezone.model.GameSettings
import com.example.strikezone.model.LobbyUiState
import com.example.strikezone.ui.components.MeleeSilhouetteIcon
import com.example.strikezone.ui.components.WeaponSilhouetteIcon
import com.example.strikezone.ui.theme.OrbitronFont
import com.example.strikezone.ui.theme.RajdhaniFont
import com.example.strikezone.ui.theme.StrikeZonePalette

@Composable
fun LobbyScreen(
    lobbyState: LobbyUiState,
    settings: GameSettings,
    muted: Boolean,
    onRotateStage: (Float) -> Unit,
    onOpenLoadout: () -> Unit,
    onOpenMapModal: () -> Unit,
    onOpenModeModal: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleMute: () -> Unit,
    onDeploy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSlotWeapon = if (lobbyState.editingLoadoutSlot == 1) {
        lobbyState.loadoutWeapons.second
    } else {
        lobbyState.loadoutWeapons.first
    }
    val weaponCfg = GameConstants.WEAPONS.getValue(activeSlotWeapon)
    val meleeCfg = GameConstants.MELEES.getValue(lobbyState.selectedMelee)
    val mapCfg = GameConstants.MAPS.getValue(lobbyState.selectedMap)
    val modeCfg = GameConstants.GAME_MODES.getValue(lobbyState.selectedMode)
    val diffCfg = GameConstants.BOT_DIFFICULTY_CONFIGS.getValue(settings.botDifficulty)
    val skinCfg = GameConstants.SKINS.getValue(lobbyState.selectedSkin)

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("lobby_screen")
    ) {
        // Subtle vignette framing for the live 3D Ghost operator
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0x99060910),
                        0.28f to Color(0x22060910),
                        0.72f to Color(0x22060910),
                        1.0f to Color(0x99060910)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // TOP HEADER
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "STRIKEZONE ",
                            fontFamily = OrbitronFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            letterSpacing = 1.6.sp,
                            color = StrikeZonePalette.TextPrimary
                        )
                        Text(
                            text = "OPS",
                            fontFamily = OrbitronFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            letterSpacing = 1.6.sp,
                            color = StrikeZonePalette.PrimaryGold
                        )
                    }
                    Text(
                        text = "TACTICAL 3D COMBAT • LIVE OPERATOR STAGE",
                        fontFamily = RajdhaniFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.3.sp,
                        color = StrikeZonePalette.CyberCyan
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeaderIconPill(
                        icon = if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        label = if (muted) "MUTED" else "AUDIO",
                        contentDescription = "Toggle audio mute",
                        testTag = "lobby_mute_button",
                        onClick = onToggleMute
                    )
                    HeaderIconPill(
                        icon = Icons.Filled.Settings,
                        label = "SETTINGS",
                        contentDescription = "Open game settings",
                        testTag = "lobby_settings_button",
                        onClick = onOpenSettings
                    )
                }
            }

            // MIDDLE ROW: Left Navigation Cards + Center 360 Stage + Right Quick Summary
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Nav Stack
                Column(
                    modifier = Modifier.widthIn(min = 210.dp, max = 250.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Loadout Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xCC0D1420))
                            .border(1.dp, StrikeZonePalette.GoldBorder, RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = onOpenLoadout)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("lobby_loadout_button")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "LOADOUT",
                                    fontFamily = OrbitronFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    letterSpacing = 1.sp,
                                    color = StrikeZonePalette.PrimaryGold
                                )
                                Text(
                                    text = skinCfg.nameEn.uppercase(),
                                    fontFamily = RajdhaniFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = StrikeZonePalette.CyberCyan
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (lobbyState.lobbyShowcaseMode == "melee") {
                                    MeleeSilhouetteIcon(
                                        meleeId = lobbyState.selectedMelee,
                                        modifier = Modifier.size(width = 58.dp, height = 30.dp)
                                    )
                                } else {
                                    WeaponSilhouetteIcon(
                                        weaponId = activeSlotWeapon,
                                        modifier = Modifier.size(width = 62.dp, height = 30.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (lobbyState.lobbyShowcaseMode == "melee") meleeCfg.name else weaponCfg.name,
                                        fontFamily = OrbitronFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = StrikeZonePalette.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${GameConstants.WEAPONS.getValue(lobbyState.loadoutWeapons.first).name} / ${GameConstants.WEAPONS.getValue(lobbyState.loadoutWeapons.second).name}",
                                        fontFamily = RajdhaniFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        color = StrikeZonePalette.TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    LobbyNavCard(
                        title = "MAP",
                        value = mapCfg.nameEn,
                        subtitle = mapCfg.nameFa,
                        icon = Icons.Filled.Explore,
                        accent = StrikeZonePalette.CyberCyan,
                        testTag = "lobby_map_button",
                        onClick = onOpenMapModal
                    )

                    LobbyNavCard(
                        title = "MODE & AI",
                        value = modeCfg.nameEn,
                        subtitle = "${modeCfg.nameFa} • AI ${diffCfg.nameFa}",
                        icon = Icons.Filled.Shield,
                        accent = StrikeZonePalette.PrimaryGold,
                        testTag = "lobby_mode_button",
                        onClick = onOpenModeModal
                    )
                }

                // Center Transparent 360 Drag Stage
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { _, dragAmount ->
                                onRotateStage(dragAmount)
                            }
                        }
                        .testTag("lobby_rotate_stage"),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Text(
                        text = "DRAG TO ROTATE OPERATOR • 360°",
                        fontFamily = RajdhaniFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.4.sp,
                        color = Color(0xAACBD5E1),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x660B0F17))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                // Right Tactical Spec & Deploy Column
                Column(
                    modifier = Modifier
                        .widthIn(min = 210.dp, max = 248.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.End
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xBF0D1420))
                            .border(1.dp, StrikeZonePalette.BorderSubtle, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "SQUAD READY • OPERATOR GHOST",
                            fontFamily = OrbitronFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            color = StrikeZonePalette.CyberCyan
                        )
                        Text(
                            text = "${modeCfg.targetScore} ELIMINATIONS • ${mapCfg.nameEn}",
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = StrikeZonePalette.TextPrimary
                        )
                        Text(
                            text = "GRAPHICS ${settings.graphicsQuality.name} • ${settings.targetFps} FPS",
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = StrikeZonePalette.TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Primary Gold Gradient DEPLOY Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(StrikeZonePalette.PrimaryGold, StrikeZonePalette.PrimaryOrange)
                                )
                            )
                            .border(1.dp, Color(0xFFFFE58F), RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = onDeploy)
                            .testTag("lobby_deploy_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Deploy match",
                                tint = StrikeZonePalette.DarkOnGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "DEPLOY",
                                fontFamily = OrbitronFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                letterSpacing = 2.sp,
                                color = StrikeZonePalette.DarkOnGold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HeaderIconPill(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xCC0D1420))
            .border(1.dp, StrikeZonePalette.BorderSubtle, RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = StrikeZonePalette.TextPrimary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            fontFamily = OrbitronFont,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 0.8.sp,
            color = StrikeZonePalette.TextPrimary
        )
    }
}

@Composable
private fun LobbyNavCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xCC0D1420))
            .border(1.dp, StrikeZonePalette.BorderSubtle, RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(accent.copy(alpha = 0.14f))
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = OrbitronFont,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
                color = accent
            )
            Text(
                text = value,
                fontFamily = OrbitronFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = StrikeZonePalette.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontFamily = RajdhaniFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = StrikeZonePalette.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
