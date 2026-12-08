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
        val bmp = TextureNoise.tintPixelBuffer(w, h, baseR, baseG, baseB, 22, baseR + baseG)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val spots = intArrayOf(
            TextureNoise.argb(46, 56, 38, 170),
            TextureNoise.argb(114, 106, 78, 160),
            TextureNoise.argb(66, 78, 52, 165)
        )
        for (i in 0 until 45) {
            p.color = spots[i % spots.size]
            val cx = TextureNoise.hash2D(i, 1, 611) * w
            val cy = TextureNoise.hash2D(i, 2, 611) * h
            val rx = 12f + TextureNoise.hash2D(i, 3, 611) * 26f
            val ry = 8f + TextureNoise.hash2D(i, 4, 611) * 20f
            c.drawOval(cx - rx, cy - ry, cx + rx, cy + ry, p)
        }
        return bmp
    }

    fun molleVest(baseR: Int, baseG: Int, baseB: Int): Bitmap {
        val bmp = TextureNoise.tintPixelBuffer(256, 256, baseR, baseG, baseB, 18, baseR * 3)
        val c = Canvas(bmp)
        val p = Paint()
        for (y in 36..210 step 28) {
            p.color = TextureNoise.argb(baseR - 20, baseG - 20, baseB - 20)
            c.drawRect(18f, y.toFloat(), 238f, y + 14f, p)
            p.color = TextureNoise.argb(24, 28, 32, 170)
            for (x in 36..220 step 28) {
                c.drawRect(x.toFloat(), y.toFloat(), x + 3f, y + 14f, p)
            }
        }
        return bmp
    }

    fun ghostSkullMask(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(TextureNoise.argb(30, 34, 40))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Bone-white lower skull + nasal bridge
        p.color = TextureNoise.argb(232, 228, 218)
        val skull = Path()
        skull.moveTo(74f, 112f)
        skull.quadTo(128f, 92f, 182f, 112f)
        skull.lineTo(174f, 188f)
        skull.lineTo(148f, 224f)
        skull.lineTo(108f, 224f)
        skull.lineTo(82f, 188f)
        skull.close()
        c.drawPath(skull, p)

        // Eye sockets
        p.color = TextureNoise.argb(22, 24, 28)
        c.drawOval(76f, 84f, 116f, 118f, p)
        c.drawOval(140f, 84f, 180f, 118f, p)
        // Nasal cavity
        val nose = Path()
        nose.moveTo(128f, 128f)
        nose.lineTo(116f, 156f)
        nose.lineTo(140f, 156f)
        nose.close()
        c.drawPath(nose, p)
        // Teeth slits
        p.color = TextureNoise.argb(34, 34, 38)
        for (tx in 96..160 step 13) {
            c.drawRect(tx.toFloat(), 176f, tx + 4f, 210f, p)
        }
        p.color = TextureNoise.argb(24, 26, 30)
        c.drawRect(88f, 190f, 168f, 194f, p)
        // Glowing intense irises
        p.color = TextureNoise.argb(228, 236, 244)
        c.drawCircle(96f, 102f, 5f, p)
        c.drawCircle(160f, 102f, 5f, p)
        return bmp
    }

    fun tacticalHalfMask(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(TextureNoise.argb(32, 36, 42))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = TextureNoise.argb(206, 166, 134)
        c.drawRect(70f, 80f, 186f, 124f, p)
        p.color = TextureNoise.argb(26, 28, 34)
        c.drawOval(80f, 92f, 114f, 112f, p)
        c.drawOval(142f, 92f, 176f, 112f, p)
        p.color = TextureNoise.argb(46, 52, 58)
        for (y in 134..220 step 8) {
            c.drawLine(82f, y.toFloat(), 174f, y.toFloat(), p)
        }
        return bmp
    }

    fun ballisticVisor(): Bitmap {
        val w = 128; val h = 64
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        p.shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            TextureNoise.argb(246, 152, 42, 235),
            TextureNoise.argb(198, 72, 18, 240),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        return bmp
    }

    fun combatBoot(): Bitmap {
        val bmp = TextureNoise.tintPixelBuffer(128, 128, 36, 38, 42, 14, 707)
        val c = Canvas(bmp)
        val p = Paint()
        p.color = TextureNoise.argb(20, 22, 24)
        c.drawRect(0f, 98f, 128f, 128f, p)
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

    fun starburstFlash(mythic: Boolean): Bitmap {
        val w = 128; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val inner = if (mythic) Color.argb(255, 224, 248, 255) else Color.argb(255, 255, 248, 208)
        val mid = if (mythic) Color.argb(210, 148, 72, 255) else Color.argb(210, 255, 166, 48)
        val outer = Color.argb(0, 0, 0, 0)
        p.shader = RadialGradient(64f, 64f, 60f, intArrayOf(inner, mid, outer), floatArrayOf(0f, 0.35f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(64f, 64f, 60f, p)
        p.shader = null
        p.color = inner
        for (i in 0 until 6) {
            val a = i * (PI / 3.0).toFloat()
            val path = Path()
            path.moveTo(64f + cos(a) * 58f, 64f + sin(a) * 58f)
            path.lineTo(64f + cos(a + 0.16f) * 16f, 64f + sin(a + 0.16f) * 16f)
            path.lineTo(64f, 64f)
            path.lineTo(64f + cos(a - 0.16f) * 16f, 64f + sin(a - 0.16f) * 16f)
            path.close()
            c.drawPath(path, p)
        }
        return bmp
    }

    fun smokePuff(): Bitmap {
        val w = 128; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        p.shader = RadialGradient(
            64f, 64f, 60f,
            intArrayOf(
                Color.argb(200, 220, 224, 228),
                Color.argb(110, 178, 184, 192),
                Color.argb(0, 150, 156, 166)
            ),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(64f, 64f, 60f, p)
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
