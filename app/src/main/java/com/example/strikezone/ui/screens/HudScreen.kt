package com.example.strikezone.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.strikezone.model.GameConstants
import com.example.strikezone.model.GameMode
import com.example.strikezone.model.HitmarkerEvent
import com.example.strikezone.model.HudControlId
import com.example.strikezone.model.HudControlPlacement
import com.example.strikezone.model.HudLayoutConfig
import com.example.strikezone.model.HudSnapshot
import com.example.strikezone.model.Team
import com.example.strikezone.model.UiBannerEvent
import com.example.strikezone.ui.theme.OrbitronFont
import com.example.strikezone.ui.theme.RajdhaniFont
import com.example.strikezone.ui.theme.StrikeZonePalette
import kotlinx.coroutines.delay
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun HudScreen(
    snapshot: HudSnapshot,
    hudLayout: HudLayoutConfig,
    muted: Boolean,
    hitmarkerEvent: HitmarkerEvent?,
    bannerEvent: UiBannerEvent?,
    damageFlashCount: Int,
    onMoveStick: (Float, Float) -> Unit,
    onLookDrag: (Float, Float) -> Unit,
    onFireChanged: (Boolean) -> Unit,
    onSetAds: (Boolean) -> Unit,
    onToggleAds: () -> Unit,
    onJump: () -> Unit,
    onCrouchSlide: () -> Unit,
    onReload: () -> Unit,
    onHeal: () -> Unit,
    onInteract: () -> Unit,
    onSelectSlot: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onToggleScoreboard: () -> Unit,
    onPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onPause() }

    val latestLook by rememberUpdatedState(onLookDrag)

    var showHitmarker by remember { mutableStateOf(false) }
    var activeHitmarker by remember { mutableStateOf<HitmarkerEvent?>(null) }
    LaunchedEffect(hitmarkerEvent?.id) {
        if (hitmarkerEvent != null) {
            activeHitmarker = hitmarkerEvent
            showHitmarker = true
            delay(175)
            showHitmarker = false
        }
    }

    var showBanner by remember { mutableStateOf(false) }
    var activeBanner by remember { mutableStateOf<UiBannerEvent?>(null) }
    LaunchedEffect(bannerEvent?.id) {
        if (bannerEvent != null) {
            activeBanner = bannerEvent
            showBanner = true
            delay(2000)
            showBanner = false
        }
    }

    var damageAlpha by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(damageFlashCount) {
        if (damageFlashCount > 0) {
            damageAlpha = 0.55f
            delay(180)
            damageAlpha = 0f
        }
    }

    val weaponCfg = GameConstants.WEAPONS.getValue(snapshot.activeWeapon)
    val sniperScopeActive = !snapshot.isMeleeEquipped &&
        !snapshot.isMedkitEquipped &&
        weaponCfg.isSniperScope &&
        snapshot.adsBlend > 0.78f &&
        !snapshot.isDead

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("hud_screen")
    ) {
        // 1. Full-Screen Multi-Pointer Look Layer (underneath controls)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        val activePointers = mutableMapOf<PointerId, Offset>()
                        while (true) {
                            val event = awaitPointerEvent()
                            for (change in event.changes) {
                                if (change.isConsumed) continue
                                if (change.pressed) {
                                    val prev = activePointers[change.id]
                                    if (prev == null) {
                                        activePointers[change.id] = change.position
                                    } else {
                                        val delta = change.position - prev
                                        activePointers[change.id] = change.position
                                        if (delta.x != 0f || delta.y != 0f) {
                                            latestLook(delta.x, delta.y)
                                        }
                                    }
                                    change.consume()
                                } else {
                                    activePointers.remove(change.id)
                                }
                            }
                        }
                    }
                }
        )

        // 2. Sniper Scope Overlay (AWP ADS)
        if (sniperScopeActive) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val scopeR = size.minDimension * 0.42f
                // Outer black mask using thick stroke outside circle
                drawRect(
                    brush = Brush.radialGradient(
                        0.0f to Color.Transparent,
                        0.68f to Color.Transparent,
                        0.72f to Color(0xF5020408),
                        1.0f to Color(0xFF000000),
                        center = center,
                        radius = scopeR * 1.42f
                    )
                )
                drawCircle(
                    color = Color(0xFF0F172A),
                    radius = scopeR,
                    center = center,
                    style = Stroke(width = 4.dp.toPx())
                )
                // Fine mil-dot reticle
                drawLine(Color(0xDD111827), Offset(center.x - scopeR, center.y), Offset(center.x + scopeR, center.y), 1.5f)
                drawLine(Color(0xDD111827), Offset(center.x, center.y - scopeR), Offset(center.x, center.y + scopeR), 1.5f)
                for (i in 1..4) {
                    val step = scopeR * 0.16f * i
                    drawCircle(Color(0xCC0F172A), 2.dp.toPx(), Offset(center.x - step, center.y))
                    drawCircle(Color(0xCC0F172A), 2.dp.toPx(), Offset(center.x + step, center.y))
                    drawCircle(Color(0xCC0F172A), 2.dp.toPx(), Offset(center.x, center.y - step))
                    drawCircle(Color(0xCC0F172A), 2.dp.toPx(), Offset(center.x, center.y + step))
                }
                drawCircle(Color.Red, 2.5.dp.toPx(), center)
            }
        } else if (!snapshot.isDead && !snapshot.isMedkitEquipped) {
            // Dynamic Crosshair & Hitmarker
            val spreadPx = snapshot.crosshairSpread.coerceIn(4f, 44f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val gap = spreadPx * density * 0.45f
                val arm = if (snapshot.isMeleeEquipped) 6.dp.toPx() else 8.dp.toPx()
                val stroke = 1.8.dp.toPx()
                val col = if (snapshot.adsBlend > 0.5f) StrikeZonePalette.PrimaryGold else Color(0xE6FFFFFF)

                if (snapshot.isMeleeEquipped) {
                    drawCircle(col, 3.dp.toPx(), Offset(cx, cy), style = Stroke(stroke))
                } else {
                    drawLine(col, Offset(cx - gap - arm, cy), Offset(cx - gap, cy), stroke)
                    drawLine(col, Offset(cx + gap, cy), Offset(cx + gap + arm, cy), stroke)
                    drawLine(col, Offset(cx, cy - gap - arm), Offset(cx, cy - gap), stroke)
                    drawLine(col, Offset(cx, cy + gap), Offset(cx, cy + gap + arm), stroke)
                    drawCircle(col, 1.5.dp.toPx(), Offset(cx, cy))
                }

                val hm = activeHitmarker
                if (showHitmarker && hm != null) {
                    val hmColor = when {
                        hm.killed -> StrikeZonePalette.AlertRed
                        hm.headshot -> StrikeZonePalette.PrimaryGold
                        else -> Color.White
                    }
                    val inner = 6.dp.toPx()
                    val outer = 14.dp.toPx()
                    val hmStroke = 2.4.dp.toPx()
                    drawLine(hmColor, Offset(cx - outer, cy - outer), Offset(cx - inner, cy - inner), hmStroke)
                    drawLine(hmColor, Offset(cx + outer, cy - outer), Offset(cx + inner, cy - inner), hmStroke)
                    drawLine(hmColor, Offset(cx - outer, cy + outer), Offset(cx - inner, cy + outer), hmStroke)
                    drawLine(hmColor, Offset(cx + outer, cy + outer), Offset(cx + inner, cy + inner), hmStroke)
                }
            }
        }

        // 3. Damage Flash & Low Health Vignette
        val lowHpAlpha = if (snapshot.health < 35f && !snapshot.isDead) {
            ((35f - snapshot.health) / 35f) * 0.35f
        } else 0f
        val totalRedAlpha = (damageAlpha + lowHpAlpha).coerceIn(0f, 0.7f)
        if (totalRedAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            0.45f to Color.Transparent,
                            1.0f to Color(0xFFEF4444).copy(alpha = totalRedAlpha)
                        )
                    )
            )
        }

        // 4. Reload / Heal Center Progress Bar
        if ((snapshot.isReloading || snapshot.isHealing) && !snapshot.isDead) {
            val prog = if (snapshot.isHealing) snapshot.healProgress else snapshot.reloadProgress
            val label = if (snapshot.isHealing) "APPLYING MEDKIT..." else "RELOADING..."
            val barCol = if (snapshot.isHealing) StrikeZonePalette.Emerald else StrikeZonePalette.PrimaryGold
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 84.dp)
                    .width(156.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xB3080D16))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = label,
                    fontFamily = OrbitronFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    color = barCol
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0x33FFFFFF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(prog.coerceIn(0f, 1f))
                            .height(4.dp)
                            .background(barCol)
                    )
                }
            }
        }

        // 5. Top HUD Row (Radar + KillFeed | Scoreboard Pill + Toast | Action Buttons)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Radar + Kill Feed
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                TacticalRadarMinimap(snapshot = snapshot)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    snapshot.killFeed.take(4).forEach { entry ->
                        val kCol = when (entry.killerTeam) {
                            Team.BLUE -> StrikeZonePalette.CyberCyan
                            Team.RED -> StrikeZonePalette.AlertRed
                            Team.FFA -> StrikeZonePalette.PrimaryGold
                        }
                        val vCol = when (entry.victimTeam) {
                            Team.BLUE -> StrikeZonePalette.CyberCyan
                            Team.RED -> StrikeZonePalette.AlertRed
                            Team.FFA -> StrikeZonePalette.TextMuted
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xA6080D16))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.killerName,
                                fontFamily = RajdhaniFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = kCol
                            )
                            Text(
                                text = if (entry.headshot) "[HS ${entry.weaponName}]" else "[${entry.weaponName}]",
                                fontFamily = OrbitronFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                                color = if (entry.headshot) StrikeZonePalette.PrimaryGold else StrikeZonePalette.TextMuted
                            )
                            Text(
                                text = entry.victimName,
                                fontFamily = RajdhaniFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = vCol
                            )
                        }
                    }
                }
            }

            // Center: Scoreboard Pill & Event Banner
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val mins = (snapshot.timeRemaining.toInt().coerceAtLeast(0)) / 60
                val secs = (snapshot.timeRemaining.toInt().coerceAtLeast(0)) % 60
                val timeStr = String.format("%d:%02d", mins, secs)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xCC0A101B))
                        .border(1.dp, StrikeZonePalette.BorderSubtle, RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button, onClick = onToggleScoreboard)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                        .testTag("hud_score_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (snapshot.gameMode == GameMode.DEATHMATCH) "YOU ${snapshot.blueScore}" else "BLUE ${snapshot.blueScore}",
                        fontFamily = OrbitronFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = StrikeZonePalette.CyberCyan
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = timeStr,
                            fontFamily = OrbitronFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = StrikeZonePalette.TextPrimary
                        )
                        Text(
                            text = "TO ${snapshot.targetScore}",
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = StrikeZonePalette.PrimaryGold
                        )
                    }
                    Text(
                        text = if (snapshot.gameMode == GameMode.DEATHMATCH) "${snapshot.redScore} TOP" else "${snapshot.redScore} RED",
                        fontFamily = OrbitronFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = StrikeZonePalette.AlertRed
                    )
                }

                AnimatedVisibility(
                    visible = showBanner && activeBanner != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    activeBanner?.let { banner ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (banner.highlight) Color(0xD992400E) else Color(0xCC0D1420)
                                )
                                .border(
                                    1.dp,
                                    if (banner.highlight) StrikeZonePalette.PrimaryGold else StrikeZonePalette.CyberCyan,
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = banner.text,
                                fontFamily = OrbitronFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color.White
                            )
                            if (banner.points > 0) {
                                Text(
                                    text = "+${banner.points}",
                                    fontFamily = OrbitronFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp,
                                    color = StrikeZonePalette.PrimaryGold
                                )
                            }
                        }
                    }
                }
            }

            // Right: FPS + Mute + Scoreboard + Pause
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xB30A101B))
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${snapshot.currentFps} FPS",
                        fontFamily = OrbitronFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = StrikeZonePalette.Emerald
                    )
                }
                HudTopIconButton(
                    icon = if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Toggle mute",
                    testTag = "hud_mute_button",
                    onClick = onToggleMute
                )
                HudTopIconButton(
                    icon = Icons.Filled.FormatListNumbered,
                    contentDescription = "Toggle scoreboard",
                    testTag = "hud_scoreboard_button",
                    onClick = onToggleScoreboard
                )
                HudTopIconButton(
                    icon = Icons.Filled.Pause,
                    contentDescription = "Pause match",
                    testTag = "hud_pause_button",
                    onClick = onPause
                )
            }
        }

        // 6. Configurable Placed Controls Layer
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()

            fun placement(id: HudControlId): HudControlPlacement =
                hudLayout[id] ?: GameConstants.DEFAULT_HUD_LAYOUT.getValue(id)

            PlacedHudControl(placement(HudControlId.STICK), wPx, hPx) {
                VirtualMoveJoystick(onMove = onMoveStick)
            }

            PlacedHudControl(placement(HudControlId.FIRE), wPx, hPx) {
                FireActionButton(
                    isMelee = snapshot.isMeleeEquipped,
                    isMedkit = snapshot.isMedkitEquipped,
                    isSniperReleaseFire = snapshot.isSniperReleaseFire,
                    onFireChanged = onFireChanged,
                    onLookDrag = onLookDrag
                )
            }

            if (!snapshot.isMeleeEquipped && !snapshot.isMedkitEquipped) {
                PlacedHudControl(placement(HudControlId.ADS), wPx, hPx) {
                    TacticalCircleButton(
                        label = "ADS",
                        icon = Icons.Filled.CenterFocusStrong,
                        active = snapshot.isAds,
                        accent = StrikeZonePalette.PrimaryGold,
                        sizeDp = 54,
                        testTag = "hud_ads_button",
                        onClick = onToggleAds,
                        onLookDrag = onLookDrag
                    )
                }
                PlacedHudControl(placement(HudControlId.RELOAD), wPx, hPx) {
                    TacticalCircleButton(
                        label = "RELOAD",
                        icon = Icons.Filled.Refresh,
                        active = snapshot.isReloading,
                        accent = StrikeZonePalette.CyberCyan,
                        sizeDp = 50,
                        testTag = "hud_reload_button",
                        onClick = onReload
                    )
                }
            } else if (snapshot.isMeleeEquipped) {
                PlacedHudControl(placement(HudControlId.ADS), wPx, hPx) {
                    TacticalCircleButton(
                        label = "HEAVY",
                        accent = StrikeZonePalette.PrimaryGold,
                        sizeDp = 54,
                        testTag = "hud_heavy_melee_button",
                        onClick = { onSetAds(true) }
                    )
                }
            }

            PlacedHudControl(placement(HudControlId.JUMP), wPx, hPx) {
                TacticalCircleButton(
                    label = "JUMP",
                    icon = Icons.Filled.ArrowUpward,
                    sizeDp = 52,
                    testTag = "hud_jump_button",
                    onClick = onJump
                )
            }

            PlacedHudControl(placement(HudControlId.CROUCH), wPx, hPx) {
                TacticalCircleButton(
                    label = "SLIDE",
                    icon = Icons.Filled.ArrowDownward,
                    active = snapshot.isSliding,
                    accent = StrikeZonePalette.PrimaryGold,
                    sizeDp = 52,
                    testTag = "hud_crouch_button",
                    onClick = onCrouchSlide
                )
            }

            if (snapshot.medkitCount > 0) {
                PlacedHudControl(placement(HudControlId.HEAL), wPx, hPx) {
                    TacticalCircleButton(
                        label = "MED x${snapshot.medkitCount}",
                        icon = Icons.Filled.LocalHospital,
                        active = snapshot.isHealing,
                        accent = StrikeZonePalette.Emerald,
                        sizeDp = 50,
                        testTag = "hud_heal_button",
                        onClick = onHeal
                    )
                }
            }

            if (snapshot.nearbyInteractPrompt != null) {
                PlacedHudControl(placement(HudControlId.INTERACT), wPx, hPx) {
                    InteractPillButton(
                        prompt = snapshot.nearbyInteractPrompt,
                        kind = snapshot.nearbyInteractKind,
                        onClick = onInteract
                    )
                }
            }

            PlacedHudControl(placement(HudControlId.SLOTS), wPx, hPx) {
                BottomWeaponAndHealthDock(
                    snapshot = snapshot,
                    onSelectSlot = onSelectSlot
                )
            }
        }

        // 7. Respawn Overlay When Dead
        if (snapshot.isDead) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x99060910))
                    .testTag("hud_dead_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xE60D1420))
                        .border(1.5.dp, StrikeZonePalette.AlertRed, RoundedCornerShape(14.dp))
                        .padding(horizontal = 32.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "ELIMINATED",
                        fontFamily = OrbitronFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        letterSpacing = 2.sp,
                        color = StrikeZonePalette.AlertRed
                    )
                    Text(
                        text = "REDEPLOYING IN ${ceil(snapshot.respawnTimer).toInt().coerceAtLeast(1)}S",
                        fontFamily = OrbitronFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = StrikeZonePalette.PrimaryGold
                    )
                }
            }
        }
    }
}

@Composable
private fun HudTopIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xB30A101B))
            .border(1.dp, StrikeZonePalette.BorderSubtle, RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = StrikeZonePalette.TextPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun PlacedHudControl(
    placement: HudControlPlacement,
    containerWidthPx: Float,
    containerHeightPx: Float,
    content: @Composable () -> Unit
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val centerX = (placement.xPct / 100f) * containerWidthPx
    val centerY = (placement.yPct / 100f) * containerHeightPx
    Box(
        modifier = Modifier
            .onSizeChanged { boxSize = it }
            .offset {
                IntOffset(
                    x = (centerX - boxSize.width / 2f).roundToInt(),
                    y = (centerY - boxSize.height / 2f).roundToInt()
                )
            }
            .scale(placement.scale)
    ) {
        content()
    }
}
