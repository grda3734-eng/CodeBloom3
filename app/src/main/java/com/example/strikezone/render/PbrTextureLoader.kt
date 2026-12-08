package com.example.strikezone.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES30
import android.opengl.GLUtils
import androidx.annotation.DrawableRes
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

internal enum class HeightSource {
    LUMINANCE,
    WARM_BRICK_OVER_MORTAR,
    DARK_JOINT_MASONRY
}

internal object PbrTextureLoader {
    private const val GL_TEXTURE_MAX_ANISOTROPY_EXT = 0x84FE
    private const val GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT = 0x84FF
    private const val PHOTO_TEX_CAP = 512

    private var cachedMaxAniso: Float = -1f
    @Volatile
    private var cachedExternalTexFiles: Set<String>? = null

    fun applyAnisotropy(repeat: Boolean) {
        if (!repeat) return
        val maxAniso = queryMaxAnisotropy()
        if (maxAniso > 1f) {
            GLES30.glTexParameterf(
                GLES30.GL_TEXTURE_2D,
                GL_TEXTURE_MAX_ANISOTROPY_EXT,
                min(8f, maxAniso)
            )
        }
    }

    private fun queryMaxAnisotropy(): Float {
        if (cachedMaxAniso >= 0f) return cachedMaxAniso
        val exts = GLES30.glGetString(GLES30.GL_EXTENSIONS) ?: ""
        cachedMaxAniso = if (exts.contains("GL_EXT_texture_filter_anisotropic")) {
            val buf = FloatArray(1)
            GLES30.glGetFloatv(GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT, buf, 0)
            max(1f, buf[0])
        } else {
            1f
        }
        return cachedMaxAniso
    }

    private fun listExternalTextureAssets(context: Context): Set<String> {
        return cachedExternalTexFiles ?: synchronized(this) {
            cachedExternalTexFiles ?: (runCatching {
                context.assets.list("textures")?.toSet()
            }.getOrNull() ?: emptySet()).also { cachedExternalTexFiles = it }
        }
    }

    private fun findAssetByPrefix(files: Set<String>, key: String, suffixes: Array<String>): String? {
        for (suffix in suffixes) {
            for (ext in arrayOf(".jpg", ".jpeg", ".png", ".webp")) {
                val exact = "${key}_${suffix}${ext}"
                if (exact in files) return "textures/$exact"
            }
        }
        val lowerKey = key.lowercase()
        for (f in files) {
            val lf = f.lowercase()
            if (!lf.startsWith(lowerKey)) continue
            if (suffixes.any { s -> lf.contains("_$s.") || lf.contains("-$s.") }) {
                return "textures/$f"
            }
        }
        return null
    }

    /**
     * Loads an external full PBR texture set from `app/src/main/assets/textures/` if present
     * (supports ambientCG / Poly Haven naming such as `asphalt_color.jpg`, `asphalt_normalgl.jpg`,
     * `asphalt_roughness.jpg`, `asphalt_ao.jpg`). Returns null if no matching color map exists.
     */
    fun tryLoadExternalPbr(
        context: Context,
        key: String,
        ownedTexIds: MutableList<Int>,
        bumpStrength: Float,
        roughScale: Float,
        tintR: Float = 1f,
        tintG: Float = 1f,
        tintB: Float = 1f,
        puddleThreshold: Float = 0f
    ): SurfaceTextures? {
        val files = listExternalTextureAssets(context)
        if (files.isEmpty()) return null

        val colorPath = findAssetByPrefix(files, key, arrayOf("color", "albedo", "diff", "diffuse", "basecolor"))
            ?: return null
        val rawColor = decodeAssetBitmap(context, colorPath, PHOTO_TEX_CAP) ?: return null
        val colorBmp = if (tintR != 1f || tintG != 1f || tintB != 1f) {
            tintAndRecycle(rawColor, tintR, tintG, tintB)
        } else rawColor

        val normalPath = findAssetByPrefix(files, key, arrayOf("normalgl", "nor_gl", "normal", "nrm"))
        val roughPath = findAssetByPrefix(files, key, arrayOf("roughness", "rough"))
        val aoPath = findAssetByPrefix(files, key, arrayOf("ambientocclusion", "ao", "occ"))

        if (normalPath == null && roughPath == null && aoPath == null) {
            return uploadMultiScalePhotoSurface(
                bmp = colorBmp,
                ownedTexIds = ownedTexIds,
                bumpStrength = bumpStrength,
                roughScale = roughScale,
                heightSource = HeightSource.LUMINANCE,
                puddleThreshold = puddleThreshold
            )
        }

        val w = colorBmp.width
        val h = colorBmp.height
        val nPix = w * h

        val normalBmp = normalPath?.let { decodeAssetBitmap(context, it, max(w, h)) }?.let { scaleToMatch(it, w, h) }
        val roughBmp = roughPath?.let { decodeAssetBitmap(context, it, max(w, h)) }?.let { scaleToMatch(it, w, h) }
        val aoBmp = aoPath?.let { decodeAssetBitmap(context, it, max(w, h)) }?.let { scaleToMatch(it, w, h) }

        val normalPixels = normalBmp?.let { IntArray(nPix).also { arr -> it.getPixels(arr, 0, w, 0, 0, w, h) } }
        val roughPixels = roughBmp?.let { IntArray(nPix).also { arr -> it.getPixels(arr, 0, w, 0, 0, w, h) } }
        val aoPixels = aoBmp?.let { IntArray(nPix).also { arr -> it.getPixels(arr, 0, w, 0, 0, w, h) } }
        normalBmp?.recycle()
        roughBmp?.recycle()
        aoBmp?.recycle()

        val colorPixels = if (normalPixels == null || aoPixels == null) {
            IntArray(nPix).also { colorBmp.getPixels(it, 0, w, 0, 0, w, h) }
        } else null

        val pbrBytes = ByteArray(nPix * 4)
        var outIdx = 0
        for (i in 0 until nPix) {
            val nx: Int
            val ny: Int
            if (normalPixels != null) {
                val nc = normalPixels[i]
                nx = (nc shr 16) and 0xFF
                ny = (nc shr 8) and 0xFF
            } else {
                nx = 128
                ny = 128
            }

            val roughByte = if (roughPixels != null) {
                val rc = (roughPixels[i] shr 8) and 0xFF
                (rc * roughScale).toInt().coerceIn(14, 250)
            } else {
                val lum = if (colorPixels != null) pixelLum(colorPixels[i]) else 0.5f
                (roughScale * (0.48f + (1f - lum) * 0.34f) * 255f).toInt().coerceIn(14, 250)
            }

            val aoByte = if (aoPixels != null) {
                (aoPixels[i] shr 8) and 0xFF
            } else {
                230
            }

            pbrBytes[outIdx++] = nx.toByte()
            pbrBytes[outIdx++] = ny.toByte()
            pbrBytes[outIdx++] = roughByte.toByte()
            pbrBytes[outIdx++] = aoByte.toByte()
        }

        val albedoId = uploadRgbaBitmap(colorBmp, repeat = true, ownedTexIds = ownedTexIds)
        val pbrId = uploadPackedPbr(pbrBytes, w, h, repeat = true, ownedTexIds = ownedTexIds)
        return SurfaceTextures(albedoId, pbrId)
    }

    fun loadDrawablePhotoSurface(
        context: Context,
        @DrawableRes resId: Int,
        ownedTexIds: MutableList<Int>,
        bumpStrength: Float,
        roughScale: Float,
        heightSource: HeightSource = HeightSource.LUMINANCE,
        targetR: Float = -1f,
        targetG: Float = -1f,
        targetB: Float = -1f,
        contrast: Float = 1.0f,
        puddleThreshold: Float = 0f
    ): SurfaceTextures? {
        val raw = decodeDrawableBitmap(context, resId, PHOTO_TEX_CAP) ?: return null
        val graded = if (targetR >= 0f || contrast != 1.0f) {
            recolorFromNeutralAndRecycle(raw, targetR, targetG, targetB, contrast)
        } else {
            raw
        }
        return uploadMultiScalePhotoSurface(
            bmp = graded,
            ownedTexIds = ownedTexIds,
            bumpStrength = bumpStrength,
            roughScale = roughScale,
            heightSource = heightSource,
            puddleThreshold = puddleThreshold
        )
    }

    /**
     * Synthesizes a rich 2-octave (fine 1px + wide 3px) tangent-space Normal map,
     * wide-radius cavity AO, and micro-roughness map from a seamless photographic albedo texture.
     */
    fun uploadMultiScalePhotoSurface(
        bmp: Bitmap,
        ownedTexIds: MutableList<Int>,
        bumpStrength: Float,
        roughScale: Float,
        heightSource: HeightSource = HeightSource.LUMINANCE,
        puddleThreshold: Float = 0f
    ): SurfaceTextures {
        val w = bmp.width
        val h = bmp.height
        val nPix = w * h
        val pixels = IntArray(nPix)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        val height = FloatArray(nPix)
        val isMortar = FloatArray(nPix)
        for (i in 0 until nPix) {
            val c = pixels[i]
            val r = ((c shr 16) and 0xFF) / 255f
            val g = ((c shr 8) and 0xFF) / 255f
            val b = (c and 0xFF) / 255f
            val lum = 0.299f * r + 0.587f * g + 0.114f * b

            when (heightSource) {
                HeightSource.LUMINANCE -> {
                    height[i] = lum
                }
                HeightSource.WARM_BRICK_OVER_MORTAR -> {
                    // Red/orange clay bricks have strong (r - b) warmth; recessed mortar is neutral grey
                    val warmth = (r - (g * 0.45f + b * 0.55f)).coerceIn(0f, 1f)
                    val brickMask = ((warmth - 0.08f) / 0.14f).coerceIn(0f, 1f)
                    isMortar[i] = 1f - brickMask
                    // Bricks sit raised (0.45..1.0) with surface relief; mortar sits recessed (0.05..0.28)
                    height[i] = brickMask * (0.58f + lum * 0.42f) + (1f - brickMask) * (0.06f + lum * 0.18f)
                }
                HeightSource.DARK_JOINT_MASONRY -> {
                    // Warm sandstone blocks are brighter than dusty dark mortar crevices
                    val jointMask = ((0.54f - lum) / 0.22f).coerceIn(0f, 1f)
                    isMortar[i] = jointMask
                    height[i] = (lum * 0.85f + (1f - jointMask) * 0.25f).coerceIn(0f, 1f)
                }
            }
        }

        val pbrBytes = ByteArray(nPix * 4)
        var outIdx = 0
        val wideStep = max(2, min(4, w / 160))

        for (y in 0 until h) {
            val yu1 = (y - 1 + h) % h
            val yd1 = (y + 1) % h
            val yuW = (y - wideStep + h) % h
            val ydW = (y + wideStep) % h

            for (x in 0 until w) {
                val xl1 = (x - 1 + w) % w
                val xr1 = (x + 1) % w
                val xlW = (x - wideStep + w) % w
                val xrW = (x + wideStep) % w

                // Fine 1px Sobel
                val tl = height[yu1 * w + xl1]; val tc = height[yu1 * w + x]; val tr = height[yu1 * w + xr1]
                val ml = height[y * w + xl1]; val mc = height[y * w + x]; val mr = height[y * w + xr1]
                val bl = height[yd1 * w + xl1]; val bc = height[yd1 * w + x]; val br = height[yd1 * w + xr1]
                val dxFine = (tr + 2f * mr + br) - (tl + 2f * ml + bl)
                val dyFine = (bl + 2f * bc + br) - (tl + 2f * tc + tr)

                // Wide multi-pixel Sobel for bold recessed mortar & crack slopes
                val wtl = height[yuW * w + xlW]; val wtc = height[yuW * w + x]; val wtr = height[yuW * w + xrW]
                val wml = height[y * w + xlW]; val wmr = height[y * w + xrW]
                val wbl = height[ydW * w + xlW]; val wbc = height[ydW * w + x]; val wbr = height[ydW * w + xrW]
                val dxWide = (wtr + 2f * wmr + wbr) - (wtl + 2f * wml + wbl)
                val dyWide = (wbl + 2f * wbc + wbr) - (wtl + 2f * wtc + wtr)

                val dx = dxFine * 0.56f + dxWide * 0.62f
                val dy = dyFine * 0.56f + dyWide * 0.62f

                val sx = -dx * bumpStrength
                val sy = -dy * bumpStrength
                val invLen = 1f / sqrt(sx * sx + sy * sy + 1f)
                val nx = ((sx * invLen * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val ny = ((sy * invLen * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)

                // Multi-radius cavity Ambient Occlusion
                val avgFine = (tl + tc + tr + ml + mr + bl + bc + br) * 0.125f
                val avgWide = (wtl + wtc + wtr + wml + wmr + wbl + wbc + wbr) * 0.125f
                val localDelta = (mc - (avgFine * 0.45f + avgWide * 0.55f))
                val mortarPenalty = isMortar[y * w + x] * 0.36f
                val cavity = (localDelta * 2.6f + 0.78f - mortarPenalty).coerceIn(0f, 1f)
                val ao = ((0.32f + 0.68f * cavity) * 255f).toInt().coerceIn(0, 255)

                // Micro-roughness variation + mortar dryness + optional subtle damp puddles
                var rough = (roughScale * (0.46f + (1f - mc) * 0.42f + isMortar[y * w + x] * 0.22f))
                    .coerceIn(0.08f, 0.98f)
                if (puddleThreshold > 0f) {
                    val u = x.toFloat() / w * 6.283185f
                    val v = y.toFloat() / h * 6.283185f
                    val wave = sin(u * 2f + sin(v * 2f) * 0.9f) * cos(v * 2f - cos(u) * 0.5f)
                    if (wave > puddleThreshold) {
                        val blend = ((wave - puddleThreshold) / 0.25f).coerceIn(0f, 1f)
                        rough = rough * (1f - blend) + 0.16f * blend
                    }
                }

                pbrBytes[outIdx++] = nx.toByte()
                pbrBytes[outIdx++] = ny.toByte()
                pbrBytes[outIdx++] = (rough * 255f).toInt().coerceIn(0, 255).toByte()
                pbrBytes[outIdx++] = ao.toByte()
            }
        }

        val albedoId = uploadRgbaBitmap(bmp, repeat = true, ownedTexIds = ownedTexIds)
        val pbrId = uploadPackedPbr(pbrBytes, w, h, repeat = true, ownedTexIds = ownedTexIds)
        return SurfaceTextures(albedoId, pbrId)
    }

    private fun uploadRgbaBitmap(
        bmp: Bitmap,
        repeat: Boolean,
        ownedTexIds: MutableList<Int>
    ): Int {
        val tex = IntArray(1)
        GLES30.glGenTextures(1, tex, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex[0])
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        val wrap = if (repeat) GLES30.GL_REPEAT else GLES30.GL_CLAMP_TO_EDGE
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        applyAnisotropy(repeat)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        bmp.recycle()
        ownedTexIds.add(tex[0])
        return tex[0]
    }

    private fun uploadPackedPbr(
        pbrBytes: ByteArray,
        w: Int,
        h: Int,
        repeat: Boolean,
        ownedTexIds: MutableList<Int>
    ): Int {
        val tex = IntArray(1)
        GLES30.glGenTextures(1, tex, 0)
        val buf = ByteBuffer.allocateDirect(pbrBytes.size).order(ByteOrder.nativeOrder())
        buf.put(pbrBytes).position(0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex[0])
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, w, h, 0,
            GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf
        )
        val wrap = if (repeat) GLES30.GL_REPEAT else GLES30.GL_CLAMP_TO_EDGE
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        applyAnisotropy(repeat)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        ownedTexIds.add(tex[0])
        return tex[0]
    }

    private fun decodeDrawableBitmap(context: Context, @DrawableRes resId: Int, maxDim: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
                inScaled = false
            }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            val srcMax = max(bounds.outWidth, bounds.outHeight)
            var sample = 1
            while (srcMax / (sample * 2) >= maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inScaled = false
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return null
            if (bmp.width > maxDim || bmp.height > maxDim) {
                val scaled = Bitmap.createScaledBitmap(bmp, maxDim, maxDim, true)
                if (scaled !== bmp) bmp.recycle()
                scaled
            } else bmp
        }.getOrNull()
    }

    private fun decodeAssetBitmap(context: Context, path: String, maxDim: Int): Bitmap? {
        return runCatching {
            val bytes = context.assets.open(path).use { it.readBytes() }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val srcMax = max(bounds.outWidth, bounds.outHeight)
            var sample = 1
            while (srcMax / (sample * 2) >= maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
            if (bmp.width > maxDim || bmp.height > maxDim) {
                val scaled = Bitmap.createScaledBitmap(bmp, maxDim, maxDim, true)
                if (scaled !== bmp) bmp.recycle()
                scaled
            } else bmp
        }.getOrNull()
    }

    private fun scaleToMatch(bmp: Bitmap, w: Int, h: Int): Bitmap {
        if (bmp.width == w && bmp.height == h) return bmp
        val scaled = Bitmap.createScaledBitmap(bmp, w, h, true)
        if (scaled !== bmp) bmp.recycle()
        return scaled
    }

    private fun tintAndRecycle(src: Bitmap, tr: Float, tg: Float, tb: Float): Bitmap {
        val w = src.width
        val h = src.height
        val pix = IntArray(w * h)
        src.getPixels(pix, 0, w, 0, 0, w, h)
        src.recycle()
        for (i in pix.indices) {
            val c = pix[i]
            val r = (((c shr 16) and 0xFF) * tr).toInt().coerceIn(0, 255)
            val g = (((c shr 8) and 0xFF) * tg).toInt().coerceIn(0, 255)
            val b = ((c and 0xFF) * tb).toInt().coerceIn(0, 255)
            pix[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pix, 0, w, 0, 0, w, h)
        }
    }

    /**
     * Color-grades a photographic texture toward a target sRGB color while preserving its
     * real micro-pores, weathering streaks, and grain contrast.
     */
    private fun recolorFromNeutralAndRecycle(
        src: Bitmap,
        targetR: Float,
        targetG: Float,
        targetB: Float,
        contrast: Float
    ): Bitmap {
        val w = src.width
        val h = src.height
        val pix = IntArray(w * h)
        src.getPixels(pix, 0, w, 0, 0, w, h)
        src.recycle()

        var meanLum = 0.0
        for (i in pix.indices) {
            meanLum += pixelLum(pix[i])
        }
        val avg = max(0.15f, (meanLum / max(1, pix.size)).toFloat())

        for (i in pix.indices) {
            val c = pix[i]
            val sr = ((c shr 16) and 0xFF) / 255f
            val sg = ((c shr 8) and 0xFF) / 255f
            val sb = (c and 0xFF) / 255f

            val outR: Float
            val outG: Float
            val outB: Float
            if (targetR >= 0f) {
                val lum = 0.299f * sr + 0.587f * sg + 0.114f * sb
                val detail = (1f + ((lum - avg) / avg) * contrast).coerceIn(0.45f, 1.45f)
                outR = targetR * detail
                outG = targetG * detail
                outB = targetB * detail
            } else {
                outR = avg + (sr - avg) * contrast
                outG = avg + (sg - avg) * contrast
                outB = avg + (sb - avg) * contrast
            }

            val ri = (outR * 255f).toInt().coerceIn(0, 255)
            val gi = (outG * 255f).toInt().coerceIn(0, 255)
            val bi = (outB * 255f).toInt().coerceIn(0, 255)
            pix[i] = (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pix, 0, w, 0, 0, w, h)
        }
    }

    private fun pixelLum(argb: Int): Float {
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return (0.299f * r + 0.587f * g + 0.114f * b) / 255f
    }
}
