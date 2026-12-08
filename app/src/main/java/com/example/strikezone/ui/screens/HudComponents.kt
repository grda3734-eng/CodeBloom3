package com.example.strikezone.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.strikezone.model.GameConstants
import com.example.strikezone.model.GameMode
import com.example.strikezone.model.HudSnapshot
import com.example.strikezone.model.SupplyDropState
import com.example.strikezone.ui.components.MedkitSilhouetteIcon
import com.example.strikezone.ui.components.MeleeSilhouetteIcon
import com.example.strikezone.ui.components.WeaponSilhouetteIcon
import com.example.strikezone.ui.theme.OrbitronFont
import com.example.strikezone.ui.theme.RajdhaniFont
import com.example.strikezone.ui.theme.StrikeZonePalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun VirtualMoveJoystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnMove by rememberUpdatedState(onMove)
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }
    var sprinting by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val maxRadiusPx = with(density) { 46.dp.toPx() }

    Box(
        modifier = modifier
            .size(126.dp)
            .clip(CircleShape)
            .background(
                if (sprinting) Color(0x38F5B82E)
                else if (active) Color(0x3838BDF8)
                else Color(0x280D1420)
            )
            .border(
                width = if (sprinting) 2.dp else 1.5.dp,
                color = if (sprinting) StrikeZonePalette.PrimaryGold else if (active) StrikeZonePalette.CyberCyan else Color(0x44FFFFFF),
                shape = CircleShape
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val pointerId: PointerId = down.id
                    val center = Offset(size.width / 2f, size.height / 2f)
                    active = true

                    fun updateFromPos(pos: Offset) {
                        var dx = pos.x - center.x
                        var dy = pos.y - center.y
                        val dist = hypot(dx, dy)
                        if (dist > maxRadiusPx && dist > 0.001f) {
                            val scale = maxRadiusPx / dist
                            dx *= scale
                            dy *= scale
                        }
                        knobOffset = Offset(dx, dy)
                        val nx = (dx / maxRadiusPx).coerceIn(-1f, 1f)
                        val ny = (dy / maxRadiusPx).coerceIn(-1f, 1f)
                        sprinting = ny < -0.75f
                        latestOnMove(nx, ny)
                    }

                    updateFromPos(down.position)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        change.consume()
                        updateFromPos(change.position)
                    }

                    active = false
                    sprinting = false
                    knobOffset = Offset.Zero
                    latestOnMove(0f, 0f)
                }
            }
            .testTag("hud_move_joystick"),
        contentAlignment = Alignment.Center
    ) {
        if (sprinting) {
            Text(
                text = "SPRINT",
                fontFamily = OrbitronFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = StrikeZonePalette.PrimaryGold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
            )
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(46.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            if (sprinting) StrikeZonePalette.PrimaryGold else Color(0xFFE2E8F0),
                            if (sprinting) Color(0xFFB45309) else Color(0xFF64748B)
                        )
                    )
                )
                .border(1.5.dp, Color(0xCCFFFFFF), CircleShape)
        )
    }
}

@Composable
fun FireActionButton(
    isMelee: Boolean,
    isMedkit: Boolean,
    isSniperReleaseFire: Boolean,
    onFireChanged: (Boolean) -> Unit,
    onLookDrag: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestFire by rememberUpdatedState(onFireChanged)
    val latestLook by rememberUpdatedState(onLookDrag)
    var pressed by remember { mutableStateOf(false) }

    val baseBrush = when {
        pressed -> Brush.radialGradient(listOf(Color(0xFFEF4444), Color(0xFF991B1B)))
        isMedkit -> Brush.radialGradient(listOf(Color(0xCC22C55E), Color(0xCC14532D)))
        isMelee -> Brush.radialGradient(listOf(Color(0xCCF5B82E), Color(0xCC92400E)))
        else -> Brush.radialGradient(listOf(Color(0xD9DC2626), Color(0xCC7F1D1D)))
    }

    Box(
        modifier = modifier
            .size(84.dp)
            .clip(CircleShape)
            .background(baseBrush)
            .border(
                width = if (pressed) 2.5.dp else 2.dp,
                color = if (pressed) Color.White else Color(0xAAFCA5A5),
                shape = CircleShape
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val pointerId = down.id
                    var lastPos = down.position
                    pressed = true
                    latestFire(true)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        val delta = change.position - lastPos
                        lastPos = change.position
                        change.consume()
                        if (delta.x != 0f || delta.y != 0f) {
                            latestLook(delta.x, delta.y)
                        }
                    }

                    pressed = false
                    latestFire(false)
                }
            }
            .testTag("hud_fire_button"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = when {
                    isMedkit -> "HEAL"
                    isMelee -> "SLASH"
                    isSniperReleaseFire -> "SCOPE"
                    else -> "FIRE"
                },
                fontFamily = OrbitronFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                color = Color.White
            )
            if (isSniperReleaseFire) {
                Text(
                    text = "REL FIRE",
                    fontFamily = OrbitronFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    color = StrikeZonePalette.PrimaryGold
                )
            }
        }
    }
}

@Composable
fun TacticalCircleButton(
    label: String,
    icon: ImageVector? = null,
    active: Boolean = false,
    accent: Color = StrikeZonePalette.CyberCyan,
    sizeDp: Int = 54,
    testTag: String,
    onClick: () -> Unit,
    onLookDrag: ((Float, Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val latestClick by rememberUpdatedState(onClick)
    val latestLook by rememberUpdatedState(onLookDrag)
    var pressed by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val slopPx = with(density) { 8.dp.toPx() }

    Box(
        modifier = modifier
            .size(sizeDp.coerceAtLeast(48).dp)
            .clip(CircleShape)
            .background(
                when {
                    active -> accent.copy(alpha = 0.34f)
                    pressed -> Color(0xAA1E293B)
                    else -> Color(0xB30D1420)
                }
            )
            .border(
                width = if (active || pressed) 2.dp else 1.2.dp,
                color = if (active) accent else Color(0x55FFFFFF),
                shape = CircleShape
            )
            .pointerInput(onLookDrag != null) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val pointerId = down.id
                    val startPos = down.position
                    var lastPos = startPos
                    var movedBeyondSlop = false
                    pressed = true

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        val delta = change.position - lastPos
                        lastPos = change.position
                        if ((change.position - startPos).getDistance() > slopPx) {
                            movedBeyondSlop = true
                        }
                        change.consume()
                        if (latestLook != null && (delta.x != 0f || delta.y != 0f)) {
                            latestLook?.invoke(delta.x, delta.y)
                        }
                    }

                    pressed = false
                    if (!movedBeyondSlop || latestLook == null) {
                        latestClick()
                    }
                }
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) accent else StrikeZonePalette.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                fontFamily = OrbitronFont,
                fontWeight = FontWeight.Bold,
                fontSize = if (icon != null) 8.sp else 10.sp,
                color = if (active) accent else StrikeZonePalette.TextPrimary
            )
        }
    }
}

@Composable
fun InteractPillButton(
    prompt: String,
    kind: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCrate = kind == "crate"
    val border = if (isCrate) StrikeZonePalette.PrimaryGold else StrikeZonePalette.CyberCyan
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xD90D1420))
            .border(1.5.dp, border, RoundedCornerShape(24.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp)
            .testTag("hud_interact_button"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = prompt,
            fontFamily = OrbitronFont,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = border,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun BottomWeaponAndHealthDock(
    snapshot: HudSnapshot,
    onSelectSlot: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val hpRatio = (snapshot.health / snapshot.maxHealth).coerceIn(0f, 1f)
    val hpColor = when {
        hpRatio > 0.5f -> StrikeZonePalette.Emerald
        hpRatio > 0.25f -> StrikeZonePalette.PrimaryGold
        else -> StrikeZonePalette.AlertRed
    }
    val weaponCfg = GameConstants.WEAPONS.getValue(snapshot.activeWeapon)
    val meleeCfg = GameConstants.MELEES.getValue(snapshot.activeMelee)
    val crispShadow = remember {
        Shadow(color = Color(0xCC000000), offset = Offset(0f, 1.5f), blurRadius = 3f)
    }

    Column(
        modifier = modifier
            .width(296.dp)
            .testTag("hud_weapon_dock"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Slim translucent status pill (HP + Stamina + active weapon/ammo readout)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x5E070D16))
                .border(0.75.dp, Color(0x24FFFFFF), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Compact HP + Stamina bars
            Column(
                modifier = Modifier.width(126.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "HP ${snapshot.health.roundToInt()}",
                        fontFamily = OrbitronFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = hpColor,
                        style = TextStyle(shadow = crispShadow)
                    )
                    Text(
                        text = if (snapshot.isSliding) "SLIDE" else "STM ${(snapshot.stamina * 100f).roundToInt()}%",
                        fontFamily = RajdhaniFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = StrikeZonePalette.CyberCyan,
                        style = TextStyle(shadow = crispShadow)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0x30FFFFFF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(hpRatio)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(2.dp))
                            .background(hpColor)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(Color(0x22FFFFFF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(snapshot.stamina.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(1.dp))
                            .background(StrikeZonePalette.CyberCyan)
                    )
                }
            }

            // Vertical hairline divider
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(18.dp)
                    .background(Color(0x24FFFFFF))
            )

            // Compact inline active equipment readout
            when {
                snapshot.isMedkitEquipped -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = if (snapshot.isHealing) "HEALING" else "MED x${snapshot.medkitCount}",
                            fontFamily = OrbitronFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                            color = StrikeZonePalette.Emerald,
                            style = TextStyle(shadow = crispShadow)
                        )
                        Text(
                            text = "+65 HP",
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = StrikeZonePalette.TextMuted,
                            style = TextStyle(shadow = crispShadow)
                        )
                    }
                }
                snapshot.isMeleeEquipped -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = meleeCfg.name,
                            fontFamily = OrbitronFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                            color = StrikeZonePalette.PrimaryGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(shadow = crispShadow)
                        )
                        Text(
                            text = "${meleeCfg.damage.toInt()}•${snapshot.meleeReachMeters}m",
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = StrikeZonePalette.TextMuted,
                            style = TextStyle(shadow = crispShadow)
                        )
                    }
                }
                else -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = weaponCfg.name,
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = if (weaponCfg.isMythic) StrikeZonePalette.MythicCyan else StrikeZonePalette.PrimaryGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(shadow = crispShadow)
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (snapshot.isReloading) "RLD" else "${snapshot.ammoInMag}",
                                fontFamily = OrbitronFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (snapshot.isReloading) 10.sp else 13.sp,
                                color = if (snapshot.ammoInMag <= 5) StrikeZonePalette.AlertRed else StrikeZonePalette.TextPrimary,
                                style = TextStyle(shadow = crispShadow)
                            )
                            Text(
                                text = "/${snapshot.ammoReserve}",
                                fontFamily = RajdhaniFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = StrikeZonePalette.TextMuted,
                                style = TextStyle(shadow = crispShadow)
                            )
                        }
                    }
                }
            }
        }

        // Floating translucent slot chips (full 48dp accessible touch height, sleek 30dp visual height)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val knivesOnly = snapshot.gameMode == GameMode.KNIVES
            SlotDockChip(
                label = "1",
                active = snapshot.activeSlot == 0,
                enabled = !knivesOnly,
                testTag = "hud_slot_0",
                modifier = Modifier.weight(1f),
                onClick = { onSelectSlot(0) }
            ) {
                WeaponSilhouetteIcon(
                    weaponId = snapshot.loadoutWeapons.first,
                    modifier = Modifier.size(width = 34.dp, height = 15.dp),
                    tint = if (snapshot.activeSlot == 0) StrikeZonePalette.PrimaryGold else Color(0xCCCBD5E1)
                )
            }
            SlotDockChip(
                label = "2",
                active = snapshot.activeSlot == 1,
                enabled = !knivesOnly,
                testTag = "hud_slot_1",
                modifier = Modifier.weight(1f),
                onClick = { onSelectSlot(1) }
            ) {
                WeaponSilhouetteIcon(
                    weaponId = snapshot.loadoutWeapons.second,
                    modifier = Modifier.size(width = 34.dp, height = 15.dp),
                    tint = if (snapshot.activeSlot == 1) StrikeZonePalette.PrimaryGold else Color(0xCCCBD5E1)
                )
            }
            SlotDockChip(
                label = "3",
                active = snapshot.activeSlot == 2,
                enabled = true,
                testTag = "hud_slot_2",
                modifier = Modifier.weight(1f),
                onClick = { onSelectSlot(2) }
            ) {
                MeleeSilhouetteIcon(
                    meleeId = snapshot.activeMelee,
                    modifier = Modifier.size(width = 32.dp, height = 15.dp),
                    tint = if (snapshot.activeSlot == 2) StrikeZonePalette.PrimaryGold else Color(0xCCCBD5E1)
                )
            }
            SlotDockChip(
                label = "x${snapshot.medkitCount}",
                active = snapshot.activeSlot == 3,
                enabled = snapshot.medkitCount > 0,
                testTag = "hud_slot_3",
                modifier = Modifier.weight(0.82f),
                onClick = { onSelectSlot(3) }
            ) {
                MedkitSilhouetteIcon(
                    modifier = Modifier.size(width = 20.dp, height = 15.dp)
                )
            }
        }
    }
}

@Composable
private fun SlotDockChip(
    label: String,
    active: Boolean,
    enabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit
) {
    // 48dp minimum touch target height while visually occupying only a sleek 30dp floating chip
    Box(
        modifier = modifier
            .height(48.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(
                    when {
                        active -> Color(0x36F5B82E)
                        enabled -> Color(0x4709101C)
                        else -> Color(0x24070B12)
                    }
                )
                .border(
                    width = if (active) 1.dp else 0.75.dp,
                    color = when {
                        active -> StrikeZonePalette.PrimaryGold.copy(alpha = 0.78f)
                        enabled -> Color(0x26FFFFFF)
                        else -> Color(0x14FFFFFF)
                    },
                    shape = RoundedCornerShape(7.dp)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = label,
                    fontFamily = OrbitronFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    color = if (active) StrikeZonePalette.PrimaryGold else Color(0xB8CBD5E1)
                )
                Spacer(modifier = Modifier.width(3.dp))
                iconContent()
            }
            if (active) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(0.58f)
                        .height(2.dp)
                        .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                        .background(StrikeZonePalette.PrimaryGold)
                )
            }
        }
    }
}

@Composable
fun TacticalRadarMinimap(
    snapshot: HudSnapshot,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(92.dp)
            .clip(CircleShape)
            .background(Color(0xBF09101A))
            .border(1.5.dp, StrikeZonePalette.CyberCyan.copy(alpha = 0.55f), CircleShape)
            .testTag("hud_radar")
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.46f
        val worldRange = 46f

        drawCircle(color = Color(0x2838BDF8), radius = radius * 0.5f, style = Stroke(width = 1.dp.toPx()))
        drawCircle(color = Color(0x2838BDF8), radius = radius, style = Stroke(width = 1.dp.toPx()))
        drawLine(Color(0x22FFFFFF), Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), 1f)
        drawLine(Color(0x22FFFFFF), Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), 1f)

        // Player FOV cone pointing up
        val conePath = Path().apply {
            moveTo(center.x, center.y)
            lineTo(center.x - radius * 0.45f, center.y - radius * 0.85f)
            lineTo(center.x + radius * 0.45f, center.y - radius * 0.85f)
            close()
        }
        drawPath(conePath, Color(0x1E38BDF8))

        val cosYaw = cos(-snapshot.playerYaw)
        val sinYaw = sin(-snapshot.playerYaw)

        fun toRadarOffset(wx: Float, wz: Float): Offset {
            val dx = wx - snapshot.playerX
            val dz = wz - snapshot.playerZ
            // Transform world delta into player-local frame (forward = up)
            val lx = dx * cosYaw + dz * sinYaw
            val lz = -dx * sinYaw + dz * cosYaw
            var rx = (lx / worldRange) * radius
            var ry = (lz / worldRange) * radius
            val mag = hypot(rx, ry)
            if (mag > radius * 0.9f && mag > 0.001f) {
                val clamp = (radius * 0.9f) / mag
                rx *= clamp
                ry *= clamp
            }
            return Offset(center.x + rx, center.y + ry)
        }

        // Supply drops
        for (drop in snapshot.supplyDropsOnRadar) {
            val pos = toRadarOffset(drop.x, drop.z)
            val col = if (drop.state == SupplyDropState.FALLING) StrikeZonePalette.PrimaryGold else StrikeZonePalette.CyberCyan
            drawRect(
                color = col,
                topLeft = Offset(pos.x - 3.dp.toPx(), pos.y - 3.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(6.dp.toPx(), 6.dp.toPx())
            )
        }

        // Bots
        for (ent in snapshot.radarEntities) {
            val pos = toRadarOffset(ent.x, ent.z)
            drawCircle(
                color = if (ent.isFriendly) StrikeZonePalette.CyberCyan else StrikeZonePalette.AlertRed,
                radius = 3.2.dp.toPx(),
                center = pos
            )
        }

        // Player arrow at center
        rotate(0f, pivot = center) {
            val playerTri = Path().apply {
                moveTo(center.x, center.y - 5.dp.toPx())
                lineTo(center.x - 4.dp.toPx(), center.y + 4.dp.toPx())
                lineTo(center.x + 4.dp.toPx(), center.y + 4.dp.toPx())
                close()
            }
            drawPath(playerTri, StrikeZonePalette.PrimaryGold)
        }
    }
}
