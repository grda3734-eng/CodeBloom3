package com.example.strikezone.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES30
import android.opengl.GLUtils
import android.opengl.Matrix
import android.util.Log
import com.example.strikezone.engine.ViewModelAnimState
import com.example.strikezone.model.SkinId
import org.json.JSONArray
import org.json.JSONObject
import java.io.FileNotFoundException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

data class GlbNormalizeSpec(
    val assetName: String,
    val scale: Float = 1f,
    val pivotX: Float = 0f,
    val pivotY: Float = 0f,
    val pivotZ: Float = 0f,
    val preRotXDeg: Float = 0f,
    val preRotYDeg: Float = 180f,
    val preRotZDeg: Float = 0f,
    val useNodeHierarchy: Boolean = false,
    val maxTexDim: Int = 0
)

data class GlbMaterialBatch(
    val matIndex: Int,
    val group: PartAttachGroup,
    val geometry: GlGeometry,
    val albedoTexId: Int,
    val pbrTexId: Int,
    val avgMetalness: Float,
    val avgRoughness: Float,
    val baseColorR: Float = 1f,
    val baseColorG: Float = 1f,
    val baseColorB: Float = 1f,
    val emissiveR: Float = 0f,
    val emissiveG: Float = 0f,
    val emissiveB: Float = 0f
)

class GlbWeaponModel {
    private val batches = ArrayList<GlbMaterialBatch>()
    private val ownedTexIds = ArrayList<Int>()
    var isLoaded: Boolean = false
        private set

    fun loadFromAssets(
        context: Context,
        spec: GlbNormalizeSpec,
        fallbackWhiteTexId: Int = 0,
        fallbackPbrTexId: Int = 0
    ): Boolean {
        if (isLoaded) return true
        if (!assetExists(context, spec.assetName)) return false
        return try {
            val bytes = context.assets.open(spec.assetName).use { it.readBytes() }
            parseGlb(bytes, spec, fallbackWhiteTexId, fallbackPbrTexId)
            isLoaded = batches.isNotEmpty()
            isLoaded
        } catch (_: FileNotFoundException) {
            dispose()
            false
        } catch (t: Throwable) {
            Log.e("GlbWeaponModel", "Failed to load ${spec.assetName}", t)
            dispose()
            false
        }
    }

    companion object {
        @Volatile
        private var cachedRootAssets: Set<String>? = null

        fun assetExists(context: Context, assetName: String): Boolean {
            if ('/' !in assetName) {
                val root = cachedRootAssets ?: synchronized(this) {
                    cachedRootAssets ?: (runCatching { context.assets.list("")?.toSet() }.getOrNull() ?: emptySet())
                        .also { cachedRootAssets = it }
                }
                return assetName in root
            }
            val dir = assetName.substringBeforeLast('/')
            val file = assetName.substringAfterLast('/')
            return runCatching { context.assets.list(dir)?.contains(file) == true }.getOrDefault(false)
        }
    }

    fun loadFromAssets(context: Context, assetName: String = "ak_47.glb"): Boolean {
        return loadFromAssets(
            context,
            GlbNormalizeSpec(
                assetName = assetName,
                scale = 0.0092f,
                pivotX = 0f,
                pivotY = 10.0f,
                pivotZ = 6.0f,
                preRotYDeg = 180f,
                useNodeHierarchy = false
            )
        )
    }

    private data class GlbSurfaceMaterial(
        val albedoTexId: Int,
        val pbrTexId: Int,
        val metalness: Float,
        val roughness: Float,
        val baseR: Float = 1f,
        val baseG: Float = 1f,
        val baseB: Float = 1f,
        val emissiveR: Float = 0f,
        val emissiveG: Float = 0f,
        val emissiveB: Float = 0f
    )

    private fun parseGlb(
        glb: ByteArray,
        spec: GlbNormalizeSpec,
        fallbackWhiteTexId: Int,
        fallbackPbrTexId: Int
    ) {
        if (glb.size < 20) return
        val buf = ByteBuffer.wrap(glb).order(ByteOrder.LITTLE_ENDIAN)
        val magic = buf.getInt(0)
        val version = buf.getInt(4)
        if (magic != 0x46546C67 || version != 2) return

        var offset = 12
        var jsonText: String? = null
        var binOffset = -1
        var binLength = 0

        while (offset + 8 <= glb.size) {
            val chunkLen = buf.getInt(offset)
            val chunkType = buf.getInt(offset + 4)
            offset += 8
            if (chunkType == 0x4E4F534A) { // JSON
                jsonText = String(glb, offset, min(chunkLen, glb.size - offset), Charsets.UTF_8)
            } else if (chunkType == 0x004E4942) { // BIN
                binOffset = offset
                binLength = min(chunkLen, glb.size - offset)
            }
            offset += chunkLen
        }

        if (jsonText == null || binOffset < 0 || binLength <= 0) return

        val root = JSONObject(jsonText)
        val bufferViews = root.getJSONArray("bufferViews")
        val accessors = root.getJSONArray("accessors")
        val meshes = root.getJSONArray("meshes")
        val materialsArr = root.optJSONArray("materials")
        val texturesArr = root.optJSONArray("textures")
        val imagesArr = root.optJSONArray("images")
        val nodesArr = root.optJSONArray("nodes")
        val skinsArr = root.optJSONArray("skins")

        val matCount = materialsArr?.length() ?: 1
        val texDimCap = if (spec.maxTexDim > 0) spec.maxTexDim else if (matCount > 3) 512 else 1024

        fun decodeImageFromView(imageIdx: Int): Bitmap? {
            if (imagesArr == null || imageIdx < 0 || imageIdx >= imagesArr.length()) return null
            val imgObj = imagesArr.getJSONObject(imageIdx)
            val bvIdx = imgObj.optInt("bufferView", -1)
            if (bvIdx < 0) return null
            val bv = bufferViews.getJSONObject(bvIdx)
            val off = binOffset + bv.optInt("byteOffset", 0)
            val len = bv.getInt("byteLength")

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(glb, off, len, boundsOpts)
            var sample = 1
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
            while (maxDim / sample > texDimCap) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            return BitmapFactory.decodeByteArray(glb, off, len, decodeOpts)
        }

        fun resolveTextureImageIdx(texIdx: Int): Int {
            if (texturesArr == null || texIdx < 0 || texIdx >= texturesArr.length()) return -1
            return texturesArr.getJSONObject(texIdx).optInt("source", -1)
        }

        val matSurfaces = ArrayList<GlbSurfaceMaterial>(matCount)
        for (mIdx in 0 until matCount) {
            val matObj = materialsArr?.optJSONObject(mIdx)
            val matName = matObj?.optString("name", "") ?: ""
            val pbrMr = matObj?.optJSONObject("pbrMetallicRoughness")
            val baseTexIdx = pbrMr?.optJSONObject("baseColorTexture")?.optInt("index", -1) ?: -1
            val mrTexIdx = pbrMr?.optJSONObject("metallicRoughnessTexture")?.optInt("index", -1) ?: -1

            val albedoBmp = decodeImageFromView(resolveTextureImageIdx(baseTexIdx))
            val mrBmp = decodeImageFromView(resolveTextureImageIdx(mrTexIdx))

            if (albedoBmp != null) {
                val uploaded = uploadGlbMaterialTextures(albedoBmp, mrBmp)
                matSurfaces.add(
                    GlbSurfaceMaterial(
                        albedoTexId = uploaded.first,
                        pbrTexId = uploaded.second,
                        metalness = uploaded.third.first,
                        roughness = uploaded.third.second
                    )
                )
            } else if (fallbackWhiteTexId != 0 && fallbackPbrTexId != 0) {
                mrBmp?.recycle()
                val bcArr = pbrMr?.optJSONArray("baseColorFactor")
                var cr = if (bcArr != null && bcArr.length() >= 3) bcArr.getDouble(0).toFloat().coerceIn(0f, 1f).pow(1f / 2.2f) else 0.94f
                var cg = if (bcArr != null && bcArr.length() >= 3) bcArr.getDouble(1).toFloat().coerceIn(0f, 1f).pow(1f / 2.2f) else 0.94f
                var cb = if (bcArr != null && bcArr.length() >= 3) bcArr.getDouble(2).toFloat().coerceIn(0f, 1f).pow(1f / 2.2f) else 0.94f
                if (matName.contains("glass", ignoreCase = true) && cr < 0.05f && cg < 0.05f && cb < 0.05f) {
                    cr = 0.07f; cg = 0.10f; cb = 0.13f
                }
                val metFactor = pbrMr?.optDouble("metallicFactor", if (matName.contains("metal", ignoreCase = true)) 0.8 else 0.12)?.toFloat() ?: 0.12f
                val roughFactor = pbrMr?.optDouble("roughnessFactor", 0.5)?.toFloat() ?: 0.5f
                var er = 0f; var eg = 0f; var eb = 0f
                if (matName.contains("red_light", ignoreCase = true)) {
                    er = 0.28f; eg = 0.02f; eb = 0.02f
                } else if (matName.contains("light", ignoreCase = true)) {
                    er = 0.28f; eg = 0.26f; eb = 0.20f
                }
                matSurfaces.add(
                    GlbSurfaceMaterial(
                        albedoTexId = fallbackWhiteTexId,
                        pbrTexId = fallbackPbrTexId,
                        metalness = metFactor.coerceIn(0f, 1f),
                        roughness = roughFactor.coerceIn(0.06f, 0.95f),
                        baseR = cr, baseG = cg, baseB = cb,
                        emissiveR = er, emissiveG = eg, emissiveB = eb
                    )
                )
            } else {
                mrBmp?.recycle()
                matSurfaces.add(GlbSurfaceMaterial(0, 0, 0.5f, 0.45f))
            }
        }

        fun readAccessorInfo(accIdx: Int): AccessorView {
            val acc = accessors.getJSONObject(accIdx)
            val bv = bufferViews.getJSONObject(acc.getInt("bufferView"))
            val compType = acc.getInt("componentType")
            val count = acc.getInt("count")
            val typeStr = acc.getString("type")
            val nComp = when (typeStr) {
                "SCALAR" -> 1
                "VEC2" -> 2
                "VEC3" -> 3
                "VEC4" -> 4
                "MAT4" -> 16
                else -> 1
            }
            val compSize = when (compType) {
                5120, 5121 -> 1
                5122, 5123 -> 2
                else -> 4
            }
            val stride = if (bv.has("byteStride")) bv.getInt("byteStride") else nComp * compSize
            val start = binOffset + bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
            return AccessorView(start, stride, compType, count, nComp)
        }

        if (spec.useNodeHierarchy && nodesArr != null && nodesArr.length() > 0) {
            parseHierarchyMeshes(root, buf, meshes, nodesArr, matSurfaces, ::readAccessorInfo, spec)
        } else {
            parseSkinnedSingleMesh(buf, meshes, nodesArr, skinsArr, matSurfaces, ::readAccessorInfo, spec)
        }
    }

    private fun parseSkinnedSingleMesh(
        buf: ByteBuffer,
        meshes: JSONArray,
        nodesArr: JSONArray?,
        skinsArr: JSONArray?,
        matSurfaces: List<GlbSurfaceMaterial>,
        readAccessorInfo: (Int) -> AccessorView,
        spec: GlbNormalizeSpec
    ) {
        var magJointIndex = -1
        var chargingJointIndex = -1
        if (skinsArr != null && skinsArr.length() > 0 && nodesArr != null) {
            val joints = skinsArr.getJSONObject(0).getJSONArray("joints")
            for (j in 0 until joints.length()) {
                val nodeIdx = joints.getInt(j)
                val nodeName = nodesArr.optJSONObject(nodeIdx)?.optString("name", "") ?: ""
                when {
                    nodeName.contains("Clip", ignoreCase = true) ||
                        nodeName.contains("Mag", ignoreCase = true) -> magJointIndex = j
                    nodeName.contains("Slide", ignoreCase = true) ||
                        nodeName.contains("Bolt", ignoreCase = true) ||
                        nodeName.contains("Charg", ignoreCase = true) -> chargingJointIndex = j
                }
            }
        }

        val mesh0 = meshes.getJSONObject(0)
        val primitives = mesh0.getJSONArray("primitives")
        val normMat = buildNormalizationMatrix(spec)
        val normNMat = FloatArray(9)
        Mat4.computeNormalMatrix3x3(normNMat, normMat)

        for (pIdx in 0 until primitives.length()) {
            val prim = primitives.getJSONObject(pIdx)
            val attrs = prim.getJSONObject("attributes")
            if (!attrs.has("POSITION") || !prim.has("indices")) continue

            val posView = readAccessorInfo(attrs.getInt("POSITION"))
            val normView = if (attrs.has("NORMAL")) readAccessorInfo(attrs.getInt("NORMAL")) else null
            val uvView = if (attrs.has("TEXCOORD_0")) readAccessorInfo(attrs.getInt("TEXCOORD_0")) else null
            val jointsView = if (attrs.has("JOINTS_0")) readAccessorInfo(attrs.getInt("JOINTS_0")) else null
            val weightsView = if (attrs.has("WEIGHTS_0")) readAccessorInfo(attrs.getInt("WEIGHTS_0")) else null
            val idxView = readAccessorInfo(prim.getInt("indices"))

            val matIdx = prim.optInt("material", 0).coerceIn(0, max(0, matSurfaces.size - 1))
            val surface = matSurfaces[matIdx]
            if (surface.albedoTexId == 0) continue

            val vertCount = posView.count
            val vertGroup = Array(vertCount) { PartAttachGroup.BASE }
            if (jointsView != null && weightsView != null && (magJointIndex >= 0 || chargingJointIndex >= 0)) {
                for (v in 0 until vertCount) {
                    val w0 = weightsView.getFloat(buf, v, 0)
                    val w1 = weightsView.getFloat(buf, v, 1)
                    val w2 = weightsView.getFloat(buf, v, 2)
                    val w3 = weightsView.getFloat(buf, v, 3)
                    val bestSlot = when {
                        w0 >= w1 && w0 >= w2 && w0 >= w3 -> 0
                        w1 >= w0 && w1 >= w2 && w1 >= w3 -> 1
                        w2 >= w0 && w2 >= w1 && w2 >= w3 -> 2
                        else -> 3
                    }
                    val jointId = jointsView.getInt(buf, v, bestSlot)
                    vertGroup[v] = when (jointId) {
                        magJointIndex -> PartAttachGroup.MAG
                        chargingJointIndex -> PartAttachGroup.CHARGING
                        else -> PartAttachGroup.BASE
                    }
                }
            }

            val groupBuffers = mapOf(
                PartAttachGroup.BASE to ArrayList<Float>(idxView.count * 4),
                PartAttachGroup.MAG to ArrayList<Float>(idxView.count / 2),
                PartAttachGroup.CHARGING to ArrayList<Float>(idxView.count / 4)
            )

            var triIdx = 0
            while (triIdx + 2 < idxView.count) {
                val i0 = idxView.getInt(buf, triIdx, 0)
                val i1 = idxView.getInt(buf, triIdx + 1, 0)
                val i2 = idxView.getInt(buf, triIdx + 2, 0)
                triIdx += 3

                val g0 = vertGroup[i0]
                val g1 = vertGroup[i1]
                val g2 = vertGroup[i2]
                val targetGroup = when {
                    g0 == PartAttachGroup.MAG && g1 == PartAttachGroup.MAG && g2 == PartAttachGroup.MAG -> PartAttachGroup.MAG
                    g0 == PartAttachGroup.CHARGING || g1 == PartAttachGroup.CHARGING || g2 == PartAttachGroup.CHARGING -> PartAttachGroup.CHARGING
                    g0 == PartAttachGroup.MAG || g1 == PartAttachGroup.MAG || g2 == PartAttachGroup.MAG -> PartAttachGroup.MAG
                    else -> PartAttachGroup.BASE
                }
                val dst = groupBuffers.getValue(targetGroup)

                for (vi in intArrayOf(i0, i1, i2)) {
                    val gx = posView.getFloat(buf, vi, 0)
                    val gy = posView.getFloat(buf, vi, 1)
                    val gz = posView.getFloat(buf, vi, 2)
                    dst.add(normMat[0] * gx + normMat[4] * gy + normMat[8] * gz + normMat[12])
                    dst.add(normMat[1] * gx + normMat[5] * gy + normMat[9] * gz + normMat[13])
                    dst.add(normMat[2] * gx + normMat[6] * gy + normMat[10] * gz + normMat[14])

                    if (normView != null) {
                        val gnx = normView.getFloat(buf, vi, 0)
                        val gny = normView.getFloat(buf, vi, 1)
                        val gnz = normView.getFloat(buf, vi, 2)
                        var nx = normNMat[0] * gnx + normNMat[3] * gny + normNMat[6] * gnz
                        var ny = normNMat[1] * gnx + normNMat[4] * gny + normNMat[7] * gnz
                        var nz = normNMat[2] * gnx + normNMat[5] * gny + normNMat[8] * gnz
                        val nLen = sqrt(nx * nx + ny * ny + nz * nz)
                        if (nLen > 1e-6f) {
                            nx /= nLen; ny /= nLen; nz /= nLen
                        }
                        dst.add(nx); dst.add(ny); dst.add(nz)
                    } else {
                        dst.add(0f); dst.add(1f); dst.add(0f)
                    }

                    if (uvView != null) {
                        dst.add(uvView.getFloat(buf, vi, 0))
                        dst.add(uvView.getFloat(buf, vi, 1))
                    } else {
                        dst.add(0f); dst.add(0f)
                    }
                }
            }

            for ((group, floats) in groupBuffers) {
                if (floats.isEmpty()) continue
                batches.add(
                    GlbMaterialBatch(
                        matIndex = matIdx,
                        group = group,
                        geometry = GeometryBuilders.uploadInterleaved(floats.toFloatArray()),
                        albedoTexId = surface.albedoTexId,
                        pbrTexId = surface.pbrTexId,
                        avgMetalness = surface.metalness,
                        avgRoughness = surface.roughness,
                        baseColorR = surface.baseR,
                        baseColorG = surface.baseG,
                        baseColorB = surface.baseB,
                        emissiveR = surface.emissiveR,
                        emissiveG = surface.emissiveG,
                        emissiveB = surface.emissiveB
                    )
                )
            }
        }
    }

    private fun buildNormalizationMatrix(spec: GlbNormalizeSpec): FloatArray {
        val m = FloatArray(16)
        Matrix.setIdentityM(m, 0)
        Matrix.scaleM(m, 0, spec.scale, spec.scale, spec.scale)
        if (spec.preRotZDeg != 0f) Matrix.rotateM(m, 0, spec.preRotZDeg, 0f, 0f, 1f)
        if (spec.preRotXDeg != 0f) Matrix.rotateM(m, 0, spec.preRotXDeg, 1f, 0f, 0f)
        if (spec.preRotYDeg != 0f) Matrix.rotateM(m, 0, spec.preRotYDeg, 0f, 1f, 0f)
        if (spec.pivotX != 0f || spec.pivotY != 0f || spec.pivotZ != 0f) {
            Matrix.translateM(m, 0, -spec.pivotX, -spec.pivotY, -spec.pivotZ)
        }
        return m
    }

    private fun parseHierarchyMeshes(
        root: JSONObject,
        buf: ByteBuffer,
        meshes: JSONArray,
        nodesArr: JSONArray,
        matSurfaces: List<GlbSurfaceMaterial>,
        readAccessorInfo: (Int) -> AccessorView,
        spec: GlbNormalizeSpec
    ) {
        val groupedFloats = HashMap<Pair<Int, PartAttachGroup>, ArrayList<Float>>()
        val normMat = buildNormalizationMatrix(spec)

        fun classifyNodeGroup(name: String, inherited: PartAttachGroup): PartAttachGroup {
            if (inherited != PartAttachGroup.BASE) return inherited
            return when {
                name.contains("magazine", ignoreCase = true) ||
                    name.contains("clip", ignoreCase = true) -> PartAttachGroup.MAG
                name.contains("bolt", ignoreCase = true) ||
                    name.contains("slide", ignoreCase = true) ||
                    name.contains("charg", ignoreCase = true) -> PartAttachGroup.CHARGING
                else -> PartAttachGroup.BASE
            }
        }

        fun readLocalMatrix(nodeObj: JSONObject): FloatArray {
            val matArr = nodeObj.optJSONArray("matrix")
            if (matArr != null && matArr.length() == 16) {
                return FloatArray(16) { idx -> matArr.getDouble(idx).toFloat() }
            }
            val m = FloatArray(16)
            Matrix.setIdentityM(m, 0)
            val tArr = nodeObj.optJSONArray("translation")
            if (tArr != null && tArr.length() >= 3) {
                Matrix.translateM(
                    m, 0,
                    tArr.getDouble(0).toFloat(),
                    tArr.getDouble(1).toFloat(),
                    tArr.getDouble(2).toFloat()
                )
            }
            val rArr = nodeObj.optJSONArray("rotation")
            if (rArr != null && rArr.length() >= 4) {
                val x = rArr.getDouble(0).toFloat()
                val y = rArr.getDouble(1).toFloat()
                val z = rArr.getDouble(2).toFloat()
                val w = rArr.getDouble(3).toFloat()
                val rotMat = FloatArray(16)
                rotMat[0] = 1f - 2f * (y * y + z * z)
                rotMat[1] = 2f * (x * y + z * w)
                rotMat[2] = 2f * (x * z - y * w)
                rotMat[3] = 0f
                rotMat[4] = 2f * (x * y - z * w)
                rotMat[5] = 1f - 2f * (x * x + z * z)
                rotMat[6] = 2f * (y * z + x * w)
                rotMat[7] = 0f
                rotMat[8] = 2f * (x * z + y * w)
                rotMat[9] = 2f * (y * z - x * w)
                rotMat[10] = 1f - 2f * (x * x + y * y)
                rotMat[11] = 0f
                rotMat[12] = 0f; rotMat[13] = 0f; rotMat[14] = 0f; rotMat[15] = 1f
                val tmp = FloatArray(16)
                Matrix.multiplyMM(tmp, 0, m, 0, rotMat, 0)
                System.arraycopy(tmp, 0, m, 0, 16)
            }
            val sArr = nodeObj.optJSONArray("scale")
            if (sArr != null && sArr.length() >= 3) {
                Matrix.scaleM(
                    m, 0,
                    sArr.getDouble(0).toFloat(),
                    sArr.getDouble(1).toFloat(),
                    sArr.getDouble(2).toFloat()
                )
            }
            return m
        }

        fun walkNode(nodeIdx: Int, parentWorld: FloatArray, inheritedGroup: PartAttachGroup) {
            val nodeObj = nodesArr.optJSONObject(nodeIdx) ?: return
            val nodeName = nodeObj.optString("name", "")
            val group = classifyNodeGroup(nodeName, inheritedGroup)

            val localMat = readLocalMatrix(nodeObj)
            val worldMat = FloatArray(16)
            Matrix.multiplyMM(worldMat, 0, parentWorld, 0, localMat, 0)

            val meshIdx = nodeObj.optInt("mesh", -1)
            if (meshIdx in 0 until meshes.length()) {
                val nMat = FloatArray(9)
                Mat4.computeNormalMatrix3x3(nMat, worldMat)

                val primitives = meshes.getJSONObject(meshIdx).getJSONArray("primitives")
                for (pIdx in 0 until primitives.length()) {
                    val prim = primitives.getJSONObject(pIdx)
                    val attrs = prim.getJSONObject("attributes")
                    if (!attrs.has("POSITION")) continue

                    val posView = readAccessorInfo(attrs.getInt("POSITION"))
                    val normView = if (attrs.has("NORMAL")) readAccessorInfo(attrs.getInt("NORMAL")) else null
                    val uvView = if (attrs.has("TEXCOORD_0")) readAccessorInfo(attrs.getInt("TEXCOORD_0")) else null
                    val idxView = if (prim.has("indices")) readAccessorInfo(prim.getInt("indices")) else null

                    val matIdx = prim.optInt("material", 0).coerceIn(0, max(0, matSurfaces.size - 1))
                    if (matSurfaces[matIdx].albedoTexId == 0) continue

                    val dst = groupedFloats.getOrPut(matIdx to group) {
                        ArrayList((idxView?.count ?: posView.count) * 8)
                    }

                    val triVertexCount = idxView?.count ?: posView.count
                    var viCursor = 0
                    while (viCursor + 2 < triVertexCount) {
                        val i0 = idxView?.getInt(buf, viCursor, 0) ?: viCursor
                        val i1 = idxView?.getInt(buf, viCursor + 1, 0) ?: (viCursor + 1)
                        val i2 = idxView?.getInt(buf, viCursor + 2, 0) ?: (viCursor + 2)
                        viCursor += 3

                        for (vi in intArrayOf(i0, i1, i2)) {
                            val lx = posView.getFloat(buf, vi, 0)
                            val ly = posView.getFloat(buf, vi, 1)
                            val lz = posView.getFloat(buf, vi, 2)
                            dst.add(worldMat[0] * lx + worldMat[4] * ly + worldMat[8] * lz + worldMat[12])
                            dst.add(worldMat[1] * lx + worldMat[5] * ly + worldMat[9] * lz + worldMat[13])
                            dst.add(worldMat[2] * lx + worldMat[6] * ly + worldMat[10] * lz + worldMat[14])

                            if (normView != null) {
                                val lnx = normView.getFloat(buf, vi, 0)
                                val lny = normView.getFloat(buf, vi, 1)
                                val lnz = normView.getFloat(buf, vi, 2)
                                var wnx = nMat[0] * lnx + nMat[3] * lny + nMat[6] * lnz
                                var wny = nMat[1] * lnx + nMat[4] * lny + nMat[7] * lnz
                                var wnz = nMat[2] * lnx + nMat[5] * lny + nMat[8] * lnz
                                val nLen = sqrt(wnx * wnx + wny * wny + wnz * wnz)
                                if (nLen > 1e-6f) {
                                    wnx /= nLen; wny /= nLen; wnz /= nLen
                                }
                                dst.add(wnx)
                                dst.add(wny)
                                dst.add(wnz)
                            } else {
                                dst.add(0f); dst.add(1f); dst.add(0f)
                            }

                            if (uvView != null) {
                                dst.add(uvView.getFloat(buf, vi, 0))
                                dst.add(uvView.getFloat(buf, vi, 1))
                            } else {
                                dst.add(0f); dst.add(0f)
                            }
                        }
                    }
                }
            }

            val children = nodeObj.optJSONArray("children")
            if (children != null) {
                for (c in 0 until children.length()) {
                    walkNode(children.getInt(c), worldMat, group)
                }
            }
        }

        val identity = normMat
        val scenes = root.optJSONArray("scenes")
        val sceneIdx = root.optInt("scene", 0)
        val sceneNodes = scenes?.optJSONObject(sceneIdx)?.optJSONArray("nodes")
        if (sceneNodes != null && sceneNodes.length() > 0) {
            for (i in 0 until sceneNodes.length()) {
                walkNode(sceneNodes.getInt(i), identity, PartAttachGroup.BASE)
            }
        } else {
            val hasParent = BooleanArray(nodesArr.length())
            for (ni in 0 until nodesArr.length()) {
                val ch = nodesArr.optJSONObject(ni)?.optJSONArray("children") ?: continue
                for (ci in 0 until ch.length()) {
                    val idx = ch.getInt(ci)
                    if (idx in hasParent.indices) hasParent[idx] = true
                }
            }
            for (ni in 0 until nodesArr.length()) {
                if (!hasParent[ni]) walkNode(ni, identity, PartAttachGroup.BASE)
            }
        }

        for ((key, floats) in groupedFloats) {
            if (floats.isEmpty()) continue
            val surface = matSurfaces[key.first]
            batches.add(
                GlbMaterialBatch(
                    matIndex = key.first,
                    group = key.second,
                    geometry = GeometryBuilders.uploadInterleaved(floats.toFloatArray()),
                    albedoTexId = surface.albedoTexId,
                    pbrTexId = surface.pbrTexId,
                    avgMetalness = surface.metalness,
                    avgRoughness = surface.roughness,
                    baseColorR = surface.baseR,
                    baseColorG = surface.baseG,
                    baseColorB = surface.baseB,
                    emissiveR = surface.emissiveR,
                    emissiveG = surface.emissiveG,
                    emissiveB = surface.emissiveB
                )
            )
        }
    }

    private fun uploadGlbMaterialTextures(
        albedoBmp: Bitmap,
        mrBmp: Bitmap?
    ): Triple<Int, Int, Pair<Float, Float>> {
        val w = albedoBmp.width
        val h = albedoBmp.height
        val pixels = IntArray(w * h)
        albedoBmp.getPixels(pixels, 0, w, 0, 0, w, h)

        val mrScaled = if (mrBmp != null && (mrBmp.width != w || mrBmp.height != h)) {
            Bitmap.createScaledBitmap(mrBmp, w, h, true).also {
                if (it !== mrBmp) mrBmp.recycle()
            }
        } else mrBmp

        val mrPixels = if (mrScaled != null) {
            IntArray(w * h).also { mrScaled.getPixels(it, 0, w, 0, 0, w, h) }
        } else null
        mrScaled?.recycle()

        val lum = FloatArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            lum[i] = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        }

        var metalSum = 0.0
        var roughSum = 0.0
        val pbrBytes = ByteArray(w * h * 4)
        var outIdx = 0
        val bumpStrength = 0.34f

        for (y in 0 until h) {
            val yu = max(0, y - 1)
            val yd = min(h - 1, y + 1)
            for (x in 0 until w) {
                val xl = max(0, x - 1)
                val xr = min(w - 1, x + 1)
                val tl = lum[yu * w + xl]; val tc = lum[yu * w + x]; val tr = lum[yu * w + xr]
                val ml = lum[y * w + xl]; val mc = lum[y * w + x]; val mr = lum[y * w + xr]
                val bl = lum[yd * w + xl]; val bc = lum[yd * w + x]; val br = lum[yd * w + xr]

                val dx = (tr + 2f * mr + br) - (tl + 2f * ml + bl)
                val dy = (bl + 2f * bc + br) - (tl + 2f * tc + tr)

                val sx = -dx * bumpStrength
                val sy = -dy * bumpStrength
                val invLen = 1f / sqrt(sx * sx + sy * sy + 1f)
                val nx = ((sx * invLen * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val ny = ((sy * invLen * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)

                val roughVal: Float
                if (mrPixels != null) {
                    val mrc = mrPixels[y * w + x]
                    val gRough = ((mrc shr 8) and 0xFF) / 255f
                    val bMetal = (mrc and 0xFF) / 255f
                    metalSum += bMetal
                    roughSum += gRough
                    roughVal = gRough
                } else {
                    roughVal = (0.55f - mc * 0.18f).coerceIn(0.2f, 0.85f)
                    metalSum += 0.55
                    roughSum += roughVal
                }

                val avgNeighbor = (tl + tc + tr + ml + mr + bl + bc + br) * 0.125f
                val cavity = ((mc - avgNeighbor) * 2.0f + 0.72f).coerceIn(0f, 1f)
                val ao = ((0.55f + 0.45f * cavity) * 255f).toInt().coerceIn(0, 255)

                pbrBytes[outIdx++] = nx.toByte()
                pbrBytes[outIdx++] = ny.toByte()
                pbrBytes[outIdx++] = (roughVal * 255f).toInt().coerceIn(0, 255).toByte()
                pbrBytes[outIdx++] = ao.toByte()
            }
        }

        val albedoTex = IntArray(1)
        GLES30.glGenTextures(1, albedoTex, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, albedoTex[0])
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, albedoBmp, 0)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        albedoBmp.recycle()
        ownedTexIds.add(albedoTex[0])

        val pbrTex = IntArray(1)
        GLES30.glGenTextures(1, pbrTex, 0)
        val pbrBuf = ByteBuffer.allocateDirect(pbrBytes.size).order(ByteOrder.nativeOrder())
        pbrBuf.put(pbrBytes).position(0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, pbrTex[0])
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, w, h, 0,
            GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, pbrBuf
        )
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        ownedTexIds.add(pbrTex[0])

        val nPix = max(1, pixels.size).toFloat()
        val avgMetal = (metalSum.toFloat() / nPix).coerceIn(0.25f, 0.88f)
        val avgRough = (roughSum.toFloat() / nPix).coerceIn(0.25f, 0.82f)
        return Triple(albedoTex[0], pbrTex[0], avgMetal to avgRough)
    }

    fun draw(
        rootMat: FloatArray,
        skin: SkinId,
        pbr: PbrProgram,
        dc: DrawContext,
        anim: ViewModelAnimState? = null,
        chargingRestZ: Float = 0f,
        magRestX: Float = 0f,
        magRestY: Float = 0f,
        magRestZ: Float = 0f,
        crystalFreezeAmt: Float = 0f,
        shadowPass: Boolean = false,
        shadowProg: ShadowProgram? = null
    ) {
        if (!isLoaded) return
        if (!shadowPass) {
            GLES30.glDisable(GLES30.GL_CULL_FACE)
        }

        val deltaZ = if (anim != null) anim.chargingHandleZ - chargingRestZ else 0f
        val magDx = if (anim != null) anim.magX - magRestX else 0f
        val magDy = if (anim != null) anim.magY - magRestY else 0f
        val magDz = if (anim != null) anim.magZ - magRestZ else 0f

        for (i in batches.indices) {
            val b = batches[i]
            if (b.group == PartAttachGroup.MAG && anim != null && !anim.magVisible) continue

            Mat4.copy(dc.model, rootMat)
            if (anim != null) {
                when (b.group) {
                    PartAttachGroup.MAG -> {
                        Mat4.translate(dc.model, magDx, magDy, magDz)
                        if (abs(anim.magRotX) > 1e-4f || abs(anim.magRotY) > 1e-4f || abs(anim.magRotZ) > 1e-4f) {
                            Mat4.translate(dc.model, magRestX, magRestY, magRestZ)
                            Mat4.applyEulerXYZ(dc.model, anim.magRotX, anim.magRotY, anim.magRotZ, dc.tmpMat, dc.scratch)
                            Mat4.translate(dc.model, -magRestX, -magRestY, -magRestZ)
                        }
                    }
                    PartAttachGroup.CHARGING -> Mat4.translate(dc.model, 0f, 0f, deltaZ)
                    PartAttachGroup.BASE -> Unit
                }
            }

            if (shadowPass && shadowProg != null) {
                shadowProg.setModel(dc.model)
                b.geometry.draw()
                continue
            }

            Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
            var tr = 1.02f; var tg = 1.02f; var tb = 1.02f
            var er = 0f; var eg = 0f; var eb = 0f
            var metal = b.avgMetalness
            var rough = b.avgRoughness

            when (skin) {
                SkinId.GOLD -> {
                    tr = 1.18f; tg = 0.94f; tb = 0.42f
                    metal = 0.88f; rough = 0.28f
                }
                SkinId.RED_TIGER -> {
                    tr = 1.15f; tg = 0.56f; tb = 0.56f
                }
                SkinId.CYBER_NEON -> {
                    tr = 0.78f; tg = 1.08f; tb = 1.24f
                    er = 0.04f; eg = 0.16f; eb = 0.24f
                }
                SkinId.MATTE_BLACK -> Unit
            }

            if (crystalFreezeAmt > 0.01f) {
                tr = tr * (1f - crystalFreezeAmt * 0.4f) + 0.55f * crystalFreezeAmt
                tg = tg * (1f - crystalFreezeAmt * 0.6f) + 0.22f * crystalFreezeAmt
                tb = min(1f, tb + 0.52f * crystalFreezeAmt)
                er += 0.28f * crystalFreezeAmt
                eg += 0.1f * crystalFreezeAmt
                eb += 0.54f * crystalFreezeAmt
            }

            pbr.setObject(
                model = dc.model,
                normalMat3 = dc.normalMat3,
                albedoTexId = b.albedoTexId,
                pbrTexId = b.pbrTexId,
                tintR = tr, tintG = tg, tintB = tb,
                emissiveR = er, emissiveG = eg, emissiveB = eb,
                metalness = metal,
                roughness = rough,
                bumpScale = 0.28f
            )
            b.geometry.draw()
        }

        if (!shadowPass) {
            GLES30.glEnable(GLES30.GL_CULL_FACE)
        }
    }

    fun drawProp(
        rootMat: FloatArray,
        pbr: PbrProgram,
        dc: DrawContext,
        tintR: Float = 1f,
        tintG: Float = 1f,
        tintB: Float = 1f,
        primaryPaintOverride: Triple<Float, Float, Float>? = null,
        shadowPass: Boolean = false,
        shadowProg: ShadowProgram? = null
    ) {
        if (!isLoaded) return
        if (!shadowPass) {
            GLES30.glDisable(GLES30.GL_CULL_FACE)
        }
        Mat4.copy(dc.model, rootMat)
        if (!shadowPass) {
            Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
        }
        for (i in batches.indices) {
            val b = batches[i]
            if (shadowPass && shadowProg != null) {
                shadowProg.setModel(dc.model)
                b.geometry.draw()
                continue
            }
            val useOverride = primaryPaintOverride != null && b.matIndex == 0
            val tr = if (useOverride) primaryPaintOverride!!.first else b.baseColorR * tintR
            val tg = if (useOverride) primaryPaintOverride!!.second else b.baseColorG * tintG
            val tb = if (useOverride) primaryPaintOverride!!.third else b.baseColorB * tintB
            pbr.setObject(
                model = dc.model,
                normalMat3 = dc.normalMat3,
                albedoTexId = b.albedoTexId,
                pbrTexId = b.pbrTexId,
                tintR = tr,
                tintG = tg,
                tintB = tb,
                emissiveR = b.emissiveR,
                emissiveG = b.emissiveG,
                emissiveB = b.emissiveB,
                metalness = if (useOverride) 0.44f else b.avgMetalness,
                roughness = if (useOverride) 0.26f else b.avgRoughness,
                bumpScale = 0.28f
            )
            b.geometry.draw()
        }
        if (!shadowPass) {
            GLES30.glEnable(GLES30.GL_CULL_FACE)
        }
    }

    fun dispose() {
        for (b in batches) {
            b.geometry.dispose()
        }
        batches.clear()
        if (ownedTexIds.isNotEmpty()) {
            val arr = ownedTexIds.toIntArray()
            GLES30.glDeleteTextures(arr.size, arr, 0)
            ownedTexIds.clear()
        }
        isLoaded = false
    }

    private data class AccessorView(
        val byteStart: Int,
        val stride: Int,
        val componentType: Int,
        val count: Int,
        val numComponents: Int
    ) {
        fun getInt(buf: ByteBuffer, idx: Int, comp: Int): Int {
            val off = byteStart + idx * stride + comp * when (componentType) {
                5120, 5121 -> 1
                5122, 5123 -> 2
                else -> 4
            }
            return when (componentType) {
                5121 -> buf.get(off).toInt() and 0xFF
                5120 -> buf.get(off).toInt()
                5123 -> buf.getShort(off).toInt() and 0xFFFF
                5122 -> buf.getShort(off).toInt()
                else -> buf.getInt(off)
            }
        }

        fun getFloat(buf: ByteBuffer, idx: Int, comp: Int): Float {
            val off = byteStart + idx * stride + comp * when (componentType) {
                5120, 5121 -> 1
                5122, 5123 -> 2
                else -> 4
            }
            return when (componentType) {
                5126 -> buf.getFloat(off)
                5121 -> (buf.get(off).toInt() and 0xFF) / 255f
                5123 -> (buf.getShort(off).toInt() and 0xFFFF) / 65535f
                else -> buf.getInt(off).toFloat()
            }
        }
    }
}
