package com.example.strikezone.render

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

enum class HandGripStyle {
    FIREARM_TRIGGER,
    FIREARM_SUPPORT,
    MAG_PINCH,
    CHARGING_HOOK,
    MELEE_KNIFE_RIGHT,
    MELEE_WRENCH_RIGHT,
    MELEE_KATANA_RIGHT,
    MELEE_KATANA_LEFT,
    MELEE_GUARD_LEFT,
    MEDKIT_CRADLE
}

internal object FirstPersonHandRenderer {
    private const val HALF_PI = (PI / 2.0).toFloat()

    fun drawArticulatedArm(
        shoulderX: Float, shoulderY: Float, shoulderZ: Float,
        handX: Float, handY: Float, handZ: Float,
        isLeft: Boolean,
        hasWatch: Boolean,
        gripStyle: HandGripStyle,
        triggerPull: Float = 0f,
        handRotX: Float = 0f,
        handRotY: Float = 0f,
        handRotZ: Float = 0f,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        pbr: PbrProgram,
        dc: DrawContext,
        parent: FloatArray
    ) {
        val thumbSide = if (isLeft) 1f else -1f
        val roll = when (gripStyle) {
            HandGripStyle.FIREARM_TRIGGER -> -1.42f
            HandGripStyle.FIREARM_SUPPORT -> 2.32f
            HandGripStyle.MAG_PINCH -> 1.54f
            HandGripStyle.CHARGING_HOOK -> 1.32f
            HandGripStyle.MELEE_KNIFE_RIGHT -> -1.28f
            HandGripStyle.MELEE_WRENCH_RIGHT -> -1.48f
            HandGripStyle.MELEE_KATANA_RIGHT -> -1.52f
            HandGripStyle.MELEE_KATANA_LEFT -> 1.52f
            HandGripStyle.MELEE_GUARD_LEFT -> 0.72f
            HandGripStyle.MEDKIT_CRADLE -> if (isLeft) 1.15f else -1.15f
        } + handRotZ

        val pitch = when (gripStyle) {
            HandGripStyle.FIREARM_TRIGGER -> 0.14f
            HandGripStyle.FIREARM_SUPPORT -> -0.05f
            HandGripStyle.MAG_PINCH -> 0.20f
            HandGripStyle.CHARGING_HOOK -> -0.06f
            HandGripStyle.MELEE_KNIFE_RIGHT -> 0.06f
            HandGripStyle.MELEE_WRENCH_RIGHT -> 0.08f
            HandGripStyle.MELEE_KATANA_RIGHT -> 0.04f
            HandGripStyle.MELEE_KATANA_LEFT -> 0.05f
            HandGripStyle.MELEE_GUARD_LEFT -> 0.22f
            HandGripStyle.MEDKIT_CRADLE -> 0.18f
        } + handRotX

        val yaw = when (gripStyle) {
            HandGripStyle.FIREARM_TRIGGER -> -0.10f
            HandGripStyle.FIREARM_SUPPORT -> 0.28f
            HandGripStyle.MAG_PINCH -> 0.18f
            HandGripStyle.CHARGING_HOOK -> 0.34f
            HandGripStyle.MELEE_KNIFE_RIGHT -> -0.06f
            HandGripStyle.MELEE_WRENCH_RIGHT -> -0.04f
            HandGripStyle.MELEE_KATANA_RIGHT -> -0.06f
            HandGripStyle.MELEE_KATANA_LEFT -> 0.08f
            HandGripStyle.MELEE_GUARD_LEFT -> -0.36f
            HandGripStyle.MEDKIT_CRADLE -> if (isLeft) 0.18f else -0.18f
        } + handRotY

        // Build hand coordinate frame at (handX, handY, handZ)
        // Hand-local axes: -Z = fingers forward, +Z = wrist back, +Y = knuckles/back, -Y = palm
        val handMat = FloatArray(16)
        Mat4.copy(handMat, parent)
        Mat4.translate(handMat, handX, handY, handZ)
        Mat4.applyEulerXYZ(handMat, pitch, yaw, roll, dc.tmpMat, dc.scratch)

        // Compute wrist point in parent space cleanly without double-applying parent transform
        val handLocal = FloatArray(16)
        Mat4.makeTranslation(handLocal, handX, handY, handZ)
        Mat4.applyEulerXYZ(handLocal, pitch, yaw, roll, dc.tmpMat, dc.scratch)

        // Prefer high-detail skinned GLB first-person hands & forearms (olive tactical gloves + natural skin)
        if (GlbFpsHandsModel.isLoaded) {
            val drawn = GlbFpsHandsModel.drawSkinnedArm(
                isLeft = isLeft,
                gripStyle = gripStyle,
                triggerPull = triggerPull,
                shoulderX = shoulderX,
                shoulderY = shoulderY,
                shoulderZ = shoulderZ,
                handLocal = handLocal,
                handWorld = handMat,
                prims = prims,
                tex = tex,
                pbr = pbr,
                dc = dc
            )
            if (drawn) return
        }

        val wLocalX = handLocal[8] * 0.054f + handLocal[12]
        val wLocalY = handLocal[9] * 0.054f + handLocal[13]
        val wLocalZ = handLocal[10] * 0.054f + handLocal[14]

        drawForearmChain(
            shoulderX, shoulderY, shoulderZ,
            wLocalX, wLocalY, wLocalZ,
            hasWatch, prims, tex, pbr, dc, parent
        )

        // --- Detailed Articulated Tactical Hand & Fingers ---
        // 1. Velcro Wrist Cuff Strap
        drawPart(
            PrimitiveShape.CHAMFER_CUBE, handMat,
            0.056f, 0.036f, 0.034f,
            0f, 0.002f, 0.044f,
            0f, 0f, 0f,
            tex.polymer, tr = 0.78f, tg = 0.8f, tb = 0.84f, met = 0.14f, rough = 0.78f,
            prims = prims, pbr = pbr, dc = dc
        )

        // 2. Palm / Metacarpal Base + Inner Grip Leather Pad
        drawPart(
            PrimitiveShape.CHAMFER_CUBE, handMat,
            0.068f, 0.030f, 0.070f,
            0f, 0.002f, 0.002f,
            0f, 0f, 0f,
            tex.tacticalGlove, tr = 1.05f, tg = 1.05f, tb = 1.05f, met = 0.08f, rough = 0.82f,
            prims = prims, pbr = pbr, dc = dc
        )
        drawPart(
            PrimitiveShape.CHAMFER_CUBE, handMat,
            0.062f, 0.011f, 0.058f,
            0f, -0.013f, -0.002f,
            0f, 0f, 0f,
            tex.polymer, tr = 0.72f, tg = 0.68f, tb = 0.64f, met = 0.05f, rough = 0.90f,
            prims = prims, pbr = pbr, dc = dc
        )

        // 3. Carbon-Fiber Hard Knuckle Guard across MCP joints
        drawPart(
            PrimitiveShape.CHAMFER_CUBE, handMat,
            0.072f, 0.014f, 0.024f,
            0f, 0.017f, -0.025f,
            0.12f, 0f, 0f,
            tex.carbonFiber, tr = 1.1f, tg = 1.12f, tb = 1.18f, met = 0.42f, rough = 0.34f,
            prims = prims, pbr = pbr, dc = dc
        )

        // 4. Four Distinct Articulated Fingers (Index, Middle, Ring, Pinky)
        val baseX = floatArrayOf(0.0255f, 0.0085f, -0.0085f, -0.0250f)
        val lengths1 = floatArrayOf(0.033f, 0.036f, 0.033f, 0.026f)
        val lengths2 = floatArrayOf(0.028f, 0.031f, 0.028f, 0.022f)
        val thicks = floatArrayOf(0.0124f, 0.0128f, 0.0122f, 0.0108f)

        for (f in 0..3) {
            val fx = thumbSide * baseX[f]
            val fz = -0.034f + (if (f == 3) 0.005f else 0f)
            val (proxCurl, distCurl, splay) = fingerPose(gripStyle, f, triggerPull)

            // Prominent MCP Knuckle Cap
            drawPart(
                PrimitiveShape.SPHERE, handMat,
                thicks[f] * 1.18f, thicks[f] * 1.05f, thicks[f] * 1.12f,
                fx, 0.012f, fz + 0.004f,
                0f, 0f, 0f,
                tex.carbonFiber, tr = 1.08f, tg = 1.1f, tb = 1.15f, met = 0.4f, rough = 0.36f,
                prims = prims, pbr = pbr, dc = dc
            )

            // Proximal Phalanx Root at MCP joint
            val proxRoot = FloatArray(16)
            Mat4.copy(proxRoot, handMat)
            Mat4.translate(proxRoot, fx, 0.007f, fz)
            Mat4.applyEulerXYZ(proxRoot, proxCurl, thumbSide * splay, 0f, dc.tmpMat, dc.scratch)

            val l1 = lengths1[f]
            val th = thicks[f]
            // Proximal bone segment extending along -Z
            drawPart(
                PrimitiveShape.CYLINDER, proxRoot,
                th, l1, th,
                0f, 0f, -l1 * 0.5f,
                HALF_PI, 0f, 0f,
                tex.tacticalGlove, tr = 1.04f, tg = 1.04f, tb = 1.06f, met = 0.1f, rough = 0.78f,
                prims = prims, pbr = pbr, dc = dc
            )
            // PIP Middle Joint Sphere + Armor Patch
            drawPart(
                PrimitiveShape.SPHERE, proxRoot,
                th * 1.04f, th * 1.04f, th * 1.04f,
                0f, 0f, -l1,
                0f, 0f, 0f,
                tex.tacticalGlove, tr = 0.96f, tg = 0.98f, tb = 1.02f, met = 0.16f, rough = 0.68f,
                prims = prims, pbr = pbr, dc = dc
            )

            // Distal Phalanx Root at PIP joint
            val distRoot = FloatArray(16)
            Mat4.copy(distRoot, proxRoot)
            Mat4.translate(distRoot, 0f, 0f, -l1)
            Mat4.rotateX(distRoot, distCurl, dc.tmpMat, dc.scratch)

            val l2 = lengths2[f]
            drawPart(
                PrimitiveShape.CYLINDER, distRoot,
                th * 0.88f, l2, th * 0.88f,
                0f, 0f, -l2 * 0.5f,
                HALF_PI, 0f, 0f,
                tex.tacticalGlove, tr = 1.0f, tg = 1.0f, tb = 1.04f, met = 0.08f, rough = 0.82f,
                prims = prims, pbr = pbr, dc = dc
            )
            // Rounded Fingertip Tactile Pad (slightly lighter for clear finger silhouettes)
            drawPart(
                PrimitiveShape.SPHERE, distRoot,
                th * 0.9f, th * 0.88f, th * 0.95f,
                0f, 0f, -l2,
                0f, 0f, 0f,
                tex.polymer, tr = 0.92f, tg = 0.94f, tb = 0.98f, met = 0.12f, rough = 0.72f,
                prims = prims, pbr = pbr, dc = dc
            )
        }

        // 5. Articulated 3-Segment Thumb
        val (thumbYaw, thumbPitch, thumbCurl) = thumbPose(gripStyle)
        val thumbRoot = FloatArray(16)
        Mat4.copy(thumbRoot, handMat)
        Mat4.translate(thumbRoot, thumbSide * 0.032f, -0.002f, 0.012f)
        Mat4.applyEulerXYZ(thumbRoot, thumbPitch, thumbSide * thumbYaw, thumbSide * 0.35f, dc.tmpMat, dc.scratch)

        // Thumb Metacarpal Base
        drawPart(
            PrimitiveShape.SPHERE, thumbRoot,
            0.021f, 0.019f, 0.025f,
            0f, 0f, -0.008f,
            0f, 0f, 0f,
            tex.tacticalGlove, tr = 1.02f, tg = 1.02f, tb = 1.05f, met = 0.08f, rough = 0.82f,
            prims = prims, pbr = pbr, dc = dc
        )
        // Proximal Thumb Segment
        drawPart(
            PrimitiveShape.CYLINDER, thumbRoot,
            0.0155f, 0.030f, 0.0155f,
            0f, 0f, -0.024f,
            HALF_PI, 0f, 0f,
            tex.tacticalGlove, tr = 1.04f, tg = 1.04f, tb = 1.06f, met = 0.1f, rough = 0.78f,
            prims = prims, pbr = pbr, dc = dc
        )
        // Distal Thumb Joint + Tip
        val thumbDist = FloatArray(16)
        Mat4.copy(thumbDist, thumbRoot)
        Mat4.translate(thumbDist, 0f, 0f, -0.038f)
        Mat4.applyEulerXYZ(thumbDist, thumbCurl, thumbSide * 0.24f, 0f, dc.tmpMat, dc.scratch)

        drawPart(
            PrimitiveShape.CYLINDER, thumbDist,
            0.0135f, 0.026f, 0.0135f,
            0f, 0f, -0.013f,
            HALF_PI, 0f, 0f,
            tex.tacticalGlove, tr = 1.02f, tg = 1.02f, tb = 1.05f, met = 0.08f, rough = 0.80f,
            prims = prims, pbr = pbr, dc = dc
        )
        drawPart(
            PrimitiveShape.SPHERE, thumbDist,
            0.0138f, 0.013f, 0.015f,
            0f, 0f, -0.026f,
            0f, 0f, 0f,
            tex.polymer, tr = 0.92f, tg = 0.94f, tb = 0.98f, met = 0.12f, rough = 0.72f,
            prims = prims, pbr = pbr, dc = dc
        )
    }

    // Returns (proximalCurlX, distalCurlX, lateralSplayY)
    private fun fingerPose(style: HandGripStyle, fingerIdx: Int, triggerPull: Float): Triple<Float, Float, Float> {
        return when (style) {
            HandGripStyle.FIREARM_TRIGGER -> {
                if (fingerIdx == 0) {
                    val pull = triggerPull.coerceIn(0f, 1f)
                    Triple(-0.22f - pull * 0.42f, -0.42f - pull * 0.55f, -0.04f)
                } else {
                    Triple(-1.02f - fingerIdx * 0.04f, -1.16f, fingerIdx * 0.02f)
                }
            }
            HandGripStyle.FIREARM_SUPPORT -> {
                val base = -0.64f - fingerIdx * 0.07f
                Triple(base, -0.78f - fingerIdx * 0.06f, (fingerIdx - 1.5f) * 0.035f)
            }
            HandGripStyle.MAG_PINCH -> {
                if (fingerIdx == 0) Triple(-0.46f, -0.60f, -0.06f)
                else Triple(-0.74f - fingerIdx * 0.04f, -0.86f, 0.025f)
            }
            HandGripStyle.CHARGING_HOOK -> {
                if (fingerIdx <= 1) Triple(-1.12f, -1.25f, -0.03f)
                else Triple(-0.92f, -1.04f, 0.03f)
            }
            HandGripStyle.MELEE_KNIFE_RIGHT,
            HandGripStyle.MELEE_WRENCH_RIGHT,
            HandGripStyle.MELEE_KATANA_RIGHT,
            HandGripStyle.MELEE_KATANA_LEFT -> {
                Triple(-1.05f - fingerIdx * 0.03f, -1.18f, (fingerIdx - 1.5f) * 0.02f)
            }
            HandGripStyle.MELEE_GUARD_LEFT -> {
                Triple(-0.38f - fingerIdx * 0.08f, -0.52f - fingerIdx * 0.08f, (fingerIdx - 1.5f) * 0.075f)
            }
            HandGripStyle.MEDKIT_CRADLE -> {
                Triple(-0.55f, -0.65f, (fingerIdx - 1.5f) * 0.04f)
            }
        }
    }

    // Returns (yawInward, pitchUpDown, distalCurl)
    private fun thumbPose(style: HandGripStyle): Triple<Float, Float, Float> {
        return when (style) {
            HandGripStyle.FIREARM_TRIGGER -> Triple(0.32f, -0.18f, -0.68f)
            HandGripStyle.FIREARM_SUPPORT -> Triple(-0.18f, 0.24f, -0.36f)
            HandGripStyle.MAG_PINCH -> Triple(0.24f, -0.12f, -0.56f)
            HandGripStyle.CHARGING_HOOK -> Triple(-0.24f, -0.18f, -0.58f)
            HandGripStyle.MELEE_KNIFE_RIGHT -> Triple(0.22f, 0.14f, -0.42f)
            HandGripStyle.MELEE_WRENCH_RIGHT,
            HandGripStyle.MELEE_KATANA_RIGHT,
            HandGripStyle.MELEE_KATANA_LEFT -> Triple(0.44f, -0.22f, -0.85f)
            HandGripStyle.MELEE_GUARD_LEFT -> Triple(-0.32f, 0.14f, -0.28f)
            HandGripStyle.MEDKIT_CRADLE -> Triple(0.22f, 0.10f, -0.34f)
        }
    }

    private fun drawForearmChain(
        shoulderX: Float, shoulderY: Float, shoulderZ: Float,
        wristX: Float, wristY: Float, wristZ: Float,
        hasWatch: Boolean,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        pbr: PbrProgram,
        dc: DrawContext,
        parent: FloatArray
    ) {
        val dx = wristX - shoulderX
        val dy = wristY - shoulderY
        val dz = wristZ - shoulderZ
        val dist = max(0.08f, hypot(dx.toDouble(), hypot(dy.toDouble(), dz.toDouble())).toFloat())
        val mx = (shoulderX + wristX) * 0.5f
        val my = (shoulderY + wristY) * 0.5f
        val mz = (shoulderZ + wristZ) * 0.5f

        val yaw = atan2(dx, dz)
        val horiz = hypot(dx, dz)
        val pitch = -atan2(dy, max(1e-4f, horiz))

        val armMat = FloatArray(16)
        Mat4.copy(armMat, parent)
        Mat4.translate(armMat, mx, my, mz)
        Mat4.rotateY(armMat, yaw, dc.tmpMat, dc.scratch)
        Mat4.rotateX(armMat, pitch, dc.tmpMat, dc.scratch)

        // Rolled tactical sleeve forearm
        drawPart(
            PrimitiveShape.TAPERED_LIMB, armMat,
            0.074f, dist * 0.62f, 0.074f,
            0f, 0f, -dist * 0.14f,
            HALF_PI, 0f, 0f,
            tex.urbanCamo, met = 0.06f, rough = 0.88f,
            prims = prims, pbr = pbr, dc = dc
        )
        // Rolled sleeve cuff fold ring
        drawPart(
            PrimitiveShape.CYLINDER, armMat,
            0.078f, 0.022f, 0.078f,
            0f, 0f, dist * 0.14f,
            HALF_PI, 0f, 0f,
            tex.urbanCamo, tr = 0.85f, tg = 0.85f, tb = 0.88f, met = 0.08f, rough = 0.90f,
            prims = prims, pbr = pbr, dc = dc
        )

        // Exposed anatomical forearm & wrist
        drawPart(
            PrimitiveShape.TAPERED_LIMB, armMat,
            0.058f, dist * 0.38f, 0.056f,
            0f, 0f, dist * 0.30f,
            HALF_PI, 0f, 0f,
            tex.forearmSkin, met = 0.02f, rough = 0.78f,
            prims = prims, pbr = pbr, dc = dc
        )

        if (hasWatch) {
            val watchZ = dist * 0.34f
            // Watch nylon strap around wrist
            drawPart(
                PrimitiveShape.CYLINDER, armMat,
                0.062f, 0.024f, 0.060f,
                0f, 0f, watchZ,
                HALF_PI, 0f, 0f,
                tex.polymer, tr = 0.75f, tg = 0.78f, tb = 0.82f, met = 0.15f, rough = 0.76f,
                prims = prims, pbr = pbr, dc = dc
            )
            // Steel watch bezel
            drawPart(
                PrimitiveShape.CHAMFER_CUBE, armMat,
                0.044f, 0.016f, 0.046f,
                0f, 0.030f, watchZ,
                0f, 0f, 0f,
                tex.darkSteel, met = 0.82f, rough = 0.32f,
                prims = prims, pbr = pbr, dc = dc
            )
            // Luminous watch dial
            drawPart(
                PrimitiveShape.CYLINDER, armMat,
                0.034f, 0.006f, 0.034f,
                0f, 0.037f, watchZ,
                0f, 0f, 0f,
                tex.watchDial, er = 0.10f, eg = 0.36f, eb = 0.54f, met = 0.2f, rough = 0.2f,
                prims = prims, pbr = pbr, dc = dc
            )
        }
    }

    private fun drawPart(
        shape: PrimitiveShape,
        parentMat: FloatArray,
        sx: Float, sy: Float, sz: Float,
        px: Float, py: Float, pz: Float,
        rx: Float, ry: Float, rz: Float,
        surface: SurfaceTextures,
        tr: Float = 1f, tg: Float = 1f, tb: Float = 1f,
        er: Float = 0f, eg: Float = 0f, eb: Float = 0f,
        met: Float = 0.1f, rough: Float = 0.8f,
        prims: PrimitiveLibrary,
        pbr: PbrProgram,
        dc: DrawContext
    ) {
        Mat4.copy(dc.model, parentMat)
        Mat4.translate(dc.model, px, py, pz)
        Mat4.applyEulerXYZ(dc.model, rx, ry, rz, dc.tmpMat, dc.scratch)
        Mat4.scale(dc.model, sx, sy, sz)
        Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
        pbr.setObject(
            dc.model, dc.normalMat3, surface.albedoTexId, surface.pbrTexId,
            tintR = tr, tintG = tg, tintB = tb,
            emissiveR = er, emissiveG = eg, emissiveB = eb,
            metalness = met, roughness = rough, bumpScale = 0.25f
        )
        prims.get(shape).draw()
    }
}
