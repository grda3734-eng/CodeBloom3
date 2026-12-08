package com.example.strikezone.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

internal object TextureNoise {
    fun hash2D(x: Int, y: Int, seed: Int): Float {
        var n = x * 374761393 + y * 668265263 + seed * 1442695041
        n = (n xor (n shr 13)) * 1274126177
        return ((n xor (n shr 16)) ushr 0).toLong().toFloat() / 4294967295f
    }

    fun smoothNoise(x: Float, y: Float, seed: Int): Float {
        val ix = kotlin.math.floor(x).toInt()
        val iy = kotlin.math.floor(y).toInt()
        val fx = x - ix
        val fy = y - iy
        val u = fx * fx * (3f - 2f * fx)
        val v = fy * fy * (3f - 2f * fy)
        val a = hash2D(ix, iy, seed)
        val b = hash2D(ix + 1, iy, seed)
        val c = hash2D(ix, iy + 1, seed)
        val d = hash2D(ix + 1, iy + 1, seed)
        return a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v
    }

    fun fbm2D(x: Float, y: Float, seed: Int, octaves: Int = 3): Float {
        var total = 0f
        var amp = 0.5f
        var freq = 1f
        var norm = 0f
        for (i in 0 until octaves) {
            total += smoothNoise(x * freq, y * freq, seed + i * 31) * amp
            norm += amp
            amp *= 0.5f
            freq *= 2f
        }
        return total / norm
    }

    fun argb(r: Int, g: Int, b: Int, a: Int = 255): Int {
        val rc = r.coerceIn(0, 255)
        val gc = g.coerceIn(0, 255)
        val bc = b.coerceIn(0, 255)
        val ac = a.coerceIn(0, 255)
        return Color.argb(ac, rc, gc, bc)
    }

    fun tintPixelBuffer(
        w: Int,
        h: Int,
        baseR: Int,
        baseG: Int,
        baseB: Int,
        variance: Int,
        seed: Int,
        streakX: Float = 0f
    ): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(w * h)
        var idx = 0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val n1 = fbm2D(x * 0.08f, y * 0.08f, seed, 3)
                val n2 = if (streakX > 0f) {
                    smoothNoise(x * 0.03f * streakX, y * 0.35f, seed + 99)
                } else {
                    smoothNoise(x * 0.28f, y * 0.28f, seed + 99)
                }
                val grain = hash2D(x, y, seed + 211) - 0.5f
                val delta = ((n1 - 0.5f) * 1.15f + (n2 - 0.5f) * 0.55f + grain * 0.35f) * variance
                pixels[idx++] = argb(
                    (baseR + delta).toInt(),
                    (baseG + delta).toInt(),
                    (baseB + delta).toInt()
                )
            }
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        return bmp
    }
}

internal object TextureGeneratorsMap {
    fun asphalt(): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, 46, 51, 59, 32, 11)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 750) {
            val rx = TextureNoise.hash2D(i, 1, 11) * w
            val ry = TextureNoise.hash2D(i, 2, 11) * h
            val sz = 1f + TextureNoise.hash2D(i, 3, 11) * 1.9f
            val shade = if (TextureNoise.hash2D(i, 4, 11) > 0.5f) 76 else 28
            p.color = TextureNoise.argb(shade, shade + 2, shade + 6, 130)
            c.drawRect(rx, ry, rx + sz, ry + sz, p)
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.3f
        p.color = TextureNoise.argb(20, 22, 26, 175)
        for (k in 0 until 3) {
            val path = Path()
            var x = TextureNoise.hash2D(k, 10, 44) * w
            var y = TextureNoise.hash2D(k, 20, 44) * h
            path.moveTo(x, y)
            for (s in 0 until 7) {
                x += (TextureNoise.hash2D(k * 10 + s, 1, 55) - 0.5f) * 44f
                y += (TextureNoise.hash2D(k * 10 + s, 2, 55) - 0.5f) * 44f
                path.lineTo(x, y)
            }
            c.drawPath(path, p)
        }
        return bmp
    }

    fun grass(): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, 72, 114, 52, 34, 23)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 950) {
            val x = TextureNoise.hash2D(i, 1, 77) * w
            val y = TextureNoise.hash2D(i, 2, 77) * h
            val len = 3f + TextureNoise.hash2D(i, 3, 77) * 5f
            p.strokeWidth = 1.2f
            p.color = if (TextureNoise.hash2D(i, 4, 77) > 0.5f) {
                TextureNoise.argb(95, 140, 68, 170)
            } else {
                TextureNoise.argb(46, 78, 32, 160)
            }
            c.drawLine(x, y, x + (TextureNoise.hash2D(i, 5, 77) - 0.5f) * 4f, y - len, p)
        }
        return bmp
    }

    fun concrete(baseR: Int = 148, baseG: Int = 154, baseB: Int = 160, seed: Int = 33, tileLines: Boolean = true): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, baseR, baseG, baseB, 28, seed)
        val c = Canvas(bmp)
        val p = Paint()
        for (i in 0 until 160) {
            val x = TextureNoise.hash2D(i, 1, seed + 5) * w
            val y = TextureNoise.hash2D(i, 2, seed + 5) * h
            val r = 2f + TextureNoise.hash2D(i, 3, seed + 5) * 6f
            p.color = TextureNoise.argb(baseR - 22, baseG - 22, baseB - 20, 42)
            c.drawCircle(x, y, r, p)
        }
        if (tileLines) {
            p.strokeWidth = 2f
            p.color = TextureNoise.argb(baseR - 42, baseG - 42, baseB - 40, 150)
            c.drawLine(0f, h * 0.5f, w.toFloat(), h * 0.5f, p)
            c.drawLine(w * 0.5f, 0f, w * 0.5f, h.toFloat(), p)
            c.drawLine(0f, 1f, w.toFloat(), 1f, p)
            c.drawLine(1f, 0f, 1f, h.toFloat(), p)
        }
        return bmp
    }

    fun stucco(r: Int, g: Int, b: Int, seed: Int): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, r, g, b, 24, seed)
        val c = Canvas(bmp)
        val p = Paint()
        for (y in 0 until h step 14) {
            p.color = TextureNoise.argb(r - 18, g - 18, b - 18, 85)
            c.drawRect(0f, y.toFloat(), w.toFloat(), y + 1.4f, p)
            p.color = TextureNoise.argb(r + 18, g + 18, b + 18, 70)
            c.drawRect(0f, y + 1.5f, w.toFloat(), y + 2.6f, p)
        }
        return bmp
    }

    fun sandstone(): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, 206, 178, 134, 28, 71)
        val c = Canvas(bmp)
        val p = Paint()
        for (i in 0 until 8) {
            val y = i * (h / 8f)
            p.color = TextureNoise.argb(148, 122, 88, 95)
            c.drawRect(0f, y, w.toFloat(), y + 2f, p)
            val offset = if (i % 2 == 0) 0f else w / 4f
            p.color = TextureNoise.argb(150, 124, 90, 80)
            c.drawRect(offset, y, offset + 2f, y + h / 8f, p)
            c.drawRect((offset + w / 2f) % w, y, ((offset + w / 2f) % w) + 2f, y + h / 8f, p)
        }
        return bmp
    }

    fun stonePaving(): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, 146, 132, 112, 24, 83)
        val c = Canvas(bmp)
        val p = Paint()
        val rows = 6; val cols = 6
        val cw = w.toFloat() / cols; val ch = h.toFloat() / rows
        for (r in 0 until rows) {
            val shift = if (r % 2 == 0) 0f else cw * 0.5f
            for (col in -1..cols) {
                val shade = (TextureNoise.hash2D(col + 2, r, 83) * 28f - 14f).toInt()
                p.style = Paint.Style.FILL
                p.color = TextureNoise.argb(150 + shade, 136 + shade, 115 + shade)
                val rx = col * cw + shift + 2f
                val ry = r * ch + 2f
                c.drawRoundRect(rx, ry, rx + cw - 4f, ry + ch - 4f, 4f, 4f, p)
            }
        }
        return bmp
    }

    fun brick(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(TextureNoise.argb(176, 168, 156))
        val p = Paint()
        val rows = 10; val cols = 4
        val bh = h.toFloat() / rows; val bw = w.toFloat() / cols
        for (r in 0 until rows) {
            val offset = if (r % 2 == 0) 0f else bw * 0.5f
            for (col in -1..cols) {
                val n = TextureNoise.hash2D(col + 3, r, 91)
                val rr = (146 + n * 42).toInt()
                val gg = (68 + n * 24).toInt()
                val bb = (50 + n * 18).toInt()
                p.color = TextureNoise.argb(rr, gg, bb)
                c.drawRect(col * bw + offset + 2f, r * bh + 2f, col * bw + offset + bw - 2f, r * bh + bh - 2f, p)
            }
        }
        return bmp
    }

    fun wood(baseR: Int = 148, baseG: Int = 100, baseB: Int = 58, seed: Int = 105): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, baseR, baseG, baseB, 26, seed, streakX = 3.2f)
        val c = Canvas(bmp)
        val p = Paint()
        for (i in 0 until 6) {
            val y = i * (h / 6f)
            p.color = TextureNoise.argb(baseR - 45, baseG - 35, baseB - 24, 150)
            c.drawRect(0f, y, w.toFloat(), y + 2f, p)
        }
        return bmp
    }

    fun woodCrate(): Bitmap {
        val bmp = wood(162, 118, 70, 121)
        val c = Canvas(bmp)
        val p = Paint()
        p.style = Paint.Style.STROKE
        p.strokeWidth = 18f
        p.color = TextureNoise.argb(122, 84, 46)
        c.drawRect(9f, 9f, 247f, 247f, p)
        p.strokeWidth = 14f
        c.drawLine(14f, 14f, 242f, 242f, p)
        c.drawLine(242f, 14f, 14f, 242f, p)
        p.style = Paint.Style.FILL
        p.color = TextureNoise.argb(66, 70, 76)
        for (px in floatArrayOf(12f, 244f)) {
            for (py in floatArrayOf(12f, 244f)) {
                c.drawCircle(px, py, 4f, p)
            }
        }
        return bmp
    }

    fun woodDoor(): Bitmap {
        val bmp = wood(116, 72, 42, 131)
        val c = Canvas(bmp)
        val p = Paint()
        p.style = Paint.Style.STROKE
        p.strokeWidth = 8f
        p.color = TextureNoise.argb(74, 44, 24)
        c.drawRect(8f, 8f, 248f, 248f, p)
        c.drawRect(28f, 24f, 228f, 116f, p)
        c.drawRect(28f, 138f, 228f, 232f, p)
        p.style = Paint.Style.FILL
        p.color = TextureNoise.argb(214, 178, 86)
        c.drawCircle(214f, 132f, 8f, p)
        return bmp
    }

    fun corrugatedRoof(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(w * h)
        var idx = 0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val wave = sin(x * 0.42f) * 20f
                val g = (TextureNoise.fbm2D(x * 0.1f, y * 0.1f, 141) - 0.5f) * 20f
                val v = (104 + wave + g).toInt()
                pixels[idx++] = TextureNoise.argb(v - 6, v, v + 8)
            }
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        return bmp
    }

    fun shippingContainer(r: Int, g: Int, b: Int, seed: Int): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(w * h)
        var idx = 0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val rib = sin(x * 0.48f) * 24f
                val wear = (TextureNoise.fbm2D(x * 0.09f, y * 0.09f, seed) - 0.5f) * 24f
                val rimShadow = if (y < 14 || y > h - 14) -24f else 0f
                pixels[idx++] = TextureNoise.argb(
                    (r + rib + wear + rimShadow).toInt(),
                    (g + rib + wear + rimShadow).toInt(),
                    (b + rib + wear + rimShadow).toInt()
                )
            }
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        val c = Canvas(bmp)
        val p = Paint()
        p.color = TextureNoise.argb(235, 238, 240, 210)
        p.textSize = 22f
        p.isFakeBoldText = true
        c.drawText("SZ-CARGO", 24f, 54f, p)
        p.color = TextureNoise.argb(230, 190, 45, 200)
        c.drawRect(24f, 62f, 146f, 68f, p)
        return bmp
    }

    fun tile(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(TextureNoise.argb(122, 130, 136))
        val p = Paint()
        val cell = 64f
        for (ry in 0 until 4) {
            for (cx in 0 until 4) {
                val even = (rxParity(cx, ry))
                val base = if (even) 206 else 184
                p.color = TextureNoise.argb(base, base + 4, base + 8)
                c.drawRect(cx * cell + 2f, ry * cell + 2f, (cx + 1) * cell - 2f, (ry + 1) * cell - 2f, p)
            }
        }
        return bmp
    }

    private fun rxParity(a: Int, b: Int): Boolean = ((a + b) and 1) == 0

    fun water(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(w * h)
        var idx = 0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val f1 = TextureNoise.fbm2D(x * 0.06f, y * 0.06f, 201, 3)
                val f2 = sin((x + y) * 0.14f) * 0.5f + 0.5f
                val caustic = max(0f, f2 - 0.65f) * 75f
                pixels[idx++] = TextureNoise.argb(
                    (22 + f1 * 28 + caustic * 0.7f).toInt(),
                    (118 + f1 * 48 + caustic).toInt(),
                    (158 + f1 * 56 + caustic).toInt(),
                    205
                )
            }
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        return bmp
    }

    fun awning(r1: Int, g1: Int, b1: Int): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        val sw = w / 8f
        for (i in 0 until 8) {
            p.color = if (i % 2 == 0) TextureNoise.argb(r1, g1, b1) else TextureNoise.argb(232, 232, 226)
            c.drawRect(i * sw, 0f, (i + 1) * sw, h.toFloat(), p)
        }
        return bmp
    }

    fun hazard(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(TextureNoise.argb(228, 178, 22))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = TextureNoise.argb(24, 24, 28)
        val step = 48f
        var x = -h.toFloat()
        while (x < w + h) {
            val path = Path()
            path.moveTo(x, 0f)
            path.lineTo(x + step * 0.5f, 0f)
            path.lineTo(x + step * 0.5f + h, h.toFloat())
            path.lineTo(x + h, h.toFloat())
            path.close()
            c.drawPath(path, p)
            x += step
        }
        return bmp
    }

    fun barrel(r: Int, g: Int, b: Int): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, r, g, b, 24, r + g + b)
        val c = Canvas(bmp)
        val p = Paint()
        p.color = TextureNoise.argb(r - 36, g - 36, b - 36)
        c.drawRect(0f, 76f, w.toFloat(), 88f, p)
        c.drawRect(0f, 168f, w.toFloat(), 180f, p)
        p.color = TextureNoise.argb(230, 194, 44)
        c.drawRect(0f, 118f, w.toFloat(), 138f, p)
        return bmp
    }

    fun windowGlass(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        p.shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            TextureNoise.argb(145, 200, 232, 160),
            TextureNoise.argb(128, 176, 205, 165),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null
        p.color = TextureNoise.argb(235, 248, 255, 85)
        val path = Path()
        path.moveTo(28f, 0f); path.lineTo(74f, 0f); path.lineTo(0f, 74f); path.lineTo(0f, 28f); path.close()
        c.drawPath(path, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 10f
        p.color = TextureNoise.argb(220, 224, 228, 220)
        c.drawRect(5f, 5f, w - 5f, h - 5f, p)
        return bmp
    }

    fun targetTexture(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(TextureNoise.argb(230, 224, 212))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = w * 0.5f; val cy = h * 0.5f
        val radii = floatArrayOf(104f, 80f, 56f, 32f, 14f)
        val colors = intArrayOf(
            TextureNoise.argb(200, 42, 42),
            TextureNoise.argb(238, 235, 228),
            TextureNoise.argb(204, 42, 42),
            TextureNoise.argb(238, 235, 228),
            TextureNoise.argb(236, 184, 34)
        )
        for (i in radii.indices) {
            p.color = colors[i]
            c.drawCircle(cx, cy, radii[i], p)
        }
        return bmp
    }

    fun nuketownSign(): Bitmap {
        val w = 512; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(TextureNoise.argb(30, 62, 108))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 10f
        p.color = TextureNoise.argb(240, 200, 56)
        c.drawRoundRect(12f, 12f, w - 12f, h - 12f, 18f, 18f, p)
        p.style = Paint.Style.FILL
        p.color = TextureNoise.argb(246, 212, 86)
        p.textAlign = Paint.Align.CENTER
        p.textSize = 56f
        p.isFakeBoldText = true
        c.drawText("NUKETOWN", w * 0.5f, 104f, p)
        p.color = TextureNoise.argb(240, 245, 248)
        p.textSize = 26f
        c.drawText("POPULATION: 04", w * 0.5f, 152f, p)
        p.color = TextureNoise.argb(110, 226, 244)
        p.textSize = 20f
        c.drawText("WELCOME TO THE ZONE", w * 0.5f, 198f, p)
        return bmp
    }

    fun treadplate(): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, 86, 94, 104, 18, 230)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (y in 8 until h step 20) {
            for (x in 8 until w step 20) {
                p.color = TextureNoise.argb(136, 144, 154)
                c.save()
                c.translate(x.toFloat(), y.toFloat())
                c.rotate(if (((x + y) / 20) % 2 == 0) 45f else -45f)
                c.drawOval(-5f, -2f, 5f, 2f, p)
                c.restore()
            }
        }
        return bmp
    }

    fun busYellow(): Bitmap {
        val bmp = TextureNoise.tintPixelBuffer(256, 256, 228, 174, 34, 14, 241)
        val c = Canvas(bmp)
        val p = Paint()
        p.color = TextureNoise.argb(22, 24, 28)
        c.drawRect(0f, 120f, 256f, 138f, p)
        p.color = TextureNoise.argb(240, 244, 244)
        c.drawRect(0f, 108f, 256f, 114f, p)
        return bmp
    }

    fun carPaint(r: Int, g: Int, b: Int): Bitmap = TextureNoise.tintPixelBuffer(256, 256, r, g, b, 12, r + g * 2)

    fun carGrille(): Bitmap {
        val w = 256; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(TextureNoise.argb(24, 26, 30))
        val p = Paint()
        p.color = TextureNoise.argb(148, 156, 166)
        for (x in 12 until w step 16) {
            c.drawRect(x.toFloat(), 10f, x + 5f, h - 10f, p)
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = 8f
        p.color = TextureNoise.argb(190, 198, 206)
        c.drawRect(4f, 4f, w - 4f, h - 4f, p)
        return bmp
    }

    fun headlight(): Bitmap {
        val w = 128; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(TextureNoise.argb(248, 244, 220))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = TextureNoise.argb(255, 255, 255)
        c.drawCircle(64f, 64f, 40f, p)
        return bmp
    }

    fun taillight(): Bitmap {
        val w = 128; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(TextureNoise.argb(200, 26, 26))
        val p = Paint()
        p.color = TextureNoise.argb(240, 120, 40)
        c.drawRect(12f, 14f, 116f, 46f, p)
        return bmp
    }

    fun wheelRim(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(TextureNoise.argb(26, 28, 32))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = TextureNoise.argb(180, 188, 198)
        c.drawCircle(128f, 128f, 88f, p)
        p.color = TextureNoise.argb(46, 52, 58)
        for (i in 0 until 5) {
            val a = i * (Math.PI * 2.0 / 5.0).toFloat()
            val px = 128f + cos(a) * 52f
            val py = 128f + sin(a) * 52f
            c.drawCircle(px, py, 16f, p)
        }
        p.color = TextureNoise.argb(215, 220, 228)
        c.drawCircle(128f, 128f, 20f, p)
        return bmp
    }

    fun militaryArmor(): Bitmap {
        val bmp = TextureNoise.tintPixelBuffer(256, 256, 74, 88, 62, 18, 255)
        val c = Canvas(bmp)
        val p = Paint()
        p.color = TextureNoise.argb(46, 54, 40, 180)
        c.drawRect(0f, 124f, 256f, 130f, p)
        c.drawRect(124f, 0f, 130f, 256f, p)
        return bmp
    }

    fun tireTread(): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, 30, 32, 36, 12, 260)
        val c = Canvas(bmp)
        val p = Paint()
        p.color = TextureNoise.argb(18, 20, 22)
        for (y in 0 until h step 24) {
            c.drawRect(0f, y.toFloat(), w.toFloat(), y + 8f, p)
        }
        return bmp
    }

    fun windshield(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        p.shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            TextureNoise.argb(46, 68, 86),
            TextureNoise.argb(18, 26, 36),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        return bmp
    }

    fun sandbag(): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, 166, 146, 110, 22, 270)
        val c = Canvas(bmp)
        val p = Paint()
        p.color = TextureNoise.argb(122, 102, 74, 110)
        for (i in 0 until 256 step 12) {
            c.drawLine(0f, i.toFloat(), w.toFloat(), i.toFloat(), p)
            c.drawLine(i.toFloat(), 0f, i.toFloat(), h.toFloat(), p)
        }
        return bmp
    }

    fun metalShutter(): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, 128, 136, 146, 14, 281)
        val c = Canvas(bmp)
        val p = Paint()
        for (y in 0 until h step 22) {
            p.color = TextureNoise.argb(80, 86, 94)
            c.drawRect(0f, y.toFloat(), w.toFloat(), y + 4f, p)
            p.color = TextureNoise.argb(160, 168, 178)
            c.drawRect(0f, y + 4f, w.toFloat(), y + 8f, p)
        }
        return bmp
    }

    fun acUnit(): Bitmap {
        val w = 256; val h = 256
        val bmp = TextureNoise.tintPixelBuffer(w, h, 174, 178, 182, 12, 290)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = TextureNoise.argb(38, 42, 48)
        c.drawCircle(96f, 128f, 64f, p)
        p.color = TextureNoise.argb(70, 76, 84)
        for (i in 0 until 5) {
            val a = i * (Math.PI * 2.0 / 5.0).toFloat()
            p.strokeWidth = 10f
            c.drawLine(96f, 128f, 96f + cos(a) * 58f, 128f + sin(a) * 58f, p)
        }
        p.strokeWidth = 4f
        p.color = TextureNoise.argb(66, 72, 78)
        for (y in 44..212 step 16) {
            c.drawLine(178f, y.toFloat(), 236f, y.toFloat(), p)
        }
        return bmp
    }

    fun canvasOlive(): Bitmap = TextureNoise.tintPixelBuffer(256, 256, 98, 108, 72, 20, 305)
}
