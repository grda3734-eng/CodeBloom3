package com.example.strikezone.render

import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLES30
import android.opengl.GLUtils
import com.example.R
import com.example.strikezone.engine.MatTag
import com.example.strikezone.model.SkinId
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class SurfaceTextures(
    val albedoTexId: Int,
    val pbrTexId: Int
)

private data class BadgeEntry(
    var revision: Int,
    var texId: Int
)

class TextureStore {
    private val mapSurfaces = HashMap<MatTag, SurfaceTextures>()
    private val skinSurfaces = HashMap<SkinId, SurfaceTextures>()
    private val allOwnedTexIds = ArrayList<Int>()
    private val botBadges = HashMap<String, BadgeEntry>()
    private val labelTextures = HashMap<String, Int>()

    lateinit var darkSteel: SurfaceTextures private set
    lateinit var brushedSteel: SurfaceTextures private set
    lateinit var chromeSteel: SurfaceTextures private set
    lateinit var damascusSteel: SurfaceTextures private set
    lateinit var paracordWrap: SurfaceTextures private set
    lateinit var opticCoated: SurfaceTextures private set
    lateinit var carbonFiber: SurfaceTextures private set
    lateinit var polymer: SurfaceTextures private set
    lateinit var walnut: SurfaceTextures private set
    lateinit var brass: SurfaceTextures private set
    lateinit var titanium: SurfaceTextures private set
    lateinit var obsidian: SurfaceTextures private set
    lateinit var tacticalGlove: SurfaceTextures private set
    lateinit var multicamBlue: SurfaceTextures private set
    lateinit var multicamRed: SurfaceTextures private set
    lateinit var urbanCamo: SurfaceTextures private set
    lateinit var molleVestBlue: SurfaceTextures private set
    lateinit var molleVestRed: SurfaceTextures private set
    lateinit var ghostMask: SurfaceTextures private set
    lateinit var halfMask: SurfaceTextures private set
    lateinit var visor: SurfaceTextures private set
    lateinit var boot: SurfaceTextures private set
    lateinit var forearmSkin: SurfaceTextures private set
    lateinit var watchDial: SurfaceTextures private set
    lateinit var supplyCrateBody: SurfaceTextures private set
    lateinit var supplyCanopy: SurfaceTextures private set
    lateinit var crateLid: SurfaceTextures private set

    var whiteTexId: Int = 0; private set
    var defaultPbrTexId: Int = 0; private set
    var shadowBlobTexId: Int = 0; private set
    var muzzleFlashTexId: Int = 0; private set
    var muzzleFlashHeavyTexId: Int = 0; private set
    var muzzleFlashWideTexId: Int = 0; private set
    var muzzlePlumeTexId: Int = 0; private set
    var mythicFlashTexId: Int = 0; private set
    var smokeTexId: Int = 0; private set
    var bulletHoleTexId: Int = 0; private set

    fun init(context: Context) {
        if (allOwnedTexIds.isNotEmpty()) return

        whiteTexId = uploadSolidRgba(255, 255, 255, 255)
        defaultPbrTexId = uploadSolidRgba(128, 128, 170, 255)

        shadowBlobTexId = uploadAlphaBitmap(TextureGeneratorsGear.radialShadow(), repeat = false)
        muzzleFlashTexId = uploadAlphaBitmap(TextureGeneratorsGear.muzzleFlashVariant(0), repeat = false)
        muzzleFlashHeavyTexId = uploadAlphaBitmap(TextureGeneratorsGear.muzzleFlashVariant(1), repeat = false)
        muzzleFlashWideTexId = uploadAlphaBitmap(TextureGeneratorsGear.muzzleFlashVariant(2), repeat = false)
        mythicFlashTexId = uploadAlphaBitmap(TextureGeneratorsGear.muzzleFlashVariant(3), repeat = false)
        muzzlePlumeTexId = uploadAlphaBitmap(TextureGeneratorsGear.muzzleFlamePlume(), repeat = false)
        smokeTexId = uploadAlphaBitmap(TextureGeneratorsGear.smokePuff(), repeat = false)
        bulletHoleTexId = uploadAlphaBitmap(TextureGeneratorsGear.bulletHoleDecal(), repeat = false)

        darkSteel = uploadSurface(TextureGeneratorsGear.brushedMetal(36, 40, 46), 1.4f, 0.72f)
        brushedSteel = uploadSurface(TextureGeneratorsGear.brushedMetal(142, 150, 162), 1.3f, 0.56f)
        chromeSteel = uploadSurface(TextureGeneratorsGear.chromeSteel(), 0.7f, 0.28f)
        damascusSteel = uploadSurface(TextureGeneratorsGear.damascusSteel(), 1.8f, 0.45f)
        paracordWrap = uploadSurface(TextureGeneratorsGear.paracordWrap(), 2.2f, 1.05f)
        opticCoated = uploadSurface(TextureGeneratorsGear.opticLens(), 0.5f, 0.2f)
        carbonFiber = uploadSurface(TextureGeneratorsGear.carbonWeave(), 1.9f, 0.65f)
        polymer = uploadSurface(TextureGeneratorsGear.polymerGrip(), 1.6f, 0.95f)
        walnut = uploadSurface(TextureGeneratorsMap.wood(116, 72, 42, 377), 1.8f, 0.85f)
        brass = uploadSurface(TextureGeneratorsGear.brushedMetal(196, 156, 70), 1.2f, 0.48f)
        titanium = uploadSurface(TextureGeneratorsGear.brushedMetal(78, 86, 98), 1.4f, 0.54f)
        obsidian = uploadSurface(TextureGeneratorsGear.brushedMetal(24, 26, 36), 1.5f, 0.36f)
        tacticalGlove = uploadSurface(TextureGeneratorsGear.tacticalGlove(), 1.6f, 0.95f)
        multicamBlue = uploadSurface(TextureGeneratorsGear.multicamFabric(54, 72, 92), 1.5f, 1.05f)
        multicamRed = uploadSurface(TextureGeneratorsGear.multicamFabric(94, 52, 50), 1.5f, 1.05f)
        urbanCamo = uploadSurface(TextureGeneratorsGear.multicamFabric(70, 74, 82), 1.5f, 1.05f)
        molleVestBlue = uploadSurface(TextureGeneratorsGear.molleVest(48, 60, 76), 1.8f, 1.0f)
        molleVestRed = uploadSurface(TextureGeneratorsGear.molleVest(78, 46, 46), 1.8f, 1.0f)
        ghostMask = uploadSurface(TextureGeneratorsGear.ghostSkullMask(), 1.1f, 0.9f)
        halfMask = uploadSurface(TextureGeneratorsGear.tacticalHalfMask(), 1.1f, 0.9f)
        visor = uploadSurface(TextureGeneratorsGear.ballisticVisor(), 0.5f, 0.2f)
        boot = uploadSurface(TextureGeneratorsGear.combatBoot(), 1.4f, 0.95f)
        forearmSkin = uploadSurface(TextureGeneratorsGear.forearmSkin(), 0.7f, 0.92f)
        watchDial = uploadSurface(TextureGeneratorsGear.watchDial(), 0.8f, 0.4f)

        skinSurfaces[SkinId.MATTE_BLACK] = darkSteel
        skinSurfaces[SkinId.GOLD] = uploadSurface(TextureGeneratorsGear.goldCamo(), 1.4f, 0.42f)
        skinSurfaces[SkinId.RED_TIGER] = uploadSurface(TextureGeneratorsGear.redTigerCamo(), 1.4f, 0.68f)
        skinSurfaces[SkinId.CYBER_NEON] = uploadSurface(TextureGeneratorsGear.cyberNeon(), 1.4f, 0.52f)

        supplyCrateBody = uploadSurface(TextureGeneratorsMap.woodCrate(), 1.8f, 0.95f)
        supplyCanopy = uploadSurface(TextureGeneratorsMap.awning(206, 98, 28), 1.2f, 1.0f)
        crateLid = uploadSurface(TextureGeneratorsMap.militaryArmor(), 1.5f, 0.8f)

        initMapSurfaces(context)
    }

    private fun initMapSurfaces(context: Context) {
        fun photoOrProcedural(
            key: String,
            resId: Int,
            bumpStrength: Float,
            roughScale: Float,
            heightSource: HeightSource = HeightSource.LUMINANCE,
            targetR: Float = -1f,
            targetG: Float = -1f,
            targetB: Float = -1f,
            contrast: Float = 1.0f,
            puddleThreshold: Float = 0f,
            fallback: () -> SurfaceTextures
        ): SurfaceTextures {
            PbrTextureLoader.tryLoadExternalPbr(
                context = context,
                key = key,
                ownedTexIds = allOwnedTexIds,
                bumpStrength = bumpStrength,
                roughScale = roughScale,
                puddleThreshold = puddleThreshold
            )?.let { return it }

            PbrTextureLoader.loadDrawablePhotoSurface(
                context = context,
                resId = resId,
                ownedTexIds = allOwnedTexIds,
                bumpStrength = bumpStrength,
                roughScale = roughScale,
                heightSource = heightSource,
                targetR = targetR,
                targetG = targetG,
                targetB = targetB,
                contrast = contrast,
                puddleThreshold = puddleThreshold
            )?.let { return it }

            return fallback()
        }

        // Nuketown & urban streets
        mapSurfaces[MatTag.ASPHALT] = photoOrProcedural(
            key = "asphalt",
            resId = R.drawable.img_tex_asphalt_1796712042655,
            bumpStrength = 2.9f,
            roughScale = 0.96f,
            contrast = 1.08f,
            puddleThreshold = 0.56f
        ) { uploadSurface(TextureGeneratorsMap.asphalt(), 2.2f, 1.1f, puddleThreshold = 0.25f) }

        mapSurfaces[MatTag.GRASS] = photoOrProcedural(
            key = "grass",
            resId = R.drawable.img_tex_grass_1796712046691,
            bumpStrength = 2.6f,
            roughScale = 1.12f,
            contrast = 1.04f
        ) { uploadSurface(TextureGeneratorsMap.grass(), 2.2f, 1.15f) }

        mapSurfaces[MatTag.BRICK] = photoOrProcedural(
            key = "brick",
            resId = R.drawable.img_tex_brick_1796712044898,
            bumpStrength = 3.6f,
            roughScale = 1.04f,
            heightSource = HeightSource.WARM_BRICK_OVER_MORTAR,
            contrast = 1.06f
        ) { uploadSurface(TextureGeneratorsMap.brick(), 2.4f, 1.05f) }

        // Architectural concrete & color-graded stucco/plaster walls (Nuketown, Cargo, Killhouse, Bazaar)
        mapSurfaces[MatTag.CURB] = photoOrProcedural(
            key = "curb",
            resId = R.drawable.img_tex_concrete_1796712045402,
            bumpStrength = 2.2f,
            roughScale = 1.02f,
            targetR = 0.69f, targetG = 0.70f, targetB = 0.71f,
            contrast = 1.35f
        ) { uploadSurface(TextureGeneratorsMap.concrete(176, 180, 184, 31, false), 1.8f, 1.05f) }

        mapSurfaces[MatTag.BLUE_STUCCO] = photoOrProcedural(
            key = "blue_stucco",
            resId = R.drawable.img_tex_concrete_1796712045402,
            bumpStrength = 2.3f,
            roughScale = 1.04f,
            targetR = 0.43f, targetG = 0.59f, targetB = 0.72f,
            contrast = 1.45f
        ) { uploadSurface(TextureGeneratorsMap.stucco(114, 152, 184, 41), 1.8f, 1.05f) }

        mapSurfaces[MatTag.YELLOW_STUCCO] = photoOrProcedural(
            key = "yellow_stucco",
            resId = R.drawable.img_tex_concrete_1796712045402,
            bumpStrength = 2.3f,
            roughScale = 1.04f,
            targetR = 0.85f, targetG = 0.76f, targetB = 0.46f,
            contrast = 1.45f
        ) { uploadSurface(TextureGeneratorsMap.stucco(222, 198, 122, 42), 1.8f, 1.05f) }

        mapSurfaces[MatTag.PLASTER] = photoOrProcedural(
            key = "plaster",
            resId = R.drawable.img_tex_concrete_1796712045402,
            bumpStrength = 1.8f,
            roughScale = 0.98f,
            targetR = 0.86f, targetG = 0.83f, targetB = 0.78f,
            contrast = 1.25f
        ) { uploadSurface(TextureGeneratorsMap.stucco(224, 218, 206, 43), 1.4f, 1.0f) }

        mapSurfaces[MatTag.DOCK_CONCRETE] = photoOrProcedural(
            key = "dock_concrete",
            resId = R.drawable.img_tex_concrete_1796712045402,
            bumpStrength = 2.7f,
            roughScale = 0.96f,
            targetR = 0.48f, targetG = 0.51f, targetB = 0.54f,
            contrast = 1.65f,
            puddleThreshold = 0.62f
        ) { uploadSurface(TextureGeneratorsMap.concrete(134, 140, 146, 35, true), 2.0f, 1.05f) }

        mapSurfaces[MatTag.CONCRETE_WALL] = photoOrProcedural(
            key = "concrete_wall",
            resId = R.drawable.img_tex_concrete_1796712045402,
            bumpStrength = 2.6f,
            roughScale = 1.02f,
            targetR = 0.58f, targetG = 0.60f, targetB = 0.62f,
            contrast = 1.55f
        ) { uploadSurface(TextureGeneratorsMap.concrete(156, 160, 166, 39, true), 1.9f, 1.05f) }

        mapSurfaces[MatTag.TRIM_WHITE] = photoOrProcedural(
            key = "trim_white",
            resId = R.drawable.img_tex_concrete_1796712045402,
            bumpStrength = 1.2f,
            roughScale = 0.90f,
            targetR = 0.90f, targetG = 0.90f, targetB = 0.89f,
            contrast = 1.05f
        ) { uploadSurface(TextureGeneratorsMap.concrete(232, 234, 236, 51, false), 1.0f, 0.92f) }

        mapSurfaces[MatTag.TERRACOTTA] = photoOrProcedural(
            key = "terracotta",
            resId = R.drawable.img_tex_concrete_1796712045402,
            bumpStrength = 2.5f,
            roughScale = 1.05f,
            targetR = 0.72f, targetG = 0.44f, targetB = 0.30f,
            contrast = 1.50f
        ) { uploadSurface(TextureGeneratorsMap.stucco(186, 114, 78, 73), 2.0f, 1.05f) }

        // Bazaar masonry & stone ground paving
        mapSurfaces[MatTag.SANDSTONE] = photoOrProcedural(
            key = "sandstone",
            resId = R.drawable.img_tex_sandstone_1796712047653,
            bumpStrength = 3.5f,
            roughScale = 1.06f,
            heightSource = HeightSource.DARK_JOINT_MASONRY,
            contrast = 1.08f
        ) { uploadSurface(TextureGeneratorsMap.sandstone(), 2.2f, 1.1f) }

        mapSurfaces[MatTag.STONE_PAVING] = photoOrProcedural(
            key = "stone_paving",
            resId = R.drawable.img_tex_sandstone_1796712047653,
            bumpStrength = 3.1f,
            roughScale = 0.92f,
            heightSource = HeightSource.DARK_JOINT_MASONRY,
            targetR = 0.64f, targetG = 0.59f, targetB = 0.51f,
            contrast = 1.28f
        ) { uploadSurface(TextureGeneratorsMap.stonePaving(), 2.2f, 1.05f) }

        // Remaining materials (also check optional external assets/textures overrides for wood/tile/roof)
        mapSurfaces[MatTag.OAK_FLOOR] = PbrTextureLoader.tryLoadExternalPbr(
            context, "oak_floor", allOwnedTexIds, 2.2f, 0.85f
        ) ?: uploadSurface(TextureGeneratorsMap.wood(156, 114, 68, 108), 1.9f, 0.86f)
        mapSurfaces[MatTag.ROOF] = PbrTextureLoader.tryLoadExternalPbr(
            context, "roof", allOwnedTexIds, 2.6f, 0.78f
        ) ?: uploadSurface(TextureGeneratorsMap.corrugatedRoof(), 2.4f, 0.82f)
        mapSurfaces[MatTag.WINDOW] = uploadSurface(TextureGeneratorsMap.windowGlass(), 0.5f, 0.2f, repeat = false)
        mapSurfaces[MatTag.BARREL_RED] = uploadSurface(TextureGeneratorsMap.barrel(184, 48, 42), 1.6f, 0.65f)
        mapSurfaces[MatTag.BARREL_BLUE] = uploadSurface(TextureGeneratorsMap.barrel(48, 102, 174), 1.6f, 0.65f)
        mapSurfaces[MatTag.BARREL_HAZARD] = uploadSurface(TextureGeneratorsMap.barrel(206, 158, 34), 1.6f, 0.65f)
        mapSurfaces[MatTag.CONTAINER_RED] = uploadSurface(TextureGeneratorsMap.shippingContainer(178, 52, 44, 151), 2.4f, 0.85f)
        mapSurfaces[MatTag.CONTAINER_BLUE] = uploadSurface(TextureGeneratorsMap.shippingContainer(44, 96, 162, 152), 2.4f, 0.85f)
        mapSurfaces[MatTag.CONTAINER_YELLOW] = uploadSurface(TextureGeneratorsMap.shippingContainer(202, 154, 38, 153), 2.4f, 0.85f)
        mapSurfaces[MatTag.CONTAINER_GREEN] = uploadSurface(TextureGeneratorsMap.shippingContainer(56, 128, 76, 154), 2.4f, 0.85f)
        mapSurfaces[MatTag.STEEL] = uploadSurface(TextureGeneratorsGear.brushedMetal(102, 110, 120), 1.6f, 0.6f)
        mapSurfaces[MatTag.TREADPLATE] = uploadSurface(TextureGeneratorsMap.treadplate(), 2.4f, 0.72f)
        mapSurfaces[MatTag.WOOD] = PbrTextureLoader.tryLoadExternalPbr(
            context, "wood", allOwnedTexIds, 2.2f, 0.90f
        ) ?: uploadSurface(TextureGeneratorsMap.wood(146, 98, 56, 109), 2.1f, 0.90f)
        mapSurfaces[MatTag.TILE] = PbrTextureLoader.tryLoadExternalPbr(
            context, "tile", allOwnedTexIds, 2.0f, 0.55f
        ) ?: uploadSurface(TextureGeneratorsMap.tile(), 1.8f, 0.56f)
        mapSurfaces[MatTag.WATER] = uploadSurface(TextureGeneratorsMap.water(), 1.8f, 0.16f, waterRipple = true)
        mapSurfaces[MatTag.AWNING_BLUE] = uploadSurface(TextureGeneratorsMap.awning(42, 92, 164), 1.3f, 1.0f)
        mapSurfaces[MatTag.AWNING_RED] = uploadSurface(TextureGeneratorsMap.awning(168, 46, 42), 1.3f, 1.0f)
        mapSurfaces[MatTag.HAZARD] = uploadSurface(TextureGeneratorsMap.hazard(), 1.4f, 0.9f)
        mapSurfaces[MatTag.TARGET_RED] = uploadSurface(TextureGeneratorsMap.targetTexture(), 1.2f, 0.9f, repeat = false)
        mapSurfaces[MatTag.STRIPE_GOLD] = uploadSurface(TextureGeneratorsGear.brushedMetal(232, 182, 42), 0.9f, 0.65f)
        mapSurfaces[MatTag.NUKETOWN_SIGN] = uploadSurface(TextureGeneratorsMap.nuketownSign(), 1.0f, 0.78f, repeat = false)
        mapSurfaces[MatTag.BUS_YELLOW] = uploadSurface(TextureGeneratorsMap.busYellow(), 1.0f, 0.55f)
        mapSurfaces[MatTag.CAR_TEAL] = uploadSurface(TextureGeneratorsMap.carPaint(42, 134, 146), 0.7f, 0.36f)
        mapSurfaces[MatTag.CAR_RED] = uploadSurface(TextureGeneratorsMap.carPaint(174, 42, 38), 0.7f, 0.36f)
        mapSurfaces[MatTag.MILITARY_GREEN] = uploadSurface(TextureGeneratorsMap.militaryArmor(), 1.6f, 0.84f)
        mapSurfaces[MatTag.TIRE_BLACK] = uploadSurface(TextureGeneratorsMap.tireTread(), 2.4f, 1.1f)
        mapSurfaces[MatTag.GLASS_DARK] = uploadSurface(TextureGeneratorsMap.windshield(), 0.4f, 0.18f, repeat = false)
        mapSurfaces[MatTag.CHROME] = chromeSteel
        mapSurfaces[MatTag.CAR_GRILLE] = uploadSurface(TextureGeneratorsMap.carGrille(), 2.0f, 0.55f, repeat = false)
        mapSurfaces[MatTag.HEADLIGHT] = uploadSurface(TextureGeneratorsMap.headlight(), 0.8f, 0.25f, repeat = false)
        mapSurfaces[MatTag.TAILLIGHT] = uploadSurface(TextureGeneratorsMap.taillight(), 0.8f, 0.25f, repeat = false)
        mapSurfaces[MatTag.WHEEL_RIM] = uploadSurface(TextureGeneratorsMap.wheelRim(), 1.8f, 0.42f, repeat = false)
        mapSurfaces[MatTag.WOOD_CRATE] = supplyCrateBody
        mapSurfaces[MatTag.SANDBAG] = uploadSurface(TextureGeneratorsMap.sandbag(), 2.4f, 1.15f)
        mapSurfaces[MatTag.DOOR_WOOD] = uploadSurface(TextureGeneratorsMap.woodDoor(), 1.6f, 0.88f, repeat = false)
        mapSurfaces[MatTag.METAL_SHUTTER] = uploadSurface(TextureGeneratorsMap.metalShutter(), 2.2f, 0.72f, repeat = false)
        mapSurfaces[MatTag.AC_UNIT] = uploadSurface(TextureGeneratorsMap.acUnit(), 1.8f, 0.76f, repeat = false)
        mapSurfaces[MatTag.CANVAS_OLIVE] = uploadSurface(TextureGeneratorsMap.canvasOlive(), 1.8f, 1.08f)
    }

    fun getMapSurface(tag: MatTag): SurfaceTextures = mapSurfaces[tag] ?: darkSteel

    fun getSkinSurface(skin: SkinId): SurfaceTextures = skinSurfaces[skin] ?: darkSteel

    fun getOrUpdateBotBadge(
        botId: String,
        revision: Int,
        name: String,
        health: Float,
        maxHealth: Float,
        isFriendly: Boolean
    ): Int {
        val existing = botBadges[botId]
        if (existing != null && existing.revision == revision) {
            return existing.texId
        }
        val bmp = TextureGeneratorsGear.botBadgeTexture(name, health, maxHealth, isFriendly)
        return if (existing == null) {
            val texId = uploadAlphaBitmap(bmp, repeat = false)
            botBadges[botId] = BadgeEntry(revision, texId)
            texId
        } else {
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, existing.texId)
            GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
            bmp.recycle()
            existing.revision = revision
            existing.texId
        }
    }

    fun getOrCreateLabelTexture(text: String, borderColorArgb: Long): Int {
        val key = "$text|$borderColorArgb"
        labelTextures[key]?.let { return it }
        val bmp = TextureGeneratorsGear.crateLabelTexture(text, borderColorArgb)
        val texId = uploadAlphaBitmap(bmp, repeat = false)
        labelTextures[key] = texId
        return texId
    }

    private fun uploadSolidRgba(r: Int, g: Int, b: Int, a: Int): Int {
        val tex = IntArray(1)
        GLES30.glGenTextures(1, tex, 0)
        val buf = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder())
        buf.put(r.toByte()).put(g.toByte()).put(b.toByte()).put(a.toByte()).position(0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex[0])
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, 1, 1, 0,
            GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf
        )
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST)
        allOwnedTexIds.add(tex[0])
        return tex[0]
    }

    private fun uploadAlphaBitmap(bmp: Bitmap, repeat: Boolean): Int {
        val tex = IntArray(1)
        GLES30.glGenTextures(1, tex, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex[0])
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        val wrap = if (repeat) GLES30.GL_REPEAT else GLES30.GL_CLAMP_TO_EDGE
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        PbrTextureLoader.applyAnisotropy(repeat)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        bmp.recycle()
        allOwnedTexIds.add(tex[0])
        return tex[0]
    }

    private fun uploadSurface(
        bmp: Bitmap,
        bumpStrength: Float,
        roughScale: Float,
        repeat: Boolean = true,
        waterRipple: Boolean = false,
        puddleThreshold: Float = 0f
    ): SurfaceTextures {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        val lum = FloatArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            lum[i] = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        }

        val pbrBytes = ByteArray(w * h * 4)
        var outIdx = 0
        for (y in 0 until h) {
            val yu = (y - 1 + h) % h
            val yd = (y + 1) % h
            for (x in 0 until w) {
                val xl = (x - 1 + w) % w
                val xr = (x + 1) % w
                val tl = lum[yu * w + xl]; val tc = lum[yu * w + x]; val tr = lum[yu * w + xr]
                val ml = lum[y * w + xl]; val mc = lum[y * w + x]; val mr = lum[y * w + xr]
                val bl = lum[yd * w + xl]; val bc = lum[yd * w + x]; val br = lum[yd * w + xr]

                var dx = (tr + 2f * mr + br) - (tl + 2f * ml + bl)
                var dy = (bl + 2f * bc + br) - (tl + 2f * tc + tr)

                if (waterRipple) {
                    val u = x.toFloat() / w
                    val v = y.toFloat() / h
                    dx += cos(u * 25.13f + sin(v * 18.85f) * 0.7f) * 0.42f
                    dy += sin(v * 25.13f + cos(u * 18.85f) * 0.7f) * 0.42f
                }

                val sx = -dx * bumpStrength
                val sy = -dy * bumpStrength
                val nz = 1f
                val invLen = 1f / sqrt(sx * sx + sy * sy + nz * nz)
                val nx = ((sx * invLen * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val ny = ((sy * invLen * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)

                val avgNeighbor = (tl + tc + tr + ml + mr + bl + bc + br) * 0.125f
                val cavity = max(0f, min(1f, (mc - avgNeighbor) * 2.2f + 0.68f))
                val ao = ((0.5f + 0.5f * cavity) * 255f).toInt().coerceIn(0, 255)

                var rough = max(0.06f, min(0.98f, roughScale * (0.48f + (1f - mc) * 0.34f)))
                if (puddleThreshold > 0f) {
                    val puddleWave = sin(x * 0.045f + sin(y * 0.03f) * 1.4f) * cos(y * 0.042f)
                    if (puddleWave > puddleThreshold) {
                        rough = min(rough, 0.16f)
                    }
                }

                pbrBytes[outIdx++] = nx.toByte()
                pbrBytes[outIdx++] = ny.toByte()
                pbrBytes[outIdx++] = (rough * 255f).toInt().coerceIn(0, 255).toByte()
                pbrBytes[outIdx++] = ao.toByte()
            }
        }

        val albedoId = uploadAlphaBitmap(bmp, repeat)
        val pbrTex = IntArray(1)
        GLES30.glGenTextures(1, pbrTex, 0)
        val pbrBuf = ByteBuffer.allocateDirect(pbrBytes.size).order(ByteOrder.nativeOrder())
        pbrBuf.put(pbrBytes).position(0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, pbrTex[0])
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, w, h, 0,
            GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, pbrBuf
        )
        val wrap = if (repeat) GLES30.GL_REPEAT else GLES30.GL_CLAMP_TO_EDGE
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        allOwnedTexIds.add(pbrTex[0])
        return SurfaceTextures(albedoId, pbrTex[0])
    }

    fun dispose() {
        if (allOwnedTexIds.isNotEmpty()) {
            val arr = allOwnedTexIds.toIntArray()
            GLES30.glDeleteTextures(arr.size, arr, 0)
            allOwnedTexIds.clear()
        }
        mapSurfaces.clear()
        skinSurfaces.clear()
        botBadges.clear()
        labelTextures.clear()
    }
}
