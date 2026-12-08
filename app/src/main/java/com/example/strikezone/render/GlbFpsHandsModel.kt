package com.example.strikezone.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES30
import android.opengl.GLUtils
import android.util.Log
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Skinned real-time GLB first-person tactical hands & forearms renderer.
 * Loads the stripped `fps_hands.glb` (olive tactical gloves + natural forearms,
 * full PBR albedo/roughness/normal maps) and solves 17-bone hierarchical skinning
 * per hand (wrist-aimed forearm + palm + 5 articulated 3-phalanx fingers) so both
 * hands adapt smoothly to every firearm, reload, melee weapon, and medkit.
 */
internal object GlbFpsHandsModel {
    private const val ASSET_NAME = "fps_hands.glb"
    private const val JOINT_COUNT = 17
    private const val FLOATS_PER_VERT = 8 // pos(3) + nrm(3) + uv(2)
    private const val MAX_TEX_DIM = 1024

    private class SkinnedPart(
        val matIndex: Int,
        val vertCount: Int,
        val indexCount: Int,
        val basePos: FloatArray,     // vertCount * 3
        val baseNrm: FloatArray,     // vertCount * 3
        val baseUv: FloatArray,      // vertCount * 2
        val joints: ByteArray,       // vertCount * 4 (unsigned 0..16)
        val weights: FloatArray,     // vertCount * 4
        val outVerts: FloatArray,    // vertCount * 8
        val vboBuf: FloatBuffer,
        val vaoId: Int,
        val vboId: Int,
        val iboId: Int
    )

    private class HandRig(
        val isLeft: Boolean,
        val pivots: FloatArray,      // 17 * 3 canonical bind joint positions
        val forearmLen: Float,
        val parts: List<SkinnedPart>
    )

    private var skinAlbedoTex = 0
    private var skinPbrTex = 0
    private var gloveAlbedoTex = 0
    private var glovePbrTex = 0
    private var rightRig: HandRig? = null
    private var leftRig: HandRig? = null

    @Volatile
    var isLoaded: Boolean = false
        private set

    // Pre-allocated scratch arrays (zero GC inside render loop)
    private val boneMats = Array(JOINT_COUNT) { FloatArray(16) }
    private val tmpMat = FloatArray(16)
    private val tmpMat2 = FloatArray(16)
    private val scratch = FloatArray(16)
    private val fingerChain = FloatArray(16)
    private val invHand = FloatArray(16)
    private val poseOut = FloatArray(4)

    fun loadFromAssets(context: Context): Boolean {
        if (isLoaded) return true
        if (!GlbWeaponModel.assetExists(context, ASSET_NAME)) return false
        return try {
            val bytes = context.assets.open(ASSET_NAME).use { it.readBytes() }
            parseAndUpload(bytes)
            isLoaded = rightRig != null && leftRig != null
            isLoaded
        } catch (t: Throwable) {
            Log.e("GlbFpsHandsModel", "Failed to load $ASSET_NAME", t)
            dispose()
            false
        }
    }

    fun dispose() {
        val rigs = listOfNotNull(rightRig, leftRig)
        val ids = IntArray(1)
        for (rig in rigs) {
            for (p in rig.parts) {
                if (p.vaoId != 0) { ids[0] = p.vaoId; GLES30.glDeleteVertexArrays(1, ids, 0) }
                if (p.vboId != 0) { ids[0] = p.vboId; GLES30.glDeleteBuffers(1, ids, 0) }
                if (p.iboId != 0) { ids[0] = p.iboId; GLES30.glDeleteBuffers(1, ids, 0) }
            }
        }
        val texIds = intArrayOf(skinAlbedoTex, skinPbrTex, gloveAlbedoTex, glovePbrTex)
        for (tid in texIds) {
            if (tid != 0) { ids[0] = tid; GLES30.glDeleteTextures(1, ids, 0) }
        }
        skinAlbedoTex = 0
        skinPbrTex = 0
        gloveAlbedoTex = 0
        glovePbrTex = 0
        rightRig = null
        leftRig = null
        isLoaded = false
    }

    /**
     * Draws one skinned first-person arm + gloved hand locked directly onto [handMat]
     * (canonical hand space: origin = palm grip center, -Z = fingers, +Z = wrist/forearm,
     * +Y = knuckles, -Y = palm) with the forearm dynamically aimed toward (shoulderX,Y,Z)
     * in [parent] space.
     */
    fun drawSkinnedArm(
        isLeft: Boolean,
        gripStyle: HandGripStyle,
        triggerPull: Float,
        shoulderX: Float,
        shoulderY: Float,
        shoulderZ: Float,
        handLocal: FloatArray,
        handWorld: FloatArray,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        pbr: PbrProgram,
        dc: DrawContext
    ): Boolean {
        val rig = (if (isLeft) leftRig else rightRig) ?: return false

        // Transform shoulder from parent (weapon) space into canonical hand-local space
        invertRigid(handLocal, invHand)
        val shX = invHand[0] * shoulderX + invHand[4] * shoulderY + invHand[8] * shoulderZ + invHand[12]
        val shY = invHand[1] * shoulderX + invHand[5] * shoulderY + invHand[9] * shoulderZ + invHand[13]
        val shZ = invHand[2] * shoulderX + invHand[6] * shoulderY + invHand[10] * shoulderZ + invHand[14]

        // 1. Hand root bone (slot 1) stays at identity (palm locked directly to grip origin)
        Mat4.identity(boneMats[1])

        // 2. ForeArm bone (slot 0) pivots at the wrist and aims +Z toward shoulderInHandLocal
        buildForearmBone(rig, shX, shY, shZ, boneMats[0])

        // 3. Thumb (slots 2, 3, 4) & 4 Fingers (Index 5..7, Middle 8..10, Ring 11..13, Pinky 14..16)
        buildThumbBones(rig, gripStyle)
        for (f in 0..3) {
            buildFingerBones(rig, gripStyle, f, triggerPull)
        }

        // 4. Skin & upload vertices, then render through PbrProgram
        Mat4.copy(dc.model, handWorld)
        Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)

        for (i in rig.parts.indices) {
            val part = rig.parts[i]
            skinAndUpload(part)
            val isGlove = part.matIndex == 1
            val albedo = if (isGlove) gloveAlbedoTex else skinAlbedoTex
            val pbrTex = if (isGlove) glovePbrTex else skinPbrTex
            pbr.setObject(
                dc.model, dc.normalMat3,
                albedo, pbrTex,
                tintR = if (isGlove) 1.04f else 1.02f,
                tintG = if (isGlove) 1.04f else 0.99f,
                tintB = if (isGlove) 1.02f else 0.97f,
                metalness = if (isGlove) 0.06f else 0.0f,
                roughness = if (isGlove) 0.80f else 0.72f,
                bumpScale = if (isGlove) 0.55f else 0.30f
            )
            GLES30.glBindVertexArray(part.vaoId)
            GLES30.glDrawElements(GLES30.GL_TRIANGLES, part.indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
            GLES30.glBindVertexArray(0)
        }

        // 5. Rolled tactical Urban Camo combat-shirt sleeve + bicep bridging elbow -> body shoulder
        //    Completely hides the back cut-off edge of the bare forearm during heavy melee lunges & reloads.
        drawUpperSleeveExtension(rig, shX, shY, shZ, handWorld, prims, tex, pbr, dc)
        return true
    }

    private fun drawUpperSleeveExtension(
        rig: HandRig,
        shX: Float, shY: Float, shZ: Float,
        handWorld: FloatArray,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        pbr: PbrProgram,
        dc: DrawContext
    ) {
        val m = boneMats[0]
        // Place rolled sleeve cuff slightly overlapping the upper bare forearm (~82% toward elbow)
        val wx = rig.pivots[0]
        val wy = rig.pivots[1]
        val wz = rig.pivots[2] + rig.forearmLen * 0.80f
        val ex = m[0] * wx + m[4] * wy + m[8] * wz + m[12]
        val ey = m[1] * wx + m[5] * wy + m[9] * wz + m[13]
        val ez = m[2] * wx + m[6] * wy + m[10] * wz + m[14]

        // Extend slightly past the shoulder anchor into the torso so it never terminates inside camera frustum
        var dx = shX - ex
        var dy = shY - ey
        var dz = shZ - ez
        var len = sqrt(dx * dx + dy * dy + dz * dz)
        if (len < 0.04f) {
            // Shoulder is very close; point straight back along posed forearm +Z axis
            dx = m[8]; dy = m[9]; dz = m[10]
            val fLen = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-4f)
            dx /= fLen; dy /= fLen; dz /= fLen
            len = 0.28f
        } else {
            dx /= len; dy /= len; dz /= len
            len = (len + 0.16f).coerceIn(0.24f, 0.72f)
        }

        // Build orthonormal basis with local +Y pointing from elbow toward shoulder
        val refX = if (abs(dy) < 0.9f) 0f else 1f
        val refY = if (abs(dy) < 0.9f) 1f else 0f
        var xx = refY * dz
        var xy = -refX * dz
        var xz = refX * dy - refY * dx
        val xLen = sqrt(xx * xx + xy * xy + xz * xz).coerceAtLeast(1e-4f)
        xx /= xLen; xy /= xLen; xz /= xLen
        val rzx = xy * dz - xz * dy
        val rzy = xz * dx - xx * dz
        val rzz = xx * dy - xy * dx

        // Rolled sleeve cuff fold gripping the upper bare forearm cleanly
        tmpMat[0] = xx; tmpMat[1] = xy; tmpMat[2] = xz; tmpMat[3] = 0f
        tmpMat[4] = dx; tmpMat[5] = dy; tmpMat[6] = dz; tmpMat[7] = 0f
        tmpMat[8] = rzx; tmpMat[9] = rzy; tmpMat[10] = rzz; tmpMat[11] = 0f
        tmpMat[12] = ex; tmpMat[13] = ey; tmpMat[14] = ez; tmpMat[15] = 1f
        Mat4.multiply(dc.model, handWorld, tmpMat, scratch)
        Mat4.scale(dc.model, 0.098f, 0.042f, 0.098f)
        Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
        pbr.setObject(
            dc.model, dc.normalMat3, tex.urbanCamo.albedoTexId, tex.urbanCamo.pbrTexId,
            tintR = 0.84f, tintG = 0.86f, tintB = 0.90f,
            metalness = 0.06f, roughness = 0.88f, bumpScale = 0.42f
        )
        prims.get(PrimitiveShape.CYLINDER).draw()

        // Smooth anatomical Urban Camo bicep / upper sleeve reaching back into player torso
        val mx = ex + dx * (len * 0.50f)
        val my = ey + dy * (len * 0.50f)
        val mz = ez + dz * (len * 0.50f)
        tmpMat[12] = mx; tmpMat[13] = my; tmpMat[14] = mz
        Mat4.multiply(dc.model, handWorld, tmpMat, scratch)
        Mat4.scale(dc.model, 0.118f, len * 1.04f, 0.118f)
        Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
        pbr.setObject(
            dc.model, dc.normalMat3, tex.urbanCamo.albedoTexId, tex.urbanCamo.pbrTexId,
            tintR = 0.94f, tintG = 0.95f, tintB = 0.98f,
            metalness = 0.06f, roughness = 0.86f, bumpScale = 0.40f
        )
        prims.get(PrimitiveShape.ANATOMY_LIMB).draw()

        // Rounded elbow transition cap hiding open skin tube interior from every angle
        tmpMat[12] = ex + dx * 0.024f; tmpMat[13] = ey + dy * 0.024f; tmpMat[14] = ez + dz * 0.024f
        Mat4.multiply(dc.model, handWorld, tmpMat, scratch)
        Mat4.scale(dc.model, 0.096f, 0.096f, 0.096f)
        Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
        pbr.setObject(
            dc.model, dc.normalMat3, tex.urbanCamo.albedoTexId, tex.urbanCamo.pbrTexId,
            tintR = 0.88f, tintG = 0.90f, tintB = 0.94f,
            metalness = 0.06f, roughness = 0.86f, bumpScale = 0.36f
        )
        prims.get(PrimitiveShape.SPHERE).draw()
    }

    private fun buildForearmBone(
        rig: HandRig,
        shX: Float, shY: Float, shZ: Float,
        outMat: FloatArray
    ) {
        val wx = rig.pivots[0]
        val wy = rig.pivots[1]
        val wz = rig.pivots[2]

        var dx = shX - wx
        var dy = shY - wy
        var dz = shZ - wz
        val rawLen = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.05f)
        dx /= rawLen; dy /= rawLen; dz /= rawLen

        // Clamp extreme wrist flexion (> ~55 deg off +Z) so skin/glove wrist never pinches
        val minZ = 0.52f
        if (dz < minZ) {
            val xyLen = sqrt(dx * dx + dy * dy).coerceAtLeast(1e-4f)
            val maxXY = sqrt(1f - minZ * minZ)
            dx = dx / xyLen * maxXY
            dy = dy / xyLen * maxXY
            dz = minZ
        }

        // Minimum-twist basis aligning +Z to (dx, dy, dz) while keeping +Y near canonical +Y
        val upY = 1f
        var xx = upY * dz
        var xy = 0f
        var xz = -upY * dx
        val xLen = sqrt(xx * xx + xy * xy + xz * xz).coerceAtLeast(1e-4f)
        xx /= xLen; xy /= xLen; xz /= xLen

        val yx = dy * xz - dz * xy
        val yy = dz * xx - dx * xz
        val yz = dx * xy - dy * xx

        // Keep bare forearm stretch natural; the rolled tactical sleeve handles long reach during melee lunges
        val restCapLen = rig.forearmLen + 0.032f
        val scaleZ = (rawLen / restCapLen).coerceIn(0.95f, 1.24f)
        // Slight radial thickness preservation
        val scaleXY = 1.0f

        // outMat = T(w) * R * S * T(-w)
        tmpMat[0] = xx * scaleXY; tmpMat[1] = xy * scaleXY; tmpMat[2] = xz * scaleXY; tmpMat[3] = 0f
        tmpMat[4] = yx * scaleXY; tmpMat[5] = yy * scaleXY; tmpMat[6] = yz * scaleXY; tmpMat[7] = 0f
        tmpMat[8] = dx * scaleZ;  tmpMat[9] = dy * scaleZ;  tmpMat[10] = dz * scaleZ; tmpMat[11] = 0f
        tmpMat[12] = wx - (tmpMat[0] * wx + tmpMat[4] * wy + tmpMat[8] * wz)
        tmpMat[13] = wy - (tmpMat[1] * wx + tmpMat[5] * wy + tmpMat[9] * wz)
        tmpMat[14] = wz - (tmpMat[2] * wx + tmpMat[6] * wy + tmpMat[10] * wz)
        tmpMat[15] = 1f
        Mat4.copy(outMat, tmpMat)
    }

    private fun buildThumbBones(rig: HandRig, style: HandGripStyle) {
        val side = if (rig.isLeft) 1f else -1f
        // (yawInward, pitchDown, midCurl, tipCurl)
        when (style) {
            HandGripStyle.FIREARM_TRIGGER -> {
                poseOut[0] = 0.42f; poseOut[1] = -0.26f; poseOut[2] = -0.44f; poseOut[3] = -0.38f
            }
            HandGripStyle.FIREARM_SUPPORT -> {
                poseOut[0] = -0.04f; poseOut[1] = -0.10f; poseOut[2] = -0.24f; poseOut[3] = -0.22f
            }
            HandGripStyle.MAG_PINCH -> {
                poseOut[0] = 0.34f; poseOut[1] = -0.20f; poseOut[2] = -0.38f; poseOut[3] = -0.35f
            }
            HandGripStyle.CHARGING_HOOK -> {
                poseOut[0] = 0.08f; poseOut[1] = -0.28f; poseOut[2] = -0.42f; poseOut[3] = -0.36f
            }
            HandGripStyle.MELEE_KNIFE_RIGHT -> {
                poseOut[0] = 0.34f; poseOut[1] = -0.22f; poseOut[2] = -0.42f; poseOut[3] = -0.34f
            }
            HandGripStyle.MELEE_WRENCH_RIGHT,
            HandGripStyle.MELEE_KATANA_RIGHT,
            HandGripStyle.MELEE_KATANA_LEFT -> {
                poseOut[0] = 0.50f; poseOut[1] = -0.30f; poseOut[2] = -0.52f; poseOut[3] = -0.48f
            }
            HandGripStyle.MELEE_GUARD_LEFT -> {
                poseOut[0] = 0.06f; poseOut[1] = -0.08f; poseOut[2] = -0.18f; poseOut[3] = -0.15f
            }
            HandGripStyle.MEDKIT_CRADLE -> {
                poseOut[0] = 0.24f; poseOut[1] = -0.14f; poseOut[2] = -0.24f; poseOut[3] = -0.20f
            }
        }

        val p1x = rig.pivots[2 * 3]; val p1y = rig.pivots[2 * 3 + 1]; val p1z = rig.pivots[2 * 3 + 2]
        val p2x = rig.pivots[3 * 3]; val p2y = rig.pivots[3 * 3 + 1]; val p2z = rig.pivots[3 * 3 + 2]
        val p3x = rig.pivots[4 * 3]; val p3y = rig.pivots[4 * 3 + 1]; val p3z = rig.pivots[4 * 3 + 2]

        // Thumb1 delta = T(p1) * R(pitch, side*yaw, side*0.36) * T(-p1)
        buildPivotRot(fingerChain, p1x, p1y, p1z, poseOut[1], side * poseOut[0], side * 0.36f)
        Mat4.copy(boneMats[2], fingerChain)

        // Thumb2 delta = Thumb1 * T(p2) * R(midCurl, side*0.10, 0) * T(-p2)
        buildPivotRot(tmpMat2, p2x, p2y, p2z, poseOut[2], side * 0.10f, 0f)
        Mat4.multiply(boneMats[3], boneMats[2], tmpMat2, scratch)

        // Thumb3 delta = Thumb2 * T(p3) * R(tipCurl, 0, 0) * T(-p3)
        buildPivotRot(tmpMat2, p3x, p3y, p3z, poseOut[3], 0f, 0f)
        Mat4.multiply(boneMats[4], boneMats[3], tmpMat2, scratch)
    }

    private fun buildFingerBones(
        rig: HandRig,
        style: HandGripStyle,
        fingerIdx: Int,
        triggerPull: Float
    ) {
        val side = if (rig.isLeft) 1f else -1f
        // (mcpCurl, pipCurl, dipCurl, splayYaw) — negative X curls finger inward toward -Y palm
        when (style) {
            HandGripStyle.FIREARM_TRIGGER -> {
                if (fingerIdx == 0) {
                    val pull = triggerPull.coerceIn(0f, 1f)
                    poseOut[0] = -0.18f - pull * 0.34f
                    poseOut[1] = -0.34f - pull * 0.44f
                    poseOut[2] = -0.32f - pull * 0.36f
                    poseOut[3] = -0.05f
                } else {
                    poseOut[0] = -0.82f - fingerIdx * 0.05f
                    poseOut[1] = -0.96f - fingerIdx * 0.03f
                    poseOut[2] = -0.68f
                    poseOut[3] = fingerIdx * 0.02f
                }
            }
            HandGripStyle.FIREARM_SUPPORT -> {
                poseOut[0] = -0.48f - fingerIdx * 0.07f
                poseOut[1] = -0.64f - fingerIdx * 0.05f
                poseOut[2] = -0.46f - fingerIdx * 0.04f
                poseOut[3] = (fingerIdx - 1.5f) * 0.03f
            }
            HandGripStyle.MAG_PINCH -> {
                if (fingerIdx == 0) {
                    poseOut[0] = -0.36f; poseOut[1] = -0.50f; poseOut[2] = -0.40f; poseOut[3] = -0.05f
                } else {
                    poseOut[0] = -0.64f - fingerIdx * 0.04f
                    poseOut[1] = -0.78f
                    poseOut[2] = -0.54f
                    poseOut[3] = 0.02f
                }
            }
            HandGripStyle.CHARGING_HOOK -> {
                if (fingerIdx <= 1) {
                    poseOut[0] = -0.92f; poseOut[1] = -1.12f; poseOut[2] = -0.76f; poseOut[3] = -0.02f
                } else {
                    poseOut[0] = -0.80f; poseOut[1] = -0.96f; poseOut[2] = -0.64f; poseOut[3] = 0.025f
                }
            }
            HandGripStyle.MELEE_KNIFE_RIGHT,
            HandGripStyle.MELEE_WRENCH_RIGHT,
            HandGripStyle.MELEE_KATANA_RIGHT,
            HandGripStyle.MELEE_KATANA_LEFT -> {
                poseOut[0] = -0.90f - fingerIdx * 0.04f
                poseOut[1] = -1.04f
                poseOut[2] = -0.74f
                poseOut[3] = (fingerIdx - 1.5f) * 0.018f
            }
            HandGripStyle.MELEE_GUARD_LEFT -> {
                poseOut[0] = -0.32f - fingerIdx * 0.07f
                poseOut[1] = -0.42f - fingerIdx * 0.06f
                poseOut[2] = -0.28f - fingerIdx * 0.04f
                poseOut[3] = (fingerIdx - 1.5f) * 0.06f
            }
            HandGripStyle.MEDKIT_CRADLE -> {
                poseOut[0] = -0.44f - fingerIdx * 0.03f
                poseOut[1] = -0.54f
                poseOut[2] = -0.36f
                poseOut[3] = (fingerIdx - 1.5f) * 0.035f
            }
        }

        val s0 = 5 + fingerIdx * 3
        val s1 = s0 + 1
        val s2 = s0 + 2
        val p0x = rig.pivots[s0 * 3]; val p0y = rig.pivots[s0 * 3 + 1]; val p0z = rig.pivots[s0 * 3 + 2]
        val p1x = rig.pivots[s1 * 3]; val p1y = rig.pivots[s1 * 3 + 1]; val p1z = rig.pivots[s1 * 3 + 2]
        val p2x = rig.pivots[s2 * 3]; val p2y = rig.pivots[s2 * 3 + 1]; val p2z = rig.pivots[s2 * 3 + 2]

        buildPivotRot(boneMats[s0], p0x, p0y, p0z, poseOut[0], side * poseOut[3], 0f)
        buildPivotRot(tmpMat2, p1x, p1y, p1z, poseOut[1], 0f, 0f)
        Mat4.multiply(boneMats[s1], boneMats[s0], tmpMat2, scratch)
        buildPivotRot(tmpMat2, p2x, p2y, p2z, poseOut[2], 0f, 0f)
        Mat4.multiply(boneMats[s2], boneMats[s1], tmpMat2, scratch)
    }

    private fun buildPivotRot(
        outMat: FloatArray,
        px: Float, py: Float, pz: Float,
        rx: Float, ry: Float, rz: Float
    ) {
        Mat4.identity(outMat)
        Mat4.applyEulerXYZ(outMat, rx, ry, rz, tmpMat, scratch)
        outMat[12] = px - (outMat[0] * px + outMat[4] * py + outMat[8] * pz)
        outMat[13] = py - (outMat[1] * px + outMat[5] * py + outMat[9] * pz)
        outMat[14] = pz - (outMat[2] * px + outMat[6] * py + outMat[10] * pz)
    }

    private fun invertRigid(m: FloatArray, out: FloatArray) {
        // Transpose 3x3 rotation (fast exact inverse for rigid translation+rotation handLocal)
        val r00 = m[0]; val r01 = m[4]; val r02 = m[8]
        val r10 = m[1]; val r11 = m[5]; val r12 = m[9]
        val r20 = m[2]; val r21 = m[6]; val r22 = m[10]
        val tx = m[12]; val ty = m[13]; val tz = m[14]
        out[0] = r00; out[4] = r10; out[8] = r20
        out[1] = r01; out[5] = r11; out[9] = r21
        out[2] = r02; out[6] = r12; out[10] = r22
        out[3] = 0f;  out[7] = 0f;  out[11] = 0f; out[15] = 1f
        out[12] = -(r00 * tx + r10 * ty + r20 * tz)
        out[13] = -(r01 * tx + r11 * ty + r21 * tz)
        out[14] = -(r02 * tx + r12 * ty + r22 * tz)
    }

    private fun skinAndUpload(part: SkinnedPart) {
        val count = part.vertCount
        val bp = part.basePos
        val bn = part.baseNrm
        val buv = part.baseUv
        val js = part.joints
        val ws = part.weights
        val out = part.outVerts

        for (v in 0 until count) {
            val p3 = v * 3
            val px = bp[p3]; val py = bp[p3 + 1]; val pz = bp[p3 + 2]
            val nx = bn[p3]; val ny = bn[p3 + 1]; val nz = bn[p3 + 2]

            val j4 = v * 4
            var ox = 0f; var oy = 0f; var oz = 0f
            var onx = 0f; var ony = 0f; var onz = 0f

            val w0 = ws[j4]
            if (w0 > 0f) {
                val m = boneMats[js[j4].toInt() and 0xFF]
                ox += w0 * (m[0] * px + m[4] * py + m[8] * pz + m[12])
                oy += w0 * (m[1] * px + m[5] * py + m[9] * pz + m[13])
                oz += w0 * (m[2] * px + m[6] * py + m[10] * pz + m[14])
                onx += w0 * (m[0] * nx + m[4] * ny + m[8] * nz)
                ony += w0 * (m[1] * nx + m[5] * ny + m[9] * nz)
                onz += w0 * (m[2] * nx + m[6] * ny + m[10] * nz)
            }
            val w1 = ws[j4 + 1]
            if (w1 > 0f) {
                val m = boneMats[js[j4 + 1].toInt() and 0xFF]
                ox += w1 * (m[0] * px + m[4] * py + m[8] * pz + m[12])
                oy += w1 * (m[1] * px + m[5] * py + m[9] * pz + m[13])
                oz += w1 * (m[2] * px + m[6] * py + m[10] * pz + m[14])
                onx += w1 * (m[0] * nx + m[4] * ny + m[8] * nz)
                ony += w1 * (m[1] * nx + m[5] * ny + m[9] * nz)
                onz += w1 * (m[2] * nx + m[6] * ny + m[10] * nz)
            }
            val w2 = ws[j4 + 2]
            if (w2 > 0f) {
                val m = boneMats[js[j4 + 2].toInt() and 0xFF]
                ox += w2 * (m[0] * px + m[4] * py + m[8] * pz + m[12])
                oy += w2 * (m[1] * px + m[5] * py + m[9] * pz + m[13])
                oz += w2 * (m[2] * px + m[6] * py + m[10] * pz + m[14])
                onx += w2 * (m[0] * nx + m[4] * ny + m[8] * nz)
                ony += w2 * (m[1] * nx + m[5] * ny + m[9] * nz)
                onz += w2 * (m[2] * nx + m[6] * ny + m[10] * nz)
            }
            val w3 = ws[j4 + 3]
            if (w3 > 0f) {
                val m = boneMats[js[j4 + 3].toInt() and 0xFF]
                ox += w3 * (m[0] * px + m[4] * py + m[8] * pz + m[12])
                oy += w3 * (m[1] * px + m[5] * py + m[9] * pz + m[13])
                oz += w3 * (m[2] * px + m[6] * py + m[10] * pz + m[14])
                onx += w3 * (m[0] * nx + m[4] * ny + m[8] * nz)
                ony += w3 * (m[1] * nx + m[5] * ny + m[9] * nz)
                onz += w3 * (m[2] * nx + m[6] * ny + m[10] * nz)
            }

            val nLen = sqrt(onx * onx + ony * ony + onz * onz)
            if (nLen > 1e-5f) {
                onx /= nLen; ony /= nLen; onz /= nLen
            } else {
                onx = 0f; ony = 1f; onz = 0f
            }

            val o8 = v * FLOATS_PER_VERT
            val u2 = v * 2
            out[o8] = ox; out[o8 + 1] = oy; out[o8 + 2] = oz
            out[o8 + 3] = onx; out[o8 + 4] = ony; out[o8 + 5] = onz
            out[o8 + 6] = buv[u2]; out[o8 + 7] = buv[u2 + 1]
        }

        part.vboBuf.clear()
        part.vboBuf.put(out)
        part.vboBuf.position(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, part.vboId)
        GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, out.size * 4, part.vboBuf)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }

    private fun parseAndUpload(bytes: ByteArray) {
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val magic = bb.int
        val version = bb.int
        bb.int // total length
        if (magic != 0x46546C67 || version != 2) {
            error("Invalid GLB header for $ASSET_NAME")
        }
        val jsonLen = bb.int
        val jsonType = bb.int
        if (jsonType != 0x4E4F534A) error("Missing JSON chunk")
        val jsonStr = String(bytes, bb.position(), jsonLen, Charsets.UTF_8)
        bb.position(bb.position() + jsonLen)
        val binLen = bb.int
        val binType = bb.int
        if (binType != 0x004E4942) error("Missing BIN chunk")
        val binOff = bb.position()
        if (binOff + binLen > bytes.size) error("Truncated BIN chunk")

        val root = JSONObject(jsonStr)
        val bviews = root.getJSONArray("bufferViews")
        val accessors = root.getJSONArray("accessors")
        val images = root.getJSONArray("images")
        val textures = root.getJSONArray("textures")
        val meshes = root.getJSONArray("meshes")
        val extras = root.getJSONObject("extras")

        fun decodeImage(texIdx: Int): Bitmap? {
            val imgIdx = textures.getJSONObject(texIdx).getInt("source")
            val bvIdx = images.getJSONObject(imgIdx).getInt("bufferView")
            val bv = bviews.getJSONObject(bvIdx)
            val off = binOff + bv.optInt("byteOffset", 0)
            val len = bv.getInt("byteLength")
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, off, len, opts)
            var sample = 1
            while (opts.outWidth / sample > MAX_TEX_DIM || opts.outHeight / sample > MAX_TEX_DIM) {
                sample *= 2
            }
            val decOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            return BitmapFactory.decodeByteArray(bytes, off, len, decOpts)
        }

        // Upload Hand_D (tex 0=albedo, 1=mr, 2=normal) and Glove_D (tex 3=albedo, 4=mr, 5=normal)
        val skinAlbBmp = decodeImage(0)
        val skinMrBmp = decodeImage(1)
        val skinNrmBmp = decodeImage(2)
        skinAlbedoTex = uploadRgbaBitmap(skinAlbBmp)
        skinPbrTex = uploadPackedPbr(skinNrmBmp, skinMrBmp, defaultRough = 0.72f)
        skinAlbBmp?.recycle(); skinMrBmp?.recycle(); skinNrmBmp?.recycle()

        val gloveAlbBmp = decodeImage(3)
        val gloveMrBmp = decodeImage(4)
        val gloveNrmBmp = decodeImage(5)
        gloveAlbedoTex = uploadRgbaBitmap(gloveAlbBmp)
        glovePbrTex = uploadPackedPbr(gloveNrmBmp, gloveMrBmp, defaultRough = 0.82f)
        gloveAlbBmp?.recycle(); gloveMrBmp?.recycle(); gloveNrmBmp?.recycle()

        fun readFloatArray(accIdx: Int, comps: Int): FloatArray {
            val acc = accessors.getJSONObject(accIdx)
            val count = acc.getInt("count")
            val bv = bviews.getJSONObject(acc.getInt("bufferView"))
            val off = binOff + bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
            val out = FloatArray(count * comps)
            val buf = ByteBuffer.wrap(bytes, off, count * comps * 4).order(ByteOrder.LITTLE_ENDIAN)
            buf.asFloatBuffer().get(out)
            return out
        }

        fun readUByteArray(accIdx: Int, comps: Int): ByteArray {
            val acc = accessors.getJSONObject(accIdx)
            val count = acc.getInt("count")
            val bv = bviews.getJSONObject(acc.getInt("bufferView"))
            val off = binOff + bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
            return bytes.copyOfRange(off, off + count * comps)
        }

        fun readUShortArray(accIdx: Int): ShortArray {
            val acc = accessors.getJSONObject(accIdx)
            val count = acc.getInt("count")
            val bv = bviews.getJSONObject(acc.getInt("bufferView"))
            val off = binOff + bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
            val out = ShortArray(count)
            val buf = ByteBuffer.wrap(bytes, off, count * 2).order(ByteOrder.LITTLE_ENDIAN)
            buf.asShortBuffer().get(out)
            return out
        }

        fun buildPart(meshIdx: Int): SkinnedPart {
            val prim = meshes.getJSONObject(meshIdx).getJSONArray("primitives").getJSONObject(0)
            val attrs = prim.getJSONObject("attributes")
            val pos = readFloatArray(attrs.getInt("POSITION"), 3)
            val nrm = readFloatArray(attrs.getInt("NORMAL"), 3)
            val uv = readFloatArray(attrs.getInt("TEXCOORD_0"), 2)
            val jnt = readUByteArray(attrs.getInt("JOINTS_0"), 4)
            val wgt = readFloatArray(attrs.getInt("WEIGHTS_0"), 4)
            val indices = readUShortArray(prim.getInt("indices"))
            val matIdx = prim.optInt("material", 0)
            val vertCount = pos.size / 3

            val outVerts = FloatArray(vertCount * FLOATS_PER_VERT)
            val vboBuf = ByteBuffer.allocateDirect(outVerts.size * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
            val iboBuf: ShortBuffer = ByteBuffer.allocateDirect(indices.size * 2)
                .order(ByteOrder.nativeOrder())
                .asShortBuffer()
            iboBuf.put(indices).position(0)

            val vao = IntArray(1)
            val bufs = IntArray(2)
            GLES30.glGenVertexArrays(1, vao, 0)
            GLES30.glGenBuffers(2, bufs, 0)

            GLES30.glBindVertexArray(vao[0])
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, bufs[0])
            GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, outVerts.size * 4, null, GLES30.GL_DYNAMIC_DRAW)
            val stride = FLOATS_PER_VERT * 4
            GLES30.glEnableVertexAttribArray(0)
            GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
            GLES30.glEnableVertexAttribArray(1)
            GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
            GLES30.glEnableVertexAttribArray(2)
            GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4)

            GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, bufs[1])
            GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, iboBuf, GLES30.GL_STATIC_DRAW)
            GLES30.glBindVertexArray(0)
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)

            return SkinnedPart(
                matIndex = matIdx,
                vertCount = vertCount,
                indexCount = indices.size,
                basePos = pos,
                baseNrm = nrm,
                baseUv = uv,
                joints = jnt,
                weights = wgt,
                outVerts = outVerts,
                vboBuf = vboBuf,
                vaoId = vao[0],
                vboId = bufs[0],
                iboId = bufs[1]
            )
        }

        fun readPivots(key: String): FloatArray {
            val arr = extras.getJSONArray(key)
            val out = FloatArray(JOINT_COUNT * 3)
            for (i in 0 until JOINT_COUNT) {
                val p = arr.getJSONArray(i)
                out[i * 3] = p.getDouble(0).toFloat()
                out[i * 3 + 1] = p.getDouble(1).toFloat()
                out[i * 3 + 2] = p.getDouble(2).toFloat()
            }
            return out
        }

        val rParts = listOf(buildPart(0), buildPart(1)) // right_skin, right_glove
        val lParts = listOf(buildPart(2), buildPart(3)) // left_skin, left_glove
        rightRig = HandRig(
            isLeft = false,
            pivots = readPivots("rightPivots"),
            forearmLen = extras.getDouble("rightForearmLen").toFloat(),
            parts = rParts
        )
        leftRig = HandRig(
            isLeft = true,
            pivots = readPivots("leftPivots"),
            forearmLen = extras.getDouble("leftForearmLen").toFloat(),
            parts = lParts
        )
    }

    private fun uploadRgbaBitmap(bmp: Bitmap?): Int {
        val id = IntArray(1)
        GLES30.glGenTextures(1, id, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, id[0])
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        if (bmp != null) {
            GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        } else {
            val fallback = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
            fallback.eraseColor(0xFFCCCCCC.toInt())
            GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, fallback, 0)
            fallback.recycle()
        }
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        return id[0]
    }

    private fun uploadPackedPbr(nrmBmp: Bitmap?, mrBmp: Bitmap?, defaultRough: Float): Int {
        val w = max(64, min(MAX_TEX_DIM, nrmBmp?.width ?: mrBmp?.width ?: 64))
        val h = max(64, min(MAX_TEX_DIM, nrmBmp?.height ?: mrBmp?.height ?: 64))
        val nScaled = nrmBmp?.let {
            if (it.width == w && it.height == h) it else Bitmap.createScaledBitmap(it, w, h, true)
        }
        val mScaled = mrBmp?.let {
            if (it.width == w && it.height == h) it else Bitmap.createScaledBitmap(it, w, h, true)
        }
        val nPx = if (nScaled != null) IntArray(w * h).also { nScaled.getPixels(it, 0, w, 0, 0, w, h) } else null
        val mPx = if (mScaled != null) IntArray(w * h).also { mScaled.getPixels(it, 0, w, 0, 0, w, h) } else null
        val outPx = ByteArray(w * h * 4)
        val defR = (defaultRough * 255f).toInt().coerceIn(0, 255)

        for (i in 0 until w * h) {
            val nx: Int
            val ny: Int
            val ao: Int
            if (nPx != null) {
                val c = nPx[i]
                nx = (c ushr 16) and 0xFF
                ny = (c ushr 8) and 0xFF
                val nz = c and 0xFF
                // Subtle micro-cavity AO from steep normal crevices
                ao = (195 + (nz * 60) / 255).coerceIn(170, 255)
            } else {
                nx = 128; ny = 128; ao = 255
            }
            val rough = if (mPx != null) (mPx[i] ushr 8) and 0xFF else defR
            val o = i * 4
            outPx[o] = nx.toByte()
            outPx[o + 1] = ny.toByte()
            outPx[o + 2] = rough.toByte()
            outPx[o + 3] = ao.toByte()
        }

        if (nScaled != null && nScaled !== nrmBmp) nScaled.recycle()
        if (mScaled != null && mScaled !== mrBmp) mScaled.recycle()

        val id = IntArray(1)
        GLES30.glGenTextures(1, id, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, id[0])
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        val buf = ByteBuffer.allocateDirect(outPx.size).put(outPx)
        buf.position(0)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, w, h, 0,
            GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf
        )
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        return id[0]
    }
}
