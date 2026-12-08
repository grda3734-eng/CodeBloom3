package com.example.strikezone.render

import android.opengl.GLES30
import com.example.strikezone.engine.MapBuildResult
import com.example.strikezone.engine.MapShape
import com.example.strikezone.engine.MatTag
import com.example.strikezone.engine.ViewModelAnimState
import com.example.strikezone.model.SkinId
import kotlin.math.PI
import kotlin.math.abs

data class MapBatch(
    val matTag: MatTag,
    val geometry: GlGeometry,
    val transparent: Boolean
)

data class ResolvedRolePbr(
    val surface: SurfaceTextures,
    val tintR: Float = 1f,
    val tintG: Float = 1f,
    val tintB: Float = 1f,
    val emissiveR: Float = 0f,
    val emissiveG: Float = 0f,
    val emissiveB: Float = 0f,
    val opacity: Float = 1f,
    val metalness: Float = 0.25f,
    val roughness: Float = 0.6f,
    val bumpScale: Float = 0.2f
)

data class MatTagPbrProps(
    val metalness: Float = 0.1f,
    val roughness: Float = 0.78f,
    val bumpScale: Float = 0.28f,
    val opacity: Float = 1f,
    val emissiveR: Float = 0f,
    val emissiveG: Float = 0f,
    val emissiveB: Float = 0f,
    val isWater: Boolean = false
)

class DrawContext {
    val camWorld = FloatArray(16)
    val viewMat = FloatArray(16)
    val projMat = FloatArray(16)
    val invProjMat = FloatArray(16)
    val vpMat = FloatArray(16)
    val lightViewMat = FloatArray(16)
    val lightProjMat = FloatArray(16)
    val lightSpaceMat = FloatArray(16)

    val model = FloatArray(16)
    val groupRoot = FloatArray(16)
    val parentStack = FloatArray(16)
    val tmpMat = FloatArray(16)
    val scratch = FloatArray(16)
    val normalMat3 = FloatArray(9)

    val camRight = FloatArray(3)
    val camUp = FloatArray(3)
    val camFwd = FloatArray(3)
}

internal object RendererDrawHelpers {
    private val cubeRaw by lazy { GeometryBuilders.buildUnitCubeData() }
    private val wedgeRaw by lazy { GeometryBuilders.buildUnitWedgeData() }
    private val cylRaw by lazy { GeometryBuilders.buildUnitCylinderData(20) }

    fun mapUvFreq(tag: MatTag): Float = when (tag) {
        MatTag.ASPHALT -> 0.25f
        MatTag.GRASS, MatTag.DOCK_CONCRETE -> 0.28f
        MatTag.WATER -> 0.24f
        MatTag.CONCRETE_WALL, MatTag.BLUE_STUCCO, MatTag.YELLOW_STUCCO,
        MatTag.PLASTER, MatTag.TERRACOTTA, MatTag.CURB, MatTag.TRIM_WHITE -> 0.34f
        MatTag.STONE_PAVING -> 0.36f
        MatTag.SANDSTONE -> 0.38f
        MatTag.BRICK -> 0.42f
        MatTag.OAK_FLOOR, MatTag.WOOD, MatTag.TILE -> 0.50f
        MatTag.CONTAINER_RED, MatTag.CONTAINER_BLUE, MatTag.CONTAINER_YELLOW, MatTag.CONTAINER_GREEN, MatTag.ROOF -> 0.4f
        else -> 0.65f
    }

    fun isNormalizedUvTag(tag: MatTag): Boolean = when (tag) {
        MatTag.NUKETOWN_SIGN, MatTag.TARGET_RED, MatTag.HEADLIGHT, MatTag.TAILLIGHT,
        MatTag.WHEEL_RIM, MatTag.CAR_GRILLE, MatTag.GLASS_DARK, MatTag.AC_UNIT,
        MatTag.DOOR_WOOD, MatTag.METAL_SHUTTER, MatTag.WINDOW, MatTag.WOOD_CRATE -> true
        else -> false
    }

    fun mapProps(tag: MatTag): MatTagPbrProps = when (tag) {
        MatTag.WATER -> MatTagPbrProps(0.05f, 0.14f, 0.42f, 0.78f, isWater = true)
        MatTag.WINDOW -> MatTagPbrProps(0.15f, 0.12f, 0.05f, 0.48f)
        MatTag.GLASS_DARK -> MatTagPbrProps(0.25f, 0.15f, 0.05f, 0.92f)
        MatTag.CHROME, MatTag.WHEEL_RIM -> MatTagPbrProps(0.92f, 0.18f, 0.15f)
        MatTag.STEEL, MatTag.TREADPLATE, MatTag.AC_UNIT, MatTag.METAL_SHUTTER, MatTag.ROOF -> MatTagPbrProps(0.75f, 0.42f, 0.42f)
        MatTag.CONTAINER_RED, MatTag.CONTAINER_BLUE, MatTag.CONTAINER_YELLOW, MatTag.CONTAINER_GREEN,
        MatTag.BARREL_RED, MatTag.BARREL_BLUE, MatTag.BARREL_HAZARD -> MatTagPbrProps(0.45f, 0.52f, 0.36f)
        MatTag.CAR_TEAL, MatTag.CAR_RED, MatTag.BUS_YELLOW -> MatTagPbrProps(0.42f, 0.28f, 0.12f)
        MatTag.HEADLIGHT -> MatTagPbrProps(0.1f, 0.2f, 0.05f, emissiveR = 0.85f, emissiveG = 0.82f, emissiveB = 0.68f)
        MatTag.TAILLIGHT -> MatTagPbrProps(0.1f, 0.25f, 0.05f, emissiveR = 0.72f, emissiveG = 0.1f, emissiveB = 0.1f)
        MatTag.STRIPE_GOLD -> MatTagPbrProps(0.65f, 0.38f, 0.16f)
        MatTag.BRICK -> MatTagPbrProps(0.04f, 0.84f, 0.92f)
        MatTag.SANDSTONE -> MatTagPbrProps(0.03f, 0.86f, 0.88f)
        MatTag.STONE_PAVING -> MatTagPbrProps(0.06f, 0.72f, 0.78f)
        MatTag.ASPHALT -> MatTagPbrProps(0.08f, 0.74f, 0.72f)
        MatTag.DOCK_CONCRETE -> MatTagPbrProps(0.06f, 0.72f, 0.60f)
        MatTag.CONCRETE_WALL, MatTag.CURB -> MatTagPbrProps(0.04f, 0.82f, 0.54f)
        MatTag.BLUE_STUCCO, MatTag.YELLOW_STUCCO, MatTag.PLASTER, MatTag.TERRACOTTA -> MatTagPbrProps(0.02f, 0.84f, 0.46f)
        MatTag.TRIM_WHITE -> MatTagPbrProps(0.03f, 0.78f, 0.28f)
        MatTag.GRASS -> MatTagPbrProps(0.0f, 0.92f, 0.60f)
        MatTag.OAK_FLOOR, MatTag.WOOD -> MatTagPbrProps(0.04f, 0.60f, 0.48f)
        MatTag.TILE -> MatTagPbrProps(0.08f, 0.38f, 0.44f)
        else -> MatTagPbrProps(0.08f, 0.82f, 0.36f)
    }

    fun buildMapBatches(map: MapBuildResult): List<MapBatch> {
        val accum = LinkedHashMap<MatTag, MutableList<Float>>()
        val m = FloatArray(16)
        val nMat = FloatArray(9)
        val tmp = FloatArray(16)
        val scratch = FloatArray(16)

        fun appendGeometry(
            raw: FloatArray,
            tag: MatTag,
            sx: Float, sy: Float, sz: Float,
            cx: Float, cy: Float, cz: Float,
            rx: Float, ry: Float, rz: Float,
            isCyl: Boolean
        ) {
            Mat4.makeTranslation(m, cx, cy, cz)
            Mat4.applyEulerXYZ(m, rx, ry, rz, tmp, scratch)
            Mat4.scale(m, sx, sy, sz)
            Mat4.computeNormalMatrix3x3(nMat, m)

            val list = accum.getOrPut(tag) { ArrayList(2048) }
            val keepNorm = isNormalizedUvTag(tag)
            val freq = mapUvFreq(tag)

            var i = 0
            while (i < raw.size) {
                val px = raw[i]; val py = raw[i + 1]; val pz = raw[i + 2]
                val nx = raw[i + 3]; val ny = raw[i + 4]; val nz = raw[i + 5]
                var u = raw[i + 6]; var v = raw[i + 7]

                if (!keepNorm) {
                    if (isCyl) {
                        if (abs(ny) < 0.5f) {
                            u *= (PI.toFloat() * sx) * freq
                            v *= sy * freq
                        } else {
                            u *= sx * freq
                            v *= sz * freq
                        }
                    } else {
                        when {
                            abs(ny) > 0.5f -> { u *= sx * freq; v *= sz * freq }
                            abs(nz) > 0.5f -> { u *= sx * freq; v *= sy * freq }
                            else -> { u *= sz * freq; v *= sy * freq }
                        }
                    }
                }

                val wx = m[0] * px + m[4] * py + m[8] * pz + m[12]
                val wy = m[1] * px + m[5] * py + m[9] * pz + m[13]
                val wz = m[2] * px + m[6] * py + m[10] * pz + m[14]

                var wnx = nMat[0] * nx + nMat[3] * ny + nMat[6] * nz
                var wny = nMat[1] * nx + nMat[4] * ny + nMat[7] * nz
                var wnz = nMat[2] * nx + nMat[5] * ny + nMat[8] * nz
                val nLen = kotlin.math.max(1e-5f, kotlin.math.sqrt(wnx * wnx + wny * wny + wnz * wnz))
                wnx /= nLen; wny /= nLen; wnz /= nLen

                list.add(wx); list.add(wy); list.add(wz)
                list.add(wnx); list.add(wny); list.add(wnz)
                list.add(u); list.add(v)
                i += 8
            }
        }

        for (b in map.boxes) {
            val raw = if (b.shape == MapShape.WEDGE) wedgeRaw else cubeRaw
            appendGeometry(raw, b.mat, b.w, b.h, b.d, b.cx, b.cy, b.cz, b.rotX, b.rotY, b.rotZ, false)
        }
        for (c in map.cylinders) {
            val dia = c.radius * 2f
            appendGeometry(cylRaw, c.mat, dia, c.height, dia, c.cx, c.cy, c.cz, c.rotX, c.rotY, c.rotZ, true)
        }

        val out = ArrayList<MapBatch>(accum.size)
        for ((tag, floats) in accum) {
            val geom = GeometryBuilders.uploadInterleaved(floats.toFloatArray())
            val transparent = tag == MatTag.WATER || tag == MatTag.WINDOW
            out.add(MapBatch(tag, geom, transparent))
        }
        return out
    }

    fun resolveRolePbr(
        role: PartMaterialRole,
        skin: SkinId,
        tex: TextureStore,
        crystalFreezeAmt: Float = 0f
    ): ResolvedRolePbr {
        val base = when (role) {
            PartMaterialRole.SKIN -> when (skin) {
                SkinId.GOLD -> ResolvedRolePbr(tex.getSkinSurface(skin), 1f, 0.94f, 0.72f, metalness = 0.88f, roughness = 0.24f, bumpScale = 0.22f)
                SkinId.RED_TIGER -> ResolvedRolePbr(tex.getSkinSurface(skin), 1f, 1f, 1f, metalness = 0.36f, roughness = 0.44f, bumpScale = 0.26f)
                SkinId.CYBER_NEON -> ResolvedRolePbr(tex.getSkinSurface(skin), 1f, 1f, 1f, emissiveR = 0.08f, emissiveG = 0.22f, emissiveB = 0.34f, metalness = 0.62f, roughness = 0.32f, bumpScale = 0.28f)
                SkinId.MATTE_BLACK -> ResolvedRolePbr(tex.getSkinSurface(skin), 0.96f, 0.97f, 1.0f, metalness = 0.46f, roughness = 0.48f, bumpScale = 0.2f)
            }
            PartMaterialRole.DARK_STEEL -> ResolvedRolePbr(tex.darkSteel, metalness = 0.78f, roughness = 0.36f, bumpScale = 0.2f)
            PartMaterialRole.BRUSHED_STEEL -> ResolvedRolePbr(tex.brushedSteel, metalness = 0.85f, roughness = 0.32f, bumpScale = 0.24f)
            PartMaterialRole.CHROME_STEEL -> ResolvedRolePbr(tex.chromeSteel, metalness = 0.96f, roughness = 0.14f, bumpScale = 0.1f)
            PartMaterialRole.DAMASCUS_STEEL -> ResolvedRolePbr(tex.damascusSteel, metalness = 0.88f, roughness = 0.26f, bumpScale = 0.3f)
            PartMaterialRole.PARACORD_WRAP -> ResolvedRolePbr(tex.paracordWrap, metalness = 0.04f, roughness = 0.88f, bumpScale = 0.42f)
            PartMaterialRole.CARBON_FIBER -> ResolvedRolePbr(tex.carbonFiber, metalness = 0.35f, roughness = 0.42f, bumpScale = 0.32f)
            PartMaterialRole.OPTIC_COATED -> ResolvedRolePbr(tex.opticCoated, metalness = 0.15f, roughness = 0.08f, bumpScale = 0.04f, opacity = 0.88f)
            PartMaterialRole.BRASS_ROUND -> ResolvedRolePbr(tex.brass, 1.0f, 0.85f, 0.36f, metalness = 0.9f, roughness = 0.25f)
            PartMaterialRole.POLYMER -> ResolvedRolePbr(tex.polymer, metalness = 0.08f, roughness = 0.72f, bumpScale = 0.34f)
            PartMaterialRole.WALNUT -> ResolvedRolePbr(tex.walnut, metalness = 0.04f, roughness = 0.68f, bumpScale = 0.36f)
            PartMaterialRole.BRASS -> ResolvedRolePbr(tex.brass, metalness = 0.88f, roughness = 0.28f, bumpScale = 0.2f)
            PartMaterialRole.TITANIUM -> ResolvedRolePbr(tex.titanium, metalness = 0.86f, roughness = 0.32f, bumpScale = 0.22f)
            PartMaterialRole.OBSIDIAN -> ResolvedRolePbr(tex.obsidian, 0.22f, 0.22f, 0.34f, metalness = 0.72f, roughness = 0.2f)
            PartMaterialRole.VIOLET_PLASMA -> ResolvedRolePbr(tex.chromeSteel, 0.88f, 0.38f, 1.0f, emissiveR = 0.46f, emissiveG = 0.12f, emissiveB = 0.72f, metalness = 0.3f, roughness = 0.18f)
            PartMaterialRole.CYAN_ENERGY -> ResolvedRolePbr(tex.chromeSteel, 0.34f, 0.92f, 1.0f, emissiveR = 0.16f, emissiveG = 0.62f, emissiveB = 0.84f, metalness = 0.25f, roughness = 0.16f)
            PartMaterialRole.MAGMA_TIP -> ResolvedRolePbr(tex.chromeSteel, 1.0f, 0.42f, 0.22f, emissiveR = 0.85f, emissiveG = 0.28f, emissiveB = 0.06f, metalness = 0.2f, roughness = 0.22f)
            PartMaterialRole.CRYSTAL_MAG -> ResolvedRolePbr(tex.opticCoated, 0.56f, 0.32f, 0.95f, emissiveR = 0.28f, emissiveG = 0.12f, emissiveB = 0.58f, opacity = 0.82f, metalness = 0.2f, roughness = 0.16f)
            PartMaterialRole.CRYSTAL_CORE -> ResolvedRolePbr(tex.chromeSteel, 0.74f, 0.42f, 1.0f, emissiveR = 0.42f, emissiveG = 0.16f, emissiveB = 0.75f, metalness = 0.35f, roughness = 0.15f)
            PartMaterialRole.RETICLE -> ResolvedRolePbr(tex.opticCoated, 0.2f, 0.96f, 0.55f, emissiveR = 0.12f, emissiveG = 0.78f, emissiveB = 0.36f, opacity = 0.72f, metalness = 0.05f, roughness = 0.1f)
            PartMaterialRole.OPTIC_GLASS -> ResolvedRolePbr(tex.opticCoated, 0.45f, 0.86f, 1.0f, opacity = 0.68f, metalness = 0.15f, roughness = 0.08f)
            PartMaterialRole.SHELL_RED -> ResolvedRolePbr(tex.polymer, 0.76f, 0.12f, 0.12f, metalness = 0.1f, roughness = 0.52f)
            PartMaterialRole.AMBER_MAG -> ResolvedRolePbr(tex.opticCoated, 0.92f, 0.52f, 0.12f, opacity = 0.75f, metalness = 0.15f, roughness = 0.22f)
            PartMaterialRole.MEDKIT_WHITE -> ResolvedRolePbr(tex.chromeSteel, 0.94f, 0.96f, 0.98f, metalness = 0.12f, roughness = 0.42f)
            PartMaterialRole.MEDKIT_RED -> ResolvedRolePbr(tex.polymer, 0.88f, 0.14f, 0.16f, emissiveR = 0.18f, emissiveG = 0.02f, emissiveB = 0.02f, metalness = 0.1f, roughness = 0.45f)
            PartMaterialRole.MEDKIT_BIO -> ResolvedRolePbr(tex.opticCoated, 0.25f, 0.92f, 0.45f, emissiveR = 0.16f, emissiveG = 0.75f, emissiveB = 0.32f, metalness = 0.15f, roughness = 0.25f)
        }
        if (crystalFreezeAmt <= 0.01f) return base
        return base.copy(
            tintR = base.tintR * (1f - crystalFreezeAmt * 0.4f) + 0.55f * crystalFreezeAmt,
            tintG = base.tintG * (1f - crystalFreezeAmt * 0.6f) + 0.22f * crystalFreezeAmt,
            tintB = minOne(base.tintB + 0.52f * crystalFreezeAmt),
            emissiveR = base.emissiveR + 0.28f * crystalFreezeAmt,
            emissiveG = base.emissiveG + 0.1f * crystalFreezeAmt,
            emissiveB = base.emissiveB + 0.54f * crystalFreezeAmt
        )
    }

    private fun minOne(v: Float): Float = if (v > 1f) 1f else v

    fun drawModelParts(
        parts: List<ModelPart>,
        rootMat: FloatArray,
        skin: SkinId,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        pbr: PbrProgram,
        dc: DrawContext,
        anim: ViewModelAnimState? = null,
        crystalFreezeAmt: Float = 0f,
        shadowPass: Boolean = false,
        shadowProg: ShadowProgram? = null
    ) {
        for (i in parts.indices) {
            val part = parts[i]
            if (part.group == PartAttachGroup.MAG && anim != null && !anim.magVisible) continue

            Mat4.copy(dc.model, rootMat)
            if (anim != null) {
                when (part.group) {
                    PartAttachGroup.MAG -> {
                        Mat4.translate(dc.model, anim.magX, anim.magY, anim.magZ)
                        Mat4.applyEulerXYZ(dc.model, anim.magRotX, anim.magRotY, anim.magRotZ, dc.tmpMat, dc.scratch)
                    }
                    PartAttachGroup.CHARGING -> {
                        Mat4.translate(dc.model, 0f, 0f, anim.chargingHandleZ - 0f)
                    }
                    PartAttachGroup.BASE -> Unit
                }
            }

            Mat4.translate(dc.model, part.px, part.py, part.pz)
            Mat4.applyEulerXYZ(dc.model, part.rx, part.ry, part.rz, dc.tmpMat, dc.scratch)
            Mat4.scale(dc.model, part.sx, part.sy, part.sz)

            val geom = prims.get(part.shape)
            if (shadowPass && shadowProg != null) {
                shadowProg.setModel(dc.model)
                geom.draw()
                continue
            }

            Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
            val resolved = resolveRolePbr(part.role, skin, tex, crystalFreezeAmt)
            if (part.additive) {
                GLES30.glEnable(GLES30.GL_BLEND)
                GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
            } else if (resolved.opacity < 0.99f) {
                GLES30.glEnable(GLES30.GL_BLEND)
                GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            }

            pbr.setObject(
                model = dc.model,
                normalMat3 = dc.normalMat3,
                albedoTexId = resolved.surface.albedoTexId,
                pbrTexId = resolved.surface.pbrTexId,
                tintR = resolved.tintR,
                tintG = resolved.tintG,
                tintB = resolved.tintB,
                emissiveR = resolved.emissiveR,
                emissiveG = resolved.emissiveG,
                emissiveB = resolved.emissiveB,
                opacity = resolved.opacity,
                metalness = resolved.metalness,
                roughness = resolved.roughness,
                bumpScale = resolved.bumpScale
            )
            geom.draw()

            if (part.additive || resolved.opacity < 0.99f) {
                GLES30.glDisable(GLES30.GL_BLEND)
            }
        }
    }

    fun drawPartSubtleCharging(
        parts: List<ModelPart>,
        rootMat: FloatArray,
        skin: SkinId,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        pbr: PbrProgram,
        dc: DrawContext,
        anim: ViewModelAnimState,
        chargingRestZ: Float,
        magRestX: Float,
        magRestY: Float,
        magRestZ: Float
    ) {
        val deltaZ = anim.chargingHandleZ - chargingRestZ
        val magDx = anim.magX - magRestX
        val magDy = anim.magY - magRestY
        val magDz = anim.magZ - magRestZ

        for (i in parts.indices) {
            val part = parts[i]
            if (part.group == PartAttachGroup.MAG && !anim.magVisible) continue

            Mat4.copy(dc.model, rootMat)
            when (part.group) {
                PartAttachGroup.MAG -> {
                    Mat4.translate(dc.model, magDx, magDy, magDz)
                    if (anim.magRotX != 0f || anim.magRotY != 0f || anim.magRotZ != 0f) {
                        Mat4.translate(dc.model, magRestX, magRestY, magRestZ)
                        Mat4.applyEulerXYZ(dc.model, anim.magRotX, anim.magRotY, anim.magRotZ, dc.tmpMat, dc.scratch)
                        Mat4.translate(dc.model, -magRestX, -magRestY, -magRestZ)
                    }
                }
                PartAttachGroup.CHARGING -> Mat4.translate(dc.model, 0f, 0f, deltaZ)
                PartAttachGroup.BASE -> Unit
            }

            Mat4.translate(dc.model, part.px, part.py, part.pz)
            Mat4.applyEulerXYZ(dc.model, part.rx, part.ry, part.rz, dc.tmpMat, dc.scratch)
            Mat4.scale(dc.model, part.sx, part.sy, part.sz)
            Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)

            val resolved = resolveRolePbr(part.role, skin, tex)
            if (part.additive) {
                GLES30.glEnable(GLES30.GL_BLEND)
                GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
            } else if (resolved.opacity < 0.99f) {
                GLES30.glEnable(GLES30.GL_BLEND)
                GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            }

            pbr.setObject(
                model = dc.model,
                normalMat3 = dc.normalMat3,
                albedoTexId = resolved.surface.albedoTexId,
                pbrTexId = resolved.surface.pbrTexId,
                tintR = resolved.tintR,
                tintG = resolved.tintG,
                tintB = resolved.tintB,
                emissiveR = resolved.emissiveR,
                emissiveG = resolved.emissiveG,
                emissiveB = resolved.emissiveB,
                opacity = resolved.opacity,
                metalness = resolved.metalness,
                roughness = resolved.roughness,
                bumpScale = resolved.bumpScale
            )
            prims.get(part.shape).draw()

            if (part.additive || resolved.opacity < 0.99f) {
                GLES30.glDisable(GLES30.GL_BLEND)
            }
        }
    }

    fun setBillboardMatrix(
        out: FloatArray,
        cx: Float, cy: Float, cz: Float,
        w: Float, h: Float,
        camRight: FloatArray,
        camUp: FloatArray,
        camFwd: FloatArray,
        rollRad: Float = 0f
    ) {
        val c = kotlin.math.cos(rollRad)
        val s = kotlin.math.sin(rollRad)
        val rx = camRight[0] * c + camUp[0] * s
        val ry = camRight[1] * c + camUp[1] * s
        val rz = camRight[2] * c + camUp[2] * s
        val ux = -camRight[0] * s + camUp[0] * c
        val uy = -camRight[1] * s + camUp[1] * c
        val uz = -camRight[2] * s + camUp[2] * c

        out[0] = rx * w; out[1] = ry * w; out[2] = rz * w; out[3] = 0f
        out[4] = ux * h; out[5] = uy * h; out[6] = uz * h; out[7] = 0f
        out[8] = -camFwd[0]; out[9] = -camFwd[1]; out[10] = -camFwd[2]; out[11] = 0f
        out[12] = cx; out[13] = cy; out[14] = cz; out[15] = 1f
    }
}
