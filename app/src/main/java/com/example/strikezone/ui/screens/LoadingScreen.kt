package com.example.strikezone.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.strikezone.ui.theme.OrbitronFont
import com.example.strikezone.ui.theme.RajdhaniFont
import com.example.strikezone.ui.theme.StrikeZonePalette
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun LoadingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var targetProgress by remember { mutableFloatStateOf(0.06f) }
    var statusText by remember { mutableStateOf("INITIALIZING TACTICAL ENGINE...") }
    var fadingOut by remember { mutableStateOf(false) }

    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 260),
        label = "loading_progress"
    )
    val screenAlpha by animateFloatAsState(
        targetValue = if (fadingOut) 0f else 1f,
        animationSpec = tween(durationMillis = 360),
        label = "loading_fade"
    )

    LaunchedEffect(Unit) {
        delay(120)
        targetProgress = 0.24f
        statusText = "COMPILING GLES 3.0 PBR SHADERS..."
        delay(220)
        targetProgress = 0.56f
        statusText = "GENERATING 3D ARENAS & PROCEDURAL TEXTURES..."
        delay(240)
        targetProgress = 0.84f
        statusText = "LOADING WEAPON ARMORY & AI COMBAT UNITS..."
        delay(220)
        targetProgress = 1.0f
        statusText = "COMBAT SYSTEMS ONLINE"
        delay(220)
        fadingOut = true
        delay(360)
        onFinished()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val radarSweep by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep"
    )
    val counterSpin by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "counter_spin"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(screenAlpha)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF132033), Color(0xFF070B12), Color(0xFF04070C))
                )
            )
            .testTag("loading_screen")
    ) {
        // Tactical grid + corner gold brackets
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 36.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(
                    color = Color(0x0D38BDF8),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(
                    color = Color(0x0D38BDF8),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
                y += step
            }
            val pad = 18.dp.toPx()
            val len = 28.dp.toPx()
            val bracketStroke = 2.dp.toPx()
            val gold = StrikeZonePalette.PrimaryGold
            // Top-left
            drawLine(gold, Offset(pad, pad), Offset(pad + len, pad), bracketStroke)
            drawLine(gold, Offset(pad, pad), Offset(pad, pad + len), bracketStroke)
            // Top-right
            drawLine(gold, Offset(size.width - pad, pad), Offset(size.width - pad - len, pad), bracketStroke)
            drawLine(gold, Offset(size.width - pad, pad), Offset(size.width - pad, pad + len), bracketStroke)
            // Bottom-left
            drawLine(gold, Offset(pad, size.height - pad), Offset(pad + len, size.height - pad), bracketStroke)
            drawLine(gold, Offset(pad, size.height - pad), Offset(pad, size.height - pad - len), bracketStroke)
            // Bottom-right
            drawLine(gold, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - len, size.height - pad), bracketStroke)
            drawLine(gold, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - len), bracketStroke)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Tactical Pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xB30D1420))
                    .border(1.dp, StrikeZonePalette.GoldBorder, RoundedCornerShape(4.dp))
                    .padding(horizontal = 14.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(StrikeZonePalette.PrimaryGold)
                )
                Text(
                    text = "TACTICAL 3D COMBAT SIMULATOR",
                    fontFamily = OrbitronFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp,
                    color = StrikeZonePalette.PrimaryGold
                )
            }

            // Center Radar Emblem + Title + Segmented Progress
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 520.dp)
            ) {
                Canvas(modifier = Modifier.size(92.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension * 0.44f
                    drawCircle(
                        color = Color(0x3338BDF8),
                        radius = radius,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    drawCircle(
                        color = Color(0x22FFFFFF),
                        radius = radius * 0.62f,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    rotate(counterSpin, pivot = center) {
                        for (i in 0 until 4) {
                            drawArc(
                                color = StrikeZonePalette.PrimaryGold,
                                startAngle = i * 90f + 12f,
                                sweepAngle = 46f,
                                useCenter = false,
                                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                    rotate(radarSweep, pivot = center) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                0.0f to Color.Transparent,
                                0.72f to Color.Transparent,
                                1.0f to Color(0x9938BDF8)
                            ),
                            startAngle = 0f,
                            sweepAngle = 90f,
                            useCenter = true
                        )
                        drawLine(
                            color = StrikeZonePalette.CyberCyan,
                            start = center,
                            end = Offset(center.x + radius, center.y),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                    drawCircle(
                        color = StrikeZonePalette.PrimaryGold,
                        radius = 4.dp.toPx(),
                        center = center
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "STRIKEZONE ",
                        fontFamily = OrbitronFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 30.sp,
                        letterSpacing = 2.sp,
                        color = StrikeZonePalette.TextPrimary
                    )
                    Text(
                        text = "OPS",
                        fontFamily = OrbitronFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 30.sp,
                        letterSpacing = 2.sp,
                        color = StrikeZonePalette.PrimaryGold
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = statusText,
                        fontFamily = RajdhaniFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp,
                        color = StrikeZonePalette.TextMuted
                    )
                    Text(
                        text = "${(progress * 100f).roundToInt()}%",
                        fontFamily = OrbitronFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = StrikeZonePalette.PrimaryGold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 20-segment progress bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xAA080C14))
                        .border(1.dp, StrikeZonePalette.BorderSubtle, RoundedCornerShape(3.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val litCount = (progress * 20f).roundToInt()
                    for (idx in 0 until 20) {
                        val lit = idx < litCount
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(
                                    if (lit) {
                                        if (idx >= 16) StrikeZonePalette.CyberCyan else StrikeZonePalette.PrimaryGold
                                    } else {
                                        Color(0x18FFFFFF)
                                    },
                                    RoundedCornerShape(1.5.dp)
                                )
                        )
                    }
                }
            }

            // Bottom Creator Credit
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "CREATED BY REZA ZENDEDEL",
                    fontFamily = OrbitronFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.8.sp,
                    color = StrikeZonePalette.TextMuted
                )
                Text(
                    text = "•",
                    color = StrikeZonePalette.PrimaryGold
                )
                Text(
                    text = "GLES 3.0 PBR EDITION",
                    fontFamily = RajdhaniFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp,
                    color = StrikeZonePalette.CyberCyan
                )
            }
        }
    }
}
