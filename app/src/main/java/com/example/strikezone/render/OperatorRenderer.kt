package com.example.strikezone.render

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

internal data class OperatorVisualStyle(
    val suitTex: SurfaceTextures,
    val vestTex: SurfaceTextures,
    val headTex: SurfaceTextures,
    val helmetR: Float,
    val helmetG: Float,
    val helmetB: Float,
    val accentR: Float,
    val accentG: Float,
    val accentB: Float,
    val visorR: Float = 1f,
    val visorG: Float = 1f,
    val visorB: Float = 1f,
    val hasNvg: Boolean = true,
    val vestTintR: Float = 0.94f,
    val vestTintG: Float = 0.95f,
    val vestTintB: Float = 0.98f
)

internal data class OperatorPose(
    val leftLegPitch: Float = 0f,
    val rightLegPitch: Float = 0f,
    val leftKneeBend: Float = 0f,
    val rightKneeBend: Float = 0f,
    val legSpreadAngle: Float = 0f,
    val waistY: Float = 0.95f,
    val upperYaw: Float = 0f,
    val upperPitch: Float = 0f,
    val headYaw: Float = 0f,
    val headPitch: Float = 0f,
    // Fallback Euler angles (negative rx rotates downward arm forward toward +Z)
    val rightArmRx: Float = -0.92f,
    val rightArmRy: Float = -0.14f,
    val rightArmRz: Float = -0.10f,
    val rightElbowBend: Float = -0.68f,
    val rightForearmYaw: Float = -0.10f,
    val leftArmRx: Float = -0.92f,
    val leftArmRy: Float = 0.36f,
    val leftArmRz: Float = 0.14f,
    val leftElbowBend: Float = -0.68f,
    val leftForearmYaw: Float = 0.18f,
    // Optional exact 2-bone IK hand targets in upperRoot local space
    val useRightHandIk: Boolean = false,
    val rightHandX: Float = 0f,
    val rightHandY: Float = 0f,
    val rightHandZ: Float = 0f,
    val useLeftHandIk: Boolean = false,
    val leftHandX: Float = 0f,
    val leftHandY: Float = 0f,
    val leftHandZ: Float = 0f,
    val isLobbyHero: Boolean = false
)

/**
 * Unified high-detail tactical operator renderer shared between the Lobby Showcase
 * and all in-match Blue/Red combat bots.
 */
internal object OperatorRenderer {
    private const val HALF_PI = (PI * 0.5).toFloat()
    private const val SHOULDER_X = 0.238f
    private const val SHOULDER_Y = 0.425f
    private const val SHOULDER_Z = 0.018f
    private const val UPPER_ARM_LEN = 0.305f
    private const val FOREARM_LEN = 0.295f

    // Scratch matrices to minimize per-frame GC allocations inside the render loop
    private val pelvisMat = FloatArray(16)
    private val legRoot = FloatArray(16)
    private val shinRoot = FloatArray(16)
    private val upperRoot = FloatArray(16)
    private val headRoot = FloatArray(16)
    private val armRoot = FloatArray(16)
    private val forearmRoot = FloatArray(16)
    private val segLocal = FloatArray(16)

    /**
     * Transforms a local point (lx, ly, lz) by a column-major 4x4 matrix [m] and writes
     * the result to [out3].
     */
    fun transformPoint(m: FloatArray, lx: Float, ly: Float, lz: Float, out3: FloatArray) {
        out3[0] = m[0] * lx + m[4] * ly + m[8] * lz + m[12]
        out3[1] = m[1] * lx + m[5] * ly + m[9] * lz + m[13]
        out3[2] = m[2] * lx + m[6] * ly + m[10] * lz + m[14]
    }

    /**
     * Builds a right-handed column-major local transform [outMat] anchored at (px, py, pz)
     * whose local -Y axis points along (dx, dy, dz) and whose local -Z axis aligns as closely
     * as possible with the elbow bend direction (bx, by, bz).
     */
    private fun buildLimbBasis(
        outMat: FloatArray,
        px: Float, py: Float, pz: Float,
        dx: Float, dy: Float, dz: Float,
        bx: Float, by: Float, bz: Float
    ): Float {
        val len = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-4f)
        // Local +Y points backward from end toward start so (0, -len, 0) lands on the end joint
        val yx = -dx / len
        val yy = -dy / len
        val yz = -dz / len

        // Local +Z points opposite to elbow bend so elbow pad (at pz = -0.045) sits on the outside
        val dot = bx * yx + by * yy + bz * yz
        var zx = -(bx - yx * dot)
        var zy = -(by - yy * dot)
        var zz = -(bz - yz * dot)
        var zLen = kotlin.math.sqrt(zx * zx + zy * zy + zz * zz)
        if (zLen < 1e-4f) {
            // Fallback orthogonal axis
            val fx = if (abs(yy) < 0.9f) 0f else 1f
            val fy = if (abs(yy) < 0.9f) 1f else 0f
            zx = fy * yz
            zy = -fx * yz
            zz = fx * yy - fy * yx
            zLen = kotlin.math.sqrt(zx * zx + zy * zy + zz * zz).coerceAtLeast(1e-4f)
        }
        zx /= zLen; zy /= zLen; zz /= zLen

        // Right-handed X = Y x Z
        val xx = yy * zz - yz * zy
        val xy = yz * zx - yx * zz
        val xz = yx * zy - yy * zx

        outMat[0] = xx; outMat[1] = xy; outMat[2] = xz; outMat[3] = 0f
        outMat[4] = yx; outMat[5] = yy; outMat[6] = yz; outMat[7] = 0f
        outMat[8] = zx; outMat[9] = zy; outMat[10] = zz; outMat[11] = 0f
        outMat[12] = px; outMat[13] = py; outMat[14] = pz; outMat[15] = 1f
        return len
    }

    /**
     * Draws a full articulated tactical operator onto [bodyRoot] and returns [outUpperRoot]
     * populated with the upper torso transform so the caller can mount the held weapon.
     */
    fun drawOperator(
        bodyRoot: FloatArray,
        outUpperRoot: FloatArray,
        style: OperatorVisualStyle,
        pose: OperatorPose,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        pbr: PbrProgram,
        shadowProg: ShadowProgram?,
        dc: DrawContext,
        shadowPass: Boolean,
        freezeAmt: Float = 0f,
        drawHeadAndNeck: Boolean = true,
        drawArms: Boolean = true,
        drawBackpack: Boolean = true
    ) {
        fun drawPart(
            shape: PrimitiveShape,
            parent: FloatArray,
            sx: Float, sy: Float, sz: Float,
            px: Float, py: Float, pz: Float,
            rx: Float = 0f, ry: Float = 0f, rz: Float = 0f,
            surface: SurfaceTextures,
            tr: Float = 1f, tg: Float = 1f, tb: Float = 1f,
            met: Float = 0.06f, rough: Float = 0.84f,
            bump: Float = 0.34f,
            emissiveR: Float = 0f, emissiveG: Float = 0f, emissiveB: Float = 0f,
            castShadow: Boolean = true
        ) {
            if (shadowPass && !castShadow) return
            Mat4.copy(dc.model, parent)
            Mat4.translate(dc.model, px, py, pz)
            Mat4.applyEulerXYZ(dc.model, rx, ry, rz, dc.tmpMat, dc.scratch)
            Mat4.scale(dc.model, sx, sy, sz)
            val geom = prims.get(shape)
            if (shadowPass && shadowProg != null) {
                shadowProg.setModel(dc.model)
                geom.draw()
                return
            }
            Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
            val fr = if (freezeAmt > 0f) tr * (1f - freezeAmt * 0.42f) + 0.52f * freezeAmt else tr
            val fg = if (freezeAmt > 0f) tg * (1f - freezeAmt * 0.62f) + 0.22f * freezeAmt else tg
            val fb = if (freezeAmt > 0f) min(1f, tb + 0.55f * freezeAmt) else tb
            pbr.setObject(
                dc.model, dc.normalMat3, surface.albedoTexId, surface.pbrTexId,
                tintR = fr, tintG = fg, tintB = fb,
                emissiveR = emissiveR + 0.28f * freezeAmt,
                emissiveG = emissiveG + 0.10f * freezeAmt,
                emissiveB = emissiveB + 0.56f * freezeAmt,
                metalness = met, roughness = rough, bumpScale = bump
            )
            geom.draw()
        }

        // 1. Pelvis / Hips + Tactical Rigger Belt (eliminates gap between legs & torso)
        Mat4.copy(pelvisMat, bodyRoot)
        Mat4.translate(pelvisMat, 0f, pose.waistY - 0.05f, 0f)
        drawPart(
            PrimitiveShape.PELVIS, pelvisMat,
            0.39f, 0.23f, 0.26f,
            0f, 0f, 0f,
            surface = style.suitTex, rough = 0.88f, bump = 0.40f
        )
        // Heavy duty tactical rigger belt
        drawPart(
            PrimitiveShape.PELVIS, pelvisMat,
            0.415f, 0.075f, 0.285f,
            0f, 0.082f, 0f,
            surface = tex.polymer, tr = 0.30f, tg = 0.31f, tb = 0.34f,
            met = 0.16f, rough = 0.72f, castShadow = false
        )
        // Metallic Cobra belt buckle
        drawPart(
            PrimitiveShape.CHAMFER_CUBE, pelvisMat,
            0.075f, 0.048f, 0.030f,
            0f, 0.082f, 0.118f,
            surface = tex.brass, tr = 0.78f, tg = 0.72f, tb = 0.56f,
            met = 0.82f, rough = 0.28f, castShadow = false
        )
        // Side dump pouch & rear med-kit (IFAK) on belt
        drawPart(
            PrimitiveShape.CHAMFER_CUBE, pelvisMat,
            0.09f, 0.10f, 0.075f,
            0.19f, 0.03f, -0.02f,
            surface = style.vestTex, tr = style.vestTintR * 0.9f, tg = style.vestTintG * 0.9f, tb = style.vestTintB * 0.9f,
            rough = 0.82f, castShadow = false
        )
        drawPart(
            PrimitiveShape.CHAMFER_CUBE, pelvisMat,
            0.14f, 0.095f, 0.078f,
            0f, 0.055f, -0.125f,
            surface = style.vestTex, tr = style.vestTintR * 0.88f, tg = style.vestTintG * 0.88f, tb = style.vestTintB * 0.88f,
            rough = 0.80f, castShadow = false
        )

        // 2. Articulated Legs, Cargo Pockets, Knee Pads & Sculpted Combat Boots
        for (side in -1..1 step 2) {
            val isRight = side < 0
            val hipPitch = if (isRight) pose.rightLegPitch else pose.leftLegPitch
            val kneeBend = if (isRight) pose.rightKneeBend else pose.leftKneeBend

            Mat4.copy(legRoot, bodyRoot)
            Mat4.translate(legRoot, side * 0.115f, pose.waistY - 0.08f, 0f)
            Mat4.applyEulerXYZ(legRoot, hipPitch, 0f, side * pose.legSpreadAngle, dc.tmpMat, dc.scratch)

            // Smooth hip joint ball bridging into pelvis
            drawPart(
                PrimitiveShape.SPHERE, legRoot,
                0.155f, 0.145f, 0.165f,
                0f, -0.02f, 0f,
                surface = style.suitTex, rough = 0.88f, castShadow = false
            )
            // Sculpted muscular thigh (combat pants)
            drawPart(
                PrimitiveShape.ANATOMY_LIMB, legRoot,
                0.185f, 0.47f, 0.195f,
                0f, -0.22f, 0f,
                surface = style.suitTex, rough = 0.88f, bump = 0.44f
            )
            // Side cargo pocket / drop-leg tactical holster
            if (isRight) {
                // Drop-leg Kydex sidearm holster + two thigh retention straps
                drawPart(
                    PrimitiveShape.CHAMFER_CUBE, legRoot,
                    0.058f, 0.145f, 0.098f,
                    -0.088f, -0.18f, 0.008f,
                    surface = tex.polymer, tr = 0.28f, tg = 0.30f, tb = 0.34f,
                    met = 0.25f, rough = 0.56f, castShadow = false
                )
                drawPart(
                    PrimitiveShape.CYLINDER, legRoot,
                    0.172f, 0.022f, 0.182f,
                    0f, -0.15f, 0f,
                    surface = tex.polymer, tr = 0.24f, tg = 0.25f, tb = 0.28f,
                    rough = 0.78f, castShadow = false
                )
                drawPart(
                    PrimitiveShape.CYLINDER, legRoot,
                    0.162f, 0.022f, 0.172f,
                    0f, -0.24f, 0f,
                    surface = tex.polymer, tr = 0.24f, tg = 0.25f, tb = 0.28f,
                    rough = 0.78f, castShadow = false
                )
            } else {
                // Angled Crye-style cargo pocket on left thigh
                drawPart(
                    PrimitiveShape.CHAMFER_CUBE, legRoot,
                    0.042f, 0.14f, 0.115f,
                    0.078f, -0.20f, 0.0f,
                    rx = 0.06f,
                    surface = style.suitTex, tr = 0.92f, tg = 0.92f, tb = 0.92f,
                    rough = 0.88f, castShadow = false
                )
            }

            // Rounded hard-shell knee pad + strap
            drawPart(
                PrimitiveShape.SPHERE, legRoot,
                0.112f, 0.118f, 0.082f,
                0f, -0.415f, 0.055f,
                surface = tex.polymer, tr = 0.28f, tg = 0.30f, tb = 0.34f,
                met = 0.24f, rough = 0.52f, castShadow = false
            )
            drawPart(
                PrimitiveShape.CYLINDER, legRoot,
                0.142f, 0.026f, 0.148f,
                0f, -0.42f, 0f,
                surface = tex.polymer, tr = 0.22f, tg = 0.24f, tb = 0.26f,
                rough = 0.80f, castShadow = false
            )

            // Shin / Calf + Sculpted Combat Boot
            Mat4.copy(shinRoot, legRoot)
            Mat4.translate(shinRoot, 0f, -0.42f, 0f)
            Mat4.rotateX(shinRoot, kneeBend, dc.tmpMat, dc.scratch)

            drawPart(
                PrimitiveShape.ANATOMY_LIMB, shinRoot,
                0.152f, 0.39f, 0.162f,
                0f, -0.185f, 0f,
                surface = style.suitTex, rough = 0.88f, bump = 0.42f
            )
            // Boot ankle collar blouse
            drawPart(
                PrimitiveShape.CYLINDER, shinRoot,
                0.128f, 0.085f, 0.136f,
                0f, -0.34f, 0.005f,
                surface = tex.boot, tr = 0.95f, tg = 0.95f, tb = 0.95f,
                met = 0.12f, rough = 0.68f, castShadow = false
            )
            // Sculpted combat boot with rounded toe & ankle shaft
            drawPart(
                PrimitiveShape.COMBAT_BOOT, shinRoot,
                0.135f, 0.135f, 0.265f,
                0f, -0.405f, 0.042f,
                surface = tex.boot, met = 0.14f, rough = 0.62f, bump = 0.38f
            )
            // Thick lugged rubber outsole rim
            drawPart(
                PrimitiveShape.COMBAT_BOOT, shinRoot,
                0.142f, 0.036f, 0.274f,
                0f, -0.456f, 0.044f,
                surface = tex.polymer, tr = 0.18f, tg = 0.19f, tb = 0.21f,
                met = 0.08f, rough = 0.86f, castShadow = false
            )
        }

        // 3. Upper Body / Sculpted Torso / JPC Plate Carrier / Tactical Gear
        Mat4.copy(upperRoot, bodyRoot)
        Mat4.translate(upperRoot, 0f, pose.waistY, 0f)
        Mat4.applyEulerXYZ(upperRoot, pose.upperPitch, pose.upperYaw, 0f, dc.tmpMat, dc.scratch)
        Mat4.copy(outUpperRoot, upperRoot)

        // Athletic sculpted combat shirt torso
        drawPart(
            PrimitiveShape.SCULPTED_TORSO, upperRoot,
            0.47f, 0.56f, 0.30f,
            0f, 0.255f, 0f,
            surface = style.suitTex, rough = 0.86f, bump = 0.42f
        )

        // Contoured JPC / Crye ballistic plate carrier vest
        drawPart(
            PrimitiveShape.PLATE_CARRIER, upperRoot,
            0.495f, 0.45f, 0.345f,
            0f, 0.265f, 0.006f,
            surface = style.vestTex,
            tr = style.vestTintR, tg = style.vestTintG, tb = style.vestTintB,
            met = 0.12f, rough = 0.78f, bump = 0.52f
        )

        // Padded shoulder straps over trapezius
        for (side in -1..1 step 2) {
            drawPart(
                PrimitiveShape.CHAMFER_CUBE, upperRoot,
                0.088f, 0.055f, 0.19f,
                side * 0.135f, 0.475f, 0.0f,
                rz = -side * 0.18f,
                surface = style.vestTex,
                tr = style.vestTintR * 0.90f, tg = style.vestTintG * 0.90f, tb = style.vestTintB * 0.90f,
                rough = 0.80f, castShadow = false
            )
        }

        // Triple rifle magazine shingle across lower front chest
        for (m in -1..1) {
            drawPart(
                PrimitiveShape.CHAMFER_CUBE, upperRoot,
                0.080f, 0.135f, 0.055f,
                m * 0.092f, 0.165f, 0.165f,
                rx = -0.05f,
                surface = style.vestTex,
                tr = style.vestTintR * 0.84f, tg = style.vestTintG * 0.84f, tb = style.vestTintB * 0.84f,
                rough = 0.80f, bump = 0.45f, castShadow = false
            )
            // Top mag protrusion peeking from pouch
            drawPart(
                PrimitiveShape.CHAMFER_CUBE, upperRoot,
                0.062f, 0.036f, 0.034f,
                m * 0.092f, 0.242f, 0.160f,
                surface = tex.polymer, tr = 0.28f, tg = 0.29f, tb = 0.32f,
                met = 0.35f, rough = 0.48f, castShadow = false
            )
        }

        // Upper chest admin pouch + team-colored tactical callsign patch
        drawPart(
            PrimitiveShape.CHAMFER_CUBE, upperRoot,
            0.175f, 0.072f, 0.032f,
            0f, 0.355f, 0.162f,
            rx = -0.10f,
            surface = tex.polymer, tr = 0.24f, tg = 0.26f, tb = 0.30f,
            rough = 0.78f, castShadow = false
        )
        drawPart(
            PrimitiveShape.CHAMFER_CUBE, upperRoot,
            0.095f, 0.034f, 0.012f,
            0f, 0.362f, 0.178f,
            rx = -0.10f,
            surface = tex.brushedSteel,
            tr = style.accentR, tg = style.accentG, tb = style.accentB,
            met = 0.55f, rough = 0.35f,
            emissiveR = style.accentR * 0.10f, emissiveG = style.accentG * 0.10f, emissiveB = style.accentB * 0.10f,
            castShadow = false
        )

        // Tactical PRC-152 radio on left chest side + angled whip antenna
        drawPart(
            PrimitiveShape.CHAMFER_CUBE, upperRoot,
            0.052f, 0.115f, 0.044f,
            0.175f, 0.305f, 0.095f,
            ry = 0.48f,
            surface = tex.polymer, tr = 0.22f, tg = 0.24f, tb = 0.26f,
            met = 0.32f, rough = 0.50f, castShadow = false
        )
        drawPart(
            PrimitiveShape.CYLINDER, upperRoot,
            0.008f, 0.24f, 0.008f,
            0.185f, 0.475f, 0.075f,
            rx = -0.18f, rz = 0.12f,
            surface = tex.darkSteel, met = 0.78f, rough = 0.32f, castShadow = false
        )

        // Contoured Assault Backpack + hydration roll on back
        if (drawBackpack) {
            drawPart(
                PrimitiveShape.PLATE_CARRIER, upperRoot,
                0.34f, 0.37f, 0.18f,
                0f, 0.275f, -0.175f,
                surface = style.vestTex,
                tr = style.vestTintR * 0.86f, tg = style.vestTintG * 0.86f, tb = style.vestTintB * 0.86f,
                rough = 0.82f, bump = 0.46f
            )
            drawPart(
                PrimitiveShape.CHAMFER_CUBE, upperRoot,
                0.22f, 0.11f, 0.075f,
                0f, 0.175f, -0.255f,
                surface = tex.polymer, tr = 0.28f, tg = 0.30f, tb = 0.34f,
                rough = 0.78f, castShadow = false
            )
            drawPart(
                PrimitiveShape.CYLINDER, upperRoot,
                0.072f, 0.24f, 0.072f,
                0f, 0.445f, -0.215f,
                rz = HALF_PI,
                surface = tex.tacticalGlove, tr = 0.48f, tg = 0.50f, tb = 0.46f,
                rough = 0.90f, castShadow = false
            )
        }

        // 4. Anatomical Neck + Tactical Shemagh / Neck Gaiter Collar
        if (drawHeadAndNeck) {
            drawPart(
                PrimitiveShape.CYLINDER, upperRoot,
                0.178f, 0.088f, 0.172f,
                0f, 0.532f, 0.004f,
                surface = tex.tacticalGlove, tr = 0.34f, tg = 0.36f, tb = 0.40f,
                rough = 0.92f, bump = 0.48f
            )
            drawPart(
                PrimitiveShape.ANATOMY_LIMB, upperRoot,
                0.132f, 0.155f, 0.132f,
                0f, 0.575f, 0.005f,
                surface = tex.tacticalGlove, tr = 0.26f, tg = 0.28f, tb = 0.32f,
                rough = 0.90f
            )
        }

        // 5. High-Resolution Sculpted Head, Ops-Core FAST Helmet, Goggles, ComTac Headset & NVG
        if (drawHeadAndNeck) {
        Mat4.copy(headRoot, upperRoot)
        Mat4.translate(headRoot, 0f, 0.695f, 0.010f)
        Mat4.applyEulerXYZ(headRoot, pose.headPitch, pose.headYaw, 0f, dc.tmpMat, dc.scratch)

        // Sculpted human head (with upgraded realistic Ghost skull / tactical half-mask face texture)
        drawPart(
            PrimitiveShape.TAC_HEAD, headRoot,
            0.255f, 0.282f, 0.268f,
            0f, 0f, 0f,
            surface = style.headTex, met = 0.04f, rough = 0.76f, bump = 0.36f
        )

        // Smooth high-cut Ops-Core FAST ballistic helmet
        drawPart(
            PrimitiveShape.TAC_HELMET, headRoot,
            0.305f, 0.238f, 0.318f,
            0f, 0.058f, -0.004f,
            surface = tex.polymer,
            tr = style.helmetR, tg = style.helmetG, tb = style.helmetB,
            met = 0.22f, rough = 0.52f, bump = 0.28f
        )

        // Curved wrap-around reflective ballistic goggles/visor hugging face curvature
        drawPart(
            PrimitiveShape.CURVED_VISOR, headRoot,
            0.258f, 0.068f, 0.195f,
            0f, 0.020f, 0.072f,
            surface = tex.visor,
            tr = style.visorR, tg = style.visorG, tb = style.visorB,
            met = 0.82f, rough = 0.12f, bump = 0.04f,
            castShadow = false
        )
        // Thin dark goggle frame brow trim
        drawPart(
            PrimitiveShape.CURVED_VISOR, headRoot,
            0.264f, 0.018f, 0.200f,
            0f, 0.054f, 0.071f,
            surface = tex.polymer, tr = 0.18f, tg = 0.20f, tb = 0.23f,
            met = 0.25f, rough = 0.55f, castShadow = false
        )

        // Side ARC accessory rails + ComTac tactical headset ear cups + boom mic
        for (side in -1..1 step 2) {
            // Helmet ARC side rail
            drawPart(
                PrimitiveShape.CHAMFER_CUBE, headRoot,
                0.018f, 0.032f, 0.125f,
                side * 0.132f, 0.065f, 0.012f,
                ry = -side * 0.12f,
                surface = tex.darkSteel, tr = 0.52f, tg = 0.54f, tb = 0.58f,
                met = 0.65f, rough = 0.38f, castShadow = false
            )
            // ComTac active ear-protection cup tucked cleanly into FAST helmet ear cutout
            drawPart(
                PrimitiveShape.SPHERE, headRoot,
                0.056f, 0.092f, 0.078f,
                side * 0.122f, -0.008f, -0.012f,
                surface = tex.polymer, tr = 0.26f, tg = 0.28f, tb = 0.31f,
                met = 0.30f, rough = 0.48f, castShadow = false
            )
            // Subtle team ring accent on ear cup
            drawPart(
                PrimitiveShape.CYLINDER, headRoot,
                0.042f, 0.012f, 0.042f,
                side * 0.146f, -0.008f, -0.012f,
                rz = HALF_PI,
                surface = tex.brushedSteel,
                tr = style.accentR, tg = style.accentG, tb = style.accentB,
                met = 0.72f, rough = 0.30f, castShadow = false
            )
        }
        // Boom microphone curving from left ear cup toward mouth
        drawPart(
            PrimitiveShape.CYLINDER, headRoot,
            0.010f, 0.12f, 0.010f,
            0.095f, -0.055f, 0.058f,
            rx = 1.25f, ry = -0.68f,
            surface = tex.darkSteel, met = 0.65f, rough = 0.42f, castShadow = false
        )

        // Front NVG shroud mount + rear counterweight battery pack
        drawPart(
            PrimitiveShape.CHAMFER_CUBE, headRoot,
            0.056f, 0.058f, 0.028f,
            0f, 0.105f, 0.142f,
            rx = -0.28f,
            surface = tex.darkSteel, tr = 0.45f, tg = 0.48f, tb = 0.52f,
            met = 0.78f, rough = 0.34f, castShadow = false
        )
        drawPart(
            PrimitiveShape.CHAMFER_CUBE, headRoot,
            0.095f, 0.056f, 0.036f,
            0f, 0.042f, -0.156f,
            surface = tex.polymer, tr = 0.24f, tg = 0.26f, tb = 0.29f,
            rough = 0.68f, castShadow = false
        )
        if (style.hasNvg) {
            // Stowed dual-tube PVS-31 night vision mount (flipped up on helmet brow)
            drawPart(
                PrimitiveShape.CHAMFER_CUBE, headRoot,
                0.088f, 0.022f, 0.042f,
                0f, 0.142f, 0.152f,
                rx = -0.55f,
                surface = tex.darkSteel, met = 0.80f, rough = 0.30f, castShadow = false
            )
            for (side in -1..1 step 2) {
                drawPart(
                    PrimitiveShape.CYLINDER, headRoot,
                    0.032f, 0.082f, 0.032f,
                    side * 0.034f, 0.168f, 0.145f,
                    rx = 0.72f,
                    surface = tex.darkSteel, tr = 0.36f, tg = 0.38f, tb = 0.42f,
                    met = 0.72f, rough = 0.34f, castShadow = false
                )
                // Coated blue-green NVG objective lens
                drawPart(
                    PrimitiveShape.SPHERE, headRoot,
                    0.024f, 0.024f, 0.012f,
                    side * 0.034f, 0.196f, 0.174f,
                    rx = -0.82f,
                    surface = tex.opticCoated,
                    tr = 0.30f, tg = 0.92f, tb = 0.78f,
                    met = 0.90f, rough = 0.08f,
                    emissiveR = 0.04f, emissiveG = 0.24f, emissiveB = 0.18f,
                    castShadow = false
                )
            }
        }

        } // end if (drawHeadAndNeck)

        // 6. Articulated Arms (Exact 2-Bone IK to weapon grips when supplied, or fixed-sign Euler fallback)
        if (!drawArms) return
        for (side in -1..1 step 2) {
            val isRight = side < 0
            val sx = side * SHOULDER_X
            val sy = SHOULDER_Y
            val sz = SHOULDER_Z

            val useIk = if (isRight) pose.useRightHandIk else pose.useLeftHandIk
            val upperLen: Float
            val foreLen: Float

            if (useIk) {
                val tx = if (isRight) pose.rightHandX else pose.leftHandX
                val ty = if (isRight) pose.rightHandY else pose.leftHandY
                val tz = if (isRight) pose.rightHandZ else pose.leftHandZ

                val vx = tx - sx
                val vy = ty - sy
                val vz = tz - sz
                val rawDist = kotlin.math.sqrt(vx * vx + vy * vy + vz * vz).coerceAtLeast(1e-4f)
                val maxReach = UPPER_ARM_LEN + FOREARM_LEN - 0.004f
                val minReach = 0.09f
                val d = rawDist.coerceIn(minReach, maxReach)
                val dx = vx / rawDist
                val dy = vy / rawDist
                val dz = vz / rawDist

                // Clamped reachable hand position
                val hx = sx + dx * d
                val hy = sy + dy * d
                val hz = sz + dz * d

                // Law of cosines for exact elbow position
                val a = (UPPER_ARM_LEN * UPPER_ARM_LEN - FOREARM_LEN * FOREARM_LEN + d * d) / (2f * d)
                val h = kotlin.math.sqrt(max(0f, UPPER_ARM_LEN * UPPER_ARM_LEN - a * a))

                // Natural anatomical elbow pole: outward, downward, slightly backward
                val poleX = if (isRight) -0.78f else 0.56f
                val poleY = if (isRight) -0.56f else -0.78f
                val poleZ = -0.26f
                val pDot = poleX * dx + poleY * dy + poleZ * dz
                var bx = poleX - dx * pDot
                var by = poleY - dy * pDot
                var bz = poleZ - dz * pDot
                val bLen = kotlin.math.sqrt(bx * bx + by * by + bz * bz)
                if (bLen > 1e-4f) {
                    bx /= bLen; by /= bLen; bz /= bLen
                } else {
                    bx = side.toFloat(); by = -0.5f; bz = -0.3f
                }

                val ex = sx + dx * a + bx * h
                val ey = sy + dy * a + by * h
                val ez = sz + dz * a + bz * h

                upperLen = buildLimbBasis(segLocal, sx, sy, sz, ex - sx, ey - sy, ez - sz, bx, by, bz)
                Mat4.multiply(armRoot, upperRoot, segLocal, dc.scratch)

                foreLen = buildLimbBasis(segLocal, ex, ey, ez, hx - ex, hy - ey, hz - ez, bx, by, bz)
                Mat4.multiply(forearmRoot, upperRoot, segLocal, dc.scratch)
            } else {
                val armRx = if (isRight) pose.rightArmRx else pose.leftArmRx
                val armRy = if (isRight) pose.rightArmRy else pose.leftArmRy
                val armRz = if (isRight) pose.rightArmRz else pose.leftArmRz
                val elbowBend = if (isRight) pose.rightElbowBend else pose.leftElbowBend
                val forearmYaw = if (isRight) pose.rightForearmYaw else pose.leftForearmYaw

                upperLen = UPPER_ARM_LEN
                foreLen = FOREARM_LEN

                Mat4.copy(armRoot, upperRoot)
                Mat4.translate(armRoot, sx, sy, sz)
                Mat4.applyEulerXYZ(armRoot, armRx, armRy, armRz, dc.tmpMat, dc.scratch)

                Mat4.copy(forearmRoot, armRoot)
                Mat4.translate(forearmRoot, 0f, -upperLen, 0f)
                Mat4.applyEulerXYZ(forearmRoot, elbowBend, forearmYaw, 0f, dc.tmpMat, dc.scratch)
            }

            // Rounded anatomical deltoid shoulder joint (bridges seamlessly into torso/vest)
            drawPart(
                PrimitiveShape.SPHERE, armRoot,
                0.152f, 0.152f, 0.152f,
                0f, 0.004f, 0f,
                surface = style.suitTex, rough = 0.86f, bump = 0.38f
            )
            // Contoured shoulder armor brassard / velcro flag patch
            drawPart(
                PrimitiveShape.CHAMFER_CUBE, armRoot,
                0.028f, 0.072f, 0.068f,
                side * 0.066f, -0.058f, 0f,
                rz = -side * 0.10f,
                surface = tex.polymer, tr = 0.28f, tg = 0.30f, tb = 0.34f,
                rough = 0.76f, castShadow = false
            )
            // Sculpted bicep / combat shirt sleeve
            drawPart(
                PrimitiveShape.ANATOMY_LIMB, armRoot,
                0.132f, upperLen * 1.04f, 0.134f,
                0f, -upperLen * 0.50f, 0f,
                surface = style.suitTex, rough = 0.86f, bump = 0.40f
            )
            // Rounded elbow joint + hard-shell elbow pad on outer bend
            drawPart(
                PrimitiveShape.SPHERE, armRoot,
                0.112f, 0.112f, 0.112f,
                0f, -upperLen, 0f,
                surface = style.suitTex, rough = 0.86f, castShadow = false
            )
            drawPart(
                PrimitiveShape.SPHERE, armRoot,
                0.088f, 0.095f, 0.062f,
                0f, -upperLen, -0.044f,
                surface = tex.polymer, tr = 0.26f, tg = 0.28f, tb = 0.32f,
                met = 0.22f, rough = 0.55f, castShadow = false
            )

            // Forearm + Glove Cuff + Optional Watch + Sculpted Gloved Hand right on target grip
            val wristY = -(foreLen - 0.042f)
            drawPart(
                PrimitiveShape.ANATOMY_LIMB, forearmRoot,
                0.108f, foreLen * 0.92f, 0.108f,
                0f, -foreLen * 0.44f, 0f,
                surface = style.suitTex, rough = 0.86f, bump = 0.36f
            )
            // Glove cuff wrap at wrist
            drawPart(
                PrimitiveShape.CYLINDER, forearmRoot,
                0.088f, 0.048f, 0.088f,
                0f, wristY, 0f,
                surface = tex.tacticalGlove, tr = 0.34f, tg = 0.36f, tb = 0.40f,
                rough = 0.82f, castShadow = false
            )
            // Tactical GPS wristwatch on left wrist in Lobby Showcase
            if (!isRight && pose.isLobbyHero) {
                drawPart(
                    PrimitiveShape.CHAMFER_CUBE, forearmRoot,
                    0.044f, 0.040f, 0.022f,
                    0.036f, wristY + 0.028f, 0.026f,
                    ry = 0.6f,
                    surface = tex.watchDial, met = 0.60f, rough = 0.25f,
                    emissiveR = 0.06f, emissiveG = 0.22f, emissiveB = 0.14f,
                    castShadow = false
                )
            }
            // Sculpted gloved hand centered right at (0, -foreLen, 0) gripping the weapon
            drawPart(
                PrimitiveShape.GLOVED_HAND, forearmRoot,
                0.090f, 0.112f, 0.078f,
                0f, -foreLen, 0f,
                surface = tex.tacticalGlove, tr = 0.38f, tg = 0.40f, tb = 0.44f,
                met = 0.18f, rough = 0.68f, bump = 0.40f
            )
        }
    }

    fun buildLobbyHeroPose(
        timeSec: Float,
        holdingMelee: Boolean,
        rightHandTarget: FloatArray? = null,
        leftHandTarget: FloatArray? = null
    ): OperatorPose {
        val breathe = sin(timeSec * 1.85f) * 0.008f
        val subtleHeadYaw = sin(timeSec * 0.65f) * 0.08f
        val subtleHeadPitch = sin(timeSec * 0.9f + 1.1f) * 0.025f
        val useR = rightHandTarget != null
        val useL = leftHandTarget != null
        return if (holdingMelee) {
            OperatorPose(
                leftLegPitch = -0.05f,
                rightLegPitch = 0.06f,
                leftKneeBend = 0.07f,
                rightKneeBend = 0.04f,
                legSpreadAngle = 0.075f,
                waistY = 0.94f + breathe,
                upperYaw = -0.08f,
                upperPitch = 0.03f,
                headYaw = 0.07f + subtleHeadYaw,
                headPitch = subtleHeadPitch,
                rightArmRx = -0.68f,
                rightArmRy = 0.14f,
                rightArmRz = -0.18f,
                rightElbowBend = -0.78f,
                leftArmRx = -0.34f,
                leftArmRy = -0.12f,
                leftArmRz = 0.16f,
                leftElbowBend = -0.48f,
                useRightHandIk = useR,
                rightHandX = if (useR) rightHandTarget!![0] else 0f,
                rightHandY = if (useR) rightHandTarget!![1] else 0f,
                rightHandZ = if (useR) rightHandTarget!![2] else 0f,
                useLeftHandIk = useL,
                leftHandX = if (useL) leftHandTarget!![0] else 0f,
                leftHandY = if (useL) leftHandTarget!![1] else 0f,
                leftHandZ = if (useL) leftHandTarget!![2] else 0f,
                isLobbyHero = true
            )
        } else {
            OperatorPose(
                leftLegPitch = -0.05f,
                rightLegPitch = 0.05f,
                leftKneeBend = 0.06f,
                rightKneeBend = 0.05f,
                legSpreadAngle = 0.075f,
                waistY = 0.94f + breathe,
                upperYaw = -0.06f,
                upperPitch = 0.025f,
                headYaw = 0.06f + subtleHeadYaw,
                headPitch = subtleHeadPitch,
                rightArmRx = -0.62f,
                rightArmRy = -0.16f,
                rightArmRz = -0.14f,
                rightElbowBend = -0.84f,
                leftArmRx = -0.72f,
                leftArmRy = 0.30f,
                leftArmRz = 0.16f,
                leftElbowBend = -0.86f,
                useRightHandIk = useR,
                rightHandX = if (useR) rightHandTarget!![0] else 0f,
                rightHandY = if (useR) rightHandTarget!![1] else 0f,
                rightHandZ = if (useR) rightHandTarget!![2] else 0f,
                useLeftHandIk = useL,
                leftHandX = if (useL) leftHandTarget!![0] else 0f,
                leftHandY = if (useL) leftHandTarget!![1] else 0f,
                leftHandZ = if (useL) leftHandTarget!![2] else 0f,
                isLobbyHero = true
            )
        }
    }

    fun buildCombatBotPose(
        alive: Boolean,
        sliding: Boolean,
        walkPhase: Float,
        walkWeight: Float,
        crouchAmount: Float,
        holdingMelee: Boolean,
        meleeSwingTimer: Float,
        recoilAmt: Float = 0f,
        rightHandTarget: FloatArray? = null,
        leftHandTarget: FloatArray? = null
    ): OperatorPose {
        val walkS = if (alive && !sliding) sin(walkPhase) * 0.56f * walkWeight else 0f
        val crouchBend = if (alive && !sliding) crouchAmount * 0.42f else 0f
        val swingAmt = if (meleeSwingTimer > 0f) sin((meleeSwingTimer / 0.34f) * PI.toFloat()) * 1.15f else 0f
        val waistBob = if (alive && !sliding) abs(sin(walkPhase)) * 0.024f * walkWeight else 0f

        val leftLegPitch: Float
        val rightLegPitch: Float
        val leftKneeBend: Float
        val rightKneeBend: Float
        val legSpread: Float

        when {
            !alive -> {
                // Relaxed splayed legs when downed/fallen
                leftLegPitch = -0.14f
                rightLegPitch = 0.08f
                leftKneeBend = 0.28f
                rightKneeBend = 0.16f
                legSpread = 0.14f
            }
            sliding -> {
                // Tactical baseball slide: front (left) leg forward slightly bent, rear (right) leg tucked under
                leftLegPitch = -0.32f
                rightLegPitch = 0.22f
                leftKneeBend = 0.26f
                rightKneeBend = 1.25f
                legSpread = 0.09f
            }
            else -> {
                val leftSwing = walkS
                val rightSwing = -walkS
                leftLegPitch = leftSwing - crouchBend
                rightLegPitch = rightSwing - crouchBend
                leftKneeBend = crouchBend * 1.35f + max(0f, -leftSwing * 0.58f) + max(0f, leftSwing * 0.20f)
                rightKneeBend = crouchBend * 1.35f + max(0f, -rightSwing * 0.58f) + max(0f, rightSwing * 0.20f)
                legSpread = 0.048f
            }
        }

        val upperYaw = when {
            !alive -> 0.06f
            sliding -> -0.14f
            holdingMelee -> cos(walkPhase) * 0.06f * walkWeight - swingAmt * 0.22f
            else -> cos(walkPhase) * 0.055f * walkWeight
        }
        val upperPitch = when {
            !alive -> 0.04f
            sliding -> 0.34f // Compensates for body leaning back during slide so chest faces forward
            else -> 0.06f * walkWeight + crouchAmount * 0.22f - recoilAmt * 0.05f
        }
        val headYaw = when {
            !alive -> -0.18f
            sliding -> 0.14f
            else -> -upperYaw * 0.65f
        }
        val headPitch = when {
            !alive -> 0.12f
            sliding -> 0.28f
            else -> -0.04f * walkWeight - crouchAmount * 0.12f
        }

        val useR = rightHandTarget != null
        val useL = leftHandTarget != null

        return OperatorPose(
            leftLegPitch = leftLegPitch,
            rightLegPitch = rightLegPitch,
            leftKneeBend = leftKneeBend,
            rightKneeBend = rightKneeBend,
            legSpreadAngle = legSpread,
            waistY = 0.94f + waistBob,
            upperYaw = upperYaw,
            upperPitch = upperPitch,
            headYaw = headYaw,
            headPitch = headPitch,
            // Fixed-sign Euler fallbacks (used when downed/unarmed)
            rightArmRx = if (!alive) -0.24f else -0.88f,
            rightArmRy = if (!alive) 0.18f else -0.14f,
            rightArmRz = if (!alive) -0.46f else -0.12f,
            rightElbowBend = if (!alive) -0.32f else -0.68f,
            rightForearmYaw = 0f,
            leftArmRx = if (!alive) -0.36f else -0.86f,
            leftArmRy = if (!alive) -0.22f else 0.36f,
            leftArmRz = if (!alive) 0.52f else 0.16f,
            leftElbowBend = if (!alive) -0.44f else -0.68f,
            leftForearmYaw = 0f,
            useRightHandIk = useR,
            rightHandX = if (useR) rightHandTarget!![0] else 0f,
            rightHandY = if (useR) rightHandTarget!![1] else 0f,
            rightHandZ = if (useR) rightHandTarget!![2] else 0f,
            useLeftHandIk = useL,
            leftHandX = if (useL) leftHandTarget!![0] else 0f,
            leftHandY = if (useL) leftHandTarget!![1] else 0f,
            leftHandZ = if (useL) leftHandTarget!![2] else 0f,
            isLobbyHero = false
        )
    }

    /**
     * Builds the local player's first-person full-body pose (visible when looking down
     * and rendered as a complete silhouette in the real-time sun shadow map).
     */
    fun buildLocalPlayerBodyPose(
        sliding: Boolean,
        grounded: Boolean,
        walkPhase: Float,
        walkWeight: Float,
        crouchAmount: Float,
        velY: Float,
        timeSec: Float
    ): OperatorPose {
        val breathe = sin(timeSec * 1.9f) * 0.005f
        val leftLegPitch: Float
        val rightLegPitch: Float
        val leftKneeBend: Float
        val rightKneeBend: Float
        val legSpread: Float

        when {
            sliding -> {
                // Feet-first tactical slide visible right in front when looking down
                leftLegPitch = -0.36f
                rightLegPitch = 0.24f
                leftKneeBend = 0.22f
                rightKneeBend = 1.28f
                legSpread = 0.10f
            }
            !grounded -> {
                // Athletic mid-air jump tuck
                val tuck = (0.34f + (velY * 0.03f).coerceIn(-0.14f, 0.22f))
                leftLegPitch = -tuck * 0.92f
                rightLegPitch = -tuck * 0.52f
                leftKneeBend = tuck * 1.45f
                rightKneeBend = tuck * 0.95f
                legSpread = 0.075f
            }
            else -> {
                val stride = sin(walkPhase) * 0.56f * walkWeight
                val crouchBend = crouchAmount * 0.48f
                leftLegPitch = stride - crouchBend
                rightLegPitch = -stride - crouchBend
                leftKneeBend = crouchBend * 1.42f + max(0f, -stride * 0.58f) + max(0f, stride * 0.18f)
                rightKneeBend = crouchBend * 1.42f + max(0f, stride * 0.58f) + max(0f, -stride * 0.18f)
                legSpread = 0.068f
            }
        }

        val waistBob = if (grounded && !sliding) abs(sin(walkPhase)) * 0.020f * walkWeight else 0f
        return OperatorPose(
            leftLegPitch = leftLegPitch,
            rightLegPitch = rightLegPitch,
            leftKneeBend = leftKneeBend,
            rightKneeBend = rightKneeBend,
            legSpreadAngle = legSpread,
            waistY = 0.94f + waistBob + breathe,
            upperYaw = if (grounded && !sliding) cos(walkPhase) * 0.03f * walkWeight else 0f,
            // Slight upright/back lean prevents upper collar from ever approaching camera near-plane
            upperPitch = if (sliding) 0.24f else crouchAmount * 0.10f,
            headYaw = 0f,
            headPitch = 0f,
            // Forward ready combat arms used in the player's real-time shadow pass
            rightArmRx = -0.88f,
            rightArmRy = -0.14f,
            rightArmRz = -0.12f,
            rightElbowBend = -0.72f,
            leftArmRx = -0.86f,
            leftArmRy = 0.34f,
            leftArmRz = 0.14f,
            leftElbowBend = -0.72f,
            isLobbyHero = false
        )
    }
}
