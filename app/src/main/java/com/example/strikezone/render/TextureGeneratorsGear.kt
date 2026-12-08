package com.example.strikezone.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

internal object TextureGeneratorsGear {
    fun brushedMetal(r: Int, g: Int, b: Int): Bitmap {
        return TextureNoise.tintPixelBuffer(256, 256, r, g, b, 18, r + g + 311, streakX = 4.5f)
    }

    fun chromeSteel(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        p.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(
                TextureNoise.argb(182, 190, 200),
                TextureNoise.argb(242, 246, 252),
                TextureNoise.argb(148, 156, 168),
                TextureNoise.argb(232, 238, 245)
            ),
            null,
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        return bmp
    }

    fun damascusSteel(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(w * h)
        var idx = 0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val n = TextureNoise.fbm2D(x * 0.045f, y * 0.045f, 405, 3)
                val band = sin(x * 0.16f + n * 14f) * 0.5f + 0.5f
                val v = (118 + band * 96).toInt()
                pixels[idx++] = TextureNoise.argb(v, v + 4, v + 10)
            }
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        return bmp
    }

    fun paracordWrap(): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, 38, 42, 48, 12, 419)
        val c = Canvas(bmp)
        val p = Paint()
        for (y in 0 until h step 14) {
            p.color = TextureNoise.argb(66, 72, 82)
            c.drawRect(0f, y.toFloat(), w.toFloat(), y + 7f, p)
            p.color = TextureNoise.argb(24, 26, 30)
            c.drawRect(0f, y + 7f, w.toFloat(), y + 14f, p)
        }
        return bmp
    }

    fun opticLens(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        p.shader = RadialGradient(
            106f, 106f, 140f,
            intArrayOf(
                TextureNoise.argb(56, 210, 240, 230),
                TextureNoise.argb(26, 124, 198, 225),
                TextureNoise.argb(14, 48, 92, 235)
            ),
            null,
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        return bmp
    }

    fun carbonWeave(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(TextureNoise.argb(26, 30, 36))
        val p = Paint()
        val cell = 16f
        for (y in 0 until 16) {
            for (x in 0 until 16) {
                val dark = ((x + y) and 1) == 0
                p.color = if (dark) TextureNoise.argb(42, 46, 54) else TextureNoise.argb(66, 72, 82)
                c.drawRect(x * cell, y * cell, (x + 1) * cell - 1f, (y + 1) * cell - 1f, p)
            }
        }
        return bmp
    }

    fun polymerGrip(): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, 36, 40, 46, 14, 435)
        val c = Canvas(bmp)
        val p = Paint()
        p.color = TextureNoise.argb(22, 24, 28)
        for (y in 4 until h step 10) {
            for (x in 4 until w step 10) {
                c.drawRect(x.toFloat(), y.toFloat(), x + 4f, y + 4f, p)
            }
        }
        return bmp
    }

    fun tacticalGlove(): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, 46, 50, 58, 12, 445)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Subtle ballistic nylon micro-mesh & stitched grip seams
        p.color = TextureNoise.argb(30, 34, 40, 210)
        for (y in 4 until h step 8) {
            for (x in 4 until w step 8) {
                c.drawCircle(x.toFloat(), y.toFloat(), 1.6f, p)
            }
        }
        p.color = TextureNoise.argb(72, 78, 88, 175)
        p.strokeWidth = 2.5f
        for (y in 16 until h step 48) {
            c.drawLine(0f, y.toFloat(), w.toFloat(), y.toFloat(), p)
        }
        p.color = TextureNoise.argb(20, 22, 26, 220)
        for (y in 20 until h step 48) {
            c.drawRect(0f, y.toFloat(), w.toFloat(), y + 5f, p)
        }
        return bmp
    }

    fun goldCamo(): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, 224, 174, 52, 26, 501, streakX = 3f)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        p.color = TextureNoise.argb(252, 232, 130, 140)
        for (i in 0 until 24) {
            val y = i * 11f
            val path = Path()
            path.moveTo(0f, y)
            for (x in 0..w step 32) {
                path.lineTo(x.toFloat(), y + sin(x * 0.07f + i) * 7f)
            }
            c.drawPath(path, p)
        }
        return bmp
    }

    fun redTigerCamo(): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, 28, 22, 26, 14, 515)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE
        for (i in 0 until 18) {
            p.strokeWidth = 6f + (i % 3) * 4f
            p.color = if (i % 2 == 0) TextureNoise.argb(198, 28, 34) else TextureNoise.argb(144, 18, 22)
            val path = Path()
            val y0 = i * 16f - 20f
            path.moveTo(-10f, y0)
            for (x in 0..w + 20 step 28) {
                path.lineTo(x.toFloat(), y0 + sin(x * 0.05f + i * 0.9f) * 18f)
            }
            c.drawPath(path, p)
        }
        return bmp
    }

    fun cyberNeon(): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, 18, 24, 38, 10, 529)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        for (i in 0 until 8) {
            p.color = if (i % 2 == 0) TextureNoise.argb(24, 218, 248, 220) else TextureNoise.argb(212, 72, 248, 210)
            val offset = i * 32f
            c.drawLine(0f, offset, offset, 0f, p)
            c.drawLine(offset, h.toFloat(), w.toFloat(), offset, p)
        }
        return bmp
    }

    fun multicamFabric(baseR: Int, baseG: Int, baseB: Int): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val pix = IntArray(w * h)
        val seed = baseR * 7 + baseG * 13 + baseB * 3
        for (y in 0 until h) {
            val ripY = if (y % 6 == 0) -6 else 0
            val fold = (kotlin.math.sin(y * 0.147f + kotlin.math.sin(y * 0.05f)) * 5f).toInt()
            for (x in 0 until w) {
                val nx = x / 42f; val ny = y / 42f
                val n1 = TextureNoise.fbm2D(nx, ny, seed, 3)
                val n2 = TextureNoise.fbm2D(x / 18f + 9.2f, y / 18f + 4.7f, seed + 41, 2)
                val micro = (TextureNoise.hash2D(x, y, seed + 99) - 0.5f) * 14f
                val ripX = if (x % 6 == 0) -6 else 0
                val weave = if (((x + y) and 1) == 0) 3 else -3

                var r = baseR.toFloat()
                var g = baseG.toFloat()
                var b = baseB.toFloat()
                when {
                    n1 > 0.64f -> { // darker tactical patch
                        r *= 0.64f; g *= 0.66f; b *= 0.68f
                    }
                    n1 < 0.34f -> { // lighter dusty/slate patch
                        r = r * 1.24f + 16f; g = g * 1.22f + 15f; b = b * 1.16f + 12f
                    }
                }
                if (n2 > 0.68f) { // sharp micro-camo fleck
                    r = r * 0.78f + 10f; g = g * 0.80f + 8f; b = b * 0.74f + 4f
                }
                val delta = ripX + ripY + weave + fold + micro
                val ri = (r + delta).toInt().coerceIn(0, 255)
                val gi = (g + delta).toInt().coerceIn(0, 255)
                val bi = (b + delta).toInt().coerceIn(0, 255)
                pix[y * w + x] = (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
            }
        }
        bmp.setPixels(pix, 0, w, 0, 0, w, h)
        return bmp
    }

    fun molleVest(baseR: Int, baseG: Int, baseB: Int): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val pix = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                // Cordura 1000D ballistic nylon basket-weave
                val bx = (x / 2) and 1
                val by = (y / 2) and 1
                val weave = if (bx == by) 7 else -7
                val n = (TextureNoise.hash2D(x, y, baseR * 5 + 17) - 0.5f) * 10f
                val ri = (baseR + weave + n).toInt().coerceIn(0, 255)
                val gi = (baseG + weave + n).toInt().coerceIn(0, 255)
                val bi = (baseB + weave + n).toInt().coerceIn(0, 255)
                pix[y * w + x] = (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
            }
        }
        bmp.setPixels(pix, 0, w, 0, 0, w, h)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Raised horizontal PALS/MOLLE webbing straps with drop shadows & bar-tack stitching
        for (y in 24..228 step 30) {
            // Drop shadow below strap
            p.color = TextureNoise.argb(12, 14, 18, 175)
            c.drawRect(10f, y + 15f, 246f, y + 19f, p)
            // Strap body
            p.color = TextureNoise.argb(
                (baseR - 14).coerceIn(0, 255),
                (baseG - 14).coerceIn(0, 255),
                (baseB - 12).coerceIn(0, 255)
            )
            c.drawRect(10f, y.toFloat(), 246f, y + 15f, p)
            // Subtle top bevel highlight
            p.color = TextureNoise.argb(
                (baseR + 22).coerceIn(0, 255),
                (baseG + 22).coerceIn(0, 255),
                (baseB + 24).coerceIn(0, 255),
                120
            )
            c.drawRect(10f, y.toFloat(), 246f, y + 2.5f, p)
            // Vertical reinforced bar-tack stitches
            for (x in 28..228 step 32) {
                p.color = TextureNoise.argb(18, 20, 24, 210)
                c.drawRect(x.toFloat(), y.toFloat(), x + 4f, y + 15f, p)
                p.color = TextureNoise.argb(180, 185, 195, 70)
                c.drawRect(x + 1.2f, y + 1f, x + 2.6f, y + 14f, p)
            }
        }
        return bmp
    }

    fun ghostSkullMask(): Bitmap {
        val w = 512; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val pix = IntArray(w * h)
        // Dark knitted tactical balaclava fabric background
        for (y in 0 until h) {
            val rib = if (y % 4 < 2) 3 else -3
            for (x in 0 until w) {
                val knit = if ((x + (y / 2)) % 4 < 2) 2 else -2
                val n = (TextureNoise.hash2D(x, y, 811) - 0.5f) * 8f
                val v = (28 + rib + knit + n).toInt().coerceIn(10, 56)
                pix[y * w + x] = (0xFF shl 24) or (v shl 16) or ((v + 2) shl 8) or (v + 6)
            }
        }
        bmp.setPixels(pix, 0, w, 0, 0, w, h)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Subtle knitted fabric seam lines down sides of balaclava
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        p.color = TextureNoise.argb(46, 50, 58, 130)
        c.drawLine(112f, 40f, 128f, 470f, p)
        c.drawLine(400f, 40f, 384f, 470f, p)
        p.style = Paint.Style.FILL

        // Weathered bone-white tactical skull faceplate with dimensional gradient
        val skull = Path().apply {
            moveTo(132f, 224f)
            quadTo(156f, 178f, 212f, 182f)
            quadTo(256f, 160f, 300f, 182f)
            quadTo(356f, 178f, 380f, 224f)
            quadTo(392f, 290f, 362f, 344f)
            lineTo(342f, 412f)
            quadTo(302f, 456f, 256f, 462f)
            quadTo(210f, 456f, 170f, 412f)
            lineTo(150f, 344f)
            quadTo(120f, 290f, 132f, 224f)
            close()
        }
        p.shader = android.graphics.RadialGradient(
            256f, 275f, 195f,
            intArrayOf(
                TextureNoise.argb(238, 232, 218),
                TextureNoise.argb(206, 198, 182),
                TextureNoise.argb(122, 116, 108)
            ),
            floatArrayOf(0.15f, 0.72f, 1.0f),
            Shader.TileMode.CLAMP
        )
        c.drawPath(skull, p)
        p.shader = null

        // Sculpted zygomatic cheek hollows (gives fierce 3D skeletal depth)
        p.color = TextureNoise.argb(38, 40, 44, 215)
        val leftCheek = Path().apply {
            moveTo(148f, 294f)
            quadTo(186f, 286f, 194f, 336f)
            quadTo(176f, 368f, 152f, 348f)
            close()
        }
        val rightCheek = Path().apply {
            moveTo(364f, 294f)
            quadTo(326f, 286f, 318f, 336f)
            quadTo(336f, 368f, 360f, 348f)
            close()
        }
        c.drawPath(leftCheek, p)
        c.drawPath(rightCheek, p)

        // Subtle weathering scuffs & hairline fractures across skull bone
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.4f
        p.color = TextureNoise.argb(72, 68, 62, 140)
        c.drawLine(218f, 200f, 204f, 248f, p)
        c.drawLine(308f, 236f, 332f, 278f, p)
        c.drawLine(256f, 184f, 253f, 234f, p)
        p.style = Paint.Style.FILL

        // Deep shadowed eye openings with realistic human eyes peeking through!
        drawRealisticEye(c, 192f, 198f, 40f, 24f, isLeft = true, eyeBlack = true)
        drawRealisticEye(c, 320f, 198f, 40f, 24f, isLeft = false, eyeBlack = true)

        // Anatomical split nasal cavity
        p.color = TextureNoise.argb(20, 22, 26)
        val leftNostril = Path().apply {
            moveTo(252f, 246f); lineTo(228f, 304f); quadTo(242f, 316f, 252f, 300f); close()
        }
        val rightNostril = Path().apply {
            moveTo(260f, 246f); lineTo(284f, 304f); quadTo(270f, 316f, 260f, 300f); close()
        }
        c.drawPath(leftNostril, p)
        c.drawPath(rightNostril, p)

        // Detailed contoured skull teeth row
        p.color = TextureNoise.argb(26, 26, 30)
        c.drawRoundRect(182f, 356f, 330f, 412f, 14f, 14f, p)
        for (i in 0 until 7) {
            val tx = 188f + i * 20f
            val shade = (224 - kotlin.math.abs(i - 3) * 14).coerceIn(155, 230)
            p.color = TextureNoise.argb(shade, shade - 6, shade - 16)
            // Upper tooth
            c.drawRoundRect(tx, 354f, tx + 15f, 381f, 5f, 5f, p)
            // Lower tooth
            c.drawRoundRect(tx + 1f, 386f, tx + 14f, 412f, 5f, 5f, p)
        }
        return bmp
    }

    fun tacticalHalfMask(): Bitmap {
        val w = 512; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(TextureNoise.argb(26, 30, 36))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Realistic shaded human upper face skin opening (forehead/brow, nose bridge, cheekbones)
        p.shader = android.graphics.RadialGradient(
            256f, 206f, 148f,
            intArrayOf(
                TextureNoise.argb(214, 170, 138),
                TextureNoise.argb(188, 142, 112),
                TextureNoise.argb(118, 86, 66)
            ),
            floatArrayOf(0.18f, 0.70f, 1.0f),
            Shader.TileMode.CLAMP
        )
        c.drawRoundRect(114f, 140f, 398f, 258f, 42f, 42f, p)
        p.shader = null

        // Subtle brow shadow & nose bridge highlight
        p.color = TextureNoise.argb(92, 62, 46, 110)
        c.drawRect(120f, 142f, 392f, 178f, p)
        p.color = TextureNoise.argb(232, 194, 162, 110)
        c.drawOval(242f, 186f, 270f, 248f, p)

        // Natural dark tactical eyebrows
        p.color = TextureNoise.argb(42, 32, 26)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 10f
        p.strokeCap = Paint.Cap.ROUND
        c.drawLine(152f, 172f, 224f, 178f, p)
        c.drawLine(360f, 172f, 288f, 178f, p)
        p.style = Paint.Style.FILL

        // Realistic detailed eyes
        drawRealisticEye(c, 192f, 202f, 34f, 18f, isLeft = true, eyeBlack = false)
        drawRealisticEye(c, 320f, 202f, 34f, 18f, isLeft = false, eyeBlack = false)

        // Contoured dark tactical ballistic half-face mesh mask
        val maskPath = Path().apply {
            moveTo(106f, 254f)
            quadTo(256f, 228f, 406f, 254f)
            lineTo(398f, 470f)
            lineTo(114f, 470f)
            close()
        }
        p.shader = LinearGradient(
            120f, 240f, 392f, 440f,
            intArrayOf(
                TextureNoise.argb(38, 42, 48),
                TextureNoise.argb(56, 60, 68),
                TextureNoise.argb(28, 32, 38)
            ),
            null,
            Shader.TileMode.CLAMP
        )
        c.drawPath(maskPath, p)
        p.shader = null

        // Upper edge padded trim seam
        p.style = Paint.Style.STROKE
        p.strokeWidth = 7f
        p.color = TextureNoise.argb(74, 80, 90)
        val trim = Path().apply {
            moveTo(108f, 254f); quadTo(256f, 228f, 404f, 254f)
        }
        c.drawPath(trim, p)

        // Breathable steel-mesh honeycomb ribs over nose & mouth
        p.strokeWidth = 3f
        p.color = TextureNoise.argb(22, 24, 28, 200)
        for (y in 274..422 step 11) {
            c.drawLine(176f, y.toFloat(), 336f, y.toFloat(), p)
        }
        for (x in 182..330 step 14) {
            c.drawLine(x.toFloat(), 270f, x.toFloat(), 426f, p)
        }
        // Dual side respirator filter caps
        p.style = Paint.Style.FILL
        p.color = TextureNoise.argb(28, 30, 34)
        c.drawCircle(154f, 350f, 28f, p)
        c.drawCircle(358f, 350f, 28f, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 4f
        p.color = TextureNoise.argb(92, 98, 108)
        c.drawCircle(154f, 350f, 22f, p)
        c.drawCircle(358f, 350f, 22f, p)
        return bmp
    }

    private fun drawRealisticEye(
        c: Canvas,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        isLeft: Boolean,
        eyeBlack: Boolean
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        if (eyeBlack) {
            p.shader = android.graphics.RadialGradient(
                cx, cy, rx * 1.35f,
                intArrayOf(TextureNoise.argb(18, 20, 24, 255), TextureNoise.argb(28, 30, 34, 0)),
                null, Shader.TileMode.CLAMP
            )
            c.drawOval(cx - rx * 1.3f, cy - ry * 1.45f, cx + rx * 1.3f, cy + ry * 1.45f, p)
            p.shader = null
            // Subtle human skin eyelid ring inside socket
            p.color = TextureNoise.argb(148, 114, 92, 165)
            c.drawOval(cx - rx * 0.72f, cy - ry * 0.65f, cx + rx * 0.72f, cy + ry * 0.65f, p)
        } else {
            // Subtle orbital shadow
            p.color = TextureNoise.argb(122, 86, 66, 130)
            c.drawOval(cx - rx * 1.05f, cy - ry * 1.15f, cx + rx * 1.05f, cy + ry * 1.15f, p)
        }
        // Sclera (slightly off-white shaded)
        val eRx = rx * 0.62f
        val eRy = ry * 0.48f
        p.color = TextureNoise.argb(222, 224, 226)
        c.drawOval(cx - eRx, cy - eRy, cx + eRx, cy + eRy, p)
        // Iris (cool tactical steel-hazel)
        val irisR = eRy * 0.90f
        p.color = if (eyeBlack) TextureNoise.argb(86, 118, 138) else TextureNoise.argb(78, 66, 52)
        c.drawCircle(cx, cy, irisR, p)
        // Pupil
        p.color = TextureNoise.argb(14, 16, 20)
        c.drawCircle(cx, cy, irisR * 0.52f, p)
        // Crisp specular catchlight
        p.color = TextureNoise.argb(245, 250, 255)
        val glintOff = if (isLeft) -irisR * 0.3f else -irisR * 0.25f
        c.drawCircle(cx + glintOff, cy - irisR * 0.3f, irisR * 0.24f, p)
        // Upper eyelid crease shadow
        p.style = Paint.Style.STROKE
        p.strokeWidth = 4f
        p.color = TextureNoise.argb(24, 20, 18, 220)
        c.drawArc(cx - eRx * 1.05f, cy - eRy * 1.15f, cx + eRx * 1.05f, cy + eRy * 1.0f, 190f, 160f, false, p)
        p.style = Paint.Style.FILL
    }

    fun ballisticVisor(): Bitmap {
        val w = 256; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Multi-layer polarized iridium amber-gold tactical lens
        p.shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(
                TextureNoise.argb(38, 48, 62, 245),
                TextureNoise.argb(214, 128, 36, 240),
                TextureNoise.argb(250, 186, 78, 245),
                TextureNoise.argb(142, 54, 18, 245),
                TextureNoise.argb(28, 36, 48, 248)
            ),
            floatArrayOf(0f, 0.28f, 0.48f, 0.74f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null
        // Diagonal sharp sky reflection sheen
        p.color = TextureNoise.argb(255, 248, 232, 95)
        val sheen = Path().apply {
            moveTo(58f, 0f); lineTo(106f, 0f); lineTo(62f, h.toFloat()); lineTo(24f, h.toFloat()); close()
        }
        c.drawPath(sheen, p)
        // Dark rubber gasket frame border
        p.style = Paint.Style.STROKE
        p.strokeWidth = 10f
        p.color = TextureNoise.argb(20, 22, 26)
        c.drawRect(4f, 4f, w - 4f, h - 4f, p)
        return bmp
    }

    fun combatBoot(): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, 42, 44, 48, 16, 707)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Suede upper panel slightly warmer
        p.color = TextureNoise.argb(56, 54, 52, 130)
        c.drawRect(0f, 0f, w.toFloat(), 110f, p)
        // Double-row reinforcement stitching
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.5f
        p.color = TextureNoise.argb(96, 94, 90, 140)
        c.drawLine(0f, 112f, w.toFloat(), 112f, p)
        c.drawLine(0f, 118f, w.toFloat(), 118f, p)
        // Thick vulcanized rubber outsole & lug notches
        p.style = Paint.Style.FILL
        p.color = TextureNoise.argb(18, 20, 22)
        c.drawRect(0f, 198f, w.toFloat(), h.toFloat(), p)
        p.color = TextureNoise.argb(34, 36, 40)
        for (x in 0 until w step 18) {
            c.drawRect(x.toFloat(), 218f, x + 10f, h.toFloat(), p)
        }
        return bmp
    }

    fun forearmSkin(): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, 196, 148, 116, 9, 717)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(
            0f, 0f, w.toFloat(), 0f,
            intArrayOf(
                TextureNoise.argb(176, 128, 98, 90),
                TextureNoise.argb(212, 164, 130, 70),
                TextureNoise.argb(198, 150, 118, 60),
                TextureNoise.argb(172, 125, 96, 90)
            ),
            null,
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null
        // Subtle forearm vein & tendon tone variation
        p.color = TextureNoise.argb(132, 112, 108, 38)
        p.strokeWidth = 3f
        p.style = Paint.Style.STROKE
        val vein = Path()
        vein.moveTo(96f, 0f)
        vein.cubicTo(118f, 80f, 88f, 170f, 112f, 256f)
        c.drawPath(vein, p)
        return bmp
    }

    fun watchDial(): Bitmap {
        val w = 128; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(TextureNoise.argb(14, 20, 28))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 6f
        p.color = TextureNoise.argb(56, 189, 248)
        c.drawCircle(64f, 64f, 52f, p)
        p.strokeWidth = 4f
        p.color = TextureNoise.argb(245, 184, 46)
        c.drawLine(64f, 64f, 64f, 28f, p)
        c.drawLine(64f, 64f, 92f, 64f, p)
        return bmp
    }

    fun radialShadow(): Bitmap {
        val w = 128; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        p.shader = RadialGradient(
            64f, 64f, 62f,
            intArrayOf(
                Color.argb(175, 0, 0, 0),
                Color.argb(95, 0, 0, 0),
                Color.argb(0, 0, 0, 0)
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        return bmp
    }

    fun starburstFlash(mythic: Boolean): Bitmap =
        muzzleFlashVariant(if (mythic) 3 else 0)

    /**
     * Generates distinct photographic 256x256 muzzle flash textures:
     * 0 = Tactical 4/5-prong flash hider (MK18/M4A1, MP5, P90)
     * 1 = Heavy rifle/compensator blast with side gas jets (AK47, AKS, DEAGLE)
     * 2 = Wide turbulent multi-tongue fireball (SHOTGUN, AWP)
     * 3 = Crystalline arcane plasma flare (AK47_MYTHIC)
     */
    fun muzzleFlashVariant(variant: Int): Bitmap {
        val w = 256; val h = 256
        val cx = 128f; val cy = 128f
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = java.util.Random(7103L + variant * 977L)

        // Outer soft radial glow
        val (coreCol, midCol, edgeCol) = when (variant) {
            3 -> Triple(Color.argb(255, 232, 252, 255), Color.argb(195, 118, 86, 255), Color.argb(0, 62, 18, 160))
            2 -> Triple(Color.argb(255, 255, 252, 232), Color.argb(225, 255, 142, 32), Color.argb(0, 190, 42, 0))
            1 -> Triple(Color.argb(255, 255, 250, 224), Color.argb(215, 255, 152, 38), Color.argb(0, 200, 56, 8))
            else -> Triple(Color.argb(255, 255, 252, 236), Color.argb(190, 255, 196, 98), Color.argb(0, 220, 110, 24))
        }
        p.shader = RadialGradient(cx, cy, 112f, intArrayOf(coreCol, midCol, edgeCol), floatArrayOf(0f, 0.28f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, 112f, p)
        p.shader = null

        fun drawFlamePetal(angle: Float, length: Float, halfWidth: Float, baseAlpha: Int, r: Int, g: Int, b: Int) {
            val tipX = cx + cos(angle) * length
            val tipY = cy + sin(angle) * length
            val perpX = -sin(angle)
            val perpY = cos(angle)
            val midDist = length * 0.34f
            val path = Path().apply {
                moveTo(cx + perpX * (halfWidth * 0.42f), cy + perpY * (halfWidth * 0.42f))
                quadTo(
                    cx + cos(angle) * midDist + perpX * halfWidth,
                    cy + sin(angle) * midDist + perpY * halfWidth,
                    tipX, tipY
                )
                quadTo(
                    cx + cos(angle) * midDist - perpX * halfWidth,
                    cy + sin(angle) * midDist - perpY * halfWidth,
                    cx - perpX * (halfWidth * 0.42f), cy - perpY * (halfWidth * 0.42f)
                )
                close()
            }
            p.shader = LinearGradient(
                cx, cy, tipX, tipY,
                intArrayOf(Color.argb(baseAlpha, 255, 255, 248), Color.argb((baseAlpha * 0.78f).toInt(), r, g, b), Color.argb(0, r, g, b)),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            c.drawPath(path, p)
            p.shader = null
        }

        when (variant) {
            0 -> {
                // Crisp 4-prong tactical flash hider + subtle secondary needles
                for (i in 0 until 4) {
                    val a = i * (PI.toFloat() * 0.5f) + 0.38f + (rng.nextFloat() - 0.5f) * 0.12f
                    val len = 96f + rng.nextFloat() * 24f
                    drawFlamePetal(a, len, 13f + rng.nextFloat() * 5f, 245, 255, 198, 92)
                    drawFlamePetal(a, len * 0.65f, 6.5f, 255, 255, 248, 226)
                }
                for (i in 0 until 5) {
                    val a = i * (PI.toFloat() * 2f / 5f) + rng.nextFloat() * 0.25f
                    drawFlamePetal(a, 54f + rng.nextFloat() * 22f, 5f, 175, 255, 178, 72)
                }
            }
            1 -> {
                // Strong horizontal compensator baffle jets + jagged fiery crown
                drawFlamePetal(0f, 122f, 22f, 245, 255, 138, 28)
                drawFlamePetal(PI.toFloat(), 122f, 22f, 245, 255, 138, 28)
                drawFlamePetal(0f, 86f, 10f, 255, 255, 244, 210)
                drawFlamePetal(PI.toFloat(), 86f, 10f, 255, 255, 244, 210)
                for (i in 0 until 8) {
                    val a = i * (PI.toFloat() / 4f) + (rng.nextFloat() - 0.5f) * 0.22f
                    val len = 62f + rng.nextFloat() * 44f
                    drawFlamePetal(a, len, 11f + rng.nextFloat() * 7f, 215, 255, 148, 36)
                }
            }
            2 -> {
                // Wide turbulent shotgun / sniper cannon fireball
                for (i in 0 until 13) {
                    val a = i * (PI.toFloat() * 2f / 13f) + (rng.nextFloat() - 0.5f) * 0.26f
                    val len = 76f + rng.nextFloat() * 48f
                    drawFlamePetal(a, len, 15f + rng.nextFloat() * 11f, 225, 255, 126, 22)
                }
                for (i in 0 until 7) {
                    val a = i * (PI.toFloat() * 2f / 7f) + rng.nextFloat() * 0.2f
                    drawFlamePetal(a, 62f + rng.nextFloat() * 26f, 9f, 255, 255, 246, 205)
                }
            }
            else -> {
                // Crystalline mythic arcane plasma burst
                for (i in 0 until 6) {
                    val a = i * (PI.toFloat() / 3f) + 0.14f
                    val len = 104f + (if (i % 2 == 0) 18f else 0f)
                    drawFlamePetal(a, len, 12f, 245, 132, 86, 255)
                    drawFlamePetal(a, len * 0.78f, 5.5f, 255, 108, 240, 255)
                }
                for (i in 0 until 6) {
                    val a = i * (PI.toFloat() / 3f) + PI.toFloat() / 6f
                    drawFlamePetal(a, 68f, 6f, 210, 82, 232, 255)
                }
            }
        }

        // Micro hot powder embers around the flash
        for (i in 0 until 26) {
            val a = rng.nextFloat() * PI.toFloat() * 2f
            val d = 26f + rng.nextFloat() * 88f
            val r = 1.2f + rng.nextFloat() * 2.4f
            p.color = if (variant == 3) {
                Color.argb(170 + rng.nextInt(80), 150, 242, 255)
            } else {
                Color.argb(165 + rng.nextInt(85), 255, 212 + rng.nextInt(40), 110)
            }
            c.drawCircle(cx + cos(a) * d, cy + sin(a) * d, r, p)
        }

        // Blistering white-hot inner core
        p.shader = RadialGradient(cx, cy, 42f, intArrayOf(Color.argb(255, 255, 255, 255), Color.argb(180, 255, 250, 224), Color.argb(0, 255, 220, 140)), floatArrayOf(0f, 0.35f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, 42f, p)
        return bmp
    }

    /**
     * Tapered 3D axial muzzle flame jet (base at X=0 -> supersonic spear tip at X=width).
     * Rendered on two orthogonal crossed quads aligned along the weapon barrel axis.
     */
    fun muzzleFlamePlume(): Bitmap {
        val w = 256; val h = 128
        val cy = h * 0.5f
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = java.util.Random(4421L)

        // Outer tapered flame envelope
        val outer = Path().apply {
            moveTo(2f, cy - 10f)
            cubicTo(62f, cy - 52f, 152f, cy - 26f, 250f, cy)
            cubicTo(152f, cy + 26f, 62f, cy + 52f, 2f, cy + 10f)
            close()
        }
        p.shader = LinearGradient(
            0f, cy, w.toFloat(), cy,
            intArrayOf(
                Color.argb(255, 255, 255, 255),
                Color.argb(235, 255, 226, 155),
                Color.argb(150, 255, 160, 72),
                Color.argb(0, 255, 96, 20)
            ),
            floatArrayOf(0f, 0.24f, 0.62f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawPath(outer, p)

        // Secondary flickering flame streaks along barrel axis
        for (i in 0 until 7) {
            val yOff = (rng.nextFloat() - 0.5f) * 34f
            val len = 120f + rng.nextFloat() * 124f
            val halfH = 4f + rng.nextFloat() * 8f
            val streak = Path().apply {
                moveTo(8f, cy + yOff * 0.2f)
                quadTo(len * 0.45f, cy + yOff - halfH, len, cy + yOff * 0.5f)
                quadTo(len * 0.45f, cy + yOff + halfH, 8f, cy + yOff * 0.2f)
                close()
            }
            p.shader = LinearGradient(
                8f, cy, len, cy,
                intArrayOf(Color.argb(220, 255, 255, 255), Color.argb(0, 255, 190, 110)),
                null,
                Shader.TileMode.CLAMP
            )
            c.drawPath(streak, p)
        }

        // Mach shock diamond inner core
        val inner = Path().apply {
            moveTo(2f, cy - 4f)
            quadTo(58f, cy - 18f, 148f, cy)
            quadTo(58f, cy + 18f, 2f, cy + 4f)
            close()
        }
        p.shader = LinearGradient(
            0f, cy, 148f, cy,
            intArrayOf(Color.argb(255, 255, 255, 255), Color.argb(220, 255, 252, 240), Color.argb(0, 255, 240, 200)),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawPath(inner, p)
        return bmp
    }

    /** Multi-lobe billowing wispy gunsmoke & dust cloud texture (not a plain single circle). */
    fun smokePuff(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = java.util.Random(9012L)

        // Compose 16 overlapping soft irregular lobes for realistic curling gunpowder smoke
        for (i in 0 until 16) {
            val a = rng.nextFloat() * PI.toFloat() * 2f
            val dist = if (i < 4) rng.nextFloat() * 20f else 18f + rng.nextFloat() * 44f
            val px = 128f + cos(a) * dist
            val py = 128f + sin(a) * dist
            val rad = 34f + rng.nextFloat() * 44f
            val shade = 200 + rng.nextInt(45)
            val alpha = 42 + rng.nextInt(34)
            p.shader = RadialGradient(
                px, py, rad,
                intArrayOf(
                    Color.argb(alpha, shade, shade, (shade + 4).coerceAtMost(255)),
                    Color.argb((alpha * 0.45f).toInt(), shade - 18, shade - 16, shade - 10),
                    Color.argb(0, shade - 30, shade - 28, shade - 24)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            c.drawCircle(px, py, rad, p)
        }
        return bmp
    }

    /** Crisp charred bullet-hole crater decal with fine radial stress cracks. */
    fun bulletHoleDecal(): Bitmap {
        val w = 128; val h = 128
        val cx = 64f; val cy = 64f
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = java.util.Random(5188L)

        // Outer soot ring
        p.shader = RadialGradient(
            cx, cy, 52f,
            intArrayOf(
                Color.argb(220, 12, 12, 14),
                Color.argb(145, 34, 32, 30),
                Color.argb(55, 62, 58, 54),
                Color.argb(0, 70, 68, 64)
            ),
            floatArrayOf(0f, 0.28f, 0.58f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(cx, cy, 52f, p)
        p.shader = null

        // Subtle radial fracture cracks
        p.style = Paint.Style.STROKE
        for (i in 0 until 9) {
            val a = i * (PI.toFloat() * 2f / 9f) + (rng.nextFloat() - 0.5f) * 0.35f
            val r1 = 10f
            val r2 = 24f + rng.nextFloat() * 28f
            p.strokeWidth = 1.2f + rng.nextFloat() * 1.4f
            p.color = Color.argb(140 + rng.nextInt(60), 18, 17, 16)
            val mx = cx + cos(a + 0.08f) * ((r1 + r2) * 0.52f)
            val my = cy + sin(a + 0.08f) * ((r1 + r2) * 0.52f)
            val path = Path().apply {
                moveTo(cx + cos(a) * r1, cy + sin(a) * r1)
                lineTo(mx, my)
                lineTo(cx + cos(a - 0.05f) * r2, cy + sin(a - 0.05f) * r2)
            }
            c.drawPath(path, p)
        }

        // Deep dark bullet crater center with faint light concrete rim chip
        p.style = Paint.Style.FILL
        p.color = Color.argb(165, 118, 114, 108)
        c.drawCircle(cx, cy, 15f, p)
        p.color = Color.argb(245, 8, 8, 10)
        c.drawCircle(cx, cy, 11.5f, p)
        return bmp
    }

    fun botBadgeTexture(name: String, health: Float, maxHealth: Float, isFriendly: Boolean): Bitmap {
        val w = 256; val h = 64
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val accent = if (isFriendly) Color.rgb(56, 189, 248) else Color.rgb(239, 68, 68)

        p.color = Color.argb(214, 11, 15, 23)
        c.drawRoundRect(4f, 6f, w - 4f, h - 6f, 14f, 14f, p)

        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.5f
        p.color = accent
        c.drawRoundRect(4f, 6f, w - 4f, h - 6f, 14f, 14f, p)

        p.style = Paint.Style.FILL
        p.color = accent
        c.drawCircle(24f, 25f, 5.5f, p)

        p.color = Color.rgb(241, 245, 249)
        p.textSize = 20f
        p.isFakeBoldText = true
        c.drawText(name.take(16), 38f, 32f, p)

        p.color = Color.argb(220, 30, 41, 59)
        c.drawRoundRect(16f, 42f, w - 16f, 52f, 4f, 4f, p)

        val frac = (health / max(1f, maxHealth)).coerceIn(0f, 1f)
        p.color = if (isFriendly) Color.rgb(34, 197, 94) else Color.rgb(239, 68, 68)
        c.drawRoundRect(16f, 42f, 16f + (w - 32f) * frac, 52f, 4f, 4f, p)
        return bmp
    }

    fun crateLabelTexture(text: String, borderColorArgb: Long): Bitmap {
        val w = 320; val h = 58
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val border = borderColorArgb.toInt()
        p.color = Color.argb(226, 10, 14, 22)
        c.drawRoundRect(3f, 3f, w - 3f, h - 3f, 14f, 14f, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        p.color = border
        c.drawRoundRect(3f, 3f, w - 3f, h - 3f, 14f, 14f, p)
        p.style = Paint.Style.FILL
        p.color = Color.rgb(248, 250, 252)
        p.textAlign = Paint.Align.CENTER
        p.textSize = 21f
        p.isFakeBoldText = true
        c.drawText(text.take(26), w * 0.5f, 36f, p)
        return bmp
    }
}
