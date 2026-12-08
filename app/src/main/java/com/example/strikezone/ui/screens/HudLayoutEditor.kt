package com.example.strikezone.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.strikezone.model.GameConstants
import com.example.strikezone.model.HudControlId
import com.example.strikezone.model.HudControlPlacement
import com.example.strikezone.model.HudLayoutConfig
import com.example.strikezone.ui.theme.OrbitronFont
import com.example.strikezone.ui.theme.RajdhaniFont
import com.example.strikezone.ui.theme.StrikeZonePalette
import kotlin.math.roundToInt

@Composable
fun HudLayoutEditor(
    initialLayout: HudLayoutConfig,
    onSave: (HudLayoutConfig) -> Unit,
    onReset: () -> HudLayoutConfig,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onCancel() }

    var draftLayout by remember(initialLayout) { mutableStateOf(initialLayout.toMap()) }
    var selectedControl by remember { mutableStateOf(HudControlId.FIRE) }

    val activePlacement = draftLayout[selectedControl] ?: GameConstants.DEFAULT_HUD_LAYOUT.getValue(selectedControl)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x99060910))
            .testTag("hud_editor_screen")
    ) {
        // Draggable Control Boxes
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            for (controlId in HudControlId.entries) {
                val p = draftLayout[controlId] ?: GameConstants.DEFAULT_HUD_LAYOUT.getValue(controlId)
                val isSelected = selectedControl == controlId
                var boxSize by remember { mutableStateOf(IntSize.Zero) }
                val cx = (p.xPct / 100f) * wPx
                val cy = (p.yPct / 100f) * hPx

                val (boxW, boxH) = when (controlId) {
                    HudControlId.STICK -> 118.dp to 118.dp
                    HudControlId.FIRE -> 84.dp to 84.dp
                    HudControlId.SLOTS -> 310.dp to 82.dp
                    HudControlId.INTERACT -> 154.dp to 48.dp
                    else -> 58.dp to 58.dp
                }

                Box(
                    modifier = Modifier
                        .onSizeChanged { boxSize = it }
                        .offset {
                            IntOffset(
                                x = (cx - boxSize.width / 2f).roundToInt(),
                                y = (cy - boxSize.height / 2f).roundToInt()
                            )
                        }
                        .scale(p.scale)
                        .size(width = boxW, height = boxH)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) Color(0x55F5B82E) else Color(0x4438BDF8))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.5.dp,
                            color = if (isSelected) StrikeZonePalette.PrimaryGold else StrikeZonePalette.CyberCyan,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable(role = Role.Button) { selectedControl = controlId }
                        .pointerInput(controlId, wPx, hPx) {
                            detectDragGestures(
                                onDragStart = { selectedControl = controlId }
                            ) { change, dragAmount ->
                                change.consume()
                                val cur = draftLayout[controlId] ?: GameConstants.DEFAULT_HUD_LAYOUT.getValue(controlId)
                                val nextX = (cur.xPct + (dragAmount.x / wPx) * 100f).coerceIn(4f, 96f)
                                val nextY = (cur.yPct + (dragAmount.y / hPx) * 100f).coerceIn(8f, 95f)
                                draftLayout = draftLayout.toMutableMap().apply {
                                    put(controlId, cur.copy(xPct = nextX, yPct = nextY))
                                }
                            }
                        }
                        .testTag("hud_editor_control_${controlId.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = controlId.name,
                            fontFamily = OrbitronFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                            color = Color.White
                        )
                        Text(
                            text = "${(p.scale * 100f).roundToInt()}%",
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = StrikeZonePalette.PrimaryGold
                        )
                    }
                }
            }
        }

        // Top Floating Editor Toolbar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 10.dp, start = 16.dp, end = 16.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xEB0D1420))
                .border(1.dp, StrikeZonePalette.GoldBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.width(156.dp)) {
                Text(
                    text = GameConstants.HUD_CONTROL_LABELS[selectedControl] ?: selectedControl.name,
                    fontFamily = OrbitronFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = StrikeZonePalette.PrimaryGold
                )
                Text(
                    text = "SCALE ${(activePlacement.scale * 100f).roundToInt()}% • DRAG CONTROL",
                    fontFamily = RajdhaniFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = StrikeZonePalette.TextMuted
                )
            }

            Slider(
                value = activePlacement.scale,
                onValueChange = { nextScale ->
                    draftLayout = draftLayout.toMutableMap().apply {
                        put(selectedControl, activePlacement.copy(scale = nextScale.coerceIn(0.65f, 1.5f)))
                    }
                },
                valueRange = 0.65f..1.5f,
                colors = SliderDefaults.colors(
                    thumbColor = StrikeZonePalette.PrimaryGold,
                    activeTrackColor = StrikeZonePalette.PrimaryGold,
                    inactiveTrackColor = Color(0x33FFFFFF)
                ),
                modifier = Modifier
                    .width(150.dp)
                    .testTag("hud_editor_scale_slider")
            )

            EditorActionChip(
                text = "RESET",
                bg = Color(0xFF1E293B),
                fg = StrikeZonePalette.CyberCyan,
                testTag = "hud_editor_reset_button",
                onClick = { draftLayout = onReset() }
            )
            EditorActionChip(
                text = "CANCEL",
                bg = Color(0xFF1E293B),
                fg = StrikeZonePalette.TextPrimary,
                testTag = "hud_editor_cancel_button",
                onClick = onCancel
            )
            EditorActionChip(
                text = "SAVE",
                bg = StrikeZonePalette.PrimaryGold,
                fg = StrikeZonePalette.DarkOnGold,
                testTag = "hud_editor_save_button",
                onClick = { onSave(draftLayout) }
            )
        }
    }
}

@Composable
private fun EditorActionChip(
    text: String,
    bg: Color,
    fg: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = OrbitronFont,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = fg
        )
    }
}
