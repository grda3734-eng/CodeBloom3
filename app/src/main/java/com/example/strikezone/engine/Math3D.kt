package com.example.strikezone.engine

import com.example.strikezone.model.ColliderBox
import com.example.strikezone.model.WorldBounds
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

class Vec3(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {
    fun set(nx: Float, ny: Float, nz: Float): Vec3 {
        x = nx
        y = ny
        z = nz
        return this
    }

    fun copyFrom(o: Vec3): Vec3 {
        x = o.x
        y = o.y
        z = o.z
        return this
    }

    fun clone(): Vec3 = Vec3(x, y, z)

    fun addScaled(dir: Vec3, scale: Float): Vec3 {
        x += dir.x * scale
        y += dir.y * scale
        z += dir.z * scale
        return this
    }

    fun length(): Float = sqrt(x * x + y * y + z * z)

    fun lengthSq(): Float = x * x + y * y + z * z

    fun normalize(): Vec3 {
        val l = length()
        if (l > 1e-6f) {
            x /= l
            y /= l
            z /= l
        }
        return this
    }

    fun distanceTo(o: Vec3): Float {
        val dx = x - o.x
        val dy = y - o.y
        val dz = z - o.z
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    fun distanceToSquared(o: Vec3): Float {
        val dx = x - o.x
        val dy = y - o.y
        val dz = z - o.z
        return dx * dx + dy * dy + dz * dz
    }
}

private fun isPointInsideColliderXZ(x: Float, z: Float, c: ColliderBox, pad: Float = 0f): Boolean {
    if (x < c.minX - pad || x > c.maxX + pad || z < c.minZ - pad || z > c.maxZ + pad) return false
    if (c.isCylinder) {
        val dx = x - c.cx
        val dz = z - c.cz
        val r = c.radius + pad
        return dx * dx + dz * dz <= r * r
    }
    if (c.rotY != 0f) {
        val dx = x - c.cx
        val dz = z - c.cz
        val lx = dx * c.cosY - dz * c.sinY
        val lz = dx * c.sinY + dz * c.cosY
        return abs(lx) <= c.halfW + pad && abs(lz) <= c.halfD + pad
    }
    return true
}

private fun pushOutHorizontal(pos: Vec3, radius: Float, c: ColliderBox) {
    if (c.isCylinder) {
        val dx = pos.x - c.cx
        val dz = pos.z - c.cz
        val minDist = radius + c.radius
        val distSq = dx * dx + dz * dz
        if (distSq < minDist * minDist) {
            if (distSq > 1e-6f) {
                val dist = sqrt(distSq)
                val scale = minDist / dist
                pos.x = c.cx + dx * scale
                pos.z = c.cz + dz * scale
            } else {
                pos.x = c.cx + minDist
            }
        }
        return
    }

    if (c.rotY != 0f) {
        val relX = pos.x - c.cx
        val relZ = pos.z - c.cz
        var lx = relX * c.cosY - relZ * c.sinY
        var lz = relX * c.sinY + relZ * c.cosY

        val closestX = Math3D.clamp(lx, -c.halfW, c.halfW)
        val closestZ = Math3D.clamp(lz, -c.halfD, c.halfD)
        val dlx = lx - closestX
        val dlz = lz - closestZ
        val distSq = dlx * dlx + dlz * dlz

        if (distSq < radius * radius) {
            if (distSq > 1e-5f) {
                val dist = sqrt(distSq)
                val push = radius - dist
                lx += (dlx / dist) * push
                lz += (dlz / dist) * push
            } else {
                val penLeft = abs(lx + c.halfW)
                val penRight = abs(c.halfW - lx)
                val penFront = abs(lz + c.halfD)
                val penBack = abs(c.halfD - lz)
                val minPen = min(min(penLeft, penRight), min(penFront, penBack))
                when (minPen) {
                    penLeft -> lx = -c.halfW - radius
                    penRight -> lx = c.halfW + radius
                    penFront -> lz = -c.halfD - radius
                    else -> lz = c.halfD + radius
                }
            }
            pos.x = c.cx + lx * c.cosY + lz * c.sinY
            pos.z = c.cz - lx * c.sinY + lz * c.cosY
        }
        return
    }

    val closestX = Math3D.clamp(pos.x, c.minX, c.maxX)
    val closestZ = Math3D.clamp(pos.z, c.minZ, c.maxZ)
    val dx = pos.x - closestX
    val dz = pos.z - closestZ
    val distSq = dx * dx + dz * dz

    if (distSq < radius * radius) {
        if (distSq > 1e-5f) {
            val dist = sqrt(distSq)
            val push = radius - dist
            pos.x += (dx / dist) * push
            pos.z += (dz / dist) * push
        } else {
            val penLeft = abs(pos.x - c.minX)
            val penRight = abs(c.maxX - pos.x)
            val penFront = abs(pos.z - c.minZ)
            val penBack = abs(c.maxZ - pos.z)
            val minPen = min(min(penLeft, penRight), min(penFront, penBack))
            when (minPen) {
                penLeft -> pos.x = c.minX - radius
                penRight -> pos.x = c.maxX + radius
                penFront -> pos.z = c.minZ - radius
                else -> pos.z = c.maxZ + radius
            }
        }
    }
}

private fun raycastRampWedge(
    ox: Float,
    oy: Float,
    oz: Float,
    dx: Float,
    dy: Float,
    dz: Float,
    minDist: Float,
    maxDist: Float,
    c: ColliderBox,
    outNormal: Vec3?
): Float {
    var tmin = minDist
    var tmax = maxDist
    var nx = 0f
    var ny = 1f
    var nz = 0f

    if (abs(dx) < 1e-6f) {
        if (ox < c.minX || ox > c.maxX) return -1f
    } else {
        val inv = 1f / dx
        var t1 = (c.minX - ox) * inv
        var t2 = (c.maxX - ox) * inv
        var s = -1f
        if (t1 > t2) {
            val tmp = t1
            t1 = t2
            t2 = tmp
            s = 1f
        }
        if (t1 > tmin) {
            tmin = t1
            nx = s
            ny = 0f
            nz = 0f
        }
        tmax = min(tmax, t2)
        if (tmin > tmax) return -1f
    }

    if (abs(dy) < 1e-6f) {
        if (oy < c.minY || oy > c.maxY) return -1f
    } else {
        val inv = 1f / dy
        var t1 = (c.minY - oy) * inv
        var t2 = (c.maxY - oy) * inv
        var s = -1f
        if (t1 > t2) {
            val tmp = t1
            t1 = t2
            t2 = tmp
            s = 1f
        }
        if (t1 > tmin) {
            tmin = t1
            nx = 0f
            ny = s
            nz = 0f
        }
        tmax = min(tmax, t2)
        if (tmin > tmax) return -1f
    }

    if (abs(dz) < 1e-6f) {
        if (oz < c.minZ || oz > c.maxZ) return -1f
    } else {
        val inv = 1f / dz
        var t1 = (c.minZ - oz) * inv
        var t2 = (c.maxZ - oz) * inv
        var s = -1f
        if (t1 > t2) {
            val tmp = t1
            t1 = t2
            t2 = tmp
            s = 1f
        }
        if (t1 > tmin) {
            tmin = t1
            nx = 0f
            ny = 0f
            nz = s
        }
        tmax = min(tmax, t2)
        if (tmin > tmax) return -1f
    }

    val k: Float
    val f0: Float
    val df: Float
    val snx: Float
    val snz: Float
    if (c.rampAxis == 'x') {
        val span = max(1e-4f, c.maxX - c.minX)
        k = ((c.maxY - c.minY) / span) * c.rampSlope
        val base = if (c.rampSlope == 1f) c.minX else c.maxX
        f0 = oy - c.minY - k * (ox - base)
        df = dy - k * dx
        snx = -k
        snz = 0f
    } else {
        val span = max(1e-4f, c.maxZ - c.minZ)
        k = ((c.maxY - c.minY) / span) * c.rampSlope
        val base = if (c.rampSlope == 1f) c.minZ else c.maxZ
        f0 = oy - c.minY - k * (oz - base)
        df = dy - k * dz
        snx = 0f
        snz = -k
    }

    if (abs(df) < 1e-6f) {
        if (f0 > 0f) return -1f
    } else {
        val tSlope = -f0 / df
        if (df < 0f) {
            if (tSlope > tmin) {
                tmin = tSlope
                val nLen = sqrt(snx * snx + 1f + snz * snz)
                nx = snx / nLen
                ny = 1f / nLen
                nz = snz / nLen
            }
        } else {
            tmax = min(tmax, tSlope)
        }
        if (tmin > tmax) return -1f
    }

    if (tmin < minDist || tmin > maxDist) return -1f
    outNormal?.set(nx, ny, nz)
    return tmin
}

object Math3D {
    private const val PI_F = PI.toFloat()
    private const val TWO_PI_F = (2.0 * PI).toFloat()

    fun clamp(v: Float, lo: Float, hi: Float): Float = if (v < lo) lo else if (v > hi) hi else v

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun damp(a: Float, b: Float, lambda: Float, dt: Float): Float =
        lerp(a, b, 1f - exp(-lambda * dt))

    fun lerpAngle(a: Float, b: Float, t: Float): Float {
        var diff = ((b - a + PI_F) % TWO_PI_F) - PI_F
        if (diff < -PI_F) diff += TWO_PI_F
        return a + diff * t
    }

    fun rotateYXZ(
        vx: Float,
        vy: Float,
        vz: Float,
        pitch: Float,
        yaw: Float,
        roll: Float,
        out: Vec3
    ) {
        val cz = cos(roll)
        val sz = sin(roll)
        val x1 = vx * cz - vy * sz
        val y1 = vx * sz + vy * cz
        val z1 = vz

        val cx = cos(pitch)
        val sx = sin(pitch)
        val x2 = x1
        val y2 = y1 * cx - z1 * sx
        val z2 = y1 * sx + z1 * cx

        val cy = cos(yaw)
        val sy = sin(yaw)
        out.x = x2 * cy + z2 * sy
        out.y = y2
        out.z = -x2 * sy + z2 * cy
    }

    fun resolveCircleMovement(
        pos: Vec3,
        radius: Float,
        bodyHeight: Float,
        colliders: List<ColliderBox>,
        bounds: WorldBounds
    ): Float {
        var groundY = 0f
        pos.x = clamp(pos.x, bounds.minX + radius, bounds.maxX - radius)
        pos.z = clamp(pos.z, bounds.minZ + radius, bounds.maxZ - radius)
        val stepTolerance = 0.56f

        for (pass in 0 until 2) {
            for (i in colliders.indices) {
                val c = colliders[i]
                if (!c.blocksMovement) continue
                if (pos.x + radius <= c.minX || pos.x - radius >= c.maxX) continue
                if (pos.z + radius <= c.minZ || pos.z - radius >= c.maxZ) continue

                if (c.isRamp) {
                    var t = if (c.rampAxis == 'z') {
                        (pos.z - c.minZ) / max(0.001f, c.maxZ - c.minZ)
                    } else {
                        (pos.x - c.minX) / max(0.001f, c.maxX - c.minX)
                    }
                    t = clamp(if (c.rampSlope == 1f) t else 1f - t, 0f, 1f)
                    val rampY = c.minY + t * (c.maxY - c.minY)
                    if (pos.y >= rampY - 0.72f && pos.y <= c.maxY + 0.35f) {
                        if (rampY > groundY) groundY = rampY
                        continue
                    }
                    if (!c.hollowUnder && pos.y + bodyHeight > c.minY && pos.y < rampY - 0.72f) {
                        pushOutHorizontal(pos, radius, c)
                    }
                    continue
                }

                if (pos.y >= c.maxY - stepTolerance && pos.y <= c.maxY + 0.35f) {
                    if (isPointInsideColliderXZ(pos.x, pos.z, c, radius * 0.45f)) {
                        if (c.maxY > groundY) groundY = c.maxY
                        continue
                    }
                }

                if (pos.y >= c.maxY || pos.y + bodyHeight <= c.minY) continue
                pushOutHorizontal(pos, radius, c)
            }
        }
        return groundY
    }

    fun hasLineOfSight(from: Vec3, to: Vec3, colliders: List<ColliderBox>): Boolean {
        val dx = to.x - from.x
        val dy = to.y - from.y
        val dz = to.z - from.z
        val dist = sqrt(dx * dx + dy * dy + dz * dz)
        if (dist < 1e-4f) return true
        val inv = 1f / dist
        val hitDist = raycastWorld(
            from.x, from.y, from.z,
            dx * inv, dy * inv, dz * inv,
            0.02f, dist - 0.02f, colliders, null
        )
        return hitDist < 0f
    }

    fun raycastWorld(
        ox: Float,
        oy: Float,
        oz: Float,
        dx: Float,
        dy: Float,
        dz: Float,
        minDist: Float,
        maxDist: Float,
        colliders: List<ColliderBox>,
        outNormal: Vec3?
    ): Float {
        var bestDist = maxDist
        var hitAny = false
        var bestNx = 0f
        var bestNy = 1f
        var bestNz = 0f

        for (i in colliders.indices) {
            val c = colliders[i]
            if (!c.blocksBullets) continue

            val broad = raycastAABB(
                ox, oy, oz, dx, dy, dz, minDist, bestDist,
                c.minX, c.maxX, c.minY, c.maxY, c.minZ, c.maxZ, outNormal
            )
            if (broad < minDist || broad > bestDist) continue

            if (!c.isCylinder && !c.isRamp && c.rotY == 0f) {
                bestDist = broad
                hitAny = true
                if (outNormal != null) {
                    bestNx = outNormal.x
                    bestNy = outNormal.y
                    bestNz = outNormal.z
                }
                continue
            }

            if (c.isCylinder) {
                val d = raycastCylinder(
                    ox, oy, oz, dx, dy, dz, minDist, bestDist,
                    c.cx, c.cz, c.radius, c.minY, c.maxY, outNormal
                )
                if (d >= minDist && d <= bestDist) {
                    bestDist = d
                    hitAny = true
                    if (outNormal != null) {
                        bestNx = outNormal.x
                        bestNy = outNormal.y
                        bestNz = outNormal.z
                    }
                }
                continue
            }

            if (c.rotY != 0f) {
                val relOx = ox - c.cx
                val relOz = oz - c.cz
                val lox = relOx * c.cosY - relOz * c.sinY
                val loz = relOx * c.sinY + relOz * c.cosY
                val ldx = dx * c.cosY - dz * c.sinY
                val ldz = dx * c.sinY + dz * c.cosY

                val d = raycastAABB(
                    lox, oy, loz, ldx, dy, ldz, minDist, bestDist,
                    -c.halfW, c.halfW, c.minY, c.maxY, -c.halfD, c.halfD, outNormal
                )
                if (d >= minDist && d <= bestDist) {
                    bestDist = d
                    hitAny = true
                    if (outNormal != null) {
                        val lnx = outNormal.x
                        val lny = outNormal.y
                        val lnz = outNormal.z
                        bestNx = lnx * c.cosY + lnz * c.sinY
                        bestNy = lny
                        bestNz = -lnx * c.sinY + lnz * c.cosY
                    }
                }
                continue
            }

            if (c.isRamp) {
                val d = raycastRampWedge(ox, oy, oz, dx, dy, dz, minDist, bestDist, c, outNormal)
                if (d >= minDist && d <= bestDist) {
                    bestDist = d
                    hitAny = true
                    if (outNormal != null) {
                        bestNx = outNormal.x
                        bestNy = outNormal.y
                        bestNz = outNormal.z
                    }
                }
            }
        }

        if (!hitAny) return -1f
        outNormal?.set(bestNx, bestNy, bestNz)
        return bestDist
    }

    fun raycastCylinder(
        ox: Float,
        oy: Float,
        oz: Float,
        dx: Float,
        dy: Float,
        dz: Float,
        minDist: Float,
        maxDist: Float,
        cx: Float,
        cz: Float,
        radius: Float,
        minY: Float,
        maxY: Float,
        outNormal: Vec3?
    ): Float {
        var bestT = maxDist
        var hit = false
        var nx = 0f
        var ny = 1f
        var nz = 0f

        val rx = ox - cx
        val rz = oz - cz
        val a = dx * dx + dz * dz
        val b = rx * dx + rz * dz
        val cc = rx * rx + rz * rz - radius * radius

        if (a > 1e-8f) {
            val disc = b * b - a * cc
            if (disc >= 0f) {
                val sqrtD = sqrt(disc)
                val t0 = (-b - sqrtD) / a
                if (t0 >= minDist && t0 <= bestT) {
                    val hy = oy + t0 * dy
                    if (hy >= minY && hy <= maxY) {
                        bestT = t0
                        hit = true
                        val invR = if (radius > 1e-5f) 1f / radius else 1f
                        nx = (rx + t0 * dx) * invR
                        ny = 0f
                        nz = (rz + t0 * dz) * invR
                    }
                }
            }
        }

        if (abs(dy) > 1e-6f) {
            val tTop = (maxY - oy) / dy
            if (tTop >= minDist && tTop <= bestT) {
                val hx = rx + tTop * dx
                val hz = rz + tTop * dz
                if (hx * hx + hz * hz <= radius * radius) {
                    bestT = tTop
                    hit = true
                    nx = 0f
                    ny = 1f
                    nz = 0f
                }
            }
            val tBot = (minY - oy) / dy
            if (tBot >= minDist && tBot <= bestT) {
                val hx = rx + tBot * dx
                val hz = rz + tBot * dz
                if (hx * hx + hz * hz <= radius * radius) {
                    bestT = tBot
                    hit = true
                    nx = 0f
                    ny = -1f
                    nz = 0f
                }
            }
        }

        if (!hit) return -1f
        outNormal?.set(nx, ny, nz)
        return bestT
    }

    fun raycastEllipsoid(
        ox: Float,
        oy: Float,
        oz: Float,
        dx: Float,
        dy: Float,
        dz: Float,
        minDist: Float,
        maxDist: Float,
        cx: Float,
        cy: Float,
        cz: Float,
        rx: Float,
        ry: Float,
        rz: Float,
        outNormal: Vec3?
    ): Float {
        val px = (ox - cx) / rx
        val py = (oy - cy) / ry
        val pz = (oz - cz) / rz
        val vx = dx / rx
        val vy = dy / ry
        val vz = dz / rz

        val a = vx * vx + vy * vy + vz * vz
        if (a < 1e-8f) return -1f
        val b = px * vx + py * vy + pz * vz
        val c = px * px + py * py + pz * pz - 1f
        val disc = b * b - a * c
        if (disc < 0f) return -1f

        val sqrtD = sqrt(disc)
        var t = (-b - sqrtD) / a
        if (t < minDist) {
            t = (-b + sqrtD) / a
        }
        if (t < minDist || t > maxDist) return -1f

        if (outNormal != null) {
            val hx = (ox + dx * t - cx) / (rx * rx)
            val hy = (oy + dy * t - cy) / (ry * ry)
            val hz = (oz + dz * t - cz) / (rz * rz)
            outNormal.set(hx, hy, hz).normalize()
        }
        return t
    }

    fun raycastAABB(
        ox: Float,
        oy: Float,
        oz: Float,
        dx: Float,
        dy: Float,
        dz: Float,
        minDist: Float,
        maxDist: Float,
        minX: Float,
        maxX: Float,
        minY: Float,
        maxY: Float,
        minZ: Float,
        maxZ: Float,
        outNormal: Vec3?
    ): Float {
        var tmin = minDist
        var tmax = maxDist
        var hitAxis = 0
        var hitSign = 1f

        if (abs(dx) < 1e-6f) {
            if (ox < minX || ox > maxX) return -1f
        } else {
            val inv = 1f / dx
            var t1 = (minX - ox) * inv
            var t2 = (maxX - ox) * inv
            var s = -1f
            if (t1 > t2) {
                val tmp = t1
                t1 = t2
                t2 = tmp
                s = 1f
            }
            if (t1 > tmin) {
                tmin = t1
                hitAxis = 0
                hitSign = s
            }
            tmax = min(tmax, t2)
            if (tmin > tmax) return -1f
        }

        if (abs(dy) < 1e-6f) {
            if (oy < minY || oy > maxY) return -1f
        } else {
            val inv = 1f / dy
            var t1 = (minY - oy) * inv
            var t2 = (maxY - oy) * inv
            var s = -1f
            if (t1 > t2) {
                val tmp = t1
                t1 = t2
                t2 = tmp
                s = 1f
            }
            if (t1 > tmin) {
                tmin = t1
                hitAxis = 1
                hitSign = s
            }
            tmax = min(tmax, t2)
            if (tmin > tmax) return -1f
        }

        if (abs(dz) < 1e-6f) {
            if (oz < minZ || oz > maxZ) return -1f
        } else {
            val inv = 1f / dz
            var t1 = (minZ - oz) * inv
            var t2 = (maxZ - oz) * inv
            var s = -1f
            if (t1 > t2) {
                val tmp = t1
                t1 = t2
                t2 = tmp
                s = 1f
            }
            if (t1 > tmin) {
                tmin = t1
                hitAxis = 2
                hitSign = s
            }
            tmax = min(tmax, t2)
            if (tmin > tmax) return -1f
        }

        if (tmin < minDist || tmin > maxDist) return -1f
        outNormal?.set(
            if (hitAxis == 0) hitSign else 0f,
            if (hitAxis == 1) hitSign else 0f,
            if (hitAxis == 2) hitSign else 0f
        )
        return tmin
    }

    fun sampleSurfaceHeight(
        x: Float,
        z: Float,
        colliders: List<ColliderBox>,
        maxCeilingY: Float = 8f
    ): Float {
        var y = 0f
        for (i in colliders.indices) {
            val c = colliders[i]
            if (!c.blocksMovement) continue
            if (!isPointInsideColliderXZ(x, z, c)) continue
            if (c.isRamp) {
                var t = if (c.rampAxis == 'z') {
                    (z - c.minZ) / max(0.001f, c.maxZ - c.minZ)
                } else {
                    (x - c.minX) / max(0.001f, c.maxX - c.minX)
                }
                t = clamp(if (c.rampSlope == 1f) t else 1f - t, 0f, 1f)
                val ry = c.minY + t * (c.maxY - c.minY)
                if (ry <= maxCeilingY && ry > y) y = ry
                continue
            }
            if (c.maxY <= maxCeilingY && c.maxY > y) {
                y = c.maxY
            }
        }
        return y
    }

    fun hasOverheadCoverOrObstacle(
        x: Float,
        z: Float,
        colliders: List<ColliderBox>,
        radius: Float = 1.15f
    ): Boolean {
        for (i in colliders.indices) {
            val c = colliders[i]
            if (!c.blocksMovement) continue
            if (!isPointInsideColliderXZ(x, z, c, radius)) continue
            if (c.maxY > 0.65f) return true
        }
        return false
    }
}
