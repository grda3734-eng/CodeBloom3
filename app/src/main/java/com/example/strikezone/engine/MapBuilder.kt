package com.example.strikezone.engine

import com.example.strikezone.model.ColliderBox
import com.example.strikezone.model.WorldBounds
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

data class OpeningSpec(
    val start: Float,
    val end: Float,
    val bottomY: Float,
    val topY: Float
)

class MapStructureBuilder {
    val boxes = mutableListOf<MapBoxSpec>()
    val cylinders = mutableListOf<MapCylSpec>()
    val props = mutableListOf<MapPropSpec>()
    val colliders = mutableListOf<ColliderBox>()

    fun addBox(
        w: Float,
        h: Float,
        d: Float,
        x: Float,
        yBottom: Float,
        z: Float,
        mat: MatTag,
        collide: Boolean = true,
        shape: MapShape = MapShape.BOX
    ) {
        boxes.add(
            MapBoxSpec(
                cx = x,
                cy = yBottom + h * 0.5f,
                cz = z,
                w = w,
                h = h,
                d = d,
                mat = mat,
                shape = shape
            )
        )
        if (collide) {
            colliders.add(
                ColliderBox(
                    minX = x - w * 0.5f,
                    maxX = x + w * 0.5f,
                    minY = yBottom,
                    maxY = yBottom + h,
                    minZ = z - d * 0.5f,
                    maxZ = z + d * 0.5f
                )
            )
        }
    }

    fun addRotatedBox(
        w: Float,
        h: Float,
        d: Float,
        cx: Float,
        cy: Float,
        cz: Float,
        mat: MatTag,
        rotX: Float = 0f,
        rotY: Float = 0f,
        rotZ: Float = 0f,
        shape: MapShape = MapShape.BOX
    ) {
        boxes.add(MapBoxSpec(cx, cy, cz, w, h, d, mat, rotX, rotY, rotZ, shape))
    }

    fun addCylinder(
        radius: Float,
        height: Float,
        cx: Float,
        cy: Float,
        cz: Float,
        mat: MatTag,
        rotX: Float = 0f,
        rotY: Float = 0f,
        rotZ: Float = 0f
    ) {
        cylinders.add(MapCylSpec(cx, cy, cz, radius, height, mat, rotX, rotY, rotZ))
    }

    fun addWallWithOpenings(
        axis: Char,
        fixedCoord: Float,
        spanStart: Float,
        spanEnd: Float,
        yBottom: Float,
        height: Float,
        thickness: Float,
        openings: List<OpeningSpec>,
        mat: MatTag,
        trimMat: MatTag? = null,
        addGlassInWindows: Boolean = false
    ) {
        val sorted = openings.sortedBy { it.start }
        var cursor = spanStart

        fun emitSegment(s0: Float, s1: Float, segY: Float, segH: Float) {
            val len = s1 - s0
            if (len < 0.05f || segH < 0.05f) return
            val mid = (s0 + s1) * 0.5f
            if (axis == 'z') {
                addBox(thickness, segH, len, fixedCoord, segY, mid, mat, true)
            } else {
                addBox(len, segH, thickness, mid, segY, fixedCoord, mat, true)
            }
        }

        for (op in sorted) {
            if (op.start > cursor) emitSegment(cursor, op.start, yBottom, height)
            if (op.bottomY > yBottom) emitSegment(op.start, op.end, yBottom, op.bottomY - yBottom)
            val wallTop = yBottom + height
            if (op.topY < wallTop) emitSegment(op.start, op.end, op.topY, wallTop - op.topY)

            val opLen = op.end - op.start
            val opMid = (op.start + op.end) * 0.5f
            val isWindow = op.bottomY > yBottom + 0.35f
            if (trimMat != null) {
                val fThick = thickness + 0.08f
                if (axis == 'z') {
                    addBox(fThick, 0.08f, opLen + 0.12f, fixedCoord, op.topY - 0.04f, opMid, trimMat, false)
                    addBox(fThick, 0.07f, 0.07f, fixedCoord, op.bottomY, op.start + 0.03f, trimMat, false)
                    addBox(fThick, 0.07f, 0.07f, fixedCoord, op.bottomY, op.end - 0.03f, trimMat, false)
                    if (isWindow) {
                        addBox(fThick + 0.06f, 0.09f, opLen + 0.16f, fixedCoord, op.bottomY - 0.04f, opMid, trimMat, false)
                        addBox(fThick, op.topY - op.bottomY, 0.06f, fixedCoord, op.bottomY, op.start + 0.03f, trimMat, false)
                        addBox(fThick, op.topY - op.bottomY, 0.06f, fixedCoord, op.bottomY, op.end - 0.03f, trimMat, false)
                    } else {
                        addBox(fThick, op.topY - op.bottomY, 0.07f, fixedCoord, op.bottomY, op.start + 0.03f, trimMat, false)
                        addBox(fThick, op.topY - op.bottomY, 0.07f, fixedCoord, op.bottomY, op.end - 0.03f, trimMat, false)
                    }
                } else {
                    addBox(opLen + 0.12f, 0.08f, fThick, opMid, op.topY - 0.04f, fixedCoord, trimMat, false)
                    if (isWindow) {
                        addBox(opLen + 0.16f, 0.09f, fThick + 0.06f, opMid, op.bottomY - 0.04f, fixedCoord, trimMat, false)
                        addBox(0.06f, op.topY - op.bottomY, fThick, op.start + 0.03f, op.bottomY, fixedCoord, trimMat, false)
                        addBox(0.06f, op.topY - op.bottomY, fThick, op.end - 0.03f, op.bottomY, fixedCoord, trimMat, false)
                    } else {
                        addBox(0.07f, op.topY - op.bottomY, fThick, op.start + 0.03f, op.bottomY, fixedCoord, trimMat, false)
                        addBox(0.07f, op.topY - op.bottomY, fThick, op.end - 0.03f, op.bottomY, fixedCoord, trimMat, false)
                    }
                }
            }
            if (addGlassInWindows && isWindow) {
                val paneH = op.topY - op.bottomY - 0.08f
                if (axis == 'z') {
                    addBox(0.03f, paneH, opLen - 0.08f, fixedCoord, op.bottomY + 0.04f, opMid, MatTag.WINDOW, false)
                } else {
                    addBox(opLen - 0.08f, paneH, 0.03f, opMid, op.bottomY + 0.04f, fixedCoord, MatTag.WINDOW, false)
                }
            }
            cursor = max(cursor, op.end)
        }
        if (cursor < spanEnd) emitSegment(cursor, spanEnd, yBottom, height)
    }

    fun addRamp(
        w: Float,
        h: Float,
        d: Float,
        x: Float,
        yBottom: Float,
        z: Float,
        axis: Char,
        slope: Int,
        mat: MatTag,
        trimMat: MatTag? = null
    ) {
        val steps = 14
        val stepH = h / steps
        for (i in 0 until steps) {
            val t = (i + 0.5f) / steps
            val fillH = (i + 1) * stepH
            if (axis == 'z') {
                val sz = z - d * 0.5f + (if (slope == 1) t else 1f - t) * d
                addBox(w, fillH, d / steps + 0.03f, x, yBottom, sz, mat, false)
            } else {
                val sx = x - w * 0.5f + (if (slope == 1) t else 1f - t) * w
                addBox(w / steps + 0.03f, fillH, d, sx, yBottom, z, mat, false)
            }
        }
        if (trimMat != null) {
            if (axis == 'z') {
                for (ox in floatArrayOf(-w * 0.5f + 0.06f, w * 0.5f - 0.06f)) {
                    addBox(0.1f, h * 0.45f + 0.35f, 0.14f, x + ox, yBottom, z - d * 0.5f + 0.1f, trimMat, false)
                    addBox(0.1f, h * 0.45f + 0.35f, 0.14f, x + ox, yBottom, z + d * 0.5f - 0.1f, trimMat, false)
                }
            } else {
                for (oz in floatArrayOf(-d * 0.5f + 0.06f, d * 0.5f - 0.06f)) {
                    addBox(0.14f, h * 0.45f + 0.35f, 0.1f, x - w * 0.5f + 0.1f, yBottom, z + oz, trimMat, false)
                    addBox(0.14f, h * 0.45f + 0.35f, 0.1f, x + w * 0.5f - 0.1f, yBottom, z + oz, trimMat, false)
                }
            }
        }
        colliders.add(
            ColliderBox(
                minX = x - w * 0.5f,
                maxX = x + w * 0.5f,
                minY = yBottom,
                maxY = yBottom + h,
                minZ = z - d * 0.5f,
                maxZ = z + d * 0.5f,
                isRamp = true,
                rampAxis = axis,
                rampSlope = slope.toFloat(),
                hollowUnder = false
            )
        )
    }

    fun addRailing(
        axis: Char,
        fixedCoord: Float,
        spanStart: Float,
        spanEnd: Float,
        yBottom: Float,
        height: Float,
        mat: MatTag
    ) {
        val len = spanEnd - spanStart
        val mid = (spanStart + spanEnd) * 0.5f
        val posts = max(2, (len / 1.6f).roundToInt() + 1)
        if (axis == 'x') {
            addBox(len, 0.09f, 0.1f, mid, yBottom + height - 0.09f, fixedCoord, mat, false)
            addBox(len, 0.06f, 0.06f, mid, yBottom + height * 0.48f, fixedCoord, mat, false)
            for (i in 0 until posts) {
                val px = spanStart + (i.toFloat() / (posts - 1)) * len
                addBox(0.08f, height, 0.08f, px, yBottom, fixedCoord, mat, false)
            }
            colliders.add(ColliderBox(spanStart, spanEnd, yBottom, yBottom + height, fixedCoord - 0.08f, fixedCoord + 0.08f, blocksMovement = true, blocksBullets = false))
            colliders.add(ColliderBox(spanStart, spanEnd, yBottom + height - 0.09f, yBottom + height, fixedCoord - 0.05f, fixedCoord + 0.05f, blocksMovement = false, blocksBullets = true))
            colliders.add(ColliderBox(spanStart, spanEnd, yBottom + height * 0.48f, yBottom + height * 0.48f + 0.06f, fixedCoord - 0.03f, fixedCoord + 0.03f, blocksMovement = false, blocksBullets = true))
        } else {
            addBox(0.1f, 0.09f, len, fixedCoord, yBottom + height - 0.09f, mid, mat, false)
            addBox(0.06f, 0.06f, len, fixedCoord, yBottom + height * 0.48f, mid, mat, false)
            for (i in 0 until posts) {
                val pz = spanStart + (i.toFloat() / (posts - 1)) * len
                addBox(0.08f, height, 0.08f, fixedCoord, yBottom, pz, mat, false)
            }
            colliders.add(ColliderBox(fixedCoord - 0.08f, fixedCoord + 0.08f, yBottom, yBottom + height, spanStart, spanEnd, blocksMovement = true, blocksBullets = false))
            colliders.add(ColliderBox(fixedCoord - 0.05f, fixedCoord + 0.05f, yBottom + height - 0.09f, yBottom + height, spanStart, spanEnd, blocksMovement = false, blocksBullets = true))
            colliders.add(ColliderBox(fixedCoord - 0.03f, fixedCoord + 0.03f, yBottom + height * 0.48f, yBottom + height * 0.48f + 0.06f, spanStart, spanEnd, blocksMovement = false, blocksBullets = true))
        }
    }

    fun addCylinderCollider(
        cx: Float,
        cz: Float,
        radius: Float,
        minY: Float,
        maxY: Float,
        blocksMovement: Boolean = true,
        blocksBullets: Boolean = true
    ) {
        colliders.add(
            ColliderBox(
                minX = cx - radius,
                maxX = cx + radius,
                minY = minY,
                maxY = maxY,
                minZ = cz - radius,
                maxZ = cz + radius,
                isCylinder = true,
                cx = cx,
                cz = cz,
                radius = radius,
                blocksMovement = blocksMovement,
                blocksBullets = blocksBullets
            )
        )
    }

    fun addObbCollider(
        cx: Float,
        cz: Float,
        rotY: Float,
        halfX: Float,
        halfZ: Float,
        minY: Float,
        maxY: Float,
        blocksMovement: Boolean = true,
        blocksBullets: Boolean = true
    ) {
        val cosY = cos(rotY)
        val sinY = sin(rotY)
        val cAbs = abs(cosY)
        val sAbs = abs(sinY)
        val ex = halfX * cAbs + halfZ * sAbs
        val ez = halfX * sAbs + halfZ * cAbs
        colliders.add(
            ColliderBox(
                minX = cx - ex,
                maxX = cx + ex,
                minY = minY,
                maxY = maxY,
                minZ = cz - ez,
                maxZ = cz + ez,
                rotY = rotY,
                cx = cx,
                cz = cz,
                halfW = halfX,
                halfD = halfZ,
                cosY = cosY,
                sinY = sinY,
                blocksMovement = blocksMovement,
                blocksBullets = blocksBullets
            )
        )
    }

    private fun addVehicleLocalCollider(
        x: Float,
        z: Float,
        rotY: Float,
        lx: Float,
        lz: Float,
        halfW: Float,
        halfD: Float,
        minY: Float,
        maxY: Float,
        blocksMovement: Boolean = true,
        blocksBullets: Boolean = true
    ) {
        val cosY = cos(rotY)
        val sinY = sin(rotY)
        val wx = x + lx * cosY + lz * sinY
        val wz = z - lx * sinY + lz * cosY
        addObbCollider(wx, wz, rotY, halfW, halfD, minY, maxY, blocksMovement, blocksBullets)
    }

    fun addDetailedBarrel(
        bx: Float,
        by: Float,
        bz: Float,
        mat: MatTag,
        collide: Boolean = true,
        woodBarrel: Boolean = false
    ) {
        val kind = if (woodBarrel) MapPropKind.WOOD_BARREL else MapPropKind.OIL_BARREL
        props.add(MapPropSpec(kind = kind, x = bx, y = by, z = bz))
        if (collide) {
            val radius = if (woodBarrel) 0.445f else 0.41f
            addCylinderCollider(bx, bz, radius, by, by + 1.15f)
        }
    }

    fun addDetailedCrate(
        cx: Float,
        cy: Float,
        cz: Float,
        w: Float,
        h: Float,
        d: Float,
        rotY: Float = 0f,
        collide: Boolean = true
    ) {
        props.add(
            MapPropSpec(
                kind = MapPropKind.WOOD_CRATE,
                x = cx,
                y = cy,
                z = cz,
                rotY = rotY,
                scaleX = w,
                scaleY = h,
                scaleZ = d
            )
        )
        if (collide) {
            if (rotY == 0f) {
                colliders.add(ColliderBox(cx - w * 0.5f, cx + w * 0.5f, cy, cy + h, cz - d * 0.5f, cz + d * 0.5f))
            } else {
                addObbCollider(cx, cz, rotY, w * 0.5f, d * 0.5f, cy, cy + h)
            }
        }
    }

    fun addJerseyBarrier(cx: Float, cy: Float, cz: Float, length: Float, axis: Char) {
        val rotY = if (axis == 'x') 0f else (PI / 2.0).toFloat()
        val targetHeight = 1.12f
        val targetDepth = 0.74f
        props.add(
            MapPropSpec(
                kind = MapPropKind.CONCRETE_BARRIER,
                x = cx,
                y = cy,
                z = cz,
                rotY = rotY,
                scaleX = length / 2.154f,
                scaleY = targetHeight / 0.921f,
                scaleZ = targetDepth / 0.609f
            )
        )
        if (axis == 'x') {
            colliders.add(ColliderBox(cx - length * 0.5f, cx + length * 0.5f, cy, cy + targetHeight, cz - targetDepth * 0.5f, cz + targetDepth * 0.5f))
        } else {
            colliders.add(ColliderBox(cx - targetDepth * 0.5f, cx + targetDepth * 0.5f, cy, cy + targetHeight, cz - length * 0.5f, cz + length * 0.5f))
        }
    }

    fun addSandbagWall(cx: Float, cy: Float, cz: Float, length: Float, axis: Char) {
        val rows = 3
        val bagH = 0.28f
        val cols = max(2, (length / 0.72f).toInt())
        val step = length / cols
        for (r in 0 until rows) {
            val y = cy + r * bagH
            for (c in 0 until cols) {
                val off = -length * 0.5f + (c + 0.5f) * step
                val stagger = if (r % 2 == 1) 0.06f else -0.04f
                if (axis == 'x') {
                    addBox(step * 0.94f, bagH * 0.96f, 0.58f - r * 0.06f, cx + off, y, cz + stagger, MatTag.SANDBAG, false)
                } else {
                    addBox(0.58f - r * 0.06f, bagH * 0.96f, step * 0.94f, cx + stagger, y, cz + off, MatTag.SANDBAG, false)
                }
            }
        }
        if (axis == 'x') {
            colliders.add(ColliderBox(cx - length * 0.5f, cx + length * 0.5f, cy, cy + rows * bagH, cz - 0.34f, cz + 0.34f))
        } else {
            colliders.add(ColliderBox(cx - 0.34f, cx + 0.34f, cy, cy + rows * bagH, cz - length * 0.5f, cz + length * 0.5f))
        }
    }

    fun addLightPole(x: Float, z: Float, rotY: Float = 0f, scale: Float = 1f) {
        props.add(
            MapPropSpec(
                kind = MapPropKind.STREET_LAMP,
                x = x,
                y = 0f,
                z = z,
                rotY = rotY,
                scaleX = scale,
                scaleY = scale,
                scaleZ = scale
            )
        )
        val r = 0.20f * scale
        colliders.add(ColliderBox(x - r, x + r, 0f, 5.8f * scale, z - r, z + r))
    }

    fun addWoodPalletStack(
        x: Float,
        y: Float,
        z: Float,
        count: Int = 1,
        rotY: Float = 0f,
        scale: Float = 1f,
        collide: Boolean = true
    ) {
        val palletH = 0.169f * scale
        val layers = count.coerceIn(1, 6)
        for (i in 0 until layers) {
            // Subtle organic yaw offset per stacked pallet so stacks feel hand-placed
            val jitter = if (i == 0) 0f else ((i % 2) * 2 - 1) * 0.055f * (1f + (i / 2) * 0.25f)
            props.add(
                MapPropSpec(
                    kind = MapPropKind.WOOD_PALLET,
                    x = x,
                    y = y + i * palletH,
                    z = z,
                    rotY = rotY + jitter,
                    scaleX = scale,
                    scaleY = scale,
                    scaleZ = scale
                )
            )
        }
        if (collide) {
            val half = 0.65f * scale
            addVehicleLocalCollider(x, z, rotY, 0f, 0f, half, half, y, y + layers * palletH)
        }
    }

    fun addAcUnit(cx: Float, yBottom: Float, cz: Float, rotY: Float = 0f) {
        addRotatedBox(1.45f, 0.95f, 1.05f, cx, yBottom + 0.475f, cz, MatTag.AC_UNIT, 0f, rotY, 0f)
        addRotatedBox(1.52f, 0.08f, 1.12f, cx, yBottom + 0.98f, cz, MatTag.STEEL, 0f, rotY, 0f)
    }

    fun createPerimeterWalls(bounds: WorldBounds, height: Float, mat: MatTag) {
        val t = 1.6f
        val w = bounds.maxX - bounds.minX + t * 2f
        val d = bounds.maxZ - bounds.minZ + t * 2f
        addBox(w, height, t, (bounds.minX + bounds.maxX) * 0.5f, 0f, bounds.minZ - t * 0.5f, mat)
        addBox(w, height, t, (bounds.minX + bounds.maxX) * 0.5f, 0f, bounds.maxZ + t * 0.5f, mat)
        addBox(t, height, d, bounds.minX - t * 0.5f, 0f, (bounds.minZ + bounds.maxZ) * 0.5f, mat)
        addBox(t, height, d, bounds.maxX + t * 0.5f, 0f, (bounds.minZ + bounds.maxZ) * 0.5f, mat)
    }

    private fun emitVehicleBox(
        x: Float,
        z: Float,
        rotY: Float,
        lx: Float,
        ly: Float,
        lz: Float,
        w: Float,
        h: Float,
        d: Float,
        mat: MatTag,
        localRotX: Float = 0f,
        localRotY: Float = 0f,
        localRotZ: Float = 0f,
        shape: MapShape = MapShape.BOX
    ) {
        val wx = x + lx * cos(rotY) + lz * sin(rotY)
        val wz = z - lx * sin(rotY) + lz * cos(rotY)
        addRotatedBox(w, h, d, wx, ly, wz, mat, localRotX, rotY + localRotY, localRotZ, shape)
    }

    private fun emitVehicleWheel(
        x: Float,
        z: Float,
        rotY: Float,
        lx: Float,
        lz: Float,
        radius: Float,
        width: Float
    ) {
        val px = x + lx * cos(rotY) + lz * sin(rotY)
        val pz = z - lx * sin(rotY) + lz * cos(rotY)
        val halfPi = (PI / 2.0).toFloat()
        addCylinder(radius, width, px, radius, pz, MatTag.TIRE_BLACK, 0f, rotY, halfPi)
        addCylinder(radius * 0.62f, width + 0.025f, px, radius, pz, MatTag.WHEEL_RIM, 0f, rotY, halfPi)
        addCylinder(radius * 0.22f, width + 0.045f, px, radius, pz, MatTag.CHROME, 0f, rotY, halfPi)
    }

    fun addSchoolBus(x: Float, z: Float, rotY: Float) {
        props.add(
            MapPropSpec(
                kind = MapPropKind.BUS,
                x = x,
                y = 0f,
                z = z,
                rotY = rotY,
                scaleX = 0.96f,
                scaleY = 0.90f,
                scaleZ = 0.88f
            )
        )
        addVehicleLocalCollider(x, z, rotY, 0f, 0f, 1.23f, 4.92f, 0f, 2.73f)
    }

    fun addSportCar(x: Float, z: Float, rotY: Float, blue: Boolean) {
        props.add(
            MapPropSpec(
                kind = if (blue) MapPropKind.SPORT_CAR_BLUE else MapPropKind.SPORT_CAR_RED,
                x = x,
                y = 0f,
                z = z,
                rotY = rotY
            )
        )
        addVehicleLocalCollider(x, z, rotY, 0f, 0f, 0.98f, 2.19f, 0f, 0.86f)
        addVehicleLocalCollider(x, z, rotY, 0f, -0.14f, 0.84f, 1.08f, 0.86f, 1.38f)
    }

    fun addAttackChopper(
        x: Float,
        z: Float,
        rotY: Float,
        y: Float = 0f,
        scale: Float = 0.72f,
        collide: Boolean = true,
        helipad: Boolean = true
    ) {
        if (helipad) {
            val padSize = 8.4f * scale
            val padY = y + 0.02f
            addRotatedBox(padSize, 0.04f, padSize, x, padY, z, MatTag.CONCRETE_WALL, 0f, rotY, 0f)
            // High-visibility gold border bars and "H" marking flush on the landing pad
            val edge = padSize * 0.45f
            val thick = 0.22f * scale
            emitVehicleBox(x, z, rotY, 0f, padY + 0.025f, edge, padSize * 0.92f, 0.02f, thick, MatTag.STRIPE_GOLD)
            emitVehicleBox(x, z, rotY, 0f, padY + 0.025f, -edge, padSize * 0.92f, 0.02f, thick, MatTag.STRIPE_GOLD)
            emitVehicleBox(x, z, rotY, edge, padY + 0.025f, 0f, thick, 0.02f, padSize * 0.92f, MatTag.STRIPE_GOLD)
            emitVehicleBox(x, z, rotY, -edge, padY + 0.025f, 0f, thick, 0.02f, padSize * 0.92f, MatTag.STRIPE_GOLD)
            val hSpan = 1.15f * scale
            emitVehicleBox(x, z, rotY, -hSpan, padY + 0.025f, 0f, thick * 1.4f, 0.02f, 3.0f * scale, MatTag.STRIPE_GOLD)
            emitVehicleBox(x, z, rotY, hSpan, padY + 0.025f, 0f, thick * 1.4f, 0.02f, 3.0f * scale, MatTag.STRIPE_GOLD)
            emitVehicleBox(x, z, rotY, 0f, padY + 0.025f, 0f, hSpan * 2.0f, 0.02f, thick * 1.4f, MatTag.STRIPE_GOLD)
        }
        val baseY = if (helipad) y + 0.04f else y
        props.add(
            MapPropSpec(
                kind = MapPropKind.ATTACK_CHOPPER,
                x = x,
                y = baseY,
                z = z,
                rotY = rotY,
                scaleX = scale,
                scaleY = scale,
                scaleZ = scale
            )
        )
        if (collide) {
            // Tight fuselage + stub missile wing colliders (rotor blades remain non-solid overhead)
            addVehicleLocalCollider(x, z, rotY, 0f, 0.95f * scale, 1.02f * scale, 2.65f * scale, baseY, baseY + 2.35f * scale)
            addVehicleLocalCollider(x, z, rotY, 0f, 0.45f * scale, 1.62f * scale, 0.90f * scale, baseY + 0.55f * scale, baseY + 1.55f * scale)
            addVehicleLocalCollider(x, z, rotY, 0f, -3.10f * scale, 0.42f * scale, 2.25f * scale, baseY + 0.95f * scale, baseY + 2.05f * scale)
        }
    }

    fun addCargoContainer(
        cx: Float,
        cy: Float,
        cz: Float,
        axis: Char,
        kind: MapPropKind,
        collide: Boolean = true,
        length: Float = 8.6f,
        height: Float = 3.05f,
        width: Float = 3.1f
    ) {
        val rotY = if (axis == 'z') (PI / 2.0).toFloat() else 0f
        props.add(
            MapPropSpec(
                kind = kind,
                x = cx,
                y = cy,
                z = cz,
                rotY = rotY,
                scaleX = length / 6.516f,
                scaleY = height / 2.817f,
                scaleZ = width / 2.787f
            )
        )
        if (collide) {
            if (axis == 'z') {
                colliders.add(ColliderBox(cx - width * 0.5f, cx + width * 0.5f, cy, cy + height, cz - length * 0.5f, cz + length * 0.5f))
            } else {
                colliders.add(ColliderBox(cx - length * 0.5f, cx + length * 0.5f, cy, cy + height, cz - width * 0.5f, cz + width * 0.5f))
            }
        }
    }

    fun addMilitaryTruck(x: Float, z: Float, rotY: Float, colorMat: MatTag = MatTag.MILITARY_GREEN) {
        emitVehicleBox(x, z, rotY, 0f, 0.48f, 0f, 2.46f, 0.34f, 6.55f, MatTag.STEEL)
        emitVehicleBox(x, z, rotY, 0f, 0.62f, 3.32f, 2.48f, 0.36f, 0.24f, MatTag.STEEL)
        emitVehicleBox(x, z, rotY, 0f, 1.24f, 1.92f, 2.34f, 1.22f, 2.05f, colorMat)
        emitVehicleBox(x, z, rotY, 0f, 1.88f, 1.55f, 2.32f, 0.42f, 1.45f, colorMat)
        emitVehicleBox(x, z, rotY, 0f, 1.78f, 2.45f, 2.08f, 0.56f, 0.42f, MatTag.GLASS_DARK, 0f, 0f, 0f, MapShape.WEDGE)
        emitVehicleBox(x, z, rotY, 0f, 1.24f, 2.86f, 2.18f, 0.64f, 1.02f, colorMat)
        emitVehicleBox(x, z, rotY, 0f, 1.18f, 3.38f, 1.36f, 0.5f, 0.08f, MatTag.CAR_GRILLE)
        emitVehicleBox(x, z, rotY, -0.84f, 1.15f, 3.38f, 0.28f, 0.22f, 0.08f, MatTag.HEADLIGHT)
        emitVehicleBox(x, z, rotY, 0.84f, 1.15f, 3.38f, 0.28f, 0.22f, 0.08f, MatTag.HEADLIGHT)
        emitVehicleBox(x, z, rotY, -1.24f, 1.95f, 1.05f, 0.14f, 1.45f, 0.14f, MatTag.CHROME)
        emitVehicleBox(x, z, rotY, -1.3f, 1.68f, 2.15f, 0.12f, 0.32f, 0.16f, MatTag.STEEL)
        emitVehicleBox(x, z, rotY, 1.3f, 1.68f, 2.15f, 0.12f, 0.32f, 0.16f, MatTag.STEEL)
        emitVehicleBox(x, z, rotY, 0f, 1.12f, -1.25f, 2.48f, 0.88f, 4.05f, colorMat)
        emitVehicleBox(x, z, rotY, 0f, 1.98f, -1.25f, 2.38f, 0.92f, 3.92f, MatTag.CANVAS_OLIVE)
        emitVehicleBox(x, z, rotY, -0.92f, 0.85f, -3.28f, 0.32f, 0.18f, 0.08f, MatTag.TAILLIGHT)
        emitVehicleBox(x, z, rotY, 0.92f, 0.85f, -3.28f, 0.32f, 0.18f, 0.08f, MatTag.TAILLIGHT)
        for (wz in floatArrayOf(-2.25f, -0.55f, 2.05f)) {
            for (wx in floatArrayOf(-1.15f, 1.15f)) {
                emitVehicleWheel(x, z, rotY, wx, wz, 0.48f, 0.38f)
            }
        }
        addVehicleLocalCollider(x, z, rotY, 0f, -1.25f, 1.24f, 2.04f, 0f, 2.44f)
        addVehicleLocalCollider(x, z, rotY, 0f, 1.65f, 1.18f, 0.88f, 0f, 2.12f)
        addVehicleLocalCollider(x, z, rotY, 0f, 2.94f, 1.12f, 0.48f, 0f, 1.58f)
    }

    fun addSedan(x: Float, z: Float, rotY: Float, mat: MatTag) {
        val pi = PI.toFloat()
        emitVehicleBox(x, z, rotY, 0f, 0.56f, 0f, 1.92f, 0.54f, 4.38f, mat)
        emitVehicleBox(x, z, rotY, 0f, 0.28f, 0f, 1.88f, 0.16f, 4.28f, MatTag.STEEL)
        emitVehicleBox(x, z, rotY, 0f, 0.9f, 1.48f, 1.78f, 0.18f, 1.35f, mat, 0f, 0f, 0f, MapShape.WEDGE)
        emitVehicleBox(x, z, rotY, 0f, 0.9f, -1.62f, 1.76f, 0.16f, 1.05f, mat, 0f, pi, 0f, MapShape.WEDGE)
        emitVehicleBox(x, z, rotY, 0f, 1.42f, -0.18f, 1.54f, 0.12f, 1.32f, mat)
        emitVehicleBox(x, z, rotY, 0f, 1.14f, 0.72f, 1.56f, 0.54f, 0.58f, MatTag.GLASS_DARK, 0f, 0f, 0f, MapShape.WEDGE)
        emitVehicleBox(x, z, rotY, 0f, 1.14f, -1.04f, 1.54f, 0.54f, 0.54f, MatTag.GLASS_DARK, 0f, pi, 0f, MapShape.WEDGE)
        emitVehicleBox(x, z, rotY, 0f, 1.16f, -0.18f, 1.58f, 0.44f, 1.28f, MatTag.GLASS_DARK)
        emitVehicleBox(x, z, rotY, 0f, 1.18f, -0.18f, 1.62f, 0.48f, 0.14f, mat)
        emitVehicleBox(x, z, rotY, 0f, 0.36f, 2.22f, 1.94f, 0.22f, 0.18f, MatTag.CHROME)
        emitVehicleBox(x, z, rotY, 0f, 0.36f, -2.22f, 1.94f, 0.22f, 0.18f, MatTag.CHROME)
        emitVehicleBox(x, z, rotY, 0f, 0.64f, 2.2f, 0.96f, 0.26f, 0.06f, MatTag.CAR_GRILLE)
        emitVehicleBox(x, z, rotY, -0.7f, 0.66f, 2.2f, 0.34f, 0.2f, 0.06f, MatTag.HEADLIGHT)
        emitVehicleBox(x, z, rotY, 0.7f, 0.66f, 2.2f, 0.34f, 0.2f, 0.06f, MatTag.HEADLIGHT)
        emitVehicleBox(x, z, rotY, -0.68f, 0.68f, -2.2f, 0.38f, 0.18f, 0.06f, MatTag.TAILLIGHT)
        emitVehicleBox(x, z, rotY, 0.68f, 0.68f, -2.2f, 0.38f, 0.18f, 0.06f, MatTag.TAILLIGHT)
        emitVehicleBox(x, z, rotY, -0.96f, 0.96f, 0.45f, 0.16f, 0.11f, 0.12f, mat)
        emitVehicleBox(x, z, rotY, 0.96f, 0.96f, 0.45f, 0.16f, 0.11f, 0.12f, mat)
        emitVehicleBox(x, z, rotY, 0.58f, 0.24f, -2.28f, 0.1f, 0.1f, 0.22f, MatTag.CHROME)
        for (wz in floatArrayOf(-1.35f, 1.35f)) {
            for (wx in floatArrayOf(-0.88f, 0.88f)) {
                emitVehicleWheel(x, z, rotY, wx, wz, 0.34f, 0.24f)
            }
        }
        addVehicleLocalCollider(x, z, rotY, 0f, 0f, 0.96f, 2.22f, 0f, 0.88f)
        addVehicleLocalCollider(x, z, rotY, 0f, -0.18f, 0.8f, 1.05f, 0.88f, 1.48f)
    }

    fun addForklift(x: Float, z: Float, rotY: Float) {
        val pi = PI.toFloat()
        emitVehicleBox(x, z, rotY, 0f, 0.56f, -0.1f, 1.36f, 0.72f, 2.05f, MatTag.CONTAINER_YELLOW)
        emitVehicleBox(x, z, rotY, 0f, 0.92f, -0.82f, 1.3f, 0.48f, 0.75f, MatTag.CONTAINER_YELLOW, 0f, pi, 0f, MapShape.WEDGE)
        emitVehicleBox(x, z, rotY, -0.54f, 1.52f, -0.45f, 0.09f, 1.25f, 0.09f, MatTag.STEEL)
        emitVehicleBox(x, z, rotY, 0.54f, 1.52f, -0.45f, 0.09f, 1.25f, 0.09f, MatTag.STEEL)
        emitVehicleBox(x, z, rotY, -0.54f, 1.52f, 0.58f, 0.09f, 1.25f, 0.09f, MatTag.STEEL)
        emitVehicleBox(x, z, rotY, 0.54f, 1.52f, 0.58f, 0.09f, 1.25f, 0.09f, MatTag.STEEL)
        emitVehicleBox(x, z, rotY, 0f, 2.16f, 0.06f, 1.2f, 0.08f, 1.22f, MatTag.STEEL)
        emitVehicleBox(x, z, rotY, 0f, 2.27f, -0.35f, 0.16f, 0.14f, 0.16f, MatTag.HEADLIGHT)
        emitVehicleBox(x, z, rotY, 0f, 1.1f, -0.15f, 0.52f, 0.42f, 0.48f, MatTag.TIRE_BLACK)
        emitVehicleBox(x, z, rotY, -0.42f, 1.35f, 1.15f, 0.16f, 2.45f, 0.18f, MatTag.STEEL)
        emitVehicleBox(x, z, rotY, 0.42f, 1.35f, 1.15f, 0.16f, 2.45f, 0.18f, MatTag.STEEL)
        emitVehicleBox(x, z, rotY, -0.32f, 0.28f, 1.65f, 0.12f, 0.07f, 1.1f, MatTag.CHROME)
        emitVehicleBox(x, z, rotY, 0.32f, 0.28f, 1.65f, 0.12f, 0.07f, 1.1f, MatTag.CHROME)
        emitVehicleBox(x, z, rotY, 0f, 0.65f, 1.72f, 0.92f, 0.68f, 0.92f, MatTag.WOOD_CRATE)
        for (wz in floatArrayOf(-0.68f, 0.62f)) {
            for (wx in floatArrayOf(-0.64f, 0.64f)) {
                emitVehicleWheel(x, z, rotY, wx, wz, 0.32f, 0.24f)
            }
        }
        addVehicleLocalCollider(x, z, rotY, 0f, -0.1f, 0.69f, 1.04f, 0f, 2.22f)
        addVehicleLocalCollider(x, z, rotY, 0f, 1.15f, 0.5f, 0.14f, 0f, 2.45f)
        addVehicleLocalCollider(x, z, rotY, 0f, 1.72f, 0.48f, 0.48f, 0f, 1.02f)
    }

    fun addHumvee(x: Float, z: Float, rotY: Float, desertTan: Boolean) {
        val pi = PI.toFloat()
        val mat = if (desertTan) MatTag.SANDSTONE else MatTag.MILITARY_GREEN
        emitVehicleBox(x, z, rotY, 0f, 0.78f, 0f, 2.24f, 0.72f, 4.65f, mat)
        emitVehicleBox(x, z, rotY, 0f, 1.22f, 1.52f, 2.02f, 0.22f, 1.55f, mat, 0f, 0f, 0f, MapShape.WEDGE)
        emitVehicleBox(x, z, rotY, 0f, 0.82f, 2.38f, 2.18f, 0.42f, 0.2f, MatTag.STEEL)
        emitVehicleBox(x, z, rotY, 0f, 0.98f, 2.34f, 1.24f, 0.36f, 0.06f, MatTag.CAR_GRILLE)
        emitVehicleBox(x, z, rotY, -0.82f, 0.96f, 2.34f, 0.26f, 0.2f, 0.06f, MatTag.HEADLIGHT)
        emitVehicleBox(x, z, rotY, 0.82f, 0.96f, 2.34f, 0.26f, 0.2f, 0.06f, MatTag.HEADLIGHT)
        emitVehicleBox(x, z, rotY, 0f, 1.66f, -0.25f, 1.98f, 0.26f, 2.15f, mat)
        emitVehicleBox(x, z, rotY, 0f, 1.44f, 0.76f, 1.88f, 0.48f, 0.42f, MatTag.GLASS_DARK, 0f, 0f, 0f, MapShape.WEDGE)
        emitVehicleBox(x, z, rotY, 0f, 1.42f, -0.35f, 1.96f, 0.46f, 1.95f, MatTag.GLASS_DARK)
        emitVehicleBox(x, z, rotY, 0f, 1.42f, -0.35f, 2.02f, 0.5f, 0.16f, mat)
        emitVehicleBox(x, z, rotY, 0f, 1.38f, -1.78f, 1.98f, 0.54f, 1.08f, mat, 0f, pi, 0f, MapShape.WEDGE)
        val tx = x - sin(rotY) * 0.2f
        val tz = z - cos(rotY) * 0.2f
        addCylinder(0.46f, 0.22f, tx, 1.88f, tz, MatTag.STEEL)
        emitVehicleBox(x, z, rotY, -0.88f, 0.88f, -2.34f, 0.28f, 0.18f, 0.06f, MatTag.TAILLIGHT)
        emitVehicleBox(x, z, rotY, 0.88f, 0.88f, -2.34f, 0.28f, 0.18f, 0.06f, MatTag.TAILLIGHT)
        for (wz in floatArrayOf(-1.52f, 1.52f)) {
            for (wx in floatArrayOf(-1.05f, 1.05f)) {
                emitVehicleWheel(x, z, rotY, wx, wz, 0.45f, 0.36f)
            }
        }
        addVehicleLocalCollider(x, z, rotY, 0f, 0f, 1.14f, 2.36f, 0f, 1.16f)
        addVehicleLocalCollider(x, z, rotY, 0f, -0.45f, 1.02f, 1.48f, 1.16f, 1.98f)
    }
}
