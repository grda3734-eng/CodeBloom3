package com.example.strikezone.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.strikezone.model.GameConstants
import com.example.strikezone.model.LobbyUiState
import com.example.strikezone.model.MeleeId
import com.example.strikezone.model.SkinId
import com.example.strikezone.model.WeaponId
import com.example.strikezone.ui.components.MeleeSilhouetteIcon
import com.example.strikezone.ui.components.WeaponSilhouetteIcon
import com.example.strikezone.ui.theme.OrbitronFont
import com.example.strikezone.ui.theme.RajdhaniFont
import com.example.strikezone.ui.theme.StrikeZonePalette

@Composable
fun LoadoutScreen(
    lobbyState: LobbyUiState,
    onBack: () -> Unit,
    onDeploy: () -> Unit,
    onSelectSlot: (Int) -> Unit,
    onSelectWeapon: (WeaponId) -> Unit,
    onSelectMelee: (MeleeId) -> Unit,
    onSelectSkin: (SkinId) -> Unit,
    onRotateStage: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val activeSlotWeapon = if (lobbyState.editingLoadoutSlot == 1) {
        lobbyState.loadoutWeapons.second
    } else {
        lobbyState.loadoutWeapons.first
    }
    val weaponCfg = GameConstants.WEAPONS.getValue(activeSlotWeapon)
    val meleeCfg = GameConstants.MELEES.getValue(lobbyState.selectedMelee)
    val showingMelee = lobbyState.lobbyShowcaseMode == "melee"

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("loadout_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xD90D1420))
                        .border(1.dp, StrikeZonePalette.BorderSubtle, RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onBack)
                        .padding(horizontal = 14.dp)
                        .testTag("loadout_back_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to lobby",
                        tint = StrikeZonePalette.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "LOBBY",
                        fontFamily = OrbitronFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = StrikeZonePalette.TextPrimary
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "ARMORY & LOADOUT",
                        fontFamily = OrbitronFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        letterSpacing = 1.6.sp,
                        color = StrikeZonePalette.TextPrimary
                    )
                    Text(
                        text = "LIVE 3D WEAPON INSPECT • DRAG TO ROTATE",
                        fontFamily = RajdhaniFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = StrikeZonePalette.CyberCyan
                    )
                }

                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(StrikeZonePalette.PrimaryGold, StrikeZonePalette.PrimaryOrange)
                            )
                        )
                        .clickable(role = Role.Button, onClick = onDeploy)
                        .padding(horizontal = 18.dp)
                        .testTag("loadout_deploy_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Deploy match",
                            tint = StrikeZonePalette.DarkOnGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "DEPLOY",
                            fontFamily = OrbitronFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = StrikeZonePalette.DarkOnGold
                        )
                    }
                }
            }

            // Main 3-Column Content
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // LEFT: Slot Selector + Firearms + Melee + Camo Skins
                Column(
                    modifier = Modifier
                        .widthIn(min = 250.dp, max = 300.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xCC0D1420))
                        .border(1.dp, StrikeZonePalette.BorderSubtle, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Slot 1 / Slot 2 Tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SlotTabChip(
                            slotLabel = "SLOT 1",
                            weaponName = GameConstants.WEAPONS.getValue(lobbyState.loadoutWeapons.first).name,
                            selected = lobbyState.editingLoadoutSlot == 0 && !showingMelee,
                            testTag = "loadout_slot_0_tab",
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectSlot(0) }
                        )
                        SlotTabChip(
                            slotLabel = "SLOT 2",
                            weaponName = GameConstants.WEAPONS.getValue(lobbyState.loadoutWeapons.second).name,
                            selected = lobbyState.editingLoadoutSlot == 1 && !showingMelee,
                            testTag = "loadout_slot_1_tab",
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectSlot(1) }
                        )
                    }

                    // Scrollable Armory List
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            Text(
                                text = "FIREARMS (SLOT ${lobbyState.editingLoadoutSlot + 1})",
                                fontFamily = OrbitronFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                                color = StrikeZonePalette.TextMuted,
                                modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                            )
                        }
                        items(GameConstants.WEAPON_ORDER, key = { it.id }) { weaponId ->
                            val cfg = GameConstants.WEAPONS.getValue(weaponId)
                            val equippedSlot = when (weaponId) {
                                lobbyState.loadoutWeapons.first -> 1
                                lobbyState.loadoutWeapons.second -> 2
                                else -> null
                            }
                            val isActiveInspect = !showingMelee && activeSlotWeapon == weaponId
                            val borderColor = when {
                                isActiveInspect && cfg.isMythic -> StrikeZonePalette.MythicMagenta
                                isActiveInspect -> StrikeZonePalette.PrimaryGold
                                cfg.isMythic -> StrikeZonePalette.MythicCyan.copy(alpha = 0.5f)
                                else -> StrikeZonePalette.BorderSubtle
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isActiveInspect) Color(0xFF1A2538) else Color(0xAA0A0F18)
                                    )
                                    .border(1.dp, borderColor, RoundedCornerShape(8.dp))
                                    .clickable(role = Role.Button) { onSelectWeapon(weaponId) }
                                    .padding(horizontal = 10.dp)
                                    .testTag("loadout_weapon_${weaponId.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WeaponSilhouetteIcon(
                                    weaponId = weaponId,
                                    modifier = Modifier.size(width = 52.dp, height = 26.dp),
                                    tint = if (isActiveInspect) StrikeZonePalette.PrimaryGold else Color(0xFFD5DFEC)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = cfg.name,
                                            fontFamily = OrbitronFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = if (cfg.isMythic) StrikeZonePalette.MythicCyan else StrikeZonePalette.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (cfg.isMythic) {
                                            Text(
                                                text = "MYTHIC",
                                                fontFamily = OrbitronFont,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 8.sp,
                                                color = Color.White,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(
                                                                StrikeZonePalette.MythicMagenta,
                                                                StrikeZonePalette.MythicCyan
                                                            )
                                                        )
                                                    )
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = cfg.categoryFa,
                                        fontFamily = RajdhaniFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp,
                                        color = StrikeZonePalette.TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (equippedSlot != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (equippedSlot == 1) StrikeZonePalette.PrimaryGold else StrikeZonePalette.CyberCyan
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$equippedSlot",
                                            fontFamily = OrbitronFont,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp,
                                            color = StrikeZonePalette.DarkOnGold
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "MELEE (SLOT 3)",
                                fontFamily = OrbitronFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                                color = StrikeZonePalette.TextMuted,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            )
                        }
                        items(GameConstants.MELEE_ORDER, key = { it.id }) { meleeId ->
                            val cfg = GameConstants.MELEES.getValue(meleeId)
                            val isSelected = lobbyState.selectedMelee == meleeId
                            val isInspect = showingMelee && isSelected
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isInspect) Color(0xFF1A2538) else Color(0xAA0A0F18))
                                    .border(
                                        1.dp,
                                        if (isInspect) StrikeZonePalette.PrimaryGold else if (isSelected) StrikeZonePalette.CyberCyan.copy(alpha = 0.6f) else StrikeZonePalette.BorderSubtle,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable(role = Role.Button) { onSelectMelee(meleeId) }
                                    .padding(horizontal = 10.dp)
                                    .testTag("loadout_melee_${meleeId.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MeleeSilhouetteIcon(
                                    meleeId = meleeId,
                                    modifier = Modifier.size(width = 48.dp, height = 24.dp),
                                    tint = if (isSelected) StrikeZonePalette.PrimaryGold else Color(0xFFD5DFEC)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cfg.name,
                                        fontFamily = OrbitronFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = StrikeZonePalette.TextPrimary
                                    )
                                    Text(
                                        text = cfg.categoryFa,
                                        fontFamily = RajdhaniFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp,
                                        color = StrikeZonePalette.TextMuted
                                    )
                                }
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(StrikeZonePalette.CyberCyan),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "3",
                                            fontFamily = OrbitronFont,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp,
                                            color = StrikeZonePalette.DarkOnGold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Camo Skin Swatches
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "WEAPON CAMO",
                            fontFamily = OrbitronFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            color = StrikeZonePalette.TextMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GameConstants.SKIN_ORDER.forEach { skinId ->
                                val skin = GameConstants.SKINS.getValue(skinId)
                                val selected = lobbyState.selectedSkin == skinId
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(skin.swatchColor))
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) StrikeZonePalette.PrimaryGold else StrikeZonePalette.BorderSubtle,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable(role = Role.Button) { onSelectSkin(skinId) }
                                        .testTag("loadout_skin_${skinId.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.6f)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color(skin.accentColor))
                                    )
                                }
                            }
                        }
                    }
                }

                // CENTER: 3D Weapon Drag Stage
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { _, dragAmount ->
                                onRotateStage(dragAmount)
                            }
                        }
                        .testTag("loadout_rotate_stage"),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Text(
                        text = if (showingMelee) "${meleeCfg.name} • DRAG TO INSPECT" else "${weaponCfg.name} • DRAG TO INSPECT",
                        fontFamily = RajdhaniFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.2.sp,
                        color = StrikeZonePalette.TextMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x990D1420))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                // RIGHT: Spec & Stats Panel
                Column(
                    modifier = Modifier
                        .widthIn(min = 215.dp, max = 250.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xCC0D1420))
                        .border(1.dp, StrikeZonePalette.BorderSubtle, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (showingMelee) meleeCfg.categoryFa else weaponCfg.categoryFa,
                            fontFamily = OrbitronFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            color = if (!showingMelee && weaponCfg.isMythic) StrikeZonePalette.MythicCyan else StrikeZonePalette.PrimaryGold
                        )
                        Text(
                            text = if (showingMelee) meleeCfg.name else weaponCfg.name,
                            fontFamily = OrbitronFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = StrikeZonePalette.TextPrimary
                        )
                        Text(
                            text = if (showingMelee) meleeCfg.descriptionFa else weaponCfg.descriptionFa,
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            color = StrikeZonePalette.TextMuted
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (showingMelee) {
                            StatBarRow("DAMAGE", meleeCfg.stats.damage, StrikeZonePalette.PrimaryGold)
                            StatBarRow("SWING SPEED", meleeCfg.stats.speed, StrikeZonePalette.CyberCyan)
                            StatBarRow("STRIKE REACH", meleeCfg.stats.reach, StrikeZonePalette.Emerald)
                            StatBarRow("MOBILITY", meleeCfg.stats.mobility, StrikeZonePalette.TextPrimary)
                        } else {
                            StatBarRow("DAMAGE", weaponCfg.stats.damage, StrikeZonePalette.PrimaryGold)
                            StatBarRow("FIRE RATE", weaponCfg.stats.fireRate, StrikeZonePalette.CyberCyan)
                            StatBarRow("ACCURACY", weaponCfg.stats.accuracy, StrikeZonePalette.Emerald)
                            StatBarRow("MOBILITY", weaponCfg.stats.mobility, StrikeZonePalette.TextPrimary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "MAG ${weaponCfg.magSize}/${weaponCfg.reserveAmmo}",
                                    fontFamily = OrbitronFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = StrikeZonePalette.PrimaryGold
                                )
                                Text(
                                    text = "${weaponCfg.rpm.toInt()} RPM",
                                    fontFamily = OrbitronFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = StrikeZonePalette.CyberCyan
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlotTabChip(
    slotLabel: String,
    weaponName: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Color(0xFF1B2940) else Color(0xAA0A0F18))
            .border(
                1.dp,
                if (selected) StrikeZonePalette.PrimaryGold else StrikeZonePalette.BorderSubtle,
                RoundedCornerShape(8.dp)
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag(testTag),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = slotLabel,
            fontFamily = OrbitronFont,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            color = if (selected) StrikeZonePalette.PrimaryGold else StrikeZonePalette.TextMuted
        )
        Text(
            text = weaponName,
            fontFamily = RajdhaniFont,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = StrikeZonePalette.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StatBarRow(
    label: String,
    value: Int,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontFamily = OrbitronFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = StrikeZonePalette.TextMuted
            )
            Text(
                text = "$value",
                fontFamily = OrbitronFont,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = barColor
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0x22FFFFFF))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((value.coerceIn(0, 100)) / 100f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor)
            )
        }
    }
}
