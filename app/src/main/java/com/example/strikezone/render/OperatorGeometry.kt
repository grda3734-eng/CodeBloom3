package com.example.strikezone.render

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * High-resolution, smooth-shaded anatomical and tactical equipment geometry builders
 * for the lobby operator and in-match combat soldiers.
 * Every surface uses smooth analytical or finite-difference vertex normals (no flat facets).
 */
internal object OperatorGeometry {
    private const val PI_F = PI.toFloat()
    private const val TWO_PI_F = (2.0 * PI).toFloat()

    private fun emitParametricGrid(
        stacks: Int,
        slices: Int,
        closedU: Boolean = true,
        flipWinding: Boolean = false,
        eval: (vFrac: Float, uFrac: Float) -> FloatArray, // returns [x, y, z, u, v]
        epsU: Float = 0.008f,
        epsV: Float = 0.008f
    ): FloatArray {
        val out = FloatArray(stacks * slices * 6 * 8)
        var idx = 0

        fun normalAt(vf: Float, uf: Float): FloatArray {
            val v0 = max(0f, vf - epsV)
            val v1 = min(1f, vf + epsV)
            val u0 = if (closedU) (uf - epsU + 1f) % 1f else max(0f, uf - epsU)
            val u1 = if (closedU) (uf + epsU) % 1f else min(1f, uf + epsU)
            val pv0 = eval(v0, uf)
            val pv1 = eval(v1, uf)
            val pu0 = eval(vf, u0)
            val pu1 = eval(vf, u1)

            val duX = pu1[0] - pu0[0]; val duY = pu1[1] - pu0[1]; val duZ = pu1[2] - pu0[2]
            val dvX = pv1[0] - pv0[0]; val dvY = pv1[1] - pv0[1]; val dvZ = pv1[2] - pv0[2]

            var nx = dvY * duZ - dvZ * duY
            var ny = dvZ * duX - dvX * duZ
            var nz = dvX * duY - dvY * duX
            val len = sqrt(nx * nx + ny * ny + nz * nz)
            if (len < 1e-6f) {
                val p = eval(vf, uf)
                val pl = max(1e-5f, sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]))
                nx = p[0] / pl; ny = p[1] / pl; nz = p[2] / pl
            } else {
                nx /= len; ny /= len; nz /= len
            }
            if (flipWinding) {
                nx = -nx; ny = -ny; nz = -nz
            }
            return floatArrayOf(nx, ny, nz)
        }

        val verts = Array(stacks + 1) { s ->
            val vf = s.toFloat() / stacks
            Array(slices + 1) { j ->
                val uf = if (closedU && j == slices) 0f else j.toFloat() / slices
                val p = eval(vf, uf)
                val n = normalAt(vf, uf)
                val uTex = if (closedU && j == slices) 1f else p[3]
                floatArrayOf(p[0], p[1], p[2], n[0], n[1], n[2], uTex, p[4])
            }
        }

        fun push(v: FloatArray) {
            out[idx++] = v[0]; out[idx++] = v[1]; out[idx++] = v[2]
            out[idx++] = v[3]; out[idx++] = v[4]; out[idx++] = v[5]
            out[idx++] = v[6]; out[idx++] = v[7]
        }

        for (s in 0 until stacks) {
            for (j in 0 until slices) {
                val p00 = verts[s][j]
                val p10 = verts[s][j + 1]
                val p11 = verts[s + 1][j + 1]
                val p01 = verts[s + 1][j]
                if (!flipWinding) {
                    push(p00); push(p11); push(p10)
                    push(p00); push(p01); push(p11)
                } else {
                    push(p00); push(p10); push(p11)
                    push(p00); push(p11); push(p01)
                }
            }
        }
        return out
    }

    /**
     * Smooth athletic male torso with broad shoulders, subtle pectoral & lat contours,
     * tapered obliques/waist, and rounded shoulder/collar caps. Fits inside [-0.5, 0.5]^3.
     */
    fun buildSculptedTorsoData(slices: Int = 28, stacks: Int = 18): FloatArray {
        return emitParametricGrid(stacks, slices, closedU = true, flipWinding = true, eval = { vf, uf ->
            val phi = (1f - vf) * PI_F // 0 at top (+0.5), PI at bottom (-0.5)
            val y = cos(phi) * 0.5f
            val cap = sin(phi).pow(0.42f) // gentle rounded end-caps instead of sharp cutoffs
            val th = uf * TWO_PI_F
            val sx = sin(th)
            val cz = cos(th)

            // Height parameter t in [0 (waist), 1 (collar)]
            val t = (y + 0.5f).coerceIn(0f, 1f)

            // Broad V-taper width (narrow waist, wide chest/shoulders, tapered trapezius)
            val waistToChest = 0.37f + 0.14f * smoothstep(0.18f, 0.78f, t) - 0.08f * smoothstep(0.84f, 1.0f, t)
            // Front-to-back depth (full ribcage + pecs, slimmer waist)
            val baseDepth = 0.31f + 0.095f * smoothstep(0.22f, 0.72f, t) - 0.07f * smoothstep(0.85f, 1.0f, t)

            // Subtle anatomical chest (pectorals) on front (+Z)
            val pecZone = gaussian(t, 0.68f, 0.14f) * max(0f, cz) * (0.65f + 0.35f * (1f - gaussian(sx, 0f, 0.22f)))
            // Upper back scapulae / traps on back (-Z)
            val backZone = gaussian(t, 0.72f, 0.16f) * max(0f, -cz) * (0.7f + 0.3f * abs(sx))
            // Subtle spinal groove on back center
            val spineGroove = gaussian(t, 0.50f, 0.30f) * max(0f, -cz).pow(4f) * gaussian(sx, 0f, 0.16f)
            // Slight fabric roundness at abdomen
            val absContour = gaussian(t, 0.34f, 0.15f) * max(0f, cz).pow(2f)

            // Slightly square off chest corners like a real human ribcage (superellipse blend)
            val seScale = 1f + 0.06f * (sx * sx * cz * cz)

            val x = sx * waistToChest * cap * seScale
            val zOff = if (cz >= 0f) pecZone * 0.065f + absContour * 0.025f else -(backZone * 0.052f - spineGroove * 0.028f)
            val z = (cz * baseDepth * seScale + zOff) * cap

            floatArrayOf(x, y, z, uf * 1.5f, 1f - t)
        })
    }

    /**
     * Smooth contoured JPC / Crye-style ballistic plate carrier with beveled SAPI chest/back plates
     * and snug cummerbund sides. Replaces the flat-shaded 10-sided octagon.
     */
    fun buildPlateCarrierData(slices: Int = 28, stacks: Int = 14): FloatArray {
        return emitParametricGrid(stacks, slices, closedU = true, flipWinding = true, eval = { vf, uf ->
            val phi = (1f - vf) * PI_F
            val y = cos(phi) * 0.5f
            val cap = sin(phi).pow(0.32f)
            val th = uf * TWO_PI_F
            val sx = sin(th)
            val cz = cos(th)
            val t = (y + 0.5f).coerceIn(0f, 1f)

            // Tapered shooter's-cut chest plate at top shoulders
            val sideW = 0.43f + 0.065f * smoothstep(0.15f, 0.65f, t) - 0.11f * smoothstep(0.75f, 1.0f, t)
            val baseD = 0.36f + 0.055f * smoothstep(0.15f, 0.65f, t) - 0.06f * smoothstep(0.80f, 1.0f, t)

            // Raised SAPI armor plate contour front & back
            val plateW = 0.58f - 0.18f * smoothstep(0.68f, 0.95f, t)
            val inPlateX = smoothstep(plateW + 0.14f, plateW - 0.05f, abs(sx))
            val inPlateY = smoothstep(0.08f, 0.22f, t) * smoothstep(0.96f, 0.80f, t)
            val plateFront = inPlateX * inPlateY * smoothstep(0.2f, 0.65f, cz) * 0.075f
            val plateBack = inPlateX * inPlateY * smoothstep(0.2f, 0.65f, -cz) * 0.068f

            // Slightly recessed cummerbund waist band on sides
            val cummerbundIn = (1f - abs(cz)).pow(2f) * (1f - smoothstep(0.45f, 0.72f, t)) * 0.03f

            // Superellipse squaring for realistic ballistic vest profile
            val se = 1f + 0.10f * (sx * sx * cz * cz)
            val x = sx * (sideW - cummerbundIn) * se * cap
            val z = (cz * baseD * se + plateFront - plateBack) * cap

            floatArrayOf(x, y, z, uf * 2.0f, 1f - t)
        })
    }

    /**
     * Smooth contoured tactical pants pelvis/hips bridging the lower torso seamlessly into both thighs.
     */
    fun buildPelvisData(slices: Int = 24, stacks: Int = 10): FloatArray {
        return emitParametricGrid(stacks, slices, closedU = true, flipWinding = true, eval = { vf, uf ->
            val phi = (1f - vf) * PI_F
            val y = cos(phi) * 0.5f
            val cap = sin(phi).pow(0.45f)
            val th = uf * TWO_PI_F
            val sx = sin(th)
            val cz = cos(th)
            val t = (y + 0.5f).coerceIn(0f, 1f)

            val w = 0.45f + 0.05f * gaussian(t, 0.45f, 0.28f) - 0.06f * smoothstep(0.75f, 1.0f, t)
            val d = 0.36f + 0.05f * gaussian(t, 0.40f, 0.25f)
            // Glute fullness on back (-Z)
            val glute = gaussian(t, 0.38f, 0.24f) * max(0f, -cz) * (0.65f + 0.35f * abs(sx)) * 0.075f
            val se = 1f + 0.07f * (sx * sx * cz * cz)
            val x = sx * w * se * cap
            val z = (cz * d * se - glute) * cap
            floatArrayOf(x, y, z, uf * 1.4f, 1f - t)
        })
    }

    /**
     * Smooth organically contoured muscle-capsule limb (rounded hemisphere joints at top & bottom,
     * natural upper bulge for quad/bicep/calf, slight distal taper toward knee/ankle/wrist).
     */
    fun buildAnatomyLimbData(slices: Int = 22, stacks: Int = 14): FloatArray {
        return emitParametricGrid(stacks, slices, closedU = true, flipWinding = true, eval = { vf, uf ->
            val phi = (1f - vf) * PI_F
            val y = cos(phi) * 0.5f
            val t = (y + 0.5f).coerceIn(0f, 1f)
            // Rounded capsule end-caps that tuck seamlessly into adjacent joints
            val endCap = when {
                t < 0.14f -> sqrt(max(0.0001f, 1f - ((0.14f - t) / 0.14f).pow(2f)))
                t > 0.86f -> sqrt(max(0.0001f, 1f - ((t - 0.86f) / 0.14f).pow(2f)))
                else -> 1f
            }
            val th = uf * TWO_PI_F
            val sx = sin(th)
            val cz = cos(th)

            // Taper slightly narrower at bottom (ankle/wrist), fuller upper-mid muscle belly
            val taper = 0.37f + 0.10f * smoothstep(0.08f, 0.85f, t)
            val muscleBelly = gaussian(t, 0.62f, 0.22f) * 0.055f
            val frontQuad = gaussian(t, 0.58f, 0.22f) * max(0f, cz) * 0.032f
            val backCalf = gaussian(t, 0.64f, 0.20f) * max(0f, -cz) * 0.025f
            // Subtle tactical fabric crease near middle
            val crease = sin(t * PI_F * 5f) * 0.008f * endCap

            val rx = (taper + muscleBelly + crease) * endCap
            val rz = (taper * 1.03f + muscleBelly * 0.9f + crease) * endCap
            val x = sx * rx
            val z = cz * rz + (frontQuad - backCalf) * endCap
            floatArrayOf(x, y, z, uf, 1f - t)
        })
    }

    /**
     * Sculpted high-resolution tactical combat boot with ankle shaft, angled instep,
     * rounded toe cap, and thick lugged outsole & heel. Fits roughly in [-0.5, 0.5]^3 (+Z = toe).
     */
    fun buildCombatBootData(slices: Int = 22, stacks: Int = 14): FloatArray {
        return emitParametricGrid(stacks, slices, closedU = true, flipWinding = true, eval = { vf, uf ->
            val phi = (1f - vf) * PI_F
            val y = cos(phi) * 0.5f // -0.5 sole bottom, +0.5 ankle top
            val t = (y + 0.5f).coerceIn(0f, 1f)
            val cap = sin(phi).pow(0.28f)
            val th = uf * TWO_PI_F
            val sx = sin(th)
            val cz = cos(th)

            // Sole flare near bottom, slim ankle cuff near top
            val isSole = 1f - smoothstep(0.16f, 0.26f, t)
            val width = (0.44f - 0.10f * smoothstep(0.32f, 0.92f, t) + isSole * 0.045f)
            // Toe stretches forward (+Z) near bottom, pulls back at ankle (+Y)
            val toeExtend = 0.50f - 0.25f * smoothstep(0.20f, 0.62f, t)
            val heelBack = 0.44f - 0.12f * smoothstep(0.24f, 0.78f, t)
            val zCenter = (toeExtend - heelBack) * 0.5f
            val zRadius = (toeExtend + heelBack) * 0.5f + isSole * 0.03f

            // Subtle rounded toe box narrowing at front tip
            val toeNarrow = if (cz > 0.2f) 1f - 0.16f * ((cz - 0.2f) / 0.8f).pow(2f) else 1f
            // Subtle ankle curve back at heel
            val zFinal = (zCenter + cz * zRadius) * cap
            val xFinal = sx * width * toeNarrow * cap
            floatArrayOf(xFinal, y, zFinal, uf, 1f - t)
        })
    }

    /**
     * Curved wrap-around ballistic visor / goggles shield hugging the face & helmet contour.
     */
    fun buildCurvedVisorData(slices: Int = 20, stacks: Int = 6): FloatArray {
        val list = ArrayList<Float>(stacks * slices * 12 * 8)
        val arcHalf = 0.88f // radians (~50 deg left/right wrap)
        val thick = 0.08f

        fun pt(vf: Float, uf: Float, outer: Boolean): FloatArray {
            val ang = (uf - 0.5f) * 2f * arcHalf
            val y = (vf - 0.5f)
            // Slight nose-bridge arch cutout at bottom center
            val noseArch = if (vf < 0.35f) gaussian(uf, 0.5f, 0.14f) * (1f - vf / 0.35f) * 0.24f else 0f
            val r = (if (outer) 0.52f else 0.52f - thick) * (1f - 0.08f * y * y)
            val x = sin(ang) * r
            val z = (cos(ang) * r - 0.28f)
            val sgn = if (outer) 1f else -1f
            val nx = sgn * sin(ang)
            val ny = sgn * y * 0.18f
            val nz = sgn * cos(ang)
            val len = max(1e-5f, sqrt(nx * nx + ny * ny + nz * nz))
            return floatArrayOf(x, y + noseArch, z, nx / len, ny / len, nz / len, uf, 1f - vf)
        }

        fun push(p: FloatArray) {
            for (k in 0 until 8) list.add(p[k])
        }

        for (s in 0 until stacks) {
            val v0 = s.toFloat() / stacks; val v1 = (s + 1).toFloat() / stacks
            for (j in 0 until slices) {
                val u0 = j.toFloat() / slices; val u1 = (j + 1).toFloat() / slices
                val o00 = pt(v0, u0, true); val o10 = pt(v0, u1, true)
                val o11 = pt(v1, u1, true); val o01 = pt(v1, u0, true)
                push(o00); push(o10); push(o11)
                push(o00); push(o11); push(o01)

                val i00 = pt(v0, u0, false); val i10 = pt(v0, u1, false)
                val i11 = pt(v1, u1, false); val i01 = pt(v1, u0, false)
                push(i00); push(i11); push(i10)
                push(i00); push(i01); push(i11)
            }
        }
        return list.toFloatArray()
    }

    /**
     * Sculpted gloved tactical hand (palm + knuckle ridge + curled gripping fingers).
     */
    fun buildGlovedHandData(slices: Int = 18, stacks: Int = 10): FloatArray {
        return emitParametricGrid(stacks, slices, closedU = true, flipWinding = true, eval = { vf, uf ->
            val phi = (1f - vf) * PI_F
            val y = cos(phi) * 0.5f
            val t = (y + 0.5f).coerceIn(0f, 1f)
            val cap = sin(phi).pow(0.45f)
            val th = uf * TWO_PI_F
            val sx = sin(th)
            val cz = cos(th)

            // Wider across knuckles (t ~ 0.45), slimmer at wrist (t ~ 0.9) and fingertips (t ~ 0.1)
            val w = 0.44f + 0.08f * gaussian(t, 0.48f, 0.24f) - 0.12f * smoothstep(0.75f, 1.0f, t)
            val d = 0.30f + 0.07f * gaussian(t, 0.42f, 0.25f)
            // Subtle armored knuckle ridge on back (+Z)
            val knuckle = gaussian(t, 0.50f, 0.10f) * max(0f, cz) * 0.06f
            val x = sx * w * cap
            val z = (cz * d + knuckle) * cap
            floatArrayOf(x, y, z, uf, 1f - t)
        })
    }

    /**
     * High-resolution anatomically sculpted human head with smooth finite-difference normals,
     * brow ridge, recessed eye sockets, nose bridge & tip, cheekbones, tapered jawline & chin.
     */
    fun buildSculptedHeadData(slices: Int = 32, stacks: Int = 22): FloatArray {
        return emitParametricGrid(stacks, slices, closedU = true, flipWinding = false, eval = { vf, uf ->
            val phi = vf * PI_F // 0 top, PI bottom
            val th = uf * TWO_PI_F // 0 is +Z (face front)
            val y = cos(phi) * 0.5f
            val r = sin(phi)
            val st = sin(th)
            val ct = cos(th)

            var x = r * st * 0.425f
            var z = r * ct * 0.475f

            // Slight cranium fullness at upper back (-Z)
            if (y > 0.06f && ct < 0f) {
                z -= gaussian(y, 0.20f, 0.16f) * (-ct) * 0.04f
            }
            // Cheekbone prominence (zygomatic arch)
            if (ct > 0.1f) {
                val cheek = gaussian(y, -0.02f, 0.10f) * gaussian(abs(st), 0.58f, 0.24f) * ct
                x += (if (st >= 0f) 1f else -1f) * cheek * 0.026f
                z += cheek * 0.024f
            }
            // Tapered realistic jawline & chin below y = 0.04
            if (y < 0.04f) {
                val jawT = ((0.04f - y) / 0.54f).coerceIn(0f, 1f)
                x *= 1f - 0.36f * jawT.pow(1.15f)
                if (ct > 0f) {
                    z *= 1f - 0.12f * jawT
                    // Defined chin projection
                    val chin = gaussian(y, -0.34f, 0.11f) * gaussian(st, 0f, 0.28f) * ct
                    z += chin * 0.062f
                } else {
                    // Clean taper under occiput toward neck
                    z *= 1f - 0.30f * jawT
                }
            }
            // Prominent brow ridge (supraorbital)
            if (ct > 0.3f) {
                val brow = gaussian(y, 0.145f, 0.055f) * gaussian(st, 0f, 0.55f) * ct
                z += brow * 0.032f
                // Subtle recessed eye sockets beneath brow
                val socket = gaussian(y, 0.055f, 0.058f) * gaussian(abs(st), 0.34f, 0.17f) * ct
                z -= socket * 0.028f
                // Sculpted nose bridge & tip
                val nose = gaussian(y, -0.025f, 0.105f) * gaussian(st, 0f, 0.17f) * ct
                val noseTip = gaussian(y, -0.095f, 0.048f) * gaussian(st, 0f, 0.13f) * ct
                z += nose * 0.048f + noseTip * 0.038f
                // Subtle mouth/mask muzzle mound
                val mouth = gaussian(y, -0.215f, 0.075f) * gaussian(st, 0f, 0.32f) * ct
                z += mouth * 0.024f
            }

            // Cylindrical-frontal UV projection that cleanly maps face/mask texture on front (+Z)
            val frontBlend = smoothstep(-0.08f, 0.18f, z)
            val uFront = (0.5f + x * 1.12f).coerceIn(0.04f, 0.96f)
            val vFront = (0.48f - y * 0.98f).coerceIn(0.04f, 0.96f)
            val u = mix(0.04f, uFront, frontBlend)
            val v = mix(0.04f, vFront, frontBlend)

            floatArrayOf(x, y, z, u, v)
        })
    }

    /**
     * Smooth high-cut Ops-Core FAST ballistic helmet with dual-wall thickness,
     * curved ear cutouts (for ComTac headset), rear nape drop, and smooth normals.
     */
    fun buildFastHelmetData(slices: Int = 32, stacks: Int = 10): FloatArray {
        val list = ArrayList<Float>(stacks * slices * 12 * 8 + slices * 6 * 8)

        fun rimY(theta: Float): Float {
            val cz = cos(theta)
            val ax = abs(sin(theta))
            val earCut = ax.pow(2.2f) * 0.18f
            val napeDrop = if (cz < 0f) (-cz).pow(1.4f) * 0.31f else 0f
            val frontBrow = if (cz > 0f) cz.pow(2f) * 0.04f else 0f
            return (-0.04f + earCut - napeDrop + frontBrow).coerceIn(-0.36f, 0.17f)
        }

        fun shellPos(stackFrac: Float, theta: Float, inner: Boolean): FloatArray {
            val bottomY = rimY(theta)
            val topY = if (inner) 0.445f else 0.50f
            val y = bottomY + (topY - bottomY) * stackFrac
            val phi = (1f - stackFrac) * (PI_F * 0.515f)
            val radScale = if (inner) 0.885f else 1.0f
            val flare = if (!inner && stackFrac < 0.22f) (1f - stackFrac / 0.22f) * 0.022f else 0f
            val r = (sin(phi) * 0.50f + flare) * radScale
            val x = r * sin(theta) * 0.94f
            val z = r * cos(theta) * 1.05f - (1f - stackFrac) * 0.022f
            return floatArrayOf(x, y, z)
        }

        fun shellVert(sf: Float, th: Float, inner: Boolean, u: Float, v: Float): FloatArray {
            val epsS = 0.015f
            val epsT = 0.02f
            val p = shellPos(sf, th, inner)
            val ps0 = shellPos(max(0f, sf - epsS), th, inner)
            val ps1 = shellPos(min(1f, sf + epsS), th, inner)
            val pt0 = shellPos(sf, th - epsT, inner)
            val pt1 = shellPos(sf, th + epsT, inner)
            val dtx = pt1[0] - pt0[0]; val dty = pt1[1] - pt0[1]; val dtz = pt1[2] - pt0[2]
            val dsx = ps1[0] - ps0[0]; val dsy = ps1[1] - ps0[1]; val dsz = ps1[2] - ps0[2]
            var nx = dty * dsz - dtz * dsy
            var ny = dtz * dsx - dtx * dsz
            var nz = dtx * dsy - dty * dsx
            val len = sqrt(nx * nx + ny * ny + nz * nz)
            if (len < 1e-6f) {
                nx = 0f; ny = 1f; nz = 0f
            } else {
                nx /= len; ny /= len; nz /= len
            }
            if (inner) {
                nx = -nx; ny = -ny; nz = -nz
            }
            return floatArrayOf(p[0], p[1], p[2], nx, ny, nz, u, v)
        }

        fun push(p: FloatArray) {
            for (k in 0 until 8) list.add(p[k])
        }

        for (s in 0 until stacks) {
            val f0 = s.toFloat() / stacks; val f1 = (s + 1).toFloat() / stacks
            for (j in 0 until slices) {
                val th0 = (TWO_PI_F * j) / slices; val th1 = (TWO_PI_F * (j + 1)) / slices
                val u0 = j.toFloat() / slices; val u1 = (j + 1).toFloat() / slices
                val o00 = shellVert(f0, th0, false, u0, f0)
                val o10 = shellVert(f1, th0, false, u0, f1)
                val o11 = shellVert(f1, th1, false, u1, f1)
                val o01 = shellVert(f0, th1, false, u1, f0)
                push(o00); push(o01); push(o11)
                push(o00); push(o11); push(o10)

                val i00 = shellVert(f0, th0, true, u0, f0)
                val i10 = shellVert(f1, th0, true, u0, f1)
                val i11 = shellVert(f1, th1, true, u1, f1)
                val i01 = shellVert(f0, th1, true, u1, f0)
                push(i00); push(i11); push(i10)
                push(i00); push(i10); push(i01)
            }
        }
        // Bottom rim seal
        for (j in 0 until slices) {
            val th0 = (TWO_PI_F * j) / slices; val th1 = (TWO_PI_F * (j + 1)) / slices
            val o0 = shellPos(0f, th0, false); val o1 = shellPos(0f, th1, false)
            val i0 = shellPos(0f, th0, true); val i1 = shellPos(0f, th1, true)
            fun rimV(p: FloatArray, u: Float, v: Float) = floatArrayOf(p[0], p[1], p[2], 0f, -1f, 0f, u, v)
            push(rimV(o0, 0.2f, 0.2f)); push(rimV(i0, 0.2f, 0.8f)); push(rimV(i1, 0.8f, 0.8f))
            push(rimV(o0, 0.2f, 0.2f)); push(rimV(i1, 0.8f, 0.8f)); push(rimV(o1, 0.8f, 0.2f))
        }
        return list.toFloatArray()
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun gaussian(x: Float, center: Float, width: Float): Float {
        val d = (x - center) / max(1e-4f, width)
        return kotlin.math.exp(-d * d)
    }

    private fun mix(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
