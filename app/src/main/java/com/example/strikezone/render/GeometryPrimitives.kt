package com.example.strikezone.render

import android.opengl.GLES30
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

enum class PrimitiveShape {
    CUBE,
    CHAMFER_CUBE,
    WEDGE,
    CYLINDER,
    OCTAHEDRON,
    SPHERE,
    QUAD,
    RING,
    BLADE_CLIP_POINT,
    BLADE_KATANA,
    TAPERED_LIMB,
    ARMOR_PLATE,
    TAC_HEAD,
    TAC_HELMET,
    SCULPTED_TORSO,
    PLATE_CARRIER,
    PELVIS,
    ANATOMY_LIMB,
    COMBAT_BOOT,
    CURVED_VISOR,
    GLOVED_HAND
}

class GlGeometry(
    val vaoId: Int,
    val vboId: Int,
    val vertexCount: Int
) {
    fun draw() {
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, vertexCount)
    }

    fun dispose() {
        val vaos = intArrayOf(vaoId)
        val vbos = intArrayOf(vboId)
        GLES30.glDeleteVertexArrays(1, vaos, 0)
        GLES30.glDeleteBuffers(1, vbos, 0)
    }
}

object Mat4 {
    fun identity(m: FloatArray) {
        Matrix.setIdentityM(m, 0)
    }

    fun copy(dst: FloatArray, src: FloatArray) {
        System.arraycopy(src, 0, dst, 0, 16)
    }

    fun makeTranslation(m: FloatArray, x: Float, y: Float, z: Float) {
        Matrix.setIdentityM(m, 0)
        m[12] = x
        m[13] = y
        m[14] = z
    }

    fun multiply(out: FloatArray, lhs: FloatArray, rhs: FloatArray, scratch: FloatArray) {
        Matrix.multiplyMM(scratch, 0, lhs, 0, rhs, 0)
        System.arraycopy(scratch, 0, out, 0, 16)
    }

    fun translate(m: FloatArray, x: Float, y: Float, z: Float) {
        Matrix.translateM(m, 0, x, y, z)
    }

    fun scale(m: FloatArray, sx: Float, sy: Float, sz: Float) {
        Matrix.scaleM(m, 0, sx, sy, sz)
    }

    fun rotateX(m: FloatArray, rad: Float, tmp: FloatArray, scratch: FloatArray) {
        if (rad == 0f) return
        val c = cos(rad)
        val s = sin(rad)
        identity(tmp)
        tmp[5] = c
        tmp[6] = s
        tmp[9] = -s
        tmp[10] = c
        multiply(m, m, tmp, scratch)
    }

    fun rotateY(m: FloatArray, rad: Float, tmp: FloatArray, scratch: FloatArray) {
        if (rad == 0f) return
        val c = cos(rad)
        val s = sin(rad)
        identity(tmp)
        tmp[0] = c
        tmp[2] = -s
        tmp[8] = s
        tmp[10] = c
        multiply(m, m, tmp, scratch)
    }

    fun rotateZ(m: FloatArray, rad: Float, tmp: FloatArray, scratch: FloatArray) {
        if (rad == 0f) return
        val c = cos(rad)
        val s = sin(rad)
        identity(tmp)
        tmp[0] = c
        tmp[1] = s
        tmp[4] = -s
        tmp[5] = c
        multiply(m, m, tmp, scratch)
    }

    fun applyEulerXYZ(m: FloatArray, rx: Float, ry: Float, rz: Float, tmp: FloatArray, scratch: FloatArray) {
        if (rx == 0f && ry == 0f && rz == 0f) return
        val cx = cos(rx); val sx = sin(rx)
        val cy = cos(ry); val sy = sin(ry)
        val cz = cos(rz); val sz = sin(rz)
        val ae = cx * cz
        val af = cx * sz
        val be = sx * cz
        val bf = sx * sz

        tmp[0] = cy * cz
        tmp[4] = -cy * sz
        tmp[8] = sy
        tmp[12] = 0f

        tmp[1] = af + be * sy
        tmp[5] = ae - bf * sy
        tmp[9] = -sx * cy
        tmp[13] = 0f

        tmp[2] = bf - ae * sy
        tmp[6] = be + af * sy
        tmp[10] = cx * cy
        tmp[14] = 0f

        tmp[3] = 0f
        tmp[7] = 0f
        tmp[11] = 0f
        tmp[15] = 1f

        multiply(m, m, tmp, scratch)
    }

    fun setCameraWorldYXZ(
        out: FloatArray,
        px: Float,
        py: Float,
        pz: Float,
        pitch: Float,
        yaw: Float,
        roll: Float
    ) {
        val cx = cos(pitch); val sx = sin(pitch)
        val cy = cos(yaw); val sy = sin(yaw)
        val cz = cos(roll); val sz = sin(roll)
        val ce = cx * cz
        val cf = cx * sz
        val de = sx * cz
        val df = sx * sz

        out[0] = cy * cz + sy * sx * sz
        out[4] = sy * sx * cz - cy * sz
        out[8] = sy * cx
        out[12] = px

        out[1] = cx * sz
        out[5] = cx * cz
        out[9] = -sx
        out[13] = py

        out[2] = cy * sx * sz - sy * cz
        out[6] = sy * sz + cy * sx * cz
        out[10] = cy * cx
        out[14] = pz

        out[3] = 0f
        out[7] = 0f
        out[11] = 0f
        out[15] = 1f
    }

    fun computeNormalMatrix3x3(out9: FloatArray, m16: FloatArray) {
        val a00 = m16[0]; val a01 = m16[4]; val a02 = m16[8]
        val a10 = m16[1]; val a11 = m16[5]; val a12 = m16[9]
        val a20 = m16[2]; val a21 = m16[6]; val a22 = m16[10]

        val c00 = a11 * a22 - a12 * a21
        val c01 = a12 * a20 - a10 * a22
        val c02 = a10 * a21 - a11 * a20

        val c10 = a02 * a21 - a01 * a22
        val c11 = a00 * a22 - a02 * a20
        val c12 = a01 * a20 - a00 * a21

        val c20 = a01 * a12 - a02 * a11
        val c21 = a02 * a10 - a00 * a12
        val c22 = a00 * a11 - a01 * a10

        val det = a00 * c00 + a01 * c01 + a02 * c02
        val invDet = if (abs(det) > 1e-10f) 1f / det else 1f

        // Column-major normal matrix = transpose(inverse(upper3x3))
        out9[0] = c00 * invDet; out9[1] = c01 * invDet; out9[2] = c02 * invDet
        out9[3] = c10 * invDet; out9[4] = c11 * invDet; out9[5] = c12 * invDet
        out9[6] = c20 * invDet; out9[7] = c21 * invDet; out9[8] = c22 * invDet
    }
}

object GeometryBuilders {
    fun uploadInterleaved(data: FloatArray): GlGeometry {
        val buf = ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        buf.put(data).position(0)

        val vao = IntArray(1)
        val vbo = IntArray(1)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glGenBuffers(1, vbo, 0)

        GLES30.glBindVertexArray(vao[0])
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, data.size * 4, buf, GLES30.GL_STATIC_DRAW)

        val stride = 8 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4)

        GLES30.glBindVertexArray(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        return GlGeometry(vao[0], vbo[0], data.size / 8)
    }

    fun buildUnitCubeData(): FloatArray {
        val d = FloatArray(36 * 8)
        var idx = 0
        fun v(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, vv: Float) {
            d[idx++] = x; d[idx++] = y; d[idx++] = z
            d[idx++] = nx; d[idx++] = ny; d[idx++] = nz
            d[idx++] = u; d[idx++] = vv
        }
        fun face(
            x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float, x3: Float, y3: Float, z3: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            v(x0, y0, z0, nx, ny, nz, 0f, 1f)
            v(x1, y1, z1, nx, ny, nz, 1f, 1f)
            v(x2, y2, z2, nx, ny, nz, 1f, 0f)
            v(x0, y0, z0, nx, ny, nz, 0f, 1f)
            v(x2, y2, z2, nx, ny, nz, 1f, 0f)
            v(x3, y3, z3, nx, ny, nz, 0f, 0f)
        }
        val h = 0.5f
        face(-h, -h, h, h, -h, h, h, h, h, -h, h, h, 0f, 0f, 1f)
        face(h, -h, -h, -h, -h, -h, -h, h, -h, h, h, -h, 0f, 0f, -1f)
        face(h, -h, h, h, -h, -h, h, h, -h, h, h, h, 1f, 0f, 0f)
        face(-h, -h, -h, -h, -h, h, -h, h, h, -h, h, -h, -1f, 0f, 0f)
        face(-h, h, h, h, h, h, h, h, -h, -h, h, -h, 0f, 1f, 0f)
        face(-h, -h, -h, h, -h, -h, h, -h, h, -h, -h, h, 0f, -1f, 0f)
        return d
    }

    fun buildUnitWedgeData(): FloatArray {
        val d = FloatArray(24 * 8)
        var idx = 0
        fun v(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, vv: Float) {
            d[idx++] = x; d[idx++] = y; d[idx++] = z
            d[idx++] = nx; d[idx++] = ny; d[idx++] = nz
            d[idx++] = u; d[idx++] = vv
        }
        fun quad(
            x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float, x3: Float, y3: Float, z3: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            v(x0, y0, z0, nx, ny, nz, 0f, 1f)
            v(x1, y1, z1, nx, ny, nz, 1f, 1f)
            v(x2, y2, z2, nx, ny, nz, 1f, 0f)
            v(x0, y0, z0, nx, ny, nz, 0f, 1f)
            v(x2, y2, z2, nx, ny, nz, 1f, 0f)
            v(x3, y3, z3, nx, ny, nz, 0f, 0f)
        }
        val h = 0.5f
        val sn = 0.70710677f
        quad(-h, -h, -h, h, -h, -h, h, -h, h, -h, -h, h, 0f, -1f, 0f)
        quad(h, -h, -h, -h, -h, -h, -h, h, -h, h, h, -h, 0f, 0f, -1f)
        quad(-h, -h, h, h, -h, h, h, h, -h, -h, h, -h, 0f, sn, sn)
        v(-h, -h, -h, -1f, 0f, 0f, 0f, 1f)
        v(-h, -h, h, -1f, 0f, 0f, 1f, 1f)
        v(-h, h, -h, -1f, 0f, 0f, 0f, 0f)
        v(h, -h, h, 1f, 0f, 0f, 0f, 1f)
        v(h, -h, -h, 1f, 0f, 0f, 1f, 1f)
        v(h, h, -h, 1f, 0f, 0f, 1f, 0f)
        return d
    }

    fun buildBeveledCubeData(bevel: Float = 0.14f): FloatArray {
        val h = 0.5f
        val c = max(0.1f, min(0.48f, h - bevel))
        val list = ArrayList<Float>(1024)

        fun emitTriOutward(
            ax: Float, ay: Float, az: Float, au: Float, av: Float,
            bx: Float, by: Float, bz: Float, bu: Float, bv: Float,
            cx: Float, cy: Float, cz: Float, cu: Float, cv: Float
        ) {
            val ux = bx - ax; val uy = by - ay; val uz = bz - az
            val vx = cx - ax; val vy = cy - ay; val vz = cz - az
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = max(1e-6f, sqrt(nx * nx + ny * ny + nz * nz))
            nx /= len; ny /= len; nz /= len
            val mx = (ax + bx + cx) / 3f
            val my = (ay + by + cy) / 3f
            val mz = (az + bz + cz) / 3f
            if (nx * mx + ny * my + nz * mz < 0f) {
                nx = -nx; ny = -ny; nz = -nz
                list.add(ax); list.add(ay); list.add(az); list.add(nx); list.add(ny); list.add(nz); list.add(au); list.add(av)
                list.add(cx); list.add(cy); list.add(cz); list.add(nx); list.add(ny); list.add(nz); list.add(cu); list.add(cv)
                list.add(bx); list.add(by); list.add(bz); list.add(nx); list.add(ny); list.add(nz); list.add(bu); list.add(bv)
            } else {
                list.add(ax); list.add(ay); list.add(az); list.add(nx); list.add(ny); list.add(nz); list.add(au); list.add(av)
                list.add(bx); list.add(by); list.add(bz); list.add(nx); list.add(ny); list.add(nz); list.add(bu); list.add(bv)
                list.add(cx); list.add(cy); list.add(cz); list.add(nx); list.add(ny); list.add(nz); list.add(cu); list.add(cv)
            }
        }

        fun quad(
            ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float,
            cx: Float, cy: Float, cz: Float, dx: Float, dy: Float, dz: Float
        ) {
            emitTriOutward(ax, ay, az, 0f, 1f, bx, by, bz, 1f, 1f, cx, cy, cz, 1f, 0f)
            emitTriOutward(ax, ay, az, 0f, 1f, cx, cy, cz, 1f, 0f, dx, dy, dz, 0f, 0f)
        }

        quad(-c, -c, h, c, -c, h, c, c, h, -c, c, h)
        quad(c, -c, -h, -c, -c, -h, -c, c, -h, c, c, -h)
        quad(h, -c, c, h, -c, -c, h, c, -c, h, c, c)
        quad(-h, -c, -c, -h, -c, c, -h, c, c, -h, c, -c)
        quad(-c, h, c, c, h, c, c, h, -c, -c, h, -c)
        quad(-c, -h, -c, c, -h, -c, c, -h, c, -c, -h, c)

        val signs = floatArrayOf(-1f, 1f)
        for (sy in signs) for (sz in signs) {
            quad(-c, sy * c, sz * h, c, sy * c, sz * h, c, sy * h, sz * c, -c, sy * h, sz * c)
        }
        for (sx in signs) for (sy in signs) {
            quad(sx * h, sy * c, -c, sx * h, sy * c, c, sx * c, sy * h, c, sx * c, sy * h, -c)
        }
        for (sx in signs) for (sz in signs) {
            quad(sx * c, -c, sz * h, sx * h, -c, sz * c, sx * h, c, sz * c, sx * c, c, sz * h)
        }
        for (sx in signs) for (sy in signs) for (sz in signs) {
            emitTriOutward(sx * h, sy * c, sz * c, 0f, 0f, sx * c, sy * h, sz * c, 1f, 0f, sx * c, sy * c, sz * h, 0.5f, 1f)
        }
        return list.toFloatArray()
    }

    fun buildUnitCylinderData(segments: Int): FloatArray {
        val d = FloatArray(segments * 12 * 8)
        var idx = 0
        fun v(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, vv: Float) {
            d[idx++] = x; d[idx++] = y; d[idx++] = z
            d[idx++] = nx; d[idx++] = ny; d[idx++] = nz
            d[idx++] = u; d[idx++] = vv
        }
        val r = 0.5f
        val hh = 0.5f
        val twoPi = (2.0 * PI).toFloat()
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * twoPi
            val a1 = ((i + 1).toFloat() / segments) * twoPi
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments

            v(c0 * r, -hh, s0 * r, c0, 0f, s0, u0, 1f)
            v(c1 * r, -hh, s1 * r, c1, 0f, s1, u1, 1f)
            v(c1 * r, hh, s1 * r, c1, 0f, s1, u1, 0f)
            v(c0 * r, -hh, s0 * r, c0, 0f, s0, u0, 1f)
            v(c1 * r, hh, s1 * r, c1, 0f, s1, u1, 0f)
            v(c0 * r, hh, s0 * r, c0, 0f, s0, u0, 0f)

            v(0f, hh, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
            v(c1 * r, hh, s1 * r, 0f, 1f, 0f, c1 * 0.5f + 0.5f, s1 * 0.5f + 0.5f)
            v(c0 * r, hh, s0 * r, 0f, 1f, 0f, c0 * 0.5f + 0.5f, s0 * 0.5f + 0.5f)

            v(0f, -hh, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
            v(c0 * r, -hh, s0 * r, 0f, -1f, 0f, c0 * 0.5f + 0.5f, s0 * 0.5f + 0.5f)
            v(c1 * r, -hh, s1 * r, 0f, -1f, 0f, c1 * 0.5f + 0.5f, s1 * 0.5f + 0.5f)
        }
        return d
    }

    fun buildUnitRingData(majorSegs: Int = 20, minorSegs: Int = 10): FloatArray {
        val majorR = 0.37f
        val minorR = 0.13f
        val d = FloatArray(majorSegs * minorSegs * 6 * 8)
        var idx = 0
        val twoPi = (2.0 * PI).toFloat()
        fun emitPoint(ct: Float, st: Float, cp: Float, sp: Float, uu: Float, vv: Float) {
            val rad = majorR + minorR * cp
            d[idx++] = ct * rad; d[idx++] = st * rad; d[idx++] = minorR * sp
            d[idx++] = ct * cp; d[idx++] = st * cp; d[idx++] = sp
            d[idx++] = uu; d[idx++] = vv
        }
        for (i in 0 until majorSegs) {
            val u0 = i.toFloat() / majorSegs
            val u1 = (i + 1).toFloat() / majorSegs
            val t0 = u0 * twoPi; val t1 = u1 * twoPi
            val ct0 = cos(t0); val st0 = sin(t0)
            val ct1 = cos(t1); val st1 = sin(t1)
            for (j in 0 until minorSegs) {
                val v0 = j.toFloat() / minorSegs
                val v1 = (j + 1).toFloat() / minorSegs
                val p0 = v0 * twoPi; val p1 = v1 * twoPi
                val cp0 = cos(p0); val sp0 = sin(p0)
                val cp1 = cos(p1); val sp1 = sin(p1)

                emitPoint(ct0, st0, cp0, sp0, u0, v0)
                emitPoint(ct1, st1, cp0, sp0, u1, v0)
                emitPoint(ct1, st1, cp1, sp1, u1, v1)
                emitPoint(ct0, st0, cp0, sp0, u0, v0)
                emitPoint(ct1, st1, cp1, sp1, u1, v1)
                emitPoint(ct0, st0, cp1, sp1, u0, v1)
            }
        }
        return d
    }

    private data class BladeSection(
        val z: Float,
        val spineY: Float,
        val ridgeY: Float,
        val edgeY: Float,
        val halfThickSpine: Float,
        val halfThickRidge: Float
    )

    private fun buildSweptBladeData(sections: List<BladeSection>, tipPoint: FloatArray): FloatArray {
        val list = ArrayList<Float>(512)
        fun emitTri(p0: FloatArray, u0: Float, v0: Float, p1: FloatArray, u1: Float, v1: Float, p2: FloatArray, u2: Float, v2: Float) {
            val ux = p1[0] - p0[0]; val uy = p1[1] - p0[1]; val uz = p1[2] - p0[2]
            val vx = p2[0] - p0[0]; val vy = p2[1] - p0[1]; val vz = p2[2] - p0[2]
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = max(1e-6f, sqrt(nx * nx + ny * ny + nz * nz))
            nx /= len; ny /= len; nz /= len
            list.add(p0[0]); list.add(p0[1]); list.add(p0[2]); list.add(nx); list.add(ny); list.add(nz); list.add(u0); list.add(v0)
            list.add(p1[0]); list.add(p1[1]); list.add(p1[2]); list.add(nx); list.add(ny); list.add(nz); list.add(u1); list.add(v1)
            list.add(p2[0]); list.add(p2[1]); list.add(p2[2]); list.add(nx); list.add(ny); list.add(nz); list.add(u2); list.add(v2)
        }
        fun emitQuad(p0: FloatArray, u0: Float, v0: Float, p1: FloatArray, u1: Float, v1: Float, p2: FloatArray, u2: Float, v2: Float, p3: FloatArray, u3: Float, v3: Float) {
            emitTri(p0, u0, v0, p1, u1, v1, p2, u2, v2)
            emitTri(p0, u0, v0, p2, u2, v2, p3, u3, v3)
        }
        fun ringOf(s: BladeSection): Array<FloatArray> = arrayOf(
            floatArrayOf(s.halfThickSpine, s.spineY, s.z),
            floatArrayOf(s.halfThickRidge, s.ridgeY, s.z),
            floatArrayOf(0f, s.edgeY, s.z),
            floatArrayOf(-s.halfThickRidge, s.ridgeY, s.z),
            floatArrayOf(-s.halfThickSpine, s.spineY, s.z)
        )
        val vCoords = floatArrayOf(0f, 0.55f, 1.0f, 0.55f, 0f)
        val b = ringOf(sections[0])
        emitTri(b[4], 0f, 0f, b[3], 0f, 0.55f, b[1], 0f, 0.55f)
        emitTri(b[4], 0f, 0f, b[1], 0f, 0.55f, b[0], 0f, 0f)
        emitTri(b[3], 0f, 0.55f, b[2], 0f, 1f, b[1], 0f, 0.55f)

        for (i in 0 until sections.size - 1) {
            val u0 = i.toFloat() / sections.size
            val u1 = (i + 1).toFloat() / sections.size
            val r0 = ringOf(sections[i])
            val r1 = ringOf(sections[i + 1])
            emitQuad(r0[4], u0, 0f, r0[0], u0, 0f, r1[0], u1, 0f, r1[4], u1, 0f)
            for (k in 0 until 4) {
                val kn = k + 1
                emitQuad(r0[k], u0, vCoords[k], r0[kn], u0, vCoords[kn], r1[kn], u1, vCoords[kn], r1[k], u1, vCoords[k])
            }
        }
        val last = ringOf(sections.last())
        val uLast = (sections.size - 1).toFloat() / sections.size
        emitTri(last[4], uLast, 0f, last[0], uLast, 0f, tipPoint, 1f, 0.5f)
        for (k in 0 until 4) {
            emitTri(last[k], uLast, vCoords[k], last[k + 1], uLast, vCoords[k + 1], tipPoint, 1f, 0.7f)
        }
        return list.toFloatArray()
    }

    fun buildClipPointBladeData(): FloatArray = buildSweptBladeData(
        listOf(
            BladeSection(0.5f, 0.42f, 0.06f, -0.45f, 0.5f, 0.48f),
            BladeSection(0.15f, 0.44f, 0.08f, -0.48f, 0.46f, 0.45f),
            BladeSection(-0.18f, 0.42f, 0.06f, -0.42f, 0.36f, 0.35f),
            BladeSection(-0.34f, 0.24f, 0.02f, -0.24f, 0.2f, 0.22f)
        ),
        floatArrayOf(0f, 0.08f, -0.5f)
    )

    fun buildKatanaBladeData(): FloatArray = buildSweptBladeData(
        listOf(
            BladeSection(0.5f, 0.16f, -0.02f, -0.5f, 0.48f, 0.5f),
            BladeSection(0.22f, 0.22f, 0.04f, -0.42f, 0.45f, 0.48f),
            BladeSection(-0.05f, 0.32f, 0.14f, -0.28f, 0.4f, 0.44f),
            BladeSection(-0.28f, 0.42f, 0.26f, -0.12f, 0.32f, 0.36f),
            BladeSection(-0.42f, 0.48f, 0.34f, 0.1f, 0.16f, 0.2f)
        ),
        floatArrayOf(0f, 0.46f, -0.5f)
    )

    fun buildUnitOctahedronData(): FloatArray {
        val top = floatArrayOf(0f, 0.5f, 0f)
        val bot = floatArrayOf(0f, -0.5f, 0f)
        val p0 = floatArrayOf(0.5f, 0f, 0f)
        val p1 = floatArrayOf(0f, 0f, 0.5f)
        val p2 = floatArrayOf(-0.5f, 0f, 0f)
        val p3 = floatArrayOf(0f, 0f, -0.5f)
        val tris = arrayOf(
            arrayOf(top, p1, p0), arrayOf(top, p0, p3), arrayOf(top, p3, p2), arrayOf(top, p2, p1),
            arrayOf(bot, p0, p1), arrayOf(bot, p3, p0), arrayOf(bot, p2, p3), arrayOf(bot, p1, p2)
        )
        val d = FloatArray(tris.size * 3 * 8)
        var idx = 0
        val uTable = floatArrayOf(0.5f, 0f, 1f)
        val vTable = floatArrayOf(0f, 1f, 1f)
        for (tri in tris) {
            val a = tri[0]; val b = tri[1]; val c = tri[2]
            val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]
            val vx = c[0] - a[0]; val vy = c[1] - a[1]; val vz = c[2] - a[2]
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = max(1e-5f, sqrt(nx * nx + ny * ny + nz * nz))
            nx /= len; ny /= len; nz /= len
            for (k in 0..2) {
                val p = tri[k]
                d[idx++] = p[0]; d[idx++] = p[1]; d[idx++] = p[2]
                d[idx++] = nx; d[idx++] = ny; d[idx++] = nz
                d[idx++] = uTable[k]; d[idx++] = vTable[k]
            }
        }
        return d
    }

    fun buildUnitSphereData(stacks: Int, slices: Int): FloatArray {
        val d = FloatArray(stacks * slices * 6 * 8)
        var idx = 0
        val piF = PI.toFloat()
        fun v(x: Float, y: Float, z: Float, u: Float, vv: Float) {
            d[idx++] = x * 0.5f; d[idx++] = y * 0.5f; d[idx++] = z * 0.5f
            d[idx++] = x; d[idx++] = y; d[idx++] = z
            d[idx++] = u; d[idx++] = vv
        }
        for (i in 0 until stacks) {
            val phi0 = (piF * i) / stacks
            val phi1 = (piF * (i + 1)) / stacks
            val y0 = cos(phi0); val r0 = sin(phi0)
            val y1 = cos(phi1); val r1 = sin(phi1)
            for (j in 0 until slices) {
                val th0 = (2f * piF * j) / slices
                val th1 = (2f * piF * (j + 1)) / slices
                val x00 = r0 * cos(th0); val z00 = r0 * sin(th0)
                val x01 = r0 * cos(th1); val z01 = r0 * sin(th1)
                val x10 = r1 * cos(th0); val z10 = r1 * sin(th0)
                val x11 = r1 * cos(th1); val z11 = r1 * sin(th1)
                val u0 = j.toFloat() / slices; val u1 = (j + 1).toFloat() / slices
                val v0 = i.toFloat() / stacks; val v1 = (i + 1).toFloat() / stacks
                v(x00, y0, z00, u0, v0); v(x10, y1, z10, u0, v1); v(x11, y1, z11, u1, v1)
                v(x00, y0, z00, u0, v0); v(x11, y1, z11, u1, v1); v(x01, y0, z01, u1, v0)
            }
        }
        return d
    }

    fun buildUnitQuadData(): FloatArray = floatArrayOf(
        -0.5f, -0.5f, 0f, 0f, 0f, 1f, 0f, 1f,
        0.5f, -0.5f, 0f, 0f, 0f, 1f, 1f, 1f,
        0.5f, 0.5f, 0f, 0f, 0f, 1f, 1f, 0f,
        -0.5f, -0.5f, 0f, 0f, 0f, 1f, 0f, 1f,
        0.5f, 0.5f, 0f, 0f, 0f, 1f, 1f, 0f,
        -0.5f, 0.5f, 0f, 0f, 0f, 1f, 0f, 0f
    )

    fun buildTaperedLimbData(slices: Int = 14): FloatArray {
        val ys = floatArrayOf(-0.5f, -0.46f, -0.34f, -0.06f, 0.18f, 0.38f, 0.47f, 0.5f)
        val rx = floatArrayOf(0.0f, 0.3f, 0.38f, 0.43f, 0.49f, 0.48f, 0.34f, 0.0f)
        val rz = floatArrayOf(0.0f, 0.31f, 0.4f, 0.45f, 0.5f, 0.49f, 0.35f, 0.0f)
        val stacks = ys.size - 1
        val list = ArrayList<Float>(stacks * slices * 6 * 8)
        val twoPi = (2.0 * PI).toFloat()

        fun emitVert(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float) {
            val len = max(1e-5f, sqrt(nx * nx + ny * ny + nz * nz))
            list.add(x); list.add(y); list.add(z)
            list.add(nx / len); list.add(ny / len); list.add(nz / len)
            list.add(u); list.add(v)
        }

        fun ringPt(stack: Int, slice: Int): FloatArray {
            val th = (slice.toFloat() / slices) * twoPi
            val ct = cos(th); val st = sin(th)
            val x = rx[stack] * ct
            val y = ys[stack]
            val z = rz[stack] * st
            val ny = when {
                stack == 0 -> -1f
                stack == ys.size - 1 -> 1f
                stack == 1 -> -0.55f
                stack == ys.size - 2 -> 0.55f
                else -> 0f
            }
            val nx = if (rx[stack] > 0.01f) ct else 0f
            val nz = if (rz[stack] > 0.01f) st else 0f
            return floatArrayOf(x, y, z, nx, ny, nz)
        }

        for (s in 0 until stacks) {
            val v0 = 1f - (ys[s] + 0.5f)
            val v1 = 1f - (ys[s + 1] + 0.5f)
            for (j in 0 until slices) {
                val u0 = j.toFloat() / slices
                val u1 = (j + 1).toFloat() / slices
                val p00 = ringPt(s, j); val p10 = ringPt(s, j + 1)
                val p11 = ringPt(s + 1, j + 1); val p01 = ringPt(s + 1, j)
                emitVert(p00[0], p00[1], p00[2], p00[3], p00[4], p00[5], u0, v0)
                emitVert(p11[0], p11[1], p11[2], p11[3], p11[4], p11[5], u1, v1)
                emitVert(p10[0], p10[1], p10[2], p10[3], p10[4], p10[5], u1, v0)
                emitVert(p00[0], p00[1], p00[2], p00[3], p00[4], p00[5], u0, v0)
                emitVert(p01[0], p01[1], p01[2], p01[3], p01[4], p01[5], u0, v1)
                emitVert(p11[0], p11[1], p11[2], p11[3], p11[4], p11[5], u1, v1)
            }
        }
        return list.toFloatArray()
    }

    fun buildArmorPlateData(): FloatArray {
        val yArr = floatArrayOf(-0.5f, -0.22f, 0.08f, 0.3f, 0.44f, 0.5f)
        val wArr = floatArrayOf(0.36f, 0.4f, 0.47f, 0.5f, 0.44f, 0.3f)
        val dfArr = floatArrayOf(0.34f, 0.42f, 0.49f, 0.5f, 0.42f, 0.3f)
        val dbArr = floatArrayOf(0.34f, 0.4f, 0.45f, 0.46f, 0.42f, 0.3f)
        val bfArr = floatArrayOf(0.24f, 0.3f, 0.34f, 0.35f, 0.28f, 0.2f)

        fun perimeter(i: Int): Array<FloatArray> {
            val y = yArr[i]; val w = wArr[i]; val m = w * 0.72f
            val df = dfArr[i]; val db = dbArr[i]; val bf = bfArr[i]
            return arrayOf(
                floatArrayOf(0f, y, df), floatArrayOf(m, y, bf), floatArrayOf(w, y, 0.14f),
                floatArrayOf(w, y, -0.16f), floatArrayOf(m, y, -db * 0.85f), floatArrayOf(0f, y, -db),
                floatArrayOf(-m, y, -db * 0.85f), floatArrayOf(-w, y, -0.16f), floatArrayOf(-w, y, 0.14f),
                floatArrayOf(-m, y, bf)
            )
        }

        val list = ArrayList<Float>(1024)
        fun emitTri(p0: FloatArray, u0: Float, v0: Float, p1: FloatArray, u1: Float, v1: Float, p2: FloatArray, u2: Float, v2: Float) {
            val ux = p1[0] - p0[0]; val uy = p1[1] - p0[1]; val uz = p1[2] - p0[2]
            val vx = p2[0] - p0[0]; val vy = p2[1] - p0[1]; val vz = p2[2] - p0[2]
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = max(1e-6f, sqrt(nx * nx + ny * ny + nz * nz))
            nx /= len; ny /= len; nz /= len
            list.add(p0[0]); list.add(p0[1]); list.add(p0[2]); list.add(nx); list.add(ny); list.add(nz); list.add(u0); list.add(v0)
            list.add(p1[0]); list.add(p1[1]); list.add(p1[2]); list.add(nx); list.add(ny); list.add(nz); list.add(u1); list.add(v1)
            list.add(p2[0]); list.add(p2[1]); list.add(p2[2]); list.add(nx); list.add(ny); list.add(nz); list.add(u2); list.add(v2)
        }

        val nSeg = 10
        for (s in 0 until yArr.size - 1) {
            val r0 = perimeter(s); val r1 = perimeter(s + 1)
            val v0 = 1f - (yArr[s] + 0.5f); val v1 = 1f - (yArr[s + 1] + 0.5f)
            for (j in 0 until nSeg) {
                val jn = (j + 1) % nSeg
                val u0 = j.toFloat() / nSeg; val u1 = (j + 1).toFloat() / nSeg
                emitTri(r0[j], u0, v0, r0[jn], u1, v0, r1[jn], u1, v1)
                emitTri(r0[j], u0, v0, r1[jn], u1, v1, r1[j], u0, v1)
            }
        }
        val bot = perimeter(0); val top = perimeter(yArr.lastIndex)
        val botCenter = floatArrayOf(0f, yArr[0], 0f)
        val topCenter = floatArrayOf(0f, yArr.last(), 0f)
        for (j in 0 until nSeg) {
            val jn = (j + 1) % nSeg
            emitTri(botCenter, 0.5f, 0.5f, bot[jn], 0.9f, 0.1f, bot[j], 0.1f, 0.1f)
            emitTri(topCenter, 0.5f, 0.5f, top[j], 0.1f, 0.9f, top[jn], 0.9f, 0.9f)
        }
        return list.toFloatArray()
    }

    fun buildTacHeadData(slices: Int = 16, stacks: Int = 12): FloatArray {
        val d = FloatArray(stacks * slices * 6 * 8)
        var idx = 0
        val piF = PI.toFloat()
        fun evalPos(phi: Float, theta: Float): FloatArray {
            val y = cos(phi) * 0.5f
            val r = sin(phi)
            var x = r * sin(theta) * 0.45f
            var z = r * cos(theta) * 0.48f
            if (y < 0.02f) {
                val jawT = max(0f, min(1f, (-y + 0.02f) / 0.52f))
                x *= 1f - 0.34f * jawT
                if (z > 0f) {
                    z *= 1f - 0.1f * jawT
                    if (abs(sin(theta)) < 0.45f && y < -0.18f) z += 0.03f
                } else {
                    z *= 1f - 0.25f * jawT
                }
            }
            if (z > 0.15f && abs(sin(theta)) < 0.32f && y >= -0.14f && y <= 0.14f) {
                val bridge = (1f - abs(sin(theta)) / 0.32f) * (1f - abs(y) / 0.14f)
                z += bridge * 0.045f
            }
            return floatArrayOf(x, y, z)
        }
        fun emit(p: FloatArray) {
            val len = max(1e-5f, sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]))
            val u = if (p[2] > -0.02f) max(0.05f, min(0.95f, 0.5f + p[0] * 1.18f)) else 0.03f
            val v = if (p[2] > -0.02f) max(0.04f, min(0.96f, 0.48f - p[1] * 1.04f)) else 0.03f
            d[idx++] = p[0]; d[idx++] = p[1]; d[idx++] = p[2]
            d[idx++] = p[0] / len; d[idx++] = p[1] / len; d[idx++] = p[2] / len
            d[idx++] = u; d[idx++] = v
        }
        for (i in 0 until stacks) {
            val phi0 = (piF * i) / stacks
            val phi1 = (piF * (i + 1)) / stacks
            for (j in 0 until slices) {
                val th0 = (2f * piF * j) / slices
                val th1 = (2f * piF * (j + 1)) / slices
                val p00 = evalPos(phi0, th0); val p10 = evalPos(phi1, th0)
                val p11 = evalPos(phi1, th1); val p01 = evalPos(phi0, th1)
                emit(p00); emit(p10); emit(p11)
                emit(p00); emit(p11); emit(p01)
            }
        }
        return d
    }

    fun buildTacHelmetData(slices: Int = 16): FloatArray {
        val stacks = 5
        val list = ArrayList<Float>(1024)
        val piF = PI.toFloat()
        fun rimY(theta: Float): Float {
            val cz = cos(theta)
            val ax = abs(sin(theta))
            val earCut = ax * ax * 0.13f
            val napeDrop = if (cz < 0f) -cz * 0.3f else 0f
            return max(-0.36f, min(0.14f, -0.03f + earCut - napeDrop))
        }
        fun shellPt(stackFrac: Float, theta: Float, inner: Boolean): FloatArray {
            val bottomY = rimY(theta)
            val topY = if (inner) 0.44f else 0.5f
            val y = bottomY + (topY - bottomY) * stackFrac
            val phi = (1f - stackFrac) * (piF * 0.52f)
            val radScale = if (inner) 0.87f else 1.0f
            val r = sin(phi) * 0.5f * radScale
            val x = r * sin(theta) * 0.94f
            val z = r * cos(theta) * 1.04f - (1f - stackFrac) * 0.02f
            val sign = if (inner) -1f else 1f
            return floatArrayOf(x, y, z, sign * sin(phi) * sin(theta), sign * cos(phi), sign * sin(phi) * cos(theta))
        }
        fun emitVert(p: FloatArray, u: Float, v: Float) {
            val len = max(1e-5f, sqrt(p[3] * p[3] + p[4] * p[4] + p[5] * p[5]))
            list.add(p[0]); list.add(p[1]); list.add(p[2])
            list.add(p[3] / len); list.add(p[4] / len); list.add(p[5] / len)
            list.add(u); list.add(v)
        }
        for (s in 0 until stacks) {
            val f0 = s.toFloat() / stacks; val f1 = (s + 1).toFloat() / stacks
            for (j in 0 until slices) {
                val th0 = (2f * piF * j) / slices; val th1 = (2f * piF * (j + 1)) / slices
                val u0 = j.toFloat() / slices; val u1 = (j + 1).toFloat() / slices
                val o00 = shellPt(f0, th0, false); val o10 = shellPt(f1, th0, false)
                val o11 = shellPt(f1, th1, false); val o01 = shellPt(f0, th1, false)
                emitVert(o00, u0, f0); emitVert(o01, u1, f0); emitVert(o11, u1, f1)
                emitVert(o00, u0, f0); emitVert(o11, u1, f1); emitVert(o10, u0, f1)

                val i00 = shellPt(f0, th0, true); val i10 = shellPt(f1, th0, true)
                val i11 = shellPt(f1, th1, true); val i01 = shellPt(f0, th1, true)
                emitVert(i00, u0, f0); emitVert(i11, u1, f1); emitVert(i01, u1, f0)
                emitVert(i00, u0, f0); emitVert(i10, u0, f1); emitVert(i11, u1, f1)
            }
        }
        for (j in 0 until slices) {
            val th0 = (2f * piF * j) / slices; val th1 = (2f * piF * (j + 1)) / slices
            val o0 = shellPt(0f, th0, false); val o1 = shellPt(0f, th1, false)
            val i0 = shellPt(0f, th0, true); val i1 = shellPt(0f, th1, true)
            o0[3] = 0f; o0[4] = -1f; o0[5] = 0f
            o1[3] = 0f; o1[4] = -1f; o1[5] = 0f
            i0[3] = 0f; i0[4] = -1f; i0[5] = 0f
            i1[3] = 0f; i1[4] = -1f; i1[5] = 0f
            emitVert(o0, 0.2f, 0.2f); emitVert(i0, 0.2f, 0.8f); emitVert(i1, 0.8f, 0.8f)
            emitVert(o0, 0.2f, 0.2f); emitVert(i1, 0.8f, 0.8f); emitVert(o1, 0.8f, 0.2f)
        }
        return list.toFloatArray()
    }
}

class PrimitiveLibrary {
    private val geometries = HashMap<PrimitiveShape, GlGeometry>()

    fun init() {
        if (geometries.isNotEmpty()) return
        geometries[PrimitiveShape.CUBE] = GeometryBuilders.uploadInterleaved(GeometryBuilders.buildUnitCubeData())
        geometries[PrimitiveShape.CHAMFER_CUBE] = GeometryBuilders.uploadInterleaved(GeometryBuilders.buildBeveledCubeData(0.14f))
        geometries[PrimitiveShape.WEDGE] = GeometryBuilders.uploadInterleaved(GeometryBuilders.buildUnitWedgeData())
        geometries[PrimitiveShape.CYLINDER] = GeometryBuilders.uploadInterleaved(GeometryBuilders.buildUnitCylinderData(20))
        geometries[PrimitiveShape.OCTAHEDRON] = GeometryBuilders.uploadInterleaved(GeometryBuilders.buildUnitOctahedronData())
        geometries[PrimitiveShape.SPHERE] = GeometryBuilders.uploadInterleaved(GeometryBuilders.buildUnitSphereData(12, 16))
        geometries[PrimitiveShape.QUAD] = GeometryBuilders.uploadInterleaved(GeometryBuilders.buildUnitQuadData())
        geometries[PrimitiveShape.RING] = GeometryBuilders.uploadInterleaved(GeometryBuilders.buildUnitRingData(20, 10))
        geometries[PrimitiveShape.BLADE_CLIP_POINT] = GeometryBuilders.uploadInterleaved(GeometryBuilders.buildClipPointBladeData())
        geometries[PrimitiveShape.BLADE_KATANA] = GeometryBuilders.uploadInterleaved(GeometryBuilders.buildKatanaBladeData())
        geometries[PrimitiveShape.TAPERED_LIMB] = GeometryBuilders.uploadInterleaved(GeometryBuilders.buildTaperedLimbData(18))
        geometries[PrimitiveShape.ARMOR_PLATE] = GeometryBuilders.uploadInterleaved(GeometryBuilders.buildArmorPlateData())
        geometries[PrimitiveShape.TAC_HEAD] = GeometryBuilders.uploadInterleaved(OperatorGeometry.buildSculptedHeadData(32, 22))
        geometries[PrimitiveShape.TAC_HELMET] = GeometryBuilders.uploadInterleaved(OperatorGeometry.buildFastHelmetData(32, 10))
        geometries[PrimitiveShape.SCULPTED_TORSO] = GeometryBuilders.uploadInterleaved(OperatorGeometry.buildSculptedTorsoData(28, 18))
        geometries[PrimitiveShape.PLATE_CARRIER] = GeometryBuilders.uploadInterleaved(OperatorGeometry.buildPlateCarrierData(28, 14))
        geometries[PrimitiveShape.PELVIS] = GeometryBuilders.uploadInterleaved(OperatorGeometry.buildPelvisData(24, 10))
        geometries[PrimitiveShape.ANATOMY_LIMB] = GeometryBuilders.uploadInterleaved(OperatorGeometry.buildAnatomyLimbData(22, 14))
        geometries[PrimitiveShape.COMBAT_BOOT] = GeometryBuilders.uploadInterleaved(OperatorGeometry.buildCombatBootData(22, 14))
        geometries[PrimitiveShape.CURVED_VISOR] = GeometryBuilders.uploadInterleaved(OperatorGeometry.buildCurvedVisorData(20, 6))
        geometries[PrimitiveShape.GLOVED_HAND] = GeometryBuilders.uploadInterleaved(OperatorGeometry.buildGlovedHandData(18, 10))
    }

    fun get(shape: PrimitiveShape): GlGeometry = geometries[shape]!!

    fun dispose() {
        for (g in geometries.values) g.dispose()
        geometries.clear()
    }
}
