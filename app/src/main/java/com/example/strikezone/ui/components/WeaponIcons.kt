package com.example.strikezone.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.strikezone.model.MeleeId
import com.example.strikezone.model.WeaponId
import com.example.strikezone.ui.theme.StrikeZonePalette

@Composable
fun WeaponSilhouetteIcon(
    weaponId: WeaponId,
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFFE2E8F0)
) {
    val isMythic = weaponId == WeaponId.AK47_MYTHIC
    val accent = if (isMythic) StrikeZonePalette.MythicCyan else tint
    val baseTint = if (isMythic) Color(0xFFC084FC) else tint

    Canvas(modifier = modifier) {
        val sx = size.width / 100f
        val sy = size.height / 50f
        fun rect(x: Float, y: Float, w: Float, h: Float, col: Color, rx: Float = 0f) {
            if (rx > 0f) {
                drawRoundRect(
                    color = col,
                    topLeft = Offset(x * sx, y * sy),
                    size = Size(w * sx, h * sy),
                    cornerRadius = CornerRadius(rx * sx, rx * sy)
                )
            } else {
                drawRect(color = col, topLeft = Offset(x * sx, y * sy), size = Size(w * sx, h * sy))
            }
        }
        fun poly(col: Color, vararg pts: Pair<Float, Float>) {
            val path = Path()
            pts.forEachIndexed { idx, (px, py) ->
                if (idx == 0) path.moveTo(px * sx, py * sy) else path.lineTo(px * sx, py * sy)
            }
            path.close()
            drawPath(path, col)
        }

        when (weaponId) {
            WeaponId.M4A1 -> {
                rect(6f, 18f, 18f, 11f, tint, 2f)
                rect(24f, 17f, 26f, 9f, tint, 2f)
                rect(50f, 17.5f, 24f, 6.5f, tint)
                rect(74f, 19.5f, 20f, 2.5f, tint)
                rect(34f, 11f, 11f, 5.5f, tint)
                poly(tint, 38f to 26f, 45f to 26f, 49f to 40f, 41f to 40f)
                poly(tint, 25f to 26f, 31f to 26f, 27f to 37f, 21f to 37f)
            }
            WeaponId.AK47, WeaponId.AK47_MYTHIC -> {
                poly(baseTint, 6f to 19f, 26f to 17.5f, 26f to 25f, 6f to 29f)
                rect(26f, 16.5f, 26f, 8.5f, baseTint, 2f)
                if (isMythic) rect(30f, 19f, 36f, 3f, accent)
                rect(52f, 17f, 19f, 7f, baseTint)
                rect(71f, 18.5f, 23f, 3f, baseTint)
                val magPath = Path().apply {
                    moveTo(41f * sx, 25f * sy)
                    lineTo(48f * sx, 25f * sy)
                    quadraticTo(53f * sx, 34f * sy, 56f * sx, 41f * sy)
                    lineTo(47f * sx, 42f * sy)
                    quadraticTo(43f * sx, 34f * sy, 41f * sx, 25f * sy)
                    close()
                }
                drawPath(magPath, accent)
                rect(27f, 25f, 6f, 11f, baseTint)
            }
            WeaponId.AKS_TACTICAL -> {
                // Wire folding stock + carbine receiver + suppressor
                drawLine(color = tint, start = Offset(6f * sx, 20f * sy), end = Offset(24f * sx, 19f * sy), strokeWidth = 2.4f * sy, cap = StrokeCap.Round)
                drawLine(color = tint, start = Offset(6f * sx, 28f * sy), end = Offset(24f * sx, 23f * sy), strokeWidth = 2.4f * sy, cap = StrokeCap.Round)
                rect(5f * 1f, 19f, 3f, 10f, tint)
                rect(24f, 16.5f, 25f, 8.5f, tint, 2f)
                rect(49f, 17f, 15f, 6.5f, tint)
                rect(64f, 17.2f, 29f, 5.2f, tint, 2.2f)
                val magPath = Path().apply {
                    moveTo(39f * sx, 25f * sy)
                    lineTo(46f * sx, 25f * sy)
                    quadraticTo(51f * sx, 34f * sy, 54f * sx, 41f * sy)
                    lineTo(45f * sx, 42f * sy)
                    quadraticTo(41f * sx, 34f * sy, 39f * sx, 25f * sy)
                    close()
                }
                drawPath(magPath, StrikeZonePalette.PrimaryGold)
                rect(25f, 25f, 6f, 11f, tint)
            }
            WeaponId.MP5 -> {
                drawLine(
                    color = tint,
                    start = Offset(8f * sx, 20.5f * sy),
                    end = Offset(26f * sx, 20.5f * sy),
                    strokeWidth = 4f * sy
                )
                rect(26f, 16.5f, 32f, 9f, tint, 3f)
                rect(58f, 17.5f, 28f, 6.5f, tint, 2f)
                poly(tint, 46f to 25.5f, 53f to 25.5f, 57f to 40f, 49f to 40f)
                rect(30f, 25.5f, 7f, 11f, tint)
            }
            WeaponId.P90 -> {
                rect(14f, 17f, 56f, 14f, tint, 5f)
                rect(25f, 23f, 12f, 5f, Color(0xFF0A0E14))
                rect(32f, 14f, 30f, 3.5f, Color(0xFFF59E0B))
                rect(70f, 20f, 20f, 5f, tint)
            }
            WeaponId.SHOTGUN -> {
                poly(tint, 6f to 24f, 28f to 19f, 28f to 27f, 8f to 32.5f)
                rect(28f, 18.5f, 24f, 8f, tint)
                rect(52f, 19f, 42f, 3.5f, tint)
                rect(52f, 23.5f, 34f, 3f, tint)
                rect(58f, 22.5f, 16f, 5.5f, tint, 1.5f)
            }
            WeaponId.AWP -> {
                rect(4f, 19.5f, 22f, 10f, tint, 2f)
                rect(26f, 19f, 28f, 7.5f, tint, 1.5f)
                rect(54f, 19.5f, 42f, 2.75f, tint)
                rect(30f, 11f, 26f, 5f, tint, 2f)
                rect(34f, 16f, 4f, 3f, tint)
                rect(48f, 16f, 4f, 3f, tint)
                rect(38f, 26.5f, 8f, 9f, tint)
            }
            WeaponId.DEAGLE -> {
                rect(24f, 14f, 52f, 9f, tint, 2f)
                poly(tint, 26f to 23f, 40f to 23f, 34f to 39f, 21f to 39f)
                drawCircle(
                    color = tint,
                    radius = 5f * sy,
                    center = Offset(44f * sx, 25.5f * sy),
                    style = Stroke(width = 2.5f * sy)
                )
            }
        }
    }
}

@Composable
fun MeleeSilhouetteIcon(
    meleeId: MeleeId,
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFFE2E8F0)
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 100f
        val sy = size.height / 50f
        val gold = StrikeZonePalette.PrimaryGold

        when (meleeId) {
            MeleeId.KNIFE -> {
                drawLine(
                    color = tint,
                    start = Offset(18f * sx, 37f * sy),
                    end = Offset(38f * sx, 28f * sy),
                    strokeWidth = 6.5f * sy,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = gold,
                    start = Offset(34f * sx, 23f * sy),
                    end = Offset(46f * sx, 31f * sy),
                    strokeWidth = 4f * sy,
                    cap = StrokeCap.Round
                )
                val blade = Path().apply {
                    moveTo(40f * sx, 27f * sy)
                    lineTo(80f * sx, 10f * sy)
                    lineTo(66f * sx, 23f * sy)
                    lineTo(46f * sx, 30f * sy)
                    close()
                }
                drawPath(blade, tint)
            }
            MeleeId.WRENCH -> {
                drawLine(
                    color = tint,
                    start = Offset(16f * sx, 38f * sy),
                    end = Offset(66f * sx, 15f * sy),
                    strokeWidth = 7f * sy,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = tint,
                    radius = 11f * sy,
                    center = Offset(72f * sx, 12.5f * sy),
                    style = Stroke(width = 5.5f * sy)
                )
            }
            MeleeId.KATANA -> {
                drawLine(
                    color = gold,
                    start = Offset(14f * sx, 39f * sy),
                    end = Offset(34f * sx, 30f * sy),
                    strokeWidth = 5f * sy,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = gold,
                    start = Offset(30f * sx, 25f * sy),
                    end = Offset(42f * sx, 33f * sy),
                    strokeWidth = 3.5f * sy,
                    cap = StrokeCap.Round
                )
                val blade = Path().apply {
                    moveTo(36f * sx, 29f * sy)
                    quadraticTo(62f * sx, 19f * sy, 88f * sx, 7f * sy)
                    lineTo(84f * sx, 12f * sy)
                    quadraticTo(60f * sx, 22.5f * sy, 40f * sx, 31f * sy)
                    close()
                }
                drawPath(blade, tint)
            }
        }
    }
}

@Composable
fun MedkitSilhouetteIcon(
    modifier: Modifier = Modifier,
    boxTint: Color = StrikeZonePalette.TextPrimary,
    crossTint: Color = StrikeZonePalette.AlertRed
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 100f
        val sy = size.height / 80f
        drawRoundRect(
            color = boxTint,
            topLeft = Offset(16f * sx, 21f * sy),
            size = Size(68f * sx, 43f * sy),
            cornerRadius = CornerRadius(6f * sx, 6f * sy)
        )
        drawRoundRect(
            color = boxTint,
            topLeft = Offset(36f * sx, 11f * sy),
            size = Size(28f * sx, 11f * sy),
            cornerRadius = CornerRadius(4f * sx, 4f * sy),
            style = Stroke(width = 4f * sy)
        )
        drawRect(crossTint, topLeft = Offset(45f * sx, 29f * sy), size = Size(10f * sx, 27f * sy))
        drawRect(crossTint, topLeft = Offset(33f * sx, 38.5f * sy), size = Size(34f * sx, 8f * sy))
    }
}
