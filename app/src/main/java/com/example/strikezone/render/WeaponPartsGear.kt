package com.example.strikezone.render

import kotlin.math.PI

private const val HALF_PI = (PI / 2.0).toFloat()
private const val PI_F = PI.toFloat()

object WeaponPartsGear {
    fun buildKnife(): List<ModelPart> {
        val parts = ArrayList<ModelPart>(14)
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.PARACORD_WRAP, 0.024f, 0.031f, 0.128f, 0f, 0f, 0f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.028f, 0.018f, 0.028f, 0f, 0f, 0.072f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.RING, PartMaterialRole.CHROME_STEEL, 0.02f, 0.02f, 0.008f, 0f, 0f, 0.09f, ry = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.02f, 0.074f, 0.017f, 0f, 0.004f, -0.064f))
        parts.add(modelPart(PrimitiveShape.WEDGE, PartMaterialRole.CHROME_STEEL, 0.015f, 0.019f, 0.024f, 0f, -0.026f, -0.064f, ry = PI_F))
        parts.add(modelPart(PrimitiveShape.WEDGE, PartMaterialRole.CHROME_STEEL, 0.015f, 0.015f, 0.02f, 0f, 0.032f, -0.064f, ry = PI_F))
        parts.add(modelPart(PrimitiveShape.BLADE_CLIP_POINT, PartMaterialRole.DAMASCUS_STEEL, 0.0095f, 0.044f, 0.275f, 0f, 0.005f, -0.208f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.0105f, 0.006f, 0.135f, 0f, 0.011f, -0.16f))
        for (tooth in 0..4) {
            parts.add(modelPart(PrimitiveShape.WEDGE, PartMaterialRole.CHROME_STEEL, 0.007f, 0.0055f, 0.012f, 0f, 0.026f, -0.096f - tooth * 0.019f))
        }
        return parts
    }

    fun buildWrench(): List<ModelPart> {
        val parts = ArrayList<ModelPart>(18)
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CHROME_STEEL, 0.02f, 0.032f, 0.28f, 0f, 0f, 0.015f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.024f, 0.014f, 0.13f, 0f, 0f, -0.035f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.SHELL_RED, 0.038f, 0.135f, 0.038f, 0f, 0f, 0.095f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.POLYMER, 0.04f, 0.024f, 0.04f, 0f, 0f, 0.042f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.RING, PartMaterialRole.CHROME_STEEL, 0.03f, 0.03f, 0.012f, 0f, 0f, 0.172f, ry = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.03f, 0.072f, 0.046f, 0f, 0.016f, -0.145f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.BRASS_ROUND, 0.034f, 0.028f, 0.034f, 0f, 0.008f, -0.145f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.BRUSHED_STEEL, 0.026f, 0.022f, 0.074f, 0f, -0.018f, -0.19f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.BRUSHED_STEEL, 0.026f, 0.022f, 0.092f, 0f, 0.044f, -0.2f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CHROME_STEEL, 0.025f, 0.032f, 0.024f, 0f, 0.026f, -0.236f, rx = 0.18f))
        for (t in 0..2) {
            val tz = -0.182f - t * 0.018f
            parts.add(modelPart(PrimitiveShape.WEDGE, PartMaterialRole.DARK_STEEL, 0.022f, 0.008f, 0.012f, 0f, -0.004f, tz))
            parts.add(modelPart(PrimitiveShape.WEDGE, PartMaterialRole.DARK_STEEL, 0.022f, 0.008f, 0.012f, 0f, 0.03f, tz, rx = PI_F))
        }
        return parts
    }

    fun buildKatana(): List<ModelPart> {
        val parts = ArrayList<ModelPart>(16)
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.PARACORD_WRAP, 0.03f, 0.23f, 0.03f, 0f, 0f, 0.04f, rx = HALF_PI))
        for (w in -2..5) {
            parts.add(modelPart(PrimitiveShape.RING, PartMaterialRole.SKIN, 0.033f, 0.033f, 0.01f, 0f, 0f, w * 0.024f))
        }
        parts.add(modelPart(PrimitiveShape.OCTAHEDRON, PartMaterialRole.BRASS_ROUND, 0.01f, 0.012f, 0.018f, -0.015f, 0.002f, 0.025f))
        parts.add(modelPart(PrimitiveShape.OCTAHEDRON, PartMaterialRole.BRASS_ROUND, 0.01f, 0.012f, 0.018f, 0.015f, 0.002f, 0.065f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.BRASS_ROUND, 0.032f, 0.020f, 0.032f, 0f, 0f, 0.161f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.BRASS_ROUND, 0.094f, 0.010f, 0.094f, 0f, 0f, -0.080f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.RING, PartMaterialRole.DARK_STEEL, 0.098f, 0.098f, 0.012f, 0f, 0f, -0.080f))
        // Habaki brass blade collar flush against tsuba at y = 0
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.BRASS_ROUND, 0.016f, 0.032f, 0.034f, 0f, 0f, -0.100f))
        // Curved katana blade seated dead-center inside habaki collar (base z = -0.096, base y center = 0.000)
        parts.add(modelPart(PrimitiveShape.BLADE_KATANA, PartMaterialRole.DAMASCUS_STEEL, 0.009f, 0.038f, 0.68f, 0f, 0.0065f, -0.436f))
        parts.add(modelPart(PrimitiveShape.BLADE_KATANA, PartMaterialRole.CHROME_STEEL, 0.0055f, 0.036f, 0.678f, 0f, 0.0056f, -0.436f))
        return parts
    }

    fun buildMedkit(): List<ModelPart> = listOf(
        modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.MEDKIT_WHITE, 0.21f, 0.095f, 0.16f, 0f, 0f, 0f, rx = -0.42f, ry = 0.08f, rz = 0.06f),
        modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.216f, 0.014f, 0.168f, 0f, 0f, 0f, rx = -0.42f, ry = 0.08f, rz = 0.06f),
        modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.MEDKIT_RED, 0.026f, 0.008f, 0.076f, 0f, 0.05f, -0.018f, rx = -0.42f, ry = 0.08f, rz = 0.06f),
        modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.MEDKIT_RED, 0.076f, 0.008f, 0.026f, 0f, 0.05f, -0.018f, rx = -0.42f, ry = 0.08f, rz = 0.06f),
        modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.MEDKIT_BIO, 0.062f, 0.008f, 0.01f, 0f, 0.025f, 0.048f, rx = -0.42f, ry = 0.08f, rz = 0.06f)
    )

    fun buildShotgunShell(): List<ModelPart> = listOf(
        modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.SHELL_RED, 0.019f, 0.044f, 0.019f, 0f, 0.008f, 0f),
        modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.BRASS_ROUND, 0.0205f, 0.018f, 0.0205f, 0f, -0.02f, 0f),
        modelPart(PrimitiveShape.SPHERE, PartMaterialRole.SHELL_RED, 0.018f, 0.012f, 0.018f, 0f, 0.03f, 0f)
    )
}
